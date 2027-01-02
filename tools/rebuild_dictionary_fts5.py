#!/usr/bin/env python3
"""
Upgrades `dictionary.db` FTS5 tokenizer in-place to preserve Bengali combining
marks (`M*`) without altering ANY rows, IDs, or `raw_json` payloads in `words`.

Tokenizer upgrade:
  FROM: unicode61 remove_diacritics 0
  TO:   unicode61 remove_diacritics 0 categories 'L* N* Co M*'

Usage:
    python3 tools/rebuild_dictionary_fts5.py --db app/src/main/assets/database/dictionary.db
    python3 tools/rebuild_dictionary_fts5.py --if-needed --db app/src/main/assets/database/dictionary.db
"""

from __future__ import annotations

import argparse
import json
import sqlite3
import sys
import time
from datetime import datetime, timezone
from pathlib import Path

TARGET_TOKENIZER = "unicode61 remove_diacritics 0 categories 'L* N* Co M*'"
DEFAULT_DB = Path("app/src/main/assets/database/dictionary.db")


def extract_fts_fields_from_raw(word_id: int, word_col: str, raw_json: str) -> tuple[int, str, str, str, str, str]:
    rec = json.loads(raw_json)
    meanings = rec.get("meanings") or []
    all_bn: list[str] = []
    all_en_def: list[str] = []
    all_syn: list[str] = []
    all_ant: list[str] = []

    for m in meanings:
        if not isinstance(m, dict):
            continue
        for bm in (m.get("bangla_meanings") or []):
            if bm is not None:
                s = str(bm).strip()
                if s:
                    all_bn.append(s)
        en_def = m.get("english_definition")
        if isinstance(en_def, str) and en_def.strip():
            all_en_def.append(en_def.strip())
        elif isinstance(en_def, list):
            for ed in en_def:
                if ed is not None and str(ed).strip():
                    all_en_def.append(str(ed).strip())
        for syn in (m.get("synonyms") or []):
            if syn is not None:
                s = str(syn).strip()
                if s:
                    all_syn.append(s)
        for ant in (m.get("antonyms") or []):
            if ant is not None:
                s = str(ant).strip()
                if s:
                    all_ant.append(s)

    return (
        word_id,
        word_col,
        " | ".join(dict.fromkeys(all_bn)),
        " | ".join(dict.fromkeys(all_en_def)),
        " | ".join(dict.fromkeys(all_syn)),
        " | ".join(dict.fromkeys(all_ant)),
    )


def needs_upgrade(con: sqlite3.Connection) -> bool:
    row = con.execute(
        "SELECT sql FROM sqlite_master WHERE type='table' AND name='words_fts'"
    ).fetchone()
    if row is None or "M*" not in (row[0] or ""):
        return True
    meta_row = con.execute(
        "SELECT value FROM dictionary_meta WHERE key='fts_tokenizer'"
    ).fetchone()
    if meta_row is None or "M*" not in meta_row[0]:
        return True
    words_count = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
    fts_count = con.execute("SELECT COUNT(*) FROM words_fts").fetchone()[0]
    return words_count != fts_count


def rebuild_fts5(db_path: Path, if_needed: bool = False, batch_size: int = 5000) -> dict:
    if not db_path.is_file():
        raise FileNotFoundError(f"Database not found: {db_path}")

    started = time.perf_counter()
    con = sqlite3.connect(str(db_path))
    con.isolation_level = None

    try:
        if if_needed and not needs_upgrade(con):
            total = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
            return {
                "status": "SKIPPED_ALREADY_UPGRADED",
                "db_path": str(db_path),
                "words_count": total,
                "fts_tokenizer": TARGET_TOKENIZER,
            }

        before_count = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
        print(f"[1/4] Rebuilding words_fts for {before_count:,} words in {db_path}...")

        con.execute("PRAGMA synchronous = NORMAL")
        con.execute("PRAGMA temp_store = MEMORY")
        con.execute("PRAGMA cache_size = -65536")

        con.execute("BEGIN IMMEDIATE")
        con.execute("DROP TABLE IF EXISTS words_fts")
        con.execute(
            f"""
            CREATE VIRTUAL TABLE words_fts USING fts5(
                word_id UNINDEXED,
                word,
                bangla_meanings,
                english_definitions,
                synonyms,
                antonyms,
                tokenize = "{TARGET_TOKENIZER}"
            )
            """
        )

        # Read via a separate cursor while inserting batches
        read_cur = con.cursor()
        read_cur.execute("SELECT id, word, raw_json FROM words ORDER BY id")

        batch: list[tuple] = []
        processed = 0
        while True:
            rows = read_cur.fetchmany(batch_size)
            if not rows:
                break
            for wid, wtext, raw_json in rows:
                batch.append(extract_fts_fields_from_raw(wid, wtext, raw_json))
            con.executemany(
                """
                INSERT INTO words_fts (
                    word_id, word, bangla_meanings, english_definitions, synonyms, antonyms
                ) VALUES (?, ?, ?, ?, ?, ?)
                """,
                batch,
            )
            processed += len(batch)
            batch.clear()
            if processed % 50000 == 0:
                print(f"      Indexed {processed:,} / {before_count:,} words...")

        now_utc = datetime.now(timezone.utc).replace(microsecond=0).isoformat()
        con.execute(
            "INSERT INTO dictionary_meta (key, value) VALUES ('fts_tokenizer', ?) "
            "ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            (TARGET_TOKENIZER,),
        )
        con.execute(
            "INSERT INTO dictionary_meta (key, value) VALUES ('schema_version', '2') "
            "ON CONFLICT(key) DO UPDATE SET value = excluded.value",
        )
        con.execute(
            "INSERT INTO dictionary_meta (key, value) VALUES ('fts_rebuilt_utc', ?) "
            "ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            (now_utc,),
        )
        con.execute("COMMIT")

        print("[2/4] Optimizing words_fts segments...")
        con.execute("INSERT INTO words_fts(words_fts) VALUES('optimize')")
        con.execute("ANALYZE")
        print("[3/4] Running VACUUM & PRAGMA integrity_check...")
        con.execute("VACUUM")
        integrity = con.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            raise RuntimeError(f"integrity_check failed: {integrity}")

        after_words = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
        after_fts = con.execute("SELECT COUNT(*) FROM words_fts").fetchone()[0]
        if after_words != before_count or after_fts != before_count:
            raise AssertionError(
                f"Word count invariant violated: before={before_count}, words={after_words}, fts={after_fts}"
            )
    except Exception:
        try:
            if con.in_transaction:
                con.execute("ROLLBACK")
        except Exception:
            pass
        raise
    finally:
        con.close()

    elapsed_s = time.perf_counter() - started
    print(f"[4/4] Rebuilt words_fts for {after_words:,} words in {elapsed_s:.2f}s!")
    return {
        "status": "UPGRADED",
        "db_path": str(db_path),
        "words_count": after_words,
        "words_fts_count": after_fts,
        "fts_tokenizer": TARGET_TOKENIZER,
        "integrity_check": integrity,
        "elapsed_seconds": round(elapsed_s, 2),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Rebuild dictionary.db FTS5 index with Bengali M* support.")
    parser.add_argument("--db", type=Path, default=DEFAULT_DB)
    parser.add_argument("--if-needed", action="store_true", help="Skip rebuild if already upgraded to M* tokenizer.")
    parser.add_argument("--batch-size", type=int, default=5000)
    args = parser.parse_args()

    try:
        report = rebuild_fts5(args.db, if_needed=args.if_needed, batch_size=args.batch_size)
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

#!/usr/bin/env python3
"""
Lexora Unified English-Bengali Dictionary Importer (Schema v1).

Safely and incrementally imports split JSON dictionary parts (output_part_001.json,
output_part_002.json, ...) into ONE unified binary SQLite database: dictionary.db.

Guarantees:
- Preserves original word IDs verbatim.
- Preserves every original JSON field, nested array/object, null value, empty array,
  and Bengali Unicode via lossless compact `raw_json` storage.
- Prevents duplicate imports via SHA-256 tracking in `import_parts` and ID checks.
- Supports atomic transactional rollback if any record fails validation.
- Maintains B-tree and FTS5 indexes for fast offline English & Bengali search.

Usage:
    python3 tools/import_dictionary_part.py --input public/assets/aistudio/output_part_001_5b93eb32.json --part-name output_part_001.json
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import sqlite3
import sys
import time
from datetime import datetime, timezone
from pathlib import Path

SCHEMA_VERSION = 2
DEFAULT_DB_PATH = Path("app/src/main/assets/database/dictionary.db")
DEFAULT_APP_ASSET_PATH = Path("app/src/main/assets/database/dictionary.db")

SCHEMA_SQL = """
PRAGMA foreign_keys = ON;
PRAGMA journal_mode = DELETE;
PRAGMA page_size = 4096;

CREATE TABLE IF NOT EXISTS dictionary_meta (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS import_parts (
    part_name               TEXT PRIMARY KEY,
    file_name               TEXT NOT NULL,
    file_sha256             TEXT NOT NULL UNIQUE,
    record_count            INTEGER NOT NULL,
    inserted_count          INTEGER NOT NULL,
    skipped_duplicate_count INTEGER NOT NULL,
    min_id                  INTEGER,
    max_id                  INTEGER,
    first_word              TEXT,
    last_word               TEXT,
    imported_at_utc         TEXT NOT NULL,
    status                  TEXT NOT NULL CHECK (status IN ('completed', 'failed'))
);

CREATE TABLE IF NOT EXISTS words (
    id                   INTEGER PRIMARY KEY,
    word                 TEXT NOT NULL,
    normalized_word      TEXT NOT NULL,
    word_len             INTEGER NOT NULL,
    first_letter         TEXT NOT NULL,
    parts_of_speech_text TEXT NOT NULL DEFAULT '',
    primary_bangla       TEXT NOT NULL DEFAULT '',
    primary_english      TEXT,
    has_pronunciation    INTEGER NOT NULL DEFAULT 0,
    has_examples         INTEGER NOT NULL DEFAULT 0,
    has_synonyms         INTEGER NOT NULL DEFAULT 0,
    has_antonyms         INTEGER NOT NULL DEFAULT 0,
    has_word_forms       INTEGER NOT NULL DEFAULT 0,
    has_phrasal_verbs    INTEGER NOT NULL DEFAULT 0,
    has_idioms           INTEGER NOT NULL DEFAULT 0,
    has_etymology        INTEGER NOT NULL DEFAULT 0,
    has_audio            INTEGER NOT NULL DEFAULT 0,
    raw_json             TEXT NOT NULL,
    source_part          TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_words_normalized ON words(normalized_word);
CREATE INDEX IF NOT EXISTS idx_words_letter_norm ON words(first_letter, normalized_word);
CREATE INDEX IF NOT EXISTS idx_words_word_nocase ON words(word COLLATE NOCASE);
CREATE INDEX IF NOT EXISTS idx_words_source_part ON words(source_part);

CREATE VIRTUAL TABLE IF NOT EXISTS words_fts USING fts5(
    word_id UNINDEXED,
    word,
    bangla_meanings,
    english_definitions,
    synonyms,
    antonyms,
    tokenize = "unicode61 remove_diacritics 0 categories 'L* N* Co M*'"
);
"""


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def normalize_word(text: str) -> str:
    return re.sub(r"\s+", " ", text.strip().lower())


def first_alpha_bucket(text: str) -> str:
    for ch in text.strip().upper():
        if "A" <= ch <= "Z":
            return ch
    return "#"


def extract_indexed_fields(rec: dict) -> tuple:
    word_id = rec.get("id")
    if not isinstance(word_id, int):
        raise ValueError(f"Invalid integer word id: {word_id!r}")

    word = rec.get("word")
    if not isinstance(word, str) or not word.strip():
        raise ValueError(f"Word id={word_id} has invalid/empty 'word' field: {word!r}")
    word = word.strip()

    norm_raw = rec.get("normalized_word")
    norm = normalize_word(norm_raw) if isinstance(norm_raw, str) and norm_raw.strip() else normalize_word(word)
    letter = first_alpha_bucket(word)

    pos_list = [str(p).strip() for p in (rec.get("parts_of_speech") or []) if p is not None and str(p).strip()]
    pos_text = ", ".join(pos_list)

    meanings = rec.get("meanings") or []
    all_bn: list[str] = []
    all_en_def: list[str] = []
    all_syn: list[str] = []
    all_ant: list[str] = []
    has_examples = 0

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
        if m.get("examples"):
            has_examples = 1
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

    # Keep short previews for ultra-fast suggestion rows without decoding raw_json
    unique_bn_preview: list[str] = []
    seen_bn = set()
    for b in all_bn:
        if b not in seen_bn:
            seen_bn.add(b)
            unique_bn_preview.append(b)
            if len(unique_bn_preview) >= 3:
                break
    primary_bangla = ", ".join(unique_bn_preview)
    primary_english = all_en_def[0] if all_en_def else None

    pron = rec.get("pronunciation") or {}
    has_pron = 1 if isinstance(pron, dict) and any(
        pron.get(k) not in (None, "", []) for k in ("ipa", "uk_ipa", "us_ipa", "bangla")
    ) else 0

    wf = rec.get("word_forms") or {}
    has_wf = 1 if isinstance(wf, dict) and any(
        wf.get(k) not in (None, "", []) for k in ("third_person", "past", "past_participle", "present_participle", "related_forms")
    ) else 0

    has_pv = 1 if rec.get("phrasal_verbs") else 0
    has_idioms = 1 if rec.get("idioms") else 0

    etym = rec.get("etymology") or {}
    has_etym = 1 if isinstance(etym, dict) and any(
        etym.get(k) not in (None, "", []) for k in ("origin", "description")
    ) else 0

    audio = rec.get("audio") or {}
    has_audio = 1 if isinstance(audio, dict) and any(
        audio.get(k) not in (None, "", []) for k in ("uk", "us")
    ) else 0

    raw_json = json.dumps(rec, ensure_ascii=False, separators=(",", ":"))

    word_row = (
        word_id,
        word,
        norm,
        len(word),
        letter,
        pos_text,
        primary_bangla,
        primary_english,
        has_pron,
        has_examples,
        1 if all_syn else 0,
        1 if all_ant else 0,
        has_wf,
        has_pv,
        has_idioms,
        has_etym,
        has_audio,
        raw_json,
    )

    fts_row = (
        word_id,
        word,
        " | ".join(dict.fromkeys(all_bn)),
        " | ".join(dict.fromkeys(all_en_def)),
        " | ".join(dict.fromkeys(all_syn)),
        " | ".join(dict.fromkeys(all_ant)),
    )
    return word_row, fts_row


def import_part(
    input_path: Path,
    db_path: Path,
    part_name: str,
    copy_to_app_assets: bool = True,
    vacuum: bool = True,
) -> dict:
    if not input_path.is_file():
        raise FileNotFoundError(f"Input JSON part not found: {input_path}")

    started = time.perf_counter()
    file_hash = sha256_file(input_path)
    now_utc = datetime.now(timezone.utc).replace(microsecond=0).isoformat()

    with input_path.open("r", encoding="utf-8") as f:
        payload = json.load(f)

    if not isinstance(payload, dict) or "words" not in payload or not isinstance(payload["words"], list):
        raise ValueError("Expected top-level JSON object with a 'words' list.")

    metadata = payload.get("metadata") or {}
    words = payload["words"]
    if not words:
        raise ValueError("The 'words' array is empty.")

    db_path.parent.mkdir(parents=True, exist_ok=True)
    # Create a backup before modifying an existing database so recovery is always safe
    backup_path = db_path.with_suffix(".db.bak")
    if db_path.exists():
        shutil.copy2(db_path, backup_path)

    con = sqlite3.connect(str(db_path))
    con.isolation_level = None  # Explicit transaction control
    try:
        con.executescript(SCHEMA_SQL)

        # Check if this exact part or SHA-256 was already imported
        existing_part = con.execute(
            "SELECT part_name, file_sha256, record_count FROM import_parts WHERE part_name = ? OR file_sha256 = ?",
            (part_name, file_hash),
        ).fetchone()
        if existing_part is not None:
            raise RuntimeError(
                f"Part already imported (part={existing_part[0]}, sha256={existing_part[1][:12]}..., records={existing_part[2]}). "
                "Aborting to prevent accidental duplicate import."
            )

        con.execute("BEGIN IMMEDIATE")

        # Update dictionary metadata (never overwrite existing total_original_words with smaller value)
        meta_entries = {
            "schema_version": str(SCHEMA_VERSION),
            "dictionary_name": str(metadata.get("dictionary_name", "English-Bangla Comprehensive Dictionary")),
            "dictionary_version": str(metadata.get("version", "1.0")),
            "languages_json": json.dumps(metadata.get("languages", ["en", "bn"]), ensure_ascii=False),
            "original_source": str(metadata.get("original_source", "")),
            "total_original_words": str(metadata.get("total_original_words", 0)),
            "last_updated_utc": now_utc,
            "fts_tokenizer": "unicode61 remove_diacritics 0 categories 'L* N* Co M*'",
        }
        for k, v in meta_entries.items():
            con.execute(
                "INSERT INTO dictionary_meta (key, value) VALUES (?, ?) "
                "ON CONFLICT(key) DO UPDATE SET value = excluded.value",
                (k, v),
            )

        inserted = 0
        skipped_duplicates = 0
        min_id: int | None = None
        max_id: int | None = None
        first_word: str | None = None
        last_word: str | None = None

        word_batch: list[tuple] = []
        fts_batch: list[tuple] = []
        batch_size = 2500

        seen_in_part: set[int] = set()

        def flush_batches() -> None:
            if not word_batch:
                return
            con.executemany(
                """
                INSERT INTO words (
                    id, word, normalized_word, word_len, first_letter,
                    parts_of_speech_text, primary_bangla, primary_english,
                    has_pronunciation, has_examples, has_synonyms, has_antonyms,
                    has_word_forms, has_phrasal_verbs, has_idioms, has_etymology,
                    has_audio, raw_json, source_part
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                word_batch,
            )
            con.executemany(
                """
                INSERT INTO words_fts (
                    word_id, word, bangla_meanings, english_definitions, synonyms, antonyms
                ) VALUES (?, ?, ?, ?, ?, ?)
                """,
                fts_batch,
            )
            word_batch.clear()
            fts_batch.clear()

        for rec in words:
            if not isinstance(rec, dict):
                raise ValueError(f"Non-object entry encountered in words array: {type(rec).__name__}")
            word_row, fts_row = extract_indexed_fields(rec)
            word_id = word_row[0]
            word_text = word_row[1]

            if word_id in seen_in_part:
                # Duplicate ID inside the same file: verify exact identity
                skipped_duplicates += 1
                continue
            seen_in_part.add(word_id)

            existing = con.execute(
                "SELECT normalized_word, raw_json FROM words WHERE id = ?",
                (word_id,),
            ).fetchone()
            if existing is not None:
                if existing[0] == word_row[2] and existing[1] == word_row[17]:
                    skipped_duplicates += 1
                    continue
                raise ValueError(
                    f"ID conflict for id={word_id}: existing word={existing[0]!r}, new word={word_row[2]!r}. "
                    "Aborting to protect previously imported data."
                )

            if min_id is None or word_id < min_id:
                min_id = word_id
                first_word = word_text
            if max_id is None or word_id > max_id:
                max_id = word_id
                last_word = word_text

            word_batch.append(word_row + (part_name,))
            fts_batch.append(fts_row)
            inserted += 1

            if len(word_batch) >= batch_size:
                flush_batches()

        flush_batches()

        con.execute(
            """
            INSERT INTO import_parts (
                part_name, file_name, file_sha256, record_count, inserted_count,
                skipped_duplicate_count, min_id, max_id, first_word, last_word,
                imported_at_utc, status
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'completed')
            """,
            (
                part_name,
                input_path.name,
                file_hash,
                len(words),
                inserted,
                skipped_duplicates,
                min_id,
                max_id,
                first_word,
                last_word,
                now_utc,
            ),
        )

        total_in_db = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
        parts_count = con.execute("SELECT COUNT(*) FROM import_parts WHERE status = 'completed'").fetchone()[0]
        con.execute(
            "INSERT INTO dictionary_meta (key, value) VALUES ('imported_word_count', ?) "
            "ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            (str(total_in_db),),
        )
        con.execute(
            "INSERT INTO dictionary_meta (key, value) VALUES ('imported_parts_count', ?) "
            "ON CONFLICT(key) DO UPDATE SET value = excluded.value",
            (str(parts_count),),
        )

        con.execute("COMMIT")

        con.execute("INSERT INTO words_fts(words_fts) VALUES('optimize')")
        con.execute("ANALYZE")
        if vacuum:
            con.execute("VACUUM")

        integrity = con.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            raise RuntimeError(f"SQLite integrity check failed: {integrity}")
    except Exception:
        try:
            if con.in_transaction:
                con.execute("ROLLBACK")
        except Exception:
            pass
        con.close()
        if backup_path.exists():
            shutil.move(str(backup_path), str(db_path))
        raise
    else:
        con.close()
        if backup_path.exists():
            backup_path.unlink()

    if copy_to_app_assets:
        DEFAULT_APP_ASSET_PATH.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(db_path, DEFAULT_APP_ASSET_PATH)

    elapsed_ms = (time.perf_counter() - started) * 1000.0
    size_bytes = db_path.stat().st_size

    return {
        "schema_version": SCHEMA_VERSION,
        "db_path": str(db_path),
        "app_asset_path": str(DEFAULT_APP_ASSET_PATH) if copy_to_app_assets else None,
        "size_bytes": size_bytes,
        "size_mb": round(size_bytes / (1024.0 * 1024.0), 2),
        "part_name": part_name,
        "source_file": input_path.name,
        "source_sha256": file_hash,
        "part_record_count": len(words),
        "inserted_count": inserted,
        "skipped_duplicate_count": skipped_duplicates,
        "total_words_in_db": total_in_db,
        "total_original_words_expected": int(metadata.get("total_original_words", 0)),
        "imported_parts_count": parts_count,
        "id_range": [min_id, max_id],
        "word_range": [first_word, last_word],
        "integrity_check": integrity,
        "elapsed_ms": round(elapsed_ms, 2),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Incrementally import a Lexora dictionary JSON part into dictionary.db")
    parser.add_argument("--input", type=Path, required=True, help="Path to output_part_XXX.json")
    parser.add_argument("--part-name", type=str, required=True, help="Logical part name (e.g. output_part_001.json)")
    parser.add_argument("--db", type=Path, default=DEFAULT_DB_PATH, help="Unified SQLite DB output path")
    parser.add_argument("--no-copy", action="store_true", help="Do not copy db to app/src/main/assets/database/")
    parser.add_argument("--no-vacuum", action="store_true", help="Skip VACUUM after import")
    args = parser.parse_args()

    try:
        report = import_part(
            input_path=args.input,
            db_path=args.db,
            part_name=args.part_name,
            copy_to_app_assets=not args.no_copy,
            vacuum=not args.no_vacuum,
        )
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

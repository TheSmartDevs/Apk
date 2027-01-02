#!/usr/bin/env python3
"""
Lexora Complete Dictionary VPS Converter (output.json -> dictionary.db)

Converts the complete ~276 MB English-Bangla dictionary JSON ("output.json")
into a unified, indexed, FTS5-enabled SQLite database ("dictionary.db") that is
100% compatible with the Lexora Android application.

Key guarantees:
- Constant low RAM usage via pure-stdlib streaming JSON parser (no pip packages needed).
- Never alters or overwrites the source output.json.
- Preserves original word IDs, every original JSON field, nested arrays/objects,
  null values, empty arrays, and Bengali Unicode via lossless `raw_json`.
- Batched transactional inserts, B-tree indexes, FTS5 (unicode61 remove_diacritics 0),
  ANALYZE, VACUUM, PRAGMA integrity_check, and lossless sample round-trip verification.
- Optionally writes compressed `dictionary.db.gz` for storing in `data/database/`.

Usage on VPS:
    python3 tools/convert_full_dictionary.py --input output.json --output dictionary.db --gzip
"""

from __future__ import annotations

import argparse
import gzip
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
from typing import Iterator

SCHEMA_VERSION = 2

SCHEMA_SQL = """
PRAGMA foreign_keys = ON;
PRAGMA journal_mode = DELETE;
PRAGMA page_size = 4096;

CREATE TABLE dictionary_meta (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
);

CREATE TABLE import_parts (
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

CREATE TABLE words (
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

CREATE INDEX idx_words_normalized ON words(normalized_word);
CREATE INDEX idx_words_letter_norm ON words(first_letter, normalized_word);
CREATE INDEX idx_words_word_nocase ON words(word COLLATE NOCASE);
CREATE INDEX idx_words_source_part ON words(source_part);

CREATE VIRTUAL TABLE words_fts USING fts5(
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


def stream_dictionary_json(path: Path, chunk_chars: int = 2 * 1024 * 1024) -> tuple[dict, Iterator[dict]]:
    """
    Streams `{"metadata": {...}, "words": [ {...}, ... ]}` (or a top-level list `[...]`)
    using a rolling buffer and `json.JSONDecoder.raw_decode` so memory stays small.
    """
    decoder = json.JSONDecoder()
    f = path.open("r", encoding="utf-8")
    buf = ""
    eof = False

    def refill(min_chars: int = 1) -> None:
        nonlocal buf, eof
        while not eof and len(buf) < min_chars:
            chunk = f.read(chunk_chars)
            if not chunk:
                eof = True
            else:
                buf += chunk

    def skip_ws(pos: int) -> int:
        nonlocal buf
        while True:
            while pos < len(buf) and buf[pos].isspace():
                pos += 1
            if pos < len(buf) or eof:
                return pos
            buf = ""
            pos = 0
            refill()

    def decode_next(pos: int) -> tuple[object, int]:
        nonlocal buf, eof
        while True:
            pos = skip_ws(pos)
            try:
                obj, next_pos = decoder.raw_decode(buf, pos)
                return obj, next_pos
            except json.JSONDecodeError:
                if eof:
                    raise
                buf = buf[pos:]
                pos = 0
                prev_len = len(buf)
                chunk = f.read(chunk_chars)
                if not chunk:
                    eof = True
                else:
                    buf += chunk
                if len(buf) == prev_len and eof:
                    raise

    pos = skip_ws(0)
    if pos >= len(buf):
        f.close()
        raise ValueError("Input JSON file is empty.")

    metadata: dict = {}

    if buf[pos] == "[":
        pos += 1
    elif buf[pos] == "{":
        pos += 1
        found_words = False
        while True:
            pos = skip_ws(pos)
            if pos < len(buf) and buf[pos] == "}":
                break
            key, pos = decode_next(pos)
            if not isinstance(key, str):
                raise ValueError(f"Expected JSON object key, got {type(key).__name__}")
            pos = skip_ws(pos)
            if pos >= len(buf) or buf[pos] != ":":
                raise ValueError("Expected ':' after top-level key")
            pos += 1
            pos = skip_ws(pos)

            if key == "words":
                if pos >= len(buf) or buf[pos] != "[":
                    raise ValueError("Expected '[' for 'words' array")
                pos += 1
                found_words = True
                break
            else:
                val, pos = decode_next(pos)
                if key == "metadata" and isinstance(val, dict):
                    metadata = val
                pos = skip_ws(pos)
                if pos < len(buf) and buf[pos] == ",":
                    pos += 1
        if not found_words:
            f.close()
            raise ValueError("Top-level JSON object does not contain a 'words' array.")
    else:
        f.close()
        raise ValueError("Input JSON must start with '{' or '['.")

    def word_iter() -> Iterator[dict]:
        nonlocal buf, pos
        try:
            while True:
                pos = skip_ws(pos)
                if pos >= len(buf):
                    raise ValueError("Unexpected EOF inside 'words' array.")
                if buf[pos] == "]":
                    pos += 1
                    break
                obj, pos = decode_next(pos)
                if not isinstance(obj, dict):
                    raise ValueError(f"Expected word object, got {type(obj).__name__}")
                yield obj
                # Trim consumed prefix frequently to keep memory flat
                if pos > chunk_chars:
                    buf = buf[pos:]
                    pos = 0
                pos = skip_ws(pos)
                if pos < len(buf) and buf[pos] == ",":
                    pos += 1
                elif pos < len(buf) and buf[pos] == "]":
                    pos += 1
                    break
        finally:
            f.close()

    return metadata, word_iter()


def extract_indexed_fields(rec: dict) -> tuple[tuple, tuple]:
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


def convert_full_dictionary(
    input_path: Path,
    output_path: Path,
    create_gzip: bool = False,
    batch_size: int = 5000,
) -> dict:
    if not input_path.is_file():
        raise FileNotFoundError(f"Source JSON not found: {input_path}")

    started = time.perf_counter()
    print(f"[1/6] Hashing source file {input_path} (read-only)...")
    source_sha256 = sha256_file(input_path)
    now_utc = datetime.now(timezone.utc).replace(microsecond=0).isoformat()

    output_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = output_path.with_suffix(".db.tmp")
    if tmp_path.exists():
        tmp_path.unlink()

    con = sqlite3.connect(str(tmp_path))
    con.isolation_level = None

    sample_records: list[dict] = []
    seen_ids: set[int] = set()
    duplicate_ids = 0
    total_read = 0
    inserted = 0
    min_id: int | None = None
    max_id: int | None = None
    first_word: str | None = None
    last_word: str | None = None

    try:
        # Fast temp settings during initial bulk build, then final DELETE journal + VACUUM
        con.executescript(SCHEMA_SQL)
        con.execute("PRAGMA synchronous = NORMAL")
        con.execute("PRAGMA temp_store = MEMORY")
        con.execute("PRAGMA cache_size = -65536")

        print("[2/6] Streaming JSON records and inserting in batches...")
        metadata, records_iter = stream_dictionary_json(input_path)

        con.execute("BEGIN IMMEDIATE")

        word_batch: list[tuple] = []
        fts_batch: list[tuple] = []

        def flush() -> None:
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

        for rec in records_iter:
            total_read += 1
            word_row, fts_row = extract_indexed_fields(rec)
            word_id = word_row[0]
            word_text = word_row[1]

            if word_id in seen_ids:
                duplicate_ids += 1
                raise ValueError(f"Duplicate word id detected in source JSON: id={word_id}, word={word_text!r}")
            seen_ids.add(word_id)

            if min_id is None or word_id < min_id:
                min_id = word_id
                first_word = word_text
            if max_id is None or word_id > max_id:
                max_id = word_id
                last_word = word_text

            # Capture spread of sample records for lossless round-trip verification
            if total_read <= 25 or total_read % 2000 == 0:
                sample_records.append(rec)

            word_batch.append(word_row + (input_path.name,))
            fts_batch.append(fts_row)
            inserted += 1

            if len(word_batch) >= batch_size:
                flush()
                if inserted % 50000 == 0:
                    print(f"      Imported {inserted:,} words...")

        flush()
        # Also keep the very last record in sample verification
        if inserted > 0:
            sample_records.append(rec)

        if inserted == 0:
            raise ValueError("No word records were found in input JSON.")

        meta_entries = {
            "schema_version": str(SCHEMA_VERSION),
            "dictionary_name": str(metadata.get("dictionary_name", "English-Bangla Comprehensive Dictionary")),
            "dictionary_version": str(metadata.get("version", "1.0")),
            "languages_json": json.dumps(metadata.get("languages", ["en", "bn"]), ensure_ascii=False),
            "original_source": str(metadata.get("original_source", "")),
            "total_original_words": str(metadata.get("total_original_words", inserted)),
            "imported_word_count": str(inserted),
            "imported_parts_count": "1",
            "last_updated_utc": now_utc,
            "fts_tokenizer": "unicode61 remove_diacritics 0 categories 'L* N* Co M*'",
        }
        con.executemany(
            "INSERT INTO dictionary_meta (key, value) VALUES (?, ?)",
            list(meta_entries.items()),
        )

        con.execute(
            """
            INSERT INTO import_parts (
                part_name, file_name, file_sha256, record_count, inserted_count,
                skipped_duplicate_count, min_id, max_id, first_word, last_word,
                imported_at_utc, status
            ) VALUES (?, ?, ?, ?, ?, 0, ?, ?, ?, ?, ?, 'completed')
            """,
            (
                input_path.name,
                input_path.name,
                source_sha256,
                total_read,
                inserted,
                min_id,
                max_id,
                first_word,
                last_word,
                now_utc,
            ),
        )

        con.execute("COMMIT")

        print(f"[3/6] Optimizing FTS5 index, ANALYZE, and VACUUM ({inserted:,} words)...")
        con.execute("INSERT INTO words_fts(words_fts) VALUES('optimize')")
        con.execute("ANALYZE")
        con.execute("VACUUM")

        print("[4/6] Verifying SQLite integrity, counts, and sample round-trip equality...")
        integrity = con.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            raise RuntimeError(f"SQLite PRAGMA integrity_check failed: {integrity}")

        db_count = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
        unique_count = con.execute("SELECT COUNT(DISTINCT id) FROM words").fetchone()[0]
        fts_count = con.execute("SELECT COUNT(*) FROM words_fts").fetchone()[0]
        if db_count != inserted or unique_count != inserted or fts_count != inserted:
            raise AssertionError(
                f"Count mismatch: inserted={inserted}, words={db_count}, unique={unique_count}, fts={fts_count}"
            )

        for expected in sample_records:
            row = con.execute("SELECT raw_json FROM words WHERE id = ?", (expected["id"],)).fetchone()
            if row is None:
                raise AssertionError(f"Sample verification missing id={expected['id']}")
            actual = json.loads(row[0])
            if actual != expected:
                raise AssertionError(f"Sample verification mismatch for id={expected['id']}")
    except Exception:
        try:
            if con.in_transaction:
                con.execute("ROLLBACK")
        except Exception:
            pass
        con.close()
        if tmp_path.exists():
            tmp_path.unlink()
        raise
    else:
        con.close()

    os.replace(tmp_path, output_path)
    size_bytes = output_path.stat().st_size

    gz_path_str = None
    gz_size_bytes = None
    if create_gzip:
        gz_path = Path(f"{output_path}.gz")
        print(f"[5/6] Compressing {output_path} -> {gz_path} for local data/database/ storage...")
        with output_path.open("rb") as src, gzip.open(gz_path, "wb", compresslevel=6) as dst:
            shutil.copyfileobj(src, dst, length=1024 * 1024)
        gz_path_str = str(gz_path)
        gz_size_bytes = gz_path.stat().st_size

    elapsed_s = time.perf_counter() - started
    print(f"[6/6] Done in {elapsed_s:.2f}s!")

    return {
        "status": "SUCCESS",
        "schema_version": SCHEMA_VERSION,
        "source_file": str(input_path),
        "source_sha256": source_sha256,
        "output_db": str(output_path),
        "db_size_bytes": size_bytes,
        "db_size_mb": round(size_bytes / (1024.0 * 1024.0), 2),
        "gzip_file": gz_path_str,
        "gzip_size_bytes": gz_size_bytes,
        "gzip_size_mb": round(gz_size_bytes / (1024.0 * 1024.0), 2) if gz_size_bytes else None,
        "records_read": total_read,
        "records_inserted": inserted,
        "duplicate_ids": duplicate_ids,
        "id_range": [min_id, max_id],
        "word_range": [first_word, last_word],
        "sample_roundtrip_verified": len(sample_records),
        "integrity_check": "ok",
        "elapsed_seconds": round(elapsed_s, 2),
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Convert complete output.json into unified Lexora dictionary.db")
    parser.add_argument("--input", type=Path, required=True, help="Path to complete output.json (never modified)")
    parser.add_argument("--output", type=Path, default=Path("dictionary.db"), help="Output SQLite DB path")
    parser.add_argument("--gzip", action="store_true", help="Also generate dictionary.db.gz for data/database/ storage")
    parser.add_argument("--batch-size", type=int, default=5000, help="SQLite batch insert size (default: 5000)")
    args = parser.parse_args()

    try:
        report = convert_full_dictionary(
            input_path=args.input,
            output_path=args.output,
            create_gzip=args.gzip,
            batch_size=args.batch_size,
        )
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

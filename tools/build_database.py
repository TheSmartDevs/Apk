#!/usr/bin/env python3
"""
Lexora Offline Dictionary Database Builder (Schema v1).

Converts the verified JSON dataset into a normalized, versioned,
future-ready SQLite database with FTS5 full-text search support.

Usage:
    python3 tools/build_database.py
    python3 tools/build_database.py --input path/to/idioms.json --output path/to/lexora.db
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import sqlite3
import sys
import time
from datetime import datetime, timezone
from pathlib import Path

SCHEMA_VERSION = 1
APP_NAME = "Lexora"
DEFAULT_INPUT = Path("public/assets/aistudio/idioms_7e798fd2.json")
DEFAULT_OUTPUT = Path("assets/database/lexora.db")

SCHEMA_SQL = """
PRAGMA foreign_keys = ON;
PRAGMA journal_mode = DELETE;
PRAGMA page_size = 4096;

-- Version & build metadata
CREATE TABLE schema_meta (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
);

-- Controlled source registry (avoids repeating source strings)
CREATE TABLE sources (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT NOT NULL UNIQUE,
    permission  TEXT NOT NULL DEFAULT 'permission',
    notes       TEXT
);

-- Core dictionary entries table (future-ready for words, POS, idioms,
-- phrasal verbs, proverbs, phrases, prepositions, etc.)
CREATE TABLE entries (
    id               INTEGER PRIMARY KEY,
    headword         TEXT NOT NULL,
    normalized_key   TEXT NOT NULL,
    entry_type       TEXT NOT NULL CHECK (entry_type IN (
                         'idiom', 'phrase', 'phrasal_verb', 'proverb',
                         'word', 'preposition', 'word_family', 'affix'
                     )),
    part_of_speech   TEXT,
    meaning_en       TEXT NOT NULL,
    meaning_bn       TEXT NOT NULL,
    pronunciation    TEXT,
    difficulty       TEXT,
    review_status    TEXT NOT NULL DEFAULT 'unreviewed',
    is_featured      INTEGER NOT NULL DEFAULT 0,
    first_letter     TEXT NOT NULL,
    created_at       TEXT NOT NULL
);

-- Additional / secondary meanings (supports multi-sense entries)
CREATE TABLE entry_meanings (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id     INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
    meaning_text TEXT NOT NULL,
    language     TEXT NOT NULL DEFAULT 'en',
    sort_order   INTEGER NOT NULL DEFAULT 0
);

-- Usage example sentences
CREATE TABLE entry_examples (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id    INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
    sentence    TEXT NOT NULL,
    translation TEXT,
    sort_order  INTEGER NOT NULL DEFAULT 0
);

-- Similar / related expressions (future-ready for synonyms/antonyms)
CREATE TABLE entry_relations (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id      INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
    relation_type TEXT NOT NULL CHECK (relation_type IN (
                      'similar', 'synonym', 'antonym', 'related', 'word_family'
                  )),
    related_text  TEXT NOT NULL,
    sort_order    INTEGER NOT NULL DEFAULT 0
);

-- Many-to-many join between entries and sources
CREATE TABLE entry_sources (
    entry_id  INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
    source_id INTEGER NOT NULL REFERENCES sources(id) ON DELETE CASCADE,
    PRIMARY KEY (entry_id, source_id)
);

-- Original optional reference metadata (e.g. pdf_numbers from source dataset)
CREATE TABLE entry_metadata (
    entry_id   INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
    meta_key   TEXT NOT NULL,
    meta_value TEXT NOT NULL,
    PRIMARY KEY (entry_id, meta_key)
);

-- Future-ready empty structural tables (no fake data inserted)
CREATE TABLE word_affixes (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id    INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
    affix_type  TEXT NOT NULL CHECK (affix_type IN ('prefix', 'suffix', 'root')),
    affix_text  TEXT NOT NULL,
    meaning_en  TEXT,
    meaning_bn  TEXT
);

CREATE TABLE preposition_rules (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id    INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
    pattern     TEXT NOT NULL,
    usage_note  TEXT
);

-- B-tree indexes for fast browsing, filtering, and sorting
CREATE INDEX idx_entries_normalized_key ON entries(normalized_key);
CREATE INDEX idx_entries_type           ON entries(entry_type);
CREATE INDEX idx_entries_first_letter   ON entries(first_letter);
CREATE INDEX idx_entries_review_status  ON entries(review_status);
CREATE INDEX idx_entries_headword_nocase ON entries(headword COLLATE NOCASE);
CREATE INDEX idx_entry_meanings_entry   ON entry_meanings(entry_id, sort_order);
CREATE INDEX idx_entry_examples_entry   ON entry_examples(entry_id, sort_order);
CREATE INDEX idx_entry_relations_entry  ON entry_relations(entry_id, relation_type, sort_order);
CREATE INDEX idx_entry_sources_source   ON entry_sources(source_id);

-- Standalone FTS5 full-text search index (English + Bengali UTF-8 via unicode61)
CREATE VIRTUAL TABLE entries_fts USING fts5(
    entry_id UNINDEXED,
    headword,
    entry_type UNINDEXED,
    meaning_en,
    meaning_bn,
    other_meanings,
    examples,
    related,
    tokenize = 'unicode61 remove_diacritics 0'
);
"""


def normalize_phrase(text: str) -> str:
    return re.sub(r"\s+", " ", text.strip().lower())


def first_alpha_bucket(text: str) -> str:
    for ch in text.strip().upper():
        if "A" <= ch <= "Z":
            return ch
    return "#"


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def load_and_verify_json(input_path: Path) -> list[dict]:
    if not input_path.is_file():
        raise FileNotFoundError(f"Input JSON not found: {input_path}")
    with input_path.open("r", encoding="utf-8") as f:
        data = json.load(f)
    if not isinstance(data, list) or not data:
        raise ValueError("Input JSON must be a non-empty list of entry objects.")
    return data


def build_database(input_path: Path, output_path: Path) -> dict:
    started = time.perf_counter()
    records = load_and_verify_json(input_path)
    source_hash = sha256_file(input_path)
    built_at = datetime.now(timezone.utc).replace(microsecond=0).isoformat()

    output_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = output_path.with_suffix(".db.tmp")
    if tmp_path.exists():
        tmp_path.unlink()

    con = sqlite3.connect(str(tmp_path))
    try:
        con.executescript(SCHEMA_SQL)
        con.execute("BEGIN")

        # Insert schema metadata
        meta_rows = [
            ("schema_version", str(SCHEMA_VERSION)),
            ("app_name", APP_NAME),
            ("dataset_scope", "idioms_v1"),
            ("built_at_utc", built_at),
            ("source_file", input_path.name),
            ("source_sha256", source_hash),
            ("record_count", str(len(records))),
            ("fts_tokenizer", "unicode61 remove_diacritics 0"),
        ]
        con.executemany(
            "INSERT INTO schema_meta (key, value) VALUES (?, ?)", meta_rows
        )

        source_ids: dict[str, int] = {}
        seen_ids: set[int] = set()
        type_counts: dict[str, int] = {}
        meanings_count = 0
        examples_count = 0
        relations_count = 0
        pdf_meta_count = 0

        for idx, rec in enumerate(records, start=1):
            entry_id = rec.get("id")
            if not isinstance(entry_id, int):
                raise ValueError(f"Record #{idx} has invalid integer id: {entry_id!r}")
            if entry_id in seen_ids:
                raise ValueError(f"Duplicate entry id detected: {entry_id}")
            seen_ids.add(entry_id)

            phrase = (rec.get("phrase") or "").strip()
            meaning_en = (rec.get("meaning_en") or "").strip()
            meaning_bn = (rec.get("meaning_bn") or "").strip()
            entry_type = (rec.get("type") or "").strip()
            review_status = (rec.get("review_status") or "unreviewed").strip()

            if not phrase or not meaning_en or not meaning_bn or not entry_type:
                raise ValueError(
                    f"Record id={entry_id} is missing required field(s)."
                )

            norm_key = normalize_phrase(phrase)
            letter = first_alpha_bucket(phrase)
            type_counts[entry_type] = type_counts.get(entry_type, 0) + 1

            con.execute(
                """
                INSERT INTO entries (
                    id, headword, normalized_key, entry_type, part_of_speech,
                    meaning_en, meaning_bn, pronunciation, difficulty,
                    review_status, is_featured, first_letter, created_at
                ) VALUES (?, ?, ?, ?, NULL, ?, ?, NULL, NULL, ?, 0, ?, ?)
                """,
                (
                    entry_id,
                    phrase,
                    norm_key,
                    entry_type,
                    meaning_en,
                    meaning_bn,
                    review_status,
                    letter,
                    built_at,
                ),
            )

            other_meanings = [
                str(m).strip()
                for m in (rec.get("other_meanings") or [])
                if str(m).strip()
            ]
            for order, m_text in enumerate(other_meanings):
                con.execute(
                    """
                    INSERT INTO entry_meanings (entry_id, meaning_text, language, sort_order)
                    VALUES (?, ?, 'en', ?)
                    """,
                    (entry_id, m_text, order),
                )
                meanings_count += 1

            examples = [
                str(ex).strip()
                for ex in (rec.get("examples") or [])
                if str(ex).strip()
            ]
            for order, ex_text in enumerate(examples):
                con.execute(
                    """
                    INSERT INTO entry_examples (entry_id, sentence, translation, sort_order)
                    VALUES (?, ?, NULL, ?)
                    """,
                    (entry_id, ex_text, order),
                )
                examples_count += 1

            similar_texts: list[str] = []
            for order, sim in enumerate(rec.get("similar") or []):
                sim_text = (
                    sim.get("phrase", "") if isinstance(sim, dict) else str(sim)
                ).strip()
                if not sim_text:
                    continue
                similar_texts.append(sim_text)
                con.execute(
                    """
                    INSERT INTO entry_relations (entry_id, relation_type, related_text, sort_order)
                    VALUES (?, 'similar', ?, ?)
                    """,
                    (entry_id, sim_text, order),
                )
                relations_count += 1

            for src_name in rec.get("sources") or []:
                src_clean = str(src_name).strip()
                if not src_clean:
                    continue
                if src_clean not in source_ids:
                    cur = con.execute(
                        "INSERT INTO sources (name, permission) VALUES (?, 'permission')",
                        (src_clean,),
                    )
                    source_ids[src_clean] = int(cur.lastrowid)
                con.execute(
                    "INSERT OR IGNORE INTO entry_sources (entry_id, source_id) VALUES (?, ?)",
                    (entry_id, source_ids[src_clean]),
                )

            pdf_numbers = rec.get("pdf_numbers")
            if pdf_numbers:
                con.execute(
                    "INSERT INTO entry_metadata (entry_id, meta_key, meta_value) VALUES (?, ?, ?)",
                    (entry_id, "pdf_numbers", json.dumps(pdf_numbers)),
                )
                pdf_meta_count += 1

            con.execute(
                """
                INSERT INTO entries_fts (
                    entry_id, headword, entry_type, meaning_en, meaning_bn,
                    other_meanings, examples, related
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    entry_id,
                    phrase,
                    entry_type,
                    meaning_en,
                    meaning_bn,
                    " | ".join(other_meanings),
                    " | ".join(examples),
                    " | ".join(similar_texts),
                ),
            )

        con.execute("COMMIT")

        # Optimize FTS5 segments and compact database file
        con.execute("INSERT INTO entries_fts(entries_fts) VALUES('optimize')")
        con.execute("ANALYZE")
        con.commit()
        con.execute("VACUUM")
    except Exception:
        con.close()
        if tmp_path.exists():
            tmp_path.unlink()
        raise
    else:
        con.close()

    # Atomically replace previous output
    os.replace(tmp_path, output_path)
    elapsed_ms = (time.perf_counter() - started) * 1000.0
    size_bytes = output_path.stat().st_size

    return {
        "schema_version": SCHEMA_VERSION,
        "output_path": str(output_path),
        "size_bytes": size_bytes,
        "size_kb": round(size_bytes / 1024.0, 2),
        "entries": len(records),
        "type_counts": type_counts,
        "other_meanings": meanings_count,
        "examples": examples_count,
        "relations": relations_count,
        "sources": len(source_ids),
        "pdf_metadata_rows": pdf_meta_count,
        "build_time_ms": round(elapsed_ms, 2),
        "source_sha256": source_hash,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Build Lexora offline SQLite database.")
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()

    try:
        report = build_database(args.input, args.output)
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

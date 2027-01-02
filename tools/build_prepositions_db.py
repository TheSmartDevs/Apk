#!/usr/bin/env python3
"""
Lexora Offline Prepositions Database Builder (prepositions.db, Schema v1).

Converts `data/final_prepositions.json` (717 prepositions, appropriate prepositions,
and phrase prepositions) into a dedicated, indexed, Bengali-safe FTS5 SQLite database
bundled at `app/src/main/assets/database/prepositions.db`.

Usage:
    python3 tools/build_prepositions_db.py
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
from collections import defaultdict
from datetime import datetime, timezone
from pathlib import Path

SCHEMA_VERSION = 1
APP_NAME = "Lexora"
FTS_TOKENIZER = "unicode61 remove_diacritics 0 categories 'L* N* Co M*'"
DEFAULT_INPUT = Path("data/final_prepositions.json")
DEFAULT_OUTPUT = Path("app/src/main/assets/database/prepositions.db")

SCHEMA_SQL = f"""
PRAGMA foreign_keys = ON;
PRAGMA journal_mode = DELETE;
PRAGMA page_size = 4096;

CREATE TABLE schema_meta (
    key   TEXT PRIMARY KEY,
    value TEXT NOT NULL
);

CREATE TABLE prepositions (
    id             INTEGER PRIMARY KEY,
    expression     TEXT NOT NULL,
    normalized_key TEXT NOT NULL,
    prep_type      TEXT NOT NULL CHECK (prep_type IN (
                       'appropriate_preposition', 'preposition', 'phrase_preposition'
                   )),
    meaning_en     TEXT NOT NULL,
    meaning_bn     TEXT NOT NULL,
    review_status  TEXT NOT NULL DEFAULT 'unreviewed',
    first_letter   TEXT NOT NULL
);

CREATE TABLE preposition_examples (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    preposition_id INTEGER NOT NULL REFERENCES prepositions(id) ON DELETE CASCADE,
    sentence       TEXT NOT NULL,
    sort_order     INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE preposition_similar (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    preposition_id INTEGER NOT NULL REFERENCES prepositions(id) ON DELETE CASCADE,
    expression     TEXT NOT NULL,
    meaning_en     TEXT,
    sort_order     INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE preposition_sources (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    preposition_id INTEGER NOT NULL REFERENCES prepositions(id) ON DELETE CASCADE,
    source_name    TEXT NOT NULL,
    sort_order     INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX idx_prep_normalized_key ON prepositions(normalized_key);
CREATE INDEX idx_prep_type           ON prepositions(prep_type);
CREATE INDEX idx_prep_first_letter   ON prepositions(first_letter);
CREATE INDEX idx_prep_expr_nocase    ON prepositions(expression COLLATE NOCASE);
CREATE INDEX idx_prep_examples_id    ON preposition_examples(preposition_id, sort_order);
CREATE INDEX idx_prep_similar_id     ON preposition_similar(preposition_id, sort_order);
CREATE INDEX idx_prep_sources_id     ON preposition_sources(preposition_id, sort_order);

CREATE VIRTUAL TABLE prepositions_fts USING fts5(
    preposition_id UNINDEXED,
    expression,
    prep_type UNINDEXED,
    meaning_en,
    meaning_bn,
    examples,
    similar,
    tokenize = "{FTS_TOKENIZER}"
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


def build_prepositions_db(input_path: Path, output_path: Path) -> dict:
    if not input_path.is_file():
        raise FileNotFoundError(f"Input prepositions JSON not found: {input_path}")

    started = time.perf_counter()
    with input_path.open("r", encoding="utf-8") as f:
        records = json.load(f)
    if not isinstance(records, list) or not records:
        raise ValueError("Prepositions JSON must be a non-empty list.")

    source_sha = sha256_file(input_path)
    built_at = datetime.now(timezone.utc).replace(microsecond=0).isoformat()

    output_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = output_path.with_suffix(".db.tmp")
    if tmp_path.exists():
        tmp_path.unlink()

    con = sqlite3.connect(str(tmp_path))
    try:
        con.executescript(SCHEMA_SQL)
        con.execute("BEGIN")

        seen_ids: set[int] = set()
        type_counts: dict[str, int] = defaultdict(int)
        examples_count = 0
        similar_count = 0
        sources_count = 0

        for idx, rec in enumerate(records, start=1):
            pid = rec.get("id")
            if not isinstance(pid, int):
                raise ValueError(f"Record #{idx} has invalid id: {pid!r}")
            if pid in seen_ids:
                raise ValueError(f"Duplicate preposition id: {pid}")
            seen_ids.add(pid)

            expression = (rec.get("expression") or "").strip()
            meaning_en = (rec.get("meaning_en") or "").strip()
            meaning_bn = (rec.get("meaning_bn") or "").strip()
            prep_type = (rec.get("type") or "").strip()
            review_status = (rec.get("review_status") or "unreviewed").strip()

            if not expression or not meaning_en or not meaning_bn or not prep_type:
                raise ValueError(f"Preposition id={pid} missing required field(s).")

            norm = normalize_phrase(expression)
            letter = first_alpha_bucket(expression)
            type_counts[prep_type] += 1

            con.execute(
                """
                INSERT INTO prepositions (
                    id, expression, normalized_key, prep_type,
                    meaning_en, meaning_bn, review_status, first_letter
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                (pid, expression, norm, prep_type, meaning_en, meaning_bn, review_status, letter),
            )

            examples = [
                str(ex).strip()
                for ex in (rec.get("examples") or [])
                if str(ex).strip()
            ]
            for order, sentence in enumerate(examples):
                con.execute(
                    "INSERT INTO preposition_examples (preposition_id, sentence, sort_order) VALUES (?, ?, ?)",
                    (pid, sentence, order),
                )
                examples_count += 1

            similar_texts: list[str] = []
            for order, sim in enumerate(rec.get("similar") or []):
                if isinstance(sim, dict):
                    sim_expr = (sim.get("expression") or "").strip()
                    sim_en = (sim.get("meaning_en") or "").strip() or None
                else:
                    sim_expr = str(sim).strip()
                    sim_en = None
                if not sim_expr:
                    continue
                similar_texts.append(sim_expr)
                if sim_en:
                    similar_texts.append(sim_en)
                con.execute(
                    "INSERT INTO preposition_similar (preposition_id, expression, meaning_en, sort_order) VALUES (?, ?, ?, ?)",
                    (pid, sim_expr, sim_en, order),
                )
                similar_count += 1

            for order, src in enumerate(rec.get("sources") or []):
                src_clean = str(src).strip()
                if not src_clean:
                    continue
                con.execute(
                    "INSERT INTO preposition_sources (preposition_id, source_name, sort_order) VALUES (?, ?, ?)",
                    (pid, src_clean, order),
                )
                sources_count += 1

            con.execute(
                """
                INSERT INTO prepositions_fts (
                    preposition_id, expression, prep_type, meaning_en, meaning_bn, examples, similar
                ) VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                (
                    pid,
                    expression,
                    prep_type,
                    meaning_en,
                    meaning_bn,
                    " | ".join(examples),
                    " | ".join(similar_texts),
                ),
            )

        meta_rows = [
            ("schema_version", str(SCHEMA_VERSION)),
            ("app_name", APP_NAME),
            ("dataset_scope", "prepositions_v1"),
            ("built_at_utc", built_at),
            ("source_file", input_path.name),
            ("source_sha256", source_sha),
            ("record_count", str(len(records))),
            ("fts_tokenizer", FTS_TOKENIZER),
        ]
        con.executemany("INSERT INTO schema_meta (key, value) VALUES (?, ?)", meta_rows)

        con.execute("COMMIT")
        con.execute("INSERT INTO prepositions_fts(prepositions_fts) VALUES('optimize')")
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

    os.replace(tmp_path, output_path)
    elapsed_ms = (time.perf_counter() - started) * 1000.0
    size_bytes = output_path.stat().st_size

    return {
        "schema_version": SCHEMA_VERSION,
        "output_path": str(output_path),
        "size_bytes": size_bytes,
        "size_kb": round(size_bytes / 1024.0, 2),
        "prepositions": len(records),
        "type_counts": dict(type_counts),
        "examples": examples_count,
        "similar": similar_count,
        "sources": sources_count,
        "fts_tokenizer": FTS_TOKENIZER,
        "build_time_ms": round(elapsed_ms, 2),
        "source_sha256": source_sha,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description="Build Lexora prepositions SQLite database.")
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()

    try:
        report = build_prepositions_db(args.input, args.output)
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

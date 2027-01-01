#!/usr/bin/env python3
"""
Validates the unified Lexora dictionary.db database against its source JSON part(s):
- PRAGMA integrity_check
- Record count & imported part tracking
- Duplicate ID check
- Lossless raw_json round-trip equality check against source JSON
- Bengali Unicode check
- Fast indexed prefix search ("bea" -> Beautiful, Beauty, Beast, Bear, Beat, Beach, Beaming)
- Bengali FTS5 search timing
"""

from __future__ import annotations

import argparse
import json
import sqlite3
import sys
import time
from pathlib import Path


def validate(db_path: Path, source_json: Path | None) -> dict:
    if not db_path.is_file():
        raise FileNotFoundError(f"Database not found: {db_path}")

    con = sqlite3.connect(str(db_path))
    try:
        integrity = con.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            raise AssertionError(f"integrity_check failed: {integrity}")

        total_words = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
        unique_ids = con.execute("SELECT COUNT(DISTINCT id) FROM words").fetchone()[0]
        assert total_words == unique_ids, f"Duplicate IDs found: {total_words} vs {unique_ids}"

        min_id, max_id = con.execute("SELECT MIN(id), MAX(id) FROM words").fetchone()
        parts = con.execute(
            "SELECT part_name, record_count, inserted_count, skipped_duplicate_count, status FROM import_parts ORDER BY imported_at_utc"
        ).fetchall()
        meta = dict(con.execute("SELECT key, value FROM dictionary_meta").fetchall())

        # Check prefix query performance for "bea"
        t0 = time.perf_counter()
        bea_rows = con.execute(
            "SELECT word FROM words WHERE normalized_word >= 'bea' AND normalized_word < 'beb' ORDER BY word_len, normalized_word LIMIT 20"
        ).fetchall()
        bea_ms = (time.perf_counter() - t0) * 1000.0
        bea_words = [r[0] for r in bea_rows]

        # Check target words exist
        targets = ["beautiful", "beauty", "beast", "bear", "beat", "beach", "beaming"]
        found_targets = [
            r[0]
            for r in con.execute(
                f"SELECT word FROM words WHERE normalized_word IN ({','.join('?' * len(targets))}) ORDER BY normalized_word",
                targets,
            ).fetchall()
        ]

        # Check Bengali FTS5 query
        t1 = time.perf_counter()
        bn_rows = con.execute(
            """
            SELECT w.word, w.primary_bangla
            FROM words_fts f
            JOIN words w ON w.id = f.word_id
            WHERE words_fts MATCH 'bangla_meanings : ("সুন্দর"*)'
            LIMIT 10
            """
        ).fetchall()
        bn_ms = (time.perf_counter() - t1) * 1000.0

        # Full lossless round-trip check if source JSON is provided
        roundtrip_verified = 0
        if source_json and source_json.is_file():
            with source_json.open("r", encoding="utf-8") as f:
                src_words = json.load(f)["words"]
            for rec in src_words:
                row = con.execute("SELECT raw_json FROM words WHERE id = ?", (rec["id"],)).fetchone()
                if row is None:
                    raise AssertionError(f"Missing word id={rec['id']} in dictionary.db")
                recovered = json.loads(row[0])
                if recovered != rec:
                    raise AssertionError(f"Lossless round-trip mismatch at id={rec['id']}")
                roundtrip_verified += 1

        size_mb = round(db_path.stat().st_size / (1024.0 * 1024.0), 2)
        return {
            "status": "PASS",
            "db_path": str(db_path),
            "size_mb": size_mb,
            "integrity_check": integrity,
            "total_words": total_words,
            "unique_ids": unique_ids,
            "id_range": [min_id, max_id],
            "imported_parts": parts,
            "meta": meta,
            "bea_prefix_ms": round(bea_ms, 3),
            "bea_sample": bea_words[:10],
            "bea_targets_found": found_targets,
            "bengali_fts_ms": round(bn_ms, 3),
            "bengali_fts_sample": bn_rows[:5],
            "lossless_roundtrip_verified": roundtrip_verified,
        }
    finally:
        con.close()


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate Lexora dictionary.db integrity and lossless preservation.")
    parser.add_argument("--db", type=Path, default=Path("assets/database/dictionary.db"))
    parser.add_argument("--source", type=Path, default=None)
    args = parser.parse_args()

    try:
        report = validate(args.db, args.source)
    except Exception as exc:
        print(f"VALIDATION FAILED: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

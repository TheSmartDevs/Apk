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


def validate(
    db_path: Path,
    source_json: Path | None,
    expected_count: int | None = None,
    min_count: int = 1,
) -> dict:
    if not db_path.is_file():
        raise FileNotFoundError(f"Database not found: {db_path}")

    con = sqlite3.connect(str(db_path))
    try:
        integrity = con.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            raise AssertionError(f"integrity_check failed: {integrity}")

        total_words = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
        unique_ids = con.execute("SELECT COUNT(DISTINCT id) FROM words").fetchone()[0]
        fts_count = con.execute("SELECT COUNT(*) FROM words_fts").fetchone()[0]
        assert total_words == unique_ids, f"Duplicate IDs found: {total_words} vs {unique_ids}"
        assert fts_count == total_words, f"words_fts count mismatch: fts={fts_count} vs words={total_words}"
        assert total_words >= min_count, f"Word count {total_words} is below minimum {min_count}"
        if expected_count is not None:
            assert total_words == expected_count, (
                f"Expected exact word count {expected_count}, found {total_words}"
            )

        min_id, max_id = con.execute("SELECT MIN(id), MAX(id) FROM words").fetchone()
        letters = con.execute(
            "SELECT first_letter, COUNT(*) FROM words GROUP BY first_letter ORDER BY first_letter"
        ).fetchall()
        if expected_count is not None and expected_count >= 300000:
            assert len(letters) == 26, f"Expected all 26 A-Z sections, found {len(letters)}"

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

        # Check target words exist across early, middle, and late alphabet
        targets = ["beautiful", "beauty", "beast", "bear", "beat", "beach", "beaming", "foolish", "zygote"]
        found_targets = [
            r[0]
            for r in con.execute(
                f"SELECT word FROM words WHERE normalized_word IN ({','.join('?' * len(targets))}) ORDER BY normalized_word",
                targets,
            ).fetchall()
        ]
        if expected_count is not None and expected_count >= 300000:
            assert len(found_targets) == len(targets), (
                f"Missing expected sample words across A-Z: found={found_targets}"
            )

        # Check FTS5 DDL preserves Bengali combining marks (M*)
        fts_ddl = con.execute(
            "SELECT sql FROM sqlite_master WHERE type='table' AND name='words_fts'"
        ).fetchone()[0]
        assert "M*" in fts_ddl, f"words_fts missing M* category in tokenizer DDL: {fts_ddl}"

        # Check Bengali FTS5 query + whole-word token integrity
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
        assert len(bn_rows) > 0, "Bengali FTS5 query returned 0 rows"

        bengali_probes = {}
        for probe in ("বিরত", "বোকা", "নির্বোধ", "সৌন্দর্য", "অভিজ্ঞতা"):
            probe_hits = con.execute(
                f"SELECT COUNT(*) FROM words_fts WHERE words_fts MATCH 'bangla_meanings : (\"{probe}\"*)'"
            ).fetchone()[0]
            assert probe_hits > 0, f"Bengali probe returned 0 hits: {probe}"
            bengali_probes[probe] = probe_hits
        assert bengali_probes["বোকা"] < 1500, (
            f"Bengali token 'বোকা' matched too many rows ({bengali_probes['বোকা']}); combining marks likely split!"
        )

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
            "words_fts_count": fts_count,
            "alphabet_letters": len(letters),
            "id_range": [min_id, max_id],
            "imported_parts": parts,
            "meta": meta,
            "bea_prefix_ms": round(bea_ms, 3),
            "bea_sample": bea_words[:10],
            "targets_found": found_targets,
            "bengali_fts_ms": round(bn_ms, 3),
            "bengali_fts_sample": bn_rows[:5],
            "bengali_probe_counts": bengali_probes,
            "lossless_roundtrip_verified": roundtrip_verified,
        }
    finally:
        con.close()


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate Lexora dictionary.db integrity and lossless preservation.")
    parser.add_argument("--db", type=Path, default=Path("app/src/main/assets/database/dictionary.db"))
    parser.add_argument("--source", type=Path, default=None)
    parser.add_argument("--expected-count", type=int, default=None)
    parser.add_argument("--min-count", type=int, default=1)
    args = parser.parse_args()

    try:
        report = validate(
            args.db,
            args.source,
            expected_count=args.expected_count,
            min_count=args.min_count,
        )
    except Exception as exc:
        print(f"VALIDATION FAILED: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

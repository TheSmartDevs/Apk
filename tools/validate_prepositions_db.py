#!/usr/bin/env python3
"""
Validates Lexora's offline `prepositions.db` database against `data/final_prepositions.json`.
"""

from __future__ import annotations

import argparse
import json
import sqlite3
import sys
import time
from pathlib import Path

DEFAULT_INPUT = Path("data/final_prepositions.json")
DEFAULT_DB = Path("app/src/main/assets/database/prepositions.db")


def contains_bengali(text: str) -> bool:
    return any("\u0980" <= ch <= "\u09ff" for ch in text)


def validate_prepositions_db(input_path: Path, db_path: Path) -> tuple[bool, dict]:
    errors: list[str] = []

    if not db_path.is_file():
        return False, {"errors": [f"Database not found: {db_path}"]}
    if not input_path.is_file():
        return False, {"errors": [f"Input JSON not found: {input_path}"]}

    with input_path.open("r", encoding="utf-8") as f:
        source_records = json.load(f)

    con = sqlite3.connect(str(db_path))
    try:
        integrity = con.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            errors.append(f"integrity_check failed: {integrity}")
        fk_violations = con.execute("PRAGMA foreign_key_check").fetchall()
        if fk_violations:
            errors.append(f"foreign_key_check violations: {len(fk_violations)}")

        prep_count = con.execute("SELECT COUNT(*) FROM prepositions").fetchone()[0]
        fts_count = con.execute("SELECT COUNT(*) FROM prepositions_fts").fetchone()[0]
        examples_count = con.execute("SELECT COUNT(*) FROM preposition_examples").fetchone()[0]
        similar_count = con.execute("SELECT COUNT(*) FROM preposition_similar").fetchone()[0]
        sources_count = con.execute("SELECT COUNT(*) FROM preposition_sources").fetchone()[0]

        expected_prep = len(source_records)
        expected_examples = sum(len(r.get("examples") or []) for r in source_records)
        expected_similar = sum(len(r.get("similar") or []) for r in source_records)
        expected_sources = sum(len(r.get("sources") or []) for r in source_records)

        if prep_count != expected_prep:
            errors.append(f"prepositions count mismatch: db={prep_count} json={expected_prep}")
        if fts_count != expected_prep:
            errors.append(f"prepositions_fts mismatch: fts={fts_count} expected={expected_prep}")
        if examples_count != expected_examples:
            errors.append(f"examples mismatch: db={examples_count} json={expected_examples}")
        if similar_count != expected_similar:
            errors.append(f"similar mismatch: db={similar_count} json={expected_similar}")
        if sources_count != expected_sources:
            errors.append(f"sources mismatch: db={sources_count} json={expected_sources}")

        bn_rows = con.execute("SELECT id, meaning_bn FROM prepositions").fetchall()
        invalid_bn = [r[0] for r in bn_rows if not contains_bengali(r[1]) or "\ufffd" in r[1]]
        if invalid_bn:
            errors.append(f"Invalid Bengali rows: {invalid_bn[:10]}")

        fts_ddl = con.execute(
            "SELECT sql FROM sqlite_master WHERE type='table' AND name='prepositions_fts'"
        ).fetchone()[0]
        if "M*" not in fts_ddl:
            errors.append(f"prepositions_fts missing M* category in DDL: {fts_ddl}")

        db_map = {
            r[0]: (r[1], r[2], r[3], r[4])
            for r in con.execute(
                "SELECT id, expression, prep_type, meaning_en, meaning_bn FROM prepositions"
            ).fetchall()
        }
        mismatches = 0
        for rec in source_records:
            row = db_map.get(rec["id"])
            if row != (
                rec["expression"].strip(),
                rec["type"].strip(),
                rec["meaning_en"].strip(),
                rec["meaning_bn"].strip(),
            ):
                mismatches += 1
        if mismatches:
            errors.append(f"Roundtrip mismatches against JSON: {mismatches}")

        test_queries = [
            ("exact_en", "SELECT p.expression FROM prepositions_fts f JOIN prepositions p ON p.id = f.preposition_id WHERE prepositions_fts MATCH '\"abide by\"'"),
            ("bengali_whole_token", "SELECT p.expression FROM prepositions_fts f JOIN prepositions p ON p.id = f.preposition_id WHERE prepositions_fts MATCH 'বিরত*'"),
            ("filter_phrase_prep", "SELECT expression FROM prepositions WHERE prep_type = 'phrase_preposition'"),
        ]
        benchmarks = {}
        for label, sql in test_queries:
            t0 = time.perf_counter()
            rows = con.execute(sql).fetchall()
            ms = (time.perf_counter() - t0) * 1000.0
            if not rows:
                errors.append(f"Search test returned 0 rows: {label}")
            benchmarks[label] = {"hits": len(rows), "sample": [r[0] for r in rows[:3]], "ms": round(ms, 4)}

        schema_meta = dict(con.execute("SELECT key, value FROM schema_meta").fetchall())
        type_dist = dict(
            con.execute(
                "SELECT prep_type, COUNT(*) FROM prepositions GROUP BY prep_type ORDER BY prep_type"
            ).fetchall()
        )
    finally:
        con.close()

    report = {
        "status": "PASS" if not errors else "FAIL",
        "db_path": str(db_path),
        "db_size_kb": round(db_path.stat().st_size / 1024.0, 2),
        "integrity_check": integrity,
        "schema_version": schema_meta.get("schema_version"),
        "fts_tokenizer": schema_meta.get("fts_tokenizer"),
        "counts": {
            "prepositions": prep_count,
            "prepositions_fts": fts_count,
            "examples": examples_count,
            "similar": similar_count,
            "sources": sources_count,
        },
        "type_distribution": type_dist,
        "search_benchmarks": benchmarks,
        "errors": errors,
    }
    return len(errors) == 0, report


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate Lexora prepositions SQLite database.")
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT)
    parser.add_argument("--db", type=Path, default=DEFAULT_DB)
    args = parser.parse_args()

    ok, report = validate_prepositions_db(args.input, args.db)
    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())

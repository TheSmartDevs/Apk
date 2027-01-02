#!/usr/bin/env python3
"""
Lexora Offline Expressions & Phrasal Verbs Database Validator & Benchmark Script.

Verifies SQLite integrity, exact source-to-DB parity against `data/idioms.json`
and `data/phrasal_verbs_final.json`, UTF-8 Bengali preservation, FTS5 sync with
combining marks intact, and measures real search query timings.
"""

from __future__ import annotations

import argparse
import json
import re
import sqlite3
import sys
import time
from pathlib import Path

DEFAULT_INPUT = Path("data/idioms.json")
DEFAULT_PHRASAL_VERBS = Path("data/phrasal_verbs_final.json")
DEFAULT_DB = Path("app/src/main/assets/database/lexora.db")


def contains_bengali(text: str) -> bool:
    return any("\u0980" <= ch <= "\u09ff" for ch in text)


def normalize_phrase(text: str) -> str:
    return re.sub(r"\s+", " ", text.strip().lower())


def validate_database(
    input_path: Path,
    db_path: Path,
    phrasal_verbs_path: Path | None = DEFAULT_PHRASAL_VERBS,
) -> tuple[bool, dict]:
    errors: list[str] = []

    if not db_path.is_file():
        return False, {"errors": [f"Database file not found: {db_path}"]}
    if not input_path.is_file():
        return False, {"errors": [f"Input JSON not found: {input_path}"]}

    with input_path.open("r", encoding="utf-8") as f:
        source_records = json.load(f)

    pv_groups_count = 0
    pv_unique_keys: set[str] = set()
    if phrasal_verbs_path is not None and phrasal_verbs_path.is_file():
        with phrasal_verbs_path.open("r", encoding="utf-8") as f:
            pv_records = json.load(f)
        pv_unique_keys = {
            normalize_phrase(r["phrasal_verb"])
            for r in pv_records
            if (r.get("phrasal_verb") or "").strip()
        }
        pv_groups_count = len(pv_unique_keys)

    base_norm_keys = {normalize_phrase(r["phrase"]) for r in source_records}
    expected_new_pv = len(pv_unique_keys - base_norm_keys)
    expected_entries = len(source_records) + expected_new_pv

    con = sqlite3.connect(str(db_path))
    try:
        integrity = con.execute("PRAGMA integrity_check").fetchone()[0]
        if integrity != "ok":
            errors.append(f"integrity_check failed: {integrity}")
        fk_violations = con.execute("PRAGMA foreign_key_check").fetchall()
        if fk_violations:
            errors.append(f"foreign_key_check violations: {len(fk_violations)}")

        entries_count = con.execute("SELECT COUNT(*) FROM entries").fetchone()[0]
        fts_count = con.execute("SELECT COUNT(*) FROM entries_fts").fetchone()[0]
        examples_count = con.execute("SELECT COUNT(*) FROM entry_examples").fetchone()[0]
        relations_count = con.execute("SELECT COUNT(*) FROM entry_relations").fetchone()[0]
        meanings_count = con.execute("SELECT COUNT(*) FROM entry_meanings").fetchone()[0]
        senses_count = con.execute("SELECT COUNT(*) FROM entry_senses").fetchone()[0]
        sources_count = con.execute("SELECT COUNT(*) FROM sources").fetchone()[0]
        entry_sources_count = con.execute("SELECT COUNT(*) FROM entry_sources").fetchone()[0]
        pdf_meta_count = con.execute(
            "SELECT COUNT(*) FROM entry_metadata WHERE meta_key='pdf_numbers'"
        ).fetchone()[0]

        expected_pdf_meta = sum(1 for r in source_records if r.get("pdf_numbers"))

        if entries_count != expected_entries:
            errors.append(f"entries count mismatch: db={entries_count} expected={expected_entries}")
        if fts_count != expected_entries:
            errors.append(f"entries_fts count mismatch: fts={fts_count} expected={expected_entries}")
        if pdf_meta_count != expected_pdf_meta:
            errors.append(f"pdf_numbers metadata mismatch: db={pdf_meta_count} json={expected_pdf_meta}")

        # Duplicate normalized keys check
        dup_norm = con.execute(
            """
            SELECT normalized_key, COUNT(*) c
            FROM entries
            GROUP BY normalized_key
            HAVING c > 1
            """
        ).fetchall()
        if dup_norm:
            errors.append(f"Duplicate normalized headwords: {dup_norm[:5]}")

        empty_required = con.execute(
            """
            SELECT COUNT(*) FROM entries
            WHERE TRIM(headword) = '' OR TRIM(meaning_en) = '' OR TRIM(meaning_bn) = ''
            """
        ).fetchone()[0]
        if empty_required:
            errors.append(f"Entries with empty required fields: {empty_required}")

        # Bengali Unicode integrity across entries and entry_senses
        bn_rows = con.execute("SELECT id, meaning_bn FROM entries").fetchall()
        invalid_bn = [r[0] for r in bn_rows if not contains_bengali(r[1]) or "\ufffd" in r[1]]
        if invalid_bn:
            errors.append(f"Entries with missing/corrupt Bengali text: {invalid_bn[:10]}")

        sense_invalid_bn = [
            r[0]
            for r in con.execute("SELECT id, meaning_bn FROM entry_senses").fetchall()
            if not contains_bengali(r[1]) or "\ufffd" in r[1]
        ]
        if sense_invalid_bn:
            errors.append(f"Senses with missing/corrupt Bengali text: {sense_invalid_bn[:10]}")

        # Exact preservation of all 932 base entries
        db_map = {
            row[0]: (row[1], row[2], row[3], row[4])
            for row in con.execute(
                "SELECT id, headword, entry_type, meaning_en, meaning_bn FROM entries WHERE id <= 1000"
            ).fetchall()
        }
        mismatches = 0
        for rec in source_records:
            rid = rec["id"]
            if rid not in db_map:
                mismatches += 1
                continue
            hw, et, m_en, m_bn = db_map[rid]
            if (
                hw != rec["phrase"].strip()
                or et != rec["type"].strip()
                or m_en != rec["meaning_en"].strip()
                or m_bn != rec["meaning_bn"].strip()
            ):
                mismatches += 1
        if mismatches:
            errors.append(f"Base 932 roundtrip field mismatches against JSON: {mismatches}")

        # Verify FTS5 tokenizer preserves Bengali combining marks (M*)
        fts_ddl = con.execute(
            "SELECT sql FROM sqlite_master WHERE type='table' AND name='entries_fts'"
        ).fetchone()[0]
        if "M*" not in fts_ddl:
            errors.append(f"entries_fts missing Bengali combining mark category M* in DDL: {fts_ddl}")

        # Future-ready empty tables must have 0 fake rows
        affix_count = con.execute("SELECT COUNT(*) FROM word_affixes").fetchone()[0]
        prep_count = con.execute("SELECT COUNT(*) FROM preposition_rules").fetchone()[0]
        if affix_count != 0 or prep_count != 0:
            errors.append(
                f"Future-ready tables unexpectedly populated: affixes={affix_count}, preps={prep_count}"
            )

        # Real FTS5 & LIKE search smoke tests
        test_queries = [
            ("exact_en_phrase", "SELECT e.headword FROM entries_fts f JOIN entries e ON e.id = f.entry_id WHERE entries_fts MATCH '\"rank and file\"'"),
            ("prefix_en", "SELECT e.headword FROM entries_fts f JOIN entries e ON e.id = f.entry_id WHERE entries_fts MATCH 'break*'"),
            ("meaning_en", "SELECT e.headword FROM entries_fts f JOIN entries e ON e.id = f.entry_id WHERE entries_fts MATCH 'enmity'"),
            ("prefix_bn", "SELECT e.headword FROM entries_fts f JOIN entries e ON e.id = f.entry_id WHERE entries_fts MATCH 'সাধারণ*'"),
            ("meaning_bn", "SELECT e.headword FROM entries_fts f JOIN entries e ON e.id = f.entry_id WHERE entries_fts MATCH 'শত্রুতা'"),
            ("phrasal_verb_merged", "SELECT e.headword FROM entries e WHERE e.normalized_key = 'get in' AND e.entry_type = 'phrasal_verb'"),
            ("filter_type_proverb", "SELECT headword FROM entries WHERE entry_type = 'proverb' ORDER BY headword COLLATE NOCASE"),
        ]

        search_results = {}
        iterations = 10
        for label, sql in test_queries:
            rows = con.execute(sql).fetchall()
            t0 = time.perf_counter()
            for _ in range(iterations):
                con.execute(sql).fetchall()
            avg_ms = ((time.perf_counter() - t0) * 1000.0) / iterations
            if not rows:
                errors.append(f"Search smoke test returned 0 rows: {label}")
            search_results[label] = {
                "hits": len(rows),
                "sample": [r[0] for r in rows[:3]],
                "avg_ms": round(avg_ms, 4),
            }

        schema_meta = dict(con.execute("SELECT key, value FROM schema_meta").fetchall())
        type_dist = dict(
            con.execute(
                "SELECT entry_type, COUNT(*) FROM entries GROUP BY entry_type ORDER BY entry_type"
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
        "pv_unique_source_headwords": pv_groups_count,
        "counts": {
            "entries": entries_count,
            "entries_fts": fts_count,
            "entry_senses": senses_count,
            "entry_meanings": meanings_count,
            "entry_examples": examples_count,
            "entry_relations": relations_count,
            "sources": sources_count,
            "entry_sources": entry_sources_count,
            "pdf_metadata": pdf_meta_count,
            "word_affixes_empty": affix_count,
            "preposition_rules_empty": prep_count,
        },
        "type_distribution": type_dist,
        "bengali_valid_rows": entries_count - len(invalid_bn),
        "search_benchmarks": search_results,
        "errors": errors,
    }
    return len(errors) == 0, report


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate Lexora SQLite database.")
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT)
    parser.add_argument("--phrasal-verbs", type=Path, default=DEFAULT_PHRASAL_VERBS)
    parser.add_argument("--db", type=Path, default=DEFAULT_DB)
    args = parser.parse_args()

    ok, report = validate_database(args.input, args.db, args.phrasal_verbs)
    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())

#!/usr/bin/env python3
"""
Lexora Offline Expressions & Phrasal Verbs Database Builder (Schema v2).

Builds `app/src/main/assets/database/lexora.db` deterministically from:
  1. `data/idioms.json` (932 base idioms, phrasal verbs, proverbs, phrases — IDs 1..932 preserved 100%)
  2. `data/phrasal_verbs_final.json` (3,217 phrasal verb records across 2,208 normalized headwords)

Guarantees:
- Zero fabricated records.
- Every original ID (1..932) and primary field in `data/idioms.json` is preserved untouched.
- Deduplicates internal duplicate senses inside `phrasal_verbs_final.json` (case-only / identical pairs).
- Merges complementary senses, examples, similar verbs, and page metadata onto overlapping entries.
- Inserts all new unique phrasal verb headwords cleanly starting at ID 1001.
- Uses Bengali-safe FTS5 tokenizer: `unicode61 remove_diacritics 0 categories 'L* N* Co M*'`.
- Emits `tools/phrasal_verbs_import_report.json` summarizing exact merge statistics.

Usage:
    python3 tools/build_database.py
    python3 tools/build_database.py --input data/idioms.json --phrasal-verbs data/phrasal_verbs_final.json --output app/src/main/assets/database/lexora.db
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

SCHEMA_VERSION = 2
APP_NAME = "Lexora"
FTS_TOKENIZER = "unicode61 remove_diacritics 0 categories 'L* N* Co M*'"
DEFAULT_INPUT = Path("data/idioms.json")
DEFAULT_PHRASAL_VERBS = Path("data/phrasal_verbs_final.json")
DEFAULT_OUTPUT = Path("app/src/main/assets/database/lexora.db")
DEFAULT_REPORT = Path("tools/phrasal_verbs_import_report.json")
NEW_PV_START_ID = 1001

SCHEMA_SQL = f"""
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

-- Core dictionary entries table (idioms, phrases, phrasal_verbs, proverbs)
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

-- Paired multi-sense definitions & examples (preserves numbered senses for enriched phrasal verbs)
CREATE TABLE entry_senses (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    entry_id    INTEGER NOT NULL REFERENCES entries(id) ON DELETE CASCADE,
    sense_order INTEGER NOT NULL DEFAULT 0,
    meaning_en  TEXT NOT NULL,
    meaning_bn  TEXT NOT NULL,
    example     TEXT,
    page        INTEGER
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

-- Similar / related expressions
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

-- Original optional reference metadata (e.g. pdf_numbers, pv_ids, pv_pages)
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
CREATE INDEX idx_entry_senses_entry     ON entry_senses(entry_id, sense_order);
CREATE INDEX idx_entry_meanings_entry   ON entry_meanings(entry_id, sort_order);
CREATE INDEX idx_entry_examples_entry   ON entry_examples(entry_id, sort_order);
CREATE INDEX idx_entry_relations_entry  ON entry_relations(entry_id, relation_type, sort_order);
CREATE INDEX idx_entry_sources_source   ON entry_sources(source_id);

-- Standalone FTS5 full-text search index (preserves Bengali combining vowel marks via M*)
CREATE VIRTUAL TABLE entries_fts USING fts5(
    entry_id UNINDEXED,
    headword,
    entry_type UNINDEXED,
    meaning_en,
    meaning_bn,
    other_meanings,
    examples,
    related,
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


def load_json_list(path: Path, label: str) -> list[dict]:
    if not path.is_file():
        raise FileNotFoundError(f"{label} JSON not found: {path}")
    with path.open("r", encoding="utf-8") as f:
        data = json.load(f)
    if not isinstance(data, list) or not data:
        raise ValueError(f"{label} JSON must be a non-empty list of entry objects.")
    return data


def group_phrasal_verbs(pv_records: list[dict]) -> tuple[dict[str, dict], int]:
    """
    Groups phrasal verb records by normalized headword, preserving source order and
    deduplicating exact identical (definition, bangla_meaning) senses within each headword.
    """
    grouped: dict[str, dict] = {}
    internal_dups = 0

    for idx, rec in enumerate(pv_records, start=1):
        pv_id = rec.get("id")
        if not isinstance(pv_id, int):
            raise ValueError(f"Phrasal verb record #{idx} has invalid integer id: {pv_id!r}")
        headword = (rec.get("phrasal_verb") or "").strip()
        definition = (rec.get("definition") or "").strip()
        bangla = (rec.get("bangla_meaning") or "").strip()
        example = (rec.get("example") or "").strip()
        page = rec.get("page") if isinstance(rec.get("page"), int) else None
        similar_verbs = [
            str(s).strip()
            for s in (rec.get("similar_verbs") or [])
            if str(s).strip()
        ]

        if not headword or not definition or not bangla:
            raise ValueError(f"Phrasal verb id={pv_id} is missing required field(s).")

        norm = normalize_phrase(headword)
        bucket = grouped.get(norm)
        if bucket is None:
            bucket = {
                "headword": headword,
                "normalized_key": norm,
                "senses": [],
                "sense_keys": set(),
                "pv_ids": [],
                "pages": [],
                "similar_verbs": [],
                "similar_keys": set(),
            }
            grouped[norm] = bucket

        bucket["pv_ids"].append(pv_id)
        if page is not None and page not in bucket["pages"]:
            bucket["pages"].append(page)

        for sv in similar_verbs:
            sv_norm = normalize_phrase(sv)
            if sv_norm and sv_norm != norm and sv_norm not in bucket["similar_keys"]:
                bucket["similar_keys"].add(sv_norm)
                bucket["similar_verbs"].append(sv)

        sense_key = (normalize_phrase(definition), normalize_phrase(bangla))
        if sense_key in bucket["sense_keys"]:
            internal_dups += 1
            # Merge example if existing identical sense lacks one
            if example:
                for existing_sense in bucket["senses"]:
                    if existing_sense["sense_key"] == sense_key and not existing_sense["example"]:
                        existing_sense["example"] = example
                        break
            continue

        bucket["sense_keys"].add(sense_key)
        bucket["senses"].append(
            {
                "sense_key": sense_key,
                "meaning_en": definition,
                "meaning_bn": bangla,
                "example": example or None,
                "page": page,
            }
        )

    return grouped, internal_dups


def build_database(
    input_path: Path,
    output_path: Path,
    phrasal_verbs_path: Path | None = None,
    report_path: Path | None = None,
) -> dict:
    started = time.perf_counter()
    idiom_records = load_json_list(input_path, "Idioms")
    source_hash = sha256_file(input_path)
    built_at = datetime.now(timezone.utc).replace(microsecond=0).isoformat()

    pv_records: list[dict] = []
    pv_hash: str | None = None
    pv_groups: dict[str, dict] = {}
    pv_internal_dups = 0
    if phrasal_verbs_path is not None and phrasal_verbs_path.is_file():
        pv_records = load_json_list(phrasal_verbs_path, "Phrasal verbs")
        pv_hash = sha256_file(phrasal_verbs_path)
        pv_groups, pv_internal_dups = group_phrasal_verbs(pv_records)

    output_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = output_path.with_suffix(".db.tmp")
    if tmp_path.exists():
        tmp_path.unlink()

    con = sqlite3.connect(str(tmp_path))
    try:
        con.executescript(SCHEMA_SQL)
        con.execute("BEGIN")

        source_ids: dict[str, int] = {}

        def get_or_create_source(name: str, permission: str = "permission", notes: str | None = None) -> int:
            if name not in source_ids:
                cur = con.execute(
                    "INSERT INTO sources (name, permission, notes) VALUES (?, ?, ?)",
                    (name, permission, notes),
                )
                source_ids[name] = int(cur.lastrowid)
            return source_ids[name]

        seen_ids: set[int] = set()
        seen_norm_keys: set[str] = set()
        type_counts: dict[str, int] = defaultdict(int)
        meanings_count = 0
        examples_count = 0
        relations_count = 0
        senses_count = 0
        pdf_meta_count = 0
        matched_existing_entries = 0
        matched_existing_breakdown: dict[str, int] = defaultdict(int)
        senses_added_to_existing = 0

        # Step 1: Insert all 932 original base entries (preserving exact IDs 1..932 & primary text)
        for idx, rec in enumerate(idiom_records, start=1):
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
                raise ValueError(f"Record id={entry_id} is missing required field(s).")

            norm_key = normalize_phrase(phrase)
            seen_norm_keys.add(norm_key)
            letter = first_alpha_bucket(phrase)
            type_counts[entry_type] += 1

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
            other_meanings_keys = {normalize_phrase(m) for m in other_meanings}
            other_meanings_keys.add(normalize_phrase(meaning_en))

            for order, m_text in enumerate(other_meanings):
                con.execute(
                    "INSERT INTO entry_meanings (entry_id, meaning_text, language, sort_order) VALUES (?, ?, 'en', ?)",
                    (entry_id, m_text, order),
                )
                meanings_count += 1

            examples = [
                str(ex).strip()
                for ex in (rec.get("examples") or [])
                if str(ex).strip()
            ]
            example_keys = {normalize_phrase(ex) for ex in examples}
            for order, ex_text in enumerate(examples):
                con.execute(
                    "INSERT INTO entry_examples (entry_id, sentence, translation, sort_order) VALUES (?, ?, NULL, ?)",
                    (entry_id, ex_text, order),
                )
                examples_count += 1

            similar_texts: list[str] = []
            similar_keys: set[str] = set()
            for order, sim in enumerate(rec.get("similar") or []):
                sim_text = (
                    sim.get("phrase", "") if isinstance(sim, dict) else str(sim)
                ).strip()
                if not sim_text:
                    continue
                similar_texts.append(sim_text)
                similar_keys.add(normalize_phrase(sim_text))
                con.execute(
                    "INSERT INTO entry_relations (entry_id, relation_type, related_text, sort_order) VALUES (?, 'similar', ?, ?)",
                    (entry_id, sim_text, order),
                )
                relations_count += 1

            for src_name in rec.get("sources") or []:
                src_clean = str(src_name).strip()
                if not src_clean:
                    continue
                sid = get_or_create_source(src_clean)
                con.execute(
                    "INSERT OR IGNORE INTO entry_sources (entry_id, source_id) VALUES (?, ?)",
                    (entry_id, sid),
                )

            pdf_numbers = rec.get("pdf_numbers")
            if pdf_numbers:
                con.execute(
                    "INSERT INTO entry_metadata (entry_id, meta_key, meta_value) VALUES (?, ?, ?)",
                    (entry_id, "pdf_numbers", json.dumps(pdf_numbers)),
                )
                pdf_meta_count += 1

            # Merge complementary phrasal verb data if this headword overlaps phrasal_verbs_final.json
            fts_extra_bn: list[str] = []
            fts_extra_en: list[str] = list(other_meanings)
            fts_extra_ex: list[str] = list(examples)
            fts_extra_rel: list[str] = list(similar_texts)

            pv_bucket = pv_groups.get(norm_key)
            if pv_bucket is not None:
                matched_existing_entries += 1
                matched_existing_breakdown[entry_type] += 1
                primary_key = (normalize_phrase(meaning_en), normalize_phrase(meaning_bn))
                next_sense_order = 1
                next_meaning_order = len(other_meanings)
                next_ex_order = len(examples)
                next_rel_order = len(similar_texts)

                for sense in pv_bucket["senses"]:
                    if sense["sense_key"] != primary_key:
                        con.execute(
                            """
                            INSERT INTO entry_senses (entry_id, sense_order, meaning_en, meaning_bn, example, page)
                            VALUES (?, ?, ?, ?, ?, ?)
                            """,
                            (
                                entry_id,
                                next_sense_order,
                                sense["meaning_en"],
                                sense["meaning_bn"],
                                sense["example"],
                                sense["page"],
                            ),
                        )
                        next_sense_order += 1
                        senses_count += 1
                        senses_added_to_existing += 1
                        fts_extra_bn.append(sense["meaning_bn"])
                        en_norm = normalize_phrase(sense["meaning_en"])
                        if en_norm not in other_meanings_keys:
                            other_meanings_keys.add(en_norm)
                            con.execute(
                                "INSERT INTO entry_meanings (entry_id, meaning_text, language, sort_order) VALUES (?, ?, 'en', ?)",
                                (entry_id, sense["meaning_en"], next_meaning_order),
                            )
                            next_meaning_order += 1
                            meanings_count += 1
                            fts_extra_en.append(sense["meaning_en"])

                    ex_text = sense["example"]
                    if ex_text and normalize_phrase(ex_text) not in example_keys:
                        example_keys.add(normalize_phrase(ex_text))
                        con.execute(
                            "INSERT INTO entry_examples (entry_id, sentence, translation, sort_order) VALUES (?, ?, NULL, ?)",
                            (entry_id, ex_text, next_ex_order),
                        )
                        next_ex_order += 1
                        examples_count += 1
                        fts_extra_ex.append(ex_text)

                for sv in pv_bucket["similar_verbs"]:
                    sv_norm = normalize_phrase(sv)
                    if sv_norm not in similar_keys:
                        similar_keys.add(sv_norm)
                        con.execute(
                            "INSERT INTO entry_relations (entry_id, relation_type, related_text, sort_order) VALUES (?, 'similar', ?, ?)",
                            (entry_id, sv, next_rel_order),
                        )
                        next_rel_order += 1
                        relations_count += 1
                        fts_extra_rel.append(sv)

                pv_sid = get_or_create_source("Lexora Phrasal Verbs Dataset", "bundled")
                con.execute(
                    "INSERT OR IGNORE INTO entry_sources (entry_id, source_id) VALUES (?, ?)",
                    (entry_id, pv_sid),
                )
                if pv_bucket["pages"]:
                    con.execute(
                        "INSERT INTO entry_metadata (entry_id, meta_key, meta_value) VALUES (?, ?, ?)",
                        (entry_id, "pv_pages", json.dumps(pv_bucket["pages"])),
                    )

            combined_bn = " | ".join([meaning_bn] + fts_extra_bn) if fts_extra_bn else meaning_bn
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
                    combined_bn,
                    " | ".join(fts_extra_en),
                    " | ".join(fts_extra_ex),
                    " | ".join(fts_extra_rel),
                ),
            )

        # Step 2: Insert all brand-new unique phrasal verbs starting at NEW_PV_START_ID
        new_pv_inserted = 0
        next_entry_id = max(NEW_PV_START_ID, (max(seen_ids) + 1) if seen_ids else NEW_PV_START_ID)

        if pv_groups:
            pv_sid = get_or_create_source("Lexora Phrasal Verbs Dataset", "bundled")
            for norm_key, bucket in pv_groups.items():
                if norm_key in seen_norm_keys:
                    continue
                seen_norm_keys.add(norm_key)

                entry_id = next_entry_id
                next_entry_id += 1
                new_pv_inserted += 1
                type_counts["phrasal_verb"] += 1

                headword = bucket["headword"]
                letter = first_alpha_bucket(headword)
                first_sense = bucket["senses"][0]
                primary_en = first_sense["meaning_en"]
                primary_bn = first_sense["meaning_bn"]

                con.execute(
                    """
                    INSERT INTO entries (
                        id, headword, normalized_key, entry_type, part_of_speech,
                        meaning_en, meaning_bn, pronunciation, difficulty,
                        review_status, is_featured, first_letter, created_at
                    ) VALUES (?, ?, ?, 'phrasal_verb', NULL, ?, ?, NULL, NULL, 'unreviewed', 0, ?, ?)
                    """,
                    (entry_id, headword, norm_key, primary_en, primary_bn, letter, built_at),
                )

                # Store ALL structured senses in entry_senses for faithful multi-sense rendering
                all_sense_en: list[str] = []
                all_sense_bn: list[str] = []
                all_examples: list[str] = []
                seen_ex_norm: set[str] = set()
                seen_other_en_norm: set[str] = {normalize_phrase(primary_en)}
                other_en_order = 0

                for sense_order, sense in enumerate(bucket["senses"]):
                    con.execute(
                        """
                        INSERT INTO entry_senses (entry_id, sense_order, meaning_en, meaning_bn, example, page)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                        (
                            entry_id,
                            sense_order,
                            sense["meaning_en"],
                            sense["meaning_bn"],
                            sense["example"],
                            sense["page"],
                        ),
                    )
                    senses_count += 1
                    all_sense_bn.append(sense["meaning_bn"])

                    en_norm = normalize_phrase(sense["meaning_en"])
                    if sense_order > 0 and en_norm not in seen_other_en_norm:
                        seen_other_en_norm.add(en_norm)
                        con.execute(
                            "INSERT INTO entry_meanings (entry_id, meaning_text, language, sort_order) VALUES (?, ?, 'en', ?)",
                            (entry_id, sense["meaning_en"], other_en_order),
                        )
                        other_en_order += 1
                        meanings_count += 1
                        all_sense_en.append(sense["meaning_en"])

                    ex_text = sense["example"]
                    if ex_text and normalize_phrase(ex_text) not in seen_ex_norm:
                        seen_ex_norm.add(normalize_phrase(ex_text))
                        con.execute(
                            "INSERT INTO entry_examples (entry_id, sentence, translation, sort_order) VALUES (?, ?, NULL, ?)",
                            (entry_id, ex_text, len(all_examples)),
                        )
                        all_examples.append(ex_text)
                        examples_count += 1

                for rel_order, sv in enumerate(bucket["similar_verbs"]):
                    con.execute(
                        "INSERT INTO entry_relations (entry_id, relation_type, related_text, sort_order) VALUES (?, 'similar', ?, ?)",
                        (entry_id, sv, rel_order),
                    )
                    relations_count += 1

                con.execute(
                    "INSERT OR IGNORE INTO entry_sources (entry_id, source_id) VALUES (?, ?)",
                    (entry_id, pv_sid),
                )
                if bucket["pages"]:
                    con.execute(
                        "INSERT INTO entry_metadata (entry_id, meta_key, meta_value) VALUES (?, ?, ?)",
                        (entry_id, "pv_pages", json.dumps(bucket["pages"])),
                    )

                con.execute(
                    """
                    INSERT INTO entries_fts (
                        entry_id, headword, entry_type, meaning_en, meaning_bn,
                        other_meanings, examples, related
                    ) VALUES (?, ?, 'phrasal_verb', ?, ?, ?, ?, ?)
                    """,
                    (
                        entry_id,
                        headword,
                        primary_en,
                        " | ".join(dict.fromkeys(all_sense_bn)),
                        " | ".join(all_sense_en),
                        " | ".join(all_examples),
                        " | ".join(bucket["similar_verbs"]),
                    ),
                )

        total_entries = len(idiom_records) + new_pv_inserted
        meta_rows = [
            ("schema_version", str(SCHEMA_VERSION)),
            ("app_name", APP_NAME),
            ("dataset_scope", "idioms_and_phrasal_verbs_v2"),
            ("built_at_utc", built_at),
            ("source_file", input_path.name),
            ("source_sha256", source_hash),
            ("phrasal_verbs_source_file", phrasal_verbs_path.name if pv_hash else ""),
            ("phrasal_verbs_source_sha256", pv_hash or ""),
            ("record_count", str(total_entries)),
            ("base_entries_count", str(len(idiom_records))),
            ("new_phrasal_verbs_count", str(new_pv_inserted)),
            ("fts_tokenizer", FTS_TOKENIZER),
        ]
        con.executemany(
            "INSERT INTO schema_meta (key, value) VALUES (?, ?)", meta_rows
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

    os.replace(tmp_path, output_path)
    elapsed_ms = (time.perf_counter() - started) * 1000.0
    size_bytes = output_path.stat().st_size

    report = {
        "schema_version": SCHEMA_VERSION,
        "output_path": str(output_path),
        "size_bytes": size_bytes,
        "size_kb": round(size_bytes / 1024.0, 2),
        "base_entries_preserved": len(idiom_records),
        "phrasal_verbs_raw_rows": len(pv_records),
        "phrasal_verbs_internal_duplicates_merged": pv_internal_dups,
        "phrasal_verbs_unique_headwords": len(pv_groups),
        "matched_existing_entries": matched_existing_entries,
        "matched_existing_breakdown": dict(matched_existing_breakdown),
        "senses_added_to_existing": senses_added_to_existing,
        "new_phrasal_verbs_inserted": new_pv_inserted,
        "total_entries": total_entries,
        "type_counts": dict(type_counts),
        "entry_senses": senses_count,
        "other_meanings": meanings_count,
        "examples": examples_count,
        "relations": relations_count,
        "sources": len(source_ids),
        "pdf_metadata_rows": pdf_meta_count,
        "fts_tokenizer": FTS_TOKENIZER,
        "build_time_ms": round(elapsed_ms, 2),
        "source_sha256": source_hash,
        "phrasal_verbs_sha256": pv_hash,
    }

    if report_path is not None:
        report_path.parent.mkdir(parents=True, exist_ok=True)
        with report_path.open("w", encoding="utf-8") as rf:
            json.dump(report, rf, indent=2, ensure_ascii=False)

    return report


def main() -> int:
    parser = argparse.ArgumentParser(description="Build Lexora offline SQLite database.")
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT)
    parser.add_argument("--phrasal-verbs", type=Path, default=DEFAULT_PHRASAL_VERBS)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    parser.add_argument("--report", type=Path, default=DEFAULT_REPORT)
    args = parser.parse_args()

    try:
        report = build_database(
            input_path=args.input,
            output_path=args.output,
            phrasal_verbs_path=args.phrasal_verbs,
            report_path=args.report,
        )
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

#!/usr/bin/env python3
"""
Packs Lexora's `dictionary.db` into `dictionary.db.xz` without losing any word,
meaning, or database record:

1. Copies `app/src/main/assets/database/dictionary.db` to a temporary directory.
2. Rebuild-checks EVERY `words_fts` row against `words.raw_json` using
   `extract_fts_fields_from_raw` from `tools/rebuild_dictionary_fts5.py`.
   Fails immediately if any row differs or counts do not match.
3. Drops `words_fts` and all manually created indexes (`sqlite_master.sql IS NOT NULL`),
   then runs `VACUUM`.
4. Compresses the slimmed SQLite file to `dictionary.db.xz` using LZMA2 preset 9
   with a 16 MiB dictionary size.
5. Removes the raw `dictionary.db` from assets only after verification succeeds.

Usage:
    python3 tools/slim_dictionary.py
    python3 tools/slim_dictionary.py --input app/src/main/assets/database/dictionary.db
"""

from __future__ import annotations

import argparse
import json
import lzma
import os
import shutil
import sqlite3
import sys
import tempfile
import time
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
if str(SCRIPT_DIR) not in sys.path:
    sys.path.insert(0, str(SCRIPT_DIR))

from rebuild_dictionary_fts5 import TARGET_TOKENIZER, extract_fts_fields_from_raw  # noqa: E402

DEFAULT_INPUT = Path("app/src/main/assets/database/dictionary.db")
DICT_SIZE_BYTES = 16 * 1024 * 1024  # 16 MiB
COPY_CHUNK_BYTES = 1024 * 1024


def verify_words_fts(con: sqlite3.Connection) -> int:
    words_count = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
    fts_count = con.execute("SELECT COUNT(*) FROM words_fts").fetchone()[0]
    if words_count != fts_count:
        raise AssertionError(
            f"Row count mismatch before slimming: words={words_count}, words_fts={fts_count}"
        )

    ddl_row = con.execute(
        "SELECT sql FROM sqlite_master WHERE type='table' AND name='words_fts'"
    ).fetchone()
    if ddl_row is None or not ddl_row[0]:
        raise AssertionError("words_fts table is missing from dictionary.db")
    if TARGET_TOKENIZER not in ddl_row[0]:
        raise AssertionError(
            f"words_fts tokenizer mismatch: expected {TARGET_TOKENIZER!r} in DDL {ddl_row[0]!r}"
        )

    words_cur = con.cursor()
    fts_cur = con.cursor()
    words_cur.execute("SELECT id, word, raw_json FROM words ORDER BY id")
    fts_cur.execute(
        """
        SELECT word_id, word, bangla_meanings, english_definitions, synonyms, antonyms
        FROM words_fts
        ORDER BY word_id
        """
    )

    checked = 0
    batch_size = 5000
    while True:
        w_rows = words_cur.fetchmany(batch_size)
        f_rows = fts_cur.fetchmany(batch_size)
        if len(w_rows) != len(f_rows):
            raise AssertionError(
                f"Batch length mismatch at offset {checked}: words={len(w_rows)}, fts={len(f_rows)}"
            )
        if not w_rows:
            break

        for (wid, wcol, raw_json), f_row in zip(w_rows, f_rows):
            expected = extract_fts_fields_from_raw(wid, wcol, raw_json)
            actual = (
                int(f_row[0]),
                f_row[1],
                f_row[2],
                f_row[3],
                f_row[4],
                f_row[5],
            )
            if actual != expected:
                raise AssertionError(
                    f"words_fts mismatch at word_id={wid} (word={wcol!r}):\n"
                    f"  actual:   {actual!r}\n"
                    f"  expected: {expected!r}"
                )
            checked += 1

        if checked % 50000 == 0:
            print(f"      Verified {checked:,} / {words_count:,} words_fts rows...")

    if checked != words_count:
        raise AssertionError(f"Verified count mismatch: checked={checked}, words={words_count}")
    return checked


def slim_and_pack(
    input_db: Path,
    output_xz: Path | None = None,
    delete_input: bool = True,
) -> dict:
    if not input_db.is_file():
        raise FileNotFoundError(f"Input database not found: {input_db}")

    out_path = output_xz if output_xz is not None else input_db.with_name(f"{input_db.name}.xz")
    out_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_out = out_path.with_name(f"{out_path.name}.tmp")

    started = time.perf_counter()
    original_bytes = input_db.stat().st_size

    with tempfile.TemporaryDirectory(prefix="lexora_slim_") as tmp_dir:
        work_db = Path(tmp_dir) / "dictionary.db"
        print(f"[1/4] Copying {input_db} ({original_bytes / (1024 * 1024):.2f} MiB) to temp workspace...")
        shutil.copy2(input_db, work_db)

        con = sqlite3.connect(str(work_db))
        con.isolation_level = None
        try:
            print("[2/4] Rebuild-checking every words_fts row against words.raw_json...")
            verified_rows = verify_words_fts(con)
            print(f"      All {verified_rows:,} words_fts rows match extract_fts_fields_from_raw exactly.")

            manual_indexes = [
                row[0]
                for row in con.execute(
                    "SELECT name FROM sqlite_master WHERE type='index' AND sql IS NOT NULL ORDER BY name"
                ).fetchall()
            ]
            print(f"[3/4] Dropping words_fts and {len(manual_indexes)} manual index(es): {manual_indexes}")
            con.execute("DROP TABLE IF EXISTS words_fts")
            for idx_name in manual_indexes:
                escaped = idx_name.replace('"', '""')
                con.execute(f'DROP INDEX IF EXISTS "{escaped}"')

            print("      Running VACUUM...")
            con.execute("VACUUM")

            integrity = con.execute("PRAGMA integrity_check").fetchone()[0]
            if integrity != "ok":
                raise RuntimeError(f"PRAGMA integrity_check failed after slimming: {integrity}")

            after_words = con.execute("SELECT COUNT(*) FROM words").fetchone()[0]
            if after_words != verified_rows:
                raise AssertionError(
                    f"Word count changed after slimming: before={verified_rows}, after={after_words}"
                )
        finally:
            con.close()

        slimmed_bytes = work_db.stat().st_size
        print(
            f"[4/4] Compressing slimmed DB ({slimmed_bytes / (1024 * 1024):.2f} MiB) -> {out_path} "
            f"(LZMA2 preset 9, 16 MiB dict)..."
        )

        filters = [
            {
                "id": lzma.FILTER_LZMA2,
                "preset": 9,
                "dict_size": DICT_SIZE_BYTES,
            }
        ]
        try:
            with work_db.open("rb") as src, lzma.open(
                tmp_out,
                "wb",
                format=lzma.FORMAT_XZ,
                check=lzma.CHECK_CRC64,
                filters=filters,
            ) as dst:
                while True:
                    chunk = src.read(COPY_CHUNK_BYTES)
                    if not chunk:
                        break
                    dst.write(chunk)

            # Verify XZ integrity by checking uncompressed stream length
            decompressed_bytes = 0
            with lzma.open(tmp_out, "rb", format=lzma.FORMAT_XZ) as verify_in:
                while True:
                    chunk = verify_in.read(COPY_CHUNK_BYTES)
                    if not chunk:
                        break
                    decompressed_bytes += len(chunk)

            if decompressed_bytes != slimmed_bytes:
                raise RuntimeError(
                    f"XZ verification size mismatch: expected={slimmed_bytes}, got={decompressed_bytes}"
                )

            os.replace(tmp_out, out_path)
        except Exception:
            if tmp_out.exists():
                tmp_out.unlink()
            raise

    compressed_bytes = out_path.stat().st_size
    if delete_input:
        input_db.unlink()
        print(f"      Removed raw {input_db}")

    elapsed_s = time.perf_counter() - started
    return {
        "status": "OK",
        "input_db": str(input_db),
        "input_deleted": delete_input,
        "output_xz": str(out_path),
        "verified_rows": verified_rows,
        "dropped_indexes": manual_indexes,
        "original_bytes": original_bytes,
        "original_mib": round(original_bytes / (1024 * 1024), 2),
        "slimmed_bytes": slimmed_bytes,
        "slimmed_mib": round(slimmed_bytes / (1024 * 1024), 2),
        "compressed_bytes": compressed_bytes,
        "compressed_mib": round(compressed_bytes / (1024 * 1024), 2),
        "elapsed_seconds": round(elapsed_s, 2),
    }


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Verify words_fts, drop FTS5/manual indexes, VACUUM, and LZMA2-compress dictionary.db."
    )
    parser.add_argument("--input", type=Path, default=DEFAULT_INPUT)
    parser.add_argument("--output", type=Path, default=None)
    parser.add_argument(
        "--keep-input",
        action="store_true",
        help="Keep the raw input dictionary.db instead of deleting it.",
    )
    args = parser.parse_args()

    try:
        report = slim_and_pack(
            input_db=args.input,
            output_xz=args.output,
            delete_input=not args.keep_input,
        )
    except Exception as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 1

    print(json.dumps(report, indent=2, ensure_ascii=False))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

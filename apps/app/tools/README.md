# tools

## Overview
Standalone Python verification and diagnostic utilities for inspecting built Android APKs and validating Room database migrations offline.

## Interface
- `apk_auth_scan.py`: `REQUIRED_CLASSES`, `OPTIONAL_CLASSES`, `EXPECTED_MARKERS`, `FORBIDDEN_MARKERS`, `INFORMATIONAL_MARKERS`, `main()` — scans `.dex` entries inside an `.apk` archive and reports occurrence counts for M11 auth classes, backend URL markers, and leaked LAN/emulator host addresses.
- `verify_migration_5_6.py`: `ToolError`, `Rebuild`, `Column`, `Entity`, `Report`, `DEFAULT_BACKUP_DIR`, `DEFAULT_SOURCE_ROOT`, `DB_NAME`, `TARGET_VERSION`, `SENTINEL_CONST`, `AFFINITY`, `strip_comments()`, `string_literals()`, `balanced()`, `call_arguments()`, `top_level_split()`, `parse_migration()`, `parse_sentinel()`, `parse_entity()`, `column_list()`, `apply_rebuild()`, `table_names()`, `row_count()`, `main()` — extracts `MIGRATION_5_6` from `FitQuestDatabase.kt` and `@Entity` definitions from `core/data/local/`, applies the migration to a temporary copy of a pre-migration SQLite database, and validates schema, primary keys, indices, and row quarantine invariants.

## Invariants
- `[apk_auth_scan.py:main]` Exits with code `1` if any `REQUIRED_CLASSES` or `EXPECTED_MARKERS` entry is absent from the DEX blobs or if any `FORBIDDEN_MARKERS` (`10.0.2.2`, `192.168.`) is present; exits with code `2` if the input is unreadable or contains no `.dex` entries.
- `[apk_auth_scan.py]` Never searches for or echoes the Supabase anon key; only reports occurrence counts of class names and public URL markers.
- `[verify_migration_5_6.py:parse_migration]` Requires exactly 6 `rebuildScopedTable` calls in `FitQuestDatabase.kt`, each supplying `table`, `newColumns`, `primaryKey`, and `carriedColumns`.
- `[verify_migration_5_6.py:main]` Every pre-existing row must survive migration stamped with `LEGACY_UNOWNED_SUBJECT`, zero rows may be visible to real accounts (`ownerSubject <> sentinel`), and rebuilt SQLite tables must match the Kotlin `@Entity` columns, primary keys, and absence of DB-level `DEFAULT` clauses or custom indices.

## Side Effects
- `[apk_auth_scan.py:main]` Reads the target `.apk` file from disk and prints diagnostic output to `stdout` / errors to `stderr`.
- `[verify_migration_5_6.py:main]` Reads Kotlin source files under `--source-root`, copies `fitquest.db` (plus `-wal` and `-shm` if present) from `--backup-dir` into a temporary directory via `tempfile.mkdtemp`, executes SQLite DDL/DML on the copy, and deletes the temporary directory on exit unless `--keep-temp` is passed.

## Verification
- Run: `python3 apps/app/tools/apk_auth_scan.py <path-to-apk>`
- Run: `python3 apps/app/tools/verify_migration_5_6.py --backup-dir <dir>`
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

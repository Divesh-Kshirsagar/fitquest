# Alembic

## Overview
Database migration environment configuration for FitQuest. Connects Alembic to `app.core.config.settings.database_url` and imports all SQLModel table models so `SQLModel.metadata` is populated for schema migrations.

## Interface
- `env.py`: `target_metadata`, `run_migrations_offline()`, `run_migrations_online()`
- `./versions/README.md`: Sequential schema migration revisions (`0001`–`0005`).

## Invariants
- `[env.py:config.set_main_option]` Database connection URL is injected dynamically from `settings.database_url` (with `%` escaped as `%%` for configparser) rather than stored in `alembic.ini`.
- `[env.py:target_metadata]` All SQLModel models (`Friendship`, `User`, `HexOwnership`, `CapturedHex`, `RunSession`, `UserDailyActivity`, `Quest`, `UserQuest`, `RagChunk`, `RagDocument`) are imported before setting `target_metadata = SQLModel.metadata`.

## Side Effects
- `[env.py:run_migrations_online]` Opens a database connection via SQLAlchemy `NullPool` and executes pending migrations inside a transaction.
- `[env.py:run_migrations_offline]` Emits migration SQL statements without a live database connection.

## Verification
- Run: `pytest` (from `apps/api`)

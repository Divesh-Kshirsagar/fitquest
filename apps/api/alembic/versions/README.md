# Alembic Versions

## Overview
Sequential Alembic database migration scripts (`0001` through `0005`) managing the PostgreSQL (Supabase) and SQLite (test) schema evolution for FitQuest, from the initial domain tables through daily activity telemetry, pgvector RAG knowledge base tables, auth subject linking, and `app_config` runtime configuration.

## Interface
- `0001_initial_schema.py`: `revision` (`"0001"`), `upgrade()`, `downgrade()` — creates `user`, `friendship`, `hexownership`, `runsession`, `capturedhex`, `quest`, `userquest` tables and indexes.
- `0002_user_daily_activity.py`: `revision` (`"0002"`), `upgrade()`, `downgrade()` — creates `userdailyactivity` table and `ix_userdailyactivity_activity_date`.
- `0003_rag_knowledge_base.py`: `revision` (`"0003"`), `EMBEDDING_DIMENSION` (`1536`), `_VectorType`, `upgrade()`, `downgrade()` — creates `ragdocument` and `ragchunk` tables plus PostgreSQL-only `vector` extension and HNSW cosine index.
- `0004_add_user_auth_subject.py`: `revision` (`"0004"`), `upgrade()`, `downgrade()` — adds nullable unique `user.auth_subject` column and `ix_user_auth_subject`.
- `0005_app_config.py`: `revision` (`"0005"`), `BACKEND_BASE_URL_KEY`, `BACKEND_BASE_URL_VALUE`, `upgrade()`, `downgrade()` — creates `app_config` table with HTTPS check constraint, seeds `backend_base_url`, and configures PostgreSQL RLS/grants.

## Invariants
- `[0003_rag_knowledge_base.py:EMBEDDING_DIMENSION]` Frozen at `1536`; migrations must not read live settings, and changing the embedding dimension requires a new migration.
- `[0004_add_user_auth_subject.py:upgrade]` `user.auth_subject` is deliberately nullable and un-backfilled so existing unlinked rows coexist with a unique index.
- `[0005_app_config.py:upgrade]` `app_config` is intentionally omitted from `SQLModel.metadata`, so `alembic revision --autogenerate` output proposing to drop it must not be accepted; `value` must satisfy `value LIKE 'https://%'`, and seeded insertion uses `ON CONFLICT (key) DO NOTHING`.
- `[0003_rag_knowledge_base.py:upgrade]`, `[0005_app_config.py:upgrade]` Dialect-specific DDL (`CREATE EXTENSION`, HNSW index, `ALTER TABLE ... ENABLE ROW LEVEL SECURITY`, `REVOKE`/`GRANT`/`CREATE POLICY`) executes only when `bind.dialect.name == "postgresql"` so migrations also run on SQLite.

## Side Effects
- `[0001_initial_schema.py:upgrade]`, `[0002_user_daily_activity.py:upgrade]`, `[0003_rag_knowledge_base.py:upgrade]`, `[0004_add_user_auth_subject.py:upgrade]`, `[0005_app_config.py:upgrade]` Executes DDL (`CREATE TABLE`, `ADD COLUMN`, `CREATE INDEX`) and PostgreSQL extension/RLS/DML (`INSERT INTO app_config`) statements against the configured database.

## Verification
- Run: `pytest` (from `apps/api`)

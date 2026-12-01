# 0002 — The `app_config` table, as an Alembic migration

**Date:** 2026-10-14
**Status:** Migration written (`apps/api/alembic/versions/0005_app_config.py`). **Not applied to any database** — see *Application implications*.

## Decision

The Supabase object behind [0001](0001-runtime-backend-url.md) is defined by a
tracked Alembic migration, revision `0005` (`down_revision = "0004"`), not by a
one-off script in the Supabase SQL Editor.

The migration creates exactly:

| Element | Definition |
| --- | --- |
| `public.app_config` | `key text PRIMARY KEY`, `value text NOT NULL`, `updated_at timestamptz NOT NULL DEFAULT NOW()` |
| `ck_app_config_value_https` | `CHECK (value LIKE 'https://%')` |
| seed row | `('backend_base_url', 'https://fitquestv1-production.up.railway.app/')`, `ON CONFLICT (key) DO NOTHING` |
| RLS | `ENABLE ROW LEVEL SECURITY` (PostgreSQL only) |
| privileges | `REVOKE ALL … FROM anon, authenticated` then `GRANT SELECT … TO anon, authenticated` (PostgreSQL only) |
| policy | `app_config_public_read` — `FOR SELECT TO anon, authenticated USING (true)`, and nothing else (PostgreSQL only) |

## Reason

Three reasons, in order of weight.

1. **The repository already owns this schema through Alembic.** The database is
   at revision `0004` with a linear chain and no divergence. A table created out
   of band would be invisible to `alembic upgrade head` in every other
   environment — a second Supabase project, a fresh clone, CI — so the same
   commit would produce two different schemas depending on where it ran.
2. **The test path runs the migrations.** The suite's own `DATABASE_URL` is
   SQLite and three modules run `upgrade head` / `downgrade base` against it, so
   a migration is exercised on every test run; a dashboard change is exercised
   nowhere.
3. **Reviewability.** The change is diffable, and its rendered SQL can be read
   before it is applied (`alembic upgrade head --sql`, offline, no connection).

The counter-argument — that RLS, policies and grants are PostgreSQL DDL and a
migration has to carry them in raw `op.execute` strings anyway — is real but
weak: `0003` already carries dialect-guarded PostgreSQL-only DDL for pgvector,
so this is the house idiom rather than a new mechanism.

## Affected entities and components

* **`apps/api/alembic/versions/0005_app_config.py`** (new) — the migration
  itself. PostgreSQL-only steps are guarded on `dialect.name == "postgresql"`;
  the table, its CHECK and its seed run on both dialects.
* **`apps/api/tests/test_migration_0005.py`** (new) — SQLite round-trip,
  constraint behaviour, and the re-run-is-a-no-op case.
* **`app_config` is deliberately NOT added to `SQLModel.metadata`.** Nothing in
  the API queries it (the Android app reads it over PostgREST), and adding a
  model with a PostgreSQL-shaped CHECK would change what
  `SQLModel.metadata.create_all` builds in the SQLite tests. The consequence is
  recorded under *Known limits*.
* **Android** — one KDoc correction in
  `core/config/SupabaseBackendConfigSource.kt`, whose comment named the regex
  spelling of the constraint. No behaviour change; the deployed spelling is a
  prefix test either way.
* **Unchanged on purpose** — `REMOTE_CONFIG_ENABLED_IN_RELEASE` stays `false`,
  the compiled `BACKEND_BASE_URL` stays the default, and every existing
  `public` table is untouched.

## Validation implications

* `apps/api/tests/test_migration_0005.py` — `upgrade 0005` then `downgrade 0004`
  with both revisions pinned: the three columns and their NOT NULLs, `key` as
  the primary key, the single seeded row with a server-filled `updated_at`, the
  CHECK refusing `http://` while accepting `https://`, the primary key refusing
  a duplicate `key`, and a control set of unrelated tables surviving the
  downgrade. A second test asserts a re-issued `upgrade 0005` re-creates
  nothing and re-seeds nothing.
* The **PostgreSQL half is not covered by the test suite** — there is no
  PostgreSQL in it, and tests never connect to the live project. It is verified
  by the application gate's catalog queries (`pg_policies`,
  `has_table_privilege`, `relrowsecurity`) and by the Android read itself.
* `alembic upgrade head --sql` was rendered offline against a PostgreSQL URL to
  confirm the emitted DDL: `DEFAULT NOW()`, `TIMESTAMP WITH TIME ZONE`, the
  `ENABLE ROW LEVEL SECURITY` / `REVOKE` / `GRANT` / `CREATE POLICY` block, and
  no statement touching any other table.

## Application implications

**Nothing in this repository's databases has changed.** Revision `0005` is not
applied anywhere: the target database is still at `0004`, `public.app_config`
still does not exist, and the Android feature therefore remains inert (its read
404s, which is a *failed lookup*, so it keeps its compiled URL).

Applying it is a separate, explicitly-approved step, run from `apps/api` with
`DATABASE_URL` in the environment (the pydantic `env_file` chain does not resolve
the repository-root `.env` from that working directory):

```
python -m alembic -c alembic.ini upgrade head --sql   # inspect first, offline
python -m alembic -c alembic.ini upgrade head         # then apply
```

**Preflight, because `op.create_table` is not idempotent:** confirm
`public.app_config` does not already exist. If someone created it by hand
through the SQL Editor first, the upgrade fails loudly with a duplicate-table
error — the correct response is to reconcile that table with the definition
above and then `alembic stamp 0005`, not to delete it.

Rollback is `alembic downgrade 0004`, which drops the table and its row. It is
additive, so no other table, policy or grant is affected.

## Known limits, stated rather than discovered later

* **Autogenerate hazard.** Because `app_config` is not in `SQLModel.metadata`, a
  future `alembic revision --autogenerate` would read it as a removed table and
  emit `drop_table('app_config')`. No autogenerate usage exists in this
  repository today; if one is ever adopted, an `include_object` filter in
  `alembic/env.py` excluding `app_config` must be added **before** it is run.
* **The client grants are revoked, not merely unpolicied.** Supabase's default
  ACL on `public` grants `anon`/`authenticated` INSERT/UPDATE/DELETE on every new
  table. RLS with no write policy already denies those; the migration also
  revokes the privileges, so a later policy edit cannot re-open a write path.
  `service_role` and `postgres` keep theirs on purpose — they are the trusted
  server-side roles, and the owner bypasses RLS (no `FORCE ROW LEVEL SECURITY`,
  which would lock the operator out of maintaining the row).
* **The CHECK is a guardrail, not a validator.** It only requires an `https://`
  prefix; the host allowlist, port, userinfo and query checks live in
  `BackendUrlPolicy` inside the APK, and are not enforceable from the database.
* **SQLite's `LIKE` is case-insensitive for ASCII**, so the test path accepts
  `HTTPS://` where PostgreSQL does not. The constraint exists to be *exercised*
  on SQLite; the deployed behaviour is the PostgreSQL one.
* **The seeded value is written in every environment the migration runs in.** A
  development database therefore also names the production Railway host. The
  `railway` flavour is the only build that reads it, and the row can be changed
  or deleted per environment.

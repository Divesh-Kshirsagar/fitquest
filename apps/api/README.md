# FitQuest API

## Overview
FastAPI + SQLModel + PostgreSQL (Supabase) backend for FitQuest. Exposes an authenticated v1 REST API (`/api/v1/*`), an authenticated real-time coaching WebSocket (`/api/v1/ws/coaching`), a public `/health` check, Alembic schema migrations, and a development user seeding script (`seed.py`).

## Interface
- `seed.py`: `DEV_USER_ID` (`00000000-0000-0000-0000-000000000001`), `TEST_USER_ID` (`11111111-2222-3333-4444-555555555555`), `seed_db()`
- `./app/README.md`: FastAPI application entrypoint, core infrastructure, bearer auth dependencies, and 9 domain modules.
- `./alembic/README.md`: Alembic migration environment and sequential schema revisions (`0001`–`0005`).
- `./tools/README.md`: Manual live RAG/coach evaluation scripts and the offline synthetic fitness ML toolkit.

## Invariants
- `[seed.py:seed_db]` `seed.py` is the only place that grants `DEV_USER_ID` and `TEST_USER_ID` an `auth_subject` (each equal to its own UUID), keeping seeded dev/test rows idempotently linkable in dev/test while unreachable via Supabase Auth in production.
- `[app/api/router.py:api_router]`, `[app/core/security.py:decode_supabase_jwt]` All `/api/v1/*` routes and `/api/v1/ws/coaching` require a verified Supabase ES256 JWT (`aud="authenticated"`, `iss`, `exp`, `sub`); `GET /health` is the only unauthenticated route.
- `[alembic/env.py:target_metadata]` Alembic (`alembic upgrade head`) is the canonical schema source; `create_db_and_tables()` in `seed.py` is dev/seed convenience only.

## Side Effects
- `[seed.py:seed_db]` Calls `create_db_and_tables()` and inserts/updates `devuser` and `testuser` `User` rows in `DATABASE_URL`.

## Verification
- Run: `pytest` (from `apps/api`)

---

## Setup & Developer Workflow

### Tech Stack
- **Framework:** FastAPI
- **ORM:** SQLModel (Pydantic + SQLAlchemy), sync `Session` engine
- **Database:** PostgreSQL, hosted on Supabase, connected via `DATABASE_URL` (`psycopg2`)
- **Authentication:** Supabase Auth asymmetric ES256 JWT verification via JWKS (`app/core/jwks.py`, `app/core/security.py`)
- **Migrations:** Alembic (`alembic/versions/0001`–`0005`)

### Local Setup
1. Create a virtual environment and install dependencies:
   ```bash
   cd apps/api
   python -m venv .venv
   source .venv/bin/activate     # or .venv\Scripts\activate on Windows
   pip install -r requirements.txt -r requirements-dev.txt
   ```
2. Configure `.env` (checked in `apps/api/.env`, then repo root `../../.env`): set `DATABASE_URL` (use the Supavisor IPv4 pooler if your network lacks IPv6), and optionally `SUPABASE_URL` (required outside `development`/`dev`/`local`/`test`), `GEMINI_API_KEY`, `LLM_PROVIDER`, `ADMIN_USER_IDS`. Never commit `.env` with real credentials.
3. Apply migrations: `alembic upgrade head`
4. Run the API: `uvicorn app.main:app --reload` (health check: `GET http://127.0.0.1:8000/health`)
5. Run tests: `pytest` (uses local SQLite + mocked providers; does not require Supabase or Gemini credentials).

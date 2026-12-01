# Core Infrastructure

## Overview
Core configuration, SQLModel database engine/session management, JWKS public-key caching, and asymmetric Supabase JWT verification for the FitQuest API.

## Interface
- `config.py`: `Settings`, `settings` (`is_development`, `supabase_jwks_url`, `supabase_jwt_issuer`, `admin_user_id_set`, `_require_auth_configuration_outside_development`)
- `database.py`: `engine`, `create_db_and_tables()`, `get_session()`
- `jwks.py`: `JWKS_HTTP_TIMEOUT_SECONDS` (`10.0`), `JwksUnavailable`, `UnknownSigningKey`, `JwksCache`, `jwks_cache`
- `security.py`: `ALGORITHMS` (`["ES256"]`), `EXPECTED_AUDIENCE` (`"authenticated"`), `InvalidTokenError`, `decode_supabase_jwt(token)`

## Invariants
- `[config.py:Settings._require_auth_configuration_outside_development]` Fails fast on startup with `ValueError` if `environment` is not in `{"development", "dev", "local", "test"}` and `supabase_url` is unset.
- `[config.py:Settings]` Holds no shared JWT signing secret; `gemini_api_key` and `agentic_api_key` are backend-only.
- `[jwks.py:JwksCache.get_key]` Protected by `threading.RLock`; an unknown `kid` triggers exactly one refresh before raising `UnknownSigningKey`, and unobtainable JWKS documents raise `JwksUnavailable` rather than falling back.
- `[security.py:decode_supabase_jwt]` Algorithm is pinned to `ES256`, audience is pinned to `"authenticated"`, issuer is checked against `settings.supabase_jwt_issuer`, and `exp` and `sub` claims are required; tokens are never logged.

## Side Effects
- `[database.py:engine]` Creates a SQLAlchemy engine with `pool_pre_ping=True` using `settings.database_url`.
- `[database.py:create_db_and_tables]` Runs `SQLModel.metadata.create_all(engine)` for dev/seed convenience.
- `[jwks.py:JwksCache._refresh]` Performs synchronous `httpx.Client.get` requests (timeout `10.0s`) to `settings.supabase_jwks_url` and logs warnings on transport/HTTP/JSON errors.

## Verification
- Run: `pytest` (from `apps/api`)

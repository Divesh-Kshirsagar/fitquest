# API Dependencies & Router

## Overview
FastAPI dependency injection layer and v1 API router assembly. Enforces default-deny bearer authentication on all mounted HTTP module routers and wires the real-time AI push-coach subscriber at import time.

## Interface
- `dependencies.py`: `DEV_USER_ID`, `bearer_scheme`, `get_db(session)`, `bearer_token_from_headers(headers)`, `get_current_user(credentials, db)`, `require_own_identity(user_id, current_user)`, `require_admin(current_user)`
- `router.py`: `api_router` (mounts `/users`, `/map`, `/runs`, `/quests`, `/leaderboard`, `/recommendations`, `/rag`, `/coach`)

## Invariants
- `[router.py:api_router]` Default-deny authentication: `Depends(get_current_user)` is attached to `api_router` so every mounted HTTP route requires a verified Supabase ES256 bearer token.
- `[dependencies.py:get_current_user]` Acting user identity is derived strictly from the verified JWT `sub` claim via `resolve_or_provision_user`, never from request headers, path params, query params, or bodies; `DEV_USER_ID` is never used as a fallback.
- `[dependencies.py:get_current_user]` `InvalidTokenError` maps to HTTP `401` with `WWW-Authenticate: Bearer`, while `JwksUnavailable` maps to HTTP `503` so an identity-provider outage does not log users out.
- `[dependencies.py:require_own_identity]` Rejects with HTTP `403` when `str(user_id) != current_user["id"]`.
- `[dependencies.py:require_admin]` Authorizes against `settings.admin_user_id_set` using `current_user["subject"]` (Supabase `auth.users.id`), returning HTTP `403` otherwise.
- `[router.py:api_router]` The coaching WebSocket route is intentionally excluded from `api_router` (it is mounted directly on the FastAPI app in `app/main.py`) because `HTTPBearer` cannot read WebSocket handshake headers.

## Side Effects
- `[router.py:_push_coach]` Importing `app.api.router` imports `app.modules.coach.push.push_coach`, registering the PushCoach singleton as a trigger-engine subscriber once at module import.
- `[dependencies.py:get_current_user]` May provision a new `User` row in the database via `resolve_or_provision_user` on first login and may trigger a JWKS HTTP fetch on cache miss.

## Verification
- Run: `pytest` (from `apps/api`)

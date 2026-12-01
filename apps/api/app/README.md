# FitQuest FastAPI Application

## Overview
FastAPI application entrypoint (`app.main:app`) wiring CORS middleware, the authenticated v1 REST router (`/api/v1`), the coaching WebSocket router (`/api/v1/ws/coaching`), and the public `/health` endpoint.

## Interface
- `main.py`: `app` (FastAPI instance), `health_check()` (`GET /health`)
- `./api/README.md`: REST v1 router assembly and bearer-token / identity / admin dependencies.
- `./core/README.md`: Application settings, SQLModel database engine, JWKS cache, and ES256 JWT verification.
- `./modules/README.md`: Feature-sliced domain modules (`coach`, `leaderboard`, `map`, `quests`, `rag`, `recommendations`, `runs`, `triggers`, `users`).

## Invariants
- `[main.py:app]` `GET /health` is the only unauthenticated HTTP endpoint; all `/api/v1/*` HTTP routes inherit default-deny bearer auth from `api_router`, and `coaching_ws_router` is mounted directly on `app` at `{api_v1_prefix}/ws` so `HTTPBearer` is not attached to the WebSocket handshake.
- `[main.py:app]` CORS middleware is configured with `allow_origins=["*"]`, `allow_credentials=True`, `allow_methods=["*"]`, `allow_headers=["*"]`.

## Side Effects
- `[main.py:app]` Importing `app.main` initializes `settings`, creates the SQLAlchemy `engine`, and registers trigger-engine subscribers (`CoachingSessionManager` and `PushCoach`).

## Verification
- Run: `pytest` (from `apps/api`)

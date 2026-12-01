# Leaderboard Module

## Overview
Territory leaderboard module ranking all registered FitQuest users by owned H3 hexagon count (`COUNT(HexOwnership)`).

## Interface
- `router.py`: `router` (`GET /api/v1/leaderboard` → `leaderboard_endpoint(limit, db, current_user)`)
- `schemas.py`: `LeaderboardEntry`, `LeaderboardResponse`
- `service.py`: `METRIC_NAME` (`"hexes"`), `get_leaderboard(db, current_user_id, limit)`

## Invariants
- `[service.py:get_leaderboard]` Ranks every `User` row (zero-territory players included) by `(-hex_count, username)` using competition ranking where equal counts share the same rank.
- `[service.py:get_leaderboard]` `current_user_entry` is populated only when the authenticated user is outside the top `limit` entries (`None` when in top `limit`).
- `[router.py:leaderboard_endpoint]` `limit` query parameter is bounded to `[1, 100]` (default `10`).

## Side Effects
- None.

## Verification
- Run: `pytest` (from `apps/api`)

# Recommendations Module

## Overview
Deterministic, rules-first fitness recommendation engine (Phase 4A). Builds a `FitnessContext` from authoritative server-side database tables (`User`, `HexOwnership`, `UserDailyActivity`) and evaluates a prioritized rule chain (`COLD_START > LAPSED_PLAYER > TERRITORY_AT_RISK > CONSISTENT_PERFORMER > MAINTAIN`).

## Interface
- `router.py`: `router` (`GET /api/v1/recommendations` → `recommendations_endpoint(db, current_user)`)
- `schemas.py`: `FitnessContext`, `Recommendation`, `RecommendationResponse`
- `service.py`: `RECENT_CAPTURE_WINDOW_DAYS` (`7`), `LAPSED_AFTER_DAYS` (`2`), `CONSISTENT_CAPTURES_7D` (`3`), `build_fitness_context(db, user_id)`, `recommend(context)`

## Invariants
- `[service.py:build_fitness_context]` Uses only real server-side data (`User.total_lifetime_steps`, `HexOwnership` aggregates, latest `UserDailyActivity` row); missing users yield zeroed territory/step stats and missing daily telemetry remains `None` (never fabricated zeros).
- `[service.py:recommend]` Pure and deterministic: identical `FitnessContext` inputs always yield the identical `Recommendation`, evaluated in strict priority order (`R1 COLD_START > R2 LAPSED_PLAYER > R3 TERRITORY_AT_RISK > R4 CONSISTENT_PERFORMER > R5 DEFAULT MAINTAIN`).
- `[service.py:build_fitness_context]` `goal_progress_ratio` is clamped to `[0.0, 1.0]` and rounded to 3 decimal places when `goal_steps > 0`.

## Side Effects
- None.

## Verification
- Run: `pytest` (from `apps/api`)

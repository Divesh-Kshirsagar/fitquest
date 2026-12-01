# Runs Module

## Overview
Run synchronization, territory turf-war resolution, daily activity telemetry persistence (`UserDailyActivity`), replay idempotency (`RunSession`), and post-commit coaching trigger emission (M8.1).

## Interface
- `models.py`: `RunSession`, `CapturedHex`, `UserDailyActivity`
- `router.py`: `router` (`POST /api/v1/runs/sync` → `sync_run_endpoint(payload, db, current_user)`)
- `schemas.py`: `DailyActivitySnapshot`, `RunSyncPayload`, `RunSyncSummary`
- `service.py`: `upsert_daily_activity(db, current_user_id, snapshot)`, `process_run_sync(db, payload, current_user_id)`

## Invariants
- `[service.py:process_run_sync]` Replay guard: when `payload.run_id` is non-empty and a `RunSession` with that `id` and `user_id` already exists (or wins a concurrent `IntegrityError` race), returns `RunSyncSummary(..., already_processed=True)` with zero credit and emits no triggers.
- `[service.py:process_run_sync]` Turf-war rules per hex: unclaimed hex → capture (`+50` XP, `defense_score_steps = steps_walked`); own hex → reinforce (`+10` XP, `defense_score_steps += steps_walked`); rival hex with `steps_walked > defense_score_steps` → steal (`+100` XP, `times_stolen += 1`, new king + score).
- `[service.py:upsert_daily_activity]` Merge-upserts `(user_id, activity_date)` idempotently using absolute day-to-date values; `None` optional fields preserve existing stored values.
- `[schemas.py:DailyActivitySnapshot]` Validates `activity_date <= UTC_today + 1 day`, `steps`/`defense_steps` in `[0, 1_000_000]`, `active_minutes` in `[0, 1440]`, and counts in `[0, 100_000]`.
- `[service.py:_emit_run_triggers]` Trigger emission runs only after `db.commit()` succeeds for a genuinely new run, and any exception is caught and logged so coaching triggers never roll back or fail a run sync.

## Side Effects
- `[service.py:process_run_sync]` Updates `User.total_lifetime_steps`, inserts/updates `HexOwnership`, merge-upserts `UserDailyActivity`, inserts `RunSession`, commits to the database, and emits `WORKOUT_COMPLETED`, `TERRITORY_CAPTURED`, and `ACTIVITY_MILESTONE` triggers to `trigger_engine.accept`.

## Verification
- Run: `pytest` (from `apps/api`)

# Run (`core/run`)

## Overview
Active run lifecycle, wall-clock timing, step-derived metrics, checkpoint serialization, and Android foreground-service tracking for FitQuest. Keeps run identity, timing, and periodic Room checkpointing alive across screen disposal and backgrounding while enforcing account isolation.

## Interface
- `ActiveRunController`, `ActiveRunAccountScope`, `RunServiceLauncher`, `ForegroundRunServiceLauncher` ([ActiveRunController.kt](./ActiveRunController.kt)): Process-lifetime authority for active `runId`, `RunTiming`, pause/resume, finish, account-change abandonment, and `RunTrackingService` launch/stop.
- `RunTrackingService` ([RunTrackingService.kt](./RunTrackingService.kt)): Foreground `Service` (`FOREGROUND_SERVICE_TYPE_LOCATION`) writing periodic checkpoints every 5,000 ms and updating the persistent notification.
- `RunTiming` ([RunTiming.kt](./RunTiming.kt)): Immutable wall-clock timing (`elapsedMillis`, `elapsedSeconds`, `paused`, `resumed`, `toCheckpointEntity`, `fromCheckpoint`).
- `RunMetrics` ([RunMetrics.kt](./RunMetrics.kt)): Step-to-distance (`0.75 m/step`) and step-to-calorie (`0.04 kcal/step`) calculations.
- `ActiveRunStatus`, `ActiveRunStatusResolver` ([ActiveRunStatus.kt](./ActiveRunStatus.kt)): Pure resolver mapping `(isEngineTracking, checkpointExists)` to `NONE`, `RECOVERABLE`, or `LIVE`.
- `HexStepsCodec` ([HexStepsCodec.kt](./HexStepsCodec.kt)): `encode` / `decode` for `hexId -> steps` (`hex:steps,hex:steps`).
- `RunNotifications` ([RunNotifications.kt](./RunNotifications.kt)): Notification channel (`fitquest_run_active`), `NOTIFICATION_ID = 1001`, deep-link action `ACTION_OPEN_RUN`, and `ensureChannel(context)`.

## Invariants
- `[ActiveRunController.kt:startRun]`: Refuses to start a run when `AccountScopeGuard.isActive()` is false; idempotent for an already-active `runId`.
- `[ActiveRunController.kt:onAccountChanged]`: If the signed-in account changes mid-run, `abandonRun()` sets `abandonedForAccountSwitch = true` BEFORE nulling `_runId`, so `shouldClearCheckpointOnStop()` returns `false` and the departed account's Room checkpoint is preserved while live tracking is discarded.
- `[RunTiming.kt:elapsedMillis]`: Elapsed time is computed from wall-clock timestamps (`reference - startedAtMillis - pausedAccumulatedMillis`), never accumulated via a ticker.
- `[RunTrackingService.kt:runTeardown]`: Serializes periodic `saveActiveRun` writes and final `clearActiveRun` under `monitorMutex`, joining `monitorJob` before removing the foreground notification.
- `[HexStepsCodec.kt:decode]`: Tolerates null/blank input and malformed tokens without throwing.

## Side Effects
- Foreground service & notifications: `[ForegroundRunServiceLauncher.kt]`, `[RunTrackingService.kt]`, and `[RunNotifications.kt]` start/stop a foreground service, create a notification channel, and post/cancel notification `1001`.
- Disk/DB writes: `[ActiveRunController.kt]` and `[RunTrackingService.kt]` write and clear `active_run` checkpoints via `ActiveRunRepository`.
- Logging: `[ActiveRunController.kt]` logs to `Log.w` (`FitQuestRun`) when refusing a run start with an inactive `AccountScopeGuard`.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

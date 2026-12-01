# Telemetry (`core/telemetry`)

## Overview
Pure aggregation helpers that compute device-local daily step totals and build the Phase 4B.5 `DailyActivitySnapshot` payload sent alongside run syncs.

## Interface
- `DailyActivitySnapshotBuilder` ([DailyActivitySnapshotBuilder.kt](./DailyActivitySnapshotBuilder.kt)):
  - `localDateKey(timestampMillis): String` (`YYYY-MM-DD`, device-local)
  - `localDayWindow(timestampMillis): Pair<Long, Long>` (`[start, end)` millis for the local calendar day)
  - `daySteps(sessions, forTimestampMillis): Int`
  - `build(sessions, goalSteps, hexesOwned, forTimestampMillis): DailyActivitySnapshot?`

## Invariants
- `[DailyActivitySnapshotBuilder.kt:daySteps]`, `[DailyActivitySnapshotBuilder.kt:build]`: Day membership is determined by `localDateKey(session.startedAt)` so Home dashboard totals and synced telemetry use identical arithmetic; returns `null` when no sessions fall on that date.
- `[DailyActivitySnapshotBuilder.kt]`: `hexes_lost` and `defense_steps` are left `null` (unknown) rather than synthesized as zero.

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

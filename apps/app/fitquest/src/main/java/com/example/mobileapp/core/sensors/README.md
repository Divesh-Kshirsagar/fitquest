# Sensors (`core/sensors`)

## Overview
Android hardware sensor and GPS location wrappers exposing cold coroutine `Flow` streams for step deltas and high-accuracy location fixes.

## Interface
- `LocationTrackingManager` ([LocationTrackingManager.kt](./LocationTrackingManager.kt)): Exposes `observeLocations(updateIntervalMs, minUpdateIntervalMs): Flow<Location>` and `getLastLocation(onResult)`.
- `StepSensorManager` ([StepSensorManager.kt](./StepSensorManager.kt)): Exposes `observeStepDeltas(): Flow<Int>`.

## Invariants
- `[LocationTrackingManager.kt:observeLocations]`: Catches `SecurityException` and `RuntimeException` on subscription/teardown so missing or revoked permissions degrade silently instead of crashing.
- `[StepSensorManager.kt:observeStepDeltas]`: Prefers `TYPE_STEP_COUNTER` (computing positive deltas from `lastAbsoluteValue`), falls back to `TYPE_STEP_DETECTOR`, and if neither hardware sensor exists keeps the flow open without emitting synthetic steps.

## Side Effects
- Hardware/OS subscriptions: Registers `FusedLocationProviderClient` location updates (main `Looper`) and `SensorManager` listeners (`SENSOR_DELAY_NORMAL`), unregistering them in `awaitClose`.
- Logging: `[LocationTrackingManager.kt]` logs warnings/errors to `Log.w`/`Log.e` (`LocationTracking`) on permission or subscription failures.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

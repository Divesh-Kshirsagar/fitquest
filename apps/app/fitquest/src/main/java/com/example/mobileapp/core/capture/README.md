# Capture (`core/capture`)

## Overview
Real-time hex territory capture engine that fuses step-sensor deltas with GPS-resolved H3 hexes during an active run. Exposes an immutable `StateFlow<HexCaptureSnapshot>` and a narrow `RunSessionEngine` interface for lifecycle/session isolation.

## Interface
- `HexCaptureSnapshot` ([HexCaptureEngine.kt](./HexCaptureEngine.kt)): Immutable capture state (`isTracking`, `isPaused`, `currentHexId`, `currentLocation`, `sessionSteps`, `hexesToSteps`, `nearbyHexIds`, `pendingStepsBeforeHex`) with pure reducers `applyStepDelta(delta)` and `applyLocationUpdate(hexId, nearby, location)`.
- `RunSessionEngine` ([HexCaptureEngine.kt](./HexCaptureEngine.kt)): Minimal interface exposing `state: StateFlow<HexCaptureSnapshot>` and `discardSession()`.
- `HexCaptureEngine` ([HexCaptureEngine.kt](./HexCaptureEngine.kt)): Demand-driven engine managing `startLocationMonitoring()`, `stopLocationMonitoring()`, `setPaused(paused)`, `startTracking()`, `resumeTracking(...)`, `stopTracking()`, and `discardSession()`.

## Invariants
- `[HexCaptureEngine.kt:applyStepDelta]`: Step deltas are counted only when `isTracking && !isPaused`; pre-hex steps are buffered in `pendingStepsBeforeHex` and attributed once when the first hex is resolved (`applyLocationUpdate`), preventing double-counting.
- `[HexCaptureEngine.kt:applyLocationUpdate]`: While paused, location/hex display updates continue, but new hex registration and buffer draining are blocked.
- `[HexCaptureEngine.kt:startLocationMonitoring]`: No location subscription is armed at construction time; monitoring is strictly demand-driven and released on `stopLocationMonitoring()`, `stopTracking()`, or `discardSession()`.
- `[HexCaptureEngine.kt:discardSession]`: Ends tracking and clears in-memory counters without calling `HexRepository.mergeSessionHexes` (used on mid-run account switch).

## Side Effects
- Sensor/GPS subscriptions: Collects `StepSensorManager.observeStepDeltas()` and `LocationTrackingManager.observeLocations()` on an internal `SupervisorJob() + Dispatchers.Default` scope.
- Disk/DB writes: `[HexCaptureEngine.kt:stopTracking]` asynchronously persists `hexesToSteps` via `HexRepository.mergeSessionHexes`.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

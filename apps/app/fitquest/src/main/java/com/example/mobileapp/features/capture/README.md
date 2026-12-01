# capture

## Overview
MVI state and Voyager `ScreenModel` for the live territory-capture and run-tracking screen, coordinating `HexCaptureEngine`, `ActiveRunController`, Room persistence, process-death recovery, run sync, and shared-map viewport fetching.

## Interface
- `[CaptureState.kt:CaptureState]` Immutable `data class` holding live tracking flags (`isTracking`, `isPaused`), run metrics (`durationSeconds`, `distanceMeters`, `caloriesBurned`, `currentLocation`, `currentHexId`, `sessionSteps`), hex lists (`sessionCapturedHexes`, `historicalCapturedHexes`, `allCapturedHexes`), process-death recovery state (`pendingRecovery`), post-run summary state (`showSummaryDialog`, `latestCompletedSession`, `unlockedAchievements`, `syncSummary`), and precomputed GeoJSON layers (`multiplayerGeoJson`, `myServerHexesGeoJson`, `isFetchingSharedMap`, `sharedMapFetchFailed`, `capturedHexGeoJson`, `currentHexGeoJson`, `nearbyHexGeoJson`).
- `[CaptureScreenModel.kt:CaptureScreenModel]` Voyager `ScreenModel` and Orbit `ContainerHost<CaptureState, Nothing>` exposing `MIN_DETAIL_ZOOM` (`14.0`), `container`, `onToggleTracking()`, `onTogglePause()`, `onResumeRecovery()`, `onDiscardRecovery()`, `dismissSummaryDialog()`, `onViewportChanged(bounds: ViewportBounds)`, and `onDispose()`.

## Invariants
- `[CaptureScreenModel.kt:onTogglePause]` Pause and resume must update both `ActiveRunController` (clock/timing) and `HexCaptureEngine` (step/distance/calorie/territory accrual) together; `CaptureState.isPaused` mirrors the engine snapshot.
- `[CaptureScreenModel.kt:finishActiveRun]` Guarded by `finalizeInFlight` against duplicate finalization; saves `RunSessionEntity` and its serialized `pendingSyncPayload` to Room before calling `activeRunController.finishRun()` and `runSyncer.syncRun(payload)`, and preserves local `xpEarned` when `outcome.summary.already_processed` is true.
- `[CaptureScreenModel.kt:onViewportChanged]` Clears shared-map GeoJSON layers when `bounds.zoomLevel < MIN_DETAIL_ZOOM` (`14.0`) and deduplicates viewport requests via `ViewportChangeDetector.shouldFetch`.
- `[CaptureScreenModel.kt:onDispose]` Cancels `screenModelScope`, `timerJob`, and `sharedMapFetchJob`, and stops location monitoring only if `!hexCaptureEngine.state.value.isTracking`; never calls `hexCaptureEngine.stopTracking()` on screen disposal so active runs survive navigation.

## Side Effects
- `[CaptureScreenModel.kt:init]` Starts location monitoring on `HexCaptureEngine`, collects `hexCaptureEngine.state` and `hexRepository.observeCapturedHexes()`, and queries `activeRunRepository.getActiveRun()` for process-death recovery.
- `[CaptureScreenModel.kt:finishActiveRun]` Writes `RunSessionEntity` and pending sync payload to Room, stops the foreground run service via `activeRunController.finishRun()`, sends `RunSyncPayload` over the network via `runSyncer.syncRun`, and updates `UserProfileRepository`, `QuestRepository`, and `AchievementRepository`.
- `[CaptureScreenModel.kt:onViewportChanged]` Launches background `Dispatchers.IO` network requests via `mapTerritoryFetcher.fetchViewport(bounds)` and builds labeled GeoJSON strings via `HexGeoJsonMapper`.
- `[CaptureScreenModel.kt:startTimer]` Runs a 1-second coroutine loop on `screenModelScope` polling `activeRunController.currentTiming()?.elapsedSeconds()`.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

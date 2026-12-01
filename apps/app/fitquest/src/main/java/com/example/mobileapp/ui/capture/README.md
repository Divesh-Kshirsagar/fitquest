# Capture UI

## Overview
Implements the live territory-capture run screen (`CurrentRunScreen`), gating on required runtime permissions (`PermissionManager`), rendering a MapLibre vector map with local and server-confirmed hex layers, displaying live run HUD metrics, handling process-death run recovery prompts, and presenting the post-run summary dialog.

## Interface
- `CurrentRunScreen : Screen` (`CurrentRunScreen.kt:CurrentRunScreen`): Voyager `Screen` hosting the permission gate, `CaptureMap`, live HUD, start/pause/stop controls, recovery overlay, and post-run summary `AlertDialog`.

## Invariants
- Map and run controls are gated behind `PermissionManager.hasAllPermissions(context)` (`CurrentRunScreen.kt:CurrentRunScreen`).
- Bottom start/pause/stop controls are hidden while `state.pendingRecovery != null` so a fresh run cannot silently discard a recovered checkpoint (`CurrentRunScreen.kt:CurrentRunScreen`).
- Shared-map GeoJSON sources (`RIVAL_HEX_SOURCE_ID`, `MY_SERVER_HEX_SOURCE_ID`) are explicitly cleared with an empty `FeatureCollection` when their state string is empty (`CurrentRunScreen.kt:CaptureMap`).
- Rival and own-territory layer colors are fixed by role (`#FF5252` rival, `#00B0FF` own server-confirmed, `#00C853` local captured, `#FFA500` current hex) and never derived from usernames (`CurrentRunScreen.kt:ensureHexLayers`).

## Side Effects
- Launches Android runtime permission requests and system App Details `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` intents (`CurrentRunScreen.kt:CurrentRunScreen`).
- Delegates lifecycle events (`ON_START`, `ON_RESUME`, `ON_PAUSE`, `ON_STOP`, `ON_DESTROY`) to MapLibre `MapView` (`CurrentRunScreen.kt:CaptureMap`).
- Loads remote MapLibre vector styles (MapTiler or OpenFreeMap fallback) and dispatches viewport bounds to `CaptureScreenModel.onViewportChanged` (`CurrentRunScreen.kt:CaptureMap`, `CurrentRunScreen.kt:requestSharedTerritoryViewport`).
- Invokes `CaptureScreenModel` actions (`onToggleTracking`, `onTogglePause`, `onResumeRecovery`, `onDiscardRecovery`, `dismissSummaryDialog`) and pops the Voyager navigator (`CurrentRunScreen.kt:CurrentRunScreen`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

# mobileapp

## Overview
Android application root package (`com.example.mobileapp`) hosting `FitQuestApp` (process-level Koin DI, MapLibre native init, backend config, TTS, and account-scope startup) and `MainActivity` (edge-to-edge Compose host, cold-start routing, auth-state observation, and foreground coaching coordination).

## Interface
- `FitQuestApp` (`Application` subclass) [`FitQuestApp.kt:FitQuestApp`]
- `MainActivity` (`ComponentActivity` subclass, `onCreate`, `onStart`, `onStop`, `onNewIntent`) [`MainActivity.kt:MainActivity`]
- [core](./core/README.md) - Core infrastructure, auth, Room persistence, H3 geo, network, run tracking, sensors, session guard, telemetry, and TTS
- [di](./di/README.md) - Koin dependency injection module (`appModule`)
- [features](./features/README.md) - Feature screen models and MVI state
- [ui](./ui/README.md) - Jetpack Compose screens, Voyager tabs, and Material 3 theme

## Invariants
- `[FitQuestApp.kt:onCreate]` Native MapLibre initialization catches `Throwable` so a missing `.so` (`UnsatisfiedLinkError`) does not crash the process silently; `BackendConfigResolver.start()`, `CoachingSpeechController.start()`, and `AccountScopeCoordinator.start()` are each guarded so startup failures degrade fail-closed rather than crashing.
- `[MainActivity.kt:resolveStartScreen]` Awaits `backendConfig.awaitResolved()` before `authSession.restore()`, and routes by `isOnboardingCompleted` and active-run/checkpoint presence (`LoginScreen` -> `OnboardingScreen` -> `CurrentRunScreen` or `MainHubScreen`).
- `[MainActivity.kt:observeAuthState]` Disconnects `coachingWsClient` and replaces the Voyager stack with `LoginScreen` whenever `authSession.state` emits `AuthState.SignedOut`.

## Side Effects
- `[FitQuestApp.kt:onCreate]` Initializes MapLibre native libraries, starts the Koin container (`appModule`), and launches background coroutines for backend config refresh, voice coaching TTS, and account-scope observation.
- `[MainActivity.kt:onStart]`, `[MainActivity.kt:onStop]` Triggers `coachForegroundCoordinator.onForeground()` on foreground and disconnects `coachingWsClient` on background.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

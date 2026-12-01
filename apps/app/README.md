# FitQuest Android Client (`apps/app`)

## Overview
Gradle root project (`MobileApp`, module `:app` mapped to `fitquest/`) implementing the FitQuest Android Jetpack Compose client:

- Step counter (`TYPE_STEP_COUNTER` / `TYPE_STEP_DETECTOR`) streams step deltas.
- Fused location streams current GPS position.
- `HexCaptureEngine` maps location to an Uber H3 index and applies incoming steps to that hex.
- Session results and checkpoints are persisted in Room (`fitquest.db`), synced to the FastAPI backend, and reconciled with server-authoritative XP and territory state.
- Compose UI shows a MapLibre vector map with captured and shared H3 hexes via GeoJSON, plus server-backed leaderboard, AI coaching (REST + WebSocket + native TTS), and Supabase Auth.

## Subdirectories & Boundaries
- [fitquest](./fitquest/README.md) - Gradle `:app` module containing the Android Jetpack Compose application (`src/main/java/com/example/mobileapp`).
- [tools](./tools/README.md) - Standalone Python verification and diagnostic utilities (`apk_auth_scan.py`, `verify_migration_5_6.py`).

## Main files
- `fitquest/src/main/java/com/example/mobileapp/core/capture/HexCaptureEngine.kt`
- `fitquest/src/main/java/com/example/mobileapp/core/data/local/`
- `fitquest/src/main/java/com/example/mobileapp/features/capture/CaptureScreenModel.kt`
- `fitquest/src/main/java/com/example/mobileapp/ui/capture/CurrentRunScreen.kt`

## TODO
- [ ] Android 15+ 16 KB page-size compliance: current bundled native lib `lib/arm64-v8a/libh3-java.so` is reported as not 16 KB aligned. Replace with a compliant upstream artifact or rebuild the native H3 library with 16 KB-compatible ELF load alignment before Play submission.

## Verification
```bash
cd apps/app
./gradlew :app:testLocalDebugUnitTest
./gradlew :app:testRailwayDebugUnitTest
```

For an Android install/run from Android Studio, open `apps/app` and run the `:app` (`fitquest`) module.

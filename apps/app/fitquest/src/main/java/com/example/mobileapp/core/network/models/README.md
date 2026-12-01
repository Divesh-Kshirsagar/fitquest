# Network Models (`core/network/models`)

## Overview
Wire-format DTOs and JSON codecs for FitQuest's REST and WebSocket APIs, including run synchronization, daily activity telemetry, map viewports, leaderboards, rules-based recommendations, and AI coaching responses.

## Interface
- `RunSyncPayload`, `DailyActivitySnapshot`, `RunSyncSummary` ([FitQuestModels.kt](./FitQuestModels.kt)): Run-sync request, daily telemetry snapshot, and server summary DTOs.
- `HexDetailResponse`, `HeatmapResponse`, `MapViewportResponse` ([FitQuestModels.kt](./FitQuestModels.kt)): Viewport territory and aggregated heatmap DTOs.
- `LeaderboardEntryResponse`, `LeaderboardResponse` ([FitQuestModels.kt](./FitQuestModels.kt)): Territory leaderboard DTOs.
- `FitnessContextResponse`, `Recommendation`, `RecommendationResponse` ([FitQuestModels.kt](./FitQuestModels.kt)): Rules-engine context and recommendation DTOs.
- `CoachRetrievalInfo`, `CoachResponse` ([FitQuestModels.kt](./FitQuestModels.kt)): Grounded AI coach response DTOs (nullable fields to allow explicit shape validation).
- `RunSyncPayloadCodec` ([RunSyncPayloadCodec.kt](./RunSyncPayloadCodec.kt)): `toJson(payload)` and `fromJson(json)` for storing and replaying exact outbound `RunSyncPayload` JSON.

## Invariants
- `[FitQuestModels.kt]`: Field names are snake_case to match the backend wire format without a Gson naming policy; `CoachResponse` fields are nullable because Gson bypasses Kotlin null-safety on missing JSON keys.
- `[RunSyncPayloadCodec.kt:fromJson]`: Returns `null` on malformed JSON rather than throwing so corrupt stored payloads cannot crash run reconciliation.

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

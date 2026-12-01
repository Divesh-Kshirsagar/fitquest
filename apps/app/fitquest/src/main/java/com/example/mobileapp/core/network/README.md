# Network (`core/network`)

## Overview
Authenticated REST and WebSocket networking layer for FitQuest. Provides Retrofit/OkHttp transport with dynamic base-URL rewriting, sealed-outcome fetchers, run-sync reconciliation, process-lifetime AI coach caching/live-push state, and foreground orchestration.

## Interface
- `FitQuestApi` / `FitQuestApiClient` ([FitQuestApi.kt](./FitQuestApi.kt), [FitQuestApiClient.kt](./FitQuestApiClient.kt)): Retrofit API contract and OkHttp/Retrofit factory.
- `BackendBaseUrlInterceptor` ([BackendBaseUrlInterceptor.kt](./BackendBaseUrlInterceptor.kt)): Per-request OkHttp interceptor rewriting requests to `BackendEndpoint.current`.
- `RunSyncer` / `RunReconciler` ([RunSyncer.kt](./RunSyncer.kt), [RunReconciler.kt](./RunReconciler.kt)): Run-sync client and single-flight foreground replay reconciler.
- `LeaderboardFetcher`, `MapTerritoryFetcher`, `ViewportBounds`, `ViewportChangeDetector`, `RecommendationFetcher`, `CoachFetcher` ([LeaderboardFetcher.kt](./LeaderboardFetcher.kt), [MapTerritoryFetcher.kt](./MapTerritoryFetcher.kt), [RecommendationFetcher.kt](./RecommendationFetcher.kt), [CoachFetcher.kt](./CoachFetcher.kt)): Sealed-outcome REST fetchers.
- `CoachCache`, `LiveCoachStore`, `CoachDisplaySelector`, `CoachDisplay`, `CoachForegroundCoordinator` ([CoachCache.kt](./CoachCache.kt), [LiveCoachStore.kt](./LiveCoachStore.kt), [CoachDisplaySelector.kt](./CoachDisplaySelector.kt), [CoachForegroundCoordinator.kt](./CoachForegroundCoordinator.kt)): Pull/push coach state management and freshness selection.
- `CoachingWsClient`, `CoachingWsStatus`, `CoachingWsMessage`, `CoachingWsMessageParser`, `CoachingSocket`, `CoachingSocketCallbacks`, `CoachingSocketFactory`, `OkHttpCoachingSocketFactory`, `coachingWsUrl` ([CoachingWsClient.kt](./CoachingWsClient.kt), [OkHttpCoachingSocketFactory.kt](./OkHttpCoachingSocketFactory.kt)): Authenticated WebSocket receive/reconnect client and OkHttp adapter.
- Subdirectory: [./models/README.md](./models/README.md) — Wire DTOs and `RunSyncPayloadCodec`.

## Invariants
- `[FitQuestApiClient.kt:create]`: `BackendBaseUrlInterceptor` is registered before `authInterceptor`; read timeout is 45s to exceed the backend LLM timeout.
- `[CoachCache.kt:fetch]`, `[LiveCoachStore.kt:publish]`: Fail closed when `AccountScopeGuard.isActive()` is false; `CoachCache` tracks a monotonic `generation` counter so in-flight responses from a previous account are discarded after `clear()`.
- `[CoachingWsClient.kt:runLoop]`: Bounded exponential backoff on unexpected disconnects/handshake failures, but stops immediately without retry on WebSocket close code `1008` (`WS_CLOSE_POLICY_VIOLATION`).
- `[CoachFetcher.kt:fetchCoachMessage]`, `[CoachingWsMessageParser.kt:parse]`: Responses require non-blank `message` and non-null `recommendation`; `CancellationException` is rethrown in `CoachFetcher`.
- `[RunReconciler.kt:reconcileUnsyncedRuns]`: Single-flight via `AtomicBoolean`; marks a session synced only after `RunSyncer.SyncOutcome.Success`.
- `[CoachForegroundCoordinator.kt:onForeground]`: Opens the live WebSocket channel before replaying unsynced runs, then refreshes the pull cache if a new run was credited.

## Side Effects
- Network I/O: Performs HTTP REST requests via Retrofit/OkHttp and maintains a persistent WebSocket connection (`/api/v1/ws/coaching`) when connected.
- Disk/DB mutations: `[RunReconciler.kt]` reads/updates `RunSessionRepository` and reads `HexRepository` on `Dispatchers.IO`.
- In-memory state: `[CoachCache.kt]` and `[LiveCoachStore.kt]` mutate `StateFlow` state; `[CoachingWsClient.kt]` launches coroutines on the injected `CoroutineScope`.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

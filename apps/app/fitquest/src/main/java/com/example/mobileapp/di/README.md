# di

## Overview
Koin dependency injection module wiring the FitQuest Android application's Room database, account-scoped repositories, authentication, runtime backend configuration, sensors, hex capture engine, active-run lifecycle, REST/WebSocket networking, TTS speech, and screen models.

## Interface
- `[AppModule.kt:appModule]` Public Koin `Module` providing singleton bindings for `FitQuestDatabase` and its DAOs (`hexDao`, `userDao`, `runSessionDao`, `dailyQuestDao`, `achievementDao`, `activeRunDao`), `IdentityProvider`, `AccountScopeGuard`, local repositories (`HexRepository`, `UserProfileRepository`, `RunSessionRepository`, `QuestRepository`, `AchievementRepository`, `ActiveRunRepository`), `HexIndexer`, runtime backend config (`BackendUrlPolicy`, `BackendEndpoint`, `BackendConfigCache`, `BackendConfigSource`, `BackendConfigResolver`), sensors (`StepSensorManager`, `LocationTrackingManager`), `HexCaptureEngine` / `RunSessionEngine`, `RunServiceLauncher` / `ActiveRunController` / `ActiveRunAccountScope`, auth (`TokenStore`, `SupabaseAuthClient`, `AuthSession`, `AccountScopeCoordinator`), OkHttp/Retrofit (`okhttp3.Interceptor`, `okhttp3.Authenticator`, `FitQuestApi`, `RunSyncer`, `RunReconciler`, `LeaderboardFetcher`, `MapTerritoryFetcher`, `RecommendationFetcher`, `CoachFetcher`, `CoachCache`), live coaching & TTS (`LiveCoachStore`, `CoachingWsClient`, `CoachForegroundCoordinator`, `CoachingSpeechGate`, `TtsSynthesizer`, `CoachingSpeechController`), and a `factory` binding for `CaptureScreenModel`.

## Invariants
- `[AppModule.kt:appModule]` `FitQuestDatabase` registers explicit migrations (`MIGRATION_2_3`, `MIGRATION_3_4`, `MIGRATION_4_5`, `MIGRATION_5_6`) and intentionally omits `fallbackToDestructiveMigration()` so schema mismatches fail loudly rather than dropping user history.
- `[AppModule.kt:appModule]` Interface-typed consumers must be bound under their declared interface types (`IdentityProvider`, `RunSessionEngine`, `RunServiceLauncher`, `ActiveRunAccountScope`, `okhttp3.Interceptor`, `okhttp3.Authenticator`, `TtsSynthesizer`, etc.) because Koin resolves `get()` by declared parameter type.
- `[AppModule.kt:appModule]` `okhttp3.Interceptor` (`AuthInterceptor`) and `okhttp3.Authenticator` (`TokenRefreshAuthenticator`) are singletons shared across both `FitQuestApi` and `CoachingWsClient` so 401 token refresh is single-flight across REST and WebSocket transports.
- `[AppModule.kt:appModule]` `CaptureScreenModel` is registered with `factory` (not `single`) so Voyager scopes and disposes its Orbit container with the screen lifecycle.
- `[AppModule.kt:remoteBackendConfigEnabled]` Remote backend config resolution is gated by `BuildConfig.BACKEND_REMOTE_CONFIG_ENABLED && (BuildConfig.DEBUG || REMOTE_CONFIG_ENABLED_IN_RELEASE)` (`REMOTE_CONFIG_ENABLED_IN_RELEASE = false`).

## Side Effects
- `[AppModule.kt:AppScope]` Allocates a process-wide `CoroutineScope(SupervisorJob() + Dispatchers.Default)` shared by `BackendConfigResolver`, `AccountScopeCoordinator`, `CoachingWsClient`, and `CoachingSpeechController`.
- `[AppModule.kt:appModule]` Opens the Room SQLite database (`fitquest.db`), configures `EncryptedTokenStore` and `PrefsBackendConfigCache`, builds `OkHttpClient` instances (including a WebSocket client with 30s ping interval), and binds `AndroidTtsSynthesizer` to the application `Context`.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

# Config (`core/config`)

## Overview
Runtime backend URL resolution and security policy for FitQuest. Reads an optional override from Supabase PostgREST (`app_config` table), validates it against an APK-compiled host allowlist (`BackendUrlPolicy`), caches accepted URLs in device-scoped `SharedPreferences`, and exposes the active URL via `BackendEndpoint`.

## Interface
- `BackendEndpoint` ([BackendEndpoint.kt](./BackendEndpoint.kt)): Thread-safe (`@Volatile`) holder of `current: String`, `defaultUrl: String`, `adoptValidated(candidate)`, and `resetToDefault()`.
- `BackendUrlPolicy` ([BackendUrlPolicy.kt](./BackendUrlPolicy.kt)): `validate(candidate)` enforcing scheme, credentials, query/fragment, port, and host allowlist rules and normalizing to a trailing-slash base URL.
- `BackendConfigResolver` ([BackendConfigResolver.kt](./BackendConfigResolver.kt)): Single-flight (`Mutex` + `completedAttempts`) coordinator with `start()`, `awaitResolved()`, and `refresh()` (`DEFAULT_TTL_MILLIS = 600_000L`, `DEFAULT_FETCH_TIMEOUT_MILLIS = 3_000L`).
- `BackendConfigSource`, `BackendConfigNotConfigured` ([BackendConfigSource.kt](./BackendConfigSource.kt)): Remote config source contract distinguishing `null` (withdrawn override) from thrown exceptions (lookup failure).
- `SupabaseBackendConfigSource` ([SupabaseBackendConfigSource.kt](./SupabaseBackendConfigSource.kt)): Unauthenticated PostgREST reader for `app_config` (`BACKEND_BASE_URL_KEY = "backend_base_url"`).
- `BackendConfigCache`, `CachedBackendUrl`, `PrefsBackendConfigCache` ([BackendConfigCache.kt](./BackendConfigCache.kt)): Device-scoped `SharedPreferences` cache (`fitquest_backend_config`).

## Invariants
- `[BackendUrlPolicy.kt:validate]`: Rejects non-http(s) schemes, `http://` when `allowInsecureScheme` is false, embedded credentials, queries/fragments, non-443 ports when `allowInsecureScheme` is false, and hosts outside `allowedHosts` (proper subdomain suffix for `.domain` entries).
- `[BackendEndpoint.kt:current]`: Never blocks, never throws, and is never blank; falls back to `defaultUrl` on withdrawal (`fetched == null`), and preserves the prior valid URL on validation refusal or fetch failure.
- `[BackendConfigResolver.kt:restoreFromCache]`: Re-validates cached URLs on read at construction; invalid cached entries are cleared.
- `[BackendConfigCache.kt]`: Device-scoped state — deliberately not cleared on user sign-out.

## Side Effects
- Network I/O: `[SupabaseBackendConfigSource.kt:fetchBackendBaseUrl]` performs unauthenticated `GET /rest/v1/app_config` calls with Supabase `apikey` header (5s connect/read timeouts).
- Disk I/O: `[PrefsBackendConfigCache.kt]` reads/writes `SharedPreferences` (`fitquest_backend_config`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

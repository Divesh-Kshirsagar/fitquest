# 0001 — Runtime-configurable backend URL

**Date:** 2026-10-14
**Status:** Implemented in the Android app; the Supabase side is NOT created yet (see *Migration implications*).

## Decision

The Android app resolves its backend base URL, at runtime, from a row in a
Supabase table (`app_config`, key `backend_base_url`), subject to a validation
policy compiled into the APK. The compiled `BuildConfig.BACKEND_BASE_URL` remains
the default and the fallback.

Concretely:

| Piece | Where | What it decides |
| --- | --- | --- |
| `BackendUrlPolicy` | `core/config` | Whether a candidate URL may be adopted at all |
| `BackendConfigSource` / `SupabaseBackendConfigSource` | `core/config` | What the remote says: a URL, no override, or "could not ask" |
| `BackendConfigCache` / `PrefsBackendConfigCache` | `core/config` | The last value that was accepted, across process deaths |
| `BackendEndpoint` | `core/config` | The one value in force; read by transports, never blocks |
| `BackendConfigResolver` | `core/config` | The only thing that changes `BackendEndpoint` |
| `BackendBaseUrlInterceptor` | `core/network` | Makes every REST request follow `BackendEndpoint` |
| `CoachingWsClient.urlProvider` | `core/network` | Makes every socket connect follow `BackendEndpoint` |

## Reason

The backend URL was a `buildConfigField`, so moving the backend — a Railway
service rename, a redeploy under a new project, a move to a custom domain — meant
rebuilding and redistributing the APK, and every installed copy would keep
pointing at the old host in the meantime. That had already gone wrong: the
`railway` flavour shipped `fitquest-api-production.up.railway.app`, a host that
no longer exists and answers `{"status":"error","code":404,"message":"Application
not found"}`, so the shipped default was a dead server.

Supabase was chosen as the configuration source over the alternatives for one
structural reason: it is the only source whose address is *already* compiled into
the app (`SUPABASE_URL`, for Auth) and which needs **no session** to read. Every
other candidate was circular or added a provider:

* `GET /api/v1/config` on our own backend needs the backend's URL to fetch the
  backend's URL — the exact chicken-and-egg this feature is about;
* a GitHub gist or a CDN is one more service to keep alive, and one more place
  for the URL to be wrong;
* a Supabase **Edge Function** was rejected in favour of the **table**: the value
  is public by construction (it is in every APK and an unauthenticated `curl`
  returns it), so a function's indirection buys no confidentiality while costing
  a second deployable artifact, a Deno runtime and a deploy step in the very
  workflow the feature exists to remove. A row is changed in the dashboard and is
  live immediately. There is no `supabase/` tooling in this repo, so a function
  would also be the first thing of its kind here.

## The security control, which is the whole design

A remote value decides which host receives every request's
`Authorization: Bearer <user access token>`. An unchecked one is not a
misconfiguration — it is a token-exfiltration primitive. So:

* `BackendUrlPolicy` runs on **every** candidate before adoption: https only (in
  a build that forbids cleartext), no userinfo, no query or fragment, no
  non-default port, and the host must be on `ALLOWED_BACKEND_HOSTS`.
* The allowlist is **compiled into the APK** and never fetched, so it cannot be
  widened by the same channel it constrains. It is a suffix list
  (`.up.railway.app`), so an ordinary Railway rename needs no new APK; a custom
  domain still does, which is the price of having the list at all.
* A refused value is **ignored, not fatal**: the previous value stays in force,
  and the value is not cached. `BackendEndpoint` cannot hold anything the policy
  rejected, so "never fall back to an unrelated development server" is structural
  rather than a rule to remember.
* Only the **publishable anon key** reaches the APK, as before, and the config
  read sends nothing else — no user bearer token, no service-role key. What the
  row may be read by is decided by RLS against the `anon` role.
* The value is a URL, never a secret, and the table must never be given one.

## Affected entities and components

* **Build config** — `build.gradle.kts` gains, per backend flavour,
  `ALLOWED_BACKEND_HOSTS`, `BACKEND_ALLOWS_INSECURE` and
  `BACKEND_REMOTE_CONFIG_ENABLED`; the `railway` `BACKEND_BASE_URL` is corrected
  from the dead host named above. `BACKEND_BASE_URL` in `apps/app/.env` is now
  read only by the `local` flavour.
* **DI** — five bindings in `AppModule.kt` (`BackendUrlPolicy`, `BackendEndpoint`,
  `BackendConfigCache`, `BackendConfigSource`, `BackendConfigResolver`), plus new
  arguments to the `FitQuestApi` and `CoachingWsClient` bindings.
* **Transports** — `FitQuestApiClient.create` takes a `BackendEndpoint` and
  installs `BackendBaseUrlInterceptor` FIRST (before the bearer interceptor, so
  the token is attached to the URL that will actually be used);
  `CoachingWsClient` takes `urlProvider: () -> String` instead of `url: String`.
* **Startup** — `FitQuestApp.onCreate` starts one background refresh;
  `MainActivity.resolveStartScreen` awaits only the first-ever resolution.
* **Supabase Auth** — `supabaseProjectUrl` normalization is extracted to
  `core/auth/SupabaseProjectUrl.kt` and now shared with the PostgREST config
  client (`/auth/v1/` vs `/rest/v1/`); `ApiKeyInterceptor` moves to
  `core/auth/SupabaseApiKey.kt` and becomes `internal`, so "which header
  identifies the project" has one definition.
* **Unchanged on purpose** — the session, token refresh, account isolation and
  the fail-closed account-scope guards. The config read needs no session, so it
  cannot deadlock against `AuthSession`; and the cached URL is device state, not
  account state, so `AccountScopeCoordinator` must **not** clear it (clearing it
  on sign-out would mean the next sign-in could not find the server).

## Validation implications

Focused JVM tests, all network-free except where a `MockWebServer` is the point:

* `BackendUrlPolicyTest` — accept/reject matrix: schemes, userinfo, port, query
  and fragment, suffix vs exact allowlist entries, `evil-up.railway.app`,
  blank entries.
* `BackendConfigResolverTest` — cache-first adoption, failed fetch keeps the
  last-known-good, invalid remote value ignored and previous retained, an
  answered-with-nothing source returning to the compiled default and clearing
  the cache, never falling back to a development server, the timeout path, the
  cancellation path, one request per burst, and remote-disabled doing nothing.
* `SupabaseBackendConfigSourceTest` — the three outcomes distinguished on the
  wire, including **404 (table absent) is a failed lookup, not a withdrawal**,
  and the request carrying `apikey` and no `Authorization`.
* `BackendBaseUrlInterceptorTest` — on-the-wire rewrite: host, path and query;
  a compiled base path replaced rather than doubled; degradation to the compiled
  URL; and the HTTP and WebSocket derivations agreeing on host and port.
* `CoachingWsClientTest` — a changed backend URL is picked up by the next
  connect, and by a reconnect after an unexpected close, with no `disconnect()`.

## Migration implications

**The Supabase object does not exist yet.** This change is inert until it does:
with no table, the read 404s, which is a *failed lookup* — the app keeps its
compiled URL, which is the intended behaviour for the current state of the
database. Creating the table, its RLS policy and its `CHECK (value ~ '^https://')`
constraint is a separate, explicitly-approved step (Gate D), as is applying it in
the dashboard versus an Alembic migration — `apps/api` owns the schema and its
migrations, and this table is read by the Android app but written by neither.

Until the table exists and is populated, the feature's only observable effect is
a failed PostgREST request on the first launch of a `railway` debug build.

Staged rollout: `BACKEND_REMOTE_CONFIG_ENABLED` is true only for `railway`, and
`REMOTE_CONFIG_ENABLED_IN_RELEASE` in `AppModule.kt` is **false**, so no release
build honours a remote value until the path has been verified on a device. That
constant is a Kotlin value rather than a per-build-type `buildConfigField`
because AGP merges build-config fields with the product flavour winning over the
build type, so a release field would not reliably override a flavour field.

## Known limits, stated rather than discovered later

* A URL change reaches a running install on the next process start after the
  10-minute TTL, or immediately if the operator also clears the app's data. It is
  not a push. An already-open socket is not migrated; the next reconnect is.
* A build whose allowlist does not cover the new host cannot be moved by this
  mechanism. That is intentional.
* The cached URL lives in a plaintext `SharedPreferences` file
  (`fitquest_backend_config`), deliberately not in `EncryptedTokenStore`: a
  backend URL is public, and tying it to the keystore would make it vanish when
  the device's lock screen is removed, sending the app back to a compiled default
  for no security benefit.

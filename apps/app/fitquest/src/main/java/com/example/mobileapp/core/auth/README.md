# Auth (`core/auth`)

## Overview
Supabase-backed authentication, encrypted session persistence, and identity-scoping layer for FitQuest. Centralizes session state in `AuthSession` (implementing `IdentityProvider`), attaches bearer tokens via `AuthInterceptor`, handles single-flight 401 refresh via `TokenRefreshAuthenticator`, and encrypts persisted tokens at rest using Android Keystore + AES-256-GCM.

## Interface
- `AuthSession` ([AuthSession.kt](./AuthSession.kt)): Single source of truth for session state (`state: StateFlow<AuthState>`), `signIn`, `signUp`, `restore`, `signOut`, `refreshBlocking`, `accessToken()`, and `IdentityProvider` implementation.
- `IdentityProvider` ([IdentityProvider.kt](./IdentityProvider.kt)): Exposes `currentSubject(): String?` and `subject: Flow<String?>` (Supabase `auth.users.id`).
- `AuthTokens`, `AuthState` ([AuthTokens.kt](./AuthTokens.kt)): Token bundle (`isExpired` with 60s skew) and sealed UI auth state (`SignedOut`, `SignedIn`).
- `SupabaseAuthClient` ([SupabaseAuthClient.kt](./SupabaseAuthClient.kt)): Supabase Auth REST client with sealed `Outcome` and `SignUpOutcome` types.
- `TokenStore`, `InMemoryTokenStore`, `EncryptedTokenStore` ([TokenStore.kt](./TokenStore.kt), [EncryptedTokenStore.kt](./EncryptedTokenStore.kt)): Synchronous token storage interface, in-memory double, and Keystore-backed encrypted `SharedPreferences` store.
- `AuthInterceptor` ([AuthInterceptor.kt](./AuthInterceptor.kt)): OkHttp interceptor setting `Authorization: Bearer <token>` at call time.
- `TokenRefreshAuthenticator` ([TokenRefreshAuthenticator.kt](./TokenRefreshAuthenticator.kt)): OkHttp `Authenticator` handling 401 token refresh and retry.

## Invariants
- `[AuthSession.kt:signOut]`, `[AuthSession.kt:refreshBlocking]`: Only an explicit credential rejection (`SupabaseAuthClient.Outcome.InvalidCredentials`) clears the session; transient network/5xx errors preserve credentials.
- `[AuthSession.kt:lock]`: Token mutations and refreshes are synchronized under `lock` so concurrent 401s share a single refresh-token exchange (preventing rotated-token races) and `refreshBlocking` bounds waits to 20,000 ms.
- `[TokenRefreshAuthenticator.kt:authenticate]`: Enforces three loop-prevention guards: ignores requests without a bearer token, caps attempts at `MAX_ATTEMPTS = 2` via `priorResponse`, and refuses to retry if refresh returns the same token.
- `[AuthInterceptor.kt:intercept]`: Uses `.header()` (replacing any prior `Authorization` header) and reads `accessToken()` at call time.
- `[EncryptedTokenStore.kt:load]`: Never throws on keystore invalidation or corrupt ciphertext; clears unreadable entries and returns `null`, falling back to in-memory storage if the keystore cannot encrypt.
- `[AesGcmCodec.kt:encrypt]`: Generates a fresh 12-byte random IV per encryption with a 128-bit GCM authentication tag.

## Side Effects
- Network I/O: `[SupabaseAuthClient.kt]` calls Supabase Auth `/auth/v1/token` and `/auth/v1/signup` endpoints with the publishable `apikey` header (`ApiKeyInterceptor`).
- Disk & Keystore I/O: `[EncryptedTokenStore.kt]` generates/reads `fitquest.auth.session.v1` in `AndroidKeyStore` and writes encrypted session blobs to `SharedPreferences` (`fitquest_auth`).
- Blocking call: `[AuthSession.kt:refreshBlocking]` blocks the calling OkHttp thread via `runBlocking`.
- Logging: `[EncryptedTokenStore.kt]` logs warnings to `Log.w` (`EncryptedTokenStore`) without logging token contents.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)

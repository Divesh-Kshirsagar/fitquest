package com.example.mobileapp.core.auth

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * M11 (F-04) — the Supabase Auth endpoints the app uses, and nothing else.
 *
 * Two grants and one registration endpoint are modelled, all of which are
 * passwordless-secret-free from the client's point of view: the user's own
 * `password` grant (sign-in), `refresh_token` (re-authentication) and `signup`
 * (account creation, which the user's own password authorises). No
 * admin/user-management endpoints are reachable from the app, and the
 * service-role key is never present here — the Android build only ever carries
 * the PUBLISHABLE anon key, which is designed to be public and which grants
 * nothing on its own.
 *
 * Registration deliberately lives here, on the Supabase client, and NOT on the
 * FitQuest backend: the user's password is a credential for the IDENTITY
 * PROVIDER and is never something our own API needs to see, hold or forward.
 * This interface has no path to `FitQuestApi` — see `NoPasswordLeakSourceTest`.
 */
internal interface SupabaseAuthApi {

    @POST("token")
    suspend fun passwordGrant(
        @Query("grant_type") grantType: String,
        @Body body: PasswordGrantBody,
    ): SupabaseTokenDto

    @POST("token")
    suspend fun refreshGrant(
        @Query("grant_type") grantType: String,
        @Body body: RefreshGrantBody,
    ): SupabaseTokenDto

    /**
     * Create an account. `POST /auth/v1/signup`.
     *
     * Takes the email and password in the body and nothing else — no
     * `grant_type`, no redirect, so the response shape is decided entirely by
     * the project's email-confirmation setting: a session when confirmation is
     * off, a bare user when it is on. Both are modelled on
     * [SupabaseSignUpDto].
     */
    @POST("signup")
    suspend fun signUp(@Body body: SignUpBody): SupabaseSignUpDto

    companion object {
        const val GRANT_PASSWORD = "password"
        const val GRANT_REFRESH_TOKEN = "refresh_token"
    }
}

internal data class PasswordGrantBody(
    val email: String,
    val password: String,
)

internal data class RefreshGrantBody(
    val refresh_token: String,
)

internal data class SignUpBody(
    val email: String,
    val password: String,
)

/**
 * Wire shape of a successful `POST /auth/v1/token`.
 *
 * Every field is nullable because this is untrusted network input that Gson
 * populates by reflection: a missing JSON key would otherwise leave a non-null
 * Kotlin field silently null and crash later, far from the cause.
 * [SupabaseAuthClient] validates the fields it needs and refuses the response
 * if they are absent, so a malformed body is a clean failure rather than a
 * `NullPointerException` at the call site.
 */
internal data class SupabaseTokenDto(
    val access_token: String? = null,
    val refresh_token: String? = null,
    val token_type: String? = null,
    val expires_in: Long? = null,
    val expires_at: Long? = null,
    val user: SupabaseUserDto? = null,
)

internal data class SupabaseUserDto(
    val id: String? = null,
    val email: String? = null,
)

/**
 * Wire shape of `POST /auth/v1/signup`, which has **two** legitimate 2xx shapes
 * depending on the project's email-confirmation setting:
 *
 *  * confirmation OFF → a full session, identical to the token endpoint, so the
 *    `access_token`/`refresh_token`/`expires_*`/`user` fields are populated;
 *  * confirmation ON  → no session at all. GoTrue returns the created user, and
 *    whether it is nested under `user` or returned at the top level varies by
 *    version, so both are modelled ([user] and the bare [id]/[email]) and
 *    either counts as "the account exists, now go and confirm it".
 *
 * Every field is nullable for the same reason as [SupabaseTokenDto]: Gson fills
 * this by reflection from untrusted input, so a missing key must read as
 * "absent", not as a silently-null non-null Kotlin field. The caller decides
 * which shape it got; nothing here throws.
 */
internal data class SupabaseSignUpDto(
    val access_token: String? = null,
    val refresh_token: String? = null,
    val token_type: String? = null,
    val expires_in: Long? = null,
    val expires_at: Long? = null,
    val user: SupabaseUserDto? = null,
    // The confirmation-required shape: a bare user object at the top level.
    val id: String? = null,
    val email: String? = null,
)

/**
 * The error body Supabase attaches to a rejected signup.
 *
 * A signup can fail for reasons the user can act on — the email is taken, the
 * password is too weak, the address is malformed — and GoTrue distinguishes
 * them with `error_code` while older/proxied responses only carry prose in
 * `msg`/`message`/`error_description`. All of them are read, all are nullable,
 * and [SupabaseAuthClient] falls back to the HTTP status when it recognises
 * none: an unrecognised error is reported as a server error, never as a crash
 * and never as a wrong-password message.
 */
internal data class SupabaseAuthErrorDto(
    val error_code: String? = null,
    val error: String? = null,
    val msg: String? = null,
    val message: String? = null,
    val error_description: String? = null,
)

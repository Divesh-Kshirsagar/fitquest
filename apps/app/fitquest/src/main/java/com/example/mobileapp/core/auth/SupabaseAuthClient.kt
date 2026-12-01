package com.example.mobileapp.core.auth

import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * M11 (F-04) — talks to Supabase Auth and maps every outcome, including every
 * failure, to an explicit value.
 *
 * The mapping is the point. A sign-in attempt has four genuinely different
 * failures and the UI must tell them apart:
 *
 *  * [Outcome.InvalidCredentials] — the password is wrong. Tell the user.
 *  * [Outcome.NetworkError] — we never reached Supabase. Retrying may work;
 *    telling the user their password is wrong would be a lie.
 *  * [Outcome.ServerError] — Supabase answered, badly (5xx, or 429 rate limit).
 *  * [Outcome.NotConfigured] — the build has no SUPABASE_URL/anon key. This is
 *    a build error, not a user error.
 *
 * Nothing here logs, echoes or stores a password, and the access/refresh tokens
 * travel only inside the returned [AuthTokens] — never into a log line, an
 * exception message, or the UI state.
 */
class SupabaseAuthClient internal constructor(
    private val api: SupabaseAuthApi,
    private val configured: Boolean,
    private val nowEpochSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
) {

    sealed interface Outcome {

        /** Supabase issued a session. */
        data class Success(val tokens: AuthTokens) : Outcome

        /**
         * Supabase rejected the credential: a wrong password on sign-in, or a
         * refresh token that is expired, revoked or already rotated. For a
         * refresh this means the session is over — the caller signs out.
         */
        object InvalidCredentials : Outcome

        /** The build is missing SUPABASE_URL / the publishable anon key. */
        object NotConfigured : Outcome

        /** Supabase answered with an error status we do not treat as a rejection. */
        data class ServerError(val status: Int) : Outcome

        /** The request never completed — no connectivity, DNS, TLS or timeout. */
        object NetworkError : Outcome

        /**
         * A 2xx body that does not carry the fields a session needs. Kept
         * separate from [ServerError] because it means the contract changed,
         * not that the server is unwell.
         */
        object MalformedResponse : Outcome
    }

    /**
     * The result of a registration attempt.
     *
     * Deliberately a **separate** type from [Outcome] rather than more cases on
     * it. Signup and sign-in share only one outcome; everything else differs,
     * and merging them would let a caller handle "wrong password" for a call
     * that can never produce it — while the compiler stayed quiet about the
     * case it actually can produce. Keeping them apart means the `when` in the
     * signup screen is exhaustive over exactly the outcomes signup has.
     *
     * The two success shapes are the whole of requirement 5. Supabase decides
     * between them from the project's email-confirmation setting, and this type
     * is where that decision becomes explicit instead of being guessed at from
     * a half-populated session.
     */
    sealed interface SignUpOutcome {

        /**
         * The account was created AND a session was issued — the project has
         * email confirmation turned off. The user is signed in and continues
         * straight into the app through the ordinary [AuthSession] path.
         */
        data class SessionCreated(val tokens: AuthTokens) : SignUpOutcome

        /**
         * The account was created but cannot be used yet: Supabase sent a
         * confirmation email and issued no session. This is a **success**, not
         * an error — the only correct response is to tell the user to go and
         * confirm, and route them back to sign in.
         */
        object ConfirmationRequired : SignUpOutcome

        /**
         * An account already exists for this email. Worth its own outcome
         * because the fix is different from every other failure: the user
         * should sign in (or reset the password), not retype the form.
         */
        object EmailAlreadyRegistered : SignUpOutcome

        /** Supabase rejected the password as too weak for the project's policy. */
        object WeakPassword : SignUpOutcome

        /** Supabase rejected the address as malformed. */
        object InvalidEmail : SignUpOutcome

        /** The build is missing SUPABASE_URL / the publishable anon key. */
        object NotConfigured : SignUpOutcome

        /** Supabase answered with an error status we do not treat as a rejection. */
        data class ServerError(val status: Int) : SignUpOutcome

        /** The request never completed — no connectivity, DNS, TLS or timeout. */
        object NetworkError : SignUpOutcome

        /**
         * A 2xx body that is neither a session nor an identifiable user, so
         * there is no way to tell whether an account was created. Reported
         * honestly rather than assumed to be either, because "check your email"
         * for an account that was never made sends the user to wait for a
         * message that will not arrive.
         */
        object MalformedResponse : SignUpOutcome
    }

    /** Sign in with the user's own email and password (the `password` grant). */
    suspend fun signInWithPassword(email: String, password: String): Outcome {
        if (!configured) return Outcome.NotConfigured
        return call {
            api.passwordGrant(
                SupabaseAuthApi.GRANT_PASSWORD,
                PasswordGrantBody(email = email.trim(), password = password),
            )
        }
    }

    /**
     * Register a new account, and report which of the two success shapes came
     * back (see [SignUpOutcome]).
     *
     * The password travels to Supabase and nowhere else. It is not put in a log
     * line, an exception message or a UI state here, and this class holds no
     * reference to the FitQuest backend — the credential belongs to the identity
     * provider, and our API has no use for it.
     *
     * Failure classification is deliberately NOT the sign-in one. A 400 from the
     * token endpoint means "wrong password"; a 400 from signup means one of
     * several things the user can act on differently, so the body's
     * `error_code` is read to tell them apart — and every step of that reading
     * is total, so a duplicate-account or weak-password rejection is a value the
     * screen renders, never an exception that reaches the top of the app.
     */
    suspend fun signUp(email: String, password: String): SignUpOutcome {
        if (!configured) return SignUpOutcome.NotConfigured
        return try {
            api.signUp(SignUpBody(email = email.trim(), password = password)).toSignUpOutcome()
        } catch (e: HttpException) {
            mapSignUpError(e)
        } catch (e: JsonParseException) {
            SignUpOutcome.MalformedResponse
        } catch (e: MalformedJsonException) {
            SignUpOutcome.MalformedResponse
        } catch (e: IOException) {
            SignUpOutcome.NetworkError
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SignUpOutcome.MalformedResponse
        }
    }

    /**
     * Exchange a refresh token for a new session (the `refresh_token` grant).
     *
     * [fallbackUserId]/[fallbackEmail] carry the identity we already know. A
     * refresh response is not contractually required to repeat the `user`
     * object, and treating a missing one as a malformed response would sign a
     * perfectly valid user out — so the identity is kept from the session we
     * already hold. If the response DOES carry a user id it wins: it is the
     * server's word, and a mismatch would mean we were refreshing someone
     * else's token, which must never be silently adopted.
     */
    suspend fun refresh(
        refreshToken: String,
        fallbackUserId: String?,
        fallbackEmail: String?,
    ): Outcome {
        if (!configured) return Outcome.NotConfigured
        return call(
            fallbackUserId = fallbackUserId,
            fallbackEmail = fallbackEmail,
        ) {
            api.refreshGrant(
                SupabaseAuthApi.GRANT_REFRESH_TOKEN,
                RefreshGrantBody(refresh_token = refreshToken),
            )
        }
    }

    private suspend fun call(
        fallbackUserId: String? = null,
        fallbackEmail: String? = null,
        request: suspend () -> SupabaseTokenDto,
    ): Outcome = try {
        val dto = request()
        dto.toTokens(fallbackUserId, fallbackEmail)?.let { Outcome.Success(it) }
            ?: Outcome.MalformedResponse
    } catch (e: HttpException) {
        mapHttpError(e)
    } catch (e: JsonParseException) {
        // A body we could not make sense of. The server answered — it just
        // answered something this client does not understand — so this is a
        // changed contract, NOT a connectivity problem: telling the user to
        // check their connection would send them to fix the wrong thing.
        Outcome.MalformedResponse
    } catch (e: MalformedJsonException) {
        // Gson's malformed-JSON failure is an IOException, so it has to be
        // caught ahead of the transport case below or it would be reported as
        // a network error. (Retrofit hands the body straight to the type
        // adapter, which does not wrap it the way Gson.fromJson would.)
        Outcome.MalformedResponse
    } catch (e: IOException) {
        // Includes timeouts, TLS failures and a dropped connection: the request
        // did not complete.
        Outcome.NetworkError
    } catch (e: CancellationException) {
        // Structured concurrency must not be swallowed: a cancelled sign-in is
        // not a malformed response, it is the caller going away.
        throw e
    } catch (e: Exception) {
        // Anything else the converter can raise for a body of the wrong shape —
        // a JSON array where an object was expected surfaces as an
        // IllegalStateException, for instance.
        Outcome.MalformedResponse
    }

    /**
     * Supabase signals a rejected credential with 400 (bad password, bad/expired
     * refresh token) and 401 in some gateway configurations. Both mean the same
     * thing to the caller. 429 is a rate limit and must NOT be shown as a wrong
     * password — it is retryable.
     */
    private fun mapHttpError(e: HttpException): Outcome = when (e.code()) {
        400, 401, 403 -> Outcome.InvalidCredentials
        else -> Outcome.ServerError(e.code())
    }

    /**
     * Classify a rejected signup.
     *
     * The body's `error_code` is what separates the failures a user can act on
     * from one another; the HTTP status alone cannot, because GoTrue reports
     * "email already registered", "password too weak" and "address malformed"
     * alike as 400/422.
     *
     * An unrecognised error — including one whose body could not be read at all
     * — falls through to [SignUpOutcome.ServerError]. That is the deliberate
     * direction to fail in: the screen renders it as a generic retryable
     * failure, whereas guessing would let us tell someone their email is taken
     * when we do not actually know that.
     */
    private fun mapSignUpError(e: HttpException): SignUpOutcome {
        val code = readAuthError(e)
            ?.let { it.error_code ?: it.error }
            .orEmpty()
            .trim()
            .lowercase()

        return when (code) {
            "user_already_exists", "email_exists", "email_taken" ->
                SignUpOutcome.EmailAlreadyRegistered
            "weak_password" -> SignUpOutcome.WeakPassword
            "email_address_invalid", "validation_failed" -> SignUpOutcome.InvalidEmail
            // Its own code, but the same retryable meaning as the status.
            "over_email_send_rate_limit", "over_request_rate_limit" ->
                SignUpOutcome.ServerError(429)
            else -> SignUpOutcome.ServerError(e.code())
        }
    }

    /**
     * The error body, or null when there is not a readable one.
     *
     * Never throws, and that is the entire point: `errorBody()` is absent on a
     * response with no body, `string()` throws on a truncated one, and Gson
     * throws on a body that is not JSON. All three are ordinary occurrences on
     * an error path, and none of them is allowed to become a crash — which is
     * exactly what "duplicate-account and weak-password errors must not crash
     * the app" requires, since the interesting error bodies are the ones most
     * likely to be proxied or rewritten by something in front of Supabase.
     */
    private fun readAuthError(e: HttpException): SupabaseAuthErrorDto? = runCatching {
        val body = e.response()?.errorBody()?.string()
        if (body.isNullOrBlank()) null
        else Gson().fromJson(body, SupabaseAuthErrorDto::class.java)
    }.getOrNull()

    private fun SupabaseTokenDto.toTokens(
        fallbackUserId: String?,
        fallbackEmail: String?,
    ): AuthTokens? = assembleTokens(
        accessToken = access_token,
        refreshToken = refresh_token,
        expiresAt = expires_at,
        expiresIn = expires_in,
        userId = user?.id?.trim()?.takeIf { it.isNotEmpty() }
            ?: fallbackUserId?.trim()?.takeIf { it.isNotEmpty() },
        email = user?.email?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackEmail,
    )

    /**
     * Which of the two legitimate signup shapes this body is — or neither.
     *
     * The test is "did the response attempt to carry a session at all", not
     * "does it carry a complete one". A body with an access token and no
     * refresh token has attempted a session and failed to finish it — a
     * contract change, and emphatically not a pending account. Only a response
     * with NEITHER token field is a candidate for confirmation-required, and
     * even then it has to name a user to be believed.
     */
    private fun SupabaseSignUpDto.toSignUpOutcome(): SignUpOutcome {
        val hasAccess = !access_token.isNullOrBlank()
        val hasRefresh = !refresh_token.isNullOrBlank()

        if (hasAccess || hasRefresh) {
            val tokens = assembleTokens(
                accessToken = access_token,
                refreshToken = refresh_token,
                expiresAt = expires_at,
                expiresIn = expires_in,
                userId = user?.id?.trim()?.takeIf { it.isNotEmpty() }
                    ?: id?.trim()?.takeIf { it.isNotEmpty() },
                email = user?.email?.trim()?.takeIf { it.isNotEmpty() } ?: email,
            )
            return tokens?.let { SignUpOutcome.SessionCreated(it) }
                ?: SignUpOutcome.MalformedResponse
        }

        // No session at all: the confirmation-required shape, but only if the
        // body actually names somebody. A 2xx that names nobody means the
        // contract changed, and answering "check your email" would send the
        // user off to wait for a message that nothing is going to send.
        val identified = listOf(user?.id, id, user?.email, email).any { !it.isNullOrBlank() }
        return if (identified) SignUpOutcome.ConfirmationRequired
        else SignUpOutcome.MalformedResponse
    }

    /**
     * The one place a session is assembled from wire fields.
     *
     * Sign-in, refresh and signup all return the same
     * `access_token`/`refresh_token`/`expires_*` shape, and three copies of
     * "which of these are required" is three places for them to drift apart.
     * Returns null when the body does not carry everything a usable session
     * needs; each caller turns that into its own "malformed" outcome.
     */
    private fun assembleTokens(
        accessToken: String?,
        refreshToken: String?,
        expiresAt: Long?,
        expiresIn: Long?,
        userId: String?,
        email: String?,
    ): AuthTokens? {
        val access = accessToken?.trim().orEmpty()
        val refresh = refreshToken?.trim().orEmpty()
        val id = userId?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (access.isEmpty() || refresh.isEmpty()) return null

        // Supabase sends `expires_at` as an absolute epoch second; `expires_in`
        // is the fallback for responses that only carry the relative form.
        val expiry = expiresAt ?: expiresIn?.let { nowEpochSeconds() + it } ?: return null

        return AuthTokens(
            accessToken = access,
            refreshToken = refresh,
            expiresAtEpochSeconds = expiry,
            userId = id,
            email = email,
        )
    }

    companion object {

        /** Fast enough to fail visibly; long enough to survive a slow mobile network. */
        private const val CONNECT_TIMEOUT_SECONDS = 10L
        private const val READ_TIMEOUT_SECONDS = 20L

        /**
         * Placeholder used when the build is unconfigured. Retrofit rejects a
         * blank base URL at construction, and a misconfigured build should
         * surface as [Outcome.NotConfigured] at sign-in — not as a crash in
         * Koin's startup graph, which would take the whole app down.
         */
        private const val PLACEHOLDER_BASE_URL = "https://unconfigured.invalid/auth/v1/"

        /**
         * Builds the Supabase Auth client from the build's SUPABASE_URL and
         * publishable anon key.
         *
         * This client deliberately carries NONE of the backend client's auth
         * machinery: no bearer interceptor (there is no session yet — that is
         * what these calls create) and no 401 refresh authenticator (refreshing
         * in response to a failed refresh is an infinite loop). Its only header
         * is Supabase's `apikey`, which identifies the PROJECT, not the user,
         * and is public by design.
         */
        fun create(
            supabaseUrl: String,
            anonKey: String,
            nowEpochSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
        ): SupabaseAuthClient {
            val baseUrl = supabaseAuthBaseUrl(supabaseUrl)
            val key = anonKey.trim()
            val http = OkHttpClient.Builder()
                .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .apply {
                    if (key.isNotEmpty()) addInterceptor(ApiKeyInterceptor(key))
                }
                .build()

            val api = Retrofit.Builder()
                .baseUrl(baseUrl ?: PLACEHOLDER_BASE_URL)
                .client(http)
                .addConverterFactory(GsonConverterFactory.create(Gson()))
                .build()
                .create(SupabaseAuthApi::class.java)

            return SupabaseAuthClient(
                api = api,
                configured = baseUrl != null && key.isNotEmpty(),
                nowEpochSeconds = nowEpochSeconds,
            )
        }
    }
}

package com.example.mobileapp.core.auth

import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response as RetrofitResponse

/**
 * M11 — what registration does to the session.
 *
 * The requirement this file exists for is that signup adds a way to *obtain* a
 * session, not a second kind of session. So the assertions are not "signup
 * returned tokens" but "the session afterwards is indistinguishable from one
 * created by signing in": the same [AuthState], the same store, the same bearer
 * value, and the same refresh path still working afterwards.
 *
 * The other half is the case the UI must not get wrong: when Supabase answers
 * with a pending account instead of a session, nothing may be adopted. In
 * particular a signup attempt must not be able to destroy a session that
 * already exists — there is no token to install, so there is nothing to
 * replace.
 */
class AuthSessionSignUpTest {

    private val now = 1_000_000L
    private val user = "11111111-1111-4111-8111-111111111111"
    private val email = "newrunner@example.com"

    private class ScriptedAuthApi(
        private val onSignUp: () -> SupabaseSignUpDto = {
            throw AssertionError("unexpected signup")
        },
        private val onRefresh: () -> SupabaseTokenDto = {
            throw AssertionError("unexpected refresh grant")
        },
    ) : SupabaseAuthApi {

        override suspend fun passwordGrant(
            grantType: String,
            body: PasswordGrantBody,
        ): SupabaseTokenDto = throw AssertionError("unexpected password grant")

        override suspend fun refreshGrant(
            grantType: String,
            body: RefreshGrantBody,
        ): SupabaseTokenDto = onRefresh()

        override suspend fun signUp(body: SignUpBody): SupabaseSignUpDto = onSignUp()
    }

    private fun httpError(code: Int, body: String = "{}"): Nothing = throw HttpException(
        RetrofitResponse.error<Any>(code, body.toResponseBody("application/json".toMediaType()))
    )

    /** The shape Supabase returns when email confirmation is OFF. */
    private fun sessionDto(access: String = "access-new"): SupabaseSignUpDto = SupabaseSignUpDto(
        access_token = access,
        refresh_token = "refresh-new",
        token_type = "bearer",
        expires_in = 3600,
        user = SupabaseUserDto(id = user, email = email),
    )

    /** The shape Supabase returns when email confirmation is ON. */
    private fun pendingDto(): SupabaseSignUpDto = SupabaseSignUpDto(id = user, email = email)

    private fun session(api: ScriptedAuthApi, store: TokenStore): AuthSession = AuthSession(
        client = SupabaseAuthClient(api = api, configured = true, nowEpochSeconds = { now }),
        store = store,
        nowEpochSeconds = { now },
    )

    // ── A signup that produced a session ────────────────────────────────────

    @Test
    fun `a signup that returns a session signs the user in`() = runBlocking {
        val store = InMemoryTokenStore()
        val session = session(ScriptedAuthApi(onSignUp = { sessionDto() }), store)

        val outcome = session.signUp(email, "hunter2secret")

        assertTrue(outcome is SupabaseAuthClient.SignUpOutcome.SessionCreated)
        assertEquals(
            "registering must leave the app in the same signed-in state as signing in",
            AuthState.SignedIn(user, email),
            session.state.value,
        )
        assertEquals("access-new", session.accessToken())
        assertEquals("refresh-new", session.currentTokens()?.refreshToken)
        assertEquals(
            "the new session must be persisted, or it is lost on process death",
            "access-new",
            store.load()?.accessToken,
        )
        assertEquals(
            "the new account must be the identity the rest of the app scopes by",
            user,
            session.currentSubject(),
        )
    }

    @Test
    fun `an adopted signup session is refreshed exactly like a signed-in one`() = runBlocking {
        // Requirement: "after verified login, the existing JWT/session flow must
        // remain unchanged". The way to show that is to drive the flow that
        // already existed — a refresh through the refresh_token grant — and see
        // it work on a session that registration created.
        val store = InMemoryTokenStore()
        val api = ScriptedAuthApi(
            onSignUp = { sessionDto() },
            onRefresh = {
                SupabaseTokenDto(
                    access_token = "access-refreshed",
                    refresh_token = "refresh-rotated",
                    token_type = "bearer",
                    expires_in = 3600,
                    user = SupabaseUserDto(id = user, email = email),
                )
            },
        )
        val session = session(api, store)

        session.signUp(email, "hunter2secret")
        val refreshed = session.refreshBlocking(failedAccessToken = "access-new")

        assertEquals("access-refreshed", refreshed)
        assertEquals("access-refreshed", session.accessToken())
        assertEquals(
            "the rotated refresh token must be persisted, or the next refresh fails",
            "refresh-rotated",
            store.load()?.refreshToken,
        )
    }

    @Test
    fun `a signup that returns a session replaces whatever session was there`() = runBlocking {
        // Signing up while signed in is unusual but must not be ambiguous: the
        // new account wins outright.
        val old = AuthTokens(
            accessToken = "access-old",
            refreshToken = "refresh-old",
            expiresAtEpochSeconds = now + 3600,
            userId = "99999999-9999-4999-8999-999999999999",
            email = "someone.else@example.com",
        )
        val store = InMemoryTokenStore(old)
        val session = session(ScriptedAuthApi(onSignUp = { sessionDto() }), store)

        session.signUp(email, "hunter2secret")

        assertEquals(AuthState.SignedIn(user, email), session.state.value)
        assertEquals("access-new", session.accessToken())
    }

    // ── A signup that produced a pending account ────────────────────────────

    @Test
    fun `a pending account adopts nothing and leaves the app signed out`() = runBlocking {
        val store = InMemoryTokenStore()
        val session = session(ScriptedAuthApi(onSignUp = { pendingDto() }), store)

        val outcome = session.signUp(email, "hunter2secret")

        assertEquals(SupabaseAuthClient.SignUpOutcome.ConfirmationRequired, outcome)
        assertEquals(AuthState.SignedOut, session.state.value)
        assertNull("no token may be invented for an unverified account", session.accessToken())
        assertNull(store.load())
        assertNull(session.currentSubject())
    }

    @Test
    fun `a pending account does not disturb a session that already exists`() = runBlocking {
        // The failure this guards against is a signup that cannot produce a
        // session nonetheless clearing the one in hand — a user who tries to
        // register a second account and gets signed out of their first.
        val existing = AuthTokens(
            accessToken = "access-live",
            refreshToken = "refresh-live",
            expiresAtEpochSeconds = now + 3600,
            userId = "99999999-9999-4999-8999-999999999999",
            email = "already.signed.in@example.com",
        )
        val store = InMemoryTokenStore(existing)
        val session = session(ScriptedAuthApi(onSignUp = { pendingDto() }), store)

        session.signUp("another@example.com", "hunter2secret")

        assertEquals(
            AuthState.SignedIn("99999999-9999-4999-8999-999999999999", "already.signed.in@example.com"),
            session.state.value,
        )
        assertEquals("access-live", session.accessToken())
        assertNotNull(store.load())
    }

    // ── Rejections ──────────────────────────────────────────────────────────

    @Test
    fun `a rejected signup leaves the app signed out and stores nothing`() = runBlocking {
        val store = InMemoryTokenStore()
        val session = session(
            ScriptedAuthApi(onSignUp = { httpError(400, """{"error_code":"user_already_exists"}""") }),
            store,
        )

        val outcome = session.signUp(email, "hunter2secret")

        assertEquals(SupabaseAuthClient.SignUpOutcome.EmailAlreadyRegistered, outcome)
        assertEquals(AuthState.SignedOut, session.state.value)
        assertNull(store.load())
    }

    @Test
    fun `a rejected signup cannot end an existing session`() = runBlocking {
        // Only the issuer rejecting a REFRESH token ends a session. A refused
        // signup is not that, and signing the user out because registration of
        // some other account failed would be a bug users feel as "the app keeps
        // forgetting me".
        val existing = AuthTokens(
            accessToken = "access-live",
            refreshToken = "refresh-live",
            expiresAtEpochSeconds = now + 3600,
            userId = "99999999-9999-4999-8999-999999999999",
            email = "already.signed.in@example.com",
        )
        val store = InMemoryTokenStore(existing)
        val session = session(
            ScriptedAuthApi(onSignUp = { httpError(422, """{"error_code":"weak_password"}""") }),
            store,
        )

        val outcome = session.signUp("another@example.com", "short")

        assertEquals(SupabaseAuthClient.SignUpOutcome.WeakPassword, outcome)
        assertEquals("access-live", session.accessToken())
        assertEquals("refresh-live", store.load()?.refreshToken)
    }
}

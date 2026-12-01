package com.example.mobileapp.core.auth

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * M11 — registration against a real HTTP server.
 *
 * MockWebServer rather than a scripted Retrofit interface for the same reason
 * as [SupabaseAuthClientTest]: the things worth asserting are on the wire — the
 * endpoint, the `apikey` header, the ABSENCE of a bearer, and that the password
 * travels in the body of a request to Supabase and to nothing else.
 *
 * The failure cases are the centre of this file. A signup can be refused for
 * several reasons that the user must be told apart — the address is taken, the
 * password is too weak, the address is malformed — and GoTrue reports all of
 * them as 400/422 with the distinction only in the body. Getting that mapping
 * wrong is not a crash; it is worse, because it tells the user to fix the wrong
 * thing. So every classification below is pinned, including the ones that must
 * NOT be guessed at.
 */
class SupabaseSignUpClientTest {

    private lateinit var server: MockWebServer

    /** A fixed clock so `expires_in` arithmetic is exact, not "about now". */
    private var now = 1_000_000L

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client(): SupabaseAuthClient = SupabaseAuthClient.create(
        supabaseUrl = server.url("/").toString(),
        anonKey = "anon-key",
        nowEpochSeconds = { now },
    )

    /** The shape returned when email confirmation is OFF: a full session. */
    private fun sessionJson(
        access: String = "access-1",
        refresh: String = "refresh-1",
        userId: String = "11111111-1111-4111-8111-111111111111",
        email: String = "newrunner@example.com",
    ): String = """
        {"access_token":"$access","token_type":"bearer","expires_in":3600,
         "refresh_token":"$refresh","user":{"id":"$userId","email":"$email"}}
    """.trimIndent()

    /**
     * The shape returned when email confirmation is ON: the created user and no
     * session. GoTrue has returned this both bare and wrapped, so both are used
     * below.
     */
    private fun pendingUserJson(
        userId: String = "22222222-2222-4222-8222-222222222222",
        email: String = "newrunner@example.com",
    ): String = """{"id":"$userId","email":"$email","confirmation_sent_at":"2026-09-17T10:00:00Z"}"""

    /** GoTrue's modern error shape, where the distinction lives in `error_code`. */
    private fun errorJson(errorCode: String, msg: String): String =
        """{"code":400,"error_code":"$errorCode","msg":"$msg"}"""

    // ── The two success shapes ──────────────────────────────────────────────

    @Test
    fun `a signup that returns a session yields the tokens`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(sessionJson()))

        val outcome = client().signUp("newrunner@example.com", "hunter2secret")

        assertTrue(
            "a signup that returned a session must be SessionCreated, was $outcome",
            outcome is SupabaseAuthClient.SignUpOutcome.SessionCreated,
        )
        val tokens = (outcome as SupabaseAuthClient.SignUpOutcome.SessionCreated).tokens
        assertEquals("access-1", tokens.accessToken)
        assertEquals("refresh-1", tokens.refreshToken)
        assertEquals("11111111-1111-4111-8111-111111111111", tokens.userId)
        assertEquals("newrunner@example.com", tokens.email)
        assertEquals(now + 3600, tokens.expiresAtEpochSeconds)
    }

    @Test
    fun `the request posts to signup with the credentials and no bearer`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody(sessionJson()))

        client().signUp("newrunner@example.com", "hunter2secret")

        val recorded = server.takeRequest()
        assertEquals("/auth/v1/signup", recorded.path)
        assertEquals("anon-key", recorded.getHeader("apikey"))
        // This client CREATES sessions; carrying one would also re-enter the 401
        // authenticator and loop.
        assertNull(recorded.getHeader("Authorization"))

        val body = recorded.body.readUtf8()
        assertTrue(body.contains("\"email\":\"newrunner@example.com\""))
        assertTrue(body.contains("\"password\":\"hunter2secret\""))
        // No grant_type: signup is not a grant, and sending one would make the
        // request look like a token exchange to anything inspecting it.
        assertTrue(!body.contains("grant_type"))
    }

    @Test
    fun `a signup with no session is confirmation-required, not a failure`() = runBlocking {
        // The project has email confirmation turned on. Supabase created the
        // account and issued no session; that is a SUCCESS with a next step, and
        // reporting it as an error would tell a user whose account now exists
        // that signing up failed.
        server.enqueue(MockResponse().setResponseCode(200).setBody(pendingUserJson()))

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.ConfirmationRequired,
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    @Test
    fun `a pending user nested under user is also confirmation-required`() = runBlocking {
        // Some GoTrue versions wrap the created user instead of returning it
        // bare. Both mean the same thing, so both must be recognised — reading
        // only one shape would report a created account as a malformed response.
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"user":{"id":"22222222-2222-4222-8222-222222222222",
                    "email":"newrunner@example.com"}}"""
            )
        )

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.ConfirmationRequired,
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    // ── The rejections a user can act on ────────────────────────────────────

    @Test
    fun `a duplicate account is reported as already registered, not as a generic error`() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody(errorJson("user_already_exists", "User already registered"))
        )

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.EmailAlreadyRegistered,
            client().signUp("taken@example.com", "hunter2secret"),
        )
    }

    @Test
    fun `a weak password is reported as weak, not as a duplicate account`() = runBlocking {
        // The distinction is the whole point of reading error_code: both arrive
        // as a 400, and acting on the wrong one sends the user to reset a
        // password instead of choosing a longer one.
        server.enqueue(
            MockResponse().setResponseCode(422)
                .setBody(errorJson("weak_password", "Password should be at least 6 characters"))
        )

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.WeakPassword,
            client().signUp("newrunner@example.com", "short"),
        )
    }

    @Test
    fun `a rejected address is reported as an invalid email`() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody(errorJson("email_address_invalid", "Email address is invalid"))
        )

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.InvalidEmail,
            client().signUp("not-an-address", "hunter2secret"),
        )
    }

    @Test
    fun `a generic validation_failed is reported as an invalid email`() = runBlocking {
        // Older GoTrue collapses malformed-address and other validation errors
        // into this one code. It is the only such code the client maps to a
        // specific field, and the client has already checked the password
        // locally, so the address is the overwhelmingly likely subject.
        server.enqueue(
            MockResponse().setResponseCode(422)
                .setBody(errorJson("validation_failed", "Unable to validate email address"))
        )

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.InvalidEmail,
            client().signUp("not-an-address", "hunter2secret"),
        )
    }

    @Test
    fun `the confirmation-mail rate limit is retryable, not a field error`() = runBlocking {
        // Supabase rate-limits confirmation mails with its own error code. It
        // must not be shown as "that email is taken" — nothing about the input
        // is wrong, and waiting fixes it.
        server.enqueue(
            MockResponse().setResponseCode(429)
                .setBody(errorJson("over_email_send_rate_limit", "Email rate limit exceeded"))
        )

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.ServerError(429),
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    // ── The ones that must NOT be guessed at ────────────────────────────────

    @Test
    fun `an unrecognised error code is a server error, not a guessed rejection`() = runBlocking {
        // A code this client has never seen. The one thing it must not do is
        // claim the email is taken, or the password is weak, on no evidence.
        server.enqueue(
            MockResponse().setResponseCode(400)
                .setBody(errorJson("something_new", "A rejection we do not model"))
        )

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.ServerError(400),
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    @Test
    fun `an error body that is not json does not crash and is a server error`() = runBlocking {
        // A proxy or gateway in front of Supabase answers with HTML. Parsing it
        // must not throw out of signUp — this is the "must not crash the app"
        // requirement, on the path where it is most likely to be exercised.
        server.enqueue(MockResponse().setResponseCode(400).setBody("<html>400 Bad Request</html>"))

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.ServerError(400),
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    @Test
    fun `an empty error body does not crash and is a server error`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(400).setBody(""))

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.ServerError(400),
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    @Test
    fun `a json body of the wrong shape does not crash and is a server error`() = runBlocking {
        // An array where an object was expected: Gson raises IllegalStateException,
        // which is neither an IOException nor a JsonParseException.
        server.enqueue(MockResponse().setResponseCode(400).setBody("""["nope"]"""))

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.ServerError(400),
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    @Test
    fun `a 2xx that names nobody is malformed, not confirmation-required`() = runBlocking {
        // The dangerous misreading: assuming "no session" means "check your
        // email". If the body names no user there is no evidence an account was
        // created, and the user would be sent to wait for a mail that is never
        // coming.
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"token_type":"bearer"}"""))

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.MalformedResponse,
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    @Test
    fun `a session missing its refresh token is malformed, not a confirmation`() = runBlocking {
        // Half a session is not a session and is not a pending account either.
        server.enqueue(
            MockResponse().setResponseCode(200)
                .setBody("""{"access_token":"access-1","expires_in":3600,
                    "user":{"id":"11111111-1111-4111-8111-111111111111"}}""")
        )

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.MalformedResponse,
            client().signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    // ── Transport and configuration ─────────────────────────────────────────

    @Test
    fun `an unreachable server is a network error`() = runBlocking {
        val client = client()
        server.shutdown()

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.NetworkError,
            client.signUp("newrunner@example.com", "hunter2secret"),
        )
    }

    @Test
    fun `an unconfigured build fails without touching the network`() = runBlocking {
        val unconfigured = SupabaseAuthClient.create(supabaseUrl = "", anonKey = "")

        assertEquals(
            SupabaseAuthClient.SignUpOutcome.NotConfigured,
            unconfigured.signUp("newrunner@example.com", "hunter2secret"),
        )
        assertEquals(0, server.requestCount)
    }
}

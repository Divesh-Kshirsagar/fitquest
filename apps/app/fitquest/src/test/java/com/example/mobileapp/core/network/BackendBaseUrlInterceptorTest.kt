package com.example.mobileapp.core.network

import com.example.mobileapp.core.config.BackendEndpoint
import com.example.mobileapp.core.config.BackendUrlPolicy
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * The rewriter that makes the backend URL runtime-configurable, asserted on the
 * wire.
 *
 * The whole feature rests on this one interceptor being the only thing that
 * decides which host a request is for, so these tests check the bytes that
 * actually arrived: which server, which path, which query. A rewriter that
 * doubled a base path, dropped a query or kept sending to the previous host
 * would still pass every test that only inspected the `BackendEndpoint`.
 *
 * The endpoint here is built with the `local` flavour's policy shape (any host,
 * cleartext allowed) because MockWebServer speaks plain http on a loopback port.
 * That shape is irrelevant to what is under test — the rewriter reads
 * `endpoint.current` and knows nothing about the policy.
 */
class BackendBaseUrlInterceptorTest {

    private lateinit var server: MockWebServer
    private lateinit var secondServer: MockWebServer

    private val policy = BackendUrlPolicy(allowedHosts = emptyList(), allowInsecureScheme = true)

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        secondServer = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
        secondServer.shutdown()
    }

    private fun endpoint(defaultUrl: String = PLACEHOLDER) = BackendEndpoint(defaultUrl, policy)

    /**
     * Sends [requestUrl] through the rewriter and returns what [target] received.
     *
     * [placeholderBaseUrl] is what Retrofit would have been built with; the
     * request is built from it too, exactly as Retrofit resolves a relative
     * path, so the prefix arithmetic is exercised rather than assumed.
     */
    private fun send(
        endpoint: BackendEndpoint,
        requestUrl: String,
        placeholderBaseUrl: String = PLACEHOLDER,
        target: MockWebServer = server,
    ): RecordedRequest {
        target.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
        OkHttpClient.Builder()
            .addInterceptor(BackendBaseUrlInterceptor(endpoint, placeholderBaseUrl))
            .build()
            .newCall(Request.Builder().url(requestUrl).build())
            .execute()
            .close()
        return target.takeRequest()
    }

    // ── The host is the endpoint's ───────────────────────────────────────────

    @Test
    fun `a request lands on the endpoint's host, not the compiled one`() {
        val endpoint = endpoint()
        endpoint.adoptValidated(server.url("/").toString())

        val recorded = send(endpoint, "$PLACEHOLDER" + "api/v1/coach")

        assertEquals("/api/v1/coach", recorded.path)
        assertEquals(server.url("/").host, recorded.requestUrl?.host)
        assertEquals(server.port, recorded.requestUrl?.port)
    }

    @Test
    fun `a request follows the endpoint when the URL changes`() {
        // The point of the feature: no client is rebuilt, no dependency is
        // recreated — the same interceptor instance sends the second request
        // somewhere else.
        val endpoint = endpoint()
        val interceptor = BackendBaseUrlInterceptor(endpoint, PLACEHOLDER)

        endpoint.adoptValidated(server.url("/").toString())
        sendThrough(interceptor, "$PLACEHOLDER" + "api/v1/leaderboard", target = server)
        assertEquals("/api/v1/leaderboard", server.takeRequest().path)

        endpoint.adoptValidated(secondServer.url("/").toString())
        sendThrough(interceptor, "$PLACEHOLDER" + "api/v1/leaderboard", target = secondServer)
        assertEquals("/api/v1/leaderboard", secondServer.takeRequest().path)

        // The first host saw the first request and nothing after the move.
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `the query string survives the rewrite`() {
        val endpoint = endpoint()
        endpoint.adoptValidated(server.url("/").toString())

        val recorded = send(
            endpoint,
            "$PLACEHOLDER" + "api/v1/map/viewport?min_lat=1.5&max_lng=2.5&zoom=14",
        )

        assertEquals("/api/v1/map/viewport?min_lat=1.5&max_lng=2.5&zoom=14", recorded.path)
    }

    // ── Path handling ────────────────────────────────────────────────────────

    @Test
    fun `the compiled base path is replaced, not prepended`() {
        // Retrofit resolves a relative path against its base URL, so the request
        // already carries that base path. Prepending the target's would produce
        // `/gateway/gateway/api/v1/coach` — a 404 a long way from the line that
        // caused it.
        val placeholder = "http://placeholder.invalid/gateway/"
        val endpoint = endpoint(defaultUrl = placeholder)
        endpoint.adoptValidated(server.url("/").toString())

        val recorded = send(
            endpoint = endpoint,
            requestUrl = placeholder.toHttpUrl().resolve("api/v1/coach").toString(),
            placeholderBaseUrl = placeholder,
        )

        assertEquals("/api/v1/coach", recorded.path)
    }

    @Test
    fun `a target base path is applied`() {
        val endpoint = endpoint()
        endpoint.adoptValidated(server.url("/v2/").toString())

        val recorded = send(endpoint, "$PLACEHOLDER" + "api/v1/coach")

        assertEquals("/v2/api/v1/coach", recorded.path)
    }

    @Test
    fun `a target base path replaces a compiled one`() {
        val placeholder = "http://placeholder.invalid/gateway/"
        val endpoint = endpoint(defaultUrl = placeholder)
        endpoint.adoptValidated(server.url("/v2/").toString())

        val recorded = send(
            endpoint = endpoint,
            requestUrl = placeholder.toHttpUrl().resolve("api/v1/coach").toString(),
            placeholderBaseUrl = placeholder,
        )

        assertEquals("/v2/api/v1/coach", recorded.path)
    }

    @Test
    fun `a root-served request is not given a doubled slash`() {
        val endpoint = endpoint()
        endpoint.adoptValidated(server.url("/").toString())

        val recorded = send(endpoint, "$PLACEHOLDER" + "health")

        assertEquals("/health", recorded.path)
    }

    // ── Degradation ──────────────────────────────────────────────────────────

    @Test
    fun `an unparseable endpoint leaves the request on the compiled url`() {
        // Reaching this means [BackendEndpoint] itself was misconfigured — it is
        // never validated, because it is already in the APK. The request must
        // still go somewhere real: the URL Retrofit was built with, which is why
        // the placeholder and the compiled default are the same value rather
        // than an `.invalid` host.
        val compiled = server.url("/").toString()
        val endpoint = endpoint(defaultUrl = "not a url")

        val recorded = send(endpoint, "$compiled" + "api/v1/coach", placeholderBaseUrl = compiled)

        assertEquals("/api/v1/coach", recorded.path)
        assertEquals(server.port, recorded.requestUrl?.port)
    }

    // ── HTTP and WebSocket agree, from one value ─────────────────────────────

    @Test
    fun `the websocket url names the same host and port as the rewritten request`() {
        // One resolved URL, used by both transports. The REST side goes through
        // the rewriter; the WS side goes through `coachingWsUrl`. Neither may
        // drift from the other, because a socket pointed at one host while REST
        // talks to another is a live-coaching outage that looks like a backend
        // bug — and the two derivations live in different files.
        val endpoint = endpoint()
        endpoint.adoptValidated(server.url("/").toString())

        val recorded = send(endpoint, "$PLACEHOLDER" + "api/v1/coach")

        assertEquals(
            "ws://${recorded.requestUrl?.host}:${recorded.requestUrl?.port}/api/v1/ws/coaching",
            coachingWsUrl(endpoint.current),
        )
    }

    @Test
    fun `a secure endpoint gives the websocket wss on the same default port`() {
        val endpoint = endpoint()
        endpoint.adoptValidated("https://fitquestv1-production.up.railway.app/")

        // 443 is omitted rather than spelled out, and `wss` is derived from
        // `https` rather than from a second configured value.
        assertEquals("https://fitquestv1-production.up.railway.app/", endpoint.current)
        assertEquals(
            "wss://fitquestv1-production.up.railway.app/api/v1/ws/coaching",
            coachingWsUrl(endpoint.current),
        )
    }

    private fun sendThrough(
        interceptor: BackendBaseUrlInterceptor,
        requestUrl: String,
        target: MockWebServer = server,
    ) {
        target.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
        OkHttpClient.Builder()
            .addInterceptor(interceptor)
            .build()
            .newCall(Request.Builder().url(requestUrl).build())
            .execute()
            .close()
    }

    private companion object {
        /** Stands in for a flavour's compiled `BACKEND_BASE_URL`. */
        const val PLACEHOLDER = "http://placeholder.invalid/"
    }
}

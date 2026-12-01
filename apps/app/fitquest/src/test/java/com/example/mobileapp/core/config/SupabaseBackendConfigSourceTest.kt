package com.example.mobileapp.core.config

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * The remote source's side of the contract in [BackendConfigSource].
 *
 * The three outcomes are not interchangeable, and every test here is really
 * about which one a given server response produces. Confusing "the operator
 * withdrew the URL" with "we could not ask" is the mistake that either makes a
 * withdrawal permanent or drops an install back to a compiled default every time
 * the phone enters a lift.
 */
class SupabaseBackendConfigSourceTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    /** A source that answers from a canned list instead of over the wire. */
    private fun sourceReturning(rows: List<AppConfigRowDto>) =
        SupabaseBackendConfigSource(FakeConfigApi { rows }, configured = true, key = KEY)

    private class FakeConfigApi(
        private val rows: () -> List<AppConfigRowDto>,
    ) : SupabaseConfigApi {
        var lastKeyFilter: String? = null
            private set
        var lastSelect: String? = null
            private set

        override suspend fun getConfig(keyFilter: String, select: String): List<AppConfigRowDto> {
            lastKeyFilter = keyFilter
            lastSelect = select
            return rows()
        }
    }

    // ── An answered lookup ───────────────────────────────────────────────────

    @Test
    fun `a configured value is returned trimmed`() = runBlocking {
        val source = sourceReturning(listOf(AppConfigRowDto(value = "  $REMOTE \n")))

        assertEquals(REMOTE, source.fetchBackendBaseUrl())
    }

    @Test
    fun `an empty result set is no override, not a failure`() = runBlocking {
        // The row is absent — the operator withdrew it. This must be a null
        // return, not a throw: the resolver acts on the difference.
        assertNull(sourceReturning(emptyList()).fetchBackendBaseUrl())
    }

    @Test
    fun `a null or blank cell is no override`() = runBlocking {
        assertNull(sourceReturning(listOf(AppConfigRowDto(value = null))).fetchBackendBaseUrl())
        assertNull(sourceReturning(listOf(AppConfigRowDto(value = ""))).fetchBackendBaseUrl())
        assertNull(sourceReturning(listOf(AppConfigRowDto(value = "   "))).fetchBackendBaseUrl())
    }

    @Test
    fun `the query asks for the keyed row's value column only`() = runBlocking {
        // Pins the key against the string an operator has to type into the
        // table. A typo in either place produces the same silent symptom: no
        // override, compiled default, nothing obviously wrong.
        val api = FakeConfigApi { listOf(AppConfigRowDto(value = REMOTE)) }

        SupabaseBackendConfigSource(api, configured = true, key = KEY).fetchBackendBaseUrl()

        assertEquals("eq.$KEY", api.lastKeyFilter)
        assertEquals("value", api.lastSelect)
    }

    // ── A lookup that could not be completed ─────────────────────────────────

    @Test
    fun `a build with no supabase project reports that it could not ask`() = runBlocking {
        // Not "no override" — the distinction is the whole contract. The `local`
        // flavour has no Supabase project, and answering "withdrawn" there would
        // make a debug build clear its own cache on every launch.
        val thrown = runCatching { SupabaseBackendConfigSource.create("", "").fetchBackendBaseUrl() }

        assertTrue(
            "expected a failed lookup, got ${thrown.exceptionOrNull()}",
            thrown.exceptionOrNull() is BackendConfigNotConfigured,
        )
    }

    @Test
    fun `a 404 from the table is a failed lookup, not a withdrawal`() = runBlocking {
        // The table not existing yet — which is the state of the database until
        // the migration is applied — must leave whatever the install already has
        // in force. Reading it as a withdrawal would drop every user back to a
        // compiled URL, including one the operator has just retired.
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))
        val source = SupabaseBackendConfigSource.create(server.url("/").toString(), ANON_KEY)

        assertTrue(runCatching { source.fetchBackendBaseUrl() }.isFailure)
    }

    @Test
    fun `a 5xx is a failed lookup`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503))
        val source = SupabaseBackendConfigSource.create(server.url("/").toString(), ANON_KEY)

        assertTrue(runCatching { source.fetchBackendBaseUrl() }.isFailure)
    }

    @Test
    fun `a body that is not the expected shape is a failed lookup`() = runBlocking {
        // RLS returning something unexpected, or a proxy's HTML error page.
        server.enqueue(MockResponse().setResponseCode(200).setBody("<html>nope</html>"))
        val source = SupabaseBackendConfigSource.create(server.url("/").toString(), ANON_KEY)

        assertTrue(runCatching { source.fetchBackendBaseUrl() }.isFailure)
    }

    // ── On the wire ──────────────────────────────────────────────────────────

    @Test
    fun `the row is read from postgrest with the publishable key and no bearer token`() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody("""[{"value":"$REMOTE"}]""")
        )
        val source = SupabaseBackendConfigSource.create(server.url("/").toString(), ANON_KEY)

        assertEquals(REMOTE, source.fetchBackendBaseUrl())

        val recorded: RecordedRequest = server.takeRequest()
        assertEquals("/rest/v1/app_config", recorded.requestUrl?.encodedPath)
        assertEquals("eq.$KEY", recorded.requestUrl?.queryParameter("key"))
        assertEquals("value", recorded.requestUrl?.queryParameter("select"))
        // The publishable key identifies the project and confers no authority;
        // what this read may see is decided by RLS against the `anon` role.
        assertEquals(ANON_KEY, recorded.getHeader("apikey"))
        // No session exists yet at this point — a bearer header here would make
        // an unauthenticated read depend on a sign-in that has not happened.
        assertNull(recorded.getHeader("Authorization"))
    }

    @Test
    fun `a project url that already names the rest path is not doubled`() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(200).setBody("""[{"value":"$REMOTE"}]"""))
        val source = SupabaseBackendConfigSource.create(
            server.url("/rest/v1/").toString(),
            ANON_KEY,
        )

        assertEquals(REMOTE, source.fetchBackendBaseUrl())

        assertEquals("/rest/v1/app_config", server.takeRequest().requestUrl?.encodedPath)
    }

    private companion object {
        const val KEY = SupabaseBackendConfigSource.BACKEND_BASE_URL_KEY
        const val REMOTE = "https://fitquestv1-production.up.railway.app/"
        const val ANON_KEY = "sb_publishable_test_key"
    }
}

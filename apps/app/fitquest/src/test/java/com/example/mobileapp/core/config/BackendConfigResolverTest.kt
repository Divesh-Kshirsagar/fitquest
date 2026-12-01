package com.example.mobileapp.core.config

import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The decision logic that owns the backend URL.
 *
 * The failures guarded here are all quiet ones: an app that fell back to a
 * development server, a withdrawn override that was never withdrawn, an invalid
 * row that replaced a working host. None of them throws, and none of them is
 * visible in a log — so they are pinned here instead.
 */
class BackendConfigResolverTest {

    private companion object {
        const val COMPILED = "https://compiled.up.railway.app/"
        const val REMOTE = "https://fitquestv1-production.up.railway.app/"
        const val CACHED = "https://cached-install.up.railway.app/"
        const val NOW = 1_700_000_000_000L

        /** Matches the `railway` flavour: https only, Railway hosts only. */
        val POLICY = BackendUrlPolicy(listOf(".up.railway.app"), allowInsecureScheme = false)
    }

    // ── Fakes ────────────────────────────────────────────────────────────────

    private class FakeCache(var stored: CachedBackendUrl? = null) : BackendConfigCache {
        var loads = 0
            private set
        var saves = 0
            private set
        var clears = 0
            private set

        override fun load(): CachedBackendUrl? {
            loads++
            return stored
        }

        override fun save(value: CachedBackendUrl) {
            saves++
            stored = value
        }

        override fun clear() {
            clears++
            stored = null
        }
    }

    /** [fetch] is what the source does; the counters are how it is observed. */
    private class FakeSource(private val fetch: suspend () -> String?) : BackendConfigSource {
        val calls = AtomicInteger(0)

        override suspend fun fetchBackendBaseUrl(): String? {
            calls.incrementAndGet()
            return fetch()
        }
    }

    /** An endpoint plus the resolver built over it, so both can be asserted on. */
    private class Harness(
        val endpoint: BackendEndpoint,
        val cache: BackendConfigCache,
        val source: FakeSource,
        val resolver: BackendConfigResolver,
    )

    private fun harness(
        cache: BackendConfigCache = FakeCache(),
        source: FakeSource = FakeSource { null },
        remoteEnabled: Boolean = true,
        now: () -> Long = { NOW },
        ttlMillis: Long = BackendConfigResolver.DEFAULT_TTL_MILLIS,
        fetchTimeoutMillis: Long = BackendConfigResolver.DEFAULT_FETCH_TIMEOUT_MILLIS,
        scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined),
    ): Harness {
        val endpoint = BackendEndpoint(COMPILED, POLICY)
        return Harness(
            endpoint = endpoint,
            cache = cache,
            source = source,
            resolver = BackendConfigResolver(
                endpoint = endpoint,
                cache = cache,
                source = source,
                remoteEnabled = remoteEnabled,
                scope = scope,
                nowMillis = now,
                ttlMillis = ttlMillis,
                fetchTimeoutMillis = fetchTimeoutMillis,
            ),
        )
    }

    // ── Cache first, synchronously ───────────────────────────────────────────

    @Test
    fun `a cached url is in force before anything is fetched`() {
        val harness = harness(
            cache = FakeCache(CachedBackendUrl(CACHED, NOW - 60_000L)),
            source = FakeSource { REMOTE },
        )

        // Constructing the resolver is the whole of the cold-start path for a
        // returning user: no coroutine has run and no request has been spent.
        assertEquals(CACHED, harness.endpoint.current)
        assertEquals(0, harness.source.calls.get())
    }

    @Test
    fun `awaiting on a cached value spends no request`() = runBlocking {
        val harness = harness(
            cache = FakeCache(CachedBackendUrl(CACHED, NOW - 60_000L)),
            source = FakeSource { REMOTE },
        )

        harness.resolver.awaitResolved()

        assertEquals(CACHED, harness.endpoint.current)
        assertEquals(0, harness.source.calls.get())
    }

    @Test
    fun `a cached url the policy now refuses is dropped, not adopted`() {
        // A hand-edited prefs file, or a device restored onto a build whose
        // allowlist is narrower than the host it remembers. The compiled default
        // is the only safe answer, and the entry must not be left to be
        // re-rejected on every launch.
        val cache = FakeCache(CachedBackendUrl("https://evil.example.com/", NOW))
        val harness = harness(cache = cache)

        assertEquals(COMPILED, harness.endpoint.current)
        assertEquals(1, cache.clears)
        assertNull(cache.stored)
    }

    @Test
    fun `a cache that cannot be read leaves the compiled default in force`() {
        val throwingCache = object : BackendConfigCache {
            override fun load(): CachedBackendUrl? = throw IllegalStateException("storage gone")
            override fun save(value: CachedBackendUrl) = Unit
            override fun clear() = Unit
        }

        // Must not throw: a broken device degrades to the compiled default.
        assertEquals(COMPILED, harness(cache = throwingCache).endpoint.current)
    }

    // ── The first-ever resolution ────────────────────────────────────────────

    @Test
    fun `with nothing cached the first resolution fetches and adopts`() = runBlocking {
        val cache = FakeCache()
        val harness = harness(cache = cache, source = FakeSource { REMOTE })

        harness.resolver.awaitResolved()

        assertEquals(REMOTE, harness.endpoint.current)
        assertEquals(1, harness.source.calls.get())
        // Cached only after acceptance, and stamped from the injected clock.
        assertEquals(CachedBackendUrl(REMOTE, NOW), cache.stored)
    }

    @Test
    fun `a fetched url is normalized before it is adopted`() = runBlocking {
        val harness = harness(source = FakeSource { "  $REMOTE  " })

        harness.resolver.awaitResolved()

        assertEquals(REMOTE, harness.endpoint.current)
    }

    // ── Failure keeps what is already in force ───────────────────────────────

    @Test
    fun `a failed fetch leaves the cached url in force`() = runBlocking {
        val cache = FakeCache(CachedBackendUrl(CACHED, NOW))
        val harness = harness(cache = cache, source = FakeSource { throw IOException("offline") })

        harness.resolver.refresh()

        assertEquals(CACHED, harness.endpoint.current)
        // Nothing is known, so nothing changes — the cache is neither rewritten
        // nor cleared. Clearing it here is what would send a user in a lift back
        // to a compiled default that may be the wrong server entirely.
        assertEquals(0, cache.clears)
        assertEquals(0, cache.saves)
        assertEquals(CACHED, cache.stored?.url)
    }

    @Test
    fun `a failed fetch with nothing cached leaves the compiled default`() = runBlocking {
        val harness = harness(source = FakeSource { throw IOException("offline") })

        harness.resolver.awaitResolved()

        assertEquals(COMPILED, harness.endpoint.current)
    }

    @Test
    fun `a fetch that outlives its budget is abandoned`() = runBlocking {
        val harness = harness(
            source = FakeSource {
                delay(5_000)
                REMOTE
            },
            fetchTimeoutMillis = 20L,
        )

        // Returns rather than throwing: a slow lookup is a failed one.
        harness.resolver.awaitResolved()

        assertEquals(COMPILED, harness.endpoint.current)
    }

    @Test
    fun `losing the caller is not a failed lookup`() {
        // Cancellation means the caller went away; swallowing it would leave the
        // caller's own cancellation machinery waiting on a coroutine that has
        // quietly decided everything is fine. Asserted by catching it on the
        // resolver's own call rather than by letting it escape a runBlocking,
        // which has its own opinion about a cancelled coroutine.
        val harness = harness(source = FakeSource { throw CancellationException("gone") })
        val propagated = AtomicReference<Throwable?>()

        CoroutineScope(Dispatchers.Unconfined).launch {
            try {
                harness.resolver.refresh()
            } catch (t: Throwable) {
                propagated.set(t)
            }
        }

        assertTrue(
            "cancellation must propagate, got ${propagated.get()}",
            propagated.get() is CancellationException,
        )
    }

    // ── A changed remote value ───────────────────────────────────────────────

    @Test
    fun `a changed remote url is adopted and cached`() = runBlocking {
        val cache = FakeCache(CachedBackendUrl(CACHED, NOW - 60_000L))
        val harness = harness(cache = cache, source = FakeSource { REMOTE })

        harness.resolver.refresh()

        assertEquals(REMOTE, harness.endpoint.current)
        assertEquals(CachedBackendUrl(REMOTE, NOW), cache.stored)
        assertEquals(1, cache.saves)
    }

    @Test
    fun `an invalid remote url is ignored and the previous value is retained`() = runBlocking {
        // The case that matters most. The row is world-readable and remote, so a
        // value that fails the policy must cost nothing beyond a request that
        // did not help — and it must certainly not become the host that receives
        // every user's bearer token.
        val cache = FakeCache(CachedBackendUrl(CACHED, NOW))
        val harness = harness(cache = cache, source = FakeSource { "https://evil.example.com/" })

        harness.resolver.refresh()

        assertEquals(CACHED, harness.endpoint.current)
        assertEquals(0, cache.saves)
        assertEquals(CACHED, cache.stored?.url)
    }

    @Test
    fun `an invalid remote url never becomes a development server`() = runBlocking {
        // The explicit hazard: a LAN address is a plausible value for a row that
        // was written for the `local` flavour and read by a `railway` build.
        val harness = harness(source = FakeSource { "http://10.0.2.2:8000/" })

        harness.resolver.awaitResolved()

        assertEquals(COMPILED, harness.endpoint.current)
    }

    @Test
    fun `a cleartext remote url is refused by a build that forbids it`() = runBlocking {
        val harness = harness(
            source = FakeSource { "http://fitquestv1-production.up.railway.app/" },
        )

        harness.resolver.awaitResolved()

        assertEquals(COMPILED, harness.endpoint.current)
    }

    // ── A withdrawn override ─────────────────────────────────────────────────

    @Test
    fun `an answered-with-nothing source returns to the compiled default`() = runBlocking {
        // The source ANSWERED and has no override: the operator took the URL out
        // of service. Keeping the cached host here would pin a server that is
        // deliberately gone.
        val cache = FakeCache(CachedBackendUrl(CACHED, NOW))
        val harness = harness(cache = cache, source = FakeSource { null })

        harness.resolver.refresh()

        assertEquals(COMPILED, harness.endpoint.current)
        assertEquals(1, cache.clears)
        assertNull(cache.stored)
    }

    @Test
    fun `a blank row neither withdraws nor replaces the cached url`() = runBlocking {
        // `SupabaseBackendConfigSource` maps a blank cell to "no override"
        // upstream, so a real source never answers this way — but a candidate
        // the policy refuses must cost nothing, and "blank is invalid, not a
        // withdrawal" is the fail-safe reading: a whitespace-only row can never
        // be the thing that drops an install back to a compiled default that
        // might name a server the operator has retired.
        val cache = FakeCache(CachedBackendUrl(CACHED, NOW))
        val harness = harness(cache = cache, source = FakeSource { "   " })

        harness.resolver.refresh()

        assertEquals(CACHED, harness.endpoint.current)
        assertEquals(0, cache.clears)
        assertEquals(0, cache.saves)
    }

    // ── One request per burst ────────────────────────────────────────────────

    @Test
    fun `the startup kick refreshes when nothing is cached`() {
        // Unconfined: the launch runs on this thread, so the assertions below do
        // not race the background refresh.
        val harness = harness(source = FakeSource { REMOTE })

        harness.resolver.start()

        assertEquals(1, harness.source.calls.get())
        assertEquals(REMOTE, harness.endpoint.current)
    }

    @Test
    fun `the startup kick reuses a fresh cache without a request`() {
        val harness = harness(
            cache = FakeCache(CachedBackendUrl(CACHED, NOW - 60_000L)),
            source = FakeSource { REMOTE },
        )

        harness.resolver.start()

        // A relaunch a second after the last one is not a reason to ask again —
        // this is what stops a crash loop or a repeatedly tapped notification
        // from being a request each.
        assertEquals(0, harness.source.calls.get())
        assertEquals(CACHED, harness.endpoint.current)
    }

    @Test
    fun `the startup kick refreshes a stale cache`() {
        val harness = harness(
            cache = FakeCache(
                CachedBackendUrl(CACHED, NOW - BackendConfigResolver.DEFAULT_TTL_MILLIS - 1)
            ),
            source = FakeSource { REMOTE },
        )

        harness.resolver.start()

        assertEquals(1, harness.source.calls.get())
        assertEquals(REMOTE, harness.endpoint.current)
    }

    @Test
    fun `concurrent callers share one request`() = runBlocking {
        // The real race: FitQuestApp's start() and the first awaitResolved()
        // fire milliseconds apart, and a first-ever launch is exactly the case
        // where neither has a cached value to answer with. Without collapsing,
        // the one launch that must hit the network hits it twice.
        val source = FakeSource {
            delay(50)
            REMOTE
        }
        val harness = harness(
            source = source,
            scope = CoroutineScope(Dispatchers.Default),
        )

        listOf(
            async(Dispatchers.Default) { harness.resolver.refresh() },
            async(Dispatchers.Default) { harness.resolver.refresh() },
        ).awaitAll()

        assertEquals(1, source.calls.get())
        assertEquals(REMOTE, harness.endpoint.current)
    }

    @Test
    fun `a later sequential refresh still fetches`() = runBlocking {
        // Collapsing must not become permanent: the generation a caller reads is
        // current by the time it asks, so the next refresh is a real one.
        val source = FakeSource { REMOTE }
        val harness = harness(source = source)

        harness.resolver.refresh()
        harness.resolver.refresh()

        assertEquals(2, source.calls.get())
    }

    // ── Switched off entirely ────────────────────────────────────────────────

    @Test
    fun `a build with remote configuration disabled does nothing at all`() = runBlocking {
        // The `local` flavour, and every release build while the rollout is
        // staged. No cache read, no request, no background coroutine.
        val cache = FakeCache(CachedBackendUrl(CACHED, NOW))
        val harness = harness(
            cache = cache,
            source = FakeSource { REMOTE },
            remoteEnabled = false,
        )

        harness.resolver.start()
        harness.resolver.awaitResolved()
        harness.resolver.refresh()

        assertEquals(0, cache.loads)
        assertEquals(0, cache.saves)
        assertEquals(0, harness.source.calls.get())
        assertEquals(COMPILED, harness.endpoint.current)
    }
}

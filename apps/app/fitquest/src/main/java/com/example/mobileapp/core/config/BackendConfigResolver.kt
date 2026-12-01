package com.example.mobileapp.core.config

import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

/**
 * Decides the backend URL, and is the only thing allowed to change it.
 *
 * ### The shape of the decision
 *
 *  1. **Cache first, synchronously, at construction.** Whatever the last
 *     accepted remote value was is in force before any coroutine, any screen
 *     and any request — so a returning user's first call already goes to the
 *     right host, and an offline launch is unaffected. Re-validated on read,
 *     because a file on a device is only as trustworthy as the device.
 *  2. **One background refresh per process**, kicked from `FitQuestApp`, and
 *     skipped when the cached value is younger than [DEFAULT_TTL_MILLIS] — which
 *     is what stops a burst of relaunches from being a burst of requests.
 *  3. **Only the first-ever resolution waits.** With no cached value at all,
 *     nothing is known about which server to use, so the fetch is awaited
 *     (bounded) before the first backend call. With a cached value the await
 *     returns immediately and the refresh lands in the background, because
 *     pausing every launch on a network round trip to re-confirm a URL that
 *     changes about once a year is a bad trade.
 *
 * A URL change therefore reaches a running install on the next process start
 * after the TTL, or immediately if the operator also clears the cache — it is
 * not a push. Nothing here migrates a connection that is already open; the next
 * request and the next socket reconnect read the new value.
 *
 * ### What it will not do
 *
 * There is no fallback to any host other than the cached value and the compiled
 * default. A failed fetch, a malformed row, a host outside the allowlist or a
 * withdrawn override all leave the app pointed at one of those two — never at a
 * development server, and never at a value that failed validation. That property
 * is structural rather than a rule to remember: [BackendEndpoint] refuses
 * anything [BackendUrlPolicy] rejects, so no code path could adopt one.
 *
 * ### Ordering against the rest of the graph
 *
 * This depends on storage and on a Supabase client, and on **nothing** that
 * depends on the backend URL. Resolving it therefore cannot be circular: the
 * thing being configured is not an input to configuring it.
 */
class BackendConfigResolver(
    private val endpoint: BackendEndpoint,
    private val cache: BackendConfigCache,
    private val source: BackendConfigSource,
    /**
     * False for flavours that must never honour a remote value — see
     * `BACKEND_REMOTE_CONFIG_ENABLED`. When false this class does nothing at
     * all: no cache read, no request, and [endpoint] keeps its compiled URL.
     */
    private val remoteEnabled: Boolean,
    private val scope: CoroutineScope,
    private val nowMillis: () -> Long = { System.currentTimeMillis() },
    private val ttlMillis: Long = DEFAULT_TTL_MILLIS,
    private val fetchTimeoutMillis: Long = DEFAULT_FETCH_TIMEOUT_MILLIS,
) {

    private val lock = Mutex()

    /**
     * How many attempts have finished.
     *
     * Atomic, and deliberately read *outside* [lock]: a caller has to sample
     * this before it queues behind an attempt that is already running, or it
     * would see that attempt's own increment and fetch a second time — which is
     * precisely the duplicate [refresh] exists to collapse.
     */
    private val completedAttempts = AtomicInteger(0)

    /**
     * The cached value that is now in force, or null if there was none worth
     * adopting. Read once, at construction, so the answer cannot change
     * underneath the decisions below and the cache is not read twice.
     */
    private val cachedValue: CachedBackendUrl? =
        if (!remoteEnabled) null else restoreFromCache()

    /**
     * Start the process's background refresh.
     *
     * Called once from `FitQuestApp` — the same shape as
     * `CoachingSpeechController.start()`, and for the same reason: the object is
     * resolved at process start so its work is already under way before the
     * first screen asks for anything.
     */
    fun start() {
        if (!remoteEnabled) return

        // Inside the TTL the cached value stands, and no request is spent
        // re-confirming it. This is the only rate limit in the class, and it is
        // needed because a process start is not a rare event: a crash loop, a
        // user flicking between apps, or a run notification tapped repeatedly
        // would otherwise each cost a request.
        val cached = cachedValue
        if (cached != null && nowMillis() - cached.fetchedAtEpochMillis <= ttlMillis) return

        scope.launch { refresh() }
    }

    /**
     * Ensure a usable URL is in force, waiting only if nothing is known yet.
     *
     * Called once, at the top of the cold-start route, before anything can talk
     * to the backend.
     */
    suspend fun awaitResolved() {
        if (!remoteEnabled) return
        // A cached value is already in force and is the operator's last word;
        // re-confirming it is [start]'s job, off the startup path.
        if (cachedValue != null) return
        refresh()
    }

    /**
     * Ask the remote source and adopt what it says, if it is acceptable.
     *
     * Single-flight, not merely serialized: callers that arrive while a fetch is
     * already running share its outcome instead of queueing a second request
     * behind it.
     *
     * That distinction is the whole point here, because the two callers in the
     * process fire within milliseconds of each other — [start] from
     * `FitQuestApp.onCreate` and [awaitResolved] from the first screen's route
     * decision — and a first-ever launch is exactly the case where neither has a
     * cached value to answer with. Without this, the one launch that has to hit
     * the network is also the one that hits it twice. A later, sequential caller
     * still fetches: it reads a generation that no one has moved past.
     */
    suspend fun refresh() {
        if (!remoteEnabled) return

        // Sampled BEFORE the lock is taken, so a caller that was queued behind a
        // running attempt can see that the answer it wanted is already in force.
        val seen = completedAttempts.get()
        lock.withLock {
            if (completedAttempts.get() != seen) return
            try {
                fetchAndApply()
            } finally {
                // Counted even when the attempt decided nothing (a failure leaves
                // the previous value in force). It records that the question was
                // asked, which is all a waiting caller needs to know.
                completedAttempts.incrementAndGet()
            }
        }
    }

    private suspend fun fetchAndApply() {
        // A failure returns; a null that gets past this point therefore means
        // the source ANSWERED and has no override. Keeping those two apart is
        // the entire contract of BackendConfigSource, and collapsing them here
        // would quietly undo it.
        val fetched = try {
            withTimeout(fetchTimeoutMillis) { source.fetchBackendBaseUrl() }
        } catch (e: TimeoutCancellationException) {
            // Caught BEFORE CancellationException below, and it has to be:
            // TimeoutCancellationException IS a CancellationException, so the
            // generic branch would swallow our own timeout as the caller going
            // away and the timeout would read as a deliberate cancellation.
            return
        } catch (e: CancellationException) {
            // The caller went away. Not a failed lookup — propagate it.
            throw e
        } catch (t: Throwable) {
            // Offline, 5xx, unreadable body, malformed JSON, no Supabase
            // configured. Nothing is known, so nothing changes.
            return
        }

        if (fetched == null) {
            // The operator has withdrawn the URL. Forget the cached host, or it
            // would keep pinning a server that is deliberately out of service.
            endpoint.resetToDefault()
            runCatching { cache.clear() }
            return
        }

        // `adoptValidated` is the gate: a value it refuses leaves the previous
        // one in force and is NOT cached. This is the case that matters most —
        // the row is world-readable and remote, so anything that fails the
        // policy must cost nothing beyond a request that did not help.
        if (endpoint.adoptValidated(fetched)) {
            runCatching { cache.save(CachedBackendUrl(endpoint.current, nowMillis())) }
        }
    }

    /**
     * Read the cache and put a valid value in force.
     *
     * @return the adopted entry, or null if there was nothing usable. A
     *   present-but-rejected entry is dropped rather than left to be re-read
     *   and re-rejected on every launch.
     */
    private fun restoreFromCache(): CachedBackendUrl? {
        val cached = runCatching { cache.load() }.getOrNull() ?: return null
        if (endpoint.adoptValidated(cached.url)) return cached

        // A hand-edited file, or a device restored onto a build whose allowlist
        // is narrower than the host it remembers.
        runCatching { cache.clear() }
        return null
    }

    companion object {
        /**
         * How long a cached value stands without re-confirmation.
         *
         * Ten minutes: long enough that reopening the app a few times in a row
         * costs one request rather than one per launch, short enough that a
         * backend change reaches an install within the same working session it
         * was made in. It is not a correctness boundary — [awaitResolved] never
         * waits on a cached value, so a stale one blocks nothing.
         */
        const val DEFAULT_TTL_MILLIS = 10 * 60 * 1000L

        /**
         * Ceiling on the awaited fetch.
         *
         * Only ever spent on the first-ever resolution, when the compiled
         * default is the app's sole guess at its backend. Three seconds is
         * roughly a cold TLS handshake to Supabase on a mobile network; past
         * that the compiled value is a better answer than a longer splash.
         */
        const val DEFAULT_FETCH_TIMEOUT_MILLIS = 3_000L
    }
}

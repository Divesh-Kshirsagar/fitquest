package com.example.mobileapp.core.config

/**
 * The one place in the process that knows which backend the app is talking to.
 *
 * ### Why this is a separate object from the resolver
 *
 * Everything that *sends* needs the URL and nothing else: the OkHttp interceptor
 * reads it on every request, and the coaching WebSocket reads it on every
 * reconnect. Everything that *decides* the URL needs disk, the network and
 * coroutines. Splitting them means:
 *
 *  * the transport path resolves without a `Context`, so `AppModuleGraphTest`
 *    can still build `FitQuestApi` and `CoachingWsClient` in a plain JVM test —
 *    the test that exists because a DI wiring mistake once killed the app on
 *    launch and no other test could see it; and
 *  * nothing that reads the URL can accidentally block on a network call.
 *
 * ### Reading it is always cheap and always safe
 *
 * [current] never blocks, never throws and is never null. It starts at the
 * flavour's compiled backend and only ever moves to a value [BackendUrlPolicy]
 * has accepted. A caller therefore needs no null check, no suspend, and no
 * ordering guarantee — which is what makes it safe for the interceptor to read
 * on a request that `MainActivity.onStart` fired before the resolver had a
 * chance to finish. Such a request uses the compiled or cached URL; the next
 * one uses the refreshed value. There is no window in which a stale value is
 * *pinned*.
 */
class BackendEndpoint(
    /**
     * The flavour's compiled `BACKEND_BASE_URL`.
     *
     * Trusted as-is and never validated — see the class comment on
     * [BackendUrlPolicy] for why. It is also what a request falls back to if the
     * URL rewriter ever refused to parse [current], so it must always be a real
     * address rather than a placeholder host.
     */
    val defaultUrl: String,
    private val policy: BackendUrlPolicy,
) {

    /**
     * Deliberately not a `StateFlow`.
     *
     * Its readers are a request interceptor and a socket connect loop, both of
     * which ask "what is it *now*" at the moment they act and neither of which
     * wants to be woken by a change. A flow here would add a subscription
     * lifecycle to own and would still not answer the only question asked.
     */
    @Volatile
    private var resolved: String = defaultUrl

    /** The current backend base URL. Never blank, never unvalidated. */
    val current: String get() = resolved

    /**
     * Adopt [candidate] if the policy accepts it.
     *
     * Returns whether it was adopted. A refusal is not an error and is not
     * logged as one: it is the expected outcome for a malformed row, and the
     * whole point is that the previous value simply stays. Every caller mirrors
     * that — a refused remote value leaves the last-known-good in place rather
     * than falling back to anything else.
     */
    fun adoptValidated(candidate: String?): Boolean {
        val accepted = policy.validate(candidate) ?: return false
        resolved = accepted
        return true
    }

    /**
     * Go back to the compiled URL.
     *
     * Used for one specific signal: the remote source answered and has **no**
     * override. That is the operator withdrawing a URL, and the compiled value
     * becomes authoritative again — leaving the cache in place would keep
     * pinning a host that has been deliberately taken out of service.
     */
    fun resetToDefault() {
        resolved = defaultUrl
    }
}

package com.example.mobileapp.core.config

/**
 * Where the remote backend URL comes from.
 *
 * ### The three outcomes, and why two of them are not the same
 *
 *  * **a URL** — adopt it (subject to [BackendUrlPolicy]).
 *  * **null** — the source *answered*, and it has no override. This is the
 *    operator withdrawing a URL, so the compiled default becomes authoritative
 *    again and the cache must be cleared. Keeping the cached host here would
 *    pin a server that has deliberately been taken out of service.
 *  * **throws** — the source could not answer at all. Offline, 5xx, a timeout,
 *    a body we cannot read. Nothing is known, so nothing changes.
 *
 * Collapsing the last two into a single `null` return would be the tempting
 * simplification and it is the wrong one: it makes "the operator removed the
 * URL" and "the phone is in a lift" indistinguishable, and the code would have
 * to pick one behaviour for both. Picking "keep the cache" means a withdrawn
 * URL is never withdrawn; picking "clear the cache" means every tunnel the user
 * walks through drops the app back to a compiled default that may be wrong.
 *
 * So the difference is carried by the type system instead: a failed lookup
 * throws, and does not look like an answer.
 */
interface BackendConfigSource {

    /**
     * The configured backend base URL, or null when there is no override.
     *
     * Throws when the lookup could not be completed. Implementations must let
     * [kotlinx.coroutines.CancellationException] propagate untouched — a
     * cancelled fetch is the caller going away, not a failed one.
     */
    suspend fun fetchBackendBaseUrl(): String?
}

/** Thrown when the build has no Supabase project to ask. See [BackendConfigSource]. */
class BackendConfigNotConfigured : IllegalStateException(
    "This build has no SUPABASE_URL / publishable anon key, so the remote " +
        "backend configuration cannot be read."
)

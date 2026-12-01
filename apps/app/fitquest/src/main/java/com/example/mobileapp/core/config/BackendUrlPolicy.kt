package com.example.mobileapp.core.config

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Which backend URLs this build is willing to accept, and in what shape.
 *
 * ### Why this exists at all
 *
 * The backend URL is now readable from a Supabase row that any holder of the
 * publishable anon key can read. That is safe *only* because this class decides
 * what may be done with the value. Whatever `current` ends up naming receives
 * every request's `Authorization: Bearer <user access token>`, so an
 * unchecked remote URL would not be a misconfiguration — it would be a
 * token-exfiltration primitive, and a writable one, for anyone who could
 * influence that row.
 *
 * So this is the control that keeps a public configuration source from becoming
 * an open redirect. It runs on **every** candidate before it can be adopted,
 * and its allowlist is compiled into the APK (`ALLOWED_BACKEND_HOSTS`) — never
 * fetched, so it cannot be widened by the same channel it constrains.
 *
 * ### What it rejects, and why each one matters
 *
 *  * **A non-http(s) scheme.** `file://`, `javascript:` and friends have no
 *    meaning for a Retrofit base URL, and OkHttp would reject some of them only
 *    after the request had been built.
 *  * **`http://` in a release build.** Android already refuses cleartext there
 *    (see `src/debug/AndroidManifest.xml`), so accepting it would mean adopting
 *    a URL that cannot work and silently discarding the one that could.
 *  * **Credentials in the authority** (`https://user:pass@host/`). OkHttp would
 *    happily turn those into a Basic auth header and send them to whatever host
 *    the attacker named. A backend URL never carries them.
 *  * **A query or fragment.** Neither has a meaning on a base URL, and both are
 *    the shape of a value that was pasted from somewhere it did not belong.
 *  * **A non-default port on https.** Railway and Supabase publish on 443. A
 *    port is only legitimate for a dev backend on the LAN, which is exactly the
 *    case `allowInsecureScheme` covers.
 *  * **A host outside the allowlist.**
 *
 * ### The one thing it does not police
 *
 * The compiled `BACKEND_BASE_URL` is trusted as-is and is not run through this
 * policy at adoption time — it is already in the APK, so there is no channel
 * through which it could have been tampered with, and validating it would only
 * create a way for a build with an unusual (say, unencrypted) default to end up
 * with no backend at all. Everything that arrives from **outside** the APK — the
 * remote row, and the cached copy of it, which is re-validated on read because
 * the file is only as trustworthy as the device it sits on — must pass.
 */
class BackendUrlPolicy(
    /**
     * Comma-separated in `BuildConfig.ALLOWED_BACKEND_HOSTS`, already split.
     *
     * An entry beginning with `.` matches that domain and any subdomain of it.
     * Any other non-empty entry must equal the host exactly. An **empty list**
     * means every host is accepted, which is deliberate and is only configured
     * for the `local` flavour: that flavour exists to reach a laptop whose
     * address is chosen at build time, and pinning it here would mean editing
     * this list on every network change.
     */
    private val allowedHosts: List<String>,
    /**
     * Whether plain `http://` may be adopted. True only for the `local`
     * flavour, whose whole purpose is an unencrypted LAN backend.
     */
    private val allowInsecureScheme: Boolean,
) {

    /**
     * The normalized URL to adopt, or null if this candidate must be refused.
     *
     * Normalization is part of the contract, not a convenience: the result is
     * used both as a Retrofit base URL and as the input to `coachingWsUrl`, and
     * those two must agree. Exactly one trailing slash, no query, no fragment.
     */
    fun validate(candidate: String?): String? {
        val trimmed = candidate?.trim().orEmpty()
        if (trimmed.isEmpty()) return null

        // OkHttp's parser rather than a regex: it is the same parser the
        // request will go through, so a URL this accepts is one OkHttp can
        // actually use.
        val url = trimmed.toHttpUrlOrNull() ?: return null

        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return null

        when (url.scheme) {
            "https" -> Unit
            "http" -> if (!allowInsecureScheme) return null
            else -> return null
        }

        if (url.encodedQuery != null || url.encodedFragment != null) return null

        if (!allowInsecureScheme && url.port != HTTPS_PORT) return null

        if (!hostIsAllowed(url.host)) return null

        val port = if (url.port == defaultPortFor(url.scheme)) "" else ":${url.port}"
        val path = url.encodedPath.trimEnd('/')
        return "${url.scheme}://${url.host}$port$path/"
    }

    /**
     * A dotted entry must be a *proper* suffix: `up.railway.app` is not a
     * subdomain of itself, and allowing the bare registrable domain is a wider
     * grant than any of these entries is meant to make. The length check is
     * what enforces "proper", and it is why `evil-up.railway.app` cannot pass
     * either — the dot is part of the entry, so the match has to fall on a real
     * label boundary.
     */
    private fun hostIsAllowed(host: String): Boolean {
        if (allowedHosts.isEmpty()) return true

        val actual = host.lowercase()
        return allowedHosts.any { entry ->
            val expected = entry.trim().lowercase()
            when {
                expected.isEmpty() -> false
                expected.startsWith(".") ->
                    actual.endsWith(expected) && actual.length > expected.length

                else -> actual == expected
            }
        }
    }

    private fun defaultPortFor(scheme: String) = if (scheme == "https") HTTPS_PORT else HTTP_PORT

    private companion object {
        const val HTTPS_PORT = 443
        const val HTTP_PORT = 80
    }
}

package com.example.mobileapp.core.auth

/**
 * The shape of `SUPABASE_URL`, in one place.
 *
 * Two clients now derive a Retrofit base URL from the project URL — Auth
 * (`/auth/v1/`) and the runtime backend configuration (`/rest/v1/`). Both need
 * exactly the same normalization, and the argument for sharing it is the
 * argument `SupabaseAuthClient.assembleTokens` already makes about session
 * fields: two copies of "which shapes of operator input are acceptable" are two
 * places for them to drift apart, and the drift shows up as a 404 that looks
 * like a credentials problem.
 *
 * Kept `internal` to this module; it is a parsing detail, not an API.
 */

/**
 * The project root, with any trailing slash or API path removed.
 *
 * Supabase's project URL carries no path (`https://<ref>.supabase.co`), but an
 * operator may paste it with a trailing slash, or with the `/auth/v1` (or
 * `/rest/v1`) suffix already attached from the dashboard's docs. Both are
 * accepted and stripped, so the caller can add exactly one segment and a
 * doubled segment cannot produce a 404.
 *
 * Returns null for anything that is not a usable http(s) URL — including the
 * empty string a build produces when SUPABASE_URL was never set. Callers turn
 * that null into a clear "not configured" outcome instead of an obscure
 * `IllegalArgumentException` from Retrofit at startup.
 */
internal fun supabaseProjectRoot(supabaseUrl: String?): String? {
    val trimmed = supabaseUrl?.trim()?.trimEnd('/').orEmpty()
    if (trimmed.isEmpty()) return null
    if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) return null
    val root = trimmed.removeSuffix("/auth/v1").removeSuffix("/rest/v1")
    if (root.isEmpty()) return null
    return root
}

/** The Retrofit base URL for Supabase Auth. */
internal fun supabaseAuthBaseUrl(supabaseUrl: String?): String? =
    supabaseProjectRoot(supabaseUrl)?.let { "$it/auth/v1/" }

/** The Retrofit base URL for PostgREST, Supabase's data API. */
internal fun supabaseRestBaseUrl(supabaseUrl: String?): String? =
    supabaseProjectRoot(supabaseUrl)?.let { "$it/rest/v1/" }

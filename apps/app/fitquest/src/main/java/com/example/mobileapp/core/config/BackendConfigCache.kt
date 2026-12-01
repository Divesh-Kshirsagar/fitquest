package com.example.mobileapp.core.config

import android.content.Context

/**
 * The last backend URL that was actually accepted from the remote source.
 *
 * ### Why a URL is cached in the clear
 *
 * This is not the session store and deliberately does not reuse it. A backend
 * URL is public information — it is in the APK, it is in the Supabase row, and
 * an unauthenticated `curl` returns it. Putting it in `EncryptedTokenStore`
 * would tie it to the keystore, which is destroyed when the device's lock
 * screen is removed, and a backend URL that vanishes with a lock-screen change
 * would send the app back to a compiled default for no security benefit.
 *
 * ### It is device state, not account state
 *
 * The value is about *this build talking to that server*, which has nothing to
 * do with who is signed in. So it is **not** cleared on sign-out or by the
 * account-scope controls — `AccountScopeCoordinator` must leave this file
 * alone, and does, because it is not one of the surfaces it owns. Clearing it
 * on sign-out would mean the next sign-in could not find the server, which is
 * the exact failure this cache exists to avoid.
 */
interface BackendConfigCache {

    /** The cached value, or null when nothing valid has ever been stored. */
    fun load(): CachedBackendUrl?

    /** Remember [value] as the last-known-good. */
    fun save(value: CachedBackendUrl)

    /** Forget it, so the compiled default becomes authoritative again. */
    fun clear()
}

/**
 * A cached URL and when it was obtained.
 *
 * The timestamp is what lets a *fresh* cache answer without a request while a
 * *stale* one still counts as better than nothing. It is also the only thing
 * that is ever logged about this value.
 */
data class CachedBackendUrl(
    val url: String,
    val fetchedAtEpochMillis: Long,
)

/**
 * [BackendConfigCache] over a private SharedPreferences file.
 *
 * Plaintext, and that is the considered choice rather than an oversight — see
 * the interface. Nothing here can throw: a missing, truncated or nonsensical
 * entry reads as "no cache", which costs one request and never a crash. The
 * resolvers wrap the calls as well, so a storage failure on a broken device
 * degrades to the compiled default instead of taking the app down.
 */
class PrefsBackendConfigCache(context: Context) : BackendConfigCache {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun load(): CachedBackendUrl? {
        val url = prefs.getString(KEY_URL, null)?.takeIf { it.isNotBlank() } ?: return null
        return CachedBackendUrl(
            url = url,
            fetchedAtEpochMillis = prefs.getLong(KEY_FETCHED_AT, 0L),
        )
    }

    override fun save(value: CachedBackendUrl) {
        prefs.edit()
            .putString(KEY_URL, value.url)
            .putLong(KEY_FETCHED_AT, value.fetchedAtEpochMillis)
            .apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY_URL).remove(KEY_FETCHED_AT).apply()
    }

    private companion object {
        const val PREFS_NAME = "fitquest_backend_config"
        const val KEY_URL = "backend_base_url"
        const val KEY_FETCHED_AT = "backend_base_url_fetched_at"
    }
}

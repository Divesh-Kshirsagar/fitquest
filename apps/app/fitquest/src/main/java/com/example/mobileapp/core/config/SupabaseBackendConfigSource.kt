package com.example.mobileapp.core.config

import com.example.mobileapp.core.auth.ApiKeyInterceptor
import com.example.mobileapp.core.auth.supabaseRestBaseUrl
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

/**
 * The runtime backend configuration, read from a Supabase table over PostgREST.
 *
 * ### Why a table and not an Edge Function
 *
 * The value is public by construction — it is in every APK and an
 * unauthenticated request returns it — so a function's extra indirection buys
 * no confidentiality and costs a second deployable artifact, a Deno runtime and
 * a deploy step in the exact workflow this feature exists to remove. A row in a
 * table is changed from the dashboard and is live immediately. The table
 * carries no secret and must never be given one; its
 * `CHECK (value LIKE 'https://%')` constraint (migration `0005` in
 * `apps/api/alembic/versions/`) makes that a violation rather than a silent
 * leak. It is spelled with `LIKE` rather than `~` so the same migration also
 * parses on SQLite, which is the dialect the backend test suite runs.
 *
 * ### Why this is not circular
 *
 * The obvious alternatives are dead ends. `GET /api/v1/config` on our own
 * backend needs the backend's URL to fetch the backend's URL. A GitHub gist or
 * a CDN would be a second provider to keep alive. Supabase is the one source
 * this app already depends on for identity and whose address is already
 * compiled in — and crucially, **reading it needs no session**, so it can be
 * resolved before sign-in and cannot deadlock against `AuthSession`.
 *
 * ### Why this talks to PostgREST by hand
 *
 * The app has no Supabase SDK, and adding one for a single read of a single row
 * would be a large dependency for a small job — the same judgement the
 * encrypted token store makes about `security-crypto`. Auth already talks to
 * this project with a hand-built Retrofit client and the publishable key, so
 * this does the same thing, one path segment over.
 */
internal interface SupabaseConfigApi {

    /**
     * `GET /rest/v1/app_config?key=eq.<key>&select=value`
     *
     * PostgREST answers with a JSON **array** of matching rows, so the return
     * type is a list — an empty list is the "no override" signal, and is not an
     * error.
     */
    @GET("app_config")
    suspend fun getConfig(
        @Query("key") keyFilter: String,
        @Query("select") select: String,
    ): List<AppConfigRowDto>
}

/**
 * One row of `app_config`. Only the column this client asks for is declared.
 *
 * All fields are nullable and defaulted: Gson bypasses Kotlin's null-safety, so
 * a field declared non-null would be a promise the JSON is not obliged to keep,
 * and the failure would surface as a confusing `NullPointerException` far from
 * the response that caused it.
 */
internal data class AppConfigRowDto(val value: String? = null)

/**
 * Reads the backend URL from the `app_config` table.
 *
 * Every failure is left to propagate; see [BackendConfigSource] for why the
 * distinction between "no override" and "could not ask" is the whole contract.
 */
class SupabaseBackendConfigSource internal constructor(
    private val api: SupabaseConfigApi,
    private val configured: Boolean,
    private val key: String,
) : BackendConfigSource {

    override suspend fun fetchBackendBaseUrl(): String? {
        if (!configured) throw BackendConfigNotConfigured()

        return api.getConfig(keyFilter = "eq.$key", select = "value")
            .firstOrNull()
            ?.value
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
    }

    companion object {

        /**
         * The row this client reads.
         *
         * One key today. Named rather than inlined because it is also the string
         * an operator has to type into the table, and a typo in either place
         * produces the same silent symptom — no override, compiled default,
         * nothing obviously wrong.
         */
        const val BACKEND_BASE_URL_KEY = "backend_base_url"

        /** Shorter than Auth's: this is on the startup path. */
        private const val CONNECT_TIMEOUT_SECONDS = 5L
        private const val READ_TIMEOUT_SECONDS = 5L

        /**
         * Placeholder used when the build has no Supabase project. Retrofit
         * rejects a blank base URL at construction, and an unconfigured build
         * must fail as [BackendConfigNotConfigured] at fetch time rather than as
         * a crash in Koin's startup graph.
         */
        private const val PLACEHOLDER_BASE_URL = "https://unconfigured.invalid/rest/v1/"

        /**
         * Builds the client from the build's SUPABASE_URL and publishable anon
         * key.
         *
         * Carries the `apikey` header and nothing else. It deliberately does NOT
         * carry the app's bearer interceptor: the configuration is readable by
         * anyone, it is needed *before* anybody signs in, and attaching the
         * user's token would make an unauthenticated read depend on a session
         * that does not exist yet. What this request may see is decided by RLS
         * against the `anon` role.
         */
        fun create(
            supabaseUrl: String,
            anonKey: String,
        ): SupabaseBackendConfigSource {
            val baseUrl = supabaseRestBaseUrl(supabaseUrl)
            val key = anonKey.trim()

            val http = OkHttpClient.Builder()
                .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .apply {
                    if (key.isNotEmpty()) addInterceptor(ApiKeyInterceptor(key))
                }
                .build()

            val api = Retrofit.Builder()
                .baseUrl(baseUrl ?: PLACEHOLDER_BASE_URL)
                .client(http)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(SupabaseConfigApi::class.java)

            return SupabaseBackendConfigSource(
                api = api,
                configured = baseUrl != null && key.isNotEmpty(),
                key = BACKEND_BASE_URL_KEY,
            )
        }
    }
}

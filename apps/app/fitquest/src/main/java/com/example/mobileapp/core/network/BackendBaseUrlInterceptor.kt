package com.example.mobileapp.core.network

import com.example.mobileapp.core.config.BackendEndpoint
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Points every request at the backend [BackendEndpoint] currently names.
 *
 * ### Why an interceptor and not a URL injected into each fetcher
 *
 * Retrofit fixes its base URL when it is built, and `FitQuestApi` is a Koin
 * singleton built once — so the URL it was constructed with would otherwise be
 * the URL for the life of the process. There were three ways out:
 *
 *  1. inject the URL (or a provider) into every fetcher, which changes six
 *     constructors and their tests to serve one string;
 *  2. rebuild `FitQuestApi` when the URL changes, which needs a provider in
 *     front of every injection site — the same six constructors plus an
 *     invalidation path; or
 *  3. rewrite the request as it leaves, which changes one file.
 *
 * The third is chosen, and not only because it is smallest. It is also the only
 * one that is **robust to startup ordering**: `MainActivity.onStart` opens the
 * coaching channel and replays unsynced runs, which can happen before the
 * resolver has finished. With a provider, correctness would rest on an
 * invisible invariant — "nothing may resolve `FitQuestApi` before the config
 * does" — and a violation would not fail loudly, it would silently pin the URL
 * it happened to be built with. That is the same shape of invisible failure
 * this module has already been bitten by three times over Koin's declared
 * types. Here, an early request simply uses the cached value and the next one
 * uses the refreshed value; **no request can pin anything.**
 *
 * ### It replaces a path prefix rather than adding one
 *
 * Retrofit resolves a relative path against its base URL, so if that base URL
 * carries a path, the request already contains it and prepending the target's
 * prefix would double it (`/prefix/prefix/api/v1/...`). [placeholderBaseUrl] is
 * whatever Retrofit was built with, and its prefix is swapped for the target's.
 * Both flavours currently have an empty base path, so this is a no-op today —
 * but `local`'s URL comes from an operator's `.env`, and a doubled prefix would
 * be a 404 a long way from the line that caused it.
 *
 * ### Failure degrades to the compiled default, never to a placeholder
 *
 * If [BackendEndpoint.current] somehow did not parse, the request is passed
 * through untouched — which sends it to the URL Retrofit was built with, i.e.
 * the flavour's own compiled backend. That is why the placeholder and the
 * compiled default are the same value rather than an `.invalid` host: a
 * degradation nobody notices is better than a DNS failure nobody understands.
 */
class BackendBaseUrlInterceptor(
    private val endpoint: BackendEndpoint,
    placeholderBaseUrl: String,
) : Interceptor {

    /** "" for a root-served base URL, "/prefix" otherwise. */
    private val placeholderPrefix: String =
        placeholderBaseUrl.toHttpUrlOrNull()?.encodedPath?.trimEnd('/').orEmpty()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val target = endpoint.current.toHttpUrlOrNull() ?: return chain.proceed(request)

        val targetPrefix = target.encodedPath.trimEnd('/')
        val path = targetPrefix + request.url.encodedPath.removePrefix(placeholderPrefix)

        val redirected = request.url.newBuilder()
            .scheme(target.scheme)
            .host(target.host)
            .port(target.port)
            .encodedPath(path)
            .build()

        return chain.proceed(request.newBuilder().url(redirected).build())
    }
}

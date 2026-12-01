package com.example.mobileapp.core.auth

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds Supabase's `apikey` header — the header every Supabase REST endpoint
 * requires, and the one that decides which Postgres role the request runs as.
 *
 * This is the PUBLISHABLE anon key. It ships inside every Supabase client app,
 * it identifies the PROJECT rather than a user, and it confers no authority on
 * its own: what a request may read is decided by Row Level Security against the
 * role this key maps to (`anon`, or `authenticated` once a user token is also
 * present). The service-role key must never appear in this app — it bypasses
 * RLS, and anyone who unzipped the APK would hold the whole database.
 *
 * Shared by the two Supabase clients — Auth and the runtime backend
 * configuration — rather than copied, so "which header identifies the project"
 * has exactly one answer.
 */
internal class ApiKeyInterceptor(private val anonKey: String) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(
            chain.request().newBuilder()
                .header("apikey", anonKey)
                .build()
        )
}

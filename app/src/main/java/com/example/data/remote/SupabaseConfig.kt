package com.example.data.remote

import com.example.BuildConfig

/**
 * Supabase backend configuration for the native app.
 *
 * [BuildConfig.SUPABASE_URL] and [BuildConfig.SUPABASE_ANON_KEY] are declared
 * explicitly in `app/build.gradle.kts` and resolved from the environment, then
 * `.env`, then `.env.example`. Declaring them means the symbols always exist, so
 * a missing configuration produces a visible empty value and a logged warning
 * instead of a class-loading failure.
 *
 * Both values are publishable client-side values, the same ones shipped to the
 * web app's browser bundle. The service-role key must never be added here: it
 * bypasses row-level security and an APK can be decompiled.
 *
 * When [isConfigured] is false the app runs local-first and remote sync is off.
 */
object SupabaseConfig {
    val url: String = BuildConfig.SUPABASE_URL.trim()
    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") && anonKey.isNotBlank()

    /**
     * Human-readable reason the remote backend is disabled, or null when it is
     * enabled. Callers log this once at startup so "local-first mode" is never
     * silent.
     */
    val disabledReason: String?
        get() = when {
            isConfigured -> null
            url.isBlank() && anonKey.isBlank() ->
                "SUPABASE_URL and SUPABASE_ANON_KEY are unset; add them to .env"
            url.isBlank() -> "SUPABASE_URL is unset; add it to .env"
            anonKey.isBlank() -> "SUPABASE_ANON_KEY is unset; add it to .env"
            !url.startsWith("https://") ->
                "SUPABASE_URL must start with https:// (got: $url)"
            else -> "Supabase configuration is incomplete"
        }
}

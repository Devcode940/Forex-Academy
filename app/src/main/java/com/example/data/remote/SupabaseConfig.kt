package com.example.data.remote

import com.example.BuildConfig

/**
 * Supabase backend configuration seam for the native app.
 *
 * Values are supplied via `.env` (see `.env.example`) through the secrets-gradle-plugin.
 * When not configured, the app runs in local-first mode and remote sync is disabled.
 *
 * Uses reflection so this compiles even when the secrets plugin has not generated
 * the optional SUPABASE_* BuildConfig fields in a given build setup.
 */
object SupabaseConfig {
    val url: String = readBuildConfigString("SUPABASE_URL")
    val anonKey: String = readBuildConfigString("SUPABASE_ANON_KEY")

    val isConfigured: Boolean
        get() = url.startsWith("https://") && anonKey.isNotBlank()

    private fun readBuildConfigString(name: String): String {
        return runCatching {
            BuildConfig::class.java.getField(name).get(null) as? String
        }.getOrNull().orEmpty().trim()
    }
}

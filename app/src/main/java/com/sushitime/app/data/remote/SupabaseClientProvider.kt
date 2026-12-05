package com.sushitime.app.data.remote

import com.sushitime.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.FlowType
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.storage.Storage

/**
 * One lazily-created Supabase client shared by app repositories.
 *
 * The publishable key is intended for use in mobile clients. Database access must
 * still be protected by Row Level Security; never put a service-role/secret key here.
 */
object SupabaseClientProvider {
    val isConfigured: Boolean
        get() = isValidSupabaseClientConfiguration(
            projectUrl = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        )

    val client: SupabaseClient by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        check(isConfigured) {
            "Supabase is not configured. Add SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY to the build environment."
        }

        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        ) {
            install(Auth) {
                flowType = FlowType.PKCE
            }
            install(Postgrest)
            install(Storage)
        }
    }
}

internal fun isValidSupabaseClientConfiguration(
    projectUrl: String,
    publishableKey: String
): Boolean {
    val normalizedUrl = projectUrl.trim()
    val normalizedKey = publishableKey.trim()

    return normalizedUrl.startsWith("https://") &&
        normalizedUrl.contains(".supabase.co") &&
        normalizedKey.startsWith("sb_publishable_")
}

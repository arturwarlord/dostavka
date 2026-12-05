package com.sushitime.app.data.remote

import android.content.Context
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
    @Volatile
    private var applicationContext: Context? = null

    /**
     * Must be called from Application/Activity before first access to [client].
     * Only the application context is retained.
     */
    @Synchronized
    fun initialize(context: Context) {
        applicationContext = context.applicationContext
    }

    val isConfigured: Boolean
        get() = isValidSupabaseClientConfiguration(
            projectUrl = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        )

    val client: SupabaseClient by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        check(isConfigured) {
            "Supabase is not configured. Add SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY to the build environment."
        }

        val appContext = checkNotNull(applicationContext) {
            "Call SupabaseClientProvider.initialize(context) before accessing the Supabase client."
        }
        val authStorage = EncryptedAuthStorage(appContext)

        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL.trim().trimEnd('/'),
            supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()
        ) {
            install(Auth) {
                flowType = FlowType.PKCE
                sessionManager = authStorage
                codeVerifierCache = authStorage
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

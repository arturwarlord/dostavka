package com.sushitime.app.data.remote

import com.sushitime.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.auth.providers.builtin.Phone
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Supabase phone OTP and the user's public profile.
 *
 * Phone ownership is verified by Supabase Auth. The profile table stores only
 * the display name and is protected by the table's auth.uid()-based RLS rules.
 */
class AuthRepository(
    private val supabaseClient: SupabaseClient
) {
    suspend fun awaitInitialization() {
        supabaseClient.auth.awaitInitialization()
    }

    suspend fun sendPhoneOtp(phone: String) {
        require(BuildConfig.SUPABASE_URL.isNotBlank()) {
            "Supabase is not configured for this build."
        }
        supabaseClient.auth.signInWith(OTP) {
            this.phone = phone
            createUser = true
            channel = Phone.Channel.SMS
        }
    }

    /**
     * Verifies the SMS token and returns the saved profile name, if the user
     * has already completed registration on a previous sign-in.
     */
    suspend fun verifyPhoneOtp(phone: String, token: String): String? {
        supabaseClient.auth.verifyPhoneOtp(
            type = OtpType.Phone.SMS,
            phone = phone,
            token = token
        )

        checkNotNull(supabaseClient.auth.currentUserOrNull()?.id) {
            "The phone number was verified, but no authenticated user session was returned."
        }

        return loadProfileName()
    }

    suspend fun saveProfileName(fullName: String) {
        val userId = checkNotNull(supabaseClient.auth.currentUserOrNull()?.id) {
            "You must verify your phone number before saving a profile."
        }

        supabaseClient.from("profiles").insert(
            UserProfileDto(
                id = userId,
                fullName = fullName.trim()
            ),
            upsert = true,
            onConflict = "id"
        )
    }

    suspend fun loadProfileName(): String? {
        // RLS restricts this read to the currently authenticated auth.uid().
        return supabaseClient
            .from("profiles")
            .select()
            .decodeList<UserProfileDto>()
            .firstOrNull()
            ?.fullName
    }

    fun currentUserId(): String? = supabaseClient.auth.currentUserOrNull()?.id

    fun currentPhone(): String? = supabaseClient.auth.currentUserOrNull()?.phone

    suspend fun signOut() {
        supabaseClient.auth.signOut()
    }
}

@Serializable
internal data class UserProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String
)

package com.sushitime.app.data.remote

import com.sushitime.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.OTP
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Supabase email OTP authentication and the user's public profile.
 * Email is the authentication factor; phone is a contact detail for orders.
 */
class AuthRepository(private val supabaseClient: SupabaseClient) {
    suspend fun awaitInitialization() {
        supabaseClient.auth.awaitInitialization()
    }

    suspend fun sendEmailOtp(email: String) {
        require(BuildConfig.SUPABASE_URL.isNotBlank()) { "Supabase is not configured for this build." }
        supabaseClient.auth.signInWith(OTP) {
            this.email = email
            createUser = true
        }
    }

    suspend fun verifyEmailOtp(email: String, token: String): AuthProfile? {
        supabaseClient.auth.verifyEmailOtp(
            type = OtpType.Email.EMAIL,
            email = email,
            token = token
        )
        checkNotNull(supabaseClient.auth.currentUserOrNull()?.id) {
            "The email was verified, but no authenticated user session was returned."
        }
        return loadProfile()
    }

    suspend fun saveProfile(fullName: String, contactPhone: String) {
        val userId = checkNotNull(supabaseClient.auth.currentUserOrNull()?.id) {
            "You must verify your email before saving a profile."
        }
        supabaseClient.from("profiles").upsert(
            UserProfileDto(id = userId, fullName = fullName.trim(), phone = contactPhone.trim())
        ) {
            onConflict = "id"
        }
    }

    suspend fun loadProfile(): AuthProfile? =
        supabaseClient.from("profiles").select().decodeList<UserProfileDto>()
            .firstOrNull()?.let { AuthProfile(it.fullName, it.phone) }

    fun currentUserId(): String? = supabaseClient.auth.currentUserOrNull()?.id
    fun currentEmail(): String? = supabaseClient.auth.currentUserOrNull()?.email

    suspend fun signOut() {
        supabaseClient.auth.signOut()
    }
}

data class AuthProfile(val fullName: String, val phone: String)

@Serializable
internal data class UserProfileDto(
    val id: String,
    @SerialName("full_name") val fullName: String,
    val phone: String = ""
)

package com.sushitime.admin.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import io.github.jan.supabase.auth.CodeVerifierCache
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Stores Supabase sessions and PKCE verifiers encrypted with Android Keystore. */
class AdminAuthStorage(context: Context) : SessionManager, CodeVerifierCache {
    private val preferences = context.applicationContext.getSharedPreferences(
        "sushi_time_admin_auth_secure_v1",
        Context.MODE_PRIVATE
    )
    private val json = Json { encodeDefaults = true }

    override suspend fun saveSession(session: UserSession) {
        saveEncrypted(SESSION_KEY, json.encodeToString(UserSession.serializer(), session))
    }

    override suspend fun loadSession(): UserSession {
        val serialized = loadEncrypted(SESSION_KEY) ?: throw NoSessionFoundException()
        return json.decodeFromString(UserSession.serializer(), serialized)
    }

    override suspend fun deleteSession() {
        preferences.edit().remove(SESSION_KEY).commit()
    }

    override suspend fun saveCodeVerifier(codeVerifier: String) {
        saveEncrypted(CODE_VERIFIER_KEY, codeVerifier)
    }

    override suspend fun loadCodeVerifier(): String? = loadEncrypted(CODE_VERIFIER_KEY)

    override suspend fun deleteCodeVerifier() {
        preferences.edit().remove(CODE_VERIFIER_KEY).commit()
    }

    private fun saveEncrypted(key: String, value: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val payload = cipher.iv + cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        val encoded = Base64.encodeToString(payload, Base64.NO_WRAP)
        check(preferences.edit().putString(key, encoded).commit()) {
            "Unable to persist encrypted admin authentication data."
        }
    }

    private fun loadEncrypted(key: String): String? {
        val stored = preferences.getString(key, null) ?: return null
        return try {
            val payload = Base64.decode(stored, Base64.NO_WRAP)
            require(payload.size > IV_LENGTH)
            val iv = payload.copyOfRange(0, IV_LENGTH)
            val encrypted = payload.copyOfRange(IV_LENGTH, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            preferences.edit().remove(SESSION_KEY).remove(CODE_VERIFIER_KEY).commit()
            deleteKey()
            null
        }
    }

    @Synchronized
    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun deleteKey() {
        runCatching {
            KeyStore.getInstance(ANDROID_KEY_STORE).apply {
                load(null)
                deleteEntry(KEY_ALIAS)
            }
        }
    }

    private companion object {
        const val SESSION_KEY = "supabase_session"
        const val CODE_VERIFIER_KEY = "supabase_pkce_verifier"
        const val KEY_ALIAS = "com.sushitime.admin.supabase.auth.v1"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_LENGTH = 12
        const val TAG_LENGTH_BITS = 128
    }
}

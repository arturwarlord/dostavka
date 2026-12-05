package com.sushitime.app.data.remote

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

/**
 * Stores Supabase sessions and PKCE verifiers encrypted with an AES key held
 * by Android Keystore. The encryption key itself is never written to disk.
 */
class EncryptedAuthStorage(context: Context) : SessionManager, CodeVerifierCache {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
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

    override suspend fun loadCodeVerifier(): String? =
        loadEncrypted(CODE_VERIFIER_KEY)

    override suspend fun deleteCodeVerifier() {
        preferences.edit().remove(CODE_VERIFIER_KEY).commit()
    }

    private fun saveEncrypted(storageKey: String, value: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val encrypted = cipher.doFinal(value.toByteArray(StandardCharsets.UTF_8))
        val payload = cipher.iv + encrypted
        val stored = Base64.encodeToString(payload, Base64.NO_WRAP)
        check(preferences.edit().putString(storageKey, stored).commit()) {
            "Unable to persist encrypted Supabase authentication data."
        }
    }

    private fun loadEncrypted(storageKey: String): String? {
        val stored = preferences.getString(storageKey, null) ?: return null
        return try {
            val payload = Base64.decode(stored, Base64.NO_WRAP)
            require(payload.size > GCM_IV_LENGTH) { "Invalid encrypted authentication payload." }
            val iv = payload.copyOfRange(0, GCM_IV_LENGTH)
            val encrypted = payload.copyOfRange(GCM_IV_LENGTH, payload.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                getOrCreateSecretKey(),
                GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            )
            String(cipher.doFinal(encrypted), StandardCharsets.UTF_8)
        } catch (_: Exception) {
            // A restored backup or invalidated Keystore key cannot decrypt the
            // old session. Clear stale values so the user can sign in again.
            preferences.edit()
                .remove(SESSION_KEY)
                .remove(CODE_VERIFIER_KEY)
                .commit()
            deleteKeystoreKey()
            null
        }
    }

    @Synchronized
    private fun getOrCreateSecretKey(): SecretKey {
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

    private fun deleteKeystoreKey() {
        runCatching {
            KeyStore.getInstance(ANDROID_KEY_STORE).apply {
                load(null)
                deleteEntry(KEY_ALIAS)
            }
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "sushi_time_auth_secure_v1"
        const val SESSION_KEY = "supabase_session"
        const val CODE_VERIFIER_KEY = "supabase_pkce_verifier"
        const val KEY_ALIAS = "com.sushitime.app.supabase.auth.v1"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_LENGTH = 12
        const val GCM_TAG_LENGTH_BITS = 128
    }
}

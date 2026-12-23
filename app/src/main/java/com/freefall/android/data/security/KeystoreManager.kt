package com.freefall.android.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.freefall.android.data.model.AiProviderType

/**
 * Protects all AI provider API keys using Android Keystore (AES-256-GCM).
 * Keys are never written to plaintext preferences, logs, or cloud backups.
 */
class KeystoreManager(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context.applicationContext,
            PREF_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    fun saveApiKey(provider: AiProviderType, apiKey: String) {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) {
            prefs.edit().remove(keyFor(provider)).apply()
        } else {
            prefs.edit().putString(keyFor(provider), trimmed).apply()
        }
    }

    fun getApiKey(provider: AiProviderType): String {
        return prefs.getString(keyFor(provider), "") ?: ""
    }

    fun hasApiKey(provider: AiProviderType): Boolean {
        return getApiKey(provider).isNotBlank()
    }

    fun getMaskedKey(provider: AiProviderType): String {
        val key = getApiKey(provider)
        if (key.isBlank()) return "Belum ditetapkan"
        if (key.length <= 8) return "••••••••"
        return "${key.take(4)}••••••••${key.takeLast(4)}"
    }

    fun clearAllKeys() {
        prefs.edit().clear().apply()
    }

    private fun keyFor(provider: AiProviderType): String = "api_key_${provider.name}"

    companion object {
        private const val PREF_FILE_NAME = "freefall_secure_keys"
    }
}

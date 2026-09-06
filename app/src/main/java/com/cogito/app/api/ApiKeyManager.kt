package com.cogito.app.api

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.cogito.app.BuildConfig

open class ApiKeyManager(context: Context) : ApiKeyProvider {

    private val prefs: SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "cogito_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (e: Exception) {
        context.getSharedPreferences("cogito_fallback_prefs", Context.MODE_PRIVATE)
    }

    override fun getApiKey(): String {
        val customKey = prefs.getString(KEY_GEMINI_API_KEY, null)?.trim()
        if (!customKey.isNullOrEmpty()) {
            return customKey
        }
        return BuildConfig.GEMINI_API_KEY.trim()
    }

    override fun setApiKey(key: String) {
        prefs.edit().putString(KEY_GEMINI_API_KEY, key.trim()).apply()
    }

    override fun hasApiKey(): Boolean {
        return getApiKey().isNotEmpty()
    }

    override fun getSelectedModel(): String {
        val saved = prefs.getString(KEY_GEMINI_MODEL, null)
        // If older default was stored or not set, default to gemini-3.6-flash
        if (saved.isNullOrEmpty() || saved.contains("2.5") || saved.contains("1.5")) {
            return DEFAULT_MODEL
        }
        return saved
    }

    override fun setSelectedModel(model: String) {
        prefs.edit().putString(KEY_GEMINI_MODEL, model).apply()
    }

    companion object {
        private const val KEY_GEMINI_API_KEY = "custom_gemini_api_key"
        private const val KEY_GEMINI_MODEL = "selected_gemini_model"
        const val DEFAULT_MODEL = "gemini-3.6-flash"
        val AVAILABLE_MODELS = listOf(
            "gemini-3.6-flash",
            "gemini-flash-latest",
            "gemini-flash-lite-latest",
            "gemini-3.1-flash-lite"
        )
    }
}

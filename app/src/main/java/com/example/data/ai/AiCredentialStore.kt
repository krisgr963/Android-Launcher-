package com.example.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores user-supplied AI API keys encrypted with an Android Keystore AES-256-GCM key
 * inside a private SharedPreferences file excluded from Android backups.
 * Never logs or exposes raw keys in UI state.
 */
class AiCredentialStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _hasGeminiKey = MutableStateFlow(!prefs.getString(KEY_GEMINI, null).isNullOrBlank())
    val hasGeminiKey: StateFlow<Boolean> = _hasGeminiKey.asStateFlow()

    private val _hasOpenAiKey = MutableStateFlow(!prefs.getString(KEY_OPENAI, null).isNullOrBlank())
    val hasOpenAiKey: StateFlow<Boolean> = _hasOpenAiKey.asStateFlow()

    fun saveGeminiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearGeminiKey()
            return
        }
        val encrypted = encrypt(trimmed) ?: return
        prefs.edit().putString(KEY_GEMINI, encrypted).apply()
        _hasGeminiKey.value = true
    }

    fun getGeminiKey(): String? = readDecrypted(KEY_GEMINI)

    fun clearGeminiKey() {
        prefs.edit().remove(KEY_GEMINI).apply()
        _hasGeminiKey.value = false
    }

    fun saveOpenAiKey(rawKey: String) {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) {
            clearOpenAiKey()
            return
        }
        val encrypted = encrypt(trimmed) ?: return
        prefs.edit().putString(KEY_OPENAI, encrypted).apply()
        _hasOpenAiKey.value = true
    }

    fun getOpenAiKey(): String? = readDecrypted(KEY_OPENAI)

    fun clearOpenAiKey() {
        prefs.edit().remove(KEY_OPENAI).apply()
        _hasOpenAiKey.value = false
    }

    private fun readDecrypted(prefKey: String): String? {
        val blob = prefs.getString(prefKey, null)?.takeIf { it.isNotBlank() } ?: return null
        val decrypted = decrypt(blob)
        if (decrypted == null) {
            // Keystore key invalidated or blob corrupted: clear cleanly instead of crashing.
            prefs.edit().remove(prefKey).apply()
            if (prefKey == KEY_GEMINI) _hasGeminiKey.value = false
            if (prefKey == KEY_OPENAI) _hasOpenAiKey.value = false
        }
        return decrypted
    }

    private fun getOrCreateSecretKey(): SecretKey? {
        return runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEYSTORE
            )
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }.getOrNull()
    }

    private fun encrypt(plaintext: String): String? {
        return runCatching {
            val key = getOrCreateSecretKey() ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$ivB64:$dataB64"
        }.getOrNull()
    }

    private fun decrypt(encoded: String): String? {
        return runCatching {
            val parts = encoded.split(':')
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val key = getOrCreateSecretKey() ?: return null
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }.getOrNull()
    }

    companion object {
        const val PREFS_NAME = "slate_ai_secrets"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "slate_launcher_ai_key_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
        private const val KEY_GEMINI = "gemini_api_key"
        private const val KEY_OPENAI = "openai_api_key"
    }
}

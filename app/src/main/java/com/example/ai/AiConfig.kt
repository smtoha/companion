package com.example.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Ready-made settings for common OpenAI-compatible providers. "Custom" lets the user type any
 * base URL (for example a self-hosted server or a small proxy that keeps the key off the phone).
 */
enum class AiProvider(
    val key: String,
    val label: String,
    val baseUrl: String,
    val textModel: String,
    val fallbackModel: String,
    val visionModel: String
) {
    GROQ("groq", "Groq", "https://api.groq.com/openai/v1", "openai/gpt-oss-120b", "openai/gpt-oss-20b", "qwen/qwen3.8-27b"),
    OPENAI("openai", "OpenAI", "https://api.openai.com/v1", "", "", ""),
    OPENROUTER("openrouter", "OpenRouter", "https://openrouter.ai/api/v1", "", "", ""),
    CUSTOM("custom", "Custom", "", "", "", "");

    companion object {
        fun fromKey(key: String?): AiProvider = entries.firstOrNull { it.key == key } ?: GROQ
    }
}

/**
 * The AI connection the app uses. When [useCustom] is false the app uses the built-in Groq
 * defaults (and the key bundled at build time, if any).
 */
data class AiConfig(
    val useCustom: Boolean = false,
    val provider: AiProvider = AiProvider.GROQ,
    val baseUrl: String = AiProvider.GROQ.baseUrl,
    val apiKey: String = "",
    val textModel: String = AiProvider.GROQ.textModel,
    val fallbackModel: String = AiProvider.GROQ.fallbackModel,
    val visionModel: String = AiProvider.GROQ.visionModel
) {
    val chatCompletionsUrl: String
        get() = baseUrl.trim().trimEnd('/').let { base ->
            if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        }

    val isGroqEndpoint: Boolean
        get() = baseUrl.contains("api.groq.com", ignoreCase = true)

    fun maskedKey(): String = when {
        apiKey.isBlank() -> ""
        apiKey.length <= 8 -> "••••"
        else -> apiKey.take(4) + "••••" + apiKey.takeLast(4)
    }
}

/**
 * Stores the AI settings on this device only. The API key is encrypted with an AES key that lives in
 * the Android Keystore, so it never sits in plain text in the app's files and is not synced anywhere.
 */
object AiConfigStore {
    private const val TAG = "AiConfigStore"
    private const val PREFS = "companion_ai_config"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "companion_ai_api_key"

    private const val K_USE_CUSTOM = "use_custom"
    private const val K_PROVIDER = "provider"
    private const val K_BASE_URL = "base_url"
    private const val K_TEXT_MODEL = "text_model"
    private const val K_FALLBACK_MODEL = "fallback_model"
    private const val K_VISION_MODEL = "vision_model"
    private const val K_KEY_CIPHER = "api_key_cipher"
    private const val K_KEY_IV = "api_key_iv"

    fun load(context: Context): AiConfig {
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.getBoolean(K_USE_CUSTOM, false)) return AiConfig()
        val provider = AiProvider.fromKey(p.getString(K_PROVIDER, null))
        return AiConfig(
            useCustom = true,
            provider = provider,
            baseUrl = p.getString(K_BASE_URL, provider.baseUrl).orEmpty(),
            apiKey = decryptKey(p.getString(K_KEY_CIPHER, null), p.getString(K_KEY_IV, null)),
            textModel = p.getString(K_TEXT_MODEL, provider.textModel).orEmpty(),
            fallbackModel = p.getString(K_FALLBACK_MODEL, provider.fallbackModel).orEmpty(),
            visionModel = p.getString(K_VISION_MODEL, provider.visionModel).orEmpty()
        )
    }

    fun save(context: Context, config: AiConfig) {
        val editor = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(K_USE_CUSTOM, true)
            .putString(K_PROVIDER, config.provider.key)
            .putString(K_BASE_URL, config.baseUrl.trim())
            .putString(K_TEXT_MODEL, config.textModel.trim())
            .putString(K_FALLBACK_MODEL, config.fallbackModel.trim())
            .putString(K_VISION_MODEL, config.visionModel.trim())
        val key = config.apiKey.trim()
        if (key.isBlank()) {
            editor.remove(K_KEY_CIPHER).remove(K_KEY_IV)
        } else {
            val enc = encryptKey(key)
            if (enc != null) {
                editor.putString(K_KEY_CIPHER, enc.first).putString(K_KEY_IV, enc.second)
            }
        }
        editor.apply()
    }

    /** Forget the custom setup and go back to the built-in Groq defaults. */
    fun reset(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
        try {
            val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
            if (ks.containsAlias(KEY_ALIAS)) ks.deleteEntry(KEY_ALIAS)
        } catch (e: Exception) {
            Log.w(TAG, "Could not delete keystore entry", e)
        }
    }

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        gen.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return gen.generateKey()
    }

    private fun encryptKey(plain: String): Pair<String, String>? = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val bytes = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        Base64.encodeToString(bytes, Base64.NO_WRAP) to Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
    } catch (e: Exception) {
        Log.e(TAG, "Could not encrypt API key", e)
        null
    }

    private fun decryptKey(cipherText: String?, iv: String?): String {
        if (cipherText.isNullOrBlank() || iv.isNullOrBlank()) return ""
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(cipherText, Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Could not decrypt API key", e)
            ""
        }
    }
}

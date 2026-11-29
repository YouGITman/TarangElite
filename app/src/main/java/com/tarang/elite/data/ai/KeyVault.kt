package com.tarang.elite.data.ai

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the Anthropic API key encrypted with an AES key that lives in the Android Keystore
 * (hardware-backed on Pixel). The plain key is never written to disk, never shown again in full,
 * and is excluded from backups because the Keystore key can't leave the device.
 */
class KeyVault(context: Context) {

    private val prefs = context.getSharedPreferences("ai_vault", Context.MODE_PRIVATE)
    private val _masked = MutableStateFlow(computeMasked())
    /** e.g. "sk-ant-…a1B2", or null when no key is saved. */
    val masked: StateFlow<String?> = _masked.asStateFlow()

    var model: String
        get() = prefs.getString("model", null) ?: DEFAULT_MODEL
        set(value) { prefs.edit().putString("model", value).apply() }

    fun save(apiKey: String) {
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(apiKey.trim().toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("data", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .putString("tail", apiKey.trim().takeLast(4))
            .apply()
        _masked.value = computeMasked()
    }

    fun read(): String? = try {
        val iv = prefs.getString("iv", null)
        val data = prefs.getString("data", null)
        if (iv == null || data == null) {
            null
        } else {
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(data, Base64.NO_WRAP)), Charsets.UTF_8)
        }
    } catch (e: Exception) {
        null
    }

    fun clear() {
        prefs.edit().remove("iv").remove("data").remove("tail").apply()
        _masked.value = null
    }

    private fun computeMasked(): String? =
        if (prefs.contains("data")) "sk-ant-…" + (prefs.getString("tail", null) ?: "") else null

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    companion object {
        private const val ALIAS = "tarang_ai_key"
        private const val TRANSFORM = "AES/GCM/NoPadding"
        const val DEFAULT_MODEL = "claude-sonnet-5-5"
        val MODELS = listOf(
            "claude-sonnet-5-5" to "Sonnet 5.5 · recommended",
            "claude-haiku-5-5" to "Haiku 5.5 · fastest, cheapest",
            "claude-opus-5-5" to "Opus 5.5 · most capable, costs more",
        )
    }
}

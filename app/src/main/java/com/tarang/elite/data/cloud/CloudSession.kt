package com.tarang.elite.data.cloud

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Supabase project the app backs up to. The publishable key is safe to ship; row-level security guards the data. */
object CloudConfig {
    const val URL = "https://rstyfrjtyvtxktnynnnw.supabase.co"
    const val KEY = "sb_publishable_p-4dmXxdBcrO8oT6nlVjpw_ofYnapaS"
    const val PORTAL = "https://yougitman.github.io/TarangElite/"
}

sealed interface CloudResult<out T> {
    data class Ok<T>(val value: T) : CloudResult<T>
    data class Fail(val message: String) : CloudResult<Nothing>
}

data class CloudAccount(val email: String, val userId: String)

/** Raw HTTP response from Supabase. */
internal data class HttpReply(val code: Int, val body: String) {
    val ok get() = code in 200..299
    fun errorMessage(): String = runCatching {
        val o = JSONObject(body)
        o.optString("msg").ifBlank { o.optString("message") }.ifBlank { o.optString("error_description") }
            .ifBlank { o.optString("error") }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Error $code"
}

internal fun http(
    method: String,
    path: String,
    body: String? = null,
    token: String? = null,
    headers: Map<String, String> = emptyMap(),
): HttpReply {
    val conn = URL(CloudConfig.URL + path).openConnection() as HttpURLConnection
    try {
        conn.requestMethod = method
        conn.connectTimeout = 15_000
        conn.readTimeout = 60_000
        conn.setRequestProperty("apikey", CloudConfig.KEY)
        // Publishable keys go in apikey only; Authorization carries the user's JWT when signed in.
        token?.let { conn.setRequestProperty("Authorization", "Bearer $it") }
        conn.setRequestProperty("Content-Type", "application/json")
        headers.forEach { (k, v) -> conn.setRequestProperty(k, v) }
        if (body != null) {
            conn.doOutput = true
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        }
        val code = conn.responseCode
        val text = (if (code in 200..299) conn.inputStream else conn.errorStream)
            ?.bufferedReader()?.use { it.readText() }.orEmpty()
        return HttpReply(code, text)
    } finally {
        conn.disconnect()
    }
}

/**
 * Email + password login against Supabase Auth. The refresh token is encrypted with a key held in
 * the phone's secure hardware, like the AI key.
 */
class CloudSession(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private var accessToken: String? = null
    private var accessExpiresAt: Long = 0

    private val _account = MutableStateFlow(readAccount())
    val account: StateFlow<CloudAccount?> = _account.asStateFlow()

    suspend fun signIn(email: String, password: String): CloudResult<CloudAccount> = withContext(Dispatchers.IO) {
        try {
            val r = http(
                "POST", "/auth/v1/token?grant_type=password",
                JSONObject().put("email", email.trim()).put("password", password).toString(),
            )
            if (!r.ok) {
                val msg = r.errorMessage()
                return@withContext CloudResult.Fail(
                    when {
                        msg.contains("confirm", true) -> "Confirm your email first: tap the link Supabase sent you, then sign in."
                        msg.contains("invalid", true) -> "Email or password not recognised."
                        else -> msg
                    },
                )
            }
            CloudResult.Ok(storeSession(JSONObject(r.body)))
        } catch (e: IOException) {
            CloudResult.Fail("Couldn't reach the cloud. Check your connection.")
        }
    }

    /** Creates the account. Supabase emails a confirmation link; sign in after tapping it. */
    suspend fun signUp(email: String, password: String): CloudResult<Boolean> = withContext(Dispatchers.IO) {
        try {
            val redirect = java.net.URLEncoder.encode(CloudConfig.PORTAL, "UTF-8")
            val r = http(
                "POST", "/auth/v1/signup?redirect_to=$redirect",
                JSONObject().put("email", email.trim()).put("password", password).toString(),
            )
            if (!r.ok) return@withContext CloudResult.Fail(r.errorMessage())
            val o = JSONObject(r.body)
            // If confirmation is switched off, Supabase returns a session straight away.
            if (o.has("access_token")) {
                storeSession(o); CloudResult.Ok(false)
            } else {
                CloudResult.Ok(true) // true = check your inbox
            }
        } catch (e: IOException) {
            CloudResult.Fail("Couldn't reach the cloud. Check your connection.")
        }
    }

    fun signOut() {
        prefs.edit().clear().apply()
        accessToken = null
        _account.value = null
    }

    /** A valid access token, refreshing it if needed. Null if signed out or the session has lapsed. */
    suspend fun token(): String? = mutex.withLock {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            accessToken?.let { if (now < accessExpiresAt - 60_000) return@withContext it }
            val refresh = readRefresh() ?: return@withContext null
            val r = try {
                http("POST", "/auth/v1/token?grant_type=refresh_token", JSONObject().put("refresh_token", refresh).toString())
            } catch (e: IOException) {
                return@withContext null
            }
            if (!r.ok) {
                // 400/401 = the refresh token was revoked or expired: sign out cleanly.
                if (r.code in 400..499) signOut()
                return@withContext null
            }
            storeSession(JSONObject(r.body))
            accessToken
        }
    }

    private fun storeSession(o: JSONObject): CloudAccount {
        accessToken = o.getString("access_token")
        accessExpiresAt = System.currentTimeMillis() + o.optLong("expires_in", 3600) * 1000
        val user = o.getJSONObject("user")
        val account = CloudAccount(user.optString("email"), user.getString("id"))
        val (iv, data) = encrypt(o.getString("refresh_token"))
        prefs.edit()
            .putString("email", account.email)
            .putString("userId", account.userId)
            .putString("iv", iv)
            .putString("data", data)
            .apply()
        _account.value = account
        return account
    }

    private fun readAccount(): CloudAccount? {
        val email = prefs.getString("email", null) ?: return null
        val id = prefs.getString("userId", null) ?: return null
        return CloudAccount(email, id)
    }

    private fun readRefresh(): String? = try {
        val iv = prefs.getString("iv", null)
        val data = prefs.getString("data", null)
        if (iv == null || data == null) null else {
            val cipher = Cipher.getInstance(TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(data, Base64.NO_WRAP)), Charsets.UTF_8)
        }
    } catch (e: Exception) {
        null
    }

    private fun encrypt(plain: String): Pair<String, String> {
        val cipher = Cipher.getInstance(TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val enc = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv, Base64.NO_WRAP) to Base64.encodeToString(enc, Base64.NO_WRAP)
    }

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
        const val PREFS = "cloud_session"
        private const val ALIAS = "elite_cloud_key"
        private const val TRANSFORM = "AES/GCM/NoPadding"
    }
}

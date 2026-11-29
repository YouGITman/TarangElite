package com.tarang.elite.data.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class ChatTurn(val role: String, val text: String, val imageJpegBase64: String? = null)

sealed interface AiResult {
    data class Ok(val text: String) : AiResult
    data class Fail(val message: String) : AiResult
}

/** Minimal client for the Anthropic Messages API. The key is read from [KeyVault] per call. */
class ClaudeClient(private val vault: KeyVault) {

    val hasKey: Boolean get() = vault.masked.value != null

    suspend fun send(system: String, turns: List<ChatTurn>, maxTokens: Int = 1200): AiResult = withContext(Dispatchers.IO) {
        val key = vault.read() ?: return@withContext AiResult.Fail("Add your API key first.")
        val body = JSONObject()
            .put("model", vault.model)
            .put("max_tokens", maxTokens)
            .put("system", system)
            .put("messages", JSONArray().apply {
                turns.forEach { t ->
                    val content = JSONArray()
                    t.imageJpegBase64?.let { img ->
                        content.put(
                            JSONObject().put("type", "image").put(
                                "source",
                                JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", img),
                            ),
                        )
                    }
                    content.put(JSONObject().put("type", "text").put("text", t.text))
                    put(JSONObject().put("role", t.role).put("content", content))
                }
            })

        val conn = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 15_000
            conn.readTimeout = 90_000
            conn.setRequestProperty("content-type", "application/json")
            conn.setRequestProperty("x-api-key", key)
            conn.setRequestProperty("anthropic-version", "2023-06-01")
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val raw = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(raw).getJSONObject("error").getString("message") }.getOrNull()
                return@withContext AiResult.Fail(
                    when (code) {
                        401 -> "The API key was rejected. Check it or paste a new one."
                        403 -> "This key doesn't have permission for that. ${msg.orEmpty()}"
                        404 -> "Model not available on your account (${vault.model}). Try another in AI settings."
                        429 -> "Rate or spend limit reached. Try again shortly, or check your limits in the Anthropic console."
                        529, 503 -> "Claude is busy right now. Try again in a moment."
                        else -> "Error $code${msg?.let { ": $it" } ?: ""}"
                    },
                )
            }
            val text = JSONObject(raw).optJSONArray("content")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.takeIf { it.optString("type") == "text" }?.optString("text")
                }.joinToString("\n")
            }.orEmpty()
            AiResult.Ok(text.trim())
        } catch (e: IOException) {
            AiResult.Fail("Couldn't reach Claude. Check your connection.")
        } catch (e: Exception) {
            AiResult.Fail("Something went wrong: ${e.message}")
        } finally {
            conn.disconnect()
        }
    }
}

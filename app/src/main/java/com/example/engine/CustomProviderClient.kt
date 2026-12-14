package com.example.engine

import com.example.data.local.LocalCustomProviderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class CustomProviderClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun sendPrompt(
        provider: LocalCustomProviderEntity,
        systemPrompt: String,
        userPrompt: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val mediaType = "application/json; charset=utf-8".toMediaType()
            val url = provider.baseUrl.trim()
            if (url.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Provider URL is empty."))
            }

            val payload = when (provider.protocol) {
                "OLLAMA_LOCAL" -> JSONObject().apply {
                    put("model", provider.modelId)
                    put("stream", false)
                    put("messages", JSONArray().apply {
                        put(JSONObject().put("role", "system").put("content", systemPrompt))
                        put(JSONObject().put("role", "user").put("content", userPrompt))
                    })
                }
                "CUSTOM_REST", "WEBHOOK" -> JSONObject().apply {
                    put("model", provider.modelId)
                    put("system", systemPrompt)
                    put("prompt", userPrompt)
                }
                else -> JSONObject().apply {
                    put("model", provider.modelId)
                    put("messages", JSONArray().apply {
                        put(JSONObject().put("role", "system").put("content", systemPrompt))
                        put(JSONObject().put("role", "user").put("content", userPrompt))
                    })
                    put("temperature", 0.7)
                }
            }

            val reqBuilder = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(mediaType))
                .header("Content-Type", "application/json")

            if (provider.apiKeyLocalOnly.isNotBlank()) {
                reqBuilder.header("Authorization", "Bearer ${provider.apiKeyLocalOnly.trim()}")
            }

            client.newCall(reqBuilder.build()).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("HTTP ${response.code}: ${rawBody.take(300)}")
                    )
                }
                val parsedText = extractResponseText(rawBody)
                if (parsedText.isBlank()) {
                    Result.failure(IllegalStateException("Provider returned empty response."))
                } else {
                    Result.success(parsedText)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractResponseText(rawBody: String): String {
        return runCatching {
            val json = JSONObject(rawBody)
            // OpenAI / Groq / DeepSeek / Grok / OpenRouter format
            val choices = json.optJSONArray("choices")
            if (choices != null && choices.length() > 0) {
                val msg = choices.getJSONObject(0).optJSONObject("message")
                val content = msg?.optString("content")
                if (!content.isNullOrBlank()) return content
                val text = choices.getJSONObject(0).optString("text")
                if (text.isNotBlank()) return text
            }
            // Ollama chat format
            val message = json.optJSONObject("message")
            if (message != null) {
                val content = message.optString("content")
                if (content.isNotBlank()) return content
            }
            // Generic response / output / text keys
            listOf("response", "output", "text", "answer", "content").forEach { key ->
                val value = json.optString(key)
                if (value.isNotBlank()) return value
            }
            rawBody
        }.getOrDefault(rawBody)
    }
}

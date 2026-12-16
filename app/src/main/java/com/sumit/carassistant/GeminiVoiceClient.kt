package com.sumit.carassistant

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object GeminiVoiceClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private const val MODEL = "gemini-3.8-flash"

    suspend fun askOnce(question: String, apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Missing GEMINI_API_KEY in local.properties"))
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent?key=$apiKey"

        val systemInstruction = JSONObject().apply {
            put("parts", JSONArray().put(JSONObject().put(
                "text",
                "You are a calm in-car assistant. Answer in 1 to 2 short spoken sentences suitable for listening while driving. Never mention or reference WhatsApp or SMS messages."
            )))
        }

        val generationConfig = JSONObject().apply {
            put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
            put("maxOutputTokens", 150)
        }

        val userContent = JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(JSONObject().put("text", question)))
        }

        val payload = JSONObject().apply {
            put("systemInstruction", systemInstruction)
            put("generationConfig", generationConfig)
            put("contents", JSONArray().put(userContent))
        }

        val request = Request.Builder()
            .url(url)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiError = try {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message").orEmpty()
                    } catch (_: Exception) {
                        ""
                    }
                    val detail = if (apiError.isNotBlank()) "HTTP ${response.code}: $apiError" else "HTTP ${response.code}"
                    return@withContext Result.failure(RuntimeException(detail))
                }

                val root = JSONObject(rawBody)
                val candidates = root.optJSONArray("candidates")
                val firstPart = candidates
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?.trim()

                if (firstPart.isNullOrBlank()) {
                    Result.failure(IllegalStateException("Empty response from Gemini"))
                } else {
                    Result.success(firstPart)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
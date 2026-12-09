package com.example.ai

import com.example.BuildConfig
import com.example.data.LocalEcosystemStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class GeminiChatTurn(
    val role: String, // "user" or "model"
    val text: String
)

enum class GeminiApiKeySource {
    IN_APP_SETTINGS,
    BUILD_CONFIG_SECRET,
    NOT_CONFIGURED
}

class GeminiMissingKeyException : Exception("GEMINI_API_KEY is not configured")

class GeminiApiException(
    val httpCode: Int,
    val status: String?,
    override val message: String
) : Exception(message)

/**
 * Resolves the active Gemini API key with dual-source support:
 * 1. User-saved key inside the app's "સેટિંગ્સ & APK" page (stored locally in SharedPreferences)
 * 2. Build-time GEMINI_API_KEY injected via GitHub Actions Secrets or AI Studio Secrets (.env -> BuildConfig)
 */
object GeminiApiKeyResolver {

    private val PLACEHOLDER_VALUES = setOf(
        "",
        "null",
        "GEMINI_API_KEY_DEFAULT_VALUE",
        "YOUR_GEMINI_API_KEY",
        "CHANGE_ME",
        "REPLACE_ME"
    )

    fun isUsableKey(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return false
        return PLACEHOLDER_VALUES.none { it.equals(trimmed, ignoreCase = true) }
    }

    fun getBuildConfigKey(): String {
        val key = BuildConfig.GEMINI_API_KEY.trim()
        return if (isUsableKey(key)) key else ""
    }

    fun resolveKey(store: LocalEcosystemStore?): String {
        val localKey = store?.loadGeminiApiKey().orEmpty().trim()
        if (isUsableKey(localKey)) return localKey
        return getBuildConfigKey()
    }

    fun detectSource(store: LocalEcosystemStore?): GeminiApiKeySource {
        val localKey = store?.loadGeminiApiKey().orEmpty().trim()
        if (isUsableKey(localKey)) return GeminiApiKeySource.IN_APP_SETTINGS
        if (getBuildConfigKey().isNotEmpty()) return GeminiApiKeySource.BUILD_CONFIG_SECRET
        return GeminiApiKeySource.NOT_CONFIGURED
    }
}

/**
 * Direct Google Gemini API client using OkHttp + Server-Sent Events (SSE) streaming.
 * Connects directly to generativelanguage.googleapis.com (gemini-3.5-flash-lite)
 * with ZERO Firebase AI Logic and ZERO Firebase App Check dependency.
 */
class GeminiDirectClient(
    private val httpClient: OkHttpClient = defaultHttpClient
) {
    suspend fun streamGenerateContent(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        history: List<GeminiChatTurn>,
        userPrompt: String,
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/models/$modelName:streamGenerateContent?alt=sse"
        val bodyJson = buildRequestBody(
            systemInstruction = systemInstruction,
            history = history,
            userPrompt = userPrompt
        )
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Accept", "text/event-stream")
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call = httpClient.newCall(request)
        call.execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw parseApiError(response.code, errBody)
            }
            val body = response.body ?: throw IOException("Empty response body from Gemini API")
            val source = body.source()
            val accumulated = StringBuilder()

            while (!source.exhausted()) {
                coroutineContext.ensureActive()
                val line = source.readUtf8Line() ?: break
                val trimmed = line.trim()
                if (!trimmed.startsWith("data:")) continue
                val dataPayload = trimmed.removePrefix("data:").trim()
                if (dataPayload.isEmpty() || dataPayload == "[DONE]") continue

                val delta = extractTextFromChunk(dataPayload)
                if (delta.isNotEmpty()) {
                    accumulated.append(delta)
                    onChunk(delta)
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun generateContent(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/models/$modelName:generateContent"
        val bodyJson = buildRequestBody(
            systemInstruction = systemInstruction,
            history = emptyList(),
            userPrompt = prompt
        )
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call = httpClient.newCall(request)
        call.execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw parseApiError(response.code, rawBody)
            }
            extractTextFromChunk(rawBody).trim()
        }
    }

    private fun buildRequestBody(
        systemInstruction: String,
        history: List<GeminiChatTurn>,
        userPrompt: String
    ): JSONObject {
        val contentsArray = JSONArray()
        history.forEach { turn ->
            contentsArray.put(
                JSONObject().apply {
                    put("role", turn.role)
                    put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", turn.text))
                    )
                }
            )
        }
        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", userPrompt))
                )
            }
        )

        return JSONObject().apply {
            if (systemInstruction.isNotBlank()) {
                put(
                    "system_instruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemInstruction))
                    )
                )
            }
            put("contents", contentsArray)
        }
    }

    private fun extractTextFromChunk(jsonText: String): String {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return ""
        val candidates = root.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val first = candidates.optJSONObject(0) ?: return ""
        val content = first.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val text = part.optString("text", "")
            if (text.isNotEmpty()) sb.append(text)
        }
        return sb.toString()
    }

    private fun parseApiError(httpCode: Int, rawBody: String): GeminiApiException {
        val parsed = runCatching {
            val errObj = JSONObject(rawBody).optJSONObject("error")
            val msg = errObj?.optString("message").orEmpty()
            val status = errObj?.optString("status").orEmpty()
            Pair(status.ifBlank { null }, msg.ifBlank { rawBody.take(200) })
        }.getOrNull()

        return GeminiApiException(
            httpCode = httpCode,
            status = parsed?.first,
            message = parsed?.second?.ifBlank { "HTTP $httpCode" } ?: "HTTP $httpCode"
        )
    }

    companion object {
        const val PRIMARY_MODEL = "gemini-3.5-flash-lite"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"

        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val defaultHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .build()
        }
    }
}

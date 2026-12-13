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

data class GeminiInlineAttachment(
    val mimeType: String,
    val base64Data: String
)

data class GeminiImageResult(
    val text: String,
    val imageBase64: String?,
    val imageMimeType: String?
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
 * Supports multimodal inputs (Text + Photo + PDF/Documents) as well as native Gemini
 * Text-to-Image generation and Image-to-Image photo editing.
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
        attachments: List<GeminiInlineAttachment> = emptyList(),
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/models/$modelName:streamGenerateContent?alt=sse"
        val bodyJson = buildRequestBody(
            systemInstruction = systemInstruction,
            history = history,
            userPrompt = userPrompt,
            attachments = attachments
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
        prompt: String,
        attachments: List<GeminiInlineAttachment> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/models/$modelName:generateContent"
        val bodyJson = buildRequestBody(
            systemInstruction = systemInstruction,
            history = emptyList(),
            userPrompt = prompt,
            attachments = attachments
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

    /**
     * Generates a brand-new AI image (Text-to-Image) OR edits an uploaded/captured photo
     * (Image-to-Image) via Gemini's multimodal IMAGE output endpoint.
     */
    suspend fun generateOrEditImage(
        apiKey: String,
        modelName: String,
        prompt: String,
        inputImage: GeminiInlineAttachment? = null
    ): GeminiImageResult = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/models/$modelName:generateContent"
        val parts = JSONArray()
        if (inputImage != null) {
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().apply {
                        put("mime_type", inputImage.mimeType)
                        put("data", inputImage.base64Data)
                    }
                )
            )
        }
        parts.put(JSONObject().put("text", prompt))

        val bodyJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", parts)
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().put(
                    "responseModalities",
                    JSONArray().put("TEXT").put("IMAGE")
                )
            )
        }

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
            extractImageAndTextResult(rawBody)
        }
    }

    private fun buildRequestBody(
        systemInstruction: String,
        history: List<GeminiChatTurn>,
        userPrompt: String,
        attachments: List<GeminiInlineAttachment> = emptyList()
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
        val currentParts = JSONArray()
        attachments.forEach { att ->
            currentParts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject().apply {
                        put("mime_type", att.mimeType)
                        put("data", att.base64Data)
                    }
                )
            )
        }
        currentParts.put(JSONObject().put("text", userPrompt))

        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", currentParts)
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

    private fun extractImageAndTextResult(jsonText: String): GeminiImageResult {
        val root = runCatching { JSONObject(jsonText) }.getOrNull()
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null)
        val candidates = root.optJSONArray("candidates")
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null)
        if (candidates.length() == 0) {
            return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null)
        }
        val first = candidates.optJSONObject(0)
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null)
        val content = first.optJSONObject("content")
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null)
        val parts = content.optJSONArray("parts")
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null)

        val textSb = StringBuilder()
        var imageBase64: String? = null
        var imageMimeType: String? = null

        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val text = part.optString("text", "")
            if (text.isNotEmpty()) textSb.append(text)

            val inlineObj = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
            if (inlineObj != null && imageBase64 == null) {
                val data = inlineObj.optString("data", "")
                val mime = inlineObj.optString("mimeType", inlineObj.optString("mime_type", "image/png"))
                if (data.isNotBlank()) {
                    imageBase64 = data
                    imageMimeType = mime.ifBlank { "image/png" }
                }
            }
        }
        return GeminiImageResult(
            text = textSb.toString().trim(),
            imageBase64 = imageBase64,
            imageMimeType = imageMimeType
        )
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
        const val FALLBACK_MODEL = "gemini-2.5-flash"

        val IMAGE_MODELS = listOf(
            "gemini-2.5-flash-image",
            "gemini-2.0-flash-exp-image-generation",
            "gemini-nano-banana-2.1"
        )

        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val defaultHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .build()
        }
    }
}

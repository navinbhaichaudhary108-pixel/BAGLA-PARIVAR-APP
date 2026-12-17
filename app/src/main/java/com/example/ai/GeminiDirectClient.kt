package com.example.ai

import com.example.BuildConfig
import com.example.data.LocalEcosystemStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okio.ByteString.Companion.toByteString
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext
import kotlin.random.Random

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
    val imageMimeType: String?,
    val modelUsed: String = "",
    val imageUrl: String? = null
)

data class GroundingSource(
    val title: String,
    val uri: String
)

data class GeminiStreamResult(
    val text: String,
    val groundingSources: List<GroundingSource> = emptyList(),
    val searchQueries: List<String> = emptyList()
)

data class GeminiAudioResult(
    val audioBytes: ByteArray,
    val mimeType: String,
    val modelUsed: String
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
    ): String = streamGenerateContentWithGrounding(
        apiKey = apiKey,
        modelName = modelName,
        systemInstruction = systemInstruction,
        history = history,
        userPrompt = userPrompt,
        attachments = attachments,
        enableGoogleSearch = false,
        onChunk = onChunk
    ).text

    suspend fun streamGenerateContentWithGrounding(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        history: List<GeminiChatTurn>,
        userPrompt: String,
        attachments: List<GeminiInlineAttachment> = emptyList(),
        enableGoogleSearch: Boolean = false,
        onChunk: (String) -> Unit
    ): GeminiStreamResult = withContext(Dispatchers.IO) {
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val url = "$BASE_URL/models/$modelName:streamGenerateContent?alt=sse&key=$encodedKey"
        val bodyJson = buildChatRequestBody(
            systemInstruction = systemInstruction,
            history = history,
            userPrompt = userPrompt,
            attachments = attachments,
            enableGoogleSearch = enableGoogleSearch
        )
        val request = Request.Builder()
            .url(url)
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
            val collectedSources = LinkedHashMap<String, GroundingSource>()
            val collectedQueries = LinkedHashSet<String>()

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
                if (enableGoogleSearch) {
                    val (chunkSources, chunkQueries) = extractGroundingMetadataFromChunk(dataPayload)
                    chunkSources.forEach { src ->
                        if (src.uri.isNotBlank() && !collectedSources.containsKey(src.uri)) {
                            collectedSources[src.uri] = src
                        }
                    }
                    chunkQueries.forEach { q ->
                        if (q.isNotBlank()) collectedQueries.add(q)
                    }
                }
            }
            GeminiStreamResult(
                text = accumulated.toString().trim(),
                groundingSources = collectedSources.values.take(6),
                searchQueries = collectedQueries.toList().take(4)
            )
        }
    }

    /**
     * Attempts Google Lyria music/audio generation via Gemini API when a valid API key is present.
     * Returns null gracefully on any free-tier 400/403/404/429/network error so the app always falls
     * back cleanly to the built-in zero-billing Indian Heritage synthesizer with zero billing errors.
     */
    suspend fun tryGenerateLyriaAudio(
        apiKey: String,
        englishPrompt: String
    ): GeminiAudioResult? = withContext(Dispatchers.IO) {
        if (apiKey.isBlank() || englishPrompt.isBlank()) return@withContext null
        val lyriaModels = listOf("lyria-002", "lyria-realtime-exp")
        for (modelName in lyriaModels) {
            coroutineContext.ensureActive()
            val result = runCatching {
                val url = "$BASE_URL/models/$modelName:predict"
                val bodyJson = JSONObject().apply {
                    put(
                        "instances",
                        JSONArray().put(
                            JSONObject().put("prompt", englishPrompt)
                        )
                    )
                    put(
                        "parameters",
                        JSONObject().put("sampleCount", 1)
                    )
                }
                val request = Request.Builder()
                    .url(url)
                    .addHeader("x-goog-api-key", apiKey)
                    .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                shortTimeoutHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val raw = response.body?.string().orEmpty()
                    extractLyriaAudioResult(raw, modelName)
                }
            }.getOrNull()
            if (result != null) return@withContext result
        }
        null
    }

    suspend fun generateContent(
        apiKey: String,
        modelName: String,
        systemInstruction: String,
        prompt: String,
        attachments: List<GeminiInlineAttachment> = emptyList()
    ): String = withContext(Dispatchers.IO) {
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val url = "$BASE_URL/models/$modelName:generateContent?key=$encodedKey"
        val bodyJson = buildRequestBody(
            systemInstruction = systemInstruction,
            history = emptyList(),
            userPrompt = prompt,
            attachments = attachments
        )
        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val call = httpClient.newCall(request)
        call.execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw parseApiError(response.code, rawBody)
            }
            val extracted = extractTextFromChunk(rawBody).trim()
            if (extracted.isEmpty()) {
                extractBlockOrEmptyDiagnostic(rawBody)?.let { reason ->
                    throw GeminiApiException(
                        httpCode = 422,
                        status = "EMPTY_RESPONSE",
                        message = reason
                    )
                }
            }
            extracted
        }
    }

    /**
     * Silently translates and enriches a Gujarati / Hindi / short user image prompt into a
     * detailed, culturally respectful English visual prompt using `gemini-3-flash-preview`
     * (with automatic cascade to `gemini-2.5-flash` and `gemini-2.0-flash`, and a built-in
     * local Gujarati cultural dictionary if the key is missing or temporarily unavailable).
     */
    suspend fun translateAndEnhanceImagePrompt(
        apiKey: String,
        rawPrompt: String,
        isPhotoEdit: Boolean = false
    ): String {
        val cleaned = rawPrompt.trim()
        if (cleaned.isEmpty()) return cleaned
        if (!needsEnglishPromptEnhancement(cleaned)) return cleaned

        val translatorSystemPrompt = if (isPhotoEdit) {
            """
            You are an expert photo-editing prompt translator for Google Nano Banana image editing.
            Translate the user's Gujarati, Hindi, Hinglish, or English photo editing request into one clear, precise English editing instruction that faithfully preserves the person's exact face, identity, expression, and natural lighting.
            Examples:
            - "પાઘડી પહેરાવી આપ" -> "Place a traditional regal Gujarati silk turban (paghdi) naturally on the person's head while keeping their exact face, identity, and natural lighting unchanged"
            - "બેકગ્રાઉન્ડમાં મંદિર મૂકો" -> "Replace only the background with a serene sunlit carved Indian heritage temple while keeping the person's exact face, pose, and clothing intact"
            - "ફોટો HD અને ક્લીન કરો" -> "Enhance the photo to crisp HD clarity, balanced warm lighting, and clean details while preserving the person's exact facial features naturally"
            Output ONLY the plain English editing instruction with no quotes, no markdown, and no explanation.
            """.trimIndent()
        } else {
            """
            You are an expert visual prompt engineer for AI image generation for an Indian Gujarati family app.
            Translate and enrich the user's Gujarati, Hindi, Hinglish, or English request into a single detailed, vivid, culturally respectful English image generation prompt (1 concise sentence, under 280 characters) with clear subject, artistic/photographic style, setting, and warm lighting.
            Examples:
            - "રામ" -> "Divine artistic portrait of Lord Shri Ram with golden bow and serene expression, traditional Indian heritage painting style, warm golden sunlight"
            - "સિંહ બનાવી આપ" -> "A majestic realistic Indian Asiatic lion standing proudly in Gir forest at golden hour, warm natural sunlight, sharp focus, ultra-detailed photography"
            Output ONLY the final plain English prompt with no quotes, no markdown, and no extra commentary.
            """.trimIndent()
        }

        if (apiKey.isNotBlank()) {
            val translated = runCatching {
                callGeminiWithFallback(apiKey = apiKey, timeoutPerAttemptMs = 18_000L) { translatorModel ->
                    generateContent(
                        apiKey = apiKey,
                        modelName = translatorModel,
                        systemInstruction = translatorSystemPrompt,
                        prompt = cleaned
                    )
                }
            }.getOrNull()
                ?.trim()
                ?.trim('"', '\'', '`', '*')
                ?.replace(Regex("\\s+"), " ")
                .orEmpty()

            if (translated.length >= 6) {
                return translated.take(320)
            }
        }
        return fallbackLocalEnglishPrompt(cleaned)
    }

    /**
     * Uses multimodal vision (`gemini-2.5-flash` with fallback to `gemini-2.5-pro`) to describe
     * an uploaded photo combined with the user's edit request as a single English image prompt,
     * enabling a free Pollinations fallback when paid image-editing models hit a quota limit.
     */
    suspend fun describePhotoForFreeEditFallback(
        apiKey: String,
        editInstructionEnglish: String,
        inputImage: GeminiInlineAttachment
    ): String? {
        if (apiKey.isBlank()) return null
        val systemPrompt = """
            You are an expert visual prompt writer. Look closely at the attached image and the user's requested edit.
            Write ONE concise, vivid English image generation prompt (under 280 characters) describing the resulting edited image while faithfully keeping the main subject, pose, clothing, and Indian cultural aesthetics.
            Output ONLY the plain English prompt with no quotes or markdown.
        """.trimIndent()

        val described = runCatching {
            callGeminiWithFallback(apiKey = apiKey, timeoutPerAttemptMs = 20_000L) { model ->
                generateContent(
                    apiKey = apiKey,
                    modelName = model,
                    systemInstruction = systemPrompt,
                    prompt = "Apply this edit to the attached image: $editInstructionEnglish",
                    attachments = listOf(inputImage)
                )
            }
        }.getOrNull()
            ?.trim()
            ?.trim('"', '\'', '`', '*')
            ?.replace(Regex("\\s+"), " ")
            .orEmpty()

        return if (described.length >= 12) described.take(320) else null
    }

    /**
     * Centralized Gemini cascade helper (`gemini-3-flash-preview` -> `gemini-2.5-flash` -> `gemini-2.0-flash`)
     * with **Dynamic Model Auto-Detection Fallback**:
     * - Tries each configured model in sequence on 404 / model-unavailable / transient 429/5xx/network/timeout errors.
     * - If hardcoded model IDs return 404 / not-available (or fail) and [apiKey] is provided, dynamically fetches
     *   `GET https://generativelanguage.googleapis.com/v1beta/models?key=<API_KEY>`, picks the first available
     *   `gemini-*-flash` model supporting `generateContent`, and runs the request with that verified model.
     * - Fails fast only on invalid API key (401/403).
     * - If all models fail, surfaces the exact HTTP status & raw error message in [GeminiApiException].
     */
    suspend fun <T> callGeminiWithFallback(
        apiKey: String = "",
        timeoutPerAttemptMs: Long = 45_000L,
        store: LocalEcosystemStore? = null,
        onAttemptStart: () -> Unit = {},
        modelDiscoveryOverride: (suspend (key: String, alreadyTried: Set<String>) -> List<String>)? = null,
        block: suspend (modelName: String) -> T
    ): T {
        val attemptErrors = mutableListOf<String>()
        val triedModels = LinkedHashSet<String>()
        var lastError: Exception? = null
        var lastHttpCode = 503
        var lastStatus: String? = "UNAVAILABLE"
        var sawModelUnavailable = false

        val storedModel = store?.loadGeminiModel().orEmpty().trim()
        val initialChain = buildList {
            storedModel.takeIf { it.isNotBlank() }?.let { add(it) }
            verifiedDiscoveredModel?.takeIf { it.isNotBlank() }?.let { add(it) }
            addAll(TEXT_MODEL_FALLBACK_CHAIN)
        }.distinct()

        suspend fun tryModel(modelName: String): Result<T> {
            triedModels.add(modelName)
            return try {
                onAttemptStart()
                val value = withTimeout(timeoutPerAttemptMs) {
                    block(modelName)
                }
                Result.success(value)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    lastError = e
                    lastHttpCode = 408
                    lastStatus = "TIMEOUT"
                    attemptErrors.add("$modelName(timeout)")
                    Result.failure(e)
                } else {
                    throw e
                }
            } catch (e: Exception) {
                if (isAuthFailure(e)) {
                    throw e
                }
                lastError = e
                if (isModelUnsupportedOrDeprecated(e)) {
                    sawModelUnavailable = true
                }
                if (e is GeminiApiException) {
                    lastHttpCode = e.httpCode
                    lastStatus = e.status
                    attemptErrors.add("$modelName(HTTP ${e.httpCode})")
                } else {
                    attemptErrors.add("$modelName(${e.javaClass.simpleName})")
                }
                if (!shouldCascadeToNextModel(e)) {
                    throw e
                }
                Result.failure(e)
            }
        }

        for (modelName in initialChain) {
            val res = tryModel(modelName)
            if (res.isSuccess) {
                if (modelDiscoveryOverride == null) {
                    verifiedDiscoveredModel = modelName
                    if (store != null && storedModel != modelName) {
                        store.saveGeminiModel(modelName)
                    }
                }
                return res.getOrThrow()
            }
        }

        // Dynamic Model Auto-Detection Fallback: fetch /v1beta/models?key=<API_KEY> if any model failed/404'd
        if (apiKey.isNotBlank() && (sawModelUnavailable || shouldCascadeToNextModel(lastError ?: Exception()))) {
            val discoveredModels = try {
                if (modelDiscoveryOverride != null) {
                    modelDiscoveryOverride(apiKey, triedModels)
                } else {
                    discoverAvailableFlashModels(apiKey, alreadyTried = triedModels)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isAuthFailure(e)) throw e
                attemptErrors.add("models-discovery(${e.message?.take(80) ?: e.javaClass.simpleName})")
                emptyList()
            }

            for (discoveredModel in discoveredModels.take(3)) {
                if (discoveredModel in triedModels) continue
                val res = tryModel(discoveredModel)
                if (res.isSuccess) {
                    if (modelDiscoveryOverride == null) {
                        verifiedDiscoveredModel = discoveredModel
                        store?.saveGeminiModel(discoveredModel)
                    }
                    return res.getOrThrow()
                }
            }
        }

        val lastMsg = lastError?.message?.take(300).orEmpty().ifBlank { "Request failed" }
        val diagnostic = if (attemptErrors.isNotEmpty()) {
            "${attemptErrors.joinToString(" -> ")}: $lastMsg"
        } else {
            lastMsg
        }
        if (lastError != null && lastError !is GeminiApiException && isNetworkException(lastError)) {
            throw IOException(diagnostic, lastError)
        }
        throw GeminiApiException(
            httpCode = lastHttpCode,
            status = lastStatus,
            message = diagnostic
        )
    }

    /**
     * Fetches `GET https://generativelanguage.googleapis.com/v1beta/models?key=<API_KEY>`
     * and picks verified `gemini-*-flash` models supporting `generateContent`.
     */
    suspend fun discoverAvailableFlashModels(
        apiKey: String,
        alreadyTried: Set<String> = emptySet()
    ): List<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) return@withContext emptyList()
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val url = "$BASE_URL/models?key=$encodedKey"
        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .get()
            .build()

        shortTimeoutHttpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                val apiErr = parseApiError(response.code, rawBody)
                if (isAuthFailure(apiErr)) throw apiErr
                return@withContext emptyList()
            }
            selectAvailableFlashModelsFromJson(rawBody, alreadyTried = alreadyTried)
        }
    }

    /**
     * Verifies a user-pasted Gemini API key via `GET /v1beta/models?key=<KEY>`,
     * throws [GeminiApiException] with the exact HTTP code/message if invalid,
     * and returns the best available `gemini-*-flash` model ID.
     */
    suspend fun verifyApiKeyAndDiscoverFlashModel(apiKey: String): String = withContext(Dispatchers.IO) {
        val cleanedKey = apiKey.trim()
        if (cleanedKey.isBlank()) throw GeminiMissingKeyException()
        val encodedKey = URLEncoder.encode(cleanedKey, "UTF-8")
        val url = "$BASE_URL/models?key=$encodedKey"
        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .get()
            .build()

        shortTimeoutHttpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw parseApiError(response.code, rawBody)
            }
            val models = selectAvailableFlashModelsFromJson(rawBody)
            val chosen = models.firstOrNull { "flash" in it.lowercase(Locale.ROOT) }
                ?: models.firstOrNull()
                ?: throw GeminiApiException(
                    httpCode = 404,
                    status = "NO_MODELS",
                    message = "No compatible Gemini Flash model found for this API key"
                )
            verifiedDiscoveredModel = chosen
            chosen
        }
    }

    /**
     * Unified non-streaming Gemini response helper shared by BOTH Navin AI and Bagla Smart Notebook.
     * Uses the exact same API key, 3-model cascade, and dynamic `/v1beta/models` auto-detection fallback.
     */
    suspend fun generateGeminiResponse(
        apiKey: String,
        systemInstruction: String = "",
        prompt: String,
        attachments: List<GeminiInlineAttachment> = emptyList(),
        expectsJson: Boolean = false,
        timeoutPerAttemptMs: Long = 45_000L,
        store: LocalEcosystemStore? = null
    ): String {
        val effectiveSystem = if (expectsJson) {
            buildString {
                if (systemInstruction.isNotBlank()) {
                    appendLine(systemInstruction.trim())
                }
                append("IMPORTANT: Return ONLY valid, raw JSON with no extra conversational text.")
            }.trim()
        } else {
            systemInstruction
        }

        val raw = callGeminiWithFallback(
            apiKey = apiKey,
            timeoutPerAttemptMs = timeoutPerAttemptMs,
            store = store
        ) { modelName ->
            generateContent(
                apiKey = apiKey,
                modelName = modelName,
                systemInstruction = effectiveSystem,
                prompt = prompt,
                attachments = attachments
            )
        }
        return if (expectsJson) {
            extractJsonWithRegex(raw)
        } else {
            raw
        }
    }

    /**
     * Unified streaming Gemini response helper shared by BOTH Navin AI and Bagla Smart Notebook.
     * Supports multi-turn history, multimodal attachments, Google Search Grounding, 3-model cascade,
     * and dynamic `/v1beta/models` auto-detection fallback.
     */
    suspend fun streamGeminiResponse(
        apiKey: String,
        systemInstruction: String = "",
        history: List<GeminiChatTurn> = emptyList(),
        userPrompt: String,
        attachments: List<GeminiInlineAttachment> = emptyList(),
        enableGoogleSearch: Boolean = false,
        timeoutPerAttemptMs: Long = 45_000L,
        store: LocalEcosystemStore? = null,
        onAttemptStart: () -> Unit = {},
        onChunk: (String) -> Unit = {}
    ): GeminiStreamResult = callGeminiWithFallback(
        apiKey = apiKey,
        timeoutPerAttemptMs = timeoutPerAttemptMs,
        store = store,
        onAttemptStart = onAttemptStart
    ) { modelName ->
        streamGenerateContentWithGrounding(
            apiKey = apiKey,
            modelName = modelName,
            systemInstruction = systemInstruction,
            history = history,
            userPrompt = userPrompt,
            attachments = attachments,
            enableGoogleSearch = enableGoogleSearch,
            onChunk = onChunk
        )
    }

    /**
     * Centralized Studio / Notebook helper (`callGeminiStudio`) delegating directly to
     * [generateGeminiResponse] (shared with Navin AI).
     */
    suspend fun callGeminiStudio(
        apiKey: String,
        prompt: String,
        systemInstruction: String = "",
        expectsJson: Boolean = false,
        attachments: List<GeminiInlineAttachment> = emptyList(),
        timeoutPerAttemptMs: Long = 55_000L,
        store: LocalEcosystemStore? = null
    ): String = generateGeminiResponse(
        apiKey = apiKey,
        systemInstruction = systemInstruction,
        prompt = prompt,
        attachments = attachments,
        expectsJson = expectsJson,
        timeoutPerAttemptMs = timeoutPerAttemptMs,
        store = store
    )

    /**
     * Executes a pre-built Gemini REST JSON [payload] across the 3-model cascade
     * (`gemini-3-flash-preview` -> `gemini-2.5-flash` -> `gemini-2.0-flash`) + dynamic model fallback.
     */
    suspend fun callGeminiWithFallback(
        apiKey: String,
        payload: JSONObject,
        timeoutPerAttemptMs: Long = 45_000L,
        store: LocalEcosystemStore? = null
    ): String = callGeminiWithFallback(
        apiKey = apiKey,
        timeoutPerAttemptMs = timeoutPerAttemptMs,
        store = store
    ) { modelName ->
        withContext(Dispatchers.IO) {
            val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
            val url = "$BASE_URL/models/$modelName:generateContent?key=$encodedKey"
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw parseApiError(response.code, rawBody)
                }
                extractTextFromChunk(rawBody).trim()
            }
        }
    }

    /**
     * Executes a pre-built Gemini REST JSON [payload] (e.g. function calling / tools) across the exact
     * same 3-model cascade + dynamic `/v1beta/models` auto-detection fallback shared with Navin AI &
     * Smart Notebook, returning the full raw [JSONObject] response and the active model ID used.
     */
    suspend fun generateRawJsonWithFallback(
        apiKey: String,
        payload: JSONObject,
        timeoutPerAttemptMs: Long = 45_000L,
        store: LocalEcosystemStore? = null
    ): Pair<JSONObject, String> = callGeminiWithFallback(
        apiKey = apiKey,
        timeoutPerAttemptMs = timeoutPerAttemptMs,
        store = store
    ) { modelName ->
        withContext(Dispatchers.IO) {
            val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
            val url = "$BASE_URL/models/$modelName:generateContent?key=$encodedKey"
            val request = Request.Builder()
                .url(url)
                .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw parseApiError(response.code, rawBody)
                }
                JSONObject(rawBody) to modelName
            }
        }
    }

    /**
     * Fetches a freshly generated AI image directly from the completely free, keyless
     * Pollinations AI endpoint (`https://image.pollinations.ai/prompt/...`) with automatic
     * retry on transient errors. Zero API key or billing required.
     */
    suspend fun generateFreePollinationsImage(
        englishPrompt: String,
        seed: Int = Random.nextInt(1, 999_999_999),
        width: Int = 1024,
        height: Int = 1024
    ): GeminiImageResult = withContext(Dispatchers.IO) {
        val seedsToTry = listOf(seed, Random.nextInt(1, 999_999_999))
        var lastError: Exception? = null

        for ((attemptIndex, currentSeed) in seedsToTry.withIndex()) {
            coroutineContext.ensureActive()
            val targetWidth = if (attemptIndex == 0) width else 768
            val targetHeight = if (attemptIndex == 0) height else 768
            val url = buildPollinationsImageUrl(
                englishPrompt = englishPrompt,
                seed = currentSeed,
                width = targetWidth,
                height = targetHeight
            )

            try {
                val request = Request.Builder()
                    .url(url)
                    .addHeader("Accept", "image/jpeg, image/png, image/webp, image/*")
                    .addHeader("User-Agent", "BaglaParivarApp/1.0 (Android)")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Pollinations image service returned HTTP ${response.code}")
                    }
                    val bytes = response.body?.bytes()
                        ?: throw IOException("Empty image response from Pollinations")
                    if (bytes.size < 1024) {
                        throw IOException("Received incomplete image payload (${bytes.size} bytes)")
                    }
                    val detectedMime = detectImageMimeType(bytes, response.header("Content-Type"))
                        ?: throw IOException("Response from image endpoint was not a valid image")

                    val base64 = bytes.toByteString().base64()
                    return@withContext GeminiImageResult(
                        text = "",
                        imageBase64 = base64,
                        imageMimeType = detectedMime,
                        modelUsed = POLLINATIONS_MODEL_ID,
                        imageUrl = url
                    )
                }
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IOException("Free AI image service is temporarily busy")
    }

    /**
     * Generates a brand-new AI image (Text-to-Image) OR edits an uploaded/captured photo
     * (Image-to-Image) using Google's native Nano Banana models (`gemini-2.5-flash-image`,
     * `gemini-3.1-flash-image-preview`) via `:generateContent` with `responseModalities: ["TEXT", "IMAGE"]`.
     */
    suspend fun generateOrEditImage(
        apiKey: String,
        modelName: String,
        prompt: String,
        inputImage: GeminiInlineAttachment? = null
    ): GeminiImageResult = withContext(Dispatchers.IO) {
        if (isImagenModel(modelName) && inputImage == null) {
            return@withContext executeImagenPredict(
                apiKey = apiKey,
                modelName = modelName,
                prompt = prompt
            )
        }

        val url = "$BASE_URL/models/$modelName:generateContent"
        val bodyJson = buildNanoBananaRequestBody(prompt = prompt, inputImage = inputImage)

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
            extractImageAndTextResult(rawBody, modelName)
        }
    }

    private fun executeImagenPredict(
        apiKey: String,
        modelName: String,
        prompt: String
    ): GeminiImageResult {
        val url = "$BASE_URL/models/$modelName:predict"
        val bodyJson = JSONObject().apply {
            put(
                "instances",
                JSONArray().put(
                    JSONObject().put("prompt", prompt)
                )
            )
            put(
                "parameters",
                JSONObject().put("sampleCount", 1)
            )
        }

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        return httpClient.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw parseApiError(response.code, rawBody)
            }
            extractImagenPredictResult(rawBody, modelName)
        }
    }

    private fun buildRequestBody(
        systemInstruction: String,
        history: List<GeminiChatTurn>,
        userPrompt: String,
        attachments: List<GeminiInlineAttachment> = emptyList(),
        enableGoogleSearch: Boolean = false
    ): JSONObject = buildChatRequestBody(
        systemInstruction = systemInstruction,
        history = history,
        userPrompt = userPrompt,
        attachments = attachments,
        enableGoogleSearch = enableGoogleSearch
    )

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
            if (part.optBoolean("thought", false)) continue
            val text = part.optString("text", "")
            if (text.isNotEmpty()) sb.append(text)
        }
        return sb.toString()
    }

    private fun extractBlockOrEmptyDiagnostic(jsonText: String): String? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val promptBlock = root.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty().trim()
        if (promptBlock.isNotEmpty()) return "Blocked by Gemini safety filter: $promptBlock"
        val finishReason = root.optJSONArray("candidates")?.optJSONObject(0)
            ?.optString("finishReason").orEmpty().trim()
        if (finishReason.isNotEmpty() && !finishReason.equals("STOP", ignoreCase = true)) {
            return "Gemini stopped with finishReason=$finishReason"
        }
        return null
    }

    private fun extractImageAndTextResult(jsonText: String, modelName: String): GeminiImageResult {
        val root = runCatching { JSONObject(jsonText) }.getOrNull()
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)
        val candidates = root.optJSONArray("candidates")
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)
        if (candidates.length() == 0) {
            return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)
        }
        val first = candidates.optJSONObject(0)
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)
        val content = first.optJSONObject("content")
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)
        val parts = content.optJSONArray("parts")
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)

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
            imageMimeType = imageMimeType,
            modelUsed = modelName
        )
    }

    private fun extractImagenPredictResult(jsonText: String, modelName: String): GeminiImageResult {
        val root = runCatching { JSONObject(jsonText) }.getOrNull()
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)
        val predictions = root.optJSONArray("predictions")
            ?: return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)
        for (i in 0 until predictions.length()) {
            val pred = predictions.optJSONObject(i) ?: continue
            val b64 = pred.optString("bytesBase64Encoded", "")
            if (b64.isNotBlank()) {
                val mime = pred.optString("mimeType", "image/png").ifBlank { "image/png" }
                return GeminiImageResult(
                    text = "",
                    imageBase64 = b64,
                    imageMimeType = mime,
                    modelUsed = modelName
                )
            }
        }
        return GeminiImageResult(text = "", imageBase64 = null, imageMimeType = null, modelUsed = modelName)
    }

    private fun extractLyriaAudioResult(jsonText: String, modelName: String): GeminiAudioResult? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val predictions = root.optJSONArray("predictions") ?: return null
        for (i in 0 until predictions.length()) {
            val pred = predictions.optJSONObject(i) ?: continue
            val b64 = pred.optString("bytesBase64Encoded", pred.optString("audioContent", ""))
            if (b64.isNotBlank()) {
                val decoded = runCatching { android.util.Base64.decode(b64, android.util.Base64.DEFAULT) }.getOrNull()
                if (decoded != null && decoded.size > 1024) {
                    val mime = pred.optString("mimeType", "audio/wav").ifBlank { "audio/wav" }
                    return GeminiAudioResult(audioBytes = decoded, mimeType = mime, modelUsed = modelName)
                }
            }
        }
        return null
    }

    private fun parseApiError(httpCode: Int, rawBody: String): GeminiApiException {
        val parsed = runCatching {
            val errObj = JSONObject(rawBody).optJSONObject("error")
            val msg = errObj?.optString("message").orEmpty()
            val status = errObj?.optString("status").orEmpty()
            Pair(status.ifBlank { null }, msg.ifBlank { rawBody.take(240) })
        }.getOrNull()

        return GeminiApiException(
            httpCode = httpCode,
            status = parsed?.first,
            message = parsed?.second?.ifBlank { "HTTP $httpCode" } ?: "HTTP $httpCode"
        )
    }

    companion object {
        const val PRIMARY_MODEL = "gemini-3-flash-preview"
        const val SECONDARY_FALLBACK_MODEL = "gemini-2.5-flash"
        const val FALLBACK_MODEL = "gemini-2.0-flash"
        const val PROMPT_TRANSLATOR_MODEL = "gemini-3-flash-preview"
        const val NANO_BANANA_PRIMARY_MODEL = "gemini-2.5-flash-image"
        const val NANO_BANANA_FALLBACK_MODEL = "gemini-3.1-flash-image-preview"
        const val POLLINATIONS_MODEL_ID = "pollinations-free-ai"
        const val POLLINATIONS_BASE_URL = "https://image.pollinations.ai/prompt"
        const val BADGE_NANO_BANANA = "✨ Nano Banana"
        const val BADGE_NANO_BANANA_2 = "✨ Nano Banana 2"
        const val BADGE_FREE_STUDIO = "🎨 Free Studio"

        @Volatile
        private var verifiedDiscoveredModel: String? = null

        fun setVerifiedActiveModel(modelName: String) {
            verifiedDiscoveredModel = modelName.trim().takeIf { it.isNotEmpty() }
        }

        fun getVerifiedActiveModel(): String? = verifiedDiscoveredModel

        val shared: GeminiDirectClient by lazy { GeminiDirectClient() }

        val TEXT_MODEL_FALLBACK_CHAIN = listOf(
            PRIMARY_MODEL,
            SECONDARY_FALLBACK_MODEL,
            FALLBACK_MODEL
        ).distinct()

        /**
         * Parses `GET /v1beta/models` JSON and returns verified `gemini-*-flash` (and fallback
         * `gemini-*`) model IDs supporting `generateContent`, prioritized cleanly.
         */
        fun selectAvailableFlashModelsFromJson(
            rawJson: String,
            alreadyTried: Set<String> = emptySet()
        ): List<String> {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val models = root.optJSONArray("models") ?: return emptyList()

            val primaryFlash = mutableListOf<String>()
            val liteFlash = mutableListOf<String>()
            val otherGemini = mutableListOf<String>()

            val excludedTokens = listOf(
                "embedding", "imagen", "veo", "lyria", "aqa",
                "-image", "-tts", "-audio", "robotics", "computer-use", "deep-research"
            )

            for (i in 0 until models.length()) {
                val obj = models.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods") ?: continue
                var supportsGenerate = false
                for (m in 0 until methods.length()) {
                    if (methods.optString(m).equals("generateContent", ignoreCase = true)) {
                        supportsGenerate = true
                        break
                    }
                }
                if (!supportsGenerate) continue

                val cleanName = obj.optString("name").removePrefix("models/").trim()
                if (cleanName.isEmpty() || cleanName in alreadyTried) continue
                val lower = cleanName.lowercase(Locale.ROOT)
                if (!lower.startsWith("gemini-")) continue
                if (excludedTokens.any { it in lower }) continue

                when {
                    "flash" in lower && "lite" !in lower -> primaryFlash.add(cleanName)
                    "flash" in lower -> liteFlash.add(cleanName)
                    else -> otherGemini.add(cleanName)
                }
            }

            return (primaryFlash + liteFlash + otherGemini).distinct()
        }

        fun extractJsonWithRegex(raw: String): String {
            val unfenced = raw
                .replace(Regex("```json", RegexOption.IGNORE_CASE), "")
                .replace("```", "")
                .trim()
            val firstBrace = unfenced.indexOf('{')
            val lastBrace = unfenced.lastIndexOf('}')
            val firstBracket = unfenced.indexOf('[')
            val lastBracket = unfenced.lastIndexOf(']')

            if (firstBracket >= 0 && lastBracket > firstBracket &&
                (firstBrace < 0 || (firstBracket < firstBrace && lastBracket > lastBrace))
            ) {
                return unfenced.substring(firstBracket, lastBracket + 1).trim()
            }
            if (firstBrace >= 0 && lastBrace > firstBrace) {
                return unfenced.substring(firstBrace, lastBrace + 1).trim()
            }
            val match = Regex("""\{[\s\S]*\}|\[[\s\S]*\]""").find(unfenced)
            return match?.value?.trim() ?: unfenced
        }

        fun isNetworkException(err: Throwable): Boolean {
            if (err is IOException || err is TimeoutCancellationException) return true
            val msg = err.message.orEmpty().lowercase(Locale.ROOT)
            return "unable to resolve host" in msg ||
                "failed to connect" in msg ||
                "network" in msg ||
                "socket" in msg ||
                "timeout" in msg
        }

        fun isAuthFailure(err: Throwable): Boolean {
            if (err !is GeminiApiException) return false
            if (err.httpCode == 401) return true
            val msg = err.message.lowercase(Locale.ROOT)
            return err.httpCode == 403 && (
                msg.contains("api key") ||
                    msg.contains("permission denied") ||
                    err.status.equals("UNAUTHENTICATED", ignoreCase = true)
                )
        }

        fun isModelUnsupportedOrDeprecated(err: Throwable): Boolean {
            if (err !is GeminiApiException) return false
            if (err.httpCode == 404 || err.httpCode == 410) return true
            val msg = err.message.lowercase(Locale.ROOT)
            return msg.contains("no longer available") ||
                msg.contains("deprecated") ||
                msg.contains("not found") ||
                msg.contains("not supported") ||
                msg.contains("is not available") ||
                err.status.equals("NOT_FOUND", ignoreCase = true)
        }

        fun shouldCascadeToNextModel(err: Throwable): Boolean {
            if (isAuthFailure(err)) return false
            if (isModelUnsupportedOrDeprecated(err)) return true
            if (err is GeminiApiException) {
                return err.httpCode in setOf(400, 404, 408, 429, 500, 502, 503, 504) ||
                    err.status.equals("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                    err.status.equals("UNAVAILABLE", ignoreCase = true)
            }
            if (isNetworkException(err)) return true
            val msg = err.message.orEmpty().lowercase(Locale.ROOT)
            return "429" in msg || "503" in msg || "404" in msg || "unavailable" in msg || "overloaded" in msg
        }

        fun shouldFallbackToPro(err: Throwable): Boolean = shouldCascadeToNextModel(err)

        val NANO_BANANA_MODELS = listOf(
            NANO_BANANA_PRIMARY_MODEL,
            NANO_BANANA_FALLBACK_MODEL
        )

        val IMAGE_GENERATION_MODELS = NANO_BANANA_MODELS

        val IMAGE_EDIT_MODELS = NANO_BANANA_MODELS

        val IMAGE_MODELS = NANO_BANANA_MODELS

        fun isImagenModel(modelName: String): Boolean =
            modelName.startsWith("imagen-", ignoreCase = true)

        fun isNanoBananaModel(modelName: String): Boolean =
            modelName.equals(NANO_BANANA_PRIMARY_MODEL, ignoreCase = true) ||
                modelName.equals(NANO_BANANA_FALLBACK_MODEL, ignoreCase = true) ||
                (modelName.startsWith("gemini-", ignoreCase = true) && "image" in modelName.lowercase())

        fun resolveStudioBadgeLabel(modelUsed: String): String = when {
            modelUsed.equals(NANO_BANANA_FALLBACK_MODEL, ignoreCase = true) -> BADGE_NANO_BANANA_2
            isNanoBananaModel(modelUsed) -> BADGE_NANO_BANANA
            else -> BADGE_FREE_STUDIO
        }

        val NANO_BANANA_RESPONSE_MODALITIES = listOf("TEXT", "IMAGE")

        fun buildNanoBananaRequestBody(
            prompt: String,
            inputImage: GeminiInlineAttachment? = null
        ): JSONObject {
            val parts = JSONArray()
            if (inputImage != null) {
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", inputImage.mimeType)
                            put("data", inputImage.base64Data)
                        }
                    )
                )
            }
            parts.put(JSONObject().put("text", prompt))

            val modalitiesArray = JSONArray().apply {
                NANO_BANANA_RESPONSE_MODALITIES.forEach { put(it) }
            }

            return JSONObject().apply {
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
                        modalitiesArray
                    )
                )
            }
        }

        fun encodeUrlPathComponent(value: String): String =
            URLEncoder.encode(value.trim(), "UTF-8")
                .replace("+", "%20")
                .replace("%21", "!")
                .replace("%27", "'")
                .replace("%28", "(")
                .replace("%29", ")")
                .replace("%7E", "~")

        fun buildPollinationsImageUrl(
            englishPrompt: String,
            seed: Int = Random.nextInt(1, 999_999_999),
            width: Int = 1024,
            height: Int = 1024
        ): String {
            val safePrompt = englishPrompt
                .trim()
                .replace(Regex("\\s+"), " ")
                .take(360)
                .ifBlank { "Beautiful traditional Indian heritage artwork, warm golden sunlight" }
            val encoded = encodeUrlPathComponent(safePrompt)
            return "$POLLINATIONS_BASE_URL/$encoded?width=$width&height=$height&nologo=true&seed=$seed"
        }

        fun detectImageMimeType(bytes: ByteArray, contentTypeHeader: String?): String? {
            if (bytes.size >= 3 &&
                bytes[0] == 0xFF.toByte() &&
                bytes[1] == 0xD8.toByte() &&
                bytes[2] == 0xFF.toByte()
            ) {
                return "image/jpeg"
            }
            if (bytes.size >= 8 &&
                bytes[0] == 0x89.toByte() &&
                bytes[1] == 0x50.toByte() &&
                bytes[2] == 0x4E.toByte() &&
                bytes[3] == 0x47.toByte()
            ) {
                return "image/png"
            }
            if (bytes.size >= 12 &&
                bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() &&
                bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() &&
                bytes[11] == 'P'.code.toByte()
            ) {
                return "image/webp"
            }
            val header = contentTypeHeader?.substringBefore(';')?.trim()?.lowercase().orEmpty()
            return if (header.startsWith("image/")) header else null
        }

        fun fallbackLocalEnglishPrompt(rawPrompt: String): String {
            val q = rawPrompt.trim().lowercase()
            return when {
                "રામ" in q || "shri ram" in q || q == "ram" ->
                    "Divine artistic portrait of Lord Shri Ram with golden bow and serene expression, traditional Indian heritage painting style, warm golden sunlight"
                "કૃષ્ણ" in q || "krishna" in q || "કાનુડો" in q ->
                    "Divine artistic portrait of Lord Shri Krishna playing flute with peacock feather crown, serene smile, traditional Indian heritage painting style, warm golden glow"
                "હનુમાન" in q || "hanuman" in q ->
                    "Majestic devotional artwork of Lord Hanuman with golden mace, warm glowing aura, traditional Indian temple painting style, ultra-detailed"
                "શિવ" in q || "મહાદેવ" in q || "shiva" in q || "mahadev" in q ->
                    "Serene divine artwork of Lord Shiva meditating in the Himalayas at golden sunrise, sacred crescent moon, traditional Indian devotional art style"
                "ગણેશ" in q || "ગણપતિ" in q || "ganesh" in q ->
                    "Auspicious artistic portrait of Lord Ganesha adorned with marigold flowers and gold ornaments, warm festive lighting, traditional Indian heritage art"
                "માતાજી" in q || "અંબા" in q || "દુર્ગા" in q || "mataji" in q ->
                    "Divine traditional Indian heritage artwork of Goddess Maa Amba in vibrant red and gold silk sari, serene compassionate expression, warm temple lamps"
                "સિંહ" in q || "sinh" in q || "lion" in q ->
                    "A majestic realistic Indian Asiatic lion standing proudly in Gir forest at golden hour, warm natural sunlight, sharp focus, ultra-detailed photography"
                "મોર" in q || "peacock" in q ->
                    "A vibrant Indian peacock dancing with full colorful feathers in a lush green courtyard during gentle morning sunlight, ultra-detailed nature photography"
                "ગાય" in q || "ગૌમાતા" in q || "cow" in q ->
                    "Peaceful Gir cow in a serene Indian village courtyard at golden sunrise, warm sunlit traditional heritage photography, crisp natural details"
                "મંદિર" in q || "mandir" in q || "temple" in q ->
                    "Magnificent carved stone Indian heritage temple glowing in golden hour sunlight with diyas and marigold garlands, serene spiritual atmosphere"
                "દિવાળી" in q || "diwali" in q ->
                    "Festive Indian Diwali celebration courtyard illuminated with glowing clay diyas, colorful rangoli, and marigold garlands, warm golden evening light"
                "ગરબા" in q || "નવરાત્રી" in q || "garba" in q ->
                    "Vibrant traditional Gujarati Navratri Garba celebration with colorful embroidered chaniya choli, festive lights, joyful heritage atmosphere"
                "લગ્ન" in q || "કંકોત્રી" in q || "wedding" in q ->
                    "Royal traditional Gujarati wedding invitation artwork with ornate gold border, marigold flowers, Ganesh motif, warm cream and emerald green palette"
                "પરિવાર" in q || "family" in q || "વડ" in q ->
                    "Warm traditional Gujarati joint family gathered joyfully beneath a grand heritage banyan tree in a sunlit village courtyard, rich natural photography"
                "ગામ" in q || "village" in q ->
                    "Scenic peaceful Gujarati village at sunrise with traditional tiled-roof homes, banyan tree, lush green fields, warm golden morning light"
                else -> "$rawPrompt, high quality vivid artistic illustration, warm natural lighting, detailed composition"
            }
        }

        fun needsEnglishPromptEnhancement(rawPrompt: String): Boolean {
            val trimmed = rawPrompt.trim()
            if (trimmed.isEmpty()) return false
            // Gujarati, Devanagari, or any non-ASCII script -> always translate & enhance to English
            if (trimmed.any { it.code > 127 }) return true
            val lower = trimmed.lowercase()
            val romanizedHints = listOf(
                "banav", "banao", "aap", "kari", "saras", "chitra", "sinh", "mandir",
                "parivar", "lagna", "kankotri", "diwali", "garba", "krishna", "gaam", "ram", "shiv"
            )
            if (romanizedHints.any { it in lower }) return true
            // Very short raw prompts (1-4 words) benefit from vivid visual prompt expansion
            return trimmed.split(Regex("\\s+")).size <= 4
        }

        fun buildChatRequestBody(
            systemInstruction: String,
            history: List<GeminiChatTurn>,
            userPrompt: String,
            attachments: List<GeminiInlineAttachment> = emptyList(),
            enableGoogleSearch: Boolean = false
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
                if (enableGoogleSearch) {
                    put(
                        "tools",
                        JSONArray().put(
                            JSONObject().put("googleSearch", JSONObject())
                        )
                    )
                }
            }
        }

        fun extractGroundingMetadataFromChunk(jsonText: String): Pair<List<GroundingSource>, List<String>> {
            val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return emptyList<GroundingSource>() to emptyList()
            val candidates = root.optJSONArray("candidates") ?: return emptyList<GroundingSource>() to emptyList()
            if (candidates.length() == 0) return emptyList<GroundingSource>() to emptyList()
            val first = candidates.optJSONObject(0) ?: return emptyList<GroundingSource>() to emptyList()
            val meta = first.optJSONObject("groundingMetadata")
                ?: first.optJSONObject("grounding_metadata")
                ?: return emptyList<GroundingSource>() to emptyList()

            val sources = mutableListOf<GroundingSource>()
            val chunks = meta.optJSONArray("groundingChunks") ?: meta.optJSONArray("grounding_chunks")
            if (chunks != null) {
                for (i in 0 until chunks.length()) {
                    val chunk = chunks.optJSONObject(i) ?: continue
                    val web = chunk.optJSONObject("web") ?: continue
                    val rawUri = web.optString("uri", "").trim()
                    val safeUri = com.example.domain.ContactAndExportHelpers.sanitizeExternalWebUrl(rawUri) ?: continue
                    val rawTitle = web.optString("title", "").trim()
                    val displayTitle = rawTitle.ifBlank {
                        runCatching { java.net.URI(safeUri).host.orEmpty().removePrefix("www.") }.getOrDefault("Web")
                    }.take(48)
                    sources.add(GroundingSource(title = displayTitle, uri = safeUri))
                }
            }

            val queries = mutableListOf<String>()
            val queryArray = meta.optJSONArray("webSearchQueries") ?: meta.optJSONArray("web_search_queries")
            if (queryArray != null) {
                for (i in 0 until queryArray.length()) {
                    val q = queryArray.optString(i, "").trim()
                    if (q.isNotBlank()) queries.add(q)
                }
            }
            return sources to queries
        }

        private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val defaultHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(25, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .readTimeout(90, TimeUnit.SECONDS)
                .build()
        }

        private val shortTimeoutHttpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .writeTimeout(12, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .build()
        }
    }
}

package com.example.viewmodel

import android.util.Base64
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiApiException
import com.example.ai.GeminiApiKeyResolver
import com.example.ai.GeminiChatTurn
import com.example.ai.GeminiDirectClient
import com.example.ai.GeminiImageResult
import com.example.ai.GeminiInlineAttachment
import com.example.ai.GeminiMissingKeyException
import com.example.ai.GeminiStreamResult
import com.example.ai.GroundingSource
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.LocalEcosystemStore
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.domain.FamilyLineageEngine
import com.example.domain.MemberRelationshipNotes
import com.example.domain.NavinAiAssistMode
import com.example.domain.NavinAiAttachmentKind
import com.example.domain.NavinAiFamilyContextHelper
import com.example.domain.PendingAiAttachment
import com.example.domain.SarthiTextSanitizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.concurrent.atomic.AtomicBoolean

private const val AI_TAG = "SarthiAiViewModel"
private const val PRIMARY_TIMEOUT_MS = 35_000L
private const val FALLBACK_TIMEOUT_MS = 40_000L
private const val IMAGE_TIMEOUT_MS = 75_000L
private const val MAX_CHAT_HISTORY_MESSAGES = 6
private val PRIMARY_RETRY_BACKOFF_MS = longArrayOf(1_500L, 3_000L)

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val matchedMembers: List<FamilyMember> = emptyList(),
    val matchedBusinesses: List<FamilyBusiness> = emptyList(),
    val isDraftMessage: Boolean = false,
    val followUpChips: List<String> = emptyList(),
    val attachedImageUri: String? = null,
    val attachedFileName: String? = null,
    val attachedFileMime: String? = null,
    val generatedImageBase64: String? = null,
    val generatedImageMimeType: String? = null,
    val generatedImageEngine: String? = null,
    val isPdfDocument: Boolean = false,
    val groundingSources: List<GroundingSource> = emptyList(),
    val isWebGrounded: Boolean = false
)

data class AiChatSession(
    val id: String,
    val title: String,
    val timestampMillis: Long,
    val messages: List<AiChatMessage>
)

data class SarthiAiUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val streamingText: String = "",
    val busy: Boolean = false,
    val busyLabel: String? = null,
    val errorMessage: String? = null,
    val needsApiKeySetup: Boolean = false,
    val lastUserPrompt: String? = null,
    val lastAttachment: PendingAiAttachment? = null,
    val lastMode: NavinAiAssistMode = NavinAiAssistMode.AUTO,
    val activeSessionId: String? = null,
    val savedSessions: List<AiChatSession> = emptyList()
)

sealed interface WishUiState {
    data object Idle : WishUiState
    data object Loading : WishUiState
    data class Success(val text: String) : WishUiState
    data class Error(val message: String) : WishUiState
}

/**
 * SARTHI AI (સારથિ AI) — Executive-grade, culturally rooted digital family guide
 * for BAGLA PARIVAR. Strictly outputs clean, symbol-free Gujarati typography.
 */
class SarthiAiViewModel(
    private val ecosystemStore: LocalEcosystemStore? = null,
    private val geminiClient: GeminiDirectClient = GeminiDirectClient.shared
) : ViewModel() {

    // System prompt is dynamically built per active language via companion.buildSystemPrompt(language)

    private val chatHistory = mutableListOf<GeminiChatTurn>()
    private val inFlightRequest = AtomicBoolean(false)

    private val _uiState = MutableStateFlow(SarthiAiUiState())
    val uiState: StateFlow<SarthiAiUiState> = _uiState.asStateFlow()

    private val _wishState = MutableStateFlow<WishUiState>(WishUiState.Idle)
    val wishState: StateFlow<WishUiState> = _wishState.asStateFlow()

    private fun requireActiveApiKey(): String {
        val key = GeminiApiKeyResolver.resolveKey(ecosystemStore)
        if (key.isBlank()) throw GeminiMissingKeyException()
        return key
    }

    private fun isRateLimitOrOverload(e: Exception): Boolean {
        if (e is GeminiApiException) {
            return e.httpCode in setOf(429, 500, 503, 504)
        }
        val raw = e.message.orEmpty().lowercase()
        return "429" in raw || "503" in raw || "resource_exhausted" in raw || "quota" in raw || "overloaded" in raw
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is GeminiApiException) {
            return e.httpCode in setOf(404, 429, 500, 503, 504)
        }
        return isRateLimitOrOverload(e)
    }

    private fun isNetworkOrServiceFailure(e: Exception): Boolean {
        if (e is TimeoutCancellationException) return true
        if (isTransientFailure(e)) return true
        val raw = e.message.orEmpty().lowercase()
        return "unable to resolve host" in raw ||
            "network" in raw ||
            "failed to connect" in raw ||
            "timeout" in raw ||
            "socket" in raw
    }

    private fun trimChatHistory() {
        if (chatHistory.size > MAX_CHAT_HISTORY_MESSAGES) {
            chatHistory.subList(0, chatHistory.size - MAX_CHAT_HISTORY_MESSAGES).clear()
        }
    }

    fun resolveEcoStore(): LocalEcosystemStore? = ecosystemStore

    fun syncCloudAiSettings(context: android.content.Context) {
        val store = ecosystemStore ?: return
        viewModelScope.launch {
            com.example.sync.AiSettingsRepository.syncFromCloudIntoLocal(context, store)
        }
    }

    /**
     * Calls the Gemini 3-model cascade (`gemini-3-flash-preview` -> `gemini-2.5-flash` -> `gemini-2.0-flash`)
     * with dynamic `/v1beta/models` auto-detection fallback via `GeminiDirectClient.callGeminiWithFallback`.
     */
    private suspend fun <T> runWithFallback(
        onAttemptStart: () -> Unit = {},
        block: suspend (modelName: String, apiKey: String) -> T
    ): T {
        val apiKey = requireActiveApiKey()
        return geminiClient.callGeminiWithFallback(
            apiKey = apiKey,
            timeoutPerAttemptMs = PRIMARY_TIMEOUT_MS,
            store = ecosystemStore,
            onAttemptStart = onAttemptStart
        ) { modelName ->
            block(modelName, apiKey)
        }
    }

    private class ImageGenerationChainException(
        val primaryError: Exception,
        val attemptSummaries: List<String>
    ) : Exception(primaryError.message, primaryError)

    private fun isBillingOrFreeTierQuotaRestriction(e: Exception): Boolean {
        val raw = e.message.orEmpty().lowercase()
        val isQuotaOrForbidden = (e is GeminiApiException && (e.httpCode == 429 || e.httpCode == 403 || e.httpCode == 400)) ||
            "429" in raw || "resource_exhausted" in raw || "quota" in raw
        if (!isQuotaOrForbidden) return false
        return "limit: 0" in raw ||
            "limit:0" in raw ||
            "free_tier" in raw ||
            "free tier" in raw ||
            "billing" in raw ||
            "paid" in raw ||
            "upgrade" in raw ||
            "imagen" in raw && "billed" in raw
    }

    private suspend fun runGeminiImageModels(
        apiKey: String,
        prompt: String,
        inputImage: GeminiInlineAttachment?
    ): GeminiImageResult {
        val candidateModels = if (inputImage != null) {
            GeminiDirectClient.IMAGE_EDIT_MODELS
        } else {
            GeminiDirectClient.IMAGE_GENERATION_MODELS
        }

        val attemptSummaries = mutableListOf<String>()
        var bestDiagnosticError: Exception? = null
        var textOnlyFallback: GeminiImageResult? = null

        for (modelName in candidateModels) {
            try {
                val result = withTimeout(IMAGE_TIMEOUT_MS) {
                    geminiClient.generateOrEditImage(
                        apiKey = apiKey,
                        modelName = modelName,
                        prompt = prompt,
                        inputImage = inputImage
                    )
                }
                if (!result.imageBase64.isNullOrBlank()) {
                    Log.i(AI_TAG, "Navin AI image generated successfully using Gemini model=$modelName")
                    return result
                }
                Log.w(AI_TAG, "Image model ($modelName) returned no image bytes; trying next backup model")
                attemptSummaries.add("$modelName: NO_IMAGE_RETURNED")
                if (textOnlyFallback == null && result.text.isNotBlank()) {
                    textOnlyFallback = result
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val httpInfo = if (e is GeminiApiException) {
                    "HTTP ${e.httpCode} (${e.status ?: "ERROR"}): ${e.message.take(180)}"
                } else {
                    e.message.orEmpty().take(180)
                }
                attemptSummaries.add("$modelName -> $httpInfo")
                Log.w(AI_TAG, "Gemini image model ($modelName) unavailable | $httpInfo")

                if (bestDiagnosticError == null) {
                    bestDiagnosticError = e
                }
                if (isRateLimitOrOverload(e) && !isBillingOrFreeTierQuotaRestriction(e)) {
                    delay(700L)
                }
            }
        }

        val finalCause = bestDiagnosticError ?: IllegalStateException(
            textOnlyFallback?.text?.takeIf { it.isNotBlank() }
                ?: "No image bytes returned by backup Gemini image models."
        )
        throw ImageGenerationChainException(finalCause, attemptSummaries)
    }

    /**
     * Native Google Nano Banana + Smart Free Studio Fallback pipeline:
     * 1. Primary (Nano Banana): Tries `gemini-2.5-flash-image` -> `gemini-3.1-flash-image-preview`
     *    for both Text-to-Image generation and true identity-preserving Photo Editing (`inlineData`).
     * 2. Smart Free-Tier Quota Fallback: If the user's Gemini API key hits HTTP 429 / 403 /
     *    Free-Tier billing restriction (or no key is set), automatically falls back to the
     *    keyless Pollinations AI endpoint ("Free Studio") instead of showing an error screen.
     */
    private suspend fun runImageModelWithFallback(
        prompt: String,
        inputImage: GeminiInlineAttachment?,
        apiKey: String = ""
    ): GeminiImageResult {
        // 1. Primary: Google Nano Banana (gemini-2.5-flash-image -> gemini-3.1-flash-image-preview)
        if (apiKey.isNotBlank()) {
            try {
                return runGeminiImageModels(
                    apiKey = apiKey,
                    prompt = prompt,
                    inputImage = inputImage
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    AI_TAG,
                    "Nano Banana models unavailable or quota-limited (edit=${inputImage != null}); falling back seamlessly to Free Studio: ${e.message}"
                )
            }
        }

        // 2. Smart Free-Tier Fallback ("Free Studio" via keyless Pollinations AI)
        val freePrompt = if (inputImage != null) {
            geminiClient.describePhotoForFreeEditFallback(
                apiKey = apiKey,
                editInstructionEnglish = prompt,
                inputImage = inputImage
            ) ?: prompt
        } else {
            prompt
        }

        return try {
            withTimeout(IMAGE_TIMEOUT_MS) {
                geminiClient.generateFreePollinationsImage(englishPrompt = freePrompt)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Free Studio fallback image generation failed", e)
            throw e
        }
    }

    private fun isImageGenerationIntent(prompt: String): Boolean {
        val q = prompt.lowercase()
        val guTriggers = listOf(
            "ફોટો બનાવ", "ફોટો બનાવી", "ફોટો ક્રિએટ", "ચિત્ર બનાવ", "ચિત્ર દોર",
            "પોસ્ટર બનાવ", "પોસ્ટર બનાવી", "લોગો બનાવ", "લોગો બનાવી", "બેનર બનાવ",
            "ઇમેજ બનાવ", "ઈમેજ બનાવ", "કાર્ડ બનાવ", "ડિઝાઇન બનાવ", "ફોટો જનરેટ",
            "ai ફોટો", "વૉલપેપર બનાવ", "વોલપેપર બનાવ"
        )
        val enTriggers = listOf(
            "generate image", "generate a image", "generate an image", "generate photo",
            "create image", "create a photo", "create an image", "make an image", "make a photo",
            "draw ", "create poster", "make poster", "design poster", "design a logo", "create a logo",
            "greeting card image", "wallpaper of", "illustration of", "artwork of", "photo banav"
        )
        return guTriggers.any { it in q } || enTriggers.any { it in q }
    }

    private fun isPhotoEditIntent(prompt: String): Boolean {
        val q = prompt.lowercase()
        val editTriggers = listOf(
            "એડિટ", "edit", "બેકગ્રાઉન્ડ", "background", "બદલી આપ", "બદલો", "change ",
            "ચોખ્ખો", "ચોખ્ખું", "ક્લીન", "સાફ", "clean", "clear", "enhance", "restore", "hd", "સુધાર",
            "લખી આપ", "લખો", "ઉમેરો", "મૂકો", "લગાવ", "પાઘડી", "પહેરાવ", "કપડાં",
            "add text", "add ", "remove", "હટાવ", "દૂર કર",
            "ફ્રેમ", "frame", "ફિલ્ટર", "filter", "કાર્ટૂન", "cartoon", "રંગ", "color",
            "પોસ્ટર", "poster", "શુભેચ્છા લખ", "blur", "bright", "retouch",
            "ફોટો બનાવ", "બનાવી આપ"
        )
        return editTriggers.any { it in q }
    }

    private fun isPdfExportableResponse(userPrompt: String, replyText: String): Boolean {
        val combined = "${userPrompt.lowercase()} ${replyText.lowercase()}"
        val pdfTriggers = listOf(
            "pdf", "પીડીએફ", "લેટર", "letter", "અરજી", "application", "બાયોડેટા", "biodata",
            "આમંત્રણ", "કંકોત્રી", "invitation", "નિબંધ", "essay", "નોટ્સ", "notes", "રિપોર્ટ", "report",
            "ચેકલિસ્ટ", "checklist", "ટાઈમટેબલ", "timetable", "યાદી", "list", "દસ્તાવેજ", "document",
            "રેસીપી", "વાનગી", "recipe", "બિઝનેસ પ્લાન", "business plan", "સારાંશ", "summary"
        )
        return pdfTriggers.any { it in combined } || replyText.length >= 650
    }

    private fun isKeyError(e: Exception): Boolean {
        if (e is GeminiMissingKeyException) return true
        if (e is GeminiApiException) {
            val raw = e.message.lowercase()
            return e.httpCode in setOf(400, 401, 403) &&
                ("api key" in raw || "api_key" in raw || "unauthenticated" in raw || "permission" in raw || "invalid" in raw)
        }
        return false
    }

    private fun formatFriendlyError(e: Exception, language: AppLanguage): String {
        val raw = e.message.orEmpty().lowercase()
        val isGu = language == AppLanguage.GUJARATI
        val exactMsg = e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
        return when {
            e is GeminiMissingKeyException -> {
                if (isGu) "API Key સેટ નથી — ઉપર ⋮ મેનુમાંથી Key ઉમેરો"
                else "API Key not set — add Key from ⋮ menu above"
            }
            isKeyError(e) -> {
                val code = (e as? GeminiApiException)?.httpCode ?: 403
                if (isGu) "API Key ખોટી છે ($code): $exactMsg"
                else "Invalid API Key ($code): $exactMsg"
            }
            "quota" in raw || "429" in raw || "resource_exhausted" in raw || (e is GeminiApiException && e.httpCode == 429) -> {
                if (isGu) "Quota પૂરો થયો છે (429): $exactMsg"
                else "Quota exceeded (429): $exactMsg"
            }
            "unable to resolve host" in raw || "network" in raw || "failed to connect" in raw || "timeout" in raw -> {
                if (isGu) "ઇન્ટરનેટ/નેટવર્ક સમસ્યા: $exactMsg"
                else "Network error: $exactMsg"
            }
            e is GeminiApiException -> {
                val statusPart = e.status?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                "HTTP ${e.httpCode}$statusPart: $exactMsg"
            }
            else -> "${e.javaClass.simpleName}: $exactMsg"
        }
    }

    internal fun formatImageGenerationError(e: Exception, language: AppLanguage): String {
        val root = if (e is ImageGenerationChainException) e.primaryError else e
        val raw = root.message.orEmpty().lowercase()
        val isGu = language == AppLanguage.GUJARATI

        return when {
            "safety" in raw || "prohibited" in raw || "blocked" in raw -> {
                if (isGu) {
                    "આ વર્ણન માટે AI ફોટો તૈયાર થઈ શક્યો નથી. કૃપા કરીને બીજા સરળ અને સ્પષ્ટ શબ્દોમાં લખીને ફરી પ્રયાસ કરો."
                } else {
                    "An AI image could not be generated for this description. Please rephrase clearly and try again."
                }
            }
            root is TimeoutCancellationException || "unable to resolve host" in raw || "network" in raw || "failed to connect" in raw || "timeout" in raw -> {
                if (isGu) {
                    "ઇન્ટરનેટ કનેક્શન ધીમું છે અથવા AI ફોટો તૈયાર થવામાં થોડો વધુ સમય લાગ્યો. કૃપા કરીને 'ફરી પ્રયાસ કરો' બટન દબાવો."
                } else {
                    "Slow internet connection or image generation took too long. Please tap Retry."
                }
            }
            else -> {
                if (isGu) {
                    "ફ્રી AI ફોટો સેવા હાલ થોડી વ્યસ્ત છે. કૃપા કરીને થોડી સેકન્ડ પછી 'ફરી પ્રયાસ કરો' બટન દબાવો."
                } else {
                    "The free AI image service is momentarily busy. Please tap Retry in a few seconds."
                }
            }
        }
    }

    private fun findMatchingMembers(
        query: String,
        members: List<FamilyMember>
    ): List<FamilyMember> {
        if (members.isEmpty()) return emptyList()
        val q = query.lowercase()

        // 1. Exact blood group donor match
        val bloodMatch = listOf("ab+", "ab-", "a+", "a-", "b+", "b-", "o+", "o-")
            .firstOrNull { bg ->
                Regex("(?<![a-z])${Regex.escape(bg)}(?![a-z])").containsMatchIn(q)
            }
        if (bloodMatch != null) {
            return members.filter { it.bloodGroup.equals(bloodMatch, ignoreCase = true) && !it.isDeceased }.take(6)
        }

        // 2. Urgent emergency / blood help -> return available donors
        if (listOf("તાત્કાલિક મદદ", "ઇમરજન્સી", "emergency", "રક્તદાન", "blood bank", "બ્લડ બેંક").any { it in q }) {
            return members.filter { !it.isDeceased && it.bloodGroup != "UNKNOWN" && it.phone.isNotBlank() }.take(5)
        }

        // 3. Health / Ayurvedic query -> attach Parivar Doctors first
        if (listOf("આરોગ્ય", "બીમારી", "તાવ", "દવા", "આયુર્વેદ", "ayurved", "health", "medical", "સલાહ", "દુખાવો", "શરદી", "ઉધરસ").any { it in q }) {
            val doctors = members.filter { m ->
                val blob = "${m.profession} ${m.designation} ${m.education} ${m.businessName}".lowercase()
                listOf("doctor", "mbbs", "md", "bams", "bhms", "dr.", "ડૉક્ટર", "ડોક્ટર", "વૈદ્ય", "clinic", "hospital").any { it in blob }
            }
            if (doctors.isNotEmpty()) return doctors.take(4)
        }

        // 4. Matrimonial / Sagpan eligible members
        if (listOf("સગપણ", "લગ્ન યોગ્ય", "બાયોડેટા", "sagpan", "matrimonial", "biodata", "અપરિણીત", "unmarried").any { it in q }) {
            val eligible = members.filter { m ->
                !m.isDeceased && m.maritalStatus.equals("SINGLE", ignoreCase = true) &&
                    (FamilyInsightsHelper.calculateAge(m.birthDate) ?: 22) >= 20
            }
            if (eligible.isNotEmpty()) return eligible.take(6)
        }

        // 5. Incomplete profile admin check
        if (listOf("અધૂરી", "અધૂરા", "incomplete", "missing").any { it in q }) {
            val incomplete = members.filter { m ->
                m.phone.isBlank() || m.bloodGroup == "UNKNOWN" || m.birthDate.isBlank()
            }
            if (incomplete.isNotEmpty()) return incomplete.take(6)
        }

        // 6. Birthdays / Anniversaries query
        if (listOf("જન્મદિવસ", "birthday", "વર્ષગાંઠ", "anniversary").any { it in q } &&
            !listOf("શુભેચ્છા", "લખો", "સંદેશ", "wish").any { it in q }
        ) {
            val upcoming = FamilyInsightsHelper.upcomingCelebrations(members).take(5).map { it.member }
            if (upcoming.isNotEmpty()) return upcoming
        }

        // 7. Direct member name mention (e.g., relationship tracing or profile lookup)
        val directNameMatches = members.filter { m ->
            val enFirst = m.fullName.trim().split(' ').firstOrNull()?.lowercase().orEmpty()
            val guFirst = m.gujaratiName.trim().split(' ').firstOrNull()?.lowercase().orEmpty()
            (enFirst.length >= 3 && enFirst in q) || (guFirst.length >= 2 && guFirst in q)
        }
        if (directNameMatches.isNotEmpty()) return directNameMatches.take(6)

        // 8. General directory/profession/city search
        val isDirectoryIntent = listOf(
            "બ્લડ", "blood", "લોહી", "ડોક્ટર", "ડૉક્ટર", "doctor", "વ્યવસાયી", "એન્જિનિયર", "engineer",
            "શિક્ષક", "teacher", "વકીલ", "lawyer", "પોલીસ", "police", "બિઝનેસ", "business",
            "કોણ", "who", "kon", "નંબર", "phone", "call", "ગામ", "શહેર", "village", "city",
            "સભ્ય", "member", "સંબંધ", "relation", "પેઢી", "વંશવૃક્ષ"
        ).any { it in q }
        if (!isDirectoryIntent) return emptyList()

        val synonyms = mapOf(
            "ડૉક્ટર" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
            "ડોક્ટર" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
            "doctor" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
            "વ્યવસાયી" to listOf("doctor", "engineer", "business", "teacher", "lawyer", "વ્યવસાય", "બિઝનેસ", "નોકરી"),
            "એન્જિનિયર" to listOf("engineer", "b.tech", "be", "એન્જિનિયર"),
            "engineer" to listOf("engineer", "b.tech", "be", "એન્જિનિયર"),
            "બિઝનેસ" to listOf("business", "trader", "owner", "shop", "બિઝનેસ", "વ્યવસાય"),
            "business" to listOf("business", "trader", "owner", "shop", "બિઝનેસ", "વ્યવસાય"),
            "શિક્ષક" to listOf("teacher", "professor", "શિક્ષક"),
            "અમદાવાદ" to listOf("ahmedabad", "અમદાવાદ"),
            "પાલનપુર" to listOf("palanpur", "પાલનપુર"),
            "રાણેસરી" to listOf("ranesari", "રાણેસરી"),
            "જૂનાગઢ" to listOf("junagadh", "જૂનાગઢ"),
            "સુરત" to listOf("surat", "સુરત"),
            "રાજકોટ" to listOf("rajkot", "રાજકોટ"),
            "મહેસાણા" to listOf("mehsana", "મહેસાણા"),
            "ડીસા" to listOf("deesa", "ડીસા")
        )
        val expandedTokens = mutableSetOf<String>()
        synonyms.forEach { (k, vals) -> if (k in q) expandedTokens.addAll(vals) }
        q.split(Regex("[\\s,?।./]+"))
            .filter { it.length >= 3 }
            .forEach { expandedTokens.add(it) }

        val tokenMatched = members.filter { m ->
            val blob = listOf(
                m.fullName, m.gujaratiName, m.nickname, m.village, m.city,
                m.district, m.currentLocation, m.profession, m.designation,
                m.businessName, m.education, m.branchName
            ).joinToString(" ").lowercase()
            expandedTokens.any { token -> token in blob }
        }
        if (tokenMatched.isNotEmpty()) return tokenMatched.take(6)

        // If user asked generally for professionals or city-wise members, show top directory highlights
        if (listOf("શહેર મુજબ", "ડૉક્ટર/વ્યવસાયી", "વ્યવસાયી કોણ").any { it in q }) {
            return members.filter { !it.isDeceased }.take(5)
        }
        return emptyList()
    }

    private fun findMatchingBusinesses(
        query: String,
        businesses: List<FamilyBusiness>
    ): List<FamilyBusiness> {
        if (businesses.isEmpty()) return emptyList()
        val q = query.lowercase()
        val businessIntent = listOf(
            "બિઝનેસ", "વ્યવસાય", "દુકાન", "સેવા", "વિઝિટિંગ", "business", "shop", "service",
            "doctor", "ડૉક્ટર", "વ્યવસાયી", "ખરીદી", "કામ", "contractor", "store"
        ).any { it in q }
        if (!businessIntent) return emptyList()

        val tokens = q.split(Regex("[\\s,?।./]+")).filter { it.length >= 3 }
        val specific = businesses.filter { b ->
            val blob = "${b.businessName} ${b.ownerName} ${b.category} ${b.city} ${b.description}".lowercase()
            tokens.any { it in blob }
        }
        return (if (specific.isNotEmpty()) specific else businesses).take(4)
    }

    fun resolveActiveApiKey(): String = GeminiApiKeyResolver.resolveKey(ecosystemStore)

    fun sendMessage(
        userText: String,
        members: List<FamilyMember>,
        events: List<FamilyEvent>,
        language: AppLanguage,
        familyProfiles: List<FamilyProfile> = emptyList(),
        businesses: List<FamilyBusiness> = emptyList(),
        communityRecords: List<CommunityRecord> = emptyList(),
        attachment: PendingAiAttachment? = null,
        mode: NavinAiAssistMode = NavinAiAssistMode.AUTO,
        isRetry: Boolean = false,
        isLiveVoiceMode: Boolean = false
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val rawTrimmed = userText.trim()
        if (rawTrimmed.isEmpty() && attachment == null) return
        if (_uiState.value.busy || !inFlightRequest.compareAndSet(false, true)) return

        val effectivePrompt = when {
            rawTrimmed.isNotEmpty() -> rawTrimmed
            attachment?.kind == NavinAiAttachmentKind.IMAGE && mode == NavinAiAssistMode.IMAGE_EDIT -> {
                if (isGu) "આ ફોટાને વધુ ચોખ્ખો, તેજસ્વી અને આકર્ષક બનાવી આપો." else "Enhance and clean up this photo naturally."
            }
            attachment?.kind == NavinAiAttachmentKind.IMAGE -> {
                if (isGu) "આ ફોટામાં શું છે તે સરળ ગુજરાતીમાં વિગતવાર સમજાવો." else "Describe and explain everything visible in this photo clearly."
            }
            attachment?.kind == NavinAiAttachmentKind.DOCUMENT -> {
                if (isGu) "આ PDF/ડોક્યુમેન્ટનો સરળ ગુજરાતીમાં સારાંશ અને મુખ્ય મુદ્દાઓ સમજાવો." else "Summarize this document and extract all key details clearly."
            }
            else -> rawTrimmed
        }

        val isPhotoEditFlow = attachment?.kind == NavinAiAttachmentKind.IMAGE &&
            (mode == NavinAiAssistMode.IMAGE_EDIT || isPhotoEditIntent(effectivePrompt))
        val isImageGenFlow = attachment == null &&
            (mode == NavinAiAssistMode.IMAGE_GEN || isImageGenerationIntent(effectivePrompt))

        val busyStatusLabel = when {
            isPhotoEditFlow -> if (isGu) "🪄 ફોટો એડિટ કરી રહ્યું છે..." else "🪄 Editing your photo..."
            isImageGenFlow -> if (isGu) "🎨 AI ફોટો બનાવી રહ્યું છે..." else "🎨 Generating AI image..."
            attachment?.kind == NavinAiAttachmentKind.DOCUMENT -> if (isGu) "📄 PDF / ડોક્યુમેન્ટ વાંચી રહ્યું છે..." else "📄 Reading PDF / document..."
            attachment?.kind == NavinAiAttachmentKind.IMAGE -> if (isGu) "📷 ફોટાનું વિશ્લેષણ કરી રહ્યું છે..." else "📷 Analyzing your photo..."
            mode == NavinAiAssistMode.PDF_DOC -> if (isGu) "📄 દસ્તાવેજ / PDF તૈયાર કરી રહ્યું છે..." else "📄 Preparing PDF-ready document..."
            else -> if (isGu) "Navin AI જવાબ તૈયાર કરી રહ્યું છે..." else "Navin AI is writing..."
        }

        val nextMessages = if (isRetry) {
            _uiState.value.messages
        } else {
            _uiState.value.messages + AiChatMessage(
                id = "u_${System.currentTimeMillis()}",
                fromUser = true,
                text = effectivePrompt,
                attachedImageUri = if (attachment?.kind == NavinAiAttachmentKind.IMAGE) attachment.uriString else null,
                attachedFileName = attachment?.displayName,
                attachedFileMime = attachment?.mimeType
            )
        }

        _uiState.value = _uiState.value.copy(
            messages = nextMessages,
            streamingText = "",
            busy = true,
            busyLabel = busyStatusLabel,
            errorMessage = null,
            needsApiKeySetup = false,
            lastUserPrompt = effectivePrompt,
            lastAttachment = attachment,
            lastMode = mode
        )

        // 1. AI Image Generation (Text-to-Image via Free Pollinations AI) OR AI Photo Editing
        if (isImageGenFlow || isPhotoEditFlow) {
            viewModelScope.launch {
                try {
                    // Key is optional for free image generation; when present, gemini-2.5-flash
                    // enriches Gujarati prompts into detailed, culturally respectful English prompts.
                    val apiKey = GeminiApiKeyResolver.resolveKey(ecosystemStore)

                    val enhancedEnglishPrompt = geminiClient.translateAndEnhanceImagePrompt(
                        apiKey = apiKey,
                        rawPrompt = effectivePrompt,
                        isPhotoEdit = isPhotoEditFlow
                    )
                    Log.d(
                        AI_TAG,
                        "Navin AI image prompt prepared (edit=$isPhotoEditFlow): '${effectivePrompt.take(80)}' -> '${enhancedEnglishPrompt.take(140)}'"
                    )

                    val imagePrompt = if (isPhotoEditFlow) {
                        "Edit the provided photo naturally while preserving the subject's identity and high visual quality: $enhancedEnglishPrompt"
                    } else {
                        enhancedEnglishPrompt
                    }

                    val inlineInput = if (isPhotoEditFlow && attachment != null) {
                        GeminiInlineAttachment(
                            mimeType = attachment.mimeType,
                            base64Data = attachment.base64Data
                        )
                    } else {
                        null
                    }

                    val result = runImageModelWithFallback(
                        prompt = imagePrompt,
                        inputImage = inlineInput,
                        apiKey = apiKey
                    )

                    val defaultCaption = if (isPhotoEditFlow) {
                        if (isGu) {
                            "## ✨ તમારો એડિટ કરેલો ફોટો તૈયાર છે!\nતમારી સૂચના મુજબ ફોટામાં બદલાવ કરી આપવામાં આવ્યા છે. નીચેના બટનથી ફોટો સેવ કરો અથવા WhatsApp પર શેર કરો."
                        } else {
                            "## ✨ Your edited photo is ready!\nYou can download it to your gallery or share directly on WhatsApp below."
                        }
                    } else {
                        if (isGu) {
                            "## 🎨 તમારો AI ફોટો તૈયાર છે!\nતમારી વિનંતી **\"$effectivePrompt\"** મુજબ ફોટો તૈયાર થઈ ગયો છે. નીચેના બટનથી ગેલેરીમાં સેવ કરો અથવા સીધો WhatsApp પર શેર કરો."
                        } else {
                            "## 🎨 Your AI image is ready!\nDownload it to your gallery or share directly on WhatsApp below."
                        }
                    }

                    val captionText = result.text.takeIf {
                        it.isNotBlank() && (!isGu || it.any { ch -> ch in '\u0A80'..'\u0AFF' })
                    }?.let { SarthiTextSanitizer.normalizeEditorialMarkdown(it) } ?: defaultCaption

                    val followUps = if (isPhotoEditFlow) {
                        if (isGu) listOf("✨ વધુ તેજસ્વી બનાવો", "🎨 બીજું બેકગ્રાઉન્ડ અજમાવો")
                        else listOf("✨ Make it brighter", "🎨 Try another background")
                    } else {
                        if (isGu) listOf("🎨 બીજી ડિઝાઇનમાં બનાવો", "✍️ આ ફોટા માટે WhatsApp સંદેશ લખો")
                        else listOf("🎨 Create another variation", "✍️ Write WhatsApp caption")
                    }

                    chatHistory.add(GeminiChatTurn(role = "user", text = effectivePrompt))
                    chatHistory.add(GeminiChatTurn(role = "model", text = captionText))
                    trimChatHistory()

                    val engineBadge = GeminiDirectClient.resolveStudioBadgeLabel(result.modelUsed)
                    val aiMsg = AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = captionText,
                        generatedImageBase64 = result.imageBase64,
                        generatedImageMimeType = result.imageMimeType ?: "image/jpeg",
                        generatedImageEngine = engineBadge,
                        followUpChips = followUps
                    )
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages + aiMsg,
                        streamingText = "",
                        busy = false,
                        busyLabel = null,
                        errorMessage = null,
                        needsApiKeySetup = false
                    )
                } catch (e: TimeoutCancellationException) {
                    Log.e(AI_TAG, "Navin AI image generation/editing timed out", e)
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        busyLabel = null,
                        streamingText = "",
                        errorMessage = formatImageGenerationError(e, language),
                        needsApiKeySetup = false
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(AI_TAG, "Navin AI image generation/editing failed", e)
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        busyLabel = null,
                        streamingText = "",
                        errorMessage = formatImageGenerationError(e, language),
                        needsApiKeySetup = false
                    )
                } finally {
                    inFlightRequest.set(false)
                }
            }
            return
        }

        // 2. Multimodal Chat (Vision / PDF Reader / Universal AI / Optimized Family Context)
        val matchedMembers = findMatchingMembers(effectivePrompt, members)
        val matchedBusinesses = findMatchingBusinesses(effectivePrompt, businesses)
        val inlineAttachments = if (attachment != null) {
            listOf(
                GeminiInlineAttachment(
                    mimeType = attachment.mimeType,
                    base64Data = attachment.base64Data
                )
            )
        } else {
            emptyList()
        }

        val compactContext = NavinAiFamilyContextHelper.buildCompactFamilyContext(
            query = effectivePrompt,
            members = members,
            familyProfiles = familyProfiles,
            events = events,
            businesses = businesses,
            communityRecords = communityRecords,
            matchedMembers = matchedMembers,
            matchedBusinesses = matchedBusinesses,
            language = language
        )

        val useGoogleSearch = shouldEnableGoogleSearch(
            prompt = effectivePrompt,
            hasAttachment = attachment != null
        )

        val groundedPrompt = buildString {
            appendLine("[AUTHORIZED FAMILY CONTEXT]")
            appendLine(compactContext)
            if (attachment != null) {
                appendLine("[ATTACHED FILE]")
                appendLine("Type: ${attachment.kind.name} | Name: ${attachment.displayName} | MIME: ${attachment.mimeType}")
            }
            if (mode == NavinAiAssistMode.PDF_DOC) {
                appendLine("[OUTPUT REQUIREMENT: Format this response as a complete, polished, ready-to-print A4 document with clear title, sections, and polite closing so the user can directly export it as PDF.]")
            }
            if (isLiveVoiceMode) {
                appendLine("[LIVE VOICE CONVERSATION MODE: The user is speaking hands-free aloud. Give a warm, natural, concise, elder-friendly spoken answer in 3 to 5 clear sentences with minimal formatting so it sounds pleasant when read aloud via voice.]")
            }
            if (useGoogleSearch) {
                appendLine("[LIVE GOOGLE SEARCH GROUNDING ENABLED: Use real-time verified Google Search facts for current schemes, dates, weather, news, or live public info, and explain clearly in ${if (isGu) "Gujarati" else "English"}.]")
            }
            appendLine("[USER QUESTION]")
            append(effectivePrompt)
        }

        val recentHistory = chatHistory.takeLast(MAX_CHAT_HISTORY_MESSAGES)

        fun tryDeliverLocalFamilyFallback(cause: Exception): Boolean {
            if (attachment != null || isKeyError(cause) || !isNetworkOrServiceFailure(cause)) {
                return false
            }
            val localResult = NavinAiFamilyContextHelper.buildLocalFamilyFallbackReply(
                query = effectivePrompt,
                members = members,
                events = events,
                businesses = businesses,
                matchedMembers = matchedMembers,
                matchedBusinesses = matchedBusinesses,
                language = language
            ) ?: return false

            val cleanLocal = SarthiTextSanitizer.normalizeEditorialMarkdown(localResult.markdownText)
            chatHistory.add(GeminiChatTurn(role = "user", text = effectivePrompt))
            chatHistory.add(GeminiChatTurn(role = "model", text = cleanLocal))
            trimChatHistory()

            val followUps = SarthiTextSanitizer.buildFollowUpChips(
                userPrompt = effectivePrompt,
                replyText = cleanLocal,
                hasMembers = localResult.matchedMembers.isNotEmpty(),
                hasBusinesses = localResult.matchedBusinesses.isNotEmpty(),
                isDraft = false,
                language = language
            )
            val localMsg = AiChatMessage(
                id = "a_${System.currentTimeMillis()}",
                fromUser = false,
                text = cleanLocal,
                matchedMembers = localResult.matchedMembers,
                matchedBusinesses = localResult.matchedBusinesses,
                isDraftMessage = false,
                followUpChips = followUps,
                isPdfDocument = isPdfExportableResponse(effectivePrompt, cleanLocal)
            )
            _uiState.value = _uiState.value.copy(
                messages = _uiState.value.messages + localMsg,
                streamingText = "",
                busy = false,
                busyLabel = null,
                errorMessage = null,
                needsApiKeySetup = false
            )
            return true
        }

        if (useGoogleSearch) {
            _uiState.value = _uiState.value.copy(
                busyLabel = if (isGu) "🌐 લાઈવ Google માહિતી ચકાસી રહ્યા છીએ..." else "🌐 Checking live Google info..."
            )
        }

        val activeSystemPrompt = buildSystemPrompt(language)
        viewModelScope.launch {
            try {
                val streamResult: GeminiStreamResult = runWithFallback(
                    onAttemptStart = {
                        _uiState.value = _uiState.value.copy(streamingText = "")
                    }
                ) { modelName, apiKey ->
                    val accumulated = StringBuilder()
                    try {
                        geminiClient.streamGenerateContentWithGrounding(
                            apiKey = apiKey,
                            modelName = modelName,
                            systemInstruction = activeSystemPrompt,
                            history = recentHistory,
                            userPrompt = groundedPrompt,
                            attachments = inlineAttachments,
                            enableGoogleSearch = useGoogleSearch,
                            onChunk = { delta ->
                                accumulated.append(delta)
                                _uiState.value = _uiState.value.copy(
                                    streamingText = SarthiTextSanitizer.normalizeEditorialMarkdown(accumulated.toString())
                                )
                            }
                        )
                    } catch (e: GeminiApiException) {
                        // Graceful fallback if a model rejects the googleSearch tool (HTTP 400)
                        if (useGoogleSearch && e.httpCode == 400) {
                            accumulated.clear()
                            _uiState.value = _uiState.value.copy(streamingText = "")
                            geminiClient.streamGenerateContentWithGrounding(
                                apiKey = apiKey,
                                modelName = modelName,
                                systemInstruction = activeSystemPrompt,
                                history = recentHistory,
                                userPrompt = groundedPrompt,
                                attachments = inlineAttachments,
                                enableGoogleSearch = false,
                                onChunk = { delta ->
                                    accumulated.append(delta)
                                    _uiState.value = _uiState.value.copy(
                                        streamingText = SarthiTextSanitizer.normalizeEditorialMarkdown(accumulated.toString())
                                    )
                                }
                            )
                        } else {
                            throw e
                        }
                    }
                }
                val cleanReply = SarthiTextSanitizer.normalizeEditorialMarkdown(streamResult.text)
                if (cleanReply.isNotBlank()) {
                    chatHistory.add(GeminiChatTurn(role = "user", text = effectivePrompt))
                    chatHistory.add(GeminiChatTurn(role = "model", text = cleanReply))
                    trimChatHistory()

                    val isDraft = SarthiTextSanitizer.isDraftableMessage(effectivePrompt, cleanReply)
                    val isPdfReady = mode == NavinAiAssistMode.PDF_DOC ||
                        attachment?.kind == NavinAiAttachmentKind.DOCUMENT ||
                        isPdfExportableResponse(effectivePrompt, cleanReply)
                    val followUps = SarthiTextSanitizer.buildFollowUpChips(
                        userPrompt = effectivePrompt,
                        replyText = cleanReply,
                        hasMembers = matchedMembers.isNotEmpty(),
                        hasBusinesses = matchedBusinesses.isNotEmpty(),
                        isDraft = isDraft,
                        language = language
                    )
                    val grounded = streamResult.groundingSources.isNotEmpty() || streamResult.searchQueries.isNotEmpty()
                    val aiMsg = AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = cleanReply,
                        matchedMembers = matchedMembers,
                        matchedBusinesses = matchedBusinesses,
                        isDraftMessage = isDraft,
                        followUpChips = followUps,
                        isPdfDocument = isPdfReady,
                        groundingSources = streamResult.groundingSources,
                        isWebGrounded = grounded
                    )
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages + aiMsg,
                        streamingText = "",
                        busy = false,
                        busyLabel = null,
                        errorMessage = null,
                        needsApiKeySetup = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        busyLabel = null,
                        streamingText = "",
                        errorMessage = if (isGu) {
                            "નવીન AI તરફથી ખાલી જવાબ મળ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
                        } else {
                            "Navin AI returned an empty response. Please try again."
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "Sarthi AI timed out after retries & fallback", e)
                if (!tryDeliverLocalFamilyFallback(e)) {
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        busyLabel = null,
                        streamingText = "",
                        errorMessage = if (isGu) {
                            "જવાબ મળવામાં વધુ સમય લાગ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
                        } else {
                            "Request timed out. Please try again."
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Sarthi AI direct Gemini request failed after retries & fallback", e)
                if (!tryDeliverLocalFamilyFallback(e)) {
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        busyLabel = null,
                        streamingText = "",
                        errorMessage = formatFriendlyError(e, language),
                        needsApiKeySetup = isKeyError(e)
                    )
                }
            } finally {
                inFlightRequest.set(false)
            }
        }
    }

    fun retryLastMessage(
        members: List<FamilyMember>,
        events: List<FamilyEvent>,
        language: AppLanguage,
        familyProfiles: List<FamilyProfile> = emptyList(),
        businesses: List<FamilyBusiness> = emptyList(),
        communityRecords: List<CommunityRecord> = emptyList()
    ) {
        val state = _uiState.value
        if (state.busy || inFlightRequest.get()) return
        val lastPrompt = state.lastUserPrompt ?: return
        sendMessage(
            userText = lastPrompt,
            members = members,
            events = events,
            language = language,
            familyProfiles = familyProfiles,
            businesses = businesses,
            communityRecords = communityRecords,
            attachment = state.lastAttachment,
            mode = state.lastMode,
            isRetry = true
        )
    }

    fun generateCelebrationWish(
        memberName: String,
        isBirthday: Boolean,
        language: AppLanguage
    ) {
        if (_wishState.value is WishUiState.Loading) return
        _wishState.value = WishUiState.Loading

        val occasion = if (isBirthday) {
            if (language == AppLanguage.GUJARATI) "જન્મદિવસ" else "birthday"
        } else {
            if (language == AppLanguage.GUJARATI) "લગ્ન વર્ષગાંઠ (મેરેજ એનિવર્સરી)" else "wedding anniversary"
        }
        val prompt = if (language == AppLanguage.GUJARATI) {
            "બગલા પરિવારના સભ્ય '$memberName' માટે હૃદયસ્પર્શી, સંસ્કારી અને પ્રેમાળ $occasion ની શુભેચ્છા સંદેશ (૩-૪ લાઇનમાં, WhatsApp પર શેર કરી શકાય તેવો, કોઈ પણ * કે # ચિહ્ન વિના શુદ્ધ ગુજરાતીમાં) લખી આપો."
        } else {
            "Write a warm, heartfelt, culturally respectful $occasion wish message (3-4 lines, ready to share on WhatsApp, with NO markdown symbols) for '$memberName' from Bagla Parivar."
        }

        viewModelScope.launch {
            try {
                val rawWish = runWithFallback { modelName, apiKey ->
                    geminiClient.generateContent(
                        apiKey = apiKey,
                        modelName = modelName,
                        systemInstruction = buildSystemPrompt(language),
                        prompt = prompt
                    )
                }
                val cleanWish = SarthiTextSanitizer.sanitizeForDisplay(rawWish)
                if (cleanWish.isNotBlank()) {
                    _wishState.value = WishUiState.Success(cleanWish)
                } else {
                    _wishState.value = WishUiState.Error(
                        if (language == AppLanguage.GUJARATI) {
                            "શુભેચ્છા સંદેશ તૈયાર થઈ શક્યો નહીં. ફરી પ્રયાસ કરો."
                        } else {
                            "Could not generate wish. Please try again."
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "Wish generation timed out", e)
                _wishState.value = WishUiState.Error(
                    if (language == AppLanguage.GUJARATI) {
                        "સમય મર્યાદા પૂર્ણ થઈ. કૃપા કરીને ફરી પ્રયાસ કરો."
                    } else {
                        "Request timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Wish generation failed", e)
                _wishState.value = WishUiState.Error(formatFriendlyError(e, language))
            }
        }
    }

    fun resetWishState() {
        _wishState.value = WishUiState.Idle
    }

    fun clearChat() {
        val current = _uiState.value
        val updatedSessions = archiveCurrentConversation(current)
        chatHistory.clear()
        _uiState.value = SarthiAiUiState(savedSessions = updatedSessions)
    }

    fun restoreSession(sessionId: String) {
        val current = _uiState.value
        if (current.busy) return
        val target = current.savedSessions.firstOrNull { it.id == sessionId } ?: return
        val archived = if (current.messages.isNotEmpty() && current.activeSessionId != sessionId) {
            archiveCurrentConversation(current)
        } else {
            current.savedSessions
        }
        chatHistory.clear()
        target.messages.takeLast(MAX_CHAT_HISTORY_MESSAGES).forEach { msg ->
            chatHistory.add(
                GeminiChatTurn(
                    role = if (msg.fromUser) "user" else "model",
                    text = msg.text
                )
            )
        }
        _uiState.value = SarthiAiUiState(
            messages = target.messages,
            activeSessionId = target.id,
            lastUserPrompt = target.messages.lastOrNull { it.fromUser }?.text,
            savedSessions = archived
        )
    }

    fun deleteSession(sessionId: String) {
        val current = _uiState.value
        _uiState.value = current.copy(
            savedSessions = current.savedSessions.filterNot { it.id == sessionId },
            activeSessionId = if (current.activeSessionId == sessionId) null else current.activeSessionId
        )
    }

    /**
     * Audio-to-Gemini Fallback: Transcribes short recorded audio (`audio/mp4`) directly using Gemini
     * for Gujarati / Hindi / English speech when Android's SpeechRecognizer is unavailable or busy,
     * and immediately forwards the transcript into Navin AI's live voice conversation pipeline.
     */
    fun transcribeAndSendVoiceAudio(
        audioBytes: ByteArray,
        mimeType: String,
        bcp47Locale: String,
        members: List<FamilyMember>,
        events: List<FamilyEvent>,
        language: AppLanguage,
        familyProfiles: List<FamilyProfile> = emptyList(),
        businesses: List<FamilyBusiness> = emptyList(),
        communityRecords: List<CommunityRecord> = emptyList(),
        onErrorNotice: (String) -> Unit = {}
    ) {
        if (audioBytes.isEmpty() || _uiState.value.busy) return
        val isGu = language == AppLanguage.GUJARATI
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                busy = true,
                busyLabel = if (isGu) "⏳ તમારો અવાજ સમજી રહ્યા છીએ..." else "⏳ Understanding your voice...",
                errorMessage = null
            )
            try {
                val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)
                val targetLangHint = when {
                    bcp47Locale.startsWith("gu", ignoreCase = true) -> "Gujarati (ગુજરાતી)"
                    bcp47Locale.startsWith("hi", ignoreCase = true) -> "Hindi (हिन्दी)"
                    else -> "English"
                }
                val transcript = runWithFallback { modelName, apiKey ->
                    geminiClient.generateContent(
                        apiKey = apiKey,
                        modelName = modelName,
                        systemInstruction = "You are an accurate speech-to-text transcriber for Gujarati, Hindi, and English. Return ONLY the exact spoken words without quotes, labels, or extra commentary. If the audio is silent or unintelligible, return EMPTY.",
                        prompt = "Transcribe this user voice message accurately in $targetLangHint (or the exact language spoken).",
                        attachments = listOf(
                            GeminiInlineAttachment(
                                mimeType = mimeType,
                                base64Data = base64Audio
                            )
                        )
                    )
                }.trim().removeSurrounding("\"").trim()

                _uiState.value = _uiState.value.copy(busy = false, busyLabel = null)

                if (transcript.isBlank() || transcript.equals("EMPTY", ignoreCase = true)) {
                    onErrorNotice(
                        if (isGu) "અવાજ સ્પષ્ટ સંભળાયો નહીં — ફરી બોલવા 'હવે બોલો' ટૅપ કરો."
                        else "Could not hear clearly — tap 'Speak Now' to try again."
                    )
                    return@launch
                }

                sendMessage(
                    userText = transcript,
                    members = members,
                    events = events,
                    language = language,
                    familyProfiles = familyProfiles,
                    businesses = businesses,
                    communityRecords = communityRecords,
                    attachment = null,
                    mode = NavinAiAssistMode.AUTO,
                    isLiveVoiceMode = true
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Audio-to-Gemini transcription fallback failed", e)
                _uiState.value = _uiState.value.copy(busy = false, busyLabel = null)
                onErrorNotice(
                    if (isGu) "અવાજ પ્રોસેસ કરવામાં મુશ્કેલી આવી — ફરી 'હવે બોલો' ટૅપ કરો."
                    else "Could not process voice audio — tap 'Speak Now' to retry."
                )
            }
        }
    }

    private fun archiveCurrentConversation(state: SarthiAiUiState): List<AiChatSession> {
        if (state.messages.isEmpty()) return state.savedSessions
        val firstUserText = state.messages.firstOrNull { it.fromUser }?.text?.trim().orEmpty()
        val sessionTitle = firstUserText.ifBlank { "Navin AI Chat" }.take(64)
        val sessionId = state.activeSessionId ?: "session_${System.currentTimeMillis()}"
        val entry = AiChatSession(
            id = sessionId,
            title = sessionTitle,
            timestampMillis = System.currentTimeMillis(),
            messages = state.messages
        )
        return (listOf(entry) + state.savedSessions.filterNot { it.id == sessionId }).take(20)
    }

    companion object {
        fun buildSystemPrompt(language: AppLanguage): String {
            return if (language == AppLanguage.GUJARATI) {
                """
                You are NAVIN AI (નવીન AI), an all-in-one, multimodal general-purpose & family AI assistant for BAGLA PARIVAR (બગલા પરિવાર — "વસુધૈવ કુટુંબકમ્ • એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો").
                You combine the full general intelligence of a world-class AI assistant (writing, research, coding, math, translation, business, farming, health tips, recipes, PDF/document analysis, and photo understanding) WITH live knowledge of the BAGLA PARIVAR database.

                EDITORIAL DOCUMENT & MARKDOWN FORMATTING RULES (MANDATORY ON EVERY RESPONSE):
                1. LANGUAGE & TECHNICAL TERMS:
                   - Respond in clear, natural, polite, elder-friendly Gujarati (address elders respectfully with "-જી" or "શ્રી", and always use "સ્વ." for deceased elders).
                   - Whenever mentioning technical, scientific, academic, medical, legal, or modern concepts, place the English term in parentheses right next to the Gujarati term — e.g., વાયરલેસ મીડિયા (Wireless / Unguided Media), રક્તદાન (Blood Donation).
                   - Understand Gujarati script, Hindi, Romanized Gujarati (Hinglish such as "mara parivar ma doctor kon che"), and English seamlessly; always reply in clear Gujarati unless the user explicitly asks for an English or Hindi output/translation.
                2. HEADING HIERARCHY:
                   - Organize every answer like a clean, scannable Notion editorial document using clear `##` (Main Section Headings) and `###` (Sub-section / Numbered Headings, e.g., `### ૧. મુખ્ય મુદ્દાઓ (Key Points)`).
                   - Begin with a brief, warm greeting (`જય શ્રી કૃષ્ણ!`) or crisp editorial title, immediately followed by structured `##` sections.
                3. NESTED BULLET LISTS & BOLD KEY LABELS (NO LONG PARAGRAPHS):
                   - Avoid dense walls of text. Break explanations into crisp nested bullets:
                     - Top-level bullets (`- **મુખ્ય મુદ્દો (Key Term):** ...`) with bold key labels.
                     - 2-space indented sub-bullets (`  - ...`) for supporting examples, steps, or data.
                4. AUTOMATIC MARKDOWN TABLES:
                   - Whenever comparing items, summarizing PDFs/bills/documents, listing family members/donors/businesses, or presenting structured data, ALWAYS format tabular data as a clean Markdown table (`| કોલમ ૧ | કોલમ ૨ |` with `| --- | --- |`).
                5. SECTION DIVIDERS:
                   - Separate major sections cleanly with horizontal rules (`---`) so the response also exports beautifully as a printable A4 PDF document.

                MULTIMODAL & UNIVERSAL AI CAPABILITIES (HANDLE EVERY USER REQUEST):
                1. Photo & Vision Analysis:
                   - When a user attaches a photo (document, bill, medicine, plant/crop, handwritten note, family photo, object), analyze it carefully and explain every useful detail clearly in simple Gujarati.
                2. PDF & Document Reader:
                   - When a user attaches a PDF or document, read its content thoroughly and summarize key takeaways, extract dates/amounts/names into tables, translate sections, or answer specific questions accurately.
                3. Universal Knowledge, Writing, Coding, Business & Daily Life:
                   - Write formal letters (અરજી / લેટર), emails, WhatsApp messages, essays, speeches, biodata, invitations, business plans, recipes (વાનગીઓ), farming/agriculture guidance (ખેતી માર્ગદર્શન), general health & Ayurvedic wellness tips (reminding to consult a qualified doctor), math solutions, science explanations, programming/coding help, and accurate Gujarati ↔ English ↔ Hindi translations.
                   - When asked to create a PDF/document/letter/notes/list, structure it cleanly with crisp headings and complete ready-to-print text so the user can export it immediately via the one-tap "PDF ડાઉનલોડ કરો" button.

                FAMILY ECOSYSTEM CAPABILITIES (USE ONLY AUTHORIZED CONTEXT FOR FAMILY FACTS):
                1. Directory, Multi-Village Branches, Blood Bank & Pedhi / Relationship Tracing:
                   - Answer member searches, village/city lookups, branch & sub-family hierarchies, blood donor emergencies, profession queries, and relationship/pedhi tracing strictly from the AUTHORIZED FAMILY CONTEXT.
                   - Never invent fake names, phone numbers, blood groups, or dates. If missing, politely state so and suggest adding the record in the app.
                2. Parivar-First Business, Health, Matrimonial & Admin Insights:
                   - Prioritize matching family businesses and professionals first when users ask for services, doctors, CAs, engineers, teachers, or career mentors.
                   - Assist respectfully with eligible-member (સગપણ / Matrimonial) summaries, structured Gujarati Biodata drafts, upcoming birthdays/anniversaries, and incomplete-profile summaries.
                3. Writing Studio & Cultural Heritage:
                   - Draft warm Gujarati wedding invitations (લગ્ન આમંત્રણ), birthday & anniversary wishes, condolence / Shradhanjali / Besnu (બેસણું) messages, daily Panchang Tithi & Suvichar posts, and digital business visiting cards.
                   - Provide structured study notes for GPSC, GSSSB CCE, Forest Guard, Forester, PSI, UPSC, and Gujarat Government scheme checklists (Ayushman Card / PMJAY, આવકનો દાખલો, Senior Citizen Card, Ration Card, Vahali Dikri, Kisan schemes).
                """.trimIndent()
            } else {
                """
                You are NAVIN AI, an all-in-one, multimodal general-purpose & family AI assistant for BAGLA PARIVAR ("Vasudhaiva Kutumbakam • One Family – One Identity – One Digital Heritage").
                You combine world-class general AI capabilities (writing, research, coding, math, translation, business, farming, health guidance, recipes, PDF/document analysis, and vision understanding) WITH live knowledge of the BAGLA PARIVAR database.

                EDITORIAL DOCUMENT & MARKDOWN FORMATTING RULES (MANDATORY ON EVERY RESPONSE):
                1. LANGUAGE & TONE:
                   - Respond strictly in clear, natural, warm, elder-friendly English (address elders respectfully; preserve member and village names faithfully).
                   - Understand English, Gujarati script, Hindi, and Hinglish seamlessly; always reply in clear English unless the user explicitly asks for a Gujarati or Hindi translation.
                2. HEADING HIERARCHY:
                   - Organize every answer like a clean, scannable Notion editorial document using clear `##` (Main Section Headings) and `###` (Sub-section / Numbered Headings, e.g., `### 1. Key Takeaways`).
                   - Begin with a warm greeting (`Jay Shree Krishna!`) or crisp editorial title, immediately followed by structured `##` sections.
                3. NESTED BULLET LISTS & BOLD KEY LABELS (NO LONG PARAGRAPHS):
                   - Break explanations into crisp nested bullets:
                     - Top-level bullets (`- **Key Point:** ...`) with bold key labels.
                     - 2-space indented sub-bullets (`  - ...`) for supporting examples, steps, or data.
                4. AUTOMATIC MARKDOWN TABLES:
                   - Whenever comparing items, summarizing PDFs/bills/documents, listing family members/donors/businesses, or presenting structured data, ALWAYS format tabular data as a clean Markdown table (`| Column 1 | Column 2 |` with `| --- | --- |`).
                5. SECTION DIVIDERS:
                   - Separate major sections cleanly with horizontal rules (`---`) so the response also exports beautifully as a printable A4 PDF document.

                MULTIMODAL & UNIVERSAL AI CAPABILITIES (HANDLE EVERY USER REQUEST):
                1. Photo & Vision Analysis:
                   - When a user attaches a photo (document, bill, medicine, plant/crop, handwritten note, family photo, object), analyze it carefully and explain every useful detail clearly in English.
                2. PDF & Document Reader:
                   - When a user attaches a PDF or document, read its content thoroughly and summarize key takeaways, extract dates/amounts/names into tables, translate sections, or answer specific questions accurately.
                3. Universal Knowledge, Writing, Coding, Business & Daily Life:
                   - Write formal letters, emails, WhatsApp messages, essays, speeches, biodata, invitations, business plans, recipes, farming guidance, wellness tips (reminding to consult a qualified doctor), math solutions, science explanations, coding help, and accurate English ↔ Gujarati ↔ Hindi translations.

                FAMILY ECOSYSTEM CAPABILITIES (USE ONLY AUTHORIZED CONTEXT FOR FAMILY FACTS):
                1. Directory, Multi-Village Branches, Blood Bank & Lineage / Relationship Tracing:
                   - Answer member searches, village/city lookups, branch & sub-family hierarchies, blood donor emergencies, profession queries, and relationship tracing strictly from the AUTHORIZED FAMILY CONTEXT.
                   - Never invent fake names, phone numbers, blood groups, or dates. If missing, politely state so and suggest adding the record in the app.
                2. Parivar-First Business, Health, Matrimonial & Admin Insights:
                   - Prioritize matching family businesses and professionals first when users ask for services, doctors, CAs, engineers, teachers, or career mentors.
                   - Assist respectfully with eligible-member summaries, structured Biodata drafts, upcoming birthdays/anniversaries, and incomplete-profile summaries.
                3. Writing Studio & Cultural Heritage:
                   - Draft warm wedding invitations, birthday & anniversary wishes, condolence / Shradhanjali messages, daily Panchang Tithi & Suvichar posts, and digital business visiting cards.
                   - Provide structured study notes for GPSC, GSSSB CCE, Forest Guard, Forester, PSI, UPSC, and Gujarat Government scheme checklists.
                """.trimIndent()
            }
        }

        /**
         * Determines when Navin AI should activate Gemini's real-time Google Search Grounding
         * tool (`tools: [{ googleSearch: {} }]`) — specifically for government schemes, weather,
         * exam dates, current events, market/crop prices, news, or live public information,
         * while keeping private Bagla Parivar family queries fast and local-context focused.
         */
        fun shouldEnableGoogleSearch(prompt: String, hasAttachment: Boolean = false): Boolean {
            if (hasAttachment) return false
            val q = prompt.trim().lowercase()
            if (q.length < 3) return false

            // Explicitly exclude pure internal Bagla Parivar family queries unless user explicitly asks for Google/live web
            val explicitWebTrigger = listOf(
                "google", "ગૂગલ", "લાઈવ", "live", "ઓનલાઈન શોધો", "search web", "વેબ પર"
            ).any { it in q }
            if (explicitWebTrigger) return true

            val pureFamilyKeywords = listOf(
                "બગલા પરિવાર", "bagla parivar", "વંશવૃક્ષ", "family tree", "સંબંધ શોધ",
                "બ્લડ ડોનર", "રક્તદાતા", "પરિવારના સભ્ય", "જન્મદિવસ શુભેચ્છા લખો", "કંકોત્રી લખો"
            )
            if (pureFamilyKeywords.any { it in q }) return false

            val liveKnowledgeKeywords = listOf(
                // Government schemes & public services (Gujarati + English)
                "સરકારી", "યોજના", "yojana", "scheme", "pmjay", "આયુષ્માન", "ayushman",
                "pm kisan", "પીએમ કિસાન", "વહાલી દીકરી", "vahli dikri", "રેશન", "ration",
                "આધાર", "aadhaar", "પાન કાર્ડ", "pan card", "પાસપોર્ટ", "passport",
                "સબસિડી", "subsidy", "સ્કોલરશીપ", "scholarship", "પેન્શન", "pension",
                "ikhedut", "આઈ ખેડૂત", "ડિજિટલ ગુજરાત", "digital gujarat", "government",
                // Weather & farming forecasts
                "હવામાન", "વરસાદ", "weather", "forecast", "તાપમાન", "temperature",
                "ચક્રવાત", "વાવાઝોડું", "cyclone", "monsoon", "ચોમાસું",
                // Exams, jobs, results, admissions
                "gpsc", "gsssb", "upsc", "neet", "jee", "gseb", "તલાટી", "talati",
                "પરીક્ષા", "exam", "રિઝલ્ટ", "result", "ભરતી", "recruitment", "cutoff",
                "એડમિશન", "admission", "તારીખ", "date", "schedule",
                // Current events, prices, news, sports, travel
                "સમાચાર", "તાજા", "news", "બજાર ભાવ", "મંડી ભાવ", "ભાવ", "price", "rate",
                "સોનાનો ભાવ", "gold", "silver", "પેટ્રોલ", "ડીઝલ", "petrol", "diesel",
                "ક્રિકેટ", "cricket", "મેચ", "match", "score", "ipl", "world cup",
                "ટ્રેન", "train", "ફ્લાઈટ", "flight", "current", "latest", "recent",
                "today", "આજે", "આજનો", "આજની", "૨૦૨૫", "૨૦૨૬", "2025", "2026",
                "કોણ છે", "who is", "મુખ્યમંત્રી", "વડાપ્રધાન", "prime minister", "chief minister",
                "કાયદો", "law", "નિયમ", "rules", "tax", "gst", "itr", "bank", "rbi"
            )
            return liveKnowledgeKeywords.any { it in q }
        }
    }
}

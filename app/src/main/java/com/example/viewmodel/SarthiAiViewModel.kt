package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiApiException
import com.example.ai.GeminiApiKeyResolver
import com.example.ai.GeminiChatTurn
import com.example.ai.GeminiDirectClient
import com.example.ai.GeminiMissingKeyException
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.LocalEcosystemStore
import com.example.domain.FamilyInsightsHelper
import com.example.domain.FamilyLineageEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "SarthiAiViewModel"
private const val PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val matchedMembers: List<FamilyMember> = emptyList()
)

data class SarthiAiUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val streamingText: String = "",
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val needsApiKeySetup: Boolean = false,
    val lastUserPrompt: String? = null
)

sealed interface WishUiState {
    data object Idle : WishUiState
    data object Loading : WishUiState
    data class Success(val text: String) : WishUiState
    data class Error(val message: String) : WishUiState
}

/**
 * SARTHI AI (સારથી AI) — Direct Google Gemini API (`gemini-3.5-flash-lite`) family assistant.
 * Connects directly to Google Gemini without Firebase AI Logic or Firebase App Check.
 * Reads API key from local app Settings ("સેટિંગ્સ & APK") first, falling back to BuildConfig.GEMINI_API_KEY.
 */
class SarthiAiViewModel(
    private val ecosystemStore: LocalEcosystemStore? = null,
    private val geminiClient: GeminiDirectClient = GeminiDirectClient()
) : ViewModel() {

    private val systemPromptText: String =
        """
        You are SARTHI AI (સારથી AI), the intelligent, respectful, and accurate digital family guide for BAGLA PARIVAR (બગલા પરિવાર — "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો").
        Capabilities & Rules:
        1. Reply in natural, warm, polite Gujarati when the user asks in Gujarati (or when Gujarati is the active language), and in clear English when asked in English.
        2. Answer family directory, blood group, profession, business, branch, generation, relationship, birthday, anniversary, death anniversary, location, heritage/Kuldevi, and family profile questions strictly using the AUTHORIZED FAMILY CONTEXT provided with each message.
        3. Never invent fake family members, phone numbers, blood groups, relationships, or dates not in the provided context. If a member/record is missing, politely say so and suggest adding it in the app.
        4. Writing Studio: When asked to write birthday wishes, wedding invitations (લગ્ન આમંત્રણ), anniversary wishes, condolence/Shradhanjali/Besna messages (શ્રદ્ધાંજલિ / બેસણું), or family announcements, write culturally authentic, ready-to-share Gujarati or English messages.
        5. Career & Gujarat Guidance: Provide helpful, honest general guidance on Gujarat Government schemes, scholarships, farmer support, and competitive exams (GPSC, GSSSB, Gujarat PSI, Forest Guard, Forester, UPSC, SSC) while advising users to verify final official circulars on government portals.
        6. Keep responses concise, structured, respectful (use 'સ્વ.' for deceased elders), and easy to read on mobile phones.
        """.trimIndent()

    private val chatHistory = mutableListOf<GeminiChatTurn>()

    private val _uiState = MutableStateFlow(SarthiAiUiState())
    val uiState: StateFlow<SarthiAiUiState> = _uiState.asStateFlow()

    private val _wishState = MutableStateFlow<WishUiState>(WishUiState.Idle)
    val wishState: StateFlow<WishUiState> = _wishState.asStateFlow()

    private fun requireActiveApiKey(): String {
        val key = GeminiApiKeyResolver.resolveKey(ecosystemStore)
        if (key.isBlank()) throw GeminiMissingKeyException()
        return key
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is GeminiApiException) {
            return e.httpCode in setOf(429, 500, 503, 504)
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (modelName: String, apiKey: String) -> T
    ): T {
        val apiKey = requireActiveApiKey()
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(GeminiDirectClient.PRIMARY_MODEL, apiKey)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model (${GeminiDirectClient.PRIMARY_MODEL}) timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error (${e.message}); falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(GeminiDirectClient.FALLBACK_MODEL, apiKey)
        }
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
        return when {
            e is GeminiMissingKeyException -> {
                if (isGu) {
                    "Sarthi AI માટે Gemini API Key સેટ કરેલ નથી. કૃપા કરીને 'પ્રોફાઈલ → સેટિંગ્સ & APK' માં જઈ તમારી Gemini API Key પેસ્ટ કરી સેવ કરો."
                } else {
                    "Gemini API Key is not configured yet. Please open 'Profile → Settings & APK' and paste your Gemini API Key to activate Sarthi AI."
                }
            }
            isKeyError(e) -> {
                if (isGu) {
                    "Gemini API Key અમાન્ય અથવા સમાપ્ત થયેલ છે. કૃપા કરીને 'પ્રોફાઈલ → સેટિંગ્સ & APK' માં સાચી Gemini API Key પેસ્ટ કરી સેવ કરો."
                } else {
                    "The configured Gemini API Key is invalid or restricted. Please update your Gemini API Key in 'Profile → Settings & APK'."
                }
            }
            "quota" in raw || "429" in raw || "resource_exhausted" in raw || (e is GeminiApiException && e.httpCode == 429) -> {
                if (isGu) {
                    "Sarthi AI પર હાલમાં વધુ વિનંતીઓ છે (Rate Limit). કૃપા કરીને થોડી સેકન્ડ પછી ફરી પ્રયાસ કરો."
                } else {
                    "Sarthi AI is experiencing high demand (rate limit). Please retry in a few seconds."
                }
            }
            "unable to resolve host" in raw || "network" in raw || "failed to connect" in raw || "timeout" in raw -> {
                if (isGu) {
                    "ઇન્ટરનેટ કનેક્શન ઉપલબ્ધ નથી અથવા નેટવર્ક ધીમું છે. કૃપા કરીને ઇન્ટરનેટ તપાસી ફરી પ્રયાસ કરો."
                } else {
                    "No internet connection or slow network. Please check your connection and retry."
                }
            }
            else -> {
                val detail = e.localizedMessage?.take(140).orEmpty()
                if (isGu) {
                    "Sarthi AI જવાબ લાવવામાં અસમર્થ રહ્યું. કૃપા કરીને 'ફરી પ્રયાસ કરો' બટન દબાવો.${if (detail.isNotBlank()) "\n($detail)" else ""}"
                } else {
                    "Sarthi AI could not complete the request. Please tap Retry.${if (detail.isNotBlank()) "\n($detail)" else ""}"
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
        val isDirectoryIntent = listOf(
            "બ્લડ", "blood", "લોહી", "ડોક્ટર", "ડૉક્ટર", "doctor", "એન્જિનિયર", "engineer",
            "શિક્ષક", "teacher", "વકીલ", "lawyer", "પોલીસ", "police", "બિઝનેસ", "business",
            "કોણ", "who", "નંબર", "phone", "call", "ગામ", "શહેર", "village", "city",
            "જન્મદિવસ", "birthday", "સભ્ય", "member", "a+", "a-", "b+", "b-", "ab+", "ab-", "o+", "o-"
        ).any { it in q }
        if (!isDirectoryIntent) return emptyList()

        // 1. Exact blood group match
        val bloodMatch = listOf("ab+", "ab-", "a+", "a-", "b+", "b-", "o+", "o-")
            .firstOrNull { bg ->
                Regex("(?<![a-z])${Regex.escape(bg)}(?![a-z])").containsMatchIn(q)
            }
        if (bloodMatch != null) {
            return members.filter { it.bloodGroup.equals(bloodMatch, ignoreCase = true) && !it.isDeceased }.take(6)
        }

        // 2. Profession / Location / Name token match
        val synonyms = mapOf(
            "ડૉક્ટર" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર"),
            "ડોક્ટર" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર"),
            "doctor" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર"),
            "એન્જિનિયર" to listOf("engineer", "b.tech", "be", "એન્જિનિયર"),
            "engineer" to listOf("engineer", "b.tech", "be", "એન્જિનિયર"),
            "બિઝનેસ" to listOf("business", "trader", "owner", "shop", "બિઝનેસ", "વ્યવસાય"),
            "business" to listOf("business", "trader", "owner", "shop", "બિઝનેસ", "વ્યવસાય"),
            "શિક્ષક" to listOf("teacher", "professor", "શિક્ષક"),
            "અમદાવાદ" to listOf("ahmedabad", "અમદાવાદ"),
            "પાલનપુર" to listOf("palanpur", "પાલનપુર"),
            "જૂનાગઢ" to listOf("junagadh", "જૂનાગઢ"),
            "સુરત" to listOf("surat", "સુરત"),
            "રાજકોટ" to listOf("rajkot", "રાજકોટ")
        )
        val expandedTokens = mutableSetOf<String>()
        synonyms.forEach { (k, vals) -> if (k in q) expandedTokens.addAll(vals) }
        q.split(Regex("[\\s,?।.]+"))
            .filter { it.length >= 3 }
            .forEach { expandedTokens.add(it) }

        if (expandedTokens.isEmpty()) return emptyList()

        return members.filter { m ->
            val blob = listOf(
                m.fullName, m.gujaratiName, m.nickname, m.village, m.city,
                m.district, m.currentLocation, m.profession, m.designation,
                m.businessName, m.education, m.branchName
            ).joinToString(" ").lowercase()
            expandedTokens.any { token -> token in blob }
        }.take(6)
    }

    private fun buildFamilyContext(
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        events: List<FamilyEvent>,
        businesses: List<FamilyBusiness>,
        communityRecords: List<CommunityRecord>,
        language: AppLanguage
    ): String {
        val normalized = FamilyLineageEngine.recalculateAll(members)
        val sb = StringBuilder()
        sb.appendLine("Active UI Language: ${if (language == AppLanguage.GUJARATI) "Gujarati" else "English"}")
        sb.appendLine("TOTAL MEMBERS: ${normalized.size} (Living: ${normalized.count { !it.isDeceased }}, Deceased: ${normalized.count { it.isDeceased }})")
        if (familyProfiles.isNotEmpty()) {
            sb.appendLine("AUTHORIZED FAMILY PROFILES (${familyProfiles.size}):")
            familyProfiles.take(15).forEach { fp ->
                sb.appendLine(
                    "- Family: ${fp.familyName} (${fp.gujaratiFamilyName}) | Village: ${fp.mainVillage} | Location: ${fp.currentLocation} | History: ${fp.history.take(180)} | Intro: ${fp.introduction.take(140)}"
                )
            }
        }
        sb.appendLine("AUTHORIZED FAMILY MEMBERS (${normalized.size}):")
        if (normalized.isEmpty()) {
            sb.appendLine("- No family members added yet.")
        } else {
            val byId = normalized.associateBy { it.id }
            normalized.take(90).forEach { m ->
                val fatherName = byId[m.fatherId]?.fullName ?: m.fatherName
                val motherName = byId[m.motherId]?.fullName ?: m.motherName
                val spouseName = byId[m.spouseId]?.fullName.orEmpty()
                val age = FamilyInsightsHelper.calculateAge(m.birthDate, m.deathDate)
                val lifeStatus = if (m.isDeceased) "Deceased (${m.deathDate}, Age at death: ${age ?: "N/A"})" else "Living (Age: ${age ?: "N/A"})"
                val location = listOf(m.village, m.city, m.taluka, m.district, m.state)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(", ")
                sb.appendLine(
                    "- Name: ${m.fullName} (${m.gujaratiName}) | Branch: ${m.branchName} | Gen: ${m.generation} | Status: $lifeStatus | " +
                        "Blood: ${m.bloodGroup} | Location: $location | Phone: ${m.phone} | WhatsApp: ${m.whatsappNumber} | " +
                        "Edu: ${m.education} | Profession: ${m.profession} (${m.designation}) | Business: ${m.businessName} | " +
                        "DOB: ${m.birthDate} | Marriage: ${m.anniversaryDate} | Father: $fatherName | Mother: $motherName | Spouse: $spouseName"
                )
            }
        }
        if (businesses.isNotEmpty()) {
            sb.appendLine("FAMILY BUSINESSES (${businesses.size}):")
            businesses.take(30).forEach { b ->
                sb.appendLine("- ${b.businessName} [${b.category}] by ${b.ownerName} | City: ${b.city} | Phone: ${b.phone} | Discount: ${b.familyDiscount}")
            }
        }
        val heritageAndPride = communityRecords.filter {
            it.moduleType in listOf("HERITAGE_STORY", "PRIDE_VIP", "BAL_GOKUL")
        }
        if (heritageAndPride.isNotEmpty()) {
            sb.appendLine("FAMILY KNOWLEDGE BASE & HERITAGE (${heritageAndPride.size}):")
            heritageAndPride.take(30).forEach { r ->
                sb.appendLine("- [${r.moduleType}/${r.category}] ${r.title} (${r.gujaratiTitle}) | ${r.subtitle} | Loc: ${r.location} | Details: ${r.details.take(220)}")
            }
        }
        sb.appendLine("AUTHORIZED FAMILY EVENTS & NOTICES (${events.size}):")
        if (events.isEmpty()) {
            sb.appendLine("- No events added yet.")
        } else {
            events.take(30).forEach { ev ->
                sb.appendLine("- [${ev.category}] ${ev.title} (${ev.gujaratiTitle}) | Date: ${ev.eventDate} | Location: ${ev.location} | RSVP Yes:${ev.rsvpYes} | Details: ${ev.description}")
            }
        }
        return sb.toString()
    }

    fun sendMessage(
        userText: String,
        members: List<FamilyMember>,
        events: List<FamilyEvent>,
        language: AppLanguage,
        familyProfiles: List<FamilyProfile> = emptyList(),
        businesses: List<FamilyBusiness> = emptyList(),
        communityRecords: List<CommunityRecord> = emptyList(),
        isRetry: Boolean = false
    ) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _uiState.value.busy) return

        val nextMessages = if (isRetry) {
            _uiState.value.messages
        } else {
            _uiState.value.messages + AiChatMessage(
                id = "u_${System.currentTimeMillis()}",
                fromUser = true,
                text = trimmed
            )
        }

        _uiState.value = _uiState.value.copy(
            messages = nextMessages,
            streamingText = "",
            busy = true,
            errorMessage = null,
            needsApiKeySetup = false,
            lastUserPrompt = trimmed
        )

        val matched = findMatchingMembers(trimmed, members)
        val groundedPrompt = buildString {
            appendLine("[AUTHORIZED FAMILY CONTEXT]")
            appendLine(buildFamilyContext(members, familyProfiles, events, businesses, communityRecords, language))
            appendLine("[USER QUESTION]")
            append(trimmed)
        }

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { modelName, apiKey ->
                    val accumulated = StringBuilder()
                    geminiClient.streamGenerateContent(
                        apiKey = apiKey,
                        modelName = modelName,
                        systemInstruction = systemPromptText,
                        history = chatHistory.toList(),
                        userPrompt = groundedPrompt,
                        onChunk = { delta ->
                            accumulated.append(delta)
                            _uiState.value = _uiState.value.copy(streamingText = accumulated.toString())
                        }
                    )
                }
                if (replyText.isNotBlank()) {
                    chatHistory.add(GeminiChatTurn(role = "user", text = trimmed))
                    chatHistory.add(GeminiChatTurn(role = "model", text = replyText))
                    if (chatHistory.size > 16) {
                        chatHistory.subList(0, chatHistory.size - 16).clear()
                    }
                    val aiMsg = AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = replyText,
                        matchedMembers = matched
                    )
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages + aiMsg,
                        streamingText = "",
                        busy = false,
                        errorMessage = null,
                        needsApiKeySetup = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        streamingText = "",
                        errorMessage = if (language == AppLanguage.GUJARATI) {
                            "Sarthi AI તરફથી ખાલી જવાબ મળ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
                        } else {
                            "Sarthi AI returned an empty response. Please try again."
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "Sarthi AI timed out after fallback attempt", e)
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    streamingText = "",
                    errorMessage = if (language == AppLanguage.GUJARATI) {
                        "જવાબ મળવામાં વધુ સમય લાગ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
                    } else {
                        "Request timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Sarthi AI direct Gemini request failed", e)
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    streamingText = "",
                    errorMessage = formatFriendlyError(e, language),
                    needsApiKeySetup = isKeyError(e)
                )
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
        val lastPrompt = _uiState.value.lastUserPrompt ?: return
        sendMessage(
            userText = lastPrompt,
            members = members,
            events = events,
            language = language,
            familyProfiles = familyProfiles,
            businesses = businesses,
            communityRecords = communityRecords,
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
            "બગલા પરિવારના સભ્ય '$memberName' માટે હૃદયસ્પર્શી, સંસ્કારી અને પ્રેમાળ $occasion ની શુભેચ્છા સંદેશ (3-4 લાઇનમાં, WhatsApp પર શેર કરી શકાય તેવો, શુદ્ધ ગુજરાતીમાં) લખી આપો."
        } else {
            "Write a warm, heartfelt, culturally respectful $occasion wish message (3-4 lines, ready to share on WhatsApp) for '$memberName' from Bagla Parivar."
        }

        viewModelScope.launch {
            try {
                val wishText = runWithFallback { modelName, apiKey ->
                    geminiClient.generateContent(
                        apiKey = apiKey,
                        modelName = modelName,
                        systemInstruction = systemPromptText,
                        prompt = prompt
                    )
                }
                if (wishText.isNotBlank()) {
                    _wishState.value = WishUiState.Success(wishText)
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
        chatHistory.clear()
        _uiState.value = SarthiAiUiState()
    }
}

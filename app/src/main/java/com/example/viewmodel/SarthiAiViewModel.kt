package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.FamilyInsightsHelper
import com.example.domain.FamilyLineageEngine
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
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
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

data class SarthiAiUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val streamingText: String = "",
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val lastUserPrompt: String? = null
)

sealed interface WishUiState {
    data object Idle : WishUiState
    data object Loading : WishUiState
    data class Success(val text: String) : WishUiState
    data class Error(val message: String) : WishUiState
}

/**
 * SARTHI AI (સારથી AI) — Official Firebase AI Logic (Gemini) family guidance assistant.
 * Uses Firebase AI Logic + App Check securely with zero hardcoded API keys.
 */
class SarthiAiViewModel : ViewModel() {

    private val systemPrompt: Content = content {
        text(
            """
            You are SARTHI AI (સારથી AI), the intelligent, respectful, and accurate digital family guide for BAGLA PARIVAR (બગલા પરિવાર — "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો").
            Rules:
            1. Reply in natural, warm, polite Gujarati when the user asks in Gujarati (or when Gujarati is the active language), and in clear English when asked in English.
            2. Answer family directory, blood group, profession, branch, generation, relationship, birthday, anniversary, death anniversary, location, and family profile questions strictly using the AUTHORIZED FAMILY CONTEXT provided with each message.
            3. Never invent fake family members, phone numbers, blood groups, relationships, or dates that are not in the provided context. If information is not available in the database, politely state that it is not available yet and suggest updating the member profile.
            4. Keep responses concise, structured, respectful (use 'સ્વ.' for deceased elders), and easy to read on mobile phones.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val chatHistory = mutableListOf<Content>()

    private val _uiState = MutableStateFlow(SarthiAiUiState())
    val uiState: StateFlow<SarthiAiUiState> = _uiState.asStateFlow()

    private val _wishState = MutableStateFlow<WishUiState>(WishUiState.Idle)
    val wishState: StateFlow<WishUiState> = _wishState.asStateFlow()

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun formatFriendlyError(e: Exception, language: AppLanguage): String {
        val raw = e.message.orEmpty().lowercase()
        val isGu = language == AppLanguage.GUJARATI
        return when {
            "api key not valid" in raw || "api_key_invalid" in raw || "invalid api key" in raw -> {
                if (isGu) {
                    "SARTHI AI સેવા હાલ આ APK બિલ્ડમાં Firebase કન્ફિગરેશન વગર જોડાયેલ નથી (અમાન્ય API કી). AI Studio માંથી બનાવેલ સત્તાવાર APK અથવા GitHub Secret (GOOGLE_SERVICES_JSON) સાથે બનાવેલ APK ઇન્સ્ટોલ કરો."
                } else {
                    "SARTHI AI cannot connect because this APK build was packaged without valid Firebase config (invalid API key). Install the official AI Studio APK or configure the GOOGLE_SERVICES_JSON secret in GitHub Actions."
                }
            }
            "app check" in raw -> {
                if (isGu) {
                    "Firebase App Check વેરિફિકેશન પૂર્ણ થયું નથી. કૃપા કરીને ઇન્ટરનેટ તપાસો અને થોડી વાર પછી ફરી પ્રયાસ કરો."
                } else {
                    "Firebase App Check verification failed. Please check your connection and try again."
                }
            }
            "quota" in raw || "429" in raw || "resource_exhausted" in raw -> {
                if (isGu) {
                    "SARTHI AI પર હાલમાં વધુ વિનંતીઓ છે. કૃપા કરીને થોડી સેકન્ડ પછી ફરી પ્રયાસ કરો."
                } else {
                    "SARTHI AI is experiencing high demand. Please retry in a few seconds."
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
                if (isGu) {
                    "SARTHI AI જવાબ લાવવામાં અસમર્થ રહ્યું. કૃપા કરીને 'ફરી પ્રયાસ કરો' બટન દબાવો."
                } else {
                    "SARTHI AI could not complete the request. Please tap Retry."
                }
            }
        }
    }

    private fun buildFamilyContext(
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        events: List<FamilyEvent>,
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
                    "- Family: ${fp.familyName} (${fp.gujaratiFamilyName}) | Village: ${fp.mainVillage} | Location: ${fp.currentLocation} | Intro: ${fp.introduction.take(140)}"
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
                        "Edu: ${m.education} | Profession: ${m.profession} | Business: ${m.businessName} | " +
                        "DOB: ${m.birthDate} | Marriage: ${m.anniversaryDate} | Father: $fatherName | Mother: $motherName | Spouse: $spouseName"
                )
            }
        }
        sb.appendLine("AUTHORIZED FAMILY EVENTS & NOTICES (${events.size}):")
        if (events.isEmpty()) {
            sb.appendLine("- No events added yet.")
        } else {
            events.take(30).forEach { ev ->
                sb.appendLine("- [${ev.category}] ${ev.title} (${ev.gujaratiTitle}) | Date: ${ev.eventDate} | Location: ${ev.location} | Details: ${ev.description}")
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
            lastUserPrompt = trimmed
        )

        val groundedPrompt = buildString {
            appendLine("[AUTHORIZED FAMILY CONTEXT]")
            appendLine(buildFamilyContext(members, familyProfiles, events, language))
            appendLine("[USER QUESTION]")
            append(trimmed)
        }

        viewModelScope.launch {
            try {
                val replyText = runWithFallback { model ->
                    val chat = model.startChat(history = chatHistory.toList())
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(groundedPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _uiState.value = _uiState.value.copy(streamingText = accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }
                if (replyText.isNotBlank()) {
                    chatHistory.add(content("user") { text(trimmed) })
                    chatHistory.add(content("model") { text(replyText) })
                    if (chatHistory.size > 16) {
                        chatHistory.subList(0, chatHistory.size - 16).clear()
                    }
                    val aiMsg = AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = replyText
                    )
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages + aiMsg,
                        streamingText = "",
                        busy = false,
                        errorMessage = null
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        streamingText = "",
                        errorMessage = if (language == AppLanguage.GUJARATI) {
                            "SARTHI AI તરફથી ખાલી જવાબ મળ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
                        } else {
                            "SARTHI AI returned an empty response. Please try again."
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "SARTHI AI timed out after fallback attempt", e)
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
                Log.e(AI_TAG, "SARTHI AI generation failed", e)
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    streamingText = "",
                    errorMessage = formatFriendlyError(e, language)
                )
            }
        }
    }

    fun retryLastMessage(
        members: List<FamilyMember>,
        events: List<FamilyEvent>,
        language: AppLanguage,
        familyProfiles: List<FamilyProfile> = emptyList()
    ) {
        val lastPrompt = _uiState.value.lastUserPrompt ?: return
        sendMessage(
            userText = lastPrompt,
            members = members,
            events = events,
            language = language,
            familyProfiles = familyProfiles,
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
                val wishText = runWithFallback { model ->
                    val sb = StringBuilder()
                    model.generateContentStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            sb.append(delta)
                        }
                    }
                    sb.toString().trim()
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

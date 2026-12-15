package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AgentCardPayload
import com.example.ai.AgentConversationTurn
import com.example.ai.AgentDraftStatus
import com.example.ai.AiAgentService
import com.example.ai.GeminiApiException
import com.example.ai.GeminiApiKeyResolver
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.LocalEcosystemStore
import com.example.domain.BaglaIdSystem
import com.example.domain.GujaratiTransliterator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class AiAgentMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val cards: List<AgentCardPayload> = emptyList(),
    val modelTag: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
)

data class AiAgentUiState(
    val messages: List<AiAgentMessage> = emptyList(),
    val isThinking: Boolean = false,
    val activeStepLabel: String = "",
    val errorMessage: String? = null,
    val missingApiKey: Boolean = false
)

/**
 * Completely isolated ViewModel & persistent session store for the standalone
 * "AI Agent" ("સ્માર્ટ પરિવાર સહાયક") module.
 *
 * Never shares state, history, or preferences with the existing "Navin AI" module.
 */
class AiAgentViewModel(
    appContext: Context,
    private val ecosystemStore: LocalEcosystemStore,
    private val sessionOwnerKey: String,
    private val agentService: AiAgentService = AiAgentService()
) : ViewModel() {

    private val sessionPrefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val storageKey = "agent_history_${sessionOwnerKey.take(64)}"

    private val _uiState = MutableStateFlow(
        AiAgentUiState(
            messages = loadSavedTextHistory(),
            missingApiKey = GeminiApiKeyResolver.resolveKey(ecosystemStore).isBlank()
        )
    )
    val uiState: StateFlow<AiAgentUiState> = _uiState.asStateFlow()

    fun refreshApiKeyStatus() {
        val missing = GeminiApiKeyResolver.resolveKey(ecosystemStore).isBlank()
        if (_uiState.value.missingApiKey != missing) {
            _uiState.value = _uiState.value.copy(missingApiKey = missing)
        }
    }

    fun clearSession() {
        sessionPrefs.edit().remove(storageKey).apply()
        _uiState.value = _uiState.value.copy(
            messages = emptyList(),
            errorMessage = null,
            isThinking = false,
            activeStepLabel = ""
        )
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun sendCommand(
        rawInput: String,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false
    ) {
        val text = rawInput.trim()
        if (text.isEmpty() || _uiState.value.isThinking) return
        val isGu = language == AppLanguage.GUJARATI

        val apiKey = GeminiApiKeyResolver.resolveKey(ecosystemStore)
        if (apiKey.isBlank()) {
            val localResult = agentService.tryRunLocalOfflineFallback(
                userMessage = text,
                members = members,
                familyProfiles = familyProfiles,
                language = language,
                isAdmin = isAdmin
            )
            if (localResult != null) {
                val userMsg = AiAgentMessage(isUser = true, text = text)
                val agentMsg = AiAgentMessage(
                    isUser = false,
                    text = localResult.replyText,
                    cards = localResult.cards,
                    modelTag = localResult.modelUsed
                )
                val nextMessages = _uiState.value.messages + userMsg + agentMsg
                _uiState.value = _uiState.value.copy(
                    messages = nextMessages,
                    isThinking = false,
                    activeStepLabel = "",
                    errorMessage = null
                )
                saveTextHistory(nextMessages)
                return
            }
            _uiState.value = _uiState.value.copy(
                missingApiKey = true,
                errorMessage = if (isGu) {
                    "AI Agent ચલાવવા માટે સેટિંગ્સમાં Gemini API Key સેટ કરો."
                } else {
                    "Please configure your Gemini API Key in Settings to use AI Agent."
                }
            )
            return
        }

        val userMsg = AiAgentMessage(isUser = true, text = text)
        val priorTurns = _uiState.value.messages.map { msg ->
            AgentConversationTurn(
                role = if (msg.isUser) "user" else "model",
                text = msg.text
            )
        }

        val updatedWithUser = _uiState.value.messages + userMsg
        _uiState.value = _uiState.value.copy(
            messages = updatedWithUser,
            isThinking = true,
            activeStepLabel = if (isGu) "AI Agent કાર્યવાહી વિચારી રહ્યું છે..." else "AI Agent is analyzing & running tools...",
            errorMessage = null,
            missingApiKey = false
        )
        saveTextHistory(updatedWithUser)

        viewModelScope.launch {
            try {
                val result = agentService.runAgentTurn(
                    apiKey = apiKey,
                    userMessage = text,
                    history = priorTurns,
                    members = members,
                    familyProfiles = familyProfiles,
                    language = language,
                    isAdmin = isAdmin
                )
                val agentMsg = AiAgentMessage(
                    isUser = false,
                    text = result.replyText,
                    cards = result.cards,
                    modelTag = result.modelUsed
                )
                val nextMessages = _uiState.value.messages + agentMsg
                _uiState.value = _uiState.value.copy(
                    messages = nextMessages,
                    isThinking = false,
                    activeStepLabel = ""
                )
                saveTextHistory(nextMessages)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: GeminiApiException) {
                val friendly = when (e.httpCode) {
                    401, 403 -> if (isGu) {
                        "Gemini API Key અમાન્ય છે. કૃપા કરીને સેટિંગ્સમાં Key તપાસો."
                    } else {
                        "Gemini API Key is invalid or restricted. Please verify it in Settings."
                    }
                    429, 503 -> if (isGu) {
                        "AI Agent પર હાલ ટ્રાફિક વધુ છે. કૃપા કરીને થોડી સેકન્ડ પછી ફરી પ્રયાસ કરો."
                    } else {
                        "AI Agent is currently busy. Please retry in a few seconds."
                    }
                    else -> if (isGu) {
                        "AI Agent પ્રતિસાદ મેળવવામાં મુશ્કેલી આવી: ${e.message}"
                    } else {
                        "AI Agent request failed: ${e.message}"
                    }
                }
                _uiState.value = _uiState.value.copy(
                    isThinking = false,
                    activeStepLabel = "",
                    errorMessage = friendly
                )
            } catch (e: Exception) {
                val friendly = if (isGu) {
                    "ઇન્ટરનેટ અથવા સર્વર કનેક્શન ચકાસીને ફરી પ્રયાસ કરો."
                } else {
                    "Connection error: ${e.localizedMessage ?: "Please try again."}"
                }
                _uiState.value = _uiState.value.copy(
                    isThinking = false,
                    activeStepLabel = "",
                    errorMessage = friendly
                )
            }
        }
    }

    /**
     * Converts a confirmed PrepareAddMemberCard into a real FamilyMember and persists via Firestore.
     */
    fun confirmAddMemberDraft(
        draft: AgentCardPayload.PrepareAddMemberCard,
        onSaveMember: (FamilyMember, () -> Unit) -> Unit,
        language: AppLanguage
    ) {
        val isGujaratiScript = draft.fullName.any { it in '\u0A80'..'\u0AFF' }
        val englishName = if (isGujaratiScript) {
            GujaratiTransliterator.transliterateToEnglish(draft.fullName).ifBlank { draft.fullName }
        } else {
            draft.fullName
        }
        val gujaratiName = if (isGujaratiScript) draft.fullName else ""

        val newMember = FamilyMember(
            fullName = englishName.trim(),
            gujaratiName = gujaratiName.trim(),
            fatherName = draft.fatherOrHusbandName.trim(),
            village = draft.village.trim(),
            currentLocation = draft.village.trim(),
            phone = draft.mobile.trim(),
            whatsappNumber = draft.mobile.trim(),
            bloodGroup = draft.bloodGroup.ifBlank { "UNKNOWN" },
            gender = draft.gender.ifBlank { "MALE" },
            branchName = "મુખ્ય શાખા",
            generation = 1L,
            approvalStatus = "APPROVED"
        )

        BaglaIdSystem.setPendingConfirmedInitials(null)
        BaglaIdSystem.setPendingSubmissionRequestId("agent_${draft.draftId}")
        onSaveMember(newMember) {
            updateDraftCard(draft.draftId) { card ->
                if (card is AgentCardPayload.PrepareAddMemberCard && card.draftId == draft.draftId) {
                    card.copy(status = AgentDraftStatus.CONFIRMED)
                } else card
            }
            val confirmNotice = AiAgentMessage(
                isUser = false,
                text = if (language == AppLanguage.GUJARATI) {
                    "✅ '${draft.fullName}' સફળતાપૂર્વક બગલા પરિવાર ડેટાબેઝમાં સેવ થઈ ગયા છે!"
                } else {
                    "✅ '${draft.fullName}' has been saved to the Bagla Parivar database!"
                }
            )
            val updated = _uiState.value.messages + confirmNotice
            _uiState.value = _uiState.value.copy(messages = updated)
            saveTextHistory(updated)
        }
    }

    fun cancelAddMemberDraft(draftId: String) {
        updateDraftCard(draftId) { card ->
            if (card is AgentCardPayload.PrepareAddMemberCard && card.draftId == draftId) {
                card.copy(status = AgentDraftStatus.CANCELLED)
            } else card
        }
    }

    /**
     * Converts a confirmed CreateEventCard into a real FamilyEvent and publishes to Firestore.
     */
    fun confirmCreateEventDraft(
        draft: AgentCardPayload.CreateEventCard,
        onSaveEvent: (FamilyEvent, () -> Unit) -> Unit,
        language: AppLanguage
    ) {
        val isGujaratiScript = draft.title.any { it in '\u0A80'..'\u0AFF' }
        val newEvent = FamilyEvent(
            title = if (isGujaratiScript) {
                GujaratiTransliterator.transliterateToEnglish(draft.title).ifBlank { draft.title }
            } else {
                draft.title
            },
            gujaratiTitle = if (isGujaratiScript) draft.title else "",
            category = draft.eventType.ifBlank { "EVENT" },
            eventDate = draft.date,
            location = draft.village,
            description = draft.description
        )
        onSaveEvent(newEvent) {
            updateDraftCard(draft.draftId) { card ->
                if (card is AgentCardPayload.CreateEventCard && card.draftId == draft.draftId) {
                    card.copy(status = AgentDraftStatus.CONFIRMED)
                } else card
            }
            val confirmNotice = AiAgentMessage(
                isUser = false,
                text = if (language == AppLanguage.GUJARATI) {
                    "🎉 પ્રસંગ '${draft.title}' સફળતાપૂર્વક પ્રસંગોની યાદીમાં પ્રકાશિત થઈ ગયો છે!"
                } else {
                    "🎉 Event '${draft.title}' has been published to the Family Events list!"
                }
            )
            val updated = _uiState.value.messages + confirmNotice
            _uiState.value = _uiState.value.copy(messages = updated)
            saveTextHistory(updated)
        }
    }

    fun cancelCreateEventDraft(draftId: String) {
        updateDraftCard(draftId) { card ->
            if (card is AgentCardPayload.CreateEventCard && card.draftId == draftId) {
                card.copy(status = AgentDraftStatus.CANCELLED)
            } else card
        }
    }

    /**
     * Executes an Admin-confirmed BulkUpdateMembersCard atomically via Firestore WriteBatch.
     */
    fun confirmBulkUpdateDraft(
        draft: AgentCardPayload.BulkUpdateMembersCard,
        isAdmin: Boolean,
        onBulkUpdateMembers: (List<String>, String, String, (Result<Int>) -> Unit) -> Unit,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        if (!isAdmin) {
            val deniedMsg = if (isGu) {
                "બલ્ક અપડેટ કરવાની પરવાનગી માત્ર અધિકૃત એડમિન માટે છે."
            } else {
                "Bulk member updates are restricted to verified family Admins."
            }
            updateDraftCard(draft.draftId) { card ->
                if (card is AgentCardPayload.BulkUpdateMembersCard && card.draftId == draft.draftId) {
                    card.copy(errorText = deniedMsg)
                } else card
            }
            return
        }
        onBulkUpdateMembers(draft.targetMemberIds, draft.fieldKey, draft.newValue) { result ->
            result.onSuccess { count ->
                updateDraftCard(draft.draftId) { card ->
                    if (card is AgentCardPayload.BulkUpdateMembersCard && card.draftId == draft.draftId) {
                        card.copy(
                            status = AgentDraftStatus.CONFIRMED,
                            updatedCount = count,
                            errorText = ""
                        )
                    } else card
                }
                val confirmNotice = AiAgentMessage(
                    isUser = false,
                    text = if (isGu) {
                        "✅ સફળતાપૂર્વક $count સભ્યોમાં ${draft.fieldLabelGu} '${draft.newValue}' અપડેટ થઈ ગયું છે!"
                    } else {
                        "✅ Successfully updated ${draft.fieldLabelEn} to '${draft.newValue}' across $count member(s)!"
                    }
                )
                val updated = _uiState.value.messages + confirmNotice
                _uiState.value = _uiState.value.copy(messages = updated)
                saveTextHistory(updated)
            }.onFailure { err ->
                val errText = err.localizedMessage?.takeIf { it.isNotBlank() } ?: if (isGu) {
                    "બલ્ક અપડેટ નિષ્ફળ ગયું. કૃપા કરીને ફરી પ્રયાસ કરો."
                } else {
                    "Bulk update failed. Please try again."
                }
                updateDraftCard(draft.draftId) { card ->
                    if (card is AgentCardPayload.BulkUpdateMembersCard && card.draftId == draft.draftId) {
                        card.copy(errorText = errText)
                    } else card
                }
            }
        }
    }

    fun cancelBulkUpdateDraft(draftId: String) {
        updateDraftCard(draftId) { card ->
            if (card is AgentCardPayload.BulkUpdateMembersCard && card.draftId == draftId) {
                card.copy(status = AgentDraftStatus.CANCELLED, errorText = "")
            } else card
        }
    }

    private fun updateDraftCard(
        draftId: String,
        transform: (AgentCardPayload) -> AgentCardPayload
    ) {
        val updatedMessages = _uiState.value.messages.map { msg ->
            if (msg.cards.isEmpty()) msg
            else msg.copy(cards = msg.cards.map(transform))
        }
        _uiState.value = _uiState.value.copy(messages = updatedMessages)
    }

    private fun saveTextHistory(messages: List<AiAgentMessage>) {
        runCatching {
            val arr = JSONArray()
            messages.takeLast(30).forEach { msg ->
                arr.put(
                    JSONObject().apply {
                        put("id", msg.id)
                        put("isUser", msg.isUser)
                        put("text", msg.text)
                        put("modelTag", msg.modelTag)
                        put("ts", msg.timestampMillis)
                    }
                )
            }
            sessionPrefs.edit().putString(storageKey, arr.toString()).apply()
        }
    }

    private fun loadSavedTextHistory(): List<AiAgentMessage> {
        val raw = sessionPrefs.getString(storageKey, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "")
                    if (text.isBlank()) continue
                    add(
                        AiAgentMessage(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            isUser = obj.optBoolean("isUser", false),
                            text = text,
                            modelTag = obj.optString("modelTag", ""),
                            timestampMillis = obj.optLong("ts", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    companion object {
        private const val PREFS_NAME = "bagla_ai_agent_session_prefs"
    }
}

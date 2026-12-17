package com.example.viewmodel

import android.app.PendingIntent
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
import com.example.data.SmartNote
import com.example.domain.BaglaIdSystem
import com.example.domain.GmailAssistantClient
import com.example.domain.GmailAuthState
import com.example.domain.GujaratiTransliterator
import com.example.domain.PersonalAssistantHelpers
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
    val missingApiKey: Boolean = false,
    val gmailConnected: Boolean = false,
    val pendingGmailConsentIntent: PendingIntent? = null
)

private sealed class PendingGmailOperation {
    data class FetchInbox(
        val draftId: String,
        val query: String,
        val language: AppLanguage
    ) : PendingGmailOperation()

    data class SendEmail(
        val draftId: String,
        val to: String,
        val subject: String,
        val body: String,
        val language: AppLanguage
    ) : PendingGmailOperation()
}

/**
 * Completely isolated ViewModel & persistent session store for the standalone
 * "AI Agent" ("સ્માર્ટ પરિવાર સહાયક") Personal Super-Assistant module.
 *
 * Never shares state, history, or preferences with the existing "Navin AI" module.
 */
class AiAgentViewModel(
    appContext: Context,
    private val ecosystemStore: LocalEcosystemStore,
    private val sessionOwnerKey: String,
    private val agentService: AiAgentService = AiAgentService()
) : ViewModel() {

    private val applicationContext = appContext.applicationContext
    private val sessionPrefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val storageKey = "agent_history_${sessionOwnerKey.take(64)}"

    private var gmailAccessToken: String? = null
    private var pendingGmailOperation: PendingGmailOperation? = null

    private val _uiState = MutableStateFlow(
        AiAgentUiState(
            messages = loadSavedTextHistory(),
            missingApiKey = GeminiApiKeyResolver.resolveKey(ecosystemStore).isBlank()
        )
    )
    val uiState: StateFlow<AiAgentUiState> = _uiState.asStateFlow()

    fun resolveEcoStore(): LocalEcosystemStore = ecosystemStore

    fun syncCloudAiSettings(context: Context) {
        viewModelScope.launch {
            com.example.sync.AiSettingsRepository.syncFromCloudIntoLocal(context, ecosystemStore)
            refreshApiKeyStatus()
        }
    }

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

    fun dismissPendingGmailConsent() {
        pendingGmailOperation = null
        _uiState.value = _uiState.value.copy(pendingGmailConsentIntent = null)
    }

    fun sendCommand(
        rawInput: String,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        language: AppLanguage,
        isAdmin: Boolean = false,
        smartNotes: List<SmartNote> = emptyList()
    ) {
        val text = rawInput.trim()
        if (text.isEmpty() || _uiState.value.isThinking) return
        val isGu = language == AppLanguage.GUJARATI

        val apiKey = GeminiApiKeyResolver.resolveKey(ecosystemStore)
        val userMsg = AiAgentMessage(isUser = true, text = text)
        val priorTurns = _uiState.value.messages.map { msg ->
            AgentConversationTurn(
                role = if (msg.isUser) "user" else "model",
                text = msg.text
            )
        }

        if (apiKey.isBlank()) {
            val updatedWithUser = _uiState.value.messages + userMsg
            _uiState.value = _uiState.value.copy(
                messages = updatedWithUser,
                isThinking = true,
                activeStepLabel = if (isGu) "માહિતી તપાસી રહ્યું છે..." else "Checking assistant tools...",
                errorMessage = null
            )
            viewModelScope.launch {
                val localResult = agentService.tryRunLocalOfflineFallbackAsync(
                    userMessage = text,
                    members = members,
                    familyProfiles = familyProfiles,
                    language = language,
                    isAdmin = isAdmin,
                    appContext = applicationContext,
                    smartNotes = smartNotes,
                    gmailAccessToken = gmailAccessToken
                )
                if (localResult != null) {
                    val agentMsg = AiAgentMessage(
                        isUser = false,
                        text = localResult.replyText,
                        cards = localResult.cards,
                        modelTag = localResult.modelUsed
                    )
                    val nextMessages = _uiState.value.messages + agentMsg
                    _uiState.value = _uiState.value.copy(
                        messages = nextMessages,
                        isThinking = false,
                        activeStepLabel = "",
                        errorMessage = null
                    )
                    saveTextHistory(nextMessages)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isThinking = false,
                        activeStepLabel = "",
                        missingApiKey = true,
                        errorMessage = if (isGu) {
                            "API Key સેટ નથી — ઉપર ⋮ મેનુમાંથી AI API Key ઉમેરો."
                        } else {
                            "API Key not set — add your Gemini API Key from the ⋮ menu."
                        }
                    )
                }
            }
            return
        }

        val updatedWithUser = _uiState.value.messages + userMsg
        _uiState.value = _uiState.value.copy(
            messages = updatedWithUser,
            isThinking = true,
            activeStepLabel = if (isGu) "સ્માર્ટ એજન્ટ કાર્યવાહી કરી રહ્યું છે..." else "Smart Agent is running tools...",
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
                    isAdmin = isAdmin,
                    appContext = applicationContext,
                    smartNotes = smartNotes,
                    gmailAccessToken = gmailAccessToken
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
                val friendly = when {
                    e.httpCode == 401 || e.httpCode == 403 -> if (isGu) {
                        "API Key ખોટી છે (${e.httpCode}) — ઉપર ⋮ મેનુમાંથી Key તપાસો."
                    } else {
                        "Invalid API Key (${e.httpCode}) — verify your key from the ⋮ menu."
                    }
                    e.httpCode == 429 -> if (isGu) {
                        "Quota પૂરો થયો છે (429): ${e.message}"
                    } else {
                        "Quota exceeded (429): ${e.message}"
                    }
                    else -> e.message
                }
                _uiState.value = _uiState.value.copy(
                    isThinking = false,
                    activeStepLabel = "",
                    missingApiKey = e.httpCode == 401 || e.httpCode == 403,
                    errorMessage = friendly
                )
            } catch (e: Exception) {
                val friendly = e.localizedMessage?.takeIf { it.isNotBlank() } ?: if (isGu) {
                    "ઇન્ટરનેટ અથવા સર્વર કનેક્શન ચકાસીને ફરી પ્રયાસ કરો."
                } else {
                    "Connection error — please try again."
                }
                _uiState.value = _uiState.value.copy(
                    isThinking = false,
                    activeStepLabel = "",
                    errorMessage = friendly
                )
            }
        }
    }

    // --- GMAIL OAUTH + FETCH + SEND ---

    fun connectAndFetchEmails(
        draftId: String,
        query: String,
        context: Context,
        language: AppLanguage
    ) {
        viewModelScope.launch {
            val token = gmailAccessToken
            if (!token.isNullOrBlank()) {
                executeFetchEmailsWithToken(draftId, query, token, language)
                return@launch
            }
            when (val auth = GmailAssistantClient.requestGmailAuthorization(context)) {
                is GmailAuthState.Authorized -> {
                    gmailAccessToken = auth.accessToken
                    _uiState.value = _uiState.value.copy(gmailConnected = true)
                    executeFetchEmailsWithToken(draftId, query, auth.accessToken, language)
                }
                is GmailAuthState.NeedsConsent -> {
                    pendingGmailOperation = PendingGmailOperation.FetchInbox(draftId, query, language)
                    _uiState.value = _uiState.value.copy(pendingGmailConsentIntent = auth.pendingIntent)
                }
                is GmailAuthState.Error -> {
                    updateDraftCard(draftId) { card ->
                        if (card is AgentCardPayload.EmailSummaryCard && card.draftId == draftId) {
                            card.copy(errorText = auth.message)
                        } else card
                    }
                }
            }
        }
    }

    fun confirmComposeEmail(
        draft: AgentCardPayload.ComposeEmailConfirmationCard,
        to: String,
        subject: String,
        body: String,
        context: Context,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val cleanTo = to.trim()
        if (cleanTo.isBlank() || !cleanTo.contains("@")) {
            updateDraftCard(draft.draftId) { card ->
                if (card is AgentCardPayload.ComposeEmailConfirmationCard && card.draftId == draft.draftId) {
                    card.copy(
                        to = cleanTo,
                        subject = subject,
                        body = body,
                        errorText = if (isGu) "કૃપા કરીને માન્ય ઈમેલ સરનામું (To) લખો." else "Please enter a valid recipient email."
                    )
                } else card
            }
            return
        }

        viewModelScope.launch {
            val token = gmailAccessToken
            if (!token.isNullOrBlank()) {
                executeSendEmailWithToken(draft.draftId, cleanTo, subject, body, token, language)
                return@launch
            }
            when (val auth = GmailAssistantClient.requestGmailAuthorization(context)) {
                is GmailAuthState.Authorized -> {
                    gmailAccessToken = auth.accessToken
                    _uiState.value = _uiState.value.copy(gmailConnected = true)
                    executeSendEmailWithToken(draft.draftId, cleanTo, subject, body, auth.accessToken, language)
                }
                is GmailAuthState.NeedsConsent -> {
                    pendingGmailOperation = PendingGmailOperation.SendEmail(draft.draftId, cleanTo, subject, body, language)
                    _uiState.value = _uiState.value.copy(pendingGmailConsentIntent = auth.pendingIntent)
                }
                is GmailAuthState.Error -> {
                    updateDraftCard(draft.draftId) { card ->
                        if (card is AgentCardPayload.ComposeEmailConfirmationCard && card.draftId == draft.draftId) {
                            card.copy(to = cleanTo, subject = subject, body = body, errorText = auth.message)
                        } else card
                    }
                }
            }
        }
    }

    fun cancelComposeEmail(draftId: String) {
        updateDraftCard(draftId) { card ->
            if (card is AgentCardPayload.ComposeEmailConfirmationCard && card.draftId == draftId) {
                card.copy(status = AgentDraftStatus.CANCELLED, errorText = "")
            } else card
        }
    }

    fun setGmailAccessTokenAndRetry(token: String?) {
        _uiState.value = _uiState.value.copy(pendingGmailConsentIntent = null)
        val op = pendingGmailOperation
        pendingGmailOperation = null
        if (token.isNullOrBlank()) return
        gmailAccessToken = token
        _uiState.value = _uiState.value.copy(gmailConnected = true)
        viewModelScope.launch {
            when (op) {
                is PendingGmailOperation.FetchInbox -> {
                    executeFetchEmailsWithToken(op.draftId, op.query, token, op.language)
                }
                is PendingGmailOperation.SendEmail -> {
                    executeSendEmailWithToken(op.draftId, op.to, op.subject, op.body, token, op.language)
                }
                null -> Unit
            }
        }
    }

    private suspend fun executeFetchEmailsWithToken(
        draftId: String,
        query: String,
        token: String,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val res = GmailAssistantClient.fetchRecentEmails(accessToken = token, query = query, maxResults = 6)
        res.onSuccess { list ->
            updateDraftCard(draftId) { card ->
                if (card is AgentCardPayload.EmailSummaryCard && card.draftId == draftId) {
                    card.copy(
                        emails = list,
                        needsGmailConnect = false,
                        errorText = "",
                        status = AgentDraftStatus.CONFIRMED
                    )
                } else card
            }
            val notice = AiAgentMessage(
                isUser = false,
                text = if (isGu) {
                    "📧 Gmail ઇનબોક્સમાંથી ${list.size} ઈમેલ લોડ થઈ ગયા છે."
                } else {
                    "📧 Loaded ${list.size} email(s) from your Gmail inbox."
                }
            )
            val updated = _uiState.value.messages + notice
            _uiState.value = _uiState.value.copy(messages = updated)
            saveTextHistory(updated)
        }.onFailure { err ->
            val expired = err.message.orEmpty().contains("401")
            if (expired) {
                gmailAccessToken = null
                _uiState.value = _uiState.value.copy(gmailConnected = false)
            }
            updateDraftCard(draftId) { card ->
                if (card is AgentCardPayload.EmailSummaryCard && card.draftId == draftId) {
                    card.copy(
                        needsGmailConnect = expired,
                        errorText = err.localizedMessage ?: "Gmail fetch failed"
                    )
                } else card
            }
        }
    }

    private suspend fun executeSendEmailWithToken(
        draftId: String,
        to: String,
        subject: String,
        body: String,
        token: String,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val res = GmailAssistantClient.sendEmail(accessToken = token, to = to, subject = subject, body = body)
        res.onSuccess {
            updateDraftCard(draftId) { card ->
                if (card is AgentCardPayload.ComposeEmailConfirmationCard && card.draftId == draftId) {
                    card.copy(
                        to = to,
                        subject = subject,
                        body = body,
                        status = AgentDraftStatus.CONFIRMED,
                        errorText = ""
                    )
                } else card
            }
            val notice = AiAgentMessage(
                isUser = false,
                text = if (isGu) {
                    "✅ '$to' ને તમારો ઈમેલ સફળતાપૂર્વક મોકલાઈ ગયો છે!"
                } else {
                    "✅ Email sent successfully to '$to'!"
                }
            )
            val updated = _uiState.value.messages + notice
            _uiState.value = _uiState.value.copy(messages = updated)
            saveTextHistory(updated)
        }.onFailure { err ->
            if (err.message.orEmpty().contains("401")) {
                gmailAccessToken = null
                _uiState.value = _uiState.value.copy(gmailConnected = false)
            }
            updateDraftCard(draftId) { card ->
                if (card is AgentCardPayload.ComposeEmailConfirmationCard && card.draftId == draftId) {
                    card.copy(
                        to = to,
                        subject = subject,
                        body = body,
                        errorText = err.localizedMessage ?: if (isGu) "ઈમેલ મોકલવામાં ભૂલ આવી" else "Failed to send email"
                    )
                } else card
            }
        }
    }

    // --- SMART NOTES ---

    fun confirmSmartNote(
        draft: AgentCardPayload.SmartNoteCard,
        title: String,
        content: String,
        category: String,
        onSaveNote: (SmartNote, (Result<SmartNote>) -> Unit) -> Unit,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val note = SmartNote(
            id = draft.noteId,
            title = title.trim().ifBlank { if (isGu) "નવી નોંધ" else "New Note" },
            content = content.trim(),
            category = category.ifBlank { "PERSONAL" }
        )
        onSaveNote(note) { res ->
            res.onSuccess { saved ->
                updateDraftCard(draft.draftId) { card ->
                    if (card is AgentCardPayload.SmartNoteCard && card.draftId == draft.draftId) {
                        card.copy(
                            noteId = saved.id,
                            title = saved.title,
                            content = saved.content,
                            category = saved.category,
                            status = AgentDraftStatus.CONFIRMED
                        )
                    } else card
                }
                val notice = AiAgentMessage(
                    isUser = false,
                    text = if (isGu) {
                        "📝 નોંધ '${saved.title}' સફળતાપૂર્વક સેવ થઈ ગઈ છે!"
                    } else {
                        "📝 Smart Note '${saved.title}' saved!"
                    }
                )
                val updated = _uiState.value.messages + notice
                _uiState.value = _uiState.value.copy(messages = updated)
                saveTextHistory(updated)
            }
        }
    }

    fun cancelSmartNote(draftId: String) {
        updateDraftCard(draftId) { card ->
            if (card is AgentCardPayload.SmartNoteCard && card.draftId == draftId) {
                card.copy(status = AgentDraftStatus.CANCELLED)
            } else card
        }
    }

    // --- CONTACTS REFRESH & CARD STATUS HELPERS ---

    fun refreshPhoneContactsOnCard(
        draftId: String,
        queryName: String,
        members: List<FamilyMember>,
        language: AppLanguage
    ) {
        val matches = PersonalAssistantHelpers.resolveContactsCombined(
            context = applicationContext,
            query = queryName,
            familyMembers = members,
            language = language
        )
        val hasPerm = PersonalAssistantHelpers.hasContactsPermission(applicationContext)
        updateDraftCard(draftId) { card ->
            if (card is AgentCardPayload.PhoneCallWhatsAppCard && card.draftId == draftId) {
                card.copy(matches = matches, needsContactsPermission = !hasPerm)
            } else card
        }
    }

    fun markCardStatus(
        draftId: String,
        status: AgentDraftStatus,
        extraFeedback: String = ""
    ) {
        updateDraftCard(draftId) { card ->
            when (card) {
                is AgentCardPayload.MapsNavigationCard ->
                    if (card.draftId == draftId) card.copy(status = status) else card
                is AgentCardPayload.TravelBookingCard ->
                    if (card.draftId == draftId) card.copy(status = status) else card
                is AgentCardPayload.PhoneCallWhatsAppCard ->
                    if (card.draftId == draftId) card.copy(status = status) else card
                is AgentCardPayload.CalendarAlarmCard ->
                    if (card.draftId == draftId) card.copy(status = status) else card
                is AgentCardPayload.MediaLauncherCard ->
                    if (card.draftId == draftId) card.copy(status = status) else card
                is AgentCardPayload.DeviceControlCard ->
                    if (card.draftId == draftId) {
                        card.copy(status = status, resultFeedback = extraFeedback)
                    } else card
                else -> card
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

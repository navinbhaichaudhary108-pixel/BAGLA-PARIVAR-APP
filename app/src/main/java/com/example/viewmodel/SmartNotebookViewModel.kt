package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiApiException
import com.example.ai.GeminiDirectClient
import com.example.ai.GeminiInlineAttachment
import com.example.ai.GeminiMissingKeyException
import com.example.ai.SmartNotebookAiEngine
import com.example.data.AppLanguage
import com.example.data.LocalEcosystemStore
import com.example.data.NotebookChatMessage
import com.example.data.NotebookFilterTab
import com.example.data.NotebookRevisionStatus
import com.example.data.NotebookSource
import com.example.data.NotebookSourceType
import com.example.data.SmartNotebook
import com.example.data.SmartNotebookStore
import com.example.data.StudioOutput
import com.example.data.StudioToolType
import com.example.domain.NavinAiMediaHelpers
import com.example.domain.SmartNotebookHelper
import com.example.sync.SmartNotebookCloudRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val NB_TAG = "SmartNotebookVM"

data class SmartNotebookUiState(
    val notebooks: List<SmartNotebook> = emptyList(),
    val activeNotebookId: String? = null,
    val busy: Boolean = false,
    val busyLabel: String = "",
    val streamingReply: String = "",
    val errorMessage: String? = null,
    val statusNotice: String? = null,
    val activeStudioOutput: StudioOutput? = null,
    val needsApiKeySetup: Boolean = false,
    val pendingStudioRetryNotebookId: String? = null,
    val pendingStudioRetryTool: StudioToolType? = null
) {
    val activeNotebook: SmartNotebook?
        get() = activeNotebookId?.let { id -> notebooks.firstOrNull { it.id == id } }
}

class SmartNotebookViewModel(
    private val notebookStore: SmartNotebookStore,
    private val aiEngine: SmartNotebookAiEngine,
    private val appContext: Context? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SmartNotebookUiState(notebooks = notebookStore.loadNotebooks()))
    val uiState: StateFlow<SmartNotebookUiState> = _uiState.asStateFlow()

    val ecosystemStore: LocalEcosystemStore
        get() = aiEngine.ecosystemStore

    fun syncCloudAiSettings(context: Context) {
        viewModelScope.launch {
            com.example.sync.AiSettingsRepository.syncFromCloudIntoLocal(context, aiEngine.ecosystemStore)
        }
        syncNotebooksWithCloud(context)
    }

    fun syncNotebooksWithCloud(context: Context? = appContext) {
        val ctx = context?.applicationContext ?: return
        viewModelScope.launch {
            val cloudRes = SmartNotebookCloudRepository.fetchCloudNotebooks(ctx)
            val cloudList = cloudRes.getOrNull() ?: return@launch
            val localList = _uiState.value.notebooks
            val merged = SmartNotebookCloudRepository.mergeLocalAndCloud(localList, cloudList)
            if (merged != localList) {
                notebookStore.saveNotebooks(merged)
                _uiState.update { it.copy(notebooks = merged) }
            }
            // Push any local-only or newer local notebooks up to Firestore
            val cloudById = cloudList.associateBy { it.id }
            localList.forEach { localNb ->
                val remote = cloudById[localNb.id]
                if (remote == null || localNb.updatedAtMillis > remote.updatedAtMillis) {
                    SmartNotebookCloudRepository.upsertNotebook(ctx, localNb)
                }
            }
        }
    }

    fun openApiKeyPrompt(
        pendingNotebookId: String? = null,
        pendingTool: StudioToolType? = null
    ) {
        _uiState.update {
            it.copy(
                needsApiKeySetup = true,
                pendingStudioRetryNotebookId = pendingNotebookId,
                pendingStudioRetryTool = pendingTool
            )
        }
    }

    fun dismissApiKeyPrompt(retryPendingIfKeyAvailable: Boolean, language: AppLanguage) {
        val nbId = _uiState.value.pendingStudioRetryNotebookId
        val tool = _uiState.value.pendingStudioRetryTool
        _uiState.update {
            it.copy(
                needsApiKeySetup = false,
                pendingStudioRetryNotebookId = null,
                pendingStudioRetryTool = null
            )
        }
        if (retryPendingIfKeyAvailable && nbId != null && tool != null && aiEngine.hasConfiguredApiKey()) {
            generateStudioTool(notebookId = nbId, toolType = tool, language = language, openViewerImmediately = true)
        }
    }

    fun clearNotices() {
        _uiState.update { it.copy(errorMessage = null, statusNotice = null) }
    }

    fun openNotebook(notebookId: String?) {
        _uiState.update {
            it.copy(
                activeNotebookId = notebookId,
                streamingReply = "",
                errorMessage = null,
                activeStudioOutput = null
            )
        }
    }

    fun openStudioOutput(output: StudioOutput?) {
        _uiState.update { it.copy(activeStudioOutput = output) }
    }

    fun createNotebook(
        title: String,
        emoji: String = "📓",
        openImmediately: Boolean = true,
        isStudy: Boolean? = null
    ): SmartNotebook {
        val now = System.currentTimeMillis()
        val resolvedTitle = title.trim().ifBlank { "નવી સ્માર્ટ નોટબુક" }
        val resolvedEmoji = emoji.ifBlank { "📓" }
        val nb = SmartNotebook(
            id = "nb_${UUID.randomUUID().toString().take(8)}",
            title = resolvedTitle,
            emoji = resolvedEmoji,
            isStudy = isStudy ?: SmartNotebookHelper.isStudyOrientedTitleOrEmoji(resolvedTitle, resolvedEmoji),
            createdAtMillis = now,
            updatedAtMillis = now
        )
        mutateNotebooks(
            openId = if (openImmediately) nb.id else _uiState.value.activeNotebookId,
            syncNotebookIds = setOf(nb.id)
        ) { list ->
            listOf(nb) + list
        }
        return nb
    }

    fun renameNotebook(notebookId: String, newTitle: String) {
        val cleaned = newTitle.trim()
        if (cleaned.isEmpty()) return
        updateSingleNotebook(notebookId) { it.copy(title = cleaned, updatedAtMillis = System.currentTimeMillis()) }
    }

    fun togglePin(notebookId: String, isGu: Boolean) {
        var nowPinned = false
        updateSingleNotebook(notebookId) {
            nowPinned = !it.isPinned
            it.copy(isPinned = nowPinned, updatedAtMillis = System.currentTimeMillis())
        }
        _uiState.update {
            it.copy(
                statusNotice = if (nowPinned) {
                    if (isGu) "નોટબુક પિન કરી ✓" else "Notebook pinned ✓"
                } else {
                    if (isGu) "પિન દૂર કર્યું" else "Notebook unpinned"
                }
            )
        }
    }

    fun toggleStudyTag(notebookId: String, isGu: Boolean) {
        var nowStudy = false
        updateSingleNotebook(notebookId) {
            nowStudy = !it.isStudy
            it.copy(isStudy = nowStudy, updatedAtMillis = System.currentTimeMillis())
        }
        _uiState.update {
            it.copy(
                statusNotice = if (nowStudy) {
                    if (isGu) "અભ્યાસ (Study) શ્રેણીમાં ઉમેરાયું ✓" else "Marked as Study ✓"
                } else {
                    if (isGu) "અભ્યાસ ટેગ દૂર કર્યો" else "Removed Study tag"
                }
            )
        }
    }

    fun cycleRevisionStatus(notebookId: String, isGu: Boolean) {
        var nextStatus = NotebookRevisionStatus.NEW
        updateSingleNotebook(notebookId) {
            nextStatus = it.revisionStatus.next()
            it.copy(revisionStatus = nextStatus, updatedAtMillis = System.currentTimeMillis())
        }
        _uiState.update {
            it.copy(
                statusNotice = if (isGu) {
                    "રિવિઝન સ્થિતિ: ${nextStatus.guLabel}"
                } else {
                    "Revision status: ${nextStatus.enLabel}"
                }
            )
        }
    }

    fun toggleDownloaded(notebookId: String, isGu: Boolean) {
        var nowDownloaded = false
        updateSingleNotebook(notebookId) {
            nowDownloaded = !it.isDownloaded
            it.copy(isDownloaded = nowDownloaded, updatedAtMillis = System.currentTimeMillis())
        }
        _uiState.update {
            it.copy(
                statusNotice = if (nowDownloaded) {
                    if (isGu) "ઑફલાઇન માટે ડાઉનલોડ (સેવ) થઈ ગયું ✓" else "Saved offline ✓"
                } else {
                    if (isGu) "ડાઉનલોડ લિસ્ટમાંથી દૂર કર્યું" else "Removed from Downloaded"
                }
            )
        }
    }

    fun markShared(notebookId: String) {
        updateSingleNotebook(notebookId) { it.copy(isShared = true, updatedAtMillis = System.currentTimeMillis()) }
    }

    fun deleteNotebook(notebookId: String) {
        mutateNotebooks(
            openId = if (_uiState.value.activeNotebookId == notebookId) null else _uiState.value.activeNotebookId,
            deletedNotebookId = notebookId
        ) { list ->
            list.filterNot { it.id == notebookId }
        }
    }

    fun toggleSourceSelected(notebookId: String, sourceId: String) {
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                sources = nb.sources.map { s -> if (s.id == sourceId) s.copy(selected = !s.selected) else s },
                updatedAtMillis = System.currentTimeMillis()
            )
        }
    }

    fun deleteSource(notebookId: String, sourceId: String) {
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                sources = nb.sources.filterNot { it.id == sourceId },
                updatedAtMillis = System.currentTimeMillis()
            )
        }
    }

    fun addTextOrVoiceSource(
        notebookId: String,
        title: String,
        contentText: String,
        type: NotebookSourceType,
        language: AppLanguage
    ) {
        val cleanText = contentText.trim()
        if (cleanText.isEmpty()) return
        val source = NotebookSource(
            id = "src_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { if (type == NotebookSourceType.VOICE_NOTE) "વૉઇસ નોટ" else "નોંધ" },
            type = type,
            contentText = cleanText,
            summary = cleanText.take(180)
        )
        appendSourceAndRefreshOverview(notebookId, source, language)
    }

    fun addPdfOrPhotoSource(
        context: Context,
        notebookId: String,
        uri: Uri,
        isPdf: Boolean,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isPdf) {
                        if (isGu) "✨ AI તૈયાર કરી રહ્યું છે... (PDF દસ્તાવેજ)" else "✨ AI is reading PDF document..."
                    } else {
                        if (isGu) "✨ AI તૈયાર કરી રહ્યું છે... (ફોટો OCR)" else "✨ AI is scanning photo..."
                    },
                    errorMessage = null
                )
            }
            try {
                val prep = if (isPdf) {
                    NavinAiMediaHelpers.prepareDocumentAttachment(context, uri)
                } else {
                    NavinAiMediaHelpers.prepareImageAttachment(context, uri)
                }.getOrThrow()

                val attachment = GeminiInlineAttachment(mimeType = prep.mimeType, base64Data = prep.base64Data)
                val (extractedText, summary) = aiEngine.extractTextFromAttachment(attachment, isPdf, language)
                val source = NotebookSource(
                    id = "src_${UUID.randomUUID().toString().take(8)}",
                    title = prep.displayName.substringBeforeLast('.').ifBlank { if (isPdf) "PDF Document" else "Photo Scan" },
                    type = if (isPdf) NotebookSourceType.PDF else NotebookSourceType.PHOTO_OCR,
                    contentText = extractedText,
                    uriOrUrl = prep.uriString,
                    summary = summary
                )
                appendSourceAndRefreshOverview(notebookId, source, language)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Failed to ingest PDF/Photo source", e)
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        errorMessage = formatAiError(e, isGu),
                        needsApiKeySetup = isKeyRelatedFailure(e)
                    )
                }
            }
        }
    }

    fun addWebOrYouTubeSource(
        notebookId: String,
        rawUrl: String,
        language: AppLanguage
    ) {
        val isGu = language == AppLanguage.GUJARATI
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isGu) "વેબ / YouTube સ્ત્રોત લાવી રહ્યા છીએ..." else "Fetching Web / YouTube source...",
                    errorMessage = null
                )
            }
            try {
                val extracted = aiEngine.fetchWebOrYouTubeSource(rawUrl)
                val source = NotebookSource(
                    id = "src_${UUID.randomUUID().toString().take(8)}",
                    title = extracted.title,
                    type = if (extracted.isYouTube) NotebookSourceType.YOUTUBE else NotebookSourceType.WEB_LINK,
                    contentText = extracted.text,
                    uriOrUrl = rawUrl.trim(),
                    summary = extracted.text.take(200)
                )
                appendSourceAndRefreshOverview(notebookId, source, language)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Failed to fetch URL source", e)
                _uiState.update { it.copy(busy = false, busyLabel = "", errorMessage = formatAiError(e, isGu)) }
            }
        }
    }

    fun summarizeSingleSource(notebookId: String, sourceId: String, language: AppLanguage) {
        val isGu = language == AppLanguage.GUJARATI
        val nb = _uiState.value.notebooks.firstOrNull { it.id == notebookId } ?: return
        val src = nb.sources.firstOrNull { it.id == sourceId } ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isGu) "✨ AI તૈયાર કરી રહ્યું છે... (સ્ત્રોત સારાંશ)" else "✨ AI is summarizing source...",
                    errorMessage = null
                )
            }
            try {
                val summary = aiEngine.summarizeSource(src, language)
                updateSingleNotebook(notebookId) { current ->
                    current.copy(
                        sources = current.sources.map { s -> if (s.id == sourceId) s.copy(summary = summary) else s },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        statusNotice = if (isGu) "સ્ત્રોત સારાંશ અપડેટ થયો ✓" else "Source summary updated ✓"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Source summary failed", e)
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        errorMessage = formatAiError(e, isGu),
                        needsApiKeySetup = isKeyRelatedFailure(e)
                    )
                }
            }
        }
    }

    fun generateSourceChecklistSummary(notebookId: String, sourceId: String, language: AppLanguage) {
        val isGu = language == AppLanguage.GUJARATI
        val nb = _uiState.value.notebooks.firstOrNull { it.id == notebookId } ?: return
        val src = nb.sources.firstOrNull { it.id == sourceId } ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isGu) "✨ AI ચેકલિસ્ટ / સારાંશ બનાવી રહ્યું છે..." else "✨ AI is building checklist & summary...",
                    errorMessage = null
                )
            }
            try {
                val checklistSummary = aiEngine.generateSourceChecklistAndSummary(src, language)
                updateSingleNotebook(notebookId) { current ->
                    current.copy(
                        sources = current.sources.map { s -> if (s.id == sourceId) s.copy(summary = checklistSummary) else s },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        statusNotice = if (isGu) "ચેકલિસ્ટ અને સારાંશ તૈયાર ✓" else "Checklist & summary ready ✓"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Source checklist summary failed", e)
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        errorMessage = formatAiError(e, isGu),
                        needsApiKeySetup = isKeyRelatedFailure(e)
                    )
                }
            }
        }
    }

    fun refreshNotebookOverview(notebookId: String, language: AppLanguage) {
        val isGu = language == AppLanguage.GUJARATI
        val nb = _uiState.value.notebooks.firstOrNull { it.id == notebookId } ?: return
        if (nb.sources.none { it.selected }) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isGu) "✨ AI તૈયાર કરી રહ્યું છે... (નોટબુક સારાંશ)" else "✨ AI is preparing overview...",
                    errorMessage = null
                )
            }
            try {
                val result = aiEngine.generateNotebookOverview(nb.title, nb.sources, language)
                updateSingleNotebook(notebookId) { current ->
                    current.copy(
                        autoSummary = result.summary.ifBlank { current.autoSummary },
                        suggestedQuestions = result.suggestedQuestions.ifEmpty { current.suggestedQuestions },
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                _uiState.update { it.copy(busy = false, busyLabel = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Overview refresh failed", e)
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        errorMessage = formatAiError(e, isGu),
                        needsApiKeySetup = isKeyRelatedFailure(e)
                    )
                }
            }
        }
    }

    fun askGroundedQuestion(notebookId: String, question: String, language: AppLanguage) {
        val isGu = language == AppLanguage.GUJARATI
        val cleanQ = question.trim()
        if (cleanQ.isEmpty()) return
        val nb = _uiState.value.notebooks.firstOrNull { it.id == notebookId } ?: return
        if (nb.sources.none { it.selected }) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isGu) "પહેલાં 'Sources' ટૅબમાં ઓછામાં ઓછો એક સ્ત્રોત ઉમેરો."
                    else "Please add at least one source in the Sources tab first."
                )
            }
            return
        }

        val userMsg = NotebookChatMessage(
            id = "msg_${UUID.randomUUID().toString().take(8)}",
            fromUser = true,
            text = cleanQ
        )
        updateSingleNotebook(notebookId) {
            it.copy(chatMessages = it.chatMessages + userMsg, updatedAtMillis = System.currentTimeMillis())
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isGu) "✨ AI તૈયાર કરી રહ્યું છે..." else "✨ AI is thinking...",
                    streamingReply = "",
                    errorMessage = null
                )
            }
            try {
                val reply = aiEngine.askGroundedQuestionStream(
                    notebookTitle = nb.title,
                    sources = nb.sources,
                    history = nb.chatMessages,
                    question = cleanQ,
                    language = language,
                    onChunk = { delta ->
                        _uiState.update { st -> st.copy(streamingReply = st.streamingReply + delta) }
                    }
                )
                val cited = SmartNotebookHelper.extractCitedSourceTitles(reply, nb.sources)
                val botMsg = NotebookChatMessage(
                    id = "msg_${UUID.randomUUID().toString().take(8)}",
                    fromUser = false,
                    text = reply,
                    citedSourceTitles = cited
                )
                updateSingleNotebook(notebookId) {
                    it.copy(chatMessages = it.chatMessages + botMsg, updatedAtMillis = System.currentTimeMillis())
                }
                _uiState.update { it.copy(busy = false, busyLabel = "", streamingReply = "") }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Grounded chat failed", e)
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        streamingReply = "",
                        errorMessage = formatAiError(e, isGu),
                        needsApiKeySetup = isKeyRelatedFailure(e)
                    )
                }
            }
        }
    }

    fun generateStudioTool(
        notebookId: String,
        toolType: StudioToolType,
        language: AppLanguage,
        openViewerImmediately: Boolean = true
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val nb = _uiState.value.notebooks.firstOrNull { it.id == notebookId } ?: return
        val activeSources = nb.sources.filter { it.selected }
        if (activeSources.isEmpty()) {
            _uiState.update {
                it.copy(
                    errorMessage = if (isGu) "પહેલાં 'Sources' ટૅબમાં ઓછામાં ઓછો એક સ્ત્રોત ઉમેરો અને પસંદ કરો."
                    else "Please add and select at least one source first."
                )
            }
            return
        }

        if (!aiEngine.hasConfiguredApiKey()) {
            _uiState.update {
                it.copy(
                    needsApiKeySetup = true,
                    pendingStudioRetryNotebookId = notebookId,
                    pendingStudioRetryTool = toolType,
                    errorMessage = formatAiError(GeminiMissingKeyException(), isGu)
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isGu) "✨ AI તૈયાર કરી રહ્યું છે... (${toolType.emoji} ${toolType.guTitle})"
                    else "✨ AI is generating ${toolType.emoji} ${toolType.enTitle}...",
                    errorMessage = null
                )
            }
            try {
                val (resolvedTitle, payloadJson) = aiEngine.generateStudioOutput(
                    toolType = toolType,
                    notebookTitle = nb.title,
                    sources = activeSources,
                    language = language
                )
                val initialTotal = SmartNotebookHelper.computeInitialProgressTotal(toolType, payloadJson)
                val output = StudioOutput(
                    id = "st_${UUID.randomUUID().toString().take(8)}",
                    toolType = toolType,
                    title = resolvedTitle,
                    sourceCount = activeSources.size,
                    payloadJson = payloadJson,
                    createdAtMillis = System.currentTimeMillis(),
                    completedCount = 0,
                    totalCount = initialTotal
                )
                val marksStudy = toolType in setOf(
                    StudioToolType.QUIZ,
                    StudioToolType.FLASHCARDS,
                    StudioToolType.REPORTS,
                    StudioToolType.MIND_MAP,
                    StudioToolType.SLIDE_DECK
                )
                updateSingleNotebook(notebookId) { current ->
                    current.copy(
                        studioOutputs = listOf(output) + current.studioOutputs,
                        isStudy = current.isStudy || marksStudy,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        activeStudioOutput = if (openViewerImmediately) output else it.activeStudioOutput
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Studio generation failed for $toolType", e)
                val keyFailure = isKeyRelatedFailure(e)
                _uiState.update {
                    it.copy(
                        busy = false,
                        busyLabel = "",
                        errorMessage = formatAiError(e, isGu),
                        needsApiKeySetup = keyFailure,
                        pendingStudioRetryNotebookId = if (keyFailure) notebookId else null,
                        pendingStudioRetryTool = if (keyFailure) toolType else null
                    )
                }
            }
        }
    }

    fun updateStudioOutputProgress(
        notebookId: String,
        outputId: String,
        completedCount: Int,
        totalCount: Int
    ) {
        val safeTotal = totalCount.coerceAtLeast(0)
        val safeDone = completedCount.coerceIn(0, safeTotal)
        var updatedOutput: StudioOutput? = null
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                studioOutputs = nb.studioOutputs.map { out ->
                    if (out.id == outputId) {
                        val next = out.copy(completedCount = safeDone, totalCount = safeTotal)
                        updatedOutput = next
                        next
                    } else out
                },
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        updatedOutput?.let { fresh ->
            _uiState.update { st ->
                if (st.activeStudioOutput?.id == outputId) st.copy(activeStudioOutput = fresh) else st
            }
        }
    }

    fun deleteStudioOutput(notebookId: String, outputId: String) {
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                studioOutputs = nb.studioOutputs.filterNot { it.id == outputId },
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        if (_uiState.value.activeStudioOutput?.id == outputId) {
            _uiState.update { it.copy(activeStudioOutput = null) }
        }
    }

    private fun appendSourceAndRefreshOverview(
        notebookId: String,
        source: NotebookSource,
        language: AppLanguage
    ) {
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                sources = listOf(source) + nb.sources,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        _uiState.update { it.copy(busy = false, busyLabel = "") }
        refreshNotebookOverview(notebookId, language)
    }

    private fun updateSingleNotebook(notebookId: String, transform: (SmartNotebook) -> SmartNotebook) {
        mutateNotebooks(
            openId = _uiState.value.activeNotebookId,
            syncNotebookIds = setOf(notebookId)
        ) { list ->
            list.map { if (it.id == notebookId) transform(it) else it }
        }
    }

    private fun mutateNotebooks(
        openId: String?,
        syncNotebookIds: Set<String> = emptySet(),
        deletedNotebookId: String? = null,
        transform: (List<SmartNotebook>) -> List<SmartNotebook>
    ) {
        val updated = transform(_uiState.value.notebooks).sortedWith(
            compareByDescending<SmartNotebook> { it.isPinned }
                .thenByDescending { it.updatedAtMillis }
        )
        notebookStore.saveNotebooks(updated)
        _uiState.update { it.copy(notebooks = updated, activeNotebookId = openId) }

        val ctx = appContext
        if (ctx != null) {
            if (deletedNotebookId != null) {
                viewModelScope.launch {
                    SmartNotebookCloudRepository.deleteNotebook(ctx, deletedNotebookId)
                }
            }
            if (syncNotebookIds.isNotEmpty()) {
                val toSync = updated.filter { it.id in syncNotebookIds }
                viewModelScope.launch {
                    toSync.forEach { nb ->
                        SmartNotebookCloudRepository.upsertNotebook(ctx, nb)
                    }
                }
            }
        }
    }

    private fun isKeyRelatedFailure(e: Exception): Boolean {
        if (e is GeminiMissingKeyException) return true
        if (e is GeminiApiException) {
            if (e.httpCode == 401 || e.httpCode == 403) return true
            val msg = e.message.lowercase()
            return e.httpCode == 400 && ("api key" in msg || "api_key" in msg)
        }
        return false
    }

    private fun formatAiError(e: Exception, isGu: Boolean): String = when {
        e is GeminiMissingKeyException -> if (isGu) {
            "API Key સેટ નથી — ઉપર ⋮ મેનુમાંથી Key ઉમેરો"
        } else {
            "API Key not set — add Key from ⋮ menu above"
        }
        e is GeminiApiException && (e.httpCode == 401 || e.httpCode == 403) -> {
            if (isGu) "API Key ખોટી છે (${e.httpCode}): ${e.message}"
            else "Invalid API Key (${e.httpCode}): ${e.message}"
        }
        e is GeminiApiException && e.httpCode == 429 -> {
            if (isGu) "Quota પૂરો થયો છે (429): ${e.message}"
            else "Quota exceeded (429): ${e.message}"
        }
        e is GeminiApiException -> {
            val statusPart = e.status?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
            "HTTP ${e.httpCode}$statusPart: ${e.message}"
        }
        else -> {
            val raw = e.message?.takeIf { it.isNotBlank() }
                ?: e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: e.javaClass.simpleName
            "${e.javaClass.simpleName}: $raw"
        }
    }

    companion object {
        fun create(context: Context): SmartNotebookViewModel {
            val appCtx = context.applicationContext
            val ecoStore = LocalEcosystemStore(appCtx)
            return SmartNotebookViewModel(
                notebookStore = SmartNotebookStore(appCtx),
                aiEngine = SmartNotebookAiEngine(
                    ecosystemStore = ecoStore,
                    geminiClient = GeminiDirectClient.shared
                ),
                appContext = appCtx
            )
        }
    }
}

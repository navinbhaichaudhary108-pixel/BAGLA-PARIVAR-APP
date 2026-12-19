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
import com.example.data.ChatResponseLength
import com.example.data.ChatResponseStyle
import com.example.data.LocalEcosystemStore
import com.example.data.NotebookChatMessage
import com.example.data.NotebookFilterTab
import com.example.data.NotebookRevisionStatus
import com.example.data.NotebookSource
import com.example.data.NotebookSourceType
import com.example.data.ResearchMode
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
    val activeWorkbenchSourceId: String? = null,
    val needsApiKeySetup: Boolean = false,
    val pendingStudioRetryNotebookId: String? = null,
    val pendingStudioRetryTool: StudioToolType? = null
) {
    val activeNotebook: SmartNotebook?
        get() = activeNotebookId?.let { id -> notebooks.firstOrNull { it.id == id } }
    val activeWorkbenchSource: NotebookSource?
        get() = activeWorkbenchSourceId?.let { sid ->
            activeNotebook?.sources?.firstOrNull { it.id == sid }
        }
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

    fun openSourceWorkbench(sourceId: String?) {
        _uiState.update { it.copy(activeWorkbenchSourceId = sourceId) }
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
        addCustomTypedSource(
            notebookId = notebookId,
            title = title,
            contentText = contentText,
            type = type,
            uriOrUrl = "",
            language = language
        )
    }

    fun addCustomTypedSource(
        notebookId: String,
        title: String,
        contentText: String,
        type: NotebookSourceType,
        uriOrUrl: String = "",
        language: AppLanguage
    ) {
        val cleanText = contentText.trim()
        if (cleanText.isEmpty()) return
        val fallbackTitle = if (language == AppLanguage.GUJARATI) type.guLabel else type.enLabel
        val source = NotebookSource(
            id = "src_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { fallbackTitle },
            type = type,
            contentText = cleanText,
            uriOrUrl = uriOrUrl.trim(),
            summary = cleanText.take(200)
        )
        appendSourceAndRefreshOverview(notebookId, source, language)
    }

    fun addAnyFileSource(
        context: Context,
        notebookId: String,
        uri: Uri,
        language: AppLanguage,
        fromDrive: Boolean = false
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val mime = NavinAiMediaHelpers.detectMimeType(context, uri).lowercase()
        val displayName = NavinAiMediaHelpers.queryDisplayName(context, uri).orEmpty()
        val lowerName = displayName.lowercase()

        when {
            mime.startsWith("text/") || lowerName.endsWith(".txt") || lowerName.endsWith(".md") ||
                lowerName.endsWith(".csv") || lowerName.endsWith(".json") -> {
                viewModelScope.launch {
                    val textRes = NavinAiMediaHelpers.readPlainTextFromUri(context, uri)
                    textRes.onSuccess { (name, text) ->
                        val source = NotebookSource(
                            id = "src_${UUID.randomUUID().toString().take(8)}",
                            title = name.substringBeforeLast('.').ifBlank { if (fromDrive) "Drive Document" else "Text File" },
                            type = if (fromDrive) NotebookSourceType.DRIVE_FILE else NotebookSourceType.PASTED_TEXT,
                            contentText = text,
                            uriOrUrl = uri.toString(),
                            summary = text.take(200)
                        )
                        appendSourceAndRefreshOverview(notebookId, source, language)
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(errorMessage = formatAiError(err as? Exception ?: Exception(err), isGu))
                        }
                    }
                }
            }
            mime.startsWith("image/") -> {
                addPdfOrPhotoSource(context, notebookId, uri, isPdf = false, language = language, fromDrive = fromDrive)
            }
            mime.startsWith("audio/") -> {
                addAudioFileSource(context, notebookId, uri, language, fromDrive = fromDrive)
            }
            else -> {
                addPdfOrPhotoSource(context, notebookId, uri, isPdf = true, language = language, fromDrive = fromDrive)
            }
        }
    }

    private fun addAudioFileSource(
        context: Context,
        notebookId: String,
        uri: Uri,
        language: AppLanguage,
        fromDrive: Boolean = false
    ) {
        val isGu = language == AppLanguage.GUJARATI
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isGu) "✨ AI ઓડિયો ફાઈલ સમજી રહ્યું છે..." else "✨ AI is transcribing audio file...",
                    errorMessage = null
                )
            }
            try {
                val prep = NavinAiMediaHelpers.prepareDocumentAttachment(context, uri).getOrThrow()
                val attachment = GeminiInlineAttachment(mimeType = prep.mimeType, base64Data = prep.base64Data)
                val (extractedText, summary) = aiEngine.extractTextFromAttachment(
                    attachment = attachment,
                    isPdf = false,
                    language = language,
                    isAudio = true
                )
                val source = NotebookSource(
                    id = "src_${UUID.randomUUID().toString().take(8)}",
                    title = prep.displayName.substringBeforeLast('.').ifBlank { "Audio Recording" },
                    type = if (fromDrive) NotebookSourceType.DRIVE_FILE else NotebookSourceType.AUDIO_FILE,
                    contentText = extractedText,
                    uriOrUrl = prep.uriString,
                    summary = summary
                )
                appendSourceAndRefreshOverview(notebookId, source, language)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Failed to ingest Audio source", e)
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

    fun addPdfOrPhotoSource(
        context: Context,
        notebookId: String,
        uri: Uri,
        isPdf: Boolean,
        language: AppLanguage,
        fromDrive: Boolean = false
    ) {
        val isGu = language == AppLanguage.GUJARATI
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isPdf) {
                        if (isGu) "✨ AI તૈયાર કરી રહ્યું છે... (દસ્તાવેજ)" else "✨ AI is reading document..."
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
                    type = when {
                        fromDrive -> NotebookSourceType.DRIVE_FILE
                        isPdf -> NotebookSourceType.PDF
                        else -> NotebookSourceType.PHOTO_OCR
                    },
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

    fun runWebResearchAndAddSource(
        notebookId: String,
        rawQuery: String,
        mode: ResearchMode,
        language: AppLanguage
    ) {
        val query = rawQuery.trim()
        if (query.isEmpty()) return
        if (query.startsWith("http://", ignoreCase = true) ||
            query.startsWith("https://", ignoreCase = true) ||
            (query.contains('.') && !query.contains(' '))
        ) {
            addWebOrYouTubeSource(notebookId, query, language)
            return
        }
        val isGu = language == AppLanguage.GUJARATI
        viewModelScope.launch {
            val modeLabel = if (isGu) mode.guTitle else mode.enTitle
            _uiState.update {
                it.copy(
                    busy = true,
                    busyLabel = if (isGu) "🔎 $modeLabel ચાલુ છે: \"$query\"" else "🔎 Running $modeLabel: \"$query\"...",
                    errorMessage = null
                )
            }
            try {
                val res = aiEngine.performWebResearch(query, mode, language)
                val primaryUrl = res.discoveredSources.firstOrNull()?.uri.orEmpty()
                val source = NotebookSource(
                    id = "src_${UUID.randomUUID().toString().take(8)}",
                    title = "${res.query} ($modeLabel)",
                    type = NotebookSourceType.WEB_RESEARCH,
                    contentText = res.reportText,
                    uriOrUrl = primaryUrl,
                    summary = res.summary
                )
                appendSourceAndRefreshOverview(notebookId, source, language)
                _uiState.update {
                    it.copy(
                        statusNotice = if (isGu) {
                            "$modeLabel પૂર્ણ ✓ (${res.discoveredSources.size} વેબ સોર્સ)"
                        } else {
                            "$modeLabel complete ✓ (${res.discoveredSources.size} web sources)"
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Web research failed", e)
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

    fun findMatchingSavedDriveSources(excludeNotebookId: String, query: String): List<NotebookSource> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return _uiState.value.notebooks
            .filter { it.id != excludeNotebookId }
            .flatMap { it.sources }
            .filter { src ->
                src.title.lowercase().contains(q) || src.contentText.lowercase().contains(q)
            }
            .distinctBy { it.title.lowercase() }
            .take(5)
    }

    fun importExistingSourceIntoNotebook(
        notebookId: String,
        source: NotebookSource,
        language: AppLanguage
    ) {
        val copy = source.copy(
            id = "src_${UUID.randomUUID().toString().take(8)}",
            type = NotebookSourceType.DRIVE_FILE,
            selected = true,
            addedAtMillis = System.currentTimeMillis()
        )
        appendSourceAndRefreshOverview(notebookId, copy, language)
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

    fun askGroundedQuestion(
        notebookId: String,
        question: String,
        language: AppLanguage,
        responseStyle: ChatResponseStyle = ChatResponseStyle.BALANCED,
        responseLength: ChatResponseLength = ChatResponseLength.NORMAL
    ) {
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
                    responseStyle = responseStyle,
                    responseLength = responseLength,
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
        openViewerImmediately: Boolean = true,
        audioLanguageOverride: String? = null,
        immersiveAudio: Boolean = false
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
                val resolvedAudioLang = audioLanguageOverride ?: nb.preferredAudioLanguage
                val (resolvedTitle, payloadJson) = aiEngine.generateStudioOutput(
                    toolType = toolType,
                    notebookTitle = nb.title,
                    sources = activeSources,
                    language = language,
                    audioLanguageOverride = if (toolType == StudioToolType.AUDIO) resolvedAudioLang else null,
                    immersiveAudio = immersiveAudio && toolType == StudioToolType.AUDIO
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

    fun setSummaryFeedback(notebookId: String, rating: Int) {
        updateSingleNotebook(notebookId) { nb ->
            val next = if (nb.summaryFeedback == rating) 0 else rating
            nb.copy(summaryFeedback = next, updatedAtMillis = System.currentTimeMillis())
        }
    }

    fun setChatMessageFeedback(notebookId: String, messageId: String, rating: Int) {
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                chatMessages = nb.chatMessages.map { msg ->
                    if (msg.id == messageId) {
                        val next = if (msg.feedback == rating) 0 else rating
                        msg.copy(feedback = next)
                    } else msg
                },
                updatedAtMillis = System.currentTimeMillis()
            )
        }
    }

    fun setStudioOutputFeedback(notebookId: String, outputId: String, rating: Int) {
        var updatedOutput: StudioOutput? = null
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                studioOutputs = nb.studioOutputs.map { out ->
                    if (out.id == outputId) {
                        val nextRating = if (out.feedback == rating) 0 else rating
                        val next = out.copy(feedback = nextRating)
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

    fun setPreferredAudioLanguage(notebookId: String, audioLanguage: String) {
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(preferredAudioLanguage = audioLanguage, updatedAtMillis = System.currentTimeMillis())
        }
    }

    fun dismissImmersiveAudioPromo(notebookId: String) {
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(immersiveAudioPromoDismissed = true, updatedAtMillis = System.currentTimeMillis())
        }
    }

    fun savePinnedChatNote(notebookId: String, title: String, contentText: String, language: AppLanguage) {
        val clean = contentText.trim()
        if (clean.isEmpty()) return
        val isGu = language == AppLanguage.GUJARATI
        val src = NotebookSource(
            id = "src_${UUID.randomUUID().toString().take(8)}",
            title = title.trim().ifBlank { if (isGu) "પિન કરેલ નોટ" else "Pinned AI Note" },
            type = NotebookSourceType.PASTED_TEXT,
            contentText = clean,
            summary = clean.take(180),
            selected = true
        )
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(sources = nb.sources + src, updatedAtMillis = System.currentTimeMillis())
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

    fun updateStudioOutputPayload(
        notebookId: String,
        outputId: String,
        newTitle: String,
        newPayloadJson: String
    ) {
        var updatedOutput: StudioOutput? = null
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                studioOutputs = nb.studioOutputs.map { out ->
                    if (out.id == outputId) {
                        val next = out.copy(
                            title = newTitle.trim().ifBlank { out.title },
                            payloadJson = newPayloadJson,
                            totalCount = SmartNotebookHelper.computeInitialProgressTotal(out.toolType, newPayloadJson)
                                .takeIf { it > 0 } ?: out.totalCount
                        )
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

    fun updateFlashcardStatuses(
        notebookId: String,
        outputId: String,
        statuses: Map<String, String>,
        totalCount: Int
    ) {
        val knownCount = statuses.values.count { it == com.example.data.FlashcardMastery.KNOW.name }
        val safeTotal = totalCount.coerceAtLeast(0)
        var updatedOutput: StudioOutput? = null
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                studioOutputs = nb.studioOutputs.map { out ->
                    if (out.id == outputId) {
                        val next = out.copy(
                            flashcardStatuses = statuses,
                            completedCount = knownCount.coerceIn(0, safeTotal),
                            totalCount = safeTotal
                        )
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

    fun updateQuizProgress(
        notebookId: String,
        outputId: String,
        selections: Map<String, Int>,
        score: Int,
        totalCount: Int
    ) {
        val safeTotal = totalCount.coerceAtLeast(0)
        val answered = selections.size.coerceIn(0, safeTotal)
        var updatedOutput: StudioOutput? = null
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                studioOutputs = nb.studioOutputs.map { out ->
                    if (out.id == outputId) {
                        val next = out.copy(
                            quizSelections = selections,
                            quizScore = score.coerceIn(0, safeTotal),
                            completedCount = answered,
                            totalCount = safeTotal
                        )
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

    fun saveSourcePageTranslation(
        notebookId: String,
        sourceId: String,
        pageIndex: Int,
        translatedText: String,
        pageCountHint: Int = 0,
        dimensionsLabel: String = ""
    ) {
        val clean = translatedText.trim()
        if (clean.isEmpty()) return
        updateSingleNotebook(notebookId) { nb ->
            nb.copy(
                sources = nb.sources.map { src ->
                    if (src.id == sourceId) {
                        val nextMap = src.translatedPages.toMutableMap().apply {
                            put(pageIndex.toString(), clean)
                        }
                        src.copy(
                            translatedPages = nextMap,
                            pageCountHint = if (pageCountHint > 0) pageCountHint else src.pageCountHint,
                            dimensionsLabel = dimensionsLabel.ifBlank { src.dimensionsLabel }
                        )
                    } else src
                },
                updatedAtMillis = System.currentTimeMillis()
            )
        }
    }

    fun translateSourcePageWithAi(
        notebookId: String,
        sourceId: String,
        pageIndex: Int,
        pageText: String,
        targetLanguageLabel: String,
        language: AppLanguage,
        onFinished: (Result<String>) -> Unit = {}
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val nb = _uiState.value.notebooks.firstOrNull { it.id == notebookId } ?: return
        val src = nb.sources.firstOrNull { it.id == sourceId } ?: return
        if (!aiEngine.hasConfiguredApiKey()) {
            _uiState.update { it.copy(needsApiKeySetup = true, errorMessage = formatAiError(GeminiMissingKeyException(), isGu)) }
            onFinished(Result.failure(GeminiMissingKeyException()))
            return
        }
        viewModelScope.launch {
            try {
                val translated = aiEngine.translateSourcePage(pageText, targetLanguageLabel, src.title)
                saveSourcePageTranslation(notebookId, sourceId, pageIndex, translated)
                onFinished(Result.success(translated))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(NB_TAG, "Page translation failed", e)
                _uiState.update { it.copy(errorMessage = formatAiError(e, isGu)) }
                onFinished(Result.failure(e))
            }
        }
    }

    fun explainFlashcardWithAi(
        question: String,
        answer: String,
        sources: List<NotebookSource>,
        language: AppLanguage,
        onResult: (Result<String>) -> Unit
    ) {
        if (!aiEngine.hasConfiguredApiKey()) {
            onResult(Result.failure(GeminiMissingKeyException()))
            return
        }
        viewModelScope.launch {
            try {
                val explanation = aiEngine.explainFlashcard(question, answer, sources, language)
                onResult(Result.success(explanation))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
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

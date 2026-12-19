package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.NotebookFilterTab
import com.example.data.NotebookRevisionStatus
import com.example.data.NotebookSourceType
import com.example.data.SmartNotebook
import com.example.data.StudioToolType
import com.example.domain.ContactAndExportHelpers
import com.example.domain.SmartNotebookHelper
import com.example.ui.components.AiApiKeySetupDialog
import com.example.ui.components.SmartNotebookStudioViewerDialog
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.viewmodel.SmartNotebookViewModel

private val NotebookAntiqueGold = Color(0xFFC5A059)
private val NotebookBorderLight = Color(0xFFE2E8E4)
private val NotebookSoftSageBg = Color(0xFFE8F0EC)

/**
 * Root coordinator for "📓 બગલા સ્માર્ટ નોટબુક" (NotebookLM-style AI Study & Document Notebook).
 * Routes between Notebook Home, the 3-tab Notebook Workspace (Sources / Chat / Studio),
 * and the interactive 9-tool Studio Output Viewer.
 */
@Composable
fun SmartNotebookRootScreen(
    language: AppLanguage,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val viewModel = remember(context) { SmartNotebookViewModel.create(context) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showManualApiKeyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.syncCloudAiSettings(context)
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            viewModel.clearNotices()
        }
    }
    LaunchedEffect(uiState.statusNotice) {
        uiState.statusNotice?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearNotices()
        }
    }

    BackHandler {
        when {
            uiState.activeStudioOutput != null -> viewModel.openStudioOutput(null)
            uiState.activeNotebook != null -> viewModel.openNotebook(null)
            else -> onBack()
        }
    }

    val activeNotebook = uiState.activeNotebook
    Box(modifier = Modifier.fillMaxSize()) {
        if (activeNotebook == null) {
            SmartNotebookHomeContent(
                language = language,
                notebooks = uiState.notebooks,
                busy = uiState.busy,
                busyLabel = uiState.busyLabel,
                onBack = onBack,
                onOpenNotebook = { nb -> viewModel.openNotebook(nb.id) },
                onCreateNotebook = { title, emoji ->
                    viewModel.createNotebook(title = title, emoji = emoji, openImmediately = true)
                },
                onQuickPhotoScan = { uri ->
                    val nb = viewModel.createNotebook(
                        title = if (isGu) "ફોટો સ્કેન નોટબુક" else "Photo Scan Notebook",
                        emoji = "📷",
                        openImmediately = true
                    )
                    viewModel.addPdfOrPhotoSource(
                        context = context,
                        notebookId = nb.id,
                        uri = uri,
                        isPdf = false,
                        language = language
                    )
                },
                onQuickVoiceNote = { spoken ->
                    val nb = viewModel.createNotebook(
                        title = spoken.take(32).ifBlank { if (isGu) "વૉઇસ નોટબુક" else "Voice Notebook" },
                        emoji = "🎙️",
                        openImmediately = true
                    )
                    viewModel.addTextOrVoiceSource(
                        notebookId = nb.id,
                        title = if (isGu) "વૉઇસ નોટ" else "Voice Note",
                        contentText = spoken,
                        type = NotebookSourceType.VOICE_NOTE,
                        language = language
                    )
                },
                onQuickPlayOrGenerateAudio = { nb ->
                    val existingAudio = nb.studioOutputs.firstOrNull { it.toolType == StudioToolType.AUDIO }
                    viewModel.openNotebook(nb.id)
                    if (existingAudio != null) {
                        viewModel.openStudioOutput(existingAudio)
                    } else if (nb.sources.any { it.selected }) {
                        viewModel.generateStudioTool(
                            notebookId = nb.id,
                            toolType = StudioToolType.AUDIO,
                            language = language,
                            openViewerImmediately = true
                        )
                    }
                },
                onTogglePin = { nb -> viewModel.togglePin(nb.id, isGu) },
                onCycleRevisionStatus = { nb -> viewModel.cycleRevisionStatus(nb.id, isGu) },
                onOpenApiKeySettings = { showManualApiKeyDialog = true }
            )
        } else {
            SmartNotebookWorkspaceScreen(
                notebook = activeNotebook,
                language = language,
                busy = uiState.busy,
                busyLabel = uiState.busyLabel,
                streamingReply = uiState.streamingReply,
                viewModel = viewModel,
                onOpenApiKeySettings = { showManualApiKeyDialog = true },
                onBackToHome = { viewModel.openNotebook(null) }
            )
        }

        uiState.activeStudioOutput?.let { output ->
            SmartNotebookStudioViewerDialog(
                output = output,
                language = language,
                sources = activeNotebook?.sources.orEmpty(),
                onDismiss = { viewModel.openStudioOutput(null) },
                onShareText = { title, body ->
                    ContactAndExportHelpers.shareText(context, title, body)
                    activeNotebook?.let { viewModel.markShared(it.id) }
                },
                onUpdateProgress = { completed, total ->
                    activeNotebook?.let { nb ->
                        viewModel.updateStudioOutputProgress(nb.id, output.id, completed, total)
                    }
                },
                onRegenerate = {
                    activeNotebook?.let { nb ->
                        viewModel.generateStudioTool(
                            notebookId = nb.id,
                            toolType = output.toolType,
                            language = language,
                            openViewerImmediately = true
                        )
                    }
                },
                onFeedbackChange = { rating ->
                    activeNotebook?.let { nb ->
                        viewModel.setStudioOutputFeedback(nb.id, output.id, rating)
                    }
                },
                onSavePayload = { newTitle, newPayloadJson ->
                    activeNotebook?.let { nb ->
                        viewModel.updateStudioOutputPayload(nb.id, output.id, newTitle, newPayloadJson)
                    }
                },
                onUpdateFlashcardStatuses = { map, total ->
                    activeNotebook?.let { nb ->
                        viewModel.updateFlashcardStatuses(nb.id, output.id, map, total)
                    }
                },
                onUpdateQuizProgress = { selections, score, total ->
                    activeNotebook?.let { nb ->
                        viewModel.updateQuizProgress(nb.id, output.id, selections, score, total)
                    }
                },
                onExplainFlashcard = { q, a, cb ->
                    viewModel.explainFlashcardWithAi(
                        question = q,
                        answer = a,
                        sources = activeNotebook?.sources.orEmpty(),
                        language = language,
                        onResult = cb
                    )
                }
            )
        }

        uiState.activeWorkbenchSource?.let { wbSource ->
            val nb = activeNotebook
            if (nb != null) {
                com.example.ui.components.SourceWorkbenchDialog(
                    source = wbSource,
                    isGu = isGu,
                    dark = androidx.compose.foundation.isSystemInDarkTheme(),
                    onDismiss = { viewModel.openSourceWorkbench(null) },
                    onTranslatePage = { pageIdx, pageText, targetLang, onDone ->
                        viewModel.translateSourcePageWithAi(
                            notebookId = nb.id,
                            sourceId = wbSource.id,
                            pageIndex = pageIdx,
                            pageText = pageText,
                            targetLanguageLabel = targetLang,
                            language = language,
                            onFinished = onDone
                        )
                    },
                    onSaveManualTranslation = { pageIdx, translatedText, pageCount, dims ->
                        viewModel.saveSourcePageTranslation(
                            notebookId = nb.id,
                            sourceId = wbSource.id,
                            pageIndex = pageIdx,
                            translatedText = translatedText,
                            pageCountHint = pageCount,
                            dimensionsLabel = dims
                        )
                    }
                )
            }
        }

        if (showManualApiKeyDialog || uiState.needsApiKeySetup) {
            AiApiKeySetupDialog(
                store = viewModel.ecosystemStore,
                language = language,
                onSavedAndVerified = {
                    showManualApiKeyDialog = false
                    viewModel.dismissApiKeyPrompt(
                        retryPendingIfKeyAvailable = true,
                        language = language
                    )
                },
                onDismiss = {
                    showManualApiKeyDialog = false
                    viewModel.dismissApiKeyPrompt(
                        retryPendingIfKeyAvailable = false,
                        language = language
                    )
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmartNotebookHomeContent(
    language: AppLanguage,
    notebooks: List<SmartNotebook>,
    busy: Boolean,
    busyLabel: String,
    onBack: () -> Unit,
    onOpenNotebook: (SmartNotebook) -> Unit,
    onCreateNotebook: (title: String, emoji: String) -> Unit,
    onQuickPhotoScan: (android.net.Uri) -> Unit,
    onQuickVoiceNote: (String) -> Unit,
    onQuickPlayOrGenerateAudio: (SmartNotebook) -> Unit,
    onTogglePin: (SmartNotebook) -> Unit,
    onCycleRevisionStatus: (SmartNotebook) -> Unit,
    onOpenApiKeySettings: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val pageBg = if (dark) Color(0xFF131916) else HomeCreamBackground
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else NotebookBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk
    val mutedCol = if (dark) Color(0xFFA7B7AF) else HomeMutedGray

    var selectedTab by rememberSaveable { mutableStateOf(NotebookFilterTab.ALL) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var overflowExpanded by remember { mutableStateOf(false) }

    val filtered = remember(notebooks, selectedTab, searchQuery) {
        SmartNotebookHelper.filterNotebooks(notebooks, selectedTab, searchQuery)
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onQuickPhotoScan(uri)
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                onQuickVoiceNote(spoken)
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = pageBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = pageBg,
                    titleContentColor = accent
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("smart_notebook_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isGu) "પાછા જાઓ" else "Back",
                            tint = accent
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isGu) "બગલા સ્માર્ટ નોટબુક" else "Bagla Smart Notebook",
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGu) "AI અભ્યાસ, PDF નોટ્સ અને સ્ટુડિયો" else "AI Study, PDF Notes & Studio",
                            fontSize = 11.5.sp,
                            color = mutedCol,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        },
                        modifier = Modifier.testTag("smart_notebook_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Filled.Close else Icons.Filled.Search,
                            contentDescription = if (isGu) "શોધો" else "Search",
                            tint = accent
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier.testTag("smart_notebook_home_overflow_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = if (isGu) "વધુ વિકલ્પો" else "More options",
                                tint = accent
                            )
                        }
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isGu) "🔑 AI API Key સેટિંગ" else "🔑 AI API Key Settings"
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.Key, contentDescription = null, tint = accent)
                                },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenApiKeySettings()
                                },
                                modifier = Modifier.testTag("smart_notebook_home_api_key_menu_item")
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            // Floating Quick-Create Dock with explicit navigationBarsPadding
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                shape = RoundedCornerShape(20.dp),
                color = cardBg,
                border = BorderStroke(1.dp, borderCol),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("smart_notebook_quick_photo_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoCamera,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "ફોટો સ્કેન" else "Scan",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isGu) "gu-IN" else "en-IN")
                                putExtra(
                                    RecognizerIntent.EXTRA_PROMPT,
                                    if (isGu) "તમારી નોંધ ગુજરાતીમાં બોલો..." else "Speak your voice note..."
                                )
                            }
                            runCatching { voiceLauncher.launch(intent) }.onFailure {
                                Toast.makeText(
                                    context,
                                    if (isGu) "વૉઇસ ઇનપુટ ઉપલબ્ધ નથી." else "Voice input unavailable.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("smart_notebook_quick_voice_btn"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "વૉઇસ નોટ" else "Voice",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier
                            .weight(1.25f)
                            .height(48.dp)
                            .testTag("smart_notebook_create_new_btn"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalSageGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "નવી નોટબુક" else "Create New",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 680.dp)
        ) {
            if (busy) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = RoyalSageGreen,
                    trackColor = NotebookSoftSageBg
                )
                if (busyLabel.isNotBlank()) {
                    Text(
                        text = busyLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            if (searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("smart_notebook_search_input"),
                    placeholder = {
                        Text(
                            text = if (isGu) "નોટબુક અથવા સ્ત્રોત શોધો..." else "Search notebooks or sources...",
                            fontSize = 13.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = accent)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // 6 Filter Pills (36dp visual inside 48dp touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NotebookFilterTab.entries.forEach { tab ->
                    val active = selectedTab == tab
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(36.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedTab = tab }
                            .testTag("smart_notebook_filter_${tab.name.lowercase()}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) RoyalSageGreen else cardBg,
                        border = BorderStroke(1.dp, if (active) RoyalSageGreen else borderCol)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) tab.guLabel else tab.enLabel,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else titleCol,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                SmartNotebookEmptyState(
                    isGu = isGu,
                    accent = accent,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    titleCol = titleCol,
                    mutedCol = mutedCol,
                    onCreateClick = { showCreateDialog = true }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { nb ->
                        SmartNotebookListCard(
                            notebook = nb,
                            isGu = isGu,
                            cardBg = cardBg,
                            borderCol = borderCol,
                            accent = accent,
                            titleCol = titleCol,
                            mutedCol = mutedCol,
                            onClick = { onOpenNotebook(nb) },
                            onTogglePin = { onTogglePin(nb) },
                            onCycleRevisionStatus = { onCycleRevisionStatus(nb) },
                            onQuickPlayClick = { onQuickPlayOrGenerateAudio(nb) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateNotebookDialog(
            isGu = isGu,
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, emoji ->
                showCreateDialog = false
                onCreateNotebook(title, emoji)
            }
        )
    }
}

@Composable
private fun SmartNotebookListCard(
    notebook: SmartNotebook,
    isGu: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onCycleRevisionStatus: () -> Unit,
    onQuickPlayClick: () -> Unit
) {
    val hasAudio = notebook.studioOutputs.any { it.toolType == StudioToolType.AUDIO }
    val isStudy = remember(notebook) { SmartNotebookHelper.isNotebookStudy(notebook) }
    val metaLine = remember(notebook.sources.size, notebook.updatedAtMillis, isGu) {
        SmartNotebookHelper.formatNotebookMetaLine(notebook.sources.size, notebook.updatedAtMillis, isGu)
    }
    val dark = isSystemInDarkTheme()
    val revBg: Color
    val revBorder: Color
    val revText: Color
    when (notebook.revisionStatus) {
        NotebookRevisionStatus.NEW -> {
            revBg = if (dark) Color(0xFF1F2D26) else NotebookSoftSageBg
            revBorder = accent.copy(alpha = 0.35f)
            revText = accent
        }
        NotebookRevisionStatus.NEEDS_REVISION -> {
            revBg = if (dark) Color(0xFF332A14) else Color(0xFFFCF4DF)
            revBorder = NotebookAntiqueGold.copy(alpha = 0.65f)
            revText = if (dark) Color(0xFFF3D590) else Color(0xFF8A6512)
        }
        NotebookRevisionStatus.MASTERED -> {
            revBg = if (dark) Color(0xFF173623) else Color(0xFFDCFCE7)
            revBorder = if (dark) Color(0xFF4ADE80).copy(alpha = 0.45f) else Color(0xFF15803D).copy(alpha = 0.45f)
            revText = if (dark) Color(0xFF86EFAC) else Color(0xFF15803D)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("smart_notebook_card_${notebook.id}"),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(
            width = if (notebook.isPinned) 1.3.dp else 1.dp,
            color = if (notebook.isPinned) NotebookAntiqueGold.copy(alpha = 0.65f) else borderCol
        ),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (dark) Color(0xFF213028) else NotebookSoftSageBg),
                contentAlignment = Alignment.Center
            ) {
                Text(text = notebook.emoji, fontSize = 22.sp)
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = notebook.title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleCol,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = metaLine,
                        fontSize = 12.sp,
                        color = mutedCol,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (notebook.isDownloaded) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = if (isGu) "ઑફલાઇન સેવ" else "Downloaded",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    if (notebook.isShared) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (isGu) "શેર કરેલી" else "Shared",
                            tint = NotebookAntiqueGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(24.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onCycleRevisionStatus)
                            .testTag("smart_notebook_revision_${notebook.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = revBg,
                        border = BorderStroke(0.8.dp, revBorder)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) notebook.revisionStatus.guLabel else notebook.revisionStatus.enLabel,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = revText,
                                maxLines = 1
                            )
                        }
                    }

                    if (isStudy) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (dark) Color(0xFF1F2D26) else NotebookSoftSageBg,
                            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = if (isGu) "📚 અભ્યાસ" else "📚 Study",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (notebook.studioOutputs.isNotEmpty()) {
                        Text(
                            text = notebook.studioOutputs.take(3).joinToString("  ") {
                                val title = if (isGu) it.toolType.guTitle else it.toolType.enTitle
                                "${it.toolType.emoji} $title"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            IconButton(
                onClick = onTogglePin,
                modifier = Modifier.testTag("smart_notebook_pin_${notebook.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.PushPin,
                    contentDescription = if (notebook.isPinned) {
                        if (isGu) "અનપિન કરો" else "Unpin notebook"
                    } else {
                        if (isGu) "પિન કરો" else "Pin notebook"
                    },
                    tint = if (notebook.isPinned) NotebookAntiqueGold else mutedCol.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = onQuickPlayClick,
                modifier = Modifier.testTag("smart_notebook_play_${notebook.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (hasAudio) RoyalSageGreen else NotebookSoftSageBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (hasAudio) Icons.Filled.PlayArrow else Icons.Filled.AutoAwesome,
                        contentDescription = if (hasAudio) {
                            if (isGu) "ઓડિયો ચલાવો" else "Play Audio"
                        } else {
                            if (isGu) "AI ઓડિયો સારાંશ બનાવો" else "Generate Audio Summary"
                        },
                        tint = if (hasAudio) Color.White else accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartNotebookEmptyState(
    isGu: Boolean,
    accent: Color,
    cardBg: Color,
    borderCol: Color,
    titleCol: Color,
    mutedCol: Color,
    onCreateClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderCol)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(NotebookSoftSageBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "📓", fontSize = 28.sp)
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (isGu) "તમારી પ્રથમ સ્માર્ટ નોટબુક બનાવો" else "Create Your First Smart Notebook",
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = titleCol
                )
                Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isGu) {
                            "PDF, પુસ્તકના ફોટા, વેબ/YouTube લિંક અથવા વૉઇસ નોટ ઉમેરો અને ગુજરાતીમાં AI નોટ્સ, Quiz, Mind Map અને 2-હોસ્ટ Audio મેળવો."
                        } else {
                            "Add PDFs, book photos, web/YouTube links, or voice notes to generate grounded AI summaries, Quizzes, Mind Maps & 2-host Audio."
                        },
                        fontSize = 13.sp,
                        color = mutedCol,
                        lineHeight = 19.sp
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onCreateClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "નવી નોટબુક બનાવો" else "Create Notebook",
                            fontWeight = FontWeight.Bold
                        )
                }
            }
        }
    }
}

@Composable
private fun CreateNotebookDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, emoji: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf("📓") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "નવી સ્માર્ટ નોટબુક" else "New Smart Notebook",
                fontFamily = NavinAiGujaratiSerifFamily,
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("create_notebook_title_input"),
                    label = { Text(if (isGu) "નોટબુકનું નામ" else "Notebook Title") },
                    placeholder = {
                        Text(if (isGu) "દા.ત. ગુજરાત પોલીસ કાયદા નોટ્સ" else "e.g., Forest Exam Notes")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                Text(
                    text = if (isGu) "આઇકોન પસંદ કરો:" else "Pick an icon:",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = HomeMutedGray
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SmartNotebookHelper.NOTEBOOK_EMOJIS.forEach { emo ->
                        val active = emo == selectedEmoji
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedEmoji = emo },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) RoyalSageGreen else NotebookSoftSageBg,
                            border = BorderStroke(
                                1.2.dp,
                                if (active) NotebookAntiqueGold else Color.Transparent
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emo, fontSize = 20.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, selectedEmoji) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                modifier = Modifier.testTag("create_notebook_confirm_btn")
            ) {
                Text(if (isGu) "બનાવો" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel", color = HomeMutedGray)
            }
        }
    )
}

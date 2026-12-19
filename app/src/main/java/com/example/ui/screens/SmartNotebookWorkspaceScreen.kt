package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.AppLanguage
import com.example.data.ChatResponseLength
import com.example.data.ChatResponseStyle
import com.example.data.NotebookChatMessage
import com.example.data.NotebookSource
import com.example.data.NotebookSourceType
import com.example.data.ResearchMode
import com.example.data.SmartNotebook
import com.example.data.SourceSearchScope
import com.example.data.StudioOutput
import com.example.data.StudioToolType
import com.example.domain.ContactAndExportHelpers
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.NavinAiMediaHelpers
import com.example.domain.NavinAiPdfExporter
import com.example.domain.SmartNotebookExportHelper
import com.example.domain.SmartNotebookHelper
import com.example.ui.components.AddSourcesBottomSheet
import com.example.ui.components.ChatFloatingInputBar
import com.example.ui.components.ChatResponseActionsRow
import com.example.ui.components.ChatStyleSettingsDialog
import com.example.ui.components.ClipboardVoiceNoteHelperRow
import com.example.ui.components.DriveMatchesPickerDialog
import com.example.ui.components.EditorialMarkdownBlock
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiEditorialDocument
import com.example.ui.components.PlayBooksSourceDialog
import com.example.ui.components.SmartNotebookResearchSearchBox
import com.example.ui.components.SourcesEmptyStateCard
import com.example.ui.components.SourcesTopActionButtonsRow
import com.example.ui.components.StudioAudioLanguagesBanner
import com.example.ui.components.StudioEmptyOutputState
import com.example.ui.components.StudioImmersiveAudioPromoBanner
import com.example.ui.components.StudioToolGridCard
import com.example.ui.components.TextbookSourceDialog
import com.example.ui.components.buildEditorialInlineText
import com.example.ui.components.parseEditorialMarkdown
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.viewmodel.SmartNotebookViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val WorkspaceGold = Color(0xFFC5A059)
private val WorkspaceBorderLight = Color(0xFFE2E8E4)
private val WorkspaceSoftSage = Color(0xFFE8F0EC)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartNotebookWorkspaceScreen(
    notebook: SmartNotebook,
    language: AppLanguage,
    busy: Boolean,
    busyLabel: String,
    streamingReply: String,
    viewModel: SmartNotebookViewModel,
    onOpenApiKeySettings: () -> Unit = {},
    onBackToHome: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = isSystemInDarkTheme()
    val pageBg = if (dark) Color(0xFF131916) else HomeCreamBackground
    val cardBg = if (dark) HomeCardDarkSurface else Color.White
    val borderCol = if (dark) Color(0xFF2B3831) else WorkspaceBorderLight
    val accent = if (dark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val titleCol = if (dark) Color(0xFFF1F5F2) else DeepInk
    val mutedCol = if (dark) Color(0xFFA7B7AF) else HomeMutedGray

    var selectedTabIndex by rememberSaveable(notebook.id) { mutableIntStateOf(if (notebook.sources.isEmpty()) 0 else 1) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showNewNoteDialog by remember { mutableStateOf(false) }
    var showAddSourcesModal by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var pasteDialogPrefillBody by remember { mutableStateOf("") }
    var showWebDialog by remember { mutableStateOf(false) }
    var showPlayBooksDialog by remember { mutableStateOf(false) }
    var showTextbooksDialog by remember { mutableStateOf(false) }
    var driveMatchesState by remember { mutableStateOf<Pair<String, List<NotebookSource>>?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    var researchQuery by rememberSaveable(notebook.id) { mutableStateOf("") }
    var searchScope by rememberSaveable(notebook.id) { mutableStateOf(SourceSearchScope.WEB) }
    var researchMode by rememberSaveable(notebook.id) { mutableStateOf(ResearchMode.FAST) }

    val supportedFileMimeTypes = remember {
        arrayOf(
            "application/pdf",
            "image/*",
            "text/*",
            "audio/*",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    }

    // Zero-storage-permission launchers
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            showAddSourcesModal = false
            viewModel.addAnyFileSource(context, notebook.id, uri, language = language, fromDrive = false)
        }
    }

    val drivePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            showAddSourcesModal = false
            driveMatchesState = null
            viewModel.addAnyFileSource(context, notebook.id, uri, language = language, fromDrive = true)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            showTextbooksDialog = false
            showAddSourcesModal = false
            viewModel.addPdfOrPhotoSource(context, notebook.id, uri, isPdf = false, language = language)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            showTextbooksDialog = false
            showAddSourcesModal = false
            viewModel.addPdfOrPhotoSource(context, notebook.id, uri, isPdf = false, language = language)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = NavinAiMediaHelpers.createCameraTempUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(
                context,
                if (isGu) "કેમેરા પરવાનગી જરૂરી છે." else "Camera permission is required.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val voiceSourceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                if (showPasteDialog) {
                    pasteDialogPrefillBody = if (pasteDialogPrefillBody.isBlank()) spoken else "$pasteDialogPrefillBody\n$spoken"
                } else {
                    viewModel.addTextOrVoiceSource(
                        notebookId = notebook.id,
                        title = if (isGu) "વૉઇસ નોંધ (${spoken.take(20)})" else "Voice Note",
                        contentText = spoken,
                        type = NotebookSourceType.VOICE_NOTE,
                        language = language
                    )
                }
            }
        }
    }

    fun executeResearchSubmit() {
        val trimmed = researchQuery.trim()
        if (searchScope == SourceSearchScope.DRIVE) {
            if (trimmed.isEmpty()) {
                drivePicker.launch(arrayOf("*/*"))
            } else {
                val matches = viewModel.findMatchingSavedDriveSources(notebook.id, trimmed)
                driveMatchesState = trimmed to matches
            }
        } else if (trimmed.isNotEmpty()) {
            showAddSourcesModal = false
            viewModel.runWebResearchAndAddSource(
                notebookId = notebook.id,
                rawQuery = trimmed,
                mode = researchMode,
                language = language
            )
            researchQuery = ""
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
                        onClick = onBackToHome,
                        modifier = Modifier.testTag("workspace_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isGu) "પાછા જાઓ" else "Back",
                            tint = accent
                        )
                    }
                },
                title = {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { showRenameDialog = true }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag("workspace_editable_title"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = notebook.emoji, fontSize = 17.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = notebook.title.ifBlank {
                                if (isGu) "નામ વગરની નોટ..." else "Untitled note..."
                            },
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.5.sp,
                            color = titleCol,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isGu) "નામ બદલો" else "Rename",
                            tint = mutedCol,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showNewNoteDialog = true },
                        modifier = Modifier.testTag("workspace_new_note_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = if (isGu) "નવી નોટ" else "New Note",
                            tint = accent
                        )
                    }
                    IconButton(
                        onClick = {
                            val shareBody = SmartNotebookHelper.buildNotebookShareText(notebook, isGu)
                            ContactAndExportHelpers.shareText(context, notebook.title, shareBody)
                            viewModel.markShared(notebook.id)
                        },
                        modifier = Modifier.testTag("workspace_share_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = if (isGu) "શેર કરો" else "Share",
                            tint = accent
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier.testTag("workspace_overflow_btn")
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
                                        if (notebook.isPinned) {
                                            if (isGu) "પિન દૂર કરો" else "Unpin Notebook"
                                        } else {
                                            if (isGu) "નોટબુક પિન કરો" else "Pin Notebook"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null, tint = WorkspaceGold) },
                                onClick = {
                                    overflowExpanded = false
                                    viewModel.togglePin(notebook.id, isGu)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (notebook.isStudy) {
                                            if (isGu) "અભ્યાસ (Study) ટેગ દૂર કરો" else "Remove Study Tag"
                                        } else {
                                            if (isGu) "અભ્યાસ (Study) તરીકે માર્ક કરો" else "Mark as Study"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, tint = accent) },
                                onClick = {
                                    overflowExpanded = false
                                    viewModel.toggleStudyTag(notebook.id, isGu)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (notebook.isDownloaded) {
                                            if (isGu) "ઑફલાઇન સેવ દૂર કરો" else "Remove Offline Copy"
                                        } else {
                                            if (isGu) "ઑફલાઇન ડાઉનલોડ (સેવ) કરો" else "Save Offline"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Filled.CloudDone, contentDescription = null, tint = accent) },
                                onClick = {
                                    overflowExpanded = false
                                    viewModel.toggleDownloaded(notebook.id, isGu)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isGu) "સંપૂર્ણ નોટબુક PDF એક્સપોર્ટ" else "Export Notebook PDF") },
                                leadingIcon = { Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = accent) },
                                onClick = {
                                    overflowExpanded = false
                                    scope.launch {
                                        val md = SmartNotebookHelper.buildNotebookShareText(notebook, isGu)
                                        NavinAiPdfExporter.exportAiResponseToPdf(
                                            context = context,
                                            documentTitle = notebook.title,
                                            markdownText = md,
                                            language = language,
                                            shareImmediately = true
                                        )
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isGu) "🔑 AI API Key સેટિંગ" else "🔑 AI API Key Settings"
                                    )
                                },
                                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null, tint = accent) },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenApiKeySettings()
                                },
                                modifier = Modifier.testTag("workspace_api_key_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text(if (isGu) "નોટબુક કાઢી નાખો" else "Delete Notebook", color = Color(0xFFB91C1C)) },
                                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null, tint = Color(0xFFB91C1C)) },
                                onClick = {
                                    overflowExpanded = false
                                    showDeleteConfirm = true
                                }
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .widthIn(max = 680.dp)
        ) {
            // Segmented 3-Tab Switcher (40dp visual inside 48dp touch area)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (dark) Color(0xFF1D2722) else WorkspaceSoftSage,
                border = BorderStroke(1.dp, borderCol)
            ) {
                val srcCountSuffix = if (notebook.sources.isNotEmpty()) " (${notebook.sources.size})" else ""
                val tabs = listOf(
                    (if (isGu) "સોર્સ" else "Sources") + srcCountSuffix,
                    if (isGu) "ચેટ" else "Chat",
                    if (isGu) "સ્ટુડિયો" else "Studio"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = selectedTabIndex == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) RoyalSageGreen else Color.Transparent)
                                .clickable { selectedTabIndex = idx }
                                .testTag("workspace_tab_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (active) Color.White else accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (busy) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("smart_notebook_ai_loading_banner"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (dark) Color(0xFF1D2722) else WorkspaceSoftSage,
                    border = BorderStroke(1.dp, WorkspaceGold.copy(alpha = 0.65f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NavinAiBanyanEmblem(
                                size = 24.dp,
                                contentDescriptionText = null,
                                isDark = dark
                            )
                            Text(
                                text = busyLabel.ifBlank {
                                    if (isGu) "Navin AI તૈયાર કરી રહ્યું છે..." else "Navin AI is generating..."
                                },
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth().height(3.dp),
                            color = RoyalSageGreen,
                            trackColor = WorkspaceSoftSage
                        )
                    }
                }
            }

            when (selectedTabIndex) {
                0 -> SourcesTabContent(
                    notebook = notebook,
                    isGu = isGu,
                    busy = busy,
                    dark = dark,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    mutedCol = mutedCol,
                    researchQuery = researchQuery,
                    onResearchQueryChange = { researchQuery = it },
                    searchScope = searchScope,
                    onSearchScopeChange = { searchScope = it },
                    researchMode = researchMode,
                    onResearchModeChange = { researchMode = it },
                    onSubmitResearch = { executeResearchSubmit() },
                    onOpenAddSourcesModal = { showAddSourcesModal = true },
                    onOpenCreateNote = {
                        pasteDialogPrefillBody = ""
                        showPasteDialog = true
                    },
                    onToggleSelect = { srcId -> viewModel.toggleSourceSelected(notebook.id, srcId) },
                    onSummarizeSource = { srcId -> viewModel.summarizeSingleSource(notebook.id, srcId, language) },
                    onChecklistSummarySource = { srcId -> viewModel.generateSourceChecklistSummary(notebook.id, srcId, language) },
                    onOpenWorkbench = { srcId -> viewModel.openSourceWorkbench(srcId) },
                    onDeleteSource = { srcId -> viewModel.deleteSource(notebook.id, srcId) }
                )

                1 -> ChatTabContent(
                    notebook = notebook,
                    isGu = isGu,
                    busy = busy,
                    streamingReply = streamingReply,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    mutedCol = mutedCol,
                    onEditTitle = { showRenameDialog = true },
                    onRefreshOverview = { viewModel.refreshNotebookOverview(notebook.id, language) },
                    onSendQuestion = { q, style, len ->
                        viewModel.askGroundedQuestion(notebook.id, q, language, style, len)
                    },
                    onPinNote = { noteTitle, noteText ->
                        viewModel.savePinnedChatNote(notebook.id, noteTitle, noteText, language)
                        Toast.makeText(
                            context,
                            if (isGu) "નોટમાં પિન કરી દીધું ✓" else "Saved to sources ✓",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onSummaryFeedback = { rating -> viewModel.setSummaryFeedback(notebook.id, rating) },
                    onMessageFeedback = { msgId, rating -> viewModel.setChatMessageFeedback(notebook.id, msgId, rating) },
                    onSwitchToSources = { selectedTabIndex = 0 }
                )

                else -> StudioTabContent(
                    notebook = notebook,
                    isGu = isGu,
                    busy = busy,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    mutedCol = mutedCol,
                    onSelectAudioLanguage = { lang -> viewModel.setPreferredAudioLanguage(notebook.id, lang) },
                    onTryImmersiveAudio = {
                        viewModel.generateStudioTool(
                            notebookId = notebook.id,
                            toolType = StudioToolType.AUDIO,
                            language = language,
                            openViewerImmediately = true,
                            audioLanguageOverride = notebook.preferredAudioLanguage,
                            immersiveAudio = true
                        )
                    },
                    onDismissImmersivePromo = { viewModel.dismissImmersiveAudioPromo(notebook.id) },
                    onGenerateTool = { tool ->
                        viewModel.generateStudioTool(
                            notebookId = notebook.id,
                            toolType = tool,
                            language = language,
                            openViewerImmediately = true,
                            audioLanguageOverride = if (tool == StudioToolType.AUDIO) notebook.preferredAudioLanguage else null
                        )
                    },
                    onOpenOutput = { out -> viewModel.openStudioOutput(out) },
                    onShareOutput = { out ->
                        val summary = SmartNotebookHelper.buildStudioShareSummary(out.toolType, out.title, out.payloadJson, isGu)
                        ContactAndExportHelpers.shareText(context, out.title, summary)
                        viewModel.markShared(notebook.id)
                    },
                    onDeleteOutput = { out -> viewModel.deleteStudioOutput(notebook.id, out.id) }
                )
            }
        }
    }

    if (showAddSourcesModal) {
        AddSourcesBottomSheet(
            query = researchQuery,
            onQueryChange = { researchQuery = it },
            searchScope = searchScope,
            onSearchScopeChange = { searchScope = it },
            researchMode = researchMode,
            onResearchModeChange = { researchMode = it },
            isGu = isGu,
            busy = busy,
            dark = dark,
            cardBg = cardBg,
            borderCol = borderCol,
            accent = accent,
            titleCol = titleCol,
            mutedCol = mutedCol,
            onDismiss = { showAddSourcesModal = false },
            onSubmitSearch = { executeResearchSubmit() },
            onUploadFiles = { pdfPicker.launch(supportedFileMimeTypes) },
            onWebsitesYouTube = {
                showAddSourcesModal = false
                showWebDialog = true
            },
            onPlayBooks = {
                showAddSourcesModal = false
                showPlayBooksDialog = true
            },
            onDrive = { drivePicker.launch(arrayOf("*/*")) },
            onTextbooks = {
                showAddSourcesModal = false
                showTextbooksDialog = true
            },
            onCopiedText = {
                showAddSourcesModal = false
                pasteDialogPrefillBody = ""
                showPasteDialog = true
            }
        )
    }

    if (showRenameDialog) {
        RenameNotebookDialog(
            currentTitle = notebook.title,
            isGu = isGu,
            onDismiss = { showRenameDialog = false },
            onSave = { newName ->
                showRenameDialog = false
                viewModel.renameNotebook(notebook.id, newName)
            }
        )
    }

    if (showNewNoteDialog) {
        CreateWorkspaceNoteQuickDialog(
            isGu = isGu,
            onDismiss = { showNewNoteDialog = false },
            onCreateNotebook = { newTitle ->
                showNewNoteDialog = false
                viewModel.createNotebook(
                    title = newTitle.ifBlank { if (isGu) "નામ વગરની નોટ" else "Untitled note" },
                    openImmediately = true
                )
            }
        )
    }

    if (showPasteDialog) {
        PasteTextSourceDialog(
            initialBody = pasteDialogPrefillBody,
            isGu = isGu,
            accent = accent,
            onDismiss = { showPasteDialog = false },
            onVoiceInput = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isGu) "gu-IN" else "en-IN")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, if (isGu) "તમારી નોંધ બોલો..." else "Speak your note...")
                }
                runCatching { voiceSourceLauncher.launch(intent) }.onFailure {
                    Toast.makeText(
                        context,
                        if (isGu) "વૉઇસ ઇનપુટ ઉપલબ્ધ નથી." else "Voice input unavailable.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onAdd = { t, body ->
                showPasteDialog = false
                pasteDialogPrefillBody = ""
                viewModel.addTextOrVoiceSource(notebook.id, t, body, NotebookSourceType.PASTED_TEXT, language)
            }
        )
    }

    if (showWebDialog) {
        WebLinkSourceDialog(
            isGu = isGu,
            onDismiss = { showWebDialog = false },
            onAdd = { url ->
                showWebDialog = false
                viewModel.addWebOrYouTubeSource(notebook.id, url, language)
            }
        )
    }

    if (showPlayBooksDialog) {
        PlayBooksSourceDialog(
            isGu = isGu,
            onDismiss = { showPlayBooksDialog = false },
            onAdd = { bookTitle, authorOrLink, notes ->
                showPlayBooksDialog = false
                val fullContent = buildString {
                    appendLine("Book: $bookTitle")
                    if (authorOrLink.isNotBlank()) appendLine("Reference: $authorOrLink")
                    appendLine()
                    append(notes.trim())
                }.trim()
                viewModel.addCustomTypedSource(
                    notebookId = notebook.id,
                    title = bookTitle,
                    contentText = fullContent,
                    type = NotebookSourceType.PLAY_BOOK,
                    uriOrUrl = authorOrLink,
                    language = language
                )
            }
        )
    }

    if (showTextbooksDialog) {
        TextbookSourceDialog(
            isGu = isGu,
            onDismiss = { showTextbooksDialog = false },
            onPickTextbookPdf = {
                showTextbooksDialog = false
                pdfPicker.launch(supportedFileMimeTypes)
            },
            onScanPageCamera = {
                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                    PackageManager.PERMISSION_GRANTED
                if (granted) {
                    val uri = NavinAiMediaHelpers.createCameraTempUri(context)
                    pendingCameraUri = uri
                    cameraLauncher.launch(uri)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            },
            onScanPagePhoto = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onAddManualChapter = { subject, chapterTitle, chapterText ->
                showTextbooksDialog = false
                val combinedTitle = listOf(subject.trim(), chapterTitle.trim())
                    .filter { it.isNotEmpty() }
                    .joinToString(" — ")
                    .ifBlank { if (isGu) "પાઠ્યપુસ્તક પ્રકરણ" else "Textbook Chapter" }
                viewModel.addCustomTypedSource(
                    notebookId = notebook.id,
                    title = combinedTitle,
                    contentText = chapterText,
                    type = NotebookSourceType.TEXTBOOK,
                    language = language
                )
            }
        )
    }

    val driveMatches = driveMatchesState
    if (driveMatches != null) {
        DriveMatchesPickerDialog(
            query = driveMatches.first,
            matches = driveMatches.second,
            isGu = isGu,
            onImportMatch = { src ->
                driveMatchesState = null
                showAddSourcesModal = false
                viewModel.importExistingSourceIntoNotebook(notebook.id, src, language)
            },
            onOpenSystemDrivePicker = {
                drivePicker.launch(arrayOf("*/*"))
            },
            onDismiss = { driveMatchesState = null }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isGu) "નોટબુક કાઢી નાખો?" else "Delete Notebook?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (isGu) "આ નોટબુકના બધા સ્ત્રોતો, ચેટ અને સ્ટુડિયો આઉટપુટ કાયમી કાઢી નાખવામાં આવશે."
                    else "All sources, chat history, and Studio outputs in this notebook will be permanently deleted."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteNotebook(notebook.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB91C1C))
                ) {
                    Text(if (isGu) "કાઢી નાખો" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun SourcesTabContent(
    notebook: SmartNotebook,
    isGu: Boolean,
    busy: Boolean,
    dark: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    researchQuery: String,
    onResearchQueryChange: (String) -> Unit,
    searchScope: SourceSearchScope,
    onSearchScopeChange: (SourceSearchScope) -> Unit,
    researchMode: ResearchMode,
    onResearchModeChange: (ResearchMode) -> Unit,
    onSubmitResearch: () -> Unit,
    onOpenAddSourcesModal: () -> Unit,
    onOpenCreateNote: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSummarizeSource: (String) -> Unit,
    onChecklistSummarySource: (String) -> Unit,
    onOpenWorkbench: (String) -> Unit = {},
    onDeleteSource: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("sources_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Two Side-by-Side Rounded Pill Buttons: + Add sources & + Create note
        item(key = "sources_top_actions") {
            SourcesTopActionButtonsRow(
                isGu = isGu,
                dark = dark,
                accent = accent,
                borderCol = borderCol,
                cardBg = cardBg,
                onAddSourcesClick = onOpenAddSourcesModal,
                onCreateNoteClick = onOpenCreateNote
            )
        }

        // 2. Smart Web / Drive Search Bar with Dual Dropdowns
        item(key = "sources_research_search") {
            SmartNotebookResearchSearchBox(
                query = researchQuery,
                onQueryChange = onResearchQueryChange,
                searchScope = searchScope,
                onSearchScopeChange = onSearchScopeChange,
                researchMode = researchMode,
                onResearchModeChange = onResearchModeChange,
                isGu = isGu,
                busy = busy,
                dark = dark,
                cardBg = cardBg,
                borderCol = borderCol,
                accent = accent,
                titleCol = titleCol,
                mutedCol = mutedCol,
                tagPrefix = "tab",
                onSubmit = onSubmitResearch
            )
        }

        // 3. Empty State OR Active Source List
        if (notebook.sources.isEmpty()) {
            item(key = "sources_empty_state") {
                SourcesEmptyStateCard(
                    isGu = isGu,
                    dark = dark,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    mutedCol = mutedCol,
                    onAddSourceClick = onOpenAddSourcesModal
                )
            }
        } else {
            item(key = "sources_active_header") {
                val activeCount = notebook.sources.count { it.selected }
                Text(
                    text = if (isGu) {
                        "તમારા સોર્સ ($activeCount / ${notebook.sources.size} સક્રિય)"
                    } else {
                        "Your Sources ($activeCount / ${notebook.sources.size} active)"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleCol
                )
            }
            items(notebook.sources, key = { it.id }) { src ->
                SourceItemCard(
                    source = src,
                    isGu = isGu,
                    busy = busy,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    mutedCol = mutedCol,
                    onToggleSelect = { onToggleSelect(src.id) },
                    onSummarize = { onSummarizeSource(src.id) },
                    onChecklistSummary = { onChecklistSummarySource(src.id) },
                    onOpenWorkbench = { onOpenWorkbench(src.id) },
                    onDelete = { onDeleteSource(src.id) }
                )
            }
        }
    }
}

@Composable
private fun SourceItemCard(
    source: NotebookSource,
    isGu: Boolean,
    busy: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    onToggleSelect: () -> Unit,
    onSummarize: () -> Unit,
    onChecklistSummary: () -> Unit,
    onOpenWorkbench: () -> Unit = {},
    onDelete: () -> Unit
) {
    val dark = isSystemInDarkTheme()
    val previewMarkdown = remember(source.summary, source.contentText) {
        source.summary.ifBlank { source.contentText.trim().take(240) }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = cardBg,
        border = BorderStroke(1.dp, if (source.selected) accent.copy(alpha = 0.45f) else borderCol)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = source.selected,
                    onCheckedChange = { onToggleSelect() },
                    colors = CheckboxDefaults.colors(checkedColor = RoyalSageGreen)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${source.type.emoji} ${source.title}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = titleCol,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${if (isGu) source.type.guLabel else source.type.enLabel} • ${source.contentText.length} chars",
                        fontSize = 11.5.sp,
                        color = mutedCol,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onSummarize, enabled = !busy) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = if (isGu) "AI સારાંશ" else "AI Summary",
                        tint = WorkspaceGold
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = if (isGu) "કાઢી નાખો" else "Delete",
                        tint = mutedCol
                    )
                }
            }
            if (previewMarkdown.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                SmartNotebookCompactRichText(
                    markdown = previewMarkdown,
                    baseColor = mutedCol,
                    boldColor = titleCol,
                    accentColor = accent,
                    isDark = dark,
                    modifier = Modifier.padding(start = 10.dp, end = 6.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = !busy, onClick = onChecklistSummary)
                        .testTag("source_checklist_btn_${source.id}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (dark) Color(0xFF1F2D26) else WorkspaceSoftSage,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FactCheck,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (isGu) "ચેકલિસ્ટ / સારાંશ બનાવો" else "Checklist / Summary",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenWorkbench)
                        .testTag("source_workbench_btn_${source.id}"),
                    shape = RoundedCornerShape(10.dp),
                    color = if (dark) Color(0xFF282215) else Color(0xFFFFF8E8),
                    border = BorderStroke(1.dp, WorkspaceGold.copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isGu) "🌐 વર્કબેન્ચ / ભાષાંતર" else "🌐 Workbench",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dark) Color(0xFFF3D590) else Color(0xFF7B5B17),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartNotebookCompactRichText(
    markdown: String,
    baseColor: Color,
    boldColor: Color,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseEditorialMarkdown(markdown).take(6) }
    val codeBg = if (isDark) Color(0xFF233029) else Color(0xFFEFECE4)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is EditorialMarkdownBlock.Heading -> {
                    Text(
                        text = buildEditorialInlineText(
                            raw = block.text,
                            baseColor = boldColor,
                            boldColor = boldColor,
                            accentColor = accentColor,
                            codeBgColor = codeBg,
                            latinFontFamily = InterFontFamily,
                            preserveHeadingFont = false,
                            highlightNames = emptySet(),
                            defaultWeight = FontWeight.Bold
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = boldColor,
                        lineHeight = 19.sp
                    )
                }
                is EditorialMarkdownBlock.BulletItem -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = if (block.depth > 0) "○ " else "• ",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = buildEditorialInlineText(
                                raw = block.text,
                                baseColor = baseColor,
                                boldColor = boldColor,
                                accentColor = accentColor,
                                codeBgColor = codeBg,
                                latinFontFamily = InterFontFamily,
                                preserveHeadingFont = false,
                                highlightNames = emptySet()
                            ),
                            style = TextStyle(
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            ),
                            color = baseColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is EditorialMarkdownBlock.NumberedItem -> {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "${block.marker} ",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        Text(
                            text = buildEditorialInlineText(
                                raw = block.text,
                                baseColor = baseColor,
                                boldColor = boldColor,
                                accentColor = accentColor,
                                codeBgColor = codeBg,
                                latinFontFamily = InterFontFamily,
                                preserveHeadingFont = false,
                                highlightNames = emptySet()
                            ),
                            style = TextStyle(
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            ),
                            color = baseColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is EditorialMarkdownBlock.Quote -> {
                    Text(
                        text = buildEditorialInlineText(
                            raw = block.text,
                            baseColor = baseColor,
                            boldColor = boldColor,
                            accentColor = accentColor,
                            codeBgColor = codeBg,
                            latinFontFamily = InterFontFamily,
                            preserveHeadingFont = false,
                            highlightNames = emptySet()
                        ),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                        color = baseColor
                    )
                }
                is EditorialMarkdownBlock.Paragraph -> {
                    Text(
                        text = buildEditorialInlineText(
                            raw = block.text,
                            baseColor = baseColor,
                            boldColor = boldColor,
                            accentColor = accentColor,
                            codeBgColor = codeBg,
                            latinFontFamily = InterFontFamily,
                            preserveHeadingFont = false,
                            highlightNames = emptySet()
                        ),
                        style = TextStyle(
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = baseColor,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                is EditorialMarkdownBlock.Table, EditorialMarkdownBlock.Divider -> Unit
            }
        }
    }
}

@Composable
private fun ChatTabContent(
    notebook: SmartNotebook,
    isGu: Boolean,
    busy: Boolean,
    streamingReply: String,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    onEditTitle: () -> Unit,
    onRefreshOverview: () -> Unit,
    onSendQuestion: (String, ChatResponseStyle, ChatResponseLength) -> Unit,
    onPinNote: (title: String, body: String) -> Unit,
    onSummaryFeedback: (Int) -> Unit,
    onMessageFeedback: (messageId: String, rating: Int) -> Unit,
    onSwitchToSources: () -> Unit
) {
    val context = LocalContext.current
    val dark = isSystemInDarkTheme()
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var inputText by rememberSaveable(notebook.id) { mutableStateOf("") }
    var showStyleDialog by remember { mutableStateOf(false) }
    var selectedStyle by rememberSaveable(notebook.id) { mutableStateOf(ChatResponseStyle.BALANCED) }
    var selectedLength by rememberSaveable(notebook.id) { mutableStateOf(ChatResponseLength.NORMAL) }

    val activeSourceCount = remember(notebook.sources) { notebook.sources.count { it.selected } }
    val metaLine = remember(activeSourceCount, notebook.updatedAtMillis, isGu) {
        SmartNotebookHelper.formatNotebookMetaLine(activeSourceCount, notebook.updatedAtMillis, isGu)
    }

    val voiceQueryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                onSendQuestion(spoken, selectedStyle, selectedLength)
            }
        }
    }

    fun copyToClipboard(text: String) {
        clipboard.setText(androidx.compose.ui.text.AnnotatedString(text))
        Toast.makeText(
            context,
            if (isGu) "કોપી થઈ ગયું ✓" else "Copied to clipboard ✓",
            Toast.LENGTH_SHORT
        ).show()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("chat_lazy_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Editable Notebook Header + Metadata Subtitle + AI Source Summary Card
            item(key = "chat_summary_header") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_source_summary_card"),
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (dark) Color(0xFF1F2D26) else WorkspaceSoftSage),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = notebook.emoji, fontSize = 20.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onEditTitle)
                                    .padding(vertical = 2.dp)
                                    .testTag("chat_header_title_block")
                            ) {
                                Text(
                                    text = notebook.title.ifBlank {
                                        if (isGu) "નામ વગરની નોટ..." else "Untitled note..."
                                    },
                                    fontFamily = NavinAiGujaratiSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.5.sp,
                                    color = titleCol,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = metaLine,
                                    fontSize = 12.sp,
                                    color = accent,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("chat_header_meta_subtitle")
                                )
                            }
                            if (activeSourceCount > 0) {
                                IconButton(
                                    onClick = onRefreshOverview,
                                    modifier = Modifier.testTag("chat_refresh_summary_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = if (isGu) "સારાંશ રિફ્રેશ કરો" else "Refresh summary",
                                        tint = accent
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        if (notebook.sources.isEmpty()) {
                            Text(
                                text = if (isGu) {
                                    "તમારા દસ્તાવેજોમાંથી સચોટ જવાબો મેળવવા માટે પહેલાં 'સોર્સ' ટૅબમાં ઓછામાં ઓછો એક સ્ત્રોત ઉમેરો."
                                } else {
                                    "Add at least one source in the Sources tab to get an automatic AI summary and grounded answers."
                                },
                                fontSize = 13.sp,
                                color = mutedCol,
                                lineHeight = 19.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onSwitchToSources,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text(if (isGu) "+ સોર્સ ઉમેરો" else "+ Add Sources")
                            }
                        } else {
                            val overviewMd = remember(notebook.autoSummary, notebook.sources, isGu) {
                                notebook.autoSummary.ifBlank {
                                    SmartNotebookHelper.buildFallbackSourceSummary(notebook.sources, isGu)
                                }
                            }
                            NavinAiEditorialDocument(
                                markdown = overviewMd,
                                isDark = dark
                            )

                            Spacer(Modifier.height(4.dp))
                            ChatResponseActionsRow(
                                isGu = isGu,
                                feedback = notebook.summaryFeedback,
                                accent = accent,
                                mutedCol = mutedCol,
                                tagPrefix = "summary",
                                onPinToNote = {
                                    onPinNote(
                                        if (isGu) "સારાંશ નોટ" else "Summary Note",
                                        overviewMd
                                    )
                                },
                                onCopy = { copyToClipboard(overviewMd) },
                                onThumbsUp = { onSummaryFeedback(1) },
                                onThumbsDown = { onSummaryFeedback(-1) }
                            )

                            val suggestions = notebook.suggestedQuestions.ifEmpty {
                                if (isGu) {
                                    listOf(
                                        "આ સ્ત્રોતના મુખ્ય મુદ્દાઓ શું છે?",
                                        "પરીક્ષા માટે અગત્યના પ્રશ્નો તૈયાર કરો",
                                        "સરળ ભાષામાં ટૂંકો સારાંશ આપો"
                                    )
                                } else {
                                    listOf(
                                        "What are the key points from these sources?",
                                        "List important exam questions from this material",
                                        "Give me a simple executive summary"
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                suggestions.take(3).forEach { q ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !busy) { onSendQuestion(q, selectedStyle, selectedLength) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (dark) Color(0xFF1F2D26) else WorkspaceSoftSage,
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            NavinAiBanyanEmblem(
                                                size = 20.dp,
                                                contentDescriptionText = null,
                                                isDark = dark
                                            )
                                            Text(
                                                text = q,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = accent,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Chat Messages with 4 action buttons on AI replies
            items(notebook.chatMessages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    isGu = isGu,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    mutedCol = mutedCol,
                    onPinToNote = {
                        onPinNote(
                            if (isGu) "AI જવાબ નોટ" else "AI Answer Note",
                            msg.text
                        )
                    },
                    onCopy = { copyToClipboard(msg.text) },
                    onThumbsUp = { onMessageFeedback(msg.id, 1) },
                    onThumbsDown = { onMessageFeedback(msg.id, -1) }
                )
            }

            if (streamingReply.isNotBlank()) {
                item {
                    ChatMessageBubble(
                        message = NotebookChatMessage(
                            id = "streaming",
                            fromUser = false,
                            text = streamingReply
                        ),
                        isGu = isGu,
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        titleCol = titleCol,
                        mutedCol = mutedCol,
                        showActions = false,
                        onPinToNote = {},
                        onCopy = {},
                        onThumbsUp = {},
                        onThumbsDown = {}
                    )
                }
            }
        }

        // Rounded Floating Bottom Input Bar + Disclaimer
        ChatFloatingInputBar(
            inputText = inputText,
            onInputChange = { inputText = it },
            activeSourceCount = activeSourceCount,
            isGu = isGu,
            busy = busy,
            dark = dark,
            cardBg = cardBg,
            borderCol = borderCol,
            accent = accent,
            titleCol = titleCol,
            mutedCol = mutedCol,
            onOpenSettings = { showStyleDialog = true },
            onSourcesPillClick = onSwitchToSources,
            onSend = {
                val q = inputText.trim()
                if (q.isNotEmpty()) {
                    inputText = ""
                    onSendQuestion(q, selectedStyle, selectedLength)
                }
            }
        )
    }

    if (showStyleDialog) {
        ChatStyleSettingsDialog(
            isGu = isGu,
            selectedStyle = selectedStyle,
            selectedLength = selectedLength,
            onSelectStyle = { selectedStyle = it },
            onSelectLength = { selectedLength = it },
            onStartVoiceInput = {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isGu) "gu-IN" else "en-IN")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, if (isGu) "તમારો પ્રશ્ન બોલો..." else "Ask your question...")
                }
                runCatching { voiceQueryLauncher.launch(intent) }.onFailure {
                    Toast.makeText(
                        context,
                        if (isGu) "વૉઇસ ઇનપુટ ઉપલબ્ધ નથી." else "Voice input unavailable.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onDismiss = { showStyleDialog = false }
        )
    }
}

@Composable
private fun ChatMessageBubble(
    message: NotebookChatMessage,
    isGu: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    showActions: Boolean = true,
    onPinToNote: () -> Unit,
    onCopy: () -> Unit,
    onThumbsUp: () -> Unit,
    onThumbsDown: () -> Unit
) {
    val dark = isSystemInDarkTheme()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 360.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.fromUser) 16.dp else 4.dp,
                bottomEnd = if (message.fromUser) 4.dp else 16.dp
            ),
            color = if (message.fromUser) RoyalSageGreen else cardBg,
            border = if (message.fromUser) null else BorderStroke(1.dp, borderCol)
        ) {
            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = if (message.fromUser) 12.dp else 4.dp)) {
                if (message.fromUser) {
                    Text(
                        text = message.text,
                        fontSize = 13.5.sp,
                        color = Color.White,
                        lineHeight = 20.sp
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NavinAiBanyanEmblem(
                            size = 24.dp,
                            contentDescriptionText = "Navin AI",
                            isDark = dark
                        )
                        Text(
                            text = "Navin AI",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    NavinAiEditorialDocument(
                        markdown = message.text,
                        isDark = dark
                    )
                }
                if (!message.fromUser && message.citedSourceTitles.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        message.citedSourceTitles.forEach { cite ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (dark) Color(0xFF1F2D26) else WorkspaceSoftSage,
                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "📚 $cite",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
                if (!message.fromUser && showActions) {
                    Spacer(Modifier.height(2.dp))
                    ChatResponseActionsRow(
                        isGu = isGu,
                        feedback = message.feedback,
                        accent = accent,
                        mutedCol = mutedCol,
                        tagPrefix = "msg_${message.id}",
                        onPinToNote = onPinToNote,
                        onCopy = onCopy,
                        onThumbsUp = onThumbsUp,
                        onThumbsDown = onThumbsDown
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioTabContent(
    notebook: SmartNotebook,
    isGu: Boolean,
    busy: Boolean,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    onSelectAudioLanguage: (String) -> Unit,
    onTryImmersiveAudio: () -> Unit,
    onDismissImmersivePromo: () -> Unit,
    onGenerateTool: (StudioToolType) -> Unit,
    onOpenOutput: (StudioOutput) -> Unit,
    onShareOutput: (StudioOutput) -> Unit,
    onDeleteOutput: (StudioOutput) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = isSystemInDarkTheme()
    val language = if (isGu) AppLanguage.GUJARATI else AppLanguage.ENGLISH
    val tools = remember {
        listOf(
            StudioToolType.AUDIO, StudioToolType.SLIDE_DECK,
            StudioToolType.VIDEO, StudioToolType.MIND_MAP,
            StudioToolType.REPORTS, StudioToolType.FLASHCARDS,
            StudioToolType.QUIZ, StudioToolType.INFOGRAPHIC,
            StudioToolType.SITES, StudioToolType.COMICS
        )
    }
    val rows = remember(tools) { tools.chunked(2) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studio_lazy_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Audio Overview Languages Banner
        item(key = "studio_lang_banner") {
            StudioAudioLanguagesBanner(
                selectedLanguage = notebook.preferredAudioLanguage,
                isGu = isGu,
                dark = dark,
                accent = accent,
                titleCol = titleCol,
                onSelectLanguage = onSelectAudioLanguage
            )
        }

        // 2. Dismissable Immersive Audio Promo Banner
        if (!notebook.immersiveAudioPromoDismissed) {
            item(key = "studio_immersive_promo") {
                StudioImmersiveAudioPromoBanner(
                    isGu = isGu,
                    dark = dark,
                    busy = busy,
                    onTryIt = onTryImmersiveAudio,
                    onDismiss = onDismissImmersivePromo
                )
            }
        }

        // 3. 2-Column 10-Tool Studio Action Grid
        items(rows) { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { tool ->
                    StudioToolGridCard(
                        tool = tool,
                        isGu = isGu,
                        dark = dark,
                        busy = busy,
                        cardBg = cardBg,
                        borderCol = borderCol,
                        titleCol = titleCol,
                        mutedCol = mutedCol,
                        modifier = Modifier.weight(1f),
                        onClick = { onGenerateTool(tool) }
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item(key = "studio_saved_header") {
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isGu) {
                    "સાચવેલા સ્ટુડિયો આઉટપુટ (${notebook.studioOutputs.size})"
                } else {
                    "Saved Studio Outputs (${notebook.studioOutputs.size})"
                },
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = titleCol
            )
        }

        // 4. Empty State OR Persisted Outputs
        if (notebook.studioOutputs.isEmpty()) {
            item(key = "studio_empty_state") {
                StudioEmptyOutputState(
                    isGu = isGu,
                    dark = dark,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    mutedCol = mutedCol
                )
            }
        } else {
            items(notebook.studioOutputs, key = { it.id }) { output ->
                val meta = remember(output.sourceCount, output.createdAtMillis, isGu) {
                    SmartNotebookHelper.formatNotebookMetaLine(output.sourceCount, output.createdAtMillis, isGu)
                }
                val categoryLabel = if (isGu) output.toolType.guCategory else output.toolType.enCategory
                val progressPill = remember(output.completedCount, output.totalCount, output.payloadJson, isGu) {
                    SmartNotebookHelper.formatStudioProgressPill(output, isGu)
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenOutput(output) }
                        .testTag("studio_output_${output.id}"),
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (dark) Color(0xFF213028) else WorkspaceSoftSage),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = output.toolType.emoji, fontSize = 19.sp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = output.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleCol,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val toolLabel = if (isGu) output.toolType.guTitle else output.toolType.enTitle
                            Text(
                                text = "$toolLabel • $meta",
                                fontSize = 11.5.sp,
                                color = mutedCol,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (dark) Color(0xFF1F2D26) else WorkspaceSoftSage,
                                    border = BorderStroke(0.7.dp, accent.copy(alpha = 0.28f))
                                ) {
                                    Text(
                                        text = categoryLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accent,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (progressPill != null) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (dark) Color(0xFF332A14) else Color(0xFFFCF4DF),
                                        border = BorderStroke(0.8.dp, WorkspaceGold.copy(alpha = 0.65f))
                                    ) {
                                        Text(
                                            text = progressPill,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (dark) Color(0xFFF3D590) else Color(0xFF8A6512),
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                scope.launch {
                                    when (output.toolType) {
                                        StudioToolType.MIND_MAP -> {
                                            val p = SmartNotebookHelper.parseMindMapPayload(output.payloadJson)
                                            val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderMindMapPng(p) }
                                            val res = withContext(Dispatchers.IO) {
                                                DigitalInvitationGenerator.saveBitmapToGallery(context, bmp, "Bagla_MindMap")
                                            }
                                            Toast.makeText(
                                                context,
                                                if (res.isSuccess) (if (isGu) "માઇન્ડ મેપ ગેલેરીમાં સેવ થયો ✓" else "Saved PNG ✓")
                                                else (if (isGu) "સેવ નિષ્ફળ ગયું." else "Save failed"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        StudioToolType.INFOGRAPHIC -> {
                                            val p = SmartNotebookHelper.parseInfographicPayload(output.payloadJson)
                                            val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderInfographicPng(p) }
                                            val res = withContext(Dispatchers.IO) {
                                                DigitalInvitationGenerator.saveBitmapToGallery(context, bmp, "Bagla_Infographic")
                                            }
                                            Toast.makeText(
                                                context,
                                                if (res.isSuccess) (if (isGu) "ઇન્ફોગ્રાફિક PNG સેવ થયું ✓" else "Saved PNG ✓")
                                                else (if (isGu) "સેવ નિષ્ફળ ગયું." else "Save failed"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        StudioToolType.COMICS -> {
                                            val p = SmartNotebookHelper.parseComicsPayload(output.payloadJson)
                                            val bmp = withContext(Dispatchers.Default) { SmartNotebookExportHelper.renderComicsPng(p) }
                                            val res = withContext(Dispatchers.IO) {
                                                DigitalInvitationGenerator.saveBitmapToGallery(context, bmp, "Bagla_ComicStrip")
                                            }
                                            Toast.makeText(
                                                context,
                                                if (res.isSuccess) (if (isGu) "કોમિક PNG ગેલેરીમાં સેવ થઈ ✓" else "Saved PNG ✓")
                                                else (if (isGu) "સેવ નિષ્ફળ ગયું." else "Save failed"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        StudioToolType.SLIDE_DECK -> {
                                            val p = SmartNotebookHelper.parseSlideDeckPayload(output.payloadJson)
                                            val res = SmartNotebookExportHelper.exportSlideDeckPdf(context, p, language, shareImmediately = true)
                                            if (res.isFailure) {
                                                Toast.makeText(context, if (isGu) "PDF એક્સપોર્ટ નિષ્ફળ ગયું." else "PDF export failed", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        else -> {
                                            val md = if (output.toolType == StudioToolType.REPORTS) {
                                                SmartNotebookHelper.parseReportPayload(output.payloadJson).reportMarkdown
                                            } else {
                                                SmartNotebookHelper.buildStudioShareSummary(output.toolType, output.title, output.payloadJson, isGu)
                                            }
                                            val res = NavinAiPdfExporter.exportAiResponseToPdf(
                                                context = context,
                                                documentTitle = output.title,
                                                markdownText = md,
                                                language = language,
                                                shareImmediately = true
                                            )
                                            if (res.isFailure) {
                                                Toast.makeText(context, if (isGu) "PDF એક્સપોર્ટ નિષ્ફળ ગયું." else "PDF export failed", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.testTag("studio_download_${output.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = if (isGu) "ડાઉનલોડ / એક્સપોર્ટ" else "Download / Export",
                                tint = accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(onClick = { onShareOutput(output) }) {
                            Icon(Icons.Filled.Share, contentDescription = if (isGu) "શેર કરો" else "Share", tint = accent, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = { onDeleteOutput(output) }) {
                            Icon(Icons.Filled.Delete, contentDescription = if (isGu) "કાઢી નાખો" else "Delete", tint = mutedCol, modifier = Modifier.size(19.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameNotebookDialog(
    currentTitle: String,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember { mutableStateOf(currentTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "નોટબુકનું નામ બદલો" else "Rename Notebook", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
            ) {
                Text(if (isGu) "સાચવો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}

@Composable
private fun CreateWorkspaceNoteQuickDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onCreateNotebook: (String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "નવી સ્માર્ટ નોટબુક" else "New Smart Notebook",
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen
            )
        },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                placeholder = { Text(if (isGu) "નામ વગરની નોટ..." else "Untitled note...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("quick_new_notebook_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onCreateNotebook(title) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                modifier = Modifier.testTag("quick_new_notebook_confirm_btn")
            ) {
                Text(if (isGu) "બનાવો" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}

@Composable
private fun PasteTextSourceDialog(
    initialBody: String = "",
    isGu: Boolean,
    accent: Color,
    onDismiss: () -> Unit,
    onVoiceInput: () -> Unit,
    onAdd: (title: String, body: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember(initialBody) { mutableStateOf(initialBody) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "નવી નોટ / લખાણ ઉમેરો" else "Create Note / Copied Text", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ClipboardVoiceNoteHelperRow(
                    isGu = isGu,
                    accent = accent,
                    onPasteText = { clip ->
                        body = if (body.isBlank()) clip else "$body\n$clip"
                    },
                    onVoiceInput = onVoiceInput
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "શીર્ષક" else "Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_note_title_input")
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(if (isGu) "અહીં લખાણ અથવા નોટ લખો..." else "Write note or paste copied text...") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("create_note_body_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, body) },
                enabled = body.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                modifier = Modifier.testTag("create_note_save_btn")
            ) {
                Text(if (isGu) "ઉમેરો" else "Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}

@Composable
private fun WebLinkSourceDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "વેબસાઇટ / YouTube લિંક" else "Website / YouTube Link", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = url,
                onValueChange = { url = it },
                label = { Text("https://...") },
                placeholder = { Text("https://youtube.com/... or https://...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onAdd(url) },
                enabled = url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
            ) {
                Text(if (isGu) "ઉમેરો" else "Fetch & Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "રદ કરો" else "Cancel") }
        }
    )
}

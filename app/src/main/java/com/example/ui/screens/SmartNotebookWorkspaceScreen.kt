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
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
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
import com.example.data.NotebookChatMessage
import com.example.data.NotebookSource
import com.example.data.NotebookSourceType
import com.example.data.SmartNotebook
import com.example.data.StudioOutput
import com.example.data.StudioToolType
import com.example.domain.ContactAndExportHelpers
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.NavinAiMediaHelpers
import com.example.domain.NavinAiPdfExporter
import com.example.domain.SmartNotebookExportHelper
import com.example.domain.SmartNotebookHelper
import com.example.ui.components.EditorialMarkdownBlock
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiEditorialDocument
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
    var showPasteDialog by remember { mutableStateOf(false) }
    var showWebDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-storage-permission launchers
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.addPdfOrPhotoSource(context, notebook.id, uri, isPdf = true, language = language)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.addPdfOrPhotoSource(context, notebook.id, uri, isPdf = false, language = language)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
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
                            .padding(vertical = 4.dp, horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = notebook.emoji, fontSize = 18.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = notebook.title,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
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
                                leadingIcon = { Icon(Icons.Filled.FactCheck, contentDescription = null, tint = accent) },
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
                val tabs = listOf(
                    if (isGu) "Sources (${notebook.sources.size})" else "Sources (${notebook.sources.size})",
                    "Chat",
                    "Studio"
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
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol,
                    mutedCol = mutedCol,
                    onPickPdf = { pdfPicker.launch(arrayOf("application/pdf", "text/plain")) },
                    onPickPhoto = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onCaptureCamera = {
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
                    onAddWebLink = { showWebDialog = true },
                    onRecordVoice = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isGu) "gu-IN" else "en-IN")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, if (isGu) "તમારી નોંધ બોલો..." else "Speak your note...")
                        }
                        runCatching { voiceSourceLauncher.launch(intent) }
                    },
                    onPasteText = { showPasteDialog = true },
                    onToggleSelect = { srcId -> viewModel.toggleSourceSelected(notebook.id, srcId) },
                    onSummarizeSource = { srcId -> viewModel.summarizeSingleSource(notebook.id, srcId, language) },
                    onChecklistSummarySource = { srcId -> viewModel.generateSourceChecklistSummary(notebook.id, srcId, language) },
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
                    onRefreshOverview = { viewModel.refreshNotebookOverview(notebook.id, language) },
                    onSendQuestion = { q -> viewModel.askGroundedQuestion(notebook.id, q, language) },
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
                    onGenerateTool = { tool -> viewModel.generateStudioTool(notebook.id, tool, language) },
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

    if (showPasteDialog) {
        PasteTextSourceDialog(
            isGu = isGu,
            onDismiss = { showPasteDialog = false },
            onAdd = { t, body ->
                showPasteDialog = false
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
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color,
    mutedCol: Color,
    onPickPdf: () -> Unit,
    onPickPhoto: () -> Unit,
    onCaptureCamera: () -> Unit,
    onAddWebLink: () -> Unit,
    onRecordVoice: () -> Unit,
    onPasteText: () -> Unit,
    onToggleSelect: (String) -> Unit,
    onSummarizeSource: (String) -> Unit,
    onChecklistSummarySource: (String) -> Unit,
    onDeleteSource: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = if (isGu) "નવો સ્ત્રોત ઉમેરો" else "Add a Source",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SourceActionChip(
                        icon = Icons.Filled.PictureAsPdf,
                        label = if (isGu) "PDF અપલોડ" else "PDF Upload",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        modifier = Modifier.weight(1f).testTag("add_source_pdf_btn"),
                        onClick = onPickPdf
                    )
                    SourceActionChip(
                        icon = Icons.Filled.PhotoLibrary,
                        label = if (isGu) "ફોટો OCR" else "Photo OCR",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        modifier = Modifier.weight(1f).testTag("add_source_photo_btn"),
                        onClick = onPickPhoto
                    )
                    SourceActionChip(
                        icon = Icons.Filled.CameraAlt,
                        label = if (isGu) "કેમેરા સ્કેન" else "Camera",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        modifier = Modifier.weight(1f).testTag("add_source_camera_btn"),
                        onClick = onCaptureCamera
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SourceActionChip(
                        icon = Icons.Filled.Language,
                        label = if (isGu) "વેબ / YouTube" else "Web / YT",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        modifier = Modifier.weight(1f).testTag("add_source_web_btn"),
                        onClick = onAddWebLink
                    )
                    SourceActionChip(
                        icon = Icons.Filled.Mic,
                        label = if (isGu) "વૉઇસ નોટ" else "Voice",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        modifier = Modifier.weight(1f).testTag("add_source_voice_btn"),
                        onClick = onRecordVoice
                    )
                    SourceActionChip(
                        icon = Icons.AutoMirrored.Filled.NoteAdd,
                        label = if (isGu) "લખાણ પેસ્ટ" else "Paste Text",
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        modifier = Modifier.weight(1f).testTag("add_source_text_btn"),
                        onClick = onPasteText
                    )
                }
            }
        }

        item {
            val activeCount = notebook.sources.count { it.selected }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (isGu) {
                    "તમારા સ્ત્રોતો ($activeCount / ${notebook.sources.size} સક્રિય)"
                } else {
                    "Your Sources ($activeCount / ${notebook.sources.size} active)"
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = titleCol
            )
        }

        if (notebook.sources.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = accent, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isGu) "હજી કોઈ સ્ત્રોત ઉમેરાયો નથી" else "No sources added yet",
                            fontWeight = FontWeight.Bold,
                            color = titleCol,
                            fontSize = 14.5.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (isGu) {
                                "ઉપરના બટનોથી PDF, પુસ્તકનો ફોટો, વેબ લિંક, વૉઇસ કે લખાણ ઉમેરો."
                            } else {
                                "Add a PDF, photo scan, web/YouTube link, voice note, or pasted text above."
                            },
                            fontSize = 12.5.sp,
                            color = mutedCol
                        )
                    }
                }
            }
        } else {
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
                    onDelete = { onDeleteSource(src.id) }
                )
            }
        }
    }
}

@Composable
private fun SourceActionChip(
    icon: ImageVector,
    label: String,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderCol)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
                    .padding(start = 10.dp),
                horizontalArrangement = Arrangement.Start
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
                            imageVector = Icons.Filled.FactCheck,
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
    onRefreshOverview: () -> Unit,
    onSendQuestion: (String) -> Unit,
    onSwitchToSources: () -> Unit
) {
    val context = LocalContext.current
    var inputText by rememberSaveable(notebook.id) { mutableStateOf("") }

    val voiceQueryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                onSendQuestion(spoken)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Notebook Header Overview Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(WorkspaceSoftSage),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = notebook.emoji, fontSize = 20.sp)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = notebook.title,
                                    fontFamily = NavinAiGujaratiSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = titleCol
                                )
                                Text(
                                    text = if (isGu) {
                                        "${notebook.sources.count { it.selected }} સક્રિય સ્ત્રોત"
                                    } else {
                                        "${notebook.sources.count { it.selected }} active sources"
                                    },
                                    fontSize = 12.sp,
                                    color = accent
                                )
                            }
                            if (notebook.sources.any { it.selected }) {
                                IconButton(onClick = onRefreshOverview) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = if (isGu) "સારાંશ રિફ્રેશ કરો" else "Refresh summary",
                                        tint = accent
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        val dark = isSystemInDarkTheme()
                        if (notebook.sources.isEmpty()) {
                            Text(
                                text = if (isGu) {
                                    "તમારા દસ્તાવેજોમાંથી સચોટ જવાબો મેળવવા માટે પહેલાં 'Sources' ટૅબમાં ઓછામાં ઓછો એક સ્ત્રોત ઉમેરો."
                                } else {
                                    "Add at least one source in the Sources tab to get grounded answers with citations."
                                },
                                fontSize = 13.sp,
                                color = mutedCol,
                                lineHeight = 19.sp
                            )
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = onSwitchToSources,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(if (isGu) "+ સ્ત્રોત ઉમેરો" else "+ Add Sources")
                            }
                        } else {
                            val overviewMd = notebook.autoSummary.ifBlank {
                                if (isGu) "તમારા સ્ત્રોતો તૈયાર છે. નીચે કોઈપણ પ્રશ્ન પૂછો અથવા સારાંશ રિફ્રેશ કરો."
                                else "Your sources are ready. Ask any question below or refresh the overview."
                            }
                            NavinAiEditorialDocument(
                                markdown = overviewMd,
                                isDark = dark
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
                            Spacer(Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                suggestions.take(3).forEach { q ->
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !busy) { onSendQuestion(q) },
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

            // Chat Messages
            items(notebook.chatMessages, key = { it.id }) { msg ->
                ChatMessageBubble(
                    message = msg,
                    cardBg = cardBg,
                    borderCol = borderCol,
                    accent = accent,
                    titleCol = titleCol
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
                        cardBg = cardBg,
                        borderCol = borderCol,
                        accent = accent,
                        titleCol = titleCol
                    )
                }
            }
        }

        // Bottom "Ask or create..." Bar + Live Voice
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            shape = RoundedCornerShape(16.dp),
            color = cardBg,
            border = BorderStroke(1.dp, borderCol),
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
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
                    modifier = Modifier.testTag("notebook_chat_voice_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = if (isGu) "લાઇવ વૉઇસ" else "Live Voice",
                        tint = accent
                    )
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("notebook_chat_input"),
                    placeholder = {
                        Text(
                            text = if (isGu) "પ્રશ્ન પૂછો અથવા કંઈક બનાવો..." else "Ask or create...",
                            fontSize = 13.5.sp
                        )
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(Modifier.width(6.dp))

                IconButton(
                    onClick = {
                        val q = inputText.trim()
                        if (q.isNotEmpty()) {
                            inputText = ""
                            onSendQuestion(q)
                        }
                    },
                    enabled = !busy && inputText.isNotBlank(),
                    modifier = Modifier.testTag("notebook_chat_send_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (!busy && inputText.isNotBlank()) RoyalSageGreen else WorkspaceSoftSage),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = if (isGu) "મોકલો" else "Send",
                            tint = if (!busy && inputText.isNotBlank()) Color.White else accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: NotebookChatMessage,
    cardBg: Color,
    borderCol: Color,
    accent: Color,
    titleCol: Color
) {
    val dark = isSystemInDarkTheme()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 350.dp),
            shape = RoundedCornerShape(
                topStart = 14.dp,
                topEnd = 14.dp,
                bottomStart = if (message.fromUser) 14.dp else 4.dp,
                bottomEnd = if (message.fromUser) 4.dp else 14.dp
            ),
            color = if (message.fromUser) RoyalSageGreen else cardBg,
            border = if (message.fromUser) null else BorderStroke(1.dp, borderCol)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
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
    onGenerateTool: (StudioToolType) -> Unit,
    onOpenOutput: (StudioOutput) -> Unit,
    onShareOutput: (StudioOutput) -> Unit,
    onDeleteOutput: (StudioOutput) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dark = isSystemInDarkTheme()
    val language = if (isGu) AppLanguage.GUJARATI else AppLanguage.ENGLISH
    val tools = StudioToolType.entries
    val rows = remember { tools.chunked(2) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = if (isGu) "AI સ્ટુડિયો જનરેટર્સ (9 ટૂલ્સ)" else "AI Studio Generators (9 Tools)",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (isGu) {
                    "તમારા પસંદ કરેલા સ્ત્રોતોમાંથી કોઈપણ સ્ટુડિયો આઉટપુટ એક ટૅપમાં બનાવો"
                } else {
                    "Generate rich study formats from your selected sources in one tap"
                },
                fontSize = 12.sp,
                color = mutedCol
            )
        }

        items(rows) { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { tool ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !busy) { onGenerateTool(tool) }
                            .testTag("studio_tool_${tool.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(WorkspaceSoftSage),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = tool.emoji, fontSize = 18.sp)
                                }
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = WorkspaceGold,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (isGu) tool.guTitle else tool.enTitle,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleCol,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGu) tool.guSubtitle else tool.enSubtitle,
                                fontSize = 11.5.sp,
                                color = mutedCol,
                                lineHeight = 15.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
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

        if (notebook.studioOutputs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderCol)
                ) {
                    Text(
                        text = if (isGu) {
                            "ઉપરના કોઈપણ ટૂલ (Audio, Mind Map, Quiz, Slide Deck...) પર ટૅપ કરો — બનેલા આઉટપુટ અહીં સાચવાશે."
                        } else {
                            "Tap any Studio generator above — your generated study outputs will be saved here."
                        },
                        fontSize = 12.5.sp,
                        color = mutedCol,
                        modifier = Modifier.padding(14.dp)
                    )
                }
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
private fun PasteTextSourceDialog(
    isGu: Boolean,
    onDismiss: () -> Unit,
    onAdd: (title: String, body: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "લખાણ / નોંધ ઉમેરો" else "Paste Text Source", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "શીર્ષક" else "Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(if (isGu) "અહીં લખાણ પેસ્ટ કરો..." else "Paste notes or article text...") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(title, body) },
                enabled = body.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen)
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

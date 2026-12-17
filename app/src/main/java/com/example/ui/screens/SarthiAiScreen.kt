package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.LocalEcosystemStore
import com.example.data.SmartNote
import com.example.domain.ContactAndExportHelpers
import com.example.domain.GmailAssistantClient
import com.example.domain.NavinAiAssistMode
import com.example.domain.NavinAiMediaHelpers
import com.example.domain.NavinAiPdfExporter
import com.example.domain.NavinVoiceConversationBridge
import com.example.domain.PendingAiAttachment
import com.example.domain.PersonalAssistantHelpers
import com.example.domain.SarthiTextSanitizer
import com.example.ui.components.AiApiKeySetupDialog
import com.example.ui.components.NavinAiAttachmentSheet
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiBotanicalWatermarkCanvas
import com.example.ui.components.NavinAiEditorialDocument
import com.example.ui.components.NavinAiEmerald
import com.example.ui.components.NavinAiEmeraldLight
import com.example.ui.components.NavinAiGeneratedImageCard
import com.example.ui.components.NavinAiPdfExportBanner
import com.example.ui.components.NavinAiPendingAttachmentStrip
import com.example.ui.components.NavinAiUserAttachmentPreview
import com.example.ui.components.NavinDarkCanvasTop
import com.example.ui.components.NavinDarkChipBorder
import com.example.ui.components.NavinEditorialBodyInk
import com.example.ui.components.NavinEditorialCharcoal
import com.example.ui.components.NavinEditorialCream
import com.example.ui.components.NavinEditorialCreamElevated
import com.example.ui.components.NavinEditorialDivider
import com.example.ui.components.NavinEditorialDividerDark
import com.example.ui.components.NavinEditorialMutedInk
import com.example.ui.components.NavinEditorialTableBorder
import com.example.ui.components.NavinEditorialTableBorderDark
import com.example.ui.components.NavinEditorialTableHeaderBg
import com.example.ui.components.NavinEditorialTableHeaderBgDark
import com.example.ui.components.LiveVoiceLanguage
import com.example.ui.components.LiveVoiceStage
import com.example.ui.components.NavinLiveVoicePanel
import com.example.ui.components.SarthiBusinessResultCard
import com.example.ui.components.SarthiDraftShareBar
import com.example.ui.components.SarthiMemberResultCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.LoraSerifFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NavinEditorialHeadingFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.ui.theme.navinEditorialUiFontFamily
import com.example.viewmodel.AiAgentViewModel
import com.example.viewmodel.AiChatMessage
import com.example.viewmodel.AiChatSession
import com.example.viewmodel.SarthiAiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Editorial / Notion-style Navin AI Screen for BAGLA PARIVAR:
 * - Warm cream paper background (#F7F5EE) paired with forest green primary accent (#1E7E3E).
 * - Typography: Noto Serif Gujarati (headings, titles, AI section headers) + Noto Sans Gujarati
 *   paired with Inter (body text, lists, tables, UI labels) at generous 1.7x line-height.
 * - Full-width document canvas for AI responses (no cramped chat bubbles) with H2 charcoal (#1F2937),
 *   H3 terracotta (#B84A27), solid/hollow multi-level bullets, scrollable beige tables (#EFECE4),
 *   and crisp 1.dp dividers (#E5E2D9).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SarthiAiScreen(
    aiViewModel: SarthiAiViewModel,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    events: List<FamilyEvent>,
    language: AppLanguage,
    businesses: List<FamilyBusiness> = emptyList(),
    communityRecords: List<CommunityRecord> = emptyList(),
    onOpenMember: (FamilyMember) -> Unit = {},
    onOpenInTree: (FamilyMember) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onInputFocusChanged: (Boolean) -> Unit = {},
    onOpenMusicStudio: () -> Unit = {},
    initialDraftPrompt: String? = null,
    onConsumeInitialDraftPrompt: () -> Unit = {},
    agentViewModel: AiAgentViewModel? = null,
    smartNotes: List<SmartNote> = emptyList(),
    isAdmin: Boolean = false,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit = { _, cb -> cb() },
    onBulkUpdateMembers: (List<String>, String, String, (Result<Int>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(0)) },
    onSaveEvent: (FamilyEvent, () -> Unit) -> Unit = { _, cb -> cb() },
    onSaveSmartNote: (SmartNote, (Result<SmartNote>) -> Unit) -> Unit = { n, cb -> cb(Result.success(n)) },
    onDeleteSmartNote: (String) -> Unit = {},
    onOpenDigitalIdCard: (String) -> Unit = {},
    onHighlightPathInTree: (Set<String>, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    val resolvedAgentVm = agentViewModel ?: remember(context) {
        val store = aiViewModel.resolveEcoStore() ?: LocalEcosystemStore(context)
        AiAgentViewModel(
            appContext = context.applicationContext,
            ecosystemStore = store,
            sessionOwnerKey = "navin_agent_shared"
        )
    }
    val agentUiState by resolvedAgentVm.uiState.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    var input by rememberSaveable { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var speakingMsgId by remember { mutableStateOf<String?>(null) }
    var isInputFocused by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var navinOverflowExpanded by remember { mutableStateOf(false) }
    var pendingAttachment by remember { mutableStateOf<PendingAiAttachment?>(null) }
    var activeMode by remember { mutableStateOf(NavinAiAssistMode.AUTO) }
    var workspaceMode by rememberSaveable { mutableStateOf(NavinAiWorkspaceMode.CHAT) }
    var voiceReplyEnabled by rememberSaveable { mutableStateOf(false) }
    var preparingAttachment by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(Unit) {
        aiViewModel.syncCloudAiSettings(context)
        resolvedAgentVm.syncCloudAiSettings(context)
    }

    LaunchedEffect(initialDraftPrompt) {
        val draft = initialDraftPrompt?.trim().orEmpty()
        if (draft.isNotEmpty()) {
            workspaceMode = NavinAiWorkspaceMode.CHAT
            input = draft
            onConsumeInitialDraftPrompt()
        }
    }

    // Hands-Free Two-Way Live Voice Conversation state
    var liveVoiceActive by remember { mutableStateOf(false) }
    var liveVoiceMuted by remember { mutableStateOf(false) }
    var liveVoiceListening by remember { mutableStateOf(false) }
    var liveVoiceLang by remember {
        mutableStateOf(if (language == AppLanguage.GUJARATI) LiveVoiceLanguage.GUJARATI else LiveVoiceLanguage.ENGLISH)
    }
    var livePartialTranscript by remember { mutableStateOf("") }
    var lastAutoSpokenMsgId by remember { mutableStateOf<String?>(null) }
    var lastAutoSpokenAgentMsgId by remember { mutableStateOf<String?>(null) }
    var pendingAutoListenAfterTts by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    val isImeVisible = WindowInsets.isImeVisible
    val listState = rememberLazyListState()
    val agentListState = rememberLazyListState()

    val canvasBg = if (isDark) NavinDarkCanvasTop else NavinEditorialCream
    val elevatedPillBg = if (isDark) Color(0xFF1F2421) else Color.White
    val borderColor = if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
    val dividerColor = if (isDark) NavinEditorialDividerDark else NavinEditorialDivider
    val forestGreen = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val headingInk = if (isDark) Color(0xFFF3F1EA) else NavinEditorialCharcoal
    val bodyInk = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else NavinEditorialMutedInk
    val uiFont = navinEditorialUiFontFamily(isGu)

    @Suppress("DEPRECATION")
    val gujaratiSafePlatformStyle = remember { PlatformTextStyle(includeFontPadding = true) }

    // Collapse parent bottom navigation bar while chat input is focused or mobile keyboard is open
    LaunchedEffect(isInputFocused, isImeVisible) {
        onInputFocusChanged(isInputFocused || isImeVisible)
    }
    DisposableEffect(Unit) {
        onDispose { onInputFocusChanged(false) }
    }

    // Bridge holder initialized below after helper lambdas are declared
    val voiceBridgeHolder = remember { arrayOfNulls<NavinVoiceConversationBridge>(1) }

    fun stopSpeaking() {
        voiceBridgeHolder[0]?.stopSpeaking()
        speakingMsgId = null
        pendingAutoListenAfterTts = false
    }

    fun sendQuery(
        queryText: String,
        attachmentOverride: PendingAiAttachment? = pendingAttachment,
        modeOverride: NavinAiAssistMode = activeMode,
        fromLiveVoice: Boolean = liveVoiceActive
    ) {
        if (uiState.busy || preparingAttachment) return
        val trimmed = queryText.trim()
        if (trimmed.isEmpty() && attachmentOverride == null) return
        voiceNotice = null
        stopSpeaking()
        pendingAttachment = null
        activeMode = NavinAiAssistMode.AUTO
        aiViewModel.sendMessage(
            userText = trimmed,
            members = members,
            events = events,
            language = language,
            familyProfiles = familyProfiles,
            businesses = businesses,
            communityRecords = communityRecords,
            attachment = attachmentOverride,
            mode = modeOverride,
            isLiveVoiceMode = fromLiveVoice
        )
    }

    fun sendAgentQuery(queryText: String) {
        val trimmed = queryText.trim()
        if (trimmed.isEmpty() || agentUiState.isThinking) return
        voiceNotice = null
        stopSpeaking()
        resolvedAgentVm.sendCommand(
            rawInput = trimmed,
            members = members,
            familyProfiles = familyProfiles,
            language = language,
            isAdmin = isAdmin,
            smartNotes = smartNotes
        )
    }

    fun sendUnifiedComposerInput(queryText: String) {
        if (workspaceMode == NavinAiWorkspaceMode.AGENT && pendingAttachment == null) {
            sendAgentQuery(queryText)
        } else {
            sendQuery(queryText)
        }
    }

    // Gmail OAuth & Device Contacts / Call Launchers for Agent Action Cards
    val gmailConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val token = if (result.resultCode == Activity.RESULT_OK) {
            GmailAssistantClient.extractTokenFromConsentResult(context, result.data)
        } else {
            null
        }
        resolvedAgentVm.setGmailAccessTokenAndRetry(token)
        if (token.isNullOrBlank() && result.resultCode != Activity.RESULT_CANCELED) {
            Toast.makeText(
                context,
                if (isGu) "Gmail પરવાનગી પૂર્ણ થઈ શકી નથી." else "Gmail authorization incomplete.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    LaunchedEffect(agentUiState.pendingGmailConsentIntent) {
        val pending = agentUiState.pendingGmailConsentIntent ?: return@LaunchedEffect
        runCatching {
            gmailConsentLauncher.launch(IntentSenderRequest.Builder(pending).build())
        }.onFailure {
            resolvedAgentVm.dismissPendingGmailConsent()
        }
    }

    var pendingContactRefresh by remember { mutableStateOf<Pair<String, String>?>(null) }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingContactRefresh
        pendingContactRefresh = null
        if (granted && pending != null) {
            resolvedAgentVm.refreshPhoneContactsOnCard(pending.first, pending.second, members, language)
        } else if (!granted) {
            Toast.makeText(
                context,
                if (isGu) "ફોન કોન્ટેક્ટ્સ વાંચવાની પરવાનગી મળી નથી." else "Contacts permission denied.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    var pendingCallPhone by remember { mutableStateOf<String?>(null) }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val num = pendingCallPhone
        pendingCallPhone = null
        if (!num.isNullOrBlank()) {
            PersonalAssistantHelpers.placePhoneCallOrDial(context, num)
        }
    }

    fun handlePlaceCall(phone: String) {
        if (PersonalAssistantHelpers.hasCallPhonePermission(context)) {
            PersonalAssistantHelpers.placePhoneCallOrDial(context, phone)
        } else {
            pendingCallPhone = phone
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    // 1. Zero-Permission Photo Picker Launcher (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            preparingAttachment = true
            voiceNotice = null
            coroutineScope.launch {
                val res = NavinAiMediaHelpers.prepareImageAttachment(context, uri)
                preparingAttachment = false
                res.fold(
                    onSuccess = { prepared ->
                        pendingAttachment = prepared
                    },
                    onFailure = { err ->
                        voiceNotice = err.message ?: if (isGu) "ફોટો લોડ થઈ શક્યો નહીં." else "Could not load photo."
                    }
                )
            }
        }
    }

    // 2. Camera Capture Launcher + Runtime CAMERA Permission
    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedUri = pendingCameraUri
        pendingCameraUri = null
        if (success && capturedUri != null) {
            preparingAttachment = true
            voiceNotice = null
            coroutineScope.launch {
                val res = NavinAiMediaHelpers.prepareImageAttachment(context, capturedUri)
                preparingAttachment = false
                res.fold(
                    onSuccess = { prepared ->
                        pendingAttachment = prepared
                    },
                    onFailure = { err ->
                        voiceNotice = err.message ?: if (isGu) "કેમેરાનો ફોટો લોડ થઈ શક્યો નહીં." else "Could not read camera photo."
                    }
                )
            }
        }
    }

    fun launchCameraNow() {
        runCatching {
            val uri = NavinAiMediaHelpers.createCameraTempUri(context)
            pendingCameraUri = uri
            cameraCaptureLauncher.launch(uri)
        }.onFailure {
            voiceNotice = if (isGu) "આ ફોનમાં કેમેરા ચાલુ થઈ શક્યો નહીં." else "Camera could not be launched on this device."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraNow()
        } else {
            voiceNotice = if (isGu) {
                "કેમેરાથી ફોટો પાડવા માટે કેમેરાની પરવાનગી જરૂરી છે."
            } else {
                "Camera permission is required to capture a photo."
            }
        }
    }

    fun requestCameraCapture() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraNow()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // 3. Zero-Permission PDF / Document Picker (SAF OpenDocument)
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            preparingAttachment = true
            voiceNotice = null
            coroutineScope.launch {
                val res = NavinAiMediaHelpers.prepareDocumentAttachment(context, uri)
                preparingAttachment = false
                res.fold(
                    onSuccess = { prepared ->
                        pendingAttachment = prepared
                        activeMode = NavinAiAssistMode.AUTO
                    },
                    onFailure = { err ->
                        voiceNotice = err.message ?: if (isGu) "PDF / ફાઈલ વાંચી શકાઈ નહીં." else "Could not load document."
                    }
                )
            }
        }
    }

    // System Speech Dialog Fallback Launcher (used for composer mic & when SpeechRecognizer is unavailable)
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrBlank()) {
                voiceNotice = null
                input = ""
                if (workspaceMode == NavinAiWorkspaceMode.AGENT && !liveVoiceActive) {
                    sendAgentQuery(spoken)
                } else {
                    sendQuery(
                        queryText = spoken,
                        attachmentOverride = if (liveVoiceActive) null else pendingAttachment,
                        modeOverride = if (liveVoiceActive) NavinAiAssistMode.AUTO else activeMode,
                        fromLiveVoice = liveVoiceActive
                    )
                }
            }
        }
    }

    fun launchVoiceInput(langCode: String = if (isGu) "gu-IN" else "en-IN") {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
            putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, false)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                when (langCode) {
                    "hi-IN" -> "Navin AI से हिन्दी में बोलकर पूछें..."
                    "en-IN" -> "Speak to Navin AI..."
                    else -> if (isGu) "Navin AI ને ગુજરાતીમાં બોલીને પૂછો..." else "Speak to Navin AI..."
                }
            )
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            voiceNotice = if (isGu) {
                "આ ફોનમાં વોઇસ સર્ચ ઉપલબ્ધ નથી. કૃપા કરીને ટાઇપ કરીને પૂછો."
            } else {
                "Voice search is unavailable on this device. Please type your question."
            }
        }
    }

    // Fresh references for native Android SpeechRecognizer + TTS callbacks
    val latestLiveVoiceActive by rememberUpdatedState(liveVoiceActive)
    val latestIsGu by rememberUpdatedState(isGu)
    val latestSendQuery by rememberUpdatedState<(String) -> Unit>({ spokenText ->
        sendQuery(
            queryText = spokenText,
            attachmentOverride = null,
            modeOverride = NavinAiAssistMode.AUTO,
            fromLiveVoice = true
        )
    })
    val latestLaunchVoiceFallback by rememberUpdatedState<(String) -> Unit>({ bcp47 ->
        launchVoiceInput(bcp47)
    })

    val latestSendAudioFallback by rememberUpdatedState<(ByteArray, String, String) -> Unit>({ bytes, mime, bcp47 ->
        livePartialTranscript = ""
        voiceNotice = null
        stopSpeaking()
        aiViewModel.transcribeAndSendVoiceAudio(
            audioBytes = bytes,
            mimeType = mime,
            bcp47Locale = bcp47,
            members = members,
            events = events,
            language = language,
            familyProfiles = familyProfiles,
            businesses = businesses,
            communityRecords = communityRecords,
            onErrorNotice = { notice ->
                voiceNotice = notice
            }
        )
    })

    val voiceBridge = remember(context) {
        NavinVoiceConversationBridge(
            context = context,
            callbacks = object : NavinVoiceConversationBridge.Callbacks {
                override fun onTtsReady(ready: Boolean) {
                    ttsReady = ready
                }

                override fun onTtsStart(utteranceId: String) {
                    liveVoiceListening = false
                    livePartialTranscript = ""
                    speakingMsgId = utteranceId
                }

                override fun onTtsDone(utteranceId: String) {
                    if (speakingMsgId == utteranceId) {
                        speakingMsgId = null
                    }
                    if (latestLiveVoiceActive) {
                        pendingAutoListenAfterTts = true
                    }
                }

                override fun onTtsError(utteranceId: String) {
                    if (speakingMsgId == utteranceId) {
                        speakingMsgId = null
                    }
                }

                override fun onListeningChanged(listening: Boolean) {
                    liveVoiceListening = listening
                    if (listening) {
                        voiceNotice = null
                    }
                }

                override fun onPartialResult(partial: String) {
                    livePartialTranscript = partial
                }

                override fun onFinalResult(text: String) {
                    livePartialTranscript = ""
                    latestSendQuery(text)
                }

                override fun onAudioRecorded(audioBytes: ByteArray, mimeType: String, bcp47Locale: String) {
                    livePartialTranscript = ""
                    latestSendAudioFallback(audioBytes, mimeType, bcp47Locale)
                }

                override fun onRecognitionError(errorCode: Int, recoverable: Boolean) {
                    livePartialTranscript = ""
                    if (!latestLiveVoiceActive) return
                    voiceNotice = when {
                        recoverable -> if (latestIsGu) {
                            "અવાજ સંભળાયો નહીં — ફરી બોલવા '🎙️ હવે બોલો' ટૅપ કરો."
                        } else {
                            "Didn't catch that — tap '🎙️ Speak Now' to speak again."
                        }
                        errorCode == SpeechRecognizer.ERROR_NETWORK ||
                            errorCode == SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> if (latestIsGu) {
                            "વૉઇસ માટે ઇન્ટરનેટ જરૂરી છે — કનેક્શન તપાસી '🎙️ હવે બોલો' ટૅપ કરો."
                        } else {
                            "Internet connection needed for voice recognition — tap '🎙️ Speak Now' to retry."
                        }
                        errorCode == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> if (latestIsGu) {
                            "માઈકની પરવાનગી જરૂરી છે — '🎙️ હવે બોલો' ટૅપ કરીને પરવાનગી આપો."
                        } else {
                            "Microphone permission required — tap '🎙️ Speak Now' to allow."
                        }
                        else -> if (latestIsGu) {
                            "ફરી બોલવા માટે '🎙️ હવે બોલો' ટૅપ કરો."
                        } else {
                            "Tap '🎙️ Speak Now' to try again."
                        }
                    }
                }

                override fun onFallbackToDialog(bcp47: String) {
                    livePartialTranscript = ""
                    if (latestLiveVoiceActive) {
                        latestLaunchVoiceFallback(bcp47)
                    }
                }
            }
        ).also { voiceBridgeHolder[0] = it }
    }

    DisposableEffect(voiceBridge) {
        onDispose {
            voiceBridgeHolder[0] = null
            voiceBridge.release()
        }
    }

    fun stopContinuousListening() {
        liveVoiceListening = false
        livePartialTranscript = ""
        voiceBridge.stopListening()
    }

    fun speakMessage(msg: AiChatMessage) {
        if (!voiceBridge.isTtsReady()) {
            voiceNotice = if (isGu) "વોઇસ સ્પીકર તૈયાર નથી." else "Text-to-Speech engine not ready."
            return
        }
        // Immediately pause/cancel the microphone while Navin AI speaks its reply
        stopContinuousListening()
        val bcp47 = when {
            liveVoiceActive -> liveVoiceLang.bcp47
            isGu -> "gu-IN"
            else -> "en-IN"
        }
        val started = voiceBridge.speak(
            utteranceId = msg.id,
            rawText = msg.text,
            bcp47Locale = bcp47
        )
        if (started) {
            speakingMsgId = msg.id
        }
    }

    fun startContinuousListening() {
        if (!liveVoiceActive || uiState.busy || speakingMsgId != null) return
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasAudioPerm) {
            launchVoiceInput(liveVoiceLang.bcp47)
            return
        }
        // If audio-to-Gemini fallback recording is currently running, tapping stops & submits audio
        if (voiceBridge.isRecordingAudioFallback()) {
            voiceBridge.finishAudioFallbackAndSubmit()
            return
        }
        if (liveVoiceListening) return
        stopSpeaking()
        livePartialTranscript = ""
        voiceNotice = null
        voiceBridge.startListening(liveVoiceLang.bcp47)
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        liveVoiceActive = true
        lastAutoSpokenMsgId = uiState.messages.lastOrNull { !it.fromUser }?.id
        if (granted) {
            voiceNotice = null
            startContinuousListening()
        } else {
            voiceNotice = if (isGu) {
                "માઈક પરવાનગી વિના સ્ટાન્ડર્ડ વૉઇસ મોડમાં શરૂ કર્યું છે."
            } else {
                "Using standard voice dialog since microphone permission was declined."
            }
            launchVoiceInput(liveVoiceLang.bcp47)
        }
    }

    fun requestListenNowWithPermission() {
        if (uiState.busy) return
        if (voiceBridge.isRecordingAudioFallback()) {
            voiceBridge.finishAudioFallbackAndSubmit()
            return
        }
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            liveVoiceActive = true
            startContinuousListening()
        } else {
            recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun toggleLiveVoiceMode() {
        if (liveVoiceActive) {
            liveVoiceActive = false
            pendingAutoListenAfterTts = false
            stopContinuousListening()
            stopSpeaking()
            voiceNotice = null
        } else {
            val hasPerm = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPerm) {
                liveVoiceActive = true
                lastAutoSpokenMsgId = uiState.messages.lastOrNull { !it.fromUser }?.id
                startContinuousListening()
            } else {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    // Automatically speak completed Navin AI replies aloud when Live Voice mode is active
    LaunchedEffect(liveVoiceActive, liveVoiceMuted, uiState.busy, uiState.messages.size) {
        if (!liveVoiceActive || uiState.busy) return@LaunchedEffect
        val latestAi = uiState.messages.lastOrNull { !it.fromUser } ?: return@LaunchedEffect
        if (latestAi.id != lastAutoSpokenMsgId) {
            lastAutoSpokenMsgId = latestAi.id
            if (!liveVoiceMuted && ttsReady) {
                speakMessage(latestAi)
            } else if (liveVoiceMuted) {
                delay(400L)
                if (liveVoiceActive && !uiState.busy && speakingMsgId == null) {
                    startContinuousListening()
                }
            }
        }
    }

    // Automatically speak AI/Agent replies aloud when "🔊 વૉઇસ જવાબ" toggle is ON
    LaunchedEffect(
        voiceReplyEnabled,
        workspaceMode,
        uiState.busy,
        uiState.messages.size,
        agentUiState.isThinking,
        agentUiState.messages.size
    ) {
        if (!voiceReplyEnabled || liveVoiceActive || !ttsReady) return@LaunchedEffect
        if (workspaceMode == NavinAiWorkspaceMode.AGENT) {
            if (agentUiState.isThinking) return@LaunchedEffect
            val latestAgent = agentUiState.messages.lastOrNull { !it.isUser } ?: return@LaunchedEffect
            if (latestAgent.id != lastAutoSpokenAgentMsgId) {
                lastAutoSpokenAgentMsgId = latestAgent.id
                voiceBridge.speak(
                    utteranceId = latestAgent.id,
                    rawText = latestAgent.text,
                    bcp47Locale = if (isGu) "gu-IN" else "en-IN"
                )
            }
        } else {
            if (uiState.busy) return@LaunchedEffect
            val latestAi = uiState.messages.lastOrNull { !it.fromUser } ?: return@LaunchedEffect
            if (latestAi.id != lastAutoSpokenMsgId) {
                lastAutoSpokenMsgId = latestAi.id
                speakMessage(latestAi)
            }
        }
    }

    // Automatically resume listening 400ms after TTS UtteranceProgressListener.onDone() finishes
    LaunchedEffect(pendingAutoListenAfterTts, liveVoiceActive, uiState.busy) {
        if (pendingAutoListenAfterTts && liveVoiceActive && !uiState.busy) {
            pendingAutoListenAfterTts = false
            delay(400L)
            if (liveVoiceActive && !uiState.busy && speakingMsgId == null) {
                startContinuousListening()
            }
        }
    }

    val isEmptyConversation = uiState.messages.isEmpty() &&
        uiState.streamingText.isBlank() &&
        !uiState.busy &&
        uiState.errorMessage == null

    // Auto-scroll to latest item when conversation grows or keyboard opens
    LaunchedEffect(uiState.messages.size, uiState.streamingText.length, isImeVisible, isInputFocused) {
        val total = uiState.messages.size + if (uiState.streamingText.isNotBlank() || uiState.busy) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }
    LaunchedEffect(agentUiState.messages.size, agentUiState.isThinking, workspaceMode) {
        if (workspaceMode == NavinAiWorkspaceMode.AGENT) {
            val total = agentUiState.messages.size + if (agentUiState.isThinking) 1 else 0
            if (total > 0) {
                agentListState.animateScrollToItem(total)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .imePadding()
    ) {
        // Ultra-subtle botanical watermark only on the serene welcome screen in Chat mode; keep canvas pure Notion paper
        if (workspaceMode == NavinAiWorkspaceMode.CHAT && isEmptyConversation) {
            NavinAiBotanicalWatermarkCanvas(
                isDark = isDark,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Unclipped Top Header: Navin AI + Compact Live/History/⋮ + 2-Mode Toggle + Quick-Action Pills
            val headerPillOutline = if (isDark) RoyalSageGreenDarkAccent.copy(alpha = 0.65f) else RoyalSageGreen
            val headerPillInk = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(canvasBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavinAiBanyanEmblem(
                        size = 40.dp,
                        showGoldenLeafAccents = false,
                        containerColor = RoyalSageGreen,
                        contentDescriptionText = "Navin AI Logo",
                        modifier = Modifier.testTag("navin_ai_header_banyan_badge")
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Navin AI",
                            style = TextStyle(
                                fontFamily = NavinEditorialHeadingFamily,
                                fontSize = 19.sp,
                                lineHeight = 23.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.15.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = headingInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGu) "બગલા પરિવારનો ડિજિટલ સહાયક" else "Digital Assistant of Bagla Parivar",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 12.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.15.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Compact Live Voice Pill
                    Surface(
                        onClick = {
                            workspaceMode = NavinAiWorkspaceMode.CHAT
                            toggleLiveVoiceMode()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (liveVoiceActive) RoyalSageGreen else Color.Transparent,
                        border = BorderStroke(1.dp, headerPillOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .testTag("navin_ai_live_voice_toggle")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (liveVoiceActive) {
                                    if (isGu) "🎙️ ચાલુ" else "🎙️ Live"
                                } else {
                                    if (isGu) "🎙️ લાઈવ" else "🎙️ Live"
                                },
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (liveVoiceActive) Color.White else headerPillInk,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    IconButton(
                        onClick = { showHistoryDialog = true },
                        modifier = Modifier.testTag("navin_ai_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = if (isGu) "ચેટ હિસ્ટ્રી" else "Chat History",
                            tint = headingInk
                        )
                    }

                    Box {
                        IconButton(
                            onClick = { navinOverflowExpanded = true },
                            modifier = Modifier.testTag("navin_ai_overflow_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = if (isGu) "વધુ વિકલ્પો" else "More options",
                                tint = headingInk
                            )
                        }
                        DropdownMenu(
                            expanded = navinOverflowExpanded,
                            onDismissRequest = { navinOverflowExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(if (isGu) "🔄 નવી ચેટ" else "🔄 New Chat")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = null,
                                        tint = RoyalSageGreen
                                    )
                                },
                                onClick = {
                                    navinOverflowExpanded = false
                                    stopSpeaking()
                                    stopContinuousListening()
                                    voiceNotice = null
                                    input = ""
                                    pendingAttachment = null
                                    activeMode = NavinAiAssistMode.AUTO
                                    if (workspaceMode == NavinAiWorkspaceMode.AGENT) {
                                        resolvedAgentVm.clearSession()
                                    } else {
                                        aiViewModel.clearChat()
                                    }
                                },
                                modifier = Modifier.testTag("sarthi_ai_clear_button")
                            )
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            if (isGu) "🔊 વૉઇસ જવાબ" else "🔊 Voice Reply"
                                        )
                                        if (voiceReplyEnabled) {
                                            Text(
                                                text = if (isGu) "(ચાલુ)" else "(ON)",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RoyalSageGreen
                                            )
                                        }
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = RoyalSageGreen
                                    )
                                },
                                trailingIcon = if (voiceReplyEnabled) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = RoyalSageGreen,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    navinOverflowExpanded = false
                                    val next = !voiceReplyEnabled
                                    voiceReplyEnabled = next
                                    if (!next) {
                                        stopSpeaking()
                                    } else {
                                        if (workspaceMode == NavinAiWorkspaceMode.AGENT) {
                                            lastAutoSpokenAgentMsgId = agentUiState.messages.lastOrNull { !it.isUser }?.id
                                        } else {
                                            lastAutoSpokenMsgId = uiState.messages.lastOrNull { !it.fromUser }?.id
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("navin_ai_voice_reply_menu_item")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isGu) "🔑 AI API Key સેટિંગ" else "🔑 AI API Key Settings"
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Key,
                                        contentDescription = null,
                                        tint = RoyalSageGreen
                                    )
                                },
                                onClick = {
                                    navinOverflowExpanded = false
                                    showApiKeyDialog = true
                                },
                                modifier = Modifier.testTag("navin_ai_api_key_menu_item")
                            )
                        }
                    }
                }

                // 2-Mode Toggle: 💬 સામાન્ય ચેટ | ⚡ સ્માર્ટ એજન્ટ
                NavinAiWorkspaceModeToggle(
                    selectedMode = workspaceMode,
                    isGu = isGu,
                    isDark = isDark,
                    onSelectMode = { mode ->
                        workspaceMode = mode
                        if (mode == NavinAiWorkspaceMode.AGENT) {
                            liveVoiceActive = false
                            stopContinuousListening()
                        }
                    }
                )

                // Quick-Action Shortcut Pills (👥 સભ્યો, 🩸 બ્લડ ગ્રુપ, 🪪 ID કાર્ડ, 📍 નકશો / રસ્તો, 🌤️ હવામાન, 🚌 પ્રવાસ, ...)
                NavinAiQuickActionStrip(
                    isGu = isGu,
                    isDark = isDark,
                    enabled = !agentUiState.isThinking,
                    onSelectStarter = { starter ->
                        workspaceMode = NavinAiWorkspaceMode.AGENT
                        liveVoiceActive = false
                        stopContinuousListening()
                        sendAgentQuery(if (isGu) starter.promptGu else starter.promptEn)
                    }
                )

                HorizontalDivider(thickness = 1.dp, color = dividerColor)
            }

            if (liveVoiceActive) {
                val liveStage = when {
                    uiState.busy -> LiveVoiceStage.THINKING
                    speakingMsgId != null -> LiveVoiceStage.SPEAKING
                    liveVoiceListening -> LiveVoiceStage.LISTENING
                    else -> LiveVoiceStage.READY
                }
                NavinLiveVoicePanel(
                    stage = liveStage,
                    selectedLang = liveVoiceLang,
                    isMuted = liveVoiceMuted,
                    partialTranscript = livePartialTranscript,
                    isGu = isGu,
                    isDark = isDark,
                    onSelectLang = { newLang ->
                        liveVoiceLang = newLang
                        if (liveVoiceListening) {
                            stopContinuousListening()
                            requestListenNowWithPermission()
                        }
                    },
                    onToggleMute = {
                        liveVoiceMuted = !liveVoiceMuted
                        if (liveVoiceMuted) {
                            stopSpeaking()
                        }
                    },
                    onStopSpeaking = {
                        stopSpeaking()
                        requestListenNowWithPermission()
                    },
                    onTapListenNow = {
                        requestListenNowWithPermission()
                    },
                    onEndLiveVoice = {
                        toggleLiveVoiceMode()
                    }
                )
            }

            if (voiceNotice != null) {
                Surface(
                    color = if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = voiceNotice!!,
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = headingInk,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }

            // 2. Main Editorial Area: Smart Agent Action Stream OR Minimalist Chat Welcome / Document Thread
            if (workspaceMode == NavinAiWorkspaceMode.AGENT) {
                NavinAiAgentWorkspaceStream(
                    uiState = agentUiState,
                    listState = agentListState,
                    isGu = isGu,
                    isDark = isDark,
                    isAdmin = isAdmin,
                    memberCount = members.size,
                    language = language,
                    modifier = Modifier.weight(1f),
                    onRunPrompt = { prompt -> sendAgentQuery(prompt) },
                    onOpenMember = { memberId ->
                        members.firstOrNull { it.id == memberId }?.let(onOpenMember)
                    },
                    onOpenDigitalIdCard = onOpenDigitalIdCard,
                    onHighlightPathInTree = onHighlightPathInTree,
                    onConfirmAddMember = { draft ->
                        resolvedAgentVm.confirmAddMemberDraft(draft, onSaveMember, language)
                    },
                    onCancelAddMember = { draftId ->
                        resolvedAgentVm.cancelAddMemberDraft(draftId)
                    },
                    onConfirmCreateEvent = { draft ->
                        resolvedAgentVm.confirmCreateEventDraft(draft, onSaveEvent, language)
                    },
                    onCancelCreateEvent = { draftId ->
                        resolvedAgentVm.cancelCreateEventDraft(draftId)
                    },
                    onConfirmBulkUpdate = { draft ->
                        resolvedAgentVm.confirmBulkUpdateDraft(
                            draft = draft,
                            isAdmin = isAdmin,
                            onBulkUpdateMembers = onBulkUpdateMembers,
                            language = language
                        )
                    },
                    onCancelBulkUpdate = { draftId ->
                        resolvedAgentVm.cancelBulkUpdateDraft(draftId)
                    },
                    onConnectGmail = { draftId, query ->
                        resolvedAgentVm.connectAndFetchEmails(draftId, query, context, language)
                    },
                    onConfirmSendEmail = { card, to, subject, body ->
                        resolvedAgentVm.confirmComposeEmail(card, to, subject, body, context, language)
                    },
                    onCancelComposeEmail = { draftId ->
                        resolvedAgentVm.cancelComposeEmail(draftId)
                    },
                    onConfirmSaveNote = { card, title, content, category ->
                        resolvedAgentVm.confirmSmartNote(card, title, content, category, onSaveSmartNote, language)
                    },
                    onDeleteNote = onDeleteSmartNote,
                    onCancelNote = { draftId ->
                        resolvedAgentVm.cancelSmartNote(draftId)
                    },
                    onRequestContactsPermission = { draftId, queryName ->
                        if (PersonalAssistantHelpers.hasContactsPermission(context)) {
                            resolvedAgentVm.refreshPhoneContactsOnCard(draftId, queryName, members, language)
                        } else {
                            pendingContactRefresh = draftId to queryName
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        }
                    },
                    onPlaceCall = ::handlePlaceCall,
                    onUpdatePersonalCardStatus = { id, status, feedback ->
                        resolvedAgentVm.markCardStatus(id, status, feedback)
                    },
                    onOpenApiKeyDialog = { showApiKeyDialog = true },
                    onDismissError = { resolvedAgentVm.dismissError() }
                )
            } else if (isEmptyConversation) {
                val greetingSerifFamily = if (isGu) NavinAiGujaratiSerifFamily else LoraSerifFamily
                val greetingAccentColor = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                val welcomeSubtitleInk = if (isDark) Color(0xFFCBD5E1) else Color(0xFF4A5550)

                val centerGreetingText = remember(isGu, isDark) {
                    buildAnnotatedString {
                        if (isGu) {
                            withStyle(
                                SpanStyle(
                                    fontFamily = greetingSerifFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("જય શ્રી કૃષ્ણ! હું ")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = greetingSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = greetingAccentColor
                                )
                            ) {
                                append("Navin AI")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = greetingSerifFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(" છું")
                            }
                        } else {
                            withStyle(
                                SpanStyle(
                                    fontFamily = greetingSerifFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("Jay Shree Krishna! I am ")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = greetingSerifFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = greetingAccentColor
                                )
                            ) {
                                append("Navin AI")
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp)
                        .testTag("sarthi_minimal_hero"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        NavinAiBanyanEmblem(
                            size = 72.dp,
                            showGoldenLeafAccents = true,
                            containerColor = RoyalSageGreen,
                            isDark = isDark,
                            contentDescriptionText = if (isGu) "Navin AI લોગો" else "Navin AI Logo",
                            modifier = Modifier.testTag("navin_ai_center_banyan_emblem")
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            text = centerGreetingText,
                            style = TextStyle(
                                fontFamily = greetingSerifFamily,
                                fontSize = 22.sp,
                                lineHeight = 32.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = headingInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("navin_ai_serif_greeting")
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isGu) {
                                "આપના વિચારોને સાકાર કરવા અને દરેક સવાલનો સચોટ ઉકેલ આપવા હું હંમેશા તત્પર છું."
                            } else {
                                "Always ready to bring your ideas to life and provide accurate answers to every question."
                            },
                            style = TextStyle(
                                fontFamily = if (isGu) NotoSansGujaratiFamily else InterFontFamily,
                                fontSize = 14.5.sp,
                                lineHeight = 21.75.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.2.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = welcomeSubtitleInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("navin_ai_serif_subtitle")
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        if (msg.fromUser) {
                            EditorialUserPromptBlock(
                                msg = msg,
                                isGu = isGu,
                                isDark = isDark
                            )
                        } else {
                            EditorialAiDocumentBlock(
                                msg = msg,
                                isGu = isGu,
                                isDark = isDark,
                                language = language,
                                isSpeaking = speakingMsgId == msg.id,
                                onSpeak = { speakMessage(msg) },
                                onStopSpeak = { stopSpeaking() },
                                onCopy = {
                                    val clean = SarthiTextSanitizer.sanitizeForDisplay(msg.text)
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("Navin AI", clean))
                                },
                                onExportPdf = {
                                    coroutineScope.launch {
                                        val res = NavinAiPdfExporter.exportAiResponseToPdf(
                                            context = context,
                                            documentTitle = if (isGu) "Navin AI • બગલા પરિવાર દસ્તાવેજ" else "Navin AI Document",
                                            markdownText = msg.text,
                                            language = language,
                                            shareImmediately = true
                                        )
                                        val toast = res.fold(
                                            onSuccess = { if (isGu) "📄 PDF તૈયાર થઈ અને ડાઉનલોડ્સમાં સેવ થઈ!" else "📄 PDF saved to Downloads!" },
                                            onFailure = { if (isGu) "PDF બનાવી શકાઈ નહીં." else "Could not export PDF." }
                                        )
                                        Toast.makeText(context, toast, Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onShare = {
                                    val clean = SarthiTextSanitizer.sanitizeForDisplay(msg.text)
                                    ContactAndExportHelpers.shareText(context, "Navin AI", clean)
                                },
                                onOpenMember = onOpenMember,
                                onOpenInTree = onOpenInTree,
                                onFollowUpClick = { chipText ->
                                    if (uiState.busy) return@EditorialAiDocumentBlock
                                    val isTreeChip = chipText.contains("વંશવૃક્ષમાં") || chipText.contains("Family Tree")
                                    if (isTreeChip && msg.matchedMembers.isNotEmpty()) {
                                        onOpenInTree(msg.matchedMembers.first())
                                    } else {
                                        sendQuery(chipText, attachmentOverride = null, modeOverride = NavinAiAssistMode.AUTO)
                                    }
                                }
                            )
                        }
                    }

                    // Live Streaming Document Canvas (Full-width, no cramped card)
                    if (uiState.busy) {
                        item(key = "streaming_reply") {
                            val streamMd = SarthiTextSanitizer.normalizeEditorialMarkdown(uiState.streamingText)
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NavinAiBanyanEmblem(
                                        size = 22.dp,
                                        showGoldenLeafAccents = false,
                                        contentDescriptionText = "Navin AI"
                                    )
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(14.dp),
                                        strokeWidth = 2.dp,
                                        color = forestGreen
                                    )
                                    Text(
                                        text = uiState.busyLabel
                                            ?: if (isGu) "Navin AI જવાબ તૈયાર કરી રહ્યું છે..." else "Navin AI is writing...",
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 13.sp,
                                            lineHeight = 19.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.2.sp
                                        ),
                                        color = forestGreen
                                    )
                                }
                                if (streamMd.isNotBlank()) {
                                    NavinAiEditorialDocument(
                                        markdown = streamMd,
                                        isDark = isDark
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.errorMessage != null) {
                        item(key = "error_card") {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = uiState.errorMessage!!,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 14.sp,
                                            lineHeight = 22.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (uiState.needsApiKeySetup) {
                                            Button(
                                                onClick = { showApiKeyDialog = true },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RoyalSageGreen,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier.testTag("sarthi_ai_open_settings_button")
                                            ) {
                                                Text(
                                                    if (isGu) "🔑 API Key ઉમેરો" else "🔑 Add API Key",
                                                    color = Color.White
                                                )
                                            }
                                        }
                                        if (uiState.lastUserPrompt != null) {
                                            Button(
                                                enabled = !uiState.busy,
                                                onClick = {
                                                    aiViewModel.retryLastMessage(
                                                        members = members,
                                                        events = events,
                                                        language = language,
                                                        familyProfiles = familyProfiles,
                                                        businesses = businesses,
                                                        communityRecords = communityRecords
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    contentColor = MaterialTheme.colorScheme.onError
                                                ),
                                                modifier = Modifier.testTag("sarthi_ai_retry_button")
                                            ) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isGu) "ફરી પ્રયાસ કરો" else "Retry")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Removable Attachment / Mode Preview Strip above Input Capsule (zero distraction chips)
            if (preparingAttachment) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = forestGreen
                    )
                    Text(
                        text = if (isGu) "ફાઈલ તૈયાર થઈ રહી છે..." else "Preparing attachment...",
                        style = TextStyle(fontFamily = uiFont, fontSize = 12.5.sp, fontWeight = FontWeight.Medium),
                        color = mutedInk
                    )
                }
            } else {
                NavinAiPendingAttachmentStrip(
                    attachment = pendingAttachment,
                    activeMode = activeMode,
                    isGu = isGu,
                    isDark = isDark,
                    onToggleImageMode = { nextMode -> activeMode = nextMode },
                    onClearAttachment = {
                        pendingAttachment = null
                        if (activeMode == NavinAiAssistMode.IMAGE_EDIT) {
                            activeMode = NavinAiAssistMode.AUTO
                        }
                    },
                    onClearMode = { activeMode = NavinAiAssistMode.AUTO }
                )
            }

            val composerBusy = if (workspaceMode == NavinAiWorkspaceMode.AGENT) agentUiState.isThinking else uiState.busy

            // 4. Unified Notion-Style Floating Pill Input Bar ('+') + Text Field + Soft Sage Mic + Royal Sage Send
            val composerBg = if (isDark) Color(0xFF1F2421) else Color.White
            val composerBorderColor = if (isDark) {
                RoyalSageGreenDarkAccent.copy(alpha = if (isInputFocused) 0.90f else 0.65f)
            } else {
                RoyalSageGreen
            }
            val softSageCircleBg = if (isDark) Color(0xFF26352E) else Color(0xFFE8F0EC)
            val softSageIconTint = if (isDark) Color(0xFF86C5A7) else RoyalSageGreen

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = composerBg,
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = composerBorderColor
                    ),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left '+' Attachment Button (Photo Upload, Camera, PDF/Doc, AI Modes)
                        IconButton(
                            onClick = { showAttachmentSheet = true },
                            enabled = !composerBusy && !preparingAttachment,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pendingAttachment != null || activeMode != NavinAiAssistMode.AUTO) {
                                        RoyalSageGreen.copy(alpha = if (isDark) 0.42f else 0.18f)
                                    } else {
                                        softSageCircleBg
                                    }
                                )
                                .testTag("navin_ai_attach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = if (isGu) "ફોટો, કેમેરા અથવા PDF જોડો" else "Attach photo, camera, or PDF",
                                tint = softSageIconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (input.isEmpty()) {
                                val placeholderText = when {
                                    pendingAttachment != null && activeMode == NavinAiAssistMode.IMAGE_EDIT -> {
                                        if (isGu) "ફોટામાં શું બદલાવ કરવો છે તે લખો..." else "Describe how to edit this photo..."
                                    }
                                    pendingAttachment != null -> {
                                        if (isGu) "આ ફાઈલ વિશે કંઈપણ પૂછો..." else "Ask anything about this file..."
                                    }
                                    activeMode == NavinAiAssistMode.IMAGE_GEN -> {
                                        if (isGu) "કેવો AI ફોટો બનાવવો છે તે લખો..." else "Describe the AI image to create..."
                                    }
                                    activeMode == NavinAiAssistMode.PDF_DOC -> {
                                        if (isGu) "કયો લેટર / PDF બનાવવો છે તે લખો..." else "Describe the letter or PDF to create..."
                                    }
                                    workspaceMode == NavinAiWorkspaceMode.AGENT -> {
                                        if (isGu) "એજન્ટ કમાન્ડ લખો (દા.ત. થરાદના O+ સભ્યો)..." else "Type an agent command (e.g., O+ members)..."
                                    }
                                    else -> {
                                        if (isGu) "ગુજરાતીમાં બોલો અથવા પૂછો..." else "Speak or ask in Gujarati..."
                                    }
                                }
                                Text(
                                    text = placeholderText,
                                    style = TextStyle(
                                        fontFamily = uiFont,
                                        fontSize = 14.5.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Normal,
                                        letterSpacing = 0.2.sp,
                                        platformStyle = gujaratiSafePlatformStyle
                                    ),
                                    color = mutedInk,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                textStyle = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 14.5.sp,
                                    lineHeight = 22.sp,
                                    color = bodyInk,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 0.2.sp,
                                    platformStyle = gujaratiSafePlatformStyle
                                ),
                                cursorBrush = SolidColor(softSageIconTint),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val toSend = input.trim()
                                        if (!composerBusy && !preparingAttachment && (toSend.isNotEmpty() || pendingAttachment != null)) {
                                            input = ""
                                            sendUnifiedComposerInput(toSend)
                                        }
                                    }
                                ),
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onFocusChanged { focusState ->
                                        isInputFocused = focusState.isFocused
                                    }
                                    .testTag("sarthi_ai_input")
                            )
                        }

                        // Cohesive Soft Sage-Green Voice Microphone Button
                        IconButton(
                            onClick = { launchVoiceInput(if (liveVoiceActive) liveVoiceLang.bcp47 else if (isGu) "gu-IN" else "en-IN") },
                            enabled = !composerBusy,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(softSageCircleBg)
                                .testTag("sarthi_ai_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = if (isGu) "ગુજરાતી વોઇસ સર્ચ" else "Gujarati Voice Search",
                                tint = softSageIconTint,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))

                        // Royal Sage-Green Send Button
                        val canSend = !composerBusy && !preparingAttachment && (input.isNotBlank() || pendingAttachment != null)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend) RoyalSageGreen
                                    else RoyalSageGreen.copy(alpha = if (isDark) 0.42f else 0.30f)
                                )
                                .clickable(enabled = canSend) {
                                    val toSend = input.trim()
                                    if (toSend.isNotEmpty() || pendingAttachment != null) {
                                        input = ""
                                        sendUnifiedComposerInput(toSend)
                                    }
                                }
                                .testTag("sarthi_ai_send_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send to Navin AI",
                                tint = Color.White.copy(alpha = if (canSend) 1f else 0.85f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAttachmentSheet) {
        NavinAiAttachmentSheet(
            isGu = isGu,
            isDark = isDark,
            onPickPhoto = {
                workspaceMode = NavinAiWorkspaceMode.CHAT
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onCapturePhoto = {
                workspaceMode = NavinAiWorkspaceMode.CHAT
                requestCameraCapture()
            },
            onPickDocument = {
                workspaceMode = NavinAiWorkspaceMode.CHAT
                documentPickerLauncher.launch(
                    arrayOf(
                        "application/pdf",
                        "text/plain",
                        "text/markdown",
                        "text/csv",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    )
                )
            },
            onSelectImageGenMode = {
                workspaceMode = NavinAiWorkspaceMode.CHAT
                pendingAttachment = null
                activeMode = NavinAiAssistMode.IMAGE_GEN
            },
            onSelectPdfMode = {
                workspaceMode = NavinAiWorkspaceMode.CHAT
                pendingAttachment = null
                activeMode = NavinAiAssistMode.PDF_DOC
            },
            onDismiss = { showAttachmentSheet = false }
        )
    }

    if (showHistoryDialog) {
        NavinAiHistoryDialog(
            sessions = uiState.savedSessions,
            hasActiveConversation = uiState.messages.isNotEmpty(),
            isGu = isGu,
            isDark = isDark,
            onRestore = { sessionId ->
                stopSpeaking()
                workspaceMode = NavinAiWorkspaceMode.CHAT
                aiViewModel.restoreSession(sessionId)
                showHistoryDialog = false
            },
            onDelete = { sessionId ->
                aiViewModel.deleteSession(sessionId)
            },
            onDismiss = { showHistoryDialog = false }
        )
    }

    if (showApiKeyDialog) {
        val storeForDialog = aiViewModel.resolveEcoStore() ?: remember(context) { LocalEcosystemStore(context) }
        AiApiKeySetupDialog(
            store = storeForDialog,
            language = language,
            onSavedAndVerified = {
                showApiKeyDialog = false
                resolvedAgentVm.refreshApiKeyStatus()
                if (workspaceMode == NavinAiWorkspaceMode.CHAT &&
                    uiState.errorMessage != null &&
                    uiState.lastUserPrompt != null &&
                    !uiState.busy
                ) {
                    aiViewModel.retryLastMessage(
                        members = members,
                        events = events,
                        language = language,
                        familyProfiles = familyProfiles,
                        businesses = businesses,
                        communityRecords = communityRecords
                    )
                }
            },
            onDismiss = { showApiKeyDialog = false }
        )
    }
}


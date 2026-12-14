package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.filled.Mic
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.domain.ContactAndExportHelpers
import com.example.domain.NavinAiAssistMode
import com.example.domain.NavinAiMediaHelpers
import com.example.domain.NavinAiPdfExporter
import com.example.domain.PendingAiAttachment
import com.example.domain.SarthiTextSanitizer
import com.example.ui.components.NavinAiAttachmentSheet
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiBotanicalWatermarkCanvas
import com.example.ui.components.NavinAiDeepSage
import com.example.ui.components.NavinAiEditorialDocument
import com.example.ui.components.NavinAiEmerald
import com.example.ui.components.NavinAiEmeraldLight
import com.example.ui.components.NavinAiGeneratedImageCard
import com.example.ui.components.NavinAiPdfExportBanner
import com.example.ui.components.NavinAiPendingAttachmentStrip
import com.example.ui.components.NavinAiUserAttachmentPreview
import com.example.ui.components.NavinAiWarmGold
import com.example.ui.components.NavinAiWarmGoldSoft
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
import com.example.ui.theme.NavinEditorialHeadingFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.navinEditorialUiFontFamily
import com.example.viewmodel.AiChatMessage
import com.example.viewmodel.AiChatSession
import com.example.viewmodel.SarthiAiViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SarthiQuickChipAction {
    SEND_PROMPT,
    START_IMAGE_GEN,
    PICK_PHOTO_FOR_EDIT,
    START_PDF_DOC,
    OPEN_MUSIC_STUDIO
}

private data class SarthiQuickChip(
    val labelGu: String,
    val promptGu: String,
    val labelEn: String,
    val promptEn: String,
    val action: SarthiQuickChipAction = SarthiQuickChipAction.SEND_PROMPT
)

private val SARTHI_QUICK_ASK_CHIPS = listOf(
    SarthiQuickChip(
        labelGu = "🌐 સરકારી યોજના (લાઈવ)",
        promptGu = "ગુજરાતની હાલની મુખ્ય સરકારી યોજનાઓ અને લાભો વિશે લાઈવ માહિતી આપો",
        labelEn = "🌐 Govt Schemes (Live)",
        promptEn = "Give live information about current Gujarat government schemes and benefits"
    ),
    SarthiQuickChip(
        labelGu = "🎵 શુભ પ્રસંગ મ્યુઝિક",
        promptGu = "શુભ પ્રસંગ મ્યુઝિક સ્ટુડિયો",
        labelEn = "🎵 Festive Music Studio",
        promptEn = "Open Festive Music Studio",
        action = SarthiQuickChipAction.OPEN_MUSIC_STUDIO
    ),
    SarthiQuickChip(
        labelGu = "🎨 AI ફોટો બનાવો",
        promptGu = "દિવાળી શુભેચ્છા કાર્ડનો સુંદર ફોટો બનાવો",
        labelEn = "🎨 Create AI Photo",
        promptEn = "Create a festive greeting card image",
        action = SarthiQuickChipAction.START_IMAGE_GEN
    ),
    SarthiQuickChip(
        labelGu = "🪄 ફોટો એડિટ કરો",
        promptGu = "ફોટો એડિટ કરો",
        labelEn = "🪄 Edit Photo",
        promptEn = "Edit my photo",
        action = SarthiQuickChipAction.PICK_PHOTO_FOR_EDIT
    ),
    SarthiQuickChip(
        labelGu = "📄 PDF / લેટર બનાવો",
        promptGu = "લેટર અને PDF બનાવો",
        labelEn = "📄 Create PDF / Letter",
        promptEn = "Create a formatted letter PDF",
        action = SarthiQuickChipAction.START_PDF_DOC
    ),
    SarthiQuickChip(
        labelGu = "🎙️ અમદાવાદમાં કોણ રહે છે?",
        promptGu = "અમદાવાદમાં કોણ રહે છે?",
        labelEn = "🎙️ Who lives in Ahmedabad?",
        promptEn = "Who lives in Ahmedabad?"
    ),
    SarthiQuickChip(
        labelGu = "👨‍⚕️ પરિવારના ડૉક્ટર/CA કોણ?",
        promptGu = "પરિવારના ડૉક્ટર/CA કોણ?",
        labelEn = "👨‍⚕️ Doctors & CAs in family?",
        promptEn = "Who are the doctors or CAs in our family?"
    ),
    SarthiQuickChip(
        labelGu = "🌳 વંશવૃક્ષ શોધો",
        promptGu = "વંશવૃક્ષ શોધો",
        labelEn = "🌳 Explore Family Tree",
        promptEn = "Explore Family Tree"
    ),
    SarthiQuickChip(
        labelGu = "💼 બિઝનેસ ડિરેક્ટરી",
        promptGu = "બિઝનેસ ડિરેક્ટરી",
        labelEn = "💼 Business Directory",
        promptEn = "Show family business directory"
    ),
    SarthiQuickChip(
        labelGu = "🎉 આગામી સ્નેહમિલન",
        promptGu = "આગામી સ્નેહમિલન",
        labelEn = "🎉 Upcoming Sneh Milan",
        promptEn = "Tell me about upcoming family events"
    )
)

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
    onOpenMusicStudio: () -> Unit = {}
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    var input by rememberSaveable { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var speakingMsgId by remember { mutableStateOf<String?>(null) }
    var isInputFocused by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var pendingAttachment by remember { mutableStateOf<PendingAiAttachment?>(null) }
    var activeMode by remember { mutableStateOf(NavinAiAssistMode.AUTO) }
    var preparingAttachment by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Hands-Free Two-Way Live Voice Conversation state
    var liveVoiceActive by remember { mutableStateOf(false) }
    var liveVoiceMuted by remember { mutableStateOf(false) }
    var liveVoiceListening by remember { mutableStateOf(false) }
    var liveVoiceLang by remember {
        mutableStateOf(if (language == AppLanguage.GUJARATI) LiveVoiceLanguage.GUJARATI else LiveVoiceLanguage.ENGLISH)
    }
    var livePartialTranscript by remember { mutableStateOf("") }
    var lastAutoSpokenMsgId by remember { mutableStateOf<String?>(null) }
    var pendingAutoListenAfterTts by remember { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val isImeVisible = WindowInsets.isImeVisible
    val listState = rememberLazyListState()

    val canvasBg = if (isDark) NavinDarkCanvasTop else NavinEditorialCream
    val elevatedPillBg = if (isDark) Color(0xFF1A251F) else NavinEditorialCreamElevated
    val borderColor = if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
    val dividerColor = if (isDark) NavinEditorialDividerDark else NavinEditorialDivider
    val forestGreen = if (isDark) NavinAiEmeraldLight else NavinAiEmerald
    val headingInk = if (isDark) Color(0xFFF3F1EA) else NavinEditorialCharcoal
    val bodyInk = if (isDark) Color(0xFFE7ECE9) else NavinEditorialBodyInk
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

    // Text-to-Speech engine tied cleanly to composable lifecycle with UtteranceProgressListener
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val guLocale = Locale("gu", "IN")
                val res = engine?.setLanguage(guLocale)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine?.setLanguage(Locale("en", "IN"))
                }
                engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post {
                            speakingMsgId = utteranceId
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post {
                            if (speakingMsgId == utteranceId) {
                                speakingMsgId = null
                            }
                            if (liveVoiceActive) {
                                pendingAutoListenAfterTts = true
                            }
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post {
                            if (speakingMsgId == utteranceId) {
                                speakingMsgId = null
                            }
                        }
                    }
                })
                ttsReady = true
            }
        }
        engine
    }
    val speechRecognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching { SpeechRecognizer.createSpeechRecognizer(context) }.getOrNull()
        } else {
            null
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                speechRecognizer?.cancel()
                speechRecognizer?.destroy()
            }
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
        }
    }

    fun speakMessage(msg: AiChatMessage) {
        if (!ttsReady || tts == null) {
            voiceNotice = if (isGu) "વોઇસ સ્પીકર તૈયાર નથી." else "Text-to-Speech engine not ready."
            return
        }
        val locale = when {
            liveVoiceActive && liveVoiceLang == LiveVoiceLanguage.HINDI -> Locale("hi", "IN")
            liveVoiceActive && liveVoiceLang == LiveVoiceLanguage.ENGLISH -> Locale("en", "IN")
            liveVoiceActive && liveVoiceLang == LiveVoiceLanguage.GUJARATI -> Locale("gu", "IN")
            isGu -> Locale("gu", "IN")
            else -> Locale("en", "IN")
        }
        val check = tts.setLanguage(locale)
        if (check == TextToSpeech.LANG_MISSING_DATA || check == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts.setLanguage(Locale.getDefault())
        }
        val cleanSpeech = SarthiTextSanitizer.sanitizeForTts(msg.text).take(3500)
        if (cleanSpeech.isBlank()) return
        speakingMsgId = msg.id
        tts.speak(cleanSpeech, TextToSpeech.QUEUE_FLUSH, null, msg.id)
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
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

    // Gujarati Voice Recognition Launcher (zero runtime permission needed)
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
                sendQuery(spoken)
            }
        }
    }

    fun launchVoiceInput(langCode: String = if (isGu) "gu-IN" else "en-IN") {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langCode)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langCode)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isGu) "Navin AI ને ગુજરાતીમાં બોલીને પૂછો..." else "Speak to Navin AI..."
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

    fun stopContinuousListening() {
        liveVoiceListening = false
        livePartialTranscript = ""
        runCatching { speechRecognizer?.cancel() }
    }

    fun startContinuousListening() {
        if (!liveVoiceActive || uiState.busy) return
        val hasAudioPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasAudioPerm || speechRecognizer == null) {
            launchVoiceInput(liveVoiceLang.bcp47)
            return
        }
        stopSpeaking()
        livePartialTranscript = ""
        val listenIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, liveVoiceLang.bcp47)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, liveVoiceLang.bcp47)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        speechRecognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                liveVoiceListening = true
                voiceNotice = null
            }

            override fun onBeginningOfSpeech() {
                liveVoiceListening = true
            }

            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() {
                liveVoiceListening = false
            }

            override fun onError(error: Int) {
                liveVoiceListening = false
                livePartialTranscript = ""
                if (liveVoiceActive && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                    // Gently stay in Ready state so elders can tap Speak Now or retry without noisy errors
                    voiceNotice = if (isGu) "અવાજ સંભળાયો નહીં — ફરી બોલવા 'હવે બોલો' ટૅપ કરો." else "Didn't catch that — tap 'Speak Now' to speak again."
                }
            }

            override fun onResults(results: Bundle?) {
                liveVoiceListening = false
                val spoken = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                livePartialTranscript = ""
                if (!spoken.isNullOrBlank()) {
                    sendQuery(queryText = spoken, attachmentOverride = null, modeOverride = NavinAiAssistMode.AUTO, fromLiveVoice = true)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrBlank()) {
                    livePartialTranscript = partial
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        runCatching {
            speechRecognizer.startListening(listenIntent)
            liveVoiceListening = true
        }.onFailure {
            liveVoiceListening = false
            launchVoiceInput(liveVoiceLang.bcp47)
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        liveVoiceActive = true
        lastAutoSpokenMsgId = uiState.messages.lastOrNull { !it.fromUser }?.id
        if (granted) {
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

    fun toggleLiveVoiceMode() {
        if (liveVoiceActive) {
            liveVoiceActive = false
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
                delay(450L)
                if (liveVoiceActive && !uiState.busy) {
                    startContinuousListening()
                }
            }
        }
    }

    // Automatically resume listening after TTS finishes speaking in hands-free Live Voice loop
    LaunchedEffect(pendingAutoListenAfterTts, liveVoiceActive, uiState.busy) {
        if (pendingAutoListenAfterTts && liveVoiceActive && !uiState.busy) {
            pendingAutoListenAfterTts = false
            delay(500L)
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .imePadding()
    ) {
        // Ultra-subtle botanical watermark only on the serene welcome screen; keep chat canvas pure Notion paper
        if (isEmptyConversation) {
            NavinAiBotanicalWatermarkCanvas(
                isDark = isDark,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Editorial Top Header: App Icon + "Navin AI" + Subtitle | "+ નવી ચેટ" & "હિસ્ટ્રી" Pills
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(canvasBg)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavinAiBanyanEmblem(
                        size = 40.dp,
                        showGoldenLeafAccents = false,
                        contentDescriptionText = "Navin AI Logo",
                        modifier = Modifier.testTag("navin_ai_header_banyan_badge")
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Navin AI",
                            style = TextStyle(
                                fontFamily = NavinEditorialHeadingFamily,
                                fontSize = 19.5.sp,
                                lineHeight = 24.sp,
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
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.2.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    // Top-right pill: "🎙️ લાઈવ વૉઇસ" (Hands-Free Live Voice Conversation toggle)
                    Surface(
                        onClick = { toggleLiveVoiceMode() },
                        shape = RoundedCornerShape(99.dp),
                        color = if (liveVoiceActive) NavinAiEmerald else elevatedPillBg,
                        border = BorderStroke(
                            1.dp,
                            if (liveVoiceActive) NavinAiEmerald else NavinAiWarmGold.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("navin_ai_live_voice_toggle")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (liveVoiceActive) {
                                    if (isGu) "🎙️ લાઈવ ચાલુ" else "🎙️ Live On"
                                } else {
                                    if (isGu) "🎙️ લાઈવ વૉઇસ" else "🎙️ Live Voice"
                                },
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.1.sp
                                ),
                                color = if (liveVoiceActive) Color.White else headingInk,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    // Top-right pill: "+ નવી ચેટ"
                    Surface(
                        onClick = {
                            stopSpeaking()
                            stopContinuousListening()
                            voiceNotice = null
                            input = ""
                            pendingAttachment = null
                            activeMode = NavinAiAssistMode.AUTO
                            aiViewModel.clearChat()
                        },
                        shape = RoundedCornerShape(99.dp),
                        color = elevatedPillBg,
                        border = BorderStroke(1.dp, NavinAiEmerald.copy(alpha = if (isDark) 0.55f else 0.40f)),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("sarthi_ai_clear_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "+ નવી" else "+ New",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.15.sp
                                ),
                                color = forestGreen,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.width(5.dp))

                    // Top-right pill: "હિસ્ટ્રી"
                    Surface(
                        onClick = { showHistoryDialog = true },
                        shape = RoundedCornerShape(99.dp),
                        color = elevatedPillBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .testTag("navin_ai_history_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "હિસ્ટ્રી" else "History",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.15.sp
                                ),
                                color = headingInk,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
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
                            startContinuousListening()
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
                        startContinuousListening()
                    },
                    onTapListenNow = {
                        startContinuousListening()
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

            // 2. Main Editorial Area: Calm Welcome Canvas OR Full-Width Notion-Style Document Thread
            if (isEmptyConversation) {
                val centerGreetingText = remember(isGu) {
                    buildAnnotatedString {
                        if (isGu) {
                            withStyle(
                                SpanStyle(
                                    fontFamily = NavinEditorialHeadingFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("જય શ્રી કૃષ્ણ! હું ")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = NavinEditorialHeadingFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = NavinAiEmerald
                                )
                            ) {
                                append("Navin AI")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = NavinEditorialHeadingFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append(" છું")
                            }
                        } else {
                            withStyle(
                                SpanStyle(
                                    fontFamily = NavinEditorialHeadingFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            ) {
                                append("Jay Shree Krishna! I am ")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = NavinEditorialHeadingFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = NavinAiEmerald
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
                            contentDescriptionText = if (isGu) "Navin AI લોગો" else "Navin AI Logo",
                            modifier = Modifier.testTag("navin_ai_center_banyan_emblem")
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = centerGreetingText,
                            style = TextStyle(
                                fontFamily = NavinEditorialHeadingFamily,
                                fontSize = 22.sp,
                                lineHeight = 33.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = headingInk,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("navin_ai_serif_greeting")
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isGu) {
                                "પરિવાર માહિતી, AI ફોટો બનાવો/એડિટ કરો, PDF વાંચો અને રોજિંદા દરેક કામમાં મદદરૂપ..."
                            } else {
                                "Family directory, AI image creation & editing, PDF reader, and everyday assistance..."
                            },
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 14.5.sp,
                                lineHeight = 24.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.25.sp,
                                platformStyle = gujaratiSafePlatformStyle
                            ),
                            color = mutedInk,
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
                                                onClick = onOpenSettings,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = NavinAiEmerald,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier.testTag("sarthi_ai_open_settings_button")
                                            ) {
                                                Text(
                                                    if (isGu) "સેટિંગ્સમાં API Key ઉમેરો" else "Open Settings",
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

            // 3. Clean Horizontal Suggestion Chips directly above the attachment strip & floating input pill
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp)
                    .testTag("sarthi_quick_ask_row"),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(SARTHI_QUICK_ASK_CHIPS, key = { it.labelGu }) { chip ->
                    Surface(
                        onClick = {
                            if (uiState.busy) return@Surface
                            when (chip.action) {
                                SarthiQuickChipAction.START_IMAGE_GEN -> {
                                    pendingAttachment = null
                                    activeMode = NavinAiAssistMode.IMAGE_GEN
                                    voiceNotice = null
                                }
                                SarthiQuickChipAction.PICK_PHOTO_FOR_EDIT -> {
                                    activeMode = NavinAiAssistMode.IMAGE_EDIT
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                SarthiQuickChipAction.START_PDF_DOC -> {
                                    pendingAttachment = null
                                    activeMode = NavinAiAssistMode.PDF_DOC
                                    voiceNotice = null
                                }
                                SarthiQuickChipAction.OPEN_MUSIC_STUDIO -> {
                                    stopSpeaking()
                                    stopContinuousListening()
                                    onOpenMusicStudio()
                                }
                                SarthiQuickChipAction.SEND_PROMPT -> {
                                    sendQuery(
                                        queryText = if (isGu) chip.promptGu else chip.promptEn,
                                        attachmentOverride = null,
                                        modeOverride = NavinAiAssistMode.AUTO
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(99.dp),
                        color = elevatedPillBg,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) chip.labelGu else chip.labelEn,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.15.sp
                                ),
                                color = headingInk,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 3b. Removable Attachment / Mode Preview Strip above Input Capsule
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

            // 4. Multimodal Floating Pill Input Bar ('+') + Text Field + Warm Gold Mic + Deep Sage Send
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = elevatedPillBg,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isInputFocused || pendingAttachment != null || activeMode != NavinAiAssistMode.AUTO) {
                            NavinAiEmerald.copy(alpha = 0.72f)
                        } else {
                            if (isDark) NavinDarkChipBorder else borderColor
                        }
                    ),
                    shadowElevation = 2.dp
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
                            enabled = !uiState.busy && !preparingAttachment,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pendingAttachment != null || activeMode != NavinAiAssistMode.AUTO) {
                                        NavinAiEmerald.copy(alpha = 0.18f)
                                    } else {
                                        if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg
                                    }
                                )
                                .testTag("navin_ai_attach_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = if (isGu) "ફોટો, કેમેરા અથવા PDF જોડો" else "Attach photo, camera, or PDF",
                                tint = forestGreen,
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
                                cursorBrush = SolidColor(NavinAiEmerald),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val toSend = input.trim()
                                        if (!uiState.busy && !preparingAttachment && (toSend.isNotEmpty() || pendingAttachment != null)) {
                                            input = ""
                                            sendQuery(toSend)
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

                        // Warm Gold Voice Microphone Button (Gujarati / Hindi / English voice input)
                        IconButton(
                            onClick = { launchVoiceInput() },
                            enabled = !uiState.busy,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) Color(0xFF2D2512) else NavinAiWarmGoldSoft
                                )
                                .testTag("sarthi_ai_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = if (isGu) "ગુજરાતી વોઇસ સર્ચ" else "Gujarati Voice Search",
                                tint = NavinAiWarmGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))

                        // Deep Sage / Forest Green Send Button
                        val canSend = !uiState.busy && !preparingAttachment && (input.isNotBlank() || pendingAttachment != null)
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend) NavinAiDeepSage
                                    else NavinAiDeepSage.copy(alpha = if (isDark) 0.42f else 0.30f)
                                )
                                .clickable(enabled = canSend) {
                                    val toSend = input.trim()
                                    if (toSend.isNotEmpty() || pendingAttachment != null) {
                                        input = ""
                                        sendQuery(toSend)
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
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onCapturePhoto = {
                requestCameraCapture()
            },
            onPickDocument = {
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
                pendingAttachment = null
                activeMode = NavinAiAssistMode.IMAGE_GEN
            },
            onSelectPdfMode = {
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
                aiViewModel.restoreSession(sessionId)
                showHistoryDialog = false
            },
            onDelete = { sessionId ->
                aiViewModel.deleteSession(sessionId)
            },
            onDismiss = { showHistoryDialog = false }
        )
    }
}


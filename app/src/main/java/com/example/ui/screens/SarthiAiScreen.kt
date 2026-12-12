package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Replay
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.ContactAndExportHelpers
import com.example.domain.SarthiTextSanitizer
import com.example.ui.components.BotanicalCharcoalGreen
import com.example.ui.components.BotanicalDeepForest
import com.example.ui.components.BotanicalDeepOlive
import com.example.ui.components.BotanicalEarthyMoss
import com.example.ui.components.BotanicalSoftSage
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiBotanicalWatermarkCanvas
import com.example.ui.components.NavinAntiqueGold
import com.example.ui.components.NavinChipBorder
import com.example.ui.components.NavinDarkCanvasBottom
import com.example.ui.components.NavinDarkCanvasTop
import com.example.ui.components.NavinDarkChipBorder
import com.example.ui.components.NavinParchmentBottom
import com.example.ui.components.NavinParchmentTop
import com.example.ui.components.NavinSageDeep
import com.example.ui.components.NavinSageMid
import com.example.ui.components.NavinSageMuted
import com.example.ui.components.NavinSoftGold
import com.example.ui.components.SarthiBusinessResultCard
import com.example.ui.components.SarthiDraftShareBar
import com.example.ui.components.SarthiMemberResultCard
import com.example.ui.theme.HeritageDisplayFamily
import com.example.ui.theme.HindVadodaraFamily
import com.example.ui.theme.MerriweatherSerifFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.botanicalUiFontFamily
import com.example.viewmodel.AiChatMessage
import com.example.viewmodel.AiChatSession
import com.example.viewmodel.SarthiAiViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class SarthiQuickChip(
    val labelGu: String,
    val promptGu: String,
    val labelEn: String,
    val promptEn: String
)

private val SARTHI_QUICK_ASK_CHIPS = listOf(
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
 * Refined botanical Navin AI screen for BAGLA PARIVAR:
 * - Soft parchment gradient (#F7F5EE -> #ECECE1) with subtle Banyan leaf watermarks.
 * - Header with organic gold-bordered deep sage-green Banyan emblem, "Navin AI" title,
 *   "બગલા પરિવારનો ડિજિટલ સહાયક" subtitle, and "+ નવી ચેટ" & "🕒 હિસ્ટ્રી" pills.
 * - Calm, understated classic Serif greeting ("જય શ્રી કૃષ્ણ! હું Navin AI છું") and subtitle
 *   below a large Banyan emblem with delicate golden leaf accents (no daily tip strip).
 * - Horizontal suggestion chips and floating capsule input bar with Banyan icon,
 *   gold microphone, and deep sage-green send button.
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
    onInputFocusChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    var input by rememberSaveable { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var speakingMsgId by remember { mutableStateOf<String?>(null) }
    var isInputFocused by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    val isImeVisible = WindowInsets.isImeVisible
    val listState = rememberLazyListState()

    val botanicalGradient = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(colors = listOf(NavinDarkCanvasTop, NavinDarkCanvasBottom))
        } else {
            Brush.verticalGradient(colors = listOf(NavinParchmentTop, NavinParchmentBottom))
        }
    }
    val surfacePillBg = if (isDark) Color(0xFF1C2C24) else Color(0xFFFCFBF7)
    val subtleBorderColor = if (isDark) NavinDarkChipBorder else NavinChipBorder
    val uiFontFamily = botanicalUiFontFamily(isGu)
    val headerTitleColor = if (isDark) NavinSoftGold else BotanicalDeepForest
    val primaryHeadingColor = if (isDark) Color(0xFFF2EFE5) else BotanicalDeepOlive
    val mutedSubtitleColor = if (isDark) Color(0xFFB5C7BC) else BotanicalEarthyMoss
    val pillInkColor = if (isDark) Color(0xFFEAE5D8) else BotanicalDeepForest
    val placeholderInkColor = if (isDark) Color(0xFF9EB3A7) else BotanicalSoftSage
    val activeBodyInkColor = if (isDark) Color(0xFFF3EFE4) else BotanicalCharcoalGreen

    // Collapse parent bottom navigation bar while chat input is focused or mobile keyboard is open
    LaunchedEffect(isInputFocused, isImeVisible) {
        onInputFocusChanged(isInputFocused || isImeVisible)
    }
    DisposableEffect(Unit) {
        onDispose { onInputFocusChanged(false) }
    }

    // Text-to-Speech engine tied cleanly to composable lifecycle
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
                ttsReady = true
            }
        }
        engine
    }
    DisposableEffect(Unit) {
        onDispose {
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
        val locale = if (isGu) Locale("gu", "IN") else Locale("en", "IN")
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
    }

    fun sendQuery(queryText: String) {
        val trimmed = queryText.trim()
        if (trimmed.isEmpty()) return
        voiceNotice = null
        stopSpeaking()
        aiViewModel.sendMessage(
            userText = trimmed,
            members = members,
            events = events,
            language = language,
            familyProfiles = familyProfiles,
            businesses = businesses,
            communityRecords = communityRecords
        )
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

    fun launchVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            val langTag = if (isGu) "gu-IN" else "en-IN"
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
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

    val isEmptyConversation = uiState.messages.isEmpty() &&
        uiState.streamingText.isBlank() &&
        !uiState.busy &&
        uiState.errorMessage == null

    // Auto-scroll to latest message when conversation grows or keyboard opens
    LaunchedEffect(uiState.messages.size, uiState.streamingText.length, isImeVisible, isInputFocused) {
        val total = uiState.messages.size + if (uiState.streamingText.isNotBlank() || uiState.busy) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem((total - 1).coerceAtLeast(0))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(botanicalGradient)
            .imePadding()
    ) {
        // Subtle botanical banyan leaf watermark behind the parchment canvas
        NavinAiBotanicalWatermarkCanvas(
            isDark = isDark,
            modifier = Modifier.fillMaxSize()
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Clean Botanical Header: Banyan Emblem + "Navin AI" + Subtitle + "+ નવી ચેટ" & "🕒 હિસ્ટ્રી" Pills
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Place 1: Top-left header circular 3-star sparkle badge
                    NavinAiBanyanEmblem(
                        size = 40.dp,
                        showGoldenLeafAccents = false,
                        contentDescriptionText = "Navin AI 3-Star Sparkle Logo",
                        modifier = Modifier.testTag("navin_ai_header_banyan_badge")
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Navin AI",
                            style = TextStyle(
                                fontFamily = MerriweatherSerifFamily,
                                fontSize = 18.5.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.1.sp
                            ),
                            color = headerTitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGu) "બગલા પરિવારનો ડિજિટલ સહાયક" else "Digital Assistant of Bagla Parivar",
                            style = TextStyle(
                                fontFamily = uiFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = mutedSubtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(Modifier.width(6.dp))

                    // Top-right compact pill: "+ નવી ચેટ"
                    Surface(
                        onClick = {
                            stopSpeaking()
                            voiceNotice = null
                            input = ""
                            aiViewModel.clearChat()
                        },
                        shape = RoundedCornerShape(99.dp),
                        color = surfacePillBg.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, NavinAntiqueGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .testTag("sarthi_ai_clear_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "+ નવી ચેટ" else "+ New Chat",
                                style = TextStyle(
                                    fontFamily = uiFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (isDark) NavinSoftGold else BotanicalDeepForest,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    // Top-right compact pill: "🕒 હિસ્ટ્રી"
                    Surface(
                        onClick = { showHistoryDialog = true },
                        shape = RoundedCornerShape(99.dp),
                        color = surfacePillBg.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, subtleBorderColor),
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .testTag("navin_ai_history_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "🕒 હિસ્ટ્રી" else "🕒 History",
                                style = TextStyle(
                                    fontFamily = uiFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = pillInkColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
                HorizontalDivider(
                    thickness = 0.8.dp,
                    color = NavinAntiqueGold.copy(alpha = if (isDark) 0.20f else 0.24f)
                )
            }

            if (voiceNotice != null) {
                Surface(
                    color = if (isDark) Color(0xFF21362C) else Color(0xFFEAECE0),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = voiceNotice!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = primaryHeadingColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }

            // 2. Spacious Middle Area: Calm Botanical Welcome Hero (NO daily tip strip) or Chat Thread
            if (isEmptyConversation) {
                val centerGreetingText = remember(isGu) {
                    buildAnnotatedString {
                        if (isGu) {
                            withStyle(
                                SpanStyle(
                                    fontFamily = NavinAiGujaratiSerifFamily,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            ) {
                                append("જય શ્રી કૃષ્ણ! હું ")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = MerriweatherSerifFamily,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.2.sp
                                )
                            ) {
                                append("Navin AI")
                            }
                            withStyle(
                                SpanStyle(
                                    fontFamily = NavinAiGujaratiSerifFamily,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            ) {
                                append(" છું")
                            }
                        } else {
                            withStyle(
                                SpanStyle(
                                    fontFamily = MerriweatherSerifFamily,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            ) {
                                append("Jay Shree Krishna! I am Navin AI")
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .testTag("sarthi_minimal_hero"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Place 2: Large center welcome 3-star sparkle emblem
                        NavinAiBanyanEmblem(
                            size = 76.dp,
                            showGoldenLeafAccents = true,
                            contentDescriptionText = if (isGu) "Navin AI 3 સ્ટાર સ્પાર્કલ લોગો" else "Navin AI 3-Star Sparkle Logo",
                            modifier = Modifier.testTag("navin_ai_center_banyan_emblem")
                        )
                        Spacer(Modifier.height(14.dp))
                        // Slightly smaller & bolder classic Serif center greeting (Noto Serif Gujarati + Merriweather)
                        Text(
                            text = centerGreetingText,
                            style = TextStyle(
                                fontFamily = NavinAiGujaratiSerifFamily,
                                fontSize = 20.sp,
                                lineHeight = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.1.sp
                            ),
                            color = primaryHeadingColor,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("navin_ai_serif_greeting")
                        )
                        Spacer(Modifier.height(7.dp))
                        // Slightly smaller & bolder botanical subtitle — strictly NO daily tip strip below
                        Text(
                            text = if (isGu) {
                                "પરિવારના દરેક સભ્ય માટે, દરેક ક્ષેત્રમાં મદદરૂપ..."
                            } else {
                                "Helpful for every family member, in every walk of life..."
                            },
                            style = TextStyle(
                                fontFamily = uiFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.1.sp
                            ),
                            color = mutedSubtitleColor,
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
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        SarthiChatBubble(
                            msg = msg,
                            isGu = isGu,
                            isDark = isDark,
                            language = language,
                            isSpeaking = speakingMsgId == msg.id,
                            onSpeak = { speakMessage(msg) },
                            onStopSpeak = { stopSpeaking() },
                            onShare = {
                                val clean = SarthiTextSanitizer.sanitizeForDisplay(msg.text)
                                ContactAndExportHelpers.shareText(context, "Navin AI", clean)
                            },
                            onOpenMember = onOpenMember,
                            onOpenInTree = onOpenInTree,
                            onFollowUpClick = { chipText ->
                                val isTreeChip = chipText.contains("વંશવૃક્ષમાં") || chipText.contains("Family Tree")
                                if (isTreeChip && msg.matchedMembers.isNotEmpty()) {
                                    onOpenInTree(msg.matchedMembers.first())
                                } else {
                                    sendQuery(chipText)
                                }
                            }
                        )
                    }

                    if (uiState.busy) {
                        item(key = "streaming_reply") {
                            val cleanStream = SarthiTextSanitizer.sanitizeForDisplay(uiState.streamingText)
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = surfacePillBg),
                                border = BorderStroke(1.dp, NavinAntiqueGold.copy(alpha = 0.35f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        NavinAiBanyanEmblem(
                                            size = 18.dp,
                                            showGoldenLeafAccents = false,
                                            contentDescriptionText = "Navin AI"
                                        )
                                        Spacer(Modifier.width(7.dp))
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = NavinSageDeep
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (isGu) "Navin AI જવાબ તૈયાર કરી રહ્યું છે..." else "Navin AI is preparing your answer...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isDark) NavinSoftGold else NavinSageDeep,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (cleanStream.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = buildHighlightedAiResponseText(
                                                text = cleanStream,
                                                matchedMembers = emptyList(),
                                                matchedBusinesses = emptyList(),
                                                isDark = isDark
                                            ),
                                            style = TextStyle(
                                                fontFamily = uiFontFamily,
                                                fontSize = 14.5.sp,
                                                lineHeight = 22.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = activeBodyInkColor
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.errorMessage != null) {
                        item(key = "error_card") {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = uiState.errorMessage!!,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (uiState.needsApiKeySetup) {
                                            Button(
                                                onClick = onOpenSettings,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = NavinSageDeep,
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

            // 3. Clean Horizontal Scrollable Suggestion Chips directly above the floating input capsule
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .testTag("sarthi_quick_ask_row"),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(SARTHI_QUICK_ASK_CHIPS, key = { it.promptGu }) { chip ->
                    Surface(
                        onClick = {
                            if (!uiState.busy) {
                                sendQuery(if (isGu) chip.promptGu else chip.promptEn)
                            }
                        },
                        shape = RoundedCornerShape(99.dp),
                        color = surfacePillBg.copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, subtleBorderColor),
                        shadowElevation = 1.dp,
                        modifier = Modifier.height(36.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) chip.labelGu else chip.labelEn,
                                style = TextStyle(
                                    fontFamily = uiFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = pillInkColor,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 4. Floating Pill Input Capsule (3-Star Sparkle Emblem + Input + Gold Mic + Deep Sage-Green Send)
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
                    color = surfacePillBg,
                    border = BorderStroke(1.dp, NavinAntiqueGold.copy(alpha = if (isDark) 0.35f else 0.45f)),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Place 3: Small left 3-star sparkle emblem inside the bottom input bar
                        NavinAiBanyanEmblem(
                            size = 24.dp,
                            showGoldenLeafAccents = false,
                            contentDescriptionText = "Navin AI",
                            modifier = Modifier.testTag("navin_ai_input_banyan_icon")
                        )

                        Spacer(Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (input.isEmpty()) {
                                Text(
                                    text = if (isGu) "ગુજરાતીમાં બોલો અથવા પૂછો..." else "Speak or ask in Gujarati...",
                                    style = TextStyle(
                                        fontFamily = uiFontFamily,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = placeholderInkColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                textStyle = TextStyle(
                                    fontFamily = uiFontFamily,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp,
                                    color = activeBodyInkColor,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                cursorBrush = SolidColor(BotanicalDeepForest),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        val toSend = input.trim()
                                        if (!uiState.busy && toSend.isNotEmpty()) {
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

                        // Gold Microphone Button inside the pill capsule
                        IconButton(
                            onClick = { launchVoiceInput() },
                            enabled = !uiState.busy,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(NavinAntiqueGold.copy(alpha = if (isDark) 0.18f else 0.12f))
                                .testTag("sarthi_ai_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = if (isGu) "ગુજરાતી વોઇસ સર્ચ" else "Gujarati Voice Search",
                                tint = if (isDark) NavinSoftGold else NavinAntiqueGold,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))

                        // Deep Sage-Green Send Button inside the pill capsule
                        val canSend = !uiState.busy && input.isNotBlank()
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend) NavinSageDeep
                                    else NavinSageDeep.copy(alpha = if (isDark) 0.45f else 0.28f)
                                )
                                .clickable(enabled = canSend) {
                                    val toSend = input.trim()
                                    if (toSend.isNotEmpty()) {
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

@Composable
private fun NavinAiHistoryDialog(
    sessions: List<AiChatSession>,
    hasActiveConversation: Boolean,
    isGu: Boolean,
    isDark: Boolean,
    onRestore: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) Color(0xFF17241D) else NavinParchmentTop,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NavinAiBanyanEmblem(
                    size = 28.dp,
                    showGoldenLeafAccents = false,
                    contentDescriptionText = null
                )
                Text(
                    text = if (isGu) "ચેટ હિસ્ટ્રી" else "Chat History",
                    fontFamily = if (isGu) NavinAiGujaratiSerifFamily else HeritageDisplayFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = if (isDark) NavinSoftGold else NavinSageDeep
                )
            }
        },
        text = {
            if (sessions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (isGu) {
                            if (hasActiveConversation) {
                                "જ્યારે તમે '+ નવી ચેટ' દબાવશો ત્યારે હાલની વાતચીત અહીં હિસ્ટ્રીમાં સચવાઈ જશે."
                            } else {
                                "હજી સુધી કોઈ જૂની વાતચીત સચવાયેલી નથી. Navin AI સાથે વાતચીત શરૂ કરો."
                            }
                        } else {
                            if (hasActiveConversation) {
                                "Your current conversation will be saved here when you start a '+ New Chat'."
                            } else {
                                "No saved conversations yet. Start chatting with Navin AI to build your history."
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isDark) Color(0xFFC5D0C9) else NavinSageMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sessions, key = { it.id }) { session ->
                        Surface(
                            onClick = { onRestore(session.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDark) Color(0xFF20332A) else Color(0xFFFCFBF7),
                            border = BorderStroke(1.dp, NavinAntiqueGold.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFFF0ECE1) else NavinSageDeep,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${timeFormatter.format(Date(session.timestampMillis))} • ${session.messages.size} ${if (isGu) "સંદેશ" else "msgs"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isDark) Color(0xFFAABAB1) else NavinSageMuted
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(session.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = if (isGu) "ડિલીટ કરો" else "Delete",
                                        tint = if (isDark) Color(0xFFB5C3BB) else NavinSageMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isGu) "બંધ કરો" else "Close",
                    color = if (isDark) NavinSoftGold else NavinSageDeep,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SarthiChatBubble(
    msg: AiChatMessage,
    isGu: Boolean,
    isDark: Boolean,
    language: AppLanguage,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onShare: () -> Unit,
    onOpenMember: (FamilyMember) -> Unit,
    onOpenInTree: (FamilyMember) -> Unit,
    onFollowUpClick: (String) -> Unit
) {
    val displayText = remember(msg.text, msg.fromUser) {
        if (msg.fromUser) msg.text else SarthiTextSanitizer.sanitizeForDisplay(msg.text)
    }
    val align = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart
    val bg = if (msg.fromUser) {
        NavinSageDeep
    } else {
        if (isDark) Color(0xFF1C2C24) else Color(0xFFFCFBF7)
    }
    val fg = if (msg.fromUser) Color.White else if (isDark) Color(0xFFF0F4F1) else BotanicalCharcoalGreen
    val accentTint = if (isDark) NavinSoftGold else BotanicalDeepForest
    val bubbleUiFont = botanicalUiFontFamily(isGu)
    val highlightedAiBody = remember(displayText, msg.matchedMembers, msg.matchedBusinesses, isDark, msg.fromUser) {
        if (msg.fromUser) {
            null
        } else {
            buildHighlightedAiResponseText(
                text = displayText,
                matchedMembers = msg.matchedMembers,
                matchedBusinesses = msg.matchedBusinesses,
                isDark = isDark
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = align) {
            Card(
                modifier = Modifier.fillMaxWidth(0.94f),
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (msg.fromUser) 18.dp else 4.dp,
                    bottomEnd = if (msg.fromUser) 4.dp else 18.dp
                ),
                colors = CardDefaults.cardColors(containerColor = bg),
                border = if (!msg.fromUser) {
                    BorderStroke(1.dp, NavinAntiqueGold.copy(alpha = 0.38f))
                } else {
                    BorderStroke(1.dp, NavinAntiqueGold.copy(alpha = 0.30f))
                }
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!msg.fromUser) {
                            NavinAiBanyanEmblem(
                                size = 18.dp,
                                showGoldenLeafAccents = false,
                                contentDescriptionText = "Navin AI"
                            )
                        }
                        Text(
                            text = if (msg.fromUser) {
                                if (isGu) "તમે" else "You"
                            } else {
                                "Navin AI"
                            },
                            style = TextStyle(
                                fontFamily = if (!msg.fromUser) MerriweatherSerifFamily else bubbleUiFont,
                                fontSize = 12.sp,
                                lineHeight = 15.sp,
                                fontWeight = FontWeight.Black
                            ),
                            color = if (msg.fromUser) NavinSoftGold else accentTint
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    if (highlightedAiBody != null) {
                        Text(
                            text = highlightedAiBody,
                            style = TextStyle(
                                fontFamily = bubbleUiFont,
                                fontSize = 14.5.sp,
                                lineHeight = 22.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = fg
                        )
                    } else {
                        Text(
                            text = displayText,
                            style = TextStyle(
                                fontFamily = bubbleUiFont,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = fg
                        )
                    }
                    if (!msg.fromUser) {
                        if (msg.isDraftMessage) {
                            SarthiDraftShareBar(
                                cleanText = displayText,
                                language = language
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = if (isSpeaking) onStopSpeak else onSpeak,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "Listen",
                                    modifier = Modifier.size(16.dp),
                                    tint = accentTint
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isSpeaking) {
                                        if (isGu) "રોકો" else "Stop"
                                    } else {
                                        if (isGu) "સાંભળો" else "Listen"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentTint
                                )
                            }
                            TextButton(
                                onClick = onSpeak,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Replay,
                                    contentDescription = "Replay",
                                    modifier = Modifier.size(15.dp),
                                    tint = if (isDark) Color(0xFFC5D0C9) else NavinSageMid
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (isGu) "ફરી સાંભળો" else "Replay",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) Color(0xFFC5D0C9) else NavinSageMid
                                )
                            }
                            TextButton(
                                onClick = onShare,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = "Share",
                                    modifier = Modifier.size(15.dp),
                                    tint = if (isDark) Color(0xFFC5D0C9) else NavinSageMid
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (isGu) "શેર" else "Share",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) Color(0xFFC5D0C9) else NavinSageMid
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive Member / Donor Cards with Call, WhatsApp & Family Tree Teleport
        if (!msg.fromUser && msg.matchedMembers.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth(0.94f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                msg.matchedMembers.forEach { member ->
                    SarthiMemberResultCard(
                        member = member,
                        language = language,
                        onOpenMember = onOpenMember,
                        onOpenInTree = onOpenInTree
                    )
                }
            }
        }

        // Parivar-First Business Cards
        if (!msg.fromUser && msg.matchedBusinesses.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier.fillMaxWidth(0.94f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                msg.matchedBusinesses.forEach { biz ->
                    SarthiBusinessResultCard(
                        business = biz,
                        language = language
                    )
                }
            }
        }

        // Smart Context-Aware Follow-Up Chips
        if (!msg.fromUser && msg.followUpChips.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(0.94f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                msg.followUpChips.forEach { chip ->
                    AssistChip(
                        onClick = { onFollowUpClick(chip) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (isDark) Color(0xFF1C2C24) else Color(0xFFFCFBF7)
                        ),
                        border = BorderStroke(1.dp, NavinAntiqueGold.copy(alpha = 0.4f)),
                        label = {
                            Text(
                                text = chip,
                                style = TextStyle(
                                    fontFamily = bubbleUiFont,
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = if (isDark) NavinSoftGold else BotanicalDeepForest
                            )
                        }
                    )
                }
            }
        }
    }
}

private val AI_PHONE_NUMBER_REGEX = Regex(
    """(?:\+?91[\s\-]?)?[6-9૦-૯][\d૦-૯\s\-]{8,13}[\d૦-૯]"""
)

private val AI_KEY_LABEL_REGEX = Regex(
    """(?m)^(?:[•\-*]|\d+\.)?\s*([^:\n]{2,34}:)"""
)

/**
 * Highlights key member/business names, phone numbers, and structured field labels inside
 * Navin AI responses in Black (900) Deep Forest Green for effortless scannability.
 */
private fun buildHighlightedAiResponseText(
    text: String,
    matchedMembers: List<FamilyMember>,
    matchedBusinesses: List<FamilyBusiness>,
    isDark: Boolean
) = buildAnnotatedString {
    append(text)
    val highlightSpan = SpanStyle(
        fontWeight = FontWeight.Black,
        color = if (isDark) NavinSoftGold else BotanicalDeepForest
    )

    // 1. Highlight phone numbers (English & Gujarati digits)
    AI_PHONE_NUMBER_REGEX.findAll(text).forEach { match ->
        val digitCount = match.value.count { it.isDigit() || it in '૦'..'૯' }
        if (digitCount >= 10) {
            addStyle(highlightSpan, match.range.first, match.range.last + 1)
        }
    }

    // 2. Highlight structured line prefixes like "નામ:", "મોબાઈલ:", "Name:", "Phone:"
    AI_KEY_LABEL_REGEX.findAll(text).forEach { match ->
        val group = match.groups[1] ?: return@forEach
        addStyle(highlightSpan, group.range.first, group.range.last + 1)
    }

    // 3. Highlight matched family member names & business/owner names in Extra-Bold (800)
    val keyNames = buildSet {
        matchedMembers.forEach { m ->
            if (m.fullName.trim().length >= 3) add(m.fullName.trim())
            if (m.gujaratiName.trim().length >= 3) add(m.gujaratiName.trim())
        }
        matchedBusinesses.forEach { b ->
            if (b.businessName.trim().length >= 3) add(b.businessName.trim())
            if (b.ownerName.trim().length >= 3) add(b.ownerName.trim())
        }
    }
    keyNames.forEach { name ->
        var idx = text.indexOf(name, startIndex = 0, ignoreCase = true)
        while (idx >= 0) {
            addStyle(highlightSpan, idx, idx + name.length)
            idx = text.indexOf(name, startIndex = idx + name.length, ignoreCase = true)
        }
    }
}


package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.example.ui.components.SarthiBusinessResultCard
import com.example.ui.components.SarthiDraftShareBar
import com.example.ui.components.SarthiMemberResultCard
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon
import com.example.viewmodel.AiChatMessage
import com.example.viewmodel.SarthiAiViewModel
import java.util.Locale

private val SarthiCreamCanvasLight = Color(0xFFFAF6EE)
private val SarthiEmeraldGreen = Color(0xFF15803D)
private val SarthiVibrantGreen = Color(0xFF1B873F)
private val SarthiRichGold = Color(0xFFD4AF37)
private val SarthiWarmGold = Color(0xFFF0C654)
private val SarthiChipBorderLight = Color(0xFFE6DEC9)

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
 * Ultra-clean, minimal conversational Sarthi AI (સારથિ AI) screen for BAGLA PARIVAR:
 * - Clean header with circular Bagla Parivar logo, "સારથિ AI", "બગલા પરિવારનો ડિજિટલ સહાયક",
 *   and top-right Microphone + New Chat icons.
 * - Spacious warm-cream centered hero with green-to-gold 4-point sparkle emblem and greeting.
 * - Single-line horizontal scrollable quick-ask chips directly above the pill input bar.
 * - Rounded pill input bar ("ગુજરાતીમાં બોલો અથવા પૂછો...") with sparkle, mic, and send actions.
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
    val isImeVisible = WindowInsets.isImeVisible
    val listState = rememberLazyListState()

    val canvasBg = if (isDark) MaterialTheme.colorScheme.background else SarthiCreamCanvasLight
    val surfacePillBg = if (isDark) MaterialTheme.colorScheme.surfaceContainerHigh else Color.White
    val subtleBorderColor = if (isDark) MaterialTheme.colorScheme.outlineVariant else SarthiChipBorderLight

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
                if (isGu) "સારથિ AI ને ગુજરાતીમાં બોલીને પૂછો..." else "Speak to Sarthi AI..."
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .imePadding()
    ) {
        // 1. Clean Minimal Header (Circular Bagla Parivar Logo, "સારથિ AI", Subtitle, Mic & New Chat)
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
                // 3-Star AI Sparkle Header Badge
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(SarthiEmeraldGreen, SarthiVibrantGreen, SarthiRichGold)
                            )
                        )
                        .border(1.2.dp, SarthiWarmGold.copy(alpha = 0.85f), CircleShape)
                        .testTag("sarthi_header_three_star_icon"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = if (isGu) "સારથિ AI 3-સ્ટાર આઇકન" else "Sarthi AI 3-Star Icon",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "સારથિ AI" else "Sarthi AI",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) Color(0xFFF9E29C) else RoyalMaroon,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGu) "બગલા પરિવારનો ડિજિટલ સહાયક" else "Digital Assistant of Bagla Parivar",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Clean Top-Right Microphone Icon
                IconButton(
                    onClick = { launchVoiceInput() },
                    enabled = !uiState.busy,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("sarthi_header_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = if (isGu) "વોઇસ ઇનપુટ" else "Voice Input",
                        tint = if (isDark) Color(0xFFE5DFD5) else Color(0xFF4A3D36),
                        modifier = Modifier.size(22.dp)
                    )
                }

                // Clean Top-Right New Chat Icon
                IconButton(
                    onClick = {
                        stopSpeaking()
                        voiceNotice = null
                        input = ""
                        aiViewModel.clearChat()
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("sarthi_ai_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = if (isGu) "નવી ચેટ" else "New Chat",
                        tint = if (isDark) Color(0xFFE5DFD5) else Color(0xFF4A3D36),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            HorizontalDivider(
                thickness = 0.8.dp,
                color = subtleBorderColor.copy(alpha = 0.7f)
            )
        }

        if (voiceNotice != null) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = voiceNotice!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // 2. Spacious Middle Area: Minimal Centered Hero when empty, or Clean Chat Thread
        if (isEmptyConversation) {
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
                    // Green-to-Gold Gradient 3-Star AI Sparkle Emblem
                    SarthiThreeStarSparkle(
                        size = 68.dp,
                        showSoftHalo = true
                    )
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = if (isGu) "જય શ્રી કૃષ્ણ! હું સારથિ AI છું" else "Jay Shree Krishna! I am Sarthi AI",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            lineHeight = 30.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) Color(0xFFF5EFE6) else Color(0xFF2B1B17),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isGu) {
                            "પરિવારના દરેક સભ્ય માટે, દરેક ક્ષેત્રમાં મદદરૂપ..."
                        } else {
                            "Helpful for every family member, in every walk of life..."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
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
                        language = language,
                        isSpeaking = speakingMsgId == msg.id,
                        onSpeak = { speakMessage(msg) },
                        onStopSpeak = { stopSpeaking() },
                        onShare = {
                            val clean = SarthiTextSanitizer.sanitizeForDisplay(msg.text)
                            ContactAndExportHelpers.shareText(context, "સારથિ AI", clean)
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
                            border = BorderStroke(1.dp, subtleBorderColor)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Sarthi AI",
                                        tint = SarthiVibrantGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(15.dp),
                                        strokeWidth = 2.dp,
                                        color = SarthiVibrantGreen
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isGu) "સારથિ AI જવાબ તૈયાર કરી રહ્યું છે..." else "Sarthi AI is preparing your answer...",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SarthiEmeraldGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (cleanStream.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = cleanStream,
                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp)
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
                                                containerColor = RoyalMaroon,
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

        // 3. Single-Line Horizontal Scrollable Quick-Ask Chips directly above the input bar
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
                    color = surfacePillBg,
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
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Rounded Pill Bottom Input Bar right above the untouched bottom navigation bar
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
                border = BorderStroke(1.dp, subtleBorderColor),
                shadowElevation = 3.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Green-to-Gold 3-Star AI Sparkle leading icon
                    SarthiThreeStarSparkle(
                        size = 24.dp,
                        showSoftHalo = false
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
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            textStyle = TextStyle(
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Normal
                            ),
                            cursorBrush = SolidColor(SarthiVibrantGreen),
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

                    // Microphone Icon inside the pill bar
                    IconButton(
                        onClick = { launchVoiceInput() },
                        enabled = !uiState.busy,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("sarthi_ai_mic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = if (isGu) "ગુજરાતી વોઇસ સર્ચ" else "Gujarati Voice Search",
                            tint = if (isDark) Color(0xFFD6CFC4) else Color(0xFF5A4C43),
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Spacer(Modifier.width(2.dp))

                    // Send Button inside the pill bar
                    val canSend = !uiState.busy && input.isNotBlank()
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) SarthiVibrantGreen
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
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
                            contentDescription = "Send to Sarthi AI",
                            tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom crisp Green-to-Gold gradient 3-Star AI Sparkle emblem
 * (1 large 4-point sparkle + 2 smaller companion sparkles).
 */
@Composable
private fun SarthiThreeStarSparkle(
    size: Dp,
    showSoftHalo: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h)

        if (showSoftHalo) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SarthiWarmGold.copy(alpha = 0.24f),
                        SarthiEmeraldGreen.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.50f),
                    radius = s * 0.56f
                ),
                radius = s * 0.56f,
                center = Offset(w * 0.50f, h * 0.50f)
            )
        }

        val gradientBrush = Brush.linearGradient(
            colors = listOf(
                SarthiEmeraldGreen,
                Color(0xFF289652),
                SarthiRichGold,
                SarthiWarmGold
            ),
            start = Offset(w * 0.08f, h * 0.12f),
            end = Offset(w * 0.94f, h * 0.90f)
        )

        fun drawFourPointStar(cx: Float, cy: Float, radius: Float, pinch: Float = 0.20f) {
            val inner = radius * pinch
            val starPath = Path().apply {
                moveTo(cx, cy - radius)
                quadraticTo(cx + inner, cy - inner, cx + radius, cy)
                quadraticTo(cx + inner, cy + inner, cx, cy + radius)
                quadraticTo(cx - inner, cy + inner, cx - radius, cy)
                quadraticTo(cx - inner, cy - inner, cx, cy - radius)
                close()
            }
            drawPath(path = starPath, brush = gradientBrush)
        }

        val scale = if (showSoftHalo) 0.92f else 1.0f
        // Star 1: Primary large 4-point AI sparkle (center-left)
        drawFourPointStar(
            cx = w * 0.40f,
            cy = h * 0.53f,
            radius = s * 0.34f * scale,
            pinch = 0.19f
        )
        // Star 2: Upper-right companion sparkle
        drawFourPointStar(
            cx = w * 0.77f,
            cy = h * 0.27f,
            radius = s * 0.175f * scale,
            pinch = 0.22f
        )
        // Star 3: Lower-right small companion sparkle
        drawFourPointStar(
            cx = w * 0.78f,
            cy = h * 0.72f,
            radius = s * 0.135f * scale,
            pinch = 0.22f
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SarthiChatBubble(
    msg: AiChatMessage,
    isGu: Boolean,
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
    val bg = if (msg.fromUser) RoyalMaroon else MaterialTheme.colorScheme.surface
    val fg = if (msg.fromUser) Color.White else MaterialTheme.colorScheme.onSurface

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
                border = if (!msg.fromUser) BorderStroke(1.dp, BrightGold.copy(alpha = 0.35f)) else null
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (!msg.fromUser) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Sarthi AI",
                                tint = SarthiEmeraldGreen,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = if (msg.fromUser) {
                                if (isGu) "તમે" else "You"
                            } else {
                                if (isGu) "સારથિ AI" else "Sarthi AI"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (msg.fromUser) BrightGold else SarthiEmeraldGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        color = fg
                    )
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
                                    tint = SarthiEmeraldGreen
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isSpeaking) {
                                        if (isGu) "રોકો" else "Stop"
                                    } else {
                                        if (isGu) "સાંભળો" else "Listen"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SarthiEmeraldGreen
                                )
                            }
                            TextButton(
                                onClick = onSpeak,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.Replay, contentDescription = "Replay", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isGu) "ફરી સાંભળો" else "Replay", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(
                                onClick = onShare,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share", modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isGu) "શેર" else "Share", style = MaterialTheme.typography.labelSmall)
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
                        label = {
                            Text(
                                text = chip,
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepMaroon
                            )
                        }
                    )
                }
            }
        }
    }
}

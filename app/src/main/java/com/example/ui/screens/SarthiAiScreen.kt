package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.example.ui.components.SarthiCategorizedQuickActionGrid
import com.example.ui.components.SarthiDraftShareBar
import com.example.ui.components.SarthiMemberResultCard
import com.example.ui.components.SarthiRoyalWelcomeAndDailyCard
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon
import com.example.viewmodel.AiChatMessage
import com.example.viewmodel.SarthiAiViewModel
import java.util.Locale

/**
 * SARTHI AI (સારથિ AI) — Executive-grade, culturally rooted family companion
 * for BAGLA PARIVAR with clean symbol-free Gujarati rendering, Auto-Speak TTS toggle,
 * 2x2 categorized quick prompts, interactive Member/Business cards with Tree Teleport,
 * Copy & WhatsApp Draft Bar, and smart follow-up chips.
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
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var speakingMsgId by remember { mutableStateOf<String?>(null) }
    var autoSpeakEnabled by rememberSaveable { mutableStateOf(false) }
    var lastAutoSpokenId by remember { mutableStateOf<String?>(null) }
    var isInputFocused by remember { mutableStateOf(false) }
    val isImeVisible = WindowInsets.isImeVisible
    val listState = rememberLazyListState()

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

    // Auto-speak newly received AI replies whenever Auto-Speak toggle is enabled
    LaunchedEffect(uiState.messages.lastOrNull()?.id, autoSpeakEnabled, ttsReady) {
        val latest = uiState.messages.lastOrNull()
        if (autoSpeakEnabled && ttsReady && latest != null && !latest.fromUser && latest.id != lastAutoSpokenId) {
            lastAutoSpokenId = latest.id
            speakMessage(latest)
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

    // Auto-scroll to latest message when new messages arrive OR when mobile keyboard opens
    LaunchedEffect(uiState.messages.size, uiState.streamingText.length, isImeVisible, isInputFocused) {
        val total = uiState.messages.size + if (uiState.streamingText.isNotBlank()) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // 1. Clean Executive Header (NO technical counters; dignified subtitle + Auto-Speak & Clear)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = RoyalMaroon,
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Sarthi AI",
                            tint = BrightGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "સારથિ AI" else "Sarthi AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalMaroon
                    )
                    Text(
                        text = if (isGu) "બગલા પરિવારનો ડિજિટલ માર્ગદર્શક" else "Digital Guide of Bagla Parivar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Compact Icon 1: Auto-Speak Response Toggle (સ્પીકર ચાલુ/બંધ)
                Surface(
                    shape = CircleShape,
                    color = if (autoSpeakEnabled) RoyalMaroon.copy(alpha = 0.14f) else Color.Transparent
                ) {
                    IconButton(
                        onClick = {
                            if (speakingMsgId != null) {
                                stopSpeaking()
                            }
                            autoSpeakEnabled = !autoSpeakEnabled
                            voiceNotice = if (autoSpeakEnabled) {
                                if (isGu) "🔊 ઓટો-સ્પીકર ચાલુ છે — જવાબ આપમેળે સંભળાશે."
                                else "🔊 Auto-Speak ON — responses will be read aloud."
                            } else {
                                if (isGu) "🔇 ઓટો-સ્પીકર બંધ છે." else "🔇 Auto-Speak OFF."
                            }
                        },
                        modifier = Modifier.testTag("sarthi_ai_auto_speak_toggle")
                    ) {
                        Icon(
                            imageVector = if (autoSpeakEnabled) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeOff
                            },
                            contentDescription = if (isGu) "સ્પીકર ચાલુ/બંધ" else "Toggle Auto-Speak",
                            tint = if (autoSpeakEnabled) RoyalMaroon else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Compact Icon 2: New Chat / Clear
                IconButton(
                    onClick = {
                        stopSpeaking()
                        voiceNotice = null
                        aiViewModel.clearChat()
                    },
                    modifier = Modifier.testTag("sarthi_ai_clear_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = if (isGu) "નવી ચેટ / સાફ કરો" else "New Chat / Clear",
                        tint = RoyalMaroon
                    )
                }
            }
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

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.messages.isEmpty() && uiState.streamingText.isBlank()) {
                item {
                    SarthiRoyalWelcomeAndDailyCard(
                        members = members,
                        language = language,
                        onSendPrompt = { sendQuery(it) }
                    )
                }
                item {
                    SarthiCategorizedQuickActionGrid(
                        language = language,
                        onSelectPrompt = { sendQuery(it) }
                    )
                }
            }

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
                item {
                    val cleanStream = SarthiTextSanitizer.sanitizeForDisplay(uiState.streamingText)
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.45f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = RoyalMaroon
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isGu) "સારથિ AI જવાબ તૈયાર કરી રહ્યું છે..." else "Sarthi AI is preparing your answer...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalMaroon,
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
                item {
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

        // Input Composer with Gujarati Voice Search Mic + Send
        Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { launchVoiceInput() },
                    enabled = !uiState.busy,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .testTag("sarthi_ai_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = if (isGu) "ગુજરાતી વોઇસ સર્ચ" else "Gujarati Voice Search",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { focusState ->
                            isInputFocused = focusState.isFocused
                        }
                        .testTag("sarthi_ai_input"),
                    placeholder = {
                        Text(if (isGu) "ગુજરાતીમાં બોલો અથવા લખો..." else "Speak or type to Sarthi AI...")
                    },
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
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val toSend = input.trim()
                        if (toSend.isNotEmpty()) {
                            input = ""
                            sendQuery(toSend)
                        }
                    },
                    enabled = !uiState.busy && input.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (!uiState.busy && input.isNotBlank()) RoyalMaroon else MaterialTheme.colorScheme.surfaceVariant)
                        .testTag("sarthi_ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send to Sarthi AI",
                        tint = if (!uiState.busy && input.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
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
    // Guaranteed frontend symbol-free sanitizer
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
                    Text(
                        text = if (msg.fromUser) {
                            if (isGu) "તમે" else "You"
                        } else {
                            if (isGu) "સારથિ AI" else "Sarthi AI"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (msg.fromUser) BrightGold else RoyalMaroon,
                        fontWeight = FontWeight.Bold
                    )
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
                                    tint = RoyalMaroon
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isSpeaking) {
                                        if (isGu) "રોકો" else "Stop"
                                    } else {
                                        if (isGu) "સાંભળો" else "Listen"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalMaroon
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

        // Rich Interactive Member / Donor Cards with Call, WhatsApp & Family Tree Teleport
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

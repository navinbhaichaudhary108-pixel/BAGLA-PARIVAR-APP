package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.ContactAndExportHelpers
import com.example.viewmodel.AiChatMessage
import com.example.viewmodel.SarthiAiViewModel
import java.util.Locale

/**
 * SARTHI AI (સારથી AI) — Upgraded Intelligent Family Guide.
 * Features:
 * - Gujarati Voice Search (RecognizerIntent — zero runtime permissions needed)
 * - Text-to-Speech (Listen / Stop / Replay) in Gujarati & English
 * - Live Authorized Member Cards (Photo, Name, Village, Occupation, Call, WhatsApp)
 * - Writing Studio (Birthday, Wedding Invitation, Anniversary, Condolence, Announcement)
 * - Gujarat Govt Schemes, Competitive Exams & Family Knowledge Base grounding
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
    onOpenSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val uiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    var input by rememberSaveable { mutableStateOf("") }
    var voiceNotice by remember { mutableStateOf<String?>(null) }
    var speakingMsgId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    // Text-to-Speech engine cleanly tied to composable lifecycle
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
        speakingMsgId = msg.id
        tts.speak(msg.text.take(3500), TextToSpeech.QUEUE_FLUSH, null, msg.id)
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
        speakingMsgId = null
    }

    // Gujarati Voice Recognition Launcher (system activity — zero RECORD_AUDIO permission needed!)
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
                input = spoken
                aiViewModel.sendMessage(
                    userText = spoken,
                    members = members,
                    events = events,
                    language = language,
                    familyProfiles = familyProfiles,
                    businesses = businesses,
                    communityRecords = communityRecords
                )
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
                if (isGu) "સારથી AI ને ગુજરાતીમાં બોલીને પૂછો..." else "Speak to SARTHI AI..."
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

    LaunchedEffect(uiState.messages.size, uiState.streamingText.length) {
        val total = uiState.messages.size + if (uiState.streamingText.isNotBlank()) 1 else 0
        if (total > 0) listState.animateScrollToItem(total)
    }

    val quickPrompts = if (isGu) {
        listOf(
            "O+ બ્લડ ગ્રુપ કોનું છે?",
            "અમદાવાદ કે પાલનપુરમાં કોણ રહે છે?",
            "પરિવારમાં ડૉક્ટર કોણ છે?",
            "આગામી પ્રસંગો અને જન્મદિવસ જણાવો",
            "લગ્ન આમંત્રણ સંદેશ ગુજરાતીમાં લખી આપો",
            "જન્મદિવસ શુભેચ્છા સંદેશ લખો",
            "શ્રદ્ધાંજલિ / બેસણું સંદેશ લખી આપો",
            "ગુજરાત સરકારી યોજનાઓ અને GPSC/ફોરેસ્ટ ગાર્ડ માર્ગદર્શન"
        )
    } else {
        listOf(
            "Who has O+ blood group?",
            "Who lives in Ahmedabad or Palanpur?",
            "Who are doctors or business owners in our family?",
            "Upcoming events and birthdays",
            "Write a Gujarati wedding invitation message",
            "Write a heartfelt birthday wish",
            "Write a respectful Shradhanjali condolence message",
            "Gujarat Govt schemes & GPSC / Forest Guard guidance"
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // SARTHI AI Branded Header
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            tonalElevation = 1.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xFF1B873F),
                    shape = CircleShape,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Sarthi AI",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sarthi AI",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B873F)
                    )
                    Text(
                        text = if (isGu) {
                            "વોઇસ + સ્પીકર માર્ગદર્શક • ${members.size} સભ્યો • ${businesses.size} બિઝનેસ"
                        } else {
                            "Voice & TTS Guide • ${members.size} members • ${businesses.size} businesses"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (speakingMsgId != null) {
                    IconButton(
                        onClick = { stopSpeaking() },
                        modifier = Modifier.testTag("sarthi_ai_stop_tts")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = "Stop Voice",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
                if (uiState.messages.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            stopSpeaking()
                            aiViewModel.clearChat()
                        },
                        modifier = Modifier.testTag("sarthi_ai_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = "Clear Chat",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (uiState.messages.isEmpty() && uiState.streamingText.isBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = Color(0xFF1B873F),
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "Sarthi AI Welcome",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (isGu) "નમસ્તે! હું Sarthi AI છું" else "Namaste! I am Sarthi AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B873F)
                                )
                            }
                            Text(
                                text = if (isGu) {
                                    "માઇક દબાવીને ગુજરાતીમાં બોલો અથવા નીચેના પ્રશ્નો પસંદ કરો — પરિવાર સભ્યો (કૉલ/WhatsApp કાર્ડ સાથે), બ્લડ ગ્રુપ, આમંત્રણ/શુભેચ્છા લેખન અને ગુજરાત યોજના માર્ગદર્શન."
                                } else {
                                    "Tap the microphone to speak in Gujarati or choose a prompt below — live family member cards, Writing Studio, Knowledge Base & Gujarat exam/scheme guidance."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                quickPrompts.forEach { prompt ->
                                    AssistChip(
                                        onClick = {
                                            aiViewModel.sendMessage(
                                                userText = prompt,
                                                members = members,
                                                events = events,
                                                language = language,
                                                familyProfiles = familyProfiles,
                                                businesses = businesses,
                                                communityRecords = communityRecords
                                            )
                                        },
                                        label = { Text(prompt, style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }
                        }
                    }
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
                    onShare = { ContactAndExportHelpers.shareText(context, msg.text, "SARTHI AI") },
                    onOpenMember = onOpenMember
                )
            }

            if (uiState.busy) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isGu) "સારથી AI જવાબ તૈયાર કરી રહ્યું છે..." else "SARTHI AI is thinking...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (uiState.streamingText.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(text = uiState.streamingText, style = MaterialTheme.typography.bodyMedium)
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
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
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
                                            containerColor = Color(0xFF1B873F),
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("sarthi_ai_open_settings_button")
                                    ) {
                                        Text(if (isGu) "સેટિંગ્સમાં API Key ઉમેરો" else "Open Settings")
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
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
                    modifier = Modifier.weight(1f).testTag("sarthi_ai_input"),
                    placeholder = {
                        Text(if (isGu) "બોલો અથવા ટાઇપ કરો..." else "Speak or type to SARTHI AI...")
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val toSend = input.trim()
                        if (toSend.isNotEmpty()) {
                            input = ""
                            aiViewModel.sendMessage(
                                userText = toSend,
                                members = members,
                                events = events,
                                language = language,
                                familyProfiles = familyProfiles,
                                businesses = businesses,
                                communityRecords = communityRecords
                            )
                        }
                    },
                    enabled = !uiState.busy && input.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("sarthi_ai_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send to SARTHI AI",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SarthiChatBubble(
    msg: AiChatMessage,
    isGu: Boolean,
    language: AppLanguage,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onShare: () -> Unit,
    onOpenMember: (FamilyMember) -> Unit
) {
    val context = LocalContext.current
    val align = if (msg.fromUser) Alignment.CenterEnd else Alignment.CenterStart
    val bg = if (msg.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (msg.fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = align) {
            Card(
                modifier = Modifier.fillMaxWidth(0.90f),
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (msg.fromUser) 18.dp else 4.dp,
                    bottomEnd = if (msg.fromUser) 4.dp else 18.dp
                ),
                colors = CardDefaults.cardColors(containerColor = bg)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = if (msg.fromUser) {
                            if (isGu) "તમે" else "You"
                        } else {
                            if (isGu) "સારથી AI" else "SARTHI AI"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = fg.copy(alpha = 0.78f),
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = fg
                    )
                    if (!msg.fromUser) {
                        Spacer(Modifier.height(6.dp))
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
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (isSpeaking) {
                                        if (isGu) "રોકો" else "Stop"
                                    } else {
                                        if (isGu) "સાંભળો" else "Listen"
                                    },
                                    style = MaterialTheme.typography.labelSmall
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

        // Live Authorized Member Result Cards inside SARTHI AI
        if (!msg.fromUser && msg.matchedMembers.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Column(
                modifier = Modifier.fillMaxWidth(0.92f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                msg.matchedMembers.forEach { member ->
                    val primaryPhone = member.phone.ifBlank { member.whatsappNumber }
                    val whatsappPhone = member.whatsappNumber.ifBlank { member.phone }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMember(member) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                if (member.profilePhotoUri.isNotBlank()) {
                                    AsyncImage(
                                        model = member.profilePhotoUri,
                                        contentDescription = member.displayName(language),
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(
                                        text = member.displayName(language).take(1).uppercase(),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = member.displayName(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOf(
                                        member.primaryLocation(),
                                        member.profession.ifBlank { member.businessName },
                                        member.bloodGroup.takeIf { it != "UNKNOWN" }
                                    ).filter { !it.isNullOrBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (primaryPhone.isNotBlank()) {
                                IconButton(
                                    onClick = { ContactAndExportHelpers.dialPhone(context, primaryPhone) },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Call,
                                        contentDescription = "Call",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (whatsappPhone.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        ContactAndExportHelpers.openWhatsApp(
                                            context,
                                            whatsappPhone,
                                            if (isGu) "જય શ્રી કૃષ્ણ! બગલા પરિવાર એપમાંથી સંપર્ક." else "Namaste from Bagla Parivar app."
                                        )
                                    },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Chat,
                                        contentDescription = "WhatsApp",
                                        tint = Color(0xFF1B8A4B)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

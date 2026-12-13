package com.example.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.ContactAndExportHelpers
import com.example.domain.SarthiTextSanitizer
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiBotanicalWatermarkCanvas
import com.example.ui.components.NavinAiEditorialDocument
import com.example.ui.components.NavinAiEmerald
import com.example.ui.components.NavinAiEmeraldLight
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

                    Spacer(Modifier.width(8.dp))

                    // Top-right pill: "+ નવી ચેટ"
                    Surface(
                        onClick = {
                            stopSpeaking()
                            voiceNotice = null
                            input = ""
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
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "+ નવી ચેટ" else "+ New Chat",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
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

                    Spacer(Modifier.width(6.dp))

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
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "હિસ્ટ્રી" else "History",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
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
                                "પરિવારના દરેક સભ્ય માટે, દરેક ક્ષેત્રમાં મદદરૂપ..."
                            } else {
                                "Helpful for every family member, in every walk of life..."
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
                                text = msg.text,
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
                                        text = if (isGu) "Navin AI જવાબ તૈયાર કરી રહ્યું છે..." else "Navin AI is writing...",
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

            // 3. Clean Horizontal Suggestion Chips directly above the floating input pill
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp)
                    .testTag("sarthi_quick_ask_row"),
                contentPadding = PaddingValues(horizontal = 16.dp),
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

            // 4. Floating Pill Input Bar ('ગુજરાતીમાં બોલો અથવા પૂછો...') with Voice Mic & Forest Green Send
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
                        color = if (isInputFocused) {
                            NavinAiEmerald.copy(alpha = 0.70f)
                        } else {
                            if (isDark) NavinDarkChipBorder else borderColor
                        }
                    ),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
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

                        // Voice Microphone Button
                        IconButton(
                            onClick = { launchVoiceInput() },
                            enabled = !uiState.busy,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) NavinEditorialTableHeaderBgDark else NavinEditorialTableHeaderBg
                                )
                                .testTag("sarthi_ai_mic_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = if (isGu) "ગુજરાતી વોઇસ સર્ચ" else "Gujarati Voice Search",
                                tint = forestGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))

                        // Forest Green (#1E7E3E) Send Button
                        val canSend = !uiState.busy && input.isNotBlank()
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend) NavinAiEmerald
                                    else NavinAiEmerald.copy(alpha = if (isDark) 0.40f else 0.30f)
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

/**
 * Clean, understated user question pill aligned to the end — gives clear visual rhythm
 * before the full-width Notion-style AI document below.
 */
@Composable
private fun EditorialUserPromptBlock(
    text: String,
    isGu: Boolean,
    isDark: Boolean
) {
    @Suppress("DEPRECATION")
    val gujaratiSafePlatformStyle = remember { PlatformTextStyle(includeFontPadding = true) }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = 18.dp,
                bottomEnd = 4.dp
            ),
            color = if (isDark) Color(0xFF195E30) else NavinAiEmerald,
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = if (isGu) NotoSansGujaratiFamily else InterFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 24.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                    platformStyle = gujaratiSafePlatformStyle
                ),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 11.dp)
            )
        }
    }
}

/**
 * Full-width editorial/Notion-style AI response canvas (ZERO cramped chat bubble).
 * Renders structured headings (H2 charcoal, H3 terracotta), nested solid/hollow bullets,
 * horizontally scrollable warm-beige Markdown tables, and crisp 1.dp dividers directly on
 * the warm cream paper canvas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditorialAiDocumentBlock(
    msg: AiChatMessage,
    isGu: Boolean,
    isDark: Boolean,
    language: AppLanguage,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onOpenMember: (FamilyMember) -> Unit,
    onOpenInTree: (FamilyMember) -> Unit,
    onFollowUpClick: (String) -> Unit
) {
    val markdownContent = remember(msg.text) {
        SarthiTextSanitizer.normalizeEditorialMarkdown(msg.text)
    }
    val plainShareText = remember(msg.text) {
        SarthiTextSanitizer.sanitizeForDisplay(msg.text)
    }
    var copied by remember(msg.id) { mutableStateOf(false) }

    val forestGreen = if (isDark) NavinAiEmeraldLight else NavinAiEmerald
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else NavinEditorialMutedInk
    val dividerColor = if (isDark) NavinEditorialDividerDark else NavinEditorialDivider
    val borderColor = if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
    val uiFont = navinEditorialUiFontFamily(isGu)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("navin_ai_editorial_document_${msg.id}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Minimal Notion-style author strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NavinAiBanyanEmblem(
                size = 22.dp,
                showGoldenLeafAccents = false,
                contentDescriptionText = "Navin AI"
            )
            Text(
                text = "Navin AI",
                style = TextStyle(
                    fontFamily = NavinEditorialHeadingFamily,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.15.sp
                ),
                color = forestGreen
            )
        }

        // Full-width structured editorial Markdown document directly on the warm cream canvas
        NavinAiEditorialDocument(
            markdown = markdownContent,
            isDark = isDark,
            matchedMembers = msg.matchedMembers,
            matchedBusinesses = msg.matchedBusinesses
        )

        // Draft WhatsApp / Copy Action Bar when AI drafts an invitation, wish, or shradhanjali
        if (msg.isDraftMessage) {
            SarthiDraftShareBar(
                cleanText = plainShareText,
                language = language
            )
        }

        // Clean Editorial Utility Row: Listen, Replay, Copy, Share
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = if (isSpeaking) onStopSpeak else onSpeak,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Listen",
                    modifier = Modifier.size(16.dp),
                    tint = forestGreen
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isSpeaking) {
                        if (isGu) "રોકો" else "Stop"
                    } else {
                        if (isGu) "સાંભળો" else "Listen"
                    },
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = forestGreen
                )
            }
            TextButton(
                onClick = onSpeak,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Filled.Replay,
                    contentDescription = "Replay",
                    modifier = Modifier.size(15.dp),
                    tint = mutedInk
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isGu) "ફરી" else "Replay",
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = mutedInk
                )
            }
            TextButton(
                onClick = {
                    onCopy()
                    copied = true
                },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                    contentDescription = "Copy",
                    modifier = Modifier.size(15.dp),
                    tint = if (copied) forestGreen else mutedInk
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (copied) {
                        if (isGu) "કોપી થયું" else "Copied"
                    } else {
                        if (isGu) "કોપી" else "Copy"
                    },
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (copied) forestGreen else mutedInk
                )
            }
            TextButton(
                onClick = onShare,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    Icons.Filled.Share,
                    contentDescription = "Share",
                    modifier = Modifier.size(15.dp),
                    tint = mutedInk
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isGu) "શેર" else "Share",
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = mutedInk
                )
            }
        }

        // Interactive Member / Donor Cards with Call, WhatsApp & Family Tree Teleport
        if (msg.matchedMembers.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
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
        if (msg.matchedBusinesses.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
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

        // Context-Aware Follow-Up Chips
        if (msg.followUpChips.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                msg.followUpChips.forEach { chip ->
                    AssistChip(
                        onClick = { onFollowUpClick(chip) },
                        shape = RoundedCornerShape(99.dp),
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (isDark) Color(0xFF1A251F) else NavinEditorialCreamElevated
                        ),
                        border = BorderStroke(1.dp, borderColor),
                        label = {
                            Text(
                                text = chip,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = forestGreen
                            )
                        }
                    )
                }
            }
        }

        // Clean 1.dp editorial separator below the completed AI document turn
        HorizontalDivider(
            modifier = Modifier.padding(top = 6.dp),
            thickness = 1.dp,
            color = dividerColor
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
    val headingInk = if (isDark) Color(0xFFF3F1EA) else NavinEditorialCharcoal
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else NavinEditorialMutedInk
    val borderColor = if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
    val forestGreen = if (isDark) NavinAiEmeraldLight else NavinAiEmerald
    val uiFont = navinEditorialUiFontFamily(isGu)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (isDark) NavinDarkCanvasTop else NavinEditorialCream,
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
                    fontFamily = NavinEditorialHeadingFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = headingInk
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
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 14.sp,
                            lineHeight = 23.sp,
                            letterSpacing = 0.2.sp
                        ),
                        color = mutedInk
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
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF1A251F) else NavinEditorialCreamElevated,
                            border = BorderStroke(1.dp, borderColor)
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
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 14.sp,
                                            lineHeight = 21.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = headingInk,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${timeFormatter.format(Date(session.timestampMillis))} • ${session.messages.size} ${if (isGu) "સંદેશ" else "msgs"}",
                                        style = TextStyle(
                                            fontFamily = InterFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = mutedInk
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(session.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = if (isGu) "ડિલીટ કરો" else "Delete",
                                        tint = mutedInk,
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
                    fontFamily = uiFont,
                    color = forestGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )
}

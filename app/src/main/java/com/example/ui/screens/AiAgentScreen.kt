package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.ui.components.AgentAntiqueGold
import com.example.ui.components.AgentGoldBorder
import com.example.ui.components.AgentParchment
import com.example.ui.components.AgentSageDark
import com.example.ui.components.AgentSageDeep
import com.example.ui.components.AiAgentCardRenderer
import com.example.viewmodel.AiAgentMessage
import com.example.viewmodel.AiAgentViewModel

private data class AgentQuickStarter(
    val chipLabelGu: String,
    val chipLabelEn: String,
    val promptGu: String,
    val promptEn: String,
    val tag: String
)

private val AGENT_QUICK_STARTERS = listOf(
    AgentQuickStarter(
        chipLabelGu = "➕ સભ્ય ઉમેરો",
        chipLabelEn = "➕ Add Member",
        promptGu = "નવો સભ્ય ઉમેરો",
        promptEn = "Add a new family member",
        tag = "agent_chip_add_member"
    ),
    AgentQuickStarter(
        chipLabelGu = "🩸 બ્લડ ગ્રુપ શોધો",
        chipLabelEn = "🩸 Find Blood Group",
        promptGu = "O+ બ્લડ ગ્રુપ વાળા બધા સભ્યો બતાવો",
        promptEn = "Show all members with O+ blood group",
        tag = "agent_chip_blood"
    ),
    AgentQuickStarter(
        chipLabelGu = "🌳 સંબંધ શોધો",
        chipLabelEn = "🌳 Find Relation",
        promptGu = "બે પરિવાર સભ્યો વચ્ચેનો સંબંધ શોધો",
        promptEn = "Find family relationship between two members",
        tag = "agent_chip_relation"
    ),
    AgentQuickStarter(
        chipLabelGu = "🪪 ID કાર્ડ બનાવો",
        chipLabelEn = "🪪 Make ID Card",
        promptGu = "મારું બગલા પરિવાર ડિજિટલ ID કાર્ડ બનાવો",
        promptEn = "Generate Bagla Parivar Digital ID Card",
        tag = "agent_chip_id_card"
    ),
    AgentQuickStarter(
        chipLabelGu = "📲 WhatsApp મેસેજ",
        chipLabelEn = "📲 WhatsApp Msg",
        promptGu = "બગલા પરિવારના સ્નેહ મિલન માટે આદરપૂર્વકનો ગુજરાતી WhatsApp આમંત્રણ મેસેજ લખો",
        promptEn = "Draft a respectful Gujarati WhatsApp invitation for Bagla Parivar Sneh Milan",
        tag = "agent_chip_whatsapp"
    )
)

/**
 * Completely standalone "AI Agent" ("સ્માર્ટ પરિવાર સહાયક") screen for BAGLA PARIVAR.
 * Styled in Royal Heritage Organic Sage-Green (#1E4635), Warm Parchment (#F7F5EE),
 * and Antique Gold (#F8D988). Never shares state or UI with "Navin AI".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAgentScreen(
    agentViewModel: AiAgentViewModel,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    language: AppLanguage,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit,
    onSaveEvent: (FamilyEvent, () -> Unit) -> Unit,
    onOpenMember: (String) -> Unit,
    onOpenDigitalIdCard: (String) -> Unit,
    onHighlightPathInTree: (Set<String>, String) -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val uiState by agentViewModel.uiState.collectAsStateWithLifecycle()
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val screenBg = if (isDark) Color(0xFF0F1813) else AgentParchment

    var inputText by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        agentViewModel.refreshApiKeyStatus()
    }

    LaunchedEffect(uiState.messages.size, uiState.isThinking) {
        val total = uiState.messages.size + if (uiState.isThinking) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total)
        }
    }

    // Gujarati (gu-IN) Voice-to-Action Speech Launcher
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                inputText = ""
                agentViewModel.sendCommand(
                    rawInput = spoken,
                    members = members,
                    familyProfiles = familyProfiles,
                    language = language
                )
            }
        }
    }

    fun launchGujaratiVoiceCommand() {
        val langTag = if (isGu) "gu-IN" else "en-IN"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, langTag)
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isGu) "બોલો: ઉદા. 'થરાદના O+ બ્લડ ગ્રુપ વાળા સભ્યો બતાવો'" else "Speak your command for Bagla Parivar AI Agent"
            )
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            Toast.makeText(
                context,
                if (isGu) "આ ઉપકરણ પર વૉઇસ ટાઇપિંગ ઉપલબ્ધ નથી." else "Voice recognition is unavailable on this device.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun submitCurrentPrompt() {
        val clean = inputText.trim()
        if (clean.isEmpty() || uiState.isThinking) return
        inputText = ""
        agentViewModel.sendCommand(
            rawInput = clean,
            members = members,
            familyProfiles = familyProfiles,
            language = language
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AgentSageDeep,
                        titleContentColor = Color.White,
                        navigationIconContentColor = AgentAntiqueGold,
                        actionIconContentColor = AgentAntiqueGold
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(48.dp).testTag("ai_agent_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isGu) "પાછા જાઓ" else "Back"
                            )
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = AgentSageDark,
                                border = BorderStroke(1.2.dp, AgentAntiqueGold.copy(alpha = 0.8f)),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SmartToy,
                                        contentDescription = "AI Agent",
                                        tint = AgentAntiqueGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "AI Agent",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AgentAntiqueGold,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isGu) "સ્માર્ટ પરિવાર સહાયક • Auto Actions" else "Smart Family Agent • Auto Actions",
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        if (uiState.messages.isNotEmpty()) {
                            IconButton(
                                onClick = { agentViewModel.clearSession() },
                                modifier = Modifier.size(48.dp).testTag("ai_agent_clear_session")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = if (isGu) "નવું સત્ર" else "New Session"
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 1.5.dp, color = AgentAntiqueGold.copy(alpha = 0.65f))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            // 1. Quick-Action Starter Chips Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDark) Color(0xFF14211B) else Color(0xFFEFECE1))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AGENT_QUICK_STARTERS.forEach { starter ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isDark) Color(0xFF1D3026) else Color.White,
                        border = BorderStroke(1.dp, AgentGoldBorder.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(enabled = !uiState.isThinking) {
                                agentViewModel.sendCommand(
                                    rawInput = if (isGu) starter.promptGu else starter.promptEn,
                                    members = members,
                                    familyProfiles = familyProfiles,
                                    language = language
                                )
                            }
                            .testTag(starter.tag)
                    ) {
                        Text(
                            text = if (isGu) starter.chipLabelGu else starter.chipLabelEn,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) AgentAntiqueGold else AgentSageDeep,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // 2. Missing API Key Notice (only if neither in-app key nor BuildConfig key is present)
            if (uiState.missingApiKey) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isGu) "Gemini API Key સેટ નથી — સેટિંગ્સમાં Key ઉમેરો." else "Gemini API Key not set — configure in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenSettings) {
                            Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isGu) "સેટિંગ્સ" else "Settings")
                        }
                    }
                }
            }

            // 3. Conversation & Interactive Tool Cards Stream
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.messages.isEmpty()) {
                    item(key = "agent_welcome_hero") {
                        AgentWelcomeHeroCard(
                            isGu = isGu,
                            isDark = isDark,
                            memberCount = members.size,
                            onRunSample = { prompt ->
                                agentViewModel.sendCommand(
                                    rawInput = prompt,
                                    members = members,
                                    familyProfiles = familyProfiles,
                                    language = language
                                )
                            }
                        )
                    }
                }

                items(uiState.messages, key = { it.id }) { msg ->
                    AgentMessageBubbleWithCards(
                        message = msg,
                        language = language,
                        isDark = isDark,
                        onOpenMember = onOpenMember,
                        onOpenDigitalIdCard = onOpenDigitalIdCard,
                        onHighlightPathInTree = onHighlightPathInTree,
                        onConfirmAddMember = { draft ->
                            agentViewModel.confirmAddMemberDraft(draft, onSaveMember, language)
                        },
                        onCancelAddMember = { draftId ->
                            agentViewModel.cancelAddMemberDraft(draftId)
                        },
                        onConfirmCreateEvent = { draft ->
                            agentViewModel.confirmCreateEventDraft(draft, onSaveEvent, language)
                        },
                        onCancelCreateEvent = { draftId ->
                            agentViewModel.cancelCreateEventDraft(draftId)
                        }
                    )
                }

                if (uiState.isThinking) {
                    item(key = "agent_thinking_indicator") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isDark) Color(0xFF1A2A22) else Color.White)
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.2.dp,
                                color = AgentSageDeep
                            )
                            Text(
                                text = uiState.activeStepLabel.ifBlank {
                                    if (isGu) "AI Agent કાર્ય કરી રહ્યું છે..." else "AI Agent is working..."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) AgentAntiqueGold else AgentSageDeep
                            )
                        }
                    }
                }

                uiState.errorMessage?.let { err ->
                    item(key = "agent_error_banner") {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { agentViewModel.dismissError() }) {
                                    Text(if (isGu) "બંધ કરો" else "Dismiss")
                                }
                            }
                        }
                    }
                }
            }

            // 4. Bottom Command Bar with Gujarati Voice-to-Action Mic & Send Button
            Surface(
                color = if (isDark) Color(0xFF13201A) else Color.White,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Gujarati Voice-to-Action Microphone Button
                    Surface(
                        shape = CircleShape,
                        color = AgentSageDeep,
                        border = BorderStroke(1.2.dp, AgentAntiqueGold.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !uiState.isThinking) { launchGujaratiVoiceCommand() }
                            .testTag("ai_agent_voice_mic_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = if (isGu) "ગુજરાતી વૉઇસ કમાન્ડ" else "Gujarati Voice Command",
                                tint = AgentAntiqueGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = {
                            Text(
                                text = if (isGu) "બોલો અથવા લખો (દા.ત. થરાદના O+ સભ્યો)..." else "Ask AI Agent to search, add, or draft...",
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        singleLine = false,
                        maxLines = 3,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AgentSageDeep,
                            unfocusedBorderColor = AgentGoldBorder.copy(alpha = 0.65f),
                            focusedContainerColor = if (isDark) Color(0xFF1A2A22) else AgentParchment,
                            unfocusedContainerColor = if (isDark) Color(0xFF1A2A22) else AgentParchment
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitCurrentPrompt() }),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_agent_command_input")
                    )

                    Surface(
                        shape = CircleShape,
                        color = if (inputText.isNotBlank() && !uiState.isThinking) AgentSageDeep else AgentSageDeep.copy(alpha = 0.4f),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = inputText.isNotBlank() && !uiState.isThinking) { submitCurrentPrompt() }
                            .testTag("ai_agent_send_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = if (isGu) "મોકલો" else "Send",
                                tint = AgentAntiqueGold,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AgentWelcomeHeroCard(
    isGu: Boolean,
    isDark: Boolean,
    memberCount: Int,
    onRunSample: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.2.dp, AgentGoldBorder.copy(alpha = 0.8f)),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(AgentSageDeep, AgentSageDark)))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = CircleShape,
                    color = AgentAntiqueGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, AgentAntiqueGold),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = AgentAntiqueGold, modifier = Modifier.size(24.dp))
                    }
                }
                Column {
                    Text(
                        text = if (isGu) "જય શ્રી કૃષ્ણ! હું છું AI Agent" else "Jai Shri Krishna! Meet AI Agent",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = AgentAntiqueGold
                    )
                    Text(
                        text = if (isGu) "બગલા પરિવારના $memberCount સભ્યો સાથે સીધા Auto Actions" else "Live Auto Actions across $memberCount Bagla Parivar members",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            Text(
                text = if (isGu) {
                    "તમે ગુજરાતીમાં બોલીને કે લખીને સભ્યો શોધી શકો, સંબંધ જાણી શકો, નવા સભ્ય કે પ્રસંગ સેવ કરી શકો, ડિજિટલ ID કાર્ડ બનાવી શકો અને WhatsApp આમંત્રણ તૈયાર કરી શકો."
                } else {
                    "Speak in Gujarati or type to search members, check exact relationships, save new members or events with confirmation, generate Digital ID cards, and draft WhatsApp messages."
                },
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = Color.White.copy(alpha = 0.94f)
            )

            val examples = if (isGu) {
                listOf(
                    "થરાદના O+ બ્લડ ગ્રુપ વાળા સભ્યો બતાવો",
                    "લગ્ન પ્રસંગ માટે ગુજરાતી WhatsApp આમંત્રણ લખો"
                )
            } else {
                listOf(
                    "Show members with O+ blood group",
                    "Draft a respectful Gujarati wedding invitation for WhatsApp"
                )
            }
            examples.forEach { sample ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.12f),
                    border = BorderStroke(0.8.dp, AgentAntiqueGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onRunSample(sample) }
                ) {
                    Text(
                        text = "✨ \"$sample\"",
                        fontSize = 12.5.sp,
                        color = AgentAntiqueGold,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AgentMessageBubbleWithCards(
    message: AiAgentMessage,
    language: AppLanguage,
    isDark: Boolean,
    onOpenMember: (String) -> Unit,
    onOpenDigitalIdCard: (String) -> Unit,
    onHighlightPathInTree: (Set<String>, String) -> Unit,
    onConfirmAddMember: (com.example.ai.AgentCardPayload.PrepareAddMemberCard) -> Unit,
    onCancelAddMember: (String) -> Unit,
    onConfirmCreateEvent: (com.example.ai.AgentCardPayload.CreateEventCard) -> Unit,
    onCancelCreateEvent: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (message.isUser) 18.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 18.dp
            ),
            color = if (message.isUser) AgentSageDeep else (if (isDark) Color(0xFF1A2A22) else Color.White),
            border = if (message.isUser) null else BorderStroke(1.dp, AgentGoldBorder.copy(alpha = 0.45f)),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 21.sp,
                    color = if (message.isUser) Color.White else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        message.cards.forEach { card ->
            AiAgentCardRenderer(
                card = card,
                language = language,
                isDark = isDark,
                onOpenMember = onOpenMember,
                onOpenDigitalIdCard = onOpenDigitalIdCard,
                onHighlightPathInTree = onHighlightPathInTree,
                onConfirmAddMember = onConfirmAddMember,
                onCancelAddMember = onCancelAddMember,
                onConfirmCreateEvent = onConfirmCreateEvent,
                onCancelCreateEvent = onCancelCreateEvent
            )
        }
    }
}

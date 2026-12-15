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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AgentCardPayload
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.ui.components.AgentNotionBorderDark
import com.example.ui.components.AgentNotionBorderLight
import com.example.ui.components.AgentNotionCardDark
import com.example.ui.components.AgentNotionSubsurfaceDark
import com.example.ui.components.AgentNotionSubsurfaceLight
import com.example.ui.components.AgentParchment
import com.example.ui.components.AgentSageDeep
import com.example.ui.components.AgentSageTintDark
import com.example.ui.components.AiAgentCardRenderer
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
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
        chipLabelGu = "+ સભ્ય ઉમેરો",
        chipLabelEn = "+ Add Member",
        promptGu = "નવો સભ્ય ઉમેરો",
        promptEn = "Add a new family member",
        tag = "agent_chip_add_member"
    ),
    AgentQuickStarter(
        chipLabelGu = "બ્લડ ગ્રુપ શોધો",
        chipLabelEn = "Find Blood Group",
        promptGu = "O+ બ્લડ ગ્રુપ વાળા બધા સભ્યો બતાવો",
        promptEn = "Show all members with O+ blood group",
        tag = "agent_chip_blood"
    ),
    AgentQuickStarter(
        chipLabelGu = "સંબંધ શોધો",
        chipLabelEn = "Find Relation",
        promptGu = "બે પરિવાર સભ્યો વચ્ચેનો સંબંધ શોધો",
        promptEn = "Find family relationship between two members",
        tag = "agent_chip_relation"
    ),
    AgentQuickStarter(
        chipLabelGu = "ID કાર્ડ",
        chipLabelEn = "ID Card",
        promptGu = "મારું બગલા પરિવાર ડિજિટલ ID કાર્ડ બનાવો",
        promptEn = "Generate Bagla Parivar Digital ID Card",
        tag = "agent_chip_id_card"
    ),
    AgentQuickStarter(
        chipLabelGu = "WhatsApp મેસેજ",
        chipLabelEn = "WhatsApp Msg",
        promptGu = "બગલા પરિવારના સ્નેહ મિલન માટે આદરપૂર્વકનો ગુજરાતી WhatsApp આમંત્રણ મેસેજ લખો",
        promptEn = "Draft a respectful Gujarati WhatsApp invitation for Bagla Parivar Sneh Milan",
        tag = "agent_chip_whatsapp"
    )
)

/**
 * Completely standalone "AI Agent" ("સ્માર્ટ પરિવાર સહાયક") screen for BAGLA PARIVAR.
 * Styled in the app's clean Notion-inspired Royal Sage-Green (#1E4635) and crisp white card aesthetic.
 * Never shares state or UI with "Navin AI".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAgentScreen(
    agentViewModel: AiAgentViewModel,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    language: AppLanguage,
    isAdmin: Boolean = false,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit,
    onBulkUpdateMembers: (List<String>, String, String, (Result<Int>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(0)) },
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

    val screenBg = if (isDark) Color(0xFF121614) else AgentParchment
    val cardBg = if (isDark) AgentNotionCardDark else Color.White
    val cardBorder = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val inputTextColor = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val placeholderColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF6B7B74)
    val inputContainerColor = if (isDark) Color(0xFF1A201D) else Color(0xFFF8FAF9)
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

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
                    language = language,
                    isAdmin = isAdmin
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
            language = language,
            isAdmin = isAdmin
        )
    }

    // Only apply Top & Horizontal insets on Scaffold so bottom IME + navigationBars are handled ONCE
    // by the root Column below — eliminating the double-IME blank gap bug when the keyboard opens.
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = screenBg,
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = AgentSageDeep,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White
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
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SmartToy,
                                        contentDescription = "AI Agent",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "AI Agent",
                                    fontFamily = InterFontFamily,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isGu) "સ્માર્ટ પરિવાર સહાયક" else "Smart Family Assistant",
                                    fontFamily = uiFont,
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
                HorizontalDivider(thickness = 1.dp, color = Color.Black.copy(alpha = 0.08f))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
        ) {
            // 1. Sleek Notion-Style Quick-Action Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDark) Color(0xFF161B18) else Color(0xFFF2F5F3))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AGENT_QUICK_STARTERS.forEach { starter ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !uiState.isThinking) {
                                agentViewModel.sendCommand(
                                    rawInput = if (isGu) starter.promptGu else starter.promptEn,
                                    members = members,
                                    familyProfiles = familyProfiles,
                                    language = language,
                                    isAdmin = isAdmin
                                )
                            }
                            .testTag(starter.tag)
                    ) {
                        Text(
                            text = if (isGu) starter.chipLabelGu else starter.chipLabelEn,
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = inputTextColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = cardBorder)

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

            // 3. Conversation & Interactive Tool Cards Stream (expands cleanly above the keyboard)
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
                            isAdmin = isAdmin,
                            memberCount = members.size,
                            onRunSample = { prompt ->
                                agentViewModel.sendCommand(
                                    rawInput = prompt,
                                    members = members,
                                    familyProfiles = familyProfiles,
                                    language = language,
                                    isAdmin = isAdmin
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
                        },
                        onConfirmBulkUpdate = { draft ->
                            agentViewModel.confirmBulkUpdateDraft(
                                draft = draft,
                                isAdmin = isAdmin,
                                onBulkUpdateMembers = onBulkUpdateMembers,
                                language = language
                            )
                        },
                        onCancelBulkUpdate = { draftId ->
                            agentViewModel.cancelBulkUpdateDraft(draftId)
                        }
                    )
                }

                if (uiState.isThinking) {
                    item(key = "agent_thinking_indicator") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = cardBg,
                            border = BorderStroke(1.dp, cardBorder)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
                                    color = if (isDark) AgentSageTintDark else AgentSageDeep
                                )
                            }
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

            // 4. Bottom Message Input Bar — anchored cleanly directly above the soft keyboard
            Surface(
                color = cardBg,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = cardBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Gujarati Voice-to-Action Microphone Button
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                            border = BorderStroke(1.dp, cardBorder),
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
                                    tint = if (isDark) AgentSageTintDark else AgentSageDeep,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            textStyle = TextStyle(
                                color = inputTextColor,
                                fontFamily = uiFont,
                                fontSize = 14.5.sp,
                                lineHeight = 20.sp
                            ),
                            placeholder = {
                                Text(
                                    text = if (isGu) "બોલો અથવા લખો (દા.ત. થરાદના O+ સભ્યો)..." else "Ask AI Agent to search, add, or update...",
                                    fontFamily = uiFont,
                                    fontSize = 13.5.sp,
                                    color = placeholderColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = false,
                            maxLines = 4,
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = inputTextColor,
                                unfocusedTextColor = inputTextColor,
                                cursorColor = AgentSageDeep,
                                focusedBorderColor = AgentSageDeep,
                                unfocusedBorderColor = cardBorder,
                                focusedContainerColor = inputContainerColor,
                                unfocusedContainerColor = inputContainerColor,
                                focusedPlaceholderColor = placeholderColor,
                                unfocusedPlaceholderColor = placeholderColor
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { submitCurrentPrompt() }),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .testTag("ai_agent_command_input")
                        )

                        Surface(
                            shape = CircleShape,
                            color = if (inputText.isNotBlank() && !uiState.isThinking) {
                                AgentSageDeep
                            } else {
                                AgentSageDeep.copy(alpha = 0.35f)
                            },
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
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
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
private fun AgentWelcomeHeroCard(
    isGu: Boolean,
    isDark: Boolean,
    isAdmin: Boolean,
    memberCount: Int,
    onRunSample: (String) -> Unit
) {
    val cardBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val textPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val textMuted = if (isDark) Color(0xFFA7B5AE) else Color(0xFF56665F)
    val sampleBg = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = AgentSageDeep,
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isGu) "જય શ્રી કૃષ્ણ! હું છું AI Agent" else "Jai Shri Krishna! Meet AI Agent",
                        fontFamily = uiFont,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimary
                    )
                    Text(
                        text = if (isGu) {
                            "બગલા પરિવારના $memberCount સભ્યો સાથે સ્માર્ટ સહાયક"
                        } else {
                            "Smart assistant across $memberCount Bagla Parivar members"
                        },
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        color = textMuted
                    )
                }
            }

            Text(
                text = if (isGu) {
                    "ગુજરાતીમાં બોલીને કે લખીને સભ્યો શોધો, સંબંધ જાણો, નવા સભ્ય કે પ્રસંગ સેવ કરો, ડિજિટલ ID કાર્ડ બનાવો અને WhatsApp આમંત્રણ તૈયાર કરો."
                } else {
                    "Speak in Gujarati or type to search members, check relationships, save new members or events, generate Digital ID cards, and draft WhatsApp messages."
                },
                fontFamily = uiFont,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = textMuted
            )

            val examples = remember(isGu, isAdmin) {
                if (isGu) {
                    buildList {
                        add("થરાદના O+ બ્લડ ગ્રુપ વાળા સભ્યો બતાવો")
                        add("લગ્ન પ્રસંગ માટે ગુજરાતી WhatsApp આમંત્રણ લખો")
                        if (isAdmin) {
                            add("ખાલી ગામ વાળા સભ્યોમાં ગામ 'રાણેસરી' ઉમેરો")
                        }
                    }
                } else {
                    buildList {
                        add("Show members with O+ blood group")
                        add("Draft a respectful Gujarati wedding invitation for WhatsApp")
                        if (isAdmin) {
                            add("Update empty village to 'Ranesari' for all members")
                        }
                    }
                }
            }
            examples.forEach { sample ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = sampleBg,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onRunSample(sample) }
                ) {
                    Text(
                        text = "\"$sample\"",
                        fontFamily = uiFont,
                        fontSize = 12.5.sp,
                        color = if (isDark) AgentSageTintDark else AgentSageDeep,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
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
    onConfirmAddMember: (AgentCardPayload.PrepareAddMemberCard) -> Unit,
    onCancelAddMember: (String) -> Unit,
    onConfirmCreateEvent: (AgentCardPayload.CreateEventCard) -> Unit,
    onCancelCreateEvent: (String) -> Unit,
    onConfirmBulkUpdate: (AgentCardPayload.BulkUpdateMembersCard) -> Unit,
    onCancelBulkUpdate: (String) -> Unit
) {
    val cardBorder = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val replyBg = if (isDark) AgentNotionCardDark else Color.White
    val replyInk = if (isDark) Color(0xFFF1F5F3) else Color(0xFF1A2420)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (message.isUser) 16.dp else 4.dp,
                bottomEnd = if (message.isUser) 4.dp else 16.dp
            ),
            color = if (message.isUser) AgentSageDeep else replyBg,
            border = if (message.isUser) null else BorderStroke(1.dp, cardBorder),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 21.sp,
                    color = if (message.isUser) Color.White else replyInk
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
                onCancelCreateEvent = onCancelCreateEvent,
                onConfirmBulkUpdate = onConfirmBulkUpdate,
                onCancelBulkUpdate = onCancelBulkUpdate
            )
        }
    }
}

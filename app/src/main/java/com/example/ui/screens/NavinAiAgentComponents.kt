package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AgentCardPayload
import com.example.ai.AgentDraftStatus
import com.example.data.AppLanguage
import com.example.ui.components.AgentNotionBorderDark
import com.example.ui.components.AgentNotionBorderLight
import com.example.ui.components.AgentNotionCardDark
import com.example.ui.components.AgentNotionSubsurfaceDark
import com.example.ui.components.AgentNotionSubsurfaceLight
import com.example.ui.components.AgentSageDeep
import com.example.ui.components.AgentSageTintDark
import com.example.ui.components.AiAgentCardRenderer
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinEditorialCharcoal
import com.example.ui.components.NavinEditorialMutedInk
import com.example.ui.components.NavinEditorialTableBorder
import com.example.ui.components.NavinEditorialTableBorderDark
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.viewmodel.AiAgentMessage
import com.example.viewmodel.AiAgentUiState

enum class NavinAiWorkspaceMode {
    CHAT,
    AGENT
}

data class NavinAiQuickStarter(
    val chipLabelGu: String,
    val chipLabelEn: String,
    val promptGu: String,
    val promptEn: String,
    val tag: String
)

internal val NAVIN_AGENT_QUICK_STARTERS = listOf(
    NavinAiQuickStarter(
        chipLabelGu = "👥 સભ્યો",
        chipLabelEn = "👥 Members",
        promptGu = "બગલા પરિવારના સભ્યોની યાદી બતાવો",
        promptEn = "Show Bagla Parivar family members",
        tag = "agent_chip_members"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "🩸 બ્લડ ગ્રુપ",
        chipLabelEn = "🩸 Blood Group",
        promptGu = "O+ બ્લડ ગ્રુપ વાળા બધા સભ્યો બતાવો",
        promptEn = "Show all members with O+ blood group",
        tag = "agent_chip_blood"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "🪪 ID કાર્ડ",
        chipLabelEn = "🪪 ID Card",
        promptGu = "મારું બગલા પરિવાર ડિજિટલ ID કાર્ડ બનાવો",
        promptEn = "Generate Bagla Parivar Digital ID Card",
        tag = "agent_chip_id_card"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "📍 નકશો / રસ્તો",
        chipLabelEn = "📍 Maps",
        promptGu = "નજીકની હોસ્પિટલ Google Maps પર બતાવો",
        promptEn = "Find nearby hospitals on Google Maps",
        tag = "agent_chip_maps"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "🌤️ હવામાન",
        chipLabelEn = "🌤️ Weather",
        promptGu = "પાલનપુર નું આજનું હવામાન બતાવો",
        promptEn = "Show live weather for Palanpur",
        tag = "agent_chip_weather"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "🚌 પ્રવાસ",
        chipLabelEn = "🚌 Travel",
        promptGu = "અમદાવાદ થી અંબાજી જવા માટે બસ, ટ્રેન અને હોટેલ બુકિંગ બતાવો",
        promptEn = "Plan trip from Ahmedabad to Ambaji with train, bus, and hotel bookings",
        tag = "agent_chip_travel"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "📝 નોંધ",
        chipLabelEn = "📝 Notes",
        promptGu = "મારી સાચવેલી નોંધો બતાવો",
        promptEn = "Show my saved smart notes",
        tag = "agent_chip_notes"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "📧 Gmail",
        chipLabelEn = "📧 Gmail",
        promptGu = "મારા તાજેતરના Gmail ઈમેલ્સનો સારાંશ બતાવો",
        promptEn = "Summarize my recent Gmail inbox emails",
        tag = "agent_chip_gmail"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "⏰ એલાર્મ",
        chipLabelEn = "⏰ Alarm",
        promptGu = "સવારે 6:30 નો એલાર્મ સેટ કરો",
        promptEn = "Set an alarm for 6:30 AM",
        tag = "agent_chip_alarm"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "🔦 ટોર્ચ",
        chipLabelEn = "🔦 Torch",
        promptGu = "ફોનની ટોર્ચ ચાલુ કરો",
        promptEn = "Turn on phone flashlight",
        tag = "agent_chip_torch"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "+ સભ્ય ઉમેરો",
        chipLabelEn = "+ Add Member",
        promptGu = "નવો સભ્ય ઉમેરો",
        promptEn = "Add a new family member",
        tag = "agent_chip_add_member"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "સંબંધ શોધો",
        chipLabelEn = "Find Relation",
        promptGu = "બે પરિવાર સભ્યો વચ્ચેનો સંબંધ શોધો",
        promptEn = "Find family relationship between two members",
        tag = "agent_chip_relation"
    ),
    NavinAiQuickStarter(
        chipLabelGu = "WhatsApp મેસેજ",
        chipLabelEn = "WhatsApp Msg",
        promptGu = "બગલા પરિવારના સ્નેહ મિલન માટે આદરપૂર્વકનો ગુજરાતી WhatsApp આમંત્રણ મેસેજ લખો",
        promptEn = "Draft a respectful Gujarati WhatsApp invitation for Bagla Parivar Sneh Milan",
        tag = "agent_chip_whatsapp"
    )
)

@Composable
internal fun NavinAiWorkspaceModeToggle(
    selectedMode: NavinAiWorkspaceMode,
    isGu: Boolean,
    isDark: Boolean,
    onSelectMode: (NavinAiWorkspaceMode) -> Unit
) {
    val containerBg = if (isDark) Color(0xFF1A211D) else Color(0xFFECE9DF)
    val borderCol = if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
    val activeBg = RoyalSageGreen
    val inactiveInk = if (isDark) Color(0xFFC5D0CA) else NavinEditorialCharcoal
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

    @Suppress("DEPRECATION")
    val safePlatformStyle = remember { PlatformTextStyle(includeFontPadding = true) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerBg,
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isChat = selectedMode == NavinAiWorkspaceMode.CHAT
            val isAgent = selectedMode == NavinAiWorkspaceMode.AGENT

            Surface(
                onClick = { onSelectMode(NavinAiWorkspaceMode.CHAT) },
                shape = RoundedCornerShape(11.dp),
                color = if (isChat) activeBg else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(38.dp)
                    .testTag("navin_mode_chat")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isGu) "💬 સામાન્ય ચેટ" else "💬 Normal Chat",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            platformStyle = safePlatformStyle
                        ),
                        color = if (isChat) Color.White else inactiveInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = { onSelectMode(NavinAiWorkspaceMode.AGENT) },
                shape = RoundedCornerShape(11.dp),
                color = if (isAgent) activeBg else Color.Transparent,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .height(38.dp)
                    .testTag("navin_mode_agent")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavinAiBanyanEmblem(
                        size = 20.dp,
                        showGoldenLeafAccents = false,
                        borderColor = if (isAgent) Color.White.copy(alpha = 0.42f) else null,
                        isDark = isDark,
                        contentDescriptionText = null
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGu) "સ્માર્ટ એજન્ટ" else "Smart Agent",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            platformStyle = safePlatformStyle
                        ),
                        color = if (isAgent) Color.White else inactiveInk,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun NavinAiQuickActionStrip(
    isGu: Boolean,
    isDark: Boolean,
    enabled: Boolean,
    onSelectStarter: (NavinAiQuickStarter) -> Unit
) {
    val pillBg = if (isDark) Color(0xFF1F2421) else Color.White
    val pillBorder = if (isDark) RoyalSageGreenDarkAccent.copy(alpha = 0.45f) else NavinEditorialTableBorder
    val pillTextInk = if (isDark) Color(0xFFF3F1EA) else NavinEditorialCharcoal
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .testTag("navin_ai_quick_shortcuts_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NAVIN_AGENT_QUICK_STARTERS.forEach { starter ->
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = pillBg,
                border = BorderStroke(1.dp, pillBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = enabled) { onSelectStarter(starter) }
                    .testTag(starter.tag)
            ) {
                Text(
                    text = if (isGu) starter.chipLabelGu else starter.chipLabelEn,
                    fontFamily = uiFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = pillTextInk,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
internal fun NavinAiAgentWorkspaceStream(
    uiState: AiAgentUiState,
    listState: LazyListState,
    isGu: Boolean,
    isDark: Boolean,
    isAdmin: Boolean,
    memberCount: Int,
    language: AppLanguage,
    modifier: Modifier = Modifier,
    onRunPrompt: (String) -> Unit,
    onOpenMember: (String) -> Unit,
    onOpenDigitalIdCard: (String) -> Unit,
    onHighlightPathInTree: (Set<String>, String) -> Unit,
    onConfirmAddMember: (AgentCardPayload.PrepareAddMemberCard) -> Unit,
    onCancelAddMember: (String) -> Unit,
    onConfirmCreateEvent: (AgentCardPayload.CreateEventCard) -> Unit,
    onCancelCreateEvent: (String) -> Unit,
    onConfirmBulkUpdate: (AgentCardPayload.BulkUpdateMembersCard) -> Unit,
    onCancelBulkUpdate: (String) -> Unit,
    onConnectGmail: (String, String) -> Unit,
    onConfirmSendEmail: (AgentCardPayload.ComposeEmailConfirmationCard, String, String, String) -> Unit,
    onCancelComposeEmail: (String) -> Unit,
    onConfirmSaveNote: (AgentCardPayload.SmartNoteCard, String, String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onCancelNote: (String) -> Unit,
    onRequestContactsPermission: (String, String) -> Unit,
    onPlaceCall: (String) -> Unit,
    onUpdatePersonalCardStatus: (String, AgentDraftStatus, String) -> Unit,
    onOpenApiKeyDialog: () -> Unit,
    onDismissError: () -> Unit
) {
    val cardBg = if (isDark) AgentNotionCardDark else Color.White
    val cardBorder = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val accentInk = if (isDark) AgentSageTintDark else AgentSageDeep
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else NavinEditorialMutedInk
    val sampleBg = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.messages.isEmpty()) {
            item(key = "navin_agent_welcome_hero") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("navin_agent_welcome_card"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, cardBorder),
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
                            NavinAiBanyanEmblem(
                                size = 42.dp,
                                showGoldenLeafAccents = true,
                                isDark = isDark,
                                contentDescriptionText = "Navin AI Agent"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isGu) "Navin AI • સ્માર્ટ પરિવાર એજન્ટ" else "Navin AI • Smart Family Agent",
                                    fontFamily = uiFont,
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFFF3F1EA) else NavinEditorialCharcoal
                                )
                                Text(
                                    text = if (isGu) {
                                        "બગલા પરિવારના $memberCount સભ્યો સાથે સ્માર્ટ એક્શન સહાયક"
                                    } else {
                                        "Action-ready assistant across $memberCount Bagla Parivar members"
                                    },
                                    fontFamily = uiFont,
                                    fontSize = 12.sp,
                                    color = mutedInk
                                )
                            }
                        }

                        Text(
                            text = if (isGu) {
                                "ગુજરાતીમાં બોલીને કે લખીને પરિવાર સભ્યો શોધો (📞 કોલ • 💬 WhatsApp • 🪪 ID), ડિજિટલ ID કાર્ડ બનાવો, Google Maps, ટ્રેન/બસ/હોટેલ પ્રવાસ, Gmail, સ્માર્ટ નોટ્સ, એલાર્મ અને લાઇવ હવામાન તુરંત ચલાવો."
                            } else {
                                "Speak in Gujarati or type to search members (📞 Call • 💬 WhatsApp • 🪪 ID), generate Digital ID cards, open Google Maps, plan Travel, check Gmail, Smart Notes, Alarms, and live Weather."
                            },
                            fontFamily = uiFont,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = mutedInk
                        )

                        val examples = remember(isGu, isAdmin) {
                            if (isGu) {
                                buildList {
                                    add("થરાદના O+ બ્લડ ગ્રુપ વાળા સભ્યો બતાવો")
                                    add("પાલનપુર નું આજનું હવામાન બતાવો")
                                    add("અમદાવાદ થી અંબાજી જવા માટે બસ અને ટ્રેન બુકિંગ બતાવો")
                                    if (isAdmin) {
                                        add("ખાલી ગામ વાળા સભ્યોમાં ગામ 'રાણેસરી' ઉમેરો")
                                    }
                                }
                            } else {
                                buildList {
                                    add("Show members with O+ blood group in Tharad")
                                    add("Show live weather in Palanpur today")
                                    add("Plan Ahmedabad to Ambaji trip with train & bus bookings")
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
                                border = BorderStroke(1.dp, cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onRunPrompt(sample) }
                            ) {
                                Text(
                                    text = "\"$sample\"",
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    color = accentInk,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        items(uiState.messages, key = { it.id }) { msg ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!msg.isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NavinAiBanyanEmblem(
                            size = 22.dp,
                            showGoldenLeafAccents = false,
                            isDark = isDark,
                            contentDescriptionText = "Navin AI"
                        )
                        Text(
                            text = "Navin AI",
                            style = TextStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = accentInk
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (msg.isUser) 16.dp else 4.dp,
                        bottomEnd = if (msg.isUser) 4.dp else 16.dp
                    ),
                    color = if (msg.isUser) RoyalSageGreen else cardBg,
                    border = if (msg.isUser) null else BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.widthIn(max = 330.dp)
                ) {
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = uiFont,
                        lineHeight = 21.sp,
                        color = if (msg.isUser) Color.White else if (isDark) Color(0xFFF1F5F3) else Color(0xFF1A2420),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }

                msg.cards.forEach { card ->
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
                        onCancelBulkUpdate = onCancelBulkUpdate,
                        onConnectGmail = onConnectGmail,
                        onConfirmSendEmail = onConfirmSendEmail,
                        onCancelComposeEmail = onCancelComposeEmail,
                        onConfirmSaveNote = onConfirmSaveNote,
                        onDeleteNote = onDeleteNote,
                        onCancelNote = onCancelNote,
                        onRequestContactsPermission = onRequestContactsPermission,
                        onPlaceCall = onPlaceCall,
                        onUpdatePersonalCardStatus = onUpdatePersonalCardStatus
                    )
                }
            }
        }

        if (uiState.isThinking) {
            item(key = "navin_agent_thinking_indicator") {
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
                        NavinAiBanyanEmblem(
                            size = 22.dp,
                            showGoldenLeafAccents = false,
                            isDark = isDark,
                            contentDescriptionText = null
                        )
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = RoyalSageGreen
                        )
                        Text(
                            text = uiState.activeStepLabel.ifBlank {
                                if (isGu) "સ્માર્ટ એજન્ટ કાર્યવાહી કરી રહ્યું છે..." else "Smart Agent is running..."
                            },
                            fontFamily = uiFont,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = accentInk
                        )
                    }
                }
            }
        }

        uiState.errorMessage?.let { err ->
            item(key = "navin_agent_error_banner") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = err,
                            fontFamily = uiFont,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (uiState.missingApiKey) {
                                Button(
                                    onClick = onOpenApiKeyDialog,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalSageGreen,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text(if (isGu) "🔑 API Key ઉમેરો" else "🔑 Add API Key")
                                }
                            }
                            TextButton(onClick = onDismissError) {
                                Text(if (isGu) "બંધ કરો" else "Dismiss")
                            }
                        }
                    }
                }
            }
        }
    }
}

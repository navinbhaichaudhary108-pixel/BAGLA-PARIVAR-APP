package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.SarthiTextSanitizer
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiDeepSage
import com.example.ui.components.NavinAiEditorialDocument
import com.example.ui.components.NavinAiEmerald
import com.example.ui.components.NavinAiEmeraldLight
import com.example.ui.components.NavinAiGeneratedImageCard
import com.example.ui.components.NavinAiPdfExportBanner
import com.example.ui.components.NavinAiUserAttachmentPreview
import com.example.ui.components.NavinDarkCanvasTop
import com.example.ui.components.NavinEditorialCharcoal
import com.example.ui.components.NavinEditorialCream
import com.example.ui.components.NavinEditorialCreamElevated
import com.example.ui.components.NavinEditorialDivider
import com.example.ui.components.NavinEditorialDividerDark
import com.example.ui.components.NavinEditorialMutedInk
import com.example.ui.components.NavinEditorialTableBorder
import com.example.ui.components.NavinEditorialTableBorderDark
import com.example.ui.components.SarthiBusinessResultCard
import com.example.ui.components.SarthiDraftShareBar
import com.example.ui.components.SarthiMemberResultCard
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinEditorialHeadingFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.navinEditorialUiFontFamily
import com.example.viewmodel.AiChatMessage
import com.example.viewmodel.AiChatSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Clean, understated user question pill aligned to the end — gives clear visual rhythm
 * before the full-width Notion-style AI document below.
 */
@Composable
internal fun EditorialUserPromptBlock(
    msg: AiChatMessage,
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
            color = if (isDark) Color(0xFF195E30) else NavinAiDeepSage,
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                NavinAiUserAttachmentPreview(
                    attachedImageUri = msg.attachedImageUri,
                    attachedFileName = msg.attachedFileName,
                    isGu = isGu
                )
                Text(
                    text = msg.text,
                    style = TextStyle(
                        fontFamily = if (isGu) NotoSansGujaratiFamily else InterFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 24.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.2.sp,
                        platformStyle = gujaratiSafePlatformStyle
                    ),
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Full-width editorial/Notion-style AI response canvas (ZERO cramped chat bubble).
 * Renders AI-generated/edited images, structured headings (H2 charcoal, H3 terracotta),
 * nested bullets, scrollable Markdown tables, one-tap PDF export, and compact action pills.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EditorialAiDocumentBlock(
    msg: AiChatMessage,
    isGu: Boolean,
    isDark: Boolean,
    language: AppLanguage,
    isSpeaking: Boolean,
    onSpeak: () -> Unit,
    onStopSpeak: () -> Unit,
    onCopy: () -> Unit,
    onExportPdf: () -> Unit,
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
                size = 24.dp,
                showGoldenLeafAccents = false,
                isDark = isDark,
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

        // AI-Generated or AI-Edited Photo Card with Engine Badge, Save & WhatsApp Share
        if (!msg.generatedImageBase64.isNullOrBlank()) {
            NavinAiGeneratedImageCard(
                imageBase64 = msg.generatedImageBase64,
                mimeType = msg.generatedImageMimeType ?: "image/jpeg",
                caption = plainShareText,
                isGu = isGu,
                isDark = isDark,
                engineBadge = msg.generatedImageEngine
            )
        }

        // Full-width structured editorial Markdown document directly on the warm cream canvas
        NavinAiEditorialDocument(
            markdown = markdownContent,
            isDark = isDark,
            matchedMembers = msg.matchedMembers,
            matchedBusinesses = msg.matchedBusinesses
        )

        // Real-Time Google Search Grounding Badge + Clickable Verified Source Chips
        if (msg.isWebGrounded || msg.groundingSources.isNotEmpty()) {
            val linkContext = LocalContext.current
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isDark) Color(0xFF152720) else Color(0xFFEFF7F2),
                border = BorderStroke(
                    1.dp,
                    if (isDark) NavinAiEmeraldLight.copy(alpha = 0.35f) else NavinAiEmerald.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("navin_ai_google_grounding_${msg.id}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = "Google Search Grounding",
                            tint = forestGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isGu) "🌐 લાઈવ Google માહિતી" else "🌐 Live Google Search Info",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = forestGreen
                        )
                    }
                    if (msg.groundingSources.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            msg.groundingSources.forEachIndexed { idx, src ->
                                Surface(
                                    onClick = {
                                        ContactAndExportHelpers.openExternalWebUrl(linkContext, src.uri)
                                    },
                                    shape = RoundedCornerShape(99.dp),
                                    color = if (isDark) Color(0xFF1D342A) else Color.White,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier
                                        .heightIn(min = 32.dp)
                                        .testTag("navin_ai_grounding_source_${msg.id}_$idx")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = src.title,
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = if (isDark) Color(0xFFE7F5EC) else Color(0xFF1B3B2B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = "Open source",
                                            tint = forestGreen,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Prominent One-Tap PDF Export Banner for letters, notes, invitations, biodata & summaries
        if (msg.isPdfDocument) {
            NavinAiPdfExportBanner(
                documentTitle = if (isGu) "Navin AI • બગલા પરિવાર દસ્તાવેજ" else "Navin AI Document",
                markdownText = markdownContent,
                language = language,
                isDark = isDark
            )
        }

        // Draft WhatsApp / Copy Action Bar when AI drafts an invitation, wish, or shradhanjali
        if (msg.isDraftMessage) {
            SarthiDraftShareBar(
                cleanText = plainShareText,
                language = language
            )
        }

        // Clean Editorial Utility Row: Listen, Copy, PDF, Share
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
                onClick = onExportPdf,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("navin_ai_msg_pdf_button_${msg.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = "Export PDF",
                    modifier = Modifier.size(15.dp),
                    tint = Color(0xFFB84A27)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "PDF",
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color(0xFFB84A27)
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
                    text = if (isGu) "શેર કરો" else "Share",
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
internal fun NavinAiHistoryDialog(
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
                    isDark = isDark,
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

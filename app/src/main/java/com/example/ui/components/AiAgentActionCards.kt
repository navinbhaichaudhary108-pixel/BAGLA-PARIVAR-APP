package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ai.AgentCardPayload
import com.example.ai.AgentDraftStatus
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.MemberIdGenerator

val AgentSageDeep = Color(0xFF1E4635)
val AgentSageDark = Color(0xFF143125)
val AgentSageTintDark = Color(0xFF86C5A7)
val AgentParchment = Color(0xFFF7F8F7)
val AgentNotionBorderLight = Color(0xFFDCE3DF)
val AgentNotionBorderDark = Color(0xFF2E3832)
val AgentNotionCardDark = Color(0xFF1F2421)
val AgentNotionSubsurfaceLight = Color(0xFFF4F6F5)
val AgentNotionSubsurfaceDark = Color(0xFF161B18)
val AgentAntiqueGold = Color(0xFFF8D988)
val AgentGoldBorder = Color(0xFFDCE3DF)
val AgentWhatsAppGreen = Color(0xFF1D8A4E)

@Composable
fun AiAgentCardRenderer(
    card: AgentCardPayload,
    language: AppLanguage,
    isDark: Boolean,
    onOpenMember: (String) -> Unit,
    onOpenDigitalIdCard: (String) -> Unit,
    onHighlightPathInTree: (Set<String>, String) -> Unit,
    onConfirmAddMember: (AgentCardPayload.PrepareAddMemberCard) -> Unit,
    onCancelAddMember: (String) -> Unit,
    onConfirmCreateEvent: (AgentCardPayload.CreateEventCard) -> Unit,
    onCancelCreateEvent: (String) -> Unit,
    onConfirmBulkUpdate: (AgentCardPayload.BulkUpdateMembersCard) -> Unit = {},
    onCancelBulkUpdate: (String) -> Unit = {},
    onConnectGmail: (String, String) -> Unit = { _, _ -> },
    onConfirmSendEmail: (AgentCardPayload.ComposeEmailConfirmationCard, String, String, String) -> Unit = { _, _, _, _ -> },
    onCancelComposeEmail: (String) -> Unit = {},
    onConfirmSaveNote: (AgentCardPayload.SmartNoteCard, String, String, String) -> Unit = { _, _, _, _ -> },
    onDeleteNote: (String) -> Unit = {},
    onCancelNote: (String) -> Unit = {},
    onRequestContactsPermission: (String, String) -> Unit = { _, _ -> },
    onPlaceCall: (String) -> Unit = {},
    onUpdatePersonalCardStatus: (String, AgentDraftStatus, String) -> Unit = { _, _, _ -> }
) {
    when (card) {
        is AgentCardPayload.MemberSearchResults -> MemberSearchResultsActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onOpenMember = onOpenMember,
            onOpenDigitalIdCard = onOpenDigitalIdCard
        )
        is AgentCardPayload.RelationshipCard -> RelationshipActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onHighlightPathInTree = onHighlightPathInTree
        )
        is AgentCardPayload.PrepareAddMemberCard -> PrepareAddMemberActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onConfirm = { onConfirmAddMember(card) },
            onCancel = { onCancelAddMember(card.draftId) }
        )
        is AgentCardPayload.CreateEventCard -> CreateEventActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onConfirm = { onConfirmCreateEvent(card) },
            onCancel = { onCancelCreateEvent(card.draftId) }
        )
        is AgentCardPayload.MemberIdCardWidget -> MemberIdCardAgentWidget(
            card = card,
            language = language,
            isDark = isDark,
            onOpenFullCard = { onOpenDigitalIdCard(card.member.id) }
        )
        is AgentCardPayload.WhatsAppDraftCard -> WhatsAppDraftActionCard(
            card = card,
            language = language,
            isDark = isDark
        )
        is AgentCardPayload.BulkUpdateMembersCard -> BulkUpdateMembersActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onConfirm = { onConfirmBulkUpdate(card) },
            onCancel = { onCancelBulkUpdate(card.draftId) }
        )
        is AgentCardPayload.MapsNavigationCard -> MapsNavigationActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onStatusChange = { id, status -> onUpdatePersonalCardStatus(id, status, "") }
        )
        is AgentCardPayload.TravelBookingCard -> TravelBookingActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onStatusChange = { id, status -> onUpdatePersonalCardStatus(id, status, "") }
        )
        is AgentCardPayload.EmailSummaryCard -> EmailSummaryActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onConnectGmail = onConnectGmail
        )
        is AgentCardPayload.ComposeEmailConfirmationCard -> ComposeEmailActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onConfirmSend = { to, subject, body -> onConfirmSendEmail(card, to, subject, body) },
            onCancel = { onCancelComposeEmail(card.draftId) }
        )
        is AgentCardPayload.SmartNoteCard -> SmartNoteActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onConfirmSave = { title, content, category -> onConfirmSaveNote(card, title, content, category) },
            onDeleteNote = onDeleteNote,
            onCancel = { onCancelNote(card.draftId) }
        )
        is AgentCardPayload.PhoneCallWhatsAppCard -> PhoneCallWhatsAppActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onRequestContactsPermission = onRequestContactsPermission,
            onPlaceCall = onPlaceCall,
            onStatusChange = { id, status -> onUpdatePersonalCardStatus(id, status, "") }
        )
        is AgentCardPayload.CalendarAlarmCard -> CalendarAlarmActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onStatusChange = { id, status -> onUpdatePersonalCardStatus(id, status, "") }
        )
        is AgentCardPayload.WeatherInfoCard -> WeatherInfoActionCard(
            card = card,
            language = language,
            isDark = isDark
        )
        is AgentCardPayload.MediaLauncherCard -> MediaLauncherActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onStatusChange = { id, status -> onUpdatePersonalCardStatus(id, status, "") }
        )
        is AgentCardPayload.DeviceControlCard -> DeviceControlActionCard(
            card = card,
            language = language,
            isDark = isDark,
            onResult = onUpdatePersonalCardStatus
        )
    }
}

@Composable
private fun MemberSearchResultsActionCard(
    card: AgentCardPayload.MemberSearchResults,
    language: AppLanguage,
    isDark: Boolean,
    onOpenMember: (String) -> Unit,
    onOpenDigitalIdCard: (String) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val headingAccent = if (isDark) AgentSageTintDark else AgentSageDeep

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_member_results_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = card.querySummary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = headingAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AgentSageDeep.copy(alpha = if (isDark) 0.45f else 0.1f)
                ) {
                    Text(
                        text = if (isGu) "${card.members.size} સભ્યો" else "${card.members.size} Found",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = headingAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            card.members.forEachIndexed { idx, member ->
                if (idx > 0) {
                    HorizontalDivider(color = borderColor)
                }
                AgentMemberRowItem(
                    member = member,
                    language = language,
                    isDark = isDark,
                    onClick = { onOpenMember(member.id) },
                    onCall = {
                        val phone = member.phone.ifBlank { member.whatsappNumber }
                        if (phone.isNotBlank()) ContactAndExportHelpers.dialPhone(context, phone)
                    },
                    onWhatsApp = {
                        val phone = member.whatsappNumber.ifBlank { member.phone }
                        if (phone.isNotBlank()) {
                            ContactAndExportHelpers.openWhatsApp(
                                context,
                                phone,
                                if (isGu) "જય શ્રી કૃષ્ણ 🙏" else "Jai Shri Krishna 🙏"
                            )
                        }
                    },
                    onOpenIdCard = { onOpenDigitalIdCard(member.id) }
                )
            }
        }
    }
}

@Composable
private fun AgentMemberRowItem(
    member: FamilyMember,
    language: AppLanguage,
    isDark: Boolean,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onOpenIdCard: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val phone = member.phone.ifBlank { member.whatsappNumber }
    val code = MemberIdGenerator.resolveDisplayCode(member)
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val accentTint = if (isDark) AgentSageTintDark else AgentSageDeep
    val subSurface = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(AgentSageDeep.copy(alpha = 0.12f))
                    .border(1.dp, borderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (member.profilePhotoUri.isNotBlank()) {
                    AsyncImage(
                        model = member.profilePhotoUri,
                        contentDescription = member.displayName(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(44.dp).clip(CircleShape)
                    )
                } else {
                    Text(
                        text = member.displayName(language).take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = accentTint,
                        fontSize = 16.sp
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = member.respectfulDisplayName(language),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = listOfNotNull(
                    member.primaryLocation().takeIf { it.isNotBlank() },
                    member.bloodGroup.takeIf { it.isNotBlank() && !it.equals("UNKNOWN", true) }?.let { "🩸 $it" },
                    member.profession.ifBlank { member.businessName }.takeIf { it.isNotBlank() }
                ).joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (code.isNotBlank()) {
                    Text(
                        text = code,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentTint
                    )
                }
            }
        }

        // Rich 1-tap Action Row: 📞 કોલ | 💬 WhatsApp | 🪪 ID
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (phone.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AgentSageDeep,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCall)
                        .testTag("agent_call_${member.id}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isGu) "📞 કોલ" else "📞 Call",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AgentWhatsAppGreen,
                    modifier = Modifier
                        .weight(1.1f)
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onWhatsApp)
                        .testTag("agent_wa_${member.id}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "💬 WhatsApp",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = subSurface,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier
                    .weight(if (phone.isNotBlank()) 0.85f else 1f)
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenIdCard)
                    .testTag("agent_id_btn_${member.id}")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "🪪 ID",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accentTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RelationshipActionCard(
    card: AgentCardPayload.RelationshipCard,
    language: AppLanguage,
    isDark: Boolean,
    onHighlightPathInTree: (Set<String>, String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val res = card.result
    val headingAccent = if (isDark) AgentSageTintDark else AgentSageDeep
    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_relationship_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) AgentNotionCardDark else Color.White),
        border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = AgentSageDeep, modifier = Modifier.size(32.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.AccountTree, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) res.gujaratiTitle else res.englishTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = headingAccent
                    )
                    Text(
                        text = "${card.person1.displayName(language)} ↔ ${card.person2.displayName(language)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = if (isGu) res.gujaratiSentence else res.englishSentence,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )

            if (res.connected) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isGu) "🌳 વંશવેલી માર્ગ: ${res.gujaratiPath}" else "🌳 Lineage Path: ${res.englishPath}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        val anc = if (isGu) res.commonAncestorGu else res.commonAncestorEn
                        if (!anc.isNullOrBlank()) {
                            Text(
                                text = if (isGu) "સામાન્ય પૂર્વજ: $anc" else "Common Ancestor: $anc",
                                style = MaterialTheme.typography.labelSmall,
                                color = headingAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val etq = if (isGu) res.etiquetteGu else res.etiquetteEn
                        if (etq.isNotBlank()) {
                            Text(
                                text = etq,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        onHighlightPathInTree(
                            res.pathMemberIds,
                            if (isGu) res.gujaratiTitle else res.englishTitle
                        )
                    },
                    border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentSageDeep),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGu) "વંશવૃક્ષમાં માર્ગ જુઓ" else "Highlight Path in Tree")
                }
            }
        }
    }
}

@Composable
private fun PrepareAddMemberActionCard(
    card: AgentCardPayload.PrepareAddMemberCard,
    language: AppLanguage,
    isDark: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val headingAccent = if (isDark) AgentSageTintDark else AgentSageDeep
    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_add_member_confirm_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) AgentNotionCardDark else Color.White),
        border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = AgentSageDeep, modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "નવો સભ્ય પુષ્ટિ કાર્ડ" else "Confirm New Member",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = headingAccent
                    )
                    Text(
                        text = if (isGu) "Firestore માં સેવ કરતા પહેલા વિગતો ચકાસો" else "Review details before saving to Firestore",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    DetailKVRow(if (isGu) "પૂરું નામ" else "Full Name", card.fullName)
                    if (card.fatherOrHusbandName.isNotBlank()) {
                        DetailKVRow(if (isGu) "પિતા / પતિનું નામ" else "Father / Husband", card.fatherOrHusbandName)
                    }
                    if (card.village.isNotBlank()) {
                        DetailKVRow(if (isGu) "ગામ / શહેર" else "Village / City", card.village)
                    }
                    if (card.mobile.isNotBlank()) {
                        DetailKVRow(if (isGu) "મોબાઈલ" else "Mobile", card.mobile)
                    }
                    DetailKVRow(if (isGu) "બ્લડ ગ્રુપ" else "Blood Group", card.bloodGroup)
                    DetailKVRow(
                        if (isGu) "જાતિ" else "Gender",
                        when (card.gender) {
                            "FEMALE" -> if (isGu) "સ્ત્રી" else "Female"
                            "OTHER" -> if (isGu) "અન્ય" else "Other"
                            else -> if (isGu) "પુરુષ" else "Male"
                        }
                    )
                }
            }

            when (card.status) {
                AgentDraftStatus.PENDING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight),
                            modifier = Modifier.weight(1f).testTag("agent_cancel_member_btn")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isGu) "રદ કરો" else "Cancel")
                        }
                        Button(
                            onClick = onConfirm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AgentSageDeep,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1.3f).testTag("agent_confirm_save_member_btn")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "સેવ કરો" else "Confirm & Save", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AgentDraftStatus.CONFIRMED -> {
                    StatusPillBanner(
                        text = if (isGu) "✅ સભ્ય Firestore માં સફળતાપૂર્વક સેવ થઈ ગયા" else "✅ Saved to Bagla Parivar Firestore",
                        bgColor = AgentWhatsAppGreen.copy(alpha = 0.14f),
                        textColor = AgentWhatsAppGreen
                    )
                }
                AgentDraftStatus.CANCELLED -> {
                    StatusPillBanner(
                        text = if (isGu) "રદ કરવામાં આવ્યું" else "Cancelled",
                        bgColor = MaterialTheme.colorScheme.surfaceVariant,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateEventActionCard(
    card: AgentCardPayload.CreateEventCard,
    language: AppLanguage,
    isDark: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val headingAccent = if (isDark) AgentSageTintDark else AgentSageDeep
    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_create_event_confirm_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) AgentNotionCardDark else Color.White),
        border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = CircleShape, color = AgentSageDeep, modifier = Modifier.size(34.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Event, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = headingAccent
                    )
                    Text(
                        text = "${card.eventType} • ${card.date}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (card.village.isNotBlank() || card.description.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (card.village.isNotBlank()) {
                            DetailKVRow(if (isGu) "સ્થળ / ગામ" else "Location", card.village)
                        }
                        if (card.description.isNotBlank()) {
                            Text(text = card.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            when (card.status) {
                AgentDraftStatus.PENDING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight),
                            modifier = Modifier.weight(1f).testTag("agent_cancel_event_btn")
                        ) {
                            Text(if (isGu) "રદ કરો" else "Cancel")
                        }
                        Button(
                            onClick = onConfirm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AgentSageDeep,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1.3f).testTag("agent_confirm_event_btn")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "પ્રકાશિત કરો" else "Publish Event", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AgentDraftStatus.CONFIRMED -> {
                    StatusPillBanner(
                        text = if (isGu) "🎉 પ્રસંગોની યાદીમાં પ્રકાશિત થઈ ગયો" else "🎉 Published to Family Events",
                        bgColor = AgentWhatsAppGreen.copy(alpha = 0.14f),
                        textColor = AgentWhatsAppGreen
                    )
                }
                AgentDraftStatus.CANCELLED -> {
                    StatusPillBanner(
                        text = if (isGu) "રદ કરવામાં આવ્યું" else "Cancelled",
                        bgColor = MaterialTheme.colorScheme.surfaceVariant,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MemberIdCardAgentWidget(
    card: AgentCardPayload.MemberIdCardWidget,
    language: AppLanguage,
    isDark: Boolean,
    onOpenFullCard: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val m = card.member

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_digital_id_card"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight),
        colors = CardDefaults.cardColors(containerColor = if (isDark) AgentNotionCardDark else Color.White)
    ) {
        Column {
            // Clean Royal Sage-Green Header Band
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AgentSageDeep)
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (isGu) "બગલા પરિવાર • ડિજિટલ ID કાર્ડ" else "BAGLA PARIVAR • DIGITAL ID CARD",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        val displayMemberCode = com.example.domain.BaglaIdSystem.normalizeMemberId(card.memberCode)
                        Text(
                            text = "Family ID: ${card.familyCode}  •  Member ID: $displayMemberCode",
                            fontFamily = com.example.ui.theme.InterFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(AgentSageDeep.copy(alpha = 0.12f))
                        .border(1.5.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (m.profilePhotoUri.isNotBlank()) {
                        AsyncImage(
                            model = m.profilePhotoUri,
                            contentDescription = m.displayName(language),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(62.dp).clip(CircleShape)
                        )
                    } else {
                        Text(
                            text = m.displayName(language).take(1).uppercase(),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) AgentSageTintDark else AgentSageDeep
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = m.respectfulDisplayName(language),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${m.branchName} • ${if (isGu) "પેઢી ${m.generation}" else "Gen ${m.generation}"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val locAndBg = listOfNotNull(
                        m.primaryLocation().takeIf { it.isNotBlank() }?.let { "📍 $it" },
                        m.bloodGroup.takeIf { it.isNotBlank() && !it.equals("UNKNOWN", true) }?.let { "🩸 $it" }
                    ).joinToString("  ")
                    if (locAndBg.isNotBlank()) {
                        Text(text = locAndBg, style = MaterialTheme.typography.bodySmall)
                    }
                    val mobile = m.phone.ifBlank { m.whatsappNumber }
                    if (mobile.isNotBlank()) {
                        Text(
                            text = "📞 $mobile",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) AgentSageTintDark else AgentSageDeep
                        )
                    }
                }
            }

            HorizontalDivider(color = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        ContactAndExportHelpers.exportDigitalIdCardPng(
                            context = context,
                            member = m,
                            spouseName = card.spouseName,
                            language = language,
                            memberCodeOverride = com.example.domain.BaglaIdSystem.normalizeMemberId(card.memberCode),
                            familyCodeOverride = card.familyCode
                        ).onFailure {
                            Toast.makeText(context, it.localizedMessage ?: "Export failed", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag("agent_id_download_png")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "PNG કાર્ડ" else "PNG Card", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        ContactAndExportHelpers.exportDigitalIdCardPdf(
                            context = context,
                            member = m,
                            language = language,
                            spouseName = card.spouseName,
                            memberCodeOverride = com.example.domain.BaglaIdSystem.normalizeMemberId(card.memberCode),
                            familyCodeOverride = card.familyCode
                        ).onFailure {
                            Toast.makeText(context, it.localizedMessage ?: "PDF export failed", Toast.LENGTH_SHORT).show()
                        }
                    },
                    border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentSageDeep),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f).testTag("agent_id_download_pdf")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "PDF કાર્ડ" else "PDF Card", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenFullCard,
                    border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("agent_id_open_full")
                ) {
                    Text(if (isGu) "ખોલો" else "Open", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun WhatsAppDraftActionCard(
    card: AgentCardPayload.WhatsAppDraftCard,
    language: AppLanguage,
    isDark: Boolean
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val headingAccent = if (isDark) AgentSageTintDark else AgentSageDeep

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_whatsapp_draft_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) AgentNotionCardDark else Color.White),
        border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentNotionBorderLight)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isGu) "📲 WhatsApp સંદેશ ડ્રાફ્ટ" else "📲 WhatsApp Message Draft",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = headingAccent
                )
                if (card.recipientName.isNotBlank()) {
                    Text(
                        text = card.recipientName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = card.messageText,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        cm?.setPrimaryClip(ClipData.newPlainText("Bagla Parivar Message", card.messageText))
                        Toast.makeText(
                            context,
                            if (isGu) "મેસેજ કોપી થઈ ગયો!" else "Message copied!",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentSageDeep),
                    modifier = Modifier.weight(1f).testTag("agent_wa_copy_btn")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (isGu) "કોપી કરો" else "Copy", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        if (card.recipientPhone.isNotBlank()) {
                            ContactAndExportHelpers.openWhatsApp(context, card.recipientPhone, card.messageText)
                        } else {
                            ContactAndExportHelpers.shareToWhatsApp(context, card.messageText)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AgentWhatsAppGreen, contentColor = Color.White),
                    modifier = Modifier.weight(1.25f).testTag("agent_wa_send_btn")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (isGu) "WhatsApp મોકલો" else "Send WhatsApp", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun BulkUpdateMembersActionCard(
    card: AgentCardPayload.BulkUpdateMembersCard,
    language: AppLanguage,
    isDark: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val headingAccent = if (isDark) AgentSageTintDark else AgentSageDeep
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val count = card.targetMemberIds.size
    val questionTitle = if (isGu) {
        "$count સભ્યોમાં ${card.fieldLabelGu} '${card.newValue}' ઉમેરવું છે?"
    } else {
        "Update ${card.fieldLabelEn} to '${card.newValue}' for $count member(s)?"
    }
    val scopeBadge = when (card.scopeFilter) {
        "EMPTY_ONLY" -> if (isGu) "ખાલી રેકોર્ડ્સ" else "Empty Only"
        else -> if (isGu) "તમામ સભ્યો" else "All Matching"
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_bulk_update_confirm_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = if (isDark) AgentNotionCardDark else Color.White),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(shape = CircleShape, color = AgentSageDeep, modifier = Modifier.size(36.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = questionTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = headingAccent
                    )
                    Text(
                        text = if (isGu) {
                            "Admin Batch Confirmation • Firestore WriteBatch"
                        } else {
                            "Admin Batch Confirmation • Firestore WriteBatch"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    DetailKVRow(
                        label = if (isGu) "ફિલ્ડ" else "Field",
                        value = if (isGu) card.fieldLabelGu else card.fieldLabelEn
                    )
                    DetailKVRow(
                        label = if (isGu) "નવી વિગત" else "New Value",
                        value = card.newValue
                    )
                    DetailKVRow(
                        label = if (isGu) "કુલ સભ્યો" else "Records Affected",
                        value = "$count ($scopeBadge)"
                    )
                    if (card.previewMemberNames.isNotEmpty()) {
                        val extra = (count - card.previewMemberNames.size).coerceAtLeast(0)
                        val previewText = buildString {
                            append(card.previewMemberNames.joinToString(", "))
                            if (extra > 0) {
                                append(if (isGu) " +$extra વધુ" else " +$extra more")
                            }
                        }
                        HorizontalDivider(
                            color = borderColor,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (card.errorText.isNotBlank()) {
                StatusPillBanner(
                    text = card.errorText,
                    bgColor = MaterialTheme.colorScheme.errorContainer,
                    textColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            when (card.status) {
                AgentDraftStatus.PENDING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.weight(0.85f).height(48.dp).testTag("agent_cancel_bulk_update_btn")
                        ) {
                            Text(if (isGu) "રદ કરો" else "Cancel", fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = onConfirm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AgentSageDeep,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1.45f).height(48.dp).testTag("agent_confirm_bulk_update_btn")
                        ) {
                            Text(
                                text = if (isGu) "✅ કન્ફર્મ અને અપડેટ કરો" else "✅ Confirm & Update",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                AgentDraftStatus.CONFIRMED -> {
                    val doneCount = if (card.updatedCount > 0) card.updatedCount else count
                    StatusPillBanner(
                        text = if (isGu) {
                            "✅ $doneCount સભ્યોમાં ${card.fieldLabelGu} '${card.newValue}' સફળતાપૂર્વક અપડેટ થઈ ગયું"
                        } else {
                            "✅ Updated ${card.fieldLabelEn} to '${card.newValue}' for $doneCount member(s)"
                        },
                        bgColor = AgentWhatsAppGreen.copy(alpha = 0.14f),
                        textColor = AgentWhatsAppGreen
                    )
                }
                AgentDraftStatus.CANCELLED -> {
                    StatusPillBanner(
                        text = if (isGu) "બલ્ક અપડેટ રદ કરવામાં આવ્યું" else "Bulk update cancelled",
                        bgColor = MaterialTheme.colorScheme.surfaceVariant,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
internal fun DetailKVRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
internal fun StatusPillBanner(text: String, bgColor: Color, textColor: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

package com.example.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.AgentCardPayload
import com.example.ai.AgentDraftStatus
import com.example.data.AppLanguage
import com.example.data.SMART_NOTE_CATEGORIES
import com.example.data.SmartNote
import com.example.domain.AndroidAgentBridge
import com.example.domain.ContactAndExportHelpers
import com.example.domain.GmailAssistantClient
import com.example.domain.PersonalAssistantHelpers
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
private fun PersonalCardHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isDark: Boolean
) {
    val headingAccent = if (isDark) AgentSageTintDark else AgentSageDeep
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(shape = CircleShape, color = AgentSageDeep, modifier = Modifier.size(36.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = headingAccent
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun agentFieldColors(isDark: Boolean) = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AgentSageDeep,
    unfocusedBorderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight,
    focusedContainerColor = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
    unfocusedContainerColor = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
    cursorColor = AgentSageDeep
)

@Composable
fun MapsNavigationActionCard(
    card: AgentCardPayload.MapsNavigationCard,
    language: AppLanguage,
    isDark: Boolean,
    onStatusChange: (String, AgentDraftStatus) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    var destInput by rememberSaveable(card.draftId) { mutableStateOf(card.destinationOrQuery) }
    var mode by rememberSaveable(card.draftId) { mutableStateOf(card.mode) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_maps_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PersonalCardHeader(
                icon = Icons.Filled.LocationOn,
                title = if (isGu) "📍 Google Maps અને નેવિગેશન" else "📍 Google Maps & Navigation",
                subtitle = card.subtitle,
                isDark = isDark
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("NAVIGATE" to (if (isGu) "રસ્તો (Navigate)" else "Navigate"),
                    "SEARCH" to (if (isGu) "નજીક શોધો" else "Search Nearby")
                ).forEach { (mKey, mLabel) ->
                    val selected = mode == mKey
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (selected) AgentSageDeep else if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                        border = BorderStroke(1.dp, if (selected) AgentSageDeep else borderColor),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = card.status == AgentDraftStatus.PENDING) { mode = mKey }
                    ) {
                        Text(
                            text = mLabel,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = destInput,
                onValueChange = { destInput = it },
                enabled = card.status == AgentDraftStatus.PENDING,
                label = { Text(if (isGu) "સ્થળ / સરનામું" else "Place or Address") },
                singleLine = true,
                colors = agentFieldColors(isDark),
                modifier = Modifier.fillMaxWidth().testTag("agent_maps_dest_input")
            )

            when (card.status) {
                AgentDraftStatus.PENDING -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onStatusChange(card.draftId, AgentDraftStatus.CANCELLED) },
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.weight(0.8f).heightIn(min = 48.dp)
                        ) {
                            Text(if (isGu) "રદ કરો" else "Cancel")
                        }
                        Button(
                            onClick = {
                                val launched = PersonalAssistantHelpers.launchGoogleMaps(context, destInput, mode)
                                if (launched) {
                                    onStatusChange(card.draftId, AgentDraftStatus.CONFIRMED)
                                } else {
                                    Toast.makeText(
                                        context,
                                        if (isGu) "Google Maps ખોલી શકાયું નહીં." else "Could not open Google Maps.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                            modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("agent_maps_confirm_btn")
                        ) {
                            Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "✅ કન્ફર્મ / મેપ્સ ખોલો" else "✅ Open Maps", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AgentDraftStatus.CONFIRMED -> StatusPillBanner(
                    text = if (isGu) "✅ Google Maps ખોલવામાં આવ્યું" else "✅ Google Maps launched",
                    bgColor = AgentWhatsAppGreen.copy(alpha = 0.14f),
                    textColor = AgentWhatsAppGreen
                )
                AgentDraftStatus.CANCELLED -> StatusPillBanner(
                    text = if (isGu) "રદ કરવામાં આવ્યું" else "Cancelled",
                    bgColor = MaterialTheme.colorScheme.surfaceVariant,
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TravelBookingActionCard(
    card: AgentCardPayload.TravelBookingCard,
    language: AppLanguage,
    isDark: Boolean,
    onStatusChange: (String, AgentDraftStatus) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight

    val routeHeading = listOf(card.origin, card.destination)
        .filter { it.isNotBlank() }
        .joinToString(" ➔ ")
        .ifBlank { card.destination }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_travel_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PersonalCardHeader(
                icon = Icons.Filled.FlightTakeoff,
                title = if (isGu) "🎫 પ્રવાસ અને ટિકિટ બુકિંગ" else "🎫 Travel & Ticket Booking",
                subtitle = buildString {
                    append(routeHeading)
                    if (card.date.isNotBlank()) append(" • ${card.date}")
                },
                isDark = isDark
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                border = BorderStroke(1.dp, borderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = card.routeSummary,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 19.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                card.bookingOptions.forEach { option ->
                    Button(
                        onClick = {
                            val ok = PersonalAssistantHelpers.launchBookingOption(context, option)
                            if (ok) {
                                onStatusChange(card.draftId, AgentDraftStatus.CONFIRMED)
                            } else {
                                Toast.makeText(
                                    context,
                                    if (isGu) "બુકિંગ લિંક ખોલી શકાઈ નહીં." else "Could not open booking link.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AgentSageDeep,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("agent_booking_${option.providerId}")
                    ) {
                        Text(
                            text = if (isGu) "🎫 બુકિંગ ખોલો • ${option.labelGu}" else "🎫 Book • ${option.labelEn}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmailSummaryActionCard(
    card: AgentCardPayload.EmailSummaryCard,
    language: AppLanguage,
    isDark: Boolean,
    onConnectGmail: (String, String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val headingAccent = if (isDark) AgentSageTintDark else AgentSageDeep

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_email_summary_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PersonalCardHeader(
                icon = Icons.Filled.Email,
                title = if (isGu) "📧 Gmail ઇનબોક્સ સારાંશ" else "📧 Gmail Inbox Summary",
                subtitle = if (isGu) "ક્વેરી: ${card.query}" else "Query: ${card.query}",
                isDark = isDark
            )

            if (card.errorText.isNotBlank()) {
                StatusPillBanner(
                    text = card.errorText,
                    bgColor = MaterialTheme.colorScheme.errorContainer,
                    textColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            if (card.needsGmailConnect) {
                Button(
                    onClick = { onConnectGmail(card.draftId, card.query) },
                    colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("agent_gmail_connect_btn")
                ) {
                    Icon(Icons.Filled.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isGu) "Gmail કનેક્ટ કરો અને ઈમેલ વાંચો" else "Connect Gmail & Load Emails", fontWeight = FontWeight.Bold)
                }
            } else if (card.emails.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isGu) "કોઈ ઈમેલ મળ્યા નથી." else "No emails matched.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                card.emails.forEachIndexed { idx, mail ->
                    if (idx > 0) HorizontalDivider(color = borderColor)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (mail.isUnread) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(AgentWhatsAppGreen)
                                )
                            }
                            Text(
                                text = mail.subject,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = headingAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Text(
                            text = mail.from,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (mail.snippet.isNotBlank()) {
                            Text(
                                text = mail.snippet,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ComposeEmailActionCard(
    card: AgentCardPayload.ComposeEmailConfirmationCard,
    language: AppLanguage,
    isDark: Boolean,
    onConfirmSend: (String, String, String) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight

    var toText by rememberSaveable(card.draftId) { mutableStateOf(card.to) }
    var subjectText by rememberSaveable(card.draftId) { mutableStateOf(card.subject) }
    var bodyText by rememberSaveable(card.draftId) { mutableStateOf(card.body) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_compose_email_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PersonalCardHeader(
                icon = Icons.Filled.Email,
                title = if (isGu) "✉️ ઈમેલ મોકલવાની પુષ્ટિ" else "✉️ Confirm & Send Email",
                subtitle = if (isGu) "મોકલતા પહેલા To, Subject અને Body સુધારી શકો છો" else "Edit To, Subject & Body before sending",
                isDark = isDark
            )

            OutlinedTextField(
                value = toText,
                onValueChange = { toText = it },
                enabled = card.status == AgentDraftStatus.PENDING,
                label = { Text(if (isGu) "કોને (To Email)" else "To Email") },
                singleLine = true,
                colors = agentFieldColors(isDark),
                modifier = Modifier.fillMaxWidth().testTag("agent_email_to_input")
            )
            OutlinedTextField(
                value = subjectText,
                onValueChange = { subjectText = it },
                enabled = card.status == AgentDraftStatus.PENDING,
                label = { Text(if (isGu) "વિષય (Subject)" else "Subject") },
                singleLine = true,
                colors = agentFieldColors(isDark),
                modifier = Modifier.fillMaxWidth().testTag("agent_email_subject_input")
            )
            OutlinedTextField(
                value = bodyText,
                onValueChange = { bodyText = it },
                enabled = card.status == AgentDraftStatus.PENDING,
                label = { Text(if (isGu) "સંદેશ (Body)" else "Message Body") },
                minLines = 3,
                maxLines = 6,
                colors = agentFieldColors(isDark),
                modifier = Modifier.fillMaxWidth().testTag("agent_email_body_input")
            )

            if (card.errorText.isNotBlank()) {
                StatusPillBanner(
                    text = card.errorText,
                    bgColor = MaterialTheme.colorScheme.errorContainer,
                    textColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }

            when (card.status) {
                AgentDraftStatus.PENDING -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onCancel,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.weight(0.75f).heightIn(min = 48.dp)
                        ) {
                            Text(if (isGu) "રદ" else "Cancel")
                        }
                        OutlinedButton(
                            onClick = {
                                GmailAssistantClient.openComposeFallbackEmailApp(context, toText, subjectText, bodyText)
                            },
                            border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentSageDeep),
                            modifier = Modifier.weight(0.95f).heightIn(min = 48.dp)
                        ) {
                            Text(if (isGu) "Gmail એપ" else "Mail App", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { onConfirmSend(toText, subjectText, bodyText) },
                            colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                            modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("agent_send_email_btn")
                        ) {
                            Text(if (isGu) "✅ ઈમેલ મોકલો" else "✅ Send Email", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AgentDraftStatus.CONFIRMED -> StatusPillBanner(
                    text = if (isGu) "✅ ઈમેલ સફળતાપૂર્વક મોકલાઈ ગયો" else "✅ Email sent via Gmail",
                    bgColor = AgentWhatsAppGreen.copy(alpha = 0.14f),
                    textColor = AgentWhatsAppGreen
                )
                AgentDraftStatus.CANCELLED -> StatusPillBanner(
                    text = if (isGu) "રદ કરવામાં આવ્યું" else "Cancelled",
                    bgColor = MaterialTheme.colorScheme.surfaceVariant,
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SmartNoteActionCard(
    card: AgentCardPayload.SmartNoteCard,
    language: AppLanguage,
    isDark: Boolean,
    onConfirmSave: (String, String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight

    var titleText by rememberSaveable(card.draftId) { mutableStateOf(card.title) }
    var contentText by rememberSaveable(card.draftId) { mutableStateOf(card.content) }
    var selectedCategory by rememberSaveable(card.draftId) { mutableStateOf(card.category) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_smart_note_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PersonalCardHeader(
                icon = Icons.Filled.NoteAdd,
                title = if (card.action == "LIST") {
                    if (isGu) "📝 મારી સ્માર્ટ નોંધો" else "📝 My Smart Notes"
                } else {
                    if (isGu) "📝 સ્માર્ટ નોંધ સેવ કરો" else "📝 Save Smart Note"
                },
                subtitle = if (isGu) "ક્લાઉડ અને ડિવાઇસ પર સુરક્ષિત નોટ્સ" else "Synced across Cloud & Device",
                isDark = isDark
            )

            if (card.action == "LIST") {
                if (card.existingNotes.isEmpty()) {
                    Text(
                        text = if (isGu) "હાલ કોઈ સાચવેલી નોંધ નથી." else "No saved notes yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    card.existingNotes.forEachIndexed { idx, note ->
                        if (idx > 0) HorizontalDivider(color = borderColor)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${note.title} • ${note.category}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (note.content.isNotBlank()) {
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            IconButton(
                                onClick = { PersonalAssistantHelpers.shareNoteToKeepOrApps(context, note.title, note.content) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = "Share Note", tint = AgentSageDeep)
                            }
                            IconButton(
                                onClick = { onDeleteNote(note.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete Note", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SMART_NOTE_CATEGORIES.forEach { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) AgentSageDeep else if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                            border = BorderStroke(1.dp, if (active) AgentSageDeep else borderColor),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = card.status == AgentDraftStatus.PENDING) { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it },
                    enabled = card.status == AgentDraftStatus.PENDING,
                    label = { Text(if (isGu) "નોંધનું શીર્ષક" else "Note Title") },
                    singleLine = true,
                    colors = agentFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth().testTag("agent_note_title_input")
                )
                OutlinedTextField(
                    value = contentText,
                    onValueChange = { contentText = it },
                    enabled = card.status == AgentDraftStatus.PENDING,
                    label = { Text(if (isGu) "નોંધની વિગત" else "Note Content") },
                    minLines = 3,
                    maxLines = 6,
                    colors = agentFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth().testTag("agent_note_content_input")
                )

                when (card.status) {
                    AgentDraftStatus.PENDING -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onCancel,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier.weight(0.75f).heightIn(min = 48.dp)
                            ) {
                                Text(if (isGu) "રદ" else "Cancel")
                            }
                            OutlinedButton(
                                onClick = { PersonalAssistantHelpers.shareNoteToKeepOrApps(context, titleText, contentText) },
                                border = BorderStroke(1.dp, if (isDark) AgentNotionBorderDark else AgentSageDeep),
                                modifier = Modifier.weight(0.95f).heightIn(min = 48.dp)
                            ) {
                                Text("Keep", fontSize = 12.sp)
                            }
                            Button(
                                onClick = { onConfirmSave(titleText, contentText, selectedCategory) },
                                colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                                modifier = Modifier.weight(1.3f).heightIn(min = 48.dp).testTag("agent_save_note_btn")
                            ) {
                                Text(if (isGu) "✅ નોંધ સેવ કરો" else "✅ Save Note", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    AgentDraftStatus.CONFIRMED -> StatusPillBanner(
                        text = if (isGu) "✅ નોંધ ક્લાઉડ અને ફોનમાં સેવ થઈ ગઈ" else "✅ Smart Note saved",
                        bgColor = AgentWhatsAppGreen.copy(alpha = 0.14f),
                        textColor = AgentWhatsAppGreen
                    )
                    AgentDraftStatus.CANCELLED -> StatusPillBanner(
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
fun PhoneCallWhatsAppActionCard(
    card: AgentCardPayload.PhoneCallWhatsAppCard,
    language: AppLanguage,
    isDark: Boolean,
    onRequestContactsPermission: (String, String) -> Unit,
    onPlaceCall: (String) -> Unit,
    onStatusChange: (String, AgentDraftStatus) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight

    var phoneInput by rememberSaveable(card.draftId) {
        mutableStateOf(card.customPhone.ifBlank { card.matches.firstOrNull()?.phone.orEmpty() })
    }
    var waMessage by rememberSaveable(card.draftId) { mutableStateOf(card.messageText) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_call_whatsapp_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PersonalCardHeader(
                icon = Icons.Filled.Call,
                title = if (isGu) "📞 કૉલ અને WhatsApp સંપર્ક" else "📞 Phone Call & WhatsApp",
                subtitle = if (isGu) "શોધ: ${card.queryName}" else "Query: ${card.queryName}",
                isDark = isDark
            )

            if (card.needsContactsPermission) {
                OutlinedButton(
                    onClick = { onRequestContactsPermission(card.draftId, card.queryName) },
                    border = BorderStroke(1.dp, AgentSageDeep),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("agent_grant_contacts_btn")
                ) {
                    Icon(Icons.Filled.Contacts, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isGu) "📇 ફોનના કોન્ટેક્ટ્સ પણ શોધો" else "📇 Search Phone Contacts too")
                }
            }

            card.matches.forEach { contact ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) AgentNotionSubsurfaceDark else AgentNotionSubsurfaceLight,
                    border = BorderStroke(1.dp, borderColor),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contact.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${contact.phone} • ${if (contact.source == "FAMILY") (if (isGu) "બગલા પરિવાર" else "Family") else (if (isGu) "ફોન કોન્ટેક્ટ" else "Phone")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = AgentSageDeep,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    phoneInput = contact.phone
                                    onPlaceCall(contact.phone)
                                    onStatusChange(card.draftId, AgentDraftStatus.CONFIRMED)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Call, contentDescription = "Call", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = AgentWhatsAppGreen,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    phoneInput = contact.phone
                                    ContactAndExportHelpers.openWhatsApp(context, contact.phone, waMessage)
                                    onStatusChange(card.draftId, AgentDraftStatus.CONFIRMED)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Share, contentDescription = "WhatsApp", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = phoneInput,
                onValueChange = { phoneInput = it },
                label = { Text(if (isGu) "મોબાઈલ નંબર" else "Phone Number") },
                singleLine = true,
                colors = agentFieldColors(isDark),
                modifier = Modifier.fillMaxWidth().testTag("agent_contact_phone_input")
            )
            if (card.actionType != "CALL") {
                OutlinedTextField(
                    value = waMessage,
                    onValueChange = { waMessage = it },
                    label = { Text(if (isGu) "WhatsApp મેસેજ" else "WhatsApp Message") },
                    maxLines = 3,
                    colors = agentFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        if (phoneInput.isNotBlank()) {
                            onPlaceCall(phoneInput)
                            onStatusChange(card.draftId, AgentDraftStatus.CONFIRMED)
                        }
                    },
                    enabled = phoneInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("agent_place_call_btn")
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGu) "✅ કૉલ કરો" else "✅ Call", fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        if (phoneInput.isNotBlank()) {
                            ContactAndExportHelpers.openWhatsApp(context, phoneInput, waMessage)
                        } else {
                            ContactAndExportHelpers.shareToWhatsApp(context, waMessage)
                        }
                        onStatusChange(card.draftId, AgentDraftStatus.CONFIRMED)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AgentWhatsAppGreen, contentColor = Color.White),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("agent_send_wa_contact_btn")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CalendarAlarmActionCard(
    card: AgentCardPayload.CalendarAlarmCard,
    language: AppLanguage,
    isDark: Boolean,
    onStatusChange: (String, AgentDraftStatus) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight

    var titleText by rememberSaveable(card.draftId) { mutableStateOf(card.title) }
    var timeHour by rememberSaveable(card.draftId) { mutableStateOf(card.hour.toString()) }
    var timeMinute by rememberSaveable(card.draftId) { mutableStateOf(card.minute.toString().padStart(2, '0')) }
    var timerMinutes by rememberSaveable(card.draftId) { mutableStateOf(((card.durationSeconds / 60).coerceAtLeast(1)).toString()) }
    var locationText by rememberSaveable(card.draftId) { mutableStateOf(card.location) }

    val (icon, heading) = when (card.kind) {
        "TIMER" -> Icons.Filled.Timer to (if (isGu) "⏱️ ટાઇમર સેટ કરો" else "⏱️ Set Countdown Timer")
        "CALENDAR" -> Icons.Filled.CalendarMonth to (if (isGu) "📅 Google Calendar ઇવેન્ટ" else "📅 Google Calendar Event")
        else -> Icons.Filled.Alarm to (if (isGu) "⏰ એલાર્મ સેટ કરો" else "⏰ Set Alarm")
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_calendar_alarm_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PersonalCardHeader(icon = icon, title = heading, subtitle = card.dateIso, isDark = isDark)

            OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                enabled = card.status == AgentDraftStatus.PENDING,
                label = { Text(if (isGu) "લેબલ / શીર્ષક" else "Title / Label") },
                singleLine = true,
                colors = agentFieldColors(isDark),
                modifier = Modifier.fillMaxWidth()
            )

            if (card.kind == "TIMER") {
                OutlinedTextField(
                    value = timerMinutes,
                    onValueChange = { timerMinutes = it.filter { ch -> ch.isDigit() } },
                    enabled = card.status == AgentDraftStatus.PENDING,
                    label = { Text(if (isGu) "મિનિટ (Minutes)" else "Minutes") },
                    singleLine = true,
                    colors = agentFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = timeHour,
                        onValueChange = { timeHour = it.filter { ch -> ch.isDigit() }.take(2) },
                        enabled = card.status == AgentDraftStatus.PENDING,
                        label = { Text(if (isGu) "કલાક (0-23)" else "Hour (0-23)") },
                        singleLine = true,
                        colors = agentFieldColors(isDark),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = timeMinute,
                        onValueChange = { timeMinute = it.filter { ch -> ch.isDigit() }.take(2) },
                        enabled = card.status == AgentDraftStatus.PENDING,
                        label = { Text(if (isGu) "મિનિટ (0-59)" else "Min (0-59)") },
                        singleLine = true,
                        colors = agentFieldColors(isDark),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (card.kind == "CALENDAR") {
                OutlinedTextField(
                    value = locationText,
                    onValueChange = { locationText = it },
                    enabled = card.status == AgentDraftStatus.PENDING,
                    label = { Text(if (isGu) "સ્થળ (વૈકલ્પિક)" else "Location (Optional)") },
                    singleLine = true,
                    colors = agentFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            when (card.status) {
                AgentDraftStatus.PENDING -> {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onStatusChange(card.draftId, AgentDraftStatus.CANCELLED) },
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier.weight(0.8f).heightIn(min = 48.dp)
                        ) {
                            Text(if (isGu) "રદ કરો" else "Cancel")
                        }
                        Button(
                            onClick = {
                                val h = timeHour.toIntOrNull()?.coerceIn(0, 23) ?: 7
                                val m = timeMinute.toIntOrNull()?.coerceIn(0, 59) ?: 0
                                val launched = when (card.kind) {
                                    "TIMER" -> PersonalAssistantHelpers.setNativeTimer(
                                        context,
                                        (timerMinutes.toIntOrNull() ?: 5).coerceAtLeast(1) * 60,
                                        titleText
                                    )
                                    "CALENDAR" -> {
                                        val startMillis = parseIsoDateAndTimeMillis(card.dateIso, h, m)
                                        PersonalAssistantHelpers.openCalendarEventInsert(
                                            context = context,
                                            title = titleText,
                                            location = locationText,
                                            description = card.description,
                                            startMillis = startMillis
                                        )
                                    }
                                    else -> PersonalAssistantHelpers.setNativeAlarm(context, h, m, titleText)
                                }
                                if (launched) {
                                    onStatusChange(card.draftId, AgentDraftStatus.CONFIRMED)
                                } else {
                                    Toast.makeText(
                                        context,
                                        if (isGu) "સિસ્ટમ ઘડિયાળ / કેલેન્ડર એપ ઉપલબ્ધ નથી." else "Clock or Calendar app unavailable.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                            modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("agent_confirm_alarm_btn")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isGu) "✅ કન્ફર્મ / આગળ વધો" else "✅ Set Now", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                AgentDraftStatus.CONFIRMED -> StatusPillBanner(
                    text = if (isGu) "✅ સફળતાપૂર્વક ખુલી ગયું" else "✅ Launched successfully",
                    bgColor = AgentWhatsAppGreen.copy(alpha = 0.14f),
                    textColor = AgentWhatsAppGreen
                )
                AgentDraftStatus.CANCELLED -> StatusPillBanner(
                    text = if (isGu) "રદ કરવામાં આવ્યું" else "Cancelled",
                    bgColor = MaterialTheme.colorScheme.surfaceVariant,
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun parseIsoDateAndTimeMillis(dateIso: String, hour: Int, minute: Int): Long? {
    val cal = Calendar.getInstance()
    val parsed = runCatching {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso.trim())
    }.getOrNull()
    if (parsed != null) cal.time = parsed
    cal.set(Calendar.HOUR_OF_DAY, hour)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    return cal.timeInMillis
}

@Composable
fun WeatherInfoActionCard(
    card: AgentCardPayload.WeatherInfoCard,
    language: AppLanguage,
    isDark: Boolean
) {
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    val forecast = card.forecast

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_weather_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        if (forecast == null) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PersonalCardHeader(
                    icon = Icons.Filled.WbSunny,
                    title = if (isGu) "🌤️ હવામાન માહિતી" else "🌤️ Weather Info",
                    subtitle = card.query,
                    isDark = isDark
                )
                StatusPillBanner(
                    text = card.errorMessage.ifBlank {
                        if (isGu) "હવામાન માહિતી ઉપલબ્ધ નથી." else "Weather data unavailable."
                    },
                    bgColor = MaterialTheme.colorScheme.errorContainer,
                    textColor = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        } else {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AgentSageDeep)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${forecast.conditionEmoji} ${forecast.locationDisplay}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGu) forecast.conditionGu else forecast.conditionEn,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        }
                        Text(
                            text = "${forecast.temperatureC}°C",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailKVRow(
                        label = if (isGu) "અનુભવાતું તાપમાન" else "Feels Like",
                        value = "${forecast.feelsLikeC}°C"
                    )
                    DetailKVRow(
                        label = if (isGu) "ભેજ (Humidity)" else "Humidity",
                        value = "${forecast.humidityPercent}%"
                    )
                    DetailKVRow(
                        label = if (isGu) "પવનની ઝડપ" else "Wind Speed",
                        value = "${forecast.windKmh} km/h"
                    )
                    if (forecast.minTempC != null && forecast.maxTempC != null) {
                        DetailKVRow(
                            label = if (isGu) "આજનું લઘુત્તમ / મહત્તમ" else "Today Min / Max",
                            value = "${forecast.minTempC}°C / ${forecast.maxTempC}°C"
                        )
                    }
                    forecast.rainChancePercent?.let { rain ->
                        DetailKVRow(
                            label = if (isGu) "વરસાદની શક્યતા" else "Rain Chance",
                            value = "$rain%"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaLauncherActionCard(
    card: AgentCardPayload.MediaLauncherCard,
    language: AppLanguage,
    isDark: Boolean,
    onStatusChange: (String, AgentDraftStatus) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight
    var queryInput by rememberSaveable(card.draftId) { mutableStateOf(card.query) }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_media_launcher_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PersonalCardHeader(
                icon = Icons.Filled.PlayCircle,
                title = card.title,
                subtitle = card.targetType,
                isDark = isDark
            )

            if (card.targetType == "YOUTUBE") {
                OutlinedTextField(
                    value = queryInput,
                    onValueChange = { queryInput = it },
                    label = { Text(if (isGu) "YouTube પર શોધો" else "YouTube Search Query") },
                    singleLine = true,
                    colors = agentFieldColors(isDark),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Button(
                onClick = {
                    val ok = PersonalAssistantHelpers.launchUtilityApp(context, card.targetType, queryInput)
                    if (ok) {
                        onStatusChange(card.draftId, AgentDraftStatus.CONFIRMED)
                    } else {
                        Toast.makeText(
                            context,
                            if (isGu) "આ એપ ફોનમાં ઇન્સ્ટોલ નથી." else "App not installed on device.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("agent_media_launch_btn")
            ) {
                Icon(Icons.Filled.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isGu) "✅ કન્ફર્મ / ખોલો" else "✅ Launch App", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DeviceControlActionCard(
    card: AgentCardPayload.DeviceControlCard,
    language: AppLanguage,
    isDark: Boolean,
    onResult: (String, AgentDraftStatus, String) -> Unit
) {
    val context = LocalContext.current
    val bridge = remember(context) { AndroidAgentBridge(context) }
    val isGu = language == AppLanguage.GUJARATI
    val surfaceBg = if (isDark) AgentNotionCardDark else Color.White
    val borderColor = if (isDark) AgentNotionBorderDark else AgentNotionBorderLight

    Card(
        modifier = Modifier.fillMaxWidth().testTag("agent_device_control_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceBg),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PersonalCardHeader(
                icon = Icons.Filled.Settings,
                title = if (isGu) "📱 ડિવાઇસ કંટ્રોલ" else "📱 Device Control",
                subtitle = card.summaryText,
                isDark = isDark
            )

            if (card.controlType == "FLASHLIGHT") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            val (ok, msg) = bridge.setTorchEnabled(true, language)
                            onResult(card.draftId, if (ok) AgentDraftStatus.CONFIRMED else AgentDraftStatus.PENDING, msg)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("agent_torch_on_btn")
                    ) {
                        Icon(Icons.Filled.FlashlightOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "🔦 ટોર્ચ ચાલુ" else "🔦 Torch ON", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            val (ok, msg) = bridge.setTorchEnabled(false, language)
                            onResult(card.draftId, if (ok) AgentDraftStatus.CONFIRMED else AgentDraftStatus.PENDING, msg)
                        },
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("agent_torch_off_btn")
                    ) {
                        Icon(Icons.Filled.FlashlightOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "ટોર્ચ બંધ" else "Torch OFF")
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onResult(card.draftId, AgentDraftStatus.CANCELLED, "") },
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.weight(0.8f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "રદ" else "Cancel")
                    }
                    Button(
                        onClick = {
                            val (ok, msg) = when (card.controlType) {
                                "RINGER" -> bridge.updateRingerMode(card.actionValue, language)
                                "VOLUME" -> bridge.updateVolume(card.actionValue, language)
                                else -> bridge.openQuickSetting(card.actionValue, language)
                            }
                            onResult(card.draftId, if (ok) AgentDraftStatus.CONFIRMED else AgentDraftStatus.PENDING, msg)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AgentSageDeep, contentColor = Color.White),
                        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("agent_device_confirm_btn")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "✅ કન્ફર્મ / આગળ વધો" else "✅ Apply Now", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (card.resultFeedback.isNotBlank()) {
                StatusPillBanner(
                    text = card.resultFeedback,
                    bgColor = AgentWhatsAppGreen.copy(alpha = 0.14f),
                    textColor = AgentWhatsAppGreen
                )
            }
        }
    }
}

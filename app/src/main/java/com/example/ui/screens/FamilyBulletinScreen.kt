package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import coil.compose.AsyncImage
import com.example.data.ActivityLog
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.EventCountdownHelper
import com.example.domain.FamilyInsightsHelper
import com.example.domain.UpcomingCelebration
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.MapPinIcon
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val BULLETIN_CATEGORY_PREFIX = "BULLETIN_POST:"

data class BulletinCategoryOption(
    val code: String,
    val guLabel: String,
    val enLabel: String,
    val emoji: String,
    val accentColor: Color,
    val supportsPin: Boolean = false
)

val BULLETIN_CATEGORIES_GU: List<BulletinCategoryOption> = listOf(
    BulletinCategoryOption(
        code = "IMPORTANT",
        guLabel = "મહત્વની સૂચના",
        enLabel = "Important Notice",
        emoji = "📢",
        accentColor = Color(0xFF721022),
        supportsPin = true
    ),
    BulletinCategoryOption(
        code = "CONGRATS",
        guLabel = "અભિનંદન & સિદ્ધિ",
        enLabel = "Congratulations / Achievement",
        emoji = "🏆",
        accentColor = Color(0xFFB45309)
    ),
    BulletinCategoryOption(
        code = "WEDDING",
        guLabel = "સગાઈ & લગ્ન સમાચાર",
        enLabel = "Wedding / Engagement",
        emoji = "💍",
        accentColor = Color(0xFF9D174D)
    ),
    BulletinCategoryOption(
        code = "URGENT_HELP",
        guLabel = "તાત્કાલિક મદદ / રક્તદાન",
        enLabel = "Urgent Help / Blood Need",
        emoji = "🩸",
        accentColor = Color(0xFFDC2626),
        supportsPin = true
    ),
    BulletinCategoryOption(
        code = "CONDOLENCE",
        guLabel = "શોક સમાચાર / બેસણું",
        enLabel = "Condolence / Besnu",
        emoji = "🙏",
        accentColor = Color(0xFF475569)
    )
)

private fun bulletinOptionForRecord(record: CommunityRecord): BulletinCategoryOption {
    val code = record.category.removePrefix(BULLETIN_CATEGORY_PREFIX).uppercase(Locale.US)
    return BULLETIN_CATEGORIES_GU.firstOrNull { it.code == code } ?: BULLETIN_CATEGORIES_GU.first()
}

/**
 * Translates raw ActivityLog action codes (e.g., MEMBER_UPDATED, MEMBER_ADDED)
 * into clean, elder-friendly natural Gujarati / English sentences.
 */
fun formatNaturalActivityLog(log: ActivityLog, language: AppLanguage): String {
    val isGu = language == AppLanguage.GUJARATI
    val subject = log.summary.trim().ifBlank { if (isGu) "પરિવાર વિગત" else "Family record" }
    val action = log.action.trim().uppercase(Locale.US)

    val sentence = if (isGu) {
        when {
            action == "MEMBER_UPDATED" || action == "UPDATE_MEMBER" ->
                "✅ ${subject}ની માહિતી અપડેટ થઈ"
            action == "MEMBER_ADDED" || action == "MEMBER_CREATED" || action == "ADD_MEMBER" ->
                "🆕 $subject નવા સભ્ય તરીકે ઉમેરાયા"
            action == "MEMBER_DELETED" || action == "DELETE_MEMBER" ->
                "🗑️ $subject સભ્ય યાદીમાંથી દૂર કરાયા"
            action == "EVENT_SAVED" || action == "EVENT_ADDED" ->
                "🎉 '$subject' પ્રસંગ ઉમેરાયો / અપડેટ થયો"
            action == "EVENT_DELETED" ->
                "🗓️ '$subject' પ્રસંગ દૂર કરાયો"
            action == "BUSINESS_SAVED" ->
                "💼 '$subject' બિઝનેસ માહિતી સેવ થઈ"
            action == "PROFILE_SAVED" || action == "FAMILY_PROFILE_SAVED" ->
                "🏡 '$subject' પરિવાર પ્રોફાઇલ અપડેટ થઈ"
            action.startsWith("APPROVAL_APPROVED") || action == "MEMBER_APPROVED" ->
                "✔️ નવા સભ્યની નોંધણી મંજૂર થઈ ($subject)"
            action.startsWith("APPROVAL_REJECTED") ->
                "ℹ️ સભ્ય નોંધણી રદ કરવામાં આવી ($subject)"
            action.contains("BULLETIN") || action.contains("COMMUNITY") ->
                "📢 '$subject' બુલેટિન પર પ્રકાશિત થયું"
            action.contains("GALLERY") || action.contains("PHOTO") ->
                "🖼️ ગેલેરીમાં નવો ફોટો ઉમેરાયો ($subject)"
            else ->
                "📌 $subject અપડેટ થયું"
        }
    } else {
        when {
            action == "MEMBER_UPDATED" || action == "UPDATE_MEMBER" ->
                "✅ $subject's profile was updated"
            action == "MEMBER_ADDED" || action == "MEMBER_CREATED" || action == "ADD_MEMBER" ->
                "🆕 $subject joined the family directory"
            action == "MEMBER_DELETED" || action == "DELETE_MEMBER" ->
                "🗑️ $subject was removed from directory"
            action == "EVENT_SAVED" || action == "EVENT_ADDED" ->
                "🎉 Event '$subject' was saved"
            action == "BUSINESS_SAVED" ->
                "💼 Business '$subject' was saved"
            action == "PROFILE_SAVED" || action == "FAMILY_PROFILE_SAVED" ->
                "🏡 Family profile '$subject' was updated"
            action.startsWith("APPROVAL_APPROVED") ->
                "✔️ Member registration approved ($subject)"
            else ->
                "📌 $subject updated"
        }
    }

    return if (log.actorName.isNotBlank()) "$sentence • ${log.actorName}" else sentence
}

/**
 * Elder-friendly Digital Family Noticeboard ("પરિવાર બુલેટિન & સૂચનાઓ"):
 * - Tab 0: Main Bulletin & Notices feed (15-day Upcoming Birthdays & Anniversaries with 1-tap WhatsApp wish,
 *          Pinned & Categorized Bulletin Posts with WhatsApp share, Active SOS alerts, Upcoming Events)
 * - Tab 1: Secondary "પ્રવૃત્તિ લોગ / Activity" tab showing natural Gujarati activity sentences
 * - Floating `+` button for "+ નવી સૂચના / સમાચાર ઉમેરો" modal with 5 Gujarati categories, Pin toggle & Photo upload.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyBulletinScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    activityLogs: List<ActivityLog>,
    communityRecords: List<CommunityRecord>,
    currentUserName: String = "",
    onSaveCommunityRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteCommunityRecord: (String) -> Unit,
    onMarkNoticesSeen: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    LaunchedEffect(communityRecords.size) {
        onMarkNoticesSeen()
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Noticeboard, 1 = Activity Log
    var selectedCategoryCode by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingPost by remember { mutableStateOf<CommunityRecord?>(null) }
    var postPendingDelete by remember { mutableStateOf<CommunityRecord?>(null) }

    // 15-day upcoming birthdays & anniversaries
    val upcoming15DayCelebrations = remember(members) {
        FamilyInsightsHelper.upcomingCelebrations(members)
            .filter { it.daysRemaining in 0..15 }
    }

    // Active emergency SOS alerts
    val activeSos = remember(communityRecords) {
        communityRecords.filter { it.moduleType == "SOS_ALERT" && it.status == "ACTIVE" }
    }

    // Published bulletin posts sorted: Pinned (verified == true) first, then newest first
    val bulletinPosts = remember(communityRecords, selectedCategoryCode) {
        communityRecords
            .filter { it.category.startsWith(BULLETIN_CATEGORY_PREFIX) }
            .filter { rec ->
                selectedCategoryCode == null ||
                    rec.category.removePrefix(BULLETIN_CATEGORY_PREFIX).equals(selectedCategoryCode, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<CommunityRecord> { it.verified }
                    .thenByDescending { it.createdAt?.seconds ?: 0L }
            )
    }

    val upcomingEvents = remember(events) {
        events
            .filterNot { EventCountdownHelper.isCompleted(it.eventDate) }
            .sortedBy { EventCountdownHelper.daysUntilEvent(it.eventDate) ?: Int.MAX_VALUE }
            .take(5)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isGu) "પરિવાર બુલેટિન & સૂચનાઓ" else "Family Bulletin & Notices",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("bulletin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (activeTab == 0) {
                FloatingActionButton(
                    onClick = {
                        editingPost = null
                        showCreateDialog = true
                    },
                    containerColor = RoyalMaroon,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("bulletin_add_post_fab")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = if (isGu) "નવી સૂચના / સમાચાર ઉમેરો" else "Create Bulletin Post"
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Primary vs Secondary Tab Switcher ("બુલેટિન & સૂચનાઓ" vs "પ્રવૃત્તિ લોગ / Activity")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    leadingIcon = { Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = {
                        Text(
                            text = if (isGu) "બુલેટિન & સૂચનાઓ" else "Bulletin & Notices",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalMaroon,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("bulletin_tab_notices")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    leadingIcon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = {
                        Text(
                            text = if (isGu) "પ્રવૃત્તિ લોગ (${activityLogs.size})" else "Activity (${activityLogs.size})",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalMaroon,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.testTag("bulletin_tab_activity")
                )
            }

            if (activeTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Active Emergency SOS Alerts (if any)
                    if (activeSos.isNotEmpty()) {
                        item(key = "sos_header") {
                            Text(
                                text = if (isGu) "🚨 તાત્કાલિક SOS મદદ સૂચના" else "🚨 Active SOS Alerts",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(activeSos, key = { "sos_${it.id}" }) { sos ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        Text(sos.displayTitle(language), fontWeight = FontWeight.Bold)
                                    }
                                    if (sos.location.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            MapPinIcon(size = 13.dp, tint = MaterialTheme.colorScheme.error)
                                            Text(sos.location, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    if (sos.details.isNotBlank()) {
                                        Text(sos.details, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }

                    // 2. Enhanced "🎂 આગામી જન્મદિવસ & વર્ષગાંઠ" (Next 15 Days)
                    item(key = "celebrations_15d_section") {
                        BulletinCelebrations15DaysSection(
                            celebrations = upcoming15DayCelebrations,
                            language = language,
                            onSendWhatsAppWish = { cel ->
                                sendBulletinCelebrationWhatsApp(context, cel, language)
                            }
                        )
                    }

                    // 3. Noticeboard Header + Quick Create Button + Category Filter Chips
                    item(key = "noticeboard_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isGu) "📢 પરિવાર નોટિસબોર્ડ (${bulletinPosts.size})" else "📢 Family Noticeboard (${bulletinPosts.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalMaroon
                                )
                                TextButton(
                                    onClick = {
                                        editingPost = null
                                        showCreateDialog = true
                                    },
                                    modifier = Modifier.testTag("bulletin_inline_add_btn")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isGu) "નવી સૂચના" else "New Post", fontWeight = FontWeight.Bold)
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedCategoryCode == null,
                                        onClick = { selectedCategoryCode = null },
                                        label = { Text(if (isGu) "બધા" else "All") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalMaroon,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                                items(BULLETIN_CATEGORIES_GU, key = { it.code }) { opt ->
                                    FilterChip(
                                        selected = selectedCategoryCode == opt.code,
                                        onClick = {
                                            selectedCategoryCode = if (selectedCategoryCode == opt.code) null else opt.code
                                        },
                                        label = { Text("${opt.emoji} ${if (isGu) opt.guLabel else opt.enLabel}") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = opt.accentColor,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    if (bulletinPosts.isEmpty()) {
                        item(key = "bulletin_empty") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = RoyalMaroon.copy(alpha = 0.1f),
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Filled.NotificationsActive,
                                                contentDescription = null,
                                                tint = RoyalMaroon,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isGu) "પરિવાર માટે પ્રથમ સૂચના કે સમાચાર મૂકો" else "Post the First Family Notice",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isGu) "મહત્વની સૂચના, અભિનંદન, સગાઈ-લગ્ન સમાચાર, રક્તદાન મદદ કે શોક સમાચાર પરિવાર સાથે તરત શેર કરો."
                                        else "Share important announcements, achievements, wedding news, urgent help, or condolences instantly.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            editingPost = null
                                            showCreateDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RoyalMaroon,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isGu) "+ નવી સૂચના / સમાચાર ઉમેરો" else "+ Add Notice / News",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(bulletinPosts, key = { it.id }) { post ->
                            BulletinPostCard(
                                post = post,
                                language = language,
                                onShareWhatsApp = { shareBulletinPostToWhatsApp(context, post, language) },
                                onEdit = {
                                    editingPost = post
                                    showCreateDialog = true
                                },
                                onDelete = { postPendingDelete = post }
                            )
                        }
                    }

                    // 4. Upcoming Family Events Digest
                    if (upcomingEvents.isNotEmpty()) {
                        item(key = "bulletin_events_header") {
                            Text(
                                text = if (isGu) "📅 આગામી પરિવાર પ્રસંગો" else "📅 Upcoming Family Events",
                                style = MaterialTheme.typography.titleSmall,
                                color = RoyalMaroon,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(upcomingEvents, key = { "bev_${it.id}" }) { ev ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = RoyalMaroon.copy(alpha = 0.1f),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Event, contentDescription = null, tint = RoyalMaroon)
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = ev.displayTitle(language),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = EventCountdownHelper.formatReadableDate(ev.eventDate, language),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (ev.location.isNotBlank()) {
                                                Text("•", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                MapPinIcon(size = 13.dp, tint = LocationPinAccentColor)
                                                Text(
                                                    text = ev.location,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = SaffronGold.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = EventCountdownHelper.countdownBadgeText(ev.eventDate, language),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = RoyalMaroon,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Secondary Tab: Natural Gujarati Activity Log ("પ્રવૃત્તિ લોગ / Activity")
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = if (isGu) "📋 પરિવાર પ્રવૃત્તિ ઇતિહાસ" else "📋 Family Activity History",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RoyalMaroon
                        )
                    }
                    if (activityLogs.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.History, contentDescription = null, tint = RoyalMaroon, modifier = Modifier.size(34.dp))
                                    Text(
                                        text = if (isGu) "હજી કોઈ પ્રવૃત્તિ નોંધાયેલ નથી." else "No family activity recorded yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(activityLogs, key = { "act_${it.id}" }) { log ->
                            val naturalText = remember(log, language) {
                                formatNaturalActivityLog(log, language)
                            }
                            val dateStr = remember(log.createdAt) {
                                log.createdAt?.toDate()?.let { d ->
                                    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(d)
                                }.orEmpty()
                            }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("activity_log_item_${log.id}"),
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = naturalText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (dateStr.isNotBlank()) {
                                        Text(
                                            text = dateStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

    if (showCreateDialog) {
        AddEditBulletinPostDialog(
            language = language,
            initialPost = editingPost,
            defaultAuthorName = currentUserName,
            onDismiss = {
                showCreateDialog = false
                editingPost = null
            },
            onSave = { rec ->
                onSaveCommunityRecord(rec) {
                    showCreateDialog = false
                    editingPost = null
                }
            }
        )
    }

    postPendingDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { postPendingDelete = null },
            title = { Text(if (isGu) "સૂચના કાઢી નાખવી છે?" else "Delete Notice?") },
            text = {
                Text(
                    if (isGu) "શું તમે ખરેખર '${post.displayTitle(language)}' બુલેટિનમાંથી કાઢી નાખવા માંગો છો?"
                    else "Are you sure you want to delete '${post.displayTitle(language)}' from the bulletin?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCommunityRecord(post.id)
                        postPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isGu) "કાઢી નાખો" else "Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { postPendingDelete = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun BulletinCelebrations15DaysSection(
    celebrations: List<UpcomingCelebration>,
    language: AppLanguage,
    onSendWhatsAppWish: (UpcomingCelebration) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isGu) "🎂 આગામી જન્મદિવસ & વર્ષગાંઠ (૧૫ દિવસ)" else "🎂 Birthdays & Anniversaries (Next 15 Days)",
                style = MaterialTheme.typography.titleSmall,
                color = RoyalMaroon,
                fontWeight = FontWeight.Bold
            )
            if (celebrations.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SaffronGold.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = if (isGu) "${EventCountdownHelper.toGujaratiDigits(celebrations.size)} શુભ દિન" else "${celebrations.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = RoyalMaroon,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (celebrations.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Cake, contentDescription = null, tint = SaffronGold)
                    Text(
                        text = if (isGu) "આગામી ૧૫ દિવસમાં કોઈ જન્મદિવસ કે લગ્ન વર્ષગાંઠ નોંધાયેલ નથી."
                        else "No birthdays or anniversaries in the next 15 days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                celebrations.forEach { cel ->
                    val isToday = cel.daysRemaining == 0
                    val countdownBadge = when {
                        isToday -> if (isGu) "🎉 આજે છે!" else "🎉 Today!"
                        cel.daysRemaining == 1 -> if (isGu) "⏳ આવતીકાલે" else "⏳ Tomorrow"
                        else -> if (isGu) "⏳ ${EventCountdownHelper.toGujaratiDigits(cel.daysRemaining)} દિવસ બાકી" else "⏳ ${cel.daysRemaining} days left"
                    }
                    val initials = remember(cel.member, language) {
                        cel.member.displayName(language)
                            .trim()
                            .split(Regex("\\s+"))
                            .filter { it.isNotBlank() }
                            .take(2)
                            .joinToString("") { it.take(1).uppercase(Locale.getDefault()) }
                            .ifBlank { "BP" }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bulletin_cel_${cel.member.id}_${cel.isBirthday}"),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            width = if (isToday) 1.5.dp else 1.dp,
                            color = if (isToday) SaffronGold else SaffronGold.copy(alpha = 0.4f)
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isToday) Color(0xFFFFFBEB) else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Member Photo or High-Contrast Initials Avatar
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(if (cel.isBirthday) Color(0xFF047857) else RoyalMaroon)
                                        .border(2.dp, SaffronGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cel.member.profilePhotoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = cel.member.profilePhotoUri,
                                            contentDescription = cel.member.displayName(language),
                                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(
                                            text = initials,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = cel.member.displayName(language),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (cel.isBirthday) Icons.Filled.Cake else Icons.Filled.Favorite,
                                            contentDescription = null,
                                            tint = if (cel.isBirthday) Color(0xFFB45309) else RoyalMaroon,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "${if (cel.isBirthday) (if (isGu) "જન્મદિવસ" else "Birthday") else (if (isGu) "લગ્ન વર્ષગાંઠ" else "Anniversary")} • ${cel.dateString}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isToday) Color(0xFF15803D) else SaffronGold.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = countdownBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToday) Color.White else RoyalMaroon,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = { onSendWhatsAppWish(cel) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1B8A4B),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bulletin_wish_wa_${cel.member.id}")
                            ) {
                                Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isGu) "📲 WhatsApp શુભેચ્છા" else "📲 Send WhatsApp Wish",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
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
private fun BulletinPostCard(
    post: CommunityRecord,
    language: AppLanguage,
    onShareWhatsApp: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val option = remember(post.category) { bulletinOptionForRecord(post) }
    val isPinned = post.verified

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bulletin_post_card_${post.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isPinned) 1.5.dp else 1.dp,
            color = if (isPinned) SaffronGold else option.accentColor.copy(alpha = 0.28f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPinned) 4.dp else 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Category + Pinned Banner Strip
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                option.accentColor.copy(alpha = 0.16f),
                                option.accentColor.copy(alpha = 0.05f)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = option.accentColor
                    ) {
                        Text(
                            text = "${option.emoji} ${if (isGu) option.guLabel else option.enLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (isPinned) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SaffronGold
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.PushPin, contentDescription = "Pinned", tint = Color(0xFF4B0714), modifier = Modifier.size(13.dp))
                                Text(
                                    text = if (isGu) "પિન કરેલ" else "Pinned",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF4B0714)
                                )
                            }
                        }
                    }
                }
            }

            // Optional Attached Photo
            if (post.photoUri.isNotBlank()) {
                AsyncImage(
                    model = post.photoUri,
                    contentDescription = post.displayTitle(language),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = post.displayTitle(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val meta = listOf(
                            post.subtitle.takeIf { it.isNotBlank() }?.let { "👤 $it" },
                            post.eventDate.takeIf { it.isNotBlank() }?.let {
                                EventCountdownHelper.formatReadableDate(it, language)
                            }
                        ).filterNotNull().joinToString(" • ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Notice", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Notice", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                if (post.details.isNotBlank()) {
                    Text(
                        text = post.details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (post.publicContact.isNotBlank()) {
                    OutlinedButton(
                        onClick = { ContactAndExportHelpers.dialPhone(context, post.publicContact) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "સંપર્ક કરો: ${post.publicContact}" else "Call: ${post.publicContact}",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Button(
                    onClick = onShareWhatsApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1B8A4B),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulletin_share_wa_${post.id}")
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "WhatsApp પર શેર કરો" else "Share on WhatsApp",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * "+ નવી સૂચના / સમાચાર ઉમેરો" Create / Edit Bulletin Post Modal
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEditBulletinPostDialog(
    language: AppLanguage,
    initialPost: CommunityRecord?,
    defaultAuthorName: String,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }

    val initialCode = remember(initialPost) {
        initialPost?.category?.removePrefix(BULLETIN_CATEGORY_PREFIX)?.uppercase(Locale.US)
            ?.takeIf { code -> BULLETIN_CATEGORIES_GU.any { it.code == code } }
            ?: "IMPORTANT"
    }

    var selectedCategoryCode by remember(initialPost) { mutableStateOf(initialCode) }
    var isPinned by remember(initialPost) { mutableStateOf(initialPost?.verified ?: false) }
    var title by remember(initialPost) { mutableStateOf(initialPost?.displayTitle(language).orEmpty()) }
    var message by remember(initialPost) { mutableStateOf(initialPost?.details.orEmpty()) }
    var contactPhone by remember(initialPost) { mutableStateOf(initialPost?.publicContact.orEmpty()) }
    var photoUri by remember(initialPost) { mutableStateOf(initialPost?.photoUri.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedOpt = BULLETIN_CATEGORIES_GU.firstOrNull { it.code == selectedCategoryCode }
        ?: BULLETIN_CATEGORIES_GU.first()

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            photoUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialPost != null) {
                    if (isGu) "સૂચના / સમાચાર સુધારો" else "Edit Bulletin Post"
                } else {
                    if (isGu) "નવી સૂચના / સમાચાર ઉમેરો" else "Create Bulletin Post"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = RoyalMaroon
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isGu) "શ્રેણી પસંદ કરો:" else "Select Category:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BULLETIN_CATEGORIES_GU.forEach { opt ->
                        val active = selectedCategoryCode == opt.code
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedCategoryCode = opt.code
                                if (!opt.supportsPin) isPinned = false
                            },
                            label = {
                                Text(
                                    text = "${opt.emoji} ${if (isGu) opt.guLabel else opt.enLabel}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = opt.accentColor,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("bulletin_cat_${opt.code}")
                        )
                    }
                }

                // Pin at top toggle for Important Notice
                if (selectedOpt.supportsPin) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SaffronGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PushPin, contentDescription = null, tint = RoyalMaroon, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isGu) "ટોચ પર પિન કરો (Pin at Top)" else "Pin at Top of Noticeboard",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Switch(
                                checked = isPinned,
                                onCheckedChange = { isPinned = it },
                                modifier = Modifier.testTag("bulletin_pin_switch")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMsg = null
                    },
                    label = { Text(if (isGu) "શીર્ષક *" else "Title *") },
                    placeholder = {
                        Text(
                            if (isGu) "દા.ત. આગામી રવિવારે પરિવાર બેઠક" else "e.g. Family Meeting This Sunday"
                        )
                    },
                    singleLine = true,
                    isError = errorMsg != null && title.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulletin_title_input")
                )

                OutlinedTextField(
                    value = message,
                    onValueChange = {
                        message = it
                        errorMsg = null
                    },
                    label = { Text(if (isGu) "ગુજરાતી સંદેશ / વિગત *" else "Message Body *") },
                    placeholder = {
                        Text(if (isGu) "સમગ્ર પરિવાર માટે સંપૂર્ણ માહિતી લખો..." else "Write full announcement details...")
                    },
                    minLines = 3,
                    maxLines = 6,
                    isError = errorMsg != null && message.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bulletin_message_input")
                )

                if (selectedCategoryCode == "URGENT_HELP" || selectedCategoryCode == "CONDOLENCE") {
                    OutlinedTextField(
                        value = contactPhone,
                        onValueChange = { contactPhone = it },
                        label = { Text(if (isGu) "સંપર્ક મોબાઈલ નંબર (વૈકલ્પિક)" else "Contact Phone (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Optional Photo Upload
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (photoUri.isNotBlank()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                AsyncImage(
                                    model = photoUri,
                                    contentDescription = "Bulletin Photo Preview",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = { photoUri = "" },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(28.dp)
                                        .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove Photo", tint = Color.White, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("bulletin_upload_photo_btn")
                        ) {
                            Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = RoyalMaroon, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (photoUri.isBlank()) {
                                    if (isGu) "ફોટો અપલોડ કરો (વૈકલ્પિક)" else "Upload Photo (Optional)"
                                } else {
                                    if (isGu) "ફોટો બદલો" else "Change Photo"
                                },
                                color = RoyalMaroon,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanMsg = message.trim()
                    if (cleanTitle.isBlank()) {
                        errorMsg = if (isGu) "કૃપા કરીને શીર્ષક દાખલ કરો." else "Please enter a title."
                        return@Button
                    }
                    if (cleanMsg.isBlank()) {
                        errorMsg = if (isGu) "કૃપા કરીને સંદેશ લખો." else "Please enter message details."
                        return@Button
                    }
                    val base = initialPost ?: CommunityRecord()
                    onSave(
                        base.copy(
                            moduleType = "FAMILY_SUPPORT",
                            category = "$BULLETIN_CATEGORY_PREFIX$selectedCategoryCode",
                            title = cleanTitle,
                            gujaratiTitle = cleanTitle,
                            subtitle = base.subtitle.ifBlank {
                                defaultAuthorName.ifBlank { if (isGu) "પરિવાર સભ્ય" else "Family Member" }
                            },
                            details = cleanMsg,
                            eventDate = base.eventDate.ifBlank { today },
                            publicContact = contactPhone.trim(),
                            photoUri = photoUri.trim(),
                            status = "ACTIVE",
                            verified = selectedOpt.supportsPin && isPinned,
                            consentGiven = true
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("bulletin_publish_btn")
            ) {
                Text(
                    text = if (isGu) "પ્રકાશિત કરો" else "Publish",
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

private fun shareBulletinPostToWhatsApp(
    context: Context,
    post: CommunityRecord,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val opt = bulletinOptionForRecord(post)
    val caption = buildString {
        appendLine("${opt.emoji} *બગલા પરિવાર • ${if (isGu) opt.guLabel else opt.enLabel}*")
        appendLine("*${post.displayTitle(language)}*")
        if (post.details.isNotBlank()) {
            appendLine()
            appendLine(post.details)
        }
        if (post.publicContact.isNotBlank()) {
            appendLine()
            appendLine("📞 ${if (isGu) "સંપર્ક" else "Contact"}: ${post.publicContact}")
        }
        if (post.subtitle.isNotBlank()) {
            appendLine("— ${post.subtitle} (BAGLA PARIVAR)")
        }
    }.trim()

    if (post.photoUri.isNotBlank()) {
        DigitalInvitationGenerator.sharePhotoUri(
            context = context,
            uriString = post.photoUri,
            caption = caption,
            preferWhatsApp = true
        )
    } else {
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, caption)
        }
        val opened = runCatching {
            context.startActivity(waIntent)
            true
        }.getOrDefault(false)
        if (!opened) {
            ContactAndExportHelpers.shareText(context, post.displayTitle(language), caption)
        }
    }
}

private fun sendBulletinCelebrationWhatsApp(
    context: Context,
    cel: UpcomingCelebration,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val name = cel.member.displayName(language)
    val msg = if (cel.isBirthday) {
        if (isGu) {
            "🎂 જન્મદિવસની ખૂબ ખૂબ શુભેચ્છાઓ $name! 🎉\nપ્રભુ આપને ઉત્તમ સ્વાસ્થ્ય, લાંબું આયુષ્ય અને જીવનમાં ખૂબ સુખ-શાંતિ અર્પે એ જ પ્રાર્થના.\n— બગલા પરિવાર (BAGLA PARIVAR) 🙏"
        } else {
            "🎂 Happy Birthday $name! 🎉 Wishing you great health, happiness, and prosperity.\n— BAGLA PARIVAR 🙏"
        }
    } else {
        if (isGu) {
            "💐 લગ્ન વર્ષગાંઠની હાર્દિક શુભેચ્છાઓ $name! ❤️\nઆપનું દાંપત્ય જીવન સદા ખુશહાલ અને પ્રેમમય રહે એ જ શુભકામના.\n— બગલા પરિવાર (BAGLA PARIVAR) 🙏"
        } else {
            "💐 Happy Wedding Anniversary $name! ❤️ Wishing you endless love and joy together.\n— BAGLA PARIVAR 🙏"
        }
    }
    val phoneDigits = cel.member.phone.filter { it.isDigit() }
    if (phoneDigits.length >= 10) {
        ContactAndExportHelpers.openWhatsApp(context, cel.member.phone, msg)
    } else {
        val waIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, msg)
        }
        val opened = runCatching {
            context.startActivity(waIntent)
            true
        }.getOrDefault(false)
        if (!opened) {
            ContactAndExportHelpers.shareText(context, "WhatsApp Wish", msg)
        }
    }
}

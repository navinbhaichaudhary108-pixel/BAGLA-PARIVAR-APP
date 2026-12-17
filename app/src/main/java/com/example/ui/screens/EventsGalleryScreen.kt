package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.GalleryItem
import com.example.domain.ContactAndExportHelpers
import com.example.domain.EventCountdownHelper
import com.example.domain.EventMetadataCodec
import com.example.domain.FamilyInsightsHelper
import com.example.domain.GalleryMetadataCodec
import com.example.domain.RsvpCodec
import com.example.domain.UpcomingCelebration
import com.example.domain.eventCategoryLabel
import com.example.domain.isCondolenceEvent
import com.example.ui.components.AddEditEventDialog
import com.example.ui.components.AddEventRideDialog
import com.example.ui.components.AddEventSevaDialog
import com.example.ui.components.AddGalleryPhotoDialog
import com.example.ui.components.ConfirmedGuestListDialog
import com.example.ui.components.DigitalInvitationPreviewDialog
import com.example.ui.components.FamilyGallerySection
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.MapPinIcon
import com.example.ui.components.RsvpHeadcountDialog
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.RoyalMaroon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventsGalleryScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    galleryItems: List<GalleryItem>,
    onSaveEvent: (FamilyEvent, () -> Unit) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onAddGalleryItem: (GalleryItem, () -> Unit) -> Unit,
    onDeleteGalleryItem: (String) -> Unit,
    onUpdateRsvp: (FamilyEvent, String, Int) -> Unit = { _, _, _ -> },
    onUpdateGalleryItem: (GalleryItem) -> Unit = {},
    communityRecords: List<CommunityRecord> = emptyList(),
    onSaveCommunityRecord: (CommunityRecord, () -> Unit) -> Unit = { _, done -> done() },
    onDeleteCommunityRecord: (String) -> Unit = {},
    currentUserId: String = "",
    currentUserName: String = "",
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var activeSection by remember { mutableIntStateOf(0) } // 0 = Events, 1 = Gallery
    var showAddEventDialog by remember { mutableStateOf(false) }
    var eventBeingEdited by remember { mutableStateOf<FamilyEvent?>(null) }
    var invitePreviewEvent by remember { mutableStateOf<FamilyEvent?>(null) }
    var rsvpHeadcountEvent by remember { mutableStateOf<FamilyEvent?>(null) }
    var guestListEvent by remember { mutableStateOf<FamilyEvent?>(null) }
    var sevaDialogEvent by remember { mutableStateOf<FamilyEvent?>(null) }
    var rideDialogEvent by remember { mutableStateOf<FamilyEvent?>(null) }
    var pendingPhotoUri by remember { mutableStateOf<String?>(null) }
    var eventPendingDelete by remember { mutableStateOf<FamilyEvent?>(null) }
    var photoPendingDelete by remember { mutableStateOf<GalleryItem?>(null) }
    var showCompletedEvents by remember { mutableStateOf(true) }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            pendingPhotoUri = uri.toString()
        }
    }

    val upcomingCelebrations = remember(members) {
        FamilyInsightsHelper.upcomingCelebrations(members)
    }
    val deathRemembrances = remember(members) {
        FamilyInsightsHelper.upcomingDeathAnniversaries(members)
    }

    // Separate Upcoming vs Completed Events cleanly
    val upcomingEvents = remember(events) {
        events
            .filterNot { EventCountdownHelper.isCompleted(it.eventDate) }
            .sortedBy { EventCountdownHelper.daysUntilEvent(it.eventDate) ?: Int.MAX_VALUE }
    }
    val completedEvents = remember(events) {
        events
            .filter { EventCountdownHelper.isCompleted(it.eventDate) }
            .sortedByDescending { it.eventDate }
    }

    val effectiveUserKey = currentUserId.ifBlank { currentUserName.ifBlank { "local_user" } }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (onBack != null) {
                TopAppBar(
                    title = {
                        Text(
                            text = if (isGu) "પ્રસંગો, RSVP અને ગેલેરી" else "Events, RSVP & Gallery",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("events_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }

            // Section Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = activeSection == 0,
                    onClick = { activeSection = 0 },
                    leadingIcon = { Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = {
                        Text(
                            text = if (isGu) "પ્રસંગો & RSVP (${events.size})" else "Events & RSVP (${events.size})",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalMaroon,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.testTag("tab_events_chip")
                )
                FilterChip(
                    selected = activeSection == 1,
                    onClick = { activeSection = 1 },
                    leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = {
                        Text(
                            text = if (isGu) "પરિવાર ગેલેરી (${galleryItems.size})" else "Gallery (${galleryItems.size})",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RoyalMaroon,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.testTag("tab_gallery_chip")
                )
            }

            if (activeSection == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. 🎂 આગામી જન્મદિવસ અને લગ્નતિથિ Strip with 1-tap WhatsApp Wish
                    if (upcomingCelebrations.isNotEmpty()) {
                        item(key = "celebrations_strip") {
                            UpcomingCelebrationsStrip(
                                celebrations = upcomingCelebrations,
                                language = language,
                                onWishWhatsApp = { cel ->
                                    sendCelebrationWhatsAppWish(context, cel, language)
                                }
                            )
                        }
                    }

                    // Subtle Death Anniversary Remembrance Strip
                    if (deathRemembrances.isNotEmpty()) {
                        item(key = "remembrance_strip") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isGu) "🙏 પુણ્યતિથિ સ્મૃતિ (શ્રદ્ધાંજલિ)" else "🙏 Death Anniversaries",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(deathRemembrances.take(8), key = { "rem_${it.member.id}" }) { rem ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .width(210.dp)
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "${if (isGu) "સ્વ. " else "Late "}${rem.member.displayName(language)}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = if (isGu) {
                                                        "પુણ્યતિથિ: ${rem.deathDate} • ${EventCountdownHelper.toGujaratiDigits(rem.daysRemaining)} દિવસ બાકી"
                                                    } else {
                                                        "${rem.deathDate} • ${rem.daysRemaining}d left"
                                                    },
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

                    // 2. આગામી પ્રસંગો (Upcoming Events) Section Header
                    item(key = "upcoming_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGu) "🎉 આગામી પ્રસંગો (${upcomingEvents.size})" else "🎉 Upcoming Events (${upcomingEvents.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RoyalMaroon
                            )
                            TextButton(
                                onClick = { showAddEventDialog = true },
                                modifier = Modifier.testTag("inline_add_event_btn")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isGu) "નવો પ્રસંગ" else "Add Event", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (upcomingEvents.isEmpty() && completedEvents.isEmpty()) {
                        item(key = "events_empty") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = RoyalMaroon.copy(alpha = 0.1f),
                                        modifier = Modifier.size(60.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Filled.Campaign,
                                                contentDescription = null,
                                                tint = RoyalMaroon,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isGu) "હજી કોઈ પ્રસંગ કે સૂચના ઉમેરેલ નથી" else "No Family Events Yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isGu) "લગ્ન, સ્નેહમિલન, ધાર્મિક પ્રસંગ કે સૂચના ઉમેરો અને ૧ ક્લિકમાં ડિજિટલ આમંત્રણ કાર્ડ બનાવો."
                                        else "Add a family wedding, gathering, or notice and generate digital invitation cards in one tap.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { showAddEventDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = RoyalMaroon,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (isGu) "નવો પ્રસંગ / સૂચના ઉમેરો" else "Add Event / Notice",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        if (upcomingEvents.isEmpty()) {
                            item(key = "no_upcoming_card") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isGu) "હાલમાં કોઈ આગામી પ્રસંગ નોંધાયેલ નથી." else "No upcoming events scheduled right now.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(upcomingEvents, key = { it.id }) { event ->
                                val sevaTasks = remember(communityRecords, event.id) {
                                    communityRecords.filter {
                                        it.moduleType == "SEVA_EXCHANGE" && it.category == "EVENT_SEVA:${event.id}"
                                    }
                                }
                                val rideOffers = remember(communityRecords, event.id) {
                                    communityRecords.filter {
                                        it.moduleType == "RIDE_SHARE" && it.category == "EVENT_RIDE:${event.id}"
                                    }
                                }
                                EventHubCard(
                                    event = event,
                                    language = language,
                                    currentUserId = effectiveUserKey,
                                    sevaTasks = sevaTasks,
                                    rideOffers = rideOffers,
                                    isCompleted = false,
                                    onGenerateInvite = { invitePreviewEvent = event },
                                    onTapYes = { rsvpHeadcountEvent = event },
                                    onTapMaybe = { onUpdateRsvp(event, "MAYBE", 0) },
                                    onTapNo = { onUpdateRsvp(event, "NO", 0) },
                                    onOpenGuestList = { guestListEvent = event },
                                    onAddSeva = { sevaDialogEvent = event },
                                    onDeleteSeva = onDeleteCommunityRecord,
                                    onAddRide = { rideDialogEvent = event },
                                    onDeleteRide = onDeleteCommunityRecord,
                                    onEdit = { eventBeingEdited = event },
                                    onDelete = { eventPendingDelete = event }
                                )
                            }
                        }

                        // 3. પૂર્ણ થયેલા પ્રસંગો (Completed Events) Section
                        if (completedEvents.isNotEmpty()) {
                            item(key = "completed_header") {
                                Surface(
                                    onClick = { showCompletedEvents = !showCompletedEvents },
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("completed_events_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isGu) "✓ પૂર્ણ થયેલા પ્રસંગો (${completedEvents.size})" else "✓ Completed Events (${completedEvents.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Icon(
                                            imageVector = if (showCompletedEvents) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = "Toggle Completed Events"
                                        )
                                    }
                                }
                            }
                            if (showCompletedEvents) {
                                items(completedEvents, key = { "done_${it.id}" }) { event ->
                                    val sevaTasks = remember(communityRecords, event.id) {
                                        communityRecords.filter {
                                            it.moduleType == "SEVA_EXCHANGE" && it.category == "EVENT_SEVA:${event.id}"
                                        }
                                    }
                                    val rideOffers = remember(communityRecords, event.id) {
                                        communityRecords.filter {
                                            it.moduleType == "RIDE_SHARE" && it.category == "EVENT_RIDE:${event.id}"
                                        }
                                    }
                                    EventHubCard(
                                        event = event,
                                        language = language,
                                        currentUserId = effectiveUserKey,
                                        sevaTasks = sevaTasks,
                                        rideOffers = rideOffers,
                                        isCompleted = true,
                                        onGenerateInvite = { invitePreviewEvent = event },
                                        onTapYes = { rsvpHeadcountEvent = event },
                                        onTapMaybe = { onUpdateRsvp(event, "MAYBE", 0) },
                                        onTapNo = { onUpdateRsvp(event, "NO", 0) },
                                        onOpenGuestList = { guestListEvent = event },
                                        onAddSeva = { sevaDialogEvent = event },
                                        onDeleteSeva = onDeleteCommunityRecord,
                                        onAddRide = { rideDialogEvent = event },
                                        onDeleteRide = onDeleteCommunityRecord,
                                        onEdit = { eventBeingEdited = event },
                                        onDelete = { eventPendingDelete = event }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Enhanced Album-Grouped Family Gallery with Likes & Full-Screen Viewer
                FamilyGallerySection(
                    language = language,
                    galleryItems = galleryItems,
                    currentUserKey = effectiveUserKey,
                    onToggleLike = { photo ->
                        val toggled = GalleryMetadataCodec.toggleLike(photo, effectiveUserKey)
                        onUpdateGalleryItem(toggled)
                    },
                    onRequestDelete = { photoPendingDelete = it },
                    onPickPhoto = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                )
            }
        }

        FloatingActionButton(
            onClick = {
                if (activeSection == 0) {
                    showAddEventDialog = true
                } else {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            },
            containerColor = RoyalMaroon,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_event_or_photo_fab")
        ) {
            Icon(
                imageVector = if (activeSection == 0) Icons.Filled.Add else Icons.Filled.AddPhotoAlternate,
                contentDescription = if (activeSection == 0) "Add Event" else "Pick Photo"
            )
        }
    }

    // --- Dialogs ---
    if (showAddEventDialog || eventBeingEdited != null) {
        AddEditEventDialog(
            language = language,
            existingEvent = eventBeingEdited,
            defaultHostName = currentUserName,
            onDismiss = {
                showAddEventDialog = false
                eventBeingEdited = null
            },
            onSave = { event ->
                onSaveEvent(event) {
                    showAddEventDialog = false
                    eventBeingEdited = null
                }
            }
        )
    }

    invitePreviewEvent?.let { ev ->
        DigitalInvitationPreviewDialog(
            event = ev,
            language = language,
            defaultHostName = currentUserName,
            onDismiss = { invitePreviewEvent = null }
        )
    }

    rsvpHeadcountEvent?.let { ev ->
        val (_, currentCount) = RsvpCodec.myChoiceAndCount(ev, effectiveUserKey)
        RsvpHeadcountDialog(
            event = ev,
            initialCount = currentCount.coerceAtLeast(1),
            language = language,
            onDismiss = { rsvpHeadcountEvent = null },
            onConfirm = { guestCount ->
                onUpdateRsvp(ev, "YES", guestCount)
                rsvpHeadcountEvent = null
            }
        )
    }

    guestListEvent?.let { ev ->
        val freshEvent = events.firstOrNull { it.id == ev.id } ?: ev
        ConfirmedGuestListDialog(
            event = freshEvent,
            language = language,
            onDismiss = { guestListEvent = null }
        )
    }

    sevaDialogEvent?.let { ev ->
        AddEventSevaDialog(
            event = ev,
            defaultVolunteerName = currentUserName,
            language = language,
            onDismiss = { sevaDialogEvent = null },
            onSave = { rec ->
                onSaveCommunityRecord(rec) { sevaDialogEvent = null }
            }
        )
    }

    rideDialogEvent?.let { ev ->
        AddEventRideDialog(
            event = ev,
            defaultDriverName = currentUserName,
            language = language,
            onDismiss = { rideDialogEvent = null },
            onSave = { rec ->
                onSaveCommunityRecord(rec) { rideDialogEvent = null }
            }
        )
    }

    pendingPhotoUri?.let { uri ->
        AddGalleryPhotoDialog(
            photoUri = uri,
            language = language,
            events = events,
            uploaderName = currentUserName.ifBlank { if (isGu) "પરિવાર સભ્ય" else "Family Member" },
            onDismiss = { pendingPhotoUri = null },
            onSave = { item ->
                onAddGalleryItem(item) { pendingPhotoUri = null }
            }
        )
    }

    eventPendingDelete?.let { ev ->
        AlertDialog(
            onDismissRequest = { eventPendingDelete = null },
            title = { Text(if (isGu) "પ્રસંગ કાઢી નાખવો છે?" else "Delete Event?") },
            text = {
                Text(
                    if (isGu) "શું તમે ખરેખર '${ev.displayTitle(language)}' કાઢી નાખવા માંગો છો?"
                    else "Are you sure you want to permanently delete '${ev.displayTitle(language)}'?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEvent(ev.id)
                        eventPendingDelete = null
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
                TextButton(onClick = { eventPendingDelete = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }

    photoPendingDelete?.let { photo ->
        AlertDialog(
            onDismissRequest = { photoPendingDelete = null },
            title = { Text(if (isGu) "ફોટો કાઢી નાખવો છે?" else "Delete Photo?") },
            text = {
                Text(
                    if (isGu) "શું તમે ખરેખર '${photo.title}' ગેલેરીમાંથી કાઢી નાખવા માંગો છો?"
                    else "Are you sure you want to permanently remove '${photo.title}' from the gallery?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGalleryItem(photo.id)
                        photoPendingDelete = null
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
                TextButton(onClick = { photoPendingDelete = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun UpcomingCelebrationsStrip(
    celebrations: List<UpcomingCelebration>,
    language: AppLanguage,
    onWishWhatsApp: (UpcomingCelebration) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isGu) "🎂 આગામી જન્મદિવસ અને લગ્નતિથિ" else "🎂 Upcoming Birthdays & Anniversaries",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = RoyalMaroon
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(
                items = celebrations.take(12),
                key = { "${if (it.isBirthday) "bd" else "an"}_${it.member.id}" }
            ) { cel ->
                val isToday = cel.daysRemaining == 0
                val dayChipText = when {
                    isToday -> if (isGu) "🎉 આજે!" else "🎉 Today!"
                    cel.daysRemaining == 1 -> if (isGu) "આવતીકાલે" else "Tomorrow"
                    else -> if (isGu) "${EventCountdownHelper.toGujaratiDigits(cel.daysRemaining)} દિવસ બાકી" else "In ${cel.daysRemaining}d"
                }
                Card(
                    modifier = Modifier.width(235.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isToday) SaffronGold else SaffronGold.copy(alpha = 0.45f)
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isToday) Color(0xFFFFFBEB) else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (cel.isBirthday) SaffronGold.copy(alpha = 0.25f) else RoyalMaroon.copy(alpha = 0.14f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (cel.isBirthday) Icons.Filled.Cake else Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = if (cel.isBirthday) Color(0xFFB45309) else RoyalMaroon,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cel.member.displayName(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (cel.isBirthday) (if (isGu) "જન્મદિવસ" else "Birthday") else (if (isGu) "લગ્નતિથિ" else "Anniversary")} • $dayChipText",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isToday) Color(0xFFB45309) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                        Button(
                            onClick = { onWishWhatsApp(cel) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1B8A4B),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .testTag("wish_wa_${cel.member.id}")
                        ) {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "WhatsApp શુભેચ્છા" else "Send WhatsApp Wish",
                                style = MaterialTheme.typography.labelMedium,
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

@Composable
private fun EventHubCard(
    event: FamilyEvent,
    language: AppLanguage,
    currentUserId: String,
    sevaTasks: List<CommunityRecord>,
    rideOffers: List<CommunityRecord>,
    isCompleted: Boolean,
    onGenerateInvite: () -> Unit,
    onTapYes: () -> Unit,
    onTapMaybe: () -> Unit,
    onTapNo: () -> Unit,
    onOpenGuestList: () -> Unit,
    onAddSeva: () -> Unit,
    onDeleteSeva: (String) -> Unit,
    onAddRide: () -> Unit,
    onDeleteRide: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val parsed = remember(event.description) { EventMetadataCodec.parse(event.description) }
    val isCondolence = isCondolenceEvent(event.category)
    val daysLeft = remember(event.eventDate) { EventCountdownHelper.daysUntilEvent(event.eventDate) }
    val countdownLabel = remember(event.eventDate, language) {
        EventCountdownHelper.countdownBadgeText(event.eventDate, language)
    }
    val readableDate = remember(event.eventDate, language) {
        EventCountdownHelper.formatReadableDate(event.eventDate, language)
    }
    val (myChoice, myGuestCount) = remember(event.rsvpByUser, event.myRsvp, currentUserId) {
        RsvpCodec.myChoiceAndCount(event, currentUserId)
    }
    val confirmedTotal = maxOf(
        event.rsvpYes,
        RsvpCodec.recomputeTotals(event.rsvpByUser).first
    )

    var sevaExpanded by remember(event.id) { mutableStateOf(false) }
    var rideExpanded by remember(event.id) { mutableStateOf(false) }

    val accentColor = when {
        isCondolence -> Color(0xFF475569)
        isCompleted -> Color(0xFF6B7280)
        else -> RoyalMaroon
    }
    val countdownBg = when {
        daysLeft == 0 -> Color(0xFF15803D)
        daysLeft != null && daysLeft > 0 -> Color(0xFFB45309)
        else -> Color(0xFF64748B)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_card_${event.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (daysLeft == 0) 1.5.dp else 1.dp,
            color = if (daysLeft == 0) Color(0xFF15803D) else accentColor.copy(alpha = 0.25f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCompleted) 1.dp else 3.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Festive / Status Ribbon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            if (isCondolence || isCompleted) {
                                listOf(accentColor.copy(alpha = 0.14f), accentColor.copy(alpha = 0.06f))
                            } else {
                                listOf(RoyalMaroon.copy(alpha = 0.12f), SaffronGold.copy(alpha = 0.18f))
                            }
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accentColor
                    ) {
                        Text(
                            text = eventCategoryLabel(event.category, language),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = countdownBg
                    ) {
                        Text(
                            text = countdownLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Optional Uploaded Kankotri / Invitation Image
            if (event.attachmentUri.isNotBlank()) {
                AsyncImage(
                    model = event.attachmentUri,
                    contentDescription = "Event Kankotri / Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(175.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Title + Action Icons (WhatsApp, Edit, Delete)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.displayTitle(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (parsed.hostName.isNotBlank()) {
                            Text(
                                text = "${if (isGu) "નિમંત્રક: " else "Host: "}${parsed.hostName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    Row {
                        IconButton(
                            onClick = {
                                val msg = buildString {
                                    appendLine("🎉 બગલા પરિવાર • ${eventCategoryLabel(event.category, language)}")
                                    appendLine("📌 ${event.displayTitle(language)}")
                                    appendLine("📅 $readableDate${if (parsed.time.isNotBlank()) " • ⏰ ${parsed.time}" else ""}")
                                    if (event.location.isNotBlank()) appendLine("📍 ${event.location}")
                                    if (parsed.mapsUrl.isNotBlank()) appendLine("🗺️ ${parsed.mapsUrl}")
                                    if (parsed.notes.isNotBlank()) appendLine("\n${parsed.notes}")
                                }
                                shareTextToWhatsAppOrChooser(context, msg, event.displayTitle(language))
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Filled.Chat, contentDescription = "WhatsApp Share", tint = Color(0xFF1B8A4B), modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onEdit, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Event", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(38.dp)) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Event", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Date, Time, Venue + Maps button
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = buildString {
                                append(readableDate)
                                if (parsed.time.isNotBlank()) append(" • ${parsed.time}")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (event.location.isNotBlank() || parsed.mapsUrl.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (event.location.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    MapPinIcon(size = 16.dp, tint = LocationPinAccentColor)
                                    Text(
                                        text = event.location,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (parsed.mapsUrl.isNotBlank() || event.location.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        val safeMapUrl = ContactAndExportHelpers.sanitizeExternalWebUrl(parsed.mapsUrl)
                                            ?: "https://www.google.com/maps/search/?api=1&query=${Uri.encode(event.location)}"
                                        ContactAndExportHelpers.openExternalWebUrl(context, safeMapUrl)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isGu) "🗺️ નકશો" else "🗺️ Map",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalMaroon
                                    )
                                }
                            }
                        }
                    }
                }

                if (parsed.notes.isNotBlank()) {
                    Text(
                        text = parsed.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 1-Tap Digital Invitation Card Generator Button (prominent when no custom image uploaded, also available anytime)
                Button(
                    onClick = onGenerateInvite,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (event.attachmentUri.isBlank()) RoyalMaroon else MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = if (event.attachmentUri.isBlank()) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_invite_btn_${event.id}")
                ) {
                    Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "🎨 ડિજિટલ આમંત્રણ કાર્ડ બનાવો" else "🎨 Generate Digital Invitation Card",
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider()

                // Interactive RSVP Section with Headcount + Clickable Confirmed Guest List Counter
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isGu) "તમારી હાજરી નોંધો (RSVP):" else "Your RSVP:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            onClick = onOpenGuestList,
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFDCFCE7),
                            border = BorderStroke(1.dp, Color(0xFF15803D).copy(alpha = 0.4f)),
                            modifier = Modifier.testTag("guest_list_counter_${event.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.People,
                                    contentDescription = "Guest List",
                                    tint = Color(0xFF15803D),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isGu) "કુલ $confirmedTotal આવશે • યાદી" else "$confirmedTotal Confirmed • List",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF15803D)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val yesSelected = myChoice == "YES"
                        FilterChip(
                            selected = yesSelected,
                            onClick = onTapYes,
                            label = {
                                val countSuffix = if (yesSelected && myGuestCount > 0) " ($myGuestCount)" else ""
                                Text(
                                    text = if (isGu) "✅ આવીશું$countSuffix" else "✅ Yes$countSuffix",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF15803D),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .testTag("rsvp_yes_${event.id}")
                        )
                        FilterChip(
                            selected = myChoice == "MAYBE",
                            onClick = onTapMaybe,
                            label = {
                                Text(
                                    text = if (isGu) "🤔 કદાચ (${event.rsvpMaybe})" else "🤔 Maybe (${event.rsvpMaybe})",
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFD97706),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("rsvp_maybe_${event.id}")
                        )
                        FilterChip(
                            selected = myChoice == "NO",
                            onClick = onTapNo,
                            label = {
                                Text(
                                    text = if (isGu) "❌ નહીં (${event.rsvpNo})" else "❌ No (${event.rsvpNo})",
                                    maxLines = 1
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFDC2626),
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(0.95f)
                                .testTag("rsvp_no_${event.id}")
                        )
                    }
                }

                // Collapsible Section 1: 🤝 સેવા / જવાબદારી વહેંચણી (Volunteer Tasks)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { sevaExpanded = !sevaExpanded }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("seva_toggle_${event.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.VolunteerActivism, contentDescription = null, tint = RoyalMaroon, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isGu) "🤝 સેવા / જવાબદારી વહેંચણી (${sevaTasks.size})" else "🤝 Volunteer Tasks (${sevaTasks.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = if (sevaExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle Seva"
                            )
                        }
                        AnimatedVisibility(visible = sevaExpanded) {
                            Column(
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (sevaTasks.isEmpty()) {
                                    Text(
                                        text = if (isGu) "સ્વાગત, ભોજન વ્યવસ્થા, સ્ટેજ સંચાલન જેવી સેવા જવાબદારી લો."
                                        else "Volunteer for reception, dining, stage management, or logistics.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    sevaTasks.forEach { task ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = task.title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = RoyalMaroon
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append("👤 ${task.subtitle}")
                                                            if (task.details.isNotBlank()) append(" • ${task.details}")
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row {
                                                    if (task.publicContact.isNotBlank()) {
                                                        IconButton(
                                                            onClick = { ContactAndExportHelpers.dialPhone(context, task.publicContact) },
                                                            modifier = Modifier.size(34.dp)
                                                        ) {
                                                            Icon(Icons.Filled.Call, contentDescription = "Call", tint = Color(0xFF15803D), modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = { onDeleteSeva(task.id) },
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = onAddSeva,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isGu) "હું સેવા જવાબદારી લઈશ" else "Claim / Add Volunteer Role", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // Collapsible Section 2: 🚗 સાથે મુસાફરી (Ride Share / Carpool)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { rideExpanded = !rideExpanded }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("ride_toggle_${event.id}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = Color(0xFF0F766E), modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isGu) "🚗 સાથે મુસાફરી (Ride Share) (${rideOffers.size})" else "🚗 Event Carpool / Ride Share (${rideOffers.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(
                                imageVector = if (rideExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = "Toggle Carpool"
                            )
                        }
                        AnimatedVisibility(visible = rideExpanded) {
                            Column(
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (rideOffers.isEmpty()) {
                                    Text(
                                        text = if (isGu) "તમે તમારા ગામ/શહેરથી કાર લઈને આવતા હોવ તો પરિવારજનો માટે ખાલી સીટ ઓફર કરો."
                                        else "Driving to the venue? Offer spare seats to family members from your city or village.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    rideOffers.forEach { ride ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = ride.title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0F766E)
                                                    )
                                                    Text(
                                                        text = buildString {
                                                            append("👤 ${ride.subtitle}")
                                                            if (ride.amountOrSeats.isNotBlank()) append(" • 💺 ${ride.amountOrSeats}")
                                                            if (ride.details.isNotBlank()) append(" • ⏰ ${ride.details}")
                                                        },
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Row {
                                                    if (ride.publicContact.isNotBlank()) {
                                                        IconButton(
                                                            onClick = { ContactAndExportHelpers.dialPhone(context, ride.publicContact) }
                                                        ) {
                                                            Icon(Icons.Filled.Call, contentDescription = if (isGu) "કોલ કરો" else "Call Driver", tint = Color(0xFF15803D), modifier = Modifier.size(18.dp))
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                val msg = if (isGu) {
                                                                    "નમસ્તે ${ride.subtitle}, '${event.displayTitle(language)}' માટે સાથે મુસાફરી (Ride Share) માં સીટ ખાલી છે?"
                                                                } else {
                                                                    "Hello ${ride.subtitle}, is a carpool seat still available for '${event.displayTitle(language)}'?"
                                                                }
                                                                ContactAndExportHelpers.openWhatsApp(context, ride.publicContact, msg)
                                                            }
                                                        ) {
                                                            Icon(Icons.Filled.Chat, contentDescription = if (isGu) "WhatsApp કરો" else "WhatsApp Driver", tint = Color(0xFF1B8A4B), modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = { onDeleteRide(ride.id) }
                                                    ) {
                                                        Icon(Icons.Filled.Delete, contentDescription = if (isGu) "દૂર કરો" else "Remove Ride", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                OutlinedButton(
                                    onClick = onAddRide,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isGu) "ખાલી સીટ ઓફર કરો" else "Offer Spare Carpool Seats", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun sendCelebrationWhatsAppWish(
    context: Context,
    cel: UpcomingCelebration,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val name = cel.member.displayName(language)
    val message = if (cel.isBirthday) {
        if (isGu) {
            "🎂 જન્મદિવસની ખૂબ ખૂબ શુભેચ્છાઓ $name! 🎉\nપ્રભુ આપને ઉત્તમ સ્વાસ્થ્ય, લાંબું આયુષ્ય અને જીવનમાં ખૂબ પ્રગતિ અર્પે એ જ પ્રાર્થના.\n— બગલા પરિવાર (BAGLA PARIVAR) 🙏"
        } else {
            "🎂 Happy Birthday $name! 🎉 Wishing you great health, happiness, and success.\n— BAGLA PARIVAR 🙏"
        }
    } else {
        if (isGu) {
            "💐 લગ્નતિથિની હાર્દિક શુભેચ્છાઓ $name! ❤️\nઆપનું દાંપત્ય જીવન સદા ખુશહાલ અને પ્રેમમય રહે એ જ શુભકામના.\n— બગલા પરિવાર (BAGLA PARIVAR) 🙏"
        } else {
            "💐 Happy Wedding Anniversary $name! ❤️ Wishing you a lifetime of love and joy together.\n— BAGLA PARIVAR 🙏"
        }
    }
    val phoneDigits = cel.member.phone.filter { it.isDigit() }
    if (phoneDigits.length >= 10) {
        ContactAndExportHelpers.openWhatsApp(context, cel.member.phone, message)
    } else {
        shareTextToWhatsAppOrChooser(context, message, "WhatsApp Wish")
    }
}

private fun shareTextToWhatsAppOrChooser(context: Context, text: String, title: String) {
    val waIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        setPackage("com.whatsapp")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    val opened = runCatching {
        context.startActivity(waIntent)
        true
    }.getOrDefault(false)
    if (!opened) {
        ContactAndExportHelpers.shareText(context, title, text)
    }
}

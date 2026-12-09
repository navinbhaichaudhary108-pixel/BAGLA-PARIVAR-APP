package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material3.TopAppBar
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.EVENT_CATEGORIES
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.GalleryItem
import com.example.domain.ContactAndExportHelpers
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
    onUpdateRsvp: (FamilyEvent, String) -> Unit = { _, _ -> },
    onBack: (() -> Unit)? = null
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var activeSection by remember { mutableStateOf(0) } // 0 = Events/Notices, 1 = Gallery
    var showAddEventDialog by remember { mutableStateOf(false) }
    var pendingPhotoUri by remember { mutableStateOf<String?>(null) }
    var eventPendingDelete by remember { mutableStateOf<FamilyEvent?>(null) }
    var photoPendingDelete by remember { mutableStateOf<GalleryItem?>(null) }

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

    val memberCelebrations = remember(members, language) {
        buildList {
            members.forEach { m ->
                if (!m.isDeceased && !m.hideSensitiveDates && m.birthDate.isNotBlank()) {
                    add(Triple("bd_${m.id}", m.displayName(language), "${if (isGu) "જન્મદિવસ" else "Birthday"} • ${m.birthDate}"))
                }
                if (!m.isDeceased && !m.hideSensitiveDates && m.anniversaryDate.isNotBlank()) {
                    add(Triple("an_${m.id}", m.displayName(language), "${if (isGu) "લગ્નતિથિ" else "Anniversary"} • ${m.anniversaryDate}"))
                }
            }
        }
    }

    val deathRemembrances = remember(members) {
        com.example.domain.FamilyInsightsHelper.upcomingDeathAnniversaries(members)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (onBack != null) {
                TopAppBar(
                    title = { Text(if (isGu) "પ્રસંગો, RSVP અને ગેલેરી" else "Events, RSVP & Gallery") },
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
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = activeSection == 0,
                    onClick = { activeSection = 0 },
                    leadingIcon = { Icon(Icons.Filled.Event, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isGu) "પ્રસંગો & દસ્તાવેજ" else "Events & Notices") },
                    modifier = Modifier.testTag("tab_events_chip")
                )
                FilterChip(
                    selected = activeSection == 1,
                    onClick = { activeSection = 1 },
                    leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isGu) "પરિવાર ગેલેરી (${galleryItems.size})" else "Gallery (${galleryItems.size})") },
                    modifier = Modifier.testTag("tab_gallery_chip")
                )
            }

            if (activeSection == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (memberCelebrations.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isGu) "પરિવારના જન્મદિવસ અને લગ્નતિથિ" else "Family Birthdays & Anniversaries",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(memberCelebrations, key = { it.first }) { (keyId, name, detail) ->
                            val isBday = keyId.startsWith("bd_")
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isBday) Icons.Filled.Cake else Icons.Filled.Favorite,
                                        contentDescription = detail,
                                        tint = if (isBday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(name, style = MaterialTheme.typography.titleSmall)
                                        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }

                    if (deathRemembrances.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isGu) "પુણ્યતિથિ સ્મૃતિ (શ્રદ્ધાંજલિ)" else "Death Anniversaries (Remembrance)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(deathRemembrances, key = { "rem_${it.member.id}" }) { rem ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Event,
                                        contentDescription = "Remembrance",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "${if (isGu) "સ્વ. " else "Late "}${rem.member.displayName(language)}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = if (isGu) {
                                                "પુણ્યતિથિ: ${rem.deathDate} • ${rem.daysRemaining} દિવસ બાકી"
                                            } else {
                                                "Death Anniversary: ${rem.deathDate} • ${rem.daysRemaining} days left"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isGu) "પ્રસંગો, સૂચનાઓ અને દસ્તાવેજો" else "Events, Notices & Documents",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (events.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = if (isGu) "હજી કોઈ પ્રસંગ કે સૂચના ઉમેરેલ નથી." else "No events or announcements yet.",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    } else {
                        items(events, key = { it.id }) { event ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = when (event.category) {
                                                    "DOCUMENT" -> Icons.Filled.Description
                                                    "ANNOUNCEMENT" -> Icons.Filled.Campaign
                                                    "BIRTHDAY" -> Icons.Filled.Cake
                                                    "ANNIVERSARY" -> Icons.Filled.Favorite
                                                    else -> Icons.Filled.Event
                                                },
                                                contentDescription = event.category,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = event.displayTitle(language),
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                val msg = "🎉 બગલા પરિવાર પ્રસંગ\n${event.displayTitle(language)}\n📅 ${event.eventDate}${if (event.location.isNotBlank()) " • 📍 ${event.location}" else ""}\n${event.description}"
                                                ContactAndExportHelpers.openWhatsApp(context, "", msg)
                                            }) {
                                                Icon(Icons.Filled.Chat, contentDescription = "WhatsApp Share", tint = Color(0xFF1B8A4B))
                                            }
                                            IconButton(onClick = {
                                                ContactAndExportHelpers.shareText(
                                                    context,
                                                    "${event.displayTitle(language)}\n${event.eventDate} • ${event.location}\n${event.description}",
                                                    "Share Event"
                                                )
                                            }) {
                                                Icon(Icons.Filled.Share, contentDescription = "Share Event")
                                            }
                                            IconButton(onClick = { eventPendingDelete = event }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete Event", tint = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${event.category} • ${event.eventDate}${if (event.location.isNotBlank()) " • ${event.location}" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    if (event.description.isNotBlank()) {
                                        Text(
                                            text = event.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    // RSVP Attendance Bar (હા / ના / કદાચ)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilterChip(
                                            selected = event.myRsvp == "YES",
                                            onClick = { onUpdateRsvp(event, "YES") },
                                            label = { Text(if (isGu) "હા (${event.rsvpYes})" else "Yes (${event.rsvpYes})") },
                                            modifier = Modifier.testTag("rsvp_yes_${event.id}")
                                        )
                                        FilterChip(
                                            selected = event.myRsvp == "MAYBE",
                                            onClick = { onUpdateRsvp(event, "MAYBE") },
                                            label = { Text(if (isGu) "કદાચ (${event.rsvpMaybe})" else "Maybe (${event.rsvpMaybe})") },
                                            modifier = Modifier.testTag("rsvp_maybe_${event.id}")
                                        )
                                        FilterChip(
                                            selected = event.myRsvp == "NO",
                                            onClick = { onUpdateRsvp(event, "NO") },
                                            label = { Text(if (isGu) "ના (${event.rsvpNo})" else "No (${event.rsvpNo})") },
                                            modifier = Modifier.testTag("rsvp_no_${event.id}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Gallery Section
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (galleryItems.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.AddPhotoAlternate,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = if (isGu) "પરિવારની યાદગાર તસવીરો ઉમેરો" else "Add memorable family photos",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (isGu) "સુરક્ષિત Android Photo Picker વડે ફોટો પસંદ કરો."
                                        else "Select photos safely using the zero-permission Android Photo Picker.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(galleryItems, key = { it.id }) { photo ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column {
                                    AsyncImage(
                                        model = photo.photoUri,
                                        contentDescription = photo.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(photo.title, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "${photo.albumName}${if (photo.capturedDate.isNotBlank()) " • ${photo.capturedDate}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (photo.notes.isNotBlank()) {
                                                Text(photo.notes, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        IconButton(onClick = { photoPendingDelete = photo }) {
                                            Icon(Icons.Filled.Delete, contentDescription = "Delete Photo", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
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

    if (showAddEventDialog) {
        AddEventDialog(
            language = language,
            onDismiss = { showAddEventDialog = false },
            onSave = { event ->
                onSaveEvent(event) { showAddEventDialog = false }
            }
        )
    }

    pendingPhotoUri?.let { uri ->
        AddPhotoDetailsDialog(
            photoUri = uri,
            language = language,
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "કાઢી નાખો" else "Delete")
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "કાઢી નાખો" else "Delete")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEventDialog(
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (FamilyEvent) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("") }
    var gujaratiTitle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("EVENT") }
    var eventDate by remember { mutableStateOf(today) }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var catExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "નવો પ્રસંગ / સૂચના ઉમેરો" else "Add Family Event / Notice") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = gujaratiTitle,
                    onValueChange = { gujaratiTitle = it },
                    label = { Text(if (isGu) "ગુજરાતી શીર્ષક" else "Gujarati Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "શીર્ષક (English / મુખ્ય) *" else "Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(expanded = catExpanded, onExpandedChange = { catExpanded = !catExpanded }) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isGu) "પ્રકાર" else "Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth()
                    )
                    ExposedDropdownMenu(expanded = catExpanded, onDismissRequest = { catExpanded = false }) {
                        EVENT_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = eventDate,
                    onValueChange = { eventDate = it },
                    label = { Text(if (isGu) "તારીખ (YYYY-MM-DD) *" else "Date (YYYY-MM-DD) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (isGu) "સ્થળ" else "Location") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isGu) "વિગત" else "Details") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val effectiveTitle = title.trim().ifBlank { gujaratiTitle.trim() }
                    if (effectiveTitle.isNotBlank() && eventDate.trim().length >= 4) {
                        onSave(
                            FamilyEvent(
                                title = effectiveTitle,
                                gujaratiTitle = gujaratiTitle.trim(),
                                category = category,
                                eventDate = eventDate.trim(),
                                location = location.trim(),
                                description = description.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
            ) {
                Text(if (isGu) "સેવ કરો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

@Composable
private fun AddPhotoDetailsDialog(
    photoUri: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (GalleryItem) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("") }
    var album by remember { mutableStateOf(if (isGu) "પરિવાર સ્નેહ મિલન" else "Family Gathering") }
    var date by remember { mutableStateOf(today) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isGu) "ફોટો વિગત ઉમેરો" else "Add Photo Details") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AsyncImage(
                    model = photoUri,
                    contentDescription = "Selected preview",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "ફોટો શીર્ષક *" else "Photo Caption *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = album,
                    onValueChange = { album = it },
                    label = { Text(if (isGu) "આલ્બમ / પ્રસંગ" else "Album / Occasion") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text(if (isGu) "તારીખ" else "Date") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isGu) "નોંધ" else "Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val caption = title.trim().ifBlank { album.trim() }
                    if (caption.isNotBlank()) {
                        onSave(
                            GalleryItem(
                                title = caption,
                                albumName = album.trim().ifBlank { "પરિવાર" },
                                photoUri = photoUri,
                                capturedDate = date.trim(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
            ) {
                Text(if (isGu) "ઉમેરો" else "Add Photo")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

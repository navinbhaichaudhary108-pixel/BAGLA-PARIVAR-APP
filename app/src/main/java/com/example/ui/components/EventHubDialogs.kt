package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyEvent
import com.example.domain.DigitalInvitationGenerator
import com.example.domain.EVENT_TYPE_OPTIONS_GU
import com.example.domain.EventCountdownHelper
import com.example.domain.EventMetadataCodec
import com.example.domain.RsvpCodec
import com.example.domain.eventCategoryLabel
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.RoyalMaroon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

val DEFAULT_SEVA_ROLES_GU = listOf(
    "સ્વાગત",
    "ભોજન વ્યવસ્થા",
    "સ્ટેજ સંચાલન",
    "મંડપ & લાઇટ",
    "ફોટો & વીડિયો",
    "પાણી & બેઠક વ્યવસ્થા"
)

val DEFAULT_SEVA_ROLES_EN = listOf(
    "Welcome & Reception",
    "Food & Dining",
    "Stage Management",
    "Mandap & Lighting",
    "Photo & Video",
    "Water & Seating"
)

fun defaultSevaRoles(language: AppLanguage): List<String> =
    if (language == AppLanguage.GUJARATI) DEFAULT_SEVA_ROLES_GU else DEFAULT_SEVA_ROLES_EN

/**
 * Simplified, high-contrast Add / Edit Event Modal:
 * - Crisp white text on RoyalMaroon "સેવ કરો" button
 * - Single required Title field (Gujarati or English)
 * - 5 Gujarati "પ્રકાર" options
 * - Date (+ DatePicker), Time (સમય), Venue (સ્થળ), optional Google Maps URL, optional Host Name,
 *   and optional "કંકોત્રી / ફોટો અપલોડ કરો" (zero-permission PickVisualMedia).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditEventDialog(
    language: AppLanguage,
    existingEvent: FamilyEvent? = null,
    defaultHostName: String = "",
    onDismiss: () -> Unit,
    onSave: (FamilyEvent) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    val parsedExisting = remember(existingEvent) {
        EventMetadataCodec.parse(existingEvent?.description.orEmpty())
    }

    var title by remember(existingEvent) {
        mutableStateOf(existingEvent?.displayTitle(language).orEmpty())
    }
    var category by remember(existingEvent) {
        val initCat = existingEvent?.category.orEmpty()
        mutableStateOf(
            if (EVENT_TYPE_OPTIONS_GU.any { it.code == initCat }) initCat else "WEDDING"
        )
    }
    var eventDate by remember(existingEvent) {
        mutableStateOf(existingEvent?.eventDate?.ifBlank { today } ?: today)
    }
    var eventTime by remember(existingEvent) { mutableStateOf(parsedExisting.time) }
    var location by remember(existingEvent) { mutableStateOf(existingEvent?.location.orEmpty()) }
    var mapsUrl by remember(existingEvent) { mutableStateOf(parsedExisting.mapsUrl) }
    var hostName by remember(existingEvent) {
        mutableStateOf(parsedExisting.hostName.ifBlank { defaultHostName })
    }
    var notes by remember(existingEvent) { mutableStateOf(parsedExisting.notes) }
    var attachmentUri by remember(existingEvent) { mutableStateOf(existingEvent?.attachmentUri.orEmpty()) }
    var catExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val kankotriPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            attachmentUri = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    existingEvent != null && isGu -> "પ્રસંગ / સૂચના સુધારો"
                    existingEvent != null -> "Edit Event / Notice"
                    isGu -> "નવો પ્રસંગ / સૂચના ઉમેરો"
                    else -> "Add New Event / Notice"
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
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text(if (isGu) "પ્રસંગ / સૂચનાનું શીર્ષક *" else "Event / Notice Title *") },
                    placeholder = { Text(if (isGu) "દા.ત. બગલા પરિવાર સ્નેહમિલન ૨૦૨૬" else "e.g. Bagla Parivar Gathering 2026") },
                    singleLine = true,
                    isError = validationError != null && title.isBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_title_input")
                )

                // Gujarati Type Dropdown
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = !catExpanded }
                ) {
                    OutlinedTextField(
                        value = eventCategoryLabel(category, language),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isGu) "પ્રકાર" else "Event Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("event_type_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        EVENT_TYPE_OPTIONS_GU.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(if (isGu) option.guLabel else "${option.guLabel} (${option.enLabel})")
                                },
                                onClick = {
                                    category = option.code
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                // Date + Time side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = eventDate,
                        onValueChange = {
                            eventDate = it
                            validationError = null
                        },
                        label = { Text(if (isGu) "તારીખ *" else "Date *") },
                        placeholder = { Text("YYYY-MM-DD") },
                        trailingIcon = {
                            IconButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier.testTag("event_date_picker_btn")
                            ) {
                                Icon(
                                    Icons.Filled.CalendarMonth,
                                    contentDescription = "Pick Date",
                                    tint = RoyalMaroon
                                )
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.15f)
                            .testTag("event_date_input")
                    )
                    OutlinedTextField(
                        value = eventTime,
                        onValueChange = { eventTime = it },
                        label = { Text(if (isGu) "સમય" else "Time") },
                        placeholder = { Text(if (isGu) "સવારે ૧૦:૦૦" else "10:00 AM") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("event_time_input")
                    )
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (isGu) "સ્થળ (Venue)" else "Venue / Location") },
                    placeholder = { Text(if (isGu) "ગામ / પાર્ટી પ્લોટ / હોલનું નામ" else "Village / Hall / City") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_location_input")
                )

                OutlinedTextField(
                    value = mapsUrl,
                    onValueChange = { mapsUrl = it },
                    label = { Text(if (isGu) "Google Maps લિંક (વૈકલ્પિક)" else "Google Maps URL (Optional)") },
                    placeholder = { Text("https://maps.app.goo.gl/...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("event_maps_input")
                )

                OutlinedTextField(
                    value = hostName,
                    onValueChange = { hostName = it },
                    label = { Text(if (isGu) "નિમંત્રક / આયોજક (વૈકલ્પિક)" else "Host / Organizer (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Kankotri / Invitation Image Upload
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (attachmentUri.isNotBlank()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                AsyncImage(
                                    model = attachmentUri,
                                    contentDescription = "Invitation Preview",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(130.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                IconButton(
                                    onClick = { attachmentUri = "" },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(30.dp)
                                        .background(Color.Black.copy(alpha = 0.65f), CircleShape)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove image",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                kankotriPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_kankotri_button")
                        ) {
                            Icon(
                                Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                tint = RoyalMaroon,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (attachmentUri.isBlank()) {
                                    if (isGu) "કંકોત્રી / ફોટો અપલોડ કરો (વૈકલ્પિક)" else "Upload Kankotri / Photo (Optional)"
                                } else {
                                    if (isGu) "કંકોત્રી / ફોટો બદલો" else "Change Kankotri / Photo"
                                },
                                color = RoyalMaroon,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(if (isGu) "વધુ વિગત / સૂચના" else "Details / Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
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
                    val cleanDate = eventDate.trim()
                    if (cleanTitle.isBlank()) {
                        validationError = if (isGu) "કૃપા કરીને શીર્ષક દાખલ કરો." else "Please enter the event title."
                        return@Button
                    }
                    if (cleanDate.length < 4) {
                        validationError = if (isGu) "કૃપા કરીને માન્ય તારીખ (YYYY-MM-DD) દાખલ કરો." else "Please enter a valid date."
                        return@Button
                    }
                    val encodedDesc = EventMetadataCodec.encode(
                        time = eventTime,
                        mapsUrl = mapsUrl,
                        hostName = hostName,
                        notes = notes
                    )
                    val base = existingEvent ?: FamilyEvent()
                    onSave(
                        base.copy(
                            title = cleanTitle,
                            gujaratiTitle = cleanTitle,
                            category = category,
                            eventDate = cleanDate,
                            location = location.trim(),
                            description = encodedDesc,
                            attachmentUri = attachmentUri.trim()
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("save_event_button")
            ) {
                Text(
                    text = if (isGu) "સેવ કરો" else "Save",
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

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                            timeZone = TimeZone.getTimeZone("UTC")
                        }
                        eventDate = sdf.format(Date(millis))
                    }
                    showDatePicker = false
                }) {
                    Text(if (isGu) "પસંદ કરો" else "OK", color = RoyalMaroon, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/**
 * Renders & previews the auto-generated festive BAGLA PARIVAR Gujarati Digital Invitation Card
 * with 1-tap Download (MediaStore) and WhatsApp / System Share buttons.
 */
@Composable
fun DigitalInvitationPreviewDialog(
    event: FamilyEvent,
    language: AppLanguage,
    defaultHostName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    val cardBitmap: Bitmap = remember(event.id, event.title, event.eventDate, event.location, event.description, language) {
        DigitalInvitationGenerator.renderInvitationBitmap(
            event = event,
            language = language,
            defaultHostName = defaultHostName
        )
    }

    DisposableEffect(cardBitmap) {
        onDispose {
            if (!cardBitmap.isRecycled) {
                cardBitmap.recycle()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) "🎨 ડિજિટલ આમંત્રણ કાર્ડ" else "🎨 Digital Invitation Card",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = RoyalMaroon
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                Image(
                    bitmap = cardBitmap.asImageBitmap(),
                    contentDescription = "Generated Invitation Card",
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Fit
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            DigitalInvitationGenerator.saveBitmapToGallery(
                                context = context,
                                bitmap = cardBitmap,
                                fileBaseName = "BaglaInvite_${event.eventDate}"
                            ).onSuccess {
                                Toast.makeText(
                                    context,
                                    if (isGu) "આમંત્રણ કાર્ડ ગેલેરીમાં સેવ થયું!" else "Invitation saved to Gallery!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }.onFailure {
                                Toast.makeText(
                                    context,
                                    if (isGu) "સેવ કરવામાં સમસ્યા આવી." else "Could not save card.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalMaroon,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("download_invite_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "ડાઉનલોડ" else "Save", color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val caption = "🎉 ${event.displayTitle(language)} — BAGLA PARIVAR\n📅 ${event.eventDate}${if (event.location.isNotBlank()) " • 📍 ${event.location}" else ""}"
                            DigitalInvitationGenerator.shareInvitationBitmap(
                                context = context,
                                bitmap = cardBitmap,
                                caption = caption,
                                preferWhatsApp = true
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B8A4B),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("whatsapp_invite_button")
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("WhatsApp", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = {
                        val caption = "🎉 ${event.displayTitle(language)} — BAGLA PARIVAR"
                        DigitalInvitationGenerator.shareInvitationBitmap(
                            context = context,
                            bitmap = cardBitmap,
                            caption = caption,
                            preferWhatsApp = false
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isGu) "અન્ય એપ પર શેર કરો" else "Share via Other Apps")
                }
            }
        }
    }
}

/**
 * Headcount picker dialog shown when a member taps "✅ આવીશું" to record exact guest count (1, 2, 3, 4+).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RsvpHeadcountDialog(
    event: FamilyEvent,
    initialCount: Int,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var count by remember(event.id) { mutableIntStateOf(initialCount.coerceIn(1, 20)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "✅ કેટલા સભ્યો આવશો?" else "✅ How many guests attending?",
                fontWeight = FontWeight.Bold,
                color = RoyalMaroon
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = event.displayTitle(language),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(1, 2, 3, 4, 5, 6).forEach { num ->
                        val label = if (isGu) {
                            "${EventCountdownHelper.toGujaratiDigits(num)} સભ્ય"
                        } else {
                            "$num"
                        }
                        FilterChip(
                            selected = count == num,
                            onClick = { count = num },
                            label = { Text(label, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalMaroon,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("rsvp_count_chip_$num")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isGu) "કુલ સભ્યો (૪+ માટે):" else "Custom count (4+):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { if (count > 1) count -= 1 },
                            modifier = Modifier
                                .size(38.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                        }
                        Text(
                            text = if (isGu) EventCountdownHelper.toGujaratiDigits(count) else "$count",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = RoyalMaroon
                        )
                        IconButton(
                            onClick = { if (count < 25) count += 1 },
                            modifier = Modifier
                                .size(38.dp)
                                .background(RoyalMaroon, CircleShape)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase", tint = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(count) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF15803D),
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_rsvp_headcount_button")
            ) {
                Text(
                    text = if (isGu) "હાજરી નોંધો ($count)" else "Confirm ($count)",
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

/**
 * Full Guest List Dialog opened when tapping the confirmed guest counter on an event card.
 */
@Composable
fun ConfirmedGuestListDialog(
    event: FamilyEvent,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val allEntries = remember(event.rsvpByUser) { RsvpCodec.parseAll(event.rsvpByUser) }
    val yesList = remember(allEntries) { allEntries.filter { it.choice == "YES" }.sortedByDescending { it.guestCount } }
    val maybeList = remember(allEntries) { allEntries.filter { it.choice == "MAYBE" } }
    val noList = remember(allEntries) { allEntries.filter { it.choice == "NO" } }
    var filterTab by remember { mutableIntStateOf(0) } // 0 = YES, 1 = MAYBE, 2 = NO

    val displayed = when (filterTab) {
        0 -> yesList
        1 -> maybeList
        else -> noList
    }
    val totalConfirmedGuests = maxOf(event.rsvpYes, yesList.sumOf { it.guestCount.toLong() })

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.People, contentDescription = null, tint = RoyalMaroon)
                Column {
                    Text(
                        text = if (isGu) "મહેમાનોની હાજરી યાદી" else "RSVP Guest List",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isGu) "કુલ આવનાર: $totalConfirmedGuests મહેમાનો (${yesList.size} પરિવાર)"
                        else "Total Confirmed: $totalConfirmedGuests guests (${yesList.size} responses)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF15803D)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterTab == 0,
                        onClick = { filterTab = 0 },
                        label = { Text(if (isGu) "✅ આવીશું ($totalConfirmedGuests)" else "✅ Yes ($totalConfirmedGuests)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = filterTab == 1,
                        onClick = { filterTab = 1 },
                        label = { Text(if (isGu) "🤔 (${maybeList.size})" else "🤔 (${maybeList.size})") }
                    )
                    FilterChip(
                        selected = filterTab == 2,
                        onClick = { filterTab = 2 },
                        label = { Text(if (isGu) "❌ (${noList.size})" else "❌ (${noList.size})") }
                    )
                }
                HorizontalDivider()
                if (displayed.isEmpty()) {
                    Text(
                        text = if (isGu) "આ વિભાગમાં હજી કોઈ નોંધ નથી." else "No responses in this category yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(displayed, key = { it.userId }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = entry.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (entry.choice == "YES") {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(0xFF15803D)
                                        ) {
                                            Text(
                                                text = if (isGu) "${entry.guestCount} સભ્ય" else "${entry.guestCount} guests",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon, contentColor = Color.White)
            ) {
                Text(if (isGu) "બંધ કરો" else "Close", color = Color.White)
            }
        }
    )
}

/**
 * Quick dialog to add or claim a Volunteer / Seva Task ("🤝 સેવા / જવાબદારી વહેંચણી") for an event.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEventSevaDialog(
    event: FamilyEvent,
    defaultVolunteerName: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val sevaPresets = remember(language) { defaultSevaRoles(language) }
    var roleTitle by remember(language) { mutableStateOf(sevaPresets.first()) }
    var volunteerName by remember { mutableStateOf(defaultVolunteerName) }
    var phone by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.VolunteerActivism, contentDescription = null, tint = RoyalMaroon)
                Text(
                    text = if (isGu) "સેવા / જવાબદારી ઉમેરો" else "Claim Volunteer Role",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isGu) "ઝડપી સેવા પસંદ કરો:" else "Quick select role:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sevaPresets.forEach { preset ->
                        FilterChip(
                            selected = roleTitle == preset,
                            onClick = { roleTitle = preset },
                            label = { Text(preset) }
                        )
                    }
                }
                OutlinedTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    label = { Text(if (isGu) "સેવા / કામનું નામ *" else "Task / Role *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = volunteerName,
                    onValueChange = { volunteerName = it },
                    label = { Text(if (isGu) "જવાબદારી લેનાર સભ્યનું નામ *" else "Volunteer Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isGu) "મોબાઈલ નંબર (વૈકલ્પિક)" else "Phone (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(if (isGu) "નોંધ" else "Notes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeRole = roleTitle.trim()
                    if (safeRole.isNotBlank()) {
                        onSave(
                            CommunityRecord(
                                moduleType = "SEVA_EXCHANGE",
                                category = "EVENT_SEVA:${event.id}",
                                title = safeRole,
                                gujaratiTitle = safeRole,
                                subtitle = volunteerName.trim().ifBlank { if (isGu) "સ્વયંસેવક" else "Volunteer" },
                                details = details.trim(),
                                eventDate = event.eventDate,
                                location = event.location,
                                publicContact = phone.trim(),
                                status = "ACTIVE",
                                consentGiven = true
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon, contentColor = Color.White)
            ) {
                Text(if (isGu) "સેવ કરો" else "Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

/**
 * Quick dialog to offer Carpool / Ride Share seats ("🚗 સાથે મુસાફરી") for an event.
 */
@Composable
fun AddEventRideDialog(
    event: FamilyEvent,
    defaultDriverName: String,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var fromCity by remember { mutableStateOf("") }
    var driverName by remember { mutableStateOf(defaultDriverName) }
    var seats by remember { mutableIntStateOf(3) }
    var departureTime by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = RoyalMaroon)
                Text(
                    text = if (isGu) "સાથે મુસાફરી (સીટ ઓફર કરો)" else "Offer Carpool Seats",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fromCity,
                    onValueChange = { fromCity = it },
                    label = { Text(if (isGu) "કયા ગામ / શહેરથી નીકળશો? *" else "Starting City / Village *") },
                    placeholder = { Text(if (isGu) "દા.ત. અમદાવાદ / પાલનપુર / સુરત" else "e.g. Ahmedabad / Surat") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = driverName,
                    onValueChange = { driverName = it },
                    label = { Text(if (isGu) "ડ્રાઈવર / સભ્યનું નામ *" else "Driver Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isGu) "ખાલી સીટ:" else "Available Seats:", fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 3, 4, 5).forEach { s ->
                            FilterChip(
                                selected = seats == s,
                                onClick = { seats = s },
                                label = { Text("$s") }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = departureTime,
                    onValueChange = { departureTime = it },
                    label = { Text(if (isGu) "નીકળવાનો સમય (વૈકલ્પિક)" else "Departure Time (Optional)") },
                    placeholder = { Text(if (isGu) "સવારે ૭:૩૦" else "7:30 AM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isGu) "સંપર્ક મોબાઈલ નંબર *" else "Contact Phone *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val safeFrom = fromCity.trim()
                    if (safeFrom.isNotBlank()) {
                        val dest = event.location.ifBlank { event.displayTitle(language) }
                        val routeTitle = "$safeFrom → $dest".take(150)
                        onSave(
                            CommunityRecord(
                                moduleType = "RIDE_SHARE",
                                category = "EVENT_RIDE:${event.id}",
                                title = routeTitle,
                                gujaratiTitle = routeTitle,
                                subtitle = driverName.trim().ifBlank { if (isGu) "પરિવાર સભ્ય" else "Family Member" },
                                location = safeFrom,
                                amountOrSeats = if (isGu) "$seats સીટ ખાલી" else "$seats seats available",
                                details = departureTime.trim(),
                                eventDate = event.eventDate,
                                publicContact = phone.trim(),
                                whatsappNumber = phone.trim(),
                                status = "ACTIVE",
                                consentGiven = true
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon, contentColor = Color.White)
            ) {
                Text(if (isGu) "સેવ કરો" else "Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

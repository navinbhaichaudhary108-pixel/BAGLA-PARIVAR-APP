package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.ui.theme.RoyalMaroon

val HERITAGE_CATEGORIES_GU = listOf(
    "કુળદેવી & મંદિર",
    "મૂળ ગામ & ગોત્ર",
    "રીત-રિવાજો & પરંપરા",
    "વડીલોની જીવનગાથા",
    "જૂની યાદો & ફોટા"
)

val BAL_GOKUL_CATEGORIES_GU = listOf(
    "ચિત્રકળા / Drawing",
    "શ્લોક & ભજન",
    "અભ્યાસ સિદ્ધિ",
    "રમતગમત",
    "અન્ય કલા"
)

/**
 * Elder-friendly Add / Edit Family Heritage Modal with Gujarati Voice-to-Text ("🎤 બોલીને લખો")
 * and optional Photo upload via zero-permission Android Photo Picker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditHeritageDialog(
    initial: CommunityRecord?,
    presetCategory: String?,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val isEditing = !initial?.id.isNullOrBlank()

    var category by remember(initial, presetCategory) {
        mutableStateOf(
            initial?.category?.takeIf { it.isNotBlank() }
                ?: presetCategory?.takeIf { it.isNotBlank() }
                ?: HERITAGE_CATEGORIES_GU.first()
        )
    }
    var title by remember(initial) {
        mutableStateOf(initial?.gujaratiTitle?.ifBlank { initial.title }.orEmpty())
    }
    var subtitle by remember(initial) { mutableStateOf(initial?.subtitle.orEmpty()) }
    var location by remember(initial) { mutableStateOf(initial?.location.orEmpty()) }
    var details by remember(initial) { mutableStateOf(initial?.details.orEmpty()) }
    var photoUri by remember(initial) { mutableStateOf(initial?.photoUri.orEmpty()) }
    var voiceNotice by remember { mutableStateOf<String?>(null) }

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

    // Zero-permission system Gujarati Speech-to-Text recognizer
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                details = if (details.isBlank()) spoken else "$details $spoken"
                voiceNotice = if (isGu) "અવાજથી લખાણ ઉમેરાયું ✓" else "Voice text added ✓"
            }
        }
    }

    fun launchGujaratiVoiceTyping() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isGu) "gu-IN" else "en-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, if (isGu) "gu-IN" else "en-IN")
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (isGu) "ગુજરાતીમાં પરિવારનો ઇતિહાસ અથવા નોંધ બોલો..." else "Speak your family heritage note..."
            )
        }
        val launched = runCatching {
            speechLauncher.launch(intent)
            true
        }.getOrDefault(false)
        if (!launched) {
            voiceNotice = if (isGu) "આ ફોનમાં વોઈસ ટાઈપિંગ ઉપલબ્ધ નથી." else "Voice typing is not available on this device."
        }
    }

    val isKuldevi = category == "કુળદેવી & મંદિર"
    val isGotraVillage = category == "મૂળ ગામ & ગોત્ર"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) {
                    if (isGu) "વારસાની નોંધ સુધારો" else "Edit Heritage Note"
                } else {
                    if (isGu) "નવી વારસાની નોંધ ઉમેરો" else "Add Heritage Note"
                },
                fontWeight = FontWeight.Bold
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
                    text = if (isGu) "શ્રેણી પસંદ કરો" else "Select Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HERITAGE_CATEGORIES_GU.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            when {
                                isKuldevi -> if (isGu) "કુળદેવીનું નામ *" else "Kuldevi Name *"
                                isGotraVillage -> if (isGu) "મૂળ ગામનું નામ *" else "Ancestral Village Name *"
                                else -> if (isGu) "શીર્ષક *" else "Title *"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_title_input")
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = {
                        Text(
                            when {
                                isKuldevi || isGotraVillage -> if (isGu) "ગોત્ર / કુળ / શાખા" else "Gotra / Clan"
                                else -> if (isGu) "વડીલનું નામ / લેખક" else "Elder Name / Author"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = {
                        Text(
                            if (isKuldevi) {
                                if (isGu) "મંદિરનું સરનામું અથવા Google Maps લિંક (વૈકલ્પિક)" else "Temple Location / Google Maps Link"
                            } else {
                                if (isGu) "ગામ / તાલુકો / જિલ્લો (વૈકલ્પિક)" else "Village / District (Optional)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Voice Typing Button ("🎤 બોલીને લખો") right above details!
                FilledTonalButton(
                    onClick = { launchGujaratiVoiceTyping() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("heritage_voice_typing_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice typing",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "🎤 બોલીને લખો (ગુજરાતી અવાજ)" else "🎤 Speak to Type (Gujarati Voice)",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (voiceNotice != null) {
                    Text(
                        text = voiceNotice!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(if (isGu) "વિગતવાર ઇતિહાસ / જીવનગાથા / પરંપરા" else "Heritage Story / Details") },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_details_input")
                )

                if (photoUri.isNotBlank()) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Selected photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_photo_picker_btn")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (photoUri.isBlank()) {
                            if (isGu) "ફોટો ઉમેરો (વૈકલ્પિક)" else "Upload Photo (Optional)"
                        } else {
                            if (isGu) "ફોટો બદલો ✓" else "Change Photo ✓"
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotBlank()) {
                        onSave(
                            CommunityRecord(
                                id = initial?.id.orEmpty(),
                                moduleType = "HERITAGE_STORY",
                                category = category,
                                title = cleanTitle,
                                gujaratiTitle = cleanTitle,
                                subtitle = subtitle.trim(),
                                location = location.trim(),
                                eventDate = initial?.eventDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() } ?: ContactAndExportHelpers.todayIsoDate(),
                                details = details.trim(),
                                photoUri = photoUri.trim(),
                                status = "ACTIVE",
                                verified = true,
                                consentGiven = true,
                                createdAt = initial?.createdAt
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("heritage_save_button")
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
 * Enhanced "બાળ ગોકુળ (Kids Talent)" Add / Edit Modal:
 * - Select child directly from family members (with search) OR type name
 * - Choose from 5 Gujarati talent categories
 * - Upload photo / certificate via zero-permission Android Photo Picker
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditBalGokulDialog(
    initial: CommunityRecord?,
    members: List<FamilyMember>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val isEditing = !initial?.id.isNullOrBlank()

    var selectedChildName by remember(initial) { mutableStateOf(initial?.subtitle.orEmpty()) }
    var showChildPicker by remember { mutableStateOf(false) }
    var category by remember(initial) {
        mutableStateOf(
            initial?.category?.takeIf { it in BAL_GOKUL_CATEGORIES_GU }
                ?: BAL_GOKUL_CATEGORIES_GU.first()
        )
    }
    var title by remember(initial) {
        mutableStateOf(initial?.gujaratiTitle?.ifBlank { initial.title }.orEmpty())
    }
    var details by remember(initial) { mutableStateOf(initial?.details.orEmpty()) }
    var photoUri by remember(initial) { mutableStateOf(initial?.photoUri.orEmpty()) }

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
                text = if (isEditing) {
                    if (isGu) "બાળ પ્રતિભા સુધારો" else "Edit Kids Talent Post"
                } else {
                    if (isGu) "બાળ ગોકુળ પ્રતિભા ઉમેરો" else "Add Kids Talent Post"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Select Child from Family Members
                if (members.isNotEmpty()) {
                    Text(
                        text = if (isGu) "પરિવારના સભ્યોમાંથી બાળક પસંદ કરો" else "Select Child from Family Members",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        onClick = { showChildPicker = true },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("bal_gokul_child_selector")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = selectedChildName.ifBlank {
                                    if (isGu) "સભ્ય યાદીમાંથી પસંદ કરો..." else "Pick child from family..."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selectedChildName.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selectedChildName.isBlank()) FontWeight.Normal else FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null)
                        }
                    }
                }

                // Editable child name & age (auto-filled when chosen from members, or typed directly)
                OutlinedTextField(
                    value = selectedChildName,
                    onValueChange = { selectedChildName = it },
                    label = { Text(if (isGu) "બાળકનું નામ અને ઉંમર *" else "Child Name & Age *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bal_gokul_child_name_input")
                )

                // 2. Talent Category Chips (5 Gujarati Categories)
                Text(
                    text = if (isGu) "પ્રતિભાની શ્રેણી પસંદ કરો" else "Select Talent Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BAL_GOKUL_CATEGORIES_GU.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                // 3. Achievement / Talent Title & Description
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "સિદ્ધિ / કલાનું શીર્ષક *" else "Achievement / Talent Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bal_gokul_title_input")
                )

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = { Text(if (isGu) "વિગત (શાળા, સ્પર્ધા, શ્લોક કે ખાસ વાત)" else "Details (School, Award, Story)") },
                    minLines = 2,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                // 4. Photo / Certificate Upload
                if (photoUri.isNotBlank()) {
                    AsyncImage(
                        model = photoUri,
                        contentDescription = "Uploaded certificate or photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop
                    )
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bal_gokul_photo_upload_btn")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (photoUri.isBlank()) {
                            if (isGu) "ફોટો / પ્રમાણપત્ર (Certificate) અપલોડ કરો" else "Upload Photo / Certificate"
                        } else {
                            if (isGu) "ફોટો / પ્રમાણપત્ર બદલો ✓" else "Change Photo / Certificate ✓"
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    if (cleanTitle.isNotBlank()) {
                        onSave(
                            CommunityRecord(
                                id = initial?.id.orEmpty(),
                                moduleType = "BAL_GOKUL",
                                category = category,
                                title = cleanTitle,
                                gujaratiTitle = cleanTitle,
                                subtitle = selectedChildName.trim(),
                                eventDate = initial?.eventDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() } ?: ContactAndExportHelpers.todayIsoDate(),
                                amountOrSeats = initial?.amountOrSeats?.takeIf { it.toIntOrNull() != null } ?: "0",
                                details = details.trim(),
                                photoUri = photoUri.trim(),
                                status = "ACTIVE",
                                verified = true,
                                consentGiven = true,
                                createdAt = initial?.createdAt
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalMaroon,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("bal_gokul_save_button")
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

    if (showChildPicker) {
        ChildMemberPickerDialog(
            members = members,
            language = language,
            onSelect = { m ->
                val age = FamilyInsightsHelper.calculateAge(m.birthDate, m.deathDate)
                selectedChildName = if (age != null) {
                    "${m.displayName(language)} ($age ${if (isGu) "વર્ષ" else "yrs"})"
                } else {
                    m.displayName(language)
                }
                showChildPicker = false
            },
            onDismiss = { showChildPicker = false }
        )
    }
}

@Composable
private fun ChildMemberPickerDialog(
    members: List<FamilyMember>,
    language: AppLanguage,
    onSelect: (FamilyMember) -> Unit,
    onDismiss: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var query by remember { mutableStateOf("") }

    val filtered = remember(members, query, language) {
        val q = query.trim().lowercase()
        // Sort youngest / highest generation first so children appear right at the top!
        val sorted = members.sortedWith(
            compareByDescending<FamilyMember> { it.generation }
                .thenBy { it.displayName(language) }
        )
        if (q.isEmpty()) sorted else sorted.filter { m ->
            m.gujaratiName.lowercase().contains(q) ||
                m.fullName.lowercase().contains(q) ||
                m.branchName.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "બાળક પસંદ કરો" else "Select Child",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(if (isGu) "નામ અથવા શાખા શોધો..." else "Search name or branch...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { m ->
                        val age = FamilyInsightsHelper.calculateAge(m.birthDate, m.deathDate)
                        Surface(
                            onClick = { onSelect(m) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VamshvrukshAvatar(member = m, size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = m.displayName(language),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val sub = buildList {
                                        if (age != null) add(if (isGu) "$age વર્ષ" else "$age yrs")
                                        add("${m.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${m.generation}")
                                    }.joinToString(" • ")
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(if (isGu) "બંધ કરો" else "Close") }
        }
    )
}

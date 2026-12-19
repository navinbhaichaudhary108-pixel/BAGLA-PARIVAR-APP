package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.domain.BalGokulHelper
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyHeritageHelper
import com.example.domain.FamilyInsightsHelper
import com.example.domain.HeritageCategorySpec
import com.example.domain.KuldeviHeroData
import com.example.domain.KuldeviHeroOverride
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen

val HERITAGE_CATEGORIES_GU = FamilyHeritageHelper.CATEGORY_CODES

val BAL_GOKUL_CATEGORIES_GU = BalGokulHelper.CATEGORY_CODES

/**
 * Smart "+ નવો વારસો ઉમેરો" modal with Royal Sage-Green (#1E4635) & Antique Gold (#C5A059) styling,
 * 4 Heritage category pills, optional Year/Tithi, Google Maps location/link,
 * Gujarati Voice-to-Text ("🎤 બોલીને લખો"), and zero-permission Android Photo Picker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditHeritageDialog(
    initial: CommunityRecord?,
    presetCategory: String?,
    language: AppLanguage,
    availableCategories: List<HeritageCategorySpec> = FamilyHeritageHelper.CATEGORIES,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val isEditing = !initial?.id.isNullOrBlank()

    var category by remember(initial, presetCategory, availableCategories) {
        val raw = initial?.category?.takeIf { it.isNotBlank() }
            ?: presetCategory?.takeIf { it.isNotBlank() }
            ?: FamilyHeritageHelper.CAT_KULDEVI
        mutableStateOf(FamilyHeritageHelper.normalizeCategoryCode(raw, availableCategories))
    }
    var title by remember(initial) {
        mutableStateOf(initial?.gujaratiTitle?.ifBlank { initial.title }.orEmpty())
    }
    var subtitle by remember(initial) { mutableStateOf(initial?.subtitle.orEmpty()) }
    var yearOrTithi by remember(initial) { mutableStateOf(initial?.amountOrSeats.orEmpty()) }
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

    val isKuldevi = category == FamilyHeritageHelper.CAT_KULDEVI
    val sageSoftBg = Color(0xFFE8F0EC)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RoyalSageGreen,
        focusedLabelColor = RoyalSageGreen,
        cursorColor = RoyalSageGreen
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalSageGreen,
                    border = BorderStroke(1.2.dp, HeritageAntiqueGold),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = HeritageAntiqueGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isEditing) {
                            if (isGu) "વારસાની નોંધ સુધારો" else "Edit Heritage Record"
                        } else {
                            if (isGu) "નવો વારસો ઉમેરો" else "Add New Heritage"
                        },
                        fontFamily = NotoSansGujaratiFamily,
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen
                    )
                    Text(
                        text = if (isGu) "બગલા પરિવાર ડિજિટલ આર્કાઇવ" else "Bagla Parivar Living Archive",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                    text = if (isGu) "શ્રેણી પસંદ કરો" else "Select Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoyalSageGreen
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    availableCategories.forEach { spec ->
                        val selected = category == spec.code
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { category = spec.code }
                                .testTag("heritage_dialog_cat_${spec.code}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.height(36.dp),
                                shape = RoundedCornerShape(50),
                                color = if (selected) RoyalSageGreen else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) RoyalSageGreen else Color(0xFFE2E8E4)
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${spec.emoji} ${if (isGu) spec.guLabel else spec.enLabel}",
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = {
                        Text(
                            if (isKuldevi) {
                                if (isGu) "કુળદેવી / મંદિરનું શીર્ષક *" else "Kuldevi / Temple Title *"
                            } else {
                                if (isGu) "શીર્ષક *" else "Title *"
                            }
                        )
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_title_input")
                )

                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = {
                        Text(
                            if (isKuldevi) {
                                if (isGu) "ગોત્ર / કુળ / શાખા" else "Gotra / Clan / Branch"
                            } else {
                                if (isGu) "વડીલનું નામ / ગોત્ર / લેખક" else "Elder Name / Gotra / Author"
                            }
                        )
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_subtitle_input")
                )

                OutlinedTextField(
                    value = yearOrTithi,
                    onValueChange = { yearOrTithi = it },
                    label = {
                        Text(
                            if (isGu) "વર્ષ / તિથિ (દા.ત. ૧૯૭૫ / ચૈત્ર સુદ આઠમ)"
                            else "Year / Tithi (Optional, e.g. 1975 / Chaitra Sud 8)"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = RoyalSageGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_year_tithi_input")
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = {
                        Text(
                            if (isGu) "મંદિર / સ્થળ લોકેશન અથવા Google Maps લિંક"
                            else "Temple / Village Location or Google Maps Link"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = RoyalSageGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_location_input")
                )

                // Gujarati Voice Typing Button ("🎤 બોલીને લખો")
                FilledTonalButton(
                    onClick = { launchGujaratiVoiceTyping() },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = sageSoftBg,
                        contentColor = RoyalSageGreen
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("heritage_voice_typing_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice typing",
                        tint = RoyalSageGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "બોલીને લખો (ગુજરાતી અવાજ)" else "Speak to Type (Gujarati Voice)",
                        fontFamily = NotoSansGujaratiFamily,
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen
                    )
                }

                if (voiceNotice != null) {
                    Text(
                        text = voiceNotice!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalSageGreen
                    )
                }

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    label = {
                        Text(
                            if (isGu) "વિગતવાર ઇતિહાસ / જીવનગાથા / પરંપરા"
                            else "Detailed Story / Biography / Tradition"
                        )
                    },
                    minLines = 3,
                    maxLines = 8,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_details_input")
                )

                if (photoUri.isNotBlank()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Selected photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { photoUri = "" },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isGu) "ફોટો દૂર કરો" else "Remove photo",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, RoyalSageGreen.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSageGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("heritage_photo_picker_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = null,
                        tint = RoyalSageGreen,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (photoUri.isBlank()) {
                            if (isGu) "ફોટો ઉમેરો (વૈકલ્પિક)" else "Add Photo (Optional)"
                        } else {
                            if (isGu) "ફોટો બદલો ✓" else "Change Photo ✓"
                        },
                        fontFamily = NotoSansGujaratiFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = RoyalSageGreen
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
                                eventDate = initial?.eventDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() }
                                    ?: ContactAndExportHelpers.todayIsoDate(),
                                amountOrSeats = yearOrTithi.trim(),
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
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("heritage_save_button")
            ) {
                Text(
                    text = if (isGu) "સેવ કરો" else "Save",
                    fontFamily = NotoSansGujaratiFamily,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (isGu) "રદ કરો" else "Cancel",
                    fontFamily = NotoSansGujaratiFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

/**
 * Upgraded "બાળ ગોપાલ (Kids Talent)" Add / Edit Modal in Royal Sage-Green (#1E4635) & Antique Gold (#C5A059):
 * - Select child directly from family members (with search) OR type name
 * - Choose from 5 normalized Gujarati talent categories
 * - Add child's standard/age & village (`location`)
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
    var standardAndVillage by remember(initial) { mutableStateOf(initial?.location.orEmpty()) }
    var showChildPicker by remember { mutableStateOf(false) }
    var category by remember(initial) {
        val raw = initial?.category?.takeIf { it.isNotBlank() } ?: BalGokulHelper.CAT_ART
        mutableStateOf(BalGokulHelper.normalizeCategoryCode(raw))
    }
    var title by remember(initial) {
        mutableStateOf(initial?.gujaratiTitle?.ifBlank { initial.title }.orEmpty())
    }
    var details by remember(initial) { mutableStateOf(initial?.details.orEmpty()) }
    var photoUri by remember(initial) { mutableStateOf(initial?.photoUri.orEmpty()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RoyalSageGreen,
        focusedLabelColor = RoyalSageGreen,
        cursorColor = RoyalSageGreen
    )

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
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalSageGreen,
                    border = BorderStroke(1.2.dp, HeritageAntiqueGold),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.ChildCare,
                            contentDescription = null,
                            tint = HeritageAntiqueGold,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isEditing) {
                            if (isGu) "બાળ ગોપાલ પ્રતિભા સુધારો" else "Edit Bal Gopal Talent"
                        } else {
                            if (isGu) "બાળ ગોપાલ પ્રતિભા ઉમેરો" else "Add Bal Gopal Talent"
                        },
                        fontFamily = NotoSansGujaratiFamily,
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen
                    )
                    Text(
                        text = if (isGu) "બગલા પરિવાર • બાળ પ્રતિભા મંચ" else "Bagla Parivar Kids Talent Stage",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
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
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen
                    )
                    Surface(
                        onClick = { showChildPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE8F0EC),
                        border = BorderStroke(1.dp, RoyalSageGreen.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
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
                                tint = RoyalSageGreen,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = selectedChildName.ifBlank {
                                    if (isGu) "સભ્ય યાદીમાંથી પસંદ કરો..." else "Pick child from family..."
                                },
                                fontFamily = NotoSansGujaratiFamily,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (selectedChildName.isBlank()) RoyalSageGreen.copy(alpha = 0.78f) else RoyalSageGreen,
                                fontWeight = if (selectedChildName.isBlank()) FontWeight.Normal else FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null, tint = RoyalSageGreen)
                        }
                    }
                }

                // Editable child name & age
                OutlinedTextField(
                    value = selectedChildName,
                    onValueChange = { selectedChildName = it },
                    label = { Text(if (isGu) "બાળકનું નામ અને ઉંમર *" else "Child Name & Age *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bal_gokul_child_name_input")
                )

                // Standard / Age & Village field
                OutlinedTextField(
                    value = standardAndVillage,
                    onValueChange = { standardAndVillage = it },
                    label = {
                        Text(
                            if (isGu) "ધોરણ / ઉંમર & ગામ (દા.ત. ધોરણ ૪ • રાણેસરી)"
                            else "Standard / Age & Village (e.g., Std 4 • Ranesari)"
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = null,
                            tint = RoyalSageGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bal_gokul_location_input")
                )

                // 2. Talent Category Pills (5 Gujarati Categories)
                Text(
                    text = if (isGu) "પ્રતિભાની શ્રેણી પસંદ કરો" else "Select Talent Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoyalSageGreen
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BalGokulHelper.CATEGORIES.forEach { spec ->
                        val selected = category == spec.code
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .clickable { category = spec.code }
                                .testTag("bal_gopal_dialog_cat_${spec.code}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                modifier = Modifier.height(36.dp),
                                shape = RoundedCornerShape(50),
                                color = if (selected) RoyalSageGreen else Color.White,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) RoyalSageGreen else Color(0xFFD5DFD9)
                                )
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${spec.emoji} ${if (isGu) spec.guLabel else spec.enLabel}",
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else RoyalSageGreen
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Achievement / Talent Title & Description
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "સિદ્ધિ / કલાનું શીર્ષક *" else "Achievement / Talent Title *") },
                    singleLine = true,
                    colors = fieldColors,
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
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                // 4. Photo / Certificate Upload with clear remove icon
                if (photoUri.isNotBlank()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = photoUri,
                            contentDescription = "Uploaded certificate or photo",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(136.dp)
                                .clip(RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop
                        )
                        IconButton(
                            onClick = { photoUri = "" },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = if (isGu) "ફોટો દૂર કરો" else "Remove photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, RoyalSageGreen),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSageGreen),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("bal_gokul_photo_upload_btn")
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (photoUri.isBlank()) {
                            if (isGu) "ફોટો / પ્રમાણપત્ર અપલોડ કરો" else "Upload Photo / Certificate"
                        } else {
                            if (isGu) "ફોટો / પ્રમાણપત્ર બદલો ✓" else "Change Photo / Certificate ✓"
                        },
                        fontFamily = NotoSansGujaratiFamily,
                        fontWeight = FontWeight.SemiBold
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
                                location = standardAndVillage.trim(),
                                eventDate = initial?.eventDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() }
                                    ?: ContactAndExportHelpers.todayIsoDate(),
                                publicContact = initial?.publicContact.orEmpty(),
                                amountOrSeats = initial?.amountOrSeats?.takeIf { it.toIntOrNull() != null } ?: "0",
                                upiId = initial?.upiId.orEmpty(),
                                details = details.trim(),
                                photoUri = photoUri.trim(),
                                status = "ACTIVE",
                                verified = true,
                                consentGiven = true,
                                blessedBy = initial?.blessedBy.orEmpty(),
                                createdBy = initial?.createdBy.orEmpty(),
                                createdAt = initial?.createdAt
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("bal_gokul_save_button")
            ) {
                Text(
                    text = if (isGu) "સેવ કરો" else "Save",
                    fontFamily = NotoSansGujaratiFamily,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (isGu) "રદ કરો" else "Cancel",
                    fontFamily = NotoSansGujaratiFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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
                if (standardAndVillage.isBlank()) {
                    val place = m.village.trim().ifBlank { m.city.trim() }
                    standardAndVillage = listOfNotNull(
                        age?.let { if (isGu) "ઉંમર $it વર્ષ" else "Age $it" },
                        place.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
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

/**
 * Pre-filled Royal Sage-Green & Antique Gold modal for editing the main Kuldevi / Identity card
 * (e.g., "ચામુંડા માઁ") on the "પરિવાર વારસો" screen.
 */
@Composable
fun EditKuldeviHeroDialog(
    heroData: KuldeviHeroData,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (KuldeviHeroOverride) -> Unit
) {
    var kuldeviTitle by remember(heroData) { mutableStateOf(heroData.kuldeviName) }
    var gotra by remember(heroData) { mutableStateOf(heroData.gotra) }
    var ancestralVillage by remember(heroData) { mutableStateOf(heroData.ancestralVillage) }
    var templeDetails by remember(heroData) { mutableStateOf(heroData.templeNote) }
    var mapsLink by remember(heroData) { mutableStateOf(heroData.mapsQueryOrUrl) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RoyalSageGreen,
        focusedLabelColor = RoyalSageGreen,
        cursorColor = RoyalSageGreen
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("kuldevi_hero_edit_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalSageGreen,
                    border = BorderStroke(1.2.dp, HeritageAntiqueGold),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = HeritageAntiqueGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isGu) "કુળદેવી & પરિવાર ઓળખ સુધારો" else "Edit Kuldevi & Identity",
                        fontFamily = NotoSansGujaratiFamily,
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen
                    )
                    Text(
                        text = if (isGu) "મંદિર અને ગોત્રની માહિતી અપડેટ કરો" else "Update temple & lineage details",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                    value = kuldeviTitle,
                    onValueChange = { kuldeviTitle = it },
                    label = { Text(if (isGu) "કુળદેવી / શીર્ષક *" else "Kuldevi / Title *") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kuldevi_edit_title_input")
                )
                OutlinedTextField(
                    value = gotra,
                    onValueChange = { gotra = it },
                    label = { Text(if (isGu) "ગોત્ર / કુળ" else "Gotra / Clan") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kuldevi_edit_gotra_input")
                )
                OutlinedTextField(
                    value = ancestralVillage,
                    onValueChange = { ancestralVillage = it },
                    label = { Text(if (isGu) "મૂળ ગામ" else "Ancestral Village") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kuldevi_edit_village_input")
                )
                OutlinedTextField(
                    value = templeDetails,
                    onValueChange = { templeDetails = it },
                    label = { Text(if (isGu) "દર્શન & મંદિર માહિતી" else "Darshan & Temple Details") },
                    minLines = 3,
                    maxLines = 6,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kuldevi_edit_details_input")
                )
                OutlinedTextField(
                    value = mapsLink,
                    onValueChange = { mapsLink = it },
                    label = { Text(if (isGu) "Google Maps લોકેશન લિંક" else "Google Maps Location Link") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = RoyalSageGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("kuldevi_edit_maps_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = kuldeviTitle.trim()
                    if (cleanTitle.isNotBlank()) {
                        onSave(
                            KuldeviHeroOverride(
                                kuldeviName = cleanTitle,
                                gotra = gotra.trim(),
                                ancestralVillage = ancestralVillage.trim(),
                                templeDetails = templeDetails.trim(),
                                mapsQueryOrUrl = mapsLink.trim()
                            )
                        )
                    }
                },
                enabled = kuldeviTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("kuldevi_hero_save_btn")
            ) {
                Text(
                    text = if (isGu) "સેવ કરો" else "Save",
                    fontFamily = NotoSansGujaratiFamily,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (isGu) "રદ કરો" else "Cancel",
                    fontFamily = NotoSansGujaratiFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}

private val HERITAGE_PRESET_EMOJIS = listOf(
    "🛕", "📖", "🎉", "🏠", "📸", "📜", "🪔", "🌳", "🙏", "🏅", "💐", "🎵"
)

/**
 * Clean Gujarati modal dialog to create, edit, or delete a custom heritage category
 * with any custom emoji + name.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditHeritageCategoryDialog(
    initial: HeritageCategorySpec?,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (HeritageCategorySpec) -> Unit,
    onDelete: ((HeritageCategorySpec) -> Unit)? = null
) {
    val isEditing = initial != null
    var emoji by remember(initial) { mutableStateOf(initial?.emoji?.ifBlank { "📌" } ?: "🛕") }
    var name by remember(initial) { mutableStateOf(initial?.guLabel.orEmpty()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = RoyalSageGreen,
        focusedLabelColor = RoyalSageGreen,
        cursorColor = RoyalSageGreen
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("heritage_category_dialog"),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = RoyalSageGreen,
                    border = BorderStroke(1.2.dp, HeritageAntiqueGold),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = emoji.trim().ifBlank { "📌" },
                            fontSize = 18.sp
                        )
                    }
                }
                Column {
                    Text(
                        text = if (isEditing) {
                            if (isGu) "કેટેગરી સુધારો" else "Edit Category"
                        } else {
                            if (isGu) "નવી કેટેગરી ઉમેરો" else "Add New Category"
                        },
                        fontFamily = NotoSansGujaratiFamily,
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen
                    )
                    Text(
                        text = if (isGu) "ઈમોજી અને કેટેગરીનું નામ પસંદ કરો" else "Pick an emoji and category name",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                    value = emoji,
                    onValueChange = { if (it.length <= 8) emoji = it },
                    label = { Text(if (isGu) "ઈમોજી (Emoji)" else "Emoji") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_category_emoji_input")
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HERITAGE_PRESET_EMOJIS.forEach { option ->
                        val selected = emoji.trim() == option
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { emoji = option },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) RoyalSageGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) RoyalSageGreen else Color(0xFFD5DFD9)
                                )
                            ) {
                                Text(
                                    text = option,
                                    fontSize = 18.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (isGu) "કેટેગરીનું નામ *" else "Category Name *") },
                    placeholder = {
                        Text(
                            if (isGu) "દા.ત. રીત-રિવાજો, મંદિર ઇતિહાસ..." else "e.g. Traditions, Temple History..."
                        )
                    },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("heritage_category_name_input")
                )

                if (isEditing && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(initial) },
                        border = BorderStroke(1.dp, Color(0xFFB91C1C).copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB91C1C)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("heritage_category_delete_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "આ કેટેગરી ડીલીટ કરો" else "Delete This Category",
                            fontFamily = NotoSansGujaratiFamily,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    if (cleanName.isNotBlank()) {
                        val safeEmoji = emoji.trim().ifBlank { "📌" }
                        val id = initial?.id?.ifBlank { initial.code }
                            ?: "custom_${System.currentTimeMillis()}"
                        val code = initial?.code?.ifBlank { id } ?: id
                        onSave(
                            HeritageCategorySpec(
                                id = id,
                                code = code,
                                emoji = safeEmoji,
                                guLabel = cleanName,
                                enLabel = cleanName,
                                isCustom = true
                            )
                        )
                    }
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("heritage_category_save_btn")
            ) {
                Text(
                    text = if (isGu) "સેવ કરો" else "Save",
                    fontFamily = NotoSansGujaratiFamily,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = if (isGu) "રદ કરો" else "Cancel",
                    fontFamily = NotoSansGujaratiFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}



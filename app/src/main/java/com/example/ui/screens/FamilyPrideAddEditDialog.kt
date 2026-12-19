package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.CommunityRecord
import com.example.data.PRIDE_CATEGORIES
import com.example.data.PRIDE_DEPT_OTHER
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyPrideMetadata
import com.example.domain.PrideDepartmentType
import com.example.domain.PrideStructuredInfo
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

private val DialogAntiqueGold = Color(0xFFC5A059)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddOrEditPrideMemberDialog(
    initial: CommunityRecord?,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onSave: (CommunityRecord) -> Unit
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val uiFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily
    val surfaceBg = if (isDark) Color(0xFF1A201D) else Color.White
    val sectionBg = if (isDark) Color(0xFF222A26) else Color(0xFFF6F5EF)
    val borderColor = if (isDark) Color(0xFF33443B) else Color(0xFFDCE3DF)
    val titleInk = if (isDark) Color(0xFFF8FAFC) else Color(0xFF1A2420)
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else Color(0xFF55625B)
    val accentSage = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen

    val parsedInitial = remember(initial?.id) {
        initial?.let { FamilyPrideMetadata.parse(it) } ?: PrideStructuredInfo(
            departmentType = PrideDepartmentType.GOVERNMENT,
            displayDepartment = PRIDE_CATEGORIES.first()
        )
    }

    var guTitle by remember(initial?.id) { mutableStateOf(initial?.gujaratiTitle.orEmpty()) }
    var enTitle by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }

    var selectedDept by remember(initial?.id) { mutableStateOf(parsedInitial.departmentType) }
    var customDepartmentName by remember(initial?.id) { mutableStateOf(parsedInitial.customDepartmentName) }

    val initialPills = remember(initial?.id) { FamilyPrideMetadata.quickPillsFor(parsedInitial.departmentType) }
    var degreeOrDesignation by remember(initial?.id) { mutableStateOf(parsedInitial.degreeOrDesignation) }
    var isCustomDegreeMode by remember(initial?.id) {
        val current = parsedInitial.degreeOrDesignation.trim()
        mutableStateOf(
            parsedInitial.departmentType == PrideDepartmentType.OTHER ||
                (current.isNotBlank() && initialPills.none { it.equals(current, ignoreCase = true) })
        )
    }

    var nativeVillage by remember(initial?.id) { mutableStateOf(parsedInitial.nativeVillage) }
    var postingLocation by remember(initial?.id) { mutableStateOf(parsedInitial.postingLocation) }

    // Medical
    var specialization by remember(initial?.id) { mutableStateOf(parsedInitial.specialization) }
    var hospitalName by remember(initial?.id) { mutableStateOf(parsedInitial.hospitalName) }

    // Forest
    var beat by remember(initial?.id) { mutableStateOf(parsedInitial.beat) }
    var round by remember(initial?.id) { mutableStateOf(parsedInitial.round) }
    var range by remember(initial?.id) { mutableStateOf(parsedInitial.range) }
    var division by remember(initial?.id) { mutableStateOf(parsedInitial.division) }

    // Police & Govt
    var policeStation by remember(initial?.id) { mutableStateOf(parsedInitial.policeStation) }
    var circle by remember(initial?.id) { mutableStateOf(parsedInitial.circle) }
    var district by remember(initial?.id) { mutableStateOf(parsedInitial.district) }
    var officeName by remember(initial?.id) { mutableStateOf(parsedInitial.officeName) }
    var taluka by remember(initial?.id) { mutableStateOf(parsedInitial.taluka) }

    // Law/CA, Eng/IT, Other
    var institutionName by remember(initial?.id) { mutableStateOf(parsedInitial.institutionName) }
    var workAreaCity by remember(initial?.id) { mutableStateOf(parsedInitial.workAreaCity) }

    var contact by remember(initial?.id) {
        mutableStateOf(initial?.publicContact?.ifBlank { initial.whatsappNumber }.orEmpty())
    }
    var achievementNote by remember(initial?.id) { mutableStateOf(parsedInitial.achievementNote) }
    var photoUri by remember(initial?.id) { mutableStateOf(initial?.photoUri.orEmpty()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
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

    val quickPills = remember(selectedDept) { FamilyPrideMetadata.quickPillsFor(selectedDept) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .testTag("pride_add_edit_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = surfaceBg,
            border = BorderStroke(1.2.dp, DialogAntiqueGold.copy(alpha = 0.7f)),
            shadowElevation = 10.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isDark) Color(0xFF1E2D26) else Color(0xFFF3EFE6))
                        .padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (initial != null) {
                                if (isGu) "🏅 રત્ન વિગત સુધારો" else "🏅 Edit Pride Member"
                            } else {
                                if (isGu) "🏅 નવું રત્ન ઉમેરો" else "🏅 Add Pride Member"
                            },
                            style = TextStyle(
                                fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = titleInk
                            )
                        )
                        Text(
                            text = if (isGu) "વિભાગ પસંદ કરી હોદ્દો અને ફરજની વિગત ભરો"
                            else "Select department, designation & posting details",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                color = mutedInk
                            )
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("pride_dialog_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isGu) "બંધ કરો" else "Close",
                            tint = titleInk
                        )
                    }
                }
                HorizontalDivider(color = DialogAntiqueGold.copy(alpha = 0.4f))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Names
                    OutlinedTextField(
                        value = guTitle,
                        onValueChange = { guTitle = it },
                        label = { Text(if (isGu) "ગુજરાતી નામ *" else "Gujarati Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pride_input_gu_name")
                    )
                    OutlinedTextField(
                        value = enTitle,
                        onValueChange = { enTitle = it },
                        label = { Text(if (isGu) "English નામ" else "English Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pride_input_en_name")
                    )

                    // 1. Department Selector (All 7 non-restrictive departments)
                    PrideSectionLabel(
                        text = if (isGu) "૧. વિભાગ / ક્ષેત્ર પસંદ કરો *" else "1. Select Department / Field *",
                        uiFont = uiFont,
                        color = accentSage
                    )
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pride_department_selector"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PRIDE_CATEGORIES.forEach { cat ->
                            val deptType = PrideDepartmentType.fromCategory(cat)
                            val isSelected = selectedDept == deptType
                            val pillLabel = if (cat == PRIDE_DEPT_OTHER) {
                                if (isGu) "✨ અન્ય (Other)" else "✨ Other"
                            } else {
                                "${deptType.emoji} $cat"
                            }
                            PrideFormSelectablePill(
                                text = pillLabel,
                                selected = isSelected,
                                accentSage = accentSage,
                                surfaceBg = surfaceBg,
                                borderColor = borderColor,
                                titleInk = titleInk,
                                uiFont = uiFont,
                                modifier = Modifier.testTag("pride_dept_pill_${deptType.name.lowercase()}"),
                                onClick = {
                                    if (selectedDept != deptType) {
                                        selectedDept = deptType
                                        val nextPills = FamilyPrideMetadata.quickPillsFor(deptType)
                                        if (deptType == PrideDepartmentType.OTHER) {
                                            isCustomDegreeMode = true
                                        } else if (nextPills.none { it.equals(degreeOrDesignation, ignoreCase = true) }) {
                                            isCustomDegreeMode = false
                                            degreeOrDesignation = ""
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // Custom "અન્ય" Department Writable Field
                    AnimatedVisibility(visible = selectedDept == PrideDepartmentType.OTHER) {
                        OutlinedTextField(
                            value = customDepartmentName,
                            onValueChange = { customDepartmentName = it },
                            label = {
                                Text(
                                    if (isGu) "તમારું ક્ષેત્ર / વિભાગ લખો (દા.ત. શિક્ષણ, બેંકિંગ, કૃષિ...)"
                                    else "Enter custom field / department (e.g. Education, Banking...)"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pride_input_custom_dept")
                        )
                    }

                    // 2. Smart Department-Specific Degree / Designation Selector
                    PrideSectionLabel(
                        text = if (isGu) "૨. ડિગ્રી / હોદ્દો પસંદ કરો *" else "2. Degree / Designation *",
                        uiFont = uiFont,
                        color = accentSage
                    )
                    if (quickPills.isNotEmpty()) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickPills.forEach { pill ->
                                val selected = !isCustomDegreeMode && degreeOrDesignation.equals(pill, ignoreCase = true)
                                PrideFormSelectablePill(
                                    text = pill,
                                    selected = selected,
                                    accentSage = accentSage,
                                    surfaceBg = surfaceBg,
                                    borderColor = borderColor,
                                    titleInk = titleInk,
                                    uiFont = uiFont,
                                    onClick = {
                                        isCustomDegreeMode = false
                                        degreeOrDesignation = pill
                                    }
                                )
                            }
                            PrideFormSelectablePill(
                                text = if (isGu) "✏️ અન્ય (જાતે લખો)" else "✏️ Other (Write Custom)",
                                selected = isCustomDegreeMode,
                                accentSage = accentSage,
                                surfaceBg = surfaceBg,
                                borderColor = borderColor,
                                titleInk = titleInk,
                                uiFont = uiFont,
                                modifier = Modifier.testTag("pride_degree_other_pill"),
                                onClick = {
                                    isCustomDegreeMode = true
                                    if (quickPills.any { it.equals(degreeOrDesignation, ignoreCase = true) }) {
                                        degreeOrDesignation = ""
                                    }
                                }
                            )
                        }
                    }

                    AnimatedVisibility(visible = isCustomDegreeMode || selectedDept == PrideDepartmentType.OTHER) {
                        OutlinedTextField(
                            value = degreeOrDesignation,
                            onValueChange = { degreeOrDesignation = it },
                            label = {
                                Text(
                                    if (isGu) "હોદ્દો / ડિગ્રી જાતે લખો *"
                                    else "Enter Designation / Degree *"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pride_input_custom_degree")
                        )
                    }

                    // 3. Common Location Fields (Always Visible)
                    PrideSectionLabel(
                        text = if (isGu) "૩. ગામ અને ફરજનું સ્થળ" else "3. Native Village & Posting Location",
                        uiFont = uiFont,
                        color = accentSage
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = nativeVillage,
                            onValueChange = { nativeVillage = it },
                            label = { Text(if (isGu) "🏡 મૂળ ગામ" else "🏡 Native Village") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pride_input_native_village")
                        )
                        OutlinedTextField(
                            value = postingLocation,
                            onValueChange = { postingLocation = it },
                            label = { Text(if (isGu) "📍 ફરજનું સ્થળ" else "📍 Current Posting") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pride_input_posting_location")
                        )
                    }

                    // 4. Department-Specific Structured Posting / Workplace Fields
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = sectionBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = when (selectedDept) {
                                    PrideDepartmentType.FOREST -> if (isGu) "🌳 ફોરેસ્ટ પોસ્ટિંગ વિગત (Beat / Range / Division)" else "🌳 Forest Posting Details"
                                    PrideDepartmentType.POLICE -> if (isGu) "👮 પોલીસ પોસ્ટિંગ વિગત" else "👮 Police Posting Details"
                                    PrideDepartmentType.GOVERNMENT -> if (isGu) "🏛️ સરકારી કચેરી / વિભાગ વિગત" else "🏛️ Government Office Details"
                                    PrideDepartmentType.MEDICAL -> if (isGu) "🩺 હોસ્પિટલ અને વિશેષતા વિગત" else "🩺 Medical Workplace Details"
                                    PrideDepartmentType.LAW_CA -> if (isGu) "⚖️ ફર્મ / કોર્ટ / બેંક વિગત" else "⚖️ Law, CA & Finance Details"
                                    PrideDepartmentType.ENGINEERING_IT -> if (isGu) "⚙️ કંપની / વિભાગ વિગત" else "⚙️ Engineering & IT Workplace"
                                    PrideDepartmentType.OTHER -> if (isGu) "✨ સંસ્થા / કાર્યસ્થળ વિગત" else "✨ Organization / Workplace"
                                },
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentSage
                                )
                            )

                            when (selectedDept) {
                                PrideDepartmentType.MEDICAL -> {
                                    OutlinedTextField(
                                        value = specialization,
                                        onValueChange = { specialization = it },
                                        label = { Text(if (isGu) "વિશેષતા / હોદ્દો (Specialization / Role)" else "Specialization / Role") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = hospitalName,
                                        onValueChange = { hospitalName = it },
                                        label = { Text(if (isGu) "હોસ્પિટલ / ક્લિનિકનું નામ" else "Hospital / Clinic Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                PrideDepartmentType.FOREST -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = beat,
                                            onValueChange = { beat = it },
                                            label = { Text(if (isGu) "બીટ (Beat)" else "Beat") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("pride_input_forest_beat")
                                        )
                                        OutlinedTextField(
                                            value = round,
                                            onValueChange = { round = it },
                                            label = { Text(if (isGu) "રાઉન્ડ (Round)" else "Round") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("pride_input_forest_round")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = range,
                                            onValueChange = { range = it },
                                            label = { Text(if (isGu) "રેન્જ (Range)" else "Range") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("pride_input_forest_range")
                                        )
                                        OutlinedTextField(
                                            value = division,
                                            onValueChange = { division = it },
                                            label = { Text(if (isGu) "ડિવિઝન (Division)" else "Division") },
                                            singleLine = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("pride_input_forest_division")
                                        )
                                    }
                                }

                                PrideDepartmentType.POLICE -> {
                                    OutlinedTextField(
                                        value = policeStation,
                                        onValueChange = { policeStation = it },
                                        label = { Text(if (isGu) "પોલીસ સ્ટેશન / ચોકી" else "Police Station / Chowki") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = circle,
                                            onValueChange = { circle = it },
                                            label = { Text(if (isGu) "સર્કલ / ડિવિઝન" else "Circle / Division") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = district,
                                            onValueChange = { district = it },
                                            label = { Text(if (isGu) "જિલ્લો" else "District") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                PrideDepartmentType.GOVERNMENT -> {
                                    OutlinedTextField(
                                        value = officeName,
                                        onValueChange = { officeName = it },
                                        label = { Text(if (isGu) "કચેરી / વિભાગ / શાળાનું નામ" else "Office / Dept / School Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = taluka,
                                            onValueChange = { taluka = it },
                                            label = { Text(if (isGu) "તાલુકો" else "Taluka") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = district,
                                            onValueChange = { district = it },
                                            label = { Text(if (isGu) "જિલ્લો" else "District") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }

                                PrideDepartmentType.LAW_CA -> {
                                    OutlinedTextField(
                                        value = institutionName,
                                        onValueChange = { institutionName = it },
                                        label = { Text(if (isGu) "ફર્મ / કોર્ટ / બેંકનું નામ" else "Firm / Court / Bank Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = workAreaCity,
                                        onValueChange = { workAreaCity = it },
                                        label = { Text(if (isGu) "કાર્યક્ષેત્ર / શહેર" else "Practice Area / City") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                PrideDepartmentType.ENGINEERING_IT -> {
                                    OutlinedTextField(
                                        value = institutionName,
                                        onValueChange = { institutionName = it },
                                        label = { Text(if (isGu) "કંપની / વિભાગનું નામ" else "Company / Department Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = workAreaCity,
                                        onValueChange = { workAreaCity = it },
                                        label = { Text(if (isGu) "કાર્યક્ષેત્ર / શહેર" else "Work Domain / City") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                PrideDepartmentType.OTHER -> {
                                    OutlinedTextField(
                                        value = institutionName,
                                        onValueChange = { institutionName = it },
                                        label = { Text(if (isGu) "સંસ્થા / કાર્યસ્થળની વિગત" else "Organization / Workplace Details") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    // 5. Contact, Achievement Note & Photo
                    OutlinedTextField(
                        value = contact,
                        onValueChange = { contact = it },
                        label = { Text(if (isGu) "પબ્લિક કોલ / WhatsApp નંબર" else "Public Phone / WhatsApp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = achievementNote,
                        onValueChange = { achievementNote = it },
                        label = { Text(if (isGu) "સિદ્ધિ / ખાસ નોંધ (વૈકલ્પિક)" else "Achievement Note (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Photo / DP Preview + Upload / Change / Remove
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (photoUri.isNotBlank()) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = if (isGu) "પસંદ કરેલો ફોટો" else "Selected photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                picker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accentSage),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("pride_dialog_photo_pick_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                tint = accentSage,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (photoUri.isBlank()) {
                                    if (isGu) "ફોટો પસંદ કરો" else "Pick Photo"
                                } else {
                                    if (isGu) "ફોટો બદલો ✓" else "Change ✓"
                                },
                                color = accentSage,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (photoUri.isNotBlank()) {
                            OutlinedButton(
                                onClick = { photoUri = "" },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFB91C1C).copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFB91C1C)),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pride_dialog_photo_remove_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = if (isGu) "ફોટો દૂર કરો" else "Remove photo",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = borderColor)

                // Footer Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.8f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (isGu) "રદ કરો" else "Cancel",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            color = mutedInk
                        )
                    }
                    Button(
                        onClick = {
                            val cleanEn = enTitle.trim().ifBlank { guTitle.trim() }
                            val cleanGu = guTitle.trim().ifBlank { cleanEn }
                            if (cleanEn.isNotBlank()) {
                                val structured = PrideStructuredInfo(
                                    departmentType = selectedDept,
                                    displayDepartment = if (selectedDept == PrideDepartmentType.OTHER) {
                                        customDepartmentName.trim().ifBlank { PRIDE_DEPT_OTHER }
                                    } else {
                                        selectedDept.canonicalCategory
                                    },
                                    customDepartmentName = customDepartmentName.trim(),
                                    degreeOrDesignation = degreeOrDesignation.trim(),
                                    nativeVillage = nativeVillage.trim(),
                                    postingLocation = postingLocation.trim(),
                                    specialization = specialization.trim(),
                                    hospitalName = hospitalName.trim(),
                                    beat = beat.trim(),
                                    round = round.trim(),
                                    range = range.trim(),
                                    division = division.trim(),
                                    policeStation = policeStation.trim(),
                                    circle = circle.trim(),
                                    district = district.trim(),
                                    officeName = officeName.trim(),
                                    taluka = taluka.trim(),
                                    institutionName = institutionName.trim(),
                                    workAreaCity = workAreaCity.trim(),
                                    achievementNote = achievementNote.trim()
                                )
                                val base = (initial ?: CommunityRecord(moduleType = "PRIDE_VIP")).copy(
                                    title = cleanEn,
                                    gujaratiTitle = cleanGu,
                                    eventDate = initial?.eventDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() }
                                        ?: ContactAndExportHelpers.todayIsoDate(),
                                    publicContact = contact.trim(),
                                    whatsappNumber = contact.trim(),
                                    photoUri = photoUri,
                                    status = "ACTIVE",
                                    verified = true,
                                    consentGiven = true
                                )
                                onSave(FamilyPrideMetadata.applyToRecord(base, structured))
                            }
                        },
                        enabled = enTitle.isNotBlank() || guTitle.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalSageGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("pride_dialog_save_btn")
                    ) {
                        Text(
                            text = if (isGu) "સેવ કરો" else "Save",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrideSectionLabel(
    text: String,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    color: Color
) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = uiFont,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    )
}

@Composable
private fun PrideFormSelectablePill(
    text: String,
    selected: Boolean,
    accentSage: Color,
    surfaceBg: Color,
    borderColor: Color,
    titleInk: Color,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) RoyalSageGreen else surfaceBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) RoyalSageGreen else borderColor
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = uiFont,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Color.White else titleInk
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

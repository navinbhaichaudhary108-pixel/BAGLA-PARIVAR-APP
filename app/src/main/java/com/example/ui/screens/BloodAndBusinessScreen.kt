package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.ui.theme.HeritageTeal
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import java.time.LocalDate

enum class HubSection(val index: Int) {
    BLOOD_SOS(0),
    SOS_CENTER(1),
    ANALYTICS(2)
}

private val ALL_EIGHT_BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BloodAndBusinessScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    initialSection: HubSection,
    sosHistory: List<CommunityRecord> = emptyList(),
    onSaveSosRecord: (CommunityRecord, () -> Unit) -> Unit = { _, done -> done() },
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    var activeTab by remember(initialSection) { mutableIntStateOf(initialSection.index) }
    var selectedBloodGroup by remember { mutableStateOf("O+") }

    // 4-Type SOS Confirmation Dialog State
    var pendingSosType by remember { mutableStateOf<String?>(null) }
    var sosLocationNote by remember { mutableStateOf("") }
    var sosDetailsNote by remember { mutableStateOf("") }
    var consentShareLocation by remember { mutableStateOf(true) }
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val bloodCounts = remember(members) {
        ALL_EIGHT_BLOOD_GROUPS.associateWith { bg ->
            members.count { !it.isDeceased && it.bloodGroup.equals(bg, ignoreCase = true) }
        }
    }

    val compatibleGroups = remember(selectedBloodGroup) {
        FamilyInsightsHelper.compatibleDonorGroups(selectedBloodGroup)
    }
    val exactDonors = remember(members, selectedBloodGroup) {
        members.filter { !it.isDeceased && it.bloodGroup.equals(selectedBloodGroup, ignoreCase = true) }
    }
    val compatibleOtherDonors = remember(members, selectedBloodGroup, compatibleGroups) {
        members.filter { !it.isDeceased && it.bloodGroup in compatibleGroups && !it.bloodGroup.equals(selectedBloodGroup, ignoreCase = true) }
    }

    val emergencyDoctors = remember(members) {
        members.filter { m ->
            !m.isDeceased && listOf(m.profession, m.businessName, m.designation)
                .joinToString(" ")
                .lowercase()
                .let { "doctor" in it || "mbbs" in it || "hospital" in it || "medical" in it || "ડૉક્ટર" in it || "lawyer" in it || "police" in it }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = when (activeTab) {
                        0 -> if (isGu) "બ્લડ ડોનર નેટવર્ક (૮ ગ્રુપ)" else "Blood Donor Network (8 Groups)"
                        1 -> if (isGu) "ઇમરજન્સી SOS સેન્ટર" else "Emergency SOS Center"
                        else -> if (isGu) "પરિવાર આંકડા & PDF બુક" else "Family Analytics & PDF Book"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("hub_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    leadingIcon = { Icon(Icons.Filled.Bloodtype, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isGu) "બ્લડ ડોનર (4×2)" else "Blood Donors (4×2)") },
                    modifier = Modifier.testTag("hub_tab_blood")
                )
            }
            item {
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    leadingIcon = { Icon(Icons.Filled.Emergency, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isGu) "4-પ્રકાર SOS" else "4-Type SOS") },
                    modifier = Modifier.testTag("hub_tab_sos")
                )
            }
            item {
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    leadingIcon = { Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isGu) "આંકડા & PDF બુક" else "Analytics & PDF") },
                    modifier = Modifier.testTag("hub_tab_analytics")
                )
            }
        }

        when (activeTab) {
            0 -> {
                // BLOOD DONOR NETWORK WITH RESPONSIVE 4x2 GRID OF ALL 8 BLOOD GROUPS
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Emergency, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                                    Text(
                                        text = if (isGu) "તમામ ૮ બ્લડ ગ્રુપ (4×2 ગ્રીડ)" else "All 8 Blood Groups (4×2 Grid)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }

                                // Responsive 4x2 Blood Group Grid
                                ALL_EIGHT_BLOOD_GROUPS.chunked(4).forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { bg ->
                                            val active = selectedBloodGroup == bg
                                            val count = bloodCounts[bg] ?: 0
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { selectedBloodGroup = bg }
                                                    .testTag("blood_grid_tile_$bg"),
                                                color = if (active) RoyalMaroon else MaterialTheme.colorScheme.surface,
                                                tonalElevation = if (active) 4.dp else 1.dp,
                                                shape = RoundedCornerShape(14.dp)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = bg,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (active) Color.White else MaterialTheme.colorScheme.error
                                                    )
                                                    Text(
                                                        text = if (isGu) "$count દાતા" else "$count",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (active) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = if (isGu) "સુસંગત દાતા ગ્રુપ: ${compatibleGroups.joinToString(", ")}"
                                    else "Compatible donor groups: ${compatibleGroups.joinToString(", ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )

                                Button(
                                    onClick = {
                                        val appeal = if (isGu) {
                                            "🩸 ઇમરજન્સી બ્લડ અપીલ – બગલા પરિવાર 🩸\n" +
                                                "જરૂરી બ્લડ ગ્રુપ: $selectedBloodGroup\n" +
                                                "સુસંગત ગ્રુપ: ${compatibleGroups.joinToString(", ")}\n" +
                                                "કૃપા કરીને પરિવારના સભ્યો મદદ માટે તાત્કાલિક સંપર્ક કરો."
                                        } else {
                                            "🩸 URGENT BLOOD APPEAL – BAGLA PARIVAR 🩸\n" +
                                                "Required Blood Group: $selectedBloodGroup\n" +
                                                "Compatible Donor Groups: ${compatibleGroups.joinToString(", ")}\n" +
                                                "Please reach out immediately if you can donate."
                                        }
                                        ContactAndExportHelpers.shareText(context, appeal, "Blood Appeal")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                                    modifier = Modifier.fillMaxWidth().testTag("share_blood_appeal_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isGu) "તાત્કાલિક બ્લડ અપીલ શેર કરો" else "Broadcast Urgent Blood Appeal")
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isGu) "સીધા મેચ દાતા ($selectedBloodGroup) • ${exactDonors.size}"
                            else "Exact Match Donors ($selectedBloodGroup) • ${exactDonors.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (exactDonors.isEmpty()) {
                        item {
                            EmptyHintCard(
                                if (isGu) "$selectedBloodGroup બ્લડ ગ્રુપ ધરાવતા કોઈ સભ્ય હજી નોંધાયેલ નથી."
                                else "No family members with $selectedBloodGroup recorded yet."
                            )
                        }
                    } else {
                        items(exactDonors, key = { "exact_${it.id}" }) { donor ->
                            DonorCard(member = donor, language = language, isExact = true)
                        }
                    }

                    if (compatibleOtherDonors.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isGu) "અન્ય સુસંગત દાતા (Compatible) • ${compatibleOtherDonors.size}"
                                else "Other Compatible Donors • ${compatibleOtherDonors.size}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(compatibleOtherDonors, key = { "comp_${it.id}" }) { donor ->
                            DonorCard(member = donor, language = language, isExact = false)
                        }
                    }
                }
            }

            1 -> {
                // 4-TYPE EMERGENCY SOS CENTER + EMERGENCY HELPLINES + SOS HISTORY
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isGu) "તાત્કાલિક ઇમરજન્સી SOS (કન્ફર્મેશન સાથે)" else "Emergency SOS Alert (With Confirmation)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = if (isGu) "ખોટા એલર્ટથી બચવા દરેક SOS પહેલા કન્ફર્મેશન પૂછવામાં આવશે. તમે ગમે ત્યારે એલર્ટ રદ (Cancel) કરી શકો છો."
                                    else "Each SOS asks for confirmation to prevent accidental alerts and can be cancelled anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                val sosTypes = listOf(
                                    "BLOOD" to (if (isGu) "🩸 બ્લડ ઇમરજન્સી" else "🩸 Blood Emergency"),
                                    "MEDICAL" to (if (isGu) "🏥 મેડિકલ ઇમરજન્સી" else "🏥 Medical Emergency"),
                                    "ACCIDENT" to (if (isGu) "🚑 અકસ્માત ઇમરજન્સી" else "🚑 Accident Emergency"),
                                    "GENERAL" to (if (isGu) "🚨 સામાન્ય ઇમરજન્સી" else "🚨 General Emergency")
                                )
                                sosTypes.chunked(2).forEach { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        pair.forEach { (code, label) ->
                                            Button(
                                                onClick = { pendingSosType = code },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    contentColor = MaterialTheme.colorScheme.onError
                                                ),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.weight(1f).testTag("sos_trigger_$code")
                                            ) {
                                                Text(label, maxLines = 2, style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // National & Gujarat Emergency Quick Helplines
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isGu) "તાત્કાલિક હેલ્પલાઇન નંબરો (1-Tap Call)" else "Emergency Helplines (1-Tap Call)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "108" to (if (isGu) "108 એમ્બ્યુલન્સ" else "108 Ambulance"),
                                        "112" to (if (isGu) "112 ઇમરજન્સી" else "112 Police/SOS"),
                                        "100" to (if (isGu) "100 પોલીસ" else "100 Police"),
                                        "101" to (if (isGu) "101 ફાયર" else "101 Fire")
                                    ).forEach { (num, label) ->
                                        OutlinedButton(onClick = { ContactAndExportHelpers.dialPhone(context, num) }) {
                                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(label)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Family Emergency Directory (Doctors / Medical / Police / Lawyers)
                    if (emergencyDoctors.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isGu) "પરિવારના ડૉક્ટર્સ અને ઇમરજન્સી સહાયકો (${emergencyDoctors.size})"
                                else "Family Doctors & Emergency Contacts (${emergencyDoctors.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(emergencyDoctors, key = { "ed_${it.id}" }) { doc ->
                            DonorCard(member = doc, language = language, isExact = false)
                        }
                    }

                    // SOS History with Cancel option
                    item {
                        Text(
                            text = if (isGu) "SOS ઇતિહાસ (${sosHistory.size})" else "SOS Alert History (${sosHistory.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (sosHistory.isEmpty()) {
                        item {
                            EmptyHintCard(if (isGu) "કોઈ સક્રિય કે ભૂતકાળનું SOS એલર્ટ નથી." else "No active or past SOS alerts recorded.")
                        }
                    } else {
                        items(sosHistory, key = { it.id }) { alert ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (alert.status == "ACTIVE") {
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                    } else MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🚨 ${alert.displayTitle(language)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = if (alert.status == "ACTIVE") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = alert.status,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (alert.status == "ACTIVE") Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (alert.location.isNotBlank()) {
                                        Text("📍 ${alert.location}", style = MaterialTheme.typography.bodySmall)
                                    }
                                    if (alert.details.isNotBlank()) {
                                        Text(alert.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (alert.status == "ACTIVE") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    onSaveSosRecord(alert.copy(status = "CANCELLED")) {}
                                                }
                                            ) {
                                                Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isGu) "એલર્ટ રદ કરો" else "Cancel SOS")
                                            }
                                            Button(
                                                onClick = {
                                                    ContactAndExportHelpers.shareText(
                                                        context,
                                                        "🚨 BAGLA PARIVAR SOS (${alert.category})\n${alert.title}\nLocation: ${alert.location}\n${alert.details}",
                                                        "Emergency SOS"
                                                    )
                                                }
                                            ) {
                                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isGu) "ફરી શેર" else "Reshare")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // VISUAL FAMILY ANALYTICS & PDF / CSV FAMILY BOOK EXPORT
                val branchStats = remember(members) {
                    members.groupBy { it.branchName.ifBlank { "મુખ્ય શાખા" } }
                        .mapValues { it.value.size }
                        .entries.sortedByDescending { it.value }
                }
                val cityStats = remember(members) {
                    members.filter { it.primaryLocation().isNotBlank() }
                        .groupBy { it.primaryLocation().trim() }
                        .mapValues { it.value.size }
                        .entries.sortedByDescending { it.value }
                        .take(6)
                }
                val genStats = remember(members) {
                    members.groupBy { if (isGu) "પેઢી ${it.generation}" else "Generation ${it.generation}" }
                        .mapValues { it.value.size }
                        .entries.sortedBy { it.key }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val res = ContactAndExportHelpers.exportFamilyDirectoryPdf(
                                        context = context,
                                        members = members,
                                        title = if (isGu) "બગલા પરિવાર ડિરેક્ટરી" else "Bagla Parivar Directory",
                                        language = language
                                    )
                                    exportStatus = if (res.isSuccess) {
                                        if (isGu) "PDF પરિવાર બુક તૈયાર થઈ ગઈ!" else "Family Book PDF exported!"
                                    } else {
                                        if (isGu) "PDF બનાવવામાં ભૂલ આવી." else "PDF export failed."
                                    }
                                },
                                enabled = members.isNotEmpty(),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("export_family_pdf_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (isGu) "સંપૂર્ણ પરિવાર બુક (PDF) ડાઉનલોડ / શેર" else "Export Family Directory Book (PDF)")
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        val csv = ContactAndExportHelpers.buildFamilyDirectoryCsv(members)
                                        ContactAndExportHelpers.shareText(context, csv, "Bagla Parivar CSV")
                                        exportStatus = if (isGu) "Excel / CSV ફાઇલ શેર કરવા તૈયાર છે." else "Excel / CSV ready to share."
                                    },
                                    enabled = members.isNotEmpty(),
                                    modifier = Modifier.weight(1f).testTag("export_family_csv_button")
                                ) {
                                    Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Excel / CSV")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val report = FamilyInsightsHelper.buildDirectoryExportReport(members, language)
                                        ContactAndExportHelpers.shareText(context, report, "Bagla Parivar Report")
                                    },
                                    enabled = members.isNotEmpty(),
                                    modifier = Modifier.weight(1f).testTag("export_family_report_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isGu) "ટેક્સ્ટ રિપોર્ટ" else "Text Report")
                                }
                            }
                            if (exportStatus != null) {
                                Text(exportStatus!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    item {
                        DistributionBarCard(
                            title = if (isGu) "શાખા પ્રમાણે સભ્યો" else "Members by Branch",
                            entries = branchStats.map { it.key to it.value },
                            barColor = RoyalMaroon,
                            emptyText = if (isGu) "હજી કોઈ ડેટા નથી." else "No branch data yet."
                        )
                    }

                    item {
                        DistributionBarCard(
                            title = if (isGu) "પેઢી પ્રમાણે વંશાવળી" else "Members by Generation",
                            entries = genStats.map { it.key to it.value },
                            barColor = SaffronGold,
                            emptyText = if (isGu) "હજી કોઈ ડેટા નથી." else "No generation data yet."
                        )
                    }

                    item {
                        DistributionBarCard(
                            title = if (isGu) "શહેર / ગામ પ્રમાણે પરિવાર" else "Members by City / Village",
                            entries = cityStats.map { it.key to it.value },
                            barColor = HeritageTeal,
                            emptyText = if (isGu) "સભ્યોના શહેરની વિગત ઉમેરો." else "Add cities to member profiles to view breakdown."
                        )
                    }
                }
            }
        }
    }

    // 4-Type SOS Confirmation Dialog (Safety Gate against Accidental Triggers)
    if (pendingSosType != null) {
        val code = pendingSosType!!
        AlertDialog(
            onDismissRequest = { pendingSosType = null },
            icon = { Icon(Icons.Filled.LocalHospital, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = {
                Text(
                    if (isGu) "ઇમરજન્સી SOS કન્ફર્મ કરો ($code)" else "Confirm Emergency SOS ($code)",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sosLocationNote,
                        onValueChange = { sosLocationNote = it },
                        label = { Text(if (isGu) "હાલનું સ્થળ / હોસ્પિટલ / ગામ" else "Location / Hospital / Village") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sosDetailsNote,
                        onValueChange = { sosDetailsNote = it },
                        label = { Text(if (isGu) "તાત્કાલિક જરૂરિયાતની વિગત" else "Emergency Details") }
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = consentShareLocation, onCheckedChange = { consentShareLocation = it })
                        Text(
                            text = if (isGu) "મારી સંમતિથી સ્થળની માહિતી પરિવારને શેર કરો" else "Consent to include my entered location in SOS message",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val loc = if (consentShareLocation) sosLocationNote.trim() else ""
                        val title = "$code Emergency SOS"
                        val guTitle = when (code) {
                            "BLOOD" -> "બ્લડ ઇમરજન્સી SOS"
                            "MEDICAL" -> "મેડિકલ ઇમરજન્સી SOS"
                            "ACCIDENT" -> "અકસ્માત ઇમરજન્સી SOS"
                            else -> "સામાન્ય ઇમરજન્સી SOS"
                        }
                        val record = CommunityRecord(
                            moduleType = "SOS_ALERT",
                            category = code,
                            title = title,
                            gujaratiTitle = guTitle,
                            details = sosDetailsNote.trim(),
                            location = loc,
                            eventDate = LocalDate.now().toString(),
                            status = "ACTIVE",
                            consentGiven = consentShareLocation
                        )
                        onSaveSosRecord(record) {
                            val msg = buildString {
                                appendLine("🚨 ઇમરજન્સી SOS એલર્ટ – બગલા પરિવાર 🚨")
                                appendLine("પ્રકાર: $guTitle ($code)")
                                if (loc.isNotBlank()) appendLine("📍 સ્થળ: $loc")
                                if (sosDetailsNote.isNotBlank()) appendLine("ℹ️ વિગત: ${sosDetailsNote.trim()}")
                                appendLine("કૃપા કરીને તાત્કાલિક મદદ માટે સંપર્ક કરો.")
                            }
                            ContactAndExportHelpers.shareText(context, msg, "Emergency SOS")
                            sosLocationNote = ""
                            sosDetailsNote = ""
                            pendingSosType = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "હા, SOS મોકલો" else "Confirm & Send SOS")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSosType = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun DonorCard(
    member: FamilyMember,
    language: AppLanguage,
    isExact: Boolean
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val callNum = member.phone.ifBlank { member.whatsappNumber }
    val waNum = member.whatsappNumber.ifBlank { member.phone }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = if (isExact) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = member.bloodGroup.takeIf { it != "UNKNOWN" } ?: "DR",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isExact) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(member.displayName(language), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    text = listOf(member.primaryLocation(), member.profession, member.branchName)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (member.lastDonatedDate.isNotBlank()) {
                    Text(
                        text = if (isGu) "છેલ્લું રક્તદાન: ${member.lastDonatedDate}" else "Last donated: ${member.lastDonatedDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (callNum.isNotBlank()) {
                IconButton(onClick = { ContactAndExportHelpers.dialPhone(context, callNum) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Call, contentDescription = "Call Donor", tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (waNum.isNotBlank()) {
                IconButton(
                    onClick = {
                        ContactAndExportHelpers.openWhatsApp(
                            context,
                            waNum,
                            if (isGu) "🩸 નમસ્તે! બગલા પરિવાર એપમાંથી બ્લડ/ઇમરજન્સી મદદ માટે સંપર્ક."
                            else "🩸 Urgent blood/emergency inquiry via Bagla Parivar app."
                        )
                    },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = "WhatsApp Donor", tint = Color(0xFF1B8A4B))
                }
            }
        }
    }
}

@Composable
private fun DistributionBarCard(
    title: String,
    entries: List<Pair<String, Int>>,
    barColor: Color,
    emptyText: String
) {
    val maxVal = (entries.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (entries.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                entries.forEach { (label, count) ->
                    val fraction = count.toFloat() / maxVal.toFloat()
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, style = MaterialTheme.typography.bodySmall)
                            Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                        ) {
                            val corner = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(color = trackColor, size = size, cornerRadius = corner)
                            drawRoundRect(
                                color = barColor,
                                size = Size(width = (size.width * fraction).coerceAtLeast(size.height), height = size.height),
                                cornerRadius = corner
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHintCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

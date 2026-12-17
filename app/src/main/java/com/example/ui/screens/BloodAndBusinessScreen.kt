package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.ui.components.FamilyCensusAndBookTab
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCardWhite
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

enum class HubSection(val index: Int) {
    BLOOD_SOS(0),
    SOS_CENTER(1),
    ANALYTICS(2)
}

private val ALL_EIGHT_BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")
private const val FILTER_ALL_DONORS = "ALL"

private val HubRoyalMaroon = Color(0xFF4A0E17)
private val HubMetallicGold = Color(0xFFC59B27)
private val HubSoftGold = Color(0xFFE8C868)
private val HubWarmCreamBlush = Color(0xFFFDF6EE)
private val HubWhatsAppGreen = Color(0xFF128C7E)
private val EmergencyCrimson = Color(0xFFC62828)

/**
 * Global 3-tab ordering helper: places the active primary/default feature tab
 * in the CENTER (middle) slot when a screen opens so the active context is always centered.
 */
internal fun orderedHubTabsFor(initialSection: HubSection): List<HubSection> = when (initialSection) {
    HubSection.BLOOD_SOS -> listOf(HubSection.SOS_CENTER, HubSection.BLOOD_SOS, HubSection.ANALYTICS)
    HubSection.SOS_CENTER -> listOf(HubSection.BLOOD_SOS, HubSection.SOS_CENTER, HubSection.ANALYTICS)
    HubSection.ANALYTICS -> listOf(HubSection.SOS_CENTER, HubSection.ANALYTICS, HubSection.BLOOD_SOS)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodAndBusinessScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    initialSection: HubSection,
    sosHistory: List<CommunityRecord> = emptyList(),
    familyProfiles: List<FamilyProfile> = emptyList(),
    allCommunityRecords: List<CommunityRecord> = emptyList(),
    currentUserName: String = "",
    currentUserEmail: String? = null,
    onOpenMember: (String) -> Unit = {},
    onSaveMember: (FamilyMember, () -> Unit) -> Unit = { _, done -> done() },
    onAddNewMember: () -> Unit = {},
    onSaveSosRecord: (CommunityRecord, () -> Unit) -> Unit = { _, done -> done() },
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    // Center the active primary tab upon opening the screen
    val orderedTabs = remember(initialSection) { orderedHubTabsFor(initialSection) }
    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }

    val bloodCounts = remember(members) {
        ALL_EIGHT_BLOOD_GROUPS.associateWith { bg ->
            members.count { !it.isDeceased && it.bloodGroup.equals(bg, ignoreCase = true) }
        }
    }
    val allAvailableDonors = remember(members) {
        members.filter { m ->
            !m.isDeceased && ALL_EIGHT_BLOOD_GROUPS.any { it.equals(m.bloodGroup.trim(), ignoreCase = true) }
        }
    }

    // Smart Default Selection: auto-select a blood group that has available donors (or ALL if none yet)
    val smartDefaultSelection = remember(bloodCounts) {
        ALL_EIGHT_BLOOD_GROUPS
            .filter { (bloodCounts[it] ?: 0) > 0 }
            .maxByOrNull { bloodCounts[it] ?: 0 }
            ?: FILTER_ALL_DONORS
    }
    var selectedBloodGroup by remember(smartDefaultSelection) { mutableStateOf(smartDefaultSelection) }

    // Quick "➕ તમારું બ્લડ ગ્રુપ નોંધો" Dialog State
    var showRegisterBloodDialog by remember { mutableStateOf(false) }

    // 4-Type SOS Confirmation Dialog State
    var pendingSosType by remember { mutableStateOf<String?>(null) }
    var sosLocationNote by remember { mutableStateOf("") }
    var sosDetailsNote by remember { mutableStateOf("") }
    var consentShareLocation by remember { mutableStateOf(true) }

    val isAllSelected = selectedBloodGroup == FILTER_ALL_DONORS
    val compatibleGroups = remember(selectedBloodGroup) {
        if (selectedBloodGroup == FILTER_ALL_DONORS) ALL_EIGHT_BLOOD_GROUPS
        else FamilyInsightsHelper.compatibleDonorGroups(selectedBloodGroup)
    }
    val exactDonors = remember(members, selectedBloodGroup, allAvailableDonors) {
        if (selectedBloodGroup == FILTER_ALL_DONORS) allAvailableDonors
        else members.filter { !it.isDeceased && it.bloodGroup.equals(selectedBloodGroup, ignoreCase = true) }
    }
    val compatibleOtherDonors = remember(members, selectedBloodGroup, compatibleGroups) {
        if (selectedBloodGroup == FILTER_ALL_DONORS) emptyList()
        else members.filter {
            !it.isDeceased &&
                it.bloodGroup in compatibleGroups &&
                !it.bloodGroup.equals(selectedBloodGroup, ignoreCase = true)
        }
    }

    val emergencyDoctors = remember(members) {
        members.filter { m ->
            !m.isDeceased && listOf(m.profession, m.businessName, m.designation)
                .joinToString(" ")
                .lowercase()
                .let {
                    "doctor" in it || "mbbs" in it || "hospital" in it ||
                        "medical" in it || "ડૉક્ટર" in it || "lawyer" in it || "police" in it
                }
        }
    }

    val sectionHeadingColor = if (isDark) HubSoftGold else HubRoyalMaroon
    val sosSageAccent = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val cleanCardBg = if (isDark) HomeCardDarkSurface else HomeCardWhite
    val cleanCardBorder = if (isDark) Color.White.copy(alpha = 0.12f) else HomeCardBorder
    val uiFontFamily = if (isGu) NotoSansGujaratiFamily else InterFontFamily
    val creamBlushBg = if (isDark) Color(0xFF28171B) else HubWarmCreamBlush

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = when (activeSection) {
                        HubSection.BLOOD_SOS -> if (isGu) "બ્લડ ડોનર નેટવર્ક" else "Blood Donor Network"
                        HubSection.SOS_CENTER -> if (isGu) "ઇમરજન્સી SOS સેન્ટર" else "Emergency SOS Center"
                        HubSection.ANALYTICS -> if (isGu) "પરિવાર આંકડા & PDF બુક" else "Family Analytics & PDF Book"
                    },
                    fontFamily = uiFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("hub_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isGu) "પાછા જાઓ" else "Back")
                }
            }
        )

        // Unified 3-Column Segmented Top Tab Bar (16dp screen margins, 42dp uniform height, 12dp radius)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("hub_segmented_tab_bar"),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            orderedTabs.forEach { tab ->
                val (label, tag) = when (tab) {
                    HubSection.SOS_CENTER -> (if (isGu) "🚨 SOS ઇમરજન્સી" else "🚨 SOS Alert") to "hub_tab_sos"
                    HubSection.BLOOD_SOS -> (if (isGu) "🩸 બ્લડ ડોનર" else "🩸 Blood Donor") to "hub_tab_blood"
                    HubSection.ANALYTICS -> (if (isGu) "📊 આંકડા & બુક" else "📊 Stats & Book") to "hub_tab_analytics"
                }
                HubSegmentedTabButton(
                    selected = activeSection == tab,
                    label = label,
                    isGu = isGu,
                    onClick = { activeSection = tab },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(tag)
                )
            }
        }

        when (activeSection) {
            HubSection.BLOOD_SOS -> {
                // BLOOD DONOR NETWORK — Royal Maroon & Gold Warm Cream-Blush Design
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("blood_group_selector_card"),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = creamBlushBg),
                            border = BorderStroke(1.2.dp, HubMetallicGold.copy(alpha = 0.65f)),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = if (isGu) "🩸 બ્લડ ગ્રુપ પસંદ કરો" else "🩸 Select Blood Group",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = sectionHeadingColor
                                    )
                                    Surface(
                                        onClick = { selectedBloodGroup = FILTER_ALL_DONORS },
                                        shape = RoundedCornerShape(50),
                                        color = if (isAllSelected) HubRoyalMaroon
                                        else if (isDark) Color(0xFF331D22) else Color.White,
                                        border = BorderStroke(
                                            1.dp,
                                            if (isAllSelected) HubMetallicGold else HubMetallicGold.copy(alpha = 0.65f)
                                        ),
                                        modifier = Modifier.testTag("blood_all_donors_chip")
                                    ) {
                                        Text(
                                            text = if (isGu) "બધા ઉપલબ્ધ (${allAvailableDonors.size})"
                                            else "All (${allAvailableDonors.size})",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isAllSelected) Color.White else sectionHeadingColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                // Symmetrical 4x2 Blood Group Grid
                                ALL_EIGHT_BLOOD_GROUPS.chunked(4).forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { bg ->
                                            val active = selectedBloodGroup == bg
                                            val count = bloodCounts[bg] ?: 0
                                            val tileBg = when {
                                                active -> HubRoyalMaroon
                                                isDark -> Color(0xFF211417)
                                                else -> Color.White
                                            }
                                            val tileBorder = when {
                                                active -> HubMetallicGold
                                                count > 0 -> HubMetallicGold.copy(alpha = 0.72f)
                                                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { selectedBloodGroup = bg }
                                                    .testTag("blood_grid_tile_$bg"),
                                                color = tileBg,
                                                border = BorderStroke(if (active) 1.5.dp else 1.dp, tileBorder),
                                                shadowElevation = if (active) 3.dp else 0.5.dp,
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
                                                        color = when {
                                                            active -> Color.White
                                                            count > 0 -> sectionHeadingColor
                                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                    Text(
                                                        text = if (isGu) "$count દાતા" else "$count",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (count > 0 || active) FontWeight.SemiBold else FontWeight.Normal,
                                                        color = when {
                                                            active -> Color(0xFFFFF0C8)
                                                            count > 0 -> if (isDark) HubSoftGold else Color(0xFF8A5D12)
                                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!isAllSelected) {
                                    Text(
                                        text = if (isGu) "સુસંગત દાતા: ${compatibleGroups.joinToString(", ")}"
                                        else "Compatible donors: ${compatibleGroups.joinToString(", ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isDark) Color(0xFFF3DEC0) else Color(0xFF5D262F)
                                    )
                                }

                                Button(
                                    onClick = {
                                        val reqLabel = if (isAllSelected) {
                                            if (isGu) "બધા બ્લડ ગ્રુપ" else "Any Blood Group"
                                        } else {
                                            selectedBloodGroup
                                        }
                                        val appeal = if (isGu) {
                                            "🩸 ઇમરજન્સી બ્લડ અપીલ – બગલા પરિવાર 🩸\n" +
                                                "જરૂરી બ્લડ ગ્રુપ: $reqLabel\n" +
                                                "સુસંગત દાતા: ${compatibleGroups.joinToString(", ")}\n" +
                                                "કૃપા કરીને પરિવારના સભ્યો મદદ માટે તાત્કાલિક સંપર્ક કરો."
                                        } else {
                                            "🩸 URGENT BLOOD APPEAL – BAGLA PARIVAR 🩸\n" +
                                                "Required Blood Group: $reqLabel\n" +
                                                "Compatible Donors: ${compatibleGroups.joinToString(", ")}\n" +
                                                "Please reach out immediately if you can donate."
                                        }
                                        ContactAndExportHelpers.shareText(context, "Blood Appeal", appeal)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, HubMetallicGold.copy(alpha = 0.8f)),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HubRoyalMaroon,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("share_blood_appeal_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isGu) "તાત્કાલિક બ્લડ અપીલ શેર કરો" else "Broadcast Urgent Blood Appeal",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Exact Match or All Available Donors Heading in Royal Maroon (#4A0E17)
                    item {
                        Text(
                            text = if (isAllSelected) {
                                if (isGu) "બધા ઉપલબ્ધ બ્લડ દાતા • ${exactDonors.size}"
                                else "All Available Blood Donors • ${exactDonors.size}"
                            } else {
                                if (isGu) "સીધા મેચ દાતા ($selectedBloodGroup) • ${exactDonors.size}"
                                else "Exact Match Donors ($selectedBloodGroup) • ${exactDonors.size}"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                            color = sectionHeadingColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("blood_exact_match_heading")
                        )
                    }

                    if (exactDonors.isEmpty()) {
                        item {
                            BloodEmptyDonorCard(
                                selectedBloodGroup = selectedBloodGroup,
                                compatibleGroups = compatibleGroups,
                                isGu = isGu,
                                onRegisterBloodGroup = { showRegisterBloodDialog = true }
                            )
                        }
                    } else {
                        items(exactDonors, key = { "exact_${it.id}" }) { donor ->
                            DonorCard(
                                member = donor,
                                language = language,
                                onOpenMember = { onOpenMember(donor.id) }
                            )
                        }
                    }

                    if (!isAllSelected && compatibleOtherDonors.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isGu) {
                                    "સુસંગત દાતા (${compatibleGroups.joinToString(", ")}) • ${compatibleOtherDonors.size}"
                                } else {
                                    "Compatible Donors (${compatibleGroups.joinToString(", ")}) • ${compatibleOtherDonors.size}"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                color = sectionHeadingColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        items(compatibleOtherDonors, key = { "comp_${it.id}" }) { donor ->
                            DonorCard(
                                member = donor,
                                language = language,
                                onOpenMember = { onOpenMember(donor.id) }
                            )
                        }
                    }
                }
            }

            HubSection.SOS_CENTER -> {
                // 4-TYPE EMERGENCY SOS CENTER + FULL-WIDTH 2x2 HELPLINE GRID + CLEAN SOS HISTORY
                val sosCardContainer = if (isDark) Color(0xFF26181A) else Color(0xFFFFF6F6)
                val sosCardBorder = if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.55f) else Color(0xFFFAD2D2)
                val sosCardTitleColor = if (isDark) Color(0xFFFCA5A5) else Color(0xFF8E1B1B)
                val sosCardSubtitleColor = if (isDark) Color(0xFFE5C4C4) else Color(0xFF6B2D2D)

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Uniform 2x2 Emergency Action Grid Card
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sos_action_grid_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = sosCardContainer),
                            border = BorderStroke(1.dp, sosCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isGu) "તાત્કાલિક ઇમરજન્સી SOS (કન્ફર્મેશન સાથે)" else "Emergency SOS Alert (With Confirmation)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = uiFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.5.sp
                                    ),
                                    color = sosCardTitleColor
                                )
                                Text(
                                    text = if (isGu) "ખોટા એલર્ટથી બચવા દરેક SOS પહેલા કન્ફર્મેશન પૂછવામાં આવશે. તમે ગમે ત્યારે એલર્ટ રદ (Cancel) કરી શકો છો."
                                    else "Each SOS asks for confirmation to prevent accidental alerts and can be cancelled anytime.",
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = uiFontFamily,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp
                                    ),
                                    color = sosCardSubtitleColor
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val sosTypes = listOf(
                                    "BLOOD" to (if (isGu) "🩸 બ્લડ ઇમરજન્સી" else "🩸 Blood Emergency"),
                                    "MEDICAL" to (if (isGu) "🏥 મેડિકલ ઇમરજન્સી" else "🏥 Medical Emergency"),
                                    "ACCIDENT" to (if (isGu) "🚑 અકસ્માત ઇમરજન્સી" else "🚑 Accident Emergency"),
                                    "GENERAL" to (if (isGu) "🚨 સામાન્ય ઇમરજન્સી" else "🚨 General Emergency")
                                )
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    sosTypes.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { (code, label) ->
                                                Button(
                                                    onClick = { pendingSosType = code },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = EmergencyCrimson,
                                                        contentColor = Color.White
                                                    ),
                                                    shape = RoundedCornerShape(12.dp),
                                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                                    elevation = ButtonDefaults.buttonElevation(
                                                        defaultElevation = 1.dp,
                                                        pressedElevation = 0.dp
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(54.dp)
                                                        .testTag("sos_trigger_$code")
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontFamily = uiFontFamily,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.5.sp,
                                                        letterSpacing = 0.sp,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Full-Width Symmetrical 2x2 Emergency Helplines Grid (1-Tap Call Cards)
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sos_helplines_card"),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = cleanCardBg),
                            border = BorderStroke(1.dp, cleanCardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (isGu) "તાત્કાલિક હેલ્પલાઇન નંબરો (1-Tap Call)" else "Emergency Helplines (1-Tap Call)",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = uiFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val helplines = listOf(
                                    "108" to (if (isGu) "એમ્બ્યુલન્સ" else "Ambulance"),
                                    "112" to (if (isGu) "ઇમરજન્સી" else "Emergency"),
                                    "100" to (if (isGu) "પોલીસ" else "Police"),
                                    "101" to (if (isGu) "ફાયર" else "Fire")
                                )
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    helplines.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { (num, title) ->
                                                Surface(
                                                    onClick = { ContactAndExportHelpers.dialPhone(context, num) },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = cleanCardBg,
                                                    border = BorderStroke(1.dp, cleanCardBorder),
                                                    shadowElevation = 0.5.dp,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(46.dp)
                                                        .testTag("helpline_call_$num")
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Call,
                                                            contentDescription = if (isGu) "$num $title કૉલ કરો" else "Call $num $title",
                                                            tint = sosSageAccent,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(
                                                            text = buildAnnotatedString {
                                                                withStyle(
                                                                    SpanStyle(
                                                                        fontFamily = InterFontFamily,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 13.5.sp,
                                                                        color = sosSageAccent,
                                                                        fontFeatureSettings = "tnum"
                                                                    )
                                                                ) {
                                                                    append(num)
                                                                }
                                                                append(" ")
                                                                withStyle(
                                                                    SpanStyle(
                                                                        fontFamily = uiFontFamily,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        fontSize = 13.sp,
                                                                        color = MaterialTheme.colorScheme.onSurface
                                                                    )
                                                                ) {
                                                                    append(title)
                                                                }
                                                            },
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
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

                    // 3. Family Emergency Directory (Doctors / Medical / Police / Lawyers)
                    if (emergencyDoctors.isNotEmpty()) {
                        item {
                            Text(
                                text = if (isGu) "પરિવારના ડૉક્ટર્સ અને ઇમરજન્સી સહાયકો (${emergencyDoctors.size})"
                                else "Family Doctors & Emergency Contacts (${emergencyDoctors.size})",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = uiFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp
                                ),
                                color = sosSageAccent
                            )
                        }
                        items(emergencyDoctors, key = { "ed_${it.id}" }) { doc ->
                            DonorCard(
                                member = doc,
                                language = language,
                                onOpenMember = { onOpenMember(doc.id) }
                            )
                        }
                    }

                    // 4. Clean SOS History Container & Records
                    item {
                        Text(
                            text = if (isGu) "SOS ઇતિહાસ (${sosHistory.size})" else "SOS Alert History (${sosHistory.size})",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = uiFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.5.sp
                            ),
                            color = sosSageAccent,
                            modifier = Modifier.testTag("sos_history_heading")
                        )
                    }
                    if (sosHistory.isEmpty()) {
                        item {
                            EmptyHintCard(
                                text = if (isGu) "કોઈ સક્રિય કે ભૂતકાળનું SOS એલર્ટ નથી." else "No active or past SOS alerts recorded.",
                                isGu = isGu
                            )
                        }
                    } else {
                        items(sosHistory, key = { it.id }) { alert ->
                            val isActiveAlert = alert.status == "ACTIVE"
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sos_history_card_${alert.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = cleanCardBg),
                                border = BorderStroke(
                                    width = if (isActiveAlert) 1.2.dp else 1.dp,
                                    color = if (isActiveAlert) EmergencyCrimson.copy(alpha = 0.55f) else cleanCardBorder
                                ),
                                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "🚨 ${alert.displayTitle(language)}",
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontFamily = uiFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = if (isActiveAlert) EmergencyCrimson else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = alert.status,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = InterFontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = if (isActiveAlert) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (alert.location.isNotBlank()) {
                                        Text(
                                            text = "📍 ${alert.location}",
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = uiFontFamily),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (alert.details.isNotBlank()) {
                                        Text(
                                            text = alert.details,
                                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = uiFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (isActiveAlert) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { onSaveSosRecord(alert.copy(status = "CANCELLED")) {} },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, cleanCardBorder),
                                                modifier = Modifier.weight(1f).height(42.dp)
                                            ) {
                                                Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (isGu) "એલર્ટ રદ કરો" else "Cancel SOS",
                                                    fontFamily = uiFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    ContactAndExportHelpers.shareText(
                                                        context,
                                                        "Emergency SOS",
                                                        "🚨 BAGLA PARIVAR SOS (${alert.category})\n${alert.title}\nLocation: ${alert.location}\n${alert.details}"
                                                    )
                                                },
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RoyalSageGreen,
                                                    contentColor = Color.White
                                                ),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f).height(42.dp)
                                            ) {
                                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    text = if (isGu) "ફરી શેર" else "Reshare",
                                                    fontFamily = uiFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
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

            HubSection.ANALYTICS -> {
                FamilyCensusAndBookTab(
                    language = language,
                    members = members,
                    familyProfiles = familyProfiles,
                    communityRecords = allCommunityRecords.ifEmpty { sosHistory },
                    onOpenMember = onOpenMember
                )
            }
        }
    }

    // Quick "➕ તમારું બ્લડ ગ્રુપ નોંધો" Registration Dialog
    if (showRegisterBloodDialog) {
        RegisterBloodGroupDialog(
            language = language,
            members = members,
            presetBloodGroup = if (isAllSelected) "O+" else selectedBloodGroup,
            currentUserName = currentUserName,
            currentUserEmail = currentUserEmail,
            onDismiss = { showRegisterBloodDialog = false },
            onSaveMember = { updated ->
                showRegisterBloodDialog = false
                onSaveMember(updated) {
                    selectedBloodGroup = updated.bloodGroup
                }
            },
            onAddNewMember = {
                showRegisterBloodDialog = false
                onAddNewMember()
            }
        )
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
                            eventDate = ContactAndExportHelpers.todayIsoDate(),
                            status = "ACTIVE",
                            consentGiven = consentShareLocation
                        )
                        onSaveSosRecord(record) {
                            val msg = buildString {
                                if (isGu) {
                                    appendLine("🚨 ઇમરજન્સી SOS એલર્ટ – બગલા પરિવાર 🚨")
                                    appendLine("પ્રકાર: $guTitle ($code)")
                                    if (loc.isNotBlank()) appendLine("📍 સ્થળ: $loc")
                                    if (sosDetailsNote.isNotBlank()) appendLine("ℹ️ વિગત: ${sosDetailsNote.trim()}")
                                    appendLine("કૃપા કરીને તાત્કાલિક મદદ માટે સંપર્ક કરો.")
                                } else {
                                    appendLine("🚨 Emergency SOS Alert – Bagla Parivar 🚨")
                                    appendLine("Type: $title ($code)")
                                    if (loc.isNotBlank()) appendLine("📍 Location: $loc")
                                    if (sosDetailsNote.isNotBlank()) appendLine("ℹ️ Details: ${sosDetailsNote.trim()}")
                                    appendLine("Please reach out immediately for help.")
                                }
                            }
                            ContactAndExportHelpers.shareText(
                                context,
                                if (isGu) "ઇમરજન્સી SOS" else "Emergency SOS",
                                msg
                            )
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
private fun BloodEmptyDonorCard(
    selectedBloodGroup: String,
    compatibleGroups: List<String>,
    isGu: Boolean,
    onRegisterBloodGroup: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val cardBg = if (isDark) Color(0xFF26181B) else HubWarmCreamBlush
    val textColor = if (isDark) Color(0xFFF3E2C7) else Color(0xFF3E181F)
    val isAll = selectedBloodGroup == FILTER_ALL_DONORS

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("blood_empty_donor_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.1.dp, HubMetallicGold.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isAll) {
                    if (isGu) "હજી સુધી કોઈ સભ્યનું બ્લડ ગ્રુપ નોંધાયેલ નથી."
                    else "No member blood groups have been registered yet."
                } else {
                    if (isGu) "$selectedBloodGroup બ્લડ ગ્રુપ ધરાવતા કોઈ સભ્ય હજી નોંધાયેલ નથી."
                    else "No family members with $selectedBloodGroup recorded yet."
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = textColor,
                textAlign = TextAlign.Center
            )
            if (!isAll && compatibleGroups.isNotEmpty()) {
                Text(
                    text = if (isGu) "સુસંગત દાતા: ${compatibleGroups.joinToString(", ")}"
                    else "Compatible donors: ${compatibleGroups.joinToString(", ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDark) HubSoftGold else HubRoyalMaroon,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
            Surface(
                onClick = onRegisterBloodGroup,
                shape = RoundedCornerShape(50),
                color = HubRoyalMaroon,
                border = BorderStroke(1.2.dp, HubMetallicGold),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .height(44.dp)
                    .testTag("blood_register_cta_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 18.dp)
                ) {
                    Text(
                        text = if (isGu) "➕ તમારું બ્લડ ગ્રુપ નોંધો" else "➕ Register Your Blood Group",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun DonorCard(
    member: FamilyMember,
    language: AppLanguage,
    onOpenMember: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val callNum = member.phone.ifBlank { member.whatsappNumber }
    val waNum = member.whatsappNumber.ifBlank { member.phone }
    val donorLoc = member.primaryLocation()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenMember)
            .testTag("donor_card_${member.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, HubMetallicGold.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular Royal Maroon Blood-Group Badge
                Surface(
                    color = HubRoyalMaroon,
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, HubMetallicGold),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = member.bloodGroup.takeIf { it != "UNKNOWN" && it.isNotBlank() } ?: "DR",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = member.displayName(language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (donorLoc.isNotBlank()) {
                        Text(
                            text = "📍 $donorLoc" + if (member.branchName.isNotBlank()) " • ${member.branchName}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (member.branchName.isNotBlank()) {
                        Text(
                            text = member.branchName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (member.lastDonatedDate.isNotBlank()) {
                        Text(
                            text = if (isGu) "છેલ્લું રક્તદાન: ${member.lastDonatedDate}"
                            else "Last donated: ${member.lastDonatedDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) HubSoftGold else HubRoyalMaroon,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // One-Tap "📞 કૉલ" (Maroon) & "💬 WhatsApp" (Green) Action Buttons
            if (callNum.isNotBlank() || waNum.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (callNum.isNotBlank()) {
                        Button(
                            onClick = { ContactAndExportHelpers.dialPhone(context, callNum) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HubRoyalMaroon,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("donor_call_${member.id}")
                        ) {
                            Text(
                                text = if (isGu) "📞 કૉલ" else "📞 Call",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                    if (waNum.isNotBlank()) {
                        Button(
                            onClick = {
                                ContactAndExportHelpers.openWhatsApp(
                                    context,
                                    waNum,
                                    if (isGu) "🩸 જય શ્રી કૃષ્ણ! બગલા પરિવાર એપમાંથી બ્લડ/ઇમરજન્સી મદદ માટે સંપર્ક."
                                    else "🩸 Jay Shree Krishna! Urgent blood/emergency inquiry via Bagla Parivar app."
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = HubWhatsAppGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("donor_whatsapp_${member.id}")
                        ) {
                            Text(
                                text = "💬 WhatsApp",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubSegmentedTabButton(
    selected: Boolean,
    label: String,
    isGu: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val containerColor = when {
        selected -> RoyalSageGreen
        isDark -> HomeCardDarkSurface
        else -> HomeCardWhite
    }
    val contentColor = when {
        selected -> Color.White
        isDark -> Color(0xFFE5EAE7)
        else -> Color(0xFF1F2937)
    }
    val borderColor = when {
        selected -> if (isDark) RoyalSageGreenDarkAccent.copy(alpha = 0.65f) else RoyalSageGreen
        isDark -> Color.White.copy(alpha = 0.14f)
        else -> HomeCardBorder
    }

    Surface(
        onClick = onClick,
        modifier = modifier.height(42.dp),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (selected) 1.5.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = contentColor,
                fontFamily = if (isGu) NotoSansGujaratiFamily else InterFontFamily,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                letterSpacing = 0.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RegisterBloodGroupDialog(
    language: AppLanguage,
    members: List<FamilyMember>,
    presetBloodGroup: String,
    currentUserName: String,
    currentUserEmail: String?,
    onDismiss: () -> Unit,
    onSaveMember: (FamilyMember) -> Unit,
    onAddNewMember: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val livingMembers = remember(members) { members.filter { !it.isDeceased } }
    val defaultMember = remember(livingMembers, currentUserName, currentUserEmail) {
        val cleanEmail = currentUserEmail?.trim().orEmpty()
        val cleanName = currentUserName.trim()
        livingMembers.firstOrNull { m ->
            (cleanEmail.isNotBlank() && m.email.equals(cleanEmail, ignoreCase = true)) ||
                (cleanName.isNotBlank() && (
                    m.fullName.equals(cleanName, ignoreCase = true) ||
                        m.gujaratiName.equals(cleanName, ignoreCase = true)
                    ))
        } ?: livingMembers.firstOrNull()
    }

    var selectedMember by remember(defaultMember) { mutableStateOf(defaultMember) }
    var memberMenuExpanded by remember { mutableStateOf(false) }
    var chosenGroup by remember(presetBloodGroup) { mutableStateOf(presetBloodGroup) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "🩸 તમારું બ્લડ ગ્રુપ નોંધો" else "🩸 Register Your Blood Group",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (livingMembers.isEmpty()) {
                Text(
                    text = if (isGu) "પહેલા સભ્યની નોંધણી કરો અને તેમાં તમારું બ્લડ ગ્રુપ ઉમેરો."
                    else "Please add a member profile first to register a blood group."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = memberMenuExpanded,
                        onExpandedChange = { memberMenuExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedMember?.displayName(language).orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (isGu) "સભ્ય પસંદ કરો" else "Select Member") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberMenuExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                        )
                        ExposedDropdownMenu(
                            expanded = memberMenuExpanded,
                            onDismissRequest = { memberMenuExpanded = false }
                        ) {
                            livingMembers.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m.displayName(language)) },
                                    onClick = {
                                        selectedMember = m
                                        memberMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isGu) "બ્લડ ગ્રુપ પસંદ કરો:" else "Select Blood Group:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    ALL_EIGHT_BLOOD_GROUPS.chunked(4).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { bg ->
                                val active = chosenGroup == bg
                                Surface(
                                    onClick = { chosenGroup = bg },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) HubRoyalMaroon else MaterialTheme.colorScheme.surfaceVariant,
                                    border = if (active) BorderStroke(1.2.dp, HubMetallicGold) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = bg,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (livingMembers.isEmpty()) {
                Button(
                    onClick = onAddNewMember,
                    colors = ButtonDefaults.buttonColors(containerColor = HubRoyalMaroon)
                ) {
                    Text(if (isGu) "નવો સભ્ય ઉમેરો" else "Add New Member")
                }
            } else {
                Button(
                    onClick = {
                        selectedMember?.let { m ->
                            onSaveMember(m.copy(bloodGroup = chosenGroup))
                        }
                    },
                    enabled = selectedMember != null,
                    colors = ButtonDefaults.buttonColors(containerColor = HubRoyalMaroon)
                ) {
                    Text(if (isGu) "સેવ કરો" else "Save")
                }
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
private fun EmptyHintCard(
    text: String,
    isGu: Boolean = true
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sos_empty_history_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) HomeCardDarkSurface else HomeCardWhite
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isDark) Color.White.copy(alpha = 0.12f) else HomeCardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(
                fontFamily = if (isGu) NotoSansGujaratiFamily else InterFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

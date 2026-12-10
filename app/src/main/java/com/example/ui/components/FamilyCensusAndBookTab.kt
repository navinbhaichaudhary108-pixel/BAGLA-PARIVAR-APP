package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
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
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyBookMetadata
import com.example.domain.FamilyBookPdfGenerator
import com.example.domain.FamilyInsightsHelper
import com.example.ui.theme.HeritageTeal
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import java.util.Locale

private val CENSUS_BLOOD_GROUPS = listOf("O+", "O-", "A+", "A-", "B+", "B-", "AB+", "AB-")

data class CensusBucket(
    val label: String,
    val members: List<FamilyMember>,
    val showLocationPin: Boolean = false
)

/**
 * Comprehensive Family Census, Health & Printable PDF Book Tab:
 * - Data Completeness Tracker card + clickable "અધૂરી વિગત ધરાવતા સભ્યો" modal
 * - Crisp white-on-maroon PDF Book export button with Branch/Village Filter Modal
 * - Quick "📋 બધા નંબર કોપી કરો", "Excel / CSV", and "ટેક્સ્ટ રિપોર્ટ" buttons
 * - 6 Interactive Drill-Down Bar Charts (Branch, Generation, City/Village, Age Groups, Gender, Blood Group)
 *   where tapping ANY bar/row opens a clean member list modal!
 */
@Composable
fun FamilyCensusAndBookTab(
    language: AppLanguage,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    communityRecords: List<CommunityRecord>,
    onOpenMember: (String) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var exportStatus by remember { mutableStateOf<String?>(null) }
    var showPdfFilterDialog by remember { mutableStateOf(false) }
    var showIncompleteModal by remember { mutableStateOf(false) }
    var drillDownModal by remember { mutableStateOf<Pair<String, List<FamilyMember>>?>(null) }

    // --- 1. Profile Completeness Metrics ---
    val totalCount = members.size
    val phoneFilled = remember(members) { members.count { it.phone.isNotBlank() || it.whatsappNumber.isNotBlank() } }
    val bloodFilled = remember(members) {
        members.count { it.bloodGroup.isNotBlank() && !it.bloodGroup.equals("UNKNOWN", ignoreCase = true) }
    }
    val photoFilled = remember(members) { members.count { it.profilePhotoUri.isNotBlank() } }
    val dobFilled = remember(members) { members.count { it.birthDate.isNotBlank() } }
    val overallPercent = remember(totalCount, phoneFilled, bloodFilled, photoFilled, dobFilled) {
        if (totalCount == 0) 0 else ((phoneFilled + bloodFilled + photoFilled + dobFilled) * 100) / (totalCount * 4)
    }
    val incompleteMembers = remember(members) {
        members.filter { m ->
            (m.phone.isBlank() && m.whatsappNumber.isBlank()) ||
                m.bloodGroup.isBlank() || m.bloodGroup.equals("UNKNOWN", ignoreCase = true) ||
                m.profilePhotoUri.isBlank() ||
                m.birthDate.isBlank()
        }
    }

    // --- 2. 6 Interactive Census Distributions ---
    val branchBuckets = remember(members, isGu) {
        members.groupBy { it.branchName.ifBlank { if (isGu) "મુખ્ય શાખા" else "Main Branch" } }
            .entries
            .sortedByDescending { it.value.size }
            .map { CensusBucket(it.key, it.value) }
    }

    val generationBuckets = remember(members, isGu) {
        members.groupBy { it.generation.coerceAtLeast(1) }
            .toSortedMap()
            .entries
            .map { (gen, list) ->
                CensusBucket(if (isGu) "પેઢી $gen" else "Generation $gen", list)
            }
    }

    val villageBuckets = remember(members) {
        members.filter { it.primaryLocation().isNotBlank() }
            .groupBy { it.primaryLocation().trim() }
            .entries
            .sortedByDescending { it.value.size }
            .take(8)
            .map { CensusBucket(it.key, it.value, showLocationPin = true) }
    }

    val ageBuckets = remember(members, isGu) {
        val children = mutableListOf<FamilyMember>()
        val youth = mutableListOf<FamilyMember>()
        val middle = mutableListOf<FamilyMember>()
        val elders = mutableListOf<FamilyMember>()
        val unknown = mutableListOf<FamilyMember>()
        members.forEach { m ->
            val age = FamilyInsightsHelper.calculateAge(m.birthDate, m.deathDate)
            when {
                age == null -> unknown.add(m)
                age <= 18 -> children.add(m)
                age <= 40 -> youth.add(m)
                age <= 60 -> middle.add(m)
                else -> elders.add(m)
            }
        }
        buildList {
            add(CensusBucket(if (isGu) "બાળકો (૦–૧૮ વર્ષ)" else "Children (0–18)", children))
            add(CensusBucket(if (isGu) "યુવાનો (૧૯–૪૦ વર્ષ)" else "Youth (19–40)", youth))
            add(CensusBucket(if (isGu) "મધ્યમ વય (૪૧–૬૦ વર્ષ)" else "Middle Age (41–60)", middle))
            add(CensusBucket(if (isGu) "વડીલો (૬૦+ વર્ષ)" else "Elders (60+)", elders))
            if (unknown.isNotEmpty()) {
                add(CensusBucket(if (isGu) "જન્મ તારીખ બાકી" else "Age Not Recorded", unknown))
            }
        }
    }

    val genderBuckets = remember(members, isGu) {
        val male = members.filter { it.gender.equals("MALE", ignoreCase = true) }
        val female = members.filter { it.gender.equals("FEMALE", ignoreCase = true) }
        val other = members.filterNot {
            it.gender.equals("MALE", ignoreCase = true) || it.gender.equals("FEMALE", ignoreCase = true)
        }
        buildList {
            add(CensusBucket(if (isGu) "પુરુષ સભ્યો" else "Male Members", male))
            add(CensusBucket(if (isGu) "મહિલા સભ્યો" else "Female Members", female))
            if (other.isNotEmpty()) {
                add(CensusBucket(if (isGu) "અન્ય / અજ્ઞાત" else "Other / Unspecified", other))
            }
        }
    }

    val bloodBuckets = remember(members) {
        CENSUS_BLOOD_GROUPS.map { bg ->
            CensusBucket(
                label = "🩸 $bg",
                members = members.filter { !it.isDeceased && it.bloodGroup.equals(bg, ignoreCase = true) }
            )
        }.filter { it.members.isNotEmpty() }
    }

    // Derive Kuldevi & Ancestral Village metadata for the PDF Cover Page
    val defaultKuldevi = remember(communityRecords) {
        communityRecords.firstOrNull {
            it.moduleType == "HERITAGE_STORY" &&
                (it.category.contains("કુળદેવી") || it.category.equals("Kuldevi", ignoreCase = true))
        }?.displayTitle(language).orEmpty()
    }
    val defaultAncestralVillage = remember(familyProfiles, communityRecords, members) {
        familyProfiles.firstOrNull { it.mainVillage.isNotBlank() }?.mainVillage
            ?: communityRecords.firstOrNull {
                it.moduleType == "HERITAGE_STORY" &&
                    (it.category.contains("મૂળ ગામ") || it.category.equals("Ancestral Village", ignoreCase = true))
            }?.displayTitle(language)
            ?: members.map { it.village.trim() }.filter { it.isNotBlank() }
                .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
            ?: ""
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Data Completeness Progress Card ("પરિવાર ડેટા પૂર્ણતા")
        item(key = "completeness_card") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, SaffronGold.copy(alpha = 0.45f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.FactCheck, contentDescription = null, tint = RoyalMaroon)
                            Text(
                                text = if (isGu) "પરિવાર ડેટા પૂર્ણતા" else "Family Data Completeness",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (overallPercent >= 75) Color(0xFFDCFCE7) else SaffronGold.copy(alpha = 0.25f)
                        ) {
                            Text(
                                text = "$overallPercent%",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (overallPercent >= 75) Color(0xFF15803D) else RoyalMaroon,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (overallPercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = if (overallPercent >= 75) Color(0xFF15803D) else RoyalMaroon,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompletenessMiniPill(
                            label = if (isGu) "📞 ફોન" else "📞 Phone",
                            filled = phoneFilled,
                            total = totalCount,
                            modifier = Modifier.weight(1f)
                        )
                        CompletenessMiniPill(
                            label = if (isGu) "🩸 બ્લડ" else "🩸 Blood",
                            filled = bloodFilled,
                            total = totalCount,
                            modifier = Modifier.weight(1f)
                        )
                        CompletenessMiniPill(
                            label = if (isGu) "📷 ફોટો" else "📷 Photo",
                            filled = photoFilled,
                            total = totalCount,
                            modifier = Modifier.weight(1f)
                        )
                        CompletenessMiniPill(
                            label = if (isGu) "🎂 DOB" else "🎂 DOB",
                            filled = dobFilled,
                            total = totalCount,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (incompleteMembers.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showIncompleteModal = true },
                            border = BorderStroke(1.dp, RoyalMaroon.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("incomplete_members_button")
                        ) {
                            Icon(
                                Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = Color(0xFFB45309),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "અધૂરી વિગત ધરાવતા સભ્યો (${incompleteMembers.size})"
                                else "Members Needing Updates (${incompleteMembers.size})",
                                color = RoyalMaroon,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2. Primary PDF Book Button (Crisp White on Maroon!) + Copy Numbers / CSV / Text Report
        item(key = "export_actions_card") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { showPdfFilterDialog = true },
                    enabled = members.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("export_family_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalMaroon,
                        contentColor = Color.White,
                        disabledContainerColor = RoyalMaroon.copy(alpha = 0.4f),
                        disabledContentColor = Color.White.copy(alpha = 0.8f)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "સંપૂર્ણ પરિવાર બુક (PDF) ડાઉનલોડ / શેર" else "Export Family Directory Book (PDF)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Quick Copy All Mobile Numbers Button
                OutlinedButton(
                    onClick = {
                        val phones = members
                            .filter { !it.isDeceased }
                            .mapNotNull { m ->
                                val raw = m.phone.ifBlank { m.whatsappNumber }.trim()
                                if (raw.filter { it.isDigit() }.length >= 10) {
                                    "${m.displayName(language)}: $raw"
                                } else null
                            }
                            .distinct()
                        if (phones.isEmpty()) {
                            exportStatus = if (isGu) "કોઈ મોબાઈલ નંબર ઉપલબ્ધ નથી." else "No mobile numbers available."
                        } else {
                            val clipText = phones.joinToString("\n")
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Bagla Parivar Contacts", clipText))
                            val msg = if (isGu) "${phones.size} મોબાઈલ નંબર ક્લિપબોર્ડમાં કોપી થયા!"
                            else "Copied ${phones.size} mobile numbers!"
                            exportStatus = msg
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = members.isNotEmpty(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("copy_all_numbers_button")
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = RoyalMaroon, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "📋 બધા નંબર કોપી કરો" else "📋 Copy All Mobile Numbers",
                        color = RoyalMaroon,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val csv = ContactAndExportHelpers.buildFamilyDirectoryCsv(members)
                            ContactAndExportHelpers.shareText(context, "Bagla Parivar CSV", csv)
                            exportStatus = if (isGu) "Excel / CSV ફાઇલ શેર કરવા તૈયાર છે." else "Excel / CSV ready to share."
                        },
                        enabled = members.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_family_csv_button")
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Excel / CSV")
                    }
                    OutlinedButton(
                        onClick = {
                            val report = FamilyInsightsHelper.buildDirectoryExportReport(members, language)
                            ContactAndExportHelpers.shareText(context, "Bagla Parivar Report", report)
                        },
                        enabled = members.isNotEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_family_report_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "ટેક્સ્ટ રિપોર્ટ" else "Text Report")
                    }
                }

                if (exportStatus != null) {
                    Text(
                        text = exportStatus.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF15803D)
                    )
                }
            }
        }

        // 3. All 6 Interactive Drill-Down Charts
        item(key = "chart_branch") {
            InteractiveDistributionCard(
                title = if (isGu) "શાખા પ્રમાણે સભ્યો" else "Members by Branch",
                subtitle = if (isGu) "કોઈપણ પટ્ટી પર ટૅપ કરી સભ્યોની યાદી જુઓ" else "Tap any bar to view members",
                buckets = branchBuckets,
                barColor = RoyalMaroon,
                emptyText = if (isGu) "હજી કોઈ શાખા ડેટા નથી." else "No branch data yet.",
                onSelectBucket = { b -> drillDownModal = b.label to b.members }
            )
        }

        item(key = "chart_generation") {
            InteractiveDistributionCard(
                title = if (isGu) "પેઢી પ્રમાણે વંશાવળી" else "Members by Generation",
                subtitle = if (isGu) "પેઢી પ્રમાણે સભ્યો જોવા ટૅપ કરો" else "Tap any generation to inspect",
                buckets = generationBuckets,
                barColor = SaffronGold,
                emptyText = if (isGu) "હજી કોઈ પેઢી ડેટા નથી." else "No generation data yet.",
                onSelectBucket = { b -> drillDownModal = b.label to b.members }
            )
        }

        item(key = "chart_village") {
            InteractiveDistributionCard(
                title = if (isGu) "શહેર / ગામ પ્રમાણે પરિવાર" else "Members by City / Village",
                subtitle = if (isGu) "ગામ / શહેરના સભ્યો જોવા ટૅપ કરો" else "Tap a village/city to view members",
                buckets = villageBuckets,
                barColor = HeritageTeal,
                emptyText = if (isGu) "સભ્યોના ગામ/શહેરની વિગત ઉમેરો." else "Add villages/cities to member profiles.",
                onSelectBucket = { b -> drillDownModal = b.label to b.members }
            )
        }

        item(key = "chart_age") {
            InteractiveDistributionCard(
                title = if (isGu) "ઉંમર પ્રમાણે વર્ગીકરણ" else "Age Group Breakdown",
                subtitle = if (isGu) "બાળકો, યુવાનો, મધ્યમ વય અને વડીલો જોવા ટૅપ કરો" else "Tap an age group to view members",
                buckets = ageBuckets,
                barColor = Color(0xFF2563EB),
                emptyText = if (isGu) "જન્મ તારીખ ઉમેરીને ઉંમર વિભાજન જુઓ." else "Add birth dates to see age groups.",
                onSelectBucket = { b -> drillDownModal = b.label to b.members }
            )
        }

        item(key = "chart_gender") {
            InteractiveDistributionCard(
                title = if (isGu) "પુરુષ અને મહિલા સભ્યો" else "Gender Breakdown",
                subtitle = if (isGu) "સભ્યોની યાદી જોવા ટૅપ કરો" else "Tap to view member list",
                buckets = genderBuckets,
                barColor = Color(0xFF9333EA),
                emptyText = if (isGu) "હજી કોઈ સભ્ય ડેટા નથી." else "No gender data yet.",
                onSelectBucket = { b -> drillDownModal = b.label to b.members }
            )
        }

        item(key = "chart_blood") {
            InteractiveDistributionCard(
                title = if (isGu) "બ્લડ ગ્રુપ પ્રમાણે દાતા" else "Donors by Blood Group",
                subtitle = if (isGu) "બ્લડ ગ્રુપ પ્રમાણે દાતાઓની યાદી જોવા ટૅપ કરો" else "Tap any blood group to view donors",
                buckets = bloodBuckets,
                barColor = Color(0xFFDC2626),
                emptyText = if (isGu) "સભ્યોના બ્લડ ગ્રુપ ઉમેરીને દાતા આંકડા જુઓ." else "Add blood groups to see donor counts.",
                onSelectBucket = { b -> drillDownModal = b.label to b.members }
            )
        }
    }

    // --- Modal 1: PDF Directory Book Filter & Export Dialog ---
    if (showPdfFilterDialog) {
        PdfBookFilterExportDialog(
            language = language,
            members = members,
            kuldeviName = defaultKuldevi,
            ancestralVillage = defaultAncestralVillage,
            onDismiss = { showPdfFilterDialog = false },
            onExport = { filteredMembers, scopeLabel, preferWhatsApp ->
                showPdfFilterDialog = false
                val res = FamilyBookPdfGenerator.exportRichFamilyBookPdf(
                    context = context,
                    members = filteredMembers,
                    allMembersForRelatives = members,
                    metadata = FamilyBookMetadata(
                        kuldeviName = defaultKuldevi,
                        ancestralVillage = defaultAncestralVillage,
                        filterLabel = scopeLabel
                    ),
                    language = language,
                    preferWhatsApp = preferWhatsApp
                )
                exportStatus = if (res.isSuccess) {
                    if (isGu) "સંપૂર્ણ ગુજરાતી PDF પરિવાર બુક તૈયાર થઈ ગઈ (${filteredMembers.size} સભ્યો)!"
                    else "Printable Family Directory PDF ready (${filteredMembers.size} members)!"
                } else {
                    if (isGu) "PDF બનાવવામાં ભૂલ આવી." else "PDF export failed."
                }
            }
        )
    }

    // --- Modal 2: Incomplete Profiles Member List ---
    if (showIncompleteModal) {
        IncompleteProfilesModal(
            language = language,
            members = incompleteMembers,
            onOpenMember = { id ->
                showIncompleteModal = false
                onOpenMember(id)
            },
            onDismiss = { showIncompleteModal = false }
        )
    }

    // --- Modal 3: Interactive Chart Drill-Down Member List ---
    drillDownModal?.let { (categoryTitle, list) ->
        CensusDrillDownMemberModal(
            title = categoryTitle,
            members = list,
            language = language,
            onOpenMember = { id ->
                drillDownModal = null
                onOpenMember(id)
            },
            onDismiss = { drillDownModal = null }
        )
    }
}

@Composable
private fun CompletenessMiniPill(
    label: String,
    filled: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "$filled/$total",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun InteractiveDistributionCard(
    title: String,
    subtitle: String,
    buckets: List<CensusBucket>,
    barColor: Color,
    emptyText: String,
    onSelectBucket: (CensusBucket) -> Unit
) {
    val maxVal = (buckets.maxOfOrNull { it.members.size } ?: 1).coerceAtLeast(1)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (buckets.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                buckets.forEach { bucket ->
                    val count = bucket.members.size
                    val fraction = (count.toFloat() / maxVal.toFloat()).coerceIn(0.05f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = count > 0) { onSelectBucket(bucket) }
                            .padding(vertical = 5.dp, horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (bucket.showLocationPin) {
                                    MapPinIcon(size = 14.dp, tint = LocationPinAccentColor)
                                }
                                Text(
                                    text = bucket.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = barColor
                                )
                                if (count > 0) {
                                    Icon(
                                        Icons.Filled.ChevronRight,
                                        contentDescription = "View Members",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(11.dp)
                        ) {
                            drawRoundRect(
                                color = barColor.copy(alpha = 0.14f),
                                cornerRadius = CornerRadius(12f, 12f),
                                size = size
                            )
                            if (count > 0) {
                                drawRoundRect(
                                    color = barColor,
                                    cornerRadius = CornerRadius(12f, 12f),
                                    size = Size(size.width * fraction, size.height)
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
private fun PdfBookFilterExportDialog(
    language: AppLanguage,
    members: List<FamilyMember>,
    kuldeviName: String,
    ancestralVillage: String,
    onDismiss: () -> Unit,
    onExport: (List<FamilyMember>, String, Boolean) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val branches = remember(members) {
        members.map { it.branchName.ifBlank { if (isGu) "મુખ્ય શાખા" else "Main Branch" } }.distinct().sorted()
    }
    val villages = remember(members) {
        members.map { it.primaryLocation().trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }

    var selectedBranch by remember { mutableStateOf<String?>(null) }
    var selectedVillage by remember { mutableStateOf<String?>(null) }

    val filtered = remember(members, selectedBranch, selectedVillage, isGu) {
        members.filter { m ->
            val bName = m.branchName.ifBlank { if (isGu) "મુખ્ય શાખા" else "Main Branch" }
            val vName = m.primaryLocation().trim()
            (selectedBranch == null || bName == selectedBranch) &&
                (selectedVillage == null || vName.equals(selectedVillage, ignoreCase = true))
        }
    }

    val scopeLabel = remember(selectedBranch, selectedVillage, isGu) {
        buildList {
            selectedBranch?.let { add("${if (isGu) "શાખા" else "Branch"}: $it") }
            selectedVillage?.let { add("${if (isGu) "ગામ/શહેર" else "Village"}: $it") }
        }.joinToString(" • ").ifBlank { if (isGu) "સમગ્ર બગલા પરિવાર" else "All Bagla Parivar" }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.FilterList, contentDescription = null, tint = RoyalMaroon)
                Text(
                    text = if (isGu) "પરિવાર PDF બુક ફિલ્ટર" else "Filter PDF Directory Book",
                    fontWeight = FontWeight.Bold,
                    color = RoyalMaroon
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SaffronGold.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isGu) "📖 બુકમાં સામેલ વિભાગો:" else "📖 Book Includes:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = RoyalMaroon
                        )
                        Text(
                            text = if (isGu) {
                                "• રોયલ કવર પેજ (${kuldeviName.ifBlank { "કુળદેવી" }}, ${ancestralVillage.ifBlank { "મૂળ ગામ" }})\n• શાખા અને પેઢી પ્રમાણે સભ્ય યાદી\n• પાછળના પૃષ્ઠે ઇમરજન્સી બ્લડ ડોનર ડિરેક્ટરી"
                            } else {
                                "• Royal Cover Page (Kuldevi, Village, Date)\n• Branch & Generation-wise Member Directory\n• Back-page Emergency Blood Donor Directory"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // Branch filter chips
                Text(
                    text = if (isGu) "શાખા પ્રમાણે ફિલ્ટર:" else "Filter by Branch:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChip(
                            selected = selectedBranch == null,
                            onClick = { selectedBranch = null },
                            label = { Text(if (isGu) "બધી શાખાઓ" else "All Branches") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalMaroon,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(branches) { b ->
                        FilterChip(
                            selected = selectedBranch == b,
                            onClick = { selectedBranch = if (selectedBranch == b) null else b },
                            label = { Text(b) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalMaroon,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Village filter chips
                if (villages.isNotEmpty()) {
                    Text(
                        text = if (isGu) "ગામ / શહેર પ્રમાણે ફિલ્ટર:" else "Filter by Village / City:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedVillage == null,
                                onClick = { selectedVillage = null },
                                label = { Text(if (isGu) "બધા ગામ" else "All Villages") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HeritageTeal,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                        items(villages) { v ->
                            FilterChip(
                                selected = selectedVillage == v,
                                onClick = { selectedVillage = if (selectedVillage == v) null else v },
                                label = { Text(v) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HeritageTeal,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                Text(
                    text = if (isGu) "પસંદ કરેલ સભ્યો: ${filtered.size} ($scopeLabel)"
                    else "Selected Members: ${filtered.size} ($scopeLabel)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = RoyalMaroon
                )
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onExport(filtered, scopeLabel, true) },
                    enabled = filtered.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1B8A4B),
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("pdf_share_whatsapp_btn")
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onExport(filtered, scopeLabel, false) },
                    enabled = filtered.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalMaroon,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("pdf_confirm_export_btn")
                ) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "PDF બુક" else "Export PDF", color = Color.White, fontWeight = FontWeight.Bold)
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
private fun IncompleteProfilesModal(
    language: AppLanguage,
    members: List<FamilyMember>,
    onOpenMember: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "અધૂરી વિગત ધરાવતા સભ્યો (${members.size})" else "Incomplete Profiles (${members.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = RoyalMaroon
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(members, key = { it.id }) { m ->
                    val missing = buildList {
                        if (m.phone.isBlank() && m.whatsappNumber.isBlank()) add(if (isGu) "ફોન" else "Phone")
                        if (m.bloodGroup.isBlank() || m.bloodGroup.equals("UNKNOWN", ignoreCase = true)) add(if (isGu) "બ્લડ ગ્રુપ" else "Blood")
                        if (m.profilePhotoUri.isBlank()) add(if (isGu) "ફોટો" else "Photo")
                        if (m.birthDate.isBlank()) add(if (isGu) "DOB" else "DOB")
                    }
                    Surface(
                        onClick = { onOpenMember(m.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = m.displayName(language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${if (isGu) "બાકી વિગત" else "Missing"}: ${missing.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFB45309),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Edit Member", tint = RoyalMaroon)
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

@Composable
private fun CensusDrillDownMemberModal(
    title: String,
    members: List<FamilyMember>,
    language: AppLanguage,
    onOpenMember: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = RoyalMaroon
                )
                Text(
                    text = if (isGu) "કુલ ${members.size} સભ્યો" else "Total ${members.size} members",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(members, key = { it.id }) { m ->
                    val callNum = m.phone.ifBlank { m.whatsappNumber }
                    val initials = m.displayName(language)
                        .trim().split(Regex("\\s+")).filter { it.isNotBlank() }
                        .take(2).joinToString("") { it.take(1).uppercase(Locale.getDefault()) }.ifBlank { "BP" }
                    Surface(
                        onClick = { onOpenMember(m.id) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(RoyalMaroon),
                                contentAlignment = Alignment.Center
                            ) {
                                if (m.profilePhotoUri.isNotBlank()) {
                                    AsyncImage(
                                        model = m.profilePhotoUri,
                                        contentDescription = m.displayName(language),
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Text(initials, style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = m.displayName(language),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val loc = m.primaryLocation()
                                    if (loc.isNotBlank()) {
                                        MapPinIcon(size = 12.dp, tint = LocationPinAccentColor)
                                    }
                                    Text(
                                        text = listOf(
                                            loc,
                                            m.branchName,
                                            m.bloodGroup.takeIf { it.isNotBlank() && !it.equals("UNKNOWN", ignoreCase = true) }
                                        ).filterNotNull().filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (callNum.isNotBlank()) {
                                IconButton(
                                    onClick = { ContactAndExportHelpers.dialPhone(context, callNum) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Filled.Call, contentDescription = "Call", tint = Color(0xFF15803D), modifier = Modifier.size(18.dp))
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

package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BLOOD_GROUPS
import com.example.data.FamilyMember
import com.example.domain.FamilyInsightsHelper
import com.example.ui.theme.HeritageTeal
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold

enum class HubSection(val index: Int) {
    BLOOD_SOS(0),
    BUSINESS(1),
    ANALYTICS(2)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodAndBusinessScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    initialSection: HubSection,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    var activeTab by remember(initialSection) { mutableIntStateOf(initialSection.index) }
    var selectedBloodGroup by remember { mutableStateOf("B+") }
    var businessQuery by remember { mutableStateOf("") }

    val compatibleGroups = remember(selectedBloodGroup) {
        FamilyInsightsHelper.compatibleDonorGroups(selectedBloodGroup)
    }
    val exactDonors = remember(members, selectedBloodGroup) {
        members.filter { it.bloodGroup == selectedBloodGroup }
    }
    val compatibleOtherDonors = remember(members, selectedBloodGroup, compatibleGroups) {
        members.filter { it.bloodGroup in compatibleGroups && it.bloodGroup != selectedBloodGroup }
    }

    val businessMembers = remember(members, businessQuery) {
        val q = businessQuery.trim().lowercase()
        members.filter { m ->
            val hasWork = m.businessName.isNotBlank() || m.profession.isNotBlank()
            val matches = q.isEmpty() ||
                m.businessName.lowercase().contains(q) ||
                m.profession.lowercase().contains(q) ||
                m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.city.lowercase().contains(q) ||
                m.education.lowercase().contains(q)
            hasWork && matches
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = when (activeTab) {
                        0 -> if (isGu) "ઇમરજન્સી બ્લડ ડોનર" else "Emergency Blood Finder"
                        1 -> if (isGu) "પરિવાર બિઝનેસ હબ" else "Family Business Hub"
                        else -> if (isGu) "પરિવાર આંકડા & રિપોર્ટ" else "Family Analytics & Report"
                    }
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("hub_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        // Sub-section switcher chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    leadingIcon = { Icon(Icons.Filled.Bloodtype, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isGu) "બ્લડ SOS" else "Blood SOS") },
                    modifier = Modifier.testTag("hub_tab_blood")
                )
            }
            item {
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    leadingIcon = { Icon(Icons.Filled.BusinessCenter, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isGu) "બિઝનેસ & વ્યવસાય" else "Business Hub") },
                    modifier = Modifier.testTag("hub_tab_business")
                )
            }
            item {
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    leadingIcon = { Icon(Icons.Filled.BarChart, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isGu) "આંકડા & એક્સપોર્ટ" else "Analytics & Export") },
                    modifier = Modifier.testTag("hub_tab_analytics")
                )
            }
        }

        when (activeTab) {
            0 -> {
                // EMERGENCY BLOOD DONOR FINDER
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
                                    Icon(
                                        Icons.Filled.Emergency,
                                        contentDescription = "Emergency Blood",
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = if (isGu) "જરૂરી બ્લડ ગ્રુપ પસંદ કરો" else "Select Required Blood Group",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Text(
                                    text = if (isGu) {
                                        "સુસંગત દાતા ગ્રુપ: ${compatibleGroups.joinToString(", ")}"
                                    } else {
                                        "Medically compatible donor groups: ${compatibleGroups.joinToString(", ")}"
                                    },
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
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, appeal)
                                        }
                                        runCatching { context.startActivity(Intent.createChooser(intent, "Share Blood Appeal")) }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                                    modifier = Modifier.testTag("share_blood_appeal_button")
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (isGu) "ઇમરજન્સી અપીલ શેર કરો" else "Share Urgent Blood Appeal")
                                }
                            }
                        }
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(BLOOD_GROUPS.filter { it != "UNKNOWN" }) { bg ->
                                FilterChip(
                                    selected = selectedBloodGroup == bg,
                                    onClick = { selectedBloodGroup = bg },
                                    label = { Text(bg, fontWeight = FontWeight.Bold) }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isGu) "સીધા મેચ દાતા ($selectedBloodGroup) • ${exactDonors.size}"
                            else "Exact Match Donors ($selectedBloodGroup) • ${exactDonors.size}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (exactDonors.isEmpty()) {
                        item {
                            EmptyHintCard(
                                if (isGu) "$selectedBloodGroup બ્લડ ગ્રુપ વાળા કોઈ સભ્ય હજી નોંધાયેલ નથી."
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
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        items(compatibleOtherDonors, key = { "comp_${it.id}" }) { donor ->
                            DonorCard(member = donor, language = language, isExact = false)
                        }
                    }
                }
            }

            1 -> {
                // BUSINESS & PROFESSION DIRECTORY
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = businessQuery,
                            onValueChange = { businessQuery = it },
                            modifier = Modifier.fillMaxWidth().testTag("business_search_input"),
                            label = {
                                Text(
                                    if (isGu) "બિઝનેસ, વ્યવસાય, શિક્ષણ અથવા શહેર શોધો..."
                                    else "Search business, profession, education, city..."
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }

                    if (businessMembers.isEmpty()) {
                        item {
                            EmptyHintCard(
                                if (isGu) "વ્યવસાય અથવા બિઝનેસની વિગત ધરાવતા કોઈ સભ્ય મળ્યા નથી. પરિવાર ડિરેક્ટરીમાં વ્યવસાય/બિઝનેસ ઉમેરો."
                                else "No business or profession profiles found. Add profession or business details in Family Directory."
                            )
                        }
                    } else {
                        items(businessMembers, key = { "biz_${it.id}" }) { m ->
                            BusinessCard(member = m, language = language)
                        }
                    }
                }
            }

            else -> {
                // VISUAL FAMILY ANALYTICS & DIRECTORY EXPORT
                val branchStats = remember(members) {
                    members.groupBy { it.branchName.ifBlank { "મુખ્ય શાખા" } }
                        .mapValues { it.value.size }
                        .entries.sortedByDescending { it.value }
                }
                val cityStats = remember(members) {
                    members.filter { it.city.isNotBlank() }
                        .groupBy { it.city.trim() }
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
                        Button(
                            onClick = {
                                val report = FamilyInsightsHelper.buildDirectoryExportReport(members, language)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Bagla Parivar Directory Report")
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                runCatching { context.startActivity(Intent.createChooser(intent, "Export Family Report")) }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("export_family_report_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (isGu) "સંપૂર્ણ પરિવાર રિપોર્ટ શેર / એક્સપોર્ટ કરો"
                                else "Export & Share Complete Family Report"
                            )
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
}

@Composable
private fun DonorCard(
    member: FamilyMember,
    language: AppLanguage,
    isExact: Boolean
) {
    val context = LocalContext.current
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
            Surface(
                color = if (isExact) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = member.bloodGroup,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isExact) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(member.displayName(language), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = listOf(member.city, member.branchName, member.phone)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (member.phone.isNotBlank()) {
                IconButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone}"))) }
                }) {
                    Icon(Icons.Filled.Call, contentDescription = "Call Donor", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun BusinessCard(
    member: FamilyMember,
    language: AppLanguage
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.BusinessCenter, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = member.businessName.ifBlank { member.profession },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${member.displayName(language)}${if (member.profession.isNotBlank() && member.businessName.isNotBlank()) " • ${member.profession}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                val meta = listOf(member.education, member.city, member.phone).filter { it.isNotBlank() }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (member.phone.isNotBlank()) {
                IconButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone}"))) }
                }) {
                    Icon(Icons.Filled.Call, contentDescription = "Call Business", tint = MaterialTheme.colorScheme.tertiary)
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
            Text(title, style = MaterialTheme.typography.titleMedium)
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
                            drawRoundRect(
                                color = trackColor,
                                size = size,
                                cornerRadius = corner
                            )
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

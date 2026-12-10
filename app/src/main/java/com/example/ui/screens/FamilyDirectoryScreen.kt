package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.LocationPinLabel
import com.example.ui.theme.RoyalMaroon

private val EIGHT_BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-")

@Composable
fun FamilyDirectoryScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    branches: List<String>,
    onOpenMemberProfile: (String) -> Unit,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit,
    onOpenDigitalIdCard: (FamilyMember) -> Unit = {}
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var searchQuery by remember { mutableStateOf("") }
    var selectedBloodGroup by remember { mutableStateOf<String?>(null) }
    var selectedBranch by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var exportNotice by remember { mutableStateOf<String?>(null) }

    val bloodCounts = remember(members) {
        EIGHT_BLOOD_GROUPS.associateWith { bg ->
            members.count { !it.isDeceased && it.bloodGroup.equals(bg, ignoreCase = true) }
        }
    }

    val filteredMembers = remember(members, searchQuery, selectedBloodGroup, selectedBranch) {
        val q = searchQuery.trim().lowercase()
        members.filter { m ->
            val matchesQuery = q.isEmpty() ||
                m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.nickname.lowercase().contains(q) ||
                m.village.lowercase().contains(q) ||
                m.city.lowercase().contains(q) ||
                m.district.lowercase().contains(q) ||
                m.profession.lowercase().contains(q) ||
                m.businessName.lowercase().contains(q) ||
                m.branchName.lowercase().contains(q) ||
                m.phone.contains(q)
            val matchesBlood = selectedBloodGroup == null || m.bloodGroup.equals(selectedBloodGroup, ignoreCase = true)
            val matchesBranch = selectedBranch == null || m.branchName.trim() == selectedBranch
            matchesQuery && matchesBlood && matchesBranch
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_search_input"),
                    placeholder = {
                        Text(
                            if (isGu) "નામ, ગામ, શહેર, વ્યવસાય કે મોબાઇલ શોધો..."
                            else "Search name, village, city, profession, mobile..."
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // Family Book Export Strip (PDF + CSV/Excel)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val res = ContactAndExportHelpers.exportFamilyDirectoryPdf(
                                context = context,
                                members = filteredMembers,
                                title = if (isGu) "બગલા પરિવાર ડિરેક્ટરી" else "Bagla Parivar Directory",
                                language = language
                            )
                            exportNotice = if (res.isSuccess) {
                                if (isGu) "પરિવાર ડિરેક્ટરી PDF તૈયાર થઈ ગઈ!" else "Family Book PDF exported!"
                            } else {
                                if (isGu) "PDF બનાવવામાં ભૂલ આવી." else "PDF export failed."
                            }
                        },
                        enabled = filteredMembers.isNotEmpty(),
                        modifier = Modifier.weight(1f).testTag("directory_export_pdf_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "PDF પરિવાર બુક" else "PDF Family Book", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val csv = ContactAndExportHelpers.buildFamilyDirectoryCsv(filteredMembers)
                            ContactAndExportHelpers.shareText(
                                context,
                                csv,
                                if (isGu) "બગલા પરિવાર CSV/Excel યાદી" else "Bagla Parivar CSV Directory"
                            )
                            exportNotice = if (isGu) "CSV (Excel) યાદી શેર કરવા તૈયાર છે." else "CSV (Excel) directory ready to share."
                        },
                        enabled = filteredMembers.isNotEmpty(),
                        modifier = Modifier.weight(1f).testTag("directory_export_csv_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Filled.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "Excel / CSV" else "Excel / CSV", maxLines = 1)
                    }
                }
                if (exportNotice != null) {
                    Text(
                        text = exportNotice!!,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // Responsive 4x2 Blood Group Grid (All 8 Blood Groups: A+, A-, B+, B-, AB+, AB-, O+, O-)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isGu) "બ્લડ ગ્રુપ ફિલ્ટર (તમામ ૮ ગ્રુપ)" else "Blood Group Filter (All 8 Groups)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedBloodGroup != null) {
                            Text(
                                text = if (isGu) "બધા બતાવો" else "Show All",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { selectedBloodGroup = null }
                            )
                        }
                    }
                    EIGHT_BLOOD_GROUPS.chunked(4).forEach { rowGroups ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowGroups.forEach { bg ->
                                val active = selectedBloodGroup == bg
                                val count = bloodCounts[bg] ?: 0
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedBloodGroup = if (active) null else bg }
                                        .testTag("dir_blood_tile_$bg"),
                                    color = if (active) RoyalMaroon else MaterialTheme.colorScheme.surface,
                                    tonalElevation = if (active) 3.dp else 1.dp,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = bg,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (active) Color.White else MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Auto-Calculated Branch Filter Chips
            if (branches.isNotEmpty()) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedBranch == null,
                                onClick = { selectedBranch = null },
                                label = { Text(if (isGu) "બધી શાખાઓ (${members.size})" else "All Branches (${members.size})") }
                            )
                        }
                        items(branches) { branch ->
                            FilterChip(
                                selected = selectedBranch == branch,
                                onClick = { selectedBranch = if (selectedBranch == branch) null else branch },
                                label = { Text(branch) }
                            )
                        }
                    }
                }
            }

            if (filteredMembers.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (isGu) "કોઈ પરિવાર સભ્ય મળ્યો નથી." else "No family members found.",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isGu) "નીચેના + બટન વડે નવા સભ્યની સંપૂર્ણ વિગત ઉમેરો (શાખા અને પેઢી આપમેળે નક્કી થશે)."
                                else "Tap '+' below to add a family member (Branch & Generation calculate automatically).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredMembers, key = { it.id }) { member ->
                    val callNum = member.phone.ifBlank { member.whatsappNumber }
                    val waNum = member.whatsappNumber.ifBlank { member.phone }
                    MemberDirectoryCard(
                        member = member,
                        language = language,
                        onClick = { onOpenMemberProfile(member.id) },
                        onOpenIdCard = { onOpenDigitalIdCard(member) },
                        onCall = {
                            if (callNum.isNotBlank()) ContactAndExportHelpers.dialPhone(context, callNum)
                        },
                        onWhatsApp = {
                            if (waNum.isNotBlank()) {
                                ContactAndExportHelpers.openWhatsApp(
                                    context,
                                    waNum,
                                    if (isGu) "જય શ્રી કૃષ્ણ! બગલા પરિવાર એપમાંથી સંપર્ક." else "Namaste from Bagla Parivar app."
                                )
                            }
                        }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = RoyalMaroon,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_member_fab")
        ) {
            Icon(Icons.Filled.Add, contentDescription = if (isGu) "સભ્ય ઉમેરો" else "Add Member")
        }
    }

    if (showAddDialog) {
        MemberRegistrationDialog(
            initial = null,
            allMembers = members,
            language = language,
            onDismiss = { showAddDialog = false },
            onSave = { created ->
                showAddDialog = false
                onSaveMember(created) {}
            }
        )
    }
}

@Composable
private fun MemberDirectoryCard(
    member: FamilyMember,
    language: AppLanguage,
    onClick: () -> Unit,
    onOpenIdCard: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val age = remember(member.birthDate, member.deathDate) {
        FamilyInsightsHelper.calculateAge(member.birthDate, member.deathDate)
    }
    val prefix = if (member.isDeceased) (if (isGu) "સ્વ. " else "Late ") else ""
    val hasPhone = (member.phone.isNotBlank() || member.whatsappNumber.isNotBlank()) && !member.isDeceased

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("member_card_${member.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(50.dp)
            ) {
                if (member.profilePhotoUri.isNotBlank()) {
                    AsyncImage(
                        model = member.profilePhotoUri,
                        contentDescription = member.displayName(language),
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = member.displayName(language).take(1).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$prefix${member.displayName(language)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (member.bloodGroup != "UNKNOWN" && member.bloodGroup.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = member.bloodGroup,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = buildString {
                        append(member.branchName)
                        append(if (isGu) " • પેઢી ${member.generation}" else " • Gen ${member.generation}")
                        if (age != null) append(if (isGu) " • $age વર્ષ" else " • $age yrs")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val loc = member.primaryLocation()
                if (loc.isNotBlank()) {
                    LocationPinLabel(
                        text = loc,
                        iconSize = 13.dp,
                        iconTint = LocationPinAccentColor,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                val workLine = listOf(member.profession, member.businessName)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (workLine.isNotBlank()) {
                    Text(
                        text = workLine,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasPhone) {
                    IconButton(onClick = onCall, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Call ${member.fullName}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onWhatsApp, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = "WhatsApp ${member.fullName}",
                            tint = Color(0xFF1B8A4B)
                        )
                    }
                } else {
                    IconButton(onClick = onOpenIdCard, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = "Digital ID Card",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}

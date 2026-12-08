package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.BLOOD_GROUPS
import com.example.data.FamilyMember
import com.example.domain.FamilyInsightsHelper
import com.example.ui.theme.RoyalMaroon

@Composable
fun FamilyDirectoryScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    branches: List<String>,
    onOpenMemberProfile: (String) -> Unit,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var searchQuery by remember { mutableStateOf("") }
    var selectedBloodGroup by remember { mutableStateOf<String?>(null) }
    var selectedBranch by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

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
            val matchesBlood = selectedBloodGroup == null || m.bloodGroup == selectedBloodGroup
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
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = "Search")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // Blood Group Filter Chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedBloodGroup == null,
                            onClick = { selectedBloodGroup = null },
                            label = { Text(if (isGu) "બધા બ્લડ ગ્રુપ" else "All Blood") }
                        )
                    }
                    items(BLOOD_GROUPS.filter { it != "UNKNOWN" }) { bg ->
                        FilterChip(
                            selected = selectedBloodGroup == bg,
                            onClick = { selectedBloodGroup = if (selectedBloodGroup == bg) null else bg },
                            leadingIcon = {
                                Icon(
                                    Icons.Filled.Bloodtype,
                                    contentDescription = bg,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(bg) }
                        )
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
                                label = { Text(if (isGu) "બધી શાખાઓ" else "All Branches") }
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
                    MemberDirectoryCard(
                        member = member,
                        language = language,
                        onClick = { onOpenMemberProfile(member.id) },
                        onCall = {
                            if (member.phone.isNotBlank()) {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${member.phone}"))
                                runCatching { context.startActivity(intent) }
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
                onSaveMember(created) { showAddDialog = false }
            }
        )
    }
}

@Composable
private fun MemberDirectoryCard(
    member: FamilyMember,
    language: AppLanguage,
    onClick: () -> Unit,
    onCall: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val age = remember(member.birthDate, member.deathDate) {
        FamilyInsightsHelper.calculateAge(member.birthDate, member.deathDate)
    }
    val prefix = if (member.isDeceased) (if (isGu) "સ્વ. " else "Late ") else ""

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
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(52.dp)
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
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
                        val loc = member.primaryLocation()
                        if (loc.isNotBlank()) append(" • $loc")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
            if (member.phone.isNotBlank() && !member.isDeceased) {
                IconButton(onClick = onCall) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = "Call ${member.fullName}",
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.BLOOD_GROUPS
import com.example.data.FamilyMember
import com.example.data.MEMBER_GENDERS
import com.example.ui.theme.RoyalMaroon

@Composable
fun FamilyDirectoryScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    branches: List<String>,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit,
    onDeleteMember: (String) -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI

    var searchQuery by remember { mutableStateOf("") }
    var selectedBloodGroup by remember { mutableStateOf<String?>(null) }
    var selectedBranch by remember { mutableStateOf<String?>(null) }
    var viewingMember by remember { mutableStateOf<FamilyMember?>(null) }
    var editingMember by remember { mutableStateOf<FamilyMember?>(null) }
    var memberPendingDelete by remember { mutableStateOf<FamilyMember?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredMembers = remember(members, searchQuery, selectedBloodGroup, selectedBranch) {
        val q = searchQuery.trim().lowercase()
        members.filter { m ->
            val matchesQuery = q.isEmpty() ||
                m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.city.lowercase().contains(q) ||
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
                            if (isGu) "નામ, ગામ, વ્યવસાય અથવા બ્લડ ગ્રુપ શોધો..."
                            else "Search name, city, profession, business..."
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

            // Branch Filter Chips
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
                                text = if (isGu) "નીચેના + બટન વડે નવા સભ્યની સંપૂર્ણ વિગત ઉમેરો."
                                else "Tap the + button below to add a family member profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(filteredMembers, key = { it.id }) { member ->
                    MemberCard(
                        member = member,
                        language = language,
                        onClick = { viewingMember = member },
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
            onClick = {
                editingMember = null
                showAddDialog = true
            },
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

    viewingMember?.let { member ->
        MemberDetailDialog(
            member = member,
            allMembers = members,
            language = language,
            onDismiss = { viewingMember = null },
            onEdit = {
                viewingMember = null
                editingMember = member
                showAddDialog = true
            },
            onDelete = {
                viewingMember = null
                memberPendingDelete = member
            },
            onShare = {
                val shareBody = buildString {
                    appendLine("બગલા પરિવાર / Bagla Parivar")
                    appendLine("${member.gujaratiName.ifBlank { member.fullName }} (${member.fullName})")
                    appendLine("શાખા / Branch: ${member.branchName} (પેઢી ${member.generation})")
                    if (member.bloodGroup != "UNKNOWN") appendLine("બ્લડ ગ્રુપ / Blood: ${member.bloodGroup}")
                    if (member.phone.isNotBlank()) appendLine("ફોન / Phone: ${member.phone}")
                    if (member.city.isNotBlank()) appendLine("શહેર / City: ${member.city}")
                    if (member.profession.isNotBlank()) appendLine("વ્યવસાય / Profession: ${member.profession}")
                    if (member.businessName.isNotBlank()) appendLine("બિઝનેસ / Business: ${member.businessName}")
                }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareBody)
                }
                runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share Member")) }
            }
        )
    }

    memberPendingDelete?.let { m ->
        AlertDialog(
            onDismissRequest = { memberPendingDelete = null },
            title = { Text(if (isGu) "સભ્ય કાઢી નાખવા છે?" else "Delete Family Member?") },
            text = {
                Text(
                    if (isGu) "શું તમે ખરેખર '${m.displayName(language)}' ને પરિવાર ડિરેક્ટરીમાંથી કાઢી નાખવા માંગો છો?"
                    else "Are you sure you want to permanently remove '${m.displayName(language)}' from the family directory?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteMember(m.id)
                        memberPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "કાઢી નાખો" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { memberPendingDelete = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }

    if (showAddDialog) {
        AddEditMemberDialog(
            initial = editingMember,
            existingMembers = members,
            language = language,
            onDismiss = { showAddDialog = false },
            onSave = { updated ->
                onSaveMember(updated) { showAddDialog = false }
            }
        )
    }
}

@Composable
private fun MemberCard(
    member: FamilyMember,
    language: AppLanguage,
    onClick: () -> Unit,
    onCall: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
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
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = member.displayName(language).take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = member.displayName(language),
                        style = MaterialTheme.typography.titleMedium,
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
                        if (member.city.isNotBlank()) append(" • ${member.city}")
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
            if (member.phone.isNotBlank()) {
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

@Composable
private fun MemberDetailDialog(
    member: FamilyMember,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val byId = remember(allMembers) { allMembers.associateBy { it.id } }
    val father = byId[member.fatherId]?.displayName(language)
    val mother = byId[member.motherId]?.displayName(language)
    val spouse = byId[member.spouseId]?.displayName(language)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(member.displayName(language), style = MaterialTheme.typography.titleLarge)
                if (member.gujaratiName.isNotBlank() && member.fullName.isNotBlank()) {
                    Text(
                        text = if (isGu) member.fullName else member.gujaratiName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailRow(if (isGu) "શાખા" else "Branch", "${member.branchName} (${if (isGu) "પેઢી" else "Gen"} ${member.generation})")
                if (!father.isNullOrBlank()) DetailRow(if (isGu) "પિતા" else "Father", father)
                if (!mother.isNullOrBlank()) DetailRow(if (isGu) "માતા" else "Mother", mother)
                if (!spouse.isNullOrBlank()) DetailRow(if (isGu) "જીવનસાથી" else "Spouse", spouse)
                if (member.bloodGroup != "UNKNOWN") DetailRow(if (isGu) "બ્લડ ગ્રુપ" else "Blood Group", member.bloodGroup)
                if (member.birthDate.isNotBlank()) DetailRow(if (isGu) "જન્મતારીખ" else "Birth Date", member.birthDate)
                if (member.anniversaryDate.isNotBlank()) DetailRow(if (isGu) "લગ્નતિથિ" else "Anniversary", member.anniversaryDate)
                if (member.phone.isNotBlank()) DetailRow(if (isGu) "ફોન" else "Phone", member.phone)
                if (member.city.isNotBlank()) DetailRow(if (isGu) "શહેર / ગામ" else "City", member.city)
                if (member.address.isNotBlank()) DetailRow(if (isGu) "સરનામું" else "Address", member.address)
                if (member.education.isNotBlank()) DetailRow(if (isGu) "શિક્ષણ" else "Education", member.education)
                if (member.profession.isNotBlank()) DetailRow(if (isGu) "વ્યવસાય" else "Profession", member.profession)
                if (member.businessName.isNotBlank()) DetailRow(if (isGu) "બિઝનેસ" else "Business", member.businessName)
                if (member.healthNotes.isNotBlank()) DetailRow(if (isGu) "આરોગ્ય નોંધ" else "Health Notes", member.healthNotes)
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "Share")
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isGu) "બંધ કરો" else "Close")
                }
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditMemberDialog(
    initial: FamilyMember?,
    existingMembers: List<FamilyMember>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    var fullName by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var gujaratiName by remember { mutableStateOf(initial?.gujaratiName.orEmpty()) }
    var branchName by remember { mutableStateOf(initial?.branchName?.ifBlank { "મુખ્ય શાખા" } ?: "મુખ્ય શાખા") }
    var generationText by remember { mutableStateOf((initial?.generation ?: 1L).toString()) }
    var gender by remember { mutableStateOf(initial?.gender ?: "MALE") }
    var bloodGroup by remember { mutableStateOf(initial?.bloodGroup ?: "B+") }
    var fatherId by remember { mutableStateOf(initial?.fatherId.orEmpty()) }
    var motherId by remember { mutableStateOf(initial?.motherId.orEmpty()) }
    var spouseId by remember { mutableStateOf(initial?.spouseId.orEmpty()) }
    var birthDate by remember { mutableStateOf(initial?.birthDate.orEmpty()) }
    var anniversaryDate by remember { mutableStateOf(initial?.anniversaryDate.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone.orEmpty()) }
    var city by remember { mutableStateOf(initial?.city.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var education by remember { mutableStateOf(initial?.education.orEmpty()) }
    var profession by remember { mutableStateOf(initial?.profession.orEmpty()) }
    var businessName by remember { mutableStateOf(initial?.businessName.orEmpty()) }
    var healthNotes by remember { mutableStateOf(initial?.healthNotes.orEmpty()) }

    val selectableRelatives = remember(existingMembers, initial) {
        existingMembers.filter { it.id != initial?.id }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (initial == null) {
                    if (isGu) "નવો પરિવાર સભ્ય ઉમેરો" else "Add Family Member"
                } else {
                    if (isGu) "સભ્યની માહિતી સુધારો" else "Edit Family Member"
                }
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
                    value = gujaratiName,
                    onValueChange = { gujaratiName = it },
                    label = { Text(if (isGu) "ગુજરાતી નામ (દા.ત. રમેશભાઈ બગલા)" else "Gujarati Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(if (isGu) "અંગ્રેજી પૂરું નામ *" else "English Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("member_fullname_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = branchName,
                        onValueChange = { branchName = it },
                        label = { Text(if (isGu) "શાખા *" else "Branch *") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = generationText,
                        onValueChange = { generationText = it.filter { ch -> ch.isDigit() }.take(1) },
                        label = { Text(if (isGu) "પેઢી (1-8)" else "Gen (1-8)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Gender & Blood Group Pickers
                SimpleDropdownField(
                    label = if (isGu) "જાતિ / Gender" else "Gender",
                    selected = gender,
                    options = MEMBER_GENDERS,
                    onSelect = { gender = it }
                )
                SimpleDropdownField(
                    label = if (isGu) "બ્લડ ગ્રુપ / Blood Group" else "Blood Group",
                    selected = bloodGroup,
                    options = BLOOD_GROUPS,
                    onSelect = { bloodGroup = it }
                )

                if (selectableRelatives.isNotEmpty()) {
                    RelativeDropdownField(
                        label = if (isGu) "પિતા પસંદ કરો (વૈકલ્પિક)" else "Father (Optional)",
                        selectedId = fatherId,
                        members = selectableRelatives,
                        language = language,
                        onSelect = { fatherId = it }
                    )
                    RelativeDropdownField(
                        label = if (isGu) "માતા પસંદ કરો (વૈકલ્પિક)" else "Mother (Optional)",
                        selectedId = motherId,
                        members = selectableRelatives,
                        language = language,
                        onSelect = { motherId = it }
                    )
                    RelativeDropdownField(
                        label = if (isGu) "જીવનસાથી પસંદ કરો (વૈકલ્પિક)" else "Spouse (Optional)",
                        selectedId = spouseId,
                        members = selectableRelatives,
                        language = language,
                        onSelect = { spouseId = it }
                    )
                }

                OutlinedTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = { Text(if (isGu) "જન્મતારીખ (YYYY-MM-DD)" else "Birth Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = anniversaryDate,
                    onValueChange = { anniversaryDate = it },
                    label = { Text(if (isGu) "લગ્નતિથિ (YYYY-MM-DD)" else "Anniversary (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (isGu) "મોબાઇલ નંબર" else "Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text(if (isGu) "શહેર / ગામ" else "City / Village") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(if (isGu) "સરનામું" else "Address") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = education,
                    onValueChange = { education = it },
                    label = { Text(if (isGu) "શિક્ષણ" else "Education") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = profession,
                    onValueChange = { profession = it },
                    label = { Text(if (isGu) "વ્યવસાય / નોકરી" else "Profession") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text(if (isGu) "બિઝનેસ / કંપનીનું નામ" else "Business Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = healthNotes,
                    onValueChange = { healthNotes = it },
                    label = { Text(if (isGu) "આરોગ્ય નોંધ (વૈકલ્પિક)" else "Health Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val effectiveName = fullName.trim().ifBlank { gujaratiName.trim() }
                    if (effectiveName.isNotBlank()) {
                        onSave(
                            FamilyMember(
                                id = initial?.id.orEmpty(),
                                fullName = effectiveName,
                                gujaratiName = gujaratiName.trim(),
                                branchName = branchName.trim().ifBlank { "મુખ્ય શાખા" },
                                generation = generationText.toLongOrNull()?.coerceIn(1L, 8L) ?: 1L,
                                gender = gender,
                                fatherId = fatherId,
                                motherId = motherId,
                                spouseId = spouseId,
                                birthDate = birthDate.trim(),
                                anniversaryDate = anniversaryDate.trim(),
                                bloodGroup = bloodGroup,
                                phone = phone.trim(),
                                address = address.trim(),
                                city = city.trim(),
                                education = education.trim(),
                                profession = profession.trim(),
                                businessName = businessName.trim(),
                                healthNotes = healthNotes.trim(),
                                approvalStatus = initial?.approvalStatus ?: "APPROVED"
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                modifier = Modifier.testTag("save_member_button")
            ) {
                Text(if (isGu) "સેવ કરો" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimpleDropdownField(
    label: String,
    selected: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RelativeDropdownField(
    label: String,
    selectedId: String,
    members: List<FamilyMember>,
    language: AppLanguage,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedName = members.firstOrNull { it.id == selectedId }?.displayName(language) ?: "—"
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
        OutlinedTextField(
            value = selectedName,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("—") },
                onClick = {
                    onSelect("")
                    expanded = false
                }
            )
            members.forEach { member ->
                DropdownMenuItem(
                    text = { Text("${member.displayName(language)} (${member.branchName})") },
                    onClick = {
                        onSelect(member.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

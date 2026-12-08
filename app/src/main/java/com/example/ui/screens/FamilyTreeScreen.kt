package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.RelationshipFinder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyTreeScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    branches: List<String>
) {
    val isGu = language == AppLanguage.GUJARATI
    var selectedBranch by remember { mutableStateOf<String?>(null) }
    var fromMemberId by remember { mutableStateOf("") }
    var toMemberId by remember { mutableStateOf("") }
    var fromExpanded by remember { mutableStateOf(false) }
    var toExpanded by remember { mutableStateOf(false) }
    var inspectedMember by remember { mutableStateOf<FamilyMember?>(null) }

    val byId = remember(members) { members.associateBy { it.id } }

    androidx.compose.runtime.LaunchedEffect(members) {
        if (fromMemberId.isBlank() || !byId.containsKey(fromMemberId)) {
            fromMemberId = members.firstOrNull()?.id.orEmpty()
        }
        if (toMemberId.isBlank() || !byId.containsKey(toMemberId)) {
            toMemberId = members.firstOrNull { it.id != fromMemberId }?.id ?: fromMemberId
        }
    }

    val childrenByParent = remember(members) {
        val map = mutableMapOf<String, MutableList<FamilyMember>>()
        members.forEach { child ->
            if (child.fatherId.isNotBlank()) {
                map.getOrPut(child.fatherId) { mutableListOf() }.add(child)
            }
            if (child.motherId.isNotBlank() && child.motherId != child.fatherId) {
                map.getOrPut(child.motherId) { mutableListOf() }.add(child)
            }
        }
        map
    }
    val filteredMembers = remember(members, selectedBranch) {
        if (selectedBranch == null) members else members.filter { it.branchName.trim() == selectedBranch }
    }
    val generations = remember(filteredMembers) {
        filteredMembers.groupBy { it.generation }.toSortedMap()
    }

    val relationshipResult = remember(members, fromMemberId, toMemberId, language) {
        if (fromMemberId.isNotBlank() && toMemberId.isNotBlank()) {
            RelationshipFinder.findRelationship(members, fromMemberId, toMemberId, language)
        } else null
    }

    inspectedMember?.let { member ->
        val father = byId[member.fatherId]?.displayName(language)
        val mother = byId[member.motherId]?.displayName(language)
        val spouse = byId[member.spouseId]?.displayName(language)
        val children = childrenByParent[member.id].orEmpty()

        AlertDialog(
            onDismissRequest = { inspectedMember = null },
            icon = { Icon(Icons.Filled.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text(member.displayName(language)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = buildString {
                            append(if (isGu) "પેઢી ${member.generation} • ${member.branchName}" else "Generation ${member.generation} • ${member.branchName}")
                            if (member.bloodGroup != "UNKNOWN" && member.bloodGroup.isNotBlank()) {
                                append(" • 🩸 ${member.bloodGroup}")
                            }
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (!father.isNullOrBlank()) {
                        Text(
                            text = if (isGu) "પિતા: $father" else "Father: $father",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (!mother.isNullOrBlank()) {
                        Text(
                            text = if (isGu) "માતા: $mother" else "Mother: $mother",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (!spouse.isNullOrBlank()) {
                        Text(
                            text = if (isGu) "જીવનસાથી: $spouse" else "Spouse: $spouse",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (children.isNotEmpty()) {
                        Text(
                            text = if (isGu) {
                                "સંતાનો (${children.size}): ${children.joinToString(", ") { it.displayName(language) }}"
                            } else {
                                "Children (${children.size}): ${children.joinToString(", ") { it.displayName(language) }}"
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        Text(
                            text = if (isGu) "સંતાનોની નોંધ હજી જોડાયેલ નથી." else "No linked children recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                if (members.size >= 2) {
                    Button(
                        onClick = {
                            fromMemberId = member.id
                            if (toMemberId == member.id) {
                                toMemberId = members.firstOrNull { it.id != member.id }?.id.orEmpty()
                            }
                            inspectedMember = null
                        },
                        modifier = Modifier.testTag("tree_autofill_relationship_button")
                    ) {
                        Text(if (isGu) "અહીંથી સંબંધ શોધો" else "Find Relationship")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedMember = null }) {
                    Text(if (isGu) "બંધ કરો" else "Close")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Relationship Finder Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Filled.CompareArrows,
                                    contentDescription = "Relationship Finder",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isGu) "સંબંધ શોધક (Relationship Finder)" else "Relationship Finder",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isGu) "બે સભ્યો પસંદ કરો અને વંશાવળી સંબંધ જાણો"
                                else "Select any two members to discover their kinship",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (members.size < 2) {
                        Text(
                            text = if (isGu) "સંબંધ શોધવા માટે ઓછામાં ઓછા 2 પરિવાર સભ્યો ઉમેરો."
                            else "Add at least 2 family members in Directory to use Relationship Finder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ExposedDropdownMenuBox(
                            expanded = fromExpanded,
                            onExpandedChange = { fromExpanded = !fromExpanded }
                        ) {
                            OutlinedTextField(
                                value = byId[fromMemberId]?.displayName(language) ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(if (isGu) "પ્રથમ સભ્ય" else "First Member") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = fromExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("rel_from_picker")
                            )
                            ExposedDropdownMenu(
                                expanded = fromExpanded,
                                onDismissRequest = { fromExpanded = false }
                            ) {
                                members.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text("${m.displayName(language)} (${m.branchName})") },
                                        onClick = {
                                            fromMemberId = m.id
                                            fromExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = toExpanded,
                            onExpandedChange = { toExpanded = !toExpanded }
                        ) {
                            OutlinedTextField(
                                value = byId[toMemberId]?.displayName(language) ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(if (isGu) "બીજો સભ્ય" else "Second Member") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = toExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                                    .testTag("rel_to_picker")
                            )
                            ExposedDropdownMenu(
                                expanded = toExpanded,
                                onDismissRequest = { toExpanded = false }
                            ) {
                                members.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text("${m.displayName(language)} (${m.branchName})") },
                                        onClick = {
                                            toMemberId = m.id
                                            toExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        if (relationshipResult != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isGu) relationshipResult.gujaratiTitle else relationshipResult.englishTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isGu) relationshipResult.gujaratiPath else relationshipResult.englishPath,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Branch Filter
        if (branches.isNotEmpty()) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedBranch == null,
                            onClick = { selectedBranch = null },
                            label = { Text(if (isGu) "સંપૂર્ણ વંશાવળી" else "Full Family Tree") }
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

        // Generational Family Tree Visualization
        if (generations.isEmpty()) {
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
                            Icons.Filled.AccountTree,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = if (isGu) "વંશાવળી બનાવવા માટે ડિરેક્ટરીમાં સભ્યો ઉમેરો."
                            else "Add family members in Directory to build the Family Tree.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            generations.forEach { (gen, genMembers) ->
                item(key = "gen_header_$gen") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isGu) "પેઢી $gen" else "Generation $gen",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                        HorizontalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = "${genMembers.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(genMembers, key = { "tree_${it.id}" }) { member ->
                    val fatherName = byId[member.fatherId]?.displayName(language)
                    val motherName = byId[member.motherId]?.displayName(language)
                    val spouseName = byId[member.spouseId]?.displayName(language)
                    val childrenCount = childrenByParent[member.id]?.size ?: 0

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tree trunk accent line
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(68.dp)
                                .background(
                                    MaterialTheme.colorScheme.secondary,
                                    RoundedCornerShape(4.dp)
                                )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { inspectedMember = member },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = member.displayName(language),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (childrenCount > 0) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Groups,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = if (isGu) "$childrenCount સંતાન" else "$childrenCount",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = member.branchName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                if (!fatherName.isNullOrBlank() || !motherName.isNullOrBlank()) {
                                    val parents = listOfNotNull(
                                        fatherName?.let { if (isGu) "પિતા: $it" else "Father: $it" },
                                        motherName?.let { if (isGu) "માતા: $it" else "Mother: $it" }
                                    ).joinToString(" • ")
                                    Text(
                                        text = parents,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!spouseName.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Favorite,
                                            contentDescription = "Spouse",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (isGu) "જીવનસાથી: $spouseName" else "Spouse: $spouseName",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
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
}

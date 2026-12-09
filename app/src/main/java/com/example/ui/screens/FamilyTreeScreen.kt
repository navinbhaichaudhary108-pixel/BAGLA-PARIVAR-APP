package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.FamilyInsightsHelper
import com.example.domain.RelationshipFinder

/**
 * Dedicated Vamshvruksh (વંશવૃક્ષ) & Relationship Finder (સંબંધ શોધક) Screen.
 * Supports:
 *  - Mode A: Traditional Vertical Family Tree (Ancestors → Parents → Individual + Spouse → Children)
 *  - Mode B: Interactive Horizontal Family Tree with Zoom In/Out, Expand/Collapse branches, Search & Tap-to-Profile
 *  - Upgraded Relationship Finder with Common Ancestor, Generation Difference, and strict verified-only logic
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyTreeScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    branches: List<String>,
    onOpenMemberProfile: (String) -> Unit,
    relationshipFinderOnly: Boolean = false,
    onOpenDirectory: (() -> Unit)? = null
) {
    val isGu = language == AppLanguage.GUJARATI
    var treeViewMode by remember { mutableIntStateOf(0) } // 0 = Vertical Tree, 1 = Interactive Horizontal Tree
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var treeSearchQuery by remember { mutableStateOf("") }
    var selectedBranch by remember { mutableStateOf<String?>(null) }
    var collapsedNodeIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    // Relationship Finder state
    var fromMemberId by remember { mutableStateOf("") }
    var toMemberId by remember { mutableStateOf("") }
    var fromExpanded by remember { mutableStateOf(false) }
    var toExpanded by remember { mutableStateOf(false) }

    val byId = remember(members) { members.associateBy { it.id } }

    LaunchedEffect(members) {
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

    val filteredMembers = remember(members, selectedBranch, treeSearchQuery) {
        val q = treeSearchQuery.trim().lowercase()
        members.filter { m ->
            val branchMatch = selectedBranch == null || m.branchName.trim() == selectedBranch
            val queryMatch = q.isEmpty() ||
                m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.branchName.lowercase().contains(q)
            branchMatch && queryMatch
        }
    }

    val generations = remember(filteredMembers) {
        filteredMembers.groupBy { it.generation }.toSortedMap()
    }

    // Root nodes for interactive horizontal tree (members without recorded parents in current filtered set)
    val rootNodes = remember(filteredMembers) {
        val filteredIds = filteredMembers.map { it.id }.toSet()
        val roots = filteredMembers.filter { m ->
            (m.fatherId.isBlank() || !filteredIds.contains(m.fatherId)) &&
                (m.motherId.isBlank() || !filteredIds.contains(m.motherId))
        }
        roots.ifEmpty { filteredMembers.take(5) }
    }

    val relationshipResult = remember(members, fromMemberId, toMemberId, language) {
        if (fromMemberId.isNotBlank() && toMemberId.isNotBlank()) {
            RelationshipFinder.findRelationship(members, fromMemberId, toMemberId, language)
        } else null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Dedicated Relationship Finder Card — સંબંધ શોધક – Relationship Finder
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
                            modifier = Modifier.size(40.dp)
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
                                text = if (isGu) "મારો અને આ સભ્યનો શું સંબંધ થાય?" else "How Are We Related? (સંબંધ શોધક)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (isGu) "ચોક્કસ સંબંધ, સામાન્ય પૂર્વજ અને પેઢીનો તફાવત જાણો"
                                else "Find exact kinship, common ancestor, and generation difference",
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
                                label = { Text(if (isGu) "પ્રથમ સભ્ય પસંદ કરો" else "Select First Member") },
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
                                        text = { Text("${m.displayName(language)} (${m.branchName}, પેઢી ${m.generation})") },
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
                                label = { Text(if (isGu) "બીજો સભ્ય પસંદ કરો" else "Select Second Member") },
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
                                        text = { Text("${m.displayName(language)} (${m.branchName}, પેઢી ${m.generation})") },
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
                                color = if (relationshipResult.connected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = if (isGu) relationshipResult.gujaratiTitle else relationshipResult.englishTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (relationshipResult.connected) {
                                        Text(
                                            text = if (isGu) {
                                                "English: ${relationshipResult.englishTitle}"
                                            } else {
                                                "ગુજરાતી: ${relationshipResult.gujaratiTitle}"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = if (isGu) relationshipResult.gujaratiPath else relationshipResult.englishPath,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (relationshipResult.connected) {
                                        val ancestor = if (isGu) relationshipResult.commonAncestorGu else relationshipResult.commonAncestorEn
                                        if (!ancestor.isNullOrBlank()) {
                                            Text(
                                                text = if (isGu) "સામાન્ય પૂર્વજ: $ancestor" else "Common Ancestor: $ancestor",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            text = if (isGu) {
                                                "પેઢીનો તફાવત: ${relationshipResult.generationDifference} પેઢી"
                                            } else {
                                                "Generation Difference: ${relationshipResult.generationDifference}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!relationshipFinderOnly) {
            // 2. Vamshvruksh Header + Mode Switcher + Search + Zoom Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isGu) "વંશવૃક્ષ (Vamshvruksh)" else "Vamshvruksh (Family Tree)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        if (onOpenDirectory != null) {
                            FilledTonalButton(
                                onClick = onOpenDirectory,
                                modifier = Modifier.testTag("tree_open_directory_btn")
                            ) {
                                Icon(
                                    Icons.Filled.Groups,
                                    contentDescription = "Member Directory",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "સભ્ય યાદી" else "Directory",
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    FilterChip(
                        selected = treeViewMode == 0,
                        onClick = { treeViewMode = 0 },
                        label = { Text(if (isGu) "ઊભું વંશવૃક્ષ" else "Vertical Tree") },
                        modifier = Modifier.testTag("tree_mode_vertical")
                    )
                    FilterChip(
                        selected = treeViewMode == 1,
                        onClick = { treeViewMode = 1 },
                        label = { Text(if (isGu) "આડું વંશવૃક્ષ (Zoom)" else "Horizontal Tree") },
                        modifier = Modifier.testTag("tree_mode_horizontal")
                    )
                    if (treeViewMode == 1) {
                        Spacer(Modifier.weight(1f))
                        IconButton(
                            onClick = { zoomScale = (zoomScale - 0.15f).coerceAtLeast(0.75f) },
                            modifier = Modifier.testTag("tree_zoom_out")
                        ) {
                            Icon(Icons.Filled.ZoomOut, contentDescription = "Zoom Out")
                        }
                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.15f).coerceAtMost(1.45f) },
                            modifier = Modifier.testTag("tree_zoom_in")
                        ) {
                            Icon(Icons.Filled.ZoomIn, contentDescription = "Zoom In")
                        }
                    }
                }

                OutlinedTextField(
                    value = treeSearchQuery,
                    onValueChange = { treeSearchQuery = it },
                    placeholder = {
                        Text(if (isGu) "વંશવૃક્ષમાં સભ્યનું નામ શોધો..." else "Search member inside tree...")
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("tree_search_input")
                )

                if (branches.isNotEmpty()) {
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
        }

        // 3. Tree Visualization (Real DB Records Only!)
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
                            Icons.Filled.AccountTree,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = if (isGu) "વંશવૃક્ષ બનાવવા માટે પરિવાર ડિરેક્ટરીમાં સભ્યો ઉમેરો."
                            else "Add family members in Directory to build the real Vamshvruksh.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else if (treeViewMode == 0) {
            // === MODE A: TRADITIONAL VERTICAL FAMILY TREE ===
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
                    val age = FamilyInsightsHelper.calculateAge(member.birthDate, member.deathDate)
                    val prefix = if (member.isDeceased) (if (isGu) "સ્વ. " else "Late ") else ""

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(74.dp)
                                .background(
                                    if (member.isDeceased) MaterialTheme.colorScheme.outline
                                    else MaterialTheme.colorScheme.secondary,
                                    RoundedCornerShape(4.dp)
                                )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenMemberProfile(member.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TreeAvatar(member = member, language = language, sizeDp = 46)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$prefix${member.displayName(language)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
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
                                                    Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(12.dp))
                                                    Text(
                                                        text = if (isGu) "$childrenCount સંતાન" else "$childrenCount",
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = buildString {
                                            append(member.branchName)
                                            if (age != null) append(if (isGu) " • $age વર્ષ" else " • $age yrs")
                                            if (member.isDeceased) append(if (isGu) " • સ્વર્ગસ્થ" else " • Deceased")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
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
                                                modifier = Modifier.size(13.dp)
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
        } else {
            // === MODE B: INTERACTIVE HORIZONTAL TREE (ZOOM + EXPAND/COLLAPSE) ===
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        rootNodes.forEach { root ->
                            HorizontalTreeBranchNode(
                                member = root,
                                byId = byId,
                                childrenByParent = childrenByParent,
                                language = language,
                                zoomScale = zoomScale,
                                collapsedNodeIds = collapsedNodeIds,
                                onToggleCollapse = { id ->
                                    collapsedNodeIds = if (collapsedNodeIds.contains(id)) {
                                        collapsedNodeIds - id
                                    } else {
                                        collapsedNodeIds + id
                                    }
                                },
                                onOpenMemberProfile = onOpenMemberProfile,
                                visited = emptySet()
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
private fun HorizontalTreeBranchNode(
    member: FamilyMember,
    byId: Map<String, FamilyMember>,
    childrenByParent: Map<String, List<FamilyMember>>,
    language: AppLanguage,
    zoomScale: Float,
    collapsedNodeIds: Set<String>,
    onToggleCollapse: (String) -> Unit,
    onOpenMemberProfile: (String) -> Unit,
    visited: Set<String>
) {
    if (visited.contains(member.id)) return
    val isGu = language == AppLanguage.GUJARATI
    val spouse = byId[member.spouseId]
    val children = childrenByParent[member.id].orEmpty().distinctBy { it.id }
    val isCollapsed = collapsedNodeIds.contains(member.id)
    val cardWidth = (188 * zoomScale).dp
    val prefix = if (member.isDeceased) (if (isGu) "સ્વ. " else "Late ") else ""

    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier
                .width(cardWidth)
                .clickable { onOpenMemberProfile(member.id) },
            shape = RoundedCornerShape(16.dp),
            color = if (member.isDeceased) {
                MaterialTheme.colorScheme.surfaceVariant
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            },
            tonalElevation = 1.dp
        ) {
            Column(
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TreeAvatar(member = member, language = language, sizeDp = (34 * zoomScale).toInt().coerceIn(28, 46))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$prefix${member.displayName(language)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGu) "પેઢી ${member.generation}" else "Gen ${member.generation}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (children.isNotEmpty()) {
                        IconButton(
                            onClick = { onToggleCollapse(member.id) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isCollapsed) Icons.Filled.ExpandMore else Icons.Filled.ExpandLess,
                                contentDescription = "Toggle Branch"
                            )
                        }
                    }
                }
                if (spouse != null) {
                    Text(
                        text = "♥ ${spouse.displayName(language)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (children.isNotEmpty() && !isCollapsed) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.secondary)
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                children.forEach { child ->
                    HorizontalTreeBranchNode(
                        member = child,
                        byId = byId,
                        childrenByParent = childrenByParent,
                        language = language,
                        zoomScale = zoomScale,
                        collapsedNodeIds = collapsedNodeIds,
                        onToggleCollapse = onToggleCollapse,
                        onOpenMemberProfile = onOpenMemberProfile,
                        visited = visited + member.id
                    )
                }
            }
        }
    }
}

@Composable
private fun TreeAvatar(
    member: FamilyMember,
    language: AppLanguage,
    sizeDp: Int
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape,
        modifier = Modifier.size(sizeDp.dp)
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
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

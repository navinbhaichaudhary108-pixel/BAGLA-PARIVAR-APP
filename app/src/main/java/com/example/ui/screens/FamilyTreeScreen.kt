package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.FamilyTreeGraphBuilder
import com.example.ui.components.ClassicTopDownVisualTreeCanvas
import com.example.ui.components.CoupleTreeCard
import com.example.ui.components.DeceasedGoldenBadge
import com.example.ui.components.FamilyStatsStrip
import com.example.ui.components.FemaleNaturalBgLight
import com.example.ui.components.FemaleNaturalBorderLight
import com.example.ui.components.FullScreenTreeModal
import com.example.ui.components.HorizontalBranchFlowCanvas
import com.example.ui.components.LineageGlowGold
import com.example.ui.components.MemberQuickActionBottomSheet
import com.example.ui.components.RelationshipFinderSection
import com.example.ui.components.RoyalUserGold
import com.example.ui.components.VamshvrukshIcons
import kotlinx.coroutines.launch

/**
 * Rich, elder-friendly interactive Vamshvruksh (વંશવૃક્ષ) & Relationship Finder Screen.
 * Supports 3 dedicated View Modes:
 *  - Mode 0: ઊભું (Vertical Generation List with Couple Cards, search & branch filters)
 *  - Mode 1: આડું (Horizontal Branch Flow with + / - collapse toggles & zoom)
 *  - Mode 2: ટ્રી ફોર્મેટ (Classic Top-Down Visual Tree with pinch-to-zoom, pan & Full Screen)
 * Plus Family Stats Strip, "મારી વંશાવળી" Lineage Highlight, Quick-Action Bottom Sheet
 * (Call, WhatsApp, View Full Profile, + સંતાન ઉમેરો), and Cultural Relationship Finder.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FamilyTreeScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    branches: List<String>,
    onOpenMemberProfile: (String) -> Unit,
    relationshipFinderOnly: Boolean = false,
    onOpenDirectory: (() -> Unit)? = null,
    currentUserName: String = "",
    currentUserEmail: String? = null,
    onSaveMember: ((FamilyMember, () -> Unit) -> Unit)? = null,
    externalHighlightedPathIds: Set<String> = emptySet(),
    externalHighlightLabel: String? = null,
    onClearExternalHighlight: (() -> Unit)? = null,
    onHighlightPathInTree: ((Set<String>, String) -> Unit)? = null
) {
    val isGu = language == AppLanguage.GUJARATI
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // 0 = ઊભું (Vertical), 1 = આડું (Horizontal), 2 = ટ્રી ફોર્મેટ (Classic Top-Down Tree)
    var treeViewMode by remember { mutableIntStateOf(2) }
    var treeSearchQuery by remember { mutableStateOf("") }
    var selectedBranch by remember { mutableStateOf<String?>(null) }
    var collapsedUnitIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isFullScreenTree by remember { mutableStateOf(false) }

    // "મારી વંશાવળી" (Highlight My Lineage) state
    var highlightMyLineage by remember { mutableStateOf(false) }
    var lineageTargetMemberId by remember { mutableStateOf<String?>(null) }
    var showLineageMemberPicker by remember { mutableStateOf(false) }

    // Local relation-path highlight state (when triggered from inside Vamshvruksh tab)
    var localPathHighlightIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var localPathHighlightLabel by remember { mutableStateOf<String?>(null) }

    // Quick-Action Bottom Sheet & "+ સંતાન ઉમેરો" Registration Dialog state
    var quickActionMember by remember { mutableStateOf<FamilyMember?>(null) }
    var addChildDraft by remember { mutableStateOf<FamilyMember?>(null) }

    val byId = remember(members) { members.associateBy { it.id } }

    // When navigated from Relationship Finder overlay with a connecting path, show Tree Format cleanly
    LaunchedEffect(externalHighlightedPathIds) {
        if (externalHighlightedPathIds.isNotEmpty()) {
            treeViewMode = 2
            treeSearchQuery = ""
            selectedBranch = null
            highlightMyLineage = false
            localPathHighlightIds = emptySet()
            localPathHighlightLabel = null
            listState.animateScrollToItem(0)
        }
    }

    // Strict match for the logged-in user's own profile card ("તમે" Royal Golden Border)
    val loggedInUserMember = remember(members, currentUserEmail, currentUserName) {
        FamilyTreeGraphBuilder.findLoggedInUserMember(
            members = members,
            currentUserEmail = currentUserEmail,
            currentUserName = currentUserName
        )
    }

    // Auto-detect default member for "મારી વંશાવળી"
    val defaultUserMember = remember(members, currentUserEmail, currentUserName) {
        FamilyTreeGraphBuilder.findDefaultUserMember(
            members = members,
            currentUserEmail = currentUserEmail,
            currentUserName = currentUserName
        )
    }

    val activeLineageTarget = remember(lineageTargetMemberId, defaultUserMember, byId) {
        lineageTargetMemberId?.let { byId[it] } ?: defaultUserMember
    }

    val activeRelationPathIds = remember(externalHighlightedPathIds, localPathHighlightIds) {
        if (externalHighlightedPathIds.isNotEmpty()) externalHighlightedPathIds else localPathHighlightIds
    }
    val activeRelationPathLabel = externalHighlightLabel ?: localPathHighlightLabel

    val highlightedLineageIds = remember(highlightMyLineage, activeLineageTarget, members, activeRelationPathIds) {
        when {
            activeRelationPathIds.isNotEmpty() -> activeRelationPathIds
            highlightMyLineage && activeLineageTarget != null ->
                FamilyTreeGraphBuilder.computeAncestralLineageIds(activeLineageTarget.id, members)
            else -> emptySet()
        }
    }

    val filteredMembers = remember(members, selectedBranch, treeSearchQuery) {
        val q = treeSearchQuery.trim().lowercase()
        members.filter { m ->
            val branchMatch = selectedBranch == null || m.branchName.trim() == selectedBranch
            val queryMatch = q.isEmpty() ||
                m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.branchName.lowercase().contains(q) ||
                m.village.lowercase().contains(q) ||
                m.city.lowercase().contains(q)
            branchMatch && queryMatch
        }
    }

    val treeGraph = remember(filteredMembers, members) {
        FamilyTreeGraphBuilder.build(
            filteredMembers = filteredMembers,
            allMembers = members
        )
    }

    if (relationshipFinderOnly) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                RelationshipFinderSection(
                    language = language,
                    members = members,
                    currentUserName = currentUserName,
                    currentUserEmail = currentUserEmail,
                    onOpenMemberProfile = onOpenMemberProfile,
                    onHighlightPathInTree = onHighlightPathInTree
                )
            }
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header + Directory Shortcut
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = VamshvrukshIcons.TreesFilled,
                            contentDescription = if (isGu) "વંશવૃક્ષ" else "Family Tree",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(24.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isGu) "વંશવૃક્ષ" else "Vamshvruksh",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isGu) "બગલા પરિવારની પેઢીગત વંશાવળી" else "Bagla Parivar Lineage",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (onOpenDirectory != null) {
                    FilledTonalButton(
                        onClick = onOpenDirectory,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("tree_open_directory_btn")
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
        }

        // 2. Family Stats Strip: કુલ પેઢીઓ | કુલ સભ્યો | કુલ શાખાઓ
        item {
            FamilyStatsStrip(
                totalGenerations = treeGraph.totalGenerations,
                totalMembers = treeGraph.totalMembers,
                totalBranches = treeGraph.totalBranches,
                language = language
            )
        }

        // 2b. Active Relationship Path Highlight Banner (when jumped from સંબંધ શોધક)
        if (activeRelationPathIds.isNotEmpty()) {
            item(key = "active_relation_path_banner") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LineageGlowGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.4.dp, LineageGlowGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tree_relation_path_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Highlighted Path",
                            tint = LineageGlowGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGu) "સંબંધ માર્ગ હાઈલાઈટ" else "Relationship Path Highlighted",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = LineageGlowGold
                            )
                            if (!activeRelationPathLabel.isNullOrBlank()) {
                                Text(
                                    text = activeRelationPathLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                localPathHighlightIds = emptySet()
                                localPathHighlightLabel = null
                                onClearExternalHighlight?.invoke()
                            },
                            modifier = Modifier.testTag("clear_relation_highlight_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isGu) "હાઈલાઈટ દૂર કરો" else "Clear highlight"
                            )
                        }
                    }
                }
            }
        }

        // 3. Three View Modes Segmented Switcher: ઊભું | આડું | ટ્રી ફોર્મેટ
        item {
            val modeLabels = if (isGu) {
                listOf("ઊભું", "આડું", "ટ્રી ફોર્મેટ")
            } else {
                listOf("Vertical", "Horizontal", "Tree Format")
            }
            val modeTags = listOf("tree_mode_vertical", "tree_mode_horizontal", "tree_mode_classic")

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tree_view_mode_switcher")
            ) {
                modeLabels.forEachIndexed { index, label ->
                    SegmentedButton(
                        selected = treeViewMode == index,
                        onClick = { treeViewMode = index },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = modeLabels.size
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag(modeTags[index])
                    ) {
                        Text(
                            text = label,
                            fontWeight = if (treeViewMode == index) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. "મારી વંશાવળી" (Highlight My Lineage) + Color Coding Legend
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = highlightMyLineage && activeRelationPathIds.isEmpty(),
                        onClick = {
                            if (members.isNotEmpty()) {
                                localPathHighlightIds = emptySet()
                                localPathHighlightLabel = null
                                onClearExternalHighlight?.invoke()
                                highlightMyLineage = !highlightMyLineage
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "My Lineage",
                                tint = if (highlightMyLineage && activeRelationPathIds.isEmpty()) Color.White else LineageGlowGold,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = if (isGu) "મારી વંશાવળી" else "My Lineage",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LineageGlowGold,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier
                            .height(42.dp)
                            .testTag("my_lineage_highlight_button")
                    )

                    if (highlightMyLineage && activeRelationPathIds.isEmpty() && activeLineageTarget != null) {
                        Box {
                            FilterChip(
                                selected = false,
                                onClick = { showLineageMemberPicker = true },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.PersonSearch,
                                        contentDescription = "Choose member",
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = activeLineageTarget.displayName(language),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier
                                    .height(42.dp)
                                    .testTag("lineage_target_picker")
                            )

                            DropdownMenu(
                                expanded = showLineageMemberPicker,
                                onDismissRequest = { showLineageMemberPicker = false }
                            ) {
                                members.sortedBy { it.generation }.forEach { m ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "${m.respectfulDisplayName(language)} (${if (isGu) "પેઢી" else "Gen"} ${m.generation})"
                                            )
                                        },
                                        onClick = {
                                            lineageTargetMemberId = m.id
                                            highlightMyLineage = true
                                            showLineageMemberPicker = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Compact elder-friendly color legend (પુરુષ • સ્ત્રી • સ્વ. પૂર્વજ • તમે)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tree_color_legend_row"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LegendDot(
                        color = Color(0xFF0E7490),
                        label = if (isGu) "પુરુષ" else "Male"
                    )
                    LegendDot(
                        color = FemaleNaturalBgLight,
                        borderColor = FemaleNaturalBorderLight,
                        label = if (isGu) "સ્ત્રી" else "Female"
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        DeceasedGoldenBadge(isGu = isGu)
                        Text(
                            text = if (isGu) "પૂર્વજ" else "Late",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (loggedInUserMember != null) {
                        LegendDot(
                            color = RoyalUserGold,
                            borderColor = Color(0xFF9F7514),
                            label = if (isGu) "તમે" else "You"
                        )
                    }
                }
            }
        }

        // 5. Search & Branch Filter Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = treeSearchQuery,
                    onValueChange = { treeSearchQuery = it },
                    placeholder = {
                        Text(if (isGu) "વંશવૃક્ષમાં સભ્યનું નામ શોધો..." else "Search member in tree...")
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (treeSearchQuery.isNotBlank()) {
                            IconButton(onClick = { treeSearchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tree_search_input")
                )

                if (branches.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = selectedBranch == null,
                                onClick = { selectedBranch = null },
                                label = { Text(if (isGu) "બધી શાખા" else "All Branches") },
                                modifier = Modifier.testTag("tree_branch_all")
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

        // 6. Active Tree Content (Empty State OR Mode 0 / Mode 1 / Mode 2)
        if (filteredMembers.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = VamshvrukshIcons.TreesFilled,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = if (isGu) "આ ફિલ્ટરમાં કોઈ સભ્ય મળ્યો નથી." else "No family members found for this filter.",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isGu) "સભ્ય ઉમેરો અથવા અન્ય શાખા પસંદ કરો." else "Add members or clear the branch filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            when (treeViewMode) {
                0 -> {
                    // === MODE 0: ઊભું (Vertical Generation List with Couple Cards) ===
                    treeGraph.generationGroups.forEach { (gen, coupleUnits) ->
                        item(key = "gen_header_$gen") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = if (isGu) "પેઢી $gen" else "Gen $gen",
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Text(
                                    text = generationTitle(gen, isGu),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                val memberCountInGen = coupleUnits.sumOf { if (it.spouse != null) 2 else 1 }
                                Text(
                                    text = if (isGu) "$memberCountInGen સભ્ય" else "$memberCountInGen",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        items(coupleUnits, key = { "vert_${gen}_${it.id}" }) { unit ->
                            CoupleTreeCard(
                                unit = unit,
                                language = language,
                                highlightedLineageIds = highlightedLineageIds,
                                onMemberClick = { tapped -> quickActionMember = tapped },
                                fillFullWidth = true,
                                compactTreeNode = false,
                                currentUserMemberId = loggedInUserMember?.id
                            )
                        }
                    }
                }

                1 -> {
                    // === MODE 1: આડું (Horizontal Branch Flow with + / - Collapse Toggles) ===
                    item(key = "horizontal_branch_flow") {
                        HorizontalBranchFlowCanvas(
                            roots = treeGraph.roots,
                            language = language,
                            highlightedLineageIds = highlightedLineageIds,
                            collapsedUnitIds = collapsedUnitIds,
                            onToggleCollapse = { unitId ->
                                collapsedUnitIds = if (unitId in collapsedUnitIds) {
                                    collapsedUnitIds - unitId
                                } else {
                                    collapsedUnitIds + unitId
                                }
                            },
                            onMemberClick = { tapped -> quickActionMember = tapped },
                            isFullScreen = false,
                            onToggleFullScreen = { isFullScreenTree = true },
                            currentUserMemberId = loggedInUserMember?.id
                        )
                    }
                }

                else -> {
                    // === MODE 2: ટ્રી ફોર્મેટ (Classic Top-Down Visual Tree with Pinch-Zoom & Pan) ===
                    item(key = "classic_top_down_tree") {
                        ClassicTopDownVisualTreeCanvas(
                            roots = treeGraph.roots,
                            language = language,
                            highlightedLineageIds = highlightedLineageIds,
                            onMemberClick = { tapped -> quickActionMember = tapped },
                            isFullScreen = false,
                            onToggleFullScreen = { isFullScreenTree = true },
                            currentUserMemberId = loggedInUserMember?.id
                        )
                    }
                }
            }
        }

        // 7. Rich Gujarati Relationship Finder Section cleanly below the tree
        item(key = "relationship_finder_section") {
            Spacer(Modifier.height(4.dp))
            RelationshipFinderSection(
                language = language,
                members = members,
                currentUserName = currentUserName,
                currentUserEmail = currentUserEmail,
                onOpenMemberProfile = onOpenMemberProfile,
                onHighlightPathInTree = { pathIds, label ->
                    onClearExternalHighlight?.invoke()
                    localPathHighlightIds = pathIds
                    localPathHighlightLabel = label
                    highlightMyLineage = false
                    treeSearchQuery = ""
                    selectedBranch = null
                    treeViewMode = 2
                    coroutineScope.launch {
                        listState.animateScrollToItem(0)
                    }
                }
            )
        }
    }

    // Full-Screen Interactive Modal for Horizontal or Top-Down Tree Mode
    if (isFullScreenTree && filteredMembers.isNotEmpty()) {
        val modalTitle = when (treeViewMode) {
            1 -> if (isGu) "આડું વંશવૃક્ષ (ફુલ સ્ક્રીન)" else "Horizontal Tree (Full Screen)"
            else -> if (isGu) "વંશવૃક્ષ ટ્રી ફોર્મેટ (ફુલ સ્ક્રીન)" else "Visual Family Tree (Full Screen)"
        }
        FullScreenTreeModal(
            title = modalTitle,
            language = language,
            onDismiss = { isFullScreenTree = false }
        ) {
            if (treeViewMode == 1) {
                HorizontalBranchFlowCanvas(
                    roots = treeGraph.roots,
                    language = language,
                    highlightedLineageIds = highlightedLineageIds,
                    collapsedUnitIds = collapsedUnitIds,
                    onToggleCollapse = { unitId ->
                        collapsedUnitIds = if (unitId in collapsedUnitIds) {
                            collapsedUnitIds - unitId
                        } else {
                            collapsedUnitIds + unitId
                        }
                    },
                    onMemberClick = { tapped -> quickActionMember = tapped },
                    isFullScreen = true,
                    onToggleFullScreen = { isFullScreenTree = false },
                    currentUserMemberId = loggedInUserMember?.id
                )
            } else {
                ClassicTopDownVisualTreeCanvas(
                    roots = treeGraph.roots,
                    language = language,
                    highlightedLineageIds = highlightedLineageIds,
                    onMemberClick = { tapped -> quickActionMember = tapped },
                    isFullScreen = true,
                    onToggleFullScreen = { isFullScreenTree = false },
                    currentUserMemberId = loggedInUserMember?.id
                )
            }
        }
    }

    // Interactive Quick-Action Bottom Sheet when tapping any member card
    quickActionMember?.let { selectedMember ->
        MemberQuickActionBottomSheet(
            member = selectedMember,
            allMembers = members,
            language = language,
            isLineageHighlighted = highlightMyLineage && activeLineageTarget?.id == selectedMember.id,
            onDismiss = { quickActionMember = null },
            onViewFullProfile = { memberId ->
                isFullScreenTree = false
                onOpenMemberProfile(memberId)
            },
            onAddChild = { parent ->
                isFullScreenTree = false
                addChildDraft = FamilyTreeGraphBuilder.createChildDraftForParent(parent, members)
            },
            onHighlightLineage = { member ->
                localPathHighlightIds = emptySet()
                localPathHighlightLabel = null
                onClearExternalHighlight?.invoke()
                lineageTargetMemberId = member.id
                highlightMyLineage = true
            }
        )
    }

    // "+ સંતાન ઉમેરો" (Add Child) Registration Dialog with parent pre-selected
    addChildDraft?.let { childDraft ->
        if (onSaveMember != null) {
            MemberRegistrationDialog(
                initial = childDraft,
                allMembers = members,
                language = language,
                onDismiss = { addChildDraft = null },
                onSave = { savedChild ->
                    addChildDraft = null
                    onSaveMember(savedChild) {}
                }
            )
        }
    }
}

@Composable
private fun LegendDot(
    color: Color,
    label: String,
    borderColor: Color? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(color)
                .then(
                    if (borderColor != null) {
                        Modifier.border(1.5.dp, borderColor, CircleShape)
                    } else {
                        Modifier
                    }
                )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun generationTitle(gen: Int, isGu: Boolean): String = if (isGu) {
    when (gen) {
        1 -> "મૂળ પૂર્વજ (પ્રથમ પેઢી)"
        2 -> "બીજી પેઢી"
        3 -> "ત્રીજી પેઢી"
        4 -> "ચોથી પેઢી"
        5 -> "પાંચમી પેઢી"
        else -> "પેઢી $gen"
    }
} else {
    when (gen) {
        1 -> "Root Ancestors (Gen 1)"
        else -> "Generation $gen"
    }
}

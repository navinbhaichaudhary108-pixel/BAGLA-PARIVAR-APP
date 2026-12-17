package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.FamilyHierarchyHelper
import com.example.ui.components.BotanicalDeepText
import com.example.ui.components.BotanicalMossMuted
import com.example.ui.components.BotanicalSageBorder
import com.example.ui.components.BotanicalSageTint
import com.example.ui.components.FamilyProfileEditorDialog
import com.example.ui.components.LinkBranchToAncestorDialog
import com.example.ui.components.LocationPinOnDarkAccent
import com.example.ui.components.MapPinIcon
import com.example.ui.components.UnlinkedVillageBranchesSection
import com.example.ui.components.VamshvrukshIcons
import com.example.ui.components.formatDeduplicatedVillageLocation
import com.example.ui.components.toGujaratiDigits
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import kotlinx.coroutines.launch

private val ProfileAntiqueGold = Color(0xFFC5A059)
private val ProfileBrightGold = Color(0xFFF6DE96)
private val ProfileSoftSagePill = Color(0xFFF4F8F5)
private val ProfileCardBorder = Color(0xFFE2E8E4)

private enum class HierarchyLevelFilter {
    ALL,
    MAIN_BRANCH_ONLY,
    SUB_FAMILY_ONLY
}

/**
 * Upgraded 3-Level Hierarchical Family Profile & Heritage Screen:
 * - Level 1 (Master Tree): બગલા પરિવાર મુખ્ય વંશવૃક્ષ with crisp gold vector tree logo & 4 interactive stat tiles
 * - Compact Search & Horizontal Village Filter Bar directly below Level 1
 * - Level 2 (Main Branch): e.g., ગોવદાભાઈ શાખા (Main Branch Header + quick "+ ઉપ-પરિવાર")
 * - Level 3 (Independent Sub-Family Profiles): Uniform 26dp badges, head portrait, expandable soft-sage member pills,
 *   and one-tap "🌳 વંશવૃક્ષ જુઓ" jump into the family tree
 * - Unlinked Village Branches ("🔍 વડવા કડી શોધમાં (અન્ય ગામ શાખાઓ)") with oral history clues & Admin Link action.
 */
@Composable
fun FamilyProfileScreen(
    profiles: List<FamilyProfile>,
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    language: AppLanguage,
    isAdmin: Boolean = true,
    onBack: () -> Unit,
    onSaveProfile: (FamilyProfile, () -> Unit) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onOpenMember: (String) -> Unit,
    onLinkBranchToAncestor: ((FamilyProfile, FamilyMember, String, String?, () -> Unit) -> Unit)? = null,
    onOpenTree: ((FamilyProfile, List<FamilyMember>) -> Unit)? = null
) {
    BackHandler { onBack() }

    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val screenBg = if (isDark) MaterialTheme.colorScheme.background else HomeCreamBackground
    val cardBg = if (isDark) HomeCardDarkSurface else Color.White
    val borderCol = if (isDark) MaterialTheme.colorScheme.outlineVariant else ProfileCardBorder
    val accentSage = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var editingProfile by remember { mutableStateOf<FamilyProfile?>(null) }
    var presetMainBranchName by remember { mutableStateOf("") }
    var presetParentProfileId by remember { mutableStateOf("") }
    var presetUnlinked by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var linkingBranchProfile by remember { mutableStateOf<FamilyProfile?>(null) }
    var showAllMembersDialog by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedVillage by remember { mutableStateOf<String?>(null) }
    var levelFilter by remember { mutableStateOf(HierarchyLevelFilter.ALL) }

    val hierarchyOverview = remember(profiles, members) {
        FamilyHierarchyHelper.buildHierarchyOverview(profiles, members)
    }

    val villageOptions = remember(members, profiles) {
        FamilyHierarchyHelper.extractAllVillages(members, profiles)
    }

    val filteredGroups = remember(
        hierarchyOverview,
        members,
        searchQuery,
        selectedVillage,
        levelFilter
    ) {
        val q = searchQuery.trim().lowercase()
        val village = selectedVillage?.trim().orEmpty()

        fun matchesProfile(profile: FamilyProfile): Boolean {
            val scopedMembers by lazy { FamilyHierarchyHelper.resolveMembersForProfile(profile, members) }
            val villageMatches = if (village.isBlank()) {
                true
            } else {
                profile.mainVillage.equals(village, ignoreCase = true) ||
                    profile.currentLocation.contains(village, ignoreCase = true) ||
                    scopedMembers.any {
                        it.village.equals(village, ignoreCase = true) ||
                            it.city.equals(village, ignoreCase = true)
                    }
            }
            if (!villageMatches) return false

            if (q.isBlank()) return true
            val profileHit = profile.familyName.lowercase().contains(q) ||
                profile.gujaratiFamilyName.lowercase().contains(q) ||
                profile.familyCode.lowercase().contains(q) ||
                profile.subFamilyCode.lowercase().contains(q) ||
                profile.resolvedMainBranchName().lowercase().contains(q) ||
                profile.mainVillage.lowercase().contains(q) ||
                profile.currentLocation.lowercase().contains(q) ||
                profile.headMemberName.lowercase().contains(q) ||
                profile.parentAncestorName.lowercase().contains(q)
            if (profileHit) return true
            return scopedMembers.any { m ->
                m.fullName.lowercase().contains(q) ||
                    m.gujaratiName.lowercase().contains(q) ||
                    m.memberCode.lowercase().contains(q) ||
                    m.village.lowercase().contains(q)
            }
        }

        hierarchyOverview.mainBranchGroups.mapNotNull { group ->
            val branchMatches = q.isBlank() || group.branchName.lowercase().contains(q)
            val mainMatch = when (levelFilter) {
                HierarchyLevelFilter.SUB_FAMILY_ONLY -> null
                HierarchyLevelFilter.ALL, HierarchyLevelFilter.MAIN_BRANCH_ONLY -> {
                    group.mainBranchProfile?.takeIf { matchesProfile(it) || (q.isNotBlank() && branchMatches && village.isBlank()) }
                }
            }
            val subMatches = when (levelFilter) {
                HierarchyLevelFilter.MAIN_BRANCH_ONLY -> emptyList()
                HierarchyLevelFilter.ALL, HierarchyLevelFilter.SUB_FAMILY_ONLY -> {
                    group.subFamilyProfiles.filter { matchesProfile(it) || (q.isNotBlank() && branchMatches && village.isBlank()) }
                }
            }
            val includeBranch = when (levelFilter) {
                HierarchyLevelFilter.MAIN_BRANCH_ONLY -> {
                    mainMatch != null || (village.isBlank() && branchMatches)
                }
                HierarchyLevelFilter.SUB_FAMILY_ONLY -> subMatches.isNotEmpty()
                HierarchyLevelFilter.ALL -> {
                    mainMatch != null || subMatches.isNotEmpty() || (village.isBlank() && branchMatches)
                }
            }
            if (includeBranch) {
                group.copy(
                    mainBranchProfile = mainMatch,
                    subFamilyProfiles = subMatches
                )
            } else {
                null
            }
        }
    }

    val filteredUnlinkedBranches = remember(
        hierarchyOverview.unlinkedBranches,
        members,
        searchQuery,
        selectedVillage,
        levelFilter
    ) {
        if (levelFilter == HierarchyLevelFilter.SUB_FAMILY_ONLY) {
            emptyList()
        } else {
            val q = searchQuery.trim().lowercase()
            val village = selectedVillage?.trim().orEmpty()
            hierarchyOverview.unlinkedBranches.filter { branch ->
                val vOk = village.isBlank() ||
                    branch.mainVillage.equals(village, ignoreCase = true) ||
                    branch.currentLocation.contains(village, ignoreCase = true)
                val qOk = q.isBlank() ||
                    branch.familyName.lowercase().contains(q) ||
                    branch.gujaratiFamilyName.lowercase().contains(q) ||
                    branch.mainVillage.lowercase().contains(q) ||
                    branch.familyCode.lowercase().contains(q) ||
                    branch.ancestorClues.lowercase().contains(q) ||
                    FamilyHierarchyHelper.resolveMembersForProfile(branch, members).any { m ->
                        m.fullName.lowercase().contains(q) || m.gujaratiName.lowercase().contains(q)
                    }
                vOk && qOk
            }
        }
    }

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedVillage != null ||
        levelFilter != HierarchyLevelFilter.ALL

    Scaffold(
        containerColor = screenBg,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { inner ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .background(screenBg),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("family_profile_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = if (isDark) MaterialTheme.colorScheme.onSurface else BotanicalDeepText
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "પરિવાર પ્રોફાઇલ અને વારસો" else "Family Profiles & Heritage",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) RoyalSageGreenDarkAccent else BotanicalDeepText
                        )
                        Text(
                            text = if (isGu) "એક પરિવાર – બહુ-ગામ શાખાઓ – એક ડિજિટલ વારસો"
                            else "One Family • Multi-Village Branches • Digital Heritage",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted
                        )
                    }
                    IconButton(
                        onClick = {
                            editingProfile = null
                            presetMainBranchName = ""
                            presetParentProfileId = ""
                            presetUnlinked = false
                            showCreateDialog = true
                        },
                        modifier = Modifier.testTag("add_family_profile_header_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = if (isGu) "નવી શાખા ઉમેરો" else "Add Family Profile",
                            tint = accentSage
                        )
                    }
                }
            }

            // LEVEL 1: Master Tree Summary Card ("બગલા પરિવાર મુખ્ય વંશવૃક્ષ")
            item(key = "level_1_master_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RoyalSageGreen,
                    border = BorderStroke(1.2.dp, ProfileAntiqueGold.copy(alpha = 0.78f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("master_tree_hierarchy_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.2.dp, ProfileAntiqueGold),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = VamshvrukshIcons.TreesFilled,
                                        contentDescription = null,
                                        tint = ProfileBrightGold,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGu) "સ્તર ૧ • મુખ્ય વંશવૃક્ષ" else "LEVEL 1 • MASTER TREE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ProfileBrightGold
                                )
                                Text(
                                    text = if (isGu) "બગલા પરિવાર મુખ્ય વંશવૃક્ષ" else "Bagla Parivar Master Tree",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.5.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HierarchyStatBadge(
                                value = if (isGu) toGujaratiDigits(hierarchyOverview.totalVillages) else "${hierarchyOverview.totalVillages}",
                                label = if (isGu) "ગામ" else "Villages",
                                selected = selectedVillage != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_tile_villages"),
                                onClick = {
                                    levelFilter = HierarchyLevelFilter.ALL
                                    selectedVillage = if (selectedVillage != null) {
                                        null
                                    } else {
                                        villageOptions.firstOrNull()?.first
                                    }
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(2)
                                    }
                                }
                            )
                            HierarchyStatBadge(
                                value = if (isGu) toGujaratiDigits(hierarchyOverview.mainBranchGroups.size) else "${hierarchyOverview.mainBranchGroups.size}",
                                label = if (isGu) "મુખ્ય શાખા" else "Branches",
                                selected = levelFilter == HierarchyLevelFilter.MAIN_BRANCH_ONLY,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_tile_branches"),
                                onClick = {
                                    levelFilter = if (levelFilter == HierarchyLevelFilter.MAIN_BRANCH_ONLY) {
                                        HierarchyLevelFilter.ALL
                                    } else {
                                        HierarchyLevelFilter.MAIN_BRANCH_ONLY
                                    }
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(if (profiles.isEmpty()) 2 else 3)
                                    }
                                }
                            )
                            HierarchyStatBadge(
                                value = if (isGu) toGujaratiDigits(hierarchyOverview.totalSubFamilies) else "${hierarchyOverview.totalSubFamilies}",
                                label = if (isGu) "ઉપ-પરિવાર" else "Sub-Families",
                                selected = levelFilter == HierarchyLevelFilter.SUB_FAMILY_ONLY,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_tile_subfamilies"),
                                onClick = {
                                    levelFilter = if (levelFilter == HierarchyLevelFilter.SUB_FAMILY_ONLY) {
                                        HierarchyLevelFilter.ALL
                                    } else {
                                        HierarchyLevelFilter.SUB_FAMILY_ONLY
                                    }
                                    coroutineScope.launch {
                                        listState.animateScrollToItem(if (profiles.isEmpty()) 2 else 3)
                                    }
                                }
                            )
                            HierarchyStatBadge(
                                value = if (isGu) toGujaratiDigits(members.size) else "${members.size}",
                                label = if (isGu) "કુલ સભ્યો" else "Members",
                                selected = showAllMembersDialog,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("stat_tile_members"),
                                onClick = {
                                    showAllMembersDialog = true
                                }
                            )
                        }
                    }
                }
            }

            // Sleek Compact Search & Horizontal Village Filter Row
            item(key = "search_and_village_filter_row") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("family_profile_search_filter_section"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        placeholder = {
                            Text(
                                text = if (isGu) "શાખા, ઉપ-પરિવાર કે સભ્ય શોધો..." else "Search branch, sub-family, or member...",
                                fontSize = 13.5.sp,
                                color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = accentSage,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("family_profile_search_clear")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = if (isGu) "શોધ સાફ કરો" else "Clear search",
                                        tint = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = cardBg,
                            unfocusedContainerColor = cardBg,
                            focusedBorderColor = accentSage,
                            unfocusedBorderColor = borderCol,
                            focusedTextColor = if (isDark) MaterialTheme.colorScheme.onSurface else BotanicalDeepText,
                            unfocusedTextColor = if (isDark) MaterialTheme.colorScheme.onSurface else BotanicalDeepText
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("family_profile_search_input")
                    )

                    if (villageOptions.isNotEmpty() || levelFilter != HierarchyLevelFilter.ALL) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            item(key = "village_filter_all") {
                                val allSelected = selectedVillage == null && levelFilter == HierarchyLevelFilter.ALL
                                VillageFilterPill(
                                    label = if (isGu) "બધા" else "All",
                                    selected = allSelected,
                                    isDark = isDark,
                                    onClick = {
                                        selectedVillage = null
                                        levelFilter = HierarchyLevelFilter.ALL
                                    },
                                    modifier = Modifier.testTag("village_chip_all")
                                )
                            }
                            if (levelFilter != HierarchyLevelFilter.ALL) {
                                item(key = "active_level_filter_chip") {
                                    val filterText = when (levelFilter) {
                                        HierarchyLevelFilter.MAIN_BRANCH_ONLY ->
                                            if (isGu) "🌿 ફક્ત મુખ્ય શાખા ✕" else "🌿 Main Branches ✕"
                                        HierarchyLevelFilter.SUB_FAMILY_ONLY ->
                                            if (isGu) "🏠 ફક્ત ઉપ-પરિવાર ✕" else "🏠 Sub-Families ✕"
                                        HierarchyLevelFilter.ALL -> ""
                                    }
                                    VillageFilterPill(
                                        label = filterText,
                                        selected = true,
                                        isDark = isDark,
                                        onClick = { levelFilter = HierarchyLevelFilter.ALL },
                                        modifier = Modifier.testTag("active_level_filter_chip")
                                    )
                                }
                            }
                            items(villageOptions, key = { "village_chip_${it.first}" }) { (villageName, memberCount) ->
                                val isSelected = selectedVillage.equals(villageName, ignoreCase = true)
                                val label = if (isGu) {
                                    "🏡 $villageName (${toGujaratiDigits(memberCount)})"
                                } else {
                                    "🏡 $villageName ($memberCount)"
                                }
                                VillageFilterPill(
                                    label = label,
                                    selected = isSelected,
                                    isDark = isDark,
                                    onClick = {
                                        selectedVillage = if (isSelected) null else villageName
                                    },
                                    modifier = Modifier.testTag("village_chip_$villageName")
                                )
                            }
                        }
                    }
                }
            }

            // Empty state if no profiles exist yet
            if (profiles.isEmpty()) {
                item(key = "empty_profiles") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Groups,
                                contentDescription = null,
                                tint = accentSage,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (isGu) "તમારી શાખા કે ઉપ-પરિવાર પ્રોફાઇલ બનાવો" else "Create Your Branch or Sub-Family Profile",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) MaterialTheme.colorScheme.onSurface else BotanicalDeepText
                            )
                            Text(
                                text = if (isGu) {
                                    "એક જ મુખ્ય શાખા (દા.ત. ગોવદાભાઈ શાખા) હેઠળ દરેક કુટુંબ (જેમ કે જગશીભાઈ પરિવાર, ભીખાભાઈ પરિવાર) પોતાની અલગ પ્રોફાઇલ બનાવી શકે છે, અને અન્ય ગામની સ્વતંત્ર શાખાઓ પણ ઉમેરી શકાય છે."
                                } else {
                                    "Create Level 2 Main Branch profiles, independent Level 3 Sub-Family profiles, or Unlinked Village Branches."
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                                color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        editingProfile = null
                                        presetMainBranchName = ""
                                        presetParentProfileId = ""
                                        presetUnlinked = false
                                        showCreateDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalSageGreen,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(if (isGu) "+ શાખા / પરિવાર" else "+ New Profile", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        editingProfile = null
                                        presetMainBranchName = ""
                                        presetParentProfileId = ""
                                        presetUnlinked = true
                                        showCreateDialog = true
                                    },
                                    border = BorderStroke(1.2.dp, accentSage),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text(
                                        if (isGu) "🌿 અન્ય ગામ શાખા" else "🌿 Village Branch",
                                        fontWeight = FontWeight.Bold,
                                        color = accentSage
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (filteredGroups.isEmpty() && filteredUnlinkedBranches.isEmpty() && hasActiveFilters) {
                item(key = "empty_filtered_profiles") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, borderCol)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = accentSage,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (isGu) "કોઈ મેળ ખાતી શાખા કે ઉપ-પરિવાર મળ્યા નથી" else "No matching branches or sub-families found",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) MaterialTheme.colorScheme.onSurface else BotanicalDeepText
                            )
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedVillage = null
                                    levelFilter = HierarchyLevelFilter.ALL
                                },
                                border = BorderStroke(1.dp, accentSage),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = if (isGu) "બધા ફિલ્ટર સાફ કરો" else "Clear All Filters",
                                    fontWeight = FontWeight.Bold,
                                    color = accentSage
                                )
                            }
                        }
                    }
                }
            } else {
                // LEVEL 2 (Main Branch Groups) -> LEVEL 3 (Nested Independent Sub-Family Profiles)
                filteredGroups.forEach { group ->
                    item(key = "branch_group_header_${group.branchName}") {
                        MainBranchSectionHeader(
                            branchName = group.branchName,
                            memberCount = group.totalMembersInBranch,
                            subFamilyCount = group.subFamilyProfiles.size,
                            language = language,
                            onAddSubFamily = {
                                editingProfile = null
                                presetMainBranchName = group.branchName
                                presetParentProfileId = group.mainBranchProfile?.id.orEmpty()
                                presetUnlinked = false
                                showCreateDialog = true
                            }
                        )
                    }

                    // Optional Level 2 Main Branch Profile Card
                    group.mainBranchProfile?.let { mainProfile ->
                        item(key = "main_profile_${mainProfile.id}") {
                            FamilyProfileCard(
                                profile = mainProfile,
                                allMembers = members,
                                allEvents = events,
                                language = language,
                                isNestedSubFamily = false,
                                onEdit = {
                                    editingProfile = mainProfile
                                    presetMainBranchName = ""
                                    presetParentProfileId = ""
                                    presetUnlinked = false
                                    showCreateDialog = true
                                },
                                onDelete = { onDeleteProfile(mainProfile.id) },
                                onOpenMember = onOpenMember,
                                onOpenTree = onOpenTree
                            )
                        }
                    }

                    // Level 3 Independent Sub-Family Profile Cards under this Main Branch
                    items(group.subFamilyProfiles, key = { "sub_profile_${it.id}" }) { subProfile ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(start = 8.dp, top = 12.dp, end = 10.dp)
                                    .width(3.dp)
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(if (isDark) Color(0xFF3A6A53) else BotanicalSageBorder)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                FamilyProfileCard(
                                    profile = subProfile,
                                    allMembers = members,
                                    allEvents = events,
                                    language = language,
                                    isNestedSubFamily = true,
                                    onEdit = {
                                        editingProfile = subProfile
                                        presetMainBranchName = ""
                                        presetParentProfileId = ""
                                        presetUnlinked = false
                                        showCreateDialog = true
                                    },
                                    onDelete = { onDeleteProfile(subProfile.id) },
                                    onOpenMember = onOpenMember,
                                    onOpenTree = onOpenTree
                                )
                            }
                        }
                    }
                }
            }

            // Unlinked Village Branches Discovery Section ("🔍 વડવા કડી શોધમાં (અન્ય ગામ શાખાઓ)")
            if (!hasActiveFilters || filteredUnlinkedBranches.isNotEmpty()) {
                item(key = "unlinked_branches_section") {
                    UnlinkedVillageBranchesSection(
                        unlinkedBranches = if (hasActiveFilters) filteredUnlinkedBranches else hierarchyOverview.unlinkedBranches,
                        allMembers = members,
                        language = language,
                        isAdmin = isAdmin,
                        onLinkToAncestor = { branch -> linkingBranchProfile = branch },
                        onViewBranchInTree = onOpenTree?.let { openTree ->
                            { branch ->
                                val scoped = FamilyHierarchyHelper.resolveMembersForProfile(branch, members)
                                openTree(branch, scoped)
                            }
                        },
                        onAddUnlinkedBranch = {
                            editingProfile = null
                            presetMainBranchName = ""
                            presetParentProfileId = ""
                            presetUnlinked = true
                            showCreateDialog = true
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAllMembersDialog) {
        FamilyAllMembersQuickDialog(
            members = members,
            language = language,
            onDismiss = { showAllMembersDialog = false },
            onSelectMember = { memberId ->
                showAllMembersDialog = false
                onOpenMember(memberId)
            }
        )
    }

    if (showCreateDialog) {
        FamilyProfileEditorDialog(
            initial = editingProfile,
            allProfiles = profiles,
            allMembers = members,
            language = language,
            presetMainBranchName = presetMainBranchName,
            presetParentProfileId = presetParentProfileId,
            presetUnlinked = presetUnlinked,
            onDismiss = { showCreateDialog = false },
            onSave = { updated ->
                onSaveProfile(updated) { showCreateDialog = false }
            }
        )
    }

    linkingBranchProfile?.let { targetBranch ->
        LinkBranchToAncestorDialog(
            branchProfile = targetBranch,
            allMembers = members,
            language = language,
            onDismiss = { linkingBranchProfile = null },
            onConfirmLink = { profile, ancestor, targetBranchName, rootId ->
                if (onLinkBranchToAncestor != null) {
                    onLinkBranchToAncestor(profile, ancestor, targetBranchName, rootId) {
                        linkingBranchProfile = null
                    }
                } else {
                    val linked = profile.copy(
                        linkStatus = FamilyProfile.LINK_STATUS_LINKED,
                        parentAncestorMemberId = ancestor.id,
                        parentAncestorName = ancestor.respectfulDisplayName(AppLanguage.GUJARATI),
                        mainBranchName = targetBranchName.ifBlank { ancestor.branchName }
                    )
                    onSaveProfile(linked) { linkingBranchProfile = null }
                }
            }
        )
    }
}

@Composable
private fun HierarchyStatBadge(
    value: String,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color.White.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.13f),
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.8.dp,
            color = if (selected) ProfileBrightGold else Color.White.copy(alpha = 0.22f)
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 56.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ProfileBrightGold
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.94f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun VillageFilterPill(
    label: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        selected -> RoyalSageGreen
        isDark -> HomeCardDarkSurface
        else -> Color.White
    }
    val borderColor = when {
        selected && isDark -> ProfileAntiqueGold
        selected -> RoyalSageGreen
        isDark -> MaterialTheme.colorScheme.outlineVariant
        else -> ProfileCardBorder
    }
    val textColor = when {
        selected -> Color.White
        isDark -> MaterialTheme.colorScheme.onSurface
        else -> BotanicalDeepText
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MainBranchSectionHeader(
    branchName: String,
    memberCount: Int,
    subFamilyCount: Int,
    language: AppLanguage,
    onAddSubFamily: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color(0xFF1A2D24) else BotanicalSageTint,
        border = BorderStroke(1.dp, if (isDark) Color(0xFF335946) else BotanicalSageBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isGu) "સ્તર ૨ • મુખ્ય શાખા" else "LEVEL 2 • MAIN BRANCH",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) RoyalSageGreenDarkAccent else BotanicalMossMuted
                )
                Text(
                    text = "🌿 $branchName",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) Color.White else BotanicalDeepText
                )
                Text(
                    text = if (isGu) {
                        "${toGujaratiDigits(memberCount)} સભ્યો • ${toGujaratiDigits(subFamilyCount)} ઉપ-પરિવાર"
                    } else {
                        "$memberCount Members • $subFamilyCount Sub-Families"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) Color(0xFFB7DEC8) else BotanicalMossMuted
                )
            }
            Surface(
                onClick = onAddSubFamily,
                shape = RoundedCornerShape(99.dp),
                color = RoyalSageGreen,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 38.dp)
                    .testTag("add_sub_family_under_$branchName")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Filled.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (isGu) "ઉપ-પરિવાર" else "Sub-Family",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilyProfileCard(
    profile: FamilyProfile,
    allMembers: List<FamilyMember>,
    allEvents: List<FamilyEvent>,
    language: AppLanguage,
    isNestedSubFamily: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenMember: (String) -> Unit,
    onOpenTree: ((FamilyProfile, List<FamilyMember>) -> Unit)? = null
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var confirmDelete by remember { mutableStateOf(false) }
    var isMembersExpanded by remember(profile.id) { mutableStateOf(false) }

    val profileMembers = remember(profile, allMembers) {
        FamilyHierarchyHelper.resolveMembersForProfile(profile, allMembers)
    }
    val profileEvents = remember(profile, allEvents) {
        FamilyHierarchyHelper.resolveEventsForProfile(profile, allEvents)
    }

    val headMember = remember(profile, allMembers, profileMembers) {
        profile.headMemberId.takeIf { it.isNotBlank() }?.let { hid ->
            allMembers.firstOrNull { it.id == hid }
        } ?: profile.headMemberName.takeIf { it.isNotBlank() }?.let { hName ->
            allMembers.firstOrNull {
                it.fullName.equals(hName, ignoreCase = true) ||
                    it.gujaratiName.equals(hName, ignoreCase = true)
            }
        } ?: profileMembers.firstOrNull { it.profilePhotoUri.isNotBlank() }
    }
    val avatarUri = remember(profile.logoUri, headMember?.profilePhotoUri) {
        profile.logoUri.takeIf { it.isNotBlank() }
            ?: headMember?.profilePhotoUri?.takeIf { it.isNotBlank() }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("family_profile_card_${profile.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) HomeCardDarkSurface else Color.White
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.outlineVariant else ProfileCardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
        ) {
            // Cover Banner + Tappable Header + Uniform 26dp ID/Level Badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .background(
                        Brush.linearGradient(
                            if (isNestedSubFamily) {
                                listOf(RoyalSageGreen, Color(0xFF2D664D))
                            } else {
                                listOf(Color(0xFF153628), RoyalSageGreen)
                            }
                        )
                    )
                    .clickable(enabled = profileMembers.isNotEmpty()) {
                        isMembersExpanded = !isMembersExpanded
                    }
            ) {
                if (profile.coverPhotoUri.isNotBlank()) {
                    AsyncImage(
                        model = profile.coverPhotoUri,
                        contentDescription = "Family Cover Photo",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.42f))
                    )
                }

                // Top Row: Uniform 26dp ID & Role badges on left + Edit/Delete buttons on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val displayId = profile.effectiveSubId()
                        if (displayId.isNotBlank()) {
                            Surface(
                                color = Color(0xFF143326).copy(alpha = 0.92f),
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, ProfileAntiqueGold),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isNestedSubFamily && profile.subFamilyCode.isNotBlank()) {
                                            "Sub-ID: $displayId"
                                        } else {
                                            "ID: $displayId"
                                        },
                                        color = ProfileBrightGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.20f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isNestedSubFamily) {
                                        if (isGu) "🏠 ઉપ-પરિવાર" else "🏠 Sub-Family"
                                    } else {
                                        if (isGu) "🌿 મુખ્ય શાખા" else "🌿 Main Branch"
                                    },
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onEdit) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "Edit Family Profile",
                                tint = Color.White
                            )
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete Family Profile",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Bottom Header Row: Head's Circular Photo + Title + Location + Expand Indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, end = 12.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, ProfileAntiqueGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!avatarUri.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUri,
                                contentDescription = if (isGu) "પરિવાર વડાનો ફોટો" else "Family Head Photo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Groups,
                                contentDescription = null,
                                tint = RoyalSageGreen,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.displayTitle(language),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val cleanLocation = formatDeduplicatedVillageLocation(
                            mainVillage = profile.mainVillage,
                            currentLocation = profile.currentLocation,
                            isGu = isGu
                        )
                        if (cleanLocation.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MapPinIcon(size = 14.dp, tint = LocationPinOnDarkAccent)
                                Text(
                                    text = cleanLocation,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.95f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (profileMembers.isNotEmpty()) {
                        Icon(
                            imageVector = if (isMembersExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                            contentDescription = if (isMembersExpanded) "Collapse members" else "Expand members",
                            tint = ProfileBrightGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Linked Ancestor & Main Branch Badge Strip with clean "🌳" emblem (no Link icon)
                if (profile.resolvedMainBranchName().isNotBlank() || profile.parentAncestorName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF1C2E25) else ProfileSoftSagePill,
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF2E5442) else ProfileCardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Text(text = "🌳", fontSize = 14.sp)
                            Text(
                                text = buildString {
                                    if (profile.resolvedMainBranchName().isNotBlank()) {
                                        append(if (isGu) "મુખ્ય શાખા: ${profile.resolvedMainBranchName()}" else "Branch: ${profile.resolvedMainBranchName()}")
                                    }
                                    if (profile.parentAncestorName.isNotBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append(if (isGu) "વડવા: ${profile.parentAncestorName}" else "Ancestor: ${profile.parentAncestorName}")
                                    }
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFC4EED6) else BotanicalDeepText
                            )
                        }
                    }
                }

                if (profile.introduction.isNotBlank()) {
                    Text(
                        text = profile.introduction,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        color = if (isDark) MaterialTheme.colorScheme.onSurface else BotanicalDeepText
                    )
                }
                if (profile.history.isNotBlank()) {
                    Text(
                        text = if (isGu) "પરિવારનો ઇતિહાસ:" else "Family History:",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                    )
                    Text(profile.history, style = MaterialTheme.typography.bodySmall)
                }
                if (profile.achievements.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = ProfileAntiqueGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "સિદ્ધિઓ:" else "Achievements:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                        )
                    }
                    Text(profile.achievements, style = MaterialTheme.typography.bodySmall)
                }
                if (profile.contactInfo.isNotBlank()) {
                    Text(
                        text = "${if (isGu) "સંપર્ક" else "Contact"}: ${profile.contactInfo}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Sub-family scoped Member Count & Optional Event Count (hidden when 0)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = profileMembers.isNotEmpty()) {
                            isMembersExpanded = !isMembersExpanded
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val memberStatsText = if (profileEvents.isEmpty()) {
                        if (isGu) {
                            "આ પરિવારના સભ્યો: ${toGujaratiDigits(profileMembers.size)}"
                        } else {
                            "Profile Members: ${profileMembers.size}"
                        }
                    } else {
                        if (isGu) {
                            "આ પરિવારના સભ્યો: ${toGujaratiDigits(profileMembers.size)} • પ્રસંગો: ${toGujaratiDigits(profileEvents.size)}"
                        } else {
                            "Profile Members: ${profileMembers.size} • Events: ${profileEvents.size}"
                        }
                    }
                    Text(
                        text = memberStatsText,
                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                    )

                    if (onOpenTree != null) {
                        Surface(
                            onClick = { onOpenTree(profile, profileMembers) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isDark) Color(0xFF1C2E25) else ProfileSoftSagePill,
                            border = BorderStroke(1.dp, if (isDark) Color(0xFF3A6A53) else ProfileCardBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 34.dp)
                                .testTag("view_profile_tree_${profile.id}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isGu) "🌳 વંશવૃક્ષ જુઓ" else "🌳 View Tree",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Compact Soft Sage-Green Member Pills (#F4F8F5, #1E4635) + "+ વધુ જુઓ"
                if (profileMembers.isNotEmpty()) {
                    val displayedMembers = if (isMembersExpanded) profileMembers else profileMembers.take(2)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        displayedMembers.forEach { member ->
                            Surface(
                                onClick = { onOpenMember(member.id) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) Color(0xFF1C2E25) else ProfileSoftSagePill,
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) Color(0xFF3A6A53) else RoyalSageGreen
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 34.dp)
                                    .testTag("family_member_pill_${member.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(text = "👤", fontSize = 12.sp)
                                    Text(
                                        text = member.respectfulDisplayName(language),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFFA7E3C1) else RoyalSageGreen,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (profileMembers.size > 2) {
                            Surface(
                                onClick = { isMembersExpanded = !isMembersExpanded },
                                shape = RoundedCornerShape(999.dp),
                                color = if (isDark) RoyalSageGreen else Color(0xFFEAF2ED),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) ProfileAntiqueGold else RoyalSageGreen
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 34.dp)
                                    .testTag("family_members_view_more_${profile.id}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isMembersExpanded) {
                                            if (isGu) "ઓછું જુઓ" else "Show Less"
                                        } else {
                                            if (isGu) "+ વધુ જુઓ" else "+ View More"
                                        },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) ProfileBrightGold else RoyalSageGreen
                                    )
                                }
                            }
                        }
                    }
                }

                if (profile.galleryUris.isNotEmpty()) {
                    Text(
                        text = if (isGu) "પરિવાર ફોટો ગેલેરી (${toGujaratiDigits(profile.galleryUris.size)})"
                        else "Family Gallery (${profile.galleryUris.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(profile.galleryUris) { uriStr ->
                            AsyncImage(
                                model = uriStr,
                                contentDescription = "Family Photo",
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(if (isGu) "પરિવાર પ્રોફાઇલ દૂર કરશો?" else "Delete Family Profile?") },
            text = { Text(profile.displayTitle(language)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalSageGreen,
                        contentColor = Color.White
                    )
                ) {
                    Text(if (isGu) "દૂર કરો" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun FamilyAllMembersQuickDialog(
    members: List<FamilyMember>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onSelectMember: (String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var query by remember { mutableStateOf("") }

    val filtered = remember(members, query) {
        val q = query.trim().lowercase()
        val sorted = members.sortedWith(
            compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() }
        )
        if (q.isEmpty()) sorted
        else sorted.filter { m ->
            m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.branchName.lowercase().contains(q) ||
                m.village.lowercase().contains(q) ||
                m.memberCode.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) {
                    "કુલ સભ્યો (${toGujaratiDigits(members.size)})"
                } else {
                    "All Members (${members.size})"
                },
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    placeholder = {
                        Text(
                            text = if (isGu) "સભ્ય કે ગામ શોધો..." else "Search member or village...",
                            fontSize = 13.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = RoyalSageGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { member ->
                        Surface(
                            onClick = { onSelectMember(member.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) HomeCardDarkSurface else ProfileSoftSagePill,
                            border = BorderStroke(
                                1.dp,
                                if (isDark) Color(0xFF3A6A53) else ProfileCardBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(1.2.dp, ProfileAntiqueGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (member.profilePhotoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = member.profilePhotoUri,
                                            contentDescription = member.respectfulDisplayName(language),
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape),
                                            contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        Text(text = "👤", fontSize = 15.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = member.respectfulDisplayName(language),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color.White else BotanicalDeepText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val sub = listOfNotNull(
                                        member.branchName.takeIf { it.isNotBlank() },
                                        member.village.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (sub.isNotBlank()) {
                                        Text(
                                            text = sub,
                                            fontSize = 11.5.sp,
                                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (filtered.isEmpty()) {
                        item {
                            HorizontalDivider()
                            Text(
                                text = if (isGu) "કોઈ સભ્ય મળ્યા નથી" else "No members found",
                                fontSize = 13.sp,
                                color = BotanicalMossMuted,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isGu) "બંધ કરો" else "Close",
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                )
            }
        }
    )
}

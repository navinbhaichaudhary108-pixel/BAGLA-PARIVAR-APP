package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import com.example.ui.components.BotanicalCardSurface
import com.example.ui.components.BotanicalDeepText
import com.example.ui.components.BotanicalMossMuted
import com.example.ui.components.BotanicalParchmentBg
import com.example.ui.components.BotanicalSageBorder
import com.example.ui.components.BotanicalSageGreen
import com.example.ui.components.BotanicalSageTint
import com.example.ui.components.BotanicalWarmBorder
import com.example.ui.components.FamilyProfileEditorDialog
import com.example.ui.components.LinkBranchToAncestorDialog
import com.example.ui.components.LocationPinOnDarkAccent
import com.example.ui.components.MapPinIcon
import com.example.ui.components.UnlinkedVillageBranchesSection
import com.example.ui.components.formatDeduplicatedVillageLocation
import com.example.ui.components.toGujaratiDigits

/**
 * Upgraded 3-Level Hierarchical Family Profile & Heritage Screen:
 * - Level 1 (Master Tree): બગલા પરિવાર મુખ્ય વંશવૃક્ષ (Overview banner across all villages & branches)
 * - Level 2 (Main Branch): e.g., ગોવદાભાઈ શાખા (Main Branch Header + quick "+ ઉપ-પરિવાર ઉમેરો")
 * - Level 3 (Independent Sub-Family Profiles): Separate cards (with own sub-IDs, member lists & events)
 *   automatically linked under their Main Branch in the Master Vamshvruksh tree.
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
    onLinkBranchToAncestor: ((FamilyProfile, FamilyMember, String, String?, () -> Unit) -> Unit)? = null
) {
    BackHandler { onBack() }

    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val screenBg = if (isDark) MaterialTheme.colorScheme.background else BotanicalParchmentBg
    val accentSage = if (isDark) Color(0xFF7AD3A4) else BotanicalSageGreen

    var editingProfile by remember { mutableStateOf<FamilyProfile?>(null) }
    var presetMainBranchName by remember { mutableStateOf("") }
    var presetParentProfileId by remember { mutableStateOf("") }
    var presetUnlinked by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var linkingBranchProfile by remember { mutableStateOf<FamilyProfile?>(null) }

    val hierarchyOverview = remember(profiles, members) {
        FamilyHierarchyHelper.buildHierarchyOverview(profiles, members)
    }

    Scaffold(
        containerColor = screenBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProfile = null
                    presetMainBranchName = ""
                    presetParentProfileId = ""
                    presetUnlinked = false
                    showCreateDialog = true
                },
                containerColor = BotanicalSageGreen,
                contentColor = Color.White,
                modifier = Modifier.testTag("add_family_profile_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add Family Profile")
            }
        }
    ) { inner ->
        LazyColumn(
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("family_profile_back_button")) {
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
                            color = if (isDark) Color(0xFFA7E3C1) else BotanicalDeepText
                        )
                        Text(
                            text = if (isGu) "એક પરિવાર – બહુ-ગામ શાખાઓ – એક ડિજિટલ વારસો"
                            else "One Family • Multi-Village Branches • Digital Heritage",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted
                        )
                    }
                }
            }

            // LEVEL 1: Master Tree Summary Card ("બગલા પરિવાર મુખ્ય વંશવૃક્ષ")
            item(key = "level_1_master_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = BotanicalSageGreen,
                    border = BorderStroke(1.2.dp, Color(0xFFD4AF37).copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("master_tree_hierarchy_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AccountTree,
                                        contentDescription = null,
                                        tint = Color(0xFFF6DE96),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGu) "સ્તર ૧ • મુખ્ય વંશવૃક્ષ" else "LEVEL 1 • MASTER TREE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF6DE96)
                                )
                                Text(
                                    text = if (isGu) "🌳 બગલા પરિવાર મુખ્ય વંશવૃક્ષ" else "🌳 Bagla Parivar Master Tree",
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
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
                                modifier = Modifier.weight(1f)
                            )
                            HierarchyStatBadge(
                                value = if (isGu) toGujaratiDigits(hierarchyOverview.mainBranchGroups.size) else "${hierarchyOverview.mainBranchGroups.size}",
                                label = if (isGu) "મુખ્ય શાખા" else "Branches",
                                modifier = Modifier.weight(1f)
                            )
                            HierarchyStatBadge(
                                value = if (isGu) toGujaratiDigits(hierarchyOverview.totalSubFamilies) else "${hierarchyOverview.totalSubFamilies}",
                                label = if (isGu) "ઉપ-પરિવાર" else "Sub-Families",
                                modifier = Modifier.weight(1f)
                            )
                            HierarchyStatBadge(
                                value = if (isGu) toGujaratiDigits(members.size) else "${members.size}",
                                label = if (isGu) "કુલ સભ્યો" else "Members",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Empty state if no profiles exist yet
            if (profiles.isEmpty()) {
                item(key = "empty_profiles") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) MaterialTheme.colorScheme.surface else BotanicalCardSurface
                        ),
                        border = BorderStroke(1.dp, BotanicalWarmBorder)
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
                                        containerColor = BotanicalSageGreen,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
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
            } else {
                // LEVEL 2 (Main Branch Groups) -> LEVEL 3 (Nested Independent Sub-Family Profiles)
                hierarchyOverview.mainBranchGroups.forEach { group ->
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
                                onOpenMember = onOpenMember
                            )
                        }
                    }

                    // Level 3 Independent Sub-Family Profile Cards under this Main Branch
                    items(group.subFamilyProfiles, key = { "sub_profile_${it.id}" }) { subProfile ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Subtle vertical organic hierarchy connector bar
                            Box(
                                modifier = Modifier
                                    .padding(start = 8.dp, top = 12.dp, end = 10.dp)
                                    .width(3.dp)
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(BotanicalSageBorder)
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
                                    onOpenMember = onOpenMember
                                )
                            }
                        }
                    }
                }
            }

            // Unlinked Village Branches Discovery Section ("🔍 વડવા કડી શોધમાં (અન્ય ગામ શાખાઓ)")
            item(key = "unlinked_branches_section") {
                UnlinkedVillageBranchesSection(
                    unlinkedBranches = hierarchyOverview.unlinkedBranches,
                    allMembers = members,
                    language = language,
                    isAdmin = isAdmin,
                    onLinkToAncestor = { branch -> linkingBranchProfile = branch },
                    onAddUnlinkedBranch = {
                        editingProfile = null
                        presetMainBranchName = ""
                        presetParentProfileId = ""
                        presetUnlinked = true
                        showCreateDialog = true
                    }
                )
            }

            item { Spacer(Modifier.height(76.dp)) }
        }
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
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.13f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFFF6DE96)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.92f),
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
                    color = if (isDark) Color(0xFF8CD9AE) else BotanicalMossMuted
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
                color = BotanicalSageGreen,
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .testTag("add_sub_family_under_$branchName")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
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

@Composable
private fun FamilyProfileCard(
    profile: FamilyProfile,
    allMembers: List<FamilyMember>,
    allEvents: List<FamilyEvent>,
    language: AppLanguage,
    isNestedSubFamily: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenMember: (String) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var confirmDelete by remember { mutableStateOf(false) }

    val profileMembers = remember(profile, allMembers) {
        FamilyHierarchyHelper.resolveMembersForProfile(profile, allMembers)
    }
    val profileEvents = remember(profile, allEvents) {
        FamilyHierarchyHelper.resolveEventsForProfile(profile, allEvents)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("family_profile_card_${profile.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) MaterialTheme.colorScheme.surface else BotanicalCardSurface
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.outlineVariant else BotanicalWarmBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Cover Banner + Logo + Permanent Family ID / Sub-ID
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .background(
                        Brush.linearGradient(
                            if (isNestedSubFamily) {
                                listOf(BotanicalSageGreen, Color(0xFF2D664D))
                            } else {
                                listOf(Color(0xFF153628), BotanicalSageGreen)
                            }
                        )
                    )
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

                // Top-left ID badge (Family ID + Sub-Family ID)
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val displayId = profile.effectiveSubId()
                    if (displayId.isNotBlank()) {
                        Surface(
                            color = Color(0xFF143326).copy(alpha = 0.92f),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color(0xFFE8C868))
                        ) {
                            Text(
                                text = if (isNestedSubFamily && profile.subFamilyCode.isNotBlank()) {
                                    "Sub-ID: $displayId"
                                } else {
                                    "ID: $displayId"
                                },
                                color = Color(0xFFF6DE96),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(999.dp)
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit Family Profile", tint = Color.White)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Family Profile", tint = Color.White)
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, Color(0xFFE8C868), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (profile.logoUri.isNotBlank()) {
                            AsyncImage(
                                model = profile.logoUri,
                                contentDescription = "Family Logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Outlined.Groups, contentDescription = null, tint = BotanicalSageGreen)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = profile.displayTitle(language),
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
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
                                    color = Color.White.copy(alpha = 0.95f)
                                )
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Linked Ancestor & Main Branch Badge Strip
                if (profile.resolvedMainBranchName().isNotBlank() || profile.parentAncestorName.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF1C2E25) else BotanicalSageTint,
                        border = BorderStroke(1.dp, if (isDark) Color(0xFF2E5442) else BotanicalSageBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                tint = if (isDark) Color(0xFF8CD9AE) else BotanicalSageGreen,
                                modifier = Modifier.size(15.dp)
                            )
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
                        color = if (isDark) Color(0xFF8CD9AE) else BotanicalSageGreen
                    )
                    Text(profile.history, style = MaterialTheme.typography.bodySmall)
                }
                if (profile.achievements.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = Color(0xFFB57B12),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "સિદ્ધિઓ:" else "Achievements:",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFF8CD9AE) else BotanicalSageGreen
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

                // Sub-family scoped Member Count & Event Count
                Text(
                    text = if (isGu) {
                        "આ પરિવારના સભ્યો: ${toGujaratiDigits(profileMembers.size)} • પ્રસંગો: ${toGujaratiDigits(profileEvents.size)}"
                    } else {
                        "Profile Members: ${profileMembers.size} • Events: ${profileEvents.size}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFF8CD9AE) else BotanicalSageGreen
                )

                if (profileMembers.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(profileMembers.take(14), key = { it.id }) { m ->
                            AssistChip(
                                onClick = { onOpenMember(m.id) },
                                label = {
                                    Text(
                                        text = m.respectfulDisplayName(language),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp
                                    )
                                }
                            )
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
                Button(onClick = { confirmDelete = false; onDelete() }) {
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

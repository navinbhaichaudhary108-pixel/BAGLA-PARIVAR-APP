package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.BranchSubFamilyOption
import com.example.domain.FamilyBookMetadata
import com.example.domain.FamilyBookPdfGenerator
import com.example.domain.FamilyHierarchyHelper
import com.example.domain.FamilyTreeGraphBuilder
import com.example.domain.VamshvrukshFilterMode
import com.example.ui.components.BotanicalCardSurface
import com.example.ui.components.BotanicalDeepText
import com.example.ui.components.BotanicalMossMuted
import com.example.ui.components.BotanicalParchmentBg
import com.example.ui.components.BotanicalSageBorder
import com.example.ui.components.BotanicalSageGreen
import com.example.ui.components.BotanicalSageTint
import com.example.ui.components.BotanicalWarmBorder
import com.example.ui.components.ClassicTopDownVisualTreeCanvas
import com.example.ui.components.CoupleTreeCard
import com.example.ui.components.FamilyProfileEditorDialog
import com.example.ui.components.FullScreenTreeModal
import com.example.ui.components.HorizontalBranchFlowCanvas
import com.example.ui.components.LineageGlowGold
import com.example.ui.components.LinkBranchToAncestorDialog
import com.example.ui.components.MemberQuickActionBottomSheet
import com.example.ui.components.RelationshipFinderSection
import com.example.ui.components.UnlinkedVillageBranchesSection
import com.example.ui.components.VamshvrukshIcons
import com.example.ui.components.toGujaratiDigits
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Strictly identical dimensions for all full-width control rows
private val CONTROL_BAR_HEIGHT = 46.dp
private val CONTROL_BAR_RADIUS = 12.dp
private val CONTROL_BAR_SPACING = 9.dp
private val HEADER_PILL_HEIGHT = 36.dp
private val BRANCH_PILL_HEIGHT = 38.dp

private val SageCreamFillLight = BotanicalSageTint
private val SageCreamFillDark = Color(0xFF1D382B)
private val SageBorderLight = BotanicalSageBorder
private val SageBorderDark = Color(0xFF3E7059)
private val HeaderGoldBorder = Color(0xFFD4AF37)

/**
 * Upgraded Multi-Village & 3-Level Hierarchical Vanshvruksh (વંશવૃક્ષ) Screen:
 * - Soothing organic sage-green (#1E4635), warm parchment (#F7F5EE), and bold elder-friendly typography
 * - Top Filter Pills: 🌳 સંપૂર્ણ બગલા પરિવાર | 🏡 ગામ મુજબ | 🌿 શાખા / કુટુંબ મુજબ
 * - Supports Level 1 Master Tree, Level 2 Main Branches, and Level 3 Independent Sub-Families
 * - Dedicated "🔍 વડવા કડી શોધમાં (અન્ય ગામ શાખાઓ)" discovery section with oral history clues
 *   and Admin "🔗 વડવા સાથે જોડો" one-tap branch merge into the Master Tree
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    onHighlightPathInTree: ((Set<String>, String) -> Unit)? = null,
    familyProfiles: List<FamilyProfile> = emptyList(),
    isAdmin: Boolean = true,
    onSaveFamilyProfile: ((FamilyProfile, () -> Unit) -> Unit)? = null,
    onLinkBranchToAncestor: ((FamilyProfile, FamilyMember, String, String?, () -> Unit) -> Unit)? = null
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // 0 = ઊભું (Vertical), 1 = આડું (Horizontal), 2 = ટ્રી ફોર્મેટ (Classic Top-Down Tree)
    var treeViewMode by remember { mutableIntStateOf(2) }
    var treeSearchQuery by remember { mutableStateOf("") }

    // 3-Mode Vamshvruksh View Filters (Master | Village | Branch/Sub-Family)
    var activeFilterMode by remember { mutableStateOf(VamshvrukshFilterMode.MASTER) }
    var selectedVillage by remember { mutableStateOf<String?>(null) }
    var selectedBranchOption by remember { mutableStateOf<BranchSubFamilyOption?>(null) }

    var collapsedUnitIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isFullScreenTree by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }

    // Unlinked Village Branch dialogs
    var linkingBranchProfile by remember { mutableStateOf<FamilyProfile?>(null) }
    var showAddUnlinkedBranchDialog by remember { mutableStateOf(false) }

    // "✨ મારી વંશાવલી" (Highlight My Lineage) state
    var highlightMyLineage by remember { mutableStateOf(false) }
    var lineageTargetMemberId by remember { mutableStateOf<String?>(null) }
    var showLineageMemberPicker by remember { mutableStateOf(false) }

    // Local relation-path highlight state
    var localPathHighlightIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var localPathHighlightLabel by remember { mutableStateOf<String?>(null) }

    // Bottom Sheet ("સભ્ય પરિચય"), Suggest Edit dialog, and Add Child dialog state
    var quickActionMember by remember { mutableStateOf<FamilyMember?>(null) }
    var editMemberDraft by remember { mutableStateOf<FamilyMember?>(null) }
    var addChildDraft by remember { mutableStateOf<FamilyMember?>(null) }

    val byId = remember(members) { members.associateBy { it.id } }

    val villageOptions = remember(members, familyProfiles) {
        FamilyHierarchyHelper.extractAllVillages(members, familyProfiles)
    }
    val branchSubFamilyOptions = remember(members, familyProfiles, language) {
        FamilyHierarchyHelper.extractBranchAndSubFamilyOptions(members, familyProfiles, language)
    }
    val unlinkedBranches = remember(familyProfiles) {
        familyProfiles.filter { it.isUnlinkedBranch() }
    }

    LaunchedEffect(externalHighlightedPathIds) {
        if (externalHighlightedPathIds.isNotEmpty()) {
            treeViewMode = 2
            treeSearchQuery = ""
            activeFilterMode = VamshvrukshFilterMode.MASTER
            selectedVillage = null
            selectedBranchOption = null
            highlightMyLineage = false
            localPathHighlightIds = emptySet()
            localPathHighlightLabel = null
            listState.animateScrollToItem(0)
        }
    }

    val loggedInUserMember = remember(members, currentUserEmail, currentUserName) {
        FamilyTreeGraphBuilder.findLoggedInUserMember(
            members = members,
            currentUserEmail = currentUserEmail,
            currentUserName = currentUserName
        )
    }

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

    val filteredMembers = remember(
        members,
        familyProfiles,
        activeFilterMode,
        selectedVillage,
        selectedBranchOption,
        treeSearchQuery
    ) {
        FamilyHierarchyHelper.filterMembersForVamshvruksh(
            members = members,
            profiles = familyProfiles,
            filterMode = activeFilterMode,
            selectedVillage = selectedVillage,
            selectedBranchOption = selectedBranchOption,
            searchQuery = treeSearchQuery
        )
    }

    val activeFilterLabel = when (activeFilterMode) {
        VamshvrukshFilterMode.MASTER -> if (isGu) "બગલા પરિવાર મુખ્ય વંશવૃક્ષ" else "Bagla Parivar Master Tree"
        VamshvrukshFilterMode.VILLAGE -> selectedVillage?.let { if (isGu) "ગામ: $it" else "Village: $it" }
            ?: if (isGu) "ગામ મુજબ વંશવૃક્ષ" else "Village Tree"
        VamshvrukshFilterMode.BRANCH_OR_SUBFAMILY -> selectedBranchOption?.label
            ?: if (isGu) "શાખા / કુટુંબ મુજબ વંશવૃક્ષ" else "Branch / Sub-Family Tree"
    }

    val treeGraph = remember(filteredMembers, members) {
        FamilyTreeGraphBuilder.build(
            filteredMembers = filteredMembers,
            allMembers = members
        )
    }

    if (relationshipFinderOnly) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isDark) MaterialTheme.colorScheme.background else BotanicalParchmentBg),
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

    val screenBgColor = if (isDark) MaterialTheme.colorScheme.background else BotanicalParchmentBg
    val barBgColor = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow else BotanicalCardSurface
    val barBorderColor = if (isDark) MaterialTheme.colorScheme.outlineVariant else BotanicalWarmBorder
    val dividerColor = if (isDark) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f) else BotanicalWarmBorder
    val activeHighlightBg = if (isDark) SageCreamFillDark else SageCreamFillLight
    val activeHighlightBorder = if (isDark) SageBorderDark else SageBorderLight
    val activeHighlightText = if (isDark) Color(0xFF9BE7BE) else BotanicalSageGreen

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(screenBgColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(CONTROL_BAR_SPACING)
    ) {
        // 1. Organic Sage-Green & Gold Top Header
        item(key = "vanshvruksh_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = BotanicalSageGreen,
                        border = BorderStroke(1.5.dp, HeaderGoldBorder),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = VamshvrukshIcons.TreesFilled,
                                contentDescription = if (isGu) "વંશવૃક્ષ" else "Family Tree",
                                tint = Color(0xFFF9E29C),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (isGu) "વંશવૃક્ષ" else "Vamshvruksh",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isDark) Color(0xFF9BE7BE) else BotanicalDeepText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGu) "બગલા પરિવાર મુખ્ય વંશવૃક્ષ" else "Bagla Parivar Master Lineage",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(6.dp))

                // Top-right: Two matching-height rounded pill buttons ("PDF / પ્રિન્ટ" & "સભ્ય યાદી")
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            if (!isExportingPdf && members.isNotEmpty()) {
                                isExportingPdf = true
                                coroutineScope.launch {
                                    val result = withContext(Dispatchers.IO) {
                                        FamilyBookPdfGenerator.exportRichFamilyBookPdf(
                                            context = context,
                                            members = filteredMembers.ifEmpty { members },
                                            allMembersForRelatives = members,
                                            metadata = FamilyBookMetadata(
                                                filterLabel = activeFilterLabel
                                            ),
                                            language = language
                                        )
                                    }
                                    isExportingPdf = false
                                    if (result.isFailure) {
                                        Toast.makeText(
                                            context,
                                            if (isGu) "PDF બનાવવામાં સમસ્યા આવી" else "Could not export PDF",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        shape = RoundedCornerShape(99.dp),
                        color = activeHighlightBg,
                        border = BorderStroke(1.dp, activeHighlightBorder),
                        modifier = Modifier
                            .height(HEADER_PILL_HEIGHT)
                            .testTag("tree_pdf_print_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = if (isGu) "PDF / પ્રિન્ટ" else "PDF / Print",
                                tint = activeHighlightText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isGu) "PDF / પ્રિન્ટ" else "PDF",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = activeHighlightText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    if (onOpenDirectory != null) {
                        Surface(
                            onClick = onOpenDirectory,
                            shape = RoundedCornerShape(99.dp),
                            color = BotanicalSageGreen,
                            border = BorderStroke(1.dp, HeaderGoldBorder.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .height(HEADER_PILL_HEIGHT)
                                .testTag("tree_open_directory_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = if (isGu) "સભ્ય યાદી" else "Directory",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isGu) "સભ્ય યાદી" else "Directory",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // 1B. PRIMARY VAMSHVRUKSH VIEW FILTER PILLS:
        //     🌳 સંપૂર્ણ બગલા પરિવાર | 🏡 ગામ મુજબ | 🌿 શાખા / કુટુંબ મુજબ
        item(key = "vamshvruksh_top_view_filters") {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vamshvruksh_primary_filter_pills"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                item(key = "filter_mode_master") {
                    val selected = activeFilterMode == VamshvrukshFilterMode.MASTER
                    PrimaryViewFilterPill(
                        label = if (isGu) "🌳 સંપૂર્ણ બગલા પરિવાર" else "🌳 Full Bagla Parivar",
                        selected = selected,
                        onClick = {
                            activeFilterMode = VamshvrukshFilterMode.MASTER
                            selectedVillage = null
                            selectedBranchOption = null
                        },
                        modifier = Modifier.testTag("tree_filter_master")
                    )
                }
                item(key = "filter_mode_village") {
                    val selected = activeFilterMode == VamshvrukshFilterMode.VILLAGE
                    PrimaryViewFilterPill(
                        label = if (isGu) "🏡 ગામ મુજબ" else "🏡 By Village",
                        selected = selected,
                        onClick = {
                            activeFilterMode = VamshvrukshFilterMode.VILLAGE
                            selectedBranchOption = null
                            if (selectedVillage == null && villageOptions.isNotEmpty()) {
                                selectedVillage = villageOptions.first().first
                            }
                        },
                        modifier = Modifier.testTag("tree_filter_village")
                    )
                }
                item(key = "filter_mode_branch_subfamily") {
                    val selected = activeFilterMode == VamshvrukshFilterMode.BRANCH_OR_SUBFAMILY
                    PrimaryViewFilterPill(
                        label = if (isGu) "🌿 શાખા / કુટુંબ મુજબ" else "🌿 By Branch / Family",
                        selected = selected,
                        onClick = {
                            activeFilterMode = VamshvrukshFilterMode.BRANCH_OR_SUBFAMILY
                            selectedVillage = null
                            if (selectedBranchOption == null && branchSubFamilyOptions.isNotEmpty()) {
                                selectedBranchOption = branchSubFamilyOptions.first()
                            }
                        },
                        modifier = Modifier.testTag("tree_filter_branch_subfamily")
                    )
                }
            }
        }

        // Dynamic Secondary Filter Pills when "🏡 ગામ મુજબ" or "🌿 શાખા / કુટુંબ મુજબ" is selected
        if (activeFilterMode == VamshvrukshFilterMode.VILLAGE) {
            item(key = "village_sub_filter_pills") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("village_filter_sub_pills"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "village_all") {
                        BranchFilterPill(
                            label = if (isGu) "બધા ગામ (${toGujaratiDigits(villageOptions.size)})" else "All Villages (${villageOptions.size})",
                            selected = selectedVillage == null,
                            activeBg = activeHighlightBg,
                            activeBorder = BotanicalSageGreen,
                            activeText = activeHighlightText,
                            inactiveBg = barBgColor,
                            inactiveBorder = barBorderColor,
                            onClick = { selectedVillage = null },
                            modifier = Modifier.testTag("tree_village_all")
                        )
                    }
                    items(villageOptions, key = { "village_${it.first}" }) { (village, count) ->
                        val isSel = selectedVillage.equals(village, ignoreCase = true)
                        BranchFilterPill(
                            label = if (count > 0) {
                                if (isGu) "🏡 $village (${toGujaratiDigits(count)})" else "🏡 $village ($count)"
                            } else {
                                "🏡 $village"
                            },
                            selected = isSel,
                            activeBg = activeHighlightBg,
                            activeBorder = BotanicalSageGreen,
                            activeText = activeHighlightText,
                            inactiveBg = barBgColor,
                            inactiveBorder = barBorderColor,
                            onClick = { selectedVillage = if (isSel) null else village },
                            modifier = Modifier.testTag("tree_village_$village")
                        )
                    }
                }
            }
        } else if (activeFilterMode == VamshvrukshFilterMode.BRANCH_OR_SUBFAMILY && branchSubFamilyOptions.isNotEmpty()) {
            item(key = "branch_subfamily_sub_filter_pills") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("branch_subfamily_filter_sub_pills"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "branch_all") {
                        BranchFilterPill(
                            label = if (isGu) "બધી શાખા / કુટુંબ" else "All Branches",
                            selected = selectedBranchOption == null,
                            activeBg = activeHighlightBg,
                            activeBorder = BotanicalSageGreen,
                            activeText = activeHighlightText,
                            inactiveBg = barBgColor,
                            inactiveBorder = barBorderColor,
                            onClick = { selectedBranchOption = null },
                            modifier = Modifier.testTag("tree_branch_all")
                        )
                    }
                    items(branchSubFamilyOptions, key = { it.id }) { opt ->
                        val isSel = selectedBranchOption?.id == opt.id
                        val prefix = if (opt.isSubFamily) "🏠 " else "🌿 "
                        BranchFilterPill(
                            label = if (opt.memberCount > 0) {
                                if (isGu) "$prefix${opt.label} (${toGujaratiDigits(opt.memberCount)})"
                                else "$prefix${opt.label} (${opt.memberCount})"
                            } else {
                                "$prefix${opt.label}"
                            },
                            selected = isSel,
                            activeBg = activeHighlightBg,
                            activeBorder = BotanicalSageGreen,
                            activeText = activeHighlightText,
                            inactiveBg = barBgColor,
                            inactiveBorder = barBorderColor,
                            onClick = { selectedBranchOption = if (isSel) null else opt },
                            modifier = Modifier.testTag("tree_opt_${opt.id}")
                        )
                    }
                }
            }
        }

        // 2. ROW 1: 4-Column Segmented Stats & Find Relation Bar (Exact same width, height=44dp, radius=12dp)
        item(key = "control_row_1_stats") {
            val genText = if (isGu) "${toGujaratiDigits(treeGraph.totalGenerations)} પેઢીઓ" else "${treeGraph.totalGenerations} Gens"
            val memText = if (isGu) "${toGujaratiDigits(treeGraph.totalMembers)} સભ્યો" else "${treeGraph.totalMembers} Members"
            val brText = if (isGu) "${toGujaratiDigits(treeGraph.totalBranches)} શાખા" else "${treeGraph.totalBranches} Branch"
            val relText = if (isGu) "સંબંધ શોધક" else "Relation Finder"

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CONTROL_BAR_HEIGHT)
                    .testTag("family_stats_strip"),
                shape = RoundedCornerShape(CONTROL_BAR_RADIUS),
                color = barBgColor,
                border = BorderStroke(1.dp, barBorderColor)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SegmentedStatCell(
                        text = genText,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.62f),
                        thickness = 1.dp,
                        color = dividerColor
                    )
                    SegmentedStatCell(
                        text = memText,
                        modifier = Modifier.weight(1f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.62f),
                        thickness = 1.dp,
                        color = dividerColor
                    )
                    SegmentedStatCell(
                        text = brText,
                        modifier = Modifier.weight(0.9f)
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.62f),
                        thickness = 1.dp,
                        color = dividerColor
                    )
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight()
                            .clickable {
                                coroutineScope.launch {
                                    // Scroll smoothly to the Relationship Finder section below the tree
                                    val targetIdx = (listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
                                    listState.animateScrollToItem(targetIdx)
                                }
                            }
                            .testTag("tree_find_relation_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = relText,
                                tint = activeHighlightText,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = relText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = activeHighlightText,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // 3. ROW 2: 4-Column Segmented View Bar (ઊભું | આડું | ✓ ટ્રી ફોર્મેટ | ✨ મારી વંશાવલી)
        item(key = "control_row_2_views") {
            val isMyLineageActive = highlightMyLineage && activeRelationPathIds.isEmpty()

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CONTROL_BAR_HEIGHT)
                    .testTag("tree_view_mode_switcher"),
                shape = RoundedCornerShape(CONTROL_BAR_RADIUS),
                color = barBgColor,
                border = BorderStroke(1.dp, barBorderColor)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SegmentedViewCell(
                        label = if (isGu) "ઊભું" else "Vertical",
                        selected = treeViewMode == 0,
                        activeBg = activeHighlightBg,
                        activeTextColor = activeHighlightText,
                        onClick = { treeViewMode = 0 },
                        modifier = Modifier
                            .weight(0.82f)
                            .testTag("tree_mode_vertical")
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.62f),
                        thickness = 1.dp,
                        color = dividerColor
                    )
                    SegmentedViewCell(
                        label = if (isGu) "આડું" else "Horizontal",
                        selected = treeViewMode == 1,
                        activeBg = activeHighlightBg,
                        activeTextColor = activeHighlightText,
                        onClick = { treeViewMode = 1 },
                        modifier = Modifier
                            .weight(0.82f)
                            .testTag("tree_mode_horizontal")
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.62f),
                        thickness = 1.dp,
                        color = dividerColor
                    )
                    SegmentedViewCell(
                        label = if (isGu) {
                            if (treeViewMode == 2) "✓ ટ્રી ફોર્મેટ" else "ટ્રી ફોર્મેટ"
                        } else {
                            if (treeViewMode == 2) "✓ Tree" else "Tree"
                        },
                        selected = treeViewMode == 2,
                        activeBg = activeHighlightBg,
                        activeTextColor = activeHighlightText,
                        onClick = { treeViewMode = 2 },
                        modifier = Modifier
                            .weight(1.18f)
                            .testTag("tree_mode_classic")
                    )
                    VerticalDivider(
                        modifier = Modifier.fillMaxHeight(0.62f),
                        thickness = 1.dp,
                        color = dividerColor
                    )
                    SegmentedViewCell(
                        label = if (isGu) "✨ મારી વંશાવલી" else "✨ Lineage",
                        selected = isMyLineageActive,
                        activeBg = activeHighlightBg,
                        activeTextColor = activeHighlightText,
                        onClick = {
                            if (members.isNotEmpty()) {
                                localPathHighlightIds = emptySet()
                                localPathHighlightLabel = null
                                onClearExternalHighlight?.invoke()
                                highlightMyLineage = !highlightMyLineage
                            }
                        },
                        modifier = Modifier
                            .weight(1.28f)
                            .testTag("my_lineage_highlight_button")
                    )
                }
            }
        }

        // Optional compact lineage target switcher ONLY when "✨ મારી વંશાવલી" is toggled ON
        if (highlightMyLineage && activeRelationPathIds.isEmpty() && activeLineageTarget != null) {
            item(key = "lineage_target_strip") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { showLineageMemberPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = activeHighlightBg,
                        border = BorderStroke(1.dp, activeHighlightBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .testTag("lineage_target_picker")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PersonSearch,
                                    contentDescription = "Choose member",
                                    tint = activeHighlightText,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isGu) {
                                        "વંશાવલી: ${activeLineageTarget.displayName(language)}"
                                    } else {
                                        "Lineage: ${activeLineageTarget.displayName(language)}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = activeHighlightText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (isGu) "બદલો ▾" else "Change ▾",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = activeHighlightText
                            )
                        }
                    }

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

        // Active Relationship Path Highlight Banner (when jumped from સંબંધ શોધો)
        if (activeRelationPathIds.isNotEmpty()) {
            item(key = "active_relation_path_banner") {
                Surface(
                    shape = RoundedCornerShape(CONTROL_BAR_RADIUS),
                    color = LineageGlowGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, LineageGlowGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tree_relation_path_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Highlighted Path",
                            tint = LineageGlowGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGu) "સંબંધ માર્ગ હાઈલાઈટ" else "Relationship Path Highlighted",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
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
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("clear_relation_highlight_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isGu) "હાઈલાઈટ દૂર કરો" else "Clear highlight",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. ROW 3: Rounded White Search Bar (EXACT SAME width, height=44dp, radius=12dp as Rows 1 & 2)
        item(key = "control_row_3_search") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CONTROL_BAR_HEIGHT)
                    .testTag("tree_search_input"),
                shape = RoundedCornerShape(CONTROL_BAR_RADIUS),
                color = barBgColor,
                border = BorderStroke(1.dp, barBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (treeSearchQuery.isEmpty()) {
                            Text(
                                text = if (isGu) "વંશવૃક્ષમાં સભ્યનું નામ શોધો..." else "Search member in tree...",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = treeSearchQuery,
                            onValueChange = { treeSearchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (treeSearchQuery.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { treeSearchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // (Old branch pills superseded by the 3-mode Vamshvruksh View Filter pills above)

        // 6. Active Tree Content (Empty State OR Mode 0 / Mode 1 / Mode 2)
        if (filteredMembers.isEmpty()) {
            item(key = "empty_tree_state") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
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
                            modifier = Modifier.size(44.dp)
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
                    // === MODE 0: ઊભું (Vertical Generation List with Uniform Cards) ===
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
                                    color = activeHighlightBg,
                                    border = BorderStroke(1.dp, activeHighlightBorder)
                                ) {
                                    Text(
                                        text = generationBadgeLabel(gen, isGu),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = activeHighlightText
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
                                    text = if (isGu) "${toGujaratiDigits(memberCountInGen)} સભ્ય" else "$memberCountInGen",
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
                    // === MODE 1: આડું (Horizontal Branch Flow with Thin Black Orthogonal Lines) ===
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
                    // === MODE 2: ટ્રી ફોર્મેટ (Classic Top-Down Visual Tree) ===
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

        // 6B. Dedicated "🔍 વડવા કડી શોધમાં (અન્ય ગામ શાખાઓ)" Discovery Section
        item(key = "unlinked_village_branches_discovery") {
            Spacer(Modifier.height(4.dp))
            UnlinkedVillageBranchesSection(
                unlinkedBranches = unlinkedBranches,
                allMembers = members,
                language = language,
                isAdmin = isAdmin,
                onLinkToAncestor = { branch -> linkingBranchProfile = branch },
                onViewBranchInTree = { branch ->
                    if (branch.mainVillage.isNotBlank()) {
                        activeFilterMode = VamshvrukshFilterMode.VILLAGE
                        selectedVillage = branch.mainVillage
                        selectedBranchOption = null
                        coroutineScope.launch { listState.animateScrollToItem(0) }
                    }
                },
                onAddUnlinkedBranch = if (onSaveFamilyProfile != null) {
                    { showAddUnlinkedBranchDialog = true }
                } else null
            )
        }

        // 7. Rich Gujarati Relationship Finder Section cleanly below the tree
        item(key = "relationship_finder_section") {
            Spacer(Modifier.height(6.dp))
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
                    activeFilterMode = VamshvrukshFilterMode.MASTER
                    selectedVillage = null
                    selectedBranchOption = null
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

    // Member Detail Bottom Sheet ("સભ્ય પરિચય") when tapping any member card
    quickActionMember?.let { selectedMember ->
        MemberQuickActionBottomSheet(
            member = selectedMember,
            allMembers = members,
            language = language,
            isLineageHighlighted = highlightMyLineage && activeLineageTarget?.id == selectedMember.id,
            currentUserMemberId = loggedInUserMember?.id,
            onDismiss = { quickActionMember = null },
            onViewFullProfile = { memberId ->
                isFullScreenTree = false
                onOpenMemberProfile(memberId)
            },
            onSuggestEdit = { memberToEdit ->
                isFullScreenTree = false
                if (onSaveMember != null) {
                    editMemberDraft = memberToEdit
                } else {
                    onOpenMemberProfile(memberToEdit.id)
                }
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

    // "✏️ સુધારો સૂચવો" (Suggest / Edit Member Details) Dialog
    editMemberDraft?.let { memberToEdit ->
        if (onSaveMember != null) {
            MemberRegistrationDialog(
                initial = memberToEdit,
                allMembers = members,
                language = language,
                onDismiss = { editMemberDraft = null },
                onSave = { updated ->
                    editMemberDraft = null
                    onSaveMember(updated) {}
                }
            )
        }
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

    // Admin "🔗 વડવા સાથે જોડો" Dialog for Unlinked Village Branches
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
                } else if (onSaveFamilyProfile != null) {
                    val linked = profile.copy(
                        linkStatus = FamilyProfile.LINK_STATUS_LINKED,
                        parentAncestorMemberId = ancestor.id,
                        parentAncestorName = ancestor.respectfulDisplayName(AppLanguage.GUJARATI),
                        mainBranchName = targetBranchName.ifBlank { ancestor.branchName }
                    )
                    onSaveFamilyProfile(linked) { linkingBranchProfile = null }
                } else {
                    linkingBranchProfile = null
                }
            }
        )
    }

    // Quick "🌿 અન્ય ગામની સ્વતંત્ર શાખા ઉમેરો" Dialog from Vamshvruksh
    if (showAddUnlinkedBranchDialog && onSaveFamilyProfile != null) {
        FamilyProfileEditorDialog(
            initial = null,
            allProfiles = familyProfiles,
            allMembers = members,
            language = language,
            presetUnlinked = true,
            onDismiss = { showAddUnlinkedBranchDialog = false },
            onSave = { newBranch ->
                onSaveFamilyProfile(newBranch) { showAddUnlinkedBranchDialog = false }
            }
        )
    }
}

@Composable
private fun PrimaryViewFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(99.dp),
        color = when {
            selected -> BotanicalSageGreen
            isDark -> MaterialTheme.colorScheme.surfaceContainerLow
            else -> BotanicalCardSurface
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = when {
                selected -> BotanicalSageGreen
                isDark -> MaterialTheme.colorScheme.outlineVariant
                else -> BotanicalSageBorder
            }
        ),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.height(40.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = when {
                    selected -> Color.White
                    isDark -> MaterialTheme.colorScheme.onSurface
                    else -> BotanicalDeepText
                },
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SegmentedStatCell(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 3.dp)
        )
    }
}

@Composable
private fun SegmentedViewCell(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .background(if (selected) activeBg else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (selected) activeTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 3.dp)
        )
    }
}

@Composable
private fun BranchFilterPill(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeBorder: Color,
    activeText: Color,
    inactiveBg: Color,
    inactiveBorder: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(99.dp),
        color = if (selected) activeBg else inactiveBg,
        border = BorderStroke(1.dp, if (selected) activeBorder else inactiveBorder),
        modifier = modifier.height(BRANCH_PILL_HEIGHT)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) activeText else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun generationBadgeLabel(gen: Int, isGu: Boolean): String = if (isGu) {
    when (gen) {
        1 -> "૧લી પેઢી"
        2 -> "૨જી પેઢી"
        3 -> "૩જી પેઢી"
        4 -> "૪થી પેઢી"
        5 -> "૫મી પેઢી"
        else -> "${toGujaratiDigits(gen)}મી પેઢી"
    }
} else {
    when (gen) {
        1 -> "1st Gen"
        2 -> "2nd Gen"
        3 -> "3rd Gen"
        else -> "${gen}th Gen"
    }
}

private fun generationTitle(gen: Int, isGu: Boolean): String = if (isGu) {
    when (gen) {
        1 -> "મૂળ પૂર્વજ"
        2 -> "બીજી પેઢી"
        3 -> "ત્રીજી પેઢી"
        4 -> "ચોથી પેઢી"
        5 -> "પાંચમી પેઢી"
        else -> "પેઢી ${toGujaratiDigits(gen)}"
    }
} else {
    when (gen) {
        1 -> "Root Ancestors"
        else -> "Generation $gen"
    }
}

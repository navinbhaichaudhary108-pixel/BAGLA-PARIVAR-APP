package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.domain.FamilyHierarchyHelper

// Organic Botanical & Warm Parchment Heritage Palette
val BotanicalSageGreen = Color(0xFF1E4635)
val BotanicalDeepText = Color(0xFF143326)
val BotanicalMossMuted = Color(0xFF3D5A4C)
val BotanicalParchmentBg = Color(0xFFF7F5EE)
val BotanicalCardSurface = Color(0xFFFFFFFF)
val BotanicalSageTint = Color(0xFFE8F2EC)
val BotanicalSageBorder = Color(0xFFB5CEBF)
val BotanicalWarmBorder = Color(0xFFE0D9C8)
val DiscoveryAmberBg = Color(0xFFFEF8E7)
val DiscoveryAmberBorder = Color(0xFFE0A832)
val DiscoveryAmberText = Color(0xFF7D4508)

/**
 * Dedicated "🔍 વડવા કડી શોધમાં (અન્ય ગામ શાખાઓ)" Discovery Section for unlinked village branches.
 * Displayed cleanly on both the Vamshvruksh and Family Profile & Heritage screens.
 */
@Composable
fun UnlinkedVillageBranchesSection(
    unlinkedBranches: List<FamilyProfile>,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    isAdmin: Boolean,
    onLinkToAncestor: (FamilyProfile) -> Unit,
    onViewBranchInTree: ((FamilyProfile) -> Unit)? = null,
    onAddUnlinkedBranch: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val containerBg = if (isDark) Color(0xFF231D15) else DiscoveryAmberBg
    val containerBorder = if (isDark) Color(0xFF7A5A20) else DiscoveryAmberBorder.copy(alpha = 0.7f)
    val cardBg = if (isDark) MaterialTheme.colorScheme.surface else BotanicalCardSurface
    val titleColor = if (isDark) Color(0xFFFDE68A) else BotanicalDeepText
    val accentSage = if (isDark) Color(0xFF7AD3A4) else BotanicalSageGreen

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("unlinked_branches_discovery_section"),
        shape = RoundedCornerShape(18.dp),
        color = containerBg,
        border = BorderStroke(1.2.dp, containerBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isGu) "🔍 વડવા કડી શોધમાં (અન્ય ગામ શાખાઓ)"
                        else "🔍 Ancestor Discovery (Unlinked Village Branches)",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp),
                        fontWeight = FontWeight.ExtraBold,
                        color = titleColor
                    )
                    Text(
                        text = if (isGu) {
                            "જે ગામની શાખાના મૂળ વડવા હાલ અજ્ઞાત છે — કડી મળતા જ મુખ્ય વંશવૃક્ષ સાથે જોડી શકાશે."
                        } else {
                            "Village branches whose common ancestor is being traced — link to the master tree anytime without re-entering data."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = if (isDark) Color(0xFFE5D4B3) else BotanicalMossMuted
                    )
                }

                if (unlinkedBranches.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isDark) Color(0xFF4A3615) else Color(0xFFFDECC8),
                        border = BorderStroke(1.dp, containerBorder)
                    ) {
                        Text(
                            text = if (isGu) "${toGujaratiDigits(unlinkedBranches.size)} શાખા"
                            else "${unlinkedBranches.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFFDE68A) else DiscoveryAmberText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (unlinkedBranches.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, BotanicalWarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isGu) {
                                "હાલ કોઈ અજ્ઞાત વડવા વાળી શાખા બાકી નથી. દૈયપ કે અન્ય ગામના પરિવારની સ્વતંત્ર શાખા ઉમેરવા નીચે ક્લિક કરો."
                            } else {
                                "No unlinked village branches right now. Add an independent village branch (e.g., Daiyap) below."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted
                        )
                        if (onAddUnlinkedBranch != null) {
                            OutlinedButton(
                                onClick = onAddUnlinkedBranch,
                                border = BorderStroke(1.2.dp, accentSage),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("add_unlinked_village_branch_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = accentSage,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "🌿 અન્ય ગામની સ્વતંત્ર શાખા ઉમેરો" else "🌿 Add Unlinked Village Branch",
                                    fontWeight = FontWeight.Bold,
                                    color = accentSage,
                                    fontSize = 13.5.sp
                                )
                            }
                        }
                    }
                }
            } else {
                unlinkedBranches.forEach { branch ->
                    val branchMembers = remember(branch, allMembers) {
                        FamilyHierarchyHelper.resolveMembersForProfile(branch, allMembers)
                    }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        border = BorderStroke(1.dp, if (isDark) MaterialTheme.colorScheme.outlineVariant else BotanicalWarmBorder),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlinked_branch_card_${branch.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) Color(0xFF1D382B) else BotanicalSageTint,
                                    border = BorderStroke(1.dp, BotanicalSageBorder),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.AccountTree,
                                            contentDescription = null,
                                            tint = accentSage,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = branch.displayTitle(language),
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isDark) MaterialTheme.colorScheme.onSurface else BotanicalDeepText
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (branch.mainVillage.isNotBlank()) {
                                            Text(
                                                text = "🏡 ${branch.mainVillage}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = accentSage
                                            )
                                        }
                                        if (branch.familyCode.isNotBlank()) {
                                            Text(
                                                text = "• ${branch.familyCode}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted
                                            )
                                        }
                                        Text(
                                            text = if (isGu) "• ${toGujaratiDigits(branchMembers.size)} સભ્યો"
                                            else "• ${branchMembers.size} members",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else BotanicalMossMuted
                                        )
                                    }
                                }
                            }

                            // Oral History Clue Note ("📝 જૂની માહિતી / સંકેત")
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) Color(0xFF2B241A) else BotanicalParchmentBg,
                                border = BorderStroke(1.dp, if (isDark) Color(0xFF4F412D) else BotanicalWarmBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = if (isDark) Color(0xFFFDE68A) else DiscoveryAmberText,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isGu) "📝 જૂની માહિતી / સંકેત" else "📝 Oral History / Clues",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFFFDE68A) else DiscoveryAmberText
                                        )
                                    }
                                    Text(
                                        text = branch.ancestorClues.ifBlank {
                                            if (isGu) "વડીલોની જૂની માહિતી હજુ ઉમેરાયેલ નથી — પ્રોફાઇલ સુધારી સંકેત ઉમેરો."
                                            else "No oral history clues recorded yet — edit profile to add elders' clues."
                                        },
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                                        color = if (isDark) MaterialTheme.colorScheme.onSurface else BotanicalDeepText
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (onViewBranchInTree != null && branch.mainVillage.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onViewBranchInTree(branch) },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, accentSage),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("view_unlinked_branch_${branch.id}")
                                    ) {
                                        Text(
                                            text = if (isGu) "🏡 ગામ જુઓ" else "🏡 View Village",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentSage,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (isAdmin) {
                                    Button(
                                        onClick = { onLinkToAncestor(branch) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = BotanicalSageGreen,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .weight(1.3f)
                                            .heightIn(min = 48.dp)
                                            .testTag("link_branch_to_ancestor_btn_${branch.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Link,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isGu) "🔗 વડવા સાથે જોડો" else "🔗 Link to Ancestor",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (onAddUnlinkedBranch != null) {
                    OutlinedButton(
                        onClick = onAddUnlinkedBranch,
                        border = BorderStroke(1.dp, accentSage),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_unlinked_village_branch_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = accentSage,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "🌿 અન્ય ગામની સ્વતંત્ર શાખા ઉમેરો" else "🌿 Add Another Unlinked Branch",
                            fontWeight = FontWeight.Bold,
                            color = accentSage,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Admin modal ("🔗 વડવા સાથે જોડો") to merge an entire unlinked village branch under
 * an existing Master Tree ancestor without re-entering any member records.
 */
@Composable
fun LinkBranchToAncestorDialog(
    branchProfile: FamilyProfile,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirmLink: (
        profile: FamilyProfile,
        ancestor: FamilyMember,
        targetMainBranchName: String,
        branchRootMemberId: String?
    ) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val branchMembers = remember(branchProfile, allMembers) {
        FamilyHierarchyHelper.resolveMembersForProfile(branchProfile, allMembers)
    }
    val branchMemberIds = remember(branchMembers) { branchMembers.map { it.id }.toSet() }
    val candidateRoots = remember(branchProfile, allMembers) {
        FamilyHierarchyHelper.findCandidateBranchRoots(branchProfile, allMembers)
    }
    val ancestorCandidates = remember(allMembers, branchMemberIds) {
        allMembers
            .filter { it.id !in branchMemberIds }
            .ifEmpty { allMembers }
            .sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.displayName(language) })
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedAncestor by remember { mutableStateOf<FamilyMember?>(null) }
    var targetMainBranchName by remember { mutableStateOf(branchProfile.mainBranchName) }
    var selectedRootMemberId by remember {
        mutableStateOf(
            branchProfile.headMemberId.takeIf { it.isNotBlank() }
                ?: candidateRoots.firstOrNull()?.id
        )
    }

    val filteredAncestors = remember(ancestorCandidates, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) ancestorCandidates.take(25)
        else ancestorCandidates.filter { m ->
            m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.branchName.lowercase().contains(q) ||
                m.village.lowercase().contains(q)
        }.take(25)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isGu) "🔗 વડવા સાથે શાખા જોડો" else "🔗 Link Branch to Ancestor",
                fontWeight = FontWeight.ExtraBold,
                color = BotanicalDeepText
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DiscoveryAmberBg,
                    border = BorderStroke(1.dp, DiscoveryAmberBorder.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "${branchProfile.displayTitle(language)} ${if (branchProfile.mainVillage.isNotBlank()) "(${branchProfile.mainVillage})" else ""}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = BotanicalDeepText
                        )
                        if (branchProfile.ancestorClues.isNotBlank()) {
                            Text(
                                text = "📝 ${branchProfile.ancestorClues}",
                                fontSize = 12.sp,
                                color = DiscoveryAmberText
                            )
                        }
                        Text(
                            text = if (isGu) {
                                "આ શાખાના ${toGujaratiDigits(branchMembers.size)} સભ્યો ડેટા ફરી દાખલ કર્યા વિના મુખ્ય વંશવૃક્ષમાં જોડાઈ જશે."
                            } else {
                                "${branchMembers.size} member(s) in this branch will merge into the Master Tree with zero re-entry."
                            },
                            fontSize = 12.sp,
                            color = BotanicalMossMuted
                        )
                    }
                }

                Text(
                    text = if (isGu) "૧. મુખ્ય વંશવૃક્ષમાંથી વડવા (પૂર્વજ) પસંદ કરો *" else "1. Select Parent Ancestor from Master Tree *",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = BotanicalDeepText
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    placeholder = { Text(if (isGu) "વડવાનું નામ, શાખા કે ગામ શોધો..." else "Search ancestor name or branch...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("link_ancestor_search_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BotanicalParchmentBg,
                    border = BorderStroke(1.dp, BotanicalWarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (filteredAncestors.isEmpty()) {
                            Text(
                                text = if (isGu) "કોઈ વડવા મળ્યા નથી." else "No ancestors found.",
                                fontSize = 12.5.sp,
                                color = BotanicalMossMuted,
                                modifier = Modifier.padding(8.dp)
                            )
                        } else {
                            filteredAncestors.take(8).forEach { member ->
                                val isSelected = selectedAncestor?.id == member.id
                                Surface(
                                    onClick = {
                                        selectedAncestor = member
                                        if (targetMainBranchName.isBlank()) {
                                            targetMainBranchName = member.branchName
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) BotanicalSageTint else Color.Transparent,
                                    border = if (isSelected) BorderStroke(1.2.dp, BotanicalSageGreen) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ancestor_candidate_${member.id}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = member.respectfulDisplayName(language),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = BotanicalDeepText
                                            )
                                            Text(
                                                text = buildString {
                                                    append(if (isGu) "પેઢી ${toGujaratiDigits(member.generation.toInt())}" else "Gen ${member.generation}")
                                                    if (member.branchName.isNotBlank()) append(" • ${member.branchName}")
                                                    if (member.village.isNotBlank()) append(" • ${member.village}")
                                                },
                                                fontSize = 11.5.sp,
                                                color = BotanicalMossMuted
                                            )
                                        }
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = BotanicalSageGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = targetMainBranchName,
                    onValueChange = { targetMainBranchName = it },
                    label = { Text(if (isGu) "૨. મુખ્ય શાખાનું નામ (દા.ત. ગોવદાભાઈ શાખા)" else "2. Main Branch Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (candidateRoots.isNotEmpty()) {
                    HorizontalDivider(color = BotanicalWarmBorder)
                    Text(
                        text = if (isGu) "૩. આ ગામ શાખાના કયા વડીલને વડવા સાથે જોડશો?" else "3. Branch Root Elder to Attach",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = BotanicalDeepText
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        candidateRoots.take(5).forEach { root ->
                            val isRootSelected = selectedRootMemberId == root.id
                            Surface(
                                onClick = { selectedRootMemberId = root.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isRootSelected) BotanicalSageTint else BotanicalParchmentBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isRootSelected) BotanicalSageGreen else BotanicalWarmBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${root.respectfulDisplayName(language)} (${root.village.ifBlank { branchProfile.mainVillage }})",
                                        fontSize = 13.sp,
                                        fontWeight = if (isRootSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = BotanicalDeepText,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isRootSelected) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = BotanicalSageGreen, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = selectedAncestor != null,
                onClick = {
                    selectedAncestor?.let { anc ->
                        onConfirmLink(
                            branchProfile,
                            anc,
                            targetMainBranchName.trim().ifBlank { anc.branchName },
                            selectedRootMemberId
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BotanicalSageGreen, contentColor = Color.White),
                modifier = Modifier.testTag("confirm_link_branch_btn")
            ) {
                Text(if (isGu) "🔗 વડવા સાથે જોડો" else "🔗 Link Branch", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isGu) "રદ કરો" else "Cancel")
            }
        }
    )
}

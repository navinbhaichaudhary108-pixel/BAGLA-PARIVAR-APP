package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.TreeCoupleUnit

// Elder-friendly color palette for Vamshvruksh gender & lineage coding
private val MaleBorderLight = Color(0xFF0E7490)       // Royal Teal / Blue
private val MaleBgLight = Color(0xFFF0F9FF)
private val MaleBorderDark = Color(0xFF38BDF8)
private val MaleBgDark = Color(0xFF0F2937)

// Female Member Card Palette — Natural Theme (Option 3)
private val FemaleBorderLight = FemaleNaturalBorderLight
private val FemaleBgLight = FemaleNaturalBgLight
private val FemaleBorderDark = FemaleNaturalBorderDark
private val FemaleBgDark = FemaleNaturalBgDark

private val DeceasedGoldBg = Color(0xFFFDE68A)
private val DeceasedGoldBorder = Color(0xFFD4AF37)
private val DeceasedGoldText = Color(0xFF451A03)

val LineageGlowGold = Color(0xFFD97706)
val LineageGlowEmerald = Color(0xFF059669)
private val LineageBgLight = Color(0xFFFFFBEB)
private val LineageBgDark = Color(0xFF2D2109)

/**
 * Compact live family counter strip at the top of Vamshvruksh:
 * કુલ પેઢીઓ | કુલ સભ્યો | કુલ શાખાઓ
 */
@Composable
fun FamilyStatsStrip(
    totalGenerations: Int,
    totalMembers: Int,
    totalBranches: Int,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val isGu = language == AppLanguage.GUJARATI
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("family_stats_strip"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatCounterPill(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Layers,
            value = totalGenerations.toString(),
            label = if (isGu) "કુલ પેઢીઓ" else "Generations",
            accent = MaterialTheme.colorScheme.primary
        )
        StatCounterPill(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Groups,
            value = totalMembers.toString(),
            label = if (isGu) "કુલ સભ્યો" else "Members",
            accent = Color(0xFF0E7490)
        )
        StatCounterPill(
            modifier = Modifier.weight(1f),
            icon = VamshvrukshIcons.TreesFilled,
            value = totalBranches.toString(),
            label = if (isGu) "કુલ શાખાઓ" else "Branches",
            accent = Color(0xFF15803D)
        )
    }
}

@Composable
private fun StatCounterPill(
    modifier: Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    accent: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Couple or Single Member Card used across all 3 Vamshvruksh view modes.
 * Pairs husband & wife side-by-side with a subtle heart/ring connector so children
 * branch cleanly beneath the couple. Never truncates names with "...".
 */
@Composable
fun CoupleTreeCard(
    unit: TreeCoupleUnit,
    language: AppLanguage,
    highlightedLineageIds: Set<String>,
    onMemberClick: (FamilyMember) -> Unit,
    modifier: Modifier = Modifier,
    fillFullWidth: Boolean = false,
    compactTreeNode: Boolean = false,
    currentUserMemberId: String? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isCoupleHighlighted = unit.containsAny(highlightedLineageIds)

    val containerBorderColor = when {
        isCoupleHighlighted -> LineageGlowGold
        unit.spouse != null -> MaterialTheme.colorScheme.outlineVariant
        else -> Color.Transparent
    }
    val containerBg = when {
        isCoupleHighlighted -> if (isDark) LineageBgDark else LineageBgLight
        unit.spouse != null -> MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f)
        else -> Color.Transparent
    }

    if (unit.spouse != null) {
        Surface(
            modifier = modifier
                .then(if (fillFullWidth) Modifier.fillMaxWidth() else Modifier)
                .testTag("couple_card_${unit.id}"),
            shape = RoundedCornerShape(18.dp),
            color = containerBg,
            border = BorderStroke(
                width = if (isCoupleHighlighted) 2.2.dp else 1.dp,
                color = containerBorderColor
            ),
            shadowElevation = if (isCoupleHighlighted) 6.dp else 2.dp
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                MemberNodeTile(
                    member = unit.primary,
                    language = language,
                    isHighlighted = unit.primary.id in highlightedLineageIds,
                    compact = compactTreeNode,
                    onClick = { onMemberClick(unit.primary) },
                    isCurrentUser = currentUserMemberId != null && unit.primary.id == currentUserMemberId,
                    modifier = if (fillFullWidth) Modifier.weight(1f) else Modifier
                )

                // Subtle Heart/Ring Connector between Husband & Wife
                Box(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    HorizontalDivider(
                        modifier = Modifier.width(18.dp),
                        thickness = 2.dp,
                        color = if (isCoupleHighlighted) LineageGlowGold else Color(0xFFD4AF37).copy(alpha = 0.7f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isCoupleHighlighted) LineageGlowGold else Color(0xFFFFF1F2),
                        border = BorderStroke(1.2.dp, if (isCoupleHighlighted) Color.White else Color(0xFFE11D48)),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = "Spouse link",
                                tint = if (isCoupleHighlighted) Color.White else Color(0xFFE11D48),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                MemberNodeTile(
                    member = unit.spouse,
                    language = language,
                    isHighlighted = unit.spouse.id in highlightedLineageIds,
                    compact = compactTreeNode,
                    onClick = { onMemberClick(unit.spouse) },
                    isCurrentUser = currentUserMemberId != null && unit.spouse.id == currentUserMemberId,
                    modifier = if (fillFullWidth) Modifier.weight(1f) else Modifier
                )
            }
        }
    } else {
        MemberNodeTile(
            member = unit.primary,
            language = language,
            isHighlighted = unit.primary.id in highlightedLineageIds,
            compact = compactTreeNode,
            onClick = { onMemberClick(unit.primary) },
            isCurrentUser = currentUserMemberId != null && unit.primary.id == currentUserMemberId,
            modifier = modifier.then(if (fillFullWidth) Modifier.fillMaxWidth() else Modifier)
        )
    }
}

/**
 * Individual Member Node tile with:
 * - Royal Teal/Blue border for Male, Warm Natural Beige-Gold (#F6E9D4) & Earthy Gold/Ochre for Female
 * - Prominent glowing Royal Golden Border (#D4AF37, 2.5dp) + "તમે" (You) pill badge for the logged-in user
 * - Automatic "સ્વ. " name prefix + traditional Indian floral garland border frame for deceased members
 * - Glowing Gold/Emerald highlight when part of highlighted ancestral lineage
 * - Full multi-line name wrapping (NEVER cut off with "...")
 */
@Composable
fun MemberNodeTile(
    member: FamilyMember,
    language: AppLanguage,
    isHighlighted: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrentUser: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isGu = language == AppLanguage.GUJARATI
    val isMale = member.gender.equals("MALE", ignoreCase = true)
    val isDeceased = member.isDeceased

    val avatarAccentColor = when {
        isCurrentUser -> RoyalUserGold
        isHighlighted -> LineageGlowGold
        isMale -> if (isDark) MaleBorderDark else MaleBorderLight
        else -> if (isDark) FemaleBorderDark else FemaleBorderLight
    }
    val cardBorderColor = when {
        isCurrentUser -> RoyalUserGold
        isHighlighted -> LineageGlowGold
        isDeceased -> DeceasedGoldBorder
        isMale -> if (isDark) MaleBorderDark else MaleBorderLight
        else -> if (isDark) FemaleBorderDark else FemaleBorderLight
    }
    val bgColor = when {
        isHighlighted && !isCurrentUser -> if (isDark) LineageBgDark else LineageBgLight
        isMale -> if (isDark) MaleBgDark else MaleBgLight
        else -> if (isDark) FemaleBgDark else FemaleBgLight
    }

    val cardShape = RoundedCornerShape(14.dp)
    val minCardWidth = if (compact) 122.dp else 136.dp
    val maxCardWidth = if (compact) 148.dp else 226.dp

    val cardBorder = when {
        isCurrentUser -> BorderStroke(width = 2.5.dp, brush = royalGoldenBorderBrush())
        isHighlighted -> BorderStroke(width = 2.2.dp, color = cardBorderColor)
        isDeceased -> BorderStroke(width = 1.2.dp, color = DeceasedGoldBorder.copy(alpha = 0.7f))
        else -> BorderStroke(width = 1.5.dp, color = cardBorderColor)
    }

    Box(
        modifier = modifier.then(if (isCurrentUser) Modifier.padding(5.dp) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .widthIn(min = minCardWidth, max = maxCardWidth)
                .royalGoldenUserGlow(enabled = isCurrentUser, cornerRadius = 14.dp)
                .then(
                    if (isCurrentUser) {
                        Modifier.shadow(
                            elevation = 8.dp,
                            shape = cardShape,
                            ambientColor = RoyalUserGold,
                            spotColor = RoyalUserGold
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(cardShape)
                .clickable(onClick = onClick)
                .floralTributeGarlandFrame(
                    enabled = isDeceased,
                    cornerRadius = 14.dp,
                    compact = compact
                )
                .testTag("tree_member_node_${member.id}"),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = bgColor),
            border = cardBorder,
            elevation = CardDefaults.cardElevation(
                defaultElevation = when {
                    isCurrentUser -> 6.dp
                    isHighlighted -> 5.dp
                    isDeceased -> 2.dp
                    else -> 1.dp
                }
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isDeceased) 14.dp else 10.dp,
                        vertical = if (isDeceased) 14.dp else 10.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Top badges row: "તમે" (You) royal pill badge and/or lineage highlight pill
                if (isCurrentUser || isHighlighted) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isCurrentUser) {
                            CurrentUserGoldenBadge(
                                isGu = isGu,
                                modifier = Modifier.testTag("tree_current_user_badge_${member.id}")
                            )
                        }
                        if (isHighlighted) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = LineageGlowEmerald,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Lineage",
                                        tint = Color.White,
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = if (isGu) "વંશ" else "Path",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                VamshvrukshAvatar(
                    member = member,
                    size = if (compact) 42.dp else 46.dp,
                    borderColor = avatarAccentColor
                )

                // Full Name with automatic "સ્વ. " prefix for deceased members — NEVER truncated with "..."!
                Text(
                    text = member.respectfulDisplayName(language),
                    style = if (compact) {
                        MaterialTheme.typography.labelLarge
                    } else {
                        MaterialTheme.typography.bodyMedium
                    },
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    softWrap = true,
                    maxLines = 3,
                    lineHeight = if (compact) 17.sp else 19.sp
                )

                val locSubtitle = member.primaryLocation()
                val subtitle = locSubtitle.ifBlank { member.profession }
                if (subtitle.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (locSubtitle.isNotBlank()) {
                            MapPinIcon(size = 12.dp, tint = LocationPinAccentColor)
                        }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            softWrap = true,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DeceasedGoldenBadge(isGu: Boolean, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(99.dp),
        color = DeceasedGoldBg,
        border = BorderStroke(1.dp, DeceasedGoldBorder)
    ) {
        Text(
            text = if (isGu) "સ્વ." else "Late",
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = DeceasedGoldText
        )
    }
}

@Composable
fun VamshvrukshAvatar(
    member: FamilyMember,
    size: Dp,
    borderColor: Color = MaterialTheme.colorScheme.secondary
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(borderColor.copy(alpha = 0.14f))
            .border(1.8.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (member.profilePhotoUri.isNotBlank()) {
            AsyncImage(
                model = member.profilePhotoUri,
                contentDescription = member.fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        } else {
            val initial = member.gujaratiName.ifBlank { member.fullName }.trim().firstOrNull()?.uppercase() ?: ""
            if (initial.isNotBlank()) {
                Text(
                    text = initial,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = borderColor
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = member.fullName,
                    tint = borderColor,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}

/**
 * Interactive Quick-Action Bottom Sheet opened when tapping any member in Vamshvruksh.
 * Shows full details, Call & WhatsApp buttons, View Full Profile, Highlight Lineage,
 * and "+ સંતાન ઉમેરો" (Add Child with parent pre-selected).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberQuickActionBottomSheet(
    member: FamilyMember,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    isLineageHighlighted: Boolean,
    onDismiss: () -> Unit,
    onViewFullProfile: (String) -> Unit,
    onAddChild: (FamilyMember) -> Unit,
    onHighlightLineage: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val byId = allMembers.associateBy { it.id }

    val father = member.fatherId.takeIf { it.isNotBlank() }?.let { byId[it] }
    val mother = member.motherId.takeIf { it.isNotBlank() }?.let { byId[it] }
    val spouse = member.spouseId.takeIf { it.isNotBlank() }?.let { byId[it] }
        ?: allMembers.firstOrNull { it.spouseId == member.id }
    val childrenCount = allMembers.count { it.fatherId == member.id || it.motherId == member.id }

    val primaryPhone = member.phone.ifBlank { member.whatsappNumber }.trim()
    val whatsappPhone = member.whatsappNumber.ifBlank { member.phone }.trim()
    val isMale = member.gender.equals("MALE", ignoreCase = true)
    val accentColor = if (isMale) MaleBorderLight else FemaleBorderLight

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Avatar + Full Name + Deceased Golden Badge + Gen/Branch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                VamshvrukshAvatar(member = member, size = 68.dp, borderColor = accentColor)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (member.isDeceased) {
                            DeceasedGoldenBadge(isGu = isGu)
                        }
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = accentColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isGu) "પેઢી ${member.generation}" else "Gen ${member.generation}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                    }
                    Text(
                        text = member.respectfulDisplayName(language),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = true
                    )
                    if (member.branchName.isNotBlank()) {
                        Text(
                            text = if (isGu) "શાખા: ${member.branchName}" else "Branch: ${member.branchName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Direct Call & WhatsApp Row (when phone is available)
            if (primaryPhone.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { ContactAndExportHelpers.dialPhone(context, primaryPhone) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_call_button"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF0E7490).copy(alpha = 0.14f),
                            contentColor = Color(0xFF0E7490)
                        )
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = "Call", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "કોલ કરો" else "Call",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            ContactAndExportHelpers.openWhatsApp(
                                context = context,
                                rawPhone = whatsappPhone,
                                message = if (isGu) "જય શ્રી કૃષ્ણ, ${member.displayName(language)}" else "Namaste ${member.displayName(language)}"
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_whatsapp_button"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = Color(0xFF15803D).copy(alpha = 0.14f),
                            contentColor = Color(0xFF15803D)
                        )
                    ) {
                        Icon(Icons.Filled.Chat, contentDescription = "WhatsApp", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "WhatsApp",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Family & Info Details Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val fatherLabel = father?.displayName(language) ?: member.fatherName
                    val motherLabel = mother?.displayName(language) ?: member.motherName
                    val spouseLabel = spouse?.displayName(language).orEmpty()
                    val location = listOf(member.village, member.city, member.currentLocation)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(", ")
                    val work = listOf(member.businessName, member.profession)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" • ")

                    if (fatherLabel.isNotBlank()) {
                        QuickDetailRow(
                            label = if (isGu) "પિતા" else "Father",
                            value = fatherLabel
                        )
                    }
                    if (motherLabel.isNotBlank()) {
                        QuickDetailRow(
                            label = if (isGu) "માતા" else "Mother",
                            value = motherLabel
                        )
                    }
                    if (spouseLabel.isNotBlank()) {
                        QuickDetailRow(
                            label = if (isGu) "જીવનસાથી" else "Spouse",
                            value = spouseLabel
                        )
                    }
                    QuickDetailRow(
                        label = if (isGu) "સંતાનો" else "Children",
                        value = if (isGu) "$childrenCount સંતાન" else "$childrenCount children"
                    )
                    if (primaryPhone.isNotBlank()) {
                        QuickDetailRow(
                            label = if (isGu) "મોબાઈલ" else "Mobile",
                            value = primaryPhone
                        )
                    }
                    if (location.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MapPinIcon(
                                size = 16.dp,
                                tint = LocationPinAccentColor
                            )
                            Text(
                                text = location,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (work.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Filled.Work,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = work,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Primary Action: "+ સંતાન ઉમેરો" (Add Child with parent pre-selected)
            Button(
                onClick = {
                    onDismiss()
                    onAddChild(member)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sheet_add_child_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Filled.PersonAdd, contentDescription = "Add Child", modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isGu) "+ સંતાન ઉમેરો" else "+ Add Child",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
            }

            // Secondary Actions: View Full Profile + Highlight Lineage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onViewFullProfile(member.id)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_view_profile_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Badge, contentDescription = "Full Profile", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGu) "પૂર્ણ પ્રોફાઈલ" else "Full Profile",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                FilledTonalButton(
                    onClick = {
                        onHighlightLineage(member)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_highlight_lineage_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isLineageHighlighted) LineageGlowGold.copy(alpha = 0.22f)
                        else MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = "Highlight Lineage",
                        modifier = Modifier.size(18.dp),
                        tint = LineageGlowGold
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGu) "વંશાવળી જુઓ" else "My Lineage",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 76.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

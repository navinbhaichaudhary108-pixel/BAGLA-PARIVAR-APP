package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.domain.RelationshipFinder
import com.example.domain.TreeCoupleUnit
import java.util.Calendar

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.example.domain.VamshvrukshTreeLayoutEngine
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.heightIn

// Strict uniform geometry for every Vanshvruksh member card across all generations (100% base scale)
val TREE_NODE_WIDTH = VamshvrukshTreeLayoutEngine.BASE_CARD_WIDTH_DP.dp
val TREE_NODE_HEIGHT = VamshvrukshTreeLayoutEngine.BASE_CARD_HEIGHT_DP.dp
val TREE_NODE_BORDER_WIDTH = 1.25.dp
val TREE_COUPLE_CONNECTOR_WIDTH = VamshvrukshTreeLayoutEngine.BASE_SPOUSE_GAP_DP.dp

// Clean, uniform Vanshvruksh color tokens (subtle blue for Male, warm cream-peach for Female)
val TreeMaleBorderLight = Color(0xFF4A90B8)
val TreeMaleBgLight = Color(0xFFF3F8FD)
val TreeMaleBorderDark = Color(0xFF60A5FA)
val TreeMaleBgDark = Color(0xFF132635)

val TreeFemaleBorderLight = Color(0xFFD49B6A)
val TreeFemaleBgLight = Color(0xFFFDF3E7)
val TreeFemaleBorderDark = Color(0xFFE5B88A)
val TreeFemaleBgDark = Color(0xFF2F2318)

val TreeConnectorBlackLight = Color(0xFF18181B)
val TreeConnectorBlackDark = Color(0xFFD4D4D8)

private val DeceasedGoldBg = Color(0xFFFDE68A)
private val DeceasedGoldBorder = Color(0xFFD4AF37)
private val DeceasedGoldText = Color(0xFF451A03)

val LineageGlowGold = Color(0xFF1E4635)
val LineageGlowEmerald = Color(0xFF1E4635)
private val LineageBgLight = Color(0xFFE8F0EC)
private val LineageBgDark = Color(0xFF173126)

private val SpouseHeartRose = Color(0xFFE11D48)
private val SpouseHeartRoseDark = Color(0xFFFB7185)
private val SpouseHeartBgLight = Color(0xFFFFF1F2)
private val SpouseHeartBorderLight = Color(0xFFFECDD3)
private val SpouseHeartBgDark = Color(0xFF3B1822)
private val SpouseHeartBorderDark = Color(0xFF881337)

private val SpouseHeartGold = Color(0xFFC5A059)
private val SpouseHeartGoldDark = Color(0xFFD9B872)
private val SpouseHeartGoldBgLight = Color(0xFFFFFBEB)
private val SpouseHeartGoldBgDark = Color(0xFF2B2314)

/**
 * Converts ASCII digits to Gujarati numerals when Gujarati mode is active.
 */
fun toGujaratiDigits(value: Int): String = toGujaratiDigits(value.toString())

fun toGujaratiDigits(text: String): String {
    val guDigits = charArrayOf('૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯')
    val sb = StringBuilder(text.length)
    for (ch in text) {
        if (ch in '0'..'9') {
            sb.append(guDigits[ch - '0'])
        } else {
            sb.append(ch)
        }
    }
    return sb.toString()
}

/**
 * Couple or Single Member node rendered with strict geometric uniformity across all view modes.
 * In visual tree modes (compactTreeNode = true), couples have NO outer container padding so
 * every married card and every single/leaf card has the EXACT SAME 132dp x 126dp box dimensions
 * and aligns flush across every generation row.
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
    val lineColor = when {
        isCoupleHighlighted -> LineageGlowGold
        isDark -> TreeConnectorBlackDark
        else -> TreeConnectorBlackLight
    }

    if (unit.spouse != null) {
        Row(
            modifier = modifier
                .then(if (fillFullWidth) Modifier.fillMaxWidth() else Modifier)
                .testTag("couple_card_${unit.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            MemberNodeTile(
                member = unit.primary,
                language = language,
                isHighlighted = unit.primary.id in highlightedLineageIds,
                compact = compactTreeNode,
                onClick = { onMemberClick(unit.primary) },
                modifier = if (fillFullWidth) Modifier.weight(1f) else Modifier
            )

            // Centered horizontal spouse connector line with decorative Heart badge
            Box(
                modifier = Modifier
                    .width(if (compactTreeNode) TREE_COUPLE_CONNECTOR_WIDTH else 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(TREE_NODE_BORDER_WIDTH)
                        .background(lineColor)
                )
                SpouseHeartBadge(
                    isHighlighted = isCoupleHighlighted,
                    badgeSize = 22.dp,
                    unitId = unit.id
                )
            }

            MemberNodeTile(
                member = unit.spouse,
                language = language,
                isHighlighted = unit.spouse.id in highlightedLineageIds,
                compact = compactTreeNode,
                onClick = { onMemberClick(unit.spouse) },
                modifier = if (fillFullWidth) Modifier.weight(1f) else Modifier
            )
        }
    } else {
        MemberNodeTile(
            member = unit.primary,
            language = language,
            isHighlighted = unit.primary.id in highlightedLineageIds,
            compact = compactTreeNode,
            onClick = { onMemberClick(unit.primary) },
            modifier = modifier.then(if (fillFullWidth) Modifier.fillMaxWidth() else Modifier)
        )
    }
}

/**
 * Decorative centered Heart circular badge rendered at the midpoint of every
 * husband-wife connector bar across Vertical List, Horizontal Branch, Top-Down, and Full-Screen trees.
 */
@Composable
fun SpouseHeartBadge(
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 22.dp,
    unitId: String? = null
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bgColor = when {
        isHighlighted -> if (isDark) SpouseHeartGoldBgDark else SpouseHeartGoldBgLight
        isDark -> SpouseHeartBgDark
        else -> SpouseHeartBgLight
    }
    val borderColor = when {
        isHighlighted -> SpouseHeartGold
        isDark -> SpouseHeartBorderDark
        else -> SpouseHeartBorderLight
    }
    val heartTint = when {
        isHighlighted -> if (isDark) SpouseHeartGoldDark else SpouseHeartGold
        isDark -> SpouseHeartRoseDark
        else -> SpouseHeartRose
    }

    val tag = if (unitId != null) "spouse_heart_badge_$unitId" else "spouse_heart_badge"
    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(if (isHighlighted) 1.25.dp else 1.dp, borderColor),
        shadowElevation = 1.dp,
        modifier = modifier
            .size(badgeSize)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = heartTint,
                modifier = Modifier.size(badgeSize * 0.56f)
            )
        }
    }
}

/**
 * Clean, strictly uniform Member Node Card:
 * - Fixed identical dimensions (132dp x 126dp in tree views; fixed 130dp height in vertical list)
 * - Subtle blue border & soft blue fill for Male; warm cream-peach border & fill for Female
 * - Zero heavy gold glow, zero outer ring, zero "તમે" badge
 * - Respectful "સ્વ. " prefix + clean non-intrusive corner [સ્વ.] tag for deceased ancestors
 */
@Composable
fun MemberNodeTile(
    member: FamilyMember,
    language: AppLanguage,
    isHighlighted: Boolean,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val isGu = language == AppLanguage.GUJARATI
    val isMale = member.gender.equals("MALE", ignoreCase = true)
    val isDeceased = member.isDeceased

    val avatarAccentColor = when {
        isHighlighted -> LineageGlowGold
        isMale -> if (isDark) TreeMaleBorderDark else TreeMaleBorderLight
        else -> if (isDark) TreeFemaleBorderDark else TreeFemaleBorderLight
    }
    val cardBorderColor = when {
        isHighlighted -> LineageGlowGold
        isMale -> if (isDark) TreeMaleBorderDark else TreeMaleBorderLight
        else -> if (isDark) TreeFemaleBorderDark else TreeFemaleBorderLight
    }
    val bgColor = when {
        isHighlighted -> if (isDark) LineageBgDark else LineageBgLight
        isMale -> if (isDark) TreeMaleBgDark else TreeMaleBgLight
        else -> if (isDark) TreeFemaleBgDark else TreeFemaleBgLight
    }

    val cardShape = RoundedCornerShape(12.dp)
    val sizeModifier = if (compact) {
        modifier
            .requiredSize(width = TREE_NODE_WIDTH, height = TREE_NODE_HEIGHT)
    } else {
        modifier.heightIn(min = 136.dp)
    }

    val currentDensity = LocalDensity.current
    val cardDensity = if (compact) {
        // Inside the zoomable tree canvas, zoom is applied uniformly to the entire tree container;
        // cap local fontScale slightly so elder font settings never cause text overflow inside fixed boxes.
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale.coerceAtMost(1.08f)
        )
    } else {
        currentDensity
    }

    CompositionLocalProvider(LocalDensity provides cardDensity) {
        Card(
            modifier = sizeModifier
                .clip(cardShape)
                .clickable(onClick = onClick)
                .testTag("tree_member_node_${member.id}"),
            shape = cardShape,
            colors = CardDefaults.cardColors(containerColor = bgColor),
            border = BorderStroke(
                width = if (isHighlighted) 1.8.dp else TREE_NODE_BORDER_WIDTH,
                color = cardBorderColor
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Subtle non-intrusive [સ્વ.] corner tag for deceased ancestors (does not alter box size)
                if (isDeceased) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 4.dp, end = 4.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = DeceasedGoldBg,
                        border = BorderStroke(0.8.dp, DeceasedGoldBorder)
                    ) {
                        Text(
                            text = if (isGu) "સ્વ." else "Late",
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DeceasedGoldText,
                            lineHeight = 9.5.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    VamshvrukshAvatar(
                        member = member,
                        size = if (compact) 36.dp else 44.dp,
                        borderColor = avatarAccentColor
                    )

                    Spacer(Modifier.height(5.dp))

                    Text(
                        text = member.respectfulDisplayName(language),
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = if (compact) 11.5.sp else 13.sp,
                            lineHeight = if (compact) 14.5.sp else 17.sp
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )

                    val locSubtitle = member.primaryLocation()
                    val subtitle = locSubtitle.ifBlank { member.profession }
                    if (subtitle.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                lineHeight = 11.5.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
        shape = RoundedCornerShape(6.dp),
        color = DeceasedGoldBg,
        border = BorderStroke(0.9.dp, DeceasedGoldBorder)
    ) {
        Text(
            text = if (isGu) "સ્વ." else "Late",
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
            fontSize = 9.5.sp,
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
            .border(1.4.dp, borderColor, CircleShape),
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
                    style = MaterialTheme.typography.titleSmall,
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
 * Clean Member Detail Bottom Sheet ("સભ્ય પરિચય") opened when tapping any member card in Vanshvruksh.
 * Shows photo, age, city, profession, blood group, relationship, and
 * "📞 કૉલ", "💬 WhatsApp", and "✏️ સુધારો સૂચવો" buttons.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberQuickActionBottomSheet(
    member: FamilyMember,
    allMembers: List<FamilyMember>,
    language: AppLanguage,
    isLineageHighlighted: Boolean,
    currentUserMemberId: String? = null,
    onDismiss: () -> Unit,
    onViewFullProfile: (String) -> Unit,
    onSuggestEdit: (FamilyMember) -> Unit,
    onAddChild: (FamilyMember) -> Unit,
    onHighlightLineage: (FamilyMember) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val byId = remember(allMembers) { allMembers.associateBy { it.id } }

    val father = member.fatherId.takeIf { it.isNotBlank() }?.let { byId[it] }
    val mother = member.motherId.takeIf { it.isNotBlank() }?.let { byId[it] }
    val spouse = member.spouseId.takeIf { it.isNotBlank() }?.let { byId[it] }
        ?: allMembers.firstOrNull { it.spouseId == member.id }
    val childrenCount = remember(allMembers, member.id) {
        allMembers.count { it.fatherId == member.id || it.motherId == member.id }
    }

    val ageText = remember(member.birthDate, member.isDeceased, isGu) {
        computeMemberAgeDisplay(member.birthDate, member.isDeceased, isGu)
    }

    val relationText = remember(allMembers, currentUserMemberId, member.id, language) {
        if (!currentUserMemberId.isNullOrBlank() && currentUserMemberId != member.id) {
            val res = RelationshipFinder.findRelationship(
                members = allMembers,
                fromId = currentUserMemberId,
                toId = member.id,
                language = language
            )
            if (res.connected) {
                if (isGu) res.gujaratiTitle else res.englishTitle
            } else {
                ""
            }
        } else if (currentUserMemberId == member.id) {
            if (isGu) "સ્વયં (તમારી પ્રોફાઈલ)" else "Self"
        } else {
            ""
        }
    }

    val cityText = com.example.domain.displayOrDash(
        listOf(member.city, member.village, member.currentLocation)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
    )

    val professionText = com.example.domain.displayOrDash(
        listOf(member.profession, member.businessName)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" • ")
    )

    val bloodGroupText = com.example.domain.displayOrDash(member.bloodGroup)

    val familyLinkSummary = buildList {
        val fName = father?.displayName(language) ?: member.fatherName
        if (fName.isNotBlank()) add(if (isGu) "પિતા: $fName" else "Father: $fName")
        val mName = mother?.displayName(language) ?: member.motherName
        if (mName.isNotBlank()) add(if (isGu) "માતા: $mName" else "Mother: $mName")
        val spName = spouse?.displayName(language).orEmpty()
        if (spName.isNotBlank()) add(if (isGu) "જીવનસાથી: $spName" else "Spouse: $spName")
        if (childrenCount > 0) {
            add(if (isGu) "સંતાન: ${toGujaratiDigits(childrenCount)}" else "Children: $childrenCount")
        }
    }.joinToString(" • ")

    val relationshipDisplay = listOf(relationText, familyLinkSummary)
        .filter { it.isNotBlank() }
        .joinToString("\n")
        .ifBlank { if (isGu) "પેઢી ${toGujaratiDigits(member.generation.toInt())}" else "Gen ${member.generation}" }

    val primaryPhone = member.phone.ifBlank { member.whatsappNumber }.trim()
    val whatsappPhone = member.whatsappNumber.ifBlank { member.phone }.trim()
    val isMale = member.gender.equals("MALE", ignoreCase = true)
    val accentColor = if (isMale) TreeMaleBorderLight else TreeFemaleBorderLight

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.testTag("member_detail_bottom_sheet")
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
            // Sheet Title Bar: "સભ્ય પરિચય"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isGu) "સભ્ય પરિચય" else "Member Profile",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isGu) "બંધ કરો" else "Close"
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            // Profile Header: Photo + Name + Gen/Branch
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
                                text = if (isGu) "${toGujaratiDigits(member.generation.toInt())} પેઢી" else "Gen ${member.generation}",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor
                            )
                        }
                        if (member.branchName.isNotBlank()) {
                            Text(
                                text = member.branchName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                }
            }

            // Structured Info Details Card (Age, City, Profession, Blood Group, Relationship)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SheetInfoRow(
                        icon = Icons.Filled.Cake,
                        iconTint = Color(0xFFB45309),
                        label = if (isGu) "ઉંમર" else "Age",
                        value = ageText
                    )
                    SheetInfoRow(
                        icon = Icons.Filled.LocationOn,
                        iconTint = LocationPinAccentColor,
                        label = if (isGu) "શહેર / ગામ" else "City",
                        value = cityText
                    )
                    SheetInfoRow(
                        icon = Icons.Filled.Work,
                        iconTint = Color(0xFF0E7490),
                        label = if (isGu) "વ્યવસાય" else "Profession",
                        value = professionText
                    )
                    SheetInfoRow(
                        icon = Icons.Filled.Bloodtype,
                        iconTint = Color(0xFFB91C1C),
                        label = if (isGu) "બ્લડ ગ્રુપ" else "Blood Group",
                        value = bloodGroupText
                    )
                    SheetInfoRow(
                        icon = Icons.Filled.FamilyRestroom,
                        iconTint = MaterialTheme.colorScheme.primary,
                        label = if (isGu) "સંબંધ" else "Relationship",
                        value = relationshipDisplay
                    )
                }
            }

            // Primary 3 Action Buttons: "📞 કૉલ", "💬 WhatsApp", "✏️ સુધારો સૂચવો"
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        if (primaryPhone.isNotBlank()) {
                            ContactAndExportHelpers.dialPhone(context, primaryPhone)
                        } else {
                            Toast.makeText(
                                context,
                                if (isGu) "મોબાઈલ નંબર નોંધાયેલ નથી" else "Phone number not available",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("sheet_call_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF0E7490).copy(alpha = 0.14f),
                        contentColor = Color(0xFF0E7490)
                    )
                ) {
                    Icon(Icons.Filled.Call, contentDescription = "Call", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isGu) "કૉલ" else "Call",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (whatsappPhone.isNotBlank()) {
                            ContactAndExportHelpers.openWhatsApp(
                                context = context,
                                rawPhone = whatsappPhone,
                                message = if (isGu) "જય શ્રી કૃષ્ણ, ${member.displayName(language)}" else "Namaste ${member.displayName(language)}"
                            )
                        } else {
                            Toast.makeText(
                                context,
                                if (isGu) "WhatsApp નંબર નોંધાયેલ નથી" else "WhatsApp number not available",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("sheet_whatsapp_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = Color(0xFF15803D).copy(alpha = 0.14f),
                        contentColor = Color(0xFF15803D)
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "WhatsApp", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "WhatsApp",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        onDismiss()
                        onSuggestEdit(member)
                    },
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("sheet_suggest_edit_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp)
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Suggest Edit", modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isGu) "સુધારો સૂચવો" else "Suggest Edit",
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Secondary Row: Full Profile + Add Child
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Badge, contentDescription = "Full Profile", modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isGu) "પૂર્ણ પ્રોફાઈલ" else "Full Profile",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onAddChild(member)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_add_child_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = "Add Child", modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isGu) "સંતાન ઉમેરો" else "Add Child",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetInfoRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(17.dp)
        )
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

private fun computeMemberAgeDisplay(birthDateRaw: String, isDeceased: Boolean, isGu: Boolean): String {
    val clean = birthDateRaw.trim()
    if (clean.isBlank()) {
        return if (isDeceased) {
            if (isGu) "સ્વર્ગસ્થ પૂર્વજ" else "Deceased Ancestor"
        } else {
            com.example.domain.MISSING_VALUE_PLACEHOLDER
        }
    }
    val yearMatch = Regex("(19|20)\\d{2}").find(clean)?.value?.toIntOrNull()
    if (yearMatch != null) {
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val age = (currentYear - yearMatch).coerceIn(0, 120)
        return if (isDeceased) {
            if (isGu) "જન્મ: ${toGujaratiDigits(yearMatch)} (સ્વ.)" else "Born $yearMatch (Late)"
        } else {
            if (isGu) "${toGujaratiDigits(age)} વર્ષ ($clean)" else "$age yrs ($clean)"
        }
    }
    return clean
}

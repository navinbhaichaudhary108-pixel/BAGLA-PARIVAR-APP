package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.domain.FamilyHeritageHelper
import com.example.domain.HeritageCategorySpec
import com.example.domain.KuldeviHeroData
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

internal val HeritageAntiqueGold = Color(0xFFC5A059)
private val HeritageSageDeep = Color(0xFF132C21)
private val HeritageActionSoftGreen = Color(0xFFE8F0EC)
private val HeritagePillBorder = Color(0xFFE2E8E4)

/**
 * 1. Enhanced Royal Sage-Green (#1E4635) & Antique Gold (#C5A059) Kuldevi & Family Identity Hero Card.
 * Features Gotra/Kul ("ગોવદાભાઈ"), Ancestral Village ("રાણેસરી"), expandable
 * "🛕 દર્શન & મંદિર માહિતી" strip, and full-width antique-gold Google Maps navigation CTA.
 */
@Composable
fun HeritageKuldeviHeroCard(
    heroData: KuldeviHeroData,
    isGu: Boolean,
    onOpenMap: (String, String) -> Unit,
    onShareTemple: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    var darshanExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pinned_kuldevi_golden_banner"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, HeritageAntiqueGold),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(RoyalSageGreen, Color(0xFF163628), HeritageSageDeep)
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Header: Circular Antique Gold Temple Icon + Identity + Kuldevi Name
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = HeritageAntiqueGold,
                        border = BorderStroke(1.5.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalance,
                                contentDescription = "Kuldevi Temple",
                                tint = HeritageSageDeep,
                                modifier = Modifier.size(23.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "🙏 પરિવારની ઓળખ & કુળદેવી" else "🙏 FAMILY IDENTITY & KULDEVI",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF3D590),
                            letterSpacing = 0.2.sp
                        )
                        Text(
                            text = heroData.kuldeviName,
                            fontFamily = NavinAiGujaratiSerifFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (onEdit != null || onDelete != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            if (onEdit != null) {
                                IconButton(
                                    onClick = onEdit,
                                    modifier = Modifier.testTag("kuldevi_hero_edit_btn")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, HeritageAntiqueGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = if (isGu) "સુધારો" else "Edit",
                                            tint = RoyalSageGreen,
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (onDelete != null) {
                                IconButton(
                                    onClick = onDelete,
                                    modifier = Modifier.testTag("kuldevi_hero_delete_btn")
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFFEF2F2).copy(alpha = 0.94f),
                                        border = BorderStroke(1.dp, HeritageAntiqueGold)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = if (isGu) "ડીલીટ કરો" else "Delete",
                                            tint = Color(0xFFB91C1C),
                                            modifier = Modifier
                                                .padding(6.dp)
                                                .size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2-Column Identity Cards: ગોત્ર / કુળ & મૂળ ગામ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.13f),
                        border = BorderStroke(0.8.dp, HeritageAntiqueGold.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Text(
                                text = if (isGu) "ગોત્ર / કુળ" else "Gotra / Clan",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.sp,
                                color = Color(0xFFF3D590)
                            )
                            Text(
                                text = heroData.gotra,
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.13f),
                        border = BorderStroke(0.8.dp, HeritageAntiqueGold.copy(alpha = 0.45f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Text(
                                text = if (isGu) "મૂળ ગામ" else "Ancestral Village",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.sp,
                                color = Color(0xFFF3D590)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MapPinIcon(size = 14.dp, tint = LocationPinOnDarkAccent)
                                Text(
                                    text = heroData.ancestralVillage,
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Compact Expandable "🛕 દર્શન & મંદિર માહિતી" Inline Strip
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.Black.copy(alpha = 0.22f),
                    border = BorderStroke(0.8.dp, HeritageAntiqueGold.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { darshanExpanded = !darshanExpanded }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("kuldevi_darshan_strip_toggle"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isGu) "🛕 દર્શન & મંદિર માહિતી" else "🛕 Darshan & Temple Info",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFDF3D7)
                            )
                            Icon(
                                imageVector = if (darshanExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = if (darshanExpanded) "Collapse" else "Expand",
                                tint = HeritageAntiqueGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        AnimatedVisibility(visible = darshanExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                HorizontalDivider(color = HeritageAntiqueGold.copy(alpha = 0.25f))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Schedule,
                                        contentDescription = null,
                                        tint = HeritageAntiqueGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = heroData.darshanTimings,
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontSize = 12.sp,
                                        color = Color.White.copy(alpha = 0.92f)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        tint = HeritageAntiqueGold,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = heroData.festivalDates,
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFFDE68A)
                                    )
                                }
                                if (heroData.templeNote.isNotBlank()) {
                                    Text(
                                        text = heroData.templeNote,
                                        fontFamily = NotoSansGujaratiFamily,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.testTag("kuldevi_hero_temple_note")
                                    )
                                }
                            }
                        }
                    }
                }

                // Primary Gold Google Maps CTA + Compact Secondary WhatsApp Share Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onOpenMap(heroData.mapsQueryOrUrl, heroData.kuldeviName) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HeritageAntiqueGold,
                            contentColor = HeritageSageDeep
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kuldevi_temple_maps_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = "Temple Map",
                            tint = HeritageSageDeep,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "મંદિર લોકેશન (Google Maps)" else "Temple Location (Maps)",
                            fontFamily = NotoSansGujaratiFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = HeritageSageDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Surface(
                        onClick = onShareTemple,
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, HeritageAntiqueGold),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("kuldevi_temple_share_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = if (isGu) "મંદિર માહિતી શેર કરો" else "Share Temple Info",
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (isGu) "શેર" else "Share",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFDE68A),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 2. Single-Row 5-Category Horizontal Filter Bar (`36.dp` visual pill height inside `48.dp` accessible wrapper).
 * Active pill: solid `#1E4635`; Inactive pills: `#FFFFFF` with `#E2E8E4` border.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HeritageCategoryFilterBar(
    selectedCategoryCode: String?,
    isGu: Boolean,
    darkTheme: Boolean,
    availableCategories: List<HeritageCategorySpec> = FamilyHeritageHelper.CATEGORIES,
    onSelectCategory: (String?) -> Unit,
    onAddCategory: () -> Unit = {},
    onManageCategory: (HeritageCategorySpec) -> Unit = {}
) {
    val sageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("heritage_category_chips")
    ) {
        item(key = "cat_all") {
            HeritageFilterPill(
                emoji = "🌟",
                label = if (isGu) "બધા" else "All",
                selected = selectedCategoryCode == null,
                darkTheme = darkTheme,
                isCustom = false,
                onClick = { onSelectCategory(null) },
                onLongClick = null,
                testTag = "heritage_cat_all"
            )
        }
        items(availableCategories, key = { it.id.ifBlank { it.code } }) { spec ->
            HeritageFilterPill(
                emoji = spec.emoji,
                label = if (isGu) spec.guLabel else spec.enLabel,
                selected = selectedCategoryCode == spec.code,
                darkTheme = darkTheme,
                isCustom = spec.isCustom,
                onClick = {
                    onSelectCategory(if (selectedCategoryCode == spec.code) null else spec.code)
                },
                onLongClick = if (spec.isCustom) {
                    { onManageCategory(spec) }
                } else {
                    null
                },
                testTag = "heritage_cat_${spec.code}"
            )
        }
        item(key = "cat_add_custom") {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAddCategory)
                    .testTag("heritage_add_category_btn"),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(50),
                    color = if (darkTheme) Color(0xFF2A261D) else Color(0xFFFDFBF7),
                    border = BorderStroke(1.2.dp, HeritageAntiqueGold)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = if (isGu) "નવી કેટેગરી ઉમેરો" else "Add category",
                            tint = sageAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isGu) "કેટેગરી" else "Category",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = sageAccent,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeritageFilterPill(
    emoji: String,
    label: String,
    selected: Boolean,
    darkTheme: Boolean,
    isCustom: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    testTag: String
) {
    val activeBg = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen
    val activeText = if (darkTheme) HeritageSageDeep else Color.White
    val inactiveBg = if (darkTheme) Color(0xFF1F2421) else Color.White
    val inactiveBorder = if (darkTheme) Color(0xFF33443B) else if (isCustom) HeritageAntiqueGold.copy(alpha = 0.7f) else HeritagePillBorder
    val inactiveText = if (darkTheme) Color(0xFFE2ECE6) else DeepInk

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = if (isCustom) "Edit or delete category" else null
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.height(36.dp),
            shape = RoundedCornerShape(50),
            color = if (selected) activeBg else inactiveBg,
            border = if (selected) null else BorderStroke(1.dp, inactiveBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = emoji,
                    fontSize = 13.sp,
                    maxLines = 1
                )
                Text(
                    text = label,
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) activeText else inactiveText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isCustom && onLongClick != null) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        tint = if (selected) activeText.copy(alpha = 0.8f) else HeritageAntiqueGold,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}

/**
 * 3. Notion-Style Rich Heritage Story & Archive Card (`14.dp` radius, `1.dp` `#E2E8E4` border).
 * - Gold-bordered category pill + Year/Tithi tag + Admin-only Edit/Delete icons
 * - Optional 16:9 photo banner (tappable for full-screen zoom)
 * - Bold Gujarati title (17sp), readable expandable story (14sp), location/lineage subtitle
 * - Uniform 3-column bottom action bar (`38.dp` pill height): સાંભળો, લોકેશન, શેર
 */
@Composable
fun HeritageArchiveCard(
    record: CommunityRecord,
    language: AppLanguage,
    darkTheme: Boolean,
    isAdmin: Boolean,
    isSpeaking: Boolean,
    availableCategories: List<HeritageCategorySpec> = FamilyHeritageHelper.CATEGORIES,
    onToggleListen: () -> Unit,
    onOpenMap: () -> Unit,
    onShare: () -> Unit,
    onPhotoClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val spec = FamilyHeritageHelper.categorySpecFor(record.category, availableCategories)
    val yearOrTithi = FamilyHeritageHelper.extractYearOrTithiTag(record)
    val cardBg = if (darkTheme) Color(0xFF1F2421) else Color.White
    val cardBorder = if (darkTheme) Color(0xFF33443B) else HeritagePillBorder
    val titleColor = if (darkTheme) Color(0xFFF8FAFC) else DeepInk
    val bodyColor = if (darkTheme) Color(0xFFDCE5DF) else Color(0xFF2D3732)
    val mutedColor = if (darkTheme) Color(0xFFA7B5AD) else HomeMutedGray
    val sageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen

    var storyExpanded by remember(record.id) { mutableStateOf(false) }
    val cleanDetails = record.details.trim()
    val hasLongStory = cleanDetails.length > 160 || cleanDetails.count { it == '\n' } >= 4

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("heritage_story_card_${record.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (darkTheme) 1.dp else 1.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Gold-bordered Category Pill + Year/Tithi Tag + Admin-only Edit/Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (darkTheme) Color(0xFF2A261D) else Color(0xFFFDFBF7),
                    border = BorderStroke(1.dp, HeritageAntiqueGold),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Text(
                        text = "${spec.emoji} ${if (isGu) spec.guLabel else spec.enLabel}",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (darkTheme) Color(0xFFF3D590) else Color(0xFF7C5A16),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (yearOrTithi.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (darkTheme) Color(0xFF26352E) else HeritageActionSoftGreen
                        ) {
                            Text(
                                text = yearOrTithi,
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sageAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("heritage_edit_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isGu) "સુધારો" else "Edit",
                            tint = sageAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("heritage_delete_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = if (isGu) "ડીલીટ કરો" else "Delete",
                            tint = Color(0xFFB91C1C),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Optional 16:9 Tappable High-Resolution Photo Banner
            if (record.photoUri.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPhotoClick)
                        .testTag("heritage_photo_banner_${record.id}")
                ) {
                    AsyncImage(
                        model = record.photoUri,
                        contentDescription = record.displayTitle(language),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ZoomIn,
                                contentDescription = if (isGu) "ઝૂમ કરો" else "Zoom",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isGu) "ફોટો જુઓ" else "Zoom",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Title + Location / Lineage Subtitle
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = record.displayTitle(language),
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )

                val displayLocation = record.location.trim().takeIf {
                    it.isNotBlank() && !it.startsWith("http", ignoreCase = true)
                }
                if (record.subtitle.isNotBlank() || displayLocation != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (record.subtitle.isNotBlank()) {
                            Text(
                                text = record.subtitle.trim(),
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = sageAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (record.subtitle.isNotBlank() && displayLocation != null) {
                            Text(
                                text = "•",
                                fontSize = 12.sp,
                                color = mutedColor
                            )
                        }
                        if (displayLocation != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                MapPinIcon(size = 13.dp, tint = LocationPinAccentColor)
                                Text(
                                    text = displayLocation,
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontSize = 12.sp,
                                    color = mutedColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Readable Gujarati Story / Description (Expandable "વધુ વાંચો")
            if (cleanDetails.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = cleanDetails,
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 14.sp,
                        lineHeight = 21.sp,
                        color = bodyColor,
                        maxLines = if (storyExpanded || !hasLongStory) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasLongStory) {
                        TextButton(
                            onClick = { storyExpanded = !storyExpanded },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (storyExpanded) {
                                    if (isGu) "ઓછું વાંચો" else "Show Less"
                                } else {
                                    if (isGu) "વધુ વાંચો" else "Read More"
                                },
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = sageAccent
                            )
                        }
                    }
                }
            }

            // Uniform 3-Column Bottom Action Bar (38.dp visual height inside 48.dp touch target)
            val hasLocation = record.location.isNotBlank()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Listen (TTS)
                HeritageCardActionPill(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("heritage_listen_${record.id}"),
                    icon = if (isSpeaking) Icons.Filled.StopCircle else Icons.AutoMirrored.Filled.VolumeUp,
                    label = if (isSpeaking) {
                        if (isGu) "બંધ કરો" else "Stop"
                    } else {
                        if (isGu) "સાંભળો" else "Listen"
                    },
                    containerColor = if (isSpeaking) {
                        Color(0xFFB91C1C).copy(alpha = 0.14f)
                    } else if (darkTheme) {
                        Color(0xFF26352E)
                    } else {
                        HeritageActionSoftGreen
                    },
                    contentColor = if (isSpeaking) Color(0xFFB91C1C) else sageAccent,
                    borderColor = null,
                    enabled = true,
                    onClick = onToggleListen
                )

                // 2. Location (Google Maps if attached)
                HeritageCardActionPill(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("heritage_map_${record.id}"),
                    icon = Icons.Filled.LocationOn,
                    label = if (isGu) "લોકેશન" else "Location",
                    containerColor = if (darkTheme) Color(0xFF252A27) else Color.White,
                    contentColor = if (hasLocation) sageAccent else mutedColor.copy(alpha = 0.55f),
                    borderColor = if (hasLocation) {
                        sageAccent.copy(alpha = 0.45f)
                    } else {
                        HomeCardBorder.copy(alpha = 0.55f)
                    },
                    enabled = hasLocation,
                    onClick = onOpenMap
                )

                // 3. Share (Story + Photo)
                HeritageCardActionPill(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("heritage_share_${record.id}"),
                    icon = Icons.Filled.Share,
                    label = if (isGu) "શેર" else "Share",
                    containerColor = if (darkTheme) Color(0xFF252A27) else Color.White,
                    contentColor = sageAccent,
                    borderColor = sageAccent.copy(alpha = 0.45f),
                    enabled = true,
                    onClick = onShare
                )
            }
        }
    }
}

@Composable
private fun HeritageCardActionPill(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color?,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            shape = RoundedCornerShape(10.dp),
            color = containerColor,
            border = borderColor?.let { BorderStroke(1.dp, it) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Full-screen zoomable heritage photo dialog.
 */
@Composable
fun HeritagePhotoZoomDialog(
    photoUri: String,
    title: String,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.95f))
                .statusBarsPadding()
        ) {
            AsyncImage(
                model = photoUri,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            offset = if (nextScale > 1f) {
                                Offset(offset.x + pan.x, offset.y + pan.y)
                            } else {
                                Offset.Zero
                            }
                        }
                    }
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("heritage_photo_zoom_close")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

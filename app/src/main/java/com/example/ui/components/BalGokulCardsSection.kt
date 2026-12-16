package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyMember
import com.example.domain.BalGokulHelper
import com.example.ui.theme.DeepInk
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent

private val BalGopalSageDeep = Color(0xFF132C21)
private val BalGopalSoftGreen = Color(0xFFE8F0EC)
private val BalGopalCertFill = Color(0xFFF4F8F5)
private val BalGopalCardBorder = Color(0xFFE2E8E4)

/**
 * 3. "🌟 મહિનાનો સ્ટાર બાળ ગોપાલ (Star Kid Highlight)" Banner:
 * Compact Royal Sage-Green (#1E4635) & Antique Gold (#C5A059) banner showcasing
 * the child with the highest unique blessings count.
 */
@Composable
fun StarBalGokulBanner(
    starRecord: CommunityRecord,
    language: AppLanguage,
    onPhotoClick: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val count = BalGokulHelper.effectiveBlessingCount(starRecord)
    val countText = if (isGu) BalGokulHelper.toGujaratiDigits(count) else count.toString()
    val childName = starRecord.subtitle.trim().ifBlank {
        if (isGu) "પરિવારનું તેજસ્વી બાળક" else "Family Young Star"
    }
    val spec = BalGokulHelper.categorySpecFor(starRecord.category)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("star_bal_gopal_banner"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, HeritageAntiqueGold),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(RoyalSageGreen, Color(0xFF163628), BalGopalSageDeep)
                    )
                )
                .padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Child photo or gold star avatar
                Surface(
                    shape = CircleShape,
                    color = HeritageAntiqueGold,
                    border = BorderStroke(1.8.dp, Color(0xFFFDE68A)),
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .clickable(enabled = starRecord.photoUri.isNotBlank(), onClick = onPhotoClick)
                ) {
                    if (starRecord.photoUri.isNotBlank()) {
                        AsyncImage(
                            model = starRecord.photoUri,
                            contentDescription = childName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Star Kid",
                                tint = BalGopalSageDeep,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (isGu) "🌟 મહિનાનો સ્ટાર બાળ ગોપાલ" else "🌟 STAR BAL GOPAL",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFF3D590),
                        letterSpacing = 0.2.sp
                    )
                    Text(
                        text = childName,
                        fontFamily = NavinAiGujaratiSerifFamily,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${spec.emoji} ${starRecord.displayTitle(language)}",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 12.5.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (starRecord.location.isNotBlank()) {
                            Text(
                                text = "📍 ${starRecord.location.trim()}",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.sp,
                                color = Color(0xFFFDE68A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = HeritageAntiqueGold
                        ) {
                            Text(
                                text = if (isGu) "👏 $countText આશીર્વાદ" else "👏 $countText Blessings",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = BalGopalSageDeep,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4a. Single-row 6-category horizontal filter bar (`36.dp` visual pill height inside `48.dp` accessible wrapper).
 * Active pill: solid `#1E4635`; Inactive pills: `#FFFFFF` with `#E2E8E4` border.
 */
@Composable
fun BalGokulCategoryFilterBar(
    selectedCategoryCode: String?,
    isGu: Boolean,
    darkTheme: Boolean,
    onSelectCategory: (String?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bal_gopal_category_chips")
    ) {
        item(key = "bg_cat_all") {
            BalGokulFilterPill(
                label = if (isGu) "🌟 બધા" else "🌟 All",
                selected = selectedCategoryCode == null,
                darkTheme = darkTheme,
                onClick = { onSelectCategory(null) },
                testTag = "heritage_cat_all"
            )
        }
        items(BalGokulHelper.CATEGORIES, key = { it.code }) { spec ->
            BalGokulFilterPill(
                label = "${spec.emoji} ${if (isGu) spec.guLabel else spec.enLabel}",
                selected = selectedCategoryCode == spec.code,
                darkTheme = darkTheme,
                onClick = {
                    onSelectCategory(if (selectedCategoryCode == spec.code) null else spec.code)
                },
                testTag = "bal_gopal_cat_${spec.code}"
            )
        }
    }
}

@Composable
private fun BalGokulFilterPill(
    label: String,
    selected: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val activeBg = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen
    val activeText = if (darkTheme) BalGopalSageDeep else Color.White
    val inactiveBg = if (darkTheme) Color(0xFF1F2421) else Color.White
    val inactiveBorder = if (darkTheme) Color(0xFF33443B) else BalGopalCardBorder
    val inactiveText = if (darkTheme) Color(0xFFE2ECE6) else DeepInk

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.height(36.dp),
            shape = RoundedCornerShape(50),
            color = if (selected) activeBg else inactiveBg,
            border = if (selected) null else BorderStroke(1.dp, inactiveBorder)
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) activeText else inactiveText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 4b. Notion-style Royal Sage-Green & Antique Gold "બાળ ગોપાલ" Talent Card.
 * Enforces strict one-blessing-per-user state, shows blessers summary, optional wish chips,
 * zoomable 16:9 photo, and 3 uniform action buttons (`38.dp` height):
 * 1) 👏 આશીર્વાદ / ✅ આશીર્વાદ આપેલ છે
 * 2) 🏅 પ્રશંસા પત્ર (Certificate PNG)
 * 3) 📤 શેર
 */
@Composable
fun BalGopalTalentCard(
    record: CommunityRecord,
    members: List<FamilyMember>,
    language: AppLanguage,
    darkTheme: Boolean,
    hasBlessed: Boolean,
    canManage: Boolean,
    onBlessClick: (wishMessage: String) -> Unit,
    onAlreadyBlessedClick: () -> Unit,
    onCertificateClick: () -> Unit,
    onShareClick: () -> Unit,
    onPhotoClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val spec = BalGokulHelper.categorySpecFor(record.category)
    val blessingCount = BalGokulHelper.effectiveBlessingCount(record)
    val countDisplay = if (isGu) BalGokulHelper.toGujaratiDigits(blessingCount) else blessingCount.toString()

    val cardBg = if (darkTheme) Color(0xFF1F2421) else Color.White
    val cardBorder = if (darkTheme) Color(0xFF33443B) else BalGopalCardBorder
    val titleColor = if (darkTheme) Color(0xFFF8FAFC) else DeepInk
    val bodyColor = if (darkTheme) Color(0xFFDCE5DF) else Color(0xFF2D3732)
    val mutedColor = if (darkTheme) Color(0xFFA7B5AD) else HomeMutedGray
    val sageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen

    val blessersSummary = BalGokulHelper.buildBlessersSummaryLine(record, members, isGu)
    val quickWishes = if (isGu) BalGokulHelper.QUICK_WISHES_GU else BalGokulHelper.QUICK_WISHES_EN

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bal_gokul_card_${record.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (darkTheme) 1.dp else 1.5.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Gold-bordered Category Pill + Standard/Village Pill + Manage Icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (darkTheme) Color(0xFF2A261D) else Color(0xFFFDFBF7),
                        border = BorderStroke(1.dp, HeritageAntiqueGold)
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
                    if (record.location.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (darkTheme) Color(0xFF26352E) else BalGopalSoftGreen,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocationOn,
                                    contentDescription = null,
                                    tint = sageAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = record.location.trim(),
                                    fontFamily = NotoSansGujaratiFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = sageAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (canManage) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("bal_gopal_edit_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = if (isGu) "સુધારો" else "Edit",
                                tint = sageAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("bal_gopal_delete_${record.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = if (isGu) "કાઢી નાખો" else "Delete",
                                tint = mutedColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Optional 16:9 Artwork / Trophy / Certificate Photo (tappable for full-screen zoom)
            if (record.photoUri.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onPhotoClick)
                        .testTag("bal_gopal_photo_${record.id}")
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

            // Title + Child's Name ("🌟 આર્યનભાઈ પ્રવિણભાઈ ચૌધરી")
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = record.displayTitle(language),
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontSize = 17.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                if (record.subtitle.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = HeritageAntiqueGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = record.subtitle.trim(),
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = sageAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (record.details.isNotBlank()) {
                Text(
                    text = record.details.trim(),
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = bodyColor
                )
            }

            // Optional Quick Wish Chips when user has NOT blessed yet
            if (!hasBlessed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickWishes.forEach { wish ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (darkTheme) Color(0xFF26352E) else BalGopalSoftGreen,
                            border = BorderStroke(0.8.dp, sageAccent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onBlessClick(wish) }
                        ) {
                            Text(
                                text = wish,
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = sageAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Standardized 3-Button Bottom Action Bar (38.dp visual height inside 48.dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Strict One-Blessing-Per-User Button
                Box(
                    modifier = Modifier
                        .weight(1.35f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (hasBlessed) onAlreadyBlessedClick() else onBlessClick("")
                        }
                        .testTag("bal_gokul_bless_btn_${record.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (hasBlessed) {
                            if (darkTheme) Color(0xFF26352E) else BalGopalSoftGreen
                        } else {
                            RoyalSageGreen
                        },
                        border = if (hasBlessed) BorderStroke(1.dp, sageAccent) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (hasBlessed) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = if (isGu) "આશીર્વાદ આપેલ છે" else "Blessed",
                                    tint = sageAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = if (hasBlessed) {
                                    if (isGu) "આશીર્વાદ આપેલ છે ($countDisplay)" else "Blessed ($countDisplay)"
                                } else {
                                    if (isGu) "👏 આશીર્વાદ ($countDisplay)" else "👏 Bless ($countDisplay)"
                                },
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasBlessed) sageAccent else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 2. "🏅 પ્રશંસા પત્ર" Certificate Button (#F4F8F5 fill, #1E4635 border)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCertificateClick)
                        .testTag("bal_gopal_cert_btn_${record.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (darkTheme) Color(0xFF242D28) else BalGopalCertFill,
                        border = BorderStroke(1.dp, sageAccent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = if (isGu) "પ્રશંસા પત્ર" else "Certificate",
                                tint = sageAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isGu) "પ્રશંસા પત્ર" else "Cert.",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = sageAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3. "📤 શેર" Share Button
                Box(
                    modifier = Modifier
                        .weight(0.75f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onShareClick)
                        .testTag("bal_gopal_share_btn_${record.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = if (darkTheme) Color(0xFF252A27) else Color.White,
                        border = BorderStroke(1.dp, sageAccent.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = if (isGu) "શેર" else "Share",
                                tint = sageAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isGu) "શેર" else "Share",
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = sageAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Subtle inline blessers summary line
            if (blessersSummary.isNotBlank()) {
                Text(
                    text = blessersSummary,
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 11.5.sp,
                    color = mutedColor,
                    modifier = Modifier.testTag("bal_gopal_blessers_line_${record.id}")
                )
            }
        }
    }
}

/**
 * Preview, Share & Download dialog for the generated Gold & Royal Sage-Green
 * "બગલા પરિવાર • બાળ ગોપાલ પ્રશંસા પત્ર" PNG Certificate.
 */
@Composable
fun BalGokulCertificatePreviewDialog(
    bitmap: Bitmap,
    childName: String,
    isGu: Boolean,
    onShare: () -> Unit,
    onSaveToGallery: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = HeritageAntiqueGold
                    )
                    Text(
                        text = if (isGu) "બાળ ગોપાલ પ્રશંસા પત્ર" else "Bal Gopal Certificate",
                        fontFamily = NotoSansGujaratiFamily,
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = childName,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveToGallery,
                        border = BorderStroke(1.dp, RoyalSageGreen),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalSageGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("bal_gopal_cert_save_btn")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "સેવ કરો" else "Save",
                            fontFamily = NotoSansGujaratiFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onShare,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalSageGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp)
                            .testTag("bal_gopal_cert_share_btn")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "શેર કરો" else "Share",
                            fontFamily = NotoSansGujaratiFamily,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
    )
}

@Composable
fun BalGopalEmptyStateCard(
    isGu: Boolean,
    darkTheme: Boolean,
    hasCategoryFilter: Boolean,
    onResetFilter: () -> Unit,
    onAddKidsPost: () -> Unit
) {
    val cardBg = if (darkTheme) Color(0xFF1F2421) else Color.White
    val cardBorder = if (darkTheme) Color(0xFF33443B) else BalGopalCardBorder
    val sageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bal_gopal_empty_state"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (darkTheme) Color(0xFF26352E) else BalGopalSoftGreen,
                border = BorderStroke(1.dp, HeritageAntiqueGold),
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.ChildCare,
                        contentDescription = "Bal Gopal",
                        tint = sageAccent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            Text(
                text = if (hasCategoryFilter) {
                    if (isGu) "આ શ્રેણીમાં હજી કોઈ પોસ્ટ નથી" else "No posts in this category yet"
                } else {
                    if (isGu) "બાળ ગોપાલમાં હજી કોઈ પોસ્ટ નથી" else "No Bal Gopal Talent Posts Yet"
                },
                fontFamily = NotoSansGujaratiFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isGu) {
                    "બાળકોના ચિત્રો, શ્લોક, અભ્યાસ સિદ્ધિ કે રમતગમતના પ્રમાણપત્રો અહીં ઉમેરીને પરિવારના આશીર્વાદ મેળવો!"
                } else {
                    "Share kids' drawings, shlokas, academic results or sports awards to receive family blessings!"
                },
                fontFamily = NotoSansGujaratiFamily,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (hasCategoryFilter) {
                OutlinedButton(
                    onClick = onResetFilter,
                    border = BorderStroke(1.dp, sageAccent),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isGu) "બધી શ્રેણીઓ જુઓ" else "Show All", color = sageAccent, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onAddKidsPost,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("bal_gokul_empty_add_btn")
                ) {
                    Text(
                        text = if (isGu) "+ બાળકની પ્રતિભા ઉમેરો" else "+ Add Kid's Talent",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

package com.example.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.location.Geocoder
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyBusiness
import com.example.data.FamilyMember
import com.example.domain.BusinessLocationHelper
import com.example.domain.BusinessVisitingCardExporter
import com.example.domain.ContactAndExportHelpers
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmGoldContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val WhatsAppGreen = Color(0xFF1E7E3E)
private val VerifiedGreen = Color(0xFF1E7E3E)
private val RatingAmberBg = Color(0xFFFEF3C7)
private val RatingAmberBorder = Color(0xFFF59E0B)
private val RatingAmberText = Color(0xFF78350F)
private val ExperienceBeigeBg = Color(0xFFF3EFE6)
private val CreamButtonBg = Color(0xFFFAF8F3)
private val CreamButtonBorder = Color(0xFFD8CEBE)

private data class DigitalBusinessCardDisplay(
    val title: String,
    val subtitle: String,
    val categoryTag: String,
    val ownerLine: String,
    val mobileLine: String,
    val addressLine: String,
    val hoursLine: String,
    val descriptionLine: String,
    val ratingBadgeText: String,
    val experienceBadgeText: String,
    val reviewCount: Long
)

private fun formatIndianMobileDisplay(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return ""
    val digits = clean.filter { it.isDigit() }
    return when {
        digits.length == 10 -> "+91 ${digits.substring(0, 5)} ${digits.substring(5)}"
        digits.length == 12 && digits.startsWith("91") ->
            "+91 ${digits.substring(2, 7)} ${digits.substring(7)}"
        else -> clean
    }
}

private fun resolveBusinessCardDisplay(
    business: FamilyBusiness,
    isGu: Boolean
): DigitalBusinessCardDisplay {
    val nameTrim = business.businessName.trim()
    val subtitleTrim = business.subtitle.trim()
    val ownerTrim = business.ownerName.trim()
    val catTrim = business.category.trim()

    val title = nameTrim.ifBlank {
        if (isGu) "પરિવાર વ્યવસાય" else "Family Business"
    }

    val subtitle = when {
        subtitleTrim.isNotBlank() -> subtitleTrim
        ownerTrim.isNotBlank() && catTrim.isNotBlank() ->
            "$ownerTrim — ${catTrim.substringBefore("(").trim()}"
        ownerTrim.isNotBlank() -> ownerTrim
        else -> catTrim
    }

    val categoryTag = if (catTrim.isNotBlank()) {
        val emoji = BusinessLocationHelper.categoryEmoji(catTrim)
        if (catTrim.firstOrNull()?.isLetterOrDigit() == true) "$emoji $catTrim" else catTrim
    } else {
        ""
    }

    val rawPhone = business.phone.ifBlank { business.whatsappNumber }
    val mobileLine = formatIndianMobileDisplay(rawPhone)

    val addressTrim = business.address.trim()
    val cityTrim = business.city.trim().takeUnless {
        it.equals("India", ignoreCase = true) || it.equals("ભારત", ignoreCase = true)
    }.orEmpty()
    val addressLine = when {
        addressTrim.isNotBlank() && cityTrim.isNotBlank() && !addressTrim.contains(cityTrim, ignoreCase = true) ->
            "$addressTrim, $cityTrim"
        addressTrim.isNotBlank() -> addressTrim
        else -> BusinessLocationHelper.formatCleanShopLocation(business)
    }

    val hoursLine = business.openingHours.trim()
    val descriptionLine = business.description.trim()

    val reviewCount = business.effectiveReviewCount()
    val avgRating = business.effectiveAverageRating()
    val ratingBadgeText = if (reviewCount > 0L) {
        val avgStr = String.format(Locale.US, "%.1f", avgRating)
        if (isGu) "$avgStr ($reviewCount રિવ્યૂ)" else "$avgStr ($reviewCount)"
    } else {
        if (isGu) "0.0 (0 રિવ્યૂ)" else "0.0 (0)"
    }

    val expYears = business.experienceYears.coerceAtLeast(0)
    val experienceBadgeText = when {
        expYears > 0 && isGu -> "$expYears+ વર્ષનો અનુભવ"
        expYears > 0 -> "$expYears+ Yrs Exp"
        isGu -> "પરિવાર વ્યવસાય"
        else -> "Family Business"
    }

    return DigitalBusinessCardDisplay(
        title = title,
        subtitle = subtitle,
        categoryTag = categoryTag,
        ownerLine = ownerTrim,
        mobileLine = mobileLine,
        addressLine = addressLine,
        hoursLine = hoursLine,
        descriptionLine = descriptionLine,
        ratingBadgeText = ratingBadgeText,
        experienceBadgeText = experienceBadgeText,
        reviewCount = reviewCount
    )
}

/**
 * Professional Digital Business Card for "પરિવારના વ્યવસાયો":
 * - Top-right subtle "✏ સુધારો" & "🗑 દૂર કરો" management tools (owner/admin gated)
 * - Circular formal owner portrait photo with solid forest-green verified checkmark badge (✔)
 * - Fully editable business title, subtitle/tagline, category tag, experience years, metadata & description
 * - Single-row equal-height 3-badge trust/rating/experience bar (zero wrapping)
 * - Clean equal-width, equal-height 2x2 action grid (કૉલ કરો, WhatsApp, મેપ / લોકેશન, વિઝિટિંગ કાર્ડ ડાઉનલોડ)
 */
@Composable
fun ExecutiveBusinessCard(
    business: FamilyBusiness,
    ownerPhotoUri: String,
    isGu: Boolean,
    canManage: Boolean,
    isLiked: Boolean = false,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onMap: () -> Unit,
    onOpenVisitingCard: () -> Unit,
    onRecommend: () -> Unit,
    onChangePhoto: (() -> Unit)? = null,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val display = remember(business, isGu) { resolveBusinessCardDisplay(business, isGu) }
    val avatarUri = business.logoUri.ifBlank { ownerPhotoUri }

    val cardBg = if (isDark) Color(0xFF1A221E) else Color(0xFFFFFFFF)
    val cardBorder = if (isDark) Color(0xFF33443B) else Color(0xFFE5DFD2)
    val headingColor = if (isDark) Color(0xFFF5F3EC) else Color(0xFF1F2937)
    val subtitleColor = if (isDark) Color(0xFFB7C5BD) else Color(0xFF55625B)
    val metaBoxBg = if (isDark) Color(0xFF151C18) else Color(0xFFFCFBF7)
    val metaBoxBorder = if (isDark) Color(0xFF2B3A32) else Color(0xFFEBE4D6)
    val categoryPillBg = if (isDark) Color(0xFF242E28) else Color(0xFFF8F4EA)
    val categoryPillBorder = if (isDark) Color(0xFF3B4A41) else Color(0xFFE6DEC8)
    val bodyFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("business_card_${business.id}"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // 6. Top-right subtle Management Tools ("✏ સુધારો" & "🗑 દૂર કરો")
            if (canManage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onEdit)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("business_edit_btn_${business.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isGu) "સુધારો" else "Edit",
                            tint = if (isDark) BrightGold else RoyalMaroon,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isGu) "સુધારો" else "Edit",
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) BrightGold else RoyalMaroon
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDelete)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("business_delete_btn_${business.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = if (isGu) "દૂર કરો" else "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isGu) "દૂર કરો" else "Delete",
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // 1. Business Header & Identity: Circular Owner Portrait + Green Verified Badge + Title & Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(13.dp)
            ) {
                // Circular Owner Portrait with Green Circular Verified Badge (✔) + 1-tap DP Photo Setter for owner/admin
                Box(
                    modifier = Modifier
                        .size(66.dp)
                        .let { base ->
                            if (canManage && onChangePhoto != null) {
                                base
                                    .clickable(onClick = onChangePhoto)
                                    .testTag("business_dp_picker_${business.id}")
                            } else {
                                base
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(WarmGoldContainer.copy(alpha = 0.5f))
                            .border(2.dp, SaffronGold.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUri.isNotBlank()) {
                            AsyncImage(
                                model = avatarUri,
                                contentDescription = display.ownerLine,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_business_owner_avatar_1797129174499),
                                contentDescription = display.ownerLine,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                    }
                    // Subtle camera badge on top-right when owner/admin can change DP directly
                    if (canManage && onChangePhoto != null) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(1.8.dp)
                                .clip(CircleShape)
                                .background(RoyalMaroon)
                                .testTag("business_dp_camera_badge_${business.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PhotoCamera,
                                contentDescription = if (isGu) "DP ફોટો બદલો" else "Change DP Photo",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                    // Green circular verified badge (✔) on bottom-right
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color.White)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(VerifiedGreen)
                            .testTag("business_verified_avatar_badge_${business.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = if (isGu) "વેરિફાઇડ બિઝનેસ" else "Verified Business",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // Prominent Business Title & Subtitle
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = display.title,
                        fontFamily = InterFontFamily,
                        fontSize = 17.5.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = headingColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = display.subtitle,
                        fontFamily = bodyFont,
                        fontSize = 12.8.sp,
                        lineHeight = 18.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = subtitleColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Trust & Rating Badges: Single horizontal non-wrapping 3-column row with equal height & font size
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_status_badges_row_${business.id}"),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Badge 1: "✓ વેરિફાઇડ બિઝનેસ" (green background, white text)
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = VerifiedGreen,
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(2.5.dp))
                        Text(
                            text = if (isGu) "વેરિફાઇડ બિઝનેસ" else "Verified",
                            fontFamily = bodyFont,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            letterSpacing = (-0.15).sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Badge 2: Dynamic Rating & Review Count (tap to rate/like in real time)
                Surface(
                    onClick = onRecommend,
                    shape = RoundedCornerShape(99.dp),
                    color = if (isDark) Color(0xFF3A2D12) else RatingAmberBg,
                    border = BorderStroke(
                        width = if (isLiked) 1.2.dp else 0.9.dp,
                        color = if (isLiked) RatingAmberBorder else RatingAmberBorder.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .testTag("business_recommend_pill_${business.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = RatingAmberBorder,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(Modifier.width(2.5.dp))
                        Text(
                            text = display.ratingBadgeText,
                            fontFamily = bodyFont,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            letterSpacing = (-0.15).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) BrightGold else RatingAmberText,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Badge 3: Dynamic Years of Experience (from editable experienceYears field)
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (isDark) Color(0xFF26302A) else ExperienceBeigeBg,
                    border = BorderStroke(0.9.dp, if (isDark) Color(0xFF3B4A41) else Color(0xFFE2DFD7)),
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = display.experienceBadgeText,
                            fontFamily = bodyFont,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            letterSpacing = (-0.15).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFE2E6E3) else Color(0xFF374151),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // 2. Business Category Tag (Editable Soft Pill Banner)
            if (display.categoryTag.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = categoryPillBg,
                    border = BorderStroke(1.dp, categoryPillBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = display.categoryTag,
                        fontFamily = bodyFont,
                        fontSize = 12.8.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark) BrightGold else RoyalMaroon,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // 3. Structured, Bold Metadata (Uniformly Bold & Aligned Labels — 100% Dynamic)
            val hasAnyMeta = display.ownerLine.isNotBlank() ||
                display.mobileLine.isNotBlank() ||
                display.addressLine.isNotBlank() ||
                display.hoursLine.isNotBlank()
            if (hasAnyMeta) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = metaBoxBg,
                    border = BorderStroke(1.dp, metaBoxBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (display.ownerLine.isNotBlank()) {
                            BusinessCardMetadataRow(
                                icon = Icons.Filled.Person,
                                iconTint = if (isDark) BrightGold else RoyalMaroon,
                                label = if (isGu) "માલિક:" else "Owner:",
                                value = display.ownerLine,
                                labelColor = headingColor,
                                valueColor = if (isDark) Color(0xFFE7ECE9) else Color(0xFF262E2A),
                                isGu = isGu
                            )
                        }
                        if (display.mobileLine.isNotBlank()) {
                            BusinessCardMetadataRow(
                                icon = Icons.Filled.Phone,
                                iconTint = if (isDark) Color(0xFF4ADE80) else VerifiedGreen,
                                label = if (isGu) "મોબાઈલ:" else "Mobile:",
                                value = display.mobileLine,
                                labelColor = headingColor,
                                valueColor = if (isDark) Color(0xFFE7ECE9) else Color(0xFF1F2937),
                                isGu = isGu,
                                useLatinValueFont = true
                            )
                        }
                        if (display.addressLine.isNotBlank()) {
                            BusinessCardMetadataRow(
                                icon = Icons.Filled.LocationOn,
                                iconTint = LocationPinAccentColor,
                                label = if (isGu) "સરનામું:" else "Address:",
                                value = display.addressLine,
                                labelColor = headingColor,
                                valueColor = if (isDark) Color(0xFFE7ECE9) else Color(0xFF262E2A),
                                isGu = isGu
                            )
                        }
                        if (display.hoursLine.isNotBlank()) {
                            BusinessCardMetadataRow(
                                icon = Icons.Filled.Schedule,
                                iconTint = if (isDark) BrightGold else Color(0xFFB45309),
                                label = if (isGu) "સમય:" else "Hours:",
                                value = display.hoursLine,
                                labelColor = headingColor,
                                valueColor = if (isDark) Color(0xFFE7ECE9) else Color(0xFF262E2A),
                                isGu = isGu
                            )
                        }
                    }
                }
            }

            // Optional Family Offer Strip if configured
            if (business.familyDiscount.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🎁 ${if (isGu) "પરિવાર વિશેષ ઓફર" else "Family Offer"}: ${business.familyDiscount}",
                        fontFamily = bodyFont,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // 4. Clear Service Description (100% Editable)
            if (display.descriptionLine.isNotBlank()) {
                Text(
                    text = display.descriptionLine,
                    fontFamily = bodyFont,
                    fontSize = 13.5.sp,
                    lineHeight = 21.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isDark) Color(0xFFC9D4CE) else Color(0xFF374151)
                )
            }

            // 5. Action Buttons Equal 2x2 Grid (Identical Width, Fixed 48.dp Height, Uniform Radius & Centered Alignment)
            val buttonShape = RoundedCornerShape(12.dp)
            val buttonPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Row 1: Maroon "કૉલ કરો" | Forest Green "WhatsApp"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCall,
                        shape = buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalMaroon,
                            contentColor = Color.White
                        ),
                        contentPadding = buttonPadding,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("business_call_btn_${business.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "કૉલ કરો" else "Call Now",
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onWhatsApp,
                        shape = buttonShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        contentPadding = buttonPadding,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("business_wa_btn_${business.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "WhatsApp",
                            fontFamily = InterFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Row 2: Cream/Beige Border "મેપ / લોકેશન" | "વિઝિટિંગ કાર્ડ ડાઉનલોડ"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onMap,
                        shape = buttonShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDark) Color(0xFF202A25) else CreamButtonBg,
                            contentColor = if (isDark) Color(0xFFF3EFE6) else Color(0xFF1F2937)
                        ),
                        border = BorderStroke(1.2.dp, if (isDark) Color(0xFF3E4E45) else CreamButtonBorder),
                        contentPadding = buttonPadding,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("business_map_btn_${business.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = LocationPinAccentColor,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "મેપ / લોકેશન" else "Map / Location",
                            fontFamily = bodyFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) Color(0xFFF3EFE6) else Color(0xFF1F2937),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenVisitingCard,
                        shape = buttonShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDark) Color(0xFF202A25) else CreamButtonBg,
                            contentColor = if (isDark) BrightGold else DeepMaroon
                        ),
                        border = BorderStroke(1.2.dp, if (isDark) Color(0xFF3E4E45) else CreamButtonBorder),
                        contentPadding = buttonPadding,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("business_visiting_card_btn_${business.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = if (isDark) BrightGold else RoyalMaroon,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "વિઝિટિંગ કાર્ડ ડાઉનલોડ" else "Download Card",
                            fontFamily = bodyFont,
                            fontSize = 11.5.sp,
                            letterSpacing = (-0.2).sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) BrightGold else DeepMaroon,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessCardMetadataRow(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    isGu: Boolean,
    useLatinValueFont: Boolean = false
) {
    val guFont = if (isGu) NotoSansGujaratiFamily else InterFontFamily
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Text(
            text = label,
            fontFamily = guFont,
            fontSize = 13.2.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Bold,
            color = labelColor,
            maxLines = 1,
            modifier = Modifier.width(68.dp)
        )
        Text(
            text = value,
            fontFamily = if (useLatinValueFont) InterFontFamily else guFont,
            fontSize = 13.2.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Clean Directory Professional Card for "પરિવાર ડિરેક્ટરીમાંથી વ્યવસાયિક સભ્યો":
 * - Member's Full Name prominently as the main heading (e.g., નવીનભાઈ કાનાભાઈ ચૌધરી)
 * - Clean non-redundant occupation & city subtitle pill (e.g., 🌲 વનરક્ષક • જૂનાગઢ)
 * - Circular Call and WhatsApp buttons neatly aligned on the right
 */
@Composable
fun DirectoryProfessionalCard(
    member: FamilyMember,
    language: AppLanguage,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val callNum = member.phone.ifBlank { member.whatsappNumber }
    val waNum = member.whatsappNumber.ifBlank { member.phone }
    val occupationPill = remember(member) { BusinessLocationHelper.buildDirectoryOccupationPill(member) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("directory_professional_card_${member.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Circular Member Avatar
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(RoyalMaroon.copy(alpha = 0.12f))
                    .border(1.4.dp, RoyalMaroon.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (member.profilePhotoUri.isNotBlank()) {
                    AsyncImage(
                        model = member.profilePhotoUri,
                        contentDescription = member.respectfulDisplayName(language),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    val initial = member.displayName(language).trim().firstOrNull()?.uppercase() ?: "સ"
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = RoyalMaroon
                    )
                }
            }

            // Full Name Heading + Clean Occupation & City Subtitle Pill
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = member.respectfulDisplayName(language),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (occupationPill.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = WarmGoldContainer.copy(alpha = 0.72f),
                        border = BorderStroke(0.8.dp, SaffronGold.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = occupationPill,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = DeepMaroon,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Circular Call & WhatsApp buttons neatly aligned on the right
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (callNum.isNotBlank()) {
                    Surface(
                        onClick = onCall,
                        shape = CircleShape,
                        color = RoyalMaroon.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, RoyalMaroon.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("dir_pro_call_${member.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = if (isGu) "કૉલ કરો" else "Call",
                                tint = RoyalMaroon,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                if (waNum.isNotBlank()) {
                    Surface(
                        onClick = onWhatsApp,
                        shape = CircleShape,
                        color = WhatsAppGreen.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, WhatsAppGreen.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("dir_pro_wa_${member.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Chat,
                                contentDescription = "WhatsApp",
                                tint = WhatsAppGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Royal Maroon-and-Gold Digital Visiting Card Modal:
 * Displays business name, category, owner name, phone number, city/address, and a clickable
 * "📍 Google Maps લોકેશન જુઓ" link, plus 1-tap "📲 WhatsApp પર શેર કરો" & "📋 વિગત કોપી કરો".
 */
@Composable
fun BusinessVisitingCardModal(
    business: FamilyBusiness,
    ownerPhotoUri: String,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    var copiedFeedback by remember { mutableStateOf(false) }
    var downloadStatus by remember { mutableStateOf<String?>(null) }

    val display = remember(business, isGu) { resolveBusinessCardDisplay(business, isGu) }
    val mapUrl = remember(business) { BusinessLocationHelper.resolveShopMapUrl(business) }
    val shareText = remember(business, language) {
        BusinessLocationHelper.buildVisitingCardShareText(business, language)
    }
    val avatarUri = business.logoUri.ifBlank { ownerPhotoUri }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .testTag("royal_visiting_card_modal"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) "ડિજિટલ વિઝિટિંગ કાર્ડ" else "Digital Visiting Card",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalMaroon
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("visiting_card_close_btn")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = if (isGu) "બંધ કરો" else "Close")
                    }
                }

                // Royal Maroon & Gold Preview Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.8.dp, BrightGold),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(DeepMaroon, RoyalMaroon, Color(0xFF5D0C1B))
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isGu) "બગલા પરિવાર • બિઝનેસ કાર્ડ" else "BAGLA PARIVAR • BUSINESS CARD",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrightGold,
                                    letterSpacing = 0.8.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = VerifiedGreen,
                                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = if (isGu) "વેરિફાઇડ" else "Verified",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.15f))
                                        .border(1.8.dp, BrightGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarUri.isNotBlank()) {
                                        AsyncImage(
                                            model = avatarUri,
                                            contentDescription = display.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_business_owner_avatar_1797129174499),
                                            contentDescription = display.ownerLine,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = display.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = display.subtitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrightGold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            HorizontalDivider(color = BrightGold.copy(alpha = 0.35f))

                            if (display.ownerLine.isNotBlank()) {
                                VisitingCardInfoRow(
                                    label = if (isGu) "માલિક" else "Owner",
                                    value = display.ownerLine
                                )
                            }
                            if (display.mobileLine.isNotBlank()) {
                                VisitingCardInfoRow(
                                    label = if (isGu) "મોબાઈલ" else "Mobile",
                                    value = display.mobileLine
                                )
                            }
                            if (display.addressLine.isNotBlank()) {
                                VisitingCardInfoRow(
                                    label = if (isGu) "સરનામું" else "Address",
                                    value = display.addressLine
                                )
                            }
                            if (display.hoursLine.isNotBlank()) {
                                VisitingCardInfoRow(
                                    label = if (isGu) "સમય" else "Hours",
                                    value = display.hoursLine
                                )
                            }

                            // Clickable "📍 Google Maps લોકેશન જુઓ" link inside the card
                            Surface(
                                onClick = { ContactAndExportHelpers.openExternalWebUrl(context, mapUrl) },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("visiting_card_open_map_link")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = BrightGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isGu) "Google Maps લોકેશન જુઓ" else "View Google Maps Location",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // 1-tap PNG Download button
                Button(
                    onClick = {
                        val res = BusinessVisitingCardExporter.exportAndSaveVisitingCardPng(
                            context = context,
                            business = business,
                            displayTitle = display.title,
                            displaySubtitle = display.subtitle,
                            displayCategory = display.categoryTag,
                            displayOwner = display.ownerLine,
                            displayPhone = display.mobileLine,
                            displayAddress = display.addressLine,
                            displayHours = display.hoursLine,
                            displayDescription = display.descriptionLine,
                            displayRatingBadge = display.ratingBadgeText,
                            displayExperienceBadge = display.experienceBadgeText,
                            language = language,
                            shareAfterSave = false
                        )
                        downloadStatus = res.getOrElse {
                            if (isGu) "ડાઉનલોડમાં મુશ્કેલી આવી. ફરી પ્રયાસ કરો." else "Could not save card. Please try again."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalMaroon,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("visiting_card_download_png_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isGu) "વિઝિટિંગ કાર્ડ ડાઉનલોડ કરો (PNG)" else "Download Visiting Card (PNG)",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (downloadStatus != null) {
                    Text(
                        text = downloadStatus!!,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = VerifiedGreen
                    )
                }

                // 1-tap WhatsApp Share & Copy Detail buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { ContactAndExportHelpers.shareToWhatsApp(context, shareText) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("visiting_card_whatsapp_share")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isGu) "WhatsApp શેર" else "WhatsApp",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText(display.title, shareText))
                            copiedFeedback = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.3.dp, RoyalMaroon),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("visiting_card_copy_btn")
                    ) {
                        Icon(
                            imageVector = if (copiedFeedback) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = if (copiedFeedback) VerifiedGreen else RoyalMaroon,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (copiedFeedback) {
                                if (isGu) "કોપી થયું!" else "Copied!"
                            } else {
                                if (isGu) "વિગત કોપી કરો" else "Copy Details"
                            },
                            fontWeight = FontWeight.Bold,
                            color = if (copiedFeedback) VerifiedGreen else RoyalMaroon,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisitingCardInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelMedium,
            color = BrightGold.copy(alpha = 0.92f),
            fontWeight = FontWeight.Bold
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Interactive OpenStreetMap (Leaflet) Pin-Drop & Drag Map Picker Dialog for Business Owners.
 * Lets the owner tap anywhere or drag the pin to pinpoint their exact shop/office coordinates,
 * with live lat/lng readout, manual coordinate adjustment, and automatic address lookup on confirm.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ShopInteractiveMapPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    isGu: Boolean,
    onDismiss: () -> Unit,
    onLocationConfirmed: (lat: Double, lng: Double, resolvedAddress: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Default centered in Gujarat (23.522500, 72.438600) if no prior coordinates
    val startLat = remember { initialLat?.takeIf { it in -90.0..90.0 && it != 0.0 } ?: 23.522500 }
    val startLng = remember { initialLng?.takeIf { it in -180.0..180.0 && it != 0.0 } ?: 72.438600 }
    var selectedLat by remember { mutableDoubleStateOf(startLat) }
    var selectedLng by remember { mutableDoubleStateOf(startLng) }
    var manualCoordInput by remember {
        mutableStateOf(String.format(Locale.US, "%.6f, %.6f", startLat, startLng))
    }
    var resolvingAddress by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val mapHtml = remember(startLat, startLng) {
        buildInteractiveSlippyMapHtml(startLat, startLng)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .testTag("shop_interactive_map_picker_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "મેપ પર દુકાનનું લોકેશન પસંદ કરો" else "Pick Shop Location on Map",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalMaroon
                        )
                        Text(
                            text = if (isGu) "મેપ પર ટૅપ કરો અથવા લાલ પિનને ખેંચીને ચોક્કસ જગ્યાએ મૂકો"
                            else "Tap on the map or drag the red pin to your exact shop spot",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }

                // Self-contained Interactive Slippy-Tile Map WebView (Keyless OpenStreetMap + Esri Street fallback)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFE7EFE8))
                        .border(1.2.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setBackgroundColor(android.graphics.Color.parseColor("#E7EFE8"))
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.loadsImagesAutomatically = true
                                settings.blockNetworkImage = false
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                settings.setGeolocationEnabled(false)
                                settings.userAgentString = "${settings.userAgentString} BaglaParivarAndroid/1.0"
                                setOnTouchListener { v, event ->
                                    if (event.action == android.view.MotionEvent.ACTION_DOWN ||
                                        event.action == android.view.MotionEvent.ACTION_MOVE
                                    ) {
                                        v.parent?.requestDisallowInterceptTouchEvent(true)
                                    }
                                    false
                                }
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = true
                                }
                                addJavascriptInterface(
                                    object {
                                        @JavascriptInterface
                                        fun onPinMoved(lat: Double, lng: Double) {
                                            if (BusinessLocationHelper.isValidCoordinates(lat, lng)) {
                                                post {
                                                    selectedLat = lat
                                                    selectedLng = lng
                                                    manualCoordInput = String.format(Locale.US, "%.6f, %.6f", lat, lng)
                                                }
                                            }
                                        }
                                    },
                                    "AndroidMapBridge"
                                )
                                loadDataWithBaseURL(
                                    "https://baglaparivar.app/",
                                    mapHtml,
                                    "text/html",
                                    "UTF-8",
                                    null
                                )
                                webViewRef = this
                            }
                        }
                    )
                    DisposableEffect(Unit) {
                        onDispose {
                            webViewRef?.let { wv ->
                                runCatching {
                                    wv.removeJavascriptInterface("AndroidMapBridge")
                                    wv.stopLoading()
                                    wv.destroy()
                                }
                            }
                            webViewRef = null
                        }
                    }
                }

                // Live Coordinate Display & Direct Manual Override (syncs map pin live)
                OutlinedTextField(
                    value = manualCoordInput,
                    onValueChange = { raw ->
                        manualCoordInput = raw
                        BusinessLocationHelper.parseCoordinatesFromInput(raw)?.let { (la, ln) ->
                            selectedLat = la
                            selectedLng = ln
                            val js = String.format(Locale.US, "if(window.setPinFromNative){window.setPinFromNative(%.6f,%.6f);}", la, ln)
                            webViewRef?.evaluateJavascript(js, null)
                        }
                    },
                    label = {
                        Text(if (isGu) "પસંદ કરેલ કોઓર્ડિનેટ્સ (Lat, Lng)" else "Selected Coordinates (Lat, Lng)")
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = RoyalMaroon,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("map_picker_coord_field")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (isGu) "રદ કરો" else "Cancel")
                    }
                    Button(
                        onClick = {
                            if (resolvingAddress) return@Button
                            resolvingAddress = true
                            scope.launch {
                                val resolved = reverseGeocodeSimple(context, selectedLat, selectedLng)
                                resolvingAddress = false
                                onLocationConfirmed(selectedLat, selectedLng, resolved)
                            }
                        },
                        enabled = !resolvingAddress,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalMaroon,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .height(48.dp)
                            .testTag("map_picker_confirm_btn")
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (resolvingAddress) {
                                if (isGu) "લોકેશન સેવ થાય છે..." else "Saving..."
                            } else {
                                if (isGu) "આ લોકેશન પસંદ કરો" else "Confirm Location"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private suspend fun reverseGeocodeSimple(context: Context, lat: Double, lng: Double): String? =
    withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addr = geocoder.getFromLocation(lat, lng, 1)?.firstOrNull() ?: return@withContext null
            val parts = listOfNotNull(
                addr.subLocality?.takeIf { it.isNotBlank() },
                addr.locality?.takeIf { it.isNotBlank() },
                addr.subAdminArea?.takeIf { it.isNotBlank() && it != addr.locality },
                addr.adminArea?.takeIf { it.isNotBlank() }
            ).distinct()
            if (parts.isNotEmpty()) parts.joinToString(", ") else addr.getAddressLine(0)
        }.getOrNull()
    }

/**
 * 100% self-contained interactive slippy-tile map (zero external JS/CSS CDN dependencies).
 * Streams Carto Voyager road tiles with per-tile fallback to OpenStreetMap & ESRI Street Map,
 * supports smooth pan, zoom (+/-), tap-to-place, and a directly draggable red location pin.
 */
private fun buildInteractiveSlippyMapHtml(lat: Double, lng: Double): String {
    val latStr = String.format(Locale.US, "%.6f", lat)
    val lngStr = String.format(Locale.US, "%.6f", lng)
    return """
<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <style>
    * { box-sizing: border-box; -webkit-user-select: none; user-select: none; }
    html, body {
      margin: 0; padding: 0; width: 100%; height: 100%; overflow: hidden;
      background-color: #e7efe8;
      background-image:
        linear-gradient(to right, rgba(74, 14, 23, 0.06) 1px, transparent 1px),
        linear-gradient(to bottom, rgba(74, 14, 23, 0.06) 1px, transparent 1px);
      background-size: 32px 32px;
      font-family: -apple-system, Roboto, sans-serif;
      touch-action: none;
    }
    #mapWrap { position: relative; width: 100%; height: 100%; overflow: hidden; }
    #tileLayer { position: absolute; inset: 0; pointer-events: none; }
    .tile {
      position: absolute; width: 256px; height: 256px;
      image-rendering: auto; pointer-events: none;
    }
    #pinContainer {
      position: absolute; width: 44px; height: 52px;
      margin-left: -22px; margin-top: -48px;
      cursor: grab; z-index: 20;
      display: flex; align-items: flex-end; justify-content: center;
      filter: drop-shadow(0 4px 6px rgba(0,0,0,0.42));
      transition: transform 0.08s ease-out;
    }
    #pinContainer.dragging {
      cursor: grabbing;
      transform: scale(1.16) translateY(-4px);
    }
    #coordPill {
      position: absolute; left: 10px; bottom: 10px; z-index: 30;
      background: rgba(74, 14, 23, 0.88); color: #FFF8EC;
      border: 1px solid rgba(242, 201, 76, 0.75);
      border-radius: 99px; padding: 4px 10px;
      font-size: 11px; font-weight: 700; letter-spacing: 0.2px;
      pointer-events: none;
    }
    #controls {
      position: absolute; right: 10px; top: 10px; z-index: 30;
      display: flex; flex-direction: column; gap: 6px;
    }
    .ctrl-btn {
      width: 36px; height: 36px; border-radius: 10px;
      background: rgba(255, 255, 255, 0.96); color: #4A0E17;
      border: 1px solid rgba(74, 14, 23, 0.28);
      font-size: 19px; font-weight: 800; line-height: 1;
      display: flex; align-items: center; justify-content: center;
      box-shadow: 0 2px 6px rgba(0,0,0,0.2);
      cursor: pointer;
    }
    .ctrl-btn:active { background: #F7E8D0; }
    #attrib {
      position: absolute; right: 8px; bottom: 8px; z-index: 25;
      background: rgba(255,255,255,0.82); color: #333;
      border-radius: 6px; padding: 2px 6px; font-size: 9px;
      pointer-events: none;
    }
  </style>
</head>
<body>
  <div id="mapWrap">
    <div id="tileLayer"></div>
    <div id="pinContainer" aria-label="Shop Location Pin">
      <svg width="38" height="48" viewBox="0 0 38 48" xmlns="http://www.w3.org/2000/svg">
        <path d="M19 2C10.16 2 3 9.16 3 18c0 11.4 14.1 26.2 15.1 27.2a1.25 1.25 0 0 0 1.8 0C20.9 44.2 35 29.4 35 18 35 9.16 27.84 2 19 2z"
              fill="#D92D20" stroke="#FFFFFF" stroke-width="2.5"/>
        <circle cx="19" cy="17.5" r="6.2" fill="#FFFFFF"/>
        <circle cx="19" cy="17.5" r="2.8" fill="#B42318"/>
      </svg>
    </div>
    <div id="controls">
      <button class="ctrl-btn" id="btnZoomIn" type="button">+</button>
      <button class="ctrl-btn" id="btnZoomOut" type="button">&minus;</button>
      <button class="ctrl-btn" id="btnCenter" type="button" style="font-size:15px;">&#8982;</button>
    </div>
    <div id="coordPill">$latStr, $lngStr</div>
    <div id="attrib">&copy; OpenStreetMap contributors</div>
  </div>

  <script>
    (function() {
      var TILE = 256;
      var centerLat = $latStr;
      var centerLng = $lngStr;
      var pinLat = $latStr;
      var pinLng = $lngStr;
      var zoom = 14;
      var MIN_Z = 4, MAX_Z = 18;

      var wrap = document.getElementById('mapWrap');
      var tileLayer = document.getElementById('tileLayer');
      var pinEl = document.getElementById('pinContainer');
      var coordPill = document.getElementById('coordPill');
      var tileCache = {};

      function clampLat(la) { return Math.max(-85.0511, Math.min(85.0511, la)); }
      function normLng(ln) { return ((ln + 180) % 360 + 360) % 360 - 180; }

      function latLngToWorld(la, ln, z) {
        var scale = TILE * Math.pow(2, z);
        var x = (ln + 180) / 360 * scale;
        var sinLat = Math.sin(clampLat(la) * Math.PI / 180);
        var y = (0.5 - Math.log((1 + sinLat) / (1 - sinLat)) / (4 * Math.PI)) * scale;
        return { x: x, y: y };
      }

      function worldToLatLng(wx, wy, z) {
        var scale = TILE * Math.pow(2, z);
        var ln = wx / scale * 360 - 180;
        var n = Math.PI - 2 * Math.PI * wy / scale;
        var la = 180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)));
        return { lat: clampLat(la), lng: normLng(ln) };
      }

      function tileUrls(z, tx, ty) {
        var subs = ['a', 'b', 'c'];
        var sub = subs[Math.abs(tx + ty) % subs.length];
        return [
          'https://' + sub + '.tile.openstreetmap.org/' + z + '/' + tx + '/' + ty + '.png',
          'https://tile.openstreetmap.org/' + z + '/' + tx + '/' + ty + '.png',
          'https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/' + z + '/' + ty + '/' + tx
        ];
      }

      function render() {
        var w = wrap.clientWidth || window.innerWidth || 320;
        var h = wrap.clientHeight || window.innerHeight || 340;
        var cWorld = latLngToWorld(centerLat, centerLng, zoom);
        var topLeftX = cWorld.x - w / 2;
        var topLeftY = cWorld.y - h / 2;

        var minTx = Math.floor(topLeftX / TILE) - 1;
        var maxTx = Math.floor((topLeftX + w) / TILE) + 1;
        var minTy = Math.floor(topLeftY / TILE) - 1;
        var maxTy = Math.floor((topLeftY + h) / TILE) + 1;
        var maxIdx = Math.pow(2, zoom);

        var needed = {};
        for (var tx = minTx; tx <= maxTx; tx++) {
          for (var ty = minTy; ty <= maxTy; ty++) {
            if (ty < 0 || ty >= maxIdx) continue;
            var wrappedTx = ((tx % maxIdx) + maxIdx) % maxIdx;
            var key = zoom + '_' + tx + '_' + ty;
            needed[key] = true;
            var img = tileCache[key];
            if (!img) {
              img = document.createElement('img');
              img.className = 'tile';
              img.draggable = false;
              var urls = tileUrls(zoom, wrappedTx, ty);
              img.dataset.providerIdx = '0';
              img.onerror = (function(el, list) {
                return function() {
                  var next = parseInt(el.dataset.providerIdx || '0', 10) + 1;
                  if (next < list.length) {
                    el.dataset.providerIdx = String(next);
                    el.src = list[next];
                  }
                };
              })(img, urls);
              img.src = urls[0];
              tileLayer.appendChild(img);
              tileCache[key] = img;
            }
            img.style.left = Math.round(tx * TILE - topLeftX) + 'px';
            img.style.top = Math.round(ty * TILE - topLeftY) + 'px';
          }
        }

        Object.keys(tileCache).forEach(function(k) {
          if (!needed[k]) {
            var old = tileCache[k];
            if (old && old.parentNode) old.parentNode.removeChild(old);
            delete tileCache[k];
          }
        });

        var pWorld = latLngToWorld(pinLat, pinLng, zoom);
        pinEl.style.left = (pWorld.x - topLeftX) + 'px';
        pinEl.style.top = (pWorld.y - topLeftY) + 'px';
        coordPill.textContent = pinLat.toFixed(6) + ', ' + pinLng.toFixed(6);
      }

      function notifyNative() {
        if (window.AndroidMapBridge && window.AndroidMapBridge.onPinMoved) {
          window.AndroidMapBridge.onPinMoved(pinLat, pinLng);
        }
      }

      function setPinAtScreen(clientX, clientY) {
        var rect = wrap.getBoundingClientRect();
        var sx = clientX - rect.left;
        var sy = clientY - rect.top;
        var w = wrap.clientWidth || 320;
        var h = wrap.clientHeight || 340;
        var cWorld = latLngToWorld(centerLat, centerLng, zoom);
        var wx = cWorld.x - w / 2 + sx;
        var wy = cWorld.y - h / 2 + sy;
        var ll = worldToLatLng(wx, wy, zoom);
        pinLat = ll.lat;
        pinLng = ll.lng;
        render();
        notifyNative();
      }

      var mode = null; // 'pin' or 'pan'
      var startX = 0, startY = 0, moved = false;
      var panStartWorld = null;

      function getPoint(e) {
        if (e.touches && e.touches.length > 0) return { x: e.touches[0].clientX, y: e.touches[0].clientY };
        if (e.changedTouches && e.changedTouches.length > 0) return { x: e.changedTouches[0].clientX, y: e.changedTouches[0].clientY };
        return { x: e.clientX, y: e.clientY };
      }

      function onDown(e) {
        if (e.target && e.target.closest && e.target.closest('#controls')) return;
        var pt = getPoint(e);
        startX = pt.x; startY = pt.y; moved = false;
        if (e.target && e.target.closest && e.target.closest('#pinContainer')) {
          mode = 'pin';
          pinEl.classList.add('dragging');
        } else {
          mode = 'pan';
          panStartWorld = latLngToWorld(centerLat, centerLng, zoom);
        }
      }

      function onMove(e) {
        if (!mode) return;
        var pt = getPoint(e);
        var dx = pt.x - startX;
        var dy = pt.y - startY;
        if (Math.abs(dx) > 4 || Math.abs(dy) > 4) moved = true;
        if (mode === 'pin') {
          setPinAtScreen(pt.x, pt.y);
        } else if (mode === 'pan' && moved && panStartWorld) {
          var ll = worldToLatLng(panStartWorld.x - dx, panStartWorld.y - dy, zoom);
          centerLat = ll.lat;
          centerLng = ll.lng;
          render();
        }
        if (e.cancelable) e.preventDefault();
      }

      function onUp(e) {
        if (!mode) return;
        var pt = getPoint(e);
        if (mode === 'pin') {
          pinEl.classList.remove('dragging');
          if (moved) setPinAtScreen(pt.x, pt.y);
        } else if (mode === 'pan' && !moved) {
          setPinAtScreen(pt.x, pt.y);
        }
        mode = null;
        panStartWorld = null;
      }

      wrap.addEventListener('touchstart', onDown, { passive: false });
      wrap.addEventListener('touchmove', onMove, { passive: false });
      wrap.addEventListener('touchend', onUp, { passive: false });
      wrap.addEventListener('mousedown', onDown);
      window.addEventListener('mousemove', onMove);
      window.addEventListener('mouseup', onUp);

      document.getElementById('btnZoomIn').addEventListener('click', function() {
        if (zoom < MAX_Z) { zoom++; render(); }
      });
      document.getElementById('btnZoomOut').addEventListener('click', function() {
        if (zoom > MIN_Z) { zoom--; render(); }
      });
      document.getElementById('btnCenter').addEventListener('click', function() {
        centerLat = pinLat; centerLng = pinLng; render();
      });

      window.setPinFromNative = function(la, ln) {
        if (isFinite(la) && isFinite(ln)) {
          pinLat = clampLat(la);
          pinLng = normLng(ln);
          centerLat = pinLat;
          centerLng = pinLng;
          render();
        }
      };

      window.addEventListener('resize', render);
      render();
      setTimeout(render, 180);
    })();
  </script>
</body>
</html>
    """.trimIndent()
}

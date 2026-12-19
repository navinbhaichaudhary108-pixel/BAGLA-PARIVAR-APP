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
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.automirrored.filled.Chat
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
import androidx.compose.material.icons.filled.WorkspacePremium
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.domain.VCardQrHelper
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCardWhite
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmGoldContainer
import com.example.ui.theme.heroBannerSerifFontFamily
import com.example.ui.theme.homeHeritageFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

internal val WhatsAppGreen = Color(0xFF1E7E3E)
internal val VerifiedGreen = Color(0xFF1E7E3E)
private val RatingAmberBg = Color(0xFFFEF3C7)
private val RatingAmberBorder = Color(0xFFF59E0B)
private val RatingAmberText = Color(0xFF78350F)
private val ExperienceBeigeBg = Color(0xFFF3EFE6)
private val CreamButtonBg = Color(0xFFFAF8F3)
private val CreamButtonBorder = Color(0xFFD8CEBE)

internal data class DigitalBusinessCardDisplay(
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

internal fun formatIndianMobileDisplay(raw: String): String {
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

internal fun resolveBusinessCardDisplay(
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
                            imageVector = Icons.AutoMirrored.Filled.Chat,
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
                            .size(48.dp)
                            .testTag("dir_pro_wa_${member.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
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
 * Ultra-Luxurious Corporate-Grade VVIP Royal Emerald-Charcoal & Metallic Antique-Gold
 * Digital Visiting Card Modal with scannable vCard QR code, icon-led contact grid,
 * gold-outlined Google Maps button, and clean high-res PNG export.
 */
// BusinessVisitingCardModal and ShopInteractiveMapPickerDialog have been modularized into
// BusinessVisitingCardModal.kt and ShopInteractiveMapPickerDialog.kt in this package.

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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.FamilyBusiness
import com.example.data.FamilyMember
import com.example.domain.BusinessLocationHelper
import com.example.domain.ContactAndExportHelpers
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.WarmGoldContainer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val WhatsAppGreen = Color(0xFF1B8A4B)
private val VerifiedGreen = Color(0xFF15803D)

/**
 * Executive Business Card for "પરિવારના વ્યવસાયો":
 * - Circular business logo / owner avatar on the left with verified checkmark badge (✓)
 * - Top-right recommendation pill badge ("ભલામણ • N")
 * - Edit & Delete buttons shown ONLY to the listing owner or Super Admin
 * - Clean village/city/area address (no generic "India")
 * - Balanced 2x2 action grid: 📞 કૉલ | 💬 WhatsApp | 📍 મેપ | 🪪 વિઝિટિંગ કાર્ડ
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
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cleanLocation = remember(business) { BusinessLocationHelper.formatCleanShopLocation(business) }
    val hasPhone = business.phone.isNotBlank() || business.whatsappNumber.isNotBlank()
    val hasExactPin = BusinessLocationHelper.isValidCoordinates(business.lat, business.lng) ||
        BusinessLocationHelper.parseCoordinatesFromInput(business.mapsUrl) != null
    val avatarUri = business.logoUri.ifBlank { ownerPhotoUri }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("business_card_${business.id}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.32f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Circular Logo/Owner Avatar + Name/Category/Owner + Top-Right Recommendation Pill & Owner Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Circular Logo / Owner Avatar with Verified Checkmark Badge (✓)
                Box(modifier = Modifier.size(56.dp)) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(RoyalMaroon.copy(alpha = 0.14f), WarmGoldContainer)
                                )
                            )
                            .border(1.8.dp, RoyalMaroon.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (avatarUri.isNotBlank()) {
                            AsyncImage(
                                model = avatarUri,
                                contentDescription = business.businessName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            val initial = business.businessName.trim().firstOrNull()?.uppercase() ?: "B"
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = RoyalMaroon
                            )
                        }
                    }
                    if (business.verified) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            modifier = Modifier
                                .size(21.dp)
                                .align(Alignment.BottomEnd)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = if (isGu) "વેરિફાઇડ વ્યવસાય" else "Verified Business",
                                tint = VerifiedGreen,
                                modifier = Modifier
                                    .padding(1.dp)
                                    .fillMaxSize()
                            )
                        }
                    }
                }

                // Business Name, Category + Owner, Clean Area/City Location
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = business.businessName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        // Top-right compact single-vote Like Pill ("👍 પસંદ • N")
                        Surface(
                            onClick = onRecommend,
                            shape = RoundedCornerShape(99.dp),
                            color = if (isLiked) RoyalMaroon else WarmGoldContainer,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isLiked) BrightGold else SaffronGold.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.testTag("business_recommend_pill_${business.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ThumbUp,
                                    contentDescription = if (isGu) {
                                        if (isLiked) "પસંદ દૂર કરો" else "પસંદ કરો"
                                    } else {
                                        if (isLiked) "Unlike" else "Like"
                                    },
                                    tint = if (isLiked) BrightGold else RoyalMaroon,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = if (isGu) "પસંદ • ${business.recommendations}" else "Like • ${business.recommendations}",
                                    fontSize = 10.5.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isLiked) Color.White else DeepMaroon,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    val catEmoji = remember(business.category) { BusinessLocationHelper.categoryEmoji(business.category) }
                    Text(
                        text = "$catEmoji ${business.category}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = RoyalMaroon,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (business.ownerName.isNotBlank()) {
                        Text(
                            text = if (isGu) "માલિક: ${business.ownerName}" else "Owner: ${business.ownerName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (cleanLocation.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            LocationPinLabel(
                                text = cleanLocation,
                                iconSize = 14.dp,
                                iconTint = LocationPinAccentColor,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            // Owner / Super Admin gated management bar (hidden for regular viewers!)
            if (canManage) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasExactPin) {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = VerifiedGreen.copy(alpha = 0.12f),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = if (isGu) "📍 ચોક્કસ GPS પિન સેવ છે" else "📍 Exact GPS Pin Saved",
                                style = MaterialTheme.typography.labelSmall,
                                color = VerifiedGreen,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    TextButton(
                        onClick = onEdit,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("business_edit_btn_${business.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = if (isGu) "બિઝનેસ સુધારો" else "Edit Business",
                            tint = RoyalMaroon,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "સુધારો" else "Edit",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = RoyalMaroon
                        )
                    }
                    TextButton(
                        onClick = onDelete,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("business_delete_btn_${business.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = if (isGu) "કાઢી નાખો" else "Delete Business",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "દૂર કરો" else "Delete",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Family Discount Banner
            if (business.familyDiscount.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🎁 ${if (isGu) "પરિવાર વિશેષ ઓફર" else "Family Offer"}: ${business.familyDiscount}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (business.description.isNotBlank()) {
                Text(
                    text = business.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (business.openingHours.isNotBlank()) {
                Text(
                    text = "⏰ ${business.openingHours}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Clean, balanced 2x2 Action Grid:
            // Row 1: 📞 કૉલ | 💬 WhatsApp
            // Row 2: 📍 મેપ | 🪪 વિઝિટિંગ કાર્ડ
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasPhone) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onCall,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalMaroon,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("business_call_btn_${business.id}")
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isGu) "કૉલ" else "Call",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onWhatsApp,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("business_wa_btn_${business.id}")
                        ) {
                            Icon(Icons.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "WhatsApp",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onMap,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, RoyalMaroon.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("business_map_btn_${business.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = LocationPinAccentColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "મેપ" else "Map",
                            fontWeight = FontWeight.Bold,
                            color = RoyalMaroon,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenVisitingCard,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, SaffronGold),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("business_visiting_card_btn_${business.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = SaffronGold,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isGu) "વિઝિટિંગ કાર્ડ" else "Visiting Card",
                            fontWeight = FontWeight.Bold,
                            color = DeepMaroon,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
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

    val mapUrl = remember(business) { BusinessLocationHelper.resolveShopMapUrl(business) }
    val cleanLocation = remember(business) {
        BusinessLocationHelper.formatCleanShopLocation(business).ifBlank { business.address.trim() }
    }
    val shareText = remember(business, language) {
        BusinessLocationHelper.buildVisitingCardShareText(business, language)
    }
    val contactPhone = business.phone.ifBlank { business.whatsappNumber }.trim()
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                if (business.verified) {
                                    Surface(
                                        shape = RoundedCornerShape(99.dp),
                                        color = BrightGold.copy(alpha = 0.18f),
                                        border = BorderStroke(0.8.dp, BrightGold)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = BrightGold,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = if (isGu) "વેરિફાઇડ" else "Verified",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BrightGold
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.15f))
                                        .border(1.6.dp, BrightGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarUri.isNotBlank()) {
                                        AsyncImage(
                                            model = avatarUri,
                                            contentDescription = business.businessName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                                        )
                                    } else {
                                        Text(
                                            text = business.businessName.trim().firstOrNull()?.uppercase() ?: "B",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = BrightGold
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = business.businessName,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = business.category,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = BrightGold,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            HorizontalDivider(color = BrightGold.copy(alpha = 0.35f))

                            if (business.ownerName.isNotBlank()) {
                                VisitingCardInfoRow(
                                    label = if (isGu) "માલિક" else "Owner",
                                    value = business.ownerName
                                )
                            }
                            if (contactPhone.isNotBlank()) {
                                VisitingCardInfoRow(
                                    label = if (isGu) "ફોન" else "Phone",
                                    value = contactPhone
                                )
                            }
                            if (cleanLocation.isNotBlank()) {
                                VisitingCardInfoRow(
                                    label = if (isGu) "શહેર / સ્થળ" else "City / Area",
                                    value = cleanLocation
                                )
                            }
                            if (business.familyDiscount.isNotBlank()) {
                                VisitingCardInfoRow(
                                    label = if (isGu) "પરિવાર ઓફર" else "Family Offer",
                                    value = business.familyDiscount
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
                            .height(48.dp)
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
                            cm?.setPrimaryClip(ClipData.newPlainText(business.businessName, shareText))
                            copiedFeedback = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.3.dp, RoyalMaroon),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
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

                // Self-contained Interactive Slippy-Tile Map WebView (Carto Voyager + OSM + ESRI fallback)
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
    <div id="attrib">&copy; OpenStreetMap &bull; CARTO</div>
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
        var subs = ['a', 'b', 'c', 'd'];
        var sub = subs[Math.abs(tx + ty) % subs.length];
        return [
          'https://' + sub + '.basemaps.cartocdn.com/rastertiles/voyager/' + z + '/' + tx + '/' + ty + '.png',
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

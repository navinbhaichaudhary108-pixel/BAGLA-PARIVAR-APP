package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyBusiness
import com.example.domain.BusinessLocationHelper
import com.example.domain.BusinessVisitingCardExporter
import com.example.domain.ContactAndExportHelpers
import com.example.domain.VCardQrHelper
import com.example.domain.VisitingCardTheme
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCardWhite
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.ui.theme.heroBannerSerifFontFamily
import com.example.ui.theme.homeHeritageFontFamily

/**
 * Interactive 4-Theme Luxury Digital Visiting Card modal (Default: Warm Sandstone / ખાદી આઇવરી)
 * with tactile matte cotton-linen paper finish, refined single hairline border, scannable vCard QR,
 * one-tap phone dial, Maps preview, exact theme-matched high-res PNG export, WhatsApp share, and copy.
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
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val uiFont = homeHeritageFontFamily(isGu)
    val serifFont = heroBannerSerifFontFamily(isGu)

    // Warm Sandstone (ખાદી આઇવરી) is automatically pre-selected by default whenever any visiting card opens
    var selectedTheme by remember(business.id) { mutableStateOf(VisitingCardTheme.WARM_SANDSTONE) }
    var copiedFeedback by remember { mutableStateOf(false) }
    var downloadStatus by remember { mutableStateOf<String?>(null) }

    val display = remember(business, isGu) { resolveBusinessCardDisplay(business, isGu) }
    val formattedOwner = remember(display.ownerLine) {
        VCardQrHelper.formatProprietorName(display.ownerLine)
    }
    val formattedHours = remember(display.hoursLine, isGu) {
        VCardQrHelper.formatBusinessHours(display.hoursLine, isGu)
    }
    val cleanCategoryPill = remember(business.category, display.categoryTag, display.subtitle) {
        val rawCat = business.category.trim()
        if (rawCat.isNotBlank()) rawCat else display.subtitle.trim()
    }
    val mapUrl = remember(business) { BusinessLocationHelper.resolveShopMapUrl(business) }
    val shareText = remember(business, language) {
        BusinessLocationHelper.buildVisitingCardShareText(business, language)
    }
    val avatarUri = business.logoUri.ifBlank { ownerPhotoUri }
    val rawDialPhone = remember(business.phone, business.whatsappNumber) {
        business.phone.ifBlank { business.whatsappNumber }.filter { it.isDigit() || it == '+' }
    }

    val vCardPayload = remember(business, display, formattedOwner, mapUrl) {
        VCardQrHelper.buildBusinessVCardPayload(
            business = business,
            displayTitle = display.title,
            displayOwner = formattedOwner,
            displayPhone = display.mobileLine,
            displayAddress = display.addressLine,
            mapUrl = mapUrl
        )
    }
    val qrImageBitmap = remember(vCardPayload, selectedTheme) {
        VCardQrHelper.generateQrBitmap(
            payload = vCardPayload,
            sizePx = 320,
            darkColor = selectedTheme.qrDarkArgb.toInt(),
            lightColor = selectedTheme.qrContainerBgArgb.toInt()
        )?.asImageBitmap()
    }

    // Smoothly animated active-theme tokens
    val animSpec = tween<Color>(durationMillis = 220)
    val cardBgStart by animateColorAsState(Color(selectedTheme.bgStartArgb), animSpec, label = "cardBgStart")
    val cardBgEnd by animateColorAsState(Color(selectedTheme.bgEndArgb), animSpec, label = "cardBgEnd")
    val hairlineBorderColor by animateColorAsState(Color(selectedTheme.borderArgb), animSpec, label = "cardBorder")
    val primaryTextColor by animateColorAsState(Color(selectedTheme.primaryTextArgb), animSpec, label = "primaryInk")
    val secondaryTextColor by animateColorAsState(Color(selectedTheme.secondaryTextArgb), animSpec, label = "secondaryInk")
    val accentColor by animateColorAsState(Color(selectedTheme.accentArgb), animSpec, label = "accentInk")
    val badgeBgColor by animateColorAsState(Color(selectedTheme.badgeBgArgb), animSpec, label = "badgeBg")
    val badgeTextColor by animateColorAsState(Color(selectedTheme.badgeTextArgb), animSpec, label = "badgeText")
    val iconCircleColor by animateColorAsState(Color(selectedTheme.iconCircleBgArgb), animSpec, label = "iconBg")
    val iconTintColor by animateColorAsState(Color(selectedTheme.iconTintArgb), animSpec, label = "iconTint")
    val mapsButtonBg by animateColorAsState(Color(selectedTheme.mapsButtonBgArgb), animSpec, label = "mapsBg")
    val mapsButtonText by animateColorAsState(Color(selectedTheme.mapsButtonTextArgb), animSpec, label = "mapsText")
    val actionButtonPrimary by animateColorAsState(Color(selectedTheme.actionButtonArgb), animSpec, label = "actionPrimary")
    val actionButtonSecondary by animateColorAsState(Color(selectedTheme.actionButtonSecondaryArgb), animSpec, label = "actionSecondary")
    val qrContainerColor = Color(selectedTheme.qrContainerBgArgb)
    val paperTextureColor = Color(selectedTheme.paperTextureArgb)

    val modalHeadingTint = if (isDark) Color(selectedTheme.borderArgb) else actionButtonPrimary
    val copyOutlineColor = if (isDark) Color(selectedTheme.borderArgb) else actionButtonPrimary

    val cardGradientBrush = remember(cardBgStart, cardBgEnd) {
        Brush.linearGradient(
            colors = listOf(cardBgStart, cardBgEnd),
            start = Offset.Zero,
            end = Offset.Infinite
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .testTag("royal_visiting_card_modal"),
            shape = RoundedCornerShape(24.dp),
            color = if (isDark) HomeCardDarkSurface else HomeCardWhite,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Modal Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) "ડિજિટલ વિઝિટિંગ કાર્ડ" else "Digital Visiting Card",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.15.sp,
                            color = modalHeadingTint
                        )
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("visiting_card_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isGu) "બંધ કરો" else "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Interactive 4-Theme Luxury Color Switcher (Default: Warm Sandstone / ખાદી આઇવરી)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF1F2421) else Color(0xFFF8F5EF),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE6DFD2)
                    ),
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visiting_card_theme_switcher")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = if (isGu) "કાર્ડ થીમ:" else "Card Theme:",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = selectedTheme.displayLabel(language),
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = modalHeadingTint
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VisitingCardTheme.entries.forEach { themeOption ->
                                val isSelected = themeOption == selectedTheme
                                val ringColor = Color(themeOption.borderArgb)
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.RadioButton,
                                            onClick = {
                                                selectedTheme = themeOption
                                                downloadStatus = null
                                            }
                                        )
                                        .testTag("visiting_card_theme_${themeOption.id}")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (isSelected) 2.2.dp else 1.dp,
                                                color = if (isSelected) ringColor else ringColor.copy(alpha = 0.48f),
                                                shape = CircleShape
                                            )
                                            .padding(if (isSelected) 3.dp else 1.5.dp)
                                            .clip(CircleShape)
                                            .background(Color(themeOption.swatchFillArgb))
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = themeOption.displayLabel(language),
                                                tint = Color(themeOption.swatchCheckArgb),
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 1. Tactile Luxury Visiting Card with Matte Cotton-Linen Paper Texture & Single Refined Hairline Border
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("visiting_card_preview_surface"),
                    shape = RoundedCornerShape(18.dp),
                    color = cardBgStart,
                    border = BorderStroke(1.dp, hairlineBorderColor),
                    shadowElevation = 6.dp,
                    tonalElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(cardGradientBrush)
                    ) {
                        // Subtle matte cotton-linen paper texture (~4% opacity) — zero L-brackets, zero harsh grid lines
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height

                            // Soft tactile cotton-linen horizontal & vertical woven micro-fibers at ~4% opacity
                            val fiberColorH = paperTextureColor.copy(alpha = 0.04f)
                            val fiberColorV = paperTextureColor.copy(alpha = 0.03f)
                            val stepH = 7.dp.toPx()
                            val stepV = 11.dp.toPx()
                            val strokePx = 0.6.dp.toPx()

                            var y = 3.dp.toPx()
                            var rowIndex = 0
                            while (y < h) {
                                val segStart = if (rowIndex % 2 == 0) 0f else 6.dp.toPx()
                                drawLine(fiberColorH, Offset(segStart, y), Offset(w, y), strokeWidth = strokePx)
                                y += stepH
                                rowIndex++
                            }
                            var x = 4.dp.toPx()
                            while (x < w) {
                                drawLine(fiberColorV, Offset(x, 0f), Offset(x, h), strokeWidth = strokePx)
                                x += stepV
                            }

                            // Delicate organic handmade paper grain dots at ~4% opacity
                            val grainColor = paperTextureColor.copy(alpha = 0.042f)
                            val dotR = 0.75.dp.toPx()
                            var seed = 1337
                            repeat(95) {
                                seed = (seed * 1103515245 + 12345) and 0x7fffffff
                                val gx = (seed % 1000) / 1000f * w
                                seed = (seed * 1103515245 + 12345) and 0x7fffffff
                                val gy = (seed % 1000) / 1000f * h
                                drawCircle(grainColor, radius = dotR, center = Offset(gx, gy))
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            // 2A. Executive Header Bar: Emblem + Brand Title & Refined Verified Seal
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.WorkspacePremium,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isGu) "બગલા પરિવાર • બિઝનેસ કાર્ડ" else "BAGLA PARIVAR • BUSINESS CARD",
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 11.sp,
                                            lineHeight = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.35.sp,
                                            color = accentColor
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = badgeBgColor,
                                    border = BorderStroke(0.8.dp, hairlineBorderColor.copy(alpha = 0.75f)),
                                    tonalElevation = 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = if (isGu) "વેરિફાઇડ" else "Verified",
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = badgeTextColor
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // 2B. Business Identity Row: Ringed Emblem + Serif Business Name + Category Pill
                            // (Proprietor name is intentionally NOT duplicated here; it appears cleanly once next to the person icon below)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(qrContainerColor)
                                        .border(1.5.dp, hairlineBorderColor, CircleShape)
                                        .padding(2.dp)
                                        .clip(CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (avatarUri.isNotBlank()) {
                                        AsyncImage(
                                            model = avatarUri,
                                            contentDescription = display.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                                            contentDescription = display.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = display.title,
                                        style = TextStyle(
                                            fontFamily = serifFont,
                                            fontSize = 19.sp,
                                            lineHeight = 23.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.15.sp,
                                            color = primaryTextColor
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (cleanCategoryPill.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = badgeBgColor,
                                            border = BorderStroke(0.75.dp, hairlineBorderColor.copy(alpha = 0.65f)),
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = cleanCategoryPill,
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = badgeTextColor
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 3A. Refined Hairline Divider
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.8.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                hairlineBorderColor.copy(alpha = 0.65f),
                                                hairlineBorderColor.copy(alpha = 0.65f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            // 3B. Structured Icon-Led Contact Grid (70%) + Ivory-Framed vCard QR Code (30%)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.70f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    // Proprietor Name appears ONLY ONCE here next to the person icon
                                    if (formattedOwner.isNotBlank()) {
                                        VvipContactIconRow(
                                            icon = Icons.Filled.Person,
                                            text = formattedOwner,
                                            fontFamily = uiFont,
                                            textColor = primaryTextColor,
                                            iconCircleColor = iconCircleColor,
                                            iconTintColor = iconTintColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    if (display.mobileLine.isNotBlank()) {
                                        VvipContactIconRow(
                                            icon = Icons.Filled.Phone,
                                            text = display.mobileLine,
                                            fontFamily = InterFontFamily,
                                            textColor = if (selectedTheme.isLightPaper) primaryTextColor else accentColor,
                                            iconCircleColor = iconCircleColor,
                                            iconTintColor = iconTintColor,
                                            fontWeight = FontWeight.SemiBold,
                                            tabularNumbers = true,
                                            onClick = if (rawDialPhone.isNotBlank()) {
                                                {
                                                    runCatching {
                                                        context.startActivity(
                                                            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$rawDialPhone"))
                                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        )
                                                    }
                                                }
                                            } else null
                                        )
                                    }
                                    if (display.addressLine.isNotBlank()) {
                                        VvipContactIconRow(
                                            icon = Icons.Filled.LocationOn,
                                            text = display.addressLine,
                                            fontFamily = uiFont,
                                            textColor = secondaryTextColor,
                                            iconCircleColor = iconCircleColor,
                                            iconTintColor = iconTintColor,
                                            maxLines = 2
                                        )
                                    }
                                    if (formattedHours.isNotBlank()) {
                                        VvipContactIconRow(
                                            icon = Icons.Filled.Schedule,
                                            text = formattedHours,
                                            fontFamily = uiFont,
                                            textColor = secondaryTextColor,
                                            iconCircleColor = iconCircleColor,
                                            iconTintColor = iconTintColor,
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Right Column (30%): Clean Ivory (#FBF8F1) Container with 10dp Radius & Delicate Rim
                                Column(
                                    modifier = Modifier.weight(0.30f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = qrContainerColor,
                                        border = BorderStroke(1.dp, hairlineBorderColor.copy(alpha = 0.85f)),
                                        shadowElevation = 2.dp,
                                        tonalElevation = 0.dp,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .testTag("visiting_card_vcard_qr")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (qrImageBitmap != null) {
                                                Image(
                                                    bitmap = qrImageBitmap,
                                                    contentDescription = if (isGu) "vCard QR કોડ" else "vCard QR Code",
                                                    contentScale = ContentScale.Fit,
                                                    filterQuality = FilterQuality.None,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isGu) "સ્કેન • vCard" else "Scan vCard",
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accentColor
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }

                            // 4A. Theme-Matched Google Maps Button (Preview Only — Omitted in Exported PNG)
                            Surface(
                                onClick = { ContactAndExportHelpers.openExternalWebUrl(context, mapUrl) },
                                shape = RoundedCornerShape(12.dp),
                                color = mapsButtonBg,
                                border = BorderStroke(0.9.dp, hairlineBorderColor.copy(alpha = 0.78f)),
                                tonalElevation = 0.dp,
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
                                        tint = accentColor,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isGu) "Google Maps લોકેશન જુઓ" else "View Google Maps Location",
                                        style = TextStyle(
                                            fontFamily = uiFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.15.sp,
                                            color = mapsButtonText
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 4B. Primary Modal CTA: Download Exact Active-Theme High-Res PNG Visiting Card
                Button(
                    onClick = {
                        val res = BusinessVisitingCardExporter.exportAndSaveVisitingCardPng(
                            context = context,
                            business = business,
                            displayTitle = display.title,
                            displaySubtitle = display.subtitle,
                            displayCategory = cleanCategoryPill,
                            displayOwner = formattedOwner,
                            displayPhone = display.mobileLine,
                            displayAddress = display.addressLine,
                            displayHours = formattedHours,
                            displayDescription = display.descriptionLine,
                            displayRatingBadge = display.ratingBadgeText,
                            displayExperienceBadge = display.experienceBadgeText,
                            language = language,
                            shareAfterSave = false,
                            ownerPhotoUri = ownerPhotoUri,
                            theme = selectedTheme
                        )
                        downloadStatus = res.getOrElse {
                            if (isGu) "ડાઉનલોડમાં મુશ્કેલી આવી. ફરી પ્રયાસ કરો." else "Could not save card. Please try again."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = actionButtonPrimary,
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
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.15.sp,
                            color = Color.White
                        )
                    )
                }

                if (downloadStatus != null) {
                    Text(
                        text = downloadStatus!!,
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isDark) RoyalSageGreenDarkAccent else VerifiedGreen
                        )
                    )
                }

                // 4C. Secondary Row: Theme-Matched WhatsApp Share & Copy Details
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { ContactAndExportHelpers.shareToWhatsApp(context, shareText) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = actionButtonSecondary,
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
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            ),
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
                        border = BorderStroke(1.2.dp, copyOutlineColor),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("visiting_card_copy_btn")
                    ) {
                        Icon(
                            imageVector = if (copiedFeedback) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = if (copiedFeedback) VerifiedGreen else copyOutlineColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (copiedFeedback) {
                                if (isGu) "કોપી થયું!" else "Copied!"
                            } else {
                                if (isGu) "વિગત કોપી કરો" else "Copy Details"
                            },
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (copiedFeedback) VerifiedGreen else copyOutlineColor
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VvipContactIconRow(
    icon: ImageVector,
    text: String,
    fontFamily: FontFamily,
    textColor: Color,
    iconCircleColor: Color,
    iconTintColor: Color,
    fontWeight: FontWeight = FontWeight.Normal,
    maxLines: Int = 1,
    tabularNumbers: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val rowModifier = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 1.dp)
    } else {
        Modifier.fillMaxWidth()
    }
    Row(
        modifier = rowModifier,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 1.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(iconCircleColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTintColor,
                modifier = Modifier.size(12.5.dp)
            )
        }
        Text(
            text = text,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = 12.2.sp,
                lineHeight = 16.5.sp,
                fontWeight = fontWeight,
                letterSpacing = 0.15.sp,
                fontFeatureSettings = if (tabularNumbers) "tnum" else null,
                color = textColor
            ),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

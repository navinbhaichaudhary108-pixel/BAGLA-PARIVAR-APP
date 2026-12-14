package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import com.example.ui.theme.HomeCardDarkSurface
import com.example.ui.theme.HomeCardWhite
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.ui.theme.heroBannerSerifFontFamily
import com.example.ui.theme.homeHeritageFontFamily

/**
 * Ultra-luxurious VVIP Royal Emerald-Charcoal & Antique-Gold Digital Visiting Card modal
 * with scannable vCard QR code, one-tap dial, Maps preview, high-res PNG export, WhatsApp share,
 * and clipboard copy.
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
    val sageAccent = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen

    var copiedFeedback by remember { mutableStateOf(false) }
    var downloadStatus by remember { mutableStateOf<String?>(null) }

    val display = remember(business, isGu) { resolveBusinessCardDisplay(business, isGu) }
    val formattedOwner = remember(display.ownerLine) {
        VCardQrHelper.formatProprietorName(display.ownerLine)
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
    val qrImageBitmap = remember(vCardPayload) {
        VCardQrHelper.generateQrBitmap(
            payload = vCardPayload,
            sizePx = 320,
            darkColor = android.graphics.Color.parseColor("#0B1F17"),
            lightColor = android.graphics.Color.WHITE
        )?.asImageBitmap()
    }

    val vvipGoldLight = Color(0xFFF8D988)
    val vvipGoldDeep = Color(0xFFC69320)
    val vvipChampagne = Color(0xFFFCE196)
    val vvipGoldBrush = remember {
        Brush.linearGradient(colors = listOf(vvipGoldLight, vvipGoldDeep, vvipGoldLight))
    }
    val vvipEmeraldGradient = remember {
        Brush.linearGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF0D281E),
                0.55f to Color(0xFF1B4332),
                1.0f to Color(0xFF0B1F17)
            ),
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
                            color = sageAccent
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

                // 1. VVIP Royal Metallic Emerald-Charcoal & Antique-Gold Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF0D281E),
                    border = BorderStroke(1.5.dp, vvipGoldBrush),
                    shadowElevation = 10.dp,
                    tonalElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(vvipEmeraldGradient)
                    ) {
                        // Diagonal Gold Guilloche Watermark + 0.5dp Inner Hairline (5dp inset) + Royal Corner Ornaments
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height

                            // Subtle warm gold corner sheen
                            drawRect(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        vvipGoldLight.copy(alpha = 0.10f),
                                        Color.Transparent
                                    ),
                                    center = Offset(w * 0.88f, h * 0.12f),
                                    radius = w * 0.65f
                                )
                            )

                            // Delicate diagonal gold guilloche lattice watermark
                            val wmColor = vvipGoldLight.copy(alpha = 0.055f)
                            val wmStep = 22.dp.toPx()
                            var x = -h
                            while (x < w + h) {
                                drawLine(wmColor, Offset(x, 0f), Offset(x + h, h), strokeWidth = 0.7.dp.toPx())
                                drawLine(wmColor, Offset(x + h, 0f), Offset(x, h), strokeWidth = 0.7.dp.toPx())
                                x += wmStep
                            }

                            // 0.5dp inner antique-gold hairline inset by 5dp
                            val inset = 5.dp.toPx()
                            val innerRadius = 15.dp.toPx()
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        vvipGoldLight.copy(alpha = 0.55f),
                                        vvipGoldDeep.copy(alpha = 0.42f),
                                        vvipGoldLight.copy(alpha = 0.55f)
                                    )
                                ),
                                topLeft = Offset(inset, inset),
                                size = Size(w - inset * 2f, h - inset * 2f),
                                cornerRadius = CornerRadius(innerRadius, innerRadius),
                                style = Stroke(width = 0.6.dp.toPx())
                            )

                            // Royal corner ornaments
                            val cInset = 10.dp.toPx()
                            val cLen = 10.dp.toPx()
                            val ornColor = vvipGoldLight.copy(alpha = 0.68f)
                            val ornStroke = 1.1.dp.toPx()
                            // Top-left
                            drawLine(ornColor, Offset(cInset, cInset + cLen), Offset(cInset, cInset), ornStroke, StrokeCap.Round)
                            drawLine(ornColor, Offset(cInset, cInset), Offset(cInset + cLen, cInset), ornStroke, StrokeCap.Round)
                            // Top-right
                            drawLine(ornColor, Offset(w - cInset - cLen, cInset), Offset(w - cInset, cInset), ornStroke, StrokeCap.Round)
                            drawLine(ornColor, Offset(w - cInset, cInset), Offset(w - cInset, cInset + cLen), ornStroke, StrokeCap.Round)
                            // Bottom-left
                            drawLine(ornColor, Offset(cInset, h - cInset - cLen), Offset(cInset, h - cInset), ornStroke, StrokeCap.Round)
                            drawLine(ornColor, Offset(cInset, h - cInset), Offset(cInset + cLen, h - cInset), ornStroke, StrokeCap.Round)
                            // Bottom-right
                            drawLine(ornColor, Offset(w - cInset - cLen, h - cInset), Offset(w - cInset, h - cInset), ornStroke, StrokeCap.Round)
                            drawLine(ornColor, Offset(w - cInset, h - cInset), Offset(w - cInset, h - cInset - cLen), ornStroke, StrokeCap.Round)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            // 2A. Executive Header Bar: Crown + Brand Title & Gold-Rimmed Verified Seal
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
                                        tint = vvipGoldLight,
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
                                            color = vvipGoldLight
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = Color(0xFF0A2218).copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, vvipGoldBrush),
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
                                            tint = vvipGoldLight,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = if (isGu) "વેરિફાઇડ" else "Verified",
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFFFFF8E7)
                                            ),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // 2B. Business Identity Row: Luminous Gold-Ringed Emblem + Serif Name + Proprietor + Category Pill
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(2.dp, vvipGoldBrush, CircleShape)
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
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = display.title,
                                        style = TextStyle(
                                            fontFamily = serifFont,
                                            fontSize = 19.sp,
                                            lineHeight = 23.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.15.sp,
                                            color = Color.White
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (formattedOwner.isNotBlank()) {
                                        Text(
                                            text = formattedOwner,
                                            style = TextStyle(
                                                fontFamily = uiFont,
                                                fontSize = 13.sp,
                                                lineHeight = 17.sp,
                                                fontWeight = FontWeight.Medium,
                                                letterSpacing = 0.15.sp,
                                                color = vvipChampagne
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (cleanCategoryPill.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(99.dp),
                                            color = Color(0xFF0A241A).copy(alpha = 0.85f),
                                            border = BorderStroke(0.8.dp, vvipGoldLight.copy(alpha = 0.48f)),
                                            tonalElevation = 0.dp
                                        ) {
                                            Text(
                                                text = cleanCategoryPill,
                                                style = TextStyle(
                                                    fontFamily = uiFont,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color(0xFFFFF8E7)
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.5.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 3A. Thin Horizontal Gold Gradient Divider
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                vvipGoldLight.copy(alpha = 0.78f),
                                                vvipGoldDeep.copy(alpha = 0.85f),
                                                vvipGoldLight.copy(alpha = 0.78f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            // 3B. Structured Icon-Led Contact Grid (70%) + Scannable Gold-Framed vCard QR Code (30%)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.70f),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    if (formattedOwner.isNotBlank()) {
                                        VvipContactIconRow(
                                            icon = Icons.Filled.Person,
                                            text = formattedOwner,
                                            fontFamily = uiFont,
                                            textColor = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    if (display.mobileLine.isNotBlank()) {
                                        VvipContactIconRow(
                                            icon = Icons.Filled.Phone,
                                            text = display.mobileLine,
                                            fontFamily = InterFontFamily,
                                            textColor = vvipChampagne,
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
                                            textColor = Color(0xFFE7F1EC),
                                            maxLines = 2
                                        )
                                    }
                                    if (display.hoursLine.isNotBlank()) {
                                        VvipContactIconRow(
                                            icon = Icons.Filled.Schedule,
                                            text = "${if (isGu) "સમય" else "Hours"}: ${display.hoursLine}",
                                            fontFamily = uiFont,
                                            textColor = Color(0xFFE7F1EC),
                                            maxLines = 1
                                        )
                                    }
                                }

                                // Right Column (30%): Crisp White-Backed Gold-Framed Mini vCard QR Code
                                Column(
                                    modifier = Modifier.weight(0.30f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color.White,
                                        border = BorderStroke(1.4.dp, vvipGoldBrush),
                                        shadowElevation = 3.dp,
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
                                            color = vvipChampagne
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }

                            // 4A. Gold-Outlined Dark Glass Google Maps Button (Preview Only — Automatically Omitted in Exported PNG)
                            Surface(
                                onClick = { ContactAndExportHelpers.openExternalWebUrl(context, mapUrl) },
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF091D15).copy(alpha = 0.80f),
                                border = BorderStroke(1.dp, vvipGoldBrush),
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
                                        tint = vvipGoldLight,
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
                                            color = Color.White
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // 4B. Primary Modal CTA: Download Clean High-Res PNG Visiting Card (Royal Sage-Green #1E4635)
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
                            displayHours = display.hoursLine,
                            displayDescription = display.descriptionLine,
                            displayRatingBadge = display.ratingBadgeText,
                            displayExperienceBadge = display.experienceBadgeText,
                            language = language,
                            shareAfterSave = false,
                            ownerPhotoUri = ownerPhotoUri
                        )
                        downloadStatus = res.getOrElse {
                            if (isGu) "ડાઉનલોડમાં મુશ્કેલી આવી. ફરી પ્રયાસ કરો." else "Could not save card. Please try again."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalSageGreen,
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

                // 4C. Secondary Row: WhatsApp Share & Copy Details (Uniform Notion Typography & Sage-Green Accent)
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
                        border = BorderStroke(1.2.dp, sageAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("visiting_card_copy_btn")
                    ) {
                        Icon(
                            imageVector = if (copiedFeedback) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = if (copiedFeedback) VerifiedGreen else sageAccent,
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
                                color = if (copiedFeedback) VerifiedGreen else sageAccent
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
                .background(Color(0xFFF8D988).copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFF8D988),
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

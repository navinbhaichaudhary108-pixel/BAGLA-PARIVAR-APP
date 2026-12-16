package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.ContactAndExportHelpers.DigitalIdCardTheme
import com.example.domain.VCardQrHelper
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.TiroDevanagariSanskritFamily

private val IdCardMetallicGold = Color(0xFFC59B27)
private val IdCardMetallicGoldBright = Color(0xFFE8C868)
private val IdCardCreamGoldFill = Color(0xFFFBF0D9)
private val IdCardForestGreenDark = Color(0xFF143D2F)
private val IdCardForestGreen = Color(0xFF1B4D3E)
private val IdCardForestGreenLight = Color(0xFF23634F)

/**
 * Shared smart-card shell enforcing strictly identical card dimensions, Royal Maroon/Sage + Antique Gold
 * header geometry, rounded corners, double borders, capsule ID badge, and emblem watermark across Front & Back.
 */
@Composable
private fun LuxurySmartCardShell(
    familyCode: String,
    memberCode: String,
    theme: DigitalIdCardTheme,
    testTagName: String,
    headerTitleContent: @Composable () -> Unit,
    bodyContent: @Composable () -> Unit
) {
    val outerBorderColor = Color(theme.outerBorderArgb)
    val innerBorderColor = Color(theme.innerBorderArgb)
    val headerStart = Color(theme.headerStartArgb)
    val headerEnd = Color(theme.headerEndArgb)
    val cardBgStart = Color(theme.cardBgStartArgb)
    val cardBgEnd = Color(theme.cardBgEndArgb)

    Card(
        modifier = Modifier
            .fillMaxSize()
            .testTag(testTagName),
        shape = RoundedCornerShape(SmartCardCornerRadius),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.8.dp, outerBorderColor),
        colors = CardDefaults.cardColors(containerColor = cardBgStart)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(listOf(cardBgStart, cardBgEnd)))
        ) {
            // Inner fine Antique Gold metallic hairline border
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .border(
                        width = 0.85.dp,
                        color = innerBorderColor.copy(alpha = 0.82f),
                        shape = RoundedCornerShape(13.dp)
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Consistent Themed Header Bar (Identical Unified Banner on Front & Back)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SmartCardHeaderHeight)
                        .background(
                            Brush.horizontalGradient(
                                listOf(headerStart, headerEnd, headerStart)
                            )
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Circular "B" Tree Official Bagla Parivar Logo
                        Image(
                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                            contentDescription = "Bagla Parivar Official Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.3.dp, innerBorderColor, CircleShape)
                        )

                        // Center Unified Header Text Block
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            headerTitleContent()
                        }

                        // Clean Capsule Badge showing Family ID & Member ID
                        Surface(
                            color = Color(theme.pillBgArgb),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.72f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Family ID: $familyCode",
                                    fontFamily = InterFontFamily,
                                    fontSize = 6.5.sp,
                                    lineHeight = 8.5.sp,
                                    color = Color(theme.pillTextArgb),
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "Member ID: $memberCode",
                                    fontFamily = InterFontFamily,
                                    fontSize = 6.5.sp,
                                    lineHeight = 8.5.sp,
                                    color = Color(theme.pillTextArgb),
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Antique Gold Accent Divider Line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(outerBorderColor, innerBorderColor, outerBorderColor)
                            )
                        )
                )

                // Card Body with Centered Low-Opacity Bagla Parivar Emblem Watermark
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(124.dp)
                            .align(Alignment.Center)
                            .alpha(if (theme.isDarkSurface) 0.08f else 0.055f)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 9.dp, vertical = 8.dp)
                    ) {
                        bodyContent()
                    }
                }
            }
        }
    }
}

/**
 * Unified centered header banner displayed identically on BOTH Front & Back sides:
 * - બગલા પરિવાર • Bagla Parivar
 * - ડિજિટલ પરિવાર ઓળખપત્ર
 */
@Composable
private fun UnifiedDigitalCardHeaderTitles(theme: DigitalIdCardTheme) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "બગલા પરિવાર • Bagla Parivar",
            fontFamily = NotoSansGujaratiFamily,
            fontSize = 9.6.sp,
            lineHeight = 12.sp,
            color = Color(theme.headerTitleArgb),
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "ડિજિટલ પરિવાર ઓળખપત્ર",
            fontFamily = NotoSansGujaratiFamily,
            fontSize = 7.8.sp,
            lineHeight = 10.sp,
            color = Color(theme.headerSubtitleArgb),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * 1. FRONT SIDE – આગળની બાજુ (Clean Personal & Contact Identity — NO QR Code)
 * - Left Column: Rounded-rectangle Member Photo (88dp x 104dp) with subtle antique-gold border
 *   (Gujarati initials fallback) + "જોડાવાનું વર્ષ" neatly below.
 * - Right Column: Member's Full Name in Bold 18sp (Noto Serif Gujarati), followed by a clean
 *   2-column aligned list with icons (11.5sp normal muted labels vs 13sp bold dark values):
 *     1) Member ID
 *     2) Family ID
 *     3) ગામ
 *     4) હાલનું સ્થળ
 *     5) નોકરી / વ્યવસાય
 *     6) મોબાઈલ નંબર
 */
@Composable
internal fun LuxuryDigitalIdFrontCard(
    member: FamilyMember,
    allMembers: List<FamilyMember>,
    familyCode: String,
    memberCode: String,
    theme: DigitalIdCardTheme,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val notRecorded = if (isGu) "નોંધાયેલ નથી" else "Not recorded"
    val primaryInk = Color(theme.primaryInkArgb)
    val labelInk = Color(theme.labelInkArgb)
    val accentBorder = Color(theme.outerBorderArgb)
    val iconTint = if (theme.isDarkSurface) IdCardMetallicGoldBright else IdCardForestGreen

    val fullName = member.respectfulDisplayName(if (isGu) AppLanguage.GUJARATI else AppLanguage.ENGLISH)
    val villageValue = member.village.trim().ifBlank { member.city.trim() }.ifBlank { notRecorded }
    val currentLocationValue = remember(member, language) {
        ContactAndExportHelpers.resolveIdCardCurrentLocation(member, language)
    }
    val occupationValue = remember(member, language) {
        ContactAndExportHelpers.resolveIdCardOccupation(member, language)
    }
    val mobileValue = member.phone.trim().ifBlank { member.whatsappNumber.trim() }.ifBlank { notRecorded }
    val joiningYear = remember(member, memberCode, language) {
        ContactAndExportHelpers.resolveJoiningYearDisplay(member, memberCode, language)
    }

    LuxurySmartCardShell(
        familyCode = familyCode,
        memberCode = memberCode,
        theme = theme,
        testTagName = "digital_id_front_card",
        headerTitleContent = {
            UnifiedDigitalCardHeaderTitles(theme = theme)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Rounded-Rectangle Member Photo (88dp x 104dp) + "જોડાવાનું વર્ષ" below
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.width(88.dp)
            ) {
                RoundedGoldPortraitBox(
                    member = member,
                    width = 88.dp,
                    height = 104.dp,
                    accentColor = Color(theme.headerStartArgb)
                )

                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (theme.isDarkSurface) {
                        IdCardMetallicGoldBright.copy(alpha = 0.14f)
                    } else {
                        IdCardCreamGoldFill.copy(alpha = 0.92f)
                    },
                    border = BorderStroke(0.8.dp, accentBorder.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("digital_id_joining_year")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = if (isGu) "જોડાવાનું વર્ષ" else "Joined Year",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 9.5.sp,
                            lineHeight = 11.5.sp,
                            fontWeight = FontWeight.Normal,
                            color = labelInk,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = joiningYear,
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 12.sp,
                            lineHeight = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryInk,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Right Column: Full Name (Bold 18sp Noto Serif Gujarati) + 6 Clean Aligned Detail Rows
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Full Name + Antique Gold Accent Hairline
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = fullName,
                        fontFamily = NavinAiGujaratiSerifFamily,
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("digital_id_front_full_name")
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accentBorder, Color(theme.innerBorderArgb), Color.Transparent)
                                )
                            )
                    )
                }

                // Clean 2-Column Aligned List with Icons (11.5sp Normal Label, 13sp Bold Value)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 4.dp)
                ) {
                    val labelColumnWidth = if (maxWidth >= 234.dp) 108.dp else 101.dp
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FrontAlignedDetailRow(
                            icon = Icons.Filled.Badge,
                            label = "Member ID:",
                            value = memberCode,
                            labelColumnWidth = labelColumnWidth,
                            iconTint = iconTint,
                            labelColor = labelInk,
                            valueColor = primaryInk,
                            tabular = true
                        )
                        FrontAlignedDetailRow(
                            icon = Icons.Filled.Groups,
                            label = "Family ID:",
                            value = familyCode,
                            labelColumnWidth = labelColumnWidth,
                            iconTint = iconTint,
                            labelColor = labelInk,
                            valueColor = primaryInk,
                            tabular = true
                        )
                        FrontAlignedDetailRow(
                            icon = Icons.Filled.Home,
                            label = if (isGu) "ગામ:" else "Village:",
                            value = villageValue,
                            labelColumnWidth = labelColumnWidth,
                            iconTint = iconTint,
                            labelColor = labelInk,
                            valueColor = primaryInk
                        )
                        FrontAlignedDetailRow(
                            icon = Icons.Filled.LocationOn,
                            label = if (isGu) "હાલનું સ્થળ:" else "Current City:",
                            value = currentLocationValue,
                            labelColumnWidth = labelColumnWidth,
                            iconTint = iconTint,
                            labelColor = labelInk,
                            valueColor = primaryInk
                        )
                        FrontAlignedDetailRow(
                            icon = Icons.Filled.Work,
                            label = if (isGu) "નોકરી / વ્યવસાય:" else "Profession:",
                            value = occupationValue,
                            labelColumnWidth = labelColumnWidth,
                            iconTint = iconTint,
                            labelColor = labelInk,
                            valueColor = primaryInk
                        )
                        FrontAlignedDetailRow(
                            icon = Icons.Filled.Phone,
                            label = if (isGu) "મોબાઈલ નંબર:" else "Mobile:",
                            value = mobileValue,
                            labelColumnWidth = labelColumnWidth,
                            iconTint = iconTint,
                            labelColor = labelInk,
                            valueColor = primaryInk,
                            tabular = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrontAlignedDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    labelColumnWidth: Dp,
    iconTint: Color,
    labelColor: Color,
    valueColor: Color,
    tabular: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Column 1: Crisp Icon + Regular/Normal Weight Label (11.5sp, muted tone)
        Row(
            modifier = Modifier.width(labelColumnWidth),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(12.5.dp)
            )
            Text(
                text = label,
                fontFamily = NotoSansGujaratiFamily,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                letterSpacing = (-0.25).sp,
                fontWeight = FontWeight.Normal,
                color = labelColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Column 2: Crisp Bold Data Value (13sp, high-contrast dark tone)
        Text(
            text = value,
            fontFamily = if (tabular) InterFontFamily else NotoSansGujaratiFamily,
            fontSize = 13.sp,
            lineHeight = 15.5.sp,
            letterSpacing = if (tabular) (-0.2).sp else 0.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            style = if (tabular) {
                TextStyle(fontFeatureSettings = "tnum")
            } else {
                TextStyle.Default
            },
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 2. BACK SIDE – પાછળની બાજુ (Dual Addresses & QR Code Scanner)
 * - Compact "પરિવાર સંકલ્પ" banner at top.
 * - Main Body: Left (68% width) Permanent Address & Current Address (11.5sp normal labels, 12sp bold values)
 *   + Right (32% width) 92dp x 92dp QR Code Scanner inside a gold-bordered white frame with "સ્કેન કરો" below.
 * - Bottom "वसुधैव कुटुम्बकम् • સમગ્ર વિશ્વ એક પરિવાર છે." footer bar.
 */
@Composable
internal fun LuxuryDigitalIdBackCard(
    member: FamilyMember,
    familyCode: String,
    memberCode: String,
    safePayload: String,
    theme: DigitalIdCardTheme,
    language: AppLanguage,
    onQrClick: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val primaryInk = Color(theme.primaryInkArgb)
    val labelInk = Color(theme.labelInkArgb)
    val sectionGreen = if (theme.isDarkSurface) IdCardMetallicGoldBright else IdCardForestGreenDark
    val iconTint = if (theme.isDarkSurface) IdCardMetallicGoldBright else IdCardForestGreen
    val borderAccent = Color(theme.outerBorderArgb)

    val (permanentAddress, currentAddress) = remember(member, language) {
        ContactAndExportHelpers.resolveIdCardAddresses(member, language)
    }

    LuxurySmartCardShell(
        familyCode = familyCode,
        memberCode = memberCode,
        theme = theme,
        testTagName = "digital_id_back_card",
        headerTitleContent = {
            UnifiedDigitalCardHeaderTitles(theme = theme)
        }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Compact "પરિવાર સંકલ્પ" Banner at Top
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (theme.isDarkSurface) {
                    IdCardForestGreen.copy(alpha = 0.44f)
                } else {
                    IdCardForestGreen.copy(alpha = 0.08f)
                },
                border = BorderStroke(0.75.dp, borderAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("digital_id_back_pledge_banner")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.spacedBy(1.5.dp)
                ) {
                    Text(
                        text = if (isGu) "પરિવાર સંકલ્પ" else "Family Pledge",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = sectionGreen,
                        maxLines = 1
                    )
                    Text(
                        text = "એકતા, સંસ્કાર, સેવા અને પરસ્પર સહકારથી બગલા પરિવારના ગૌરવ અને વારસાને આગળ વધારવાનો સંકલ્પ.",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 9.2.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = primaryInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Main Body: Left (68%) 2-Part Address Section + Right (32%) QR Code Scanner + "સ્કેન કરો"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left (68% width): Permanent Address + Current Address
                Column(
                    modifier = Modifier
                        .weight(0.68f)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    BackAddressBlock(
                        icon = Icons.Filled.Home,
                        label = if (isGu) "કાયમી સરનામું:" else "Permanent Address:",
                        addressText = permanentAddress,
                        iconTint = iconTint,
                        labelColor = labelInk,
                        valueColor = primaryInk,
                        valueTestTag = "digital_id_permanent_address"
                    )

                    HorizontalDivider(
                        thickness = 0.7.dp,
                        color = borderAccent.copy(alpha = 0.35f)
                    )

                    BackAddressBlock(
                        icon = Icons.Filled.Apartment,
                        label = if (isGu) "હાલનું સરનામું:" else "Current Address:",
                        addressText = currentAddress,
                        iconTint = iconTint,
                        labelColor = labelInk,
                        valueColor = primaryInk,
                        valueTestTag = "digital_id_current_address"
                    )
                }

                // Right (32% width): 92dp x 92dp QR Code Scanner in Gold-Bordered White Frame + "સ્કેન કરો"
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(0.32f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    val qrFrameSize = minOf(92.dp, maxWidth)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clickable(onClick = onQrClick)
                            .testTag("digital_id_qr_box")
                    ) {
                        GoldFramedQrBox(
                            payload = safePayload,
                            frameSize = qrFrameSize,
                            borderColor = borderAccent
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (isGu) "સ્કેન કરો" else "Scan Me",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = sectionGreen,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("digital_id_qr_scan_label")
                        )
                    }
                }
            }

            // 3. Bottom Footer Bar: "वसुधैव कुटुम्बकम् • સમગ્ર વિશ્વ એક પરિવાર છે."
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(IdCardForestGreenDark, IdCardForestGreenLight, IdCardForestGreenDark)
                        )
                    )
                    .border(1.2.dp, IdCardMetallicGold, RoundedCornerShape(9.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("digital_id_back_motto_banner"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = TiroDevanagariSanskritFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF8E09B)
                            )
                        ) {
                            append("वसुधैव कुटुम्बकम्")
                        }
                        withStyle(
                            SpanStyle(
                                fontFamily = InterFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = IdCardMetallicGoldBright
                            )
                        ) {
                            append("  •  ")
                        }
                        withStyle(
                            SpanStyle(
                                fontFamily = NotoSansGujaratiFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFFDF8)
                            )
                        ) {
                            append("સમગ્ર વિશ્વ એક પરિવાર છે.")
                        }
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("digital_id_sanskrit_motto")
                )
            }
        }
    }
}

@Composable
private fun BackAddressBlock(
    icon: ImageVector,
    label: String,
    addressText: String,
    iconTint: Color,
    labelColor: Color,
    valueColor: Color,
    valueTestTag: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                fontFamily = NotoSansGujaratiFamily,
                fontSize = 11.5.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Normal,
                color = labelColor,
                maxLines = 1,
                softWrap = false
            )
        }
        Text(
            text = addressText,
            fontFamily = NotoSansGujaratiFamily,
            fontSize = 12.sp,
            lineHeight = 15.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 17.dp)
                .testTag(valueTestTag)
        )
    }
}

@Composable
private fun RoundedGoldPortraitBox(
    member: FamilyMember,
    width: Dp,
    height: Dp,
    accentColor: Color
) {
    val outerShape = RoundedCornerShape(12.dp)
    val innerShape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(outerShape)
            .background(IdCardCreamGoldFill)
            .border(1.8.dp, IdCardMetallicGold, outerShape)
            .padding(2.dp)
            .clip(innerShape)
            .border(0.8.dp, IdCardMetallicGoldBright, innerShape)
            .testTag("digital_id_avatar_box"),
        contentAlignment = Alignment.Center
    ) {
        if (member.profilePhotoUri.isNotBlank()) {
            AsyncImage(
                model = member.profilePhotoUri,
                contentDescription = member.fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(innerShape)
            )
        } else {
            val initial = member.gujaratiName.ifBlank { member.fullName }.trim().firstOrNull()?.uppercase() ?: ""
            if (initial.isNotBlank()) {
                Text(
                    text = initial,
                    fontFamily = NavinAiGujaratiSerifFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = member.fullName,
                    tint = accentColor,
                    modifier = Modifier.size(width * 0.45f)
                )
            }
        }
    }
}

/**
 * Clean gold-bordered white frame containing a crisp ISO-18004 camera-scannable QR code Bitmap.
 */
@Composable
internal fun GoldFramedQrBox(
    payload: String,
    frameSize: Dp = 92.dp,
    borderColor: Color = IdCardMetallicGold
) {
    val qrImageBitmap = remember(payload) {
        VCardQrHelper.generateQrBitmap(
            payload = payload,
            sizePx = 360,
            darkColor = android.graphics.Color.rgb(31, 18, 20),
            lightColor = android.graphics.Color.WHITE
        )?.asImageBitmap()
    }

    Box(
        modifier = Modifier
            .size(frameSize)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(1.4.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(5.dp),
        contentAlignment = Alignment.Center
    ) {
        if (qrImageBitmap != null) {
            Image(
                bitmap = qrImageBitmap,
                contentDescription = "Member Digital Profile QR Code",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Reused by QR Preview Dialog in DigitalIdCardScreen.kt.
 */
@Composable
internal fun GoldBracketQrBox(
    payload: String,
    qrSize: Dp,
    bracketColor: Color = IdCardMetallicGold
) {
    GoldFramedQrBox(
        payload = payload,
        frameSize = qrSize + 12.dp,
        borderColor = bracketColor
    )
}

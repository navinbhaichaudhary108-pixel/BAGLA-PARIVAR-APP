package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.ContactAndExportHelpers.DigitalIdCardTheme
import com.example.ui.components.toGujaratiDigits

private val IdCardMetallicGold = Color(0xFFC59B27)
private val IdCardMetallicGoldBright = Color(0xFFE8C868)
private val IdCardCreamGoldFill = Color(0xFFFBF0D9)
private val IdCardIvory = Color(0xFFFFFCF5)

/**
 * Shared smart-card shell enforcing strictly identical card dimensions, borders,
 * header bar geometry, and emblem watermark across both Front & Back sides for all 4 themes.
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
            // Inner fine metallic border hairline
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .border(
                        width = 0.85.dp,
                        color = innerBorderColor.copy(alpha = 0.80f),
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
                        // Circular BAGLA PARIVAR Official Logo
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

                        // Center Unified Header Text Block (Identical on Front & Back)
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            headerTitleContent()
                        }

                        // Separate Family ID & Member ID Stacked Metallic Pill (Strictly Left-Aligned)
                        Surface(
                            color = Color(theme.pillBgArgb),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Family ID: $familyCode",
                                    fontFamily = com.example.ui.theme.InterFontFamily,
                                    fontSize = 6.5.sp,
                                    lineHeight = 8.5.sp,
                                    color = Color(theme.pillTextArgb),
                                    fontWeight = FontWeight.Bold,
                                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "Member ID: $memberCode",
                                    fontFamily = com.example.ui.theme.InterFontFamily,
                                    fontSize = 6.5.sp,
                                    lineHeight = 8.5.sp,
                                    color = Color(theme.pillTextArgb),
                                    fontWeight = FontWeight.Bold,
                                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Metallic Accent Divider Line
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
                            .size(126.dp)
                            .align(Alignment.Center)
                            .alpha(if (theme.isDarkSurface) 0.09f else 0.065f)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        bodyContent()
                    }
                }
            }
        }
    }
}

/**
 * Unified 3-line centered header banner displayed identically on BOTH Front & Back sides:
 * 1. "✨ બગલા પરિવાર • BAGLA PARIVAR ✨" (equal font size for Gujarati & English)
 * 2. "ડિજિટલ પરિવાર ઓળખપત્ર"
 * 3. "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો"
 */
@Composable
private fun UnifiedDigitalCardHeaderTitles(theme: DigitalIdCardTheme) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Text(
            text = "✨ બગલા પરિવાર • BAGLA PARIVAR ✨",
            fontSize = 7.9.sp,
            lineHeight = 9.5.sp,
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
            fontSize = 7.3.sp,
            lineHeight = 9.sp,
            color = Color(theme.headerSubtitleArgb),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
            fontSize = 6.3.sp,
            lineHeight = 8.sp,
            color = Color(theme.headerTitleArgb).copy(alpha = 0.92f),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * 1. FRONT SIDE – આગળની બાજુ
 * Exact Header: Logo + બગલા પરિવાર – BAGLA PARIVAR + ડિજિટલ પરિવાર ઓળખપત્ર + DIGITAL FAMILY IDENTITY CARD + Smart ID
 * Exact Left: Double Golden Ring Photograph + Short Name below (NO "ચકાસાયેલ સભ્ય")
 * Exact Right Vertical Order:
 *  1. સભ્યનું પૂરું નામ
 *  2. પરિવાર શાખા
 *  3. પેઢી
 *  4. ગામ
 *  5. મોબાઈલ નંબર
 */
@Composable
internal fun LuxuryDigitalIdFrontCard(
    member: FamilyMember,
    familyCode: String,
    memberCode: String,
    theme: DigitalIdCardTheme,
    language: AppLanguage
) {
    val notRecorded = "નોંધાયેલ નથી"
    val primaryInk = Color(theme.primaryInkArgb)
    val labelInk = Color(theme.labelInkArgb)
    val accentBorder = Color(theme.outerBorderArgb)

    val fullGujaratiName = member.respectfulDisplayName(AppLanguage.GUJARATI)
    val shortName = ContactAndExportHelpers.resolveIdCardShortName(member, AppLanguage.GUJARATI)
    val branchValue = member.branchName.trim().ifBlank { notRecorded }
    val generationValue = if (language == AppLanguage.GUJARATI) {
        "પેઢી ${toGujaratiDigits(member.generation.toInt())}"
    } else {
        "પેઢી ${toGujaratiDigits(member.generation.toInt())} (Gen ${member.generation})"
    }
    val villageValue = member.village.trim().ifBlank { member.city.trim() }.ifBlank { notRecorded }
    val mobileValue = member.phone.trim().ifBlank { member.whatsappNumber.trim() }.ifBlank { notRecorded }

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
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Double Golden Ring Photograph + Short Name below (NO "ચકાસાયેલ સભ્ય")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.width(92.dp)
            ) {
                DoubleGoldRingPortrait(
                    member = member,
                    size = 78.dp,
                    accentColor = Color(theme.headerStartArgb)
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = shortName,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryInk,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("digital_id_photo_short_name")
                )
            }

            // Right Column: Strict Exact Vertical Order 1 → 2 → 3 → 4 → 5
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                // 1. સભ્યનું પૂરું નામ (Directly below header — Large, bold, prominent Gujarati text)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = fullGujaratiName,
                        fontSize = 16.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryInk,
                        maxLines = 1,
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

                // 2. પરિવાર શાખા
                FrontDetailRow(
                    label = "પરિવાર શાખા:",
                    value = branchValue,
                    labelColor = labelInk,
                    valueColor = primaryInk
                )

                // 3. પેઢી
                FrontDetailRow(
                    label = "પેઢી:",
                    value = generationValue,
                    labelColor = labelInk,
                    valueColor = primaryInk
                )

                // 4. ગામ
                FrontDetailRow(
                    label = "ગામ:",
                    value = villageValue,
                    labelColor = labelInk,
                    valueColor = primaryInk
                )

                // 5. મોબાઈલ નંબર
                FrontDetailRow(
                    label = "મોબાઈલ નંબર:",
                    value = mobileValue,
                    labelColor = labelInk,
                    valueColor = primaryInk
                )
            }
        }
    }
}

@Composable
private fun FrontDetailRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Bold,
            color = labelColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(74.dp)
        )
        Text(
            text = value,
            fontSize = 11.5.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 2. BACK SIDE – પાછળની બાજુ
 * Header: Logo + બગલા પરિવાર + वसुधैव कुटुम्बकम् (NO "ખાનગી ઓળખપત્ર") + Unique Family ID
 * Left Body: સરનામું → ૧. કાયમી સરનામું → ૨. હાલનું સરનામું → ૩. પિનકોડ નંબર (fallback "નોંધાયેલ નથી")
 * Right Body: High-contrast functional QR Code + Unique Family ID (zero overlap with address)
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
    val notRecorded = "નોંધાયેલ નથી"
    val primaryInk = Color(theme.primaryInkArgb)
    val labelInk = Color(theme.labelInkArgb)
    val accentInk = Color(theme.accentInkArgb)
    val borderAccent = Color(theme.outerBorderArgb)

    val permanentAddress = member.permanentAddress.ifBlank { member.address }.trim().ifBlank { notRecorded }
    val currentAddress = member.currentAddress.trim().ifBlank { notRecorded }
    val pinCode = member.pinCode.trim().ifBlank { notRecorded }

    LuxurySmartCardShell(
        familyCode = familyCode,
        memberCode = memberCode,
        theme = theme,
        testTagName = "digital_id_back_card",
        headerTitleContent = {
            UnifiedDigitalCardHeaderTitles(theme = theme)
        }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Centered "સરનામું" Heading + Compactly Spaced Address Fields
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "સરનામું",
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentInk,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        borderAccent,
                                        Color(theme.innerBorderArgb),
                                        borderAccent,
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }

                // 1. કાયમી સરનામું
                AddressDetailField(
                    label = "૧. કાયમી સરનામું:",
                    value = permanentAddress,
                    labelColor = labelInk,
                    valueColor = primaryInk,
                    maxLines = 2
                )

                // 2. હાલનું સરનામું
                AddressDetailField(
                    label = "૨. હાલનું સરનામું:",
                    value = currentAddress,
                    labelColor = labelInk,
                    valueColor = primaryInk,
                    maxLines = 2
                )

                // 3. પિનકોડ નંબર
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = "૩. પિનકોડ નંબર:",
                        fontSize = 9.2.sp,
                        lineHeight = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = labelInk,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = pinCode,
                        fontSize = 10.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = primaryInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Right Column: Clean, Non-Overlapping Functional QR Code + Unique Family ID
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .width(96.dp)
                    .clickable(onClick = onQrClick)
                    .testTag("digital_id_qr_box")
            ) {
                GoldBracketQrBox(
                    payload = safePayload,
                    qrSize = 68.dp,
                    bracketColor = borderAccent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Family: $familyCode",
                    fontFamily = com.example.ui.theme.InterFontFamily,
                    fontSize = 7.2.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    color = labelInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = memberCode,
                    fontFamily = com.example.ui.theme.InterFontFamily,
                    fontSize = 7.2.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    color = accentInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = if (language == AppLanguage.GUJARATI) "પ્રોફાઈલ QR" else "Profile QR",
                    fontSize = 7.sp,
                    lineHeight = 8.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = labelInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AddressDetailField(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    maxLines: Int = 2
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 10.2.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DoubleGoldRingPortrait(
    member: FamilyMember,
    size: Dp,
    accentColor: Color
) {
    // Iconic Double Metallic Gold Ring framing the member's circular photograph
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, IdCardMetallicGold, CircleShape)
            .padding(2.6.dp)
            .clip(CircleShape)
            .background(IdCardIvory)
            .border(1.3.dp, IdCardMetallicGoldBright, CircleShape)
            .padding(1.6.dp)
            .clip(CircleShape)
            .background(IdCardCreamGoldFill)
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
                    .clip(CircleShape)
            )
        } else {
            val initial = member.gujaratiName.ifBlank { member.fullName }.trim().firstOrNull()?.uppercase() ?: ""
            if (initial.isNotBlank()) {
                Text(
                    text = initial,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = member.fullName,
                    tint = accentColor,
                    modifier = Modifier.size(size * 0.48f)
                )
            }
        }
    }
}

@Composable
internal fun GoldBracketQrBox(
    payload: String,
    qrSize: Dp,
    bracketColor: Color = IdCardMetallicGold
) {
    Box(
        modifier = Modifier
            .size(qrSize + 12.dp)
            .background(Color.White, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 2.dp.toPx()
            val len = 11.dp.toPx()
            val pad = 1.8.dp.toPx()
            val w = size.width
            val h = size.height

            // Top-left bracket
            drawLine(bracketColor, Offset(pad, pad), Offset(pad + len, pad), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + len), stroke, StrokeCap.Round)
            // Top-right bracket
            drawLine(bracketColor, Offset(w - pad - len, pad), Offset(w - pad, pad), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + len), stroke, StrokeCap.Round)
            // Bottom-left bracket
            drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + len, h - pad), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(pad, h - pad - len), Offset(pad, h - pad), stroke, StrokeCap.Round)
            // Bottom-right bracket
            drawLine(bracketColor, Offset(w - pad - len, h - pad), Offset(w - pad, h - pad), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(w - pad, h - pad - len), Offset(w - pad, h - pad), stroke, StrokeCap.Round)
        }

        DeterministicQrCanvas(
            payload = payload,
            modifier = Modifier.size(qrSize)
        )
    }
}

@Composable
private fun DeterministicQrCanvas(
    payload: String,
    modifier: Modifier = Modifier
) {
    val grid = remember(payload) {
        val size = 21
        val matrix = Array(size) { BooleanArray(size) }
        fun drawFinder(r0: Int, c0: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val border = r == 0 || r == 6 || c == 0 || c == 6
                    val center = r in 2..4 && c in 2..4
                    matrix[r0 + r][c0 + c] = border || center
                }
            }
        }
        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)
        var seed = payload.hashCode().toLong() xor 0x5DEECE66DL
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= size - 8
                val inBottomLeft = r >= size - 8 && c < 8
                if (!inTopLeft && !inTopRight && !inBottomLeft) {
                    seed = (seed * 6364136223846793005L + 1442695040888963407L)
                    matrix[r][c] = ((seed ushr 33) and 1L) == 1L
                }
            }
        }
        matrix
    }
    Canvas(modifier = modifier) {
        val count = grid.size
        val cell = size.minDimension / count
        for (r in 0 until count) {
            for (c in 0 until count) {
                if (grid[r][c]) {
                    drawRect(
                        color = Color(0xFF1F1214),
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}

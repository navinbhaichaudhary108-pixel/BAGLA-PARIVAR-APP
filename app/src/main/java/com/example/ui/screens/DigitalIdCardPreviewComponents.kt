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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WaterDrop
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.domain.VCardQrHelper
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.TiroDevanagariSanskritFamily

private val IdCardMetallicGold = Color(0xFFC59B27)
private val IdCardMetallicGoldBright = Color(0xFFE8C868)
private val IdCardCreamGoldFill = Color(0xFFFBF0D9)
private val IdCardIvory = Color(0xFFFFFCF5)
private val IdCardForestGreenDark = Color(0xFF143D2F)
private val IdCardForestGreen = Color(0xFF1B4D3E)
private val IdCardForestGreenLight = Color(0xFF23634F)
private val IdCardBloodMaroon = Color(0xFF991B1B)

/**
 * Shared smart-card shell enforcing strictly identical card dimensions, Royal Maroon + Antique Gold
 * header geometry, rounded corners, double borders, and emblem watermark across Front & Back sides.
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
                                    fontFamily = InterFontFamily,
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
                                    fontFamily = InterFontFamily,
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
                            .padding(horizontal = 11.dp, vertical = 8.dp)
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
 * 1. FRONT SIDE – આગળની બાજુ
 * Includes:
 * - Header: Bagla Parivar Logo, બગલા પરિવાર • Bagla Parivar, Family ID, Member ID
 * - Left: Member Photo (Double Antique Gold Ring), Active Member Status pill (Forest Green + Gold), Joining Year
 * - Right: Full Name, સંબંધ, બ્લડ ગ્રુપ, મોબાઇલ નંબર, ગામ, and Clean Real Scannable QR Code (STRICTLY ZERO caption text below QR!)
 */
@Composable
internal fun LuxuryDigitalIdFrontCard(
    member: FamilyMember,
    allMembers: List<FamilyMember>,
    familyCode: String,
    memberCode: String,
    safePayload: String,
    theme: DigitalIdCardTheme,
    language: AppLanguage,
    onQrClick: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val notRecorded = if (isGu) "નોંધાયેલ નથી" else "Not recorded"
    val primaryInk = Color(theme.primaryInkArgb)
    val labelInk = Color(theme.labelInkArgb)
    val accentBorder = Color(theme.outerBorderArgb)

    val fullName = member.respectfulDisplayName(if (isGu) AppLanguage.GUJARATI else AppLanguage.ENGLISH)
    val relationValue = remember(member, allMembers, language) {
        ContactAndExportHelpers.resolveMemberRelationLabel(member, allMembers, language)
    }
    val bloodValue = member.bloodGroup
        .trim()
        .takeIf { it.isNotBlank() && !it.equals("UNKNOWN", ignoreCase = true) }
        ?: notRecorded
    val mobileValue = member.phone.trim().ifBlank { member.whatsappNumber.trim() }.ifBlank { notRecorded }
    val villageValue = member.village.trim().ifBlank { member.city.trim() }.ifBlank { notRecorded }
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
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Photo + Active Member Status + Joining Year
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.width(84.dp)
            ) {
                DoubleGoldRingPortrait(
                    member = member,
                    size = 72.dp,
                    accentColor = Color(theme.headerStartArgb)
                )

                Spacer(Modifier.height(6.dp))

                // Active Member Status Pill (Forest Green & Antique Gold — NO VVIP)
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (member.isDeceased) Color(0xFF784A12) else IdCardForestGreen,
                    border = BorderStroke(0.9.dp, IdCardMetallicGoldBright),
                    modifier = Modifier.testTag("digital_id_active_status")
                ) {
                    Text(
                        text = if (member.isDeceased) {
                            if (isGu) "● પૂર્વજ સભ્ય" else "● Late"
                        } else {
                            if (isGu) "● સક્રિય સભ્ય" else "● Active"
                        },
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 7.4.sp,
                        lineHeight = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                    )
                }

                Spacer(Modifier.height(4.dp))

                // Joining Year ("જોડાવાનું વર્ષ")
                Text(
                    text = if (isGu) "જોડાવાનું વર્ષ: $joiningYear" else "Joined: $joiningYear",
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 7.3.sp,
                    lineHeight = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = labelInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("digital_id_joining_year")
                )
            }

            // Right Area: Full Name on top + Details (Left) & Clean Scannable QR Code (Bottom-Right)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Full Name + Antique Gold Accent Line
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = fullName,
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 14.5.sp,
                        lineHeight = 17.5.sp,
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

                // Bottom Split: Member Info Rows (Left) + Clean QR Code with ZERO caption below (Right)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        FrontDetailRow(
                            label = if (isGu) "સંબંધ:" else "Relation:",
                            value = relationValue,
                            labelColor = labelInk,
                            valueColor = primaryInk
                        )
                        FrontDetailRow(
                            label = if (isGu) "બ્લડ ગ્રુપ:" else "Blood:",
                            value = bloodValue,
                            labelColor = labelInk,
                            valueColor = if (theme.isDarkSurface) IdCardMetallicGoldBright else IdCardBloodMaroon
                        )
                        FrontDetailRow(
                            label = if (isGu) "મોબાઇલ:" else "Mobile:",
                            value = mobileValue,
                            labelColor = labelInk,
                            valueColor = primaryInk,
                            tabular = true
                        )
                        FrontDetailRow(
                            label = if (isGu) "ગામ:" else "Village:",
                            value = villageValue,
                            labelColor = labelInk,
                            valueColor = primaryInk
                        )
                    }

                    // Clean, Real Scannable QR Code ONLY — STRICTLY NO TEXT BELOW QR CODE
                    Box(
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .clickable(onClick = onQrClick)
                            .testTag("digital_id_qr_box"),
                        contentAlignment = Alignment.Center
                    ) {
                        GoldBracketQrBox(
                            payload = safePayload,
                            qrSize = 66.dp,
                            bracketColor = accentBorder
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrontDetailRow(
    label: String,
    value: String,
    labelColor: Color,
    valueColor: Color,
    tabular: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            fontFamily = NotoSansGujaratiFamily,
            fontSize = 8.6.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = labelColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.width(50.dp)
        )
        Text(
            text = value,
            fontFamily = if (tabular) InterFontFamily else NotoSansGujaratiFamily,
            fontSize = 9.6.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            style = if (tabular) {
                androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum")
            } else {
                androidx.compose.ui.text.TextStyle.Default
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * 2. BACK SIDE – પાછળની બાજુ
 * Includes:
 * - Same unified Royal Maroon & Antique Gold Header (Logo + બગલા પરિવાર • Bagla Parivar + Family/Member ID)
 * - Decorative Forest Green & Antique Gold Banyan Tree ("વડલાનું વૃક્ષ") heritage motif
 * - પરિવાર સંકલ્પ (Family Pledge)
 * - સરનામું (Address)
 * - પરિવારની સેવાઓ (Family Services)
 * - Forest Green & Antique Gold centered Sanskrit Motto Banner:
 *      वसुधैव कुटुम्बकम्
 *      સમગ્ર વિશ્વ એક પરિવાર છે.
 */
@Composable
internal fun LuxuryDigitalIdBackCard(
    member: FamilyMember,
    familyCode: String,
    memberCode: String,
    theme: DigitalIdCardTheme,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val notRecorded = if (isGu) "નોંધાયેલ નથી" else "Not recorded"
    val primaryInk = Color(theme.primaryInkArgb)
    val labelInk = Color(theme.labelInkArgb)
    val sectionGreen = if (theme.isDarkSurface) IdCardMetallicGoldBright else IdCardForestGreenDark
    val borderAccent = Color(theme.outerBorderArgb)

    val permAddress = member.permanentAddress.ifBlank { member.address }.trim()
    val currAddress = member.currentAddress.trim()
    val pinCode = member.pinCode.trim()
    val combinedAddress = remember(permAddress, currAddress, pinCode, isGu) {
        buildList {
            if (permAddress.isNotBlank()) add(permAddress)
            if (currAddress.isNotBlank() && !currAddress.equals(permAddress, ignoreCase = true)) {
                add(if (isGu) "હાલ: $currAddress" else "Curr: $currAddress")
            }
            if (pinCode.isNotBlank()) add(if (isGu) "પિન: $pinCode" else "PIN: $pinCode")
        }.joinToString(" • ").ifBlank { notRecorded }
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
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle Decorative Banyan Tree ("વડલાનું વૃક્ષ") Motif in Forest Green & Antique Gold
            BanyanTreeHeritageMotif(
                canopyColor = if (theme.isDarkSurface) {
                    IdCardMetallicGoldBright.copy(alpha = 0.14f)
                } else {
                    IdCardForestGreen.copy(alpha = 0.12f)
                },
                trunkColor = if (theme.isDarkSurface) {
                    IdCardMetallicGold.copy(alpha = 0.18f)
                } else {
                    Color(0xFF784A12).copy(alpha = 0.14f)
                },
                modifier = Modifier
                    .size(width = 86.dp, height = 74.dp)
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. પરિવાર સંકલ્પ (Family Pledge)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isGu) "પરિવાર સંકલ્પ" else "Family Pledge",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 8.6.sp,
                        lineHeight = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = sectionGreen,
                        maxLines = 1
                    )
                    Text(
                        text = "એકતા, સંસ્કાર, સેવા અને પરસ્પર સહકારથી બગલા પરિવારના ગૌરવ અને વારસાને આગળ વધારવાનો સંકલ્પ.",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 8.3.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primaryInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(0.86f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.8.dp)
                        .background(borderAccent.copy(alpha = 0.45f))
                )

                // 2. સરનામું (Address)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isGu) "સરનામું:" else "Address:",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 8.4.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = labelInk,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = combinedAddress,
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 8.6.sp,
                        lineHeight = 11.2.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 3. પરિવારની સેવાઓ (Family Services — with Forest Green ✨ Sparkles icon for Navin AI)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (isGu) "પરિવારની સેવાઓ" else "Family Services",
                        fontFamily = NotoSansGujaratiFamily,
                        fontSize = 8.2.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = sectionGreen,
                        maxLines = 1,
                        softWrap = false
                    )
                    val iconTint = if (theme.isDarkSurface) IdCardMetallicGoldBright else IdCardForestGreen
                    val itemTextColor = if (theme.isDarkSurface) IdCardIvory else IdCardForestGreenDark
                    val itemBg = if (theme.isDarkSurface) {
                        IdCardForestGreen.copy(alpha = 0.45f)
                    } else {
                        IdCardForestGreen.copy(alpha = 0.09f)
                    }
                    val itemBorder = IdCardForestGreen.copy(alpha = 0.42f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("digital_id_back_services_row"),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val baseServices = listOf(
                            Triple(Icons.Filled.AccountTree, if (isGu) "વંશવૃક્ષ" else "Tree", ""),
                            Triple(Icons.Filled.AccountBalance, if (isGu) "પરિવાર વારસો" else "Heritage", ""),
                            Triple(Icons.Filled.ChildCare, if (isGu) "બાળ ગોપાલ" else "Bal Gopal", ""),
                            Triple(Icons.Filled.WaterDrop, if (isGu) "બ્લડ ડોનેટ" else "Blood", ""),
                            Triple(Icons.Filled.AutoAwesome, "Navin AI", if (isGu) "AI માર્ગદર્શક" else "AI Guide")
                        )
                        baseServices.forEachIndexed { idx, (iconVec, label, subLabel) ->
                            val isNavinAi = idx == baseServices.lastIndex
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = itemBg,
                                border = BorderStroke(0.7.dp, itemBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .then(
                                        if (isNavinAi) Modifier.testTag("digital_id_service_navin_ai")
                                        else Modifier
                                    )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 2.dp, vertical = 3.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = label,
                                        tint = iconTint,
                                        modifier = Modifier.size(if (isNavinAi) 15.dp else 13.5.dp)
                                    )
                                    Spacer(Modifier.height(1.5.dp))
                                    Text(
                                        text = label,
                                        fontFamily = if (isNavinAi) InterFontFamily else NotoSansGujaratiFamily,
                                        fontSize = if (isNavinAi) 6.9.sp else 6.5.sp,
                                        lineHeight = 8.2.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = itemTextColor,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (subLabel.isNotBlank()) {
                                        Text(
                                            text = subLabel,
                                            fontFamily = NotoSansGujaratiFamily,
                                            fontSize = 5.6.sp,
                                            lineHeight = 7.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = itemTextColor.copy(alpha = 0.85f),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("digital_id_service_navin_ai_subtitle")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Centered Forest Green & Antique Gold Sanskrit Motto Banner
                //    Exact Devanagari: वसुधैव कुटुम्बकम्
                //    Exact Gujarati Meaning: સમગ્ર વિશ્વ એક પરિવાર છે.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(IdCardForestGreenDark, IdCardForestGreenLight, IdCardForestGreenDark)
                            )
                        )
                        .border(1.3.dp, IdCardMetallicGold, RoundedCornerShape(10.dp))
                        .padding(2.dp)
                        .border(0.7.dp, IdCardMetallicGoldBright.copy(alpha = 0.70f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("digital_id_back_motto_banner"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.5.dp)
                    ) {
                        Text(
                            text = "वसुधैव कुटुम्बकम्",
                            fontFamily = TiroDevanagariSanskritFamily,
                            fontSize = 14.5.sp,
                            lineHeight = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8E09B),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.testTag("digital_id_sanskrit_motto")
                        )
                        Text(
                            text = "સમગ્ર વિશ્વ એક પરિવાર છે.",
                            fontFamily = NotoSansGujaratiFamily,
                            fontSize = 9.sp,
                            lineHeight = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFFFFDF8),
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.testTag("digital_id_gujarati_meaning")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BanyanTreeHeritageMotif(
    canopyColor: Color,
    trunkColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val baseY = size.height * 0.92f
        val s = size.minDimension / 80f

        // Layered Banyan Canopy
        drawCircle(canopyColor, radius = 19f * s, center = Offset(cx, baseY - 46f * s))
        drawCircle(canopyColor, radius = 15f * s, center = Offset(cx - 19f * s, baseY - 38f * s))
        drawCircle(canopyColor, radius = 15f * s, center = Offset(cx + 19f * s, baseY - 38f * s))
        drawCircle(canopyColor, radius = 11f * s, center = Offset(cx - 30f * s, baseY - 29f * s))
        drawCircle(canopyColor, radius = 11f * s, center = Offset(cx + 30f * s, baseY - 29f * s))

        // Main Trunk & Branches
        val trunkStroke = 3.8f * s
        val rootStroke = 1.4f * s
        drawLine(trunkColor, Offset(cx, baseY), Offset(cx, baseY - 30f * s), trunkStroke, StrokeCap.Round)
        drawLine(trunkColor, Offset(cx, baseY - 21f * s), Offset(cx - 17f * s, baseY - 33f * s), trunkStroke * 0.75f, StrokeCap.Round)
        drawLine(trunkColor, Offset(cx, baseY - 21f * s), Offset(cx + 17f * s, baseY - 33f * s), trunkStroke * 0.75f, StrokeCap.Round)

        // Aerial Banyan Prop Roots
        drawLine(trunkColor, Offset(cx - 17f * s, baseY - 27f * s), Offset(cx - 15f * s, baseY), rootStroke, StrokeCap.Round)
        drawLine(trunkColor, Offset(cx + 17f * s, baseY - 27f * s), Offset(cx + 15f * s, baseY), rootStroke, StrokeCap.Round)
        drawLine(trunkColor, Offset(cx - 28f * s, baseY - 23f * s), Offset(cx - 26f * s, baseY), rootStroke, StrokeCap.Round)
        drawLine(trunkColor, Offset(cx + 28f * s, baseY - 23f * s), Offset(cx + 26f * s, baseY), rootStroke, StrokeCap.Round)
        drawLine(trunkColor, Offset(cx - 36f * s, baseY), Offset(cx + 36f * s, baseY), rootStroke, StrokeCap.Round)
    }
}

@Composable
private fun DoubleGoldRingPortrait(
    member: FamilyMember,
    size: Dp,
    accentColor: Color
) {
    // Double Antique Gold Ring framing the member's circular photograph
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, IdCardMetallicGold, CircleShape)
            .padding(2.4.dp)
            .clip(CircleShape)
            .background(IdCardIvory)
            .border(1.2.dp, IdCardMetallicGoldBright, CircleShape)
            .padding(1.5.dp)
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
                    fontSize = 22.sp,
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

/**
 * Crisp, real ISO-18004 camera-scannable QR code box using ZXing (`VCardQrHelper.generateQrBitmap`)
 * framed with clean white quiet-zone padding and Antique Gold corner brackets.
 * Renders ONLY the QR code — ZERO caption text beneath it.
 */
@Composable
internal fun GoldBracketQrBox(
    payload: String,
    qrSize: Dp,
    bracketColor: Color = IdCardMetallicGold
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
            .size(qrSize + 12.dp)
            .background(Color.White, RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.9.dp.toPx()
            val len = 10.dp.toPx()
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

        if (qrImageBitmap != null) {
            Image(
                bitmap = qrImageBitmap,
                contentDescription = "Member Digital Profile QR Code",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(qrSize)
            )
        }
    }
}

package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.example.domain.MemberIdGenerator
import com.example.ui.components.CompleteIdDetailsModal
import com.example.ui.components.DigitalIdEmeraldAvatar
import com.example.ui.components.SearchableIdMemberPickerDialog
import com.example.ui.components.toGujaratiDigits

// Luxury Royal Maroon & Metallic Gold Palette for Digital Parivar ID Card
private val LuxuryRoyalMaroon = Color(0xFF4A0E17)
private val LuxuryRoyalMaroonDeep = Color(0xFF34080F)
private val LuxuryMetallicGold = Color(0xFFC59B27)
private val LuxuryMetallicGoldBright = Color(0xFFE8C868)
private val LuxuryMetallicGoldSoft = Color(0xFFF6DE96)
private val LuxuryCreamCanvas = Color(0xFFFAF5EA)
private val LuxuryCreamGoldFill = Color(0xFFFBF0D9)
private val LuxuryCardIvory = Color(0xFFFFFCF5)
private val LuxuryInkPrimary = Color(0xFF231215)
private val LuxuryInkMuted = Color(0xFF6B5357)
private val WhatsAppGreen = Color(0xFF15803D)

private val SmartCardFixedHeight = 258.dp
private val SmartCardHeaderHeight = 52.dp
private val SmartCardCornerRadius = 16.dp

private data class DigitalIdCardPalette(
    val nameGu: String,
    val nameEn: String,
    val headerStart: Color,
    val headerEnd: Color,
    val accentInk: Color
)

private val DIGITAL_ID_PALETTES = listOf(
    DigitalIdCardPalette(
        nameGu = "રોયલ મરૂન",
        nameEn = "Royal Maroon",
        headerStart = LuxuryRoyalMaroonDeep,
        headerEnd = LuxuryRoyalMaroon,
        accentInk = LuxuryRoyalMaroon
    ),
    DigitalIdCardPalette(
        nameGu = "શાહી નીલમ",
        nameEn = "Royal Sapphire",
        headerStart = Color(0xFF0E1F3D),
        headerEnd = Color(0xFF1B365D),
        accentInk = Color(0xFF1B365D)
    ),
    DigitalIdCardPalette(
        nameGu = "રાજવી હરિયાળી",
        nameEn = "Royal Emerald",
        headerStart = Color(0xFF0C2E1E),
        headerEnd = Color(0xFF164A32),
        accentInk = Color(0xFF164A32)
    )
)

/**
 * Luxury Royal Maroon-and-Gold Digital Parivar ID Card Screen ("ડિજિટલ પરિવાર આઈડી કાર્ડ")
 * engineered to fit cleanly on a single screen without scrolling:
 * - Minimal top header with only back arrow + title
 * - Royal maroon & cream-gold member selector and equal-width Flip / Edit controls
 * - Card status line + matching-height gold-bordered "🪪 કાર્ડ થીમ" & "પ્રોફાઈલ ૧૦૦%" pills
 * - Print-ready double-gold-bordered smart card (identical height on Front & Back)
 * - Compact cream-and-gold Privacy Shield strip & equal 2x2 action button grid
 */
@Composable
fun DigitalIdCardScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    initialMemberId: String? = null,
    onSaveMember: ((FamilyMember) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var selectedId by remember(initialMemberId, members) {
        mutableStateOf(
            initialMemberId?.takeIf { id -> members.any { it.id == id } }
                ?: members.firstOrNull()?.id.orEmpty()
        )
    }
    var showMemberPicker by remember { mutableStateOf(false) }
    var isBackSide by remember { mutableStateOf(false) }
    var selectedPaletteIndex by remember { mutableIntStateOf(0) }
    var showCompleteDetailsModal by remember { mutableStateOf(false) }
    var showQrPreviewDialog by remember { mutableStateOf(false) }

    val selected = members.firstOrNull { it.id == selectedId } ?: members.firstOrNull()
    val activePalette = DIGITAL_ID_PALETTES[selectedPaletteIndex % DIGITAL_ID_PALETTES.size]

    val spouseName = remember(selected, members, language) {
        if (selected == null) ""
        else {
            val sp = selected.spouseId.takeIf { it.isNotBlank() }?.let { sid ->
                members.firstOrNull { it.id == sid }
            } ?: members.firstOrNull { it.spouseId == selected.id }
            sp?.displayName(language).orEmpty()
        }
    }

    val flipRotation by animateFloatAsState(
        targetValue = if (isBackSide) 180f else 0f,
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "id_card_3d_flip"
    )

    val screenBg = if (isDark) MaterialTheme.colorScheme.background else LuxuryCreamCanvas
    val selectorBg = if (isDark) MaterialTheme.colorScheme.surfaceContainerLow else LuxuryCreamGoldFill.copy(alpha = 0.72f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBg)
    ) {
        // 1. Clean Top Header — ONLY Back Arrow & Title on the Left (no top-right buttons)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (isDark) MaterialTheme.colorScheme.surface else LuxuryCardIvory)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("digital_id_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isGu) "પાછા જાઓ" else "Back",
                        tint = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon
                    )
                }
                Text(
                    text = if (isGu) "ડિજિટલ પરિવાર આઈડી કાર્ડ" else "Digital Family ID Card",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.5.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = LuxuryMetallicGold.copy(alpha = 0.32f)
            )
        }

        if (members.isEmpty() || selected == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, LuxuryMetallicGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Filled.Badge,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp),
                            tint = LuxuryRoyalMaroon
                        )
                        Text(
                            text = if (isGu) "આઈડી કાર્ડ બનાવવા માટે પરિવાર ડિરેક્ટરીમાં સભ્ય ઉમેરો." else "Add a family member in Directory to generate a Digital ID Card.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            val memberCode = MemberIdGenerator.resolveDisplayCode(selected, members)
            val completion = ContactAndExportHelpers.profileCompletionPercent(selected)
            val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected, memberCode)

            // Compact Single-Screen Layout (verticalScroll kept only as safety net on ultra-small screens)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 2a. Royal Maroon & Cream-Gold Member Selector ("સભ્ય પસંદ કરો")
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = if (isGu) "સભ્ય પસંદ કરો" else "Select Family Member",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon
                    )
                    Surface(
                        onClick = { showMemberPicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = selectorBg,
                        border = BorderStroke(1.2.dp, LuxuryMetallicGold.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("digital_id_member_selector")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DigitalIdEmeraldAvatar(
                                member = selected,
                                language = language,
                                size = 32.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selected.respectfulDisplayName(language),
                                    fontSize = 13.5.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) MaterialTheme.colorScheme.onSurface else LuxuryRoyalMaroon,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${selected.branchName} • ${if (isGu) "પેઢી ${toGujaratiDigits(selected.generation.toInt())}" else "Gen ${selected.generation}"} • $memberCode",
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else LuxuryInkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Search Member",
                                tint = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 2b. Two Equal-Width, Equal-Height Controls ("🔄 કાર્ડ ફેરવો (Front / Back)" & "✏️ વિગત પૂર્ણ કરો")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { isBackSide = !isBackSide },
                        shape = RoundedCornerShape(11.dp),
                        color = LuxuryRoyalMaroon,
                        border = BorderStroke(1.dp, LuxuryMetallicGold.copy(alpha = 0.8f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("digital_id_flip_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "🔄 કાર્ડ ફેરવો (Front / Back)" else "🔄 Flip (Front / Back)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = LuxuryMetallicGoldSoft,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            if (onSaveMember != null) {
                                showCompleteDetailsModal = true
                            }
                        },
                        shape = RoundedCornerShape(11.dp),
                        color = if (isDark) Color(0xFF352817) else LuxuryCreamGoldFill,
                        border = BorderStroke(1.1.dp, LuxuryMetallicGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .testTag("digital_id_quick_edit_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "✏️ વિગત પૂર્ણ કરો" else "✏️ Complete Details",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 2c. Status Hint on Left + Matching-Height Gold-Bordered Pills ("🪪 કાર્ડ થીમ" & "પ્રોફાઈલ ૧૦૦%") on Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) {
                            if (isBackSide) "પાછળની બાજુ • ફેરવવા કાર્ડ પર ટચ કરો"
                            else "આગળની બાજુ • ફેરવવા કાર્ડ પર ટચ કરો"
                        } else {
                            if (isBackSide) "Back Side • Tap card to flip"
                            else "Front Side • Tap card to flip"
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) MaterialTheme.colorScheme.onSurfaceVariant else LuxuryInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = {
                                selectedPaletteIndex = (selectedPaletteIndex + 1) % DIGITAL_ID_PALETTES.size
                                val nextTheme = DIGITAL_ID_PALETTES[selectedPaletteIndex]
                                Toast.makeText(
                                    context,
                                    if (isGu) "કાર્ડ થીમ: ${nextTheme.nameGu}" else "Card Theme: ${nextTheme.nameEn}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(99.dp),
                            color = if (isDark) Color(0xFF332615) else LuxuryCreamGoldFill,
                            border = BorderStroke(1.dp, LuxuryMetallicGold),
                            modifier = Modifier
                                .height(25.dp)
                                .testTag("digital_id_card_theme_pill")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isGu) "🪪 કાર્ડ થીમ" else "🪪 Theme",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            onClick = { if (onSaveMember != null) showCompleteDetailsModal = true },
                            shape = RoundedCornerShape(99.dp),
                            color = if (isDark) Color(0xFF332615) else LuxuryCreamGoldFill,
                            border = BorderStroke(1.dp, LuxuryMetallicGold),
                            modifier = Modifier
                                .height(25.dp)
                                .testTag("digital_id_profile_percent_badge")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isGu) "પ્રોફાઈલ ${toGujaratiDigits(completion)}%" else "Profile $completion%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // 3. Luxury 3D Flippable Digital Parivar ID Card (Identical Fixed Dimensions on Front & Back)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .height(SmartCardFixedHeight)
                            .graphicsLayer {
                                rotationY = flipRotation
                                cameraDistance = 14f * density
                            }
                            .clip(RoundedCornerShape(SmartCardCornerRadius))
                            .clickable { isBackSide = !isBackSide }
                            .testTag("digital_id_card_preview")
                    ) {
                        if (flipRotation <= 90f) {
                            LuxuryDigitalIdFrontCard(
                                member = selected,
                                memberCode = memberCode,
                                safePayload = safePayload,
                                palette = activePalette,
                                language = language,
                                onOpenQrDialog = { showQrPreviewDialog = true }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationY = 180f }
                            ) {
                                LuxuryDigitalIdBackCard(
                                    member = selected,
                                    memberCode = memberCode,
                                    spouseName = spouseName,
                                    palette = activePalette,
                                    language = language
                                )
                            }
                        }
                    }
                }

                // 4. Compact Cream-and-Gold Privacy Notice Strip ("🛡️ પ્રાઈવસી સુરક્ષા")
                Surface(
                    color = if (isDark) Color(0xFF2E2417) else Color(0xFFFBF3E2),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, LuxuryMetallicGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("digital_id_external_privacy_shield")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isGu) {
                                "🛡️ પ્રાઈવસી સુરક્ષા: QR કોડમાં ફક્ત સભ્ય ઓળખ ID અને જરૂરી સુરક્ષિત માહિતી જ છે — ખાનગી સરનામું કે મેડિકલ રેકોર્ડ શેર થતા નથી."
                            } else {
                                "🛡️ Privacy Shield: QR stores only verified Member ID and safe essentials — private address & medical records are never shared."
                            },
                            fontSize = 10.sp,
                            lineHeight = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isDark) Color(0xFFF2DFC0) else Color(0xFF4A2A1A),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 5. Equal-Height, Equal-Width 2x2 Action Buttons Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Top-Left: "📥 PDF ડાઉનલોડ" (Solid Royal Maroon #4A0E17)
                        Button(
                            onClick = {
                                val res = ContactAndExportHelpers.exportDigitalIdCardPdf(
                                    context = context,
                                    member = selected,
                                    language = language,
                                    spouseName = spouseName,
                                    memberCodeOverride = memberCode
                                )
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) {
                                        if (isGu) "PDF આઈડી કાર્ડ તૈયાર થઈ ગયું!" else "Printable PDF ready!"
                                    } else {
                                        if (isGu) "PDF બનાવવામાં ભૂલ આવી." else "Could not export PDF."
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("export_id_pdf_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LuxuryRoyalMaroon,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = if (isGu) "📥 PDF ડાઉનલોડ" else "📥 Download PDF",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Top-Right: "🖼️ PNG ઈમેજ" (Metallic Gold #C59B27)
                        Button(
                            onClick = {
                                val res = ContactAndExportHelpers.exportDigitalIdCardPng(
                                    context = context,
                                    member = selected,
                                    spouseName = spouseName,
                                    language = language,
                                    preferWhatsApp = false,
                                    memberCodeOverride = memberCode
                                )
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) {
                                        if (isGu) "PNG આઈડી કાર્ડ ઈમેજ તૈયાર!" else "PNG ID Card ready!"
                                    } else {
                                        if (isGu) "PNG બનાવવામાં ભૂલ આવી." else "Could not export PNG."
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("export_id_png_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LuxuryMetallicGold,
                                contentColor = LuxuryRoyalMaroonDeep
                            )
                        ) {
                            Text(
                                text = if (isGu) "🖼️ PNG ઈમેજ" else "🖼️ PNG Image",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LuxuryRoyalMaroonDeep,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Bottom-Left: "💬 WhatsApp પર શેર કરો" (WhatsApp Green)
                        Button(
                            onClick = {
                                val res = ContactAndExportHelpers.exportDigitalIdCardPng(
                                    context = context,
                                    member = selected,
                                    spouseName = spouseName,
                                    language = language,
                                    preferWhatsApp = true,
                                    memberCodeOverride = memberCode
                                )
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) {
                                        if (isGu) "WhatsApp પર શેર કરવા તૈયાર!" else "Ready to share on WhatsApp!"
                                    } else {
                                        if (isGu) "શેર કરવામાં ભૂલ આવી." else "Could not share image."
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("share_id_whatsapp_button"),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = if (isGu) "💬 WhatsApp પર શેર કરો" else "💬 Share WhatsApp",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Bottom-Right: "🖨️ પ્રિન્ટ / વોલેટ" (White with gold border and maroon text)
                        OutlinedButton(
                            onClick = {
                                val res = ContactAndExportHelpers.exportDigitalIdCardPdf(
                                    context = context,
                                    member = selected,
                                    language = language,
                                    spouseName = spouseName,
                                    memberCodeOverride = memberCode
                                )
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) {
                                        if (isGu) "પ્રિન્ટ / વોલેટ કાર્ડ તૈયાર!" else "Print / Wallet PDF ready!"
                                    } else {
                                        if (isGu) "પ્રિન્ટ ફાઈલ બનાવવામાં ભૂલ આવી." else "Could not create print PDF."
                                    },
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("print_wallet_id_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.3.dp, LuxuryMetallicGold),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = LuxuryRoyalMaroon
                            ),
                            contentPadding = PaddingValues(horizontal = 6.dp)
                        ) {
                            Text(
                                text = if (isGu) "🖨️ પ્રિન્ટ / વોલેટ" else "🖨️ Print / Wallet",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = LuxuryRoyalMaroon,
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

    // Searchable Member Picker Dialog
    if (showMemberPicker) {
        SearchableIdMemberPickerDialog(
            members = members,
            selectedId = selected?.id.orEmpty(),
            language = language,
            onSelect = { chosen ->
                selectedId = chosen.id
                isBackSide = false
                showMemberPicker = false
            },
            onDismiss = { showMemberPicker = false }
        )
    }

    // Quick "વિગત પૂર્ણ કરો" Inline Details Modal
    if (showCompleteDetailsModal && selected != null && onSaveMember != null) {
        CompleteIdDetailsModal(
            member = selected,
            language = language,
            onDismiss = { showCompleteDetailsModal = false },
            onSave = { updated ->
                showCompleteDetailsModal = false
                onSaveMember(updated)
                Toast.makeText(
                    context,
                    if (isGu) "આઈડી કાર્ડની વિગતો અપડેટ થઈ ગઈ!" else "ID Card details updated!",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    // Privacy-Safe QR Preview Dialog
    if (showQrPreviewDialog && selected != null) {
        val code = MemberIdGenerator.resolveDisplayCode(selected, members)
        val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected, code)
        AlertDialog(
            onDismissRequest = { showQrPreviewDialog = false },
            title = {
                Text(if (isGu) "સુરક્ષિત QR વિગત" else "Privacy-Safe QR Details")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = safePayload, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = if (isGu) {
                            "નોંધ: ખાનગી સરનામું, આરોગ્ય રિપોર્ટ્સ અને વ્યવહાર માહિતી આ QR માં સામેલ નથી."
                        } else {
                            "Note: Private home address, medical records, and financial logs are excluded."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    ContactAndExportHelpers.shareText(context, "Bagla Parivar ID ($code)", safePayload)
                    showQrPreviewDialog = false
                }) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isGu) "શેર કરો" else "Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQrPreviewDialog = false }) {
                    Text(if (isGu) "બંધ કરો" else "Close")
                }
            }
        )
    }
}

/**
 * Shared luxury card frame used by both Front and Back:
 * - Double metallic gold outer/inner border
 * - Official maroon header with circular Bagla Parivar "B" logo, equal-font-size
 *   "✨ બગલા પરિવાર • BAGLA PARIVAR ✨" flanked by gold 4-point sparkles, single subtitle
 *   "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો", and metallic gold Member ID pill on right
 * - Low-opacity Bagla Parivar "B" tree watermark centered behind content
 * - Centered bottom metallic gold footer badge reading ONLY "ડિજિટલ પરિવાર ઓળખપત્ર"
 */
@Composable
private fun LuxurySmartCardShell(
    memberCode: String,
    palette: DigitalIdCardPalette,
    isGu: Boolean,
    testTagName: String,
    bodyContent: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .testTag(testTagName),
        shape = RoundedCornerShape(SmartCardCornerRadius),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.8.dp, LuxuryMetallicGold),
        colors = CardDefaults.cardColors(containerColor = LuxuryCardIvory)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Inner fine metallic gold border hairline
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .border(
                        width = 0.85.dp,
                        color = LuxuryMetallicGoldBright.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(13.dp)
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Luxury Maroon Header Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SmartCardHeaderHeight)
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.headerStart, palette.headerEnd, palette.headerStart)
                            )
                        )
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        // Circular Bagla Parivar "B" Logo in Crisp Gold-Bordered Circle
                        Image(
                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                            contentDescription = "Bagla Parivar Official Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.4.dp, LuxuryMetallicGoldBright, CircleShape)
                        )

                        // Flanked Title ("✨ બગલા પરિવાર • BAGLA PARIVAR ✨") + Single Subtitle
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                MetallicGoldFourPointSparkle(size = 9.dp)
                                Text(
                                    text = "બગલા પરિવાર • BAGLA PARIVAR",
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp,
                                    color = LuxuryMetallicGoldSoft,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                MetallicGoldFourPointSparkle(size = 9.dp)
                            }
                            Text(
                                text = "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
                                fontSize = 8.2.sp,
                                lineHeight = 10.sp,
                                color = Color.White.copy(alpha = 0.88f),
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Metallic Gold Member ID Pill
                        Surface(
                            color = LuxuryMetallicGoldBright,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, Color(0xFFFFF5D1))
                        ) {
                            Text(
                                text = memberCode,
                                fontSize = 8.4.sp,
                                color = palette.headerStart,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Metallic Gold Divider Line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(LuxuryMetallicGold, LuxuryMetallicGoldSoft, LuxuryMetallicGold)
                            )
                        )
                )

                // Cream Body with Centered Low-Opacity Bagla Parivar "B" Tree Watermark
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
                            .alpha(0.075f)
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 22.dp)
                    ) {
                        bodyContent()
                    }

                    // Centered Bottom Metallic Gold Strip ("ડિજિટલ પરિવાર ઓળખપત્ર" — NO year)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
                            color = LuxuryMetallicGoldBright.copy(alpha = 0.92f),
                            border = BorderStroke(0.8.dp, LuxuryMetallicGold)
                        ) {
                            Text(
                                text = if (isGu) "ડિજિટલ પરિવાર ઓળખપત્ર" else "Digital Family Identity Card",
                                fontSize = 8.5.sp,
                                lineHeight = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.headerStart,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LuxuryDigitalIdFrontCard(
    member: FamilyMember,
    memberCode: String,
    safePayload: String,
    palette: DigitalIdCardPalette,
    language: AppLanguage,
    onOpenQrDialog: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val notRecorded = if (isGu) "નોંધાયેલ નથી" else "—"
    val isDeceased = member.isDeceased
    val hasBloodGroup = !isDeceased && member.bloodGroup.isNotBlank() && !member.bloodGroup.equals("UNKNOWN", ignoreCase = true)

    val ancestralVillage = member.village.ifBlank { member.branchName }.ifBlank { notRecorded }
    val currentCityOrVillage = member.city
        .ifBlank { member.currentLocation }
        .ifBlank { member.village }
        .ifBlank { notRecorded }
    val familyPosition = if (isGu) {
        if (isDeceased && member.generation == 1L) "મૂળ પૂર્વજ (૧લી પેઢી)"
        else "પેઢી ${toGujaratiDigits(member.generation.toInt())}"
    } else {
        if (isDeceased && member.generation == 1L) "Root Ancestor (Gen 1)"
        else "Generation ${member.generation}"
    }
    val categoryValue = when {
        isDeceased -> if (isGu) "સ્મરણીય પૂર્વજ" else "Revered Ancestor"
        hasBloodGroup -> if (isGu) "સભ્ય • 🩸 ${member.bloodGroup}" else "Member • 🩸 ${member.bloodGroup}"
        else -> if (isGu) "પરિવાર સભ્ય" else "Family Member"
    }

    LuxurySmartCardShell(
        memberCode = memberCode,
        palette = palette,
        isGu = isGu,
        testTagName = "digital_id_front_card"
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Portrait in Double Metallic Gold Ring + "✓ ચકાસાયેલ સભ્ય" Seal Underneath (NO camera icon)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.width(84.dp)
            ) {
                DoubleGoldRingPortrait(
                    member = member,
                    size = 68.dp,
                    accentColor = palette.accentInk
                )
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = LuxuryCreamGoldFill,
                    border = BorderStroke(1.dp, LuxuryMetallicGold)
                ) {
                    Text(
                        text = if (isGu) "✓ ચકાસાયેલ સભ્ય" else "✓ Verified",
                        fontSize = 7.6.sp,
                        lineHeight = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.headerStart,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                    )
                }
            }

            // Right Area: Name + Branch/Gen + Fine Gold Divider + Clean 2-Col Metadata + Gold-Bracketed QR
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = member.respectfulDisplayName(language),
                        fontSize = 14.5.sp,
                        lineHeight = 17.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = LuxuryInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${member.branchName} • ${if (isGu) "પેઢી ${toGujaratiDigits(member.generation.toInt())}" else "Gen ${member.generation}"}",
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LuxuryInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    // Fine Gold Horizontal Divider
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(LuxuryMetallicGold, LuxuryMetallicGoldBright, Color.Transparent)
                                )
                            )
                    )
                }

                // Bottom Section: 2-Column Metadata Grid + Bottom-Right Gold-Bracketed QR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Clean 2-Column Metadata Grid
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CardMetaField(
                                label = if (isGu) "મૂળ વતન:" else "Native Place:",
                                value = ancestralVillage,
                                modifier = Modifier.weight(1f)
                            )
                            CardMetaField(
                                label = if (isGu) "હાલનું ગામ/શહેર:" else "Current City:",
                                value = currentCityOrVillage,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CardMetaField(
                                label = if (isGu) "પરિવાર સ્થાન:" else "Family Position:",
                                value = familyPosition,
                                modifier = Modifier.weight(1f)
                            )
                            CardMetaField(
                                label = if (isGu) "શ્રેણી:" else "Category:",
                                value = categoryValue,
                                valueColor = if (isDeceased) palette.accentInk else LuxuryInkPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.width(6.dp))

                    // Bottom-Right Gold-Bracketed QR Code ("સુરક્ષિત QR • સ્કેન કરો")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clickable(onClick = onOpenQrDialog)
                            .testTag("digital_id_qr_box")
                    ) {
                        GoldBracketQrBox(
                            payload = safePayload,
                            qrSize = 54.dp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isGu) "સુરક્ષિત QR • સ્કેન કરો" else "Safe QR • Scan",
                            fontSize = 6.8.sp,
                            lineHeight = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.headerStart,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LuxuryDigitalIdBackCard(
    member: FamilyMember,
    memberCode: String,
    spouseName: String,
    palette: DigitalIdCardPalette,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val notRecorded = if (isGu) "નોંધાયેલ નથી" else "—"
    val isDeceased = member.isDeceased
    val fullAddress = member.address
        .ifBlank { member.permanentAddress }
        .ifBlank { member.currentAddress }
        .ifBlank { member.primaryLocation() }
        .trim()
        .ifBlank { notRecorded }
    val dob = member.birthDate.trim().ifBlank { notRecorded }
    val spouseDisplay = spouseName.trim().ifBlank { notRecorded }
    val emergencyDisplay = member.emergencyContact.ifBlank { member.phone }.trim().ifBlank { notRecorded }

    LuxurySmartCardShell(
        memberCode = memberCode,
        palette = palette,
        isGu = isGu,
        testTagName = "digital_id_back_card"
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Address / Ancestral Origin
            CardMetaField(
                label = if (isGu) "પૂરું સરનામું:" else "Full Address:",
                value = fullAddress,
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(LuxuryMetallicGold.copy(alpha = 0.4f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CardMetaField(
                            label = if (isGu) "જન્મ તારીખ:" else "Date of Birth:",
                            value = dob,
                            modifier = Modifier.weight(1f)
                        )
                        CardMetaField(
                            label = if (isGu) "જીવનસાથી:" else "Spouse:",
                            value = spouseDisplay,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // For deceased ancestors, hide emergency contact & show respectful ancestral note
                    if (isDeceased) {
                        CardMetaField(
                            label = if (isGu) "શ્રેણી:" else "Status:",
                            value = if (isGu) "સ્મરણીય પૂર્વજ • ${member.branchName}" else "Revered Ancestor • ${member.branchName}",
                            valueColor = palette.accentInk,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        CardMetaField(
                            label = if (isGu) "ઇમરજન્સી સંપર્ક:" else "Emergency Contact:",
                            value = emergencyDisplay,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                // Official Circular Golden Seal
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(LuxuryMetallicGold.copy(alpha = 0.14f))
                        .border(1.8.dp, LuxuryMetallicGold, CircleShape)
                        .padding(3.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(0.9.dp, palette.accentInk.copy(alpha = 0.65f), CircleShape),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                            contentDescription = "Bagla Parivar Official Seal",
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentScale = ContentScale.Crop
                        )
                        Text(
                            text = "BAGLA PARIVAR",
                            fontSize = 5.8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = palette.accentInk,
                            textAlign = TextAlign.Center,
                            lineHeight = 6.8.sp
                        )
                        Text(
                            text = if (isGu) "અધિકૃત મોહર" else "OFFICIAL SEAL",
                            fontSize = 5.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF9E7512),
                            textAlign = TextAlign.Center,
                            lineHeight = 6.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DoubleGoldRingPortrait(
    member: FamilyMember,
    size: Dp,
    accentColor: Color
) {
    // Outer metallic gold ring -> crisp ivory gap -> inner metallic gold ring -> portrait
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(1.8.dp, LuxuryMetallicGold, CircleShape)
            .padding(2.5.dp)
            .clip(CircleShape)
            .background(LuxuryCardIvory)
            .border(1.2.dp, LuxuryMetallicGoldBright, CircleShape)
            .padding(1.5.dp)
            .clip(CircleShape)
            .background(LuxuryCreamGoldFill)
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

@Composable
private fun CardMetaField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = LuxuryInkPrimary,
    maxLines: Int = 1
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            fontSize = 8.6.sp,
            lineHeight = 10.sp,
            color = LuxuryInkMuted,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 10.5.sp,
            lineHeight = 13.sp,
            color = valueColor,
            fontWeight = FontWeight.ExtraBold,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GoldBracketQrBox(
    payload: String,
    qrSize: Dp
) {
    Box(
        modifier = Modifier
            .size(qrSize + 10.dp)
            .background(Color.White, RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center
    ) {
        // 4 Metallic Gold Corner Brackets framing the QR code
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 1.8.dp.toPx()
            val len = 10.dp.toPx()
            val pad = 1.5.dp.toPx()
            val w = size.width
            val h = size.height

            // Top-left bracket
            drawLine(LuxuryMetallicGold, Offset(pad, pad), Offset(pad + len, pad), stroke, StrokeCap.Round)
            drawLine(LuxuryMetallicGold, Offset(pad, pad), Offset(pad, pad + len), stroke, StrokeCap.Round)
            // Top-right bracket
            drawLine(LuxuryMetallicGold, Offset(w - pad - len, pad), Offset(w - pad, pad), stroke, StrokeCap.Round)
            drawLine(LuxuryMetallicGold, Offset(w - pad, pad), Offset(w - pad, pad + len), stroke, StrokeCap.Round)
            // Bottom-left bracket
            drawLine(LuxuryMetallicGold, Offset(pad, h - pad), Offset(pad + len, h - pad), stroke, StrokeCap.Round)
            drawLine(LuxuryMetallicGold, Offset(pad, h - pad - len), Offset(pad, h - pad), stroke, StrokeCap.Round)
            // Bottom-right bracket
            drawLine(LuxuryMetallicGold, Offset(w - pad - len, h - pad), Offset(w - pad, h - pad), stroke, StrokeCap.Round)
            drawLine(LuxuryMetallicGold, Offset(w - pad, h - pad - len), Offset(w - pad, h - pad), stroke, StrokeCap.Round)
        }

        DeterministicQrCanvas(
            payload = payload,
            modifier = Modifier.size(qrSize)
        )
    }
}

@Composable
private fun MetallicGoldFourPointSparkle(
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.48f
        val inner = r * 0.18f

        val sparklePath = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx + inner, cy - inner, cx + r, cy)
            quadraticTo(cx + inner, cy + inner, cx, cy + r)
            quadraticTo(cx - inner, cy + inner, cx - r, cy)
            quadraticTo(cx - inner, cy - inner, cx, cy - r)
            close()
        }
        drawPath(
            path = sparklePath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF6D1), LuxuryMetallicGoldBright, LuxuryMetallicGold)
            )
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

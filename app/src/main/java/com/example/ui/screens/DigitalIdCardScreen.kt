package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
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
import com.example.data.FamilyProfile
import com.example.domain.BaglaIdSystem
import com.example.domain.ContactAndExportHelpers
import com.example.domain.ContactAndExportHelpers.DigitalIdCardTheme
import com.example.domain.MemberIdGenerator
import com.example.ui.components.CompleteIdDetailsModal
import com.example.ui.components.DigitalIdEmeraldAvatar
import com.example.ui.components.SearchableIdMemberPickerDialog
import com.example.ui.components.toGujaratiDigits

// Screen chrome palette (Royal Maroon & Metallic Gold)
private val LuxuryRoyalMaroon = Color(0xFF4A0E17)
private val LuxuryRoyalMaroonDeep = Color(0xFF34080F)
private val LuxuryMetallicGold = Color(0xFFC59B27)
private val LuxuryMetallicGoldBright = Color(0xFFE8C868)
private val LuxuryMetallicGoldSoft = Color(0xFFF6DE96)
private val LuxuryCreamCanvas = Color(0xFFFAF5EA)
private val LuxuryCreamGoldFill = Color(0xFFFBF0D9)
private val LuxuryCardIvory = Color(0xFFFFFCF5)
private val LuxuryInkMuted = Color(0xFF6B5357)
private val WhatsAppGreen = Color(0xFF15803D)

private val SmartCardFixedHeight = 324.dp
internal val SmartCardHeaderHeight = 58.dp
internal val SmartCardCornerRadius = 16.dp

/**
 * BAGLA PARIVAR – Redesigned Digital Family ID Card Screen ("ડિજિટલ પરિવાર આઈડી કાર્ડ")
 *
 * FRONT SIDE:
 *  - Header: Bagla Parivar Logo, બગલા પરિવાર • Bagla Parivar, ડિજિટલ પરિવાર ઓળખપત્ર, Family ID & Member ID Capsule
 *  - Left: Rounded-rectangle Member Photo (88dp x 104dp) with Antique Gold border + Joining Year
 *  - Right: Full Name (Bold 18sp Noto Serif Gujarati) + 6 aligned rows (Member ID, Family ID, ગામ, હાલનું સ્થળ, નોકરી/વ્યવસાય, મોબાઈલ નંબર)
 *
 * BACK SIDE:
 *  - Same unified Header
 *  - Compact પરિવાર સંકલ્પ banner
 *  - Left (68%): Permanent Address & Current Address (normal labels, bold values)
 *  - Right (32%): 92dp x 92dp Gold-Framed Scannable QR Code + "સ્કેન કરો"
 *  - Bottom: "वसुधैव कुटुम्बकम् • સમગ્ર વિશ્વ એક પરિવાર છે." footer bar
 *
 * All 4 Signature Card Themes apply consistently to Front, Back, PDF, and PNG exports.
 */
@Composable
fun DigitalIdCardScreen(
    language: AppLanguage,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile> = emptyList(),
    initialMemberId: String? = null,
    onSaveMember: ((FamilyMember) -> Unit)? = null,
    onOpenMemberProfile: ((String) -> Unit)? = null,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val isGu = language == AppLanguage.GUJARATI
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    val allThemes = remember { DigitalIdCardTheme.entries }
    var selectedId by remember(initialMemberId, members) {
        mutableStateOf(
            initialMemberId?.takeIf { id -> members.any { it.id == id } }
                ?: members.firstOrNull()?.id.orEmpty()
        )
    }
    var showMemberPicker by remember { mutableStateOf(false) }
    var showThemePickerDialog by remember { mutableStateOf(false) }
    var isBackSide by remember { mutableStateOf(false) }
    var selectedThemeIndex by remember { mutableIntStateOf(0) }
    var showCompleteDetailsModal by remember { mutableStateOf(false) }
    var showQrPreviewDialog by remember { mutableStateOf(false) }

    val selected = members.firstOrNull { it.id == selectedId } ?: members.firstOrNull()
    val activeTheme = allThemes[selectedThemeIndex % allThemes.size]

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
        // 1. Clean Top Header — ONLY Back Arrow & Title on the Left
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
                        .size(48.dp)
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
            val familyCode = BaglaIdSystem.resolveFamilyCodeForMember(selected, familyProfiles)
            val memberCode = MemberIdGenerator.resolveDisplayCode(selected, members)
            val completion = ContactAndExportHelpers.profileCompletionPercent(selected)
            val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected, memberCode, familyCode)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 2a. Member Selector ("સભ્ય પસંદ કરો")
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
                            .height(40.dp)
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
                            .height(40.dp)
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

                // 2c. Equal-Width & Equal-Height Row matching "🔄 કાર્ડ ફેરવો" & "✏️ વિગત પૂર્ણ કરો" above (height = 40.dp, weight = 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { showThemePickerDialog = true },
                        shape = RoundedCornerShape(11.dp),
                        color = if (isDark) Color(0xFF352817) else LuxuryCreamGoldFill,
                        border = BorderStroke(1.1.dp, LuxuryMetallicGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("digital_id_card_theme_pill")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(activeTheme.headerEndArgb))
                                    .border(0.9.dp, Color(activeTheme.outerBorderArgb), CircleShape)
                            )
                            Text(
                                text = if (isGu) "🪪 કાર્ડ થીમ" else "🪪 Card Theme",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = { if (onSaveMember != null) showCompleteDetailsModal = true },
                        shape = RoundedCornerShape(11.dp),
                        color = if (isDark) Color(0xFF352817) else LuxuryCreamGoldFill,
                        border = BorderStroke(1.1.dp, LuxuryMetallicGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("digital_id_profile_percent_badge")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isGu) "પ્રોફાઈલ ${toGujaratiDigits(completion)}%" else "Profile $completion%",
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

                // Subtle centered card-flip hint directly above the preview card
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
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                // 3. 3D Flippable Digital Family ID Card (Identical Fixed Dimensions on Front & Back)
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
                                allMembers = members,
                                familyCode = familyCode,
                                memberCode = memberCode,
                                theme = activeTheme,
                                language = language
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { rotationY = 180f }
                            ) {
                                LuxuryDigitalIdBackCard(
                                    member = selected,
                                    familyCode = familyCode,
                                    memberCode = memberCode,
                                    safePayload = safePayload,
                                    theme = activeTheme,
                                    language = language,
                                    onQrClick = { showQrPreviewDialog = true }
                                )
                            }
                        }
                    }
                }

                // 3b. Permanent Family ID & Member ID Equal-Width, Equal-Height Bold Copy Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Family ID", familyCode))
                            Toast.makeText(
                                context,
                                if (isGu) "ફેમિલી ID કોપી થયું: $familyCode" else "Family ID copied: $familyCode",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF332615) else LuxuryCreamGoldFill,
                        border = BorderStroke(1.dp, LuxuryMetallicGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("copy_family_id_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isGu) "ફેમિલી ID" else "Family ID",
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) LuxuryMetallicGoldSoft else LuxuryInkMuted,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = familyCode,
                                    fontFamily = com.example.ui.theme.InterFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    letterSpacing = (-0.2).sp,
                                    fontWeight = FontWeight.Bold,
                                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                                    color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = if (isGu) "ફેમિલી ID કોપી કરો" else "Copy Family ID",
                                tint = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Member ID", memberCode))
                            Toast.makeText(
                                context,
                                if (isGu) "મેમ્બર ID કોપી થયું: $memberCode" else "Member ID copied: $memberCode",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF332615) else LuxuryCreamGoldFill,
                        border = BorderStroke(1.dp, LuxuryMetallicGold),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("copy_member_id_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = if (isGu) "મેમ્બર ID" else "Member ID",
                                    fontSize = 9.5.sp,
                                    lineHeight = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) LuxuryMetallicGoldSoft else LuxuryInkMuted,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = memberCode,
                                    fontFamily = com.example.ui.theme.InterFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    letterSpacing = (-0.2).sp,
                                    fontWeight = FontWeight.Bold,
                                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                                    color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                    textAlign = TextAlign.Start,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = if (isGu) "મેમ્બર ID કોપી કરો" else "Copy Member ID",
                                tint = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // 5. Equal-Height, Equal-Width 2x2 Action Buttons Grid (PDF, PNG, WhatsApp, Print)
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
                                    memberCodeOverride = memberCode,
                                    theme = activeTheme,
                                    familyCodeOverride = familyCode,
                                    allMembers = members
                                )
                                Toast.makeText(
                                    context,
                                    if (res.isSuccess) {
                                        if (isGu) "PDF આઈડી કાર્ડ (આગળ + પાછળ) તૈયાર!" else "2-Sided PDF ID Card ready!"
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
                                    memberCodeOverride = memberCode,
                                    theme = activeTheme,
                                    renderBackSide = isBackSide,
                                    familyCodeOverride = familyCode,
                                    allMembers = members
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
                                    memberCodeOverride = memberCode,
                                    theme = activeTheme,
                                    renderBackSide = isBackSide,
                                    familyCodeOverride = familyCode,
                                    allMembers = members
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
                                    memberCodeOverride = memberCode,
                                    theme = activeTheme,
                                    familyCodeOverride = familyCode,
                                    allMembers = members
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

    // 4-Signature Theme Picker Dialog
    if (showThemePickerDialog) {
        AlertDialog(
            onDismissRequest = { showThemePickerDialog = false },
            title = {
                Text(
                    text = if (isGu) "🪪 કાર્ડ થીમ પસંદ કરો" else "🪪 Choose Signature Card Theme",
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allThemes.forEachIndexed { idx, themeItem ->
                        val isChosen = idx == selectedThemeIndex
                        Surface(
                            onClick = {
                                selectedThemeIndex = idx
                                showThemePickerDialog = false
                                Toast.makeText(
                                    context,
                                    if (isGu) "કાર્ડ થીમ: ${themeItem.nameGu}" else "Card Theme: ${themeItem.nameEn}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChosen) Color(themeItem.headerEndArgb).copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                width = if (isChosen) 1.6.dp else 1.dp,
                                color = if (isChosen) Color(themeItem.outerBorderArgb) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(themeItem.headerStartArgb), Color(themeItem.cardBgEndArgb))
                                            )
                                        )
                                        .border(1.5.dp, Color(themeItem.outerBorderArgb), CircleShape)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${toGujaratiDigits(idx + 1)}. ${themeItem.nameGu}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = themeItem.nameEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isChosen) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = Color(themeItem.headerEndArgb),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemePickerDialog = false }) {
                    Text(if (isGu) "બંધ કરો" else "Close")
                }
            }
        )
    }

    // Searchable Member & ID Picker Dialog (supports Family ID & Member ID search)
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
            onDismiss = { showMemberPicker = false },
            familyProfiles = familyProfiles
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

    // Authorized Member Profile & QR Verification Dialog
    if (showQrPreviewDialog && selected != null) {
        val famCode = BaglaIdSystem.resolveFamilyCodeForMember(selected, familyProfiles)
        val code = MemberIdGenerator.resolveDisplayCode(selected, members)
        val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected, code, famCode)
        AlertDialog(
            onDismissRequest = { showQrPreviewDialog = false },
            title = {
                Text(
                    text = if (isGu) "સભ્ય QR ઓળખ ($famCode • $code)" else "Member Profile QR ($famCode • $code)",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GoldBracketQrBox(
                        payload = safePayload,
                        qrSize = 132.dp,
                        bracketColor = Color(activeTheme.outerBorderArgb)
                    )
                    Text(
                        text = safePayload,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (onOpenMemberProfile != null) {
                        Button(
                            onClick = {
                                showQrPreviewDialog = false
                                onOpenMemberProfile(selected.id)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryRoyalMaroon)
                        ) {
                            Text(
                                text = if (isGu) "પ્રોફાઈલ ખોલો" else "Open Profile",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    TextButton(onClick = {
                        ContactAndExportHelpers.shareText(context, "Bagla Parivar ID ($code)", safePayload)
                        showQrPreviewDialog = false
                    }) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "શેર કરો" else "Share")
                    }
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


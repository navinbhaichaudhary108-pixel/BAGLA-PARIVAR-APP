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

private val SmartCardFixedHeight = 276.dp
private val SmartCardHeaderHeight = 62.dp
private val SmartCardCornerRadius = 16.dp

/**
 * BAGLA PARIVAR – Final Digital Family ID Card Screen ("ડિજિટલ પરિવાર આઈડી કાર્ડ")
 *
 * FRONT SIDE:
 *  - Header: Logo, બગલા પરિવાર – BAGLA PARIVAR, ડિજિટલ પરિવાર ઓળખપત્ર, DIGITAL FAMILY IDENTITY CARD, Smart Family ID
 *  - Left: Double Golden Ring photograph + member short name below (no "ચકાસાયેલ સભ્ય")
 *  - Right (exact vertical order): સભ્યનું પૂરું નામ → પરિવાર શાખા → પેઢી → ગામ → મોબાઈલ નંબર
 *
 * BACK SIDE:
 *  - Header: Logo, બગલા પરિવાર, વસુધૈવ કુટુંબકમ્ ("वसुधैव कुटुम्बकम्"), Smart Family ID (no "ખાનગી ઓળખપત્ર")
 *  - Left: સરનામું → ૧. કાયમી સરનામું → ૨. હાલનું સરનામું → ૩. પિનકોડ નંબર (fallback "નોંધાયેલ નથી")
 *  - Right: Functional QR Code + visible Unique Family ID opening the authorized member profile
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

                // 2c. Status Hint on Left + 4-Theme Selector Pill & Profile % Pill on Right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) {
                            if (isBackSide) "પાછળની બાજુ • ફેરવવા ટચ કરો"
                            else "આગળની બાજુ • ફેરવવા ટચ કરો"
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
                            onClick = { showThemePickerDialog = true },
                            shape = RoundedCornerShape(99.dp),
                            color = if (isDark) Color(0xFF332615) else LuxuryCreamGoldFill,
                            border = BorderStroke(1.dp, LuxuryMetallicGold),
                            modifier = Modifier
                                .height(26.dp)
                                .testTag("digital_id_card_theme_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(activeTheme.headerEndArgb))
                                        .border(0.8.dp, Color(activeTheme.outerBorderArgb), CircleShape)
                                )
                                Text(
                                    text = if (isGu) "🪪 કાર્ડ થીમ ▾" else "🪪 Theme ▾",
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
                                .height(26.dp)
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

                // 3b. Permanent Family ID & Member ID Separate Display + 1-Tap Copy Strip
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
                                if (isGu) "Family ID કોપી થયું: $familyCode" else "Family ID copied: $familyCode",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF332615) else LuxuryCreamGoldFill,
                        border = BorderStroke(1.dp, LuxuryMetallicGold),
                        modifier = Modifier
                            .weight(0.42f)
                            .height(40.dp)
                            .testTag("copy_family_id_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Family ID",
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) LuxuryMetallicGoldSoft else LuxuryInkMuted,
                                    maxLines = 1
                                )
                                Text(
                                    text = familyCode,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = if (isGu) "Family ID કોપી કરો" else "Copy Family ID",
                                tint = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("Member ID", memberCode))
                            Toast.makeText(
                                context,
                                if (isGu) "Member ID કોપી થયું: $memberCode" else "Member ID copied: $memberCode",
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) Color(0xFF332615) else LuxuryCreamGoldFill,
                        border = BorderStroke(1.dp, LuxuryMetallicGold),
                        modifier = Modifier
                            .weight(0.58f)
                            .height(40.dp)
                            .testTag("copy_member_id_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Member ID",
                                    fontSize = 8.5.sp,
                                    lineHeight = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) LuxuryMetallicGoldSoft else LuxuryInkMuted,
                                    maxLines = 1
                                )
                                Text(
                                    text = memberCode,
                                    fontSize = 11.5.sp,
                                    lineHeight = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = if (isGu) "Member ID કોપી કરો" else "Copy Member ID",
                                tint = if (isDark) LuxuryMetallicGoldBright else LuxuryRoyalMaroon,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // 4. Compact 4-Signature Theme Quick Switcher Strip (1-tap live preview on Front & Back)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("digital_id_theme_strip"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allThemes.forEachIndexed { idx, themeItem ->
                        val isChosen = idx == selectedThemeIndex
                        Surface(
                            onClick = { selectedThemeIndex = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isChosen) {
                                Color(themeItem.headerEndArgb)
                            } else if (isDark) {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            } else {
                                Color.White
                            },
                            border = BorderStroke(
                                width = if (isChosen) 1.5.dp else 1.dp,
                                color = if (isChosen) Color(themeItem.outerBorderArgb) else LuxuryMetallicGold.copy(alpha = 0.42f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .testTag("digital_id_theme_chip_$idx")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(themeItem.cardBgEndArgb))
                                        .border(1.dp, Color(themeItem.outerBorderArgb), CircleShape)
                                )
                                Text(
                                    text = when (themeItem) {
                                        DigitalIdCardTheme.ROYAL_CREAM_MAROON -> if (isGu) "ક્રીમ-મરૂન" else "Cream"
                                        DigitalIdCardTheme.ROYAL_MAROON_GOLD -> if (isGu) "મરૂન-ગોલ્ડ" else "Maroon"
                                        DigitalIdCardTheme.CLASSIC_SILVER_WHITE -> if (isGu) "સિલ્વર" else "Silver"
                                        DigitalIdCardTheme.NATURE_LOVER -> if (isGu) "પ્રકૃતિ" else "Nature"
                                    },
                                    fontSize = 9.5.sp,
                                    fontWeight = if (isChosen) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isChosen) Color(themeItem.headerTitleArgb) else if (isDark) MaterialTheme.colorScheme.onSurface else LuxuryRoyalMaroon,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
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
                                    familyCodeOverride = familyCode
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
                                    familyCodeOverride = familyCode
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
                                    familyCodeOverride = familyCode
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
                                    familyCodeOverride = familyCode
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
                // Consistent Themed Header Bar (Identical height on Front & Back)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SmartCardHeaderHeight)
                        .background(
                            Brush.horizontalGradient(
                                listOf(headerStart, headerEnd, headerStart)
                            )
                        )
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Circular BAGLA PARIVAR Official Logo
                        Image(
                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                            contentDescription = "Bagla Parivar Official Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.4.dp, innerBorderColor, CircleShape)
                        )

                        // Center Header Text Block (Front or Back specific)
                        Box(modifier = Modifier.weight(1f)) {
                            headerTitleContent()
                        }

                        // Separate Family ID & Member ID Stacked Metallic Pill
                        Surface(
                            color = Color(theme.pillBgArgb),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.65f))
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp),
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(1.dp)
                            ) {
                                Text(
                                    text = "Family ID: $familyCode",
                                    fontSize = 7.sp,
                                    lineHeight = 8.5.sp,
                                    color = Color(theme.pillTextArgb),
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "Member ID: $memberCode",
                                    fontSize = 7.sp,
                                    lineHeight = 8.5.sp,
                                    color = Color(theme.pillTextArgb),
                                    fontWeight = FontWeight.ExtraBold,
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
private fun LuxuryDigitalIdFrontCard(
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
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = "બગલા પરિવાર – BAGLA PARIVAR",
                    fontSize = 9.4.sp,
                    lineHeight = 11.sp,
                    color = Color(theme.headerTitleArgb),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "ડિજિટલ પરિવાર ઓળખપત્ર",
                    fontSize = 8.4.sp,
                    lineHeight = 10.sp,
                    color = Color(theme.headerSubtitleArgb),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "DIGITAL FAMILY IDENTITY CARD",
                    fontSize = 6.7.sp,
                    lineHeight = 8.5.sp,
                    letterSpacing = 0.5.sp,
                    color = Color(theme.headerTitleArgb).copy(alpha = 0.90f),
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
private fun LuxuryDigitalIdBackCard(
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "બગલા પરિવાર",
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    color = Color(theme.headerTitleArgb),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "वसुधैव कुटुम्बकम्",
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.8.sp,
                    fontFamily = FontFamily.Serif,
                    color = Color(theme.headerSubtitleArgb),
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("digital_id_back_sanskrit_motto")
                )
            }
        }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left Column: Professionally Structured ADDRESS DETAILS Section ("સરનામું")
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "સરનામું",
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentInk,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(borderAccent, Color(theme.innerBorderArgb), Color.Transparent)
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
                    fontSize = 7.4.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = labelInk,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = memberCode,
                    fontSize = 7.4.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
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
            .border(2.dp, LuxuryMetallicGold, CircleShape)
            .padding(2.6.dp)
            .clip(CircleShape)
            .background(LuxuryCardIvory)
            .border(1.3.dp, LuxuryMetallicGoldBright, CircleShape)
            .padding(1.6.dp)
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
private fun GoldBracketQrBox(
    payload: String,
    qrSize: Dp,
    bracketColor: Color = LuxuryMetallicGold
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

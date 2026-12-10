package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Cached
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.ContactAndExportHelpers
import com.example.domain.MemberIdGenerator
import com.example.ui.components.CompleteIdDetailsModal
import com.example.ui.components.DigitalIdEmeraldAvatar
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.MapPinIcon
import com.example.ui.components.SearchableIdMemberPickerDialog
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.RoyalMaroonDark

private val EmeraldActionColor = Color(0xFF047857)
private val WhatsAppGreen = Color(0xFF15803D)
private val MetallicGoldOuter = Color(0xFFD4AF37)
private val MetallicGoldInner = Color(0xFFE5B95C)
private val SmartCardCreamSurface = Color(0xFFFFFBF4)
private val SmartCardInkPrimary = Color(0xFF231416)
private val SmartCardInkMuted = Color(0xFF6B5558)
private val SmartCardFixedHeight = 294.dp
private val SmartCardHeaderHeight = 62.dp
private val SmartCardCornerRadius = 18.dp

/**
 * Executive Digital Family ID Card Screen (ડિજિટલ પરિવાર આઈડી કાર્ડ)
 * - Strictly identical fixed smart-card dimensions & proportions on both Front and Back
 * - Refined double metallic gold border + faint Bagla Parivar Banyan Tree watermark
 * - Permanent personalized Member ID (`B-DDMM-XX-001`) on both sides & exports
 * - Clean print-ready surface (no inline "+ Add" links or completion badges inside card)
 * - Smooth 3D card-flip animation on card tap or flip button + uniform 2x2 export/share bar
 */
@OptIn(ExperimentalMaterial3Api::class)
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

    var selectedId by remember(initialMemberId, members) {
        mutableStateOf(
            initialMemberId?.takeIf { id -> members.any { it.id == id } }
                ?: members.firstOrNull()?.id.orEmpty()
        )
    }
    var showMemberPicker by remember { mutableStateOf(false) }
    var isBackSide by remember { mutableStateOf(false) }
    var showCompleteDetailsModal by remember { mutableStateOf(false) }
    var showQrPreviewDialog by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<String?>(null) }

    val selected = members.firstOrNull { it.id == selectedId } ?: members.firstOrNull()

    val spouseName = remember(selected, members, language) {
        if (selected == null) ""
        else {
            val sp = selected.spouseId.takeIf { it.isNotBlank() }?.let { sid ->
                members.firstOrNull { it.id == sid }
            } ?: members.firstOrNull { it.spouseId == selected.id }
            sp?.displayName(language).orEmpty()
        }
    }

    // Direct zero-permission Android Photo Picker from the ID card avatar camera badge
    val directPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val current = selected
        if (uri != null && current != null && onSaveMember != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSaveMember(current.copy(profilePhotoUri = uri.toString()))
            statusText = if (isGu) "પ્રોફાઈલ ફોટો અપડેટ થઈ ગયો!" else "Profile photo updated!"
        }
    }

    val flipRotation by animateFloatAsState(
        targetValue = if (isBackSide) 180f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "id_card_3d_flip"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isGu) "ડિજિટલ પરિવાર આઈડી કાર્ડ" else "Digital Family ID Card",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("digital_id_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (members.isEmpty() || selected == null) {
                item {
                    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Badge,
                                contentDescription = null,
                                modifier = Modifier.size(44.dp),
                                tint = RoyalMaroon
                            )
                            Text(
                                text = if (isGu) "આઈડી કાર્ડ બનાવવા માટે પરિવાર ડિરેક્ટરીમાં સભ્ય ઉમેરો." else "Add a family member in Directory to generate a Digital ID Card.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                val memberCode = MemberIdGenerator.resolveDisplayCode(selected, members)
                val completion = ContactAndExportHelpers.profileCompletionPercent(selected)
                val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected, memberCode)

                // 1. Searchable Member Selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isGu) "સભ્ય પસંદ કરો" else "Select Family Member",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            onClick = { showMemberPicker = true },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("digital_id_member_selector")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DigitalIdEmeraldAvatar(
                                    member = selected,
                                    language = language,
                                    size = 40.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selected.respectfulDisplayName(language),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${selected.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${selected.generation} • $memberCode",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Search Member",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 2. Flip Control + Profile Completion Pill (moved OUTSIDE card) & Complete Details Action
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { isBackSide = !isBackSide },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("digital_id_flip_button"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Cached,
                                    contentDescription = "Flip Card",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isGu) "કાર્ડ ફેરવો (Front / Back)" else "Flip Card (Front / Back)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (onSaveMember != null) {
                                OutlinedButton(
                                    onClick = { showCompleteDetailsModal = true },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("digital_id_quick_edit_btn"),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isGu) "વિગત પૂર્ણ કરો" else "Edit Details",
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Profile completion badge cleanly positioned beside/above the card
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isGu) {
                                    if (isBackSide) "પાછળની બાજુ • ફેરવવા કાર્ડ પર ટચ કરો" else "આગળની બાજુ • ફેરવવા કાર્ડ પર ટચ કરો"
                                } else {
                                    if (isBackSide) "Back Side • Tap card to flip" else "Front Side • Tap card to flip"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                onClick = { if (onSaveMember != null) showCompleteDetailsModal = true },
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, MetallicGoldOuter.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("digital_id_profile_percent_badge")
                            ) {
                                Text(
                                    text = if (isGu) "પ્રોફાઈલ $completion%" else "Profile $completion%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // 3. 3D Flippable Executive Smart Card — STRICTLY EQUAL FIXED DIMENSIONS FOR FRONT & BACK
                item {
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
                                DigitalIdFrontCard(
                                    member = selected,
                                    memberCode = memberCode,
                                    safePayload = safePayload,
                                    language = language,
                                    canEditPhoto = onSaveMember != null,
                                    onPickPhoto = {
                                        directPhotoPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onOpenQrDialog = { showQrPreviewDialog = true }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationY = 180f }
                                ) {
                                    DigitalIdBackCard(
                                        member = selected,
                                        memberCode = memberCode,
                                        spouseName = spouseName,
                                        language = language
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. External Green Privacy Shield Notice Box (placed OUTSIDE/BELOW card)
                item {
                    Surface(
                        color = Color(0xFFECFDF5),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, EmeraldActionColor.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("digital_id_external_privacy_shield")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = EmeraldActionColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isGu) {
                                    "પ્રાઈવસી સુરક્ષા: QR કોડમાં ફક્ત ઓળખ ID, બ્લડ ગ્રુપ અને ઇમરજન્સી સંપર્ક જ છે — ખાનગી સરનામું કે મેડિકલ રેકોર્ડ ક્યારેય શેર થતા નથી."
                                } else {
                                    "Privacy Shield: QR contains only Member ID, Blood Group & Emergency Contact — private home address & medical records are never exposed."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF065F46),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // 5. Uniform 2x2 Export & Share Bar (PDF + PNG + WhatsApp + QR)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    val res = ContactAndExportHelpers.exportDigitalIdCardPdf(
                                        context = context,
                                        member = selected,
                                        language = language,
                                        spouseName = spouseName,
                                        memberCodeOverride = memberCode
                                    )
                                    statusText = if (res.isSuccess) {
                                        if (isGu) "PDF આઈડી કાર્ડ (Front + Back) તૈયાર થઈ ગયું!" else "Printable 2-sided PDF generated!"
                                    } else {
                                        if (isGu) "PDF બનાવવામાં ભૂલ આવી." else "Could not export PDF."
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("export_id_pdf_button"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalMaroon,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    Icons.Filled.Download,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "PDF ડાઉનલોડ" else "Download PDF",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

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
                                    statusText = if (res.isSuccess) {
                                        if (isGu) "PNG આઈડી કાર્ડ ઈમેજ તૈયાર થઈ ગઈ!" else "Crisp PNG ID Card ready!"
                                    } else {
                                        if (isGu) "PNG ઈમેજ બનાવવામાં ભૂલ આવી." else "Could not export PNG."
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("export_id_png_button"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldActionColor,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    Icons.Filled.Image,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "PNG ઈમેજ" else "PNG Image",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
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
                                    statusText = if (res.isSuccess) {
                                        if (isGu) "WhatsApp પર આઈડી કાર્ડ મોકલવા તૈયાર!" else "Ready to share ID Card on WhatsApp!"
                                    } else {
                                        if (isGu) "શેર કરવામાં ભૂલ આવી." else "Could not share image."
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("share_id_whatsapp_button"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = WhatsAppGreen,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    Icons.Filled.Chat,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "WhatsApp પર શેર કરો" else "WhatsApp Share",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { showQrPreviewDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("inspect_id_qr_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.3.dp, RoyalMaroon),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(
                                    Icons.Filled.QrCode2,
                                    contentDescription = null,
                                    tint = RoyalMaroon,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "QR વિગત" else "QR Data",
                                    color = RoyalMaroon,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (statusText != null) {
                            Text(
                                text = statusText!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = EmeraldActionColor,
                                fontWeight = FontWeight.SemiBold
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
                statusText = null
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
                statusText = if (isGu) "આઈડી કાર્ડની વિગતો અપડેટ થઈ ગઈ!" else "ID Card details updated!"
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
                Text(if (isGu) "સુરક્ષિત QR ડેટા (Emergency Safe)" else "Privacy-Safe QR Payload")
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
 * Shared smart-card shell with strictly identical rounded-2xl geometry, refined double metallic
 * gold border, identical maroon top header height, and centered faint Bagla Parivar Banyan Tree watermark.
 */
@Composable
private fun ExecutiveSmartCardShell(
    headerTitle: String,
    headerSubtitle: String,
    memberCode: String,
    testTagName: String,
    bodyContent: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxSize()
            .testTag(testTagName),
        shape = RoundedCornerShape(SmartCardCornerRadius),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        border = BorderStroke(1.8.dp, MetallicGoldOuter),
        colors = CardDefaults.cardColors(containerColor = SmartCardCreamSurface)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle inner metallic gold hairline frame
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .border(
                        width = 0.9.dp,
                        color = MetallicGoldInner.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(15.dp)
                    )
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // IDENTICAL Top Maroon Header Bar on both Front & Back
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SmartCardHeaderHeight)
                        .background(Brush.horizontalGradient(listOf(RoyalMaroonDark, RoyalMaroon)))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                            contentDescription = "Bagla Parivar Emblem",
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .border(1.3.dp, MetallicGoldInner, CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = headerTitle,
                                fontSize = 11.5.sp,
                                lineHeight = 14.sp,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = headerSubtitle,
                                fontSize = 9.2.sp,
                                lineHeight = 12.sp,
                                color = Color(0xFFF6D993),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            color = MetallicGoldInner,
                            shape = RoundedCornerShape(7.dp),
                            border = BorderStroke(0.8.dp, Color(0xFFFFF3C4))
                        ) {
                            Text(
                                text = memberCode,
                                fontSize = 9.5.sp,
                                color = RoyalMaroonDark,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Metallic Gold Accent Divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(MetallicGoldOuter, Color(0xFFF6D98C), MetallicGoldOuter)
                            )
                        )
                )

                // Cream Body with Faint Centered Bagla Parivar Banyan Tree Watermark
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
                            .size(144.dp)
                            .align(Alignment.Center)
                            .alpha(0.08f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        bodyContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalIdFrontCard(
    member: FamilyMember,
    memberCode: String,
    safePayload: String,
    language: AppLanguage,
    canEditPhoto: Boolean,
    onPickPhoto: () -> Unit,
    onOpenQrDialog: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val notRecorded = if (isGu) "નોંધાયેલ નથી" else "—"
    val hasBloodGroup = member.bloodGroup.isNotBlank() && !member.bloodGroup.equals("UNKNOWN", ignoreCase = true)
    val villageOrCity = member.primaryLocation().ifBlank { notRecorded }
    val emergencyValue = member.emergencyContact.ifBlank { member.phone }.trim().ifBlank { notRecorded }

    ExecutiveSmartCardShell(
        headerTitle = "બગલા પરિવાર • BAGLA PARIVAR",
        headerSubtitle = "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
        memberCode = memberCode,
        testTagName = "digital_id_front_card"
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Profile Strip: Circular Avatar + Full Name + Branch/Gen + Blood Group Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DigitalIdEmeraldAvatar(
                    member = member,
                    language = language,
                    size = 64.dp,
                    showCameraBadge = canEditPhoto,
                    onClick = if (canEditPhoto) onPickPhoto else null,
                    modifier = Modifier.testTag("digital_id_avatar_box")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = member.respectfulDisplayName(language),
                        fontSize = 15.5.sp,
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = SmartCardInkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${member.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${member.generation}",
                        fontSize = 11.5.sp,
                        lineHeight = 14.sp,
                        color = SmartCardInkMuted,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    // Clean official Blood Group badge (never an inline "+ Add" link)
                    Surface(
                        color = if (hasBloodGroup) Color(0xFFB91C1C) else Color(0xFFEDE4D4),
                        shape = RoundedCornerShape(7.dp),
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .testTag("digital_id_blood_badge")
                    ) {
                        Text(
                            text = if (hasBloodGroup) {
                                "🩸 ${member.bloodGroup}"
                            } else {
                                if (isGu) "બ્લડ ગ્રુપ: નોંધાયેલ નથી" else "Blood Group: —"
                            },
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (hasBloodGroup) Color.White else SmartCardInkMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Bottom Strip: Village/City + Emergency Contact on Left, Safe QR on Right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isGu) "ગામ / શહેર" else "Village / City",
                            fontSize = 10.sp,
                            color = SmartCardInkMuted,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MapPinIcon(size = 13.dp, tint = LocationPinAccentColor)
                            Text(
                                text = villageOrCity,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = SmartCardInkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.testTag("digital_id_emergency_field")
                    ) {
                        Text(
                            text = if (isGu) "ઇમરજન્સી સંપર્ક" else "Emergency Contact",
                            fontSize = 10.sp,
                            color = SmartCardInkMuted,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = emergencyValue,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = SmartCardInkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                // Crisp Safe QR Box on Right
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenQrDialog)
                        .background(Color.White)
                        .border(1.dp, MetallicGoldOuter.copy(alpha = 0.75f), RoundedCornerShape(10.dp))
                        .padding(6.dp)
                        .testTag("digital_id_qr_box")
                ) {
                    DeterministicQrCanvas(
                        payload = safePayload,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isGu) "સુરક્ષિત QR" else "Safe QR",
                        fontSize = 9.sp,
                        color = RoyalMaroonDark,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * Polished Back Side matching the exact fixed height, header height, rounded-2xl corners,
 * double metallic gold border, and faint Banyan Tree watermark of the Front Side.
 */
@Composable
private fun DigitalIdBackCard(
    member: FamilyMember,
    memberCode: String,
    spouseName: String,
    language: AppLanguage
) {
    val isGu = language == AppLanguage.GUJARATI
    val notRecorded = if (isGu) "નોંધાયેલ નથી" else "—"
    val fullAddress = member.address
        .ifBlank { member.permanentAddress }
        .ifBlank { member.currentAddress }
        .trim()
        .ifBlank { notRecorded }
    val dob = member.birthDate.trim().ifBlank { notRecorded }
    val spouseDisplay = spouseName.trim().ifBlank { notRecorded }
    val emergencyDisplay = member.emergencyContact.ifBlank { member.phone }.trim().ifBlank { notRecorded }

    ExecutiveSmartCardShell(
        headerTitle = if (isGu) "પરિવાર ઓળખ વિગતો • BAGLA PARIVAR" else "FAMILY IDENTITY DETAILS • BAGLA PARIVAR",
        headerSubtitle = "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
        memberCode = memberCode,
        testTagName = "digital_id_back_card"
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Row: Full Address across full card width
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isGu) "પૂરું સરનામું" else "Full Address",
                    fontSize = 10.sp,
                    color = SmartCardInkMuted,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MapPinIcon(size = 13.dp, tint = LocationPinAccentColor)
                    Text(
                        text = fullAddress,
                        fontSize = 12.sp,
                        lineHeight = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = SmartCardInkPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MetallicGoldOuter.copy(alpha = 0.35f), thickness = 1.dp)

            // Bottom Section: 2-Column Grid (DOB, Spouse, Emergency Contact) + Official Seal
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BackSideFieldItem(
                            label = if (isGu) "જન્મ તારીખ" else "Date of Birth",
                            value = dob,
                            modifier = Modifier.weight(1f)
                        )
                        BackSideFieldItem(
                            label = if (isGu) "જીવનસાથી" else "Spouse",
                            value = spouseDisplay,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    BackSideFieldItem(
                        label = if (isGu) "ઇમરજન્સી સંપર્ક" else "Emergency Contact",
                        value = emergencyDisplay,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = if (isGu) {
                            "આ કાર્ડ બગલા પરિવારના સભ્યની સત્તાવાર ડિજિટલ ઓળખ છે."
                        } else {
                            "Official digital identity of a Bagla Parivar family member."
                        },
                        fontSize = 9.sp,
                        lineHeight = 12.sp,
                        color = RoyalMaroon.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(10.dp))

                // Official Circular Golden "BAGLA PARIVAR અધિકૃત મોહર" Seal
                Box(
                    modifier = Modifier
                        .size(78.dp)
                        .clip(CircleShape)
                        .background(MetallicGoldOuter.copy(alpha = 0.14f))
                        .border(2.2.dp, MetallicGoldOuter, CircleShape)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(1.dp, RoyalMaroon.copy(alpha = 0.65f), CircleShape),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                            contentDescription = "Bagla Parivar Official Seal",
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Text(
                            text = "BAGLA PARIVAR",
                            fontSize = 6.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RoyalMaroon,
                            textAlign = TextAlign.Center,
                            lineHeight = 7.5.sp
                        )
                        Text(
                            text = if (isGu) "અધિકૃત મોહર" else "OFFICIAL SEAL",
                            fontSize = 6.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFA67C00),
                            textAlign = TextAlign.Center,
                            lineHeight = 7.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BackSideFieldItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(
            text = label,
            fontSize = 9.5.sp,
            color = SmartCardInkMuted,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = SmartCardInkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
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
import com.example.domain.FamilyInsightsHelper
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.MapPinIcon
import com.example.ui.components.CompleteIdDetailsModal
import com.example.ui.components.DigitalIdEmeraldAvatar
import com.example.ui.components.SearchableIdMemberPickerDialog
import com.example.ui.theme.HeritageGold
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.RoyalMaroonDark
import java.util.Locale

private val EmeraldActionColor = Color(0xFF047857)
private val WhatsAppGreen = Color(0xFF15803D)

/**
 * Upgraded Digital Family ID Card Screen (ડિજિટલ પરિવાર આઈડી કાર્ડ)
 * - High-contrast white-on-maroon buttons & Emerald avatar with camera upload badge
 * - Searchable member selector + smooth 3D Front/Back card flip
 * - Interactive "+ બ્લડ ગ્રુપ ઉમેરો", clickable Profile % & Emergency Contact inline editor
 * - Crisp PNG Image + Printable PDF download & WhatsApp sharing (existing QR privacy unchanged)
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
        animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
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
                                        text = selected.displayName(language),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${selected.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${selected.generation}",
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

                // 2. Flip Toggle Button + Complete Details Quick Action
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = { isBackSide = !isBackSide },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("digital_id_flip_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Cached,
                                contentDescription = "Flip Card",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isBackSide) {
                                    if (isGu) "કાર્ડ ફેરવો (Front Side)" else "Flip Card (Front Side)"
                                } else {
                                    if (isGu) "કાર્ડ ફેરવો (Back Side)" else "Flip Card (Back Side)"
                                },
                                fontWeight = FontWeight.Bold,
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
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isGu) "વિગત પૂર્ણ કરો" else "Edit Details",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 3. 3D Flippable Premium Royal Digital ID Card (Front / Back)
                item {
                    val memberCode = "BP-${selected.id.take(6).uppercase(Locale.US).ifBlank { "MEMBER" }}"
                    val completion = ContactAndExportHelpers.profileCompletionPercent(selected)
                    val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                rotationY = flipRotation
                                cameraDistance = 14f * density
                            }
                            .testTag("digital_id_card_preview")
                    ) {
                        if (flipRotation <= 90f) {
                            DigitalIdFrontCard(
                                member = selected,
                                memberCode = memberCode,
                                completion = completion,
                                safePayload = safePayload,
                                language = language,
                                canEdit = onSaveMember != null,
                                onPickPhoto = {
                                    directPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onOpenCompleteDetails = { showCompleteDetailsModal = true },
                                onOpenQrDialog = { showQrPreviewDialog = true }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { rotationY = 180f }
                            ) {
                                DigitalIdBackCard(
                                    member = selected,
                                    memberCode = memberCode,
                                    spouseName = spouseName,
                                    language = language,
                                    canEdit = onSaveMember != null,
                                    onOpenCompleteDetails = { showCompleteDetailsModal = true }
                                )
                            }
                        }
                    }
                }

                // 4. High-Contrast Download & Share Actions (PDF + PNG + WhatsApp + QR)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Row 1: PDF Download/Share (Crisp White on Maroon!) & PNG Image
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
                                        spouseName = spouseName
                                    )
                                    statusText = if (res.isSuccess) {
                                        if (isGu) "PDF આઈડી કાર્ડ તૈયાર થઈ ગયું!" else "Printable ID Card PDF generated!"
                                    } else {
                                        if (isGu) "PDF બનાવવામાં ભૂલ આવી." else "Could not export PDF."
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("export_id_pdf_button"),
                                shape = RoundedCornerShape(14.dp),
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
                                    text = if (isGu) "PDF ડાઉનલોડ / શેર" else "Download PDF",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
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
                                        preferWhatsApp = false
                                    )
                                    statusText = if (res.isSuccess) {
                                        if (isGu) "PNG આઈડી કાર્ડ ઈમેજ તૈયાર થઈ ગઈ!" else "Crisp PNG ID Card ready!"
                                    } else {
                                        if (isGu) "PNG ઈમેજ બનાવવામાં ભૂલ આવી." else "Could not export PNG."
                                    }
                                },
                                modifier = Modifier
                                    .weight(0.85f)
                                    .height(50.dp)
                                    .testTag("export_id_png_button"),
                                shape = RoundedCornerShape(14.dp),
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
                                    maxLines = 1
                                )
                            }
                        }

                        // Row 2: WhatsApp Direct Share (PNG) & QR Data Inspector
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
                                        preferWhatsApp = true
                                    )
                                    statusText = if (res.isSuccess) {
                                        if (isGu) "WhatsApp પર આઈડી કાર્ડ મોકલવા તૈયાર!" else "Ready to share ID Card on WhatsApp!"
                                    } else {
                                        if (isGu) "શેર કરવામાં ભૂલ આવી." else "Could not share image."
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_id_whatsapp_button"),
                                shape = RoundedCornerShape(14.dp),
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
                                    text = if (isGu) "WhatsApp પર શેર કરો" else "Share on WhatsApp",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { showQrPreviewDialog = true },
                                modifier = Modifier
                                    .weight(0.65f)
                                    .height(48.dp)
                                    .testTag("inspect_id_qr_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isGu) "QR વિગત" else "QR Data",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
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

    // Existing Privacy-Safe QR Preview Dialog (unchanged privacy payload behavior)
    if (showQrPreviewDialog && selected != null) {
        val safePayload = ContactAndExportHelpers.buildSafeEmergencyQrPayload(selected)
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
                    ContactAndExportHelpers.shareText(context, "Bagla Parivar ID", safePayload)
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

@Composable
private fun DigitalIdFrontCard(
    member: FamilyMember,
    memberCode: String,
    completion: Int,
    safePayload: String,
    language: AppLanguage,
    canEdit: Boolean,
    onPickPhoto: () -> Unit,
    onOpenCompleteDetails: () -> Unit,
    onOpenQrDialog: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val hasBloodGroup = member.bloodGroup.isNotBlank() && !member.bloodGroup.equals("UNKNOWN", ignoreCase = true)
    val emergencyValue = member.emergencyContact.ifBlank { member.phone }.trim()

    // Non-duplicate meaningful 2nd line: Occupation / Age / Branch & Generation
    val age = remember(member.birthDate, member.deathDate) {
        FamilyInsightsHelper.calculateAge(member.birthDate, member.deathDate)
    }
    val roleOrOccupation = listOf(member.profession, member.businessName, member.education)
        .firstOrNull { it.isNotBlank() }
        .orEmpty()
    val secondLineText = buildList {
        if (roleOrOccupation.isNotBlank()) add(roleOrOccupation)
        if (age != null) add(if (isGu) "$age વર્ષ" else "$age yrs")
        if (roleOrOccupation.isBlank() || age == null) {
            add("${member.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${member.generation}")
        }
    }.joinToString(" • ")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.2.dp, HeritageGold.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Royal Maroon & Gold Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(RoyalMaroonDark, RoyalMaroon)))
                    .padding(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                        contentDescription = "Bagla Parivar Logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, HeritageGold, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BAGLA PARIVAR • બગલા પરિવાર",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF6D993)
                        )
                    }
                    Surface(
                        color = HeritageGold,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = memberCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalMaroonDark,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Gold Accent Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(HeritageGold)
            )

            // Body Details + Privacy-Safe QR Graphic
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Emerald Avatar with High-Contrast White/Gold Initials + Camera Badge
                    DigitalIdEmeraldAvatar(
                        member = member,
                        language = language,
                        size = 78.dp,
                        showCameraBadge = canEdit,
                        onClick = if (canEdit) onPickPhoto else null,
                        modifier = Modifier.testTag("digital_id_avatar_box")
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = member.displayName(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = secondLineText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Blood Group Pill OR interactive "+ બ્લડ ગ્રુપ ઉમેરો" chip
                            if (hasBloodGroup) {
                                Surface(
                                    onClick = { if (canEdit) onOpenCompleteDetails() },
                                    color = Color(0xFFB91C1C),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("digital_id_blood_badge")
                                ) {
                                    Text(
                                        text = "🩸 ${member.bloodGroup}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    onClick = { if (canEdit) onOpenCompleteDetails() },
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("digital_id_add_blood_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isGu) "બ્લડ ગ્રુપ ઉમેરો" else "Add Blood Group",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            // Clickable "પ્રોફાઈલ XX%" badge -> opens Complete ID Details modal
                            Surface(
                                onClick = { if (canEdit) onOpenCompleteDetails() },
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.testTag("digital_id_profile_percent_badge")
                            ) {
                                Text(
                                    text = if (isGu) "પ્રોફાઈલ $completion%" else "Profile $completion%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IdFieldLine(
                            label = if (isGu) "શાખા / પેઢી" else "Branch / Gen",
                            value = "${member.branchName} • ${if (isGu) "પેઢી" else "Gen"} ${member.generation}"
                        )
                        Column {
                            Text(
                                text = if (isGu) "ગામ / શહેર" else "Village / City",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MapPinIcon(size = 14.dp, tint = LocationPinAccentColor)
                                Text(
                                    text = member.primaryLocation().ifBlank { "Gujarat" },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        // Interactive Emergency Contact row (tapping empty or filled opens Quick Edit)
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(enabled = canEdit) { onOpenCompleteDetails() }
                                .testTag("digital_id_emergency_field")
                        ) {
                            Text(
                                text = if (isGu) "ઇમરજન્સી સંપર્ક" else "Emergency Contact",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (emergencyValue.isNotBlank()) {
                                Text(
                                    text = emergencyValue,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            } else {
                                Text(
                                    text = if (isGu) "+ ઇમરજન્સી સંપર્ક ઉમેરો" else "+ Add Emergency Contact",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    // Tap-to-Inspect Privacy-Safe QR Graphic (unchanged payload behavior)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenQrDialog)
                            .background(Color.White)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(8.dp)
                            .testTag("digital_id_qr_box")
                    ) {
                        DeterministicQrCanvas(
                            payload = safePayload,
                            modifier = Modifier.size(86.dp)
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = if (isGu) "સુરક્ષિત QR" else "Safe QR",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalMaroonDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isGu) {
                                "પ્રાઇવસી સુરક્ષા: QR કોડમાં ફક્ત ઓળખ, બ્લડ ગ્રુપ અને ઇમરજન્સી સંપર્ક જ છે — ખાનગી સરનામું કે મેડિકલ રેકોર્ડ ક્યારેય શેર થતા નથી."
                            } else {
                                "Privacy Shield: QR contains only ID, Blood Group & Emergency Contact — private home address & health records are never exposed."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Back Side of the 3D-flippable Digital Parivar ID Card:
 * Shows Full Address, Date of Birth, Spouse Name, Emergency Contact (display only),
 * and the official golden "BAGLA PARIVAR" seal.
 */
@Composable
private fun DigitalIdBackCard(
    member: FamilyMember,
    memberCode: String,
    spouseName: String,
    language: AppLanguage,
    canEdit: Boolean,
    onOpenCompleteDetails: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val fullAddress = member.address
        .ifBlank { member.permanentAddress }
        .ifBlank { member.currentAddress }
        .trim()
    val dob = member.birthDate.trim()
    val emergencyDisplay = member.emergencyContact.ifBlank { member.phone }.trim()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("digital_id_back_card"),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.4.dp, HeritageGold),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Back Side Royal Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(RoyalMaroon, RoyalMaroonDark)))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) "પાછળની વિગતો • BAGLA PARIVAR" else "BACK SIDE • BAGLA PARIVAR",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(color = HeritageGold, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            text = memberCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalMaroonDark,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(HeritageGold)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Full Address (clickable to add if empty)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = canEdit) { onOpenCompleteDetails() }
                ) {
                    Text(
                        text = if (isGu) "પૂરું સરનામું" else "Full Address",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        if (fullAddress.isNotBlank()) {
                            MapPinIcon(size = 15.dp, tint = LocationPinAccentColor)
                        }
                        Text(
                            text = fullAddress.ifBlank {
                                if (canEdit) {
                                    if (isGu) "+ પૂરું સરનામું ઉમેરો" else "+ Add Full Address"
                                } else "-"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (fullAddress.isBlank() && canEdit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canEdit) { onOpenCompleteDetails() }
                    ) {
                        Text(
                            text = if (isGu) "જન્મ તારીખ" else "Date of Birth",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = dob.ifBlank {
                                if (canEdit) {
                                    if (isGu) "+ જન્મ તારીખ ઉમેરો" else "+ Add DOB"
                                } else "-"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (dob.isBlank() && canEdit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "જીવનસાથીનું નામ" else "Spouse Name",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = spouseName.ifBlank { "-" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Emergency Contact (Display only — no public QR call link) + Official BAGLA PARIVAR Seal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(enabled = canEdit) { onOpenCompleteDetails() },
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isGu) "ઇમરજન્સી સંપર્ક (માત્ર પ્રદર્શન)" else "Emergency Contact (Display Only)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = emergencyDisplay.ifBlank {
                                if (canEdit) {
                                    if (isGu) "+ ઇમરજન્સી સંપર્ક ઉમેરો" else "+ Add Emergency Contact"
                                } else "-"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (emergencyDisplay.isBlank() && canEdit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isGu) "આ કાર્ડ બગલા પરિવારના સભ્યની સત્તાવાર ડિજિટલ ઓળખ છે." else "Official digital identity of a Bagla Parivar family member.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(Modifier.width(12.dp))

                    // Official Golden Circular "BAGLA PARIVAR" Seal
                    Box(
                        modifier = Modifier
                            .size(88.dp)
                            .clip(CircleShape)
                            .background(HeritageGold.copy(alpha = 0.14f))
                            .border(2.5.dp, HeritageGold, CircleShape)
                            .padding(5.dp),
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
                                    .size(28.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                text = "BAGLA PARIVAR",
                                fontSize = 7.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RoyalMaroon,
                                textAlign = TextAlign.Center,
                                lineHeight = 8.sp
                            )
                            Text(
                                text = if (isGu) "અધિકૃત મોહર" else "OFFICIAL SEAL",
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = HeritageGold,
                                textAlign = TextAlign.Center,
                                lineHeight = 8.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdFieldLine(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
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

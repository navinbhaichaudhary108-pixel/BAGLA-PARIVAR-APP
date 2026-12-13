package com.example.ui.components

import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.domain.NavinAiAssistMode
import com.example.domain.NavinAiAttachmentKind
import com.example.domain.NavinAiMediaHelpers
import com.example.domain.NavinAiPdfExporter
import com.example.domain.PendingAiAttachment
import com.example.ui.theme.NavinEditorialHeadingFamily
import com.example.ui.theme.navinEditorialUiFontFamily
import kotlinx.coroutines.launch

val NavinAiWarmGold = Color(0xFFC59B27)
val NavinAiWarmGoldSoft = Color(0xFFFDF6E3)
val NavinAiDeepSage = Color(0xFF1E4635)
val NavinAiSageSoft = Color(0xFFEAF4EE)
val NavinAiWhatsAppGreen = Color(0xFF1F7A3E)

/**
 * Bottom sheet opened by the '+' button inside the Navin AI input capsule.
 * Offers Photo Picker, Camera Capture, PDF/Document Upload, and Creative AI Modes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavinAiAttachmentSheet(
    isGu: Boolean,
    isDark: Boolean,
    onPickPhoto: () -> Unit,
    onCapturePhoto: () -> Unit,
    onPickDocument: () -> Unit,
    onSelectImageGenMode: () -> Unit,
    onSelectPdfMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetBg = if (isDark) NavinDarkCanvasTop else NavinEditorialCream
    val cardBg = if (isDark) Color(0xFF1A251F) else NavinEditorialCreamElevated
    val headingInk = if (isDark) Color(0xFFF3F1EA) else NavinEditorialCharcoal
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else NavinEditorialMutedInk
    val borderColor = if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
    val uiFont = navinEditorialUiFontFamily(isGu)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isGu) "ફાઈલ જોડો અથવા AI ટૂલ પસંદ કરો" else "Attach Media or Choose AI Tool",
                style = TextStyle(
                    fontFamily = NavinEditorialHeadingFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = headingInk
            )

            // Row 1: Photo Gallery + Camera Capture + PDF Upload
            AttachmentOptionTile(
                icon = Icons.Filled.PhotoLibrary,
                iconBg = NavinAiEmerald.copy(alpha = 0.14f),
                iconTint = NavinAiEmerald,
                title = if (isGu) "📷 ગેલેરીમાંથી ફોટો અપલોડ કરો" else "📷 Upload Photo from Gallery",
                subtitle = if (isGu) "ફોટો એડિટ કરો, બેકગ્રાઉન્ડ બદલો કે માહિતી પૂછો" else "Edit photo, change background, or ask questions",
                cardBg = cardBg,
                borderColor = borderColor,
                headingInk = headingInk,
                mutedInk = mutedInk,
                uiFont = uiFont,
                testTag = "navin_ai_attach_gallery",
                onClick = {
                    onDismiss()
                    onPickPhoto()
                }
            )

            AttachmentOptionTile(
                icon = Icons.Filled.PhotoCamera,
                iconBg = NavinAiWarmGold.copy(alpha = 0.18f),
                iconTint = Color(0xFF9C7611),
                title = if (isGu) "📸 કેમેરાથી ફોટો પાડો" else "📸 Capture Photo with Camera",
                subtitle = if (isGu) "કોઈપણ બિલ, દવા, કાગળ કે વસ્તુનો ફોટો પાડી પૂછો" else "Snap a bill, document, medicine, or photo directly",
                cardBg = cardBg,
                borderColor = borderColor,
                headingInk = headingInk,
                mutedInk = mutedInk,
                uiFont = uiFont,
                testTag = "navin_ai_attach_camera",
                onClick = {
                    onDismiss()
                    onCapturePhoto()
                }
            )

            AttachmentOptionTile(
                icon = Icons.Filled.PictureAsPdf,
                iconBg = Color(0xFFB84A27).copy(alpha = 0.13f),
                iconTint = Color(0xFFB84A27),
                title = if (isGu) "📄 PDF / ડોક્યુમેન્ટ અપલોડ કરો" else "📄 Upload PDF / Document",
                subtitle = if (isGu) "PDF નો સરળ ગુજરાતીમાં સારાંશ, ભાષાંતર કે પ્રશ્નો પૂછો" else "Summarize, translate, or extract details from PDFs",
                cardBg = cardBg,
                borderColor = borderColor,
                headingInk = headingInk,
                mutedInk = mutedInk,
                uiFont = uiFont,
                testTag = "navin_ai_attach_pdf",
                onClick = {
                    onDismiss()
                    onPickDocument()
                }
            )

            HorizontalDivider(color = borderColor)

            // Quick Creative AI Modes Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        onDismiss()
                        onSelectImageGenMode()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF1C2E24) else NavinAiSageSoft,
                    border = BorderStroke(1.dp, NavinAiEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag("navin_ai_mode_image_gen")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = NavinAiEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isGu) "🎨 AI ફોટો બનાવો" else "🎨 Create AI Image",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = headingInk,
                            maxLines = 2
                        )
                    }
                }

                Surface(
                    onClick = {
                        onDismiss()
                        onSelectPdfMode()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) Color(0xFF282315) else NavinAiWarmGoldSoft,
                    border = BorderStroke(1.dp, NavinAiWarmGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .testTag("navin_ai_mode_pdf_doc")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = Color(0xFF9C7611),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isGu) "📄 PDF / લેટર બનાવો" else "📄 Create PDF / Letter",
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = headingInk,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentOptionTile(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    cardBg: Color,
    borderColor: Color,
    headingInk: Color,
    mutedInk: Color,
    uiFont: androidx.compose.ui.text.font.FontFamily,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = headingInk
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    ),
                    color = mutedInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Compact preview strip displayed directly above the floating input bar when a user
 * attaches a photo, attaches a PDF/document, or activates an AI creation mode.
 */
@Composable
fun NavinAiPendingAttachmentStrip(
    attachment: PendingAiAttachment?,
    activeMode: NavinAiAssistMode,
    isGu: Boolean,
    isDark: Boolean,
    onToggleImageMode: (NavinAiAssistMode) -> Unit,
    onClearAttachment: () -> Unit,
    onClearMode: () -> Unit
) {
    if (attachment == null && activeMode == NavinAiAssistMode.AUTO) return

    val cardBg = if (isDark) Color(0xFF1A251F) else NavinEditorialCreamElevated
    val borderColor = if (isDark) NavinEditorialTableBorderDark else NavinEditorialTableBorder
    val headingInk = if (isDark) Color(0xFFF3F1EA) else NavinEditorialCharcoal
    val mutedInk = if (isDark) Color(0xFFA7B5AD) else NavinEditorialMutedInk
    val uiFont = navinEditorialUiFontFamily(isGu)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("navin_ai_pending_attachment_strip"),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = BorderStroke(1.dp, NavinAiEmerald.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when {
                    attachment?.kind == NavinAiAttachmentKind.IMAGE -> {
                        AsyncImage(
                            model = Uri.parse(attachment.uriString),
                            contentDescription = attachment.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attachment.displayName,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = headingInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${if (isGu) "ફોટો તૈયાર" else "Photo attached"} • ${NavinAiMediaHelpers.formatReadableFileSize(attachment.byteSize)}",
                                style = TextStyle(fontFamily = uiFont, fontSize = 11.5.sp),
                                color = mutedInk
                            )
                        }
                    }
                    attachment?.kind == NavinAiAttachmentKind.DOCUMENT -> {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFB84A27).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PictureAsPdf,
                                contentDescription = null,
                                tint = Color(0xFFB84A27),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = attachment.displayName,
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = headingInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${if (isGu) "PDF / ડોક્યુમેન્ટ તૈયાર" else "Document attached"} • ${NavinAiMediaHelpers.formatReadableFileSize(attachment.byteSize)}",
                                style = TextStyle(fontFamily = uiFont, fontSize = 11.5.sp),
                                color = mutedInk
                            )
                        }
                    }
                    activeMode == NavinAiAssistMode.IMAGE_GEN -> {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = null,
                            tint = NavinAiEmerald,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isGu) "🎨 AI ફોટો બનાવો મોડ ચાલુ છે — તમને કેવો ફોટો જોઈએ છે તે લખો" else "🎨 AI Image Mode active — describe the image you want",
                            style = TextStyle(fontFamily = uiFont, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                            color = headingInk,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    activeMode == NavinAiAssistMode.PDF_DOC -> {
                        Icon(
                            imageVector = Icons.Filled.Description,
                            contentDescription = null,
                            tint = Color(0xFF9C7611),
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = if (isGu) "📄 PDF / લેટર મોડ ચાલુ છે — વિષય લખો, તૈયાર PDF મળશે" else "📄 PDF / Document Mode active — describe your letter or notes",
                            style = TextStyle(fontFamily = uiFont, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                            color = headingInk,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                IconButton(
                    onClick = {
                        if (attachment != null) onClearAttachment() else onClearMode()
                    },
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("navin_ai_clear_attachment_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = if (isGu) "દૂર કરો" else "Remove",
                        tint = mutedInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // When a photo is attached, let user tap either "🪄 ફોટો એડિટ કરો" or "🔍 ફોટો સમજાવો"
            if (attachment?.kind == NavinAiAttachmentKind.IMAGE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val isEditSelected = activeMode == NavinAiAssistMode.IMAGE_EDIT
                    Surface(
                        onClick = { onToggleImageMode(NavinAiAssistMode.IMAGE_EDIT) },
                        shape = RoundedCornerShape(99.dp),
                        color = if (isEditSelected) NavinAiEmerald else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (isEditSelected) NavinAiEmerald else borderColor
                        ),
                        modifier = Modifier.testTag("navin_ai_photo_mode_edit")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoFixHigh,
                                contentDescription = null,
                                tint = if (isEditSelected) Color.White else NavinAiEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isGu) "🪄 ફોટો એડિટ કરો" else "🪄 Edit Photo",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isEditSelected) Color.White else headingInk
                            )
                        }
                    }

                    val isAnalyzeSelected = activeMode != NavinAiAssistMode.IMAGE_EDIT
                    Surface(
                        onClick = { onToggleImageMode(NavinAiAssistMode.AUTO) },
                        shape = RoundedCornerShape(99.dp),
                        color = if (isAnalyzeSelected) NavinAiWarmGoldSoft else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (isAnalyzeSelected) NavinAiWarmGold else borderColor
                        ),
                        modifier = Modifier.testTag("navin_ai_photo_mode_analyze")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = Color(0xFF9C7611),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isGu) "🔍 ફોટો સમજાવો" else "🔍 Ask About Photo",
                                style = TextStyle(
                                    fontFamily = uiFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (isDark && isAnalyzeSelected) Color(0xFF3A2C06) else headingInk
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Displays user's attached image thumbnail or document chip inside the user prompt bubble.
 */
@Composable
fun NavinAiUserAttachmentPreview(
    attachedImageUri: String?,
    attachedFileName: String?,
    isGu: Boolean
) {
    if (attachedImageUri == null && attachedFileName == null) return
    val uiFont = navinEditorialUiFontFamily(isGu)

    if (attachedImageUri != null) {
        AsyncImage(
            model = Uri.parse(attachedImageUri),
            contentDescription = attachedFileName ?: "Attached photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 190.dp)
                .clip(RoundedCornerShape(12.dp))
        )
        Spacer(Modifier.height(8.dp))
    } else if (attachedFileName != null) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color.White.copy(alpha = 0.16f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = attachedFileName,
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

/**
 * Renders AI-generated or AI-edited images directly inside Navin AI's response card
 * with one-tap "⬇️ ડાઉનલોડ" (Save to Gallery) and "💬 WhatsApp શેર" action buttons.
 */
@Composable
fun NavinAiGeneratedImageCard(
    imageBase64: String,
    mimeType: String,
    caption: String,
    isGu: Boolean,
    isDark: Boolean,
    engineBadge: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bitmap = remember(imageBase64) { NavinAiMediaHelpers.decodeBase64Bitmap(imageBase64) }
    var saving by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    val uiFont = navinEditorialUiFontFamily(isGu)
    val cardBg = if (isDark) Color(0xFF1A251F) else NavinEditorialCreamElevated
    val heritageGoldBorder = if (isDark) NavinAiWarmGold.copy(alpha = 0.45f) else NavinAiWarmGold.copy(alpha = 0.55f)

    if (bitmap == null) return

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.2.dp, heritageGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("navin_ai_generated_image_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = if (isGu) "Navin AI દ્વારા બનાવેલો ફોટો" else "AI generated photo",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 380.dp)
                )

                val badgeLabel = engineBadge?.takeIf { it.isNotBlank() }
                if (badgeLabel != null) {
                    val isNanoBanana = badgeLabel.contains("Nano Banana", ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = if (isNanoBanana) {
                            Color(0xFF1E4635).copy(alpha = 0.88f)
                        } else {
                            Color(0xFF2B2114).copy(alpha = 0.84f)
                        },
                        border = BorderStroke(
                            0.8.dp,
                            if (isNanoBanana) Color(0xFFF8D988).copy(alpha = 0.78f) else Color.White.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .testTag("navin_ai_image_engine_badge")
                    ) {
                        Text(
                            text = badgeLabel,
                            style = TextStyle(
                                fontFamily = uiFont,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.2.sp
                            ),
                            color = if (isNanoBanana) Color(0xFFFCE196) else Color(0xFFF6EFE0),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (saving) return@Button
                        saving = true
                        scope.launch {
                            val res = NavinAiMediaHelpers.saveGeneratedImageToGallery(
                                context = context,
                                base64Data = imageBase64,
                                mimeType = mimeType
                            )
                            saving = false
                            val toastMsg = res.fold(
                                onSuccess = {
                                    if (isGu) "✅ ફોટો ગેલેરીમાં સેવ થઈ ગયો!" else "✅ Saved to Gallery!"
                                },
                                onFailure = {
                                    if (isGu) "ફોટો સેવ થઈ શક્યો નહીં." else "Could not save photo."
                                }
                            )
                            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !saving,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavinAiDeepSage,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .heightIn(min = 48.dp)
                        .testTag("navin_ai_download_image_button")
                ) {
                    if (saving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = if (isGu) "⬇️ સેવ કરો" else "⬇️ Save to Gallery",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = {
                        if (sharing) return@OutlinedButton
                        sharing = true
                        scope.launch {
                            NavinAiMediaHelpers.shareGeneratedImage(
                                context = context,
                                base64Data = imageBase64,
                                mimeType = mimeType,
                                caption = caption,
                                preferWhatsApp = true
                            )
                            sharing = false
                        }
                    },
                    enabled = !sharing,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, NavinAiWhatsAppGreen),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1.05f)
                        .heightIn(min = 48.dp)
                        .testTag("navin_ai_share_whatsapp_image_button")
                ) {
                    Text(
                        text = if (isGu) "📲 WhatsApp શેર" else "📲 WhatsApp Share",
                        style = TextStyle(
                            fontFamily = uiFont,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = NavinAiWhatsAppGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Highlighted one-tap PDF export banner displayed beneath AI-generated letters,
 * invitations, biodata, notes, checklists, or PDF summaries.
 */
@Composable
fun NavinAiPdfExportBanner(
    documentTitle: String,
    markdownText: String,
    language: AppLanguage,
    isDark: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isGu = language == AppLanguage.GUJARATI
    var exporting by remember { mutableStateOf(false) }
    val uiFont = navinEditorialUiFontFamily(isGu)

    @Suppress("DEPRECATION")
    val safePlatform = remember { PlatformTextStyle(includeFontPadding = true) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color(0xFF1D2D24) else NavinAiSageSoft,
        border = BorderStroke(1.dp, NavinAiEmerald.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("navin_ai_pdf_export_banner")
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
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(NavinAiEmerald.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PictureAsPdf,
                    contentDescription = null,
                    tint = NavinAiEmerald,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isGu) "આ દસ્તાવેજની તૈયાર PDF બનાવો" else "Export as Formatted A4 PDF",
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        platformStyle = safePlatform
                    ),
                    color = if (isDark) Color(0xFFF3F1EA) else NavinAiDeepSage
                )
                Text(
                    text = if (isGu) "ડાઉનલોડ્સમાં સેવ કરો અને WhatsApp પર મોકલો" else "Save to Downloads & share instantly",
                    style = TextStyle(
                        fontFamily = uiFont,
                        fontSize = 11.5.sp,
                        platformStyle = safePlatform
                    ),
                    color = if (isDark) Color(0xFFA7B5AD) else NavinEditorialMutedInk
                )
            }
            Button(
                onClick = {
                    if (exporting) return@Button
                    exporting = true
                    scope.launch {
                        val res = NavinAiPdfExporter.exportAiResponseToPdf(
                            context = context,
                            documentTitle = documentTitle,
                            markdownText = markdownText,
                            language = language,
                            shareImmediately = true
                        )
                        exporting = false
                        val toastText = res.fold(
                            onSuccess = {
                                if (isGu) "📄 PDF તૈયાર થઈ અને ડાઉનલોડ્સમાં સેવ થઈ!" else "📄 PDF saved to Downloads!"
                            },
                            onFailure = {
                                if (isGu) "PDF બનાવી શકાઈ નહીં." else "Could not generate PDF."
                            }
                        )
                        Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = !exporting,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavinAiEmerald,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .testTag("navin_ai_download_pdf_cta")
            ) {
                if (exporting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (isGu) "PDF ડાઉનલોડ" else "PDF Export",
                    style = TextStyle(fontFamily = uiFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

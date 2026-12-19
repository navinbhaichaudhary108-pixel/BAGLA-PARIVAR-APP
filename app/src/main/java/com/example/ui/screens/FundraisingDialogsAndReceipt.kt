package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.ContributionVerificationStatus
import com.example.data.FundCampaign
import com.example.data.FundCampaignStatus
import com.example.data.FundContribution
import com.example.data.FundExpense
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FundDonationReceiptExporter
import com.example.domain.FundQrCodeExporter
import com.example.domain.FundraisingHelper
import com.example.domain.NavinAiMediaHelpers
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalSageGreen
import kotlinx.coroutines.launch

private val AntiqueGold = Color(0xFFC5A059)
private val SoftCreamTrack = Color(0xFFF3EFE4)

@Composable
internal fun AddEditCampaignDialog(
    isGu: Boolean,
    initial: FundCampaign? = null,
    isBusy: Boolean = false,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onSave: (FundCampaign) -> Unit
) {
    val context = LocalContext.current
    val categories = if (isGu) FundraisingHelper.CAMPAIGN_CATEGORIES_GU else FundraisingHelper.CAMPAIGN_CATEGORIES_EN
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var category by remember(initial?.id) {
        mutableStateOf(initial?.category?.ifBlank { categories.first() } ?: categories.first())
    }
    var purpose by remember(initial?.id) { mutableStateOf(initial?.purpose.orEmpty()) }
    var targetAmountText by remember(initial?.id) {
        mutableStateOf(initial?.targetAmount?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var endDate by remember(initial?.id) { mutableStateOf(initial?.endDate.orEmpty()) }
    var upiId by remember(initial?.id) { mutableStateOf(initial?.upiId.orEmpty()) }
    var qrCodeUri by remember(initial?.id) { mutableStateOf(initial?.qrCodeUri.orEmpty()) }

    val qrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            qrCodeUri = uri.toString()
        }
    }

    val targetAmount = targetAmountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isValid = title.isNotBlank() && targetAmount > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isGu) "નવું ફાળો અભિયાન" else "New Fundraising Campaign"
                } else {
                    if (isGu) "અભિયાન સુધારો" else "Edit Campaign"
                },
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "અભિયાનનું શીર્ષક *" else "Campaign Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_title_input")
                )

                Text(
                    text = if (isGu) "શ્રેણી (Category)" else "Category",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = RoyalSageGreen
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 12.sp, maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalSageGreen,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = purpose,
                    onValueChange = { purpose = it },
                    label = { Text(if (isGu) "હેતુ / વિગત" else "Purpose / Description") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_purpose_input")
                )

                OutlinedTextField(
                    value = targetAmountText,
                    onValueChange = { targetAmountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(if (isGu) "લક્ષ્ય રકમ (₹) *" else "Target Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_target_input")
                )

                OutlinedTextField(
                    value = endDate,
                    onValueChange = { endDate = it },
                    label = { Text(if (isGu) "છેલ્લી તારીખ (દા.ત. 2026-12-31)" else "End Date (e.g. 2026-12-31)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_end_date_input")
                )

                OutlinedTextField(
                    value = upiId,
                    onValueChange = { upiId = it },
                    label = { Text(if (isGu) "UPI ID (દા.ત. bagla@okaxis)" else "UPI ID (e.g. bagla@okaxis)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_upi_input")
                )

                OutlinedButton(
                    onClick = {
                        qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("campaign_qr_upload_btn"),
                    border = BorderStroke(1.dp, RoyalSageGreen)
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = RoyalSageGreen)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (qrCodeUri.isBlank()) {
                            if (isGu) "QR કોડ ફોટો અપલોડ કરો" else "Upload UPI QR Code"
                        } else {
                            if (isGu) "QR કોડ બદલો ✔" else "Change QR Code ✔"
                        },
                        color = RoyalSageGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (qrCodeUri.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, AntiqueGold, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = qrCodeUri,
                            contentDescription = if (isGu) "QR કોડ" else "QR Code",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("campaign_dialog_error")
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        FundCampaign(
                            id = initial?.id.orEmpty(),
                            title = title.trim(),
                            category = category.trim(),
                            purpose = purpose.trim(),
                            targetAmount = targetAmount,
                            collectedAmount = initial?.collectedAmount ?: 0L,
                            spentAmount = initial?.spentAmount ?: 0L,
                            donorCount = initial?.donorCount ?: 0,
                            endDate = endDate.trim(),
                            upiId = upiId.trim(),
                            qrCodeUri = qrCodeUri,
                            status = initial?.status ?: FundCampaignStatus.ACTIVE.name,
                            createdBy = initial?.createdBy.orEmpty(),
                            createdAt = initial?.createdAt,
                            updatedAt = initial?.updatedAt
                        )
                    )
                },
                enabled = isValid && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("campaign_save_btn")
            ) {
                Text(if (isGu) "સેવ કરો" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (isGu) "રદ કરો" else "Cancel", color = RoyalSageGreen)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun ContributionModalBottomSheet(
    campaign: FundCampaign,
    isGu: Boolean,
    defaultDonorName: String,
    defaultVillage: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onZoomQr: (String, Long) -> Unit,
    onSubmit: (FundContribution) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sheetScrollState = rememberScrollState()

    var step by remember { mutableIntStateOf(1) }
    LaunchedEffect(step) {
        sheetScrollState.scrollTo(0)
    }
    var selectedQuickAmount by remember { mutableStateOf<Long?>(501L) }
    var customAmountText by remember { mutableStateOf("501") }
    var donorName by remember { mutableStateOf(defaultDonorName) }
    var villageOrCity by remember { mutableStateOf(defaultVillage) }
    var mobileNumber by remember { mutableStateOf("") }
    var utrNumber by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var receiptImageUri by remember { mutableStateOf("") }
    var isAnonymous by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            receiptImageUri = uri.toString()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            receiptImageUri = captured.toString()
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = NavinAiMediaHelpers.createCameraTempUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(
                context,
                if (isGu) "સ્ક્રીનશોટ માટે કેમેરા પરવાનગી જરૂરી છે." else "Camera permission is required.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val parsedAmount = customAmountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val canSubmit = donorName.isNotBlank() && parsedAmount > 0L && !isBusy

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(sheetScrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Step Indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "ફાળો / દાન આપો" else "Contribute to Campaign",
                        fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = RoyalSageGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = campaign.title,
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFAF3E3),
                    border = BorderStroke(1.dp, AntiqueGold)
                ) {
                    Text(
                        text = if (step == 1) {
                            if (isGu) "પગલું ૧ / ૨" else "Step 1 / 2"
                        } else {
                            if (isGu) "પગલું ૨ / ૨" else "Step 2 / 2"
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = RoyalSageGreen
                    )
                }
            }

            HorizontalDivider(color = AntiqueGold.copy(alpha = 0.35f))

            if (step == 1) {
                // STEP 1: PAYMENT FIRST (QR, Copy UPI ID, Quick-Pay Amount Chips, UPI App)
                Text(
                    text = if (isGu) "પગલું ૧: પહેલા ચુકવણી કરો (QR / UPI)" else "Step 1: Pay First (QR / UPI)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = RoyalSageGreen
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contrib_step1_payment_notice")
                ) {
                    Text(
                        text = if (isGu) {
                            "મહત્વનું: પહેલા QR કોડ અથવા UPI એપથી પેમેન્ટ પૂર્ણ કરો, ત્યારબાદ અહીં એન્ટ્રી નોંધો."
                        } else {
                            "Important: Complete your payment via QR code or UPI app first, then record your entry here."
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FundraisingHelper.QUICK_AMOUNT_OPTIONS.forEach { amt ->
                        val selected = selectedQuickAmount == amt && parsedAmount == amt
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedQuickAmount = amt
                                customAmountText = amt.toString()
                            },
                            label = {
                                Text(
                                    text = FundraisingHelper.formatInrCurrency(amt),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quick_amount_$amt"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalSageGreen,
                                selectedLabelColor = Color.White
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = AntiqueGold
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = {
                        customAmountText = it.filter { ch -> ch.isDigit() }
                        selectedQuickAmount = customAmountText.toLongOrNull()
                    },
                    label = { Text(if (isGu) "અન્ય રકમ (₹)" else "Custom Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contrib_step1_amount_input")
                )

                // QR Code & UPI ID Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFFF6F9F7),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (campaign.qrCodeUri.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .size(170.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .border(1.dp, RoyalSageGreen.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                                    .clickable { onZoomQr(campaign.qrCodeUri, parsedAmount) },
                                contentAlignment = Alignment.Center
                            ) {
                                AsyncImage(
                                    model = campaign.qrCodeUri,
                                    contentDescription = if (isGu) "UPI QR કોડ" else "UPI QR Code",
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                    contentScale = ContentScale.Fit
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = RoyalSageGreen.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp)
                                        .size(28.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Filled.ZoomIn,
                                            contentDescription = if (isGu) "મોટું કરો" else "Zoom",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (isGu) "QR સ્કેન કરવા ટેપ કરી મોટું કરો" else "Tap QR code to zoom",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { onZoomQr(campaign.qrCodeUri, parsedAmount) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("scan_qr_pay_btn"),
                                border = BorderStroke(1.dp, RoyalSageGreen)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = null,
                                    tint = RoyalSageGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isGu) "QR સ્કેન કરીને પેમેન્ટ કરો" else "Pay by Scanning QR Code",
                                    color = RoyalSageGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = RoyalSageGreen,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (isGu) "QR કોડ અપલોડ કરેલ નથી — નીચે UPI ID વાપરો." else "No QR uploaded — use UPI ID below.",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (campaign.upiId.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, RoyalSageGreen.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                                                append("UPI ID: ")
                                            }
                                            append(campaign.upiId)
                                        },
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(campaign.upiId))
                                            Toast.makeText(
                                                context,
                                                if (isGu) "UPI ID કોપી થઈ ગયો!" else "UPI ID copied!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier.testTag("copy_upi_btn")
                                    ) {
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = if (isGu) "UPI ID કોપી કરો" else "Copy UPI ID",
                                            tint = RoyalSageGreen
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    FundQrCodeExporter.launchUpiPayment(
                                        context = context,
                                        upiId = campaign.upiId,
                                        campaignTitle = campaign.title,
                                        amount = parsedAmount,
                                        isGu = isGu
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFFAF3E3),
                                    contentColor = RoyalSageGreen
                                ),
                                border = BorderStroke(1.2.dp, AntiqueGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("launch_upi_app_btn")
                            ) {
                                Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isGu) "UPI એપથી પેમેન્ટ કરો" else "Pay via UPI App",
                                    color = RoyalSageGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Text(
                                text = if (isGu) "રોકડ / બેંક અથવા પરિવાર ટ્રસ્ટ દ્વારા ચુકવણી કરીને આગળ વધો."
                                else "Proceed after paying via cash, bank transfer, or family trust.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Button(
                    onClick = { step = 2 },
                    enabled = parsedAmount > 0L,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("contrib_next_step_btn")
                ) {
                    Text(
                        text = if (isGu) "આગળ વધો: વિગત નોંધાવો →" else "Next: Enter Details →",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                // STEP 2: RECORD ENTRY
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { step = 1 },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "પાછા" else "Back", color = RoyalSageGreen, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = if (isGu) "પગલું ૨: એન્ટ્રી નોંધો" else "Step 2: Record Entry",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = RoyalSageGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contrib_step2_payment_notice")
                ) {
                    Text(
                        text = if (isGu) {
                            "મહત્વનું: પહેલા QR કોડ અથવા UPI એપથી પેમેન્ટ પૂર્ણ કરો, ત્યારબાદ અહીં એન્ટ્રી નોંધો."
                        } else {
                            "Important: Complete your payment via QR code or UPI app first, then record your entry here."
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }

                OutlinedTextField(
                    value = donorName,
                    onValueChange = { donorName = it },
                    label = { Text(if (isGu) "દાતાનું નામ *" else "Donor Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contrib_donor_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = { customAmountText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isGu) "રકમ (₹) *" else "Amount (₹) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("contrib_amount_input")
                    )
                    OutlinedTextField(
                        value = villageOrCity,
                        onValueChange = { villageOrCity = it },
                        label = { Text(if (isGu) "ગામ / શહેર" else "Village / City") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("contrib_village_input")
                    )
                }

                OutlinedTextField(
                    value = mobileNumber,
                    onValueChange = { mobileNumber = it },
                    label = { Text(if (isGu) "મોબાઇલ નંબર (વૈકલ્પિક)" else "Mobile Number (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contrib_mobile_input")
                )

                OutlinedTextField(
                    value = utrNumber,
                    onValueChange = { utrNumber = it.take(80) },
                    label = {
                        Text(
                            if (isGu) "UTR / ટ્રાન્ઝેક્શન ID (Reference No.)"
                            else "UTR / Transaction ID (Reference No.)"
                        )
                    },
                    supportingText = {
                        Text(
                            if (isGu) "UPI પેમેન્ટ કર્યા પછી મળેલો 12-અંકનો UTR નંબર (ચકાસણી માટે મદદરૂપ)"
                            else "12-digit UTR from your UPI receipt (helps Admin verify quickly)"
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contrib_utr_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isGu) "નોંધ / સંદેશ (દા.ત. દાદાની સ્મૃતિમાં)" else "Note / Message") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contrib_note_input")
                )

                // Payment Screenshot Upload
                Text(
                    text = if (isGu) "પેમેન્ટ સ્ક્રીનશોટ / રસીદ (વૈકલ્પિક)" else "Payment Screenshot (Optional)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = RoyalSageGreen
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("contrib_screenshot_gallery_btn"),
                        border = BorderStroke(1.dp, RoyalSageGreen)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "ગેલેરી" else "Gallery", color = RoyalSageGreen, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("contrib_screenshot_camera_btn"),
                        border = BorderStroke(1.dp, AntiqueGold)
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isGu) "કેમેરા" else "Camera", color = RoyalSageGreen, maxLines = 1)
                    }
                }

                if (receiptImageUri.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, AntiqueGold, RoundedCornerShape(12.dp))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AsyncImage(
                                model = receiptImageUri,
                                contentDescription = if (isGu) "પેમેન્ટ સ્ક્રીનશોટ" else "Payment screenshot",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                text = if (isGu) "સ્ક્રીનશોટ જોડાયો ✔" else "Screenshot attached ✔",
                                fontWeight = FontWeight.SemiBold,
                                color = RoyalSageGreen,
                                fontSize = 13.sp
                            )
                        }
                        IconButton(onClick = { receiptImageUri = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = if (isGu) "દૂર કરો" else "Remove")
                        }
                    }
                }

                // Anonymous Toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF6F9F7),
                    border = BorderStroke(1.dp, RoyalSageGreen.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGu) "ગુપ્ત દાન (Anonymous)" else "Anonymous Contribution",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = RoyalSageGreen
                            )
                            Text(
                                text = if (isGu) "ચાલુ રાખશો તો યાદીમાં 'ગુપ્ત દાતા' દેખાશે" else "Shows 'Anonymous Donor' in public list",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isAnonymous,
                            onCheckedChange = { isAnonymous = it },
                            modifier = Modifier.testTag("contrib_anonymous_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RoyalSageGreen)
                        )
                    }
                }

                Text(
                    text = if (isGu) {
                        "નોંધ: આ એન્ટ્રી '⏳ ચકાસણી બાકી (Pending)' તરીકે સેવ થશે. Admin બેંક ખાતામાં ચકાસીને ✓ Verified કરશે."
                    } else {
                        "Note: Saved as '⏳ Pending' until the Admin verifies payment in the bank/UPI account."
                    },
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                Button(
                    onClick = {
                        onSubmit(
                            FundContribution(
                                campaignId = campaign.id,
                                campaignTitle = campaign.title,
                                donorName = donorName.trim(),
                                villageOrCity = villageOrCity.trim(),
                                amount = parsedAmount,
                                mobileNumber = mobileNumber.trim(),
                                note = note.trim(),
                                receiptImageUri = receiptImageUri,
                                utrNumber = utrNumber.trim(),
                                anonymous = isAnonymous,
                                verificationStatus = ContributionVerificationStatus.PENDING.name,
                                contributionDate = ContactAndExportHelpers.todayIsoDate()
                            )
                        )
                    },
                    enabled = canSubmit,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("contrib_submit_btn")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "દાન નોંધો (ચકાસણી બાકી) & રસીદ મેળવો" else "Record Entry (Pending) & Get Receipt",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun AddEditExpenseDialog(
    isGu: Boolean,
    campaignId: String,
    recordedByDefault: String,
    initial: FundExpense? = null,
    onDismiss: () -> Unit,
    onSave: (FundExpense) -> Unit
) {
    val context = LocalContext.current
    var title by remember(initial?.id) { mutableStateOf(initial?.title.orEmpty()) }
    var description by remember(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var amountText by remember(initial?.id) {
        mutableStateOf(initial?.amount?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var expenseDate by remember(initial?.id) {
        mutableStateOf(initial?.expenseDate?.ifBlank { ContactAndExportHelpers.todayIsoDate() } ?: ContactAndExportHelpers.todayIsoDate())
    }
    var recordedBy by remember(initial?.id) {
        mutableStateOf(initial?.recordedByName?.ifBlank { recordedByDefault } ?: recordedByDefault)
    }
    var billPhotoUri by remember(initial?.id) { mutableStateOf(initial?.billPhotoUri.orEmpty()) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            billPhotoUri = uri.toString()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            billPhotoUri = captured.toString()
        }
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = NavinAiMediaHelpers.createCameraTempUri(context)
            pendingCameraUri = uri
            cameraLauncher.launch(uri)
        }
    }

    val amount = amountText.filter { it.isDigit() }.toLongOrNull() ?: 0L
    val isValid = title.isNotBlank() && amount > 0L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) {
                    if (isGu) "નવો ખર્ચ ઉમેરો" else "Add Campaign Expense"
                } else {
                    if (isGu) "ખર્ચ સુધારો" else "Edit Expense"
                },
                fontWeight = FontWeight.Bold,
                color = RoyalSageGreen,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isGu) "ખર્ચનું શીર્ષક *" else "Expense Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_title_input")
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() } },
                    label = { Text(if (isGu) "ખર્ચ રકમ (₹) *" else "Expense Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isGu) "વિગત / બિલની માહિતી" else "Details / Vendor") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_desc_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = expenseDate,
                        onValueChange = { expenseDate = it },
                        label = { Text(if (isGu) "તારીખ" else "Date") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = recordedBy,
                        onValueChange = { recordedBy = it },
                        label = { Text(if (isGu) "નોંધનાર" else "Recorded By") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("expense_bill_gallery_btn"),
                        border = BorderStroke(1.dp, RoyalSageGreen)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "બિલ ફોટો" else "Bill Photo", color = RoyalSageGreen, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { cameraPermLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, AntiqueGold)
                    ) {
                        Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isGu) "કેમેરા" else "Camera", color = RoyalSageGreen, maxLines = 1)
                    }
                }
                if (billPhotoUri.isNotBlank()) {
                    AsyncImage(
                        model = billPhotoUri,
                        contentDescription = if (isGu) "બિલ ફોટો" else "Bill photo",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, AntiqueGold, RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        FundExpense(
                            id = initial?.id.orEmpty(),
                            campaignId = campaignId,
                            title = title.trim(),
                            description = description.trim(),
                            amount = amount,
                            expenseDate = expenseDate.trim(),
                            billPhotoUri = billPhotoUri,
                            recordedByName = recordedBy.trim(),
                            createdBy = initial?.createdBy.orEmpty(),
                            createdAt = initial?.createdAt,
                            updatedAt = initial?.updatedAt
                        )
                    )
                },
                enabled = isValid,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("expense_save_btn")
            ) {
                Text(if (isGu) "સેવ કરો" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (isGu) "રદ કરો" else "Cancel", color = RoyalSageGreen)
            }
        }
    )
}

@Composable
internal fun DigitalDonationReceiptDialog(
    contribution: FundContribution,
    campaign: FundCampaign?,
    campaignTitle: String,
    isGu: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val receiptNo = contribution.receiptNumber.ifBlank { "BP-${contribution.id.take(6).uppercase()}" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(2.dp, AntiqueGold),
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                // Royal Sage-Green Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(RoyalSageGreen, Color(0xFF143125))
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("receipt_close_btn")
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = if (isGu) "બંધ કરો" else "Close",
                            tint = Color.White
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.VolunteerActivism,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "BAGLA PARIVAR",
                            fontSize = 11.5.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                        Text(
                            text = if (isGu) "ડિજિટલ દાન રસીદ / આભાર કાર્ડ" else "Digital Donation Receipt",
                            fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Highlighted Amount Box
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SoftCreamTrack,
                        border = BorderStroke(1.dp, AntiqueGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isGu) "પ્રાપ્ત દાન રકમ" else "CONTRIBUTION AMOUNT",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7A5C22)
                            )
                            Text(
                                text = FundraisingHelper.formatInrCurrency(contribution.amount),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = RoyalSageGreen
                            )
                            val isVerified = contribution.verificationEnum() == ContributionVerificationStatus.VERIFIED
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isVerified) Color(0xFFE6F4EA) else Color(0xFFFEF3C7),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text(
                                    text = if (isGu) contribution.verificationEnum().guLabel else contribution.verificationEnum().enLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVerified) Color(0xFF137333) else Color(0xFF92400E),
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("receipt_status_badge")
                                )
                            }
                        }
                    }

                    ReceiptDetailRow(
                        label = if (isGu) "દાતાનું નામ:" else "Donor Name:",
                        value = contribution.displayDonorName(isGu)
                    )
                    ReceiptDetailRow(
                        label = if (isGu) "અભિયાન:" else "Campaign:",
                        value = campaignTitle
                    )
                    if (!contribution.anonymous && contribution.villageOrCity.isNotBlank()) {
                        ReceiptDetailRow(
                            label = if (isGu) "ગામ / શહેર:" else "Village / City:",
                            value = contribution.villageOrCity
                        )
                    }
                    ReceiptDetailRow(
                        label = if (isGu) "તારીખ:" else "Date:",
                        value = contribution.contributionDate.ifBlank { ContactAndExportHelpers.todayIsoDate() }
                    )
                    ReceiptDetailRow(
                        label = if (isGu) "રસીદ નં.:" else "Receipt No.:",
                        value = receiptNo
                    )
                    if (contribution.utrNumber.isNotBlank()) {
                        ReceiptDetailRow(
                            label = if (isGu) "UTR / ટ્રાન્ઝેક્શન નંબર:" else "UTR / Ref No.:",
                            value = contribution.utrNumber.trim()
                        )
                    }
                    if (contribution.note.isNotBlank()) {
                        ReceiptDetailRow(
                            label = if (isGu) "નોંધ:" else "Note:",
                            value = contribution.note
                        )
                    }

                    HorizontalDivider(color = AntiqueGold.copy(alpha = 0.4f))

                    // Action Buttons: WhatsApp Receipt, Save to Gallery, Share Campaign
                    Button(
                        onClick = {
                            scope.launch {
                                FundDonationReceiptExporter.shareReceiptImage(
                                    context = context,
                                    contribution = contribution,
                                    campaignTitle = campaignTitle,
                                    isGu = isGu,
                                    preferWhatsApp = true
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("whatsapp_share_receipt_btn")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isGu) "WhatsApp પર રસીદ મોકલો" else "Send Receipt on WhatsApp",
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    FundDonationReceiptExporter.saveReceiptToGallery(
                                        context = context,
                                        contribution = contribution,
                                        campaignTitle = campaignTitle,
                                        isGu = isGu
                                    ).fold(
                                        onSuccess = {
                                            Toast.makeText(
                                                context,
                                                if (isGu) "રસીદ ગેલેરીમાં સેવ થઈ ગઈ!" else "Receipt saved to Gallery!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        onFailure = {
                                            Toast.makeText(
                                                context,
                                                if (isGu) "રસીદ સેવ કરવામાં ભૂલ." else "Failed to save receipt.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("save_receipt_gallery_btn"),
                            border = BorderStroke(1.dp, RoyalSageGreen)
                        ) {
                            Icon(Icons.Filled.Download, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isGu) "સેવ કરો" else "Save Card",
                                color = RoyalSageGreen,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        if (campaign != null) {
                            OutlinedButton(
                                onClick = {
                                    val msg = FundraisingHelper.buildCampaignShareText(campaign, isGu)
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            intent,
                                            if (isGu) "અભિયાન શેર કરો" else "Share Campaign"
                                        )
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("share_campaign_from_receipt_btn"),
                                border = BorderStroke(1.dp, AntiqueGold)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "અભિયાન શેર કરો" else "Share Campaign",
                                    color = RoyalSageGreen,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptDetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = RoyalSageGreen,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            color = Color(0xFF1F2925),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@Composable
internal fun FullScreenPhotoPreviewDialog(
    imageUri: String,
    title: String,
    isGu: Boolean,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF111915)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        fontFamily = if (isGu) NotoSansGujaratiFamily else InterFontFamily,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = if (isGu) "બંધ કરો" else "Close",
                            tint = Color.White
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}

@Composable
internal fun QrCodePaymentDialog(
    campaign: FundCampaign,
    initialAmount: Long = 0L,
    isGu: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var isSharing by remember { mutableStateOf(false) }

    fun triggerDownload() {
        if (isSaving || campaign.qrCodeUri.isBlank()) return
        isSaving = true
        scope.launch {
            FundQrCodeExporter.saveQrToGallery(
                context = context,
                qrCodeUri = campaign.qrCodeUri,
                campaignTitle = campaign.title
            ).fold(
                onSuccess = {
                    Toast.makeText(
                        context,
                        if (isGu) "QR કોડ ગેલેરીમાં સેવ થઈ ગયો!" else "QR code saved to Gallery!",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                onFailure = {
                    Toast.makeText(
                        context,
                        if (isGu) "QR કોડ સેવ કરવામાં ભૂલ આવી." else "Could not save QR code.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
            isSaving = false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("qr_payment_modal"),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFDFCF8),
            border = BorderStroke(2.dp, AntiqueGold),
            shadowElevation = 12.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Royal Sage-Green Header Banner (pinned so Close is always visible)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(RoyalSageGreen, Color(0xFF143125))
                            )
                        )
                        .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 16.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("qr_modal_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = if (isGu) "બંધ કરો" else "Close",
                            tint = Color.White
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "BAGLA PARIVAR",
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                            fontWeight = FontWeight.Bold,
                            color = AntiqueGold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = campaign.title.ifBlank {
                                if (isGu) "UPI QR કોડ" else "UPI QR Code"
                            },
                            fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("qr_modal_title")
                        )
                        if (initialAmount > 0L) {
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = AntiqueGold.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = if (isGu) {
                                        "રકમ: ${FundraisingHelper.formatInrCurrency(initialAmount)}"
                                    } else {
                                        "Amount: ${FundraisingHelper.formatInrCurrency(initialAmount)}"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFDF3D7),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Centered White QR Card (Tap directly on QR image to download)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, AntiqueGold.copy(alpha = 0.75f)),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(enabled = !isSaving && campaign.qrCodeUri.isNotBlank()) {
                                triggerDownload()
                            }
                            .testTag("qr_modal_image_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AsyncImage(
                                model = campaign.qrCodeUri,
                                contentDescription = if (isGu) {
                                    "QR કોડ - સેવ કરવા ટેપ કરો"
                                } else {
                                    "QR code - tap to save"
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White),
                                contentScale = ContentScale.Fit
                            )
                            Text(
                                text = if (isSaving) {
                                    if (isGu) "ગેલેરીમાં સેવ થઈ રહ્યું છે..." else "Saving to Gallery..."
                                } else {
                                    if (isGu) "QR સેવ કરવા ઇમેજ પર ટેપ કરો" else "Tap QR image to save to Gallery"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // UPI ID row with compact Copy button
                    if (campaign.upiId.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF3F7F4),
                            border = BorderStroke(1.dp, RoyalSageGreen.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_modal_upi_row")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(
                                            SpanStyle(
                                                fontWeight = FontWeight.Bold,
                                                color = RoyalSageGreen
                                            )
                                        ) {
                                            append("UPI ID: ")
                                        }
                                        append(campaign.upiId)
                                    },
                                    fontSize = 13.5.sp,
                                    color = Color(0xFF1F2925),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(campaign.upiId))
                                        Toast.makeText(
                                            context,
                                            if (isGu) "UPI ID કોપી થઈ ગયો!" else "UPI ID copied!",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    modifier = Modifier.testTag("qr_modal_copy_upi_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = if (isGu) "UPI ID કોપી કરો" else "Copy UPI ID",
                                        tint = RoyalSageGreen,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Button 1: Download QR to Gallery
                    OutlinedButton(
                        onClick = { triggerDownload() },
                        enabled = !isSaving && campaign.qrCodeUri.isNotBlank(),
                        border = BorderStroke(1.5.dp, RoyalSageGreen),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("qr_modal_download_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = RoyalSageGreen
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = RoyalSageGreen,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isGu) "QR ડાઉનલોડ કરો" else "Download QR",
                            color = RoyalSageGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp
                        )
                    }

                    // Button 2: Pay directly via installed UPI apps
                    if (campaign.upiId.isNotBlank()) {
                        Button(
                            onClick = {
                                FundQrCodeExporter.launchUpiPayment(
                                    context = context,
                                    upiId = campaign.upiId,
                                    campaignTitle = campaign.title,
                                    amount = initialAmount,
                                    isGu = isGu
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalSageGreen,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("qr_modal_pay_upi_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenInNew,
                                contentDescription = null,
                                tint = AntiqueGold,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isGu) "UPI થી પેમેન્ટ કરો" else "Pay via UPI",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            )
                        }
                    }

                    // Subtle Share QR Option (WhatsApp / Android Share Sheet)
                    TextButton(
                        onClick = {
                            if (isSharing || campaign.qrCodeUri.isBlank()) return@TextButton
                            isSharing = true
                            scope.launch {
                                FundQrCodeExporter.shareQrImage(
                                    context = context,
                                    qrCodeUri = campaign.qrCodeUri,
                                    campaignTitle = campaign.title,
                                    upiId = campaign.upiId,
                                    isGu = isGu
                                ).onFailure {
                                    Toast.makeText(
                                        context,
                                        if (isGu) "QR કોડ શેર કરવામાં ભૂલ આવી." else "Could not share QR code.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                                isSharing = false
                            }
                        },
                        enabled = !isSharing && campaign.qrCodeUri.isNotBlank(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("qr_modal_share_btn")
                    ) {
                        if (isSharing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = RoyalSageGreen
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                tint = RoyalSageGreen,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "QR શેર કરો" else "Share QR",
                            color = RoyalSageGreen,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
        }
    }
}


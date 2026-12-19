package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.AppLanguage
import com.example.data.ContributionVerificationStatus
import com.example.data.FundCampaign
import com.example.data.FundCampaignStatus
import com.example.data.FundContribution
import com.example.data.FundDashboardFilter
import com.example.data.FundExpense
import com.example.domain.FundraisingHelper
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NavinAiGujaratiSerifFamily
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.viewmodel.FundraisingUiState
import com.example.viewmodel.FundraisingViewModel

private val FundGold = Color(0xFFC5A059)
private val FundGoldTrack = Color(0xFFEDE7D5)
private val FundCardBorder = Color(0xFFDCE6DF)

@Composable
fun FundraisingRootScreen(
    viewModel: FundraisingViewModel,
    language: AppLanguage,
    isAdmin: Boolean,
    currentUserName: String,
    currentUserVillage: String = "",
    currentUserId: String = "",
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var activeFilter by remember { mutableStateOf(FundDashboardFilter.ALL) }
    var showAddEditCampaignDialog by remember { mutableStateOf(false) }
    var editingCampaign by remember { mutableStateOf<FundCampaign?>(null) }
    var contributingCampaign by remember { mutableStateOf<FundCampaign?>(null) }
    var showAddEditExpenseDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<FundExpense?>(null) }
    var previewPhoto by remember { mutableStateOf<Pair<String, String>?>(null) }
    var activeQrModal by remember { mutableStateOf<Pair<FundCampaign, Long>?>(null) }
    var deletingCampaign by remember { mutableStateOf<FundCampaign?>(null) }

    val isModalOpen = showAddEditCampaignDialog || contributingCampaign != null || showAddEditExpenseDialog
    LaunchedEffect(uiState.statusMessage, uiState.errorMessage, isModalOpen) {
        if (!isModalOpen) {
            val msg = uiState.errorMessage ?: uiState.statusMessage
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearFeedback()
            }
        }
    }

    val selectedCampaign = remember(uiState.selectedCampaignId, uiState.campaigns) {
        uiState.selectedCampaignId?.let { id -> uiState.campaigns.firstOrNull { it.id == id } }
    }

    BackHandler {
        if (selectedCampaign != null) {
            viewModel.selectCampaign(null)
        } else {
            onBack()
        }
    }

    if (selectedCampaign != null) {
        val contribs = uiState.contributionsByCampaign[selectedCampaign.id].orEmpty()
        val expenses = uiState.expensesByCampaign[selectedCampaign.id].orEmpty()
        FundraisingDetailScreen(
            campaign = selectedCampaign,
            contributions = contribs,
            expenses = expenses,
            isGu = isGu,
            isAdmin = isAdmin,
            currentUserId = currentUserId,
            snackbarHostState = snackbarHostState,
            onBack = { viewModel.selectCampaign(null) },
            onContributeClick = { contributingCampaign = selectedCampaign },
            onEditCampaign = {
                editingCampaign = selectedCampaign
                showAddEditCampaignDialog = true
            },
            onToggleStatus = { viewModel.toggleCampaignStatus(selectedCampaign, isGu) },
            onDeleteCampaign = { deletingCampaign = selectedCampaign },
            onShareCampaign = {
                val msg = FundraisingHelper.buildCampaignShareText(selectedCampaign, isGu)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, msg)
                }
                context.startActivity(
                    Intent.createChooser(intent, if (isGu) "અભિયાન શેર કરો" else "Share Campaign")
                )
            },
            onVerifyContribution = { contrib, nextStatus ->
                viewModel.verifyContribution(selectedCampaign.id, contrib.id, nextStatus, isGu)
            },
            onDeleteContribution = { contrib ->
                viewModel.deleteContribution(selectedCampaign.id, contrib.id, isGu)
            },
            onOpenReceipt = { contrib ->
                viewModel.openReceipt(contrib, selectedCampaign.title)
            },
            onOpenQrModal = { activeQrModal = selectedCampaign to 0L },
            onZoomImage = { uri, title ->
                previewPhoto = uri to title
            },
            onAddExpense = {
                editingExpense = null
                showAddEditExpenseDialog = true
            },
            onEditExpense = { exp ->
                editingExpense = exp
                showAddEditExpenseDialog = true
            },
            onDeleteExpense = { exp ->
                viewModel.deleteExpense(selectedCampaign.id, exp.id, isGu)
            }
        )
    } else {
        FundraisingDashboardScreen(
            uiState = uiState,
            activeFilter = activeFilter,
            isGu = isGu,
            snackbarHostState = snackbarHostState,
            onSelectFilter = { activeFilter = it },
            onBack = onBack,
            onOpenDetails = { campaign -> viewModel.selectCampaign(campaign.id) },
            onContributeClick = { campaign -> contributingCampaign = campaign },
            onCreateCampaignClick = {
                editingCampaign = null
                showAddEditCampaignDialog = true
            }
        )
    }

    if (showAddEditCampaignDialog) {
        AddEditCampaignDialog(
            isGu = isGu,
            initial = editingCampaign,
            isBusy = uiState.isBusy,
            errorMessage = uiState.errorMessage,
            onDismiss = {
                showAddEditCampaignDialog = false
                editingCampaign = null
                viewModel.clearFeedback()
            },
            onSave = { campaign ->
                val isNewCampaign = campaign.id.isBlank()
                showAddEditCampaignDialog = false
                editingCampaign = null
                viewModel.saveCampaign(campaign, isGu)
                val toastText = if (isNewCampaign) {
                    if (isGu) "નવું ફાળો અભિયાન સફળતાપૂર્વક શરૂ થઈ ગયું!"
                    else "New fundraising campaign launched successfully!"
                } else {
                    if (isGu) "અભિયાન સફળતાપૂર્વક અપડેટ થઈ ગયું!"
                    else "Campaign updated successfully!"
                }
                Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
            }
        )
    }

    contributingCampaign?.let { target ->
        ContributionModalBottomSheet(
            campaign = target,
            isGu = isGu,
            defaultDonorName = currentUserName,
            defaultVillage = currentUserVillage,
            isBusy = uiState.isBusy,
            onDismiss = { contributingCampaign = null },
            onZoomQr = { _, amount ->
                activeQrModal = target to amount
            },
            onSubmit = { contrib ->
                viewModel.submitContribution(target, contrib, isGu) {
                    contributingCampaign = null
                    if (selectedCampaign == null) {
                        viewModel.selectCampaign(target.id)
                    }
                }
            }
        )
    }

    if (showAddEditExpenseDialog && selectedCampaign != null) {
        AddEditExpenseDialog(
            isGu = isGu,
            campaignId = selectedCampaign.id,
            recordedByDefault = currentUserName,
            initial = editingExpense,
            onDismiss = {
                showAddEditExpenseDialog = false
                editingExpense = null
            },
            onSave = { expense ->
                viewModel.saveExpense(selectedCampaign.id, expense, isGu) {
                    showAddEditExpenseDialog = false
                    editingExpense = null
                }
            }
        )
    }

    uiState.activeReceipt?.let { receiptContrib ->
        val resolvedCampaign = uiState.campaigns.firstOrNull { it.id == receiptContrib.campaignId }
        DigitalDonationReceiptDialog(
            contribution = receiptContrib,
            campaign = resolvedCampaign,
            campaignTitle = uiState.activeReceiptCampaignTitle.ifBlank { resolvedCampaign?.title.orEmpty() },
            isGu = isGu,
            onDismiss = { viewModel.dismissReceipt() }
        )
    }

    activeQrModal?.let { (qrCampaign, amount) ->
        QrCodePaymentDialog(
            campaign = qrCampaign,
            initialAmount = amount,
            isGu = isGu,
            onDismiss = { activeQrModal = null }
        )
    }

    previewPhoto?.let { (uri, title) ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = title,
            isGu = isGu,
            onDismiss = { previewPhoto = null }
        )
    }

    deletingCampaign?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingCampaign = null },
            title = {
                Text(
                    text = if (isGu) "અભિયાન ડીલીટ કરવું છે?" else "Delete Campaign?",
                    fontWeight = FontWeight.Bold,
                    color = RoyalSageGreen
                )
            },
            text = {
                Text(
                    text = if (isGu) {
                        "\"${target.title}\" અને તેની સાથે જોડાયેલ દાન/ખર્ચની વિગતો દૂર થશે."
                    } else {
                        "\"${target.title}\" and its records will be deleted."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteCampaign(target.id, isGu) { deletingCampaign = null }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "ડીલીટ કરો" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCampaign = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel", color = RoyalSageGreen)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FundraisingDashboardScreen(
    uiState: FundraisingUiState,
    activeFilter: FundDashboardFilter,
    isGu: Boolean,
    snackbarHostState: SnackbarHostState,
    onSelectFilter: (FundDashboardFilter) -> Unit,
    onBack: () -> Unit,
    onOpenDetails: (FundCampaign) -> Unit,
    onContributeClick: (FundCampaign) -> Unit,
    onCreateCampaignClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val summary = remember(uiState.campaigns) {
        FundraisingHelper.computeDashboardSummary(uiState.campaigns)
    }
    val filteredCampaigns = remember(uiState.campaigns, activeFilter, uiState.myContributedCampaignIds) {
        FundraisingHelper.filterCampaigns(uiState.campaigns, activeFilter, uiState.myContributedCampaignIds)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = if (isDark) MaterialTheme.colorScheme.background else HomeCreamBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isGu) "ફાળો / દાન" else "Fundraising & Donations",
                        fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("fundraising_back_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isGu) "પાછા જાઓ" else "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                    titleContentColor = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                )
            )
        },
        floatingActionButton = {
            val emptyAllStateVisible = filteredCampaigns.isEmpty() && activeFilter == FundDashboardFilter.ALL
            if (!emptyAllStateVisible) {
                ExtendedFloatingActionButton(
                    onClick = onCreateCampaignClick,
                    containerColor = RoyalSageGreen,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("add_campaign_fab")
                ) {
                    Text(
                        text = if (isGu) "+ નવું અભિયાન" else "+ New Campaign",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Top Summary Banner
            item {
                FundraisingSummaryBanner(
                    totalCollected = summary.totalCollected,
                    activeCount = summary.activeCampaignsCount,
                    totalDonors = summary.totalDonorsCount,
                    isGu = isGu
                )
            }

            // 2. Single-line Horizontal Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FundDashboardFilter.entries.forEach { filter ->
                        val selected = activeFilter == filter
                        Surface(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            shape = RoundedCornerShape(50),
                            color = if (selected) RoyalSageGreen else if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) RoyalSageGreen else FundGold.copy(alpha = 0.7f)
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 48.dp)
                                .testTag("fund_filter_${filter.name.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = if (isGu) filter.guLabel else filter.enLabel,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = if (selected) Color.White else if (isDark) Color.White else RoyalSageGreen,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            // 3. Campaign Cards or Empty State
            if (filteredCampaigns.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                        border = BorderStroke(1.dp, FundGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fundraising_empty_state")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Filled.VolunteerActivism,
                                contentDescription = null,
                                tint = FundGold,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = if (isGu) "હાલમાં કોઈ ફાળો અભિયાન ઉપલબ્ધ નથી" else "No fundraising campaigns found",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = if (isDark) Color.White else RoyalSageGreen,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isGu) {
                                    "નીચે '+ નવું અભિયાન' બટન દબાવીને પરિવારનું પ્રથમ સેવા અભિયાન શરૂ કરો."
                                } else {
                                    "Tap '+ New Campaign' below to launch the first community campaign."
                                },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            if (activeFilter == FundDashboardFilter.ALL) {
                                Button(
                                    onClick = onCreateCampaignClick,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalSageGreen,
                                        contentColor = Color.White
                                    ),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("empty_add_campaign_btn")
                                ) {
                                    Text(
                                        text = if (isGu) "+ નવું અભિયાન" else "+ New Campaign",
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(filteredCampaigns, key = { it.id }) { campaign ->
                    FundCampaignCard(
                        campaign = campaign,
                        isGu = isGu,
                        isDark = isDark,
                        onContributeClick = { onContributeClick(campaign) },
                        onDetailsClick = { onOpenDetails(campaign) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FundraisingSummaryBanner(
    totalCollected: Long,
    activeCount: Int,
    totalDonors: Int,
    isGu: Boolean
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.5.dp, FundGold),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("fundraising_summary_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(RoyalSageGreen, Color(0xFF143125))
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FundGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, FundGold.copy(alpha = 0.55f))
                ) {
                    Icon(
                        Icons.Filled.VolunteerActivism,
                        contentDescription = null,
                        tint = FundGold,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "કુલ એકત્રિત ફાળો" else "Total Funds Raised",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFEBD9B1),
                        maxLines = 1
                    )
                    Text(
                        text = FundraisingHelper.formatInrCurrency(totalCollected),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = FundGold.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFFEBD9B1))) {
                            append(if (isGu) "ચાલુ અભિયાન: " else "Active: ")
                        }
                        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Color.White)) {
                            append("$activeCount")
                        }
                    },
                    fontSize = 13.5.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFFEBD9B1))) {
                            append(if (isGu) "કુલ દાતાઓ: " else "Total Donors: ")
                        }
                        withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = Color.White)) {
                            append("$totalDonors")
                        }
                    },
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun FundCampaignCard(
    campaign: FundCampaign,
    isGu: Boolean,
    isDark: Boolean,
    onContributeClick: () -> Unit,
    onDetailsClick: () -> Unit
) {
    val isActive = campaign.statusEnum() == FundCampaignStatus.ACTIVE
    val progress = FundraisingHelper.computeProgressFraction(campaign.collectedAmount, campaign.targetAmount)
    val percent = FundraisingHelper.computeProgressPercent(campaign.collectedAmount, campaign.targetAmount)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
        border = BorderStroke(1.dp, if (isActive) FundGold.copy(alpha = 0.55f) else FundCardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onDetailsClick)
            .testTag("campaign_card_${campaign.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Single-line Bold Title + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = campaign.title,
                    fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (isDark) Color.White else RoyalSageGreen,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isActive) Color(0xFFE6F2EC) else Color(0xFFFAF1DC),
                    border = BorderStroke(1.dp, if (isActive) RoyalSageGreen.copy(alpha = 0.4f) else FundGold)
                ) {
                    Text(
                        text = if (isActive) campaign.statusEnum().guLabel else campaign.statusEnum().guLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isActive) RoyalSageGreen else Color(0xFF7A5C22),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }

            if (campaign.category.isNotBlank() || campaign.purpose.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        if (campaign.category.isNotBlank()) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = FundGold)) {
                                append("${campaign.category} • ")
                            }
                        }
                        append(campaign.purpose)
                    },
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Antique Gold Progress Bar + Collected vs Target
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(FundGoldTrack)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress.coerceAtLeast(if (campaign.collectedAmount > 0L) 0.04f else 0f))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(listOf(FundGold, Color(0xFFD9B66C)))
                            )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen)) {
                                append(if (isGu) "ભેગી થયેલી: " else "Collected: ")
                            }
                            withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
                                append(FundraisingHelper.formatInrCurrency(campaign.collectedAmount))
                            }
                        },
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen)) {
                                append(if (isGu) "લક્ષ્ય: " else "Target: ")
                            }
                            withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
                                append("${FundraisingHelper.formatInrCurrency(campaign.targetAmount)} ($percent%)")
                            }
                        },
                        fontSize = 12.5.sp,
                        maxLines = 1
                    )
                }
            }

            // 2-Column Equal-Width Aligned Info Row (50% Split)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isDark) Color(0xFF1A2520) else Color(0xFFF4F8F5))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen)) {
                            append(if (isGu) "દાતાઓ: " else "Donors: ")
                        }
                        withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
                            append("${campaign.donorCount}")
                        }
                    },
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen)) {
                            append(if (isGu) "છેલ્લી તારીખ: " else "End Date: ")
                        }
                        withStyle(SpanStyle(fontWeight = FontWeight.Normal)) {
                            append(campaign.endDate.ifBlank { if (isGu) "સતત" else "Ongoing" })
                        }
                    },
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            // Action Buttons: Contribute + Details / Audit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isActive) {
                    Button(
                        onClick = onContributeClick,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("contribute_btn_${campaign.id}")
                    ) {
                        Icon(Icons.Filled.VolunteerActivism, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isGu) "ફાળો આપો" else "Contribute",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                OutlinedButton(
                    onClick = onDetailsClick,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("details_btn_${campaign.id}"),
                    border = BorderStroke(1.dp, RoyalSageGreen)
                ) {
                    Text(
                        text = if (isGu) "વિગતો / હિસાબ" else "Details / Audit",
                        color = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FundraisingDetailScreen(
    campaign: FundCampaign,
    contributions: List<FundContribution>,
    expenses: List<FundExpense>,
    isGu: Boolean,
    isAdmin: Boolean,
    currentUserId: String,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onContributeClick: () -> Unit,
    onEditCampaign: () -> Unit,
    onToggleStatus: () -> Unit,
    onDeleteCampaign: () -> Unit,
    onShareCampaign: () -> Unit,
    onVerifyContribution: (FundContribution, ContributionVerificationStatus) -> Unit,
    onDeleteContribution: (FundContribution) -> Unit,
    onOpenReceipt: (FundContribution) -> Unit,
    onOpenQrModal: () -> Unit,
    onZoomImage: (String, String) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (FundExpense) -> Unit,
    onDeleteExpense: (FundExpense) -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var showAdminMenu by remember { mutableStateOf(false) }

    val canVerify = isAdmin || (currentUserId.isNotBlank() && campaign.createdBy.isNotBlank() && campaign.createdBy == currentUserId)
    val audit = remember(contributions, expenses, campaign.collectedAmount, campaign.spentAmount) {
        val computed = FundraisingHelper.computeCampaignAuditTotals(contributions, expenses)
        if (contributions.isEmpty() && campaign.collectedAmount > 0L) {
            computed.copy(
                totalCollected = campaign.collectedAmount,
                verifiedTotal = campaign.collectedAmount,
                totalSpent = maxOf(computed.totalSpent, campaign.spentAmount),
                remainingBalance = campaign.collectedAmount - maxOf(computed.totalSpent, campaign.spentAmount)
            )
        } else {
            computed
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = if (isDark) MaterialTheme.colorScheme.background else HomeCreamBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = campaign.title,
                        fontFamily = if (isGu) NavinAiGujaratiSerifFamily else InterFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("fund_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isGu) "પાછા જાઓ" else "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onShareCampaign, modifier = Modifier.testTag("fund_detail_share_btn")) {
                        Icon(Icons.Filled.Share, contentDescription = if (isGu) "અભિયાન શેર કરો" else "Share Campaign")
                    }
                    Box {
                        IconButton(
                            onClick = { showAdminMenu = true },
                            modifier = Modifier.testTag("fund_detail_more_btn")
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = if (isGu) "વિકલ્પો" else "Options")
                        }
                        DropdownMenu(expanded = showAdminMenu, onDismissRequest = { showAdminMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (isGu) "અભિયાન સુધારો" else "Edit Campaign") },
                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                onClick = {
                                    showAdminMenu = false
                                    onEditCampaign()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    val isActive = campaign.statusEnum() == FundCampaignStatus.ACTIVE
                                    Text(
                                        if (isActive) {
                                            if (isGu) "પૂર્ણ જાહેર કરો" else "Mark Completed"
                                        } else {
                                            if (isGu) "ફરી ચાલુ કરો" else "Mark Active"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Filled.CheckCircle, contentDescription = null) },
                                onClick = {
                                    showAdminMenu = false
                                    onToggleStatus()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(if (isGu) "ડીલીટ કરો" else "Delete", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showAdminMenu = false
                                    onDeleteCampaign()
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                    titleContentColor = if (isDark) RoyalSageGreenDarkAccent else RoyalSageGreen
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Campaign Detail Progress & Payment Quick Card
            item {
                val collected = if (contributions.isEmpty()) campaign.collectedAmount else audit.verifiedTotal
                val progress = FundraisingHelper.computeProgressFraction(collected, campaign.targetAmount)
                val pct = FundraisingHelper.computeProgressPercent(collected, campaign.targetAmount)
                val isActive = campaign.statusEnum() == FundCampaignStatus.ACTIVE

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                    border = BorderStroke(1.2.dp, FundGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = campaign.category.ifBlank { if (isGu) "સમાજ સેવા" else "Community" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = FundGold,
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isActive) Color(0xFFE6F2EC) else Color(0xFFFAF1DC)
                            ) {
                                Text(
                                    text = if (isGu) campaign.statusEnum().guLabel else campaign.statusEnum().enLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalSageGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (campaign.purpose.isNotBlank()) {
                            Text(
                                text = campaign.purpose,
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(11.dp)
                                .clip(RoundedCornerShape(50))
                                .background(FundGoldTrack)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.coerceAtLeast(if (collected > 0L) 0.04f else 0f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(FundGold, Color(0xFFD9B66C))))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                                        append(if (isGu) "ભેગી થયેલી: " else "Collected: ")
                                    }
                                    append(FundraisingHelper.formatInrCurrency(collected))
                                },
                                fontSize = 13.sp
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                                        append(if (isGu) "લક્ષ્ય: " else "Target: ")
                                    }
                                    append("${FundraisingHelper.formatInrCurrency(campaign.targetAmount)} ($pct%)")
                                },
                                fontSize = 13.sp
                            )
                        }

                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                                        append(if (isGu) "ચકાસાયેલ દાતાઓ: " else "Verified Donors: ")
                                    }
                                    val verifiedDonors = if (contributions.isEmpty()) campaign.donorCount else audit.verifiedCount
                                    append("$verifiedDonors")
                                },
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                                        append(if (isGu) "છેલ્લી તારીખ: " else "End Date: ")
                                    }
                                    append(campaign.endDate.ifBlank { if (isGu) "સતત" else "Ongoing" })
                                },
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (audit.pendingCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFFEF3C7),
                                border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("detail_pending_summary_pill")
                            ) {
                                Text(
                                    text = if (isGu) {
                                        "⏳ ચકાસણી બાકી (Pending): ${FundraisingHelper.formatInrCurrency(audit.pendingTotal)} (${audit.pendingCount} દાન)"
                                    } else {
                                        "⏳ Pending Verification: ${FundraisingHelper.formatInrCurrency(audit.pendingTotal)} (${audit.pendingCount})"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        if (campaign.upiId.isNotBlank() || campaign.qrCodeUri.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (campaign.upiId.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(campaign.upiId))
                                            Toast.makeText(
                                                context,
                                                if (isGu) "UPI ID કોપી થઈ ગયો!" else "UPI ID copied!",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        border = BorderStroke(1.dp, AntiqueGoldSafe())
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(campaign.upiId, color = RoyalSageGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (campaign.qrCodeUri.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = onOpenQrModal,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("detail_view_qr_btn"),
                                        border = BorderStroke(1.dp, RoyalSageGreen)
                                    ) {
                                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isGu) "QR જુઓ" else "View QR", color = RoyalSageGreen)
                                    }
                                }
                            }
                        }

                        if (isActive) {
                            Button(
                                onClick = onContributeClick,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("detail_contribute_btn")
                            ) {
                                Icon(Icons.Filled.VolunteerActivism, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isGu) "ફાળો આપો" else "Contribute Now",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // 2 Transparency Tabs: દાતાઓની યાદી (Donors List) | હિસાબ / ખર્ચ (Expenses & Audit)
            item {
                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
                    contentColor = RoyalSageGreen
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        modifier = Modifier.testTag("tab_donors_list"),
                        text = {
                            Text(
                                text = if (isGu) "દાતાઓની યાદી (${contributions.size})" else "Donors (${contributions.size})",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        modifier = Modifier.testTag("tab_expenses_audit"),
                        text = {
                            Text(
                                text = if (isGu) "હિસાબ / ખર્ચ (${expenses.size})" else "Expenses (${expenses.size})",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }

            if (selectedTabIndex == 0) {
                if (contributions.isEmpty()) {
                    item {
                        EmptySubListCard(
                            text = if (isGu) "હજુ સુધી કોઈ દાન નોંધાયું નથી. પ્રથમ દાતા બનો! 🙏"
                            else "No contributions recorded yet. Be the first to contribute! 🙏"
                        )
                    }
                } else {
                    items(contributions, key = { it.id }) { contrib ->
                        DonorContributionCard(
                            contribution = contrib,
                            isGu = isGu,
                            canVerify = canVerify,
                            isAdmin = isAdmin,
                            isDark = isDark,
                            onOpenReceipt = { onOpenReceipt(contrib) },
                            onViewScreenshot = {
                                onZoomImage(contrib.receiptImageUri, if (isGu) "પેમેન્ટ સ્ક્રીનશોટ" else "Payment Screenshot")
                            },
                            onToggleVerify = {
                                val next = if (contrib.verificationEnum() == ContributionVerificationStatus.VERIFIED) {
                                    ContributionVerificationStatus.PENDING
                                } else {
                                    ContributionVerificationStatus.VERIFIED
                                }
                                onVerifyContribution(contrib, next)
                            },
                            onDelete = { onDeleteContribution(contrib) }
                        )
                    }
                }
            } else {
                // Tab 1: Audit Summary + Add Expense (Admin) + Itemized Expenses
                item {
                    AuditTotalsCard(
                        totalCollected = audit.verifiedTotal,
                        verifiedCount = audit.verifiedCount,
                        pendingTotal = audit.pendingTotal,
                        pendingCount = audit.pendingCount,
                        totalSpent = audit.totalSpent,
                        remainingBalance = audit.remainingBalance,
                        isGu = isGu,
                        isDark = isDark
                    )
                }
                if (isAdmin) {
                    item {
                        Button(
                            onClick = onAddExpense,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalSageGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("add_expense_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = FundGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isGu) "ખર્ચ ઉમેરો" else "Add Expense",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (expenses.isEmpty()) {
                    item {
                        EmptySubListCard(
                            text = if (isGu) "હજુ સુધી કોઈ ખર્ચની એન્ટ્રી ઉમેરાઈ નથી."
                            else "No expense entries recorded yet."
                        )
                    }
                } else {
                    items(expenses, key = { it.id }) { expense ->
                        ExpenseItemCard(
                            expense = expense,
                            isGu = isGu,
                            isAdmin = isAdmin,
                            isDark = isDark,
                            onViewBill = {
                                onZoomImage(expense.billPhotoUri, if (isGu) "ખર્ચ બિલ ફોટો" else "Expense Bill")
                            },
                            onEdit = { onEditExpense(expense) },
                            onDelete = { onDeleteExpense(expense) }
                        )
                    }
                }
            }
        }
    }
}

private fun AntiqueGoldSafe() = Color(0xFFC5A059)

@Composable
private fun DonorContributionCard(
    contribution: FundContribution,
    isGu: Boolean,
    canVerify: Boolean,
    isAdmin: Boolean,
    isDark: Boolean,
    onOpenReceipt: () -> Unit,
    onViewScreenshot: () -> Unit,
    onToggleVerify: () -> Unit,
    onDelete: () -> Unit
) {
    val isVerified = contribution.verificationEnum() == ContributionVerificationStatus.VERIFIED
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
        border = BorderStroke(1.dp, FundCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("donor_card_${contribution.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = contribution.displayDonorName(isGu),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isDark) Color.White else RoyalSageGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isVerified) Color(0xFFE6F4EA) else Color(0xFFFEF3C7)
                ) {
                    Text(
                        text = if (isGu) contribution.verificationEnum().guLabel else contribution.verificationEnum().enLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isVerified) Color(0xFF137333) else Color(0xFF92400E),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                            append(if (isGu) "રકમ: " else "Amount: ")
                        }
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF15803D))) {
                            append(FundraisingHelper.formatInrCurrency(contribution.amount))
                        }
                    },
                    fontSize = 13.5.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                            append(if (isGu) "તારીખ: " else "Date: ")
                        }
                        append(contribution.contributionDate)
                    },
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }

            if (!contribution.anonymous && contribution.villageOrCity.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                            append(if (isGu) "ગામ / શહેર: " else "Location: ")
                        }
                        append(contribution.villageOrCity)
                    },
                    fontSize = 12.5.sp
                )
            }
            if (contribution.utrNumber.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                            append(if (isGu) "UTR / ટ્રાન્ઝેક્શન ID: " else "UTR / Ref ID: ")
                        }
                        append(contribution.utrNumber.trim())
                    },
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("donor_utr_${contribution.id}")
                )
            }
            if (contribution.note.isNotBlank()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                            append(if (isGu) "નોંધ: " else "Note: ")
                        }
                        append(contribution.note)
                    },
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onOpenReceipt,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("view_receipt_btn_${contribution.id}"),
                    border = BorderStroke(1.dp, FundGold)
                ) {
                    Icon(Icons.Filled.ReceiptLong, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (isGu) "રસીદ" else "Receipt", color = RoyalSageGreen, fontSize = 12.5.sp)
                }

                if (contribution.receiptImageUri.isNotBlank()) {
                    OutlinedButton(
                        onClick = onViewScreenshot,
                        modifier = Modifier.heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, RoyalSageGreen.copy(alpha = 0.4f))
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isGu) "ફોટો" else "Photo", color = RoyalSageGreen, fontSize = 12.5.sp)
                    }
                }

                Spacer(Modifier.weight(1f))

                if (canVerify) {
                    IconButton(
                        onClick = onToggleVerify,
                        modifier = Modifier.testTag("verify_contrib_btn_${contribution.id}")
                    ) {
                        Icon(
                            imageVector = if (isVerified) Icons.Filled.Verified else Icons.Filled.CheckCircle,
                            contentDescription = if (isVerified) {
                                if (isGu) "ચકાસાયેલ બદલો" else "Mark Pending"
                            } else {
                                if (isGu) "✓ Verified કરો" else "Verify Payment"
                            },
                            tint = Color(0xFF15803D)
                        )
                    }
                }
                if (isAdmin) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_contrib_btn_${contribution.id}")
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = if (isGu) "ડીલીટ કરો" else "Delete",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuditTotalsCard(
    totalCollected: Long,
    verifiedCount: Int,
    pendingTotal: Long,
    pendingCount: Int,
    totalSpent: Long,
    remainingBalance: Long,
    isGu: Boolean,
    isDark: Boolean
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF19241E) else Color(0xFFF6F9F7),
        border = BorderStroke(1.dp, FundGold),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("audit_totals_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AuditStatColumn(
                    label = if (isGu) "ચકાસાયેલ ($verifiedCount)" else "Verified ($verifiedCount)",
                    value = FundraisingHelper.formatInrCurrency(totalCollected),
                    valueColor = RoyalSageGreen,
                    modifier = Modifier.weight(1f)
                )
                AuditStatColumn(
                    label = if (isGu) "કુલ ખર્ચ" else "Total Spent",
                    value = FundraisingHelper.formatInrCurrency(totalSpent),
                    valueColor = Color(0xFFB45309),
                    modifier = Modifier.weight(1f)
                )
                AuditStatColumn(
                    label = if (isGu) "બાકી સિલક" else "Balance",
                    value = FundraisingHelper.formatInrCurrency(remainingBalance),
                    valueColor = if (remainingBalance >= 0L) Color(0xFF15803D) else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }
            if (pendingCount > 0) {
                HorizontalDivider(color = FundGold.copy(alpha = 0.35f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audit_pending_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) "⏳ ચકાસણી બાકી (Pending — કુલ રકમમાં ગણાય નથી):" else "⏳ Pending (excluded from confirmed total):",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF92400E),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${FundraisingHelper.formatInrCurrency(pendingTotal)} ($pendingCount)",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuditStatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun ExpenseItemCard(
    expense: FundExpense,
    isGu: Boolean,
    isAdmin: Boolean,
    isDark: Boolean,
    onViewBill: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
        border = BorderStroke(1.dp, FundCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("expense_card_${expense.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = expense.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (isDark) Color.White else RoyalSageGreen,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = FundraisingHelper.formatInrCurrency(expense.amount),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFFB45309)
                )
            }

            if (expense.description.isNotBlank()) {
                Text(
                    text = expense.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                            append(if (isGu) "તારીખ: " else "Date: ")
                        }
                        append(expense.expenseDate)
                    },
                    fontSize = 12.5.sp,
                    modifier = Modifier.weight(1f)
                )
                if (expense.recordedByName.isNotBlank()) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = RoyalSageGreen)) {
                                append(if (isGu) "નોંધનાર: " else "By: ")
                            }
                            append(expense.recordedByName)
                        },
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (expense.billPhotoUri.isNotBlank() || isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (expense.billPhotoUri.isNotBlank()) {
                        OutlinedButton(
                            onClick = onViewBill,
                            modifier = Modifier.heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, FundGold)
                        ) {
                            Icon(Icons.Filled.Image, contentDescription = null, tint = RoyalSageGreen, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(if (isGu) "બિલ જુઓ" else "View Bill", color = RoyalSageGreen, fontSize = 12.5.sp)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (isAdmin) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = if (isGu) "સુધારો" else "Edit", tint = RoyalSageGreen)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = if (isGu) "ડીલીટ કરો" else "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySubListCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, FundCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(20.dp),
            textAlign = TextAlign.Center,
            fontSize = 13.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

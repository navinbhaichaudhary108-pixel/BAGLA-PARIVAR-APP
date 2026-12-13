package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import com.example.ui.components.VamshvrukshIcons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.SyncDiagnosticsState
import com.example.data.SyncStatus
import com.example.data.UpdateCheckResult
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.domain.UpcomingCelebration
import com.example.ui.components.LiveSyncStatusPill
import com.example.ui.components.LocationPinAccentColor
import com.example.ui.components.MapPinIcon
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepInk
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.HomeActionGreen
import com.example.ui.theme.HomeActionRed
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeCardWhite
import com.example.ui.theme.HomeCreamBackground
import com.example.ui.theme.HomeHeroGoldTitle
import com.example.ui.theme.HomeMutedGray
import com.example.ui.theme.HomePrideAmberBg
import com.example.ui.theme.HomePrideAmberBorder
import com.example.ui.theme.HomePrideAmberText
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.ui.theme.RoyalMaroon
import com.example.ui.theme.TiroDevanagariSanskritFamily
import com.example.ui.theme.homeHeritageFontFamily
import com.example.ui.theme.notionHeadingFontFamily
import com.example.viewmodel.WishUiState
import java.util.Locale

@Composable
fun HomeScreen(
    language: AppLanguage,
    darkTheme: Boolean,
    isLocalMode: Boolean,
    userName: String,
    onUpdatePersonalName: (String) -> Unit = {},
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    businesses: List<FamilyBusiness>,
    communityRecords: List<CommunityRecord>,
    branches: List<String>,
    updateResult: UpdateCheckResult,
    updateDismissed: Boolean,
    wishState: WishUiState,
    fontScale: Float,
    onChangeFontScale: (Float) -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onDismissUpdate: () -> Unit,
    onGenerateWish: (String, Boolean) -> Unit,
    onResetWish: () -> Unit,
    onOpenMember: (String) -> Unit,
    onOpenHub: (HubSection) -> Unit,
    onOpenEcosystemHub: (EcosystemHubType) -> Unit,
    onOpenPrivateModule: (PrivateModuleType) -> Unit,
    onOpenDigitalIdCard: () -> Unit,
    onOpenFamilyProfiles: () -> Unit,
    onNavigateToDirectory: () -> Unit,
    onNavigateToTree: () -> Unit,
    onOpenRelationshipFinder: () -> Unit = {},
    onAddNewMember: () -> Unit = {},
    onNavigateToBusiness: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToEvents: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onOpenAppCreator: () -> Unit = {},
    onOpenAiAgent: () -> Unit = {},
    syncDiagnostics: SyncDiagnosticsState = SyncDiagnosticsState(
        status = if (isLocalMode) SyncStatus.LOCAL_ONLY else SyncStatus.ONLINE_SYNCED
    )
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showPersonalNameDialog by remember { mutableStateOf(false) }
    var activeWishTarget by remember { mutableStateOf<UpcomingCelebration?>(null) }
    var universalQuery by remember { mutableStateOf("") }

    val bloodDonorCount = remember(members) {
        members.count { !it.isDeceased && it.bloodGroup != "UNKNOWN" && it.bloodGroup.isNotBlank() }
    }
    val upcomingCelebrations = remember(members) {
        FamilyInsightsHelper.upcomingCelebrations(members).take(5)
    }
    val prideRecords = remember(communityRecords) {
        communityRecords.filter { it.moduleType == "PRIDE_VIP" }
    }

    // Live Universal Search across Members, Businesses, Events, and Community Ecosystem Records
    val trimmedQuery = universalQuery.trim().lowercase()
    val matchedMembers = remember(trimmedQuery, members) {
        if (trimmedQuery.isEmpty()) emptyList()
        else members.filter { m ->
            m.fullName.lowercase().contains(trimmedQuery) ||
                m.gujaratiName.lowercase().contains(trimmedQuery) ||
                m.memberCode.lowercase().contains(trimmedQuery) ||
                m.village.lowercase().contains(trimmedQuery) ||
                m.city.lowercase().contains(trimmedQuery) ||
                m.profession.lowercase().contains(trimmedQuery) ||
                m.bloodGroup.lowercase().contains(trimmedQuery) ||
                m.phone.contains(trimmedQuery)
        }.take(5)
    }
    val matchedBusinesses = remember(trimmedQuery, businesses) {
        if (trimmedQuery.isEmpty()) emptyList()
        else businesses.filter { b ->
            b.businessName.lowercase().contains(trimmedQuery) ||
                b.ownerName.lowercase().contains(trimmedQuery) ||
                b.category.lowercase().contains(trimmedQuery) ||
                b.city.lowercase().contains(trimmedQuery)
        }.take(4)
    }
    val matchedEvents = remember(trimmedQuery, events) {
        if (trimmedQuery.isEmpty()) emptyList()
        else events.filter { e ->
            e.title.lowercase().contains(trimmedQuery) ||
                e.gujaratiTitle.lowercase().contains(trimmedQuery) ||
                e.location.lowercase().contains(trimmedQuery)
        }.take(4)
    }
    val matchedCommunity = remember(trimmedQuery, communityRecords) {
        if (trimmedQuery.isEmpty()) emptyList()
        else communityRecords.filter { r ->
            r.moduleType in listOf("PRIDE_VIP", "HERITAGE_STORY", "BAL_GOKUL") && (
                r.title.lowercase().contains(trimmedQuery) ||
                    r.gujaratiTitle.lowercase().contains(trimmedQuery) ||
                    r.category.lowercase().contains(trimmedQuery) ||
                    r.details.lowercase().contains(trimmedQuery)
                )
        }.take(4)
    }

    activeWishTarget?.let { target ->
        val targetName = target.member.displayName(language)
        AlertDialog(
            onDismissRequest = {
                activeWishTarget = null
                onResetWish()
            },
            icon = {
                Surface(
                    color = Color(0xFF1B873F),
                    shape = CircleShape,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Navin AI",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            },
            title = {
                Text(
                    text = if (target.isBirthday) {
                        if (isGu) "જન્મદિવસ શુભેચ્છા • $targetName" else "Birthday Wish • $targetName"
                    } else {
                        if (isGu) "લગ્ન વર્ષગાંઠ શુભેચ્છા • $targetName" else "Anniversary Wish • $targetName"
                    }
                )
            },
            text = {
                when (wishState) {
                    is WishUiState.Idle, is WishUiState.Loading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                            Text(
                                text = if (isGu) "નવીન AI શુભેચ્છા સંદેશ બનાવી રહ્યું છે..."
                                else "Navin AI is crafting a heartfelt wish...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    is WishUiState.Success -> {
                        Text(text = wishState.text, style = MaterialTheme.typography.bodyMedium)
                    }
                    is WishUiState.Error -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = wishState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            OutlinedButton(onClick = { onGenerateWish(targetName, target.isBirthday) }) {
                                Text(if (isGu) "ફરી પ્રયાસ કરો" else "Retry")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (wishState is WishUiState.Success) {
                    Button(
                        onClick = { ContactAndExportHelpers.shareText(context, "Navin AI Wish", wishState.text) },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                        modifier = Modifier.testTag("share_ai_wish_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isGu) "શેર કરો" else "Share")
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (wishState is WishUiState.Success) {
                        TextButton(onClick = { onGenerateWish(targetName, target.isBirthday) }) {
                            Text(if (isGu) "નવો બનાવો" else "Regenerate")
                        }
                    }
                    TextButton(onClick = {
                        activeWishTarget = null
                        onResetWish()
                    }) {
                        Text(if (isGu) "બંધ કરો" else "Close")
                    }
                }
            }
        )
    }

    if (showUpdateDialog && updateResult.latestRelease != null) {
        val rel = updateResult.latestRelease
        AlertDialog(
            onDismissRequest = { if (!updateResult.mandatoryUpdate) showUpdateDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = "App Update",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    if (isGu) "નવું વર્ઝન ઉપલબ્ધ (v${rel.versionName})"
                    else "Update Available (v${rel.versionName})"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isGu) {
                            "હાલનું વર્ઝન: v${updateResult.installedVersionName} → નવું વર્ઝન: v${rel.versionName}"
                        } else {
                            "Installed: v${updateResult.installedVersionName} → Latest: v${rel.versionName}"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                    if (rel.releaseNotes.isNotBlank()) {
                        Text(rel.releaseNotes, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        val safeUrl = ContactAndExportHelpers.sanitizeHttpsUrl(rel.apkUrl)
                        if (safeUrl != null) {
                            ContactAndExportHelpers.openExternalWebUrl(context, safeUrl)
                        }
                    }
                ) {
                    Text(if (isGu) "હમણાં અપડેટ કરો" else "Update Now")
                }
            },
            dismissButton = {
                if (!updateResult.mandatoryUpdate) {
                    TextButton(onClick = {
                        showUpdateDialog = false
                        onDismissUpdate()
                    }) {
                        Text(if (isGu) "પછી યાદ અપાવો" else "Remind Me Later")
                    }
                }
            }
        )
    }

    val homeFont = homeHeritageFontFamily(isGu)
    val todayPanchangPair = remember { ContactAndExportHelpers.formatTodayGujaratiAndEnglish() }
    val genericNames = remember {
        setOf(
            "બગલા પરિવાર સભ્ય", "બગલા પરિવારના સભ્ય", "બગલા સભ્ય", "પરિવાર સભ્ય",
            "bagla parivar member", "family member", "bagla member"
        )
    }
    val displayUserName = remember(userName, members, isGu) {
        val cleaned = userName.trim().takeIf { it.isNotBlank() && it.lowercase() !in genericNames }
            ?: members.firstOrNull()?.displayName(language)?.trim()?.takeIf { it.isNotBlank() }
            ?: ""
        if (cleaned.isBlank()) {
            if (isGu) "તમારું નામ" else "Your Name"
        } else {
            cleaned.split(Regex("\\s+")).joinToString(" ") { word ->
                word.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
                }
            }
        }
    }

    if (showPersonalNameDialog) {
        var draftPersonalName by remember(displayUserName) {
            mutableStateOf(
                if (displayUserName == "તમારું નામ" || displayUserName == "Your Name") "" else displayUserName
            )
        }
        AlertDialog(
            onDismissRequest = { showPersonalNameDialog = false },
            title = {
                Text(
                    text = if (isGu) "તમારું વ્યક્તિગત નામ" else "Your Personal Name",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isGu) {
                            "હોમ સ્ક્રીન પર 'જય શ્રી કૃષ્ણ' પછી દેખાતું તમારું વ્યક્તિગત નામ અહીં લખો:"
                        } else {
                            "Enter your personal name to display after 'Jay Shri Krishna' on the Home screen:"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = draftPersonalName,
                        onValueChange = { draftPersonalName = it },
                        singleLine = true,
                        label = { Text(if (isGu) "તમારું નામ (ગુજરાતી / English)" else "Your Name") },
                        placeholder = { Text(if (isGu) "દા.ત. નવીનભાઈ ચૌધરી" else "e.g. Navin Chaudhary") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("personal_name_input")
                    )
                    if (members.isNotEmpty()) {
                        Text(
                            text = if (isGu) "અથવા પરિવારમાંથી તમારું નામ પસંદ કરો:" else "Or pick from family members:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            members.take(4).forEach { m ->
                                val mName = m.displayName(language)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { draftPersonalName = mName }
                                ) {
                                    Text(
                                        text = mName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePersonalName(draftPersonalName.trim())
                        showPersonalNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                    modifier = Modifier.testTag("save_personal_name_button")
                ) {
                    Text(if (isGu) "સેવ કરો" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPersonalNameDialog = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
    val screenBackground = if (darkTheme) MaterialTheme.colorScheme.background else HomeCreamBackground
    val whiteCardBg = if (darkTheme) MaterialTheme.colorScheme.surface else HomeCardWhite
    val subtleCardBorder = if (darkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else HomeCardBorder
    val mutedSubtitleColor = if (darkTheme) MaterialTheme.colorScheme.onSurfaceVariant else HomeMutedGray

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(screenBackground),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 90.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Royal Heritage Hero Banner Card — Clean Edge-to-Edge Photo & Refined Cultural Typography
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_hero_banner_card"),
                shape = RoundedCornerShape(20.dp),
                border = null,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10.2f)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    // Clean edge-to-edge banyan-tree courtyard family photo
                    Image(
                        painter = painterResource(id = R.drawable.img_home_hero_banyan),
                        contentDescription = if (isGu) "બગલા પરિવાર હોમ બેનર" else "Bagla Parivar Home Banner",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    // Gentle top scrim keeping warm daylight ambiance bright across the banyan canopy
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color(15, 12, 8).copy(alpha = 0.46f),
                                        0.26f to Color(15, 12, 8).copy(alpha = 0.14f),
                                        0.40f to Color.Transparent
                                    )
                                )
                            )
                    )

                    // Smooth, natural vignette gradient ONLY across the bottom 32% of the photo
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.0f to Color.Transparent,
                                        0.68f to Color.Transparent,
                                        0.824f to Color(15, 12, 8).copy(alpha = 0.45f),
                                        1.0f to Color(15, 12, 8).copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )

                    // Top Header Row: Logo + Title/Welcome Subtitle + Theme/Language Frosted Controls
                    val frostedGlassBrush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF4B3726).copy(alpha = 0.86f),
                            Color(0xFF2E2016).copy(alpha = 0.90f)
                        )
                    )
                    val frostedBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f))
                    val goldenIconTint = Color(0xFFF7C948)

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(1.8.dp, Color(0xFFD4AF37)),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(46.dp)
                                .testTag("home_banner_app_logo")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                                    contentDescription = if (isGu) "બગલા પરિવાર લોગો" else "Bagla Parivar Logo",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        val heroTitleText = if (isGu) "બગલા પરિવાર" else "Bagla Parivar"
                        val heroTitleFont = notionHeadingFontFamily(isGu)

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = heroTitleText,
                                style = TextStyle(
                                    fontFamily = heroTitleFont,
                                    fontSize = 20.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp,
                                    color = Color(0xFFF7D786),
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.85f),
                                        offset = Offset(0f, 2f),
                                        blurRadius = 5f
                                    )
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGu) "જય શ્રી કૃષ્ણ, $displayUserName" else "Jay Shri Krishna, $displayUserName",
                                style = TextStyle(
                                    fontFamily = homeFont,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.2.sp,
                                    color = Color(0xFFFFF7E6),
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.78f),
                                        offset = Offset(0f, 1.5f),
                                        blurRadius = 4f
                                    )
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clickable { showPersonalNameDialog = true }
                                    .testTag("home_personal_greeting_name")
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = frostedBorder,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(frostedGlassBrush)
                                    .clickable(onClick = onToggleTheme)
                                    .testTag("theme_toggle_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                        contentDescription = if (isGu) "લાઈટ / ડાર્ક મોડ બદલો" else "Toggle Light or Dark Mode",
                                        tint = goldenIconTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                border = frostedBorder,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(frostedGlassBrush)
                                    .clickable(onClick = onToggleLanguage)
                                    .testTag("language_toggle_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Translate,
                                        contentDescription = if (isGu) "ભાષા બદલો" else "Switch Language",
                                        tint = goldenIconTint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isGu) "EN" else "ગુ",
                                        style = TextStyle(
                                            fontFamily = if (isGu) InterFontFamily else NotoSansGujaratiFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 0.2.sp,
                                            color = Color.White
                                        ),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // Bottom Compact Royal Plaque Composition: ✦ ─── ✵ वसुधैव कुटुम्बकम् ✵ ─── ✦, Date & Tagline
                    val mottoDropShadow = remember {
                        Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 2f),
                            blurRadius = 5f
                        )
                    }
                    val secondaryDropShadow = remember {
                        Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 1f),
                            blurRadius = 4f
                        )
                    }
                    val leftRuleBrush = remember {
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFE6BD56).copy(alpha = 0.65f), Color(0xFFF8D988))
                        )
                    }
                    val rightRuleBrush = remember {
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFFF8D988), Color(0xFFE6BD56).copy(alpha = 0.65f))
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "✦",
                                style = TextStyle(
                                    fontSize = 8.sp,
                                    color = Color(0xFFF8D988),
                                    shadow = mottoDropShadow
                                )
                            )
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(1.dp)
                                    .background(leftRuleBrush)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "✵",
                                style = TextStyle(
                                    fontSize = 9.sp,
                                    color = Color(0xFFF8D988),
                                    shadow = mottoDropShadow
                                )
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "वसुधैव कुटुम्बकम्",
                                style = TextStyle(
                                    fontFamily = TiroDevanagariSanskritFamily,
                                    fontSize = 15.5.sp,
                                    lineHeight = 19.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.35.sp,
                                    color = Color(0xFFF8D988),
                                    shadow = mottoDropShadow
                                ),
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "✵",
                                style = TextStyle(
                                    fontSize = 9.sp,
                                    color = Color(0xFFF8D988),
                                    shadow = mottoDropShadow
                                )
                            )
                            Spacer(Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(1.dp)
                                    .background(rightRuleBrush)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "✦",
                                style = TextStyle(
                                    fontSize = 8.sp,
                                    color = Color(0xFFF8D988),
                                    shadow = mottoDropShadow
                                )
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (isGu) todayPanchangPair.first else todayPanchangPair.second,
                            style = TextStyle(
                                fontFamily = homeFont,
                                fontSize = 10.sp,
                                lineHeight = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.2.sp,
                                fontFeatureSettings = "tnum",
                                color = Color(0xFFEAE4D3),
                                shadow = secondaryDropShadow
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "◆",
                                style = TextStyle(
                                    fontSize = 6.5.sp,
                                    color = Color(0xFFE6BD56),
                                    shadow = secondaryDropShadow
                                )
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isGu) "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો" else "One Family – One Identity – One Digital Heritage",
                                style = TextStyle(
                                    fontFamily = notionHeadingFontFamily(isGu),
                                    fontSize = 11.sp,
                                    lineHeight = 14.8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.2.sp,
                                    color = Color(0xFFFFFFFF),
                                    shadow = secondaryDropShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "◆",
                                style = TextStyle(
                                    fontSize = 6.5.sp,
                                    color = Color(0xFFE6BD56),
                                    shadow = secondaryDropShadow
                                )
                            )
                        }
                    }
                }
            }
        }

        // 2. Sleek 50dp Universal Search Bar (16dp Horizontal Padding, Vertically Centered Icon & Single-Line Placeholder)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                color = whiteCardBg,
                border = BorderStroke(1.dp, subtleCardBorder),
                shadowElevation = if (darkTheme) 1.dp else 1.5.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = if (isGu) "શોધો" else "Search",
                        tint = mutedSubtitleColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (universalQuery.isEmpty()) {
                            Text(
                                text = if (isGu) "સભ્ય, બ્લડ ગ્રુપ, ગામ શોધો..."
                                else "Search member, blood group, village...",
                                style = TextStyle(
                                    fontFamily = homeFont,
                                    fontSize = 14.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.2.sp,
                                    color = mutedSubtitleColor
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = universalQuery,
                            onValueChange = { universalQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = homeFont,
                                fontSize = 14.sp,
                                lineHeight = 19.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.2.sp,
                                color = if (darkTheme) MaterialTheme.colorScheme.onSurface else DeepInk
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_universal_search")
                        )
                    }
                    if (universalQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { universalQuery = "" },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isGu) "સાફ કરો" else "Clear",
                                tint = mutedSubtitleColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (trimmedQuery.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val totalHits = matchedMembers.size + matchedBusinesses.size + matchedEvents.size + matchedCommunity.size
                        Text(
                            text = if (isGu) "શોધ પરિણામો ($totalHits)" else "Search Results ($totalHits)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (totalHits == 0) {
                            Text(
                                text = if (isGu) "કોઈ મેળ ખાતી માહિતી મળી નથી. નવીન AI ને પણ પૂછી શકો છો."
                                else "No direct matches found. Try asking Navin AI.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            matchedMembers.forEach { m ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenMember(m.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.displayName(language), fontWeight = FontWeight.SemiBold)
                                            val mLoc = m.primaryLocation()
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (mLoc.isNotBlank()) {
                                                    MapPinIcon(size = 13.dp, tint = LocationPinAccentColor)
                                                }
                                                Text(
                                                    listOf(mLoc, m.bloodGroup, m.profession.ifBlank { m.branchName })
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" • "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (isGu) "સભ્ય" else "Member",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            matchedBusinesses.forEach { b ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToBusiness() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(b.businessName, fontWeight = FontWeight.SemiBold)
                                            Text("${b.category} • ${b.city}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            text = if (isGu) "બિઝનેસ" else "Business",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                            matchedEvents.forEach { ev ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onNavigateToEvents() }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ev.displayTitle(language), fontWeight = FontWeight.SemiBold)
                                            Text("${ev.eventDate} • ${ev.location}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            text = if (isGu) "પ્રસંગ" else "Event",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                            matchedCommunity.forEach { rec ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            when (rec.moduleType) {
                                                "PRIDE_VIP" -> onOpenEcosystemHub(EcosystemHubType.FAMILY_PRIDE)
                                                else -> onOpenEcosystemHub(EcosystemHubType.HERITAGE_BAL_GOKUL)
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(rec.displayTitle(language), fontWeight = FontWeight.SemiBold)
                                            Text(rec.category, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(
                                            text = if (isGu) "સેવા" else "Hub",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // OTA Update Notification Card
        if (updateResult.updateAvailable && updateResult.latestRelease != null && (!updateDismissed || updateResult.mandatoryUpdate)) {
            item {
                val rel = updateResult.latestRelease
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SystemUpdate,
                                contentDescription = "Update Available",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGu) "નવું અપડેટ ઉપલબ્ધ છે: v${rel.versionName}"
                                    else "New App Update Available: v${rel.versionName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = rel.releaseNotes.ifBlank {
                                        if (isGu) "નવા સુધારાઓ અને સુરક્ષા અપડેટ સાથે." else "Includes latest improvements."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showUpdateDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                                modifier = Modifier.testTag("home_update_now_button")
                            ) {
                                Text(if (isGu) "અપડેટ જુઓ" else "Update Now")
                            }
                            if (!updateResult.mandatoryUpdate) {
                                OutlinedButton(onClick = onDismissUpdate) {
                                    Text(if (isGu) "પછી" else "Later")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Primary Action Buttons Row: Navin AI (#15803D) & ઈમરજન્સી SOS (#DC2626)
        item {
            val actionCardHeight = 82.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(actionCardHeight)
                        .clickable(onClick = onNavigateToAi)
                        .testTag("home_sarthi_ai_hero"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = HomeActionGreen),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.20f),
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Navin AI",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Navin AI",
                                style = TextStyle(
                                    fontFamily = InterFontFamily,
                                    fontSize = 16.sp,
                                    lineHeight = 21.6.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.2.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGu) "AI માર્ગદર્શક" else "AI Assistant",
                                style = TextStyle(
                                    fontFamily = homeFont,
                                    fontSize = 12.sp,
                                    lineHeight = 16.2.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.2.sp,
                                    color = Color.White.copy(alpha = 0.90f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(actionCardHeight)
                        .clickable { onOpenHub(HubSection.SOS_CENTER) }
                        .testTag("home_emergency_sos_hero"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = HomeActionRed),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.20f),
                            shape = CircleShape,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Emergency,
                                    contentDescription = "Emergency SOS",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isGu) "ઈમરજન્સી SOS" else "Emergency SOS",
                                style = TextStyle(
                                    fontFamily = homeFont,
                                    fontSize = 14.5.sp,
                                    lineHeight = 19.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.1.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isGu) "તાત્કાલિક મદદ" else "Urgent Help",
                                style = TextStyle(
                                    fontFamily = homeFont,
                                    fontSize = 12.sp,
                                    lineHeight = 16.2.sp,
                                    fontWeight = FontWeight.Normal,
                                    letterSpacing = 0.2.sp,
                                    color = Color.White.copy(alpha = 0.90f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4. 2x2 Pure White Grid Cards with Subtle #E5E7EB Border & Soft Shadow (14dp internal padding, 12dp icon-text gap)
        item {
            val gridCardHeight = 84.dp
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Row 1: નવો સભ્ય & કુલ સભ્યો
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionStatTile(
                        modifier = Modifier
                            .weight(1f)
                            .height(gridCardHeight)
                            .testTag("home_add_member_stat_card"),
                        icon = Icons.Filled.PersonAdd,
                        title = if (isGu) "નવો સભ્ય" else "New Member",
                        subtitle = if (isGu) "સભ્ય ઉમેરો" else "Add Member",
                        isGu = isGu,
                        darkTheme = darkTheme,
                        onClick = onAddNewMember
                    )
                    StatTile(
                        modifier = Modifier
                            .weight(1f)
                            .height(gridCardHeight)
                            .testTag("home_total_members_stat_card"),
                        icon = Icons.Filled.Groups,
                        value = "${members.size}",
                        label = if (isGu) "કુલ સભ્યો" else "Total Members",
                        isGu = isGu,
                        darkTheme = darkTheme,
                        onClick = onNavigateToDirectory
                    )
                }

                // Row 2: સંબંધ શોધક & પ્રસંગો
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionStatTile(
                        modifier = Modifier
                            .weight(1f)
                            .height(gridCardHeight)
                            .testTag("home_relationship_finder_stat_card"),
                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                        title = if (isGu) "સંબંધ શોધક" else "Relation Finder",
                        subtitle = if (isGu) "પરિવાર સંબંધ જાણો" else "Find Relation",
                        isGu = isGu,
                        darkTheme = darkTheme,
                        onClick = onOpenRelationshipFinder
                    )
                    StatTile(
                        modifier = Modifier
                            .weight(1f)
                            .height(gridCardHeight),
                        icon = Icons.Filled.Event,
                        value = "${events.size}",
                        label = if (isGu) "પ્રસંગો" else "Events",
                        isGu = isGu,
                        darkTheme = darkTheme,
                        onClick = onNavigateToEvents
                    )
                }
            }
        }

        // 5. પરિવારના રત્નો (BAGLA FAMILY PRIDE) — Royal Warm Gold/Amber Highlight Banner
        item {
            val prideBg = if (darkTheme) Color(0xFF3A2807) else HomePrideAmberBg
            val prideBorder = if (darkTheme) HomePrideAmberBorder.copy(alpha = 0.65f) else HomePrideAmberBorder
            val prideTitleInk = if (darkTheme) Color(0xFFFDE68A) else HomePrideAmberText
            val prideSubInk = if (darkTheme) Color(0xFFFCD34D).copy(alpha = 0.90f) else HomePrideAmberText.copy(alpha = 0.85f)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenEcosystemHub(EcosystemHubType.FAMILY_PRIDE) }
                    .testTag("home_family_pride_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = prideBg),
                border = BorderStroke(1.dp, prideBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = RoyalMaroon,
                        shape = CircleShape,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = BrightGold)
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isGu) "પરિવારના રત્નો (BAGLA FAMILY PRIDE)" else "Bagla Family Pride",
                            style = TextStyle(
                                fontFamily = notionHeadingFontFamily(isGu),
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.15.sp,
                                color = prideTitleInk
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (prideRecords.isNotEmpty()) {
                                "${prideRecords.size} ${if (isGu) "ગૌરવશાળી સભ્યો — IAS, IPS, ડોક્ટર, ઉદ્યોગપતિ..." else "honored achievers"}"
                            } else {
                                if (isGu) "અધિકારીઓ, ડોક્ટર્સ, ખેડૂતો, સૈનિકો અને તેજસ્વી વિદ્યાર્થીઓ ઉમેરો"
                                else "Showcase officers, doctors, farmers, defence heroes & toppers"
                            },
                            style = TextStyle(
                                fontFamily = homeFont,
                                fontSize = 12.sp,
                                lineHeight = 16.2.sp,
                                fontWeight = FontWeight.Normal,
                                letterSpacing = 0.2.sp,
                                color = prideSubInk
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 6. Exact 9-Item BAGLA PARIVAR Digital Services Grid (Clean 3x3 Order)
        item {
            Text(
                text = if (isGu) "બગલા પરિવાર ડિજિટલ સેવાઓ" else "Digital Family Services",
                style = TextStyle(
                    fontFamily = notionHeadingFontFamily(isGu),
                    fontSize = 16.5.sp,
                    lineHeight = 22.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.15.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Row 1: 1. ડિજિટલ ID, 2. એપ નિર્માતા, 3. સૂચના
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("eco_digital_id"),
                        icon = Icons.Filled.Badge,
                        label = if (isGu) "ડિજિટલ ID" else "Digital ID",
                        onClick = onOpenDigitalIdCard
                    )
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("eco_app_creator"),
                        icon = Icons.Filled.WorkspacePremium,
                        label = if (isGu) "એપ નિર્માતા" else "App Creator",
                        onClick = onOpenAppCreator
                    )
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("eco_bulletin"),
                        icon = Icons.Filled.Notifications,
                        label = if (isGu) "સૂચના" else "Notices",
                        onClick = { onOpenPrivateModule(PrivateModuleType.NOTIFICATIONS_BULLETIN) }
                    )
                }
                // Row 2: 4. પરિવાર પ્રોફાઇલ, 5. બ્લડ ડોનેટ, 6. વારસો & ગોકુળ
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("quick_family_profiles"),
                        icon = Icons.Filled.Groups,
                        label = if (isGu) "પરિવાર પ્રોફાઇલ" else "Family Profile",
                        onClick = onOpenFamilyProfiles
                    )
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("eco_blood"),
                        icon = Icons.Filled.Bloodtype,
                        label = if (isGu) "બ્લડ ડોનેટ" else "Blood Donate",
                        onClick = { onOpenHub(HubSection.BLOOD_SOS) }
                    )
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("eco_heritage"),
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        label = if (isGu) "વારસો & ગોકુળ" else "Heritage & Kids",
                        onClick = { onOpenEcosystemHub(EcosystemHubType.HERITAGE_BAL_GOKUL) }
                    )
                }
                // Row 3: 7. આંકડા & PDF, 8. સેટિંગ્સ & APK, 9. AI Agent (સ્માર્ટ પરિવાર સહાયક)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("eco_analytics"),
                        icon = Icons.Filled.BarChart,
                        label = if (isGu) "આંકડા & PDF" else "Stats & PDF",
                        onClick = { onOpenHub(HubSection.ANALYTICS) }
                    )
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("quick_profile_settings"),
                        icon = Icons.Filled.Settings,
                        label = if (isGu) "સેટિંગ્સ & APK" else "Settings & APK",
                        onClick = onNavigateToProfile
                    )
                    AiAgentHomeServiceTile(
                        modifier = Modifier.weight(1f).testTag("eco_ai_agent"),
                        subtitle = if (isGu) "સ્માર્ટ પરિવાર સહાયક" else "Auto Actions",
                        onClick = onOpenAiAgent
                    )
                }
            }
        }

        // 7. Upcoming Events & Birthdays/Anniversaries (Shown only when items exist — no bottom empty state box)
        if (events.isNotEmpty() || upcomingCelebrations.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isGu) "તાજેતરના પ્રસંગો અને જન્મદિવસ" else "Events & Birthdays",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    TextButton(onClick = onNavigateToEvents) {
                        Text(if (isGu) "બધું જુઓ" else "View All")
                    }
                }
            }
            items(events.take(3), key = { "ev_${it.id}" }) { event ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToEvents() },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Event,
                                    contentDescription = event.category,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = event.displayTitle(language),
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = event.eventDate,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (event.location.isNotBlank()) {
                                    Text(
                                        text = "•",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    MapPinIcon(size = 13.dp, tint = LocationPinAccentColor)
                                    Text(
                                        text = event.location,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (event.rsvpYes > 0) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${event.rsvpYes} ${if (isGu) "હા" else "Yes"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            items(
                items = upcomingCelebrations,
                key = { "cel_${it.member.id}_${it.isBirthday}" }
            ) { cel ->
                val countdownLabel = when (cel.daysRemaining) {
                    0 -> if (isGu) "આજે! 🎉" else "Today! 🎉"
                    1 -> if (isGu) "આવતીકાલે" else "Tomorrow"
                    else -> if (isGu) "${cel.daysRemaining} દિવસ" else "${cel.daysRemaining}d"
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = if (cel.daysRemaining == 0) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (cel.isBirthday) Icons.Filled.Cake else Icons.Filled.Favorite,
                                    contentDescription = if (cel.isBirthday) "Birthday" else "Anniversary",
                                    tint = if (cel.daysRemaining == 0) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = cel.member.displayName(language),
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Surface(
                                    color = if (cel.daysRemaining <= 7) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = countdownLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cel.daysRemaining <= 7) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (cel.isBirthday) {
                                    if (isGu) "જન્મદિવસ: ${cel.dateString} • ${cel.member.branchName}"
                                    else "Birthday: ${cel.dateString} • ${cel.member.branchName}"
                                } else {
                                    if (isGu) "લગ્ન વર્ષગાંઠ: ${cel.dateString} • ${cel.member.branchName}"
                                    else "Anniversary: ${cel.dateString} • ${cel.member.branchName}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = {
                                activeWishTarget = cel
                                onGenerateWish(cel.member.displayName(language), cel.isBirthday)
                            },
                            modifier = Modifier.testTag("wish_button_${cel.member.id}")
                        ) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = "Generate AI Wish",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isGu) "શુભેચ્છા" else "Wish")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionStatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    subtitle: String,
    isGu: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    val homeFont = homeHeritageFontFamily(isGu)
    val cardBg = if (darkTheme) MaterialTheme.colorScheme.surface else HomeCardWhite
    val cardBorder = if (darkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else HomeCardBorder
    val titleColor = if (darkTheme) MaterialTheme.colorScheme.onSurface else DeepInk
    val subtitleColor = if (darkTheme) MaterialTheme.colorScheme.onSurfaceVariant else HomeMutedGray

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (darkTheme) 1.dp else 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = homeFont,
                        fontSize = 15.sp,
                        lineHeight = 20.2.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                        color = titleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = homeFont,
                        fontSize = 12.sp,
                        lineHeight = 16.2.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.2.sp,
                        color = subtitleColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    isGu: Boolean,
    darkTheme: Boolean,
    onClick: () -> Unit
) {
    val homeFont = homeHeritageFontFamily(isGu)
    val cardBg = if (darkTheme) MaterialTheme.colorScheme.surface else HomeCardWhite
    val cardBorder = if (darkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else HomeCardBorder
    val valueColor = if (darkTheme) MaterialTheme.colorScheme.onSurface else DeepInk
    val labelColor = if (darkTheme) MaterialTheme.colorScheme.onSurfaceVariant else HomeMutedGray

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(1.dp, cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = if (darkTheme) 1.dp else 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = value,
                    style = TextStyle(
                        fontFamily = InterFontFamily,
                        fontSize = 15.sp,
                        lineHeight = 20.2.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                        fontFeatureSettings = "tnum",
                        color = valueColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = homeFont,
                        fontSize = 12.sp,
                        lineHeight = 16.2.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.2.sp,
                        color = labelColor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EcosystemActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.3f
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) MaterialTheme.colorScheme.surface else HomeCardWhite
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else HomeCardBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 1.dp else 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.2.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.2.sp,
                    color = if (isDark) MaterialTheme.colorScheme.onSurface else DeepInk
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AiAgentHomeServiceTile(
    modifier: Modifier = Modifier,
    subtitle: String,
    onClick: () -> Unit
) {
    val sageGreen = Color(0xFF1E4635)
    val antiqueGold = Color(0xFFF8D988)
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = sageGreen),
        border = BorderStroke(1.2.dp, antiqueGold.copy(alpha = 0.85f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.SmartToy,
                contentDescription = "AI Agent",
                tint = antiqueGold,
                modifier = Modifier.size(21.dp)
            )
            Text(
                text = "AI Agent",
                style = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.2.sp,
                    color = antiqueGold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = NotoSansGujaratiFamily,
                    fontSize = 9.5.sp,
                    lineHeight = 12.8.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                    color = Color.White.copy(alpha = 0.90f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MottoFiligreeFlourish(
    mirrored: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cy = h * 0.5f

        val goldBrush = Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFDAB45A).copy(alpha = 0.80f),
                Color(0xFFF6E2A6),
                Color(0xFFFFF1C7)
            ),
            startX = 0f,
            endX = w
        )
        val shadowColor = Color.Black.copy(alpha = 0.55f)
        val primaryStroke = Stroke(
            width = 1.35.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val fineStroke = Stroke(
            width = 1.0.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        val mainScroll = Path().apply {
            // Outer tapered curl leading into an elegant horizontal S-scroll toward the motto
            moveTo(w * 0.04f, cy)
            cubicTo(
                w * 0.18f, cy,
                w * 0.28f, h * 0.24f,
                w * 0.44f, cy
            )
            cubicTo(
                w * 0.58f, h * 0.72f,
                w * 0.70f, h * 0.36f,
                w * 0.84f, cy
            )
        }

        val upperTendril = Path().apply {
            moveTo(w * 0.40f, cy - h * 0.04f)
            cubicTo(
                w * 0.50f, h * 0.14f,
                w * 0.68f, h * 0.10f,
                w * 0.74f, h * 0.28f
            )
            cubicTo(
                w * 0.77f, h * 0.36f,
                w * 0.68f, h * 0.38f,
                w * 0.65f, h * 0.30f
            )
        }

        val lowerTendril = Path().apply {
            moveTo(w * 0.26f, cy + h * 0.04f)
            cubicTo(
                w * 0.36f, h * 0.84f,
                w * 0.54f, h * 0.88f,
                w * 0.60f, h * 0.72f
            )
            cubicTo(
                w * 0.63f, h * 0.64f,
                w * 0.54f, h * 0.62f,
                w * 0.51f, h * 0.70f
            )
        }

        val innerDiamond = Path().apply {
            val dx = w * 0.92f
            val rx = 3.2.dp.toPx()
            val ry = 2.6.dp.toPx()
            moveTo(dx, cy - ry)
            lineTo(dx + rx, cy)
            lineTo(dx, cy + ry)
            lineTo(dx - rx, cy)
            close()
        }

        val drawOrnament: (Boolean) -> Unit = { isShadow ->
            val yOffset = if (isShadow) 1.5.dp.toPx() else 0f
            withTransform({
                if (mirrored) {
                    scale(scaleX = -1f, scaleY = 1f, pivot = Offset(w * 0.5f, cy))
                }
                if (yOffset != 0f) {
                    translate(top = yOffset)
                }
            }) {
                if (isShadow) {
                    drawPath(path = mainScroll, color = shadowColor, style = primaryStroke)
                    drawPath(path = upperTendril, color = shadowColor, style = fineStroke)
                    drawPath(path = lowerTendril, color = shadowColor, style = fineStroke)
                    drawPath(path = innerDiamond, color = shadowColor)
                    drawCircle(
                        color = shadowColor,
                        radius = 1.25.dp.toPx(),
                        center = Offset(w * 0.14f, cy)
                    )
                } else {
                    drawPath(path = mainScroll, brush = goldBrush, style = primaryStroke)
                    drawPath(path = upperTendril, brush = goldBrush, style = fineStroke)
                    drawPath(path = lowerTendril, brush = goldBrush, style = fineStroke)
                    drawPath(path = innerDiamond, color = Color(0xFFF6E2A6))
                    drawCircle(
                        color = Color(0xFFF6E2A6),
                        radius = 1.25.dp.toPx(),
                        center = Offset(w * 0.14f, cy)
                    )
                }
            }
        }

        drawOrnament(true)
        drawOrnament(false)
    }
}



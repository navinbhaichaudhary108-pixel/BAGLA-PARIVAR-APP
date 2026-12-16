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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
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
import com.example.ui.components.PinnedAnnouncementStrip
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepInk
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.HomeActionGreen
import com.example.ui.theme.HindVadodaraFamily
import com.example.ui.theme.HomeActionRed
import com.example.ui.theme.HomeCardBorder
import com.example.ui.theme.HomeCardDarkSurface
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
import com.example.ui.theme.heroBannerSerifFontFamily
import com.example.ui.theme.homeHeritageFontFamily
import com.example.ui.theme.notionHeadingFontFamily
import com.example.viewmodel.WishUiState
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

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
    onOpenMusicStudio: () -> Unit = {},
    onOpenSmartNotebook: () -> Unit = {},
    unreadNoticesCount: Int = 0,
    pinnedNotice: CommunityRecord? = null,
    onDismissPinnedNotice: (String) -> Unit = {},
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
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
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
    val istCalNow = Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
    val istDayKey = istCalNow.get(Calendar.YEAR) * 1000 + istCalNow.get(Calendar.DAY_OF_YEAR)
    val todayPanchangPair = remember(istDayKey) {
        ContactAndExportHelpers.formatTodayGujaratiAndEnglish(
            Calendar.getInstance(TimeZone.getTimeZone("Asia/Kolkata"))
        )
    }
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
            formatShortGreetingName(cleaned)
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
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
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
    val screenBackground = MaterialTheme.colorScheme.background
    val whiteCardBg = if (darkTheme) MaterialTheme.colorScheme.surface else HomeCardWhite
    val subtleCardBorder = if (darkTheme) MaterialTheme.colorScheme.outline.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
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
            HomeHeroBannerCard(
                isGu = isGu,
                darkTheme = darkTheme,
                displayUserName = displayUserName,
                homeFont = homeFont,
                todayPanchangPair = todayPanchangPair,
                onPersonalNameClick = { showPersonalNameDialog = true },
                onToggleTheme = onToggleTheme,
                onToggleLanguage = onToggleLanguage
            )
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

        // 2b. Pinned Family Announcement Strip (when a pinned notice exists & is not dismissed)
        if (pinnedNotice != null) {
            item(key = "pinned_notice_${pinnedNotice.id}") {
                PinnedAnnouncementStrip(
                    notice = pinnedNotice,
                    language = language,
                    darkTheme = darkTheme,
                    onOpenBulletin = { onOpenPrivateModule(PrivateModuleType.NOTIFICATIONS_BULLETIN) },
                    onDismiss = onDismissPinnedNotice
                )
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
                                            when {
                                                rec.moduleType == "PRIDE_VIP" -> onOpenEcosystemHub(EcosystemHubType.FAMILY_PRIDE)
                                                rec.moduleType == "BAL_GOKUL" -> onOpenEcosystemHub(EcosystemHubType.GOKUL_GOPAL)
                                                rec.category.startsWith("DADA_MEMORIAL_") -> onOpenEcosystemHub(EcosystemHubType.DADA_MEMORIAL)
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
            HomePrimaryActionsRow(
                isGu = isGu,
                homeFont = homeFont,
                onNavigateToAi = onNavigateToAi,
                onOpenSosCenter = { onOpenHub(HubSection.SOS_CENTER) }
            )
        }

        // 4. 2x2 Pure White Grid Cards with Subtle #E5E7EB Border & Soft Shadow
        item {
            HomeStatsAndQuickActionsGrid(
                isGu = isGu,
                darkTheme = darkTheme,
                membersCount = members.size,
                eventsCount = events.size,
                onAddNewMember = onAddNewMember,
                onNavigateToDirectory = onNavigateToDirectory,
                onOpenRelationshipFinder = onOpenRelationshipFinder,
                onNavigateToEvents = onNavigateToEvents
            )
        }

        // 5. પરિવારના રત્નો (BAGLA FAMILY PRIDE) — Royal Warm Gold/Amber Highlight Banner
        item {
            HomeFamilyPrideBanner(
                isGu = isGu,
                darkTheme = darkTheme,
                homeFont = homeFont,
                prideRecordsCount = prideRecords.size,
                onClick = { onOpenEcosystemHub(EcosystemHubType.FAMILY_PRIDE) }
            )
        }

        // 6. Uniform 12-Item BAGLA PARIVAR Digital Services Grid (4 Rows x 3 Columns)
        item {
            HomeDigitalServicesGrid(
                isGu = isGu,
                darkTheme = darkTheme,
                onOpenDigitalIdCard = onOpenDigitalIdCard,
                onOpenAppCreator = onOpenAppCreator,
                onOpenNotices = { onOpenPrivateModule(PrivateModuleType.NOTIFICATIONS_BULLETIN) },
                onOpenFamilyProfiles = onOpenFamilyProfiles,
                onOpenBloodDonate = { onOpenHub(HubSection.BLOOD_SOS) },
                onOpenHeritage = { onOpenEcosystemHub(EcosystemHubType.HERITAGE_BAL_GOKUL) },
                onOpenAnalytics = { onOpenHub(HubSection.ANALYTICS) },
                onNavigateToProfile = onNavigateToProfile,
                onOpenAiAgent = onOpenAiAgent,
                onOpenMusicStudio = onOpenMusicStudio,
                onOpenDadaMemorial = { onOpenEcosystemHub(EcosystemHubType.DADA_MEMORIAL) },
                onOpenGokulGopal = { onOpenEcosystemHub(EcosystemHubType.GOKUL_GOPAL) },
                onOpenSmartNotebook = onOpenSmartNotebook,
                noticesUnreadCount = unreadNoticesCount
            )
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




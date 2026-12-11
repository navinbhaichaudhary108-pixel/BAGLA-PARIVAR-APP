package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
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
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon
import com.example.viewmodel.WishUiState

@Composable
fun HomeScreen(
    language: AppLanguage,
    darkTheme: Boolean,
    isLocalMode: Boolean,
    userName: String,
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
    syncDiagnostics: SyncDiagnosticsState = SyncDiagnosticsState(
        status = if (isLocalMode) SyncStatus.LOCAL_ONLY else SyncStatus.ONLINE_SYNCED
    )
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    var showUpdateDialog by remember { mutableStateOf(false) }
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
                            contentDescription = "Sarthi AI",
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
                                text = if (isGu) "સારથી AI શુભેચ્છા સંદેશ બનાવી રહ્યું છે..."
                                else "SARTHI AI is crafting a heartfelt wish...",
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
                        onClick = { ContactAndExportHelpers.shareText(context, "SARTHI AI Wish", wishState.text) },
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
                        val safeUrl = rel.apkUrl.trim()
                        if (safeUrl.startsWith("https://")) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))) }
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

    val heroDateLabel = remember(language) { formatHomeHeroDate(isGu) }
    val greetingUserName = remember(userName, isGu) {
        userName.trim().ifBlank { if (isGu) "પરિવારજન" else "Family Member" }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Borderless Full-Bleed 8K Royal Heritage Hero Banner
        item {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2560f / 1429f)
                    .testTag("home_hero_banner_card")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_home_hero_banner),
                    contentDescription = if (isGu) "બગલા પરિવાર હોમ બેનર" else "Bagla Parivar Home Banner",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Subtle top & bottom gradient scrims for razor-sharp typography without darkening the family scene
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxHeight * 0.34f)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.56f),
                                    Color.Black.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(maxHeight * 0.36f)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0xFF1E0B07).copy(alpha = 0.52f),
                                    Color(0xFF1A0705).copy(alpha = 0.84f)
                                )
                            )
                        )
                )

                val heroTextShadow = Shadow(
                    color = Color.Black.copy(alpha = 0.80f),
                    offset = Offset(0f, 2f),
                    blurRadius = 6f
                )

                // 1A. Top Bar: Borderless Circular App Logo + Title/Greeting on Left, Frosted Theme & Language Controls on Right
                val logoDiameter = (maxHeight * 0.22f).coerceIn(42.dp, 54.dp)
                val controlHeight = (maxHeight * 0.165f).coerceIn(32.dp, 40.dp)
                val frostedGlassBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF5D4633).copy(alpha = 0.78f),
                        Color(0xFF3A2A1E).copy(alpha = 0.86f)
                    )
                )
                val frostedBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                val goldenIconTint = Color(0xFFF7C948)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Round main app logo (clean borderless circular badge)
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .size(logoDiameter)
                            .testTag("home_banner_app_logo")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                            contentDescription = if (isGu) "બગલા પરિવાર લોગો" else "Bagla Parivar Logo",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }

                    // Title & Greeting
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Text(
                            text = if (isGu) "બગલા પરિવાર" else "Bagla Parivar",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                shadow = heroTextShadow
                            ),
                            color = Color(0xFFF9D464),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isGu) "જય શ્રી કૃષ્ણ, $greetingUserName"
                            else "Jai Shree Krishna, $greetingUserName",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                shadow = heroTextShadow
                            ),
                            color = Color.White.copy(alpha = 0.96f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Top-Right Light/Dark Mode Circle & Language Switcher Pill
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = frostedBorder,
                            modifier = Modifier
                                .size(controlHeight)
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
                                    modifier = Modifier.size((controlHeight * 0.52f).coerceAtLeast(16.dp))
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            border = frostedBorder,
                            modifier = Modifier
                                .height(controlHeight)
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
                                    modifier = Modifier.size((controlHeight * 0.46f).coerceAtLeast(14.dp))
                                )
                                Text(
                                    text = if (isGu) "EN" else "ગુ",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // 1B. Bottom Heritage Motto & Live Date Typography
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "✦  वसुधैव कुटुम्बकम्  ✦",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = heroTextShadow
                        ),
                        color = Color(0xFFF9D464),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                    Text(
                        text = heroDateLabel,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = heroTextShadow
                        ),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isGu) "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો"
                        else "One Family – One Identity – One Digital Heritage",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = heroTextShadow
                        ),
                        color = Color.White.copy(alpha = 0.90f),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2. Universal Search Bar (Members, Businesses, Events, Community Records)
        item {
            OutlinedTextField(
                value = universalQuery,
                onValueChange = { universalQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_universal_search"),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "Search") },
                trailingIcon = {
                    if (universalQuery.isNotEmpty()) {
                        IconButton(onClick = { universalQuery = "" }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear")
                        }
                    }
                },
                placeholder = {
                    Text(
                        if (isGu) "સભ્ય, બ્લડ ગ્રુપ, ગામ, બિઝનેસ કે પ્રસંગ શોધો..."
                        else "Search member, blood group, village, business, event..."
                    )
                }
            )
        }

        if (trimmedQuery.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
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
                                text = if (isGu) "કોઈ મેળ ખાતી માહિતી મળી નથી. સારથી AI ને પણ પૂછી શકો છો."
                                else "No direct matches found. Try asking SARTHI AI.",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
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

        // 3 & 4. Uniform 6 Top Action & KPI Stat Cards (3x2 Equal-Size Grid)
        item {
            val uniformCardHeight = 86.dp
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Row 1: Sarthi AI (Green + 3-Star Sparkle) & ઈમરજન્સી SOS (Red)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(uniformCardHeight)
                            .clickable(onClick = onNavigateToAi)
                            .testTag("home_sarthi_ai_hero"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B873F)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        contentDescription = "Sarthi AI",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Sarthi AI",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isGu) "AI માર્ગદર્શક" else "AI Assistant",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(uniformCardHeight)
                            .clickable { onOpenHub(HubSection.SOS_CENTER) }
                            .testTag("home_emergency_sos_hero"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFB71C1C)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGu) "ઈમરજન્સી SOS" else "Emergency SOS",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isGu) "તાત્કાલિક મદદ" else "Urgent Help",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.90f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Row 2: નવો સભ્ય (Top-Left Action) & કુલ સભ્યો (Top-Right Live Counter)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionStatTile(
                        modifier = Modifier
                            .weight(1f)
                            .height(uniformCardHeight)
                            .testTag("home_add_member_stat_card"),
                        icon = Icons.Filled.PersonAdd,
                        title = if (isGu) "નવો સભ્ય" else "New Member",
                        subtitle = if (isGu) "સભ્ય ઉમેરો" else "Add Member",
                        onClick = onAddNewMember
                    )
                    StatTile(
                        modifier = Modifier
                            .weight(1f)
                            .height(uniformCardHeight)
                            .testTag("home_total_members_stat_card"),
                        icon = Icons.Filled.Groups,
                        value = "${members.size}",
                        label = if (isGu) "કુલ સભ્યો" else "Total Members",
                        onClick = onNavigateToDirectory
                    )
                }

                // Row 3: સંબંધ શોધક & પ્રસંગો
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionStatTile(
                        modifier = Modifier
                            .weight(1f)
                            .height(uniformCardHeight)
                            .testTag("home_relationship_finder_stat_card"),
                        icon = Icons.AutoMirrored.Filled.CompareArrows,
                        title = if (isGu) "સંબંધ શોધક" else "Relation Finder",
                        subtitle = if (isGu) "પરિવાર સંબંધ જાણો" else "Find Relation",
                        onClick = onOpenRelationshipFinder
                    )
                    StatTile(
                        modifier = Modifier.weight(1f).height(uniformCardHeight),
                        icon = Icons.Filled.Event,
                        value = "${events.size}",
                        label = if (isGu) "પ્રસંગો" else "Events",
                        onClick = onNavigateToEvents
                    )
                }
            }
        }

        // 5. પરિવારના રત્નો (Family Pride Highlight Card)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onOpenEcosystemHub(EcosystemHubType.FAMILY_PRIDE) }
                    .testTag("home_family_pride_card"),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGu) "પરિવારના રત્નો (BAGLA FAMILY PRIDE)" else "Bagla Family Pride",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (prideRecords.isNotEmpty()) {
                                "${prideRecords.size} ${if (isGu) "ગૌરવશાળી સભ્યો — IAS, IPS, ડોક્ટર, ઉદ્યોગપતિ..." else "honored achievers"}"
                            } else {
                                if (isGu) "અધિકારીઓ, ડોક્ટર્સ, ખેડૂતો, સૈનિકો અને તેજસ્વી વિદ્યાર્થીઓ ઉમેરો"
                                else "Showcase officers, doctors, farmers, defence heroes & toppers"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 6. Exact 9-Item BAGLA PARIVAR Digital Services Grid (Clean 3x3 Order)
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = if (isGu) "બગલા પરિવાર ડિજિટલ સેવાઓ" else "Digital Family Services",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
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
                // Row 3: 7. આંકડા & PDF, 8. સેટિંગ્સ & APK, 9. નવો સભ્ય ઉમેરો
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    EcosystemActionTile(
                        modifier = Modifier.weight(1f).testTag("eco_add_member"),
                        icon = Icons.Filled.PersonAdd,
                        label = if (isGu) "નવો સભ્ય ઉમેરો" else "Add Member",
                        onClick = onAddNewMember
                    )
                }
            }
        }
        }

        // 7. Upcoming Events & Birthdays/Anniversaries (Shown only when items exist — no bottom empty state box)
        if (events.isNotEmpty() || upcomingCelebrations.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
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
                        .padding(horizontal = 16.dp)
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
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
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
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
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun formatHomeHeroDate(isGu: Boolean): String {
    val now = Calendar.getInstance()
    if (!isGu) {
        return SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.ENGLISH).format(Date(now.timeInMillis))
    }
    val guDays = arrayOf("રવિવાર", "સોમવાર", "મંગળવાર", "બુધવાર", "ગુરુવાર", "શુક્રવાર", "શનિવાર")
    val guMonths = arrayOf(
        "જાન્યુઆરી", "ફેબ્રુઆરી", "માર્ચ", "એપ્રિલ", "મે", "જૂન",
        "જુલાઈ", "ઓગસ્ટ", "સપ્ટેમ્બર", "ઓક્ટોબર", "નવેમ્બર", "ડિસેમ્બર"
    )
    val dayName = guDays[(now.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    val monthName = guMonths[now.get(Calendar.MONTH).coerceIn(0, 11)]
    val rawDate = "$dayName, ${now.get(Calendar.DAY_OF_MONTH)} $monthName ${now.get(Calendar.YEAR)}"
    val guDigits = charArrayOf('૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯')
    return buildString(rawDate.length) {
        for (ch in rawDate) {
            if (ch in '0'..'9') append(guDigits[ch - '0']) else append(ch)
        }
    }
}


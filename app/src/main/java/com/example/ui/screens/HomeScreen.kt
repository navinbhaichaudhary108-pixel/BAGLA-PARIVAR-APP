package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.UpdateCheckResult
import com.example.domain.FamilyInsightsHelper
import com.example.domain.UpcomingCelebration
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DeepMaroon
import com.example.ui.theme.RoyalMaroon
import com.example.viewmodel.WishUiState

@Composable
fun HomeScreen(
    language: AppLanguage,
    darkTheme: Boolean,
    userName: String,
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    branches: List<String>,
    updateResult: UpdateCheckResult,
    updateDismissed: Boolean,
    wishState: WishUiState,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onDismissUpdate: () -> Unit,
    onGenerateWish: (String, Boolean) -> Unit,
    onResetWish: () -> Unit,
    onOpenHub: (HubSection) -> Unit,
    onOpenFamilyProfiles: () -> Unit,
    onNavigateToDirectory: () -> Unit,
    onNavigateToTree: () -> Unit,
    onNavigateToAi: () -> Unit,
    onNavigateToEvents: () -> Unit,
    onNavigateToApkPortal: () -> Unit
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    var showUpdateDialog by remember { mutableStateOf(false) }
    var activeWishTarget by remember { mutableStateOf<UpcomingCelebration?>(null) }

    val bloodDonorCount = remember(members) {
        members.count { it.bloodGroup != "UNKNOWN" && it.bloodGroup.isNotBlank() }
    }
    val upcomingCelebrations = remember(members) {
        FamilyInsightsHelper.upcomingCelebrations(members).take(5)
    }

    activeWishTarget?.let { target ->
        val targetName = target.member.displayName(language)
        AlertDialog(
            onDismissRequest = {
                activeWishTarget = null
                onResetWish()
            },
            icon = {
                Image(
                    painter = painterResource(id = R.drawable.img_sarthi_ai_icon),
                    contentDescription = "SARTHI AI",
                    modifier = Modifier.size(40.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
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
                        Text(
                            text = wishState.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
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
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, wishState.text)
                            }
                            runCatching {
                                context.startActivity(Intent.createChooser(shareIntent, "Share Wish"))
                            }
                        },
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
            onDismissRequest = {
                if (!updateResult.mandatoryUpdate) showUpdateDialog = false
            },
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
                    if (rel.sha256Checksum.isNotBlank()) {
                        Text(
                            text = "SHA-256: ${rel.sha256Checksum.take(24)}…",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUpdateDialog = false
                        val safeUrl = rel.apkUrl.trim()
                        if (safeUrl.startsWith("https://")) {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
                            runCatching { context.startActivity(intent) }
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Heritage Welcome Hero Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_heritage),
                        contentDescription = "બગલા પરિવાર",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        DeepMaroon.copy(alpha = 0.45f),
                                        DeepMaroon.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                                    contentDescription = "બગલા પરિવાર લોગો",
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                )
                                Column {
                                    Text(
                                        text = if (isGu) "બગલા પરિવાર" else "Bagla Parivar",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = BrightGold,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isGu) "જય શ્રી કૃષ્ણ, $userName" else "Welcome, $userName",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clickable(onClick = onToggleTheme)
                                        .testTag("theme_toggle_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                            contentDescription = if (darkTheme) "Switch to Light Theme" else "Switch to Dark Theme",
                                            tint = BrightGold,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.White.copy(alpha = 0.18f),
                                    modifier = Modifier
                                        .clickable(onClick = onToggleLanguage)
                                        .testTag("language_toggle_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Translate,
                                            contentDescription = "Switch Language",
                                            tint = BrightGold,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (isGu) "EN" else "ગુજ",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isGu) {
                                    "એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો"
                                } else {
                                    "One Family – One Identity – One Digital Legacy"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} • SARTHI AI • Vamshvruksh",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
            }
        }

        // OTA Update Notification Card (when newer published APK is detected in Firestore)
        if (updateResult.updateAvailable && updateResult.latestRelease != null && (!updateDismissed || updateResult.mandatoryUpdate)) {
            item {
                val rel = updateResult.latestRelease
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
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
                                    text = if (isGu) {
                                        "નવું અપડેટ ઉપલબ્ધ છે: v${rel.versionName}"
                                    } else {
                                        "New App Update Available: v${rel.versionName}"
                                    },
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

        // Family KPI Summary Cards (2x2 Grid)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Groups,
                        value = "${members.size}",
                        label = if (isGu) "કુલ સભ્યો" else "Total Members",
                        onClick = onNavigateToDirectory
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.AccountTree,
                        value = "${branches.size}",
                        label = if (isGu) "પરિવાર શાખા" else "Branches",
                        onClick = onNavigateToTree
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Bloodtype,
                        value = "$bloodDonorCount",
                        label = if (isGu) "બ્લડ ડોનર SOS" else "Blood Donors",
                        onClick = { onOpenHub(HubSection.BLOOD_SOS) }
                    )
                    StatTile(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Event,
                        value = "${events.size}",
                        label = if (isGu) "પ્રસંગો & સૂચના" else "Events & Notices",
                        onClick = onNavigateToEvents
                    )
                }
            }
        }

        // Quick Actions Grid (2 Rows of 3)
        item {
            Text(
                text = if (isGu) "ઝડપી સેવાઓ" else "Quick Actions",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionCard(
                        modifier = Modifier.weight(1f).testTag("quick_add_member"),
                        icon = Icons.Filled.PersonAdd,
                        label = if (isGu) "સભ્ય ઉમેરો" else "Add Member",
                        onClick = onNavigateToDirectory
                    )
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToAi)
                            .testTag("quick_sarthi_ai"),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_sarthi_ai_icon),
                                contentDescription = "SARTHI AI",
                                modifier = Modifier.size(28.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                text = if (isGu) "સારથી AI" else "SARTHI AI",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    QuickActionCard(
                        modifier = Modifier.weight(1f).testTag("quick_family_profiles"),
                        icon = Icons.Filled.Groups,
                        label = if (isGu) "પરિવાર પ્રોફાઇલ" else "Families",
                        onClick = onOpenFamilyProfiles
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionCard(
                        modifier = Modifier.weight(1f).testTag("quick_blood_sos"),
                        icon = Icons.Filled.Emergency,
                        label = if (isGu) "બ્લડ SOS" else "Blood SOS",
                        onClick = { onOpenHub(HubSection.BLOOD_SOS) }
                    )
                    QuickActionCard(
                        modifier = Modifier.weight(1f).testTag("quick_business_hub"),
                        icon = Icons.Filled.BusinessCenter,
                        label = if (isGu) "બિઝનેસ હબ" else "Business Hub",
                        onClick = { onOpenHub(HubSection.BUSINESS) }
                    )
                    QuickActionCard(
                        modifier = Modifier.weight(1f).testTag("quick_apk_portal"),
                        icon = Icons.Filled.Download,
                        label = if (isGu) "APK પોર્ટલ" else "APK Portal",
                        onClick = onNavigateToApkPortal
                    )
                }
            }
        }

        // Upcoming Events / Birthdays Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isGu) "તાજેતરના પ્રસંગો અને જન્મદિવસ" else "Events & Birthdays",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onNavigateToEvents) {
                    Text(if (isGu) "બધું જુઓ" else "View All")
                }
            }
        }

        if (events.isEmpty() && upcomingCelebrations.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Cake,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (isGu) {
                                "હજી સુધી કોઈ પરિવાર સભ્ય કે પ્રસંગ ઉમેરેલ નથી."
                            } else {
                                "No family members or events added yet."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onNavigateToDirectory,
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
                        ) {
                            Text(if (isGu) "+ પ્રથમ પરિવાર સભ્ય ઉમેરો" else "+ Add First Family Member")
                        }
                    }
                }
            }
        } else {
            items(events.take(3), key = { "ev_${it.id}" }) { event ->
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
                            Text(
                                text = "${event.eventDate}${if (event.location.isNotBlank()) " • ${event.location}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
            modifier = Modifier.padding(14.dp),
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
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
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
private fun QuickActionCard(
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
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

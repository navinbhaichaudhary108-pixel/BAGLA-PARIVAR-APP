package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppBuild
import com.example.data.AppLanguage
import com.example.data.AppRelease
import com.example.data.FamilyMember
import com.example.data.UpdateCheckResult
import com.example.ui.theme.RoyalMaroon
import java.text.SimpleDateFormat
import java.util.Locale

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.ai.GeminiApiKeyResolver
import com.example.ai.GeminiApiKeySource
import com.example.data.FamilyAccessMember
import com.example.data.FestivalTheme
import com.example.data.ForceSyncResult
import com.example.data.LocalEcosystemStore
import com.example.data.SyncDiagnosticsState
import com.example.data.SyncStatus
import com.example.ui.components.SharedFamilySyncCard
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ApkPortalAndAdminScreen(
    language: AppLanguage,
    userId: String,
    userName: String,
    userEmail: String?,
    isAdmin: Boolean,
    userRole: com.example.data.UserRole,
    publishedReleases: List<AppRelease>,
    adminReleases: List<AppRelease>,
    adminBuilds: List<AppBuild>,
    members: List<FamilyMember>,
    familyProfiles: List<com.example.data.FamilyProfile>,
    branches: List<String>,
    activityLogs: List<com.example.data.ActivityLog>,
    updateResult: UpdateCheckResult,
    onToggleLanguage: () -> Unit,
    onRecheckUpdates: () -> Unit,
    onOpenFamilyProfiles: () -> Unit,
    onExportJsonBackup: () -> String,
    onCreateRelease: (AppRelease, () -> Unit) -> Unit,
    onUpdateReleaseStatus: (String, String, Boolean, Long) -> Unit,
    onDeleteRelease: (String) -> Unit,
    onRecordBuild: (AppBuild, () -> Unit) -> Unit,
    onApproveMember: (String, String) -> Unit,
    onSignOut: () -> Unit,
    isLocalMode: Boolean = false,
    darkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {},
    fontScale: Float = 1.0f,
    onChangeFontScale: (Float) -> Unit = {},
    festivalTheme: FestivalTheme = FestivalTheme.CLASSIC,
    onSelectFestivalTheme: (FestivalTheme) -> Unit = {},
    lowDataMode: Boolean = false,
    onToggleLowDataMode: (Boolean) -> Unit = {},
    morningReminders: Boolean = true,
    onToggleMorningReminders: (Boolean) -> Unit = {},
    onOpenDigitalIdCard: () -> Unit = {},
    onOpenHealthVault: () -> Unit = {},
    onOpenVyavaharDiary: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    syncDiagnostics: SyncDiagnosticsState = SyncDiagnosticsState(
        status = if (isLocalMode) SyncStatus.LOCAL_ONLY else SyncStatus.ONLINE_SYNCED
    ),
    familyAccessMembers: List<FamilyAccessMember> = emptyList(),
    isMigrationRunning: Boolean = false,
    onUpdateFamilyMemberRole: (String, com.example.data.UserRole, String) -> Unit = { _, _, _ -> },
    onTriggerGlobalSyncCheck: () -> Unit = {},
    forceSyncResult: ForceSyncResult? = null,
    onDismissForceSyncResult: () -> Unit = {}
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    // 0 = Profile & Settings, 1 = Admin / Dashboard & Backup, 2 = APK Updates Portal
    var activeSection by remember { mutableStateOf(0) }
    var showRegisterReleaseDialog by remember { mutableStateOf(false) }
    var showRecordBuildDialog by remember { mutableStateOf(false) }
    var releasePendingDelete by remember { mutableStateOf<AppRelease?>(null) }
    var downloadStatusMessage by remember { mutableStateOf<String?>(null) }

    val latestPublished = updateResult.latestRelease
    val nextVersionCode = remember(adminReleases) {
        (adminReleases.maxOfOrNull { it.versionCode } ?: BuildConfig.VERSION_CODE.toLong()) + 1L
    }

    fun startVerifiedApkDownload(release: AppRelease) {
        val safeUrl = release.apkUrl.trim()
        if (!safeUrl.startsWith("https://")) {
            downloadStatusMessage = if (isGu) {
                "અમાન્ય APK લિંક: માત્ર સુરક્ષિત HTTPS લિંક જ માન્ય છે."
            } else {
                "Invalid APK link: only secure HTTPS download URLs are allowed."
            }
            return
        }
        val queuedViaManager = runCatching {
            val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? android.app.DownloadManager
                ?: return@runCatching false
            val request = android.app.DownloadManager.Request(Uri.parse(safeUrl))
                .setTitle("Bagla Parivar v${release.versionName}")
                .setDescription(if (isGu) "સત્તાવાર APK ડાઉનલોડ થઈ રહી છે..." else "Downloading official APK...")
                .setNotificationVisibility(android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setMimeType("application/vnd.android.package-archive")
            dm.enqueue(request)
            true
        }.getOrDefault(false)

        if (queuedViaManager) {
            downloadStatusMessage = if (isGu) {
                "v${release.versionName} APK ડાઉનલોડ શરૂ થઈ ગયું છે — નોટિફિકેશન બારમાં પ્રગતિ જુઓ."
            } else {
                "Downloading v${release.versionName} APK — check your notification bar for progress."
            }
        } else {
            val openedBrowser = runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
                true
            }.getOrDefault(false)
            downloadStatusMessage = if (openedBrowser) {
                if (isGu) "બ્રાઉઝરમાં APK ડાઉનલોડ ખોલવામાં આવ્યું છે." else "Opened APK download in browser."
            } else {
                if (isGu) "APK ડાઉનલોડ શરૂ થઈ શક્યું નથી. કૃપા કરીને ઇન્ટરનેટ અથવા લિંક તપાસો." else "Could not start APK download. Please check internet or link."
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Account & App Identity Strip
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                                contentDescription = "Bagla Parivar Emblem",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                            )
                            Column {
                                Text(userName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (isLocalMode) {
                                        if (isGu) "લોકલ મોડ (Gmail વગર — ફોન સ્ટોરેજ)" else "Local Mode (No Gmail — On-Device)"
                                    } else {
                                        userEmail ?: "Google Account"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${if (isGu) "ભૂમિકા" else "Role"}: ${userRole.label(language)} • v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = onToggleTheme) {
                                Icon(
                                    imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "Toggle Theme"
                                )
                            }
                            IconButton(onClick = onToggleLanguage) {
                                Icon(Icons.Filled.Translate, contentDescription = "Switch Language")
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = if (isLocalMode) "Sign in with Google" else "Sign Out",
                                    tint = if (isLocalMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    if (isLocalMode) {
                        Button(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("local_mode_sign_in_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalMaroon,
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                if (isGu) "Google વડે લોગિન અને ક્લાઉડ સિંક કરો"
                                else "Sign in with Google for Cloud Sync"
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = activeSection == 0,
                            onClick = { activeSection = 0 },
                            leadingIcon = { Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(if (isGu) "પ્રોફાઇલ & સેટિંગ્સ" else "Profile & Settings") },
                            modifier = Modifier.testTag("profile_settings_tab_chip")
                        )
                        FilterChip(
                            selected = activeSection == 1,
                            onClick = { activeSection = 1 },
                            leadingIcon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = {
                                Text(
                                    if (isAdmin) {
                                        if (isGu) "એડમિન & મંજૂરી" else "Admin & Approvals"
                                    } else {
                                        if (isGu) "ડેશબોર્ડ & બેકઅપ" else "Dashboard & Backup"
                                    }
                                )
                            },
                            modifier = Modifier.testTag("admin_center_tab_chip")
                        )
                        FilterChip(
                            selected = activeSection == 2,
                            onClick = { activeSection = 2 },
                            leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            label = { Text(if (isGu) "APK અપડેટ્સ" else "APK Updates") },
                            modifier = Modifier.testTag("portal_tab_chip")
                        )
                    }
                }
            }
        }

        if (activeSection == 0) {
            // === SARTHI AI DIRECT GEMINI API KEY SETTINGS (LOCAL STORAGE FALLBACK) ===
            item {
                GeminiApiKeySettingsCard(language = language)
            }

            // === GLOBAL REAL-TIME SYNC CENTER ===
            item {
                SharedFamilySyncCard(
                    language = language,
                    isLocalMode = isLocalMode,
                    isAdmin = isAdmin,
                    currentUserId = userId,
                    syncDiagnostics = syncDiagnostics,
                    familyAccessMembers = familyAccessMembers,
                    isMigrationRunning = isMigrationRunning,
                    onUpdateMemberRole = onUpdateFamilyMemberRole,
                    onTriggerGlobalSyncCheck = onTriggerGlobalSyncCheck,
                    forceSyncResult = forceSyncResult,
                    onDismissForceSyncResult = onDismissForceSyncResult
                )
            }

            // === PROFILE SHORTCUTS: DIGITAL ID + PRIVATE VAULTS ===
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isGu) "મારી સેવાઓ અને ડિજિટલ આઇડી" else "My Digital ID & Bulletin",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenDigitalIdCard,
                                modifier = Modifier.weight(1f).testTag("profile_digital_id_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
                            ) {
                                Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isGu) "ડિજિટલ ID" else "Digital ID")
                            }
                            OutlinedButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.weight(1f).testTag("profile_notifications_btn")
                            ) {
                                Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isGu) "સૂચનાઓ" else "Bulletin")
                            }
                        }
                    }
                }
            }

            // === ELDER-FRIENDLY ACCESSIBILITY & FONT SIZE ===
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.TextFields, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isGu) "વડીલ-મૈત્રીપૂર્ણ ફોન્ટ અને દેખાવ" else "Elder-Friendly Font & Appearance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (isGu) "અક્ષરનું કદ (Font Size)" else "Font Size",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "${(fontScale * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onChangeFontScale((fontScale - 0.1f).coerceAtLeast(0.85f)) },
                                    modifier = Modifier.testTag("font_decrease_btn")
                                ) {
                                    Text("A-", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { onChangeFontScale(1.0f) },
                                    modifier = Modifier.testTag("font_reset_btn")
                                ) {
                                    Text(if (isGu) "મૂળ" else "100%")
                                }
                                Button(
                                    onClick = { onChangeFontScale((fontScale + 0.1f).coerceAtMost(1.35f)) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon),
                                    modifier = Modifier.testTag("font_increase_btn")
                                ) {
                                    Text("A+", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider()

                        // Festival Themes
                        Text(
                            text = if (isGu) "ઉત્સવ થીમ (Festival Theme)" else "Festival Theme",
                            style = MaterialTheme.typography.titleSmall
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FestivalTheme.entries.forEach { theme ->
                                FilterChip(
                                    selected = festivalTheme == theme,
                                    onClick = { onSelectFestivalTheme(theme) },
                                    label = { Text(theme.label(language)) },
                                    modifier = Modifier.testTag("festival_theme_${theme.name.lowercase()}")
                                )
                            }
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGu) "ડાર્ક મોડ (Dark Mode)" else "Dark Mode",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (isGu) "રાત્રે આંખોને આરામ આપે છે" else "Comfortable viewing in low light",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = darkTheme, onCheckedChange = { onToggleTheme() })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGu) "લો-ડેટા મોડ (ગામડા માટે)" else "Low-Data Mode (Rural Networks)",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (isGu) "ધીમા નેટવર્કમાં ઓછો મોબાઇલ ડેટા વાપરે છે" else "Reduces data usage on slower connections",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = lowDataMode, onCheckedChange = onToggleLowDataMode)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isGu) "સવારના શુભેચ્છા રિમાઇન્ડર" else "Morning Celebration Reminders",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = if (isGu) "જન્મદિવસ, લગ્ન વર્ષગાંઠ અને પ્રસંગોની યાદ" else "Reminders for birthdays, anniversaries & events",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = morningReminders, onCheckedChange = onToggleMorningReminders)
                        }
                    }
                }
            }
        } else if (activeSection == 2) {
            // === FAMILY MEMBER APK DOWNLOAD PORTAL ===
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Filled.Verified,
                                contentDescription = "Official App",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = if (isGu) "બગલા પરિવાર એપ ડાઉનલોડ કરો" else "Bagla Parivar – Download Application",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Package: ${BuildConfig.APPLICATION_ID}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (isGu) "તમારા ફોનમાં ઇન્સ્ટોલ વર્ઝન" else "Installed Version",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                OutlinedButton(
                                    onClick = onRecheckUpdates,
                                    modifier = Modifier.testTag("check_updates_button")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isGu) "અપડેટ તપાસો" else "Check Update")
                                }
                            }
                        }

                        if (latestPublished == null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isGu) {
                                        "હજી સુધી એડમિન દ્વારા કોઈ પબ્લિશ્ડ APK રિલીઝ જાહેર કરવામાં આવેલ નથી. એડમિન 'APK મેનેજમેન્ટ સેન્ટર' માંથી નવી HTTPS રિલીઝ પબ્લિશ કરી શકે છે."
                                    } else {
                                        "No admin-approved published APK release is available yet. An authorized admin can publish a verified release from the APK Management Center."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = if (isGu) "લેટેસ્ટ સત્તાવાર વર્ઝન" else "Latest Approved Version",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "v${latestPublished.versionName} (Code ${latestPublished.versionCode})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (isGu) "APK સાઇઝ" else "APK Size",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${latestPublished.apkSizeMb} MB",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                            }

                            val pubDate = latestPublished.publishedAt?.toDate() ?: latestPublished.createdAt?.toDate()
                            if (pubDate != null) {
                                Text(
                                    text = if (isGu) "રિલીઝ તારીખ: ${dateFormatter.format(pubDate)}"
                                    else "Release Date: ${dateFormatter.format(pubDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (latestPublished.releaseNotes.isNotBlank()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = if (isGu) "નવું શું છે (What's New):" else "What's New:",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = latestPublished.releaseNotes,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }

                            if (latestPublished.sha256Checksum.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("SHA-256 Integrity Checksum", style = MaterialTheme.typography.labelSmall)
                                            Text(
                                                text = latestPublished.sha256Checksum,
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1
                                            )
                                        }
                                        IconButton(onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("SHA-256", latestPublished.sha256Checksum))
                                        }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy SHA-256")
                                        }
                                    }
                                }
                            }

                            val hasValidHttpsApk = latestPublished.apkUrl.trim().startsWith("https://")
                            if (hasValidHttpsApk) {
                                Button(
                                    onClick = { startVerifiedApkDownload(latestPublished) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("download_latest_apk_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalMaroon,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isGu) {
                                            "સત્તાવાર APK ડાઉનલોડ કરો (v${latestPublished.versionName})"
                                        } else {
                                            "Download Official APK (v${latestPublished.versionName})"
                                        },
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isGu) {
                                            "આ વર્ઝન માટે માન્ય HTTPS APK લિંક હજી ઉપલબ્ધ નથી."
                                        } else {
                                            "A valid HTTPS APK download link is not available for this release yet."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            downloadStatusMessage?.let { status ->
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = status,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Direct GitHub Releases APK Downloader Card
            item {
                GitHubApkDownloaderCard(isGu = isGu)
            }

            // Installation Instructions Card (Gujarati + English)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Text(
                                text = if (isGu) "સુરક્ષિત ઇન્સ્ટોલેશન માર્ગદર્શિકા" else "Safe Installation Guide",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = if (isGu) {
                                "૧. ઉપરના 'સત્તાવાર APK ડાઉનલોડ કરો' બટન પર ક્લિક કરો.\n" +
                                    "૨. ડાઉનલોડ પૂર્ણ થયા પછી APK ફાઇલ ઓપન કરો.\n" +
                                    "૩. Android દ્વારા મંજૂરી માંગે ત્યારે 'Install' પર ક્લિક કરો.\n" +
                                    "૪. જૂનું વર્ઝન અનઇન્સ્ટોલ કર્યા વિના સીધું અપડેટ થશે અને પરિવારનો બધો ડેટા સુરક્ષિત રહેશે."
                            } else {
                                "1. Tap 'Download Official APK' above to download over HTTPS.\n" +
                                    "2. Open the downloaded APK file from notifications or Downloads.\n" +
                                    "3. Approve installation via Android's official Package Installer.\n" +
                                    "4. Updating keeps your existing account and family records intact."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // === ADMINISTRATOR PROFILE, LIVE KPI DASHBOARD & BACKUP ===
            item {
                AdminProfileAndDashboardSection(
                    adminName = userName,
                    adminEmail = userEmail,
                    adminId = userId,
                    role = userRole,
                    members = members,
                    familyProfiles = familyProfiles,
                    branches = branches,
                    activityLogs = activityLogs,
                    language = language,
                    onOpenFamilyProfiles = onOpenFamilyProfiles,
                    onApproveMember = onApproveMember,
                    onExportJsonBackup = onExportJsonBackup
                )
            }

            if (isAdmin) {
                // === ADMIN APK MANAGEMENT CENTER ===
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isGu) "APK મેનેજમેન્ટ સેન્ટર (એડમિન)" else "APK Management Center (Admin)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminMetricCard(
                                modifier = Modifier.weight(1f),
                                label = if (isGu) "ઇન્સ્ટોલ્ડ વર્ઝન" else "Current App",
                                value = "v${BuildConfig.VERSION_NAME}"
                            )
                            AdminMetricCard(
                                modifier = Modifier.weight(1f),
                                label = if (isGu) "લેટેસ્ટ પબ્લિશ્ડ" else "Published",
                                value = latestPublished?.let { "v${it.versionName}" } ?: "—"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AdminMetricCard(
                                modifier = Modifier.weight(1f),
                                label = if (isGu) "કુલ રિલીઝ" else "Total Releases",
                                value = "${adminReleases.size}"
                            )
                            AdminMetricCard(
                                modifier = Modifier.weight(1f),
                                label = if (isGu) "બિલ્ડ હિસ્ટ્રી" else "Build Runs",
                                value = "${adminBuilds.size}"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showRegisterReleaseDialog = true },
                                modifier = Modifier.weight(1f).testTag("admin_register_release_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalMaroon)
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isGu) "નવું રિલીઝ" else "New Release")
                            }
                            OutlinedButton(
                                onClick = { showRecordBuildDialog = true },
                                modifier = Modifier.weight(1f).testTag("admin_record_build_button")
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isGu) "બિલ્ડ લોગ" else "Record Build")
                            }
                        }
                    }
                }

                // CI/CD Pipeline Info Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isGu) "GitHub Actions ઓટોમેટેડ APK પાઇપલાઇન" else "GitHub Actions Automated APK Pipeline",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = if (isGu) {
                                    "GitHub માં GOOGLE_SERVICES_JSON અને DEBUG_KEYSTORE_BASE64 Secrets ઉમેરવાથી SARTHI AI, Google Sign-In અને સીધું APK અપડેટ બરાબર કામ કરશે."
                                } else {
                                    "Add GOOGLE_SERVICES_JSON and DEBUG_KEYSTORE_BASE64 secrets in GitHub for full SARTHI AI, Google Sign-In, and in-place APK updates."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Releases Management List
                item {
                    Text(
                        text = if (isGu) "વર્ઝન અને રિલીઝ મેનેજમેન્ટ (${adminReleases.size})" else "Version & Release Management (${adminReleases.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (adminReleases.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Text(
                                text = if (isGu) "હજી કોઈ રિલીઝ નોંધાયેલ નથી. 'નવું રિલીઝ' પર ક્લિક કરીને પ્રથમ વર્ઝન ઉમેરો."
                                else "No releases registered yet. Tap 'New Release' to publish your first APK metadata.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(adminReleases, key = { "rel_${it.id}" }) { rel ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                                    Column {
                                        Text(
                                            text = "v${rel.versionName} (Code ${rel.versionCode}) • ${rel.buildType}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Status: ${rel.releaseStatus}${if (rel.latestRelease) " • LATEST" else ""} • Min: ${rel.minimumSupportedVersionCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { releasePendingDelete = rel }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete Release", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (rel.releaseNotes.isNotBlank()) {
                                    Text(rel.releaseNotes, style = MaterialTheme.typography.bodySmall)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (rel.releaseStatus != "PUBLISHED") {
                                        TextButton(onClick = {
                                            onUpdateReleaseStatus(rel.id, "PUBLISHED", true, rel.minimumSupportedVersionCode)
                                        }) {
                                            Icon(Icons.Filled.Publish, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isGu) "પબ્લિશ" else "Publish")
                                        }
                                    }
                                    if (rel.releaseStatus != "ARCHIVED") {
                                        TextButton(onClick = {
                                            onUpdateReleaseStatus(rel.id, "ARCHIVED", false, rel.minimumSupportedVersionCode)
                                        }) {
                                            Icon(Icons.Filled.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (isGu) "આર્કાઇવ" else "Archive")
                                        }
                                    }
                                    if (rel.apkUrl.trim().startsWith("https://")) {
                                        TextButton(onClick = { startVerifiedApkDownload(rel) }) {
                                            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("APK")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Build History & Logs
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isGu) "બિલ્ડ હિસ્ટ્રી અને લોગ્સ (${adminBuilds.size})" else "Build History & Logs (${adminBuilds.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                items(adminBuilds.take(10), key = { "bld_${it.id}" }) { build ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "v${build.versionName} (Code ${build.versionCode}) • ${build.buildType} • ${build.buildStatus}",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = build.logSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRegisterReleaseDialog) {
        RegisterReleaseDialog(
            language = language,
            nextVersionCode = nextVersionCode,
            onDismiss = { showRegisterReleaseDialog = false },
            onCreate = { rel ->
                onCreateRelease(rel) { showRegisterReleaseDialog = false }
            }
        )
    }

    if (showRecordBuildDialog) {
        RecordBuildDialog(
            language = language,
            onDismiss = { showRecordBuildDialog = false },
            onRecord = { b ->
                onRecordBuild(b) { showRecordBuildDialog = false }
            }
        )
    }

    releasePendingDelete?.let { rel ->
        AlertDialog(
            onDismissRequest = { releasePendingDelete = null },
            title = { Text(if (isGu) "રિલીઝ કાઢી નાખવી છે?" else "Delete APK Release?") },
            text = {
                Text(
                    if (isGu) "શું તમે ખરેખર v${rel.versionName} રિલીઝ કાઢી નાખવા માંગો છો?"
                    else "Are you sure you want to permanently delete release v${rel.versionName}?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRelease(rel.id)
                        releasePendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isGu) "કાઢી નાખો" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { releasePendingDelete = null }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun AdminMetricCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun GeminiApiKeySettingsCard(
    language: AppLanguage
) {
    val context = LocalContext.current
    val isGu = language == AppLanguage.GUJARATI
    val store = remember(context) { LocalEcosystemStore(context) }

    var savedKey by remember { mutableStateOf(store.loadGeminiApiKey()) }
    var inputKey by remember { mutableStateOf(savedKey) }
    var showKey by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    val activeSource = remember(savedKey) {
        when {
            GeminiApiKeyResolver.isUsableKey(savedKey) -> GeminiApiKeySource.IN_APP_SETTINGS
            GeminiApiKeyResolver.getBuildConfigKey().isNotEmpty() -> GeminiApiKeySource.BUILD_CONFIG_SECRET
            else -> GeminiApiKeySource.NOT_CONFIGURED
        }
    }

    val sarthiGreen = Color(0xFF1B873F)
    val statusColor = when (activeSource) {
        GeminiApiKeySource.IN_APP_SETTINGS, GeminiApiKeySource.BUILD_CONFIG_SECRET -> sarthiGreen
        GeminiApiKeySource.NOT_CONFIGURED -> MaterialTheme.colorScheme.error
    }
    val statusText = when (activeSource) {
        GeminiApiKeySource.IN_APP_SETTINGS -> if (isGu) {
            "એક્ટિવ • ફોન સ્ટોરેજ (એપ સેટિંગ્સ કી)"
        } else {
            "Active • Saved in App Settings"
        }
        GeminiApiKeySource.BUILD_CONFIG_SECRET -> if (isGu) {
            "એક્ટિવ • APK બિલ્ડ સિક્રેટમાંથી ઓટોમેટિક"
        } else {
            "Active • Auto-loaded from APK Build Secret"
        }
        GeminiApiKeySource.NOT_CONFIGURED -> if (isGu) {
            "API Key સેટ નથી — નીચે પેસ્ટ કરી સેવ કરો"
        } else {
            "API Key Not Set — Paste and save below"
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("gemini_api_key_settings_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = "Sarthi AI",
                    tint = sarthiGreen,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGu) "Sarthi AI • Gemini API Key સેટિંગ" else "Sarthi AI • Gemini API Key",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isGu) {
                            "ડાયરેક્ટ Gemini (gemini-3.5-flash-lite) — App Check વગર"
                        } else {
                            "Direct Gemini API (gemini-3.5-flash-lite) — No App Check"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                color = statusColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (activeSource == GeminiApiKeySource.NOT_CONFIGURED) {
                            Icons.Filled.Key
                        } else {
                            Icons.Filled.CheckCircle
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
            }

            OutlinedTextField(
                value = inputKey,
                onValueChange = {
                    inputKey = it
                    feedbackMessage = null
                },
                label = { Text(if (isGu) "Gemini API Key પેસ્ટ કરો (AIza...)" else "Paste Gemini API Key (AIza...)") },
                placeholder = { Text("AIzaSy...") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(
                        onClick = { showKey = !showKey },
                        modifier = Modifier.testTag("toggle_gemini_key_visibility")
                    ) {
                        Icon(
                            imageVector = if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (showKey) "Hide API key" else "Show API key"
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("gemini_api_key_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val cleaned = inputKey.trim()
                        if (cleaned.isEmpty()) {
                            feedbackMessage = if (isGu) {
                                "કૃપા કરીને માન્ય Gemini API Key પેસ્ટ કરો."
                            } else {
                                "Please paste a valid Gemini API Key."
                            }
                        } else {
                            store.saveGeminiApiKey(cleaned)
                            savedKey = cleaned
                            inputKey = cleaned
                            feedbackMessage = if (isGu) {
                                "Gemini API Key ફોનમાં સુરક્ષિત સેવ થઈ ગઈ! હવે Sarthi AI તરત કામ કરશે."
                            } else {
                                "Gemini API Key saved locally! Sarthi AI is ready to use immediately."
                            }
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("save_gemini_api_key_btn"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = sarthiGreen,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isGu) "API Key સેવ કરો" else "Save API Key")
                }

                if (savedKey.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            store.clearGeminiApiKey()
                            savedKey = ""
                            inputKey = ""
                            feedbackMessage = if (isGu) {
                                "સેવ કરેલ કી હટાવી દેવામાં આવી છે."
                            } else {
                                "Saved local key cleared."
                            }
                        },
                        modifier = Modifier.testTag("clear_gemini_api_key_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isGu) "હટાવો" else "Clear")
                    }
                }
            }

            if (!feedbackMessage.isNullOrBlank()) {
                Text(
                    text = feedbackMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = sarthiGreen,
                    fontWeight = FontWeight.Medium
                )
            }

            Text(
                text = if (isGu) {
                    "આ કી ફક્ત તમારા ફોનમાં સુરક્ષિત સંગ્રહિત રહે છે અને APK બિલ્ડ કી ન હોય તો ફોલબેક તરીકે તરત કામ કરે છે."
                } else {
                    "Stored locally on your device as an instant fallback or override if the APK build does not embed GEMINI_API_KEY."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}


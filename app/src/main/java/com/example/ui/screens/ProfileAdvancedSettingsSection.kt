package com.example.ui.screens

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ai.GeminiApiKeyResolver
import com.example.ai.GeminiApiKeySource
import com.example.data.ActivityLog
import com.example.data.AppBuild
import com.example.data.AppLanguage
import com.example.data.AppRelease
import com.example.data.FamilyAccessMember
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.ForceSyncResult
import com.example.data.LocalEcosystemStore
import com.example.data.SyncDiagnosticsState
import com.example.data.UpdateCheckResult
import com.example.data.UserRole
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.domain.IdGenerationHistoryEntry
import com.example.ui.components.SharedFamilySyncCard
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Dedicated "સેટિંગ્સ & APK" Overlay opened directly from the Home Screen tile.
 * Places the GitHub APK Release Updater & Downloader front-and-center alongside
 * official published release status and a shortcut to full Profile & Theme settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndApkOverlayScreen(
    language: AppLanguage,
    updateResult: UpdateCheckResult,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onRecheckUpdates: () -> Unit,
    onOpenProfileSettings: () -> Unit,
    onBack: () -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    var downloadStatusMessage by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isGu) "સેટિંગ્સ & APK અપડેટ" else "Settings & APK Updater",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_apk_overlay_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isGu) "પાછા જાઓ" else "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 0. Language Selector Card ("ગુજરાતી" / "English")
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isGu) "એપની ભાષા (Language)" else "App Language",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                AppLanguage.GUJARATI to "ગુજરાતી",
                                AppLanguage.ENGLISH to "English"
                            ).forEach { (option, label) ->
                                val selectedOption = language == option
                                val tag = if (option == AppLanguage.GUJARATI) {
                                    "settings_apk_lang_gu"
                                } else {
                                    "settings_apk_lang_en"
                                }
                                Surface(
                                    onClick = { onSelectLanguage(option) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag(tag),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selectedOption) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        width = if (selectedOption) 1.5.dp else 1.dp,
                                        color = if (selectedOption) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (selectedOption) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedOption) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 1. Primary Direct GitHub APK Release Updater & Downloader
            item {
                GitHubApkDownloaderCard(isGu = isGu, autoFetchOnMount = true)
            }

            // 2. Official Admin-Approved Firestore Release (if published)
            val latestPublished = updateResult.latestRelease
            if (latestPublished != null) {
                item {
                    OfficialPublishedReleaseCard(
                        language = language,
                        release = latestPublished,
                        dateFormatter = dateFormatter,
                        downloadStatusMessage = downloadStatusMessage,
                        onRecheckUpdates = onRecheckUpdates,
                        onDownload = { rel ->
                            downloadStatusMessage = startHttpsApkDownload(context, rel, isGu)
                        }
                    )
                }
            }

            // 3. Shortcut to Profile, Theme & Font Size Settings
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGu) "થીમ, ફોન્ટ સાઈઝ અને પ્રોફાઈલ" else "Theme, Font Size & Profile",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isGu) "રામ, કૃષ્ણ, શિવ, પ્રકૃતિ થીમ અને ડાર્ક મોડ બદલો"
                                else "Customize Ram, Krishna, Shiv, Prakriti themes & font size",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onOpenProfileSettings,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("open_profile_from_apk_overlay")
                        ) {
                            Icon(Icons.Filled.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isGu) "સેટિંગ્સ" else "Settings")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Collapsible "⚙️ એડવાન્સ અને બેકઅપ સેટિંગ્સ" content rendered inside Profile screen.
 * Keeps GitHub APK Updater, Data Backup/Export, and (for Admins only) Developer API Key,
 * Live Sync Account Management, Approvals, and Release Controls tucked cleanly away from
 * the main member profile screen.
 */
@Composable
fun ProfileAdvancedSettingsContent(
    language: AppLanguage,
    userId: String,
    userName: String,
    userEmail: String?,
    isAdmin: Boolean,
    isLocalMode: Boolean,
    userRole: UserRole,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    branches: List<String>,
    activityLogs: List<ActivityLog>,
    adminReleases: List<AppRelease>,
    adminBuilds: List<AppBuild>,
    updateResult: UpdateCheckResult,
    syncDiagnostics: SyncDiagnosticsState,
    familyAccessMembers: List<FamilyAccessMember>,
    isMigrationRunning: Boolean,
    onRecheckUpdates: () -> Unit,
    onOpenFamilyProfiles: () -> Unit,
    onExportJsonBackup: () -> String,
    onCreateRelease: (AppRelease, () -> Unit) -> Unit,
    onUpdateReleaseStatus: (String, String, Boolean, Long) -> Unit,
    onDeleteRelease: (String) -> Unit,
    onRecordBuild: (AppBuild, () -> Unit) -> Unit,
    onApproveMember: (String, String) -> Unit,
    onUpdateFamilyMemberRole: (String, UserRole, String) -> Unit,
    onTriggerGlobalSyncCheck: () -> Unit,
    forceSyncResult: ForceSyncResult?,
    onDismissForceSyncResult: () -> Unit,
    idGenerationHistory: List<IdGenerationHistoryEntry> = emptyList(),
    currentYearMemberCounter: Int = 0,
    isResettingMemberIdCounter: Boolean = false,
    onResetMemberIdCounter: ((Boolean, String) -> Unit) -> Unit = { cb -> cb(false, "") }
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    var showRegisterReleaseDialog by remember { mutableStateOf(false) }
    var showRecordBuildDialog by remember { mutableStateOf(false) }
    var releasePendingDelete by remember { mutableStateOf<AppRelease?>(null) }
    var downloadStatusMessage by remember { mutableStateOf<String?>(null) }

    val nextVersionCode = remember(adminReleases) {
        (adminReleases.maxOfOrNull { it.versionCode } ?: BuildConfig.VERSION_CODE.toLong()) + 1L
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Direct GitHub APK Updater & Downloader (available when expanded)
        GitHubApkDownloaderCard(isGu = isGu, autoFetchOnMount = true)

        // 2. Data Backup & Directory Report Export Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isGu) "ડેટા બેકઅપ અને એક્સપોર્ટ" else "Data Backup & Export",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenFamilyProfiles,
                        modifier = Modifier.weight(1f).testTag("advanced_family_profiles_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isGu) "પરિવાર પ્રોફાઇલ" else "Families", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val report = FamilyInsightsHelper.buildDirectoryExportReport(members, language)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "BAGLA PARIVAR Report")
                                putExtra(Intent.EXTRA_TEXT, report)
                            }
                            runCatching { context.startActivity(Intent.createChooser(intent, "Export Report")) }
                        },
                        modifier = Modifier.weight(1f).testTag("advanced_export_report_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isGu) "રિપોર્ટ શેર" else "Report", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        val backupJson = onExportJsonBackup()
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/json"
                            putExtra(Intent.EXTRA_SUBJECT, "BAGLA PARIVAR JSON Backup")
                            putExtra(Intent.EXTRA_TEXT, backupJson)
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Export JSON Backup")) }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("advanced_export_json_backup_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isGu) "સંપૂર્ણ પરિવાર ડેટા JSON બેકઅપ એક્સપોર્ટ કરો" else "Export Complete Family JSON Backup")
                }
            }
        }

        // 2b. Local Device Mode Member ID Counter Reset Card (Admins in Cloud mode see it in Admin ID System card below)
        if (isLocalMode && !isAdmin) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isGu) "Member ID નંબરિંગ કંટ્રોલ" else "Member ID Numbering Control",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    MemberIdCounterResetSection(
                        currentYearMemberCounter = currentYearMemberCounter,
                        isResetting = isResettingMemberIdCounter,
                        language = language,
                        onResetMemberIdCounter = onResetMemberIdCounter
                    )
                }
            }
        }

        // 3. Official Published Release (if present in Firestore)
        updateResult.latestRelease?.let { latestPublished ->
            OfficialPublishedReleaseCard(
                language = language,
                release = latestPublished,
                dateFormatter = dateFormatter,
                downloadStatusMessage = downloadStatusMessage,
                onRecheckUpdates = onRecheckUpdates,
                onDownload = { rel ->
                    downloadStatusMessage = startHttpsApkDownload(context, rel, isGu)
                }
            )
        }

        // 4. Super Admin / Admin Only Tools (Hidden completely from regular family members)
        if (isAdmin) {
            GeminiApiKeySettingsCard(language = language)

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
                onExportJsonBackup = onExportJsonBackup,
                idGenerationHistory = idGenerationHistory,
                currentYearMemberCounter = currentYearMemberCounter,
                isResettingMemberIdCounter = isResettingMemberIdCounter,
                onResetMemberIdCounter = onResetMemberIdCounter
            )

            // Admin APK Release Manager
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isGu) "એડમિન APK રિલીઝ મેનેજર (${adminReleases.size})" else "Admin APK Release Manager (${adminReleases.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { showRegisterReleaseDialog = true },
                            modifier = Modifier.weight(1f).testTag("admin_register_release_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isGu) "નવું રિલીઝ" else "New Release")
                        }
                        OutlinedButton(
                            onClick = { showRecordBuildDialog = true },
                            modifier = Modifier.weight(1f).testTag("admin_record_build_button")
                        ) {
                            Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isGu) "બિલ્ડ લોગ" else "Record Build")
                        }
                    }

                    adminReleases.take(6).forEach { rel ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "v${rel.versionName} (Code ${rel.versionCode}) • ${rel.buildType}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${rel.releaseStatus}${if (rel.latestRelease) " • LATEST" else ""}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { releasePendingDelete = rel }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete Release", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                }
                            }
                        }
                    }

                    if (adminBuilds.isNotEmpty()) {
                        HorizontalDivider()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isGu) "તાજેતરના બિલ્ડ લોગ્સ (${adminBuilds.size})" else "Recent Build Logs (${adminBuilds.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        adminBuilds.take(4).forEach { build ->
                            Text(
                                text = "v${build.versionName} (${build.buildStatus}) — ${build.logSummary}",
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
private fun OfficialPublishedReleaseCard(
    language: AppLanguage,
    release: AppRelease,
    dateFormatter: SimpleDateFormat,
    downloadStatusMessage: String?,
    onRecheckUpdates: () -> Unit,
    onDownload: (AppRelease) -> Unit
) {
    val isGu = language == AppLanguage.GUJARATI
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (isGu) "સત્તાવાર પરિવાર રિલીઝ: v${release.versionName}" else "Official Family Release: v${release.versionName}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onRecheckUpdates) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Recheck")
                }
            }

            val pubDate = release.publishedAt?.toDate() ?: release.createdAt?.toDate()
            Text(
                text = buildString {
                    append("Code ${release.versionCode}")
                    if (release.apkSizeMb > 0.0) append(" • ${release.apkSizeMb} MB")
                    if (pubDate != null) append(" • ${dateFormatter.format(pubDate)}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (release.releaseNotes.isNotBlank()) {
                Text(text = release.releaseNotes, style = MaterialTheme.typography.bodySmall)
            }

            if (release.sha256Checksum.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SHA-256: ${release.sha256Checksum.take(18)}…",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("SHA-256", release.sha256Checksum))
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy SHA-256", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (release.apkUrl.trim().startsWith("https://")) {
                Button(
                    onClick = { onDownload(release) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("download_latest_apk_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isGu) "સત્તાવાર APK ડાઉનલોડ કરો (v${release.versionName})"
                        else "Download Official APK (v${release.versionName})",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            downloadStatusMessage?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun startHttpsApkDownload(context: Context, release: AppRelease, isGu: Boolean): String {
    val safeUrl = ContactAndExportHelpers.sanitizeHttpsUrl(release.apkUrl)
        ?: return if (isGu) "અમાન્ય APK લિંક: માત્ર સુરક્ષિત HTTPS લિંક જ માન્ય છે."
        else "Invalid APK link: only secure HTTPS download URLs are allowed."
    val queued = runCatching {
        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            ?: return@runCatching false
        val request = DownloadManager.Request(Uri.parse(safeUrl))
            .setTitle("Bagla Parivar v${release.versionName}")
            .setDescription(if (isGu) "સત્તાવાર APK ડાઉનલોડ થઈ રહી છે..." else "Downloading official APK...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setMimeType("application/vnd.android.package-archive")
        dm.enqueue(request)
        true
    }.getOrDefault(false)

    return if (queued) {
        if (isGu) "v${release.versionName} APK ડાઉનલોડ શરૂ થઈ ગયું છે — નોટિફિકેશન બારમાં પ્રગતિ જુઓ."
        else "Downloading v${release.versionName} APK — check your notification bar."
    } else {
        val opened = ContactAndExportHelpers.openExternalWebUrl(context, safeUrl)
        if (opened) {
            if (isGu) "બ્રાઉઝરમાં APK ડાઉનલોડ ખોલવામાં આવ્યું છે." else "Opened APK download in browser."
        } else {
            if (isGu) "APK ડાઉનલોડ શરૂ થઈ શક્યું નથી." else "Could not start APK download."
        }
    }
}

@Composable
internal fun GeminiApiKeySettingsCard(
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
        GeminiApiKeySource.IN_APP_SETTINGS -> if (isGu) "એક્ટિવ • એનક્રિપ્ટેડ Keystore સ્ટોરેજ" else "Active • Encrypted in Android Keystore"
        GeminiApiKeySource.BUILD_CONFIG_SECRET -> if (isGu) "એક્ટિવ • APK બિલ્ડ સિક્રેટમાંથી" else "Active • Auto-loaded from Build Secret"
        GeminiApiKeySource.NOT_CONFIGURED -> if (isGu) "API Key સેટ નથી — નીચે પેસ્ટ કરો" else "API Key Not Set — Paste below"
    }

    Card(
        modifier = Modifier.fillMaxWidth().testTag("gemini_api_key_settings_card"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                com.example.ui.components.NavinAiBanyanEmblem(
                    size = 24.dp,
                    showGoldenLeafAccents = false,
                    contentDescriptionText = "Navin AI"
                )
                Text(
                    text = if (isGu) "Navin AI • એડમિન API Key ઓવરરાઈડ" else "Navin AI • Admin API Key Override",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Surface(
                color = statusColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (activeSource == GeminiApiKeySource.NOT_CONFIGURED) Icons.Filled.Key else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(16.dp)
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
                label = { Text(if (isGu) "Gemini API Key (AIza...)" else "Gemini API Key (AIza...)") },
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
                shape = RoundedCornerShape(12.dp),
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
                            feedbackMessage = if (isGu) "માન્ય Gemini API Key પેસ્ટ કરો." else "Please paste a valid Gemini API Key."
                        } else {
                            store.saveGeminiApiKey(cleaned)
                            savedKey = cleaned
                            inputKey = cleaned
                            feedbackMessage = if (isGu) "API Key સુરક્ષિત રીતે એનક્રિપ્ટ થઈને સેવ થઈ ગઈ." else "API Key encrypted & saved securely."
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("save_gemini_api_key_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = sarthiGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isGu) "સેવ કરો" else "Save Key")
                }

                if (savedKey.isNotEmpty()) {
                    OutlinedButton(
                        onClick = {
                            store.clearGeminiApiKey()
                            savedKey = ""
                            inputKey = ""
                            feedbackMessage = if (isGu) "કી હટાવી દેવામાં આવી." else "Saved key cleared."
                        },
                        modifier = Modifier.testTag("clear_gemini_api_key_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isGu) "હટાવો" else "Clear")
                    }
                }
            }

            feedbackMessage?.let { msg ->
                Text(text = msg, style = MaterialTheme.typography.bodySmall, color = sarthiGreen)
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.ActivityLog
import com.example.data.AppBuild
import com.example.data.AppLanguage
import com.example.data.AppRelease
import com.example.data.FamilyAccessMember
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.FestivalTheme
import com.example.data.ForceSyncResult
import com.example.data.SyncDiagnosticsState
import com.example.data.SyncStatus
import com.example.data.UpdateCheckResult
import com.example.data.UserRole
import com.example.domain.CloudPhotoEncoder
import com.example.domain.FamilyTreeGraphBuilder
import com.example.domain.MemberIdGenerator
import com.example.ui.theme.BrightGold
import com.example.ui.theme.InterFontFamily
import com.example.ui.theme.NotoSansGujaratiFamily
import com.example.domain.IdGenerationHistoryEntry
import com.example.ui.theme.themePreviewColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Redesigned Executive Profile & Settings Screen ("પ્રોફાઈલ") for BAGLA PARIVAR.
 * - Clean Royal Top Profile Card with circular photo + camera badge, Personalized Member ID,
 *   Role badge, single-line truncated email/phone, Edit My Profile, My Digital ID & Notifications.
 * - Single reassuring family data status pill + Refresh button (zero raw API keys or sync email clutter).
 * - Elder-friendly Font Size (A- / મૂળ / A+), 2x2 renamed Theme selector (રામ, કૃષ્ણ, શિવ, પ્રકૃતિ),
 *   Dark Mode, Low-Data Mode & Morning Reminders.
 * - Collapsible "⚙️ એડવાન્સ અને બેકઅપ સેટિંગ્સ" accordion (GitHub APK Updater, Backup & Admin controls).
 * - Clean "સહાય અને એકાઉન્ટ" footer with App Creator link & full-width Logout button.
 */
@Composable
fun ApkPortalAndAdminScreen(
    language: AppLanguage,
    userId: String,
    userName: String,
    userEmail: String?,
    isAdmin: Boolean,
    userRole: UserRole,
    publishedReleases: List<AppRelease>,
    adminReleases: List<AppRelease>,
    adminBuilds: List<AppBuild>,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    branches: List<String>,
    activityLogs: List<ActivityLog>,
    updateResult: UpdateCheckResult,
    onToggleLanguage: () -> Unit,
    onSelectLanguage: ((AppLanguage) -> Unit)? = null,
    onRecheckUpdates: () -> Unit,
    onOpenFamilyProfiles: () -> Unit,
    onExportJsonBackup: () -> String,
    onCreateRelease: (AppRelease, () -> Unit) -> Unit,
    onUpdateReleaseStatus: (String, String, Boolean, Long) -> Unit,
    onDeleteRelease: (String) -> Unit,
    onRecordBuild: (AppBuild, () -> Unit) -> Unit,
    onApproveMember: (String, String) -> Unit,
    onSignOut: () -> Unit,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit = { _, done -> done() },
    onOpenAppCreator: () -> Unit = {},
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
    onOpenDigitalIdCard: (String?) -> Unit = {},
    onOpenHealthVault: () -> Unit = {},
    onOpenVyavaharDiary: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    syncDiagnostics: SyncDiagnosticsState = SyncDiagnosticsState(
        status = if (isLocalMode) SyncStatus.LOCAL_ONLY else SyncStatus.ONLINE_SYNCED
    ),
    familyAccessMembers: List<FamilyAccessMember> = emptyList(),
    isMigrationRunning: Boolean = false,
    onUpdateFamilyMemberRole: (String, UserRole, String) -> Unit = { _, _, _ -> },
    onTriggerGlobalSyncCheck: () -> Unit = {},
    forceSyncResult: ForceSyncResult? = null,
    onDismissForceSyncResult: () -> Unit = {},
    idGenerationHistory: List<IdGenerationHistoryEntry> = emptyList(),
    currentYearMemberCounter: Int = 0,
    isResettingMemberIdCounter: Boolean = false,
    onResetMemberIdCounter: ((Boolean, String) -> Unit) -> Unit = { cb -> cb(false, "") }
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isGu = language == AppLanguage.GUJARATI

    val myMember = remember(members, userEmail, userName) {
        FamilyTreeGraphBuilder.findLoggedInUserMember(
            members = members,
            currentUserEmail = userEmail.orEmpty(),
            currentUserName = userName
        )
    }
    val myMemberCode = remember(myMember, members) {
        myMember?.let { MemberIdGenerator.resolveDisplayCode(it, members) }
    }

    var showEditMyProfileDialog by remember { mutableStateOf(false) }
    var showAdvancedAccordion by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var isUploadingAvatar by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val targetMember = myMember
        if (uri != null && targetMember != null) {
            isUploadingAvatar = true
            scope.launch {
                val encoded = withContext(Dispatchers.IO) {
                    CloudPhotoEncoder.encodeForCloudSync(uri.toString())
                }
                if (encoded.isNotBlank()) {
                    onSaveMember(targetMember.copy(profilePhotoUri = encoded)) {
                        isUploadingAvatar = false
                    }
                } else {
                    isUploadingAvatar = false
                }
            }
        }
    }

    val displayFullName = myMember?.displayName(language)?.takeIf { it.isNotBlank() } ?: userName
    val contactLine = remember(userEmail, myMember, isLocalMode, isGu) {
        val memberPhone = myMember?.phone?.trim().orEmpty()
        when {
            !userEmail.isNullOrBlank() -> userEmail.trim()
            memberPhone.isNotBlank() -> memberPhone
            isLocalMode -> if (isGu) "લોકલ મોડ • ફોન સ્ટોરેજ" else "Local Mode • On-Device"
            else -> "Google Account"
        }
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val safeGreen = Color(0xFF1E7E34)

    // Friendly non-technical confirmation dialog after manual refresh (for non-admin users)
    if (forceSyncResult != null && !showAdvancedAccordion) {
        AlertDialog(
            onDismissRequest = onDismissForceSyncResult,
            icon = {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = if (forceSyncResult.success) safeGreen else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(30.dp)
                )
            },
            title = {
                Text(
                    text = if (forceSyncResult.success) {
                        if (isGu) "ડેટા અપડેટ પૂર્ણ" else "Data Up to Date"
                    } else {
                        if (isGu) "નેટવર્ક તપાસો" else "Check Connection"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (forceSyncResult.success) {
                        if (isGu) {
                            "તમારો પરિવાર ડેટા સુરક્ષિત અને તાજેતરનો છે (${forceSyncResult.totalCloudMembers} સભ્યો)."
                        } else {
                            "Your family data is safe and up to date (${forceSyncResult.totalCloudMembers} members)."
                        }
                    } else {
                        if (isGu) "હાલમાં ઇન્ટરનેટ કનેક્શન ધીમું છે. થોડી વાર પછી ફરી પ્રયાસ કરો."
                        else "Connection seems slow right now. Please try refreshing again shortly."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = onDismissForceSyncResult,
                    modifier = Modifier.testTag("profile_sync_ok_btn")
                ) {
                    Text(if (isGu) "બરાબર" else "OK")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. CLEAN & ROYAL TOP PROFILE CARD
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_top_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.2.dp, primaryColor.copy(alpha = 0.25f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Royal Top Accent Header Strip
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        primaryColor,
                                        primaryColor.copy(alpha = 0.82f)
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Circular Profile Photo + Camera Edit Badge
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clickable {
                                        if (myMember != null) {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        } else {
                                            showEditMyProfileDialog = true
                                        }
                                    }
                                    .testTag("profile_avatar_edit_btn"),
                                contentAlignment = Alignment.BottomEnd
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFFFF8EC),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .border(2.5.dp, BrightGold, CircleShape)
                                ) {
                                    val photoUri = myMember?.profilePhotoUri?.trim().orEmpty()
                                    if (isUploadingAvatar) {
                                        Box(contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(26.dp),
                                                strokeWidth = 2.5.dp,
                                                color = primaryColor
                                            )
                                        }
                                    } else if (photoUri.isNotBlank()) {
                                        AsyncImage(
                                            model = photoUri,
                                            contentDescription = displayFullName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clip(CircleShape)
                                        )
                                    } else {
                                        Image(
                                            painter = painterResource(id = R.drawable.img_bagla_family_emblem),
                                            contentDescription = displayFullName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(3.dp)
                                                .clip(CircleShape)
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = BrightGold,
                                    modifier = Modifier
                                        .size(26.dp)
                                        .border(2.dp, primaryColor, CircleShape)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.CameraAlt,
                                            contentDescription = if (isGu) "ફોટો બદલો" else "Change Photo",
                                            tint = Color(0xFF2B1800),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            // Name, Member ID, Role & Single-line Truncated Email/Phone
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = displayFullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    // Compact Theme & Language quick toggles (NO corner logout icon)
                                    Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                                        IconButton(
                                            onClick = onToggleTheme,
                                            modifier = Modifier.testTag("profile_header_theme_btn")
                                        ) {
                                            Icon(
                                                imageVector = if (darkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                                contentDescription = if (isGu) "થીમ બદલો" else "Toggle Dark Mode",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = onToggleLanguage,
                                            modifier = Modifier.testTag("profile_header_lang_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Translate,
                                                contentDescription = if (isGu) "ભાષા બદલો" else "Switch Language",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Single-line truncated email/phone
                                Text(
                                    text = contactLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Personalized Member ID + Role Badge row
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(top = 2.dp)
                                ) {
                                    if (!myMemberCode.isNullOrBlank()) {
                                        Surface(
                                            color = BrightGold,
                                            shape = RoundedCornerShape(999.dp),
                                            modifier = Modifier.testTag("profile_member_id_badge")
                                        ) {
                                            Text(
                                                text = myMemberCode,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF2B1800),
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = Color.White.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(999.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier.testTag("profile_role_badge")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = BrightGold,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = userRole.label(language),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Two Clean Equal-Width Action Buttons + Notifications Shortcut
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showEditMyProfileDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_edit_my_profile_btn"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "પ્રોફાઈલ સુધારો" else "Edit Profile",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Button(
                                onClick = { onOpenDigitalIdCard(myMember?.id ?: members.firstOrNull()?.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("profile_digital_id_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryColor,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp)
                            ) {
                                Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isGu) "મારું ડિજિટલ ID" else "My Digital ID",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Clear Notifications Shortcut Strip
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenNotifications)
                                .testTag("profile_notifications_btn")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = null,
                                        tint = primaryColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (isGu) "સૂચનાઓ અને પરિવાર બુલેટિન" else "Notifications & Family Bulletin",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (isGu) "નવી જાહેરાતો, જન્મદિવસ અને પ્રસંગોની યાદી" else "Announcements, birthdays & family alerts",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. SINGLE REASSURING FAMILY DATA STATUS PILL + COMPACT REFRESH
        item {
            val statusLabel = when {
                isMigrationRunning || syncDiagnostics.status == SyncStatus.SYNCING ->
                    if (isGu) "પરિવાર ડેટા અપડેટ થઈ રહ્યો છે..." else "Updating family data..."
                isLocalMode ->
                    if (isGu) "પરિવાર ડેટા ફોનમાં સુરક્ષિત છે" else "Family data is safely stored on device"
                else ->
                    if (isGu) "પરિવાર ડેટા સુરક્ષિત અને અપડેટ છે" else "Family data is safe & up to date"
            }
            val statusIconTint = if (darkTheme) Color(0xFF4ADE80) else Color(0xFF1E7E3E)
            val statusFontFamily = if (isGu) NotoSansGujaratiFamily else InterFontFamily

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_safe_sync_pill"),
                shape = RoundedCornerShape(16.dp),
                color = if (darkTheme) Color(0xFF142A1B) else Color(0xFFEAF7EE),
                border = BorderStroke(1.dp, safeGreen.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_database_stack),
                                contentDescription = if (isGu) "પરિવાર ડેટાબેઝ સુરક્ષિત" else "Family database safe",
                                tint = statusIconTint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .testTag("profile_safe_sync_database_icon")
                            )
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontFamily = statusFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = if (darkTheme) Color(0xFFA5E6B8) else Color(0xFF145A28),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = onTriggerGlobalSyncCheck,
                            enabled = !isMigrationRunning && !isLocalMode,
                            shape = RoundedCornerShape(999.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("profile_refresh_sync_btn")
                        ) {
                            if (isMigrationRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Refresh,
                                    contentDescription = if (isGu) "રિફ્રેશ" else "Refresh",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isGu) "રિફ્રેશ" else "Refresh",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = statusFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isLocalMode) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("local_mode_sign_in_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                if (isGu) "Google વડે લોગિન કરી ક્લાઉડ સિંક ચાલુ કરો"
                                else "Sign in with Google for Cloud Sync"
                            )
                        }
                    }
                }
            }
        }

        // 3. ENHANCED "વડીલ-મૈત્રીપૂર્ણ ફોન્ટ અને દેખાવ" & RENAMED 2x2 THEMES ("થીમ")
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.TextFields, contentDescription = null, tint = primaryColor)
                        Text(
                            text = if (isGu) "ભાષા, ફોન્ટ અને દેખાવ" else "Language, Font & Appearance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Explicit 2-Pill Language Switcher ("ગુજરાતી" / "English")
                    val selectAppLanguage: (AppLanguage) -> Unit = { target ->
                        if (onSelectLanguage != null) {
                            onSelectLanguage.invoke(target)
                        } else if (language != target) {
                            onToggleLanguage()
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isGu) "એપની ભાષા (App Language)" else "App Language",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                AppLanguage.GUJARATI to "ગુજરાતી",
                                AppLanguage.ENGLISH to "English"
                            ).forEach { (langOption, langLabel) ->
                                val selectedLang = language == langOption
                                val btnTag = if (langOption == AppLanguage.GUJARATI) {
                                    "profile_lang_gu_btn"
                                } else {
                                    "profile_lang_en_btn"
                                }
                                Surface(
                                    onClick = { selectAppLanguage(langOption) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .semantics { selected = selectedLang }
                                        .testTag(btnTag),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selectedLang) {
                                        primaryColor
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        width = if (selectedLang) 1.5.dp else 1.dp,
                                        color = if (selectedLang) primaryColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (selectedLang) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = langLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selectedLang) {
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

                    HorizontalDivider()

                    // Font Size Controls (A- / મૂળ / A+)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (isGu) "અક્ષરનું કદ (Font Size)" else "Font Size",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${(fontScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { onChangeFontScale((fontScale - 0.1f).coerceAtLeast(0.85f)) },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.testTag("font_decrease_btn")
                            ) {
                                Text("A-", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onChangeFontScale(1.0f) },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.testTag("font_reset_btn")
                            ) {
                                Text(if (isGu) "મૂળ" else "100%")
                            }
                            Button(
                                onClick = { onChangeFontScale((fontScale + 0.1f).coerceAtMost(1.35f)) },
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                modifier = Modifier.testTag("font_increase_btn")
                            ) {
                                Text("A+", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    HorizontalDivider()

                    // Bilingual Theme Section ("થીમ (Theme)") — Clean 2x2 Grid with Color Preview Dots
                    Text(
                        text = if (isGu) "થીમ (Theme)" else "Theme",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    val themeRows = remember { FestivalTheme.entries.chunked(2) }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        themeRows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { theme ->
                                    val isSelected = festivalTheme == theme
                                    val (dotPrimary, dotAccent) = themePreviewColors(theme)
                                    Surface(
                                        onClick = { onSelectFestivalTheme(theme) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .semantics { selected = isSelected }
                                            .testTag("festival_theme_${theme.name.lowercase()}"),
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) {
                                            dotPrimary.copy(alpha = if (darkTheme) 0.24f else 0.14f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) dotPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            // Dual-tone Color Preview Dot
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(dotPrimary, dotAccent)
                                                        )
                                                    )
                                                    .border(1.5.dp, Color.White, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = if (isGu) "પસંદ કરેલ થીમ" else "Selected theme",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = theme.label(language),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) {
                                                    if (darkTheme) MaterialTheme.colorScheme.primary else dotPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider()

                    // Switches: Dark Mode, Low-Data Mode, Morning Wishes Reminder
                    ProfileSettingSwitchRow(
                        title = if (isGu) "ડાર્ક મોડ (Dark Mode)" else "Dark Mode",
                        subtitle = if (isGu) "રાત્રે આંખોને આરામ આપે છે" else "Comfortable viewing in low light",
                        checked = darkTheme,
                        onCheckedChange = { onToggleTheme() },
                        testTag = "switch_dark_mode"
                    )

                    ProfileSettingSwitchRow(
                        title = if (isGu) "લો-ડેટા મોડ (ગામડા માટે)" else "Low-Data Mode (Rural Networks)",
                        subtitle = if (isGu) "ધીમા નેટવર્કમાં ઓછો મોબાઇલ ડેટા વાપરે છે" else "Reduces data usage on slower connections",
                        checked = lowDataMode,
                        onCheckedChange = onToggleLowDataMode,
                        testTag = "switch_low_data_mode"
                    )

                    ProfileSettingSwitchRow(
                        title = if (isGu) "સવારના શુભેચ્છા રિમાઇન્ડર" else "Morning Wishes Reminder",
                        subtitle = if (isGu) "જન્મદિવસ, લગ્ન વર્ષગાંઠ અને પ્રસંગોની યાદ" else "Reminders for birthdays, anniversaries & events",
                        checked = morningReminders,
                        onCheckedChange = onToggleMorningReminders,
                        testTag = "switch_morning_reminders"
                    )
                }
            }
        }

        // 4. COLLAPSIBLE "⚙️ એડવાન્સ અને બેકઅપ સેટિંગ્સ" ACCORDION
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("advanced_settings_accordion"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvancedAccordion = !showAdvancedAccordion }
                            .padding(16.dp)
                            .testTag("advanced_settings_accordion_header"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = null,
                                tint = primaryColor
                            )
                            Column {
                                Text(
                                    text = if (isGu) "એડવાન્સ અને બેકઅપ સેટિંગ્સ" else "Advanced & Backup Settings",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isGu) {
                                        if (isAdmin) "GitHub APK અપડેટ, JSON બેકઅપ અને એડમિન કંટ્રોલ્સ"
                                        else "GitHub APK અપડેટ અને ડેટા બેકઅપ"
                                    } else {
                                        if (isAdmin) "GitHub APK updater, JSON backup & admin tools"
                                        else "GitHub APK updater & family data backup"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showAdvancedAccordion) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (showAdvancedAccordion) "Collapse" else "Expand",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = showAdvancedAccordion) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.padding(bottom = 12.dp))
                            ProfileAdvancedSettingsContent(
                                language = language,
                                userId = userId,
                                userName = userName,
                                userEmail = userEmail,
                                isAdmin = isAdmin,
                                isLocalMode = isLocalMode,
                                userRole = userRole,
                                members = members,
                                familyProfiles = familyProfiles,
                                branches = branches,
                                activityLogs = activityLogs,
                                adminReleases = adminReleases,
                                adminBuilds = adminBuilds,
                                updateResult = updateResult,
                                syncDiagnostics = syncDiagnostics,
                                familyAccessMembers = familyAccessMembers,
                                isMigrationRunning = isMigrationRunning,
                                onRecheckUpdates = onRecheckUpdates,
                                onOpenFamilyProfiles = onOpenFamilyProfiles,
                                onExportJsonBackup = onExportJsonBackup,
                                onCreateRelease = onCreateRelease,
                                onUpdateReleaseStatus = onUpdateReleaseStatus,
                                onDeleteRelease = onDeleteRelease,
                                onRecordBuild = onRecordBuild,
                                onApproveMember = onApproveMember,
                                onUpdateFamilyMemberRole = onUpdateFamilyMemberRole,
                                onTriggerGlobalSyncCheck = onTriggerGlobalSyncCheck,
                                forceSyncResult = forceSyncResult,
                                onDismissForceSyncResult = onDismissForceSyncResult,
                                idGenerationHistory = idGenerationHistory,
                                currentYearMemberCounter = currentYearMemberCounter,
                                isResettingMemberIdCounter = isResettingMemberIdCounter,
                                onResetMemberIdCounter = onResetMemberIdCounter
                            )
                        }
                    }
                }
            }
        }

        // 5. CLEAR ACCOUNT & SUPPORT FOOTER ("સહાય અને એકાઉન્ટ")
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_help_account_footer"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isGu) "સહાય અને એકાઉન્ટ" else "Help & Account",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // Direct Link to App Creator & Help (Navin K. Chaudhary)
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAppCreator)
                            .testTag("profile_app_creator_link")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    color = primaryColor.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = null,
                                            tint = primaryColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = if (isGu) "એપ નિર્માતા અને સહાય" else "App Creator & Help",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isGu) "Navin K. Chaudhary • મદદ અને સૂચન માટે સંપર્ક"
                                        else "Navin K. Chaudhary • Contact for help & feedback",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Full-Width Clearly Labeled Logout Button
                    Button(
                        onClick = {
                            if (isLocalMode) {
                                onSignOut()
                            } else {
                                showLogoutConfirmDialog = true
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLocalMode) primaryColor else MaterialTheme.colorScheme.errorContainer,
                            contentColor = if (isLocalMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onErrorContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isLocalMode) {
                                if (isGu) "Google એકાઉન્ટ વડે લૉગિન કરો" else "Sign In with Google Account"
                            } else {
                                if (isGu) "🚪 એકાઉન્ટ લૉગઆઉટ કરો" else "🚪 Logout Account"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = if (isGu) "બગલા પરિવાર એપ v${BuildConfig.VERSION_NAME} • વસુધૈવ કુટુંબકમ્"
                        else "Bagla Parivar App v${BuildConfig.VERSION_NAME} • Vasudhaiva Kutumbakam",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }
        }
    }

    // Edit My Profile Dialog
    if (showEditMyProfileDialog) {
        val draftInitial = myMember ?: FamilyMember(
            fullName = userName,
            gujaratiName = userName,
            email = userEmail.orEmpty()
        )
        MemberRegistrationDialog(
            initial = draftInitial,
            allMembers = members,
            language = language,
            onDismiss = { showEditMyProfileDialog = false },
            onSave = { updated ->
                showEditMyProfileDialog = false
                onSaveMember(updated) {}
            },
            familyProfiles = familyProfiles
        )
    }

    // Elder-friendly Logout Confirmation Dialog
    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            title = {
                Text(
                    text = if (isGu) "એકાઉન્ટ લૉગઆઉટ કરવું છે?" else "Logout of Account?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    if (isGu) "તમારો બધો પરિવાર ડેટા ક્લાઉડમાં સુરક્ષિત રહેશે. તમે ગમે ત્યારે ફરી Google વડે લૉગિન કરી શકશો."
                    else "All your family records remain safely stored in the cloud. You can sign back in with Google anytime."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_logout_btn")
                ) {
                    Text(if (isGu) "લૉગઆઉટ કરો" else "Logout")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutConfirmDialog = false }) {
                    Text(if (isGu) "રદ કરો" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun ProfileSettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

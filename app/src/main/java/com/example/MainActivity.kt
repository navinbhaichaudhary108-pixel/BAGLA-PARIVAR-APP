package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutUser
import com.example.data.ActivityLog
import com.example.data.AppBuild
import com.example.data.AppLanguage
import com.example.data.AppRelease
import com.example.data.CommunityRecord
import com.example.data.FamilyAccessMember
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.FestivalTheme
import com.example.data.ForceSyncResult
import com.example.data.GalleryItem
import com.example.data.HealthRecord
import com.example.data.LocalEcosystemStore
import com.example.data.LocalFamilyStore
import com.example.data.SmartNote
import com.example.data.SyncDiagnosticsState
import com.example.data.SyncStatus
import com.example.data.UiState
import com.example.data.UpdateCheckResult
import com.example.data.UserRole
import com.example.data.VyavaharEntry
import com.example.domain.BulletinNotificationHelper
import com.example.firebase.CrashDiagnostics
import com.example.firebase.initializeFirebase
import com.example.notifications.BulletinSystemNotifier
import com.example.sync.GlobalBaglaSyncService
import com.example.ui.components.BotanicalDeepForest
import com.example.ui.components.BotanicalNavInactive
import com.example.ui.components.LiveNoticeSlideDownBanner
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiNavBadgeIcon
import com.example.ui.components.NavinSageDeep
import com.example.ui.theme.RoyalSageGreen
import com.example.ui.theme.RoyalSageGreenDarkAccent
import com.example.ui.theme.botanicalUiFontFamily
import com.example.ui.components.VamshvrukshIcons
import com.example.ui.screens.ApkPortalAndAdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BloodAndBusinessScreen
import com.example.ui.screens.BusinessHubScreen
import com.example.ui.screens.CommunityEcosystemScreen
import com.example.ui.screens.DigitalIdCardScreen
import com.example.ui.screens.EcosystemHubType
import com.example.ui.screens.EventsGalleryScreen
import com.example.ui.screens.FamilyDirectoryScreen
import com.example.ui.screens.FamilyProfileScreen
import com.example.ui.screens.FamilyTreeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubSection
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.MemberRegistrationDialog
import com.example.ui.screens.AppCreatorScreen
import com.example.ui.screens.FundraisingRootScreen
import com.example.ui.screens.PrivateModuleType
import com.example.ui.screens.PrivateModulesScreen
import com.example.ui.screens.SarthiAiScreen
import com.example.ui.screens.SettingsAndApkOverlayScreen
import com.example.ui.screens.SmartNotebookRootScreen
import com.example.domain.CloudPhotoEncoder
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.theme.BaglaParivarTheme
import com.example.viewmodel.AiAgentViewModel
import com.example.viewmodel.BaglaViewModel
import com.example.viewmodel.FundraisingViewModel
import com.example.viewmodel.LocalBaglaViewModel
import com.example.viewmodel.SarthiAiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var pendingQrMemberRef by mutableStateOf<String?>(null)
    private var pendingOpenBulletin by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 0: Install non-suppressing crash recorder & cross-device cloud photo sync loader
        CrashDiagnostics.install(this)
        CloudPhotoEncoder.install(this)

        // Capture any incoming Digital Family ID Card QR deep link (baglaparivar://member/<ref>)
        pendingQrMemberRef = extractMemberRefFromIntent(intent)
        if (intent?.getBooleanExtra(BulletinSystemNotifier.EXTRA_OPEN_BULLETIN, false) == true) {
            pendingOpenBulletin = true
        }

        // STEP 1: Initialize FirebaseApp for Firestore & Auth (no Firebase App Check)
        val firebaseReady = initializeFirebase(this)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val prefStore = remember(context) { LocalEcosystemStore(context) }
            val systemDark = isSystemInDarkTheme()
            var darkTheme by remember { mutableStateOf(prefStore.loadDarkTheme(systemDark)) }
            var uiFontScale by remember { mutableFloatStateOf(prefStore.loadFontScale()) }
            var festivalTheme by remember { mutableStateOf(prefStore.loadFestivalTheme()) }
            var lowDataMode by remember { mutableStateOf(prefStore.loadLowDataMode()) }
            var morningReminders by remember { mutableStateOf(prefStore.loadMorningReminders()) }

            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = baseDensity.density,
                    fontScale = (baseDensity.fontScale * uiFontScale).coerceIn(0.8f, 1.8f)
                )
            ) {
                BaglaParivarTheme(
                    darkTheme = darkTheme,
                    festivalTheme = festivalTheme
                ) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        AppContent(
                            firebaseReady = firebaseReady,
                            darkTheme = darkTheme,
                            onToggleTheme = {
                                val next = !darkTheme
                                darkTheme = next
                                prefStore.saveDarkTheme(next)
                            },
                            fontScale = uiFontScale,
                            onChangeFontScale = { scale ->
                                val clamped = scale.coerceIn(0.85f, 1.35f)
                                uiFontScale = clamped
                                prefStore.saveFontScale(clamped)
                            },
                            festivalTheme = festivalTheme,
                            onSelectFestivalTheme = { theme ->
                                festivalTheme = theme
                                prefStore.saveFestivalTheme(theme)
                            },
                            lowDataMode = lowDataMode,
                            onToggleLowDataMode = { enabled ->
                                lowDataMode = enabled
                                prefStore.saveLowDataMode(enabled)
                            },
                            morningReminders = morningReminders,
                            onToggleMorningReminders = { enabled ->
                                morningReminders = enabled
                                prefStore.saveMorningReminders(enabled)
                            },
                            pendingQrMemberRef = pendingQrMemberRef,
                            onConsumeQrMemberRef = { pendingQrMemberRef = null },
                            pendingOpenBulletin = pendingOpenBulletin,
                            onConsumeOpenBulletin = { pendingOpenBulletin = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractMemberRefFromIntent(intent)?.let { ref ->
            pendingQrMemberRef = ref
        }
        if (intent.getBooleanExtra(BulletinSystemNotifier.EXTRA_OPEN_BULLETIN, false)) {
            pendingOpenBulletin = true
        }
    }

    private fun extractMemberRefFromIntent(intent: android.content.Intent?): String? {
        val raw = intent?.dataString ?: return null
        return com.example.domain.ContactAndExportHelpers.extractMemberRefFromQrPayload(raw)
    }
}

/**
 * Exact 5-Tab Bottom Navigation Bar (Left to Right):
 * 1. Home (હોમ)
 * 2. Family Tree (વંશવૃક્ષ)
 * 3. Sarthi AI (Center — 3-star sparkle icon, Green theme)
 * 4. Business (બિઝનેસ)
 * 5. Profile (પ્રોફાઈલ)
 */
private enum class MainTab(
    val guLabel: String,
    val enLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("હોમ", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TREE("વંશવૃક્ષ", "Tree", VamshvrukshIcons.TreesFilled, VamshvrukshIcons.TreesOutlined, "nav_tree"),
    SARTHI_AI("Navin AI", "Navin AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_sarthi_ai"),
    BUSINESS("બિઝનેસ", "Business", Icons.Filled.BusinessCenter, Icons.Outlined.BusinessCenter, "nav_business"),
    PROFILE("પ્રોફાઈલ", "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
private fun AppContent(
    firebaseReady: Boolean,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    fontScale: Float,
    onChangeFontScale: (Float) -> Unit,
    festivalTheme: FestivalTheme,
    onSelectFestivalTheme: (FestivalTheme) -> Unit,
    lowDataMode: Boolean,
    onToggleLowDataMode: (Boolean) -> Unit,
    morningReminders: Boolean,
    onToggleMorningReminders: (Boolean) -> Unit,
    pendingQrMemberRef: String? = null,
    onConsumeQrMemberRef: () -> Unit = {},
    pendingOpenBulletin: Boolean = false,
    onConsumeOpenBulletin: () -> Unit = {}
) {
    val context = LocalContext.current
    var currentUser by remember {
        mutableStateOf(
            if (firebaseReady) runCatching { Firebase.auth.currentUser }.getOrNull() else null
        )
    }
    var localModeActive by remember(context) {
        mutableStateOf(LocalFamilyStore.isLocalModeEnabled(context))
    }
    var authSessionNonce by remember { mutableIntStateOf(0) }

    DisposableEffect(firebaseReady) {
        if (!firebaseReady) {
            onDispose { }
        } else {
            val auth = runCatching { Firebase.auth }.getOrNull()
            val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                currentUser = firebaseAuth.currentUser
            }
            auth?.addAuthStateListener(listener)
            onDispose { auth?.removeAuthStateListener(listener) }
        }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            val email = user.email
            val emailFallbackName = email
                ?.substringBefore("@")
                ?.replace(Regex("[._\\-0-9]+"), " ")
                ?.trim()
                ?.takeIf { it.isNotBlank() }
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: emailFallbackName
                ?: ""
            key("${uid}_$authSessionNonce") {
                AuthenticatedBaglaApp(
                    currentUserId = uid,
                    sessionNonce = authSessionNonce,
                    userName = displayName,
                    userEmail = email,
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    fontScale = fontScale,
                    onChangeFontScale = onChangeFontScale,
                    festivalTheme = festivalTheme,
                    onSelectFestivalTheme = onSelectFestivalTheme,
                    lowDataMode = lowDataMode,
                    onToggleLowDataMode = onToggleLowDataMode,
                    morningReminders = morningReminders,
                    onToggleMorningReminders = onToggleMorningReminders,
                    onSessionSignedOut = { authSessionNonce++ },
                    pendingQrMemberRef = pendingQrMemberRef,
                    onConsumeQrMemberRef = onConsumeQrMemberRef,
                    pendingOpenBulletin = pendingOpenBulletin,
                    onConsumeOpenBulletin = onConsumeOpenBulletin
                )
            }
        }

        localModeActive || !firebaseReady -> {
            key("local_mode") {
                LocalBaglaApp(
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    fontScale = fontScale,
                    onChangeFontScale = onChangeFontScale,
                    festivalTheme = festivalTheme,
                    onSelectFestivalTheme = onSelectFestivalTheme,
                    lowDataMode = lowDataMode,
                    onToggleLowDataMode = onToggleLowDataMode,
                    morningReminders = morningReminders,
                    onToggleMorningReminders = onToggleMorningReminders,
                    onOpenGoogleSignIn = {
                        LocalFamilyStore.setLocalModeEnabled(context, false)
                        localModeActive = false
                    },
                    pendingQrMemberRef = pendingQrMemberRef,
                    onConsumeQrMemberRef = onConsumeQrMemberRef,
                    pendingOpenBulletin = pendingOpenBulletin,
                    onConsumeOpenBulletin = onConsumeOpenBulletin
                )
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    LocalFamilyStore.setLocalModeEnabled(context, false)
                    localModeActive = false
                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                },
                onContinueWithoutGmail = {
                    LocalFamilyStore.setLocalModeEnabled(context, true)
                    localModeActive = true
                }
            )
        }
    }
}

@Composable
private fun LocalBaglaApp(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    fontScale: Float,
    onChangeFontScale: (Float) -> Unit,
    festivalTheme: FestivalTheme,
    onSelectFestivalTheme: (FestivalTheme) -> Unit,
    lowDataMode: Boolean,
    onToggleLowDataMode: (Boolean) -> Unit,
    morningReminders: Boolean,
    onToggleMorningReminders: (Boolean) -> Unit,
    onOpenGoogleSignIn: () -> Unit,
    pendingQrMemberRef: String? = null,
    onConsumeQrMemberRef: () -> Unit = {},
    pendingOpenBulletin: Boolean = false,
    onConsumeOpenBulletin: () -> Unit = {}
) {
    val localViewModel: LocalBaglaViewModel = viewModel(
        key = "local_bagla_vm",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                LocalBaglaViewModel(
                    store = LocalFamilyStore(app),
                    ecosystemStore = LocalEcosystemStore(app)
                )
            }
        }
    )
    val aiViewModel: SarthiAiViewModel = viewModel(
        key = "sarthi_ai_local",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                SarthiAiViewModel(ecosystemStore = LocalEcosystemStore(app))
            }
        }
    )
    val aiAgentViewModel: AiAgentViewModel = viewModel(
        key = "ai_agent_local",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AiAgentViewModel(
                    appContext = app,
                    ecosystemStore = LocalEcosystemStore(app),
                    sessionOwnerKey = "local_device"
                )
            }
        }
    )

    val language by localViewModel.language.collectAsStateWithLifecycle()
    val members by localViewModel.members.collectAsStateWithLifecycle()
    val familyProfiles by localViewModel.familyProfiles.collectAsStateWithLifecycle()
    val activityLogs by localViewModel.activityLogs.collectAsStateWithLifecycle()
    val events by localViewModel.events.collectAsStateWithLifecycle()
    val gallery by localViewModel.gallery.collectAsStateWithLifecycle()
    val businesses by localViewModel.businesses.collectAsStateWithLifecycle()
    val likedBusinessIds by localViewModel.likedBusinessIds.collectAsStateWithLifecycle()
    val communityRecords by localViewModel.communityRecords.collectAsStateWithLifecycle()
    val healthRecords by localViewModel.healthRecords.collectAsStateWithLifecycle()
    val vyavaharEntries by localViewModel.vyavaharEntries.collectAsStateWithLifecycle()
    val smartNotes by localViewModel.smartNotes.collectAsStateWithLifecycle()
    val branches by localViewModel.allBranches.collectAsStateWithLifecycle()
    val statusBanner by localViewModel.statusBanner.collectAsStateWithLifecycle()
    val idGenerationHistory by localViewModel.idGenerationHistory.collectAsStateWithLifecycle()
    val currentYearMemberCounter by localViewModel.currentYearMemberCounter.collectAsStateWithLifecycle()

    val context = LocalContext.current
    var savedPersonalName by remember(context) {
        mutableStateOf(LocalFamilyStore.loadPersonalUserName(context))
    }
    val resolvedLocalUserName = remember(savedPersonalName, members, language) {
        savedPersonalName.takeIf { it.isNotBlank() }
            ?: members.firstOrNull()?.displayName(language)?.takeIf { it.isNotBlank() }
            ?: ""
    }

    BaglaAppScaffold(
        language = language,
        darkTheme = darkTheme,
        fontScale = fontScale,
        festivalTheme = festivalTheme,
        lowDataMode = lowDataMode,
        morningReminders = morningReminders,
        userId = "LOCAL_DEVICE",
        userName = resolvedLocalUserName,
        userEmail = null,
        isAdmin = false,
        userRole = UserRole.FAMILY_MEMBER,
        isLocalMode = true,
        onUpdatePersonalName = { newName ->
            LocalFamilyStore.savePersonalUserName(context, newName)
            savedPersonalName = newName.trim()
        },
        members = members,
        familyProfiles = familyProfiles,
        activityLogs = activityLogs,
        events = events,
        gallery = gallery,
        businesses = businesses,
        communityRecords = communityRecords,
        healthRecords = healthRecords,
        vyavaharEntries = vyavaharEntries,
        branches = branches,
        publishedReleases = emptyList(),
        adminReleases = emptyList(),
        adminBuilds = emptyList(),
        updateResult = localViewModel.updateCheckResult,
        updateDismissed = true,
        statusBanner = statusBanner,
        aiViewModel = aiViewModel,
        aiAgentViewModel = aiAgentViewModel,
        onClearStatusBanner = { localViewModel.clearStatusBanner() },
        onToggleLanguage = { localViewModel.toggleLanguage() },
        onSelectLanguage = { localViewModel.setLanguage(it) },
        onToggleTheme = onToggleTheme,
        onChangeFontScale = onChangeFontScale,
        onSelectFestivalTheme = onSelectFestivalTheme,
        onToggleLowDataMode = onToggleLowDataMode,
        onToggleMorningReminders = onToggleMorningReminders,
        onDismissUpdate = {},
        onSaveMember = { m, done -> localViewModel.saveMember(m, done) },
        onBulkUpdateMembers = { ids, fieldKey, newVal, done ->
            localViewModel.bulkUpdateMembersField(ids, fieldKey, newVal, done)
        },
        onDeleteMember = { id -> localViewModel.deleteMember(id) },
        onSaveFamilyProfile = { fp, done -> localViewModel.saveFamilyProfile(fp, done) },
        onDeleteFamilyProfile = { id -> localViewModel.deleteFamilyProfile(id) },
        onLinkBranchToAncestor = { fp, anc, brName, rootId, done ->
            localViewModel.linkUnlinkedBranchToAncestor(fp, anc, brName, rootId, done)
        },
        onSaveEvent = { ev, done -> localViewModel.saveEvent(ev, done) },
        onDeleteEvent = { id -> localViewModel.deleteEvent(id) },
        onUpdateEventRsvp = { ev, choice, count -> localViewModel.updateEventRsvp(ev, choice, count) },
        onAddGalleryItem = { item, done -> localViewModel.addGalleryPhoto(item, done) },
        onUpdateGalleryItem = { item -> localViewModel.updateGalleryPhoto(item) },
        onDeleteGalleryItem = { id -> localViewModel.deleteGalleryPhoto(id) },
        onSaveBusiness = { b, done -> localViewModel.saveBusiness(b, done) },
        onRecommendBusiness = { b -> localViewModel.recommendBusiness(b) },
        onRateBusiness = { b, stars -> localViewModel.rateBusiness(b, stars) },
        onDeleteBusiness = { id -> localViewModel.deleteBusiness(id) },
        onSaveCommunityRecord = { r, done -> localViewModel.saveCommunityRecord(r, done) },
        onDeleteCommunityRecord = { id -> localViewModel.deleteCommunityRecord(id) },
        onSaveHealthRecord = { h, done -> localViewModel.saveHealthRecord(h, done) },
        onDeleteHealthRecord = { id -> localViewModel.deleteHealthRecord(id) },
        onSaveVyavaharEntry = { v, done -> localViewModel.saveVyavaharEntry(v, done) },
        onDeleteVyavaharEntry = { id -> localViewModel.deleteVyavaharEntry(id) },
        smartNotes = smartNotes,
        onSaveSmartNote = { note, done -> localViewModel.saveSmartNote(note, done) },
        onDeleteSmartNote = { id -> localViewModel.deleteSmartNote(id) },
        onExportJsonBackup = { localViewModel.exportBackupJson() },
        onRecheckUpdates = { localViewModel.showCloudSyncRequiredMessage() },
        onCreateRelease = { _, _ -> localViewModel.showCloudSyncRequiredMessage() },
        onUpdateReleaseStatus = { _, _, _, _ -> localViewModel.showCloudSyncRequiredMessage() },
        onDeleteRelease = { _ -> localViewModel.showCloudSyncRequiredMessage() },
        onRecordBuild = { _, _ -> localViewModel.showCloudSyncRequiredMessage() },
        onApproveMember = { id, status -> localViewModel.approveMember(id, status) },
        onSignOut = onOpenGoogleSignIn,
        idGenerationHistory = idGenerationHistory,
        likedBusinessIds = likedBusinessIds,
        currentYearMemberCounter = currentYearMemberCounter,
        isResettingMemberIdCounter = false,
        onResetMemberIdCounter = { onDone -> localViewModel.resetMemberIdCounter(onDone) },
        pendingQrMemberRef = pendingQrMemberRef,
        onConsumeQrMemberRef = onConsumeQrMemberRef,
        pendingOpenBulletin = pendingOpenBulletin,
        onConsumeOpenBulletin = onConsumeOpenBulletin,
        isCommunityFeedLoaded = true
    )
}

@Composable
private fun AuthenticatedBaglaApp(
    currentUserId: String,
    sessionNonce: Int,
    userName: String,
    userEmail: String?,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    fontScale: Float,
    onChangeFontScale: (Float) -> Unit,
    festivalTheme: FestivalTheme,
    onSelectFestivalTheme: (FestivalTheme) -> Unit,
    lowDataMode: Boolean,
    onToggleLowDataMode: (Boolean) -> Unit,
    morningReminders: Boolean,
    onToggleMorningReminders: (Boolean) -> Unit,
    onSessionSignedOut: () -> Unit,
    pendingQrMemberRef: String? = null,
    onConsumeQrMemberRef: () -> Unit = {},
    pendingOpenBulletin: Boolean = false,
    onConsumeOpenBulletin: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val backupExporter = remember(context) { LocalFamilyStore(context) }

    val viewModel: BaglaViewModel = viewModel(
        key = "${currentUserId}_$sessionNonce",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val syncService = GlobalBaglaSyncService.create(app, currentUserId)
                BaglaViewModel(
                    syncService = syncService,
                    localFamilyStore = LocalFamilyStore(app),
                    localEcosystemStore = LocalEcosystemStore(app),
                    currentUserId = currentUserId,
                    currentUserName = userName,
                    currentUserEmail = userEmail
                )
            }
        }
    )

    val aiViewModel: SarthiAiViewModel = viewModel(
        key = "sarthi_ai_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                SarthiAiViewModel(ecosystemStore = LocalEcosystemStore(app))
            }
        }
    )
    val aiAgentViewModel: AiAgentViewModel = viewModel(
        key = "ai_agent_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AiAgentViewModel(
                    appContext = app,
                    ecosystemStore = LocalEcosystemStore(app),
                    sessionOwnerKey = currentUserId
                )
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val userRole by viewModel.currentUserRole.collectAsStateWithLifecycle()
    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val syncDiagnostics by viewModel.syncDiagnostics.collectAsStateWithLifecycle()
    val familyAccessMembers by viewModel.familyAccessMembers.collectAsStateWithLifecycle()
    val isMigrationRunning by viewModel.isMigrationRunning.collectAsStateWithLifecycle()
    val forceSyncResult by viewModel.forceSyncResult.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val familyProfilesState by viewModel.familyProfilesState.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val galleryState by viewModel.galleryState.collectAsStateWithLifecycle()
    val businessesState by viewModel.businessesState.collectAsStateWithLifecycle()
    val communityRecordsState by viewModel.communityRecordsState.collectAsStateWithLifecycle()
    val healthRecordsState by viewModel.healthRecordsState.collectAsStateWithLifecycle()
    val vyavaharEntriesState by viewModel.vyavaharEntriesState.collectAsStateWithLifecycle()
    val smartNotesState by viewModel.smartNotesState.collectAsStateWithLifecycle()
    val publishedReleasesState by viewModel.publishedReleasesState.collectAsStateWithLifecycle()
    val adminReleasesState by viewModel.adminReleasesState.collectAsStateWithLifecycle()
    val adminBuildsState by viewModel.adminBuildsState.collectAsStateWithLifecycle()
    val branches by viewModel.allBranches.collectAsStateWithLifecycle()
    val updateResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val updateDismissed by viewModel.updateDismissed.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val idGenerationHistory by viewModel.idGenerationHistory.collectAsStateWithLifecycle()
    val likedBusinessIds by viewModel.likedBusinessIds.collectAsStateWithLifecycle()
    val currentYearMemberCounter by viewModel.currentYearMemberCounter.collectAsStateWithLifecycle()
    val isResettingMemberIdCounter by viewModel.isResettingMemberIdCounter.collectAsStateWithLifecycle()

    // Apply cloud-synced UI preferences at most once on a fresh install/device without overriding local choices
    val cloudProfile = (userProfileState as? UiState.Success)?.data
    val localPrefStore = remember(context) { LocalEcosystemStore(context) }
    var cloudPrefsHydrated by remember(currentUserId) { mutableStateOf(false) }
    var userEditedPrefsLocally by remember(currentUserId) { mutableStateOf(false) }
    LaunchedEffect(currentUserId, cloudProfile != null) {
        if (cloudProfile != null && !cloudPrefsHydrated && !userEditedPrefsLocally) {
            cloudPrefsHydrated = true
            cloudProfile.fontScale?.let { rawScale ->
                val remoteScale = rawScale.toFloat().coerceIn(0.85f, 1.35f)
                if (kotlin.math.abs(remoteScale - fontScale) > 0.02f) {
                    onChangeFontScale(remoteScale)
                }
            }
            if (!localPrefStore.hasSavedFestivalTheme()) {
                cloudProfile.festivalTheme?.let { rawTheme ->
                    val remoteTheme = FestivalTheme.fromRaw(rawTheme)
                    if (remoteTheme != festivalTheme) {
                        onSelectFestivalTheme(remoteTheme)
                    }
                }
            }
            cloudProfile.lowDataMode?.let { remoteLowData ->
                if (remoteLowData != lowDataMode) {
                    onToggleLowDataMode(remoteLowData)
                }
            }
            cloudProfile.morningReminders?.let { remoteMorning ->
                if (remoteMorning != morningReminders) {
                    onToggleMorningReminders(remoteMorning)
                }
            }
        }
    }

    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val familyProfiles = (familyProfilesState as? UiState.Success)?.data.orEmpty()
    val activityLogs = (activityLogsState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val gallery = (galleryState as? UiState.Success)?.data.orEmpty()
    val businesses = (businessesState as? UiState.Success)?.data.orEmpty()
    val communityRecords = (communityRecordsState as? UiState.Success)?.data.orEmpty()
    val healthRecords = (healthRecordsState as? UiState.Success)?.data.orEmpty()
    val vyavaharEntries = (vyavaharEntriesState as? UiState.Success)?.data.orEmpty()
    val smartNotes = (smartNotesState as? UiState.Success)?.data.orEmpty()
    val publishedReleases = (publishedReleasesState as? UiState.Success)?.data.orEmpty()
    val adminReleases = (adminReleasesState as? UiState.Success)?.data.orEmpty()
    val adminBuilds = (adminBuildsState as? UiState.Success)?.data.orEmpty()

    var savedPersonalName by remember(context) {
        mutableStateOf(LocalFamilyStore.loadPersonalUserName(context))
    }
    val matchedSelfMember = remember(members, userEmail, userName) {
        com.example.domain.FamilyTreeGraphBuilder.findLoggedInUserMember(
            members = members,
            currentUserEmail = userEmail.orEmpty(),
            currentUserName = userName
        )
    }
    val resolvedAuthUserName = remember(savedPersonalName, matchedSelfMember, cloudProfile?.displayName, userName, language) {
        val genericPlaceholders = setOf(
            "બગલા પરિવાર સભ્ય", "બગલા પરિવારના સભ્ય", "બગલા સભ્ય", "પરિવાર સભ્ય",
            "bagla parivar member", "family member", "bagla member"
        )
        fun String?.validPersonal(): String? {
            val t = this?.trim().orEmpty()
            return if (t.isNotBlank() && t.lowercase() !in genericPlaceholders) t else null
        }
        savedPersonalName.validPersonal()
            ?: matchedSelfMember?.displayName(language).validPersonal()
            ?: cloudProfile?.displayName.validPersonal()
            ?: userName.validPersonal()
            ?: ""
    }

    BaglaAppScaffold(
        language = language,
        darkTheme = darkTheme,
        fontScale = fontScale,
        festivalTheme = festivalTheme,
        lowDataMode = lowDataMode,
        morningReminders = morningReminders,
        userId = currentUserId,
        userName = resolvedAuthUserName,
        userEmail = userEmail,
        isAdmin = isAdmin,
        userRole = userRole,
        isLocalMode = false,
        onUpdatePersonalName = { newName ->
            LocalFamilyStore.savePersonalUserName(context, newName)
            savedPersonalName = newName.trim()
        },
        members = members,
        familyProfiles = familyProfiles,
        activityLogs = activityLogs,
        events = events,
        gallery = gallery,
        businesses = businesses,
        communityRecords = communityRecords,
        healthRecords = healthRecords,
        vyavaharEntries = vyavaharEntries,
        branches = branches,
        publishedReleases = publishedReleases,
        adminReleases = adminReleases,
        adminBuilds = adminBuilds,
        updateResult = updateResult,
        updateDismissed = updateDismissed,
        statusBanner = statusBanner,
        aiViewModel = aiViewModel,
        aiAgentViewModel = aiAgentViewModel,
        onClearStatusBanner = { viewModel.clearStatusBanner() },
        onToggleLanguage = { viewModel.toggleLanguage() },
        onSelectLanguage = { viewModel.setLanguage(it) },
        onToggleTheme = onToggleTheme,
        onChangeFontScale = { scale ->
            userEditedPrefsLocally = true
            onChangeFontScale(scale)
            viewModel.syncPreferencesToCloud(fontScale = scale)
        },
        onSelectFestivalTheme = { theme ->
            userEditedPrefsLocally = true
            onSelectFestivalTheme(theme)
            viewModel.syncPreferencesToCloud(festivalTheme = theme)
        },
        onToggleLowDataMode = { enabled ->
            userEditedPrefsLocally = true
            onToggleLowDataMode(enabled)
            viewModel.syncPreferencesToCloud(lowDataMode = enabled)
        },
        onToggleMorningReminders = { enabled ->
            userEditedPrefsLocally = true
            onToggleMorningReminders(enabled)
            viewModel.syncPreferencesToCloud(morningReminders = enabled)
        },
        onDismissUpdate = { viewModel.dismissUpdateBanner() },
        onSaveMember = { m, done -> viewModel.saveMember(m, done) },
        onBulkUpdateMembers = { ids, fieldKey, newVal, done ->
            viewModel.bulkUpdateMembersField(ids, fieldKey, newVal, done)
        },
        onDeleteMember = { id -> viewModel.deleteMember(id) },
        onSaveFamilyProfile = { fp, done -> viewModel.saveFamilyProfile(fp, done) },
        onDeleteFamilyProfile = { id -> viewModel.deleteFamilyProfile(id) },
        onLinkBranchToAncestor = { fp, anc, brName, rootId, done ->
            viewModel.linkUnlinkedBranchToAncestor(fp, anc, brName, rootId, done)
        },
        onSaveEvent = { ev, done -> viewModel.saveEvent(ev, done) },
        onDeleteEvent = { id -> viewModel.deleteEvent(id) },
        onUpdateEventRsvp = { ev, choice, count -> viewModel.updateEventRsvp(ev, choice, count) },
        onAddGalleryItem = { item, done -> viewModel.addGalleryPhoto(item, done) },
        onUpdateGalleryItem = { item -> viewModel.updateGalleryPhoto(item) },
        onDeleteGalleryItem = { id -> viewModel.deleteGalleryPhoto(id) },
        onSaveBusiness = { b, done -> viewModel.saveBusiness(b, done) },
        onRecommendBusiness = { b -> viewModel.recommendBusiness(b) },
        onRateBusiness = { b, stars -> viewModel.rateBusiness(b, stars) },
        onDeleteBusiness = { id -> viewModel.deleteBusiness(id) },
        onSaveCommunityRecord = { r, done -> viewModel.saveCommunityRecord(r, done) },
        onDeleteCommunityRecord = { id -> viewModel.deleteCommunityRecord(id) },
        onSaveHealthRecord = { h, done -> viewModel.saveHealthRecord(h, done) },
        onDeleteHealthRecord = { id -> viewModel.deleteHealthRecord(id) },
        onSaveVyavaharEntry = { v, done -> viewModel.saveVyavaharEntry(v, done) },
        onDeleteVyavaharEntry = { id -> viewModel.deleteVyavaharEntry(id) },
        smartNotes = smartNotes,
        onSaveSmartNote = { note, done -> viewModel.saveSmartNote(note, done) },
        onDeleteSmartNote = { id -> viewModel.deleteSmartNote(id) },
        onExportJsonBackup = { backupExporter.exportBackupJson(members, familyProfiles, events, gallery) },
        onRecheckUpdates = { viewModel.recheckUpdates() },
        onCreateRelease = { rel, done -> viewModel.createAppRelease(rel, done) },
        onUpdateReleaseStatus = { id, status, latest, minCode ->
            viewModel.updateReleaseStatus(id, status, latest, minCode)
        },
        onDeleteRelease = { id -> viewModel.deleteRelease(id) },
        onRecordBuild = { b, done -> viewModel.recordBuildLog(b, done) },
        onApproveMember = { id, status -> viewModel.approveMember(id, status) },
        onSignOut = {
            viewModel.closeSync()
            onSessionSignedOut()
            if (credentialManager != null) {
                signOutUser(credentialManager = credentialManager, scope = scope)
            } else {
                runCatching { Firebase.auth.signOut() }
            }
        },
        syncDiagnostics = syncDiagnostics,
        familyAccessMembers = familyAccessMembers,
        isMigrationRunning = isMigrationRunning,
        onUpdateFamilyMemberRole = { targetUid, role, status ->
            viewModel.updateFamilyAccessRole(targetUid, role, status)
        },
        onTriggerGlobalSyncCheck = { viewModel.triggerGlobalAutoSyncMigration() },
        forceSyncResult = forceSyncResult,
        onDismissForceSyncResult = { viewModel.dismissForceSyncResult() },
        idGenerationHistory = idGenerationHistory,
        likedBusinessIds = likedBusinessIds,
        currentYearMemberCounter = currentYearMemberCounter,
        isResettingMemberIdCounter = isResettingMemberIdCounter,
        onResetMemberIdCounter = { onDone -> viewModel.resetMemberIdCounter(onDone) },
        pendingQrMemberRef = pendingQrMemberRef,
        onConsumeQrMemberRef = onConsumeQrMemberRef,
        pendingOpenBulletin = pendingOpenBulletin,
        onConsumeOpenBulletin = onConsumeOpenBulletin,
        isCommunityFeedLoaded = communityRecordsState !is UiState.Loading
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun BaglaAppScaffold(
    language: AppLanguage,
    darkTheme: Boolean,
    fontScale: Float,
    festivalTheme: FestivalTheme,
    lowDataMode: Boolean,
    morningReminders: Boolean,
    userId: String,
    userName: String,
    userEmail: String?,
    isAdmin: Boolean,
    userRole: UserRole,
    isLocalMode: Boolean,
    members: List<FamilyMember>,
    familyProfiles: List<FamilyProfile>,
    activityLogs: List<ActivityLog>,
    events: List<FamilyEvent>,
    gallery: List<GalleryItem>,
    businesses: List<FamilyBusiness>,
    communityRecords: List<CommunityRecord>,
    healthRecords: List<HealthRecord>,
    vyavaharEntries: List<VyavaharEntry>,
    branches: List<String>,
    publishedReleases: List<AppRelease>,
    adminReleases: List<AppRelease>,
    adminBuilds: List<AppBuild>,
    updateResult: UpdateCheckResult,
    updateDismissed: Boolean,
    statusBanner: String?,
    aiViewModel: SarthiAiViewModel,
    aiAgentViewModel: AiAgentViewModel,
    onClearStatusBanner: () -> Unit,
    onUpdatePersonalName: (String) -> Unit = {},
    onToggleLanguage: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleTheme: () -> Unit,
    onChangeFontScale: (Float) -> Unit,
    onSelectFestivalTheme: (FestivalTheme) -> Unit,
    onToggleLowDataMode: (Boolean) -> Unit,
    onToggleMorningReminders: (Boolean) -> Unit,
    onDismissUpdate: () -> Unit,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit,
    onBulkUpdateMembers: (List<String>, String, String, (Result<Int>) -> Unit) -> Unit = { _, _, _, cb -> cb(Result.success(0)) },
    onDeleteMember: (String) -> Unit,
    onSaveFamilyProfile: (FamilyProfile, () -> Unit) -> Unit,
    onDeleteFamilyProfile: (String) -> Unit,
    onLinkBranchToAncestor: (FamilyProfile, FamilyMember, String, String?, () -> Unit) -> Unit = { _, _, _, _, done -> done() },
    onSaveEvent: (FamilyEvent, () -> Unit) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onUpdateEventRsvp: (FamilyEvent, String, Int) -> Unit,
    onAddGalleryItem: (GalleryItem, () -> Unit) -> Unit,
    onUpdateGalleryItem: (GalleryItem) -> Unit = {},
    onDeleteGalleryItem: (String) -> Unit,
    onSaveBusiness: (FamilyBusiness, () -> Unit) -> Unit,
    onRecommendBusiness: (FamilyBusiness) -> Unit,
    onRateBusiness: (FamilyBusiness, Int) -> Unit = { b, _ -> onRecommendBusiness(b) },
    onDeleteBusiness: (String) -> Unit,
    onSaveCommunityRecord: (CommunityRecord, () -> Unit) -> Unit,
    onDeleteCommunityRecord: (String) -> Unit,
    onSaveHealthRecord: (HealthRecord, () -> Unit) -> Unit,
    onDeleteHealthRecord: (String) -> Unit,
    onSaveVyavaharEntry: (VyavaharEntry, () -> Unit) -> Unit,
    onDeleteVyavaharEntry: (String) -> Unit,
    smartNotes: List<SmartNote> = emptyList(),
    onSaveSmartNote: (SmartNote, (Result<SmartNote>) -> Unit) -> Unit = { n, cb -> cb(Result.success(n)) },
    onDeleteSmartNote: (String) -> Unit = {},
    onExportJsonBackup: () -> String,
    onRecheckUpdates: () -> Unit,
    onCreateRelease: (AppRelease, () -> Unit) -> Unit,
    onUpdateReleaseStatus: (String, String, Boolean, Long) -> Unit,
    onDeleteRelease: (String) -> Unit,
    onRecordBuild: (AppBuild, () -> Unit) -> Unit,
    onApproveMember: (String, String) -> Unit,
    onSignOut: () -> Unit,
    syncDiagnostics: SyncDiagnosticsState = SyncDiagnosticsState(
        status = if (isLocalMode) SyncStatus.LOCAL_ONLY else SyncStatus.ONLINE_SYNCED
    ),
    familyAccessMembers: List<FamilyAccessMember> = emptyList(),
    isMigrationRunning: Boolean = false,
    onUpdateFamilyMemberRole: (String, UserRole, String) -> Unit = { _, _, _ -> },
    onTriggerGlobalSyncCheck: () -> Unit = {},
    forceSyncResult: ForceSyncResult? = null,
    onDismissForceSyncResult: () -> Unit = {},
    idGenerationHistory: List<com.example.domain.IdGenerationHistoryEntry> = emptyList(),
    likedBusinessIds: Set<String> = emptySet(),
    currentYearMemberCounter: Int = 0,
    isResettingMemberIdCounter: Boolean = false,
    onResetMemberIdCounter: ((Boolean, String) -> Unit) -> Unit = { cb -> cb(false, "") },
    pendingQrMemberRef: String? = null,
    onConsumeQrMemberRef: () -> Unit = {},
    pendingOpenBulletin: Boolean = false,
    onConsumeOpenBulletin: () -> Unit = {},
    isCommunityFeedLoaded: Boolean = true
) {
    val context = LocalContext.current
    val wishState by aiViewModel.wishState.collectAsStateWithLifecycle()
    val isGu = language == AppLanguage.GUJARATI

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var activeHubSection by remember { mutableStateOf<HubSection?>(null) }
    var activeEcosystemHub by remember { mutableStateOf<EcosystemHubType?>(null) }
    var activePrivateModule by remember { mutableStateOf<PrivateModuleType?>(null) }
    var activeMemberProfileId by remember { mutableStateOf<String?>(null) }
    var editingMemberFromProfile by remember { mutableStateOf<FamilyMember?>(null) }
    var digitalIdMemberId by remember { mutableStateOf<String?>(null) }
    var showDigitalIdOverlay by remember { mutableStateOf(false) }
    var showFamilyProfilesOverlay by remember { mutableStateOf(false) }
    var showSarthiAiOverlay by remember { mutableStateOf(false) }
    var sarthiPrefillPrompt by remember { mutableStateOf<String?>(null) }
    var showEventsOverlay by remember { mutableStateOf(false) }
    var showDirectoryOverlay by remember { mutableStateOf(false) }
    var showRelationshipFinderOverlay by remember { mutableStateOf(false) }
    var showAppCreatorOverlay by remember { mutableStateOf(false) }
    var showFundraisingOverlay by remember { mutableStateOf(false) }
    var showSmartNotebookOverlay by remember { mutableStateOf(false) }
    var showSettingsApkOverlay by remember { mutableStateOf(false) }
    var showAddMemberFromHome by remember { mutableStateOf(false) }
    var treeHighlightedPathIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var treeHighlightLabel by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    // --- LIVE BULLETIN NOTIFICATIONS & PERMISSIONS ---
    val ecoStore = remember(context) { LocalEcosystemStore(context) }
    var lastSeenNoticeTimestamp by remember(userId) {
        mutableLongStateOf(ecoStore.loadLastSeenNoticeTimestamp(userId))
    }
    var dismissedPinnedIds by remember(userId) {
        mutableStateOf(ecoStore.loadDismissedPinnedNoticeIds(userId))
    }
    var alreadyNotifiedIds by remember(userId) {
        mutableStateOf<Set<String>>(emptySet())
    }
    var baselineInitialized by remember(userId) { mutableStateOf(false) }
    var activeLiveBannerNotice by remember(userId) { mutableStateOf<CommunityRecord?>(null) }
    var notificationPermissionPrompted by remember(userId) { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Granted or denied handled gracefully via BulletinSystemNotifier */ }

    LaunchedEffect(userId) {
        BulletinSystemNotifier.ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !BulletinSystemNotifier.hasNotificationPermission(context) &&
            !notificationPermissionPrompted
        ) {
            notificationPermissionPrompted = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val markAllNoticesSeen: () -> Unit = {
        val latestInFeed = communityRecords
            .filter(BulletinNotificationHelper::isBulletinOrAlertNotice)
            .maxOfOrNull(BulletinNotificationHelper::extractCreatedAtMillis) ?: 0L
        val seenTs = maxOf(lastSeenNoticeTimestamp, latestInFeed, System.currentTimeMillis())
        lastSeenNoticeTimestamp = seenTs
        ecoStore.saveLastSeenNoticeTimestamp(userId, seenTs)
        activeLiveBannerNotice = null
    }

    val saveCommunityRecordWithSelfMute: (CommunityRecord, () -> Unit) -> Unit = { record, onDone ->
        if (BulletinNotificationHelper.isBulletinOrAlertNotice(record)) {
            val nowMs = System.currentTimeMillis()
            val nextSeen = maxOf(lastSeenNoticeTimestamp, nowMs)
            lastSeenNoticeTimestamp = nextSeen
            ecoStore.saveLastSeenNoticeTimestamp(userId, nextSeen)
            if (record.id.isNotBlank()) {
                alreadyNotifiedIds = alreadyNotifiedIds + record.id
            }
        }
        onSaveCommunityRecord(record, onDone)
    }

    val feedEvaluation = remember(
        communityRecords,
        userId,
        lastSeenNoticeTimestamp,
        alreadyNotifiedIds,
        dismissedPinnedIds,
        baselineInitialized
    ) {
        BulletinNotificationHelper.evaluateBulletinFeedState(
            records = communityRecords,
            currentUserId = userId,
            lastSeenTimestampMillis = lastSeenNoticeTimestamp,
            alreadyNotifiedIds = alreadyNotifiedIds,
            dismissedPinnedIds = dismissedPinnedIds,
            hasInitializedBaseline = baselineInitialized
        )
    }

    LaunchedEffect(isCommunityFeedLoaded, communityRecords, activePrivateModule) {
        if (!isCommunityFeedLoaded) return@LaunchedEffect
        val eval = BulletinNotificationHelper.evaluateBulletinFeedState(
            records = communityRecords,
            currentUserId = userId,
            lastSeenTimestampMillis = lastSeenNoticeTimestamp,
            alreadyNotifiedIds = alreadyNotifiedIds,
            dismissedPinnedIds = dismissedPinnedIds,
            hasInitializedBaseline = baselineInitialized
        )
        if (!baselineInitialized) {
            eval.baselineTimestampToPersist?.let { baseline ->
                lastSeenNoticeTimestamp = baseline
                ecoStore.saveLastSeenNoticeTimestamp(userId, baseline)
            }
            baselineInitialized = true
        }
        if (activePrivateModule == PrivateModuleType.NOTIFICATIONS_BULLETIN) {
            if (eval.newlyArrivedNotices.isNotEmpty()) {
                alreadyNotifiedIds = alreadyNotifiedIds + eval.newlyArrivedNotices.map { it.id }
            }
            markAllNoticesSeen()
        } else if (eval.newlyArrivedNotices.isNotEmpty()) {
            val latestNew = eval.newlyArrivedNotices.first()
            alreadyNotifiedIds = alreadyNotifiedIds + eval.newlyArrivedNotices.map { it.id }
            activeLiveBannerNotice = latestNew
            BulletinSystemNotifier.showNoticeNotification(
                context = context,
                notice = latestNew,
                isGu = isGu
            )
        }
    }

    LaunchedEffect(pendingOpenBulletin) {
        if (pendingOpenBulletin) {
            activeMemberProfileId = null
            showDigitalIdOverlay = false
            showFamilyProfilesOverlay = false
            showSarthiAiOverlay = false
            showEventsOverlay = false
            showDirectoryOverlay = false
            showRelationshipFinderOverlay = false
            showAppCreatorOverlay = false
            showFundraisingOverlay = false
            showSmartNotebookOverlay = false
            showSettingsApkOverlay = false
            activeHubSection = null
            activeEcosystemHub = null
            activeLiveBannerNotice = null
            activePrivateModule = PrivateModuleType.NOTIFICATIONS_BULLETIN
            markAllNoticesSeen()
            onConsumeOpenBulletin()
        }
    }

    val openBulletinFromNotification: () -> Unit = {
        activeMemberProfileId = null
        showDigitalIdOverlay = false
        showFamilyProfilesOverlay = false
        showSarthiAiOverlay = false
        showEventsOverlay = false
        showDirectoryOverlay = false
        showRelationshipFinderOverlay = false
        showAppCreatorOverlay = false
        showFundraisingOverlay = false
        showSmartNotebookOverlay = false
        showSettingsApkOverlay = false
        activeHubSection = null
        activeEcosystemHub = null
        activeLiveBannerNotice = null
        activePrivateModule = PrivateModuleType.NOTIFICATIONS_BULLETIN
        markAllNoticesSeen()
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            if (msg.contains("Firestore Path:", ignoreCase = true)) {
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
            snackbarHostState.showSnackbar(msg)
            onClearStatusBanner()
        }
    }

    LaunchedEffect(pendingQrMemberRef, members) {
        val ref = pendingQrMemberRef?.trim().orEmpty()
        if (ref.isNotBlank() && members.isNotEmpty()) {
            val normalizedRef = com.example.domain.BaglaIdSystem.normalizeMemberId(ref)
            val matched = members.firstOrNull { member ->
                member.id.equals(ref, ignoreCase = true) ||
                    member.memberCode.equals(ref, ignoreCase = true) ||
                    member.memberCode.equals(normalizedRef, ignoreCase = true) ||
                    com.example.domain.MemberIdGenerator.resolveDisplayCode(member, members).equals(normalizedRef, ignoreCase = true)
            }
            if (matched != null) {
                showDigitalIdOverlay = false
                digitalIdMemberId = null
                activeMemberProfileId = matched.id
                onConsumeQrMemberRef()
            }
        }
    }

    val anyOverlayOpen = activeMemberProfileId != null ||
        showDigitalIdOverlay ||
        showFamilyProfilesOverlay ||
        showSarthiAiOverlay ||
        showEventsOverlay ||
        showDirectoryOverlay ||
        showRelationshipFinderOverlay ||
        showAppCreatorOverlay ||
        showFundraisingOverlay ||
        showSmartNotebookOverlay ||
        showSettingsApkOverlay ||
        activeHubSection != null ||
        activeEcosystemHub != null ||
        activePrivateModule != null

    BackHandler(enabled = selectedTab != MainTab.HOME && !anyOverlayOpen) {
        selectedTab = MainTab.HOME
    }

    val activeMember = activeMemberProfileId?.let { id -> members.firstOrNull { it.id == id } }
    val hubSection = activeHubSection
    val ecoHub = activeEcosystemHub
    val privModule = activePrivateModule

    CompositionLocalProvider(LocalAppLanguage provides language) {
    Box(modifier = Modifier.fillMaxSize()) {
        when {
            // 1. Digital Family ID Card Overlay
            showDigitalIdOverlay -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { idPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(idPadding)) {
                        DigitalIdCardScreen(
                            language = language,
                            members = members,
                            initialMemberId = digitalIdMemberId,
                            onSaveMember = { updated -> onSaveMember(updated) {} },
                            onOpenMemberProfile = { targetMemberId ->
                                showDigitalIdOverlay = false
                                digitalIdMemberId = null
                                activeMemberProfileId = targetMemberId
                            },
                            onBack = {
                                showDigitalIdOverlay = false
                                digitalIdMemberId = null
                            },
                            familyProfiles = familyProfiles
                        )
                    }
                }
            }
            // 2. Full Dedicated Individual Member Profile Overlay
            activeMember != null -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { profilePadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(profilePadding)) {
                        MemberProfileScreen(
                            member = activeMember,
                            allMembers = members,
                            language = language,
                            onBack = { activeMemberProfileId = null },
                            onOpenMember = { nextId -> activeMemberProfileId = nextId },
                            onEdit = { editingMemberFromProfile = it },
                            onSaveMember = { updated -> onSaveMember(updated) {} },
                            onDelete = { id ->
                                onDeleteMember(id)
                                activeMemberProfileId = null
                            },
                            onOpenDigitalIdCard = { m ->
                                digitalIdMemberId = m.id
                                showDigitalIdOverlay = true
                            }
                        )
                    }
                }
                editingMemberFromProfile?.let { target ->
                    MemberRegistrationDialog(
                        initial = target,
                        allMembers = members,
                        language = language,
                        onDismiss = { editingMemberFromProfile = null },
                        onSave = { updated ->
                            editingMemberFromProfile = null
                            onSaveMember(updated) {}
                        },
                        familyProfiles = familyProfiles
                    )
                }
            }

            // 2b. App Creator ("એપ નિર્માતા") Screen Overlay — visible to all users
            showAppCreatorOverlay -> {
                AppCreatorScreen(
                    language = language,
                    currentUserName = userName,
                    members = members,
                    familyProfiles = familyProfiles,
                    onBack = { showAppCreatorOverlay = false },
                    currentUserEmail = userEmail,
                    communityRecords = communityRecords,
                    onSaveCreatorProfile = { rec -> saveCommunityRecordWithSelfMute(rec) {} }
                )
            }

            // 2c. Dedicated Settings & GitHub APK Updater Overlay (from Home "સેટિંગ્સ & APK" tile)
            showSettingsApkOverlay -> {
                SettingsAndApkOverlayScreen(
                    language = language,
                    updateResult = updateResult,
                    onSelectLanguage = onSelectLanguage,
                    onRecheckUpdates = onRecheckUpdates,
                    onOpenProfileSettings = {
                        showSettingsApkOverlay = false
                        selectedTab = MainTab.PROFILE
                    },
                    onBack = { showSettingsApkOverlay = false }
                )
            }

            // 2e. Bagla Parivar Fundraising & Donations Overlay ("ફાળો / દાન")
            showFundraisingOverlay -> {
                val effectiveAdmin = isAdmin || isLocalMode
                val fundraisingViewModel: FundraisingViewModel = viewModel(
                    key = "fundraising_${userId}_${isLocalMode}_${effectiveAdmin}",
                    factory = viewModelFactory {
                        initializer {
                            FundraisingViewModel(
                                appContext = context.applicationContext,
                                uid = userId,
                                isLocalMode = isLocalMode,
                                isAdmin = effectiveAdmin
                            )
                        }
                    }
                )
                val currentMemberVillage = remember(members, userId, userEmail) {
                    members.firstOrNull {
                        it.createdBy == userId || (!userEmail.isNullOrBlank() && it.email.equals(userEmail, ignoreCase = true))
                    }?.village.orEmpty()
                }
                FundraisingRootScreen(
                    viewModel = fundraisingViewModel,
                    language = language,
                    isAdmin = effectiveAdmin,
                    currentUserName = userName,
                    currentUserVillage = currentMemberVillage,
                    currentUserId = userId,
                    onBack = { showFundraisingOverlay = false }
                )
            }

            // 2f. Bagla Smart Notebook Overlay ("📓 બગલા સ્માર્ટ નોટબુક")
            showSmartNotebookOverlay -> {
                SmartNotebookRootScreen(
                    language = language,
                    onBack = { showSmartNotebookOverlay = false }
                )
            }

            // 3. SARTHI AI Full Assistant Overlay
            showSarthiAiOverlay -> {
                BackHandler { showSarthiAiOverlay = false }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    NavinAiBanyanEmblem(
                                        size = 28.dp,
                                        showGoldenLeafAccents = false,
                                        isDark = darkTheme,
                                        contentDescriptionText = "Navin AI"
                                    )
                                    Text("Navin AI")
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { showSarthiAiOverlay = false },
                                    modifier = Modifier.testTag("sarthi_ai_back")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        )
                    }
                ) { aiPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(aiPadding)
                            .consumeWindowInsets(aiPadding)
                    ) {
                        SarthiAiScreen(
                            aiViewModel = aiViewModel,
                            agentViewModel = aiAgentViewModel,
                            members = members,
                            familyProfiles = familyProfiles,
                            events = events,
                            smartNotes = smartNotes,
                            language = language,
                            isAdmin = isAdmin || isLocalMode,
                            businesses = businesses,
                            communityRecords = communityRecords,
                            onOpenMember = { m ->
                                activeMemberProfileId = m.id
                            },
                            onOpenInTree = { m ->
                                treeHighlightedPathIds = setOf(m.id)
                                treeHighlightLabel = m.displayName(language)
                                showSarthiAiOverlay = false
                                selectedTab = MainTab.TREE
                            },
                            onOpenSettings = {
                                showSarthiAiOverlay = false
                                selectedTab = MainTab.PROFILE
                            },
                            onSaveMember = onSaveMember,
                            onBulkUpdateMembers = onBulkUpdateMembers,
                            onSaveEvent = onSaveEvent,
                            onSaveSmartNote = onSaveSmartNote,
                            onDeleteSmartNote = onDeleteSmartNote,
                            onOpenDigitalIdCard = { memberId ->
                                digitalIdMemberId = memberId
                                showDigitalIdOverlay = true
                            },
                            onHighlightPathInTree = { pathIds, label ->
                                treeHighlightedPathIds = pathIds
                                treeHighlightLabel = label
                                showSarthiAiOverlay = false
                                selectedTab = MainTab.TREE
                            },
                            initialDraftPrompt = sarthiPrefillPrompt,
                            onConsumeInitialDraftPrompt = { sarthiPrefillPrompt = null }
                        )
                    }
                }
            }

            // 4. Events, RSVP & Photo Gallery Overlay
            showEventsOverlay -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { evPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(evPadding)) {
                        EventsGalleryScreen(
                            language = language,
                            members = members,
                            events = events,
                            galleryItems = gallery,
                            onSaveEvent = onSaveEvent,
                            onDeleteEvent = onDeleteEvent,
                            onAddGalleryItem = onAddGalleryItem,
                            onUpdateGalleryItem = onUpdateGalleryItem,
                            onDeleteGalleryItem = onDeleteGalleryItem,
                            onUpdateRsvp = onUpdateEventRsvp,
                            communityRecords = communityRecords,
                            onSaveCommunityRecord = saveCommunityRecordWithSelfMute,
                            onDeleteCommunityRecord = onDeleteCommunityRecord,
                            currentUserId = userId,
                            currentUserName = userName,
                            onBack = { showEventsOverlay = false }
                        )
                    }
                }
            }

            // 5. Full Dedicated Family Profile System Overlay
            showFamilyProfilesOverlay -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { fpPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(fpPadding)) {
                        FamilyProfileScreen(
                            profiles = familyProfiles,
                            members = members,
                            events = events,
                            language = language,
                            isAdmin = isAdmin,
                            onBack = { showFamilyProfilesOverlay = false },
                            onSaveProfile = onSaveFamilyProfile,
                            onDeleteProfile = onDeleteFamilyProfile,
                            onOpenMember = { memberId -> activeMemberProfileId = memberId },
                            onLinkBranchToAncestor = onLinkBranchToAncestor,
                            onOpenTree = { targetProfile, scopedMembers ->
                                val highlightIds = buildSet {
                                    if (targetProfile.headMemberId.isNotBlank()) add(targetProfile.headMemberId)
                                    scopedMembers.forEach { add(it.id) }
                                }
                                treeHighlightedPathIds = highlightIds
                                treeHighlightLabel = targetProfile.displayTitle(language)
                                showFamilyProfilesOverlay = false
                                selectedTab = MainTab.TREE
                            }
                        )
                    }
                }
            }

            // 6. Blood 4x2 / 4-Type Emergency SOS / Analytics & PDF Hub Overlay
            hubSection != null -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { hubPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(hubPadding)) {
                        BloodAndBusinessScreen(
                            language = language,
                            members = members,
                            initialSection = hubSection,
                            sosHistory = communityRecords.filter { it.moduleType == "SOS_ALERT" },
                            familyProfiles = familyProfiles,
                            allCommunityRecords = communityRecords,
                            currentUserName = userName,
                            currentUserEmail = userEmail,
                            onOpenMember = { memberId -> activeMemberProfileId = memberId },
                            onSaveSosRecord = saveCommunityRecordWithSelfMute,
                            onSaveMember = onSaveMember,
                            onAddNewMember = {
                                activeHubSection = null
                                showAddMemberFromHome = true
                            },
                            onBack = { activeHubSection = null }
                        )
                    }
                }
            }

            // 7. Community Ecosystem Hubs (Family Pride, Jobs & Gujarat Exams, Rural Support, Heritage & Bal Gokul)
            ecoHub != null -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { ecoPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(ecoPadding)) {
                        CommunityEcosystemScreen(
                            hubType = ecoHub,
                            language = language,
                            records = communityRecords,
                            members = members,
                            isAdmin = isAdmin,
                            currentUserId = userId,
                            currentUserName = userName,
                            onSaveRecord = saveCommunityRecordWithSelfMute,
                            onDeleteRecord = onDeleteCommunityRecord,
                            onOpenSarthiAi = {
                                sarthiPrefillPrompt = if (ecoHub == EcosystemHubType.HERITAGE_BAL_GOKUL) {
                                    if (language == AppLanguage.GUJARATI) {
                                        "બગલા પરિવારના કુળદેવી ચામુંડા માઁ (રાણેસરી), ગોવદાભાઈ કુળ-ગોત્ર, અને પરિવાર વારસાના ઇતિહાસ-પરંપરાઓ વિશે વિગતવાર સમજાવો."
                                    } else {
                                        "Tell me about Bagla Parivar's Kuldevi Chamunda Maa (Ranesari), Govdabhai clan lineage, and our family heritage archive."
                                    }
                                } else {
                                    null
                                }
                                showSarthiAiOverlay = true
                            },
                            onBack = { activeEcosystemHub = null }
                        )
                    }
                }
            }

            // 8. Private & Special Modules (Health Vault, Vyavahar Diary, Matrimonial, Seva Exchange, Notification Bulletin)
            privModule != null -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { privPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(privPadding)) {
                        PrivateModulesScreen(
                            moduleType = privModule,
                            language = language,
                            members = members,
                            events = events,
                            activityLogs = activityLogs,
                            healthRecords = healthRecords,
                            vyavaharEntries = vyavaharEntries,
                            communityRecords = communityRecords,
                            onSaveHealthRecord = onSaveHealthRecord,
                            onDeleteHealthRecord = onDeleteHealthRecord,
                            onSaveVyavaharEntry = onSaveVyavaharEntry,
                            onDeleteVyavaharEntry = onDeleteVyavaharEntry,
                            onSaveCommunityRecord = saveCommunityRecordWithSelfMute,
                            onDeleteCommunityRecord = onDeleteCommunityRecord,
                            currentUserName = userName,
                            onMarkBulletinSeen = markAllNoticesSeen,
                            onBack = { activePrivateModule = null }
                        )
                    }
                }
            }

            // 8b. Family Directory Overlay (accessible from Home total members & Family Tree)
            showDirectoryOverlay -> {
                BackHandler { showDirectoryOverlay = false }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = { Text(if (isGu) "પરિવાર સભ્ય ડિરેક્ટરી" else "Family Member Directory") },
                            navigationIcon = {
                                IconButton(
                                    onClick = { showDirectoryOverlay = false },
                                    modifier = Modifier.testTag("directory_overlay_back")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                }
                            }
                        )
                    }
                ) { dirPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(dirPadding)) {
                        FamilyDirectoryScreen(
                            language = language,
                            members = members,
                            branches = branches,
                            onOpenMemberProfile = { memberId -> activeMemberProfileId = memberId },
                            onSaveMember = onSaveMember,
                            onOpenDigitalIdCard = { m ->
                                digitalIdMemberId = m.id
                                showDigitalIdOverlay = true
                            }
                        )
                    }
                }
            }

            // 8c. Relationship Finder Dedicated Overlay (accessible from Digital Services -> સંબંધ શોધક)
            showRelationshipFinderOverlay -> {
                BackHandler { showRelationshipFinderOverlay = false }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        val relSageAccent = if (darkTheme) RoyalSageGreenDarkAccent else RoyalSageGreen
                        Column {
                            TopAppBar(
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = if (darkTheme) Color(0xFF161C19) else Color.White,
                                    titleContentColor = relSageAccent,
                                    navigationIconContentColor = relSageAccent
                                ),
                                title = {
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = if (isGu) "સંબંધ શોધક" else "Relationship Finder",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 18.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isGu) "ચોક્કસ ગુજરાતી સંબંધ, પૂર્વજ માર્ગ અને વ્યવહાર સૂચન" else "Exact Gujarati kinship, lineage path & etiquette",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                },
                                navigationIcon = {
                                    IconButton(
                                        onClick = { showRelationshipFinderOverlay = false },
                                        modifier = Modifier.testTag("relationship_finder_back")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                    }
                                }
                            )
                            HorizontalDivider(
                                color = if (darkTheme) Color(0xFF2B3A32) else Color(0xFFC8D8CE)
                            )
                        }
                    }
                ) { relPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(relPadding)) {
                        FamilyTreeScreen(
                            language = language,
                            members = members,
                            branches = branches,
                            onOpenMemberProfile = { memberId -> activeMemberProfileId = memberId },
                            relationshipFinderOnly = true,
                            currentUserName = userName,
                            currentUserEmail = userEmail,
                            onHighlightPathInTree = { pathIds, label ->
                                treeHighlightedPathIds = pathIds
                                treeHighlightLabel = label
                                showRelationshipFinderOverlay = false
                                selectedTab = MainTab.TREE
                            }
                        )
                    }
                }
            }

            // 9. Primary 5-Tab Navigation Scaffold (હોમ, વંશવૃક્ષ, Sarthi AI, બિઝનેસ, પ્રોફાઈલ)
            else -> {
    val sarthiGreen = Color(0xFF1B873F)
    var isSarthiChatInputActive by remember { mutableStateOf(false) }
    val isImeVisible = WindowInsets.isImeVisible
    LaunchedEffect(selectedTab) {
        if (selectedTab != MainTab.SARTHI_AI) {
            isSarthiChatInputActive = false
        }
    }
    val hideBottomNavForChatKeyboard = selectedTab == MainTab.SARTHI_AI && (isSarthiChatInputActive || isImeVisible)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!hideBottomNavForChatKeyboard) {
                val themePrimary = MaterialTheme.colorScheme.primary
                val navBarBg = MaterialTheme.colorScheme.surface
                val inactiveNavColor = MaterialTheme.colorScheme.onSurfaceVariant
                NavigationBar(
                    containerColor = navBarBg
                ) {
                    MainTab.entries.forEach { tab ->
                        val isSelected = selectedTab == tab
                        val navinAiGreen = if (darkTheme) com.example.ui.theme.RoyalSageGreenDarkAccent else com.example.ui.theme.RoyalSageGreen
                        val navinAiIndicatorBg = if (darkTheme) com.example.ui.components.NavinAiSoftSageContainerDark else com.example.ui.components.NavinAiSoftSageContainerLight
                        val activeLabelColor = if (tab == MainTab.SARTHI_AI) navinAiGreen else themePrimary
                        val inactiveLabelColor = inactiveNavColor
                        val navLabelFont = if (tab == MainTab.SARTHI_AI) com.example.ui.theme.InterFontFamily else botanicalUiFontFamily(isGu)
                        val itemColors = when (tab) {
                            MainTab.SARTHI_AI -> NavigationBarItemDefaults.colors(
                                selectedIconColor = navinAiGreen,
                                selectedTextColor = navinAiGreen,
                                indicatorColor = navinAiIndicatorBg,
                                unselectedIconColor = inactiveNavColor,
                                unselectedTextColor = inactiveLabelColor
                            )
                            else -> NavigationBarItemDefaults.colors(
                                selectedIconColor = activeLabelColor,
                                selectedTextColor = activeLabelColor,
                                indicatorColor = themePrimary.copy(alpha = 0.14f),
                                unselectedIconColor = inactiveLabelColor,
                                unselectedTextColor = inactiveLabelColor
                            )
                        }
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { selectedTab = tab },
                            colors = itemColors,
                            icon = {
                                if (tab == MainTab.SARTHI_AI) {
                                    NavinAiNavBadgeIcon(selected = isSelected, isDark = darkTheme)
                                } else {
                                    Icon(
                                        imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.enLabel
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = if (isGu) tab.guLabel else tab.enLabel,
                                    fontFamily = navLabelFont,
                                    fontSize = if (isSelected) 12.5.sp else 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) activeLabelColor else inactiveLabelColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag(tab.tag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    language = language,
                    darkTheme = darkTheme,
                    isLocalMode = isLocalMode,
                    userName = userName,
                    onUpdatePersonalName = onUpdatePersonalName,
                    members = members,
                    events = events,
                    businesses = businesses,
                    communityRecords = communityRecords,
                    branches = branches,
                    updateResult = updateResult,
                    updateDismissed = updateDismissed,
                    wishState = wishState,
                    fontScale = fontScale,
                    onChangeFontScale = onChangeFontScale,
                    onToggleLanguage = onToggleLanguage,
                    onToggleTheme = onToggleTheme,
                    onDismissUpdate = onDismissUpdate,
                    onGenerateWish = { memberName, isBirthday ->
                        aiViewModel.generateCelebrationWish(
                            memberName = memberName,
                            isBirthday = isBirthday,
                            language = language
                        )
                    },
                    onResetWish = { aiViewModel.resetWishState() },
                    onOpenMember = { id -> activeMemberProfileId = id },
                    onOpenHub = { section -> activeHubSection = section },
                    onOpenEcosystemHub = { hub -> activeEcosystemHub = hub },
                    onOpenPrivateModule = { mod -> activePrivateModule = mod },
                    onOpenDigitalIdCard = {
                        digitalIdMemberId = members.firstOrNull()?.id
                        showDigitalIdOverlay = true
                    },
                    onOpenFamilyProfiles = { showFamilyProfilesOverlay = true },
                    onNavigateToDirectory = { showDirectoryOverlay = true },
                    onNavigateToTree = { selectedTab = MainTab.TREE },
                    onOpenRelationshipFinder = { showRelationshipFinderOverlay = true },
                    onAddNewMember = { showAddMemberFromHome = true },
                    onNavigateToBusiness = { selectedTab = MainTab.BUSINESS },
                    onNavigateToAi = { selectedTab = MainTab.SARTHI_AI },
                    onNavigateToEvents = { showEventsOverlay = true },
                    onNavigateToProfile = { showSettingsApkOverlay = true },
                    onOpenAppCreator = { showAppCreatorOverlay = true },
                    onOpenFundraising = { showFundraisingOverlay = true },
                    onOpenSmartNotebook = { showSmartNotebookOverlay = true },
                    unreadNoticesCount = feedEvaluation.unreadCount,
                    pinnedNotice = feedEvaluation.topPinnedNotice,
                    onDismissPinnedNotice = { noticeId ->
                        if (noticeId.isNotBlank()) {
                            val updated = dismissedPinnedIds + noticeId
                            dismissedPinnedIds = updated
                            ecoStore.saveDismissedPinnedNoticeIds(userId, updated)
                        }
                    },
                    syncDiagnostics = syncDiagnostics
                )

                MainTab.TREE -> FamilyTreeScreen(
                    language = language,
                    members = members,
                    branches = branches,
                    onOpenMemberProfile = { memberId -> activeMemberProfileId = memberId },
                    onOpenDirectory = { showDirectoryOverlay = true },
                    currentUserName = userName,
                    currentUserEmail = userEmail,
                    onSaveMember = onSaveMember,
                    externalHighlightedPathIds = treeHighlightedPathIds,
                    externalHighlightLabel = treeHighlightLabel,
                    onClearExternalHighlight = {
                        treeHighlightedPathIds = emptySet()
                        treeHighlightLabel = null
                    },
                    familyProfiles = familyProfiles,
                    isAdmin = isAdmin,
                    onSaveFamilyProfile = onSaveFamilyProfile,
                    onLinkBranchToAncestor = onLinkBranchToAncestor
                )

                MainTab.SARTHI_AI -> SarthiAiScreen(
                    aiViewModel = aiViewModel,
                    agentViewModel = aiAgentViewModel,
                    members = members,
                    familyProfiles = familyProfiles,
                    events = events,
                    smartNotes = smartNotes,
                    language = language,
                    isAdmin = isAdmin || isLocalMode,
                    businesses = businesses,
                    communityRecords = communityRecords,
                    onOpenMember = { m -> activeMemberProfileId = m.id },
                    onOpenInTree = { m ->
                        treeHighlightedPathIds = setOf(m.id)
                        treeHighlightLabel = m.displayName(language)
                        showSarthiAiOverlay = false
                        selectedTab = MainTab.TREE
                    },
                    onOpenSettings = { selectedTab = MainTab.PROFILE },
                    onInputFocusChanged = { active -> isSarthiChatInputActive = active },
                    onSaveMember = onSaveMember,
                    onBulkUpdateMembers = onBulkUpdateMembers,
                    onSaveEvent = onSaveEvent,
                    onSaveSmartNote = onSaveSmartNote,
                    onDeleteSmartNote = onDeleteSmartNote,
                    onOpenDigitalIdCard = { memberId ->
                        digitalIdMemberId = memberId
                        showDigitalIdOverlay = true
                    },
                    onHighlightPathInTree = { pathIds, label ->
                        treeHighlightedPathIds = pathIds
                        treeHighlightLabel = label
                        showSarthiAiOverlay = false
                        selectedTab = MainTab.TREE
                    }
                )

                MainTab.BUSINESS -> BusinessHubScreen(
                    language = language,
                    businesses = businesses,
                    members = members,
                    onSaveBusiness = onSaveBusiness,
                    onRecommendBusiness = onRecommendBusiness,
                    onRateBusiness = onRateBusiness,
                    onDeleteBusiness = onDeleteBusiness,
                    currentUserId = userId,
                    currentUserName = userName,
                    currentUserRole = userRole,
                    isAdmin = isAdmin,
                    likedBusinessIds = likedBusinessIds
                )

                MainTab.PROFILE -> ApkPortalAndAdminScreen(
                    language = language,
                    userId = userId,
                    userName = userName,
                    userEmail = userEmail,
                    isAdmin = isAdmin,
                    userRole = userRole,
                    publishedReleases = publishedReleases,
                    adminReleases = adminReleases,
                    adminBuilds = adminBuilds,
                    members = members,
                    familyProfiles = familyProfiles,
                    branches = branches,
                    activityLogs = activityLogs,
                    updateResult = updateResult,
                    onToggleLanguage = onToggleLanguage,
                    onSelectLanguage = onSelectLanguage,
                    onRecheckUpdates = onRecheckUpdates,
                    onOpenFamilyProfiles = { showFamilyProfilesOverlay = true },
                    onExportJsonBackup = onExportJsonBackup,
                    onCreateRelease = onCreateRelease,
                    onUpdateReleaseStatus = onUpdateReleaseStatus,
                    onDeleteRelease = onDeleteRelease,
                    onRecordBuild = onRecordBuild,
                    onApproveMember = onApproveMember,
                    onSignOut = onSignOut,
                    onSaveMember = onSaveMember,
                    onOpenAppCreator = { showAppCreatorOverlay = true },
                    isLocalMode = isLocalMode,
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    fontScale = fontScale,
                    onChangeFontScale = onChangeFontScale,
                    festivalTheme = festivalTheme,
                    onSelectFestivalTheme = onSelectFestivalTheme,
                    lowDataMode = lowDataMode,
                    onToggleLowDataMode = onToggleLowDataMode,
                    morningReminders = morningReminders,
                    onToggleMorningReminders = onToggleMorningReminders,
                    onOpenDigitalIdCard = { targetMemberId ->
                        digitalIdMemberId = targetMemberId ?: members.firstOrNull()?.id
                        showDigitalIdOverlay = true
                    },
                    onOpenHealthVault = { activePrivateModule = PrivateModuleType.HEALTH_VAULT },
                    onOpenVyavaharDiary = { activePrivateModule = PrivateModuleType.VYAVAHAR_DIARY },
                    onOpenNotifications = { activePrivateModule = PrivateModuleType.NOTIFICATIONS_BULLETIN },
                    syncDiagnostics = syncDiagnostics,
                    familyAccessMembers = familyAccessMembers,
                    isMigrationRunning = isMigrationRunning,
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
        } // end else -> Primary 5-Tab Navigation Scaffold
        } // end when

        // Live Slide-Down Notification Banner overlaid at top of Home or active screen
        val bannerNotice = activeLiveBannerNotice
        AnimatedVisibility(
            visible = bannerNotice != null && activePrivateModule != PrivateModuleType.NOTIFICATIONS_BULLETIN,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            if (bannerNotice != null) {
                LiveNoticeSlideDownBanner(
                    notice = bannerNotice,
                    language = language,
                    onOpen = openBulletinFromNotification,
                    onDismiss = { activeLiveBannerNotice = null }
                )
            }
        }
    } // end root Box

    if (showAddMemberFromHome) {
        MemberRegistrationDialog(
            initial = null,
            allMembers = members,
            language = language,
            onDismiss = { showAddMemberFromHome = false },
            onSave = { newMember ->
                showAddMemberFromHome = false
                onSaveMember(newMember) {}
            },
            familyProfiles = familyProfiles
        )
    }
    } // end CompositionLocalProvider(LocalAppLanguage)
}

package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.FamilyRepository
import com.example.data.GalleryItem
import com.example.data.LocalFamilyStore
import com.example.data.ReleaseRepository
import com.example.data.UiState
import com.example.data.UpdateCheckResult
import com.example.data.UserRole
import com.example.firebase.CrashDiagnostics
import com.example.firebase.configureAppCheck
import com.example.ui.screens.ApkPortalAndAdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BloodAndBusinessScreen
import com.example.ui.screens.EventsGalleryScreen
import com.example.ui.screens.FamilyDirectoryScreen
import com.example.ui.screens.FamilyProfileScreen
import com.example.ui.screens.FamilyTreeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubSection
import com.example.ui.screens.MemberProfileScreen
import com.example.ui.screens.MemberRegistrationDialog
import com.example.ui.screens.SarthiAiScreen
import com.example.ui.theme.BaglaParivarTheme
import com.example.viewmodel.BaglaViewModel
import com.example.viewmodel.LocalBaglaViewModel
import com.example.viewmodel.SarthiAiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 0: Install non-suppressing crash recorder for on-device diagnostics
        CrashDiagnostics.install(this)

        // STEP 1: Configure Firebase & App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls
        val firebaseReady = configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkTheme by remember { mutableStateOf(systemDark) }

            BaglaParivarTheme(darkTheme = darkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppContent(
                        firebaseReady = firebaseReady,
                        darkTheme = darkTheme,
                        onToggleTheme = { darkTheme = !darkTheme }
                    )
                }
            }
        }
    }
}

private enum class MainTab(
    val guLabel: String,
    val enLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
) {
    HOME("ઘર", "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    FAMILY("પરિવાર", "Family", Icons.Filled.Groups, Icons.Outlined.Groups, "nav_family"),
    AI("સારથી AI", "SARTHI AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_sarthi_ai"),
    EVENTS("પ્રસંગો", "Events", Icons.Filled.Event, Icons.Outlined.Event, "nav_events"),
    APK("APK & એપ", "APK & App", Icons.Filled.SystemUpdate, Icons.Outlined.SystemUpdate, "nav_apk")
}

@Composable
private fun AppContent(
    firebaseReady: Boolean,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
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
            val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "બગલા સભ્ય"
            val email = user.email
            key(uid) {
                AuthenticatedBaglaApp(
                    currentUserId = uid,
                    userName = displayName,
                    userEmail = email,
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme
                )
            }
        }

        localModeActive || !firebaseReady -> {
            key("local_mode") {
                LocalBaglaApp(
                    darkTheme = darkTheme,
                    onToggleTheme = onToggleTheme,
                    onOpenGoogleSignIn = {
                        LocalFamilyStore.setLocalModeEnabled(context, false)
                        localModeActive = false
                    }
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
    onOpenGoogleSignIn: () -> Unit
) {
    val localViewModel: LocalBaglaViewModel = viewModel(
        key = "local_bagla_vm",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                LocalBaglaViewModel(LocalFamilyStore(app))
            }
        }
    )
    val aiViewModel: SarthiAiViewModel = viewModel(
        key = "sarthi_ai_local",
        factory = viewModelFactory {
            initializer { SarthiAiViewModel() }
        }
    )

    val language by localViewModel.language.collectAsStateWithLifecycle()
    val members by localViewModel.members.collectAsStateWithLifecycle()
    val familyProfiles by localViewModel.familyProfiles.collectAsStateWithLifecycle()
    val activityLogs by localViewModel.activityLogs.collectAsStateWithLifecycle()
    val events by localViewModel.events.collectAsStateWithLifecycle()
    val gallery by localViewModel.gallery.collectAsStateWithLifecycle()
    val branches by localViewModel.allBranches.collectAsStateWithLifecycle()
    val statusBanner by localViewModel.statusBanner.collectAsStateWithLifecycle()

    BaglaAppScaffold(
        language = language,
        darkTheme = darkTheme,
        userId = "LOCAL_DEVICE",
        userName = if (language == AppLanguage.GUJARATI) "બગલા પરિવાર સભ્ય" else "Bagla Parivar Member",
        userEmail = null,
        isAdmin = false,
        userRole = UserRole.FAMILY_MEMBER,
        isLocalMode = true,
        members = members,
        familyProfiles = familyProfiles,
        activityLogs = activityLogs,
        events = events,
        gallery = gallery,
        branches = branches,
        publishedReleases = emptyList(),
        adminReleases = emptyList(),
        adminBuilds = emptyList(),
        updateResult = localViewModel.updateCheckResult,
        updateDismissed = true,
        statusBanner = statusBanner,
        aiViewModel = aiViewModel,
        onClearStatusBanner = { localViewModel.clearStatusBanner() },
        onToggleLanguage = { localViewModel.toggleLanguage() },
        onToggleTheme = onToggleTheme,
        onDismissUpdate = {},
        onSaveMember = { m, done -> localViewModel.saveMember(m, done) },
        onDeleteMember = { id -> localViewModel.deleteMember(id) },
        onSaveFamilyProfile = { fp, done -> localViewModel.saveFamilyProfile(fp, done) },
        onDeleteFamilyProfile = { id -> localViewModel.deleteFamilyProfile(id) },
        onSaveEvent = { ev, done -> localViewModel.saveEvent(ev, done) },
        onDeleteEvent = { id -> localViewModel.deleteEvent(id) },
        onAddGalleryItem = { item, done -> localViewModel.addGalleryPhoto(item, done) },
        onDeleteGalleryItem = { id -> localViewModel.deleteGalleryPhoto(id) },
        onExportJsonBackup = { localViewModel.exportBackupJson() },
        onRecheckUpdates = { localViewModel.showCloudSyncRequiredMessage() },
        onCreateRelease = { _, _ -> localViewModel.showCloudSyncRequiredMessage() },
        onUpdateReleaseStatus = { _, _, _, _ -> localViewModel.showCloudSyncRequiredMessage() },
        onDeleteRelease = { _ -> localViewModel.showCloudSyncRequiredMessage() },
        onRecordBuild = { _, _ -> localViewModel.showCloudSyncRequiredMessage() },
        onApproveMember = { _, _ -> localViewModel.showCloudSyncRequiredMessage() },
        onSignOut = onOpenGoogleSignIn
    )
}

@Composable
private fun AuthenticatedBaglaApp(
    currentUserId: String,
    userName: String,
    userEmail: String?,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val backupExporter = remember(context) { LocalFamilyStore(context) }

    val viewModel: BaglaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BaglaViewModel(
                    familyRepository = FamilyRepository(db),
                    releaseRepository = ReleaseRepository(db),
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
            initializer { SarthiAiViewModel() }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val userRole by viewModel.currentUserRole.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
    val familyProfilesState by viewModel.familyProfilesState.collectAsStateWithLifecycle()
    val activityLogsState by viewModel.activityLogsState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val galleryState by viewModel.galleryState.collectAsStateWithLifecycle()
    val publishedReleasesState by viewModel.publishedReleasesState.collectAsStateWithLifecycle()
    val adminReleasesState by viewModel.adminReleasesState.collectAsStateWithLifecycle()
    val adminBuildsState by viewModel.adminBuildsState.collectAsStateWithLifecycle()
    val branches by viewModel.allBranches.collectAsStateWithLifecycle()
    val updateResult by viewModel.updateCheckResult.collectAsStateWithLifecycle()
    val updateDismissed by viewModel.updateDismissed.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val members = (membersState as? UiState.Success)?.data.orEmpty()
    val familyProfiles = (familyProfilesState as? UiState.Success)?.data.orEmpty()
    val activityLogs = (activityLogsState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val gallery = (galleryState as? UiState.Success)?.data.orEmpty()
    val publishedReleases = (publishedReleasesState as? UiState.Success)?.data.orEmpty()
    val adminReleases = (adminReleasesState as? UiState.Success)?.data.orEmpty()
    val adminBuilds = (adminBuildsState as? UiState.Success)?.data.orEmpty()

    BaglaAppScaffold(
        language = language,
        darkTheme = darkTheme,
        userId = currentUserId,
        userName = userName,
        userEmail = userEmail,
        isAdmin = isAdmin,
        userRole = userRole,
        isLocalMode = false,
        members = members,
        familyProfiles = familyProfiles,
        activityLogs = activityLogs,
        events = events,
        gallery = gallery,
        branches = branches,
        publishedReleases = publishedReleases,
        adminReleases = adminReleases,
        adminBuilds = adminBuilds,
        updateResult = updateResult,
        updateDismissed = updateDismissed,
        statusBanner = statusBanner,
        aiViewModel = aiViewModel,
        onClearStatusBanner = { viewModel.clearStatusBanner() },
        onToggleLanguage = { viewModel.toggleLanguage() },
        onToggleTheme = onToggleTheme,
        onDismissUpdate = { viewModel.dismissUpdateBanner() },
        onSaveMember = { m, done -> viewModel.saveMember(m, done) },
        onDeleteMember = { id -> viewModel.deleteMember(id) },
        onSaveFamilyProfile = { fp, done -> viewModel.saveFamilyProfile(fp, done) },
        onDeleteFamilyProfile = { id -> viewModel.deleteFamilyProfile(id) },
        onSaveEvent = { ev, done -> viewModel.saveEvent(ev, done) },
        onDeleteEvent = { id -> viewModel.deleteEvent(id) },
        onAddGalleryItem = { item, done -> viewModel.addGalleryPhoto(item, done) },
        onDeleteGalleryItem = { id -> viewModel.deleteGalleryPhoto(id) },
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
            if (credentialManager != null) {
                signOutUser(credentialManager = credentialManager, scope = scope)
            } else {
                runCatching { Firebase.auth.signOut() }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BaglaAppScaffold(
    language: AppLanguage,
    darkTheme: Boolean,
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
    branches: List<String>,
    publishedReleases: List<AppRelease>,
    adminReleases: List<AppRelease>,
    adminBuilds: List<AppBuild>,
    updateResult: UpdateCheckResult,
    updateDismissed: Boolean,
    statusBanner: String?,
    aiViewModel: SarthiAiViewModel,
    onClearStatusBanner: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onDismissUpdate: () -> Unit,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit,
    onDeleteMember: (String) -> Unit,
    onSaveFamilyProfile: (FamilyProfile, () -> Unit) -> Unit,
    onDeleteFamilyProfile: (String) -> Unit,
    onSaveEvent: (FamilyEvent, () -> Unit) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onAddGalleryItem: (GalleryItem, () -> Unit) -> Unit,
    onDeleteGalleryItem: (String) -> Unit,
    onExportJsonBackup: () -> String,
    onRecheckUpdates: () -> Unit,
    onCreateRelease: (AppRelease, () -> Unit) -> Unit,
    onUpdateReleaseStatus: (String, String, Boolean, Long) -> Unit,
    onDeleteRelease: (String) -> Unit,
    onRecordBuild: (AppBuild, () -> Unit) -> Unit,
    onApproveMember: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    val wishState by aiViewModel.wishState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var familySubTab by remember { mutableIntStateOf(0) } // 0 = Directory, 1 = Vamshvruksh & Relationship Finder
    var activeHubSection by remember { mutableStateOf<HubSection?>(null) }
    var activeMemberProfileId by remember { mutableStateOf<String?>(null) }
    var editingMemberFromProfile by remember { mutableStateOf<FamilyMember?>(null) }
    var showFamilyProfilesOverlay by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusBanner()
        }
    }

    // Back handling priority: Member Profile → Family Profiles → Hub → Secondary Tabs → Home
    BackHandler(enabled = selectedTab != MainTab.HOME && activeHubSection == null && activeMemberProfileId == null && !showFamilyProfilesOverlay) {
        selectedTab = MainTab.HOME
    }

    // 1. Full Dedicated Individual Member Profile Overlay
    val activeMember = activeMemberProfileId?.let { id -> members.firstOrNull { it.id == id } }
    if (activeMember != null) {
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
                    onSaveMember(updated) { editingMemberFromProfile = null }
                }
            )
        }
        return
    }

    // 2. Full Dedicated Family Profile System Overlay
    if (showFamilyProfilesOverlay) {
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
                    onBack = { showFamilyProfilesOverlay = false },
                    onSaveProfile = onSaveFamilyProfile,
                    onDeleteProfile = onDeleteFamilyProfile,
                    onOpenMember = { memberId ->
                        activeMemberProfileId = memberId
                    }
                )
            }
        }
        return
    }

    // 3. Blood SOS / Business / Analytics Hub Overlay
    val hubSection = activeHubSection
    if (hubSection != null) {
        BackHandler { activeHubSection = null }
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing
        ) { hubPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(hubPadding)
            ) {
                BloodAndBusinessScreen(
                    language = language,
                    members = members,
                    initialSection = hubSection,
                    onBack = { activeHubSection = null }
                )
            }
        }
        return
    }

    // 4. Primary Navigation Scaffold
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.enLabel
                            )
                        },
                        label = {
                            Text(
                                text = if (language == AppLanguage.GUJARATI) tab.guLabel else tab.enLabel,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag(tab.tag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    language = language,
                    darkTheme = darkTheme,
                    userName = userName,
                    members = members,
                    events = events,
                    branches = branches,
                    updateResult = updateResult,
                    updateDismissed = updateDismissed,
                    wishState = wishState,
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
                    onOpenHub = { section -> activeHubSection = section },
                    onOpenFamilyProfiles = { showFamilyProfilesOverlay = true },
                    onNavigateToDirectory = {
                        familySubTab = 0
                        selectedTab = MainTab.FAMILY
                    },
                    onNavigateToTree = {
                        familySubTab = 1
                        selectedTab = MainTab.FAMILY
                    },
                    onNavigateToAi = { selectedTab = MainTab.AI },
                    onNavigateToEvents = { selectedTab = MainTab.EVENTS },
                    onNavigateToApkPortal = { selectedTab = MainTab.APK }
                )

                MainTab.FAMILY -> Column(modifier = Modifier.fillMaxSize()) {
                    val isGu = language == AppLanguage.GUJARATI
                    TabRow(selectedTabIndex = familySubTab) {
                        Tab(
                            selected = familySubTab == 0,
                            onClick = { familySubTab = 0 },
                            text = { Text(if (isGu) "ડિરેક્ટરી" else "Directory") },
                            icon = { Icon(Icons.Filled.Groups, contentDescription = null) }
                        )
                        Tab(
                            selected = familySubTab == 1,
                            onClick = { familySubTab = 1 },
                            text = { Text(if (isGu) "વંશવૃક્ષ & સંબંધ" else "Vamshvruksh") },
                            icon = { Icon(Icons.Filled.AccountTree, contentDescription = null) }
                        )
                    }
                    if (familySubTab == 0) {
                        FamilyDirectoryScreen(
                            language = language,
                            members = members,
                            branches = branches,
                            onOpenMemberProfile = { memberId -> activeMemberProfileId = memberId },
                            onSaveMember = onSaveMember
                        )
                    } else {
                        FamilyTreeScreen(
                            language = language,
                            members = members,
                            branches = branches,
                            onOpenMemberProfile = { memberId -> activeMemberProfileId = memberId }
                        )
                    }
                }

                MainTab.AI -> SarthiAiScreen(
                    aiViewModel = aiViewModel,
                    members = members,
                    familyProfiles = familyProfiles,
                    events = events,
                    language = language
                )

                MainTab.EVENTS -> EventsGalleryScreen(
                    language = language,
                    members = members,
                    events = events,
                    galleryItems = gallery,
                    onSaveEvent = onSaveEvent,
                    onDeleteEvent = onDeleteEvent,
                    onAddGalleryItem = onAddGalleryItem,
                    onDeleteGalleryItem = onDeleteGalleryItem
                )

                MainTab.APK -> ApkPortalAndAdminScreen(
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
                    onRecheckUpdates = onRecheckUpdates,
                    onOpenFamilyProfiles = { showFamilyProfilesOverlay = true },
                    onExportJsonBackup = onExportJsonBackup,
                    onCreateRelease = onCreateRelease,
                    onUpdateReleaseStatus = onUpdateReleaseStatus,
                    onDeleteRelease = onDeleteRelease,
                    onRecordBuild = onRecordBuild,
                    onApproveMember = onApproveMember,
                    onSignOut = onSignOut,
                    isLocalMode = isLocalMode
                )
            }
        }
    }
}

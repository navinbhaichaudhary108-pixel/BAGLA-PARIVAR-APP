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
import androidx.compose.material.icons.outlined.AccountTree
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
import com.example.data.AppBuild
import com.example.data.AppLanguage
import com.example.data.AppRelease
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyRepository
import com.example.data.GalleryItem
import com.example.data.LocalFamilyStore
import com.example.data.ReleaseRepository
import com.example.data.UiState
import com.example.data.UpdateCheckResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.firebase.CrashDiagnostics
import com.example.firebase.configureAppCheck
import com.example.ui.screens.ApkPortalAndAdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BaglaAiScreen
import com.example.ui.screens.BloodAndBusinessScreen
import com.example.ui.screens.EventsGalleryScreen
import com.example.ui.screens.FamilyDirectoryScreen
import com.example.ui.screens.FamilyTreeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HubSection
import com.example.ui.theme.BaglaParivarTheme
import com.example.viewmodel.BaglaAiViewModel
import com.example.viewmodel.BaglaViewModel
import com.example.viewmodel.LocalBaglaViewModel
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
    AI("BAGLA AI", "BAGLA AI", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_ai"),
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
    val aiViewModel: BaglaAiViewModel = viewModel(
        key = "ai_local",
        factory = viewModelFactory {
            initializer { BaglaAiViewModel() }
        }
    )

    val language by localViewModel.language.collectAsStateWithLifecycle()
    val members by localViewModel.members.collectAsStateWithLifecycle()
    val events by localViewModel.events.collectAsStateWithLifecycle()
    val gallery by localViewModel.gallery.collectAsStateWithLifecycle()
    val branches by localViewModel.allBranches.collectAsStateWithLifecycle()
    val statusBanner by localViewModel.statusBanner.collectAsStateWithLifecycle()

    BaglaAppScaffold(
        language = language,
        darkTheme = darkTheme,
        userName = if (language == AppLanguage.GUJARATI) "બગલા પરિવાર સભ્ય" else "Bagla Parivar Member",
        userEmail = null,
        isAdmin = false,
        isLocalMode = true,
        members = members,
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
        onSaveEvent = { ev, done -> localViewModel.saveEvent(ev, done) },
        onDeleteEvent = { id -> localViewModel.deleteEvent(id) },
        onAddGalleryItem = { item, done -> localViewModel.addGalleryPhoto(item, done) },
        onDeleteGalleryItem = { id -> localViewModel.deleteGalleryPhoto(id) },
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

    val aiViewModel: BaglaAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { BaglaAiViewModel() }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val membersState by viewModel.membersState.collectAsStateWithLifecycle()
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
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val gallery = (galleryState as? UiState.Success)?.data.orEmpty()
    val publishedReleases = (publishedReleasesState as? UiState.Success)?.data.orEmpty()
    val adminReleases = (adminReleasesState as? UiState.Success)?.data.orEmpty()
    val adminBuilds = (adminBuildsState as? UiState.Success)?.data.orEmpty()

    BaglaAppScaffold(
        language = language,
        darkTheme = darkTheme,
        userName = userName,
        userEmail = userEmail,
        isAdmin = isAdmin,
        isLocalMode = false,
        members = members,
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
        onSaveEvent = { ev, done -> viewModel.saveEvent(ev, done) },
        onDeleteEvent = { id -> viewModel.deleteEvent(id) },
        onAddGalleryItem = { item, done -> viewModel.addGalleryPhoto(item, done) },
        onDeleteGalleryItem = { id -> viewModel.deleteGalleryPhoto(id) },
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
    userName: String,
    userEmail: String?,
    isAdmin: Boolean,
    isLocalMode: Boolean,
    members: List<FamilyMember>,
    events: List<FamilyEvent>,
    gallery: List<GalleryItem>,
    branches: List<String>,
    publishedReleases: List<AppRelease>,
    adminReleases: List<AppRelease>,
    adminBuilds: List<AppBuild>,
    updateResult: UpdateCheckResult,
    updateDismissed: Boolean,
    statusBanner: String?,
    aiViewModel: BaglaAiViewModel,
    onClearStatusBanner: () -> Unit,
    onToggleLanguage: () -> Unit,
    onToggleTheme: () -> Unit,
    onDismissUpdate: () -> Unit,
    onSaveMember: (FamilyMember, () -> Unit) -> Unit,
    onDeleteMember: (String) -> Unit,
    onSaveEvent: (FamilyEvent, () -> Unit) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onAddGalleryItem: (GalleryItem, () -> Unit) -> Unit,
    onDeleteGalleryItem: (String) -> Unit,
    onRecheckUpdates: () -> Unit,
    onCreateRelease: (AppRelease, () -> Unit) -> Unit,
    onUpdateReleaseStatus: (String, String, Boolean, Long) -> Unit,
    onDeleteRelease: (String) -> Unit,
    onRecordBuild: (AppBuild, () -> Unit) -> Unit,
    onApproveMember: (String, String) -> Unit,
    onSignOut: () -> Unit
) {
    val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val wishState by aiViewModel.wishState.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(MainTab.HOME) }
    var familySubTab by remember { mutableIntStateOf(0) } // 0 = Directory, 1 = Family Tree & Relationship Finder
    var activeHubSection by remember { mutableStateOf<HubSection?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusBanner()
        }
    }

    // Android Back Button returns secondary tabs smoothly to Home, or closes Hub overlay first
    BackHandler(enabled = selectedTab != MainTab.HOME && activeHubSection == null) {
        selectedTab = MainTab.HOME
    }
    BackHandler(enabled = activeHubSection != null) {
        activeHubSection = null
    }

    val hubSection = activeHubSection
    if (hubSection != null) {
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
                            text = { Text(if (isGu) "પરિવાર ડિરેક્ટરી" else "Directory") },
                            icon = { Icon(Icons.Filled.Groups, contentDescription = null) }
                        )
                        Tab(
                            selected = familySubTab == 1,
                            onClick = { familySubTab = 1 },
                            text = { Text(if (isGu) "વંશાવળી & સંબંધ" else "Family Tree") },
                            icon = { Icon(Icons.Filled.AccountTree, contentDescription = null) }
                        )
                    }
                    if (familySubTab == 0) {
                        FamilyDirectoryScreen(
                            language = language,
                            members = members,
                            branches = branches,
                            onSaveMember = onSaveMember,
                            onDeleteMember = onDeleteMember
                        )
                    } else {
                        FamilyTreeScreen(
                            language = language,
                            members = members,
                            branches = branches
                        )
                    }
                }

                MainTab.AI -> BaglaAiScreen(
                    language = language,
                    aiState = aiState,
                    members = members,
                    events = events,
                    onSendMessage = { prompt ->
                        aiViewModel.sendMessage(
                            userText = prompt,
                            members = members,
                            events = events,
                            language = language
                        )
                    },
                    onClearChat = { aiViewModel.clearChat() }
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
                    userName = userName,
                    userEmail = userEmail,
                    isAdmin = isAdmin,
                    publishedReleases = publishedReleases,
                    adminReleases = adminReleases,
                    adminBuilds = adminBuilds,
                    members = members,
                    updateResult = updateResult,
                    onToggleLanguage = onToggleLanguage,
                    onRecheckUpdates = onRecheckUpdates,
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

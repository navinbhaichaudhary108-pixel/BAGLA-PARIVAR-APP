package com.example.sync

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.ActivityLog
import com.example.data.AppBuild
import com.example.data.AppRelease
import com.example.data.CommunityRecord
import com.example.data.EcosystemRepository
import com.example.data.FamilyAccessMember
import com.example.data.FamilyBusiness
import com.example.data.FamilyDataScope
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.FamilyRepository
import com.example.data.FamilySpace
import com.example.data.GalleryItem
import com.example.data.HealthRecord
import com.example.data.LocalEcosystemStore
import com.example.data.LocalFamilyStore
import com.example.data.ReleaseRepository
import com.example.data.StreamSyncMeta
import com.example.data.SyncDiagnosticsState
import com.example.data.SyncStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VyavaharEntry
import com.example.domain.FamilyLineageEngine
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Central Global Real-Time Sync Service for BAGLA PARIVAR.
 *
 * Key guarantees verified in Final Audit:
 * 1. Configures persistent offline disk cache on the named Firestore database once.
 * 2. Maintains a single deduplicated set of real-time `.snapshots(MetadataChanges.INCLUDE)`
 *    listeners scoped to `Personal(uid)` or `SharedFamily(familyId)` via `flatMapLatest`.
 * 3. Per-scope error isolation: catches errors INSIDE each inner scope stream so an error in
 *    one scope never terminates `activeScope.flatMapLatest` and switching scopes always recovers.
 * 4. Keeps Private Health Vault & Private Vyavahar Diary strictly owner-scoped (`/users/{uid}/...`).
 * 5. Detaches all listeners cleanly via `close()` on sign-out or ViewModel teardown.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GlobalBaglaSyncService(
    private val db: FirebaseFirestore,
    val familyRepository: FamilyRepository,
    val ecosystemRepository: EcosystemRepository,
    val releaseRepository: ReleaseRepository,
    val familySpaceRepository: FamilySpaceRepository,
    val currentUserId: String,
    private val localFamilyStore: LocalFamilyStore?,
    private val localEcosystemStore: LocalEcosystemStore?
) {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _streamHealth = MutableStateFlow<Map<String, StreamSyncMeta>>(emptyMap())
    private val _hasPersonalDataToMigrate = MutableStateFlow(false)
    private val _hasLocalDataToMigrate = MutableStateFlow(false)

    private fun recordMeta(meta: StreamSyncMeta) {
        _streamHealth.update { current -> current + (meta.streamKey to meta) }
    }

    private fun clearFamilyOnlyStreamHealth() {
        _streamHealth.update { current ->
            current - "family_space" - "family_access"
        }
    }

    private fun <T> Flow<T>.wrapStreamUiState(
        streamKey: String,
        fallbackError: String
    ): Flow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .onStart { emit(UiState.Loading) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$streamKey: $fallbackError", rootError)
                recordMeta(
                    StreamSyncMeta(
                        streamKey = streamKey,
                        isFromCache = true,
                        hasPendingWrites = false,
                        errorMessage = rootError.message ?: fallbackError
                    )
                )
                emit(UiState.Error(rootError.message ?: fallbackError))
            }

    private fun <T> Flow<T>.toGlobalUiState(
        streamKey: String,
        fallbackError: String
    ): StateFlow<UiState<T>> =
        this.wrapStreamUiState(streamKey, fallbackError)
            .stateIn(
                scope = serviceScope,
                started = SharingStarted.Eagerly,
                initialValue = UiState.Loading
            )

    private fun <T> scopedUiState(
        streamKey: String,
        fallbackError: String,
        block: (FamilyDataScope) -> Flow<T>
    ): StateFlow<UiState<T>> =
        activeScope
            .flatMapLatest { scope ->
                block(scope).wrapStreamUiState(streamKey, fallbackError)
            }
            .stateIn(
                scope = serviceScope,
                started = SharingStarted.Eagerly,
                initialValue = UiState.Loading
            )

    // 1. Live User Profile (controls activeFamilyId, language, and synced preferences)
    val userProfileState: StateFlow<UiState<UserProfile?>> =
        familyRepository.observeUserProfile(currentUserId, ::recordMeta)
            .toGlobalUiState("user_profile", "Failed to load user profile")

    // 2. Live Active Scope (`Personal(uid)` when activeFamilyId is blank; `SharedFamily(id)` when joined)
    val activeScope: StateFlow<FamilyDataScope> = userProfileState
        .map { state ->
            val familyId = (state as? UiState.Success)?.data?.activeFamilyId?.trim().orEmpty()
            if (familyId.isNotBlank()) FamilyDataScope.SharedFamily(familyId)
            else FamilyDataScope.Personal(currentUserId)
        }
        .distinctUntilChanged()
        .onEach { scope ->
            if (scope is FamilyDataScope.Personal) {
                clearFamilyOnlyStreamHealth()
            }
        }
        .stateIn(
            scope = serviceScope,
            started = SharingStarted.Eagerly,
            initialValue = FamilyDataScope.Personal(currentUserId)
        )

    // 3. Live Shared Family Space Metadata & Member Access List
    val activeFamilySpace: StateFlow<FamilySpace?> = activeScope
        .flatMapLatest { scope ->
            when (scope) {
                is FamilyDataScope.SharedFamily ->
                    familySpaceRepository.observeFamilySpace(scope.familyId, currentUserId, ::recordMeta)
                is FamilyDataScope.Personal -> flowOf(null)
            }
        }
        .stateIn(serviceScope, SharingStarted.Eagerly, null)

    val familyAccessMembers: StateFlow<List<FamilyAccessMember>> = activeScope
        .flatMapLatest { scope ->
            when (scope) {
                is FamilyDataScope.SharedFamily ->
                    familySpaceRepository.observeFamilyAccessMembers(scope.familyId, currentUserId, ::recordMeta)
                is FamilyDataScope.Personal -> flowOf(emptyList())
            }
        }
        .stateIn(serviceScope, SharingStarted.Eagerly, emptyList())

    // 4. Live Global & Family-Scoped Admin / Role Resolution
    val isGlobalAdmin: StateFlow<Boolean> = releaseRepository
        .observeIsAdmin(currentUserId, ::recordMeta)
        .stateIn(
            scope = serviceScope,
            started = SharingStarted.Eagerly,
            initialValue = releaseRepository.isBootstrappedAdmin()
        )

    val currentUserRole: StateFlow<UserRole> = combine(
        isGlobalAdmin,
        activeScope,
        familyAccessMembers
    ) { globalAdmin, scope, accessList ->
        if (releaseRepository.isBootstrappedAdmin()) {
            UserRole.SUPER_ADMIN
        } else if (scope is FamilyDataScope.SharedFamily) {
            val myAccess = accessList.firstOrNull { it.uid == currentUserId || it.id == currentUserId }
            when {
                myAccess != null -> myAccess.resolvedRole()
                globalAdmin -> UserRole.ADMIN
                else -> UserRole.FAMILY_MEMBER
            }
        } else {
            if (globalAdmin) UserRole.ADMIN else UserRole.FAMILY_MEMBER
        }
    }.stateIn(
        scope = serviceScope,
        started = SharingStarted.Eagerly,
        initialValue = if (releaseRepository.isBootstrappedAdmin()) UserRole.SUPER_ADMIN else UserRole.FAMILY_MEMBER
    )

    val isAdmin: StateFlow<Boolean> = combine(isGlobalAdmin, currentUserRole) { globalAdmin, role ->
        globalAdmin || role == UserRole.SUPER_ADMIN || role == UserRole.ADMIN || role == UserRole.BRANCH_ADMIN
    }.stateIn(
        scope = serviceScope,
        started = SharingStarted.Eagerly,
        initialValue = releaseRepository.isBootstrappedAdmin()
    )

    // 5. Shared Family Real-Time Data Streams (per-scope error isolated so scope switches always recover)
    val membersState: StateFlow<UiState<List<FamilyMember>>> =
        scopedUiState("family_members", "Failed to load family members") { scope ->
            familyRepository.observeFamilyMembers(scope, currentUserId, ::recordMeta)
                .map { raw -> FamilyLineageEngine.recalculateAll(raw) }
        }

    val familyProfilesState: StateFlow<UiState<List<FamilyProfile>>> =
        scopedUiState("family_profiles", "Failed to load family profiles") { scope ->
            familyRepository.observeFamilyProfiles(scope, currentUserId, ::recordMeta)
        }

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> =
        scopedUiState("activity_logs", "Failed to load activity logs") { scope ->
            familyRepository.observeActivityLogs(scope, currentUserId, ::recordMeta)
        }

    val eventsState: StateFlow<UiState<List<FamilyEvent>>> =
        scopedUiState("family_events", "Failed to load family events") { scope ->
            familyRepository.observeFamilyEvents(scope, currentUserId, ::recordMeta)
        }

    val galleryState: StateFlow<UiState<List<GalleryItem>>> =
        scopedUiState("gallery_items", "Failed to load family gallery") { scope ->
            familyRepository.observeGalleryItems(scope, currentUserId, ::recordMeta)
        }

    val businessesState: StateFlow<UiState<List<FamilyBusiness>>> =
        scopedUiState("businesses", "Failed to load businesses") { scope ->
            ecosystemRepository.observeBusinesses(scope, currentUserId, ::recordMeta)
        }

    val communityRecordsState: StateFlow<UiState<List<CommunityRecord>>> =
        scopedUiState("community_records", "Failed to load community records") { scope ->
            ecosystemRepository.observeCommunityRecords(scope, currentUserId, ::recordMeta)
        }

    // 6. STRICT OWNER-ONLY PRIVATE VAULTS (NEVER switch to SharedFamily!)
    val healthRecordsState: StateFlow<UiState<List<HealthRecord>>> =
        ecosystemRepository.observeHealthRecords(currentUserId, ::recordMeta)
            .toGlobalUiState("health_records", "Failed to load health vault")

    val vyavaharEntriesState: StateFlow<UiState<List<VyavaharEntry>>> =
        ecosystemRepository.observeVyavaharEntries(currentUserId, ::recordMeta)
            .toGlobalUiState("vyavahar_entries", "Failed to load vyavahar diary")

    // 7. Global APK Releases & Admin Builds
    val publishedReleasesState: StateFlow<UiState<List<AppRelease>>> =
        releaseRepository.observePublishedReleases(currentUserId, ::recordMeta)
            .toGlobalUiState("published_releases", "Failed to load published APK releases")

    val adminReleasesState: StateFlow<UiState<List<AppRelease>>> =
        isGlobalAdmin.flatMapLatest { admin ->
            if (admin) {
                releaseRepository.observeAdminReleases(currentUserId, ::recordMeta)
                    .wrapStreamUiState("admin_releases", "Failed to load admin releases")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    val adminBuildsState: StateFlow<UiState<List<AppBuild>>> =
        isGlobalAdmin.flatMapLatest { admin ->
            if (admin) {
                releaseRepository.observeAdminBuilds(currentUserId, ::recordMeta)
                    .wrapStreamUiState("admin_builds", "Failed to load build history")
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    // 8. Global Real-Time Sync Diagnostics Banner State
    val syncDiagnostics: StateFlow<SyncDiagnosticsState> = combine(
        _streamHealth,
        activeScope,
        activeFamilySpace,
        familyAccessMembers,
        combine(_hasPersonalDataToMigrate, _hasLocalDataToMigrate) { p, l -> p to l }
    ) { healthMap, scope, space, accessMembers, migrationFlags ->
        val (hasPersonal, hasLocal) = migrationFlags
        val streams = healthMap.values
        val pendingCount = streams.count { it.hasPendingWrites }
        val errorStream = streams.firstOrNull { !it.errorMessage.isNullOrBlank() }
        val allCached = streams.isNotEmpty() && streams.all { it.isFromCache }
        val lastSynced = streams.filter { !it.isFromCache && it.errorMessage == null }
            .maxOfOrNull { it.updatedAtMillis } ?: 0L

        val status = when {
            errorStream != null && streams.all { it.errorMessage != null } -> SyncStatus.ERROR
            pendingCount > 0 -> SyncStatus.SYNCING
            allCached -> SyncStatus.OFFLINE_CACHED
            streams.isEmpty() -> SyncStatus.SYNCING
            else -> SyncStatus.ONLINE_SYNCED
        }

        val familyId = (scope as? FamilyDataScope.SharedFamily)?.familyId.orEmpty()
        SyncDiagnosticsState(
            status = status,
            activeFamilyId = familyId,
            activeFamilyName = space?.gujaratiFamilyName?.ifBlank { space.familyName }.orEmpty(),
            activeJoinCode = space?.joinCode.orEmpty(),
            connectedMemberCount = accessMembers.count { it.status == "APPROVED" },
            activeListenerCount = streams.size,
            pendingWritesStreams = pendingCount,
            lastSyncedAtMillis = lastSynced,
            lastErrorMessage = errorStream?.errorMessage,
            canMigratePersonalToFamily = familyId.isNotBlank() && hasPersonal,
            canMigrateLocalToCloud = hasLocal
        )
    }.stateIn(
        scope = serviceScope,
        started = SharingStarted.Eagerly,
        initialValue = SyncDiagnosticsState(status = SyncStatus.SYNCING)
    )

    init {
        refreshMigrationFlags()
    }

    fun refreshMigrationFlags() {
        serviceScope.launch {
            val hasLocal = runCatching {
                val hasLocalFam = localFamilyStore?.let { s ->
                    s.loadMembers().isNotEmpty() || s.loadFamilyProfiles().isNotEmpty() ||
                        s.loadEvents().isNotEmpty() || s.loadGallery().isNotEmpty()
                } ?: false
                val hasLocalEco = localEcosystemStore?.let { s ->
                    s.loadBusinesses().isNotEmpty() || s.loadCommunityRecords().isNotEmpty() ||
                        s.loadHealthRecords().isNotEmpty() || s.loadVyavaharEntries().isNotEmpty()
                } ?: false
                hasLocalFam || hasLocalEco
            }.getOrDefault(false)
            _hasLocalDataToMigrate.value = hasLocal

            val hasPersonal = familySpaceRepository.hasPersonalCloudData(currentUserId)
            _hasPersonalDataToMigrate.value = hasPersonal
        }
    }

    fun close() {
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "GlobalBaglaSync"

        @Volatile
        private var cacheConfiguredForDbId: String? = null

        fun resolveConfiguredFirestore(context: Context): FirebaseFirestore {
            val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            if (cacheConfiguredForDbId != databaseId) {
                synchronized(this) {
                    if (cacheConfiguredForDbId != databaseId) {
                        runCatching {
                            val settings = FirebaseFirestoreSettings.Builder()
                                .setLocalCacheSettings(
                                    PersistentCacheSettings.newBuilder()
                                        .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                                        .build()
                                )
                                .build()
                            firestore.firestoreSettings = settings
                        }.onFailure { err ->
                            Log.d(TAG, "Firestore cache settings already active: ${err.message}")
                        }
                        cacheConfiguredForDbId = databaseId
                    }
                }
            }
            return firestore
        }

        fun create(
            context: Context,
            userId: String
        ): GlobalBaglaSyncService {
            val appCtx = context.applicationContext
            val db = resolveConfiguredFirestore(appCtx)
            val familyRepo = FamilyRepository(db)
            val ecosystemRepo = EcosystemRepository(db)
            val releaseRepo = ReleaseRepository(db)
            val spaceRepo = FamilySpaceRepository(db, familyRepo, ecosystemRepo)
            return GlobalBaglaSyncService(
                db = db,
                familyRepository = familyRepo,
                ecosystemRepository = ecosystemRepo,
                releaseRepository = releaseRepo,
                familySpaceRepository = spaceRepo,
                currentUserId = userId,
                localFamilyStore = LocalFamilyStore(appCtx),
                localEcosystemStore = LocalEcosystemStore(appCtx)
            )
        }
    }
}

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
import com.example.data.GLOBAL_BAGLA_SCOPE
import com.example.data.GLOBAL_FAMILY_ID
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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/**
 * Central Global Real-Time Sync Service for BAGLA PARIVAR.
 *
 * All authenticated Gmail accounts connect directly to the single shared global Firestore
 * workspace `families/bagla_parivar_global/{members,events,businesses,bulletins,releases,...}`
 * with real-time `.snapshots(MetadataChanges.INCLUDE)` listeners and persistent offline disk cache.
 * No personal UID isolation and no invite codes are required for shared family data.
 * Private vaults (`health_records`, `vyavahar_entries`) remain strictly owner-scoped under `/users/{uid}/...`.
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

    private fun recordMeta(meta: StreamSyncMeta) {
        _streamHealth.update { current -> current + (meta.streamKey to meta) }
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

    // 1. Live User Profile (language & synced display preferences)
    val userProfileState: StateFlow<UiState<UserProfile?>> =
        familyRepository.observeUserProfile(currentUserId, ::recordMeta)
            .toGlobalUiState("user_profile", "Failed to load user profile")

    // 2. Single Shared Global Family Scope (`families/bagla_parivar_global`) — always active for all users
    private val _activeScope = MutableStateFlow<FamilyDataScope>(GLOBAL_BAGLA_SCOPE)
    val activeScope: StateFlow<FamilyDataScope> = _activeScope.asStateFlow()

    // 3. Live Global Shared Family Space Metadata & Connected Accounts
    val activeFamilySpace: StateFlow<FamilySpace?> =
        familySpaceRepository.observeFamilySpace(GLOBAL_FAMILY_ID, currentUserId, ::recordMeta)
            .stateIn(serviceScope, SharingStarted.Eagerly, null)

    val familyAccessMembers: StateFlow<List<FamilyAccessMember>> =
        familySpaceRepository.observeFamilyAccessMembers(GLOBAL_FAMILY_ID, currentUserId, ::recordMeta)
            .stateIn(serviceScope, SharingStarted.Eagerly, emptyList())

    // 4. Live Global Admin & Role Resolution
    val isGlobalAdmin: StateFlow<Boolean> = releaseRepository
        .observeIsAdmin(currentUserId, ::recordMeta)
        .stateIn(
            scope = serviceScope,
            started = SharingStarted.Eagerly,
            initialValue = releaseRepository.isBootstrappedAdmin()
        )

    val currentUserRole: StateFlow<UserRole> = combine(
        isGlobalAdmin,
        familyAccessMembers
    ) { globalAdmin, accessList ->
        if (releaseRepository.isBootstrappedAdmin()) {
            UserRole.SUPER_ADMIN
        } else {
            val myAccess = accessList.firstOrNull { it.uid == currentUserId || it.id == currentUserId }
            when {
                myAccess != null -> myAccess.resolvedRole()
                globalAdmin -> UserRole.ADMIN
                else -> UserRole.FAMILY_MEMBER
            }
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

    // 5. Global Shared Real-Time Data Streams (`families/bagla_parivar_global/{collectionName}`)
    val membersState: StateFlow<UiState<List<FamilyMember>>> =
        familyRepository.observeFamilyMembers(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
            .map { raw -> FamilyLineageEngine.recalculateAll(raw) }
            .toGlobalUiState("members", "Failed to load family members")

    val familyProfilesState: StateFlow<UiState<List<FamilyProfile>>> =
        familyRepository.observeFamilyProfiles(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
            .toGlobalUiState("family_profiles", "Failed to load family profiles")

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> =
        familyRepository.observeActivityLogs(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
            .toGlobalUiState("activity_logs", "Failed to load activity logs")

    val eventsState: StateFlow<UiState<List<FamilyEvent>>> =
        familyRepository.observeFamilyEvents(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
            .toGlobalUiState("events", "Failed to load family events")

    val galleryState: StateFlow<UiState<List<GalleryItem>>> =
        familyRepository.observeGalleryItems(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
            .toGlobalUiState("gallery_items", "Failed to load family gallery")

    val businessesState: StateFlow<UiState<List<FamilyBusiness>>> =
        ecosystemRepository.observeBusinesses(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
            .toGlobalUiState("businesses", "Failed to load businesses")

    val communityRecordsState: StateFlow<UiState<List<CommunityRecord>>> =
        ecosystemRepository.observeCommunityRecords(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
            .toGlobalUiState("bulletins", "Failed to load community bulletins")

    // 6. STRICT OWNER-ONLY PRIVATE VAULTS (NEVER SHARED)
    val healthRecordsState: StateFlow<UiState<List<HealthRecord>>> =
        ecosystemRepository.observeHealthRecords(currentUserId, ::recordMeta)
            .toGlobalUiState("health_records", "Failed to load health vault")

    val vyavaharEntriesState: StateFlow<UiState<List<VyavaharEntry>>> =
        ecosystemRepository.observeVyavaharEntries(currentUserId, ::recordMeta)
            .toGlobalUiState("vyavahar_entries", "Failed to load vyavahar diary")

    // 7. Global APK Releases (`families/bagla_parivar_global/releases`) & Admin Builds
    val publishedReleasesState: StateFlow<UiState<List<AppRelease>>> =
        releaseRepository.observePublishedReleases(currentUserId, ::recordMeta)
            .toGlobalUiState("releases", "Failed to load published APK releases")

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
        activeFamilySpace,
        familyAccessMembers
    ) { healthMap, space, accessMembers ->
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

        SyncDiagnosticsState(
            status = status,
            activeFamilyId = GLOBAL_FAMILY_ID,
            activeFamilyName = space?.gujaratiFamilyName?.ifBlank { space.familyName }
                ?: "ગ્લોબલ બગલા પરિવાર",
            activeJoinCode = "",
            connectedMemberCount = accessMembers.count { it.status == "APPROVED" }.coerceAtLeast(1),
            activeListenerCount = streams.size,
            pendingWritesStreams = pendingCount,
            lastSyncedAtMillis = lastSynced,
            lastErrorMessage = errorStream?.errorMessage,
            canMigratePersonalToFamily = false,
            canMigrateLocalToCloud = false
        )
    }.stateIn(
        scope = serviceScope,
        started = SharingStarted.Eagerly,
        initialValue = SyncDiagnosticsState(
            status = SyncStatus.SYNCING,
            activeFamilyId = GLOBAL_FAMILY_ID,
            activeFamilyName = "ગ્લોબલ બગલા પરિવાર"
        )
    )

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

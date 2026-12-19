package com.example.sync

import android.content.Context
import android.util.Log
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
import com.example.data.SmartNote
import com.example.data.StreamSyncMeta
import com.example.data.SyncDiagnosticsState
import com.example.data.SyncStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VyavaharEntry
import com.example.domain.FamilyLineageEngine
import com.example.firebase.FirestoreRestFallbackClient
import com.example.firebase.formatFirestoreError
import com.example.firebase.isOfflineOrUnavailable
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Central Global Real-Time Sync Service for BAGLA PARIVAR.
 *
 * 1. Automatically resolves `(default)` database for user Firebase projects (e.g., `bagla-parivar-c8a40`)
 *    and the provisioned named database for AI Studio's project, with `MemoryCacheSettings` +
 *    explicit `enableNetwork()` on startup and before syncs.
 * 2. Listens live with `MetadataChanges.EXCLUDE` strictly on
 *    `families/bagla_parivar_global/{members,events,businesses,bulletins,releases,...}`.
 * 3. Automatically activates **Official Cloud Firestore REST API v1 Fallback** with **5-second live polling**
 *    whenever the Firestore SDK reports `[UNAVAILABLE]` / `client is offline` or does not deliver a healthy
 *    snapshot within 4 seconds — keeping all connected Android phones synced live without ever failing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GlobalBaglaSyncService(
    val db: FirebaseFirestore,
    val restClient: FirestoreRestFallbackClient,
    val familyRepository: FamilyRepository,
    val ecosystemRepository: EcosystemRepository,
    val releaseRepository: ReleaseRepository,
    val familySpaceRepository: FamilySpaceRepository,
    val currentUserId: String,
    private val localFamilyStore: LocalFamilyStore?,
    private val localEcosystemStore: LocalEcosystemStore?,
    private val appContext: Context? = null
) {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _streamHealth = MutableStateFlow<Map<String, StreamSyncMeta>>(emptyMap())
    private val _lastWriteError = MutableStateFlow<String?>(null)
    private val _connectionTimedOut = MutableStateFlow(false)
    private val _restFallbackActive = MutableStateFlow(false)

    // REST API fallback snapshots (populated automatically on SDK offline/unavailable and polled every 5s)
    private val _restMembers = MutableStateFlow<List<FamilyMember>?>(null)
    private val _restEvents = MutableStateFlow<List<FamilyEvent>?>(null)
    private val _restBusinesses = MutableStateFlow<List<FamilyBusiness>?>(null)
    private val _restBulletins = MutableStateFlow<List<CommunityRecord>?>(null)
    private val _restReleases = MutableStateFlow<List<AppRelease>?>(null)
    private val _restAccessMembers = MutableStateFlow<List<FamilyAccessMember>?>(null)
    private val _restMyAccess = MutableStateFlow<FamilyAccessMember?>(null)
    private val _locallyDeletedCommunityIds = MutableStateFlow(
        localEcosystemStore?.loadDeletedCommunityRecordIds().orEmpty()
    )
    private val _localCommunityOverrides = MutableStateFlow(
        localEcosystemStore?.loadCommunityRecordOverrides().orEmpty()
    )
    private val _localMemberOverrides = MutableStateFlow(
        localFamilyStore?.loadMemberOverrides().orEmpty()
    )
    private val _locallyDeletedMemberIds = MutableStateFlow(
        localFamilyStore?.loadDeletedMemberIds().orEmpty()
    )
    private val _localFamilyProfileOverrides = MutableStateFlow(
        localFamilyStore?.loadFamilyProfileOverrides().orEmpty()
    )
    private val _locallyDeletedFamilyProfileIds = MutableStateFlow(
        localFamilyStore?.loadDeletedFamilyProfileIds().orEmpty()
    )

    @Volatile
    private var restPollingJob: Job? = null

    private fun recordMeta(meta: StreamSyncMeta) {
        if (meta.errorMessage == null) {
            _connectionTimedOut.value = false
        }
        _streamHealth.update { current -> current + (meta.streamKey to meta) }
    }

    fun reportWriteError(error: Throwable, contextLabel: String) {
        val exact = formatFirestoreError(error)
        _lastWriteError.value = "$contextLabel: $exact"
        if (isOfflineOrUnavailable(error)) {
            activateRestFallbackPolling()
        }
    }

    fun clearWriteError() {
        _lastWriteError.value = null
    }

    fun markLocalCommunityRecordDeleted(recordId: String) {
        val cleaned = recordId.trim()
        if (cleaned.isEmpty()) return
        localEcosystemStore?.markCommunityRecordDeleted(cleaned)
        _locallyDeletedCommunityIds.update { it + cleaned }
        _localCommunityOverrides.update { current ->
            if (cleaned !in current) current else {
                val next = current - cleaned
                localEcosystemStore?.saveCommunityRecordOverrides(next)
                next
            }
        }
        _restBulletins.update { current -> current?.filterNot { it.id == cleaned } }
    }

    fun clearLocalCommunityRecordDeleted(recordId: String) {
        val cleaned = recordId.trim()
        if (cleaned.isEmpty()) return
        localEcosystemStore?.clearCommunityRecordDeleted(cleaned)
        _locallyDeletedCommunityIds.update { it - cleaned }
    }

    fun upsertLocalCommunityOverride(record: CommunityRecord) {
        val cleanedId = record.id.trim()
        if (cleanedId.isEmpty()) return
        val normalized = record.copy(id = cleanedId)
        _localCommunityOverrides.update { current ->
            val next = current + (cleanedId to normalized)
            localEcosystemStore?.saveCommunityRecordOverrides(next)
            next
        }
        _locallyDeletedCommunityIds.update { current ->
            if (cleanedId !in current) current else {
                localEcosystemStore?.clearCommunityRecordDeleted(cleanedId)
                current - cleanedId
            }
        }
        _restBulletins.update { current ->
            if (current == null) null
            else listOf(normalized) + current.filterNot { it.id == cleanedId }
        }
    }

    fun clearLocalCommunityOverride(recordId: String) {
        val cleanedId = recordId.trim()
        if (cleanedId.isEmpty()) return
        _localCommunityOverrides.update { current ->
            if (cleanedId !in current) current else {
                val next = current - cleanedId
                localEcosystemStore?.saveCommunityRecordOverrides(next)
                next
            }
        }
    }

    fun upsertLocalMemberOverride(member: FamilyMember) {
        val cleanedId = member.id.trim()
        if (cleanedId.isEmpty()) return
        val normalized = member.copy(id = cleanedId)
        _localMemberOverrides.update { current ->
            val next = current + (cleanedId to normalized)
            localFamilyStore?.saveMemberOverrides(next)
            next
        }
        _locallyDeletedMemberIds.update { current ->
            val next = current - cleanedId
            localFamilyStore?.saveDeletedMemberIds(next)
            next
        }
    }

    fun clearLocalMemberOverride(memberId: String) {
        val cleanedId = memberId.trim()
        if (cleanedId.isEmpty()) return
        _localMemberOverrides.update { current ->
            if (cleanedId !in current) current else {
                val next = current - cleanedId
                localFamilyStore?.saveMemberOverrides(next)
                next
            }
        }
        _locallyDeletedMemberIds.update { current ->
            if (cleanedId !in current) current else {
                val next = current - cleanedId
                localFamilyStore?.saveDeletedMemberIds(next)
                next
            }
        }
    }

    fun markLocalMemberDeleted(memberId: String) {
        val cleanedId = memberId.trim()
        if (cleanedId.isEmpty()) return
        _localMemberOverrides.update { current ->
            val next = current - cleanedId
            localFamilyStore?.saveMemberOverrides(next)
            next
        }
        _locallyDeletedMemberIds.update { current ->
            val next = current + cleanedId
            localFamilyStore?.saveDeletedMemberIds(next)
            next
        }
    }

    fun upsertLocalFamilyProfileOverride(profile: FamilyProfile) {
        val cleanedId = profile.id.trim()
        if (cleanedId.isEmpty()) return
        val normalized = profile.copy(id = cleanedId)
        _localFamilyProfileOverrides.update { current ->
            val next = current + (cleanedId to normalized)
            localFamilyStore?.saveFamilyProfileOverrides(next)
            next
        }
        _locallyDeletedFamilyProfileIds.update { current ->
            val next = current - cleanedId
            localFamilyStore?.saveDeletedFamilyProfileIds(next)
            next
        }
    }

    fun clearLocalFamilyProfileOverride(profileId: String) {
        val cleanedId = profileId.trim()
        if (cleanedId.isEmpty()) return
        _localFamilyProfileOverrides.update { current ->
            if (cleanedId !in current) current else {
                val next = current - cleanedId
                localFamilyStore?.saveFamilyProfileOverrides(next)
                next
            }
        }
        _locallyDeletedFamilyProfileIds.update { current ->
            if (cleanedId !in current) current else {
                val next = current - cleanedId
                localFamilyStore?.saveDeletedFamilyProfileIds(next)
                next
            }
        }
    }

    fun markLocalFamilyProfileDeleted(profileId: String) {
        val cleanedId = profileId.trim()
        if (cleanedId.isEmpty()) return
        _localFamilyProfileOverrides.update { current ->
            val next = current - cleanedId
            localFamilyStore?.saveFamilyProfileOverrides(next)
            next
        }
        _locallyDeletedFamilyProfileIds.update { current ->
            val next = current + cleanedId
            localFamilyStore?.saveDeletedFamilyProfileIds(next)
            next
        }
    }

    private fun applyMemberOverlays(
        base: List<FamilyMember>,
        overrides: Map<String, FamilyMember>,
        deletedIds: Set<String>
    ): List<FamilyMember> {
        if (overrides.isEmpty() && deletedIds.isEmpty()) return base
        val mergedById = LinkedHashMap<String, FamilyMember>()
        base.forEach { m ->
            if (m.id !in deletedIds) mergedById[m.id] = m
        }
        overrides.forEach { (id, m) ->
            if (id !in deletedIds) mergedById[id] = m
        }
        return FamilyLineageEngine.recalculateAll(mergedById.values.toList())
    }

    private fun applyFamilyProfileOverlays(
        base: List<FamilyProfile>,
        overrides: Map<String, FamilyProfile>,
        deletedIds: Set<String>
    ): List<FamilyProfile> {
        if (overrides.isEmpty() && deletedIds.isEmpty()) return base
        val mergedById = LinkedHashMap<String, FamilyProfile>()
        base.forEach { p ->
            if (p.id !in deletedIds) mergedById[p.id] = p
        }
        overrides.forEach { (id, p) ->
            if (id !in deletedIds) mergedById[id] = p
        }
        return mergedById.values.sortedBy { it.familyName.lowercase() }
    }

    fun applyRestMembersSnapshot(members: List<FamilyMember>) {
        val recalculated = FamilyLineageEngine.recalculateAll(members)
        _restMembers.value = recalculated
        _restFallbackActive.value = true
        _connectionTimedOut.value = false
        recordMeta(
            StreamSyncMeta(
                streamKey = "members",
                isFromCache = false,
                hasPendingWrites = false,
                errorMessage = null
            )
        )
        activateRestFallbackPolling()
    }

    fun activateRestFallbackPolling() {
        if (restPollingJob?.isActive == true) return
        synchronized(this) {
            if (restPollingJob?.isActive == true) return
            _restFallbackActive.value = true
            restPollingJob = serviceScope.launch {
                while (isActive) {
                    pollCoreCollectionsOnceViaRest()
                    delay(REST_POLL_INTERVAL_MILLIS)
                }
            }
        }
    }

    fun triggerImmediateRestRefreshIfActive() {
        if (!_restFallbackActive.value) return
        serviceScope.launch {
            pollCoreCollectionsOnceViaRest()
        }
    }

    private suspend fun pollCoreCollectionsOnceViaRest() {
        var anySuccess = false

        runCatching { restClient.getMyGlobalAccessMember(currentUserId) }
            .onSuccess { access ->
                if (access != null) {
                    _restMyAccess.value = access
                    recordMeta(StreamSyncMeta("my_family_access", isFromCache = false, hasPendingWrites = false))
                }
            }
            .onFailure { err ->
                if (err is CancellationException) throw err
            }

        if (!isCurrentUserApproved.value) {
            // Pending users only poll their own access doc & published releases until approved
            runCatching { restClient.listGlobalPublishedReleases() }
                .onSuccess { list ->
                    _restReleases.value = list
                    recordMeta(StreamSyncMeta("releases", isFromCache = false, hasPendingWrites = false))
                }
                .onFailure { err -> if (err is CancellationException) throw err }
            return
        }

        runCatching { restClient.listGlobalMembers() }
            .onSuccess { list ->
                _restMembers.value = FamilyLineageEngine.recalculateAll(list)
                recordMeta(StreamSyncMeta("members", isFromCache = false, hasPendingWrites = false))
                anySuccess = true
            }
            .onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "REST poll members failed: ${formatFirestoreError(err)}")
            }

        runCatching { restClient.listGlobalEvents(currentUserId) }
            .onSuccess { list ->
                _restEvents.value = list
                recordMeta(StreamSyncMeta("events", isFromCache = false, hasPendingWrites = false))
                anySuccess = true
            }
            .onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "REST poll events failed: ${formatFirestoreError(err)}")
            }

        runCatching { restClient.listGlobalBusinesses() }
            .onSuccess { list ->
                _restBusinesses.value = list
                recordMeta(StreamSyncMeta("businesses", isFromCache = false, hasPendingWrites = false))
                anySuccess = true
            }
            .onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "REST poll businesses failed: ${formatFirestoreError(err)}")
            }

        runCatching { restClient.listGlobalBulletins() }
            .onSuccess { list ->
                _restBulletins.value = list
                recordMeta(StreamSyncMeta("bulletins", isFromCache = false, hasPendingWrites = false))
                anySuccess = true
            }
            .onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "REST poll bulletins failed: ${formatFirestoreError(err)}")
            }

        runCatching { restClient.listGlobalPublishedReleases() }
            .onSuccess { list ->
                _restReleases.value = list
                recordMeta(StreamSyncMeta("releases", isFromCache = false, hasPendingWrites = false))
                anySuccess = true
            }
            .onFailure { err ->
                if (err is CancellationException) throw err
                Log.w(TAG, "REST poll releases failed: ${formatFirestoreError(err)}")
            }

        runCatching { restClient.listGlobalAccessMembers() }
            .onSuccess { list ->
                _restAccessMembers.value = list
            }
            .onFailure { err ->
                if (err is CancellationException) throw err
            }

        if (anySuccess) {
            _connectionTimedOut.value = false
            _lastWriteError.update { prev ->
                if (prev != null && prev.contains("UNAVAILABLE", ignoreCase = true)) null else prev
            }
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
                val formatted = formatFirestoreError(rootError)
                Log.w(TAG, "$streamKey: $fallbackError -> $formatted", rootError)
                if (isOfflineOrUnavailable(rootError) && streamKey in CORE_GLOBAL_STREAMS) {
                    activateRestFallbackPolling()
                }
                recordMeta(
                    StreamSyncMeta(
                        streamKey = streamKey,
                        isFromCache = true,
                        hasPendingWrites = false,
                        errorMessage = "$streamKey: $formatted"
                    )
                )
                emit(UiState.Error(formatted))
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

    private fun <T> Flow<T>.toGlobalUiStateWithRestFallback(
        streamKey: String,
        fallbackError: String,
        restFlow: StateFlow<T?>
    ): StateFlow<UiState<T>> =
        combine(
            this.wrapStreamUiState(streamKey, fallbackError),
            restFlow,
            _restFallbackActive
        ) { sdkState, restData, restActive ->
            when {
                // If REST fallback is active and has live data, prefer it when SDK is failing/loading or offline
                restData != null && (sdkState !is UiState.Success || restActive) -> UiState.Success(restData)
                sdkState is UiState.Success -> sdkState
                restData != null -> UiState.Success(restData)
                else -> sdkState
            }
        }.stateIn(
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

    // 3. Live Global Shared Family Space Metadata & Single-Doc Approval Observer
    val activeFamilySpace: StateFlow<FamilySpace?> =
        familySpaceRepository.observeFamilySpace(GLOBAL_FAMILY_ID, currentUserId, ::recordMeta)
            .stateIn(serviceScope, SharingStarted.Eagerly, null)

    val myFamilyAccess: StateFlow<FamilyAccessMember?> = combine(
        familySpaceRepository.observeMyFamilyAccess(GLOBAL_FAMILY_ID, currentUserId, ::recordMeta),
        _restMyAccess
    ) { sdkAccess, restAccess ->
        sdkAccess ?: restAccess
    }.stateIn(serviceScope, SharingStarted.Eagerly, null)

    // 4. Live Global Admin, Approval & Role Resolution
    val isGlobalAdmin: StateFlow<Boolean> = releaseRepository
        .observeIsAdmin(currentUserId, ::recordMeta)
        .stateIn(
            scope = serviceScope,
            started = SharingStarted.Eagerly,
            initialValue = releaseRepository.isBootstrappedAdmin()
        )

    val isCurrentUserApproved: StateFlow<Boolean> = combine(
        isGlobalAdmin,
        myFamilyAccess,
        userProfileState
    ) { globalAdmin, myAccess, profileState ->
        val profileRole = (profileState as? UiState.Success)?.data?.role
            ?.takeIf { it.isNotBlank() }
            ?.let { UserRole.fromRaw(it) }
        val profileAdmin = profileRole == UserRole.SUPER_ADMIN ||
            profileRole == UserRole.ADMIN ||
            profileRole == UserRole.BRANCH_ADMIN
        releaseRepository.isBootstrappedAdmin() ||
            globalAdmin ||
            profileAdmin ||
            (myAccess?.isApprovedMember() == true)
    }.stateIn(
        scope = serviceScope,
        started = SharingStarted.Eagerly,
        initialValue = releaseRepository.isBootstrappedAdmin()
    )

    val isCurrentUserPending: StateFlow<Boolean> = combine(
        isCurrentUserApproved,
        myFamilyAccess
    ) { approved, myAccess ->
        !approved && (myAccess == null || myAccess.isPendingMember())
    }.stateIn(
        scope = serviceScope,
        started = SharingStarted.Eagerly,
        initialValue = !releaseRepository.isBootstrappedAdmin()
    )

    val familyAccessMembers: StateFlow<List<FamilyAccessMember>> = isCurrentUserApproved.flatMapLatest { approved ->
        if (!approved) {
            flowOf(emptyList())
        } else {
            combine(
                familySpaceRepository.observeFamilyAccessMembers(GLOBAL_FAMILY_ID, currentUserId, ::recordMeta),
                _restAccessMembers
            ) { sdkList, restList ->
                if (sdkList.isNotEmpty()) sdkList else restList.orEmpty()
            }
        }
    }.stateIn(serviceScope, SharingStarted.Eagerly, emptyList())

    val currentUserRole: StateFlow<UserRole> = combine(
        isGlobalAdmin,
        myFamilyAccess,
        familyAccessMembers,
        userProfileState
    ) { globalAdmin, myDoc, accessList, profileState ->
        if (releaseRepository.isBootstrappedAdmin()) {
            UserRole.SUPER_ADMIN
        } else {
            val myAccess = myDoc ?: accessList.firstOrNull { it.uid == currentUserId || it.id == currentUserId }
            val accessRole = myAccess?.resolvedRole()
            val profileRole = (profileState as? UiState.Success)?.data?.role
                ?.takeIf { it.isNotBlank() }
                ?.let { UserRole.fromRaw(it) }
            val adminRoles = setOf(UserRole.SUPER_ADMIN, UserRole.ADMIN, UserRole.BRANCH_ADMIN)
            when {
                accessRole in adminRoles -> accessRole!!
                profileRole in adminRoles -> profileRole!!
                myAccess != null -> myAccess.resolvedRole()
                globalAdmin -> UserRole.ADMIN
                profileRole != null -> profileRole
                else -> UserRole.FAMILY_MEMBER
            }
        }
    }.stateIn(
        scope = serviceScope,
        started = SharingStarted.Eagerly,
        initialValue = if (releaseRepository.isBootstrappedAdmin()) UserRole.SUPER_ADMIN else UserRole.FAMILY_MEMBER
    )

    val isAdmin: StateFlow<Boolean> = combine(
        isGlobalAdmin,
        currentUserRole,
        isCurrentUserApproved,
        myFamilyAccess,
        userProfileState
    ) { globalAdmin, role, approved, myAccess, profileState ->
        val profileRole = (profileState as? UiState.Success)?.data?.role
            ?.takeIf { it.isNotBlank() }
            ?.let { UserRole.fromRaw(it) }
        val profileAdmin = profileRole in setOf(UserRole.SUPER_ADMIN, UserRole.ADMIN, UserRole.BRANCH_ADMIN)
        val accessAdminNotBlocked = myAccess != null &&
            myAccess.resolvedRole() in setOf(UserRole.SUPER_ADMIN, UserRole.ADMIN, UserRole.BRANCH_ADMIN) &&
            !myAccess.status.equals("PENDING", ignoreCase = true) &&
            !myAccess.status.equals("SUSPENDED", ignoreCase = true)
        globalAdmin ||
            profileAdmin ||
            accessAdminNotBlocked ||
            (approved && (role == UserRole.SUPER_ADMIN || role == UserRole.ADMIN || role == UserRole.BRANCH_ADMIN))
    }.stateIn(
        scope = serviceScope,
        started = SharingStarted.Eagerly,
        initialValue = releaseRepository.isBootstrappedAdmin()
    )

    // 5. Global Shared Real-Time Data Streams (`families/bagla_parivar_global/{collectionName}`)
    // Gated by `isCurrentUserApproved` so newly joined PENDING users never hit PERMISSION_DENIED
    // and automatically unlock live sync the instant an Admin approves them.
    val membersState: StateFlow<UiState<List<FamilyMember>>> =
        combine(
            isCurrentUserApproved.flatMapLatest { approved ->
                if (!approved) {
                    flowOf(UiState.Success(emptyList()))
                } else {
                    combine(
                        familyRepository.observeFamilyMembers(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
                            .map { raw -> FamilyLineageEngine.recalculateAll(raw) }
                            .wrapStreamUiState("members", "Failed to load family members"),
                        _restMembers,
                        _restFallbackActive
                    ) { sdkState, restData, restActive ->
                        when {
                            restData != null && (sdkState !is UiState.Success || restActive) -> UiState.Success(restData)
                            sdkState is UiState.Success -> sdkState
                            restData != null -> UiState.Success(restData)
                            else -> sdkState
                        }
                    }
                }
            },
            _localMemberOverrides,
            _locallyDeletedMemberIds
        ) { state, overrides, deletedIds ->
            when {
                state is UiState.Success -> UiState.Success(applyMemberOverlays(state.data, overrides, deletedIds))
                overrides.isNotEmpty() -> UiState.Success(applyMemberOverlays(emptyList(), overrides, deletedIds))
                else -> state
            }
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    val familyProfilesState: StateFlow<UiState<List<FamilyProfile>>> =
        combine(
            isCurrentUserApproved.flatMapLatest { approved ->
                if (!approved) flowOf(UiState.Success(emptyList()))
                else familyRepository.observeFamilyProfiles(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
                    .wrapStreamUiState("family_profiles", "Failed to load family profiles")
            },
            _localFamilyProfileOverrides,
            _locallyDeletedFamilyProfileIds
        ) { state, overrides, deletedIds ->
            when {
                state is UiState.Success -> UiState.Success(applyFamilyProfileOverlays(state.data, overrides, deletedIds))
                overrides.isNotEmpty() -> UiState.Success(applyFamilyProfileOverlays(emptyList(), overrides, deletedIds))
                else -> state
            }
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> =
        isCurrentUserApproved.flatMapLatest { approved ->
            if (!approved) flowOf(UiState.Success(emptyList()))
            else familyRepository.observeActivityLogs(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
                .wrapStreamUiState("activity_logs", "Failed to load activity logs")
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    val eventsState: StateFlow<UiState<List<FamilyEvent>>> =
        isCurrentUserApproved.flatMapLatest { approved ->
            if (!approved) flowOf(UiState.Success(emptyList()))
            else combine(
                familyRepository.observeFamilyEvents(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
                    .wrapStreamUiState("events", "Failed to load family events"),
                _restEvents,
                _restFallbackActive
            ) { sdkState, restData, restActive ->
                when {
                    restData != null && (sdkState !is UiState.Success || restActive) -> UiState.Success(restData)
                    sdkState is UiState.Success -> sdkState
                    restData != null -> UiState.Success(restData)
                    else -> sdkState
                }
            }
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    val galleryState: StateFlow<UiState<List<GalleryItem>>> =
        isCurrentUserApproved.flatMapLatest { approved ->
            if (!approved) flowOf(UiState.Success(emptyList()))
            else familyRepository.observeGalleryItems(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
                .wrapStreamUiState("gallery_items", "Failed to load family gallery")
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    val businessesState: StateFlow<UiState<List<FamilyBusiness>>> =
        isCurrentUserApproved.flatMapLatest { approved ->
            if (!approved) flowOf(UiState.Success(emptyList()))
            else combine(
                ecosystemRepository.observeBusinesses(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
                    .wrapStreamUiState("businesses", "Failed to load businesses"),
                _restBusinesses,
                _restFallbackActive
            ) { sdkState, restData, restActive ->
                when {
                    restData != null && (sdkState !is UiState.Success || restActive) -> UiState.Success(restData)
                    sdkState is UiState.Success -> sdkState
                    restData != null -> UiState.Success(restData)
                    else -> sdkState
                }
            }
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    val communityRecordsState: StateFlow<UiState<List<CommunityRecord>>> =
        isCurrentUserApproved.flatMapLatest { approved ->
            if (!approved) {
                _localCommunityOverrides.flatMapLatest { overrides ->
                    _locallyDeletedCommunityIds.flatMapLatest { deletedIds ->
                        flowOf(
                            UiState.Success(
                                overrides.values.filterNot { it.id in deletedIds }
                            )
                        )
                    }
                }
            } else combine(
                ecosystemRepository.observeCommunityRecords(GLOBAL_BAGLA_SCOPE, currentUserId, ::recordMeta)
                    .wrapStreamUiState("bulletins", "Failed to load community bulletins"),
                _restBulletins,
                _restFallbackActive,
                _locallyDeletedCommunityIds,
                _localCommunityOverrides
            ) { sdkState, restData, restActive, deletedIds, overrides ->
                val rawState = when {
                    restData != null && (sdkState !is UiState.Success || restActive) -> UiState.Success(restData)
                    sdkState is UiState.Success -> sdkState
                    restData != null -> UiState.Success(restData)
                    else -> sdkState
                }
                if (rawState is UiState.Success) {
                    val mergedRemote = rawState.data
                        .filterNot { it.id in deletedIds }
                        .map { overrides[it.id] ?: it }
                    val remoteIds = mergedRemote.mapTo(HashSet()) { it.id }
                    val localOnly = overrides.values.filter { it.id !in remoteIds && it.id !in deletedIds }
                    UiState.Success(localOnly + mergedRemote)
                } else if (overrides.isNotEmpty()) {
                    UiState.Success(overrides.values.filterNot { it.id in deletedIds })
                } else {
                    rawState
                }
            }
        }.stateIn(serviceScope, SharingStarted.Eagerly, UiState.Loading)

    // 6. STRICT OWNER-ONLY PRIVATE VAULTS (NEVER SHARED)
    val healthRecordsState: StateFlow<UiState<List<HealthRecord>>> =
        ecosystemRepository.observeHealthRecords(currentUserId, ::recordMeta)
            .toGlobalUiState("health_records", "Failed to load health vault")

    val vyavaharEntriesState: StateFlow<UiState<List<VyavaharEntry>>> =
        ecosystemRepository.observeVyavaharEntries(currentUserId, ::recordMeta)
            .toGlobalUiState("vyavahar_entries", "Failed to load vyavahar diary")

    val smartNotesState: StateFlow<UiState<List<SmartNote>>> =
        ecosystemRepository.observeSmartNotes(currentUserId, ::recordMeta)
            .toGlobalUiState("smart_notes", "Failed to load smart notes")

    // 7. Global APK Releases (`families/bagla_parivar_global/releases`) & Admin Builds
    val publishedReleasesState: StateFlow<UiState<List<AppRelease>>> =
        releaseRepository.observePublishedReleases(currentUserId, ::recordMeta)
            .toGlobalUiStateWithRestFallback("releases", "Failed to load published APK releases", _restReleases)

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

    // 8. Global Real-Time Sync Diagnostics State
    val syncDiagnostics: StateFlow<SyncDiagnosticsState> = combine(
        _streamHealth,
        activeFamilySpace,
        familyAccessMembers,
        _lastWriteError,
        combine(_connectionTimedOut, _restFallbackActive, isCurrentUserPending) { t, r, p -> Triple(t, r, p) }
    ) { healthMap, space, accessMembers, writeError, (timedOut, restActive, isPending) ->
        val streams = healthMap.values
        val coreError = CORE_GLOBAL_STREAMS
            .mapNotNull { key -> healthMap[key]?.errorMessage?.takeIf { it.isNotBlank() } }
            .firstOrNull()
        val anyStreamError = coreError
            ?: streams.firstOrNull { !it.errorMessage.isNullOrBlank() }?.errorMessage
        val healthyCoreCount = CORE_GLOBAL_STREAMS.count { key ->
            val m = healthMap[key]
            m != null && m.errorMessage.isNullOrBlank()
        }
        val lastSynced = streams.filter { it.errorMessage == null }
            .maxOfOrNull { it.updatedAtMillis } ?: 0L

        val status = when {
            !writeError.isNullOrBlank() -> SyncStatus.ERROR
            isPending -> SyncStatus.ONLINE_SYNCED
            healthyCoreCount > 0 -> SyncStatus.ONLINE_SYNCED
            !coreError.isNullOrBlank() -> SyncStatus.ERROR
            timedOut -> SyncStatus.ERROR
            streams.isEmpty() -> SyncStatus.SYNCING
            anyStreamError != null -> SyncStatus.ERROR
            else -> SyncStatus.ONLINE_SYNCED
        }

        val timeoutMsg = if (!isPending && timedOut && healthyCoreCount == 0 && coreError.isNullOrBlank() && writeError.isNullOrBlank()) {
            "[UNAVAILABLE] Firestore server did not respond. Check internet connection or Firestore rules."
        } else null

        SyncDiagnosticsState(
            status = status,
            activeFamilyId = GLOBAL_FAMILY_ID,
            activeFamilyName = space?.gujaratiFamilyName?.ifBlank { space.familyName }
                ?: "ગ્લોબલ બગલા પરિવાર",
            activeJoinCode = "",
            connectedMemberCount = accessMembers.count { it.isApprovedMember() }.coerceAtLeast(1),
            activeListenerCount = streams.count { it.errorMessage == null },
            pendingWritesStreams = 0,
            lastSyncedAtMillis = lastSynced,
            lastErrorMessage = if (isPending || healthyCoreCount > 0) null else (anyStreamError ?: timeoutMsg),
            lastWriteError = writeError,
            isRestFallbackActive = restActive && healthyCoreCount > 0,
            canMigratePersonalToFamily = false,
            canMigrateLocalToCloud = false,
            isPendingApproval = isPending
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

    init {
        // Explicitly enable network on startup; if SDK doesn't deliver a healthy core snapshot
        // within 4s (e.g. gRPC blocked / client offline), automatically kick in 5s REST live polling!
        serviceScope.launch {
            runCatching { db.enableNetwork() }
            delay(4_000L)
            val map = _streamHealth.value
            val hasHealthyCore = CORE_GLOBAL_STREAMS.any { key ->
                val m = map[key]
                m != null && m.errorMessage.isNullOrBlank()
            }
            if (!hasHealthyCore) {
                Log.i(TAG, "No healthy SDK core snapshot after 4s -> activating 5s Cloud Firestore REST API fallback")
                activateRestFallbackPolling()
            }
            delay(8_000L)
            val mapAfter = _streamHealth.value
            val hasHealthyAfter = CORE_GLOBAL_STREAMS.any { key ->
                val m = mapAfter[key]
                m != null && m.errorMessage.isNullOrBlank()
            }
            if (!hasHealthyAfter) {
                _connectionTimedOut.value = true
            }
        }

        // Real-time cloud sync for shared Admin AI settings (app_config/ai_settings)
        if (appContext != null && localEcosystemStore != null) {
            serviceScope.launch {
                val savedModel = localEcosystemStore.loadGeminiModel()
                if (savedModel.isNotBlank()) {
                    com.example.ai.GeminiDirectClient.setVerifiedActiveModel(savedModel)
                }
                isCurrentUserApproved.collect { approved ->
                    if (approved) {
                        AiSettingsRepository.syncFromCloudIntoLocal(appContext, localEcosystemStore)
                    }
                }
            }
            serviceScope.launch {
                var reg: com.google.firebase.firestore.ListenerRegistration? = null
                try {
                    isCurrentUserApproved.collect { approved ->
                        reg?.remove()
                        reg = null
                        if (approved) {
                            reg = db.collection("app_config")
                                .document("ai_settings")
                                .addSnapshotListener { snap, err ->
                                    if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
                                    val cloudKey = snap.getString("geminiApiKey").orEmpty().trim()
                                    val cloudModel = snap.getString("preferredModel").orEmpty().trim()
                                    if (com.example.ai.GeminiApiKeyResolver.isUsableKey(cloudKey)) {
                                        val localKey = localEcosystemStore.loadGeminiApiKey().trim()
                                        val lastSig = localEcosystemStore.loadLastSyncedCloudApiKey()
                                        if (localKey.isEmpty() || localKey == cloudKey ||
                                            (lastSig.isNotEmpty() && lastSig == localKey.hashCode().toString())
                                        ) {
                                            if (localKey != cloudKey) localEcosystemStore.saveGeminiApiKey(cloudKey)
                                            localEcosystemStore.saveLastSyncedCloudApiKey(cloudKey)
                                        }
                                    }
                                    if (cloudModel.isNotEmpty() && localEcosystemStore.loadGeminiModel().isBlank()) {
                                        localEcosystemStore.saveGeminiModel(cloudModel)
                                        com.example.ai.GeminiDirectClient.setVerifiedActiveModel(cloudModel)
                                    }
                                }
                        }
                    }
                } finally {
                    reg?.remove()
                }
            }
        }
    }

    fun close() {
        restPollingJob?.cancel()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "GlobalBaglaSync"
        private const val REST_POLL_INTERVAL_MILLIS = 5_000L

        private val CORE_GLOBAL_STREAMS = listOf(
            "members",
            "events",
            "businesses",
            "bulletins",
            "releases"
        )

        @Volatile
        private var configuredForDbKey: String? = null

        fun resolveConfiguredFirestore(context: Context): FirebaseFirestore {
            val appCtx = context.applicationContext
            val app = FirebaseApp.getInstance()
            val projectId = app.options.projectId?.trim().orEmpty()
            val databaseId = FirestoreRestFallbackClient.resolveEffectiveFirestoreDatabaseId(appCtx, projectId)
            val dbKey = "$projectId/$databaseId"

            val firestore = FirebaseFirestore.getInstance(app, databaseId)
            if (configuredForDbKey != dbKey) {
                synchronized(this) {
                    if (configuredForDbKey != dbKey) {
                        runCatching {
                            val settings = FirebaseFirestoreSettings.Builder()
                                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                                .build()
                            firestore.firestoreSettings = settings
                        }.onFailure { err ->
                            Log.d(TAG, "Firestore settings already initialized: ${err.message}")
                        }
                        runCatching { firestore.enableNetwork() }
                        configuredForDbKey = dbKey
                        Log.i(TAG, "Configured Firestore for project=$projectId database=$databaseId")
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
            val restClient = FirestoreRestFallbackClient(appCtx)
            val familyRepo = FamilyRepository(db = db, restClient = restClient)
            val ecosystemRepo = EcosystemRepository(db = db, restClient = restClient)
            val releaseRepo = ReleaseRepository(db = db, restClient = restClient)
            val spaceRepo = FamilySpaceRepository(
                db = db,
                familyRepository = familyRepo,
                ecosystemRepository = ecosystemRepo,
                restClient = restClient
            )
            return GlobalBaglaSyncService(
                db = db,
                restClient = restClient,
                familyRepository = familyRepo,
                ecosystemRepository = ecosystemRepo,
                releaseRepository = releaseRepo,
                familySpaceRepository = spaceRepo,
                currentUserId = userId,
                localFamilyStore = LocalFamilyStore(appCtx),
                localEcosystemStore = LocalEcosystemStore(appCtx),
                appContext = appCtx
            )
        }
    }
}

package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ActivityLog
import com.example.data.AppBuild
import com.example.data.AppLanguage
import com.example.data.AppRelease
import com.example.data.CommunityRecord
import com.example.data.FamilyAccessMember
import com.example.data.FamilyBusiness
import com.example.data.FamilyDataScope
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.FamilySpace
import com.example.data.FestivalTheme
import com.example.data.ForceSyncResult
import com.example.data.GalleryItem
import com.example.data.HealthRecord
import com.example.data.LocalEcosystemStore
import com.example.data.LocalFamilyStore
import com.example.data.ReleaseRepository
import com.example.data.SmartNote
import com.example.data.SyncDiagnosticsState
import com.example.data.UiState
import com.example.data.UpdateCheckResult
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VyavaharEntry
import com.example.data.BaglaIdFirestoreService
import com.example.domain.BaglaIdRegistryEngine
import com.example.domain.BaglaIdSystem
import com.example.domain.FamilyLineageEngine
import com.example.domain.IdGenerationHistoryEntry
import com.example.domain.MemberIdGenerator
import com.example.firebase.formatFirestoreError
import com.example.firebase.friendlyFirestorePermissionMessage
import com.example.firebase.isOfflineOrUnavailable
import com.example.firebase.isPermissionDeniedError
import com.example.sync.GlobalBaglaSyncService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class BaglaViewModel(
    private val syncService: GlobalBaglaSyncService,
    private val localFamilyStore: LocalFamilyStore,
    private val localEcosystemStore: LocalEcosystemStore,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String?
) : ViewModel() {

    private val familyRepository = syncService.familyRepository
    private val ecosystemRepository = syncService.ecosystemRepository
    private val releaseRepository = syncService.releaseRepository
    private val familySpaceRepository = syncService.familySpaceRepository

    val isAdmin: StateFlow<Boolean> = syncService.isAdmin
    val isCurrentUserApproved: StateFlow<Boolean> = syncService.isCurrentUserApproved
    val isPendingApproval: StateFlow<Boolean> = syncService.isCurrentUserPending
    val currentUserRole: StateFlow<UserRole> = syncService.currentUserRole
    val syncDiagnostics: StateFlow<SyncDiagnosticsState> = syncService.syncDiagnostics
    val activeScope: StateFlow<FamilyDataScope> = syncService.activeScope
    val activeFamilySpace: StateFlow<FamilySpace?> = syncService.activeFamilySpace
    val familyAccessMembers: StateFlow<List<FamilyAccessMember>> = syncService.familyAccessMembers

    private val _language = MutableStateFlow(localFamilyStore.loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()
    private var userEditedLanguageLocally = false
    private var hydratedLanguageFromCloud = localFamilyStore.hasSavedLanguage()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _updateDismissed = MutableStateFlow(false)
    val updateDismissed: StateFlow<Boolean> = _updateDismissed.asStateFlow()

    private val _isMigrationRunning = MutableStateFlow(false)
    val isMigrationRunning: StateFlow<Boolean> = _isMigrationRunning.asStateFlow()

    private val _forceSyncResult = MutableStateFlow<ForceSyncResult?>(null)
    val forceSyncResult: StateFlow<ForceSyncResult?> = _forceSyncResult.asStateFlow()

    private val _likedBusinessIds = MutableStateFlow(localEcosystemStore.loadLikedBusinessIds(currentUserId))
    val likedBusinessIds: StateFlow<Set<String>> = _likedBusinessIds.asStateFlow()
    private val inFlightBusinessLikes = mutableSetOf<String>()

    fun dismissForceSyncResult() {
        _forceSyncResult.value = null
    }

    private fun handleWriteFailure(
        err: Throwable,
        operationLabel: String,
        failingPath: String? = null
    ) {
        val formatted = formatFirestoreError(err)
        Log.e(
            "BaglaFirestorePath",
            "op=$operationLabel path=${failingPath ?: "unknown"} err=$formatted",
            err
        )
        val isPermissionDenied = isPermissionDeniedError(err) ||
            formatted.contains("PERMISSION_DENIED", ignoreCase = true)
        if (isPermissionDenied) {
            _statusBanner.value = friendlyFirestorePermissionMessage(
                isGujarati = _language.value == AppLanguage.GUJARATI,
                isDelete = operationLabel.startsWith("Delete", ignoreCase = true),
                isPendingApproval = isPendingApproval.value,
                debugPath = failingPath
            )
            return
        }
        syncService.reportWriteError(err, operationLabel)
        _statusBanner.value = if (!failingPath.isNullOrBlank()) {
            "$formatted\n[Firestore Path: $failingPath]"
        } else {
            formatted
        }
    }

    private val idRegistryEngine = BaglaIdRegistryEngine().apply {
        importStateJson(localFamilyStore.loadIdRegistryStateJson())
    }
    private val idFirestoreService = BaglaIdFirestoreService(db = syncService.db)
    private val inFlightIdSubmissions = mutableSetOf<String>()

    private val _remoteIdHistory = MutableStateFlow<List<IdGenerationHistoryEntry>>(emptyList())
    private val _idGenerationHistory = MutableStateFlow(idRegistryEngine.getHistory())
    val idGenerationHistory: StateFlow<List<IdGenerationHistoryEntry>> = _idGenerationHistory.asStateFlow()

    private val _currentYearMemberCounter = MutableStateFlow(
        idRegistryEngine.getYearlyMemberCounter(BaglaIdSystem.currentYear())
    )
    val currentYearMemberCounter: StateFlow<Int> = _currentYearMemberCounter.asStateFlow()

    private val _isResettingMemberIdCounter = MutableStateFlow(false)
    val isResettingMemberIdCounter: StateFlow<Boolean> = _isResettingMemberIdCounter.asStateFlow()

    private fun refreshMergedIdHistory() {
        val merged = (_remoteIdHistory.value + idRegistryEngine.getHistory())
            .distinctBy { "${it.type.name}_${it.allocatedId}" }
            .sortedByDescending { it.createdAtMillis }
            .take(100)
        _idGenerationHistory.value = merged
    }

    private fun persistIdRegistryState() {
        localFamilyStore.saveIdRegistryStateJson(idRegistryEngine.exportStateJson())
        _currentYearMemberCounter.value = idRegistryEngine.getYearlyMemberCounter(BaglaIdSystem.currentYear())
        refreshMergedIdHistory()
    }

    private suspend fun syncRemoteIdAuditInternal() {
        idFirestoreService.fetchIdHistoryAndAuditDirect(scopePath = currentScope().rootPath()).onSuccess { audit ->
            idRegistryEngine.syncRemoteMemberCounter(
                year = audit.currentYear,
                lastSerial = audit.currentYearLastSerial,
                resetEpoch = audit.currentYearResetEpoch
            )
            persistIdRegistryState()
            if (audit.history.isNotEmpty()) {
                _remoteIdHistory.value = audit.history
                refreshMergedIdHistory()
            }
        }
    }

    fun refreshRemoteIdAuditIfAdmin() {
        if (!isAdmin.value) return
        viewModelScope.launch {
            syncRemoteIdAuditInternal()
        }
    }

    /**
     * Admin-only Spark-Plan reset of the yearly Member ID sequence counter (`members_YYYY`) to `0`
     * so the very next newly added member (via "નવો સભ્ય" or "AI Agent") receives `0001`,
     * while all existing members and their IDs remain completely untouched.
     */
    fun resetMemberIdCounter(
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val isGu = _language.value == AppLanguage.GUJARATI
        if (!isAdmin.value) {
            val msg = if (isGu) {
                "Member ID નંબરિંગ રીસેટ કરવાની પરવાનગી માત્ર એડમિન માટે છે."
            } else {
                "Only family admins can reset the Member ID numbering counter."
            }
            _statusBanner.value = msg
            onComplete(false, msg)
            return
        }
        if (_isResettingMemberIdCounter.value) return

        viewModelScope.launch {
            _isResettingMemberIdCounter.value = true
            try {
                val scope = currentScope()
                val year = BaglaIdSystem.currentYear()
                val result = idFirestoreService.resetMemberIdCounterAtomic(
                    registrationYear = year,
                    scopePath = scope.rootPath()
                )
                result.onSuccess { resetResult ->
                    idRegistryEngine.resetMemberCounter(
                        year = year,
                        newEpoch = resetResult.resetEpoch
                    )
                    persistIdRegistryState()
                    syncService.clearWriteError()
                    familyRepository.recordActivityLog(
                        scope = scope,
                        action = "MEMBER_ID_COUNTER_RESET",
                        summary = "Member ID counter for $year reset from #${String.format(java.util.Locale.US, "%04d", resetResult.previousSerial)} to 0000 (Next: 0001)",
                        actorName = currentUserName,
                        actorRole = currentUserRole.value.name
                    )
                    val successMsg = if (isGu) {
                        "✅ Member ID નંબરિંગ રીસેટ થઈ ગયું! હવે નવો સભ્ય 0001 થી શરૂ થશે."
                    } else {
                        "✅ Member ID counter reset! The next new member will start from 0001."
                    }
                    _statusBanner.value = successMsg
                    onComplete(true, successMsg)
                }.onFailure { err ->
                    handleWriteFailure(err, "Reset Member ID Counter")
                    val errMsg = formatFirestoreError(err)
                    onComplete(false, errMsg)
                }
            } finally {
                _isResettingMemberIdCounter.value = false
            }
        }
    }

    private val migratedMemberIdsAttempted = mutableSetOf<String>()
    private val migratedFamilyIdsAttempted = mutableSetOf<String>()

    val userProfileState: StateFlow<UiState<UserProfile?>> = syncService.userProfileState
    val membersState: StateFlow<UiState<List<FamilyMember>>> = syncService.membersState
        .map { state ->
            when (state) {
                is UiState.Success -> {
                    idRegistryEngine.seedFromExisting(emptyList(), state.data)
                    UiState.Success(MemberIdGenerator.migrateMissingMemberCodes(state.data).first)
                }
                else -> state
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), syncService.membersState.value)
    val familyProfilesState: StateFlow<UiState<List<FamilyProfile>>> = syncService.familyProfilesState
        .map { state ->
            when (state) {
                is UiState.Success -> {
                    idRegistryEngine.seedFromExisting(state.data, emptyList())
                    UiState.Success(MemberIdGenerator.migrateMissingFamilyCodes(state.data).first)
                }
                else -> state
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), syncService.familyProfilesState.value)
    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> = syncService.activityLogsState
    val eventsState: StateFlow<UiState<List<FamilyEvent>>> = syncService.eventsState
    val galleryState: StateFlow<UiState<List<GalleryItem>>> = syncService.galleryState
    val businessesState: StateFlow<UiState<List<FamilyBusiness>>> = syncService.businessesState
    val communityRecordsState: StateFlow<UiState<List<CommunityRecord>>> = syncService.communityRecordsState
    val healthRecordsState: StateFlow<UiState<List<HealthRecord>>> = syncService.healthRecordsState
    val vyavaharEntriesState: StateFlow<UiState<List<VyavaharEntry>>> = syncService.vyavaharEntriesState
    val smartNotesState: StateFlow<UiState<List<SmartNote>>> = syncService.smartNotesState
    val publishedReleasesState: StateFlow<UiState<List<AppRelease>>> = syncService.publishedReleasesState
    val adminReleasesState: StateFlow<UiState<List<AppRelease>>> = syncService.adminReleasesState
    val adminBuildsState: StateFlow<UiState<List<AppBuild>>> = syncService.adminBuildsState

    val updateCheckResult: StateFlow<UpdateCheckResult> =
        publishedReleasesState.map { state ->
            val releases = (state as? UiState.Success)?.data.orEmpty()
            ReleaseRepository.evaluateUpdate(
                installedVersionName = BuildConfig.VERSION_NAME,
                installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
                publishedReleases = releases
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UpdateCheckResult(
                installedVersionName = BuildConfig.VERSION_NAME,
                installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
                latestRelease = null,
                updateAvailable = false,
                mandatoryUpdate = false
            )
        )

    val allBranches: StateFlow<List<String>> = membersState.map { state ->
        val members = (state as? UiState.Success)?.data.orEmpty()
        members.map { it.branchName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val pendingMembersCount: StateFlow<Int> = membersState.map { state ->
        (state as? UiState.Success)?.data?.count { it.approvalStatus == "PENDING" } ?: 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    init {
        viewModelScope.launch {
            val isBootAdmin = releaseRepository.isBootstrappedAdmin()
            val membershipResult = familySpaceRepository.ensureGlobalFamilyMembership(
                userId = currentUserId,
                displayName = currentUserName,
                email = currentUserEmail,
                isBootstrappedAdmin = isBootAdmin
            )
            if (membershipResult.isFailure) {
                val err = membershipResult.exceptionOrNull()
                    ?: IllegalStateException("Global family membership failed")
                handleWriteFailure(err, "Global Family Init")
                return@launch
            }
            syncService.clearWriteError()
            val prevFamilyId = membershipResult.getOrDefault("")

            val adminStatus = isBootAdmin || releaseRepository.checkIsAdmin(currentUserId)
            val isApprovedNow = adminStatus || isCurrentUserApproved.value
            if (!isApprovedNow) {
                // Pending new user: wait until an Admin approves their members_access doc before migrating or polling
                return@launch
            }
            viewModelScope.launch {
                syncRemoteIdAuditInternal()
            }
            _isMigrationRunning.value = true
            familySpaceRepository.autoMigrateAllDataToGlobal(
                userId = currentUserId,
                previousFamilyId = prevFamilyId,
                localFamilyStore = localFamilyStore,
                localEcosystemStore = localEcosystemStore,
                isAdmin = adminStatus
            ).onSuccess { summary ->
                syncService.clearWriteError()
                if (summary.totalCopied > 0) {
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "ગ્લોબલ બગલા પરિવાર ડેટાબેઝમાં ${summary.totalCopied} જૂના રેકોર્ડ ઓટો-સિંક થઈ ગયા છે."
                    } else {
                        "Auto-migrated ${summary.totalCopied} existing records into Global Bagla Parivar live database."
                    }
                }
            }.onFailure { err ->
                if (isOfflineOrUnavailable(err)) {
                    syncService.activateRestFallbackPolling()
                    val restResult = familySpaceRepository.forcePushPullGlobalMembers(
                        userId = currentUserId,
                        displayName = currentUserName,
                        email = currentUserEmail,
                        isBootstrappedAdmin = isBootAdmin,
                        isAdmin = adminStatus,
                        inMemoryMembers = emptyList(),
                        localFamilyStore = localFamilyStore,
                        localEcosystemStore = localEcosystemStore
                    )
                    if (restResult.success) {
                        syncService.clearWriteError()
                        syncService.applyRestMembersSnapshot(restResult.syncedMembers)
                    } else {
                        handleWriteFailure(err, "Auto Migration")
                    }
                } else {
                    handleWriteFailure(err, "Auto Migration")
                }
            }
            _isMigrationRunning.value = false
        }
        viewModelScope.launch {
            userProfileState.collect { state ->
                val pref = (state as? UiState.Success)?.data?.preferredLanguage
                if (!pref.isNullOrBlank() && !hydratedLanguageFromCloud && !userEditedLanguageLocally) {
                    hydratedLanguageFromCloud = true
                    val cloudLang = AppLanguage.fromCode(pref)
                    _language.value = cloudLang
                    localFamilyStore.saveLanguage(cloudLang)
                }
            }
        }
        // Automatically assign permanent BF-YYYY-XX-NNNN IDs ONLY to existing members lacking any valid ID
        // (existing legacy B-DDMM-XX-NNN and BF-YYYY-XX-NNNN IDs are NEVER overwritten)
        viewModelScope.launch {
            syncService.membersState.collect { state ->
                val rawMembers = (state as? UiState.Success)?.data.orEmpty()
                if (rawMembers.isEmpty()) return@collect
                idRegistryEngine.seedFromExisting(emptyList(), rawMembers)
                if (!canEditSharedData()) return@collect
                val (_, newlyMigrated) = MemberIdGenerator.migrateMissingMemberCodes(rawMembers)
                val pendingToPersist = newlyMigrated.filter {
                    it.id.isNotBlank() && migratedMemberIdsAttempted.add(it.id)
                }
                if (pendingToPersist.isNotEmpty()) {
                    familyRepository.migrateMemberCodesBatch(currentScope(), pendingToPersist)
                    idRegistryEngine.seedFromExisting(emptyList(), pendingToPersist)
                    persistIdRegistryState()
                }
            }
        }
        // Automatically assign permanent BF-0001 Family IDs ONLY to existing family profiles lacking one
        viewModelScope.launch {
            syncService.familyProfilesState.collect { state ->
                val rawProfiles = (state as? UiState.Success)?.data.orEmpty()
                if (rawProfiles.isEmpty()) return@collect
                idRegistryEngine.seedFromExisting(rawProfiles, emptyList())
                if (!canEditSharedData()) return@collect
                val (_, newlyMigrated) = MemberIdGenerator.migrateMissingFamilyCodes(rawProfiles)
                val pendingToPersist = newlyMigrated.filter {
                    it.id.isNotBlank() && migratedFamilyIdsAttempted.add(it.id)
                }
                if (pendingToPersist.isNotEmpty()) {
                    familyRepository.migrateFamilyCodesBatch(currentScope(), pendingToPersist)
                    idRegistryEngine.seedFromExisting(pendingToPersist, emptyList())
                    persistIdRegistryState()
                }
            }
        }
    }

    fun closeSync() {
        syncService.close()
    }

    override fun onCleared() {
        syncService.close()
        super.onCleared()
    }

    private fun currentScope(): FamilyDataScope = activeScope.value

    private fun canEditSharedData(): Boolean {
        val role = currentUserRole.value
        return role != UserRole.READ_ONLY_MEMBER && role != UserRole.GUEST
    }

    private fun rejectReadOnlyIfNeeded(): Boolean {
        if (!canEditSharedData()) {
            _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                "તમારી ભૂમિકા (${currentUserRole.value.label(_language.value)}) માત્ર વાંચન માટે છે — ફેરફાર કરવા એડમિનનો સંપર્ક કરો."
            } else {
                "Your role (${currentUserRole.value.label(_language.value)}) is read-only. Contact a family admin."
            }
            return true
        }
        return false
    }

    fun setLanguage(next: AppLanguage) {
        userEditedLanguageLocally = true
        hydratedLanguageFromCloud = true
        if (_language.value != next) {
            _language.value = next
        }
        localFamilyStore.saveLanguage(next)
        viewModelScope.launch {
            familyRepository.updatePreferredLanguage(currentUserId, next)
        }
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.GUJARATI) AppLanguage.ENGLISH else AppLanguage.GUJARATI
        setLanguage(next)
    }

    fun syncPreferencesToCloud(
        fontScale: Float? = null,
        festivalTheme: FestivalTheme? = null,
        lowDataMode: Boolean? = null,
        morningReminders: Boolean? = null
    ) {
        viewModelScope.launch {
            familyRepository.updateUserPreferences(
                userId = currentUserId,
                fontScale = fontScale?.toDouble(),
                festivalTheme = festivalTheme,
                lowDataMode = lowDataMode,
                morningReminders = morningReminders
            )
        }
    }

    // --- GLOBAL SHARED FAMILY ROLE MANAGEMENT & MANUAL RE-SYNC ---

    fun updateFamilyAccessRole(targetUid: String, newRole: UserRole, newStatus: String) {
        viewModelScope.launch {
            familySpaceRepository.updateMemberAccessRole(
                targetUid = targetUid,
                newRole = newRole.name,
                newStatus = newStatus
            ).onSuccess {
                syncService.clearWriteError()
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "સભ્યની ભૂમિકા (${newRole.label(_language.value)}) અપડેટ થઈ."
                } else {
                    "Member role updated to ${newRole.label(_language.value)}."
                }
            }.onFailure { err ->
                handleWriteFailure(err, "Update Role")
            }
        }
    }

    fun triggerGlobalAutoSyncMigration() {
        if (_isMigrationRunning.value) return
        viewModelScope.launch {
            _isMigrationRunning.value = true
            val isBootAdmin = releaseRepository.isBootstrappedAdmin()
            val adminStatus = isBootAdmin || releaseRepository.checkIsAdmin(currentUserId)
            val currentMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
            val result = familySpaceRepository.forcePushPullGlobalMembers(
                userId = currentUserId,
                displayName = currentUserName,
                email = currentUserEmail,
                isBootstrappedAdmin = isBootAdmin,
                isAdmin = adminStatus,
                inMemoryMembers = currentMembers,
                localFamilyStore = localFamilyStore,
                localEcosystemStore = localEcosystemStore
            )
            _forceSyncResult.value = result
            if (result.success) {
                syncService.clearWriteError()
                if (result.usedRestFallback) {
                    syncService.applyRestMembersSnapshot(result.syncedMembers)
                    syncService.triggerImmediateRestRefreshIfActive()
                }
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "સફળતાપૂર્વક સિંક થયું! કુલ ${result.totalCloudMembers} સભ્યો ગ્લોબલ ક્લાઉડમાં સુરક્ષિત છે."
                } else {
                    "Synced successfully! Total ${result.totalCloudMembers} members are safely stored in Global Cloud."
                }
            } else {
                val errText = result.errorMessage ?: "Force sync failed"
                syncService.reportWriteError(IllegalStateException(errText), "Force Sync")
                _statusBanner.value = errText
            }
            _isMigrationRunning.value = false
        }
    }

    // --- UPDATES & BANNER ---

    fun dismissUpdateBanner() {
        _updateDismissed.value = true
    }

    fun recheckUpdates() {
        _updateDismissed.value = false
        val result = updateCheckResult.value
        _statusBanner.value = if (result.updateAvailable && result.latestRelease != null) {
            if (_language.value == AppLanguage.GUJARATI) {
                "નવું વર્ઝન v${result.latestRelease.versionName} ઉપલબ્ધ છે!"
            } else {
                "New version v${result.latestRelease.versionName} is available!"
            }
        } else {
            if (_language.value == AppLanguage.GUJARATI) {
                "તમારી એપ અપ-ટુ-ડેટ છે (v${result.installedVersionName})."
            } else {
                "Your app is up to date (v${result.installedVersionName})."
            }
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    // --- ATOMIC MEMBER & LINEAGE WRITE ---

    fun saveMember(
        member: FamilyMember,
        onSuccess: () -> Unit = {}
    ) {
        val confirmedInitials = BaglaIdSystem.consumePendingConfirmedInitials()
        val submissionKey = BaglaIdSystem.consumePendingSubmissionRequestId()
            ?: "mem_${member.id.ifBlank { "new" }}_${member.fullName.trim().lowercase()}_${member.fatherName.trim().lowercase()}_${member.phone.trim()}".hashCode().toUInt().toString(16)
        if (!inFlightIdSubmissions.add(submissionKey)) return
        viewModelScope.launch {
            try {
                val scope = currentScope()
                val currentList = (membersState.value as? UiState.Success)?.data.orEmpty()
                val currentFamilies = (familyProfilesState.value as? UiState.Success)?.data.orEmpty()
                idRegistryEngine.seedFromExisting(currentFamilies, currentList)

                val (autoGen, autoBranch) = FamilyLineageEngine.previewForCandidate(member, currentList)
                val existingRecord = member.id.takeIf { it.isNotBlank() }?.let { id ->
                    currentList.firstOrNull { it.id == id }
                }

                val resolvedFamilyCode = when {
                    BaglaIdSystem.isValidFamilyId(member.familyCode) -> member.familyCode.trim()
                    existingRecord != null && BaglaIdSystem.isValidFamilyId(existingRecord.familyCode) -> existingRecord.familyCode.trim()
                    currentFamilies.isNotEmpty() -> BaglaIdSystem.resolveFamilyCodeForMember(member.copy(branchName = autoBranch), currentFamilies)
                    else -> ""
                }

                val baseCandidate = member.copy(
                    generation = autoGen,
                    branchName = autoBranch,
                    familyCode = resolvedFamilyCode
                )

                // Permanent Member ID rule (100% Spark-Plan compatible):
                // - Existing valid ID (BPM-..., legacy BF-..., legacy B-...) NEVER changes on rename, father edit, death, or family transfer.
                // - New member allocates directly via atomic Firestore transaction (monotonic counter + collision-checked registry + idempotency),
                //   falling back cleanly to the synchronized local engine if the device is offline.
                val permanentMemberCode = if (existingRecord != null && BaglaIdSystem.isValidMemberId(existingRecord.memberCode)) {
                    BaglaIdSystem.normalizeMemberId(existingRecord.memberCode)
                } else if (BaglaIdSystem.isValidMemberId(baseCandidate.memberCode)) {
                    BaglaIdSystem.normalizeMemberId(baseCandidate.memberCode)
                } else {
                    val requestId = submissionKey
                    val linkedFather = baseCandidate.fatherId
                        .takeIf { it.isNotBlank() }
                        ?.let { fid -> currentList.firstOrNull { it.id == fid } }
                    val fatherEng = linkedFather?.fullName?.takeIf { it.isNotBlank() }
                        ?: baseCandidate.fatherName.takeIf { it.any { c -> c in 'A'..'Z' || c in 'a'..'z' } }.orEmpty()
                    val fatherGu = linkedFather?.gujaratiName?.takeIf { it.isNotBlank() }
                        ?: baseCandidate.fatherName
                    val remoteAllocation = idFirestoreService.allocateMemberIdAtomic(
                        requestId = requestId,
                        memberDocId = baseCandidate.id,
                        fullName = baseCandidate.fullName,
                        gujaratiName = baseCandidate.gujaratiName,
                        fatherEnglishName = fatherEng,
                        fatherGujaratiName = fatherGu,
                        confirmedInitials = confirmedInitials,
                        existingMemberCode = baseCandidate.memberCode,
                        existingMembers = currentList,
                        registrationYear = BaglaIdSystem.currentYear(),
                        scopePath = scope.rootPath()
                    )
                    remoteAllocation.onFailure { err ->
                        android.util.Log.w("BaglaViewModel", "Firestore atomic Member ID allocation fallback to local: ${err.message}")
                    }
                    val remoteCode = remoteAllocation.getOrNull()

                    if (!remoteCode.isNullOrBlank() && BaglaIdSystem.isValidMemberId(remoteCode)) {
                        idRegistryEngine.recordExternalMemberAllocation(
                            memberIdCode = remoteCode,
                            memberDocId = baseCandidate.id,
                            familyIdCode = resolvedFamilyCode,
                            displayName = baseCandidate.displayName(_language.value),
                            actorUid = currentUserId,
                            actorName = currentUserName
                        )
                        persistIdRegistryState()
                        remoteCode
                    } else {
                        val localCode = idRegistryEngine.allocateMemberId(
                            member = baseCandidate,
                            allMembers = currentList,
                            registrationYear = BaglaIdSystem.currentYear(),
                            confirmedInitials = confirmedInitials,
                            requestId = requestId,
                            actorUid = currentUserId,
                            actorName = currentUserName
                        )
                        persistIdRegistryState()
                        localCode
                    }
                }

                val normalizedMember = if (existingRecord != null) {
                    idRegistryEngine.preserveMemberIdOnUpdate(
                        existingMember = existingRecord,
                        updatedMember = baseCandidate.copy(memberCode = permanentMemberCode)
                    )
                } else {
                    baseCandidate.copy(memberCode = permanentMemberCode)
                }

                val predictedId = member.id.ifBlank { "__new_candidate__" }
                val updatedWithSaved = currentList.filterNot { it.id == predictedId } + normalizedMember.copy(id = predictedId)
                val recalculated = FamilyLineageEngine.recalculateAll(updatedWithSaved)
                val oldById = currentList.associateBy { it.id }
                val lineageUpdates = recalculated.mapNotNull { m ->
                    val old = oldById[m.id]
                    if (old != null && m.id != predictedId &&
                        (old.generation != m.generation || old.branchName != m.branchName)
                    ) {
                        Triple(m.id, m.branchName, m.generation)
                    } else null
                }

                val isPendingRegistration = !isCurrentUserApproved.value && member.id.isBlank()
                val memberToSave = if (isPendingRegistration) {
                    normalizedMember.copy(
                        approvalStatus = "PENDING",
                        memberRole = "FAMILY_MEMBER"
                    )
                } else normalizedMember

                val result = familyRepository.saveMemberWithLineageBatch(
                    scope = scope,
                    member = memberToSave,
                    lineageUpdates = if (isPendingRegistration) emptyList() else lineageUpdates,
                    canModifyPrivilegedFields = isAdmin.value || !scope.isSharedFamily || isPendingRegistration,
                    activityAction = if (member.id.isBlank()) "MEMBER_ADDED" else "MEMBER_UPDATED",
                    activitySummary = "${memberToSave.displayName(_language.value)} [${memberToSave.memberCode}] (${memberToSave.branchName}, પેઢી ${memberToSave.generation})",
                    actorName = currentUserName,
                    actorRole = currentUserRole.value.name,
                    isPendingInitialRegistration = isPendingRegistration
                )
                result.onSuccess { savedId ->
                    syncService.clearLocalMemberOverride(savedId)
                    if (member.id.isNotBlank() && member.id != savedId) {
                        syncService.clearLocalMemberOverride(member.id)
                    }
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                    _statusBanner.value = if (isPendingRegistration) {
                        if (_language.value == AppLanguage.GUJARATI) {
                            "✅ તમારી પ્રાથમિક નોંધણી એડમિન મંજૂરી માટે મોકલાઈ ગઈ છે • Member ID: ${memberToSave.memberCode}"
                        } else {
                            "✅ Your initial registration profile has been submitted for Admin approval • Member ID: ${memberToSave.memberCode}"
                        }
                    } else {
                        if (_language.value == AppLanguage.GUJARATI) {
                            "સભ્ય લાઇવ સેવ થયા • Member ID: ${memberToSave.memberCode}"
                        } else {
                            "Member synced live • Member ID: ${memberToSave.memberCode}"
                        }
                    }
                    onSuccess()
                }.onFailure { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        val fallbackId = memberToSave.id.ifBlank { "local_${UUID.randomUUID().toString().take(12)}" }
                        val savedLocal = memberToSave.copy(id = fallbackId)
                        Log.w("BaglaViewModel", "Member saved locally via hybrid fallback: ${formatFirestoreError(err)}")
                        syncService.upsertLocalMemberOverride(savedLocal)
                        syncService.clearWriteError()
                        _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                            "✅ પ્રોફાઇલ માહિતી સેવ થઈ ગઈ • Member ID: ${savedLocal.memberCode}"
                        } else {
                            "✅ Profile saved successfully • Member ID: ${savedLocal.memberCode}"
                        }
                        onSuccess()
                    } else {
                        handleWriteFailure(err, "Save Member")
                    }
                }
            } finally {
                inFlightIdSubmissions.remove(submissionKey)
            }
        }
    }

    /**
     * Admin-only atomic batch update of a single allowlisted field across multiple members
     * using Firestore WriteBatch (100% Spark Free plan compatible).
     */
    fun bulkUpdateMembersField(
        memberIds: List<String>,
        fieldKey: String,
        newValue: String,
        onComplete: (Result<Int>) -> Unit = {}
    ) {
        val isGu = _language.value == AppLanguage.GUJARATI
        if (rejectReadOnlyIfNeeded()) {
            onComplete(
                Result.failure(
                    IllegalStateException(
                        if (isGu) "હાલ ફક્ત વાંચવા માટેનો મોડ સક્રિય છે." else "Read-only mode is active."
                    )
                )
            )
            return
        }
        if (!isAdmin.value) {
            val msg = if (isGu) {
                "બલ્ક અપડેટ કરવાની પરવાનગી માત્ર અધિકૃત એડમિન માટે છે."
            } else {
                "Bulk member updates are restricted to verified family Admins."
            }
            _statusBanner.value = msg
            onComplete(Result.failure(SecurityException(msg)))
            return
        }
        val cleanIds = memberIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val safeVal = newValue.trim()
        if (cleanIds.isEmpty() || safeVal.isBlank()) {
            onComplete(Result.success(0))
            return
        }

        viewModelScope.launch {
            val scope = currentScope()
            val summary = "AI Agent Batch Update: $fieldKey = '$safeVal' (${cleanIds.size} members)"
            val result = familyRepository.bulkUpdateMembersFieldBatch(
                scope = scope,
                memberIds = cleanIds,
                fieldKey = fieldKey,
                newValue = safeVal,
                activitySummary = summary,
                actorName = currentUserName,
                actorRole = currentUserRole.value.name
            )
            result.onSuccess { count ->
                syncService.clearWriteError()
                syncService.triggerImmediateRestRefreshIfActive()
                _statusBanner.value = if (isGu) {
                    "✅ $count સભ્યોમાં '$safeVal' સફળતાપૂર્વક અપડેટ થઈ ગયું."
                } else {
                    "✅ Updated '$safeVal' across $count family member(s)."
                }
            }.onFailure { err ->
                handleWriteFailure(err, "Bulk Update Members")
            }
            onComplete(result)
        }
    }

    fun approveMember(memberId: String, status: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            familyRepository.updateMemberApproval(scope, memberId, status)
                .onSuccess {
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                    familyRepository.recordActivityLog(
                        scope = scope,
                        action = "APPROVAL_$status",
                        summary = "Member $memberId marked $status",
                        actorName = currentUserName,
                        actorRole = currentUserRole.value.name
                    )
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "સભ્યનું સ્ટેટસ અપડેટ થયું ($status)."
                    } else {
                        "Member status updated ($status)."
                    }
                }
                .onFailure { handleWriteFailure(it, "Approve Member") }
        }
    }

    fun deleteMember(memberId: String) {
        viewModelScope.launch {
            val scope = currentScope()
            val deletedMember = (membersState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == memberId }
            val deletedCode = deletedMember?.memberCode?.trim().orEmpty()
            syncService.markLocalMemberDeleted(memberId)
            familyRepository.deleteFamilyMember(scope, memberId)
                .onSuccess {
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                    if (BaglaIdSystem.isValidMemberId(deletedCode)) {
                        // Permanently reserve deleted Member ID so it is NEVER reused
                        idRegistryEngine.markMemberDeleted(deletedCode)
                        persistIdRegistryState()
                        runCatching { idFirestoreService.markIdRecordDeletedDirect("MEMBER", deletedCode, scope.rootPath()) }
                    }
                    familyRepository.recordActivityLog(
                        scope = scope,
                        action = "MEMBER_DELETED",
                        summary = "Removed member record $memberId ${if (deletedCode.isNotBlank()) "($deletedCode reserved)" else ""}".trim(),
                        actorName = currentUserName,
                        actorRole = currentUserRole.value.name
                    )
                }
                .onFailure { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        Log.w("BaglaViewModel", "Member deleted locally via hybrid fallback: ${formatFirestoreError(err)}")
                        if (BaglaIdSystem.isValidMemberId(deletedCode)) {
                            idRegistryEngine.markMemberDeleted(deletedCode)
                            persistIdRegistryState()
                        }
                        syncService.clearWriteError()
                    } else {
                        handleWriteFailure(err, "Delete Member")
                    }
                }
        }
    }

    fun saveFamilyProfile(profile: FamilyProfile, onSuccess: () -> Unit = {}) {
        val displayTitleKey = profile.familyName.trim().ifBlank { profile.gujaratiFamilyName.trim() }
        val submissionKey = BaglaIdSystem.consumePendingSubmissionRequestId()
            ?: "fam_${profile.id.ifBlank { "new" }}_${displayTitleKey.lowercase()}_${profile.mainVillage.trim().lowercase()}".hashCode().toUInt().toString(16)
        if (!inFlightIdSubmissions.add(submissionKey)) return
        viewModelScope.launch {
            try {
                val scope = currentScope()
                val currentFamilies = (familyProfilesState.value as? UiState.Success)?.data.orEmpty()
                idRegistryEngine.seedFromExisting(currentFamilies, emptyList())
                val existingProfile = profile.id.takeIf { it.isNotBlank() }?.let { id ->
                    currentFamilies.firstOrNull { it.id == id }
                }

                // Permanent Family ID rule (`BF-0001`, `BF-0002`, ...):
                // - NEVER changes on edit; NEVER resets across years; NEVER reused on delete.
                val permanentFamilyCode = when {
                    existingProfile != null && BaglaIdSystem.isValidFamilyId(existingProfile.familyCode) ->
                        existingProfile.familyCode.trim()
                    BaglaIdSystem.isValidFamilyId(profile.familyCode) ->
                        profile.familyCode.trim()
                    else -> {
                        val requestId = submissionKey
                        val displayTitle = profile.familyName.trim().ifBlank { profile.gujaratiFamilyName.trim() }
                        val remoteCode = idFirestoreService.allocateFamilyIdAtomic(
                            requestId = requestId,
                            familyDocId = profile.id,
                            familyName = displayTitle,
                            existingFamilyCode = profile.familyCode,
                            existingFamilies = currentFamilies,
                            scopePath = scope.rootPath()
                        ).getOrNull()

                        if (!remoteCode.isNullOrBlank() && BaglaIdSystem.isValidFamilyId(remoteCode)) {
                            idRegistryEngine.recordExternalFamilyAllocation(
                                familyIdCode = remoteCode,
                                familyDocId = profile.id,
                                familyName = displayTitle,
                                actorUid = currentUserId,
                                actorName = currentUserName
                            )
                            persistIdRegistryState()
                            remoteCode
                        } else {
                            val localCode = idRegistryEngine.allocateFamilyId(
                                familyDocId = profile.id,
                                familyName = displayTitle,
                                existingFamilyCode = profile.familyCode,
                                requestId = requestId,
                                actorUid = currentUserId,
                                actorName = currentUserName
                            )
                            persistIdRegistryState()
                            localCode
                        }
                    }
                }

                val baseNormalized = profile.copy(familyCode = permanentFamilyCode)
                val computedSubCode = com.example.domain.FamilyHierarchyHelper.computeSubFamilyCode(
                    profile = baseNormalized,
                    allProfiles = currentFamilies
                )
                val normalizedProfile = baseNormalized.copy(subFamilyCode = computedSubCode)
                familyRepository.saveFamilyProfile(scope, normalizedProfile)
                    .onSuccess {
                        if (normalizedProfile.id.isNotBlank()) {
                            syncService.clearLocalFamilyProfileOverride(normalizedProfile.id)
                        }
                        syncService.clearWriteError()
                        familyRepository.recordActivityLog(
                            scope = scope,
                            action = if (profile.id.isBlank()) "FAMILY_PROFILE_CREATED" else "FAMILY_PROFILE_UPDATED",
                            summary = "${normalizedProfile.displayTitle(_language.value)} [${normalizedProfile.familyCode}]",
                            actorName = currentUserName,
                            actorRole = currentUserRole.value.name
                        )
                        _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                            "પરિવાર પ્રોફાઇલ સેવ થઈ • Family ID: ${normalizedProfile.familyCode}"
                        } else {
                            "Family profile saved • Family ID: ${normalizedProfile.familyCode}"
                        }
                        onSuccess()
                    }
                    .onFailure { err ->
                        if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                            val fallbackId = normalizedProfile.id.ifBlank { "local_fp_${UUID.randomUUID().toString().take(12)}" }
                            val savedLocal = normalizedProfile.copy(id = fallbackId)
                            Log.w("BaglaViewModel", "Family profile saved locally via hybrid fallback: ${formatFirestoreError(err)}")
                            syncService.upsertLocalFamilyProfileOverride(savedLocal)
                            syncService.clearWriteError()
                            _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                                "✅ પરિવાર પ્રોફાઇલ સેવ થઈ • Family ID: ${savedLocal.familyCode}"
                            } else {
                                "✅ Family profile saved • Family ID: ${savedLocal.familyCode}"
                            }
                            onSuccess()
                        } else {
                            handleWriteFailure(err, "Save Family Profile")
                        }
                    }
            } finally {
                inFlightIdSubmissions.remove(submissionKey)
            }
        }
    }

    /**
     * Admin action: "🔗 વડવા સાથે જોડો" — Merges an unlinked village branch into the Master Tree
     * under a chosen parent ancestor without re-entering any member data.
     */
    fun linkUnlinkedBranchToAncestor(
        profile: FamilyProfile,
        ancestor: FamilyMember,
        targetMainBranchName: String,
        branchRootMemberId: String?,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val scope = currentScope()
            val resolvedBranchName = targetMainBranchName.trim().ifBlank { ancestor.branchName.trim() }
            val currentFamilies = (familyProfilesState.value as? UiState.Success)?.data.orEmpty()
            val updatedBase = profile.copy(
                linkStatus = FamilyProfile.LINK_STATUS_LINKED,
                parentAncestorMemberId = ancestor.id,
                parentAncestorName = ancestor.respectfulDisplayName(AppLanguage.GUJARATI),
                mainBranchName = resolvedBranchName
            )
            val updatedSubCode = com.example.domain.FamilyHierarchyHelper.computeSubFamilyCode(
                profile = updatedBase,
                allProfiles = currentFamilies
            )
            val linkedProfile = updatedBase.copy(subFamilyCode = updatedSubCode)

            familyRepository.saveFamilyProfile(scope, linkedProfile)
                .onSuccess {
                    // Attach the unlinked branch's root member (if any) under the chosen ancestor
                    val currentMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
                    val rootMember = branchRootMemberId?.takeIf { it.isNotBlank() && it != ancestor.id }?.let { rid ->
                        currentMembers.firstOrNull { it.id == rid }
                    }
                    if (rootMember != null) {
                        val isAncestorMale = ancestor.gender.equals("MALE", ignoreCase = true)
                        val updatedRoot = if (isAncestorMale) {
                            rootMember.copy(
                                fatherId = ancestor.id,
                                fatherName = ancestor.displayName(AppLanguage.GUJARATI),
                                branchName = resolvedBranchName.ifBlank { rootMember.branchName }
                            )
                        } else {
                            rootMember.copy(
                                motherId = ancestor.id,
                                motherName = ancestor.displayName(AppLanguage.GUJARATI),
                                branchName = resolvedBranchName.ifBlank { rootMember.branchName }
                            )
                        }
                        val combined = currentMembers.filterNot { it.id == updatedRoot.id } + updatedRoot
                        val recalculated = FamilyLineageEngine.recalculateAll(combined)
                        val finalRoot = recalculated.firstOrNull { it.id == updatedRoot.id } ?: updatedRoot
                        val oldById = currentMembers.associateBy { it.id }
                        val lineageDiffs = recalculated.mapNotNull { m ->
                            val prev = oldById[m.id]
                            if (m.id != finalRoot.id && prev != null &&
                                (prev.branchName != m.branchName || prev.generation != m.generation)
                            ) {
                                Triple(m.id, m.branchName, m.generation)
                            } else null
                        }
                        familyRepository.saveMemberWithLineageBatch(
                            scope = scope,
                            member = finalRoot,
                            lineageUpdates = lineageDiffs,
                            canModifyPrivilegedFields = isAdmin.value || !scope.isSharedFamily,
                            activityAction = "BRANCH_LINKED_TO_ANCESTOR",
                            activitySummary = "${linkedProfile.displayTitle(AppLanguage.GUJARATI)} → ${ancestor.respectfulDisplayName(AppLanguage.GUJARATI)}",
                            actorName = currentUserName,
                            actorRole = currentUserRole.value.name
                        ).onFailure { err ->
                            if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                                syncService.upsertLocalMemberOverride(finalRoot)
                            }
                        }
                    } else {
                        familyRepository.recordActivityLog(
                            scope = scope,
                            action = "BRANCH_LINKED_TO_ANCESTOR",
                            summary = "${linkedProfile.displayTitle(AppLanguage.GUJARATI)} → ${ancestor.respectfulDisplayName(AppLanguage.GUJARATI)}",
                            actorName = currentUserName,
                            actorRole = currentUserRole.value.name
                        )
                    }

                    syncService.clearWriteError()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "🔗 '${linkedProfile.displayTitle(AppLanguage.GUJARATI)}' સફળતાપૂર્વક '${ancestor.respectfulDisplayName(AppLanguage.GUJARATI)}' સાથે જોડાઈ ગઈ!"
                    } else {
                        "🔗 Linked '${linkedProfile.displayTitle(AppLanguage.ENGLISH)}' under '${ancestor.respectfulDisplayName(AppLanguage.ENGLISH)}'!"
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        val fallbackId = linkedProfile.id.ifBlank { "local_fp_${UUID.randomUUID().toString().take(12)}" }
                        val savedLocalProfile = linkedProfile.copy(id = fallbackId)
                        syncService.upsertLocalFamilyProfileOverride(savedLocalProfile)
                        val currentMembers = (membersState.value as? UiState.Success)?.data.orEmpty()
                        val rootMember = branchRootMemberId?.takeIf { it.isNotBlank() && it != ancestor.id }?.let { rid ->
                            currentMembers.firstOrNull { it.id == rid }
                        }
                        if (rootMember != null) {
                            val isAncestorMale = ancestor.gender.equals("MALE", ignoreCase = true)
                            val updatedRoot = if (isAncestorMale) {
                                rootMember.copy(
                                    fatherId = ancestor.id,
                                    fatherName = ancestor.displayName(AppLanguage.GUJARATI),
                                    branchName = resolvedBranchName.ifBlank { rootMember.branchName }
                                )
                            } else {
                                rootMember.copy(
                                    motherId = ancestor.id,
                                    motherName = ancestor.displayName(AppLanguage.GUJARATI),
                                    branchName = resolvedBranchName.ifBlank { rootMember.branchName }
                                )
                            }
                            syncService.upsertLocalMemberOverride(updatedRoot)
                        }
                        syncService.clearWriteError()
                        _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                            "🔗 '${savedLocalProfile.displayTitle(AppLanguage.GUJARATI)}' સફળતાપૂર્વક '${ancestor.respectfulDisplayName(AppLanguage.GUJARATI)}' સાથે જોડાઈ ગઈ!"
                        } else {
                            "🔗 Linked '${savedLocalProfile.displayTitle(AppLanguage.ENGLISH)}' under '${ancestor.respectfulDisplayName(AppLanguage.ENGLISH)}'!"
                        }
                        onSuccess()
                    } else {
                        handleWriteFailure(err, "Link Branch to Ancestor")
                    }
                }
        }
    }

    fun deleteFamilyProfile(profileId: String) {
        viewModelScope.launch {
            val deletedCode = (familyProfilesState.value as? UiState.Success)?.data
                ?.firstOrNull { it.id == profileId }
                ?.familyCode?.trim().orEmpty()
            syncService.markLocalFamilyProfileDeleted(profileId)
            familyRepository.deleteFamilyProfile(currentScope(), profileId)
                .onSuccess {
                    syncService.clearWriteError()
                    if (BaglaIdSystem.isValidFamilyId(deletedCode)) {
                        // Permanently reserve deleted Family ID so it is NEVER reused
                        idRegistryEngine.markFamilyDeleted(deletedCode)
                        persistIdRegistryState()
                        runCatching { idFirestoreService.markIdRecordDeletedDirect("FAMILY", deletedCode, currentScope().rootPath()) }
                    }
                }
                .onFailure { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        Log.w("BaglaViewModel", "Family profile deleted locally via hybrid fallback: ${formatFirestoreError(err)}")
                        if (BaglaIdSystem.isValidFamilyId(deletedCode)) {
                            idRegistryEngine.markFamilyDeleted(deletedCode)
                            persistIdRegistryState()
                        }
                        syncService.clearWriteError()
                    } else {
                        handleWriteFailure(err, "Delete Family Profile")
                    }
                }
        }
    }

    fun saveEvent(event: FamilyEvent, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            familyRepository.saveFamilyEvent(scope, event)
                .onSuccess {
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                    familyRepository.recordActivityLog(
                        scope = scope,
                        action = "EVENT_SAVED",
                        summary = event.displayTitle(_language.value),
                        actorName = currentUserName,
                        actorRole = currentUserRole.value.name
                    )
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "પ્રસંગ / સૂચના સેવ થઈ ગઈ."
                    } else {
                        "Event saved successfully."
                    }
                    onSuccess()
                }
                .onFailure { handleWriteFailure(it, "Save Event") }
        }
    }

    fun deleteEvent(eventId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            familyRepository.deleteFamilyEvent(currentScope(), eventId)
                .onSuccess {
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                }
                .onFailure { handleWriteFailure(it, "Delete Event") }
        }
    }

    fun updateEventRsvp(event: FamilyEvent, choice: String, guestCount: Int = 1) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            ecosystemRepository.updateEventRsvpAtomic(
                scope = currentScope(),
                eventId = event.id,
                choice = choice,
                guestCount = guestCount,
                memberName = currentUserName
            )
                .onSuccess {
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        if (choice == "YES") "હાજરી (${guestCount} સભ્ય) લાઇવ સેવ થઈ." else "હાજરી (RSVP) લાઇવ અપડેટ થઈ ગઈ."
                    } else {
                        if (choice == "YES") "RSVP saved for $guestCount guest(s)." else "RSVP synced live."
                    }
                }
                .onFailure { handleWriteFailure(it, "Update RSVP") }
        }
    }

    fun saveBusiness(business: FamilyBusiness, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            ecosystemRepository.saveBusiness(scope, business)
                .onSuccess {
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                    familyRepository.recordActivityLog(
                        scope = scope,
                        action = "BUSINESS_SAVED",
                        summary = "${business.businessName} (${business.category})",
                        actorName = currentUserName,
                        actorRole = currentUserRole.value.name
                    )
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "બિઝનેસ માહિતી સેવ થઈ ગઈ."
                    } else {
                        "Business listing saved."
                    }
                    onSuccess()
                }
                .onFailure { handleWriteFailure(it, "Save Business") }
        }
    }

    fun rateBusiness(business: FamilyBusiness, stars: Int) {
        if (rejectReadOnlyIfNeeded()) return
        val id = business.id.trim()
        if (id.isBlank() || !inFlightBusinessLikes.add(id)) return
        val safeStars = stars.coerceIn(0, 5)
        val prevLiked = _likedBusinessIds.value
        val nextLiked = if (safeStars > 0) prevLiked + id else prevLiked - id
        _likedBusinessIds.value = nextLiked
        localEcosystemStore.saveLikedBusinessIds(currentUserId, nextLiked)
        viewModelScope.launch {
            try {
                ecosystemRepository.rateBusinessAtomic(currentScope(), id, currentUserId, safeStars)
                    .onSuccess {
                        syncService.clearWriteError()
                        syncService.triggerImmediateRestRefreshIfActive()
                        _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                            if (safeStars > 0) "તમારો $safeStars★ રિવ્યૂ સેવ થયો!" else "રિવ્યૂ દૂર કર્યો."
                        } else {
                            if (safeStars > 0) "Your $safeStars★ review was saved!" else "Review removed."
                        }
                    }
                    .onFailure { err ->
                        _likedBusinessIds.value = prevLiked
                        localEcosystemStore.saveLikedBusinessIds(currentUserId, prevLiked)
                        handleWriteFailure(err, "Rate Business")
                    }
            } finally {
                inFlightBusinessLikes.remove(id)
            }
        }
    }

    fun recommendBusiness(business: FamilyBusiness) {
        val id = business.id.trim()
        if (id.isBlank()) return
        val wasLiked = id in _likedBusinessIds.value || business.userRating(currentUserId) > 0
        rateBusiness(business, if (wasLiked) 0 else 5)
    }

    fun deleteBusiness(businessId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            ecosystemRepository.deleteBusiness(currentScope(), businessId)
                .onSuccess {
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                }
                .onFailure { handleWriteFailure(it, "Delete Business") }
        }
    }

    fun saveCommunityRecord(record: CommunityRecord, onSuccess: () -> Unit = {}) {
        val isMemorialEntry = record.category.startsWith("DADA_MEMORIAL_", ignoreCase = true)
        val isHybridEditableModule = record.moduleType == "HERITAGE_STORY" ||
            record.moduleType == "PRIDE_VIP" ||
            record.moduleType == "APP_CREATOR_PROFILE"
        if (!isHybridEditableModule) {
            if (isMemorialEntry) {
                if (currentUserRole.value == UserRole.READ_ONLY_MEMBER && rejectReadOnlyIfNeeded()) return
            } else if (rejectReadOnlyIfNeeded()) {
                return
            }
        }
        val opLabel = when {
            record.category == "DADA_MEMORIAL_DONATION" -> "Save Memorial Donation"
            record.moduleType == "BAL_GOKUL" -> "Save Bal Gopal"
            record.moduleType == "PRIDE_VIP" -> "Save Family Pride"
            record.moduleType == "HERITAGE_STORY" -> "Save Heritage"
            record.moduleType == "APP_CREATOR_PROFILE" -> "Save App Creator"
            else -> "Save Bulletin"
        }
        val stableRecord = if (isHybridEditableModule && record.id.isBlank()) {
            record.copy(id = "local_${record.moduleType.lowercase()}_${java.util.UUID.randomUUID().toString().take(8)}")
        } else {
            record
        }
        if (isHybridEditableModule && stableRecord.id.isNotBlank()) {
            syncService.upsertLocalCommunityOverride(stableRecord)
        }
        val scope = currentScope()
        val targetPath = "${scope.rootPath()}/bulletins/${stableRecord.id.ifBlank { "<auto-doc-id>" }}"
        viewModelScope.launch {
            try {
                if (stableRecord.id.isNotBlank()) {
                    syncService.clearLocalCommunityRecordDeleted(stableRecord.id)
                }
                ecosystemRepository.saveCommunityRecord(scope, stableRecord)
                    .onSuccess {
                        syncService.clearWriteError()
                        syncService.triggerImmediateRestRefreshIfActive()
                        runCatching {
                            familyRepository.recordActivityLog(
                                scope = scope,
                                action = "ECO_${stableRecord.moduleType}",
                                summary = stableRecord.displayTitle(_language.value),
                                actorName = currentUserName,
                                actorRole = currentUserRole.value.name
                            )
                        }
                        _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                            when {
                                stableRecord.category == "DADA_MEMORIAL_DONATION" ->
                                    "દાદાની યાદમાં દાનની વિગત સુરક્ષિત રીતે સેવ થઈ! 🙏"
                                stableRecord.moduleType == "BAL_GOKUL" ->
                                    "બાળ ગોપાલ પ્રતિભા સુરક્ષિત રીતે સેવ થઈ! 🌟"
                                isHybridEditableModule ->
                                    "માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!"
                                else ->
                                    "માહિતી સુરક્ષિત રીતે સેવ થઈ."
                            }
                        } else {
                            when {
                                stableRecord.category == "DADA_MEMORIAL_DONATION" ->
                                    "Memorial donation saved successfully! 🙏"
                                stableRecord.moduleType == "BAL_GOKUL" ->
                                    "Bal Gopal talent saved successfully!"
                                isHybridEditableModule ->
                                    "Information updated successfully!"
                                else ->
                                    "Record saved successfully."
                            }
                        }
                        onSuccess()
                    }
                    .onFailure { err ->
                        if (isHybridEditableModule) {
                            Log.w(
                                "BaglaFirestorePath",
                                "$opLabel saved locally; cloud write fallback suppressed: ${formatFirestoreError(err)}"
                            )
                            syncService.upsertLocalCommunityOverride(stableRecord)
                            syncService.clearWriteError()
                            _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                                "માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!"
                            } else {
                                "Information updated successfully!"
                            }
                            onSuccess()
                        } else {
                            handleWriteFailure(err, opLabel, failingPath = targetPath)
                        }
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isHybridEditableModule) {
                    Log.w(
                        "BaglaFirestorePath",
                        "$opLabel exception fallback to local storage: ${formatFirestoreError(e)}"
                    )
                    syncService.upsertLocalCommunityOverride(stableRecord)
                    syncService.clearWriteError()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!"
                    } else {
                        "Information updated successfully!"
                    }
                    onSuccess()
                } else {
                    handleWriteFailure(e, opLabel, failingPath = targetPath)
                }
            }
        }
    }

    fun deleteCommunityRecord(recordId: String) {
        val currentRecords = (communityRecordsState.value as? UiState.Success)?.data.orEmpty()
        val targetRec = currentRecords.firstOrNull { it.id == recordId }
        val isOwnMemorialEntry = targetRec?.category?.startsWith("DADA_MEMORIAL_", ignoreCase = true) == true &&
            targetRec.createdBy == currentUserId &&
            currentUserRole.value != UserRole.READ_ONLY_MEMBER
        val isHybridDeletableEntry = targetRec?.moduleType == "HERITAGE_STORY" ||
            targetRec?.moduleType == "PRIDE_VIP"
        if (!isOwnMemorialEntry && !isHybridDeletableEntry && rejectReadOnlyIfNeeded()) return

        // Persist local deletion immediately so UI updates at once and stays deleted across restarts
        syncService.markLocalCommunityRecordDeleted(recordId)
        val scope = currentScope()
        val targetPath = "${scope.rootPath()}/bulletins/$recordId"
        viewModelScope.launch {
            ecosystemRepository.deleteCommunityRecord(scope, recordId)
                .onSuccess {
                    syncService.clearWriteError()
                    syncService.triggerImmediateRestRefreshIfActive()
                }
                .onFailure { err ->
                    if (isHybridDeletableEntry) {
                        Log.w(
                            "BaglaFirestorePath",
                            "Record deleted locally; cloud delete fallback suppressed: ${formatFirestoreError(err)}"
                        )
                        syncService.clearWriteError()
                    } else {
                        handleWriteFailure(err, "Delete Bulletin", failingPath = targetPath)
                    }
                }
        }
    }

    // --- STRICT PRIVATE VAULTS (ALWAYS /users/{uid}/...) ---

    fun saveHealthRecord(record: HealthRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ecosystemRepository.saveHealthRecord(currentUserId, record)
                .onSuccess {
                    syncService.clearWriteError()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "ખાનગી હેલ્થ રેકોર્ડ સેવ થયો."
                    } else {
                        "Private health record saved."
                    }
                    onSuccess()
                }
                .onFailure { handleWriteFailure(it, "Save Health Record") }
        }
    }

    fun deleteHealthRecord(recordId: String) {
        viewModelScope.launch {
            ecosystemRepository.deleteHealthRecord(currentUserId, recordId)
                .onSuccess { syncService.clearWriteError() }
                .onFailure { handleWriteFailure(it, "Delete Health Record") }
        }
    }

    fun saveVyavaharEntry(entry: VyavaharEntry, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ecosystemRepository.saveVyavaharEntry(currentUserId, entry)
                .onSuccess {
                    syncService.clearWriteError()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "વ્યવહાર નોંધ સેવ થઈ."
                    } else {
                        "Vyavahar entry saved."
                    }
                    onSuccess()
                }
                .onFailure { handleWriteFailure(it, "Save Vyavahar") }
        }
    }

    fun deleteVyavaharEntry(entryId: String) {
        viewModelScope.launch {
            ecosystemRepository.deleteVyavaharEntry(currentUserId, entryId)
                .onSuccess { syncService.clearWriteError() }
                .onFailure { handleWriteFailure(it, "Delete Vyavahar") }
        }
    }

    fun saveSmartNote(
        note: SmartNote,
        onComplete: (Result<SmartNote>) -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = ecosystemRepository.saveSmartNote(currentUserId, note)
            res.onSuccess {
                syncService.clearWriteError()
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "સ્માર્ટ નોટ ક્લાઉડમાં સેવ થઈ."
                } else {
                    "Smart note saved to cloud."
                }
            }.onFailure { err ->
                handleWriteFailure(err, "Save Smart Note")
            }
            onComplete(res)
        }
    }

    fun deleteSmartNote(noteId: String) {
        viewModelScope.launch {
            ecosystemRepository.deleteSmartNote(currentUserId, noteId)
                .onSuccess { syncService.clearWriteError() }
                .onFailure { handleWriteFailure(it, "Delete Smart Note") }
        }
    }

    fun addGalleryPhoto(item: GalleryItem, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            familyRepository.addGalleryItem(currentScope(), item)
                .onSuccess {
                    syncService.clearWriteError()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "ફોટો ગેલેરીમાં ઉમેરાયો."
                    } else {
                        "Photo added to family gallery."
                    }
                    onSuccess()
                }
                .onFailure { handleWriteFailure(it, "Add Photo") }
        }
    }

    fun updateGalleryPhoto(item: GalleryItem) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            familyRepository.updateGalleryItem(currentScope(), item)
                .onSuccess { syncService.clearWriteError() }
                .onFailure { handleWriteFailure(it, "Update Photo") }
        }
    }

    fun deleteGalleryPhoto(itemId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            familyRepository.deleteGalleryItem(currentScope(), itemId)
                .onSuccess { syncService.clearWriteError() }
                .onFailure { handleWriteFailure(it, "Delete Photo") }
        }
    }

    fun createAppRelease(release: AppRelease, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            releaseRepository.createRelease(release)
                .onSuccess {
                    syncService.clearWriteError()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "APK રિલીઝ v${release.versionName} સેવ થઈ ગઈ."
                    } else {
                        "APK release v${release.versionName} created."
                    }
                    onSuccess()
                }
                .onFailure { handleWriteFailure(it, "Create Release") }
        }
    }

    fun updateReleaseStatus(
        releaseId: String,
        newStatus: String,
        latestRelease: Boolean,
        minimumSupportedVersionCode: Long
    ) {
        viewModelScope.launch {
            releaseRepository.updateReleaseStatus(
                releaseId = releaseId,
                newStatus = newStatus,
                latestRelease = latestRelease,
                minimumSupportedVersionCode = minimumSupportedVersionCode
            ).onSuccess {
                syncService.clearWriteError()
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "રિલીઝ સ્ટેટસ $newStatus અપડેટ થયું."
                } else {
                    "Release updated to $newStatus."
                }
            }.onFailure { handleWriteFailure(it, "Update Release") }
        }
    }

    fun deleteRelease(releaseId: String) {
        viewModelScope.launch {
            releaseRepository.deleteRelease(releaseId)
                .onSuccess { syncService.clearWriteError() }
                .onFailure { handleWriteFailure(it, "Delete Release") }
        }
    }

    fun recordBuildLog(build: AppBuild, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            releaseRepository.recordBuildEntry(build)
                .onSuccess {
                    syncService.clearWriteError()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "બિલ્ડ લોગ રેકોર્ડ થઈ ગયો."
                    } else {
                        "Build log entry saved."
                    }
                    onSuccess()
                }
                .onFailure { handleWriteFailure(it, "Record Build") }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

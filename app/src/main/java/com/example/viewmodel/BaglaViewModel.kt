package com.example.viewmodel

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
import com.example.data.GalleryItem
import com.example.data.HealthRecord
import com.example.data.LocalEcosystemStore
import com.example.data.LocalFamilyStore
import com.example.data.ReleaseRepository
import com.example.data.SyncDiagnosticsState
import com.example.data.UiState
import com.example.data.UpdateCheckResult
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VyavaharEntry
import com.example.domain.FamilyLineageEngine
import com.example.sync.GlobalBaglaSyncService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    val currentUserRole: StateFlow<UserRole> = syncService.currentUserRole
    val syncDiagnostics: StateFlow<SyncDiagnosticsState> = syncService.syncDiagnostics
    val activeScope: StateFlow<FamilyDataScope> = syncService.activeScope
    val activeFamilySpace: StateFlow<FamilySpace?> = syncService.activeFamilySpace
    val familyAccessMembers: StateFlow<List<FamilyAccessMember>> = syncService.familyAccessMembers

    private val _language = MutableStateFlow(AppLanguage.GUJARATI)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _updateDismissed = MutableStateFlow(false)
    val updateDismissed: StateFlow<Boolean> = _updateDismissed.asStateFlow()

    private val _isMigrationRunning = MutableStateFlow(false)
    val isMigrationRunning: StateFlow<Boolean> = _isMigrationRunning.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> = syncService.userProfileState
    val membersState: StateFlow<UiState<List<FamilyMember>>> = syncService.membersState
    val familyProfilesState: StateFlow<UiState<List<FamilyProfile>>> = syncService.familyProfilesState
    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> = syncService.activityLogsState
    val eventsState: StateFlow<UiState<List<FamilyEvent>>> = syncService.eventsState
    val galleryState: StateFlow<UiState<List<GalleryItem>>> = syncService.galleryState
    val businessesState: StateFlow<UiState<List<FamilyBusiness>>> = syncService.businessesState
    val communityRecordsState: StateFlow<UiState<List<CommunityRecord>>> = syncService.communityRecordsState
    val healthRecordsState: StateFlow<UiState<List<HealthRecord>>> = syncService.healthRecordsState
    val vyavaharEntriesState: StateFlow<UiState<List<VyavaharEntry>>> = syncService.vyavaharEntriesState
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
            familyRepository.ensureUserProfile(currentUserId, currentUserName, currentUserEmail)
        }
        viewModelScope.launch {
            userProfileState.collect { state ->
                val pref = (state as? UiState.Success)?.data?.preferredLanguage
                if (pref != null) {
                    _language.value = AppLanguage.fromCode(pref)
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

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.GUJARATI) AppLanguage.ENGLISH else AppLanguage.GUJARATI
        _language.value = next
        viewModelScope.launch {
            familyRepository.updatePreferredLanguage(currentUserId, next)
        }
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

    // --- SHARED FAMILY SPACE & SAFE MIGRATION ---

    fun createSharedFamilySpace(
        familyName: String,
        gujaratiFamilyName: String,
        village: String,
        onSuccess: (FamilySpace) -> Unit = {}
    ) {
        viewModelScope.launch {
            familySpaceRepository.createSharedFamilySpace(
                familyName = familyName,
                gujaratiFamilyName = gujaratiFamilyName,
                village = village,
                creatorDisplayName = currentUserName,
                creatorEmail = currentUserEmail
            ).onSuccess { space ->
                syncService.refreshMigrationFlags()
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "શેર્ડ પરિવાર સ્પેસ તૈયાર થયો! ઇન્વાઇટ કોડ: ${space.joinCode}"
                } else {
                    "Shared family space created! Invite code: ${space.joinCode}"
                }
                onSuccess(space)
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to create shared family space"
            }
        }
    }

    fun joinFamilyByCode(rawCode: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            familySpaceRepository.joinFamilyByCode(
                rawCode = rawCode,
                displayName = currentUserName,
                email = currentUserEmail
            ).onSuccess { invite ->
                syncService.refreshMigrationFlags()
                val title = if (_language.value == AppLanguage.GUJARATI) {
                    invite.gujaratiFamilyName.ifBlank { invite.familyName }
                } else {
                    invite.familyName.ifBlank { invite.gujaratiFamilyName }
                }
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "તમે \"$title\" શેર્ડ પરિવારમાં લાઇવ જોડાઈ ગયા છો!"
                } else {
                    "Joined shared family \"$title\" with live real-time sync!"
                }
                onSuccess()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to join family space"
            }
        }
    }

    fun switchToPersonalCloud() {
        viewModelScope.launch {
            familySpaceRepository.switchToPersonalCloud()
                .onSuccess {
                    syncService.refreshMigrationFlags()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "તમે હવે તમારા પર્સનલ ક્લાઉડ સ્પેસ પર સ્વિચ થઈ ગયા છો."
                    } else {
                        "Switched to your personal cloud space."
                    }
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to switch space"
                }
        }
    }

    fun updateFamilyAccessRole(targetUid: String, newRole: UserRole, newStatus: String) {
        val familyId = (currentScope() as? FamilyDataScope.SharedFamily)?.familyId ?: return
        viewModelScope.launch {
            familySpaceRepository.updateMemberAccessRole(
                familyId = familyId,
                targetUid = targetUid,
                newRole = newRole.name,
                newStatus = newStatus
            ).onSuccess {
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "સભ્યની ભૂમિકા (${newRole.label(_language.value)}) અપડેટ થઈ."
                } else {
                    "Member role updated to ${newRole.label(_language.value)}."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to update role"
            }
        }
    }

    fun migratePersonalCloudToSharedFamily() {
        val familyId = (currentScope() as? FamilyDataScope.SharedFamily)?.familyId ?: return
        if (_isMigrationRunning.value) return
        viewModelScope.launch {
            _isMigrationRunning.value = true
            familySpaceRepository.migratePersonalCloudToSharedFamily(currentUserId, familyId)
                .onSuccess { summary ->
                    syncService.refreshMigrationFlags()
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "સુરક્ષિત માઇગ્રેશન પૂર્ણ: કુલ ${summary.totalCopied} રેકોર્ડ શેર્ડ પરિવારમાં કોપી થયા (ખાનગી હેલ્થ/વ્યવહાર ડેટા સુરક્ષિત રીતે ખાનગી જ રહ્યો)."
                    } else {
                        "Safe migration complete: ${summary.totalCopied} records copied to shared family (private health/vyavahar stayed strictly personal)."
                    }
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Migration failed"
                }
            _isMigrationRunning.value = false
        }
    }

    fun migrateLocalDeviceToCloud() {
        if (_isMigrationRunning.value) return
        viewModelScope.launch {
            _isMigrationRunning.value = true
            familySpaceRepository.migrateLocalDeviceToCloud(
                userId = currentUserId,
                targetScope = currentScope(),
                localFamilyStore = localFamilyStore,
                localEcosystemStore = localEcosystemStore
            ).onSuccess { summary ->
                syncService.refreshMigrationFlags()
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "ફોનનો લોકલ ડેટા ક્લાઉડમાં સુરક્ષિત રીતે સિંક થયો (${summary.totalCopied} રેકોર્ડ)."
                } else {
                    "Local device data synced safely to cloud (${summary.totalCopied} records)."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Local sync failed"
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

    fun saveMember(member: FamilyMember, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            val currentList = (membersState.value as? UiState.Success)?.data.orEmpty()
            val (autoGen, autoBranch) = FamilyLineageEngine.previewForCandidate(member, currentList)
            val normalizedMember = member.copy(
                generation = autoGen,
                branchName = autoBranch
            )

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

            val result = familyRepository.saveMemberWithLineageBatch(
                scope = scope,
                member = normalizedMember,
                lineageUpdates = lineageUpdates,
                canModifyPrivilegedFields = isAdmin.value || !scope.isSharedFamily,
                activityAction = if (member.id.isBlank()) "MEMBER_ADDED" else "MEMBER_UPDATED",
                activitySummary = "${normalizedMember.displayName(_language.value)} (${normalizedMember.branchName}, પેઢી ${normalizedMember.generation})",
                actorName = currentUserName,
                actorRole = currentUserRole.value.name
            )
            result.onSuccess {
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "સભ્યની માહિતી લાઇવ સેવ થઈ (શાખા: ${normalizedMember.branchName}, પેઢી: ${normalizedMember.generation})."
                } else {
                    "Family member synced live (${normalizedMember.branchName}, Gen ${normalizedMember.generation})."
                }
                onSuccess()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save member"
            }
        }
    }

    fun approveMember(memberId: String, status: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            familyRepository.updateMemberApproval(scope, memberId, status)
                .onSuccess {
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
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteMember(memberId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            familyRepository.deleteFamilyMember(scope, memberId)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        scope = scope,
                        action = "MEMBER_DELETED",
                        summary = "Removed member record $memberId",
                        actorName = currentUserName,
                        actorRole = currentUserRole.value.name
                    )
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun saveFamilyProfile(profile: FamilyProfile, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            familyRepository.saveFamilyProfile(scope, profile)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        scope = scope,
                        action = if (profile.id.isBlank()) "FAMILY_PROFILE_CREATED" else "FAMILY_PROFILE_UPDATED",
                        summary = profile.displayTitle(_language.value),
                        actorName = currentUserName,
                        actorRole = currentUserRole.value.name
                    )
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "પરિવાર પ્રોફાઇલ સુરક્ષિત રીતે સેવ થઈ."
                    } else {
                        "Family profile saved successfully."
                    }
                    onSuccess()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save family profile" }
        }
    }

    fun deleteFamilyProfile(profileId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            familyRepository.deleteFamilyProfile(currentScope(), profileId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete family profile" }
        }
    }

    fun saveEvent(event: FamilyEvent, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            familyRepository.saveFamilyEvent(scope, event)
                .onSuccess {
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
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save event" }
        }
    }

    fun deleteEvent(eventId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            familyRepository.deleteFamilyEvent(currentScope(), eventId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete event" }
        }
    }

    fun updateEventRsvp(event: FamilyEvent, choice: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            ecosystemRepository.updateEventRsvpAtomic(currentScope(), event.id, choice)
                .onSuccess {
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "હાજરી (RSVP) લાઇવ અપડેટ થઈ ગઈ."
                    } else {
                        "RSVP synced live."
                    }
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "RSVP failed" }
        }
    }

    fun saveBusiness(business: FamilyBusiness, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            ecosystemRepository.saveBusiness(scope, business)
                .onSuccess {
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
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save business" }
        }
    }

    fun recommendBusiness(business: FamilyBusiness) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            ecosystemRepository.recommendBusinessAtomic(currentScope(), business.id)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Recommendation failed" }
        }
    }

    fun deleteBusiness(businessId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            ecosystemRepository.deleteBusiness(currentScope(), businessId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete business" }
        }
    }

    fun saveCommunityRecord(record: CommunityRecord, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            val scope = currentScope()
            ecosystemRepository.saveCommunityRecord(scope, record)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        scope = scope,
                        action = "ECO_${record.moduleType}",
                        summary = record.displayTitle(_language.value),
                        actorName = currentUserName,
                        actorRole = currentUserRole.value.name
                    )
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "માહિતી સુરક્ષિત રીતે સેવ થઈ."
                    } else {
                        "Record saved successfully."
                    }
                    onSuccess()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save record" }
        }
    }

    fun deleteCommunityRecord(recordId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            ecosystemRepository.deleteCommunityRecord(currentScope(), recordId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete record" }
        }
    }

    // --- STRICT PRIVATE VAULTS (ALWAYS /users/{uid}/...) ---

    fun saveHealthRecord(record: HealthRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ecosystemRepository.saveHealthRecord(currentUserId, record)
                .onSuccess {
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "ખાનગી હેલ્થ રેકોર્ડ સેવ થયો."
                    } else {
                        "Private health record saved."
                    }
                    onSuccess()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save health record" }
        }
    }

    fun deleteHealthRecord(recordId: String) {
        viewModelScope.launch {
            ecosystemRepository.deleteHealthRecord(currentUserId, recordId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete health record" }
        }
    }

    fun saveVyavaharEntry(entry: VyavaharEntry, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ecosystemRepository.saveVyavaharEntry(currentUserId, entry)
                .onSuccess {
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "વ્યવહાર નોંધ સેવ થઈ."
                    } else {
                        "Vyavahar entry saved."
                    }
                    onSuccess()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save vyavahar entry" }
        }
    }

    fun deleteVyavaharEntry(entryId: String) {
        viewModelScope.launch {
            ecosystemRepository.deleteVyavaharEntry(currentUserId, entryId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete vyavahar entry" }
        }
    }

    fun addGalleryPhoto(item: GalleryItem, onSuccess: () -> Unit = {}) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            familyRepository.addGalleryItem(currentScope(), item)
                .onSuccess {
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "ફોટો ગેલેરીમાં ઉમેરાયો."
                    } else {
                        "Photo added to family gallery."
                    }
                    onSuccess()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add photo" }
        }
    }

    fun deleteGalleryPhoto(itemId: String) {
        if (rejectReadOnlyIfNeeded()) return
        viewModelScope.launch {
            familyRepository.deleteGalleryItem(currentScope(), itemId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete photo" }
        }
    }

    fun createAppRelease(release: AppRelease, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            releaseRepository.createRelease(release)
                .onSuccess {
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "APK રિલીઝ v${release.versionName} સેવ થઈ ગઈ."
                    } else {
                        "APK release v${release.versionName} created."
                    }
                    onSuccess()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create release" }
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
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "રિલીઝ સ્ટેટસ $newStatus અપડેટ થયું."
                } else {
                    "Release updated to $newStatus."
                }
            }.onFailure { _statusBanner.value = it.localizedMessage ?: "Release update failed" }
        }
    }

    fun deleteRelease(releaseId: String) {
        viewModelScope.launch {
            releaseRepository.deleteRelease(releaseId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete release" }
        }
    }

    fun recordBuildLog(build: AppBuild, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            releaseRepository.recordBuildEntry(build)
                .onSuccess {
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "બિલ્ડ લોગ રેકોર્ડ થઈ ગયો."
                    } else {
                        "Build log entry saved."
                    }
                    onSuccess()
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to record build" }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

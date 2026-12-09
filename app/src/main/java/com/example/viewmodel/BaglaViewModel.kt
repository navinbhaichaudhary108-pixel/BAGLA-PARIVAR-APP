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
import com.example.data.EcosystemRepository
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.FamilyRepository
import com.example.data.GalleryItem
import com.example.data.HealthRecord
import com.example.data.ReleaseRepository
import com.example.data.UiState
import com.example.data.UpdateCheckResult
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.VyavaharEntry
import com.example.domain.FamilyLineageEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class BaglaViewModel(
    private val familyRepository: FamilyRepository,
    private val releaseRepository: ReleaseRepository,
    private val ecosystemRepository: EcosystemRepository,
    val currentUserId: String,
    val currentUserName: String,
    val currentUserEmail: String?
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, fallbackError, rootError)
                emit(UiState.Error(rootError.message ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _isAdmin = MutableStateFlow(releaseRepository.isBootstrappedAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val currentUserRole: StateFlow<UserRole> = isAdmin.map { admin ->
        when {
            releaseRepository.isBootstrappedAdmin() -> UserRole.SUPER_ADMIN
            admin -> UserRole.ADMIN
            else -> UserRole.FAMILY_MEMBER
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        if (releaseRepository.isBootstrappedAdmin()) UserRole.SUPER_ADMIN else UserRole.FAMILY_MEMBER
    )

    private val _language = MutableStateFlow(AppLanguage.GUJARATI)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _updateDismissed = MutableStateFlow(false)
    val updateDismissed: StateFlow<Boolean> = _updateDismissed.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        familyRepository.observeUserProfile(currentUserId)
            .toUiState(TAG, "Failed to load user profile")

    // Always apply automatic lineage calculation (Branch & Generation) dynamically from relationships!
    val membersState: StateFlow<UiState<List<FamilyMember>>> =
        familyRepository.observeFamilyMembers(currentUserId)
            .map { raw -> FamilyLineageEngine.recalculateAll(raw) }
            .toUiState(TAG, "Failed to load family members")

    val familyProfilesState: StateFlow<UiState<List<FamilyProfile>>> =
        familyRepository.observeFamilyProfiles(currentUserId)
            .toUiState(TAG, "Failed to load family profiles")

    val activityLogsState: StateFlow<UiState<List<ActivityLog>>> =
        familyRepository.observeActivityLogs(currentUserId)
            .toUiState(TAG, "Failed to load activity logs")

    val eventsState: StateFlow<UiState<List<FamilyEvent>>> =
        familyRepository.observeFamilyEvents(currentUserId)
            .toUiState(TAG, "Failed to load family events")

    val galleryState: StateFlow<UiState<List<GalleryItem>>> =
        familyRepository.observeGalleryItems(currentUserId)
            .toUiState(TAG, "Failed to load family gallery")

    val businessesState: StateFlow<UiState<List<FamilyBusiness>>> =
        ecosystemRepository.observeBusinesses(currentUserId)
            .toUiState(TAG, "Failed to load businesses")

    val communityRecordsState: StateFlow<UiState<List<CommunityRecord>>> =
        ecosystemRepository.observeCommunityRecords(currentUserId)
            .toUiState(TAG, "Failed to load community records")

    val healthRecordsState: StateFlow<UiState<List<HealthRecord>>> =
        ecosystemRepository.observeHealthRecords(currentUserId)
            .toUiState(TAG, "Failed to load health vault")

    val vyavaharEntriesState: StateFlow<UiState<List<VyavaharEntry>>> =
        ecosystemRepository.observeVyavaharEntries(currentUserId)
            .toUiState(TAG, "Failed to load vyavahar diary")

    val publishedReleasesState: StateFlow<UiState<List<AppRelease>>> =
        releaseRepository.observePublishedReleases(currentUserId)
            .toUiState(TAG, "Failed to load published APK releases")

    val adminReleasesState: StateFlow<UiState<List<AppRelease>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) releaseRepository.observeAdminReleases(currentUserId) else flowOf(emptyList())
        }.toUiState(TAG, "Failed to load admin releases")

    val adminBuildsState: StateFlow<UiState<List<AppBuild>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) releaseRepository.observeAdminBuilds(currentUserId) else flowOf(emptyList())
        }.toUiState(TAG, "Failed to load build history")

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
            _isAdmin.value = releaseRepository.checkIsAdmin(currentUserId)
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

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.GUJARATI) AppLanguage.ENGLISH else AppLanguage.GUJARATI
        _language.value = next
        viewModelScope.launch {
            familyRepository.updatePreferredLanguage(currentUserId, next)
        }
    }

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

    fun saveMember(member: FamilyMember, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val currentList = (membersState.value as? UiState.Success)?.data.orEmpty()
            val (autoGen, autoBranch) = FamilyLineageEngine.previewForCandidate(member, currentList)
            val normalizedMember = member.copy(
                generation = autoGen,
                branchName = autoBranch
            )
            val result = familyRepository.saveFamilyMember(currentUserId, normalizedMember)
            result.onSuccess { savedId ->
                // Propagate automatic lineage recalculation to any affected relatives in Firestore
                val updatedWithSaved = currentList.filterNot { it.id == savedId } + normalizedMember.copy(id = savedId)
                val recalculated = FamilyLineageEngine.recalculateAll(updatedWithSaved)
                val oldById = currentList.associateBy { it.id }
                recalculated.forEach { m ->
                    val old = oldById[m.id]
                    if (old != null && m.id != savedId &&
                        (old.generation != m.generation || old.branchName != m.branchName)
                    ) {
                        familyRepository.updateMemberLineage(currentUserId, m.id, m.branchName, m.generation)
                    }
                }
                familyRepository.recordActivityLog(
                    userId = currentUserId,
                    action = if (member.id.isBlank()) "MEMBER_ADDED" else "MEMBER_UPDATED",
                    summary = "${normalizedMember.displayName(_language.value)} (${normalizedMember.branchName}, પેઢી ${normalizedMember.generation})",
                    actorName = currentUserName,
                    actorRole = currentUserRole.value.name
                )
                _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                    "સભ્યની માહિતી સેવ થઈ (શાખા: ${normalizedMember.branchName}, પેઢી: ${normalizedMember.generation})."
                } else {
                    "Family member saved (${normalizedMember.branchName}, Gen ${normalizedMember.generation})."
                }
                onSuccess()
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to save member"
            }
        }
    }

    fun approveMember(memberId: String, status: String) {
        viewModelScope.launch {
            familyRepository.updateMemberApproval(currentUserId, memberId, status)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        userId = currentUserId,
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
        viewModelScope.launch {
            familyRepository.deleteFamilyMember(currentUserId, memberId)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        userId = currentUserId,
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
        viewModelScope.launch {
            familyRepository.saveFamilyProfile(currentUserId, profile)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        userId = currentUserId,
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
        viewModelScope.launch {
            familyRepository.deleteFamilyProfile(currentUserId, profileId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete family profile" }
        }
    }

    fun saveEvent(event: FamilyEvent, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            familyRepository.saveFamilyEvent(currentUserId, event)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        userId = currentUserId,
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
        viewModelScope.launch {
            familyRepository.deleteFamilyEvent(currentUserId, eventId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete event" }
        }
    }

    fun updateEventRsvp(event: FamilyEvent, choice: String) {
        viewModelScope.launch {
            ecosystemRepository.updateEventRsvp(currentUserId, event, choice)
                .onSuccess {
                    _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
                        "હાજરી (RSVP) અપડેટ થઈ ગઈ."
                    } else {
                        "RSVP updated successfully."
                    }
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "RSVP failed" }
        }
    }

    fun saveBusiness(business: FamilyBusiness, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ecosystemRepository.saveBusiness(currentUserId, business)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        userId = currentUserId,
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
        saveBusiness(business.copy(recommendations = business.recommendations + 1L))
    }

    fun deleteBusiness(businessId: String) {
        viewModelScope.launch {
            ecosystemRepository.deleteBusiness(currentUserId, businessId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete business" }
        }
    }

    fun saveCommunityRecord(record: CommunityRecord, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            ecosystemRepository.saveCommunityRecord(currentUserId, record)
                .onSuccess {
                    familyRepository.recordActivityLog(
                        userId = currentUserId,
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
        viewModelScope.launch {
            ecosystemRepository.deleteCommunityRecord(currentUserId, recordId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete record" }
        }
    }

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
        viewModelScope.launch {
            familyRepository.addGalleryItem(currentUserId, item)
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
        viewModelScope.launch {
            familyRepository.deleteGalleryItem(currentUserId, itemId)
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
        const val TAG = "BaglaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

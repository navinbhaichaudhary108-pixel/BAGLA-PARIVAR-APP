package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ActivityLog
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.GalleryItem
import com.example.data.HealthRecord
import com.example.data.LocalEcosystemStore
import com.example.data.LocalFamilyStore
import com.example.data.SmartNote
import com.example.data.UpdateCheckResult
import com.example.data.VyavaharEntry
import com.example.domain.BaglaIdRegistryEngine
import com.example.domain.BaglaIdSystem
import com.example.domain.FamilyLineageEngine
import com.example.domain.IdGenerationHistoryEntry
import com.example.domain.MemberIdGenerator
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/**
 * ViewModel for offline / no-Gmail Local Device Mode.
 * Stores all data exclusively on-device via LocalFamilyStore with zero Firestore access,
 * and applies the same automatic lineage calculation as Cloud Mode.
 */
class LocalBaglaViewModel(
    private val store: LocalFamilyStore,
    private val ecosystemStore: LocalEcosystemStore
) : ViewModel() {

    private val _language = MutableStateFlow(store.loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val idRegistryEngine = BaglaIdRegistryEngine().apply {
        importStateJson(store.loadIdRegistryStateJson())
    }

    private val _familyProfiles = MutableStateFlow(
        run {
            val loaded = store.loadFamilyProfiles()
            idRegistryEngine.seedFromExisting(loaded, emptyList())
            val (migrated, changed) = MemberIdGenerator.migrateMissingFamilyCodes(loaded)
            if (changed.isNotEmpty()) {
                store.saveFamilyProfiles(migrated)
                idRegistryEngine.seedFromExisting(migrated, emptyList())
            }
            migrated
        }
    )
    val familyProfiles: StateFlow<List<FamilyProfile>> = _familyProfiles.asStateFlow()

    private val _members = MutableStateFlow(
        run {
            val lineageReady = FamilyLineageEngine.recalculateAll(store.loadMembers())
            idRegistryEngine.seedFromExisting(_familyProfiles.value, lineageReady)
            val (migrated, changed) = MemberIdGenerator.migrateMissingMemberCodes(lineageReady)
            if (changed.isNotEmpty()) {
                store.saveMembers(migrated)
                idRegistryEngine.seedFromExisting(_familyProfiles.value, migrated)
            }
            migrated
        }
    )
    val members: StateFlow<List<FamilyMember>> = _members.asStateFlow()

    private val _idGenerationHistory = MutableStateFlow(idRegistryEngine.getHistory())
    val idGenerationHistory: StateFlow<List<IdGenerationHistoryEntry>> = _idGenerationHistory.asStateFlow()

    private val _currentYearMemberCounter = MutableStateFlow(
        idRegistryEngine.getYearlyMemberCounter(BaglaIdSystem.currentYear())
    )
    val currentYearMemberCounter: StateFlow<Int> = _currentYearMemberCounter.asStateFlow()

    private fun persistIdRegistryState() {
        store.saveIdRegistryStateJson(idRegistryEngine.exportStateJson())
        _currentYearMemberCounter.value = idRegistryEngine.getYearlyMemberCounter(BaglaIdSystem.currentYear())
        _idGenerationHistory.value = idRegistryEngine.getHistory()
    }

    fun resetMemberIdCounter(onComplete: (Boolean, String) -> Unit = { _, _ -> }) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val year = BaglaIdSystem.currentYear()
        idRegistryEngine.resetMemberCounter(year = year)
        persistIdRegistryState()
        logLocalActivity(
            action = "MEMBER_ID_COUNTER_RESET",
            summary = "Local Member ID counter for $year reset to 0000 (Next: 0001)"
        )
        val msg = if (isGu) {
            "✅ Member ID નંબરિંગ રીસેટ થઈ ગયું! હવે નવો સભ્ય 0001 થી શરૂ થશે."
        } else {
            "✅ Member ID counter reset! The next new member will start from 0001."
        }
        _statusBanner.value = msg
        onComplete(true, msg)
    }

    private val _activityLogs = MutableStateFlow(store.loadActivityLogs())
    val activityLogs: StateFlow<List<ActivityLog>> = _activityLogs.asStateFlow()

    private val _events = MutableStateFlow(store.loadEvents())
    val events: StateFlow<List<FamilyEvent>> = _events.asStateFlow()

    private val _gallery = MutableStateFlow(store.loadGallery())
    val gallery: StateFlow<List<GalleryItem>> = _gallery.asStateFlow()

    private val _businesses = MutableStateFlow(ecosystemStore.loadBusinesses())
    val businesses: StateFlow<List<FamilyBusiness>> = _businesses.asStateFlow()

    private val _likedBusinessIds = MutableStateFlow(ecosystemStore.loadLikedBusinessIds("local_device"))
    val likedBusinessIds: StateFlow<Set<String>> = _likedBusinessIds.asStateFlow()

    private val _communityRecords = MutableStateFlow(ecosystemStore.loadCommunityRecords())
    val communityRecords: StateFlow<List<CommunityRecord>> = _communityRecords.asStateFlow()

    private val _healthRecords = MutableStateFlow(ecosystemStore.loadHealthRecords())
    val healthRecords: StateFlow<List<HealthRecord>> = _healthRecords.asStateFlow()

    private val _vyavaharEntries = MutableStateFlow(ecosystemStore.loadVyavaharEntries())
    val vyavaharEntries: StateFlow<List<VyavaharEntry>> = _vyavaharEntries.asStateFlow()

    private val _smartNotes = MutableStateFlow(ecosystemStore.loadSmartNotes())
    val smartNotes: StateFlow<List<SmartNote>> = _smartNotes.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    val allBranches: StateFlow<List<String>> = _members
        .map { list ->
            list.map { it.branchName.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val updateCheckResult: UpdateCheckResult = UpdateCheckResult(
        installedVersionName = BuildConfig.VERSION_NAME,
        installedVersionCode = BuildConfig.VERSION_CODE.toLong(),
        latestRelease = null,
        updateAvailable = false,
        mandatoryUpdate = false
    )

    private fun logLocalActivity(action: String, summary: String) {
        val log = ActivityLog(
            id = "local_log_${UUID.randomUUID().toString().take(8)}",
            action = action,
            summary = summary,
            actorName = "લોકલ વપરાશકર્તા",
            actorRole = "FAMILY_MEMBER"
        )
        val updated = (listOf(log) + _activityLogs.value).take(50)
        _activityLogs.value = updated
        store.saveActivityLogs(updated)
    }

    fun setLanguage(next: AppLanguage) {
        if (_language.value != next) {
            _language.value = next
        }
        store.saveLanguage(next)
    }

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.GUJARATI) AppLanguage.ENGLISH else AppLanguage.GUJARATI
        setLanguage(next)
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun saveMember(member: FamilyMember, onComplete: () -> Unit) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val confirmedInitials = BaglaIdSystem.consumePendingConfirmedInitials()
        val safeName = member.fullName.trim().ifBlank { member.gujaratiName.trim() }
        if (safeName.isBlank()) {
            _statusBanner.value = if (isGu) "કૃપા કરીને સભ્યનું નામ દાખલ કરો." else "Please enter the member's name."
            return
        }
        val safeId = member.id.ifBlank { "local_m_${UUID.randomUUID().toString().take(8)}" }
        val existingRecord = _members.value.firstOrNull { it.id == safeId }
        val resolvedFamilyCode = when {
            BaglaIdSystem.isValidFamilyId(member.familyCode) -> member.familyCode.trim()
            existingRecord != null && BaglaIdSystem.isValidFamilyId(existingRecord.familyCode) -> existingRecord.familyCode.trim()
            _familyProfiles.value.isNotEmpty() -> BaglaIdSystem.resolveFamilyCodeForMember(member, _familyProfiles.value)
            else -> ""
        }
        val baseCandidate = member.copy(id = safeId, fullName = safeName, familyCode = resolvedFamilyCode)
        val permanentCode = if (existingRecord != null && BaglaIdSystem.isValidMemberId(existingRecord.memberCode)) {
            BaglaIdSystem.normalizeMemberId(existingRecord.memberCode)
        } else {
            val reqId = BaglaIdSystem.consumePendingSubmissionRequestId().orEmpty()
            idRegistryEngine.allocateMemberId(
                member = baseCandidate,
                allMembers = _members.value,
                registrationYear = BaglaIdSystem.currentYear(),
                confirmedInitials = confirmedInitials,
                requestId = reqId,
                actorName = "લોકલ વપરાશકર્તા"
            ).also { persistIdRegistryState() }
        }
        val candidate = if (existingRecord != null) {
            idRegistryEngine.preserveMemberIdOnUpdate(existingRecord, baseCandidate.copy(memberCode = permanentCode))
        } else {
            baseCandidate.copy(memberCode = permanentCode)
        }
        val combined = _members.value.filterNot { it.id == safeId } + candidate
        val recalculated = FamilyLineageEngine.recalculateAll(combined)
        val saved = recalculated.firstOrNull { it.id == safeId } ?: candidate

        _members.value = recalculated
        store.saveMembers(recalculated)
        logLocalActivity(
            action = if (member.id.isBlank()) "MEMBER_ADDED" else "MEMBER_UPDATED",
            summary = "${saved.displayName(_language.value)} [${saved.memberCode}] (${saved.branchName}, પેઢી ${saved.generation})"
        )
        _statusBanner.value = if (isGu) {
            "સભ્ય સાચવાયા • Member ID: ${saved.memberCode}"
        } else {
            "Member saved locally • Member ID: ${saved.memberCode}"
        }
        onComplete()
    }

    fun bulkUpdateMembersField(
        memberIds: List<String>,
        fieldKey: String,
        newValue: String,
        onComplete: (Result<Int>) -> Unit = {}
    ) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val targetSet = memberIds.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val safeVal = newValue.trim().take(if (fieldKey == "currentLocation") 140 else 80)
        if (targetSet.isEmpty() || safeVal.isBlank()) {
            onComplete(Result.success(0))
            return
        }
        var updatedCount = 0
        val updatedList = _members.value.map { m ->
            if (m.id !in targetSet) return@map m
            val next = when (fieldKey) {
                "village" -> m.copy(village = safeVal)
                "city" -> m.copy(city = safeVal)
                "taluka" -> m.copy(taluka = safeVal)
                "district" -> m.copy(district = safeVal)
                "state" -> m.copy(state = safeVal)
                "country" -> m.copy(country = safeVal)
                "branchName" -> m.copy(branchName = safeVal)
                "currentLocation" -> m.copy(currentLocation = safeVal)
                else -> return@map m
            }
            updatedCount++
            next
        }
        if (updatedCount > 0) {
            _members.value = updatedList
            store.saveMembers(updatedList)
            logLocalActivity(
                action = "MEMBERS_BULK_UPDATED",
                summary = "Updated $fieldKey = '$safeVal' for $updatedCount members"
            )
            _statusBanner.value = if (isGu) {
                "✅ $updatedCount સભ્યોમાં '$safeVal' સફળતાપૂર્વક અપડેટ થઈ ગયું."
            } else {
                "✅ Updated '$safeVal' across $updatedCount member(s) locally."
            }
        }
        onComplete(Result.success(updatedCount))
    }

    fun deleteMember(memberId: String) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val deletedCode = _members.value.firstOrNull { it.id == memberId }?.memberCode?.trim().orEmpty()
        if (BaglaIdSystem.isValidMemberId(deletedCode)) {
            idRegistryEngine.markMemberDeleted(deletedCode)
            persistIdRegistryState()
        }
        val updated = FamilyLineageEngine.recalculateAll(_members.value.filterNot { it.id == memberId })
        _members.value = updated
        store.saveMembers(updated)
        logLocalActivity("MEMBER_DELETED", "Removed member $memberId ${if (deletedCode.isNotBlank()) "($deletedCode reserved)" else ""}".trim())
        _statusBanner.value = if (isGu) "સભ્ય દૂર કરાયો છે." else "Member removed."
    }

    fun saveFamilyProfile(profile: FamilyProfile, onComplete: () -> Unit) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val safeName = profile.familyName.trim().ifBlank { profile.gujaratiFamilyName.trim() }
        if (safeName.isBlank()) {
            _statusBanner.value = if (isGu) "કૃપા કરીને પરિવારનું નામ દાખલ કરો." else "Please enter the family name."
            return
        }
        val safeId = profile.id.ifBlank { "local_fp_${UUID.randomUUID().toString().take(8)}" }
        val existingProfile = _familyProfiles.value.firstOrNull { it.id == safeId }
        val permanentFamilyCode = when {
            existingProfile != null && BaglaIdSystem.isValidFamilyId(existingProfile.familyCode) -> existingProfile.familyCode.trim()
            BaglaIdSystem.isValidFamilyId(profile.familyCode) -> profile.familyCode.trim()
            else -> idRegistryEngine.allocateFamilyId(
                familyDocId = safeId,
                familyName = safeName,
                existingFamilyCode = profile.familyCode,
                requestId = BaglaIdSystem.consumePendingSubmissionRequestId().orEmpty(),
                actorName = "લોકલ વપરાશકર્તા"
            ).also { persistIdRegistryState() }
        }
        val baseProfile = profile.copy(
            id = safeId,
            familyName = safeName,
            familyCode = permanentFamilyCode
        )
        val computedSubCode = com.example.domain.FamilyHierarchyHelper.computeSubFamilyCode(
            profile = baseProfile,
            allProfiles = _familyProfiles.value
        )
        val safeProfile = baseProfile.copy(subFamilyCode = computedSubCode)
        val updated = (_familyProfiles.value.filterNot { it.id == safeProfile.id } + safeProfile)
            .sortedBy { it.familyName.lowercase() }
        _familyProfiles.value = updated
        store.saveFamilyProfiles(updated)
        logLocalActivity("FAMILY_PROFILE_SAVED", "${safeProfile.displayTitle(_language.value)} [${safeProfile.familyCode}]")
        _statusBanner.value = if (isGu) "પરિવાર પ્રોફાઇલ સાચવાઈ • Family ID: ${safeProfile.familyCode}" else "Family profile saved • Family ID: ${safeProfile.familyCode}"
        onComplete()
    }

    fun linkUnlinkedBranchToAncestor(
        profile: FamilyProfile,
        ancestor: FamilyMember,
        targetMainBranchName: String,
        branchRootMemberId: String?,
        onComplete: () -> Unit = {}
    ) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val resolvedBranchName = targetMainBranchName.trim().ifBlank { ancestor.branchName.trim() }
        val updatedBase = profile.copy(
            linkStatus = FamilyProfile.LINK_STATUS_LINKED,
            parentAncestorMemberId = ancestor.id,
            parentAncestorName = ancestor.respectfulDisplayName(AppLanguage.GUJARATI),
            mainBranchName = resolvedBranchName
        )
        val linkedProfile = updatedBase.copy(
            subFamilyCode = com.example.domain.FamilyHierarchyHelper.computeSubFamilyCode(
                profile = updatedBase,
                allProfiles = _familyProfiles.value
            )
        )
        val updatedProfiles = (_familyProfiles.value.filterNot { it.id == linkedProfile.id } + linkedProfile)
            .sortedBy { it.familyName.lowercase() }
        _familyProfiles.value = updatedProfiles
        store.saveFamilyProfiles(updatedProfiles)

        val rootMember = branchRootMemberId?.takeIf { it.isNotBlank() && it != ancestor.id }?.let { rid ->
            _members.value.firstOrNull { it.id == rid }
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
            val recalculated = FamilyLineageEngine.recalculateAll(
                _members.value.filterNot { it.id == updatedRoot.id } + updatedRoot
            )
            _members.value = recalculated
            store.saveMembers(recalculated)
        }

        logLocalActivity(
            "BRANCH_LINKED_TO_ANCESTOR",
            "${linkedProfile.displayTitle(_language.value)} → ${ancestor.respectfulDisplayName(_language.value)}"
        )
        _statusBanner.value = if (isGu) {
            "🔗 '${linkedProfile.displayTitle(AppLanguage.GUJARATI)}' સફળતાપૂર્વક '${ancestor.respectfulDisplayName(AppLanguage.GUJARATI)}' સાથે જોડાઈ ગઈ!"
        } else {
            "🔗 Linked '${linkedProfile.displayTitle(AppLanguage.ENGLISH)}' under '${ancestor.respectfulDisplayName(AppLanguage.ENGLISH)}'!"
        }
        onComplete()
    }

    fun deleteFamilyProfile(profileId: String) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val deletedCode = _familyProfiles.value.firstOrNull { it.id == profileId }?.familyCode?.trim().orEmpty()
        if (BaglaIdSystem.isValidFamilyId(deletedCode)) {
            idRegistryEngine.markFamilyDeleted(deletedCode)
            persistIdRegistryState()
        }
        val updated = _familyProfiles.value.filterNot { it.id == profileId }
        _familyProfiles.value = updated
        store.saveFamilyProfiles(updated)
        _statusBanner.value = if (isGu) "પરિવાર પ્રોફાઇલ દૂર કરાઈ." else "Family profile removed."
    }

    fun saveEvent(event: FamilyEvent, onComplete: () -> Unit) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val safeTitle = event.title.trim().ifBlank { event.gujaratiTitle.trim() }
        if (safeTitle.isBlank()) {
            _statusBanner.value = if (isGu) "કૃપા કરીને પ્રસંગનું શીર્ષક દાખલ કરો." else "Please enter the event title."
            return
        }
        val safeEvent = event.copy(
            id = event.id.ifBlank { "local_e_${UUID.randomUUID().toString().take(8)}" },
            title = safeTitle
        )
        val updated = _events.value
            .filterNot { it.id == safeEvent.id }
            .plus(safeEvent)
            .sortedByDescending { it.eventDate }
        _events.value = updated
        store.saveEvents(updated)
        logLocalActivity("EVENT_SAVED", safeEvent.displayTitle(_language.value))
        _statusBanner.value = if (isGu) "પ્રસંગ ફોનમાં ઉમેરાયો છે." else "Event saved locally."
        onComplete()
    }

    fun approveMember(memberId: String, status: String) {
        val updated = _members.value.map {
            if (it.id == memberId) it.copy(approvalStatus = status) else it
        }
        _members.value = updated
        store.saveMembers(updated)
        logLocalActivity("APPROVAL_$status", "Member $memberId marked $status")
        _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
            "સભ્યનું સ્ટેટસ અપડેટ થયું ($status)."
        } else {
            "Member status updated ($status)."
        }
    }

    fun deleteEvent(eventId: String) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val updated = _events.value.filterNot { it.id == eventId }
        _events.value = updated
        store.saveEvents(updated)
        _statusBanner.value = if (isGu) "પ્રસંગ દૂર કરાયો છે." else "Event removed."
    }

    fun updateEventRsvp(event: FamilyEvent, choice: String, guestCount: Int = 1) {
        if (choice !in listOf("YES", "NO", "MAYBE")) return
        val updatedMap = event.rsvpByUser.toMutableMap()
        updatedMap["local_user"] = com.example.domain.RsvpCodec.encodeValue(
            choice = choice,
            guestCount = guestCount,
            displayName = if (_language.value == AppLanguage.GUJARATI) "પરિવાર સભ્ય (તમે)" else "Family Member (You)"
        )
        val (yesGuests, maybeCount, noCount) = com.example.domain.RsvpCodec.recomputeTotals(updatedMap)
        val updatedEvent = event.copy(
            rsvpYes = yesGuests,
            rsvpNo = noCount,
            rsvpMaybe = maybeCount,
            myRsvp = choice,
            rsvpByUser = updatedMap
        )
        val updated = _events.value.map { if (it.id == event.id) updatedEvent else it }
        _events.value = updated
        store.saveEvents(updated)
        _statusBanner.value = if (_language.value == AppLanguage.GUJARATI) {
            if (choice == "YES") "હાજરી ($guestCount સભ્ય) અપડેટ થઈ." else "હાજરી (RSVP) અપડેટ થઈ."
        } else {
            "RSVP updated."
        }
    }

    fun saveBusiness(business: FamilyBusiness, onComplete: () -> Unit = {}) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val safeName = business.businessName.trim()
        if (safeName.isBlank()) {
            _statusBanner.value = if (isGu) "બિઝનેસનું નામ દાખલ કરો." else "Enter business name."
            return
        }
        val safe = business.copy(
            id = business.id.ifBlank { "local_b_${UUID.randomUUID().toString().take(8)}" },
            businessName = safeName
        )
        val updated = listOf(safe) + _businesses.value.filterNot { it.id == safe.id }
        _businesses.value = updated
        ecosystemStore.saveBusinesses(updated)
        logLocalActivity("BUSINESS_SAVED", safe.businessName)
        _statusBanner.value = if (isGu) "બિઝનેસ માહિતી ફોનમાં સેવ થઈ." else "Business saved locally."
        onComplete()
    }

    fun rateBusiness(business: FamilyBusiness, stars: Int) {
        val id = business.id.trim()
        if (id.isBlank()) return
        val safeStars = stars.coerceIn(0, 5)
        val userKey = "local_device"
        val nextLiked = if (safeStars > 0) _likedBusinessIds.value + id else _likedBusinessIds.value - id
        _likedBusinessIds.value = nextLiked
        ecosystemStore.saveLikedBusinessIds(userKey, nextLiked)
        val updated = _businesses.value.map { item ->
            if (item.id == id) {
                val map = item.ratingsByUser.toMutableMap()
                val legacyBase = (item.recommendations - maxOf(item.ratingCount, map.size.toLong())).coerceAtLeast(0L)
                if (safeStars == 0) {
                    map.remove(userKey)
                } else {
                    map[userKey] = safeStars.toLong()
                }
                val nextCount = (legacyBase + map.size.toLong()).coerceIn(0L, 100000L)
                val nextSum = (legacyBase * 5L + map.values.sum()).coerceIn(0L, 500000L)
                item.copy(
                    ratingsByUser = map,
                    ratingCount = nextCount,
                    ratingSum = nextSum,
                    recommendations = nextCount
                )
            } else {
                item
            }
        }
        _businesses.value = updated
        ecosystemStore.saveBusinesses(updated)
    }

    fun recommendBusiness(business: FamilyBusiness) {
        val id = business.id.trim()
        if (id.isBlank()) return
        val wasLiked = id in _likedBusinessIds.value || business.userRating("local_device") > 0
        rateBusiness(business, if (wasLiked) 0 else 5)
    }

    fun deleteBusiness(businessId: String) {
        val updated = _businesses.value.filterNot { it.id == businessId }
        _businesses.value = updated
        ecosystemStore.saveBusinesses(updated)
        if (businessId in _likedBusinessIds.value) {
            val nextLiked = _likedBusinessIds.value - businessId
            _likedBusinessIds.value = nextLiked
            ecosystemStore.saveLikedBusinessIds("local_device", nextLiked)
        }
    }

    fun saveCommunityRecord(record: CommunityRecord, onComplete: () -> Unit = {}) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val safeTitle = record.title.trim().ifBlank { record.gujaratiTitle.trim() }
        if (safeTitle.isBlank()) {
            _statusBanner.value = if (isGu) "શીર્ષક દાખલ કરો." else "Enter a title."
            return
        }
        val safeId = record.id.ifBlank { "local_c_${UUID.randomUUID().toString().take(8)}" }
        val existing = _communityRecords.value.firstOrNull { it.id == safeId }
        val safe = record.copy(
            id = safeId,
            title = safeTitle,
            createdBy = record.createdBy.ifBlank { existing?.createdBy?.ifBlank { "LOCAL_DEVICE" } ?: "LOCAL_DEVICE" },
            createdAt = record.createdAt ?: existing?.createdAt ?: Timestamp.now()
        )
        val updated = listOf(safe) + _communityRecords.value.filterNot { it.id == safe.id }
        ecosystemStore.clearCommunityRecordDeleted(safe.id)
        _communityRecords.value = updated
        ecosystemStore.saveCommunityRecords(updated)
        logLocalActivity("ECO_${safe.moduleType}", safe.displayTitle(_language.value))
        _statusBanner.value = if (isGu) "માહિતી ફોનમાં સેવ થઈ." else "Saved locally."
        onComplete()
    }

    fun deleteCommunityRecord(recordId: String) {
        ecosystemStore.markCommunityRecordDeleted(recordId)
        val updated = _communityRecords.value.filterNot { it.id == recordId }
        _communityRecords.value = updated
        ecosystemStore.saveCommunityRecords(updated)
    }

    fun saveHealthRecord(record: HealthRecord, onComplete: () -> Unit = {}) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val safeTitle = record.title.trim()
        if (safeTitle.isBlank()) {
            _statusBanner.value = if (isGu) "રેકોર્ડનું શીર્ષક દાખલ કરો." else "Enter record title."
            return
        }
        val safe = record.copy(
            id = record.id.ifBlank { "local_h_${UUID.randomUUID().toString().take(8)}" },
            title = safeTitle
        )
        val updated = listOf(safe) + _healthRecords.value.filterNot { it.id == safe.id }
        _healthRecords.value = updated
        ecosystemStore.saveHealthRecords(updated)
        _statusBanner.value = if (isGu) "ખાનગી હેલ્થ રેકોર્ડ ફોનમાં સેવ થયો." else "Private health record saved locally."
        onComplete()
    }

    fun deleteHealthRecord(recordId: String) {
        val updated = _healthRecords.value.filterNot { it.id == recordId }
        _healthRecords.value = updated
        ecosystemStore.saveHealthRecords(updated)
    }

    fun saveVyavaharEntry(entry: VyavaharEntry, onComplete: () -> Unit = {}) {
        val isGu = _language.value == AppLanguage.GUJARATI
        if (entry.eventName.isBlank() || entry.personName.isBlank()) {
            _statusBanner.value = if (isGu) "પ્રસંગ અને વ્યક્તિનું નામ દાખલ કરો." else "Enter event and person name."
            return
        }
        val safe = entry.copy(
            id = entry.id.ifBlank { "local_v_${UUID.randomUUID().toString().take(8)}" },
            eventName = entry.eventName.trim(),
            personName = entry.personName.trim()
        )
        val updated = (listOf(safe) + _vyavaharEntries.value.filterNot { it.id == safe.id })
            .sortedByDescending { it.entryDate }
        _vyavaharEntries.value = updated
        ecosystemStore.saveVyavaharEntries(updated)
        _statusBanner.value = if (isGu) "વ્યવહાર નોંધ ફોનમાં સેવ થઈ." else "Vyavahar entry saved locally."
        onComplete()
    }

    fun deleteVyavaharEntry(entryId: String) {
        val updated = _vyavaharEntries.value.filterNot { it.id == entryId }
        _vyavaharEntries.value = updated
        ecosystemStore.saveVyavaharEntries(updated)
    }

    fun saveSmartNote(
        note: SmartNote,
        onComplete: (Result<SmartNote>) -> Unit = {}
    ) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val safeTitle = note.title.trim().take(160)
        if (safeTitle.isBlank()) {
            val msg = if (isGu) "નોટનું શીર્ષક દાખલ કરો." else "Enter note title."
            _statusBanner.value = msg
            onComplete(Result.failure(IllegalArgumentException(msg)))
            return
        }
        val safe = note.copy(
            id = note.id.ifBlank { "local_note_${UUID.randomUUID().toString().take(8)}" },
            title = safeTitle,
            content = note.content.trim().take(4000)
        )
        val updated = listOf(safe) + _smartNotes.value.filterNot { it.id == safe.id }
        _smartNotes.value = updated
        ecosystemStore.saveSmartNotes(updated)
        _statusBanner.value = if (isGu) "સ્માર્ટ નોટ ફોનમાં સેવ થઈ." else "Smart note saved locally."
        onComplete(Result.success(safe))
    }

    fun deleteSmartNote(noteId: String) {
        val updated = _smartNotes.value.filterNot { it.id == noteId }
        _smartNotes.value = updated
        ecosystemStore.saveSmartNotes(updated)
    }

    fun addGalleryPhoto(item: GalleryItem, onComplete: () -> Unit) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val safeItem = item.copy(
            id = item.id.ifBlank { "local_g_${UUID.randomUUID().toString().take(8)}" },
            title = item.title.trim().ifBlank { "પરિવાર ફોટો" },
            albumName = item.albumName.trim().ifBlank { "બગલા પરિવાર આલ્બમ" }
        )
        val updated = listOf(safeItem) + _gallery.value.filterNot { it.id == safeItem.id }
        _gallery.value = updated
        store.saveGallery(updated)
        _statusBanner.value = if (isGu) "ફોટો ગેલેરીમાં ઉમેરાયો છે." else "Photo added to local gallery."
        onComplete()
    }

    fun updateGalleryPhoto(item: GalleryItem) {
        val updated = _gallery.value.map { if (it.id == item.id) item else it }
        _gallery.value = updated
        store.saveGallery(updated)
    }

    fun deleteGalleryPhoto(itemId: String) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val updated = _gallery.value.filterNot { it.id == itemId }
        _gallery.value = updated
        store.saveGallery(updated)
        _statusBanner.value = if (isGu) "ફોટો દૂર કરાયો છે." else "Photo removed."
    }

    fun exportBackupJson(): String =
        store.exportBackupJson(_members.value, _familyProfiles.value, _events.value, _gallery.value)

    fun showCloudSyncRequiredMessage() {
        val isGu = _language.value == AppLanguage.GUJARATI
        _statusBanner.value = if (isGu) {
            "ક્લાઉડ અપડેટ્સ અને એડમિન કંટ્રોલ માટે Google વડે સાઇન ઇન કરો."
        } else {
            "Sign in with Google for cloud updates and Admin tools."
        }
    }
}

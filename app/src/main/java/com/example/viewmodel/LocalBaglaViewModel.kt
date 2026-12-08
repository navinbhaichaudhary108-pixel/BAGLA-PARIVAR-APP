package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.GalleryItem
import com.example.data.LocalFamilyStore
import com.example.data.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.UUID

/**
 * ViewModel for offline / no-Gmail Local Device Mode.
 * Stores all data exclusively on-device via LocalFamilyStore with zero Firestore access.
 */
class LocalBaglaViewModel(
    private val store: LocalFamilyStore
) : ViewModel() {

    private val _language = MutableStateFlow(store.loadLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _members = MutableStateFlow(store.loadMembers())
    val members: StateFlow<List<FamilyMember>> = _members.asStateFlow()

    private val _events = MutableStateFlow(store.loadEvents())
    val events: StateFlow<List<FamilyEvent>> = _events.asStateFlow()

    private val _gallery = MutableStateFlow(store.loadGallery())
    val gallery: StateFlow<List<GalleryItem>> = _gallery.asStateFlow()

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

    fun toggleLanguage() {
        val next = if (_language.value == AppLanguage.GUJARATI) AppLanguage.ENGLISH else AppLanguage.GUJARATI
        _language.value = next
        store.saveLanguage(next)
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun saveMember(member: FamilyMember, onComplete: () -> Unit) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val safeName = member.fullName.trim().ifBlank { member.gujaratiName.trim() }
        if (safeName.isBlank()) {
            _statusBanner.value = if (isGu) "કૃપા કરીને સભ્યનું નામ દાખલ કરો." else "Please enter the member's name."
            return
        }
        val safeMember = member.copy(
            id = member.id.ifBlank { "local_m_${UUID.randomUUID().toString().take(8)}" },
            fullName = safeName,
            branchName = member.branchName.trim().ifBlank { "મુખ્ય શાખા" }
        )
        val updated = _members.value
            .filterNot { it.id == safeMember.id }
            .plus(safeMember)
            .sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() })
        _members.value = updated
        store.saveMembers(updated)
        _statusBanner.value = if (isGu) "સભ્યની માહિતી ફોનમાં સાચવાઈ ગઈ છે." else "Member saved locally on this phone."
        onComplete()
    }

    fun deleteMember(memberId: String) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val updated = _members.value.filterNot { it.id == memberId }
        _members.value = updated
        store.saveMembers(updated)
        _statusBanner.value = if (isGu) "સભ્ય દૂર કરાયો છે." else "Member removed."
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
        _statusBanner.value = if (isGu) "પ્રસંગ ફોનમાં ઉમેરાયો છે." else "Event saved locally."
        onComplete()
    }

    fun deleteEvent(eventId: String) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val updated = _events.value.filterNot { it.id == eventId }
        _events.value = updated
        store.saveEvents(updated)
        _statusBanner.value = if (isGu) "પ્રસંગ દૂર કરાયો છે." else "Event removed."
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

    fun deleteGalleryPhoto(itemId: String) {
        val isGu = _language.value == AppLanguage.GUJARATI
        val updated = _gallery.value.filterNot { it.id == itemId }
        _gallery.value = updated
        store.saveGallery(updated)
        _statusBanner.value = if (isGu) "ફોટો દૂર કરાયો છે." else "Photo removed."
    }

    fun showCloudSyncRequiredMessage() {
        val isGu = _language.value == AppLanguage.GUJARATI
        _statusBanner.value = if (isGu) {
            "ક્લાઉડ અપડેટ્સ અને એડમિન કંટ્રોલ માટે Google વડે સાઇન ઇન કરો."
        } else {
            "Sign in with Google for cloud updates and Admin tools."
        }
    }
}

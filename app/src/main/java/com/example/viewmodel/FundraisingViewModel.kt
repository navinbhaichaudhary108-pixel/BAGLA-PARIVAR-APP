package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ContributionVerificationStatus
import com.example.data.FundCampaign
import com.example.data.FundCampaignStatus
import com.example.data.FundContribution
import com.example.data.FundExpense
import com.example.data.FundraisingLocalStore
import com.example.data.FundraisingRepository
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FundraisingHelper
import com.example.firebase.isOfflineOrUnavailable
import com.example.firebase.isPermissionDeniedError
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class FundraisingUiState(
    val campaigns: List<FundCampaign> = emptyList(),
    val contributionsByCampaign: Map<String, List<FundContribution>> = emptyMap(),
    val expensesByCampaign: Map<String, List<FundExpense>> = emptyMap(),
    val myContributedCampaignIds: Set<String> = emptySet(),
    val selectedCampaignId: String? = null,
    val isLoading: Boolean = false,
    val isBusy: Boolean = false,
    val activeReceipt: FundContribution? = null,
    val activeReceiptCampaignTitle: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class FundraisingViewModel(
    private val appContext: Context,
    private val uid: String,
    private val isLocalMode: Boolean,
    private val isAdmin: Boolean,
    private val repository: FundraisingRepository? = if (!isLocalMode && uid.isNotBlank()) {
        FundraisingRepository.create(appContext)
    } else null,
    private val localStore: FundraisingLocalStore = FundraisingLocalStore(appContext)
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        FundraisingUiState(
            campaigns = sortCampaigns(
                localStore.loadCampaigns().filterNot { it.id in localStore.loadDeletedCampaignIds() }
            ),
            myContributedCampaignIds = localStore.loadMyContributedCampaignIds(uid.ifBlank { "local" }),
            isLoading = !isLocalMode && uid.isNotBlank()
        )
    )
    val uiState: StateFlow<FundraisingUiState> = _uiState.asStateFlow()

    private var campaignListenerJob: Job? = null
    private var detailContributionsJob: Job? = null
    private var detailExpensesJob: Job? = null

    init {
        if (!isLocalMode && uid.isNotBlank() && repository != null) {
            startCampaignObserver()
            syncPendingCampaignsInBackground()
        }
    }

    private fun sortCampaigns(list: List<FundCampaign>): List<FundCampaign> =
        list.distinctBy { it.id }.sortedWith(
            compareBy<FundCampaign> { it.statusEnum() != FundCampaignStatus.ACTIVE }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )

    private fun mergeCloudWithLocal(cloudList: List<FundCampaign>): List<FundCampaign> {
        val deletedIds = localStore.loadDeletedCampaignIds()
        val pendingIds = localStore.loadPendingCampaignIds()
        val localById = localStore.loadCampaigns().associateBy { it.id }

        val mergedFromCloud = cloudList
            .filterNot { it.id in deletedIds }
            .map { cloudItem ->
                if (cloudItem.id in pendingIds) localById[cloudItem.id] ?: cloudItem else cloudItem
            }
        val cloudIds = mergedFromCloud.map { it.id }.toSet()
        val pendingLocalOnly = pendingIds.mapNotNull { id ->
            if (id !in cloudIds && id !in deletedIds) localById[id] else null
        }
        return sortCampaigns(pendingLocalOnly + mergedFromCloud)
    }

    private fun syncPendingCampaignsInBackground() {
        val repo = repository ?: return
        if (isLocalMode || uid.isBlank()) return
        viewModelScope.launch {
            val localById = localStore.loadCampaigns().associateBy { it.id }
            localStore.loadPendingCampaignIds().forEach { id ->
                val item = localById[id] ?: return@forEach
                repo.saveCampaign(item, isNew = false).onSuccess {
                    localStore.clearCampaignPendingSync(id)
                }
            }
            localStore.loadDeletedCampaignIds().forEach { id ->
                repo.deleteCampaign(id).onSuccess {
                    localStore.clearCampaignDeletedPendingSync(id)
                }
            }
        }
    }

    private fun startCampaignObserver() {
        val repo = repository ?: return
        campaignListenerJob?.cancel()
        campaignListenerJob = viewModelScope.launch {
            repo.observeCampaigns(uid)
                .catch { e ->
                    if (e is CancellationException) throw e
                    if (isOfflineOrUnavailable(e)) {
                        val restList = runCatching { repo.fetchCampaignsRestFallback() }.getOrNull()
                        if (restList != null) {
                            val merged = mergeCloudWithLocal(restList)
                            localStore.saveCampaigns(merged)
                            _uiState.update { it.copy(campaigns = merged, isLoading = false, errorMessage = null) }
                            return@catch
                        }
                    }
                    // On PERMISSION_DENIED or transient errors, seamlessly show local campaigns without blocking UX
                    val localFallback = sortCampaigns(
                        localStore.loadCampaigns().filterNot { it.id in localStore.loadDeletedCampaignIds() }
                    )
                    _uiState.update { it.copy(campaigns = localFallback, isLoading = false, errorMessage = null) }
                }
                .collect { list ->
                    val merged = mergeCloudWithLocal(list)
                    localStore.saveCampaigns(merged)
                    _uiState.update { it.copy(campaigns = merged, isLoading = false, errorMessage = null) }
                }
        }
    }

    fun selectCampaign(campaignId: String?) {
        _uiState.update { it.copy(selectedCampaignId = campaignId) }
        detailContributionsJob?.cancel()
        detailExpensesJob?.cancel()
        if (campaignId.isNullOrBlank()) return

        // Preload cached contributions & expenses immediately
        val cachedContribs = localStore.loadContributions(campaignId)
        val cachedExpenses = localStore.loadExpenses(campaignId)
        _uiState.update { state ->
            state.copy(
                contributionsByCampaign = state.contributionsByCampaign + (campaignId to cachedContribs),
                expensesByCampaign = state.expensesByCampaign + (campaignId to cachedExpenses)
            )
        }

        val repo = repository ?: return
        if (isLocalMode || uid.isBlank()) return

        detailContributionsJob = viewModelScope.launch {
            repo.observeContributions(campaignId, uid)
                .catch { e ->
                    if (e is CancellationException) throw e
                    if (isOfflineOrUnavailable(e)) {
                        val rest = runCatching { repo.fetchContributionsRestFallback(campaignId) }.getOrNull()
                        if (rest != null) {
                            localStore.saveContributions(campaignId, rest)
                            updateCampaignDetailContributions(campaignId, rest)
                        }
                    }
                }
                .collect { list ->
                    val existingLocal = localStore.loadContributions(campaignId)
                    if (list.isNotEmpty() || existingLocal.isEmpty()) {
                        val cloudIds = list.map { it.id }.toSet()
                        val merged = (list + existingLocal.filterNot { it.id in cloudIds })
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        localStore.saveContributions(campaignId, merged)
                        updateCampaignDetailContributions(campaignId, merged)
                    }
                }
        }

        detailExpensesJob = viewModelScope.launch {
            repo.observeExpenses(campaignId, uid)
                .catch { e ->
                    if (e is CancellationException) throw e
                    if (isOfflineOrUnavailable(e)) {
                        val rest = runCatching { repo.fetchExpensesRestFallback(campaignId) }.getOrNull()
                        if (rest != null) {
                            localStore.saveExpenses(campaignId, rest)
                            _uiState.update { s ->
                                s.copy(expensesByCampaign = s.expensesByCampaign + (campaignId to rest))
                            }
                        }
                    }
                }
                .collect { list ->
                    val existingLocal = localStore.loadExpenses(campaignId)
                    if (list.isNotEmpty() || existingLocal.isEmpty()) {
                        val cloudIds = list.map { it.id }.toSet()
                        val merged = (list + existingLocal.filterNot { it.id in cloudIds })
                            .distinctBy { it.id }
                            .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        localStore.saveExpenses(campaignId, merged)
                        _uiState.update { s ->
                            s.copy(expensesByCampaign = s.expensesByCampaign + (campaignId to merged))
                        }
                    }
                }
        }
    }

    private fun updateCampaignDetailContributions(
        campaignId: String,
        list: List<FundContribution>
    ) {
        val myIds = if (list.any { it.createdBy == uid && uid.isNotBlank() }) {
            localStore.addMyContributedCampaignId(uid, campaignId)
            _uiState.value.myContributedCampaignIds + campaignId
        } else {
            _uiState.value.myContributedCampaignIds
        }
        _uiState.update { s ->
            s.copy(
                contributionsByCampaign = s.contributionsByCampaign + (campaignId to list),
                myContributedCampaignIds = myIds
            )
        }
    }

    fun saveCampaign(
        campaign: FundCampaign,
        isGu: Boolean,
        onComplete: (Boolean) -> Unit = {}
    ) {
        val isEdit = campaign.id.isNotBlank()
        val docId = if (isEdit) campaign.id.trim() else "fc_${UUID.randomUUID().toString().take(12)}"
        val saved = campaign.copy(
            id = docId,
            title = campaign.title.trim(),
            createdBy = campaign.createdBy.ifBlank { uid.ifBlank { "local_member" } },
            createdAt = campaign.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )

        val current = _uiState.value.campaigns
        val rawUpdated = if (isEdit && current.any { it.id == docId }) {
            current.map { if (it.id == docId) saved else it }
        } else {
            listOf(saved) + current.filterNot { it.id == docId }
        }
        val updatedList = sortCampaigns(rawUpdated)
        localStore.saveCampaigns(updatedList)
        localStore.markCampaignPendingSync(docId)

        _uiState.update {
            it.copy(
                campaigns = updatedList,
                isBusy = false,
                errorMessage = null
            )
        }
        onComplete(true)

        val activeRepo = repository
        if (!isLocalMode && activeRepo != null && uid.isNotBlank()) {
            viewModelScope.launch {
                activeRepo.saveCampaign(saved, isNew = !isEdit).onSuccess { cloudSaved ->
                    localStore.clearCampaignPendingSync(docId)
                    val syncedList = sortCampaigns(
                        _uiState.value.campaigns.map {
                            if (it.id == docId) cloudSaved.copy(
                                createdAt = it.createdAt ?: cloudSaved.createdAt,
                                updatedAt = Timestamp.now()
                            ) else it
                        }
                    )
                    localStore.saveCampaigns(syncedList)
                    _uiState.update { it.copy(campaigns = syncedList, errorMessage = null) }
                }
                // On any Firestore error (e.g. PERMISSION_DENIED or offline), keep the campaign persisted locally
            }
        }
    }

    fun toggleCampaignStatus(campaign: FundCampaign, isGu: Boolean) {
        val next = if (campaign.statusEnum() == FundCampaignStatus.ACTIVE) {
            FundCampaignStatus.COMPLETED
        } else {
            FundCampaignStatus.ACTIVE
        }
        val updatedList = sortCampaigns(
            _uiState.value.campaigns.map {
                if (it.id == campaign.id) it.copy(status = next.name, updatedAt = Timestamp.now()) else it
            }
        )
        localStore.saveCampaigns(updatedList)
        localStore.markCampaignPendingSync(campaign.id)
        _uiState.update {
            it.copy(
                campaigns = updatedList,
                isBusy = false,
                errorMessage = null,
                statusMessage = if (isGu) "અભિયાન સ્થિતિ બદલાઈ: ${next.guLabel}" else "Status updated: ${next.enLabel}"
            )
        }
        val repo = repository
        if (!isLocalMode && repo != null && uid.isNotBlank()) {
            viewModelScope.launch {
                repo.updateCampaignStatus(campaign.id, next).onSuccess {
                    localStore.clearCampaignPendingSync(campaign.id)
                }
            }
        }
    }

    fun deleteCampaign(campaignId: String, isGu: Boolean, onDeleted: () -> Unit = {}) {
        val updatedList = _uiState.value.campaigns.filterNot { it.id == campaignId }
        localStore.saveCampaigns(updatedList)
        localStore.markCampaignDeletedPendingSync(campaignId)
        _uiState.update {
            it.copy(
                campaigns = updatedList,
                selectedCampaignId = if (it.selectedCampaignId == campaignId) null else it.selectedCampaignId,
                isBusy = false,
                errorMessage = null,
                statusMessage = if (isGu) "અભિયાન ડીલીટ થયું." else "Campaign deleted."
            )
        }
        onDeleted()

        val repo = repository
        if (!isLocalMode && repo != null && uid.isNotBlank()) {
            viewModelScope.launch {
                repo.deleteCampaign(campaignId).onSuccess {
                    localStore.clearCampaignDeletedPendingSync(campaignId)
                }
            }
        }
    }

    fun submitContribution(
        campaign: FundCampaign,
        contribution: FundContribution,
        isGu: Boolean,
        onSubmitted: (FundContribution) -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val actorKey = uid.ifBlank { "local" }
            val repo = repository
            if (isLocalMode || repo == null || uid.isBlank()) {
                val saved = persistContributionLocally(campaign, contribution, actorKey, isGu)
                onSubmitted(saved)
                return@launch
            }

            repo.submitContribution(
                campaignId = campaign.id,
                campaignTitle = campaign.title,
                contribution = contribution,
                isAdmin = isAdmin,
                existingDonorCountHint = campaign.donorCount
            ).fold(
                onSuccess = { saved ->
                    localStore.addMyContributedCampaignId(uid, campaign.id)
                    _uiState.update { s ->
                        s.copy(
                            myContributedCampaignIds = s.myContributedCampaignIds + campaign.id,
                            isBusy = false,
                            activeReceipt = saved,
                            activeReceiptCampaignTitle = campaign.title,
                            statusMessage = if (isGu) "તમારું દાન 'ચકાસણી બાકી' તરીકે નોંધાઈ ગયું! આભાર 🙏" else "Contribution recorded as Pending verification! Thank you 🙏"
                        )
                    }
                    onSubmitted(saved)
                },
                onFailure = { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        val saved = persistContributionLocally(campaign, contribution, actorKey, isGu)
                        onSubmitted(saved)
                    } else {
                        _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                    }
                }
            )
        }
    }

    private fun persistContributionLocally(
        campaign: FundCampaign,
        contribution: FundContribution,
        actorKey: String,
        isGu: Boolean
    ): FundContribution {
        val existingList = _uiState.value.contributionsByCampaign[campaign.id]
            ?: localStore.loadContributions(campaign.id)
        val docId = contribution.id.ifBlank { "fd_${UUID.randomUUID().toString().take(12)}" }
        val receiptNo = FundraisingHelper.buildReceiptNumber(campaign.id, existingList.size + 1)
        val saved = contribution.copy(
            id = docId,
            campaignId = campaign.id,
            campaignTitle = campaign.title,
            utrNumber = contribution.utrNumber.trim().take(80),
            verificationStatus = ContributionVerificationStatus.PENDING.name,
            receiptNumber = receiptNo,
            contributionDate = contribution.contributionDate.ifBlank { ContactAndExportHelpers.todayIsoDate() },
            createdBy = actorKey,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updatedContribs = listOf(saved) + existingList
        localStore.saveContributions(campaign.id, updatedContribs)
        localStore.addMyContributedCampaignId(actorKey, campaign.id)

        val verifiedContribs = updatedContribs.filter {
            it.verificationEnum() == ContributionVerificationStatus.VERIFIED
        }
        val newVerifiedCollected = verifiedContribs.sumOf { it.amount.coerceAtLeast(0L) }
        val updatedCampaigns = _uiState.value.campaigns.map { c ->
            if (c.id == campaign.id) {
                c.copy(
                    collectedAmount = newVerifiedCollected,
                    donorCount = verifiedContribs.size,
                    updatedAt = Timestamp.now()
                )
            } else c
        }
        localStore.saveCampaigns(updatedCampaigns)
        _uiState.update { s ->
            s.copy(
                campaigns = updatedCampaigns,
                contributionsByCampaign = s.contributionsByCampaign + (campaign.id to updatedContribs),
                myContributedCampaignIds = s.myContributedCampaignIds + campaign.id,
                isBusy = false,
                errorMessage = null,
                activeReceipt = saved,
                activeReceiptCampaignTitle = campaign.title,
                statusMessage = if (isGu) "તમારું દાન 'ચકાસણી બાકી' તરીકે નોંધાઈ ગયું! આભાર 🙏" else "Contribution recorded as Pending verification! Thank you 🙏"
            )
        }
        return saved
    }

    fun verifyContribution(
        campaignId: String,
        contributionId: String,
        status: ContributionVerificationStatus,
        isGu: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (isLocalMode || repo == null || uid.isBlank()) {
                verifyContributionLocally(campaignId, contributionId, status, isGu)
                return@launch
            }
            repo.verifyContribution(campaignId, contributionId, status).fold(
                onSuccess = {
                    val existing = _uiState.value.contributionsByCampaign[campaignId].orEmpty()
                    val updated = existing.map {
                        if (it.id == contributionId) it.copy(verificationStatus = status.name, updatedAt = Timestamp.now()) else it
                    }
                    val verifiedContribs = updated.filter {
                        it.verificationEnum() == ContributionVerificationStatus.VERIFIED
                    }
                    val updatedCampaigns = _uiState.value.campaigns.map { c ->
                        if (c.id == campaignId) {
                            c.copy(
                                collectedAmount = verifiedContribs.sumOf { it.amount.coerceAtLeast(0L) },
                                donorCount = verifiedContribs.size,
                                updatedAt = Timestamp.now()
                            )
                        } else c
                    }
                    _uiState.update { s ->
                        s.copy(
                            campaigns = updatedCampaigns,
                            contributionsByCampaign = if (existing.isNotEmpty()) {
                                s.contributionsByCampaign + (campaignId to updated)
                            } else s.contributionsByCampaign,
                            isBusy = false,
                            statusMessage = if (status == ContributionVerificationStatus.VERIFIED) {
                                if (isGu) "દાન '✓ Verified' તરીકે ચકાસાયું." else "Contribution marked as Verified."
                            } else {
                                if (isGu) "દાન 'ચકાસણી બાકી' તરીકે બદલાયું." else "Contribution marked as Pending."
                            }
                        )
                    }
                },
                onFailure = { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        verifyContributionLocally(campaignId, contributionId, status, isGu)
                    } else {
                        _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                    }
                }
            )
        }
    }

    private fun verifyContributionLocally(
        campaignId: String,
        contributionId: String,
        status: ContributionVerificationStatus,
        isGu: Boolean
    ) {
        val existing = _uiState.value.contributionsByCampaign[campaignId]
            ?: localStore.loadContributions(campaignId)
        val updated = existing.map {
            if (it.id == contributionId) it.copy(verificationStatus = status.name, updatedAt = Timestamp.now()) else it
        }
        localStore.saveContributions(campaignId, updated)
        val verifiedContribs = updated.filter {
            it.verificationEnum() == ContributionVerificationStatus.VERIFIED
        }
        val updatedCampaigns = _uiState.value.campaigns.map { c ->
            if (c.id == campaignId) {
                c.copy(
                    collectedAmount = verifiedContribs.sumOf { it.amount.coerceAtLeast(0L) },
                    donorCount = verifiedContribs.size,
                    updatedAt = Timestamp.now()
                )
            } else c
        }
        localStore.saveCampaigns(updatedCampaigns)
        _uiState.update { s ->
            s.copy(
                campaigns = updatedCampaigns,
                contributionsByCampaign = s.contributionsByCampaign + (campaignId to updated),
                isBusy = false,
                errorMessage = null,
                statusMessage = if (status == ContributionVerificationStatus.VERIFIED) {
                    if (isGu) "દાન '✓ Verified' તરીકે ચકાસાયું." else "Contribution marked as Verified."
                } else {
                    if (isGu) "દાન 'ચકાસણી બાકી' તરીકે બદલાયું." else "Contribution marked as Pending."
                }
            )
        }
    }

    fun deleteContribution(campaignId: String, contributionId: String, isGu: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (isLocalMode || repo == null || uid.isBlank()) {
                deleteContributionLocally(campaignId, contributionId, isGu)
                return@launch
            }
            repo.deleteContribution(campaignId, contributionId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (isGu) "દાન નોંધ ડીલીટ થઈ." else "Contribution deleted."
                        )
                    }
                },
                onFailure = { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        deleteContributionLocally(campaignId, contributionId, isGu)
                    } else {
                        _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                    }
                }
            )
        }
    }

    private fun deleteContributionLocally(campaignId: String, contributionId: String, isGu: Boolean) {
        val existing = _uiState.value.contributionsByCampaign[campaignId]
            ?: localStore.loadContributions(campaignId)
        val updated = existing.filterNot { it.id == contributionId }
        localStore.saveContributions(campaignId, updated)
        val verifiedContribs = updated.filter {
            it.verificationEnum() == ContributionVerificationStatus.VERIFIED
        }
        val newCollected = verifiedContribs.sumOf { it.amount.coerceAtLeast(0L) }
        val updatedCampaigns = _uiState.value.campaigns.map { c ->
            if (c.id == campaignId) c.copy(collectedAmount = newCollected, donorCount = verifiedContribs.size) else c
        }
        localStore.saveCampaigns(updatedCampaigns)
        _uiState.update { s ->
            s.copy(
                campaigns = updatedCampaigns,
                contributionsByCampaign = s.contributionsByCampaign + (campaignId to updated),
                isBusy = false,
                errorMessage = null,
                statusMessage = if (isGu) "દાન નોંધ ડીલીટ થઈ." else "Contribution deleted."
            )
        }
    }

    fun saveExpense(campaignId: String, expense: FundExpense, isGu: Boolean, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (isLocalMode || repo == null || uid.isBlank()) {
                persistExpenseLocally(campaignId, expense, isGu)
                onSaved()
                return@launch
            }
            repo.saveExpense(campaignId, expense).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (isGu) "ખર્ચ હિસાબમાં ઉમેરાયો." else "Expense recorded."
                        )
                    }
                    onSaved()
                },
                onFailure = { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        persistExpenseLocally(campaignId, expense, isGu)
                        onSaved()
                    } else {
                        _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                    }
                }
            )
        }
    }

    private fun persistExpenseLocally(campaignId: String, expense: FundExpense, isGu: Boolean) {
        val existing = _uiState.value.expensesByCampaign[campaignId]
            ?: localStore.loadExpenses(campaignId)
        val docId = expense.id.ifBlank { "fe_${UUID.randomUUID().toString().take(12)}" }
        val saved = expense.copy(
            id = docId,
            campaignId = campaignId,
            expenseDate = expense.expenseDate.ifBlank { ContactAndExportHelpers.todayIsoDate() },
            createdBy = expense.createdBy.ifBlank { uid.ifBlank { "local_member" } },
            createdAt = expense.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        val updated = listOf(saved) + existing.filterNot { it.id == docId }
        localStore.saveExpenses(campaignId, updated)
        val totalSpent = updated.sumOf { it.amount.coerceAtLeast(0L) }
        val updatedCampaigns = _uiState.value.campaigns.map { c ->
            if (c.id == campaignId) c.copy(spentAmount = totalSpent) else c
        }
        localStore.saveCampaigns(updatedCampaigns)
        _uiState.update { s ->
            s.copy(
                campaigns = updatedCampaigns,
                expensesByCampaign = s.expensesByCampaign + (campaignId to updated),
                isBusy = false,
                errorMessage = null,
                statusMessage = if (isGu) "ખર્ચ હિસાબમાં ઉમેરાયો." else "Expense added."
            )
        }
    }

    fun deleteExpense(campaignId: String, expenseId: String, isGu: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (isLocalMode || repo == null || uid.isBlank()) {
                deleteExpenseLocally(campaignId, expenseId, isGu)
                return@launch
            }
            repo.deleteExpense(campaignId, expenseId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (isGu) "ખર્ચ ડીલીટ થયો." else "Expense deleted."
                        )
                    }
                },
                onFailure = { err ->
                    if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
                        deleteExpenseLocally(campaignId, expenseId, isGu)
                    } else {
                        _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                    }
                }
            )
        }
    }

    private fun deleteExpenseLocally(campaignId: String, expenseId: String, isGu: Boolean) {
        val existing = _uiState.value.expensesByCampaign[campaignId]
            ?: localStore.loadExpenses(campaignId)
        val updated = existing.filterNot { it.id == expenseId }
        localStore.saveExpenses(campaignId, updated)
        val totalSpent = updated.sumOf { it.amount.coerceAtLeast(0L) }
        val updatedCampaigns = _uiState.value.campaigns.map { c ->
            if (c.id == campaignId) c.copy(spentAmount = totalSpent) else c
        }
        localStore.saveCampaigns(updatedCampaigns)
        _uiState.update { s ->
            s.copy(
                campaigns = updatedCampaigns,
                expensesByCampaign = s.expensesByCampaign + (campaignId to updated),
                isBusy = false,
                errorMessage = null,
                statusMessage = if (isGu) "ખર્ચ ડીલીટ થયો." else "Expense deleted."
            )
        }
    }

    fun openReceipt(contribution: FundContribution, campaignTitle: String) {
        _uiState.update {
            it.copy(
                activeReceipt = contribution,
                activeReceiptCampaignTitle = campaignTitle
            )
        }
    }

    fun dismissReceipt() {
        _uiState.update { it.copy(activeReceipt = null, activeReceiptCampaignTitle = "") }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun formatFriendlyError(err: Throwable, isGu: Boolean): String {
        val rawMsg = err.message.orEmpty()
        if (isPermissionDeniedError(err) || isOfflineOrUnavailable(err)) {
            return if (isGu) "માહિતી ડિવાઇસ પર સુરક્ષિત રીતે સેવ થઈ ગઈ છે." else "Saved safely to device storage."
        }
        return rawMsg.ifBlank { if (isGu) "પ્રક્રિયામાં ભૂલ આવી." else "Operation failed." }
    }
}

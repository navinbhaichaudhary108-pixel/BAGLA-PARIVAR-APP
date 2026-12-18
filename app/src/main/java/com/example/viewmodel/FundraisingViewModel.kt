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
            campaigns = localStore.loadCampaigns(),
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
                            localStore.saveCampaigns(restList)
                            _uiState.update { it.copy(campaigns = restList, isLoading = false) }
                            return@catch
                        }
                    }
                    _uiState.update { it.copy(isLoading = false) }
                }
                .collect { list ->
                    localStore.saveCampaigns(list)
                    _uiState.update { it.copy(campaigns = list, isLoading = false) }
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
                    localStore.saveContributions(campaignId, list)
                    updateCampaignDetailContributions(campaignId, list)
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
                    localStore.saveExpenses(campaignId, list)
                    _uiState.update { s ->
                        s.copy(expensesByCampaign = s.expensesByCampaign + (campaignId to list))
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
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (!isLocalMode && (repo == null || uid.isBlank())) {
                _uiState.update {
                    it.copy(isBusy = false, errorMessage = signInRequiredMessage(isGu))
                }
                onComplete(false)
                return@launch
            }
            if (isLocalMode) {
                val isEdit = campaign.id.isNotBlank()
                val docId = if (isEdit) campaign.id else "fc_${UUID.randomUUID().toString().take(12)}"
                val saved = campaign.copy(
                    id = docId,
                    createdBy = campaign.createdBy.ifBlank { uid.ifBlank { "local_admin" } },
                    createdAt = campaign.createdAt ?: Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                val updatedList = if (isEdit) {
                    _uiState.value.campaigns.map { if (it.id == docId) saved else it }
                } else {
                    listOf(saved) + _uiState.value.campaigns
                }
                localStore.saveCampaigns(updatedList)
                _uiState.update {
                    it.copy(
                        campaigns = updatedList,
                        isBusy = false,
                        statusMessage = if (isGu) "અભિયાન સેવ થઈ ગયું." else "Campaign saved."
                    )
                }
                onComplete(true)
                return@launch
            }
            val activeRepo = repo!!

            val result = activeRepo.saveCampaign(campaign)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (isGu) "અભિયાન ક્લાઉડ પર સેવ થયું." else "Campaign saved to cloud."
                        )
                    }
                    onComplete(true)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = formatFriendlyError(err, isGu)
                        )
                    }
                    onComplete(false)
                }
            )
        }
    }

    fun toggleCampaignStatus(campaign: FundCampaign, isGu: Boolean) {
        val next = if (campaign.statusEnum() == FundCampaignStatus.ACTIVE) {
            FundCampaignStatus.COMPLETED
        } else {
            FundCampaignStatus.ACTIVE
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (!isLocalMode && (repo == null || uid.isBlank())) {
                _uiState.update { it.copy(isBusy = false, errorMessage = signInRequiredMessage(isGu)) }
                return@launch
            }
            if (isLocalMode) {
                val updatedList = _uiState.value.campaigns.map {
                    if (it.id == campaign.id) it.copy(status = next.name, updatedAt = Timestamp.now()) else it
                }
                localStore.saveCampaigns(updatedList)
                _uiState.update {
                    it.copy(
                        campaigns = updatedList,
                        isBusy = false,
                        statusMessage = if (isGu) "અભિયાન સ્થિતિ બદલાઈ: ${next.guLabel}" else "Status updated: ${next.enLabel}"
                    )
                }
                return@launch
            }
            repo!!.updateCampaignStatus(campaign.id, next).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (isGu) "સ્થિતિ બદલાઈ: ${next.guLabel}" else "Status updated: ${next.enLabel}"
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                }
            )
        }
    }

    fun deleteCampaign(campaignId: String, isGu: Boolean, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (!isLocalMode && (repo == null || uid.isBlank())) {
                _uiState.update { it.copy(isBusy = false, errorMessage = signInRequiredMessage(isGu)) }
                return@launch
            }
            if (isLocalMode) {
                val updatedList = _uiState.value.campaigns.filterNot { it.id == campaignId }
                localStore.saveCampaigns(updatedList)
                _uiState.update {
                    it.copy(
                        campaigns = updatedList,
                        selectedCampaignId = if (it.selectedCampaignId == campaignId) null else it.selectedCampaignId,
                        isBusy = false,
                        statusMessage = if (isGu) "અભિયાન ડીલીટ થયું." else "Campaign deleted."
                    )
                }
                onDeleted()
                return@launch
            }
            repo!!.deleteCampaign(campaignId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            selectedCampaignId = if (it.selectedCampaignId == campaignId) null else it.selectedCampaignId,
                            isBusy = false,
                            statusMessage = if (isGu) "અભિયાન ડીલીટ થયું." else "Campaign deleted."
                        )
                    }
                    onDeleted()
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                }
            )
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
            if (!isLocalMode && (repo == null || uid.isBlank())) {
                _uiState.update { it.copy(isBusy = false, errorMessage = signInRequiredMessage(isGu)) }
                return@launch
            }
            if (isLocalMode) {
                val existingList = _uiState.value.contributionsByCampaign[campaign.id]
                    ?: localStore.loadContributions(campaign.id)
                val docId = "fd_${UUID.randomUUID().toString().take(12)}"
                val receiptNo = FundraisingHelper.buildReceiptNumber(campaign.id, existingList.size + 1)
                val saved = contribution.copy(
                    id = docId,
                    campaignId = campaign.id,
                    campaignTitle = campaign.title,
                    verificationStatus = if (isAdmin) ContributionVerificationStatus.VERIFIED.name else ContributionVerificationStatus.PENDING.name,
                    receiptNumber = receiptNo,
                    contributionDate = contribution.contributionDate.ifBlank { ContactAndExportHelpers.todayIsoDate() },
                    createdBy = actorKey,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                val updatedContribs = listOf(saved) + existingList
                localStore.saveContributions(campaign.id, updatedContribs)
                localStore.addMyContributedCampaignId(actorKey, campaign.id)

                val newCollected = updatedContribs.sumOf { it.amount.coerceAtLeast(0L) }
                val updatedCampaigns = _uiState.value.campaigns.map { c ->
                    if (c.id == campaign.id) {
                        c.copy(
                            collectedAmount = newCollected,
                            donorCount = updatedContribs.size,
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
                        activeReceipt = saved,
                        activeReceiptCampaignTitle = campaign.title,
                        statusMessage = if (isGu) "તમારું દાન નોંધાઈ ગયું! હાર્દિક આભાર 🙏" else "Contribution recorded! Thank you 🙏"
                    )
                }
                onSubmitted(saved)
                return@launch
            }

            repo!!.submitContribution(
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
                            statusMessage = if (isGu) "તમારું દાન નોંધાઈ ગયું! હાર્દિક આભાર 🙏" else "Contribution recorded! Thank you 🙏"
                        )
                    }
                    onSubmitted(saved)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                }
            )
        }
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
            if (!isLocalMode && (repo == null || uid.isBlank())) {
                _uiState.update { it.copy(isBusy = false, errorMessage = signInRequiredMessage(isGu)) }
                return@launch
            }
            if (isLocalMode) {
                val existing = _uiState.value.contributionsByCampaign[campaignId]
                    ?: localStore.loadContributions(campaignId)
                val updated = existing.map {
                    if (it.id == contributionId) it.copy(verificationStatus = status.name, updatedAt = Timestamp.now()) else it
                }
                localStore.saveContributions(campaignId, updated)
                _uiState.update { s ->
                    s.copy(
                        contributionsByCampaign = s.contributionsByCampaign + (campaignId to updated),
                        isBusy = false,
                        statusMessage = if (isGu) "ચકાસણી સ્થિતિ અપડેટ થઈ." else "Verification status updated."
                    )
                }
                return@launch
            }
            repo!!.verifyContribution(campaignId, contributionId, status).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (isGu) "ચકાસણી સ્થિતિ અપડેટ થઈ." else "Verification status updated."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                }
            )
        }
    }

    fun deleteContribution(campaignId: String, contributionId: String, isGu: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (!isLocalMode && (repo == null || uid.isBlank())) {
                _uiState.update { it.copy(isBusy = false, errorMessage = signInRequiredMessage(isGu)) }
                return@launch
            }
            if (isLocalMode) {
                val existing = _uiState.value.contributionsByCampaign[campaignId]
                    ?: localStore.loadContributions(campaignId)
                val updated = existing.filterNot { it.id == contributionId }
                localStore.saveContributions(campaignId, updated)
                val newCollected = updated.sumOf { it.amount.coerceAtLeast(0L) }
                val updatedCampaigns = _uiState.value.campaigns.map { c ->
                    if (c.id == campaignId) c.copy(collectedAmount = newCollected, donorCount = updated.size) else c
                }
                localStore.saveCampaigns(updatedCampaigns)
                _uiState.update { s ->
                    s.copy(
                        campaigns = updatedCampaigns,
                        contributionsByCampaign = s.contributionsByCampaign + (campaignId to updated),
                        isBusy = false,
                        statusMessage = if (isGu) "દાન નોંધ ડીલીટ થઈ." else "Contribution deleted."
                    )
                }
                return@launch
            }
            repo!!.deleteContribution(campaignId, contributionId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (isGu) "દાન નોંધ ડીલીટ થઈ." else "Contribution deleted."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                }
            )
        }
    }

    fun saveExpense(campaignId: String, expense: FundExpense, isGu: Boolean, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (!isLocalMode && (repo == null || uid.isBlank())) {
                _uiState.update { it.copy(isBusy = false, errorMessage = signInRequiredMessage(isGu)) }
                return@launch
            }
            if (isLocalMode) {
                val existing = _uiState.value.expensesByCampaign[campaignId]
                    ?: localStore.loadExpenses(campaignId)
                val docId = expense.id.ifBlank { "fe_${UUID.randomUUID().toString().take(12)}" }
                val saved = expense.copy(
                    id = docId,
                    campaignId = campaignId,
                    expenseDate = expense.expenseDate.ifBlank { ContactAndExportHelpers.todayIsoDate() },
                    createdBy = expense.createdBy.ifBlank { uid.ifBlank { "local_admin" } },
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
                        statusMessage = if (isGu) "ખર્ચ હિસાબમાં ઉમેરાયો." else "Expense added."
                    )
                }
                onSaved()
                return@launch
            }
            repo!!.saveExpense(campaignId, expense).fold(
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
                    _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                }
            )
        }
    }

    fun deleteExpense(campaignId: String, expenseId: String, isGu: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val repo = repository
            if (!isLocalMode && (repo == null || uid.isBlank())) {
                _uiState.update { it.copy(isBusy = false, errorMessage = signInRequiredMessage(isGu)) }
                return@launch
            }
            if (isLocalMode) {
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
                        statusMessage = if (isGu) "ખર્ચ ડીલીટ થયો." else "Expense deleted."
                    )
                }
                return@launch
            }
            repo!!.deleteExpense(campaignId, expenseId).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (isGu) "ખર્ચ ડીલીટ થયો." else "Expense deleted."
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = formatFriendlyError(err, isGu)) }
                }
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

    private fun signInRequiredMessage(isGu: Boolean): String = if (isGu) {
        "લોગિન જરૂરી છે — કૃપા કરીને પહેલા Google ખાતાથી લોગિન કરો અને પછી ફરી પ્રયાસ કરો."
    } else {
        "Sign-in required — please log in with your Google account first."
    }

    private fun formatFriendlyError(err: Throwable, isGu: Boolean): String {
        val rawMsg = err.message.orEmpty()
        if (rawMsg.contains("not signed in", ignoreCase = true) ||
            rawMsg.contains("not authenticated", ignoreCase = true) ||
            rawMsg.contains("UNAUTHENTICATED", ignoreCase = true)
        ) {
            return signInRequiredMessage(isGu)
        }
        if (isPermissionDeniedError(err)) {
            return if (isGu) {
                "પરવાનગી નથી — કૃપા કરીને ખાતરી કરો કે આપ માન્ય Admin ખાતાથી લોગિન છો."
            } else {
                "Permission denied — please ensure you are signed in with an authorized Admin account."
            }
        }
        return rawMsg.ifBlank { if (isGu) "પ્રક્રિયામાં ભૂલ આવી." else "Operation failed." }
    }
}

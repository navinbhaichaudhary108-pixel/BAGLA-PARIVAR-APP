package com.example.data

import android.content.Context
import com.example.domain.CloudPhotoEncoder
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FundraisingHelper
import com.example.firebase.FirestoreRestFallbackClient
import com.example.firebase.OperationType
import com.example.firebase.formatFirestoreError
import com.example.firebase.handleFirestoreError
import com.example.firebase.isOfflineOrUnavailable
import com.example.firebase.requireActiveFirebaseUser
import com.example.sync.GlobalBaglaSyncService
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Cloud Firestore repository for BAGLA PARIVAR "ફાળો / દાન" (Fundraising & Donations):
 * - `/fund_campaigns/{campaignId}`
 * - `/fund_campaigns/{campaignId}/contributions/{contributionId}`
 * - `/fund_campaigns/{campaignId}/expenses/{expenseId}`
 *
 * Includes CloudPhotoEncoder compression for QR codes, payment screenshots, & expense bills,
 * server timestamps with ESTIMATE snapshot hydration, and automatic REST API fallback.
 */
class FundraisingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val restClient: FirestoreRestFallbackClient? = null
) {
    private suspend fun requireUserId(): String = requireActiveFirebaseUser(auth)

    private fun campaignsCol() = db.collection("fund_campaigns")
    private fun contributionsCol(campaignId: String) =
        campaignsCol().document(campaignId).collection("contributions")
    private fun expensesCol(campaignId: String) =
        campaignsCol().document(campaignId).collection("expenses")

    private fun handleStreamError(
        error: Throwable,
        expectedUid: String,
        path: String,
        streamKey: String,
        onMetadata: (StreamSyncMeta) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            onMetadata(
                StreamSyncMeta(
                    streamKey = streamKey,
                    isFromCache = true,
                    hasPendingWrites = false,
                    errorMessage = formatFirestoreError(ex)
                )
            )
            handleFirestoreError(ex, OperationType.LIST, path)
        }
    }

    fun observeCampaigns(
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FundCampaign>> = flow {
        emitAll(
            campaignsCol()
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "fund_campaigns",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(
                        FundCampaign::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<FundCampaign> { it.statusEnum() != FundCampaignStatus.ACTIVE }
                            .thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
                }
                .catch { e ->
                    handleStreamError(e, expectedUid, "fund_campaigns", "fund_campaigns", onMetadata)
                    throw e
                }
        )
    }

    fun observeContributions(
        campaignId: String,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FundContribution>> = flow {
        val path = "fund_campaigns/$campaignId/contributions"
        emitAll(
            contributionsCol(campaignId)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "fund_contributions_$campaignId",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(
                        FundContribution::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e ->
                    handleStreamError(e, expectedUid, path, "fund_contributions_$campaignId", onMetadata)
                    throw e
                }
        )
    }

    fun observeExpenses(
        campaignId: String,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FundExpense>> = flow {
        val path = "fund_campaigns/$campaignId/expenses"
        emitAll(
            expensesCol(campaignId)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "fund_expenses_$campaignId",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(
                        FundExpense::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e ->
                    handleStreamError(e, expectedUid, path, "fund_expenses_$campaignId", onMetadata)
                    throw e
                }
        )
    }

    suspend fun fetchCampaignsRestFallback(): List<FundCampaign> {
        val rest = restClient ?: return emptyList()
        return rest.listCollectionDocuments("fund_campaigns").map { (docId, m) ->
            mapCampaignFromRest(docId, m)
        }.sortedWith(
            compareBy<FundCampaign> { it.statusEnum() != FundCampaignStatus.ACTIVE }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }

    suspend fun fetchContributionsRestFallback(campaignId: String): List<FundContribution> {
        val rest = restClient ?: return emptyList()
        return rest.listCollectionDocuments("fund_campaigns/$campaignId/contributions")
            .map { (docId, m) -> mapContributionFromRest(docId, campaignId, m) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    suspend fun fetchExpensesRestFallback(campaignId: String): List<FundExpense> {
        val rest = restClient ?: return emptyList()
        return rest.listCollectionDocuments("fund_campaigns/$campaignId/expenses")
            .map { (docId, m) -> mapExpenseFromRest(docId, campaignId, m) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    suspend fun saveCampaign(
        campaign: FundCampaign,
        isNew: Boolean = campaign.id.isBlank()
    ): Result<FundCampaign> {
        val safeTitle = campaign.title.trim().take(180)
        if (safeTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Campaign title is required"))
        }
        val isEdit = !isNew && campaign.id.isNotBlank()
        val docId = if (campaign.id.isNotBlank()) campaign.id.trim() else "fc_${UUID.randomUUID().toString().take(12)}"
        val docRef = campaignsCol().document(docId)
        return try {
            val uid = requireUserId()
            runCatching { db.enableNetwork() }
            val encodedQr = CloudPhotoEncoder.encodeForCloudSync(
                rawUri = campaign.qrCodeUri,
                maxDimension = 560,
                maxChars = CloudPhotoEncoder.MAX_SINGLE_PHOTO_CHARS
            )
            val safeStatus = FundCampaignStatus.fromRaw(campaign.status).name
            val baseFields = linkedMapOf<String, Any>(
                "title" to safeTitle,
                "category" to campaign.category.trim().take(100),
                "purpose" to campaign.purpose.trim().take(1000),
                "targetAmount" to campaign.targetAmount.coerceIn(0L, 1_000_000_000L),
                "collectedAmount" to campaign.collectedAmount.coerceIn(0L, 1_000_000_000L),
                "spentAmount" to campaign.spentAmount.coerceIn(0L, 1_000_000_000L),
                "donorCount" to campaign.donorCount.coerceIn(0, 100_000),
                "endDate" to campaign.endDate.trim().take(40),
                "upiId" to campaign.upiId.trim().take(120),
                "qrCodeUri" to encodedQr,
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createFields = baseFields + mapOf(
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            try {
                if (isEdit) {
                    try {
                        docRef.update(baseFields).await()
                    } catch (updateErr: FirebaseFirestoreException) {
                        if (updateErr.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                            docRef.set(createFields).await()
                        } else {
                            throw updateErr
                        }
                    }
                } else {
                    docRef.set(createFields).await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(
                    documentPath = docRef.path,
                    fields = if (isEdit) baseFields else createFields,
                    mergeFields = isEdit
                )
            }
            Result.success(
                campaign.copy(
                    id = docId,
                    title = safeTitle,
                    qrCodeUri = encodedQr,
                    status = safeStatus,
                    createdBy = campaign.createdBy.ifBlank { uid }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCampaignStatus(campaignId: String, status: FundCampaignStatus): Result<Unit> {
        val docRef = campaignsCol().document(campaignId)
        return try {
            requireUserId()
            runCatching { db.enableNetwork() }
            val fields = mapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.update(fields).await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(docRef.path, fields, mergeFields = true)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCampaign(campaignId: String): Result<Unit> {
        val docRef = campaignsCol().document(campaignId)
        return try {
            requireUserId()
            runCatching { db.enableNetwork() }
            try {
                // Best-effort cleanup of subcollections before removing campaign doc
                val contribs = contributionsCol(campaignId).get().await()
                contribs.documents.forEach { it.reference.delete().await() }
                val expenses = expensesCol(campaignId).get().await()
                expenses.documents.forEach { it.reference.delete().await() }
                docRef.delete().await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.deleteDocument(docRef.path)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitContribution(
        campaignId: String,
        campaignTitle: String,
        contribution: FundContribution,
        isAdmin: Boolean,
        existingDonorCountHint: Int = 0
    ): Result<FundContribution> {
        val safeDonor = contribution.donorName.trim().take(140)
        if (safeDonor.isEmpty()) {
            return Result.failure(IllegalArgumentException("Donor name is required"))
        }
        if (contribution.amount <= 0L) {
            return Result.failure(IllegalArgumentException("Contribution amount must be > 0"))
        }
        val docId = contribution.id.ifBlank { "fd_${UUID.randomUUID().toString().take(12)}" }
        val docRef = contributionsCol(campaignId).document(docId)
        return try {
            val uid = requireUserId()
            runCatching { db.enableNetwork() }
            val encodedReceipt = CloudPhotoEncoder.encodeForCloudSync(
                rawUri = contribution.receiptImageUri,
                maxDimension = 640,
                maxChars = CloudPhotoEncoder.MAX_SINGLE_PHOTO_CHARS
            )
            // Every new donation starts as PENDING until verified in bank/UPI account.
            val effectiveVerification = ContributionVerificationStatus.PENDING.name
            val safeUtr = contribution.utrNumber.trim().take(80)
            val safeReceiptNo = contribution.receiptNumber.ifBlank {
                FundraisingHelper.buildReceiptNumber(campaignId, existingDonorCountHint + 1)
            }.take(60)
            val safeDate = contribution.contributionDate.ifBlank {
                ContactAndExportHelpers.todayIsoDate()
            }.take(40)

            val payload = linkedMapOf<String, Any>(
                "campaignId" to campaignId,
                "campaignTitle" to campaignTitle.trim().take(180),
                "donorName" to safeDonor,
                "villageOrCity" to contribution.villageOrCity.trim().take(100),
                "amount" to contribution.amount.coerceIn(1L, 100_000_000L),
                "mobileNumber" to contribution.mobileNumber.trim().take(30),
                "note" to contribution.note.trim().take(400),
                "receiptImageUri" to encodedReceipt,
                "utrNumber" to safeUtr,
                "anonymous" to contribution.anonymous,
                "verificationStatus" to effectiveVerification,
                "receiptNumber" to safeReceiptNo,
                "contributionDate" to safeDate,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(payload).await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(docRef.path, payload, mergeFields = false)
            }

            recalculateCampaignTotals(campaignId, includeExpenses = false)

            Result.success(
                contribution.copy(
                    id = docId,
                    campaignId = campaignId,
                    campaignTitle = campaignTitle,
                    donorName = safeDonor,
                    receiptImageUri = encodedReceipt,
                    utrNumber = safeUtr,
                    verificationStatus = effectiveVerification,
                    receiptNumber = safeReceiptNo,
                    contributionDate = safeDate,
                    createdBy = uid,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun verifyContribution(
        campaignId: String,
        contributionId: String,
        status: ContributionVerificationStatus
    ): Result<Unit> {
        val docRef = contributionsCol(campaignId).document(contributionId)
        return try {
            requireUserId()
            runCatching { db.enableNetwork() }
            val fields = mapOf<String, Any>(
                "verificationStatus" to status.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.update(fields).await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(docRef.path, fields, mergeFields = true)
            }
            recalculateCampaignTotals(campaignId, includeExpenses = false)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteContribution(campaignId: String, contributionId: String): Result<Unit> {
        val docRef = contributionsCol(campaignId).document(contributionId)
        return try {
            requireUserId()
            runCatching { db.enableNetwork() }
            try {
                docRef.delete().await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.deleteDocument(docRef.path)
            }
            recalculateCampaignTotals(campaignId, includeExpenses = false)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveExpense(campaignId: String, expense: FundExpense): Result<FundExpense> {
        val safeTitle = expense.title.trim().take(180)
        if (safeTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Expense title is required"))
        }
        if (expense.amount <= 0L) {
            return Result.failure(IllegalArgumentException("Expense amount must be > 0"))
        }
        val isEdit = expense.id.isNotBlank()
        val docId = if (isEdit) expense.id else "fe_${UUID.randomUUID().toString().take(12)}"
        val docRef = expensesCol(campaignId).document(docId)
        return try {
            val uid = requireUserId()
            runCatching { db.enableNetwork() }
            val encodedBill = CloudPhotoEncoder.encodeForCloudSync(
                rawUri = expense.billPhotoUri,
                maxDimension = 640,
                maxChars = CloudPhotoEncoder.MAX_SINGLE_PHOTO_CHARS
            )
            val safeDate = expense.expenseDate.ifBlank { ContactAndExportHelpers.todayIsoDate() }.take(40)
            val baseFields = linkedMapOf<String, Any>(
                "campaignId" to campaignId,
                "title" to safeTitle,
                "description" to expense.description.trim().take(600),
                "amount" to expense.amount.coerceIn(1L, 100_000_000L),
                "expenseDate" to safeDate,
                "billPhotoUri" to encodedBill,
                "recordedByName" to expense.recordedByName.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val createFields = baseFields + mapOf(
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            try {
                if (isEdit) {
                    docRef.update(baseFields).await()
                } else {
                    docRef.set(createFields).await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(
                    documentPath = docRef.path,
                    fields = if (isEdit) baseFields else createFields,
                    mergeFields = isEdit
                )
            }
            recalculateCampaignTotals(campaignId, includeExpenses = true)
            Result.success(
                expense.copy(
                    id = docId,
                    campaignId = campaignId,
                    title = safeTitle,
                    billPhotoUri = encodedBill,
                    expenseDate = safeDate,
                    createdBy = expense.createdBy.ifBlank { uid }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteExpense(campaignId: String, expenseId: String): Result<Unit> {
        val docRef = expensesCol(campaignId).document(expenseId)
        return try {
            requireUserId()
            runCatching { db.enableNetwork() }
            try {
                docRef.delete().await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.deleteDocument(docRef.path)
            }
            recalculateCampaignTotals(campaignId, includeExpenses = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    private suspend fun recalculateCampaignTotals(campaignId: String, includeExpenses: Boolean) {
        runCatching {
            val campaignRef = campaignsCol().document(campaignId)
            val contributions = try {
                contributionsCol(campaignId).get().await()
                    .toObjects(FundContribution::class.java)
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                fetchContributionsRestFallback(campaignId)
            }
            val verifiedContributions = contributions.filter {
                it.verificationEnum() == ContributionVerificationStatus.VERIFIED
            }
            val collectedTotal = verifiedContributions.sumOf { it.amount.coerceAtLeast(0L) }
                .coerceIn(0L, 1_000_000_000L)
            val donorTotal = verifiedContributions.size.coerceIn(0, 100_000)

            val currentStatus = runCatching {
                campaignRef.get().await().getString("status")
            }.getOrNull() ?: FundCampaignStatus.ACTIVE.name
            val safeStatus = FundCampaignStatus.fromRaw(currentStatus).name

            val updateFields = mutableMapOf<String, Any>(
                "collectedAmount" to collectedTotal,
                "donorCount" to donorTotal,
                "status" to safeStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (includeExpenses) {
                val expenses = try {
                    expensesCol(campaignId).get().await()
                        .toObjects(FundExpense::class.java)
                } catch (sdkErr: Exception) {
                    if (sdkErr is CancellationException) throw sdkErr
                    if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                    fetchExpensesRestFallback(campaignId)
                }
                val spentTotal = expenses.sumOf { it.amount.coerceAtLeast(0L) }
                    .coerceIn(0L, 1_000_000_000L)
                updateFields["spentAmount"] = spentTotal
            }
            try {
                campaignRef.update(updateFields).await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(campaignRef.path, updateFields, mergeFields = true)
            }
        }
    }

    private fun mapCampaignFromRest(id: String, m: Map<String, Any?>): FundCampaign = FundCampaign(
        id = id,
        title = (m["title"] as? String).orEmpty(),
        category = (m["category"] as? String).orEmpty(),
        purpose = (m["purpose"] as? String).orEmpty(),
        targetAmount = (m["targetAmount"] as? Number)?.toLong() ?: 0L,
        collectedAmount = (m["collectedAmount"] as? Number)?.toLong() ?: 0L,
        spentAmount = (m["spentAmount"] as? Number)?.toLong() ?: 0L,
        donorCount = (m["donorCount"] as? Number)?.toInt() ?: 0,
        endDate = (m["endDate"] as? String).orEmpty(),
        upiId = (m["upiId"] as? String).orEmpty(),
        qrCodeUri = (m["qrCodeUri"] as? String).orEmpty(),
        status = FundCampaignStatus.fromRaw(m["status"] as? String).name,
        createdBy = (m["createdBy"] as? String).orEmpty(),
        createdAt = m["createdAt"] as? Timestamp,
        updatedAt = m["updatedAt"] as? Timestamp
    )

    private fun mapContributionFromRest(
        id: String,
        campaignId: String,
        m: Map<String, Any?>
    ): FundContribution = FundContribution(
        id = id,
        campaignId = (m["campaignId"] as? String).orEmpty().ifBlank { campaignId },
        campaignTitle = (m["campaignTitle"] as? String).orEmpty(),
        donorName = (m["donorName"] as? String).orEmpty(),
        villageOrCity = (m["villageOrCity"] as? String).orEmpty(),
        amount = (m["amount"] as? Number)?.toLong() ?: 0L,
        mobileNumber = (m["mobileNumber"] as? String).orEmpty(),
        note = (m["note"] as? String).orEmpty(),
        receiptImageUri = (m["receiptImageUri"] as? String).orEmpty(),
        utrNumber = (m["utrNumber"] as? String).orEmpty(),
        anonymous = (m["anonymous"] as? Boolean) ?: false,
        verificationStatus = ContributionVerificationStatus.fromRaw(m["verificationStatus"] as? String).name,
        receiptNumber = (m["receiptNumber"] as? String).orEmpty(),
        contributionDate = (m["contributionDate"] as? String).orEmpty(),
        createdBy = (m["createdBy"] as? String).orEmpty(),
        createdAt = m["createdAt"] as? Timestamp,
        updatedAt = m["updatedAt"] as? Timestamp
    )

    private fun mapExpenseFromRest(
        id: String,
        campaignId: String,
        m: Map<String, Any?>
    ): FundExpense = FundExpense(
        id = id,
        campaignId = (m["campaignId"] as? String).orEmpty().ifBlank { campaignId },
        title = (m["title"] as? String).orEmpty(),
        description = (m["description"] as? String).orEmpty(),
        amount = (m["amount"] as? Number)?.toLong() ?: 0L,
        expenseDate = (m["expenseDate"] as? String).orEmpty(),
        billPhotoUri = (m["billPhotoUri"] as? String).orEmpty(),
        recordedByName = (m["recordedByName"] as? String).orEmpty(),
        createdBy = (m["createdBy"] as? String).orEmpty(),
        createdAt = m["createdAt"] as? Timestamp,
        updatedAt = m["updatedAt"] as? Timestamp
    )

    companion object {
        fun create(context: Context): FundraisingRepository {
            val appCtx = context.applicationContext
            val db = GlobalBaglaSyncService.resolveConfiguredFirestore(appCtx)
            val restClient = FirestoreRestFallbackClient(appCtx)
            return FundraisingRepository(db = db, restClient = restClient)
        }
    }
}

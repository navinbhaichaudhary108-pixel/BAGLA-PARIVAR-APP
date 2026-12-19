package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import org.json.JSONArray
import org.json.JSONObject

enum class FundCampaignStatus(val guLabel: String, val enLabel: String) {
    ACTIVE("ચાલુ", "Active"),
    COMPLETED("પૂર્ણ", "Completed");

    companion object {
        fun fromRaw(raw: String?): FundCampaignStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ACTIVE
    }
}

enum class FundDashboardFilter(val guLabel: String, val enLabel: String) {
    ALL("બધા", "All"),
    ACTIVE("ચાલુ અભિયાન", "Active"),
    COMPLETED("પૂર્ણ થયેલ", "Completed"),
    MY_CONTRIBUTIONS("મારું દાન", "My Contributions")
}

enum class ContributionVerificationStatus(val guLabel: String, val enLabel: String) {
    VERIFIED("✓ Verified", "✓ Verified"),
    PENDING("⏳ ચકાસણી બાકી", "⏳ Pending");

    companion object {
        fun fromRaw(raw: String?): ContributionVerificationStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class FundCampaign(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "",
    val purpose: String = "",
    val targetAmount: Long = 0L,
    val collectedAmount: Long = 0L,
    val spentAmount: Long = 0L,
    val donorCount: Int = 0,
    val endDate: String = "",
    val upiId: String = "",
    val qrCodeUri: String = "",
    val status: String = FundCampaignStatus.ACTIVE.name,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): FundCampaignStatus = FundCampaignStatus.fromRaw(status)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("category", category)
        put("purpose", purpose)
        put("targetAmount", targetAmount)
        put("collectedAmount", collectedAmount)
        put("spentAmount", spentAmount)
        put("donorCount", donorCount)
        put("endDate", endDate)
        put("upiId", upiId)
        put("qrCodeUri", qrCodeUri)
        put("status", status)
        put("createdBy", createdBy)
        put("createdAtSec", createdAt?.seconds ?: 0L)
        put("updatedAtSec", updatedAt?.seconds ?: 0L)
    }

    companion object {
        fun fromJson(o: JSONObject): FundCampaign = FundCampaign(
            id = o.optString("id"),
            title = o.optString("title"),
            category = o.optString("category"),
            purpose = o.optString("purpose"),
            targetAmount = o.optLong("targetAmount", 0L),
            collectedAmount = o.optLong("collectedAmount", 0L),
            spentAmount = o.optLong("spentAmount", 0L),
            donorCount = o.optInt("donorCount", 0),
            endDate = o.optString("endDate"),
            upiId = o.optString("upiId"),
            qrCodeUri = o.optString("qrCodeUri"),
            status = FundCampaignStatus.fromRaw(o.optString("status")).name,
            createdBy = o.optString("createdBy"),
            createdAt = o.optLong("createdAtSec", 0L).takeIf { it > 0L }?.let { Timestamp(it, 0) },
            updatedAt = o.optLong("updatedAtSec", 0L).takeIf { it > 0L }?.let { Timestamp(it, 0) }
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FundContribution(
    @DocumentId val id: String = "",
    val campaignId: String = "",
    val campaignTitle: String = "",
    val donorName: String = "",
    val villageOrCity: String = "",
    val amount: Long = 0L,
    val mobileNumber: String = "",
    val note: String = "",
    val receiptImageUri: String = "",
    val utrNumber: String = "",
    val anonymous: Boolean = false,
    val verificationStatus: String = ContributionVerificationStatus.PENDING.name,
    val receiptNumber: String = "",
    val contributionDate: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun verificationEnum(): ContributionVerificationStatus =
        ContributionVerificationStatus.fromRaw(verificationStatus)

    fun displayDonorName(isGu: Boolean): String =
        if (anonymous) {
            if (isGu) "ગુપ્ત દાતા" else "Anonymous Donor"
        } else {
            donorName.ifBlank { if (isGu) "પરિવારજન" else "Family Member" }
        }

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("campaignId", campaignId)
        put("campaignTitle", campaignTitle)
        put("donorName", donorName)
        put("villageOrCity", villageOrCity)
        put("amount", amount)
        put("mobileNumber", mobileNumber)
        put("note", note)
        put("receiptImageUri", receiptImageUri)
        put("utrNumber", utrNumber)
        put("anonymous", anonymous)
        put("verificationStatus", verificationStatus)
        put("receiptNumber", receiptNumber)
        put("contributionDate", contributionDate)
        put("createdBy", createdBy)
        put("createdAtSec", createdAt?.seconds ?: 0L)
        put("updatedAtSec", updatedAt?.seconds ?: 0L)
    }

    companion object {
        fun fromJson(o: JSONObject): FundContribution = FundContribution(
            id = o.optString("id"),
            campaignId = o.optString("campaignId"),
            campaignTitle = o.optString("campaignTitle"),
            donorName = o.optString("donorName"),
            villageOrCity = o.optString("villageOrCity"),
            amount = o.optLong("amount", 0L),
            mobileNumber = o.optString("mobileNumber"),
            note = o.optString("note"),
            receiptImageUri = o.optString("receiptImageUri"),
            utrNumber = o.optString("utrNumber"),
            anonymous = o.optBoolean("anonymous", false),
            verificationStatus = ContributionVerificationStatus.fromRaw(o.optString("verificationStatus")).name,
            receiptNumber = o.optString("receiptNumber"),
            contributionDate = o.optString("contributionDate"),
            createdBy = o.optString("createdBy"),
            createdAt = o.optLong("createdAtSec", 0L).takeIf { it > 0L }?.let { Timestamp(it, 0) },
            updatedAt = o.optLong("updatedAtSec", 0L).takeIf { it > 0L }?.let { Timestamp(it, 0) }
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FundExpense(
    @DocumentId val id: String = "",
    val campaignId: String = "",
    val title: String = "",
    val description: String = "",
    val amount: Long = 0L,
    val expenseDate: String = "",
    val billPhotoUri: String = "",
    val recordedByName: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("campaignId", campaignId)
        put("title", title)
        put("description", description)
        put("amount", amount)
        put("expenseDate", expenseDate)
        put("billPhotoUri", billPhotoUri)
        put("recordedByName", recordedByName)
        put("createdBy", createdBy)
        put("createdAtSec", createdAt?.seconds ?: 0L)
        put("updatedAtSec", updatedAt?.seconds ?: 0L)
    }

    companion object {
        fun fromJson(o: JSONObject): FundExpense = FundExpense(
            id = o.optString("id"),
            campaignId = o.optString("campaignId"),
            title = o.optString("title"),
            description = o.optString("description"),
            amount = o.optLong("amount", 0L),
            expenseDate = o.optString("expenseDate"),
            billPhotoUri = o.optString("billPhotoUri"),
            recordedByName = o.optString("recordedByName"),
            createdBy = o.optString("createdBy"),
            createdAt = o.optLong("createdAtSec", 0L).takeIf { it > 0L }?.let { Timestamp(it, 0) },
            updatedAt = o.optLong("updatedAtSec", 0L).takeIf { it > 0L }?.let { Timestamp(it, 0) }
        )
    }
}

data class FundraisingSummaryStats(
    val totalCollected: Long = 0L,
    val activeCampaignsCount: Int = 0,
    val totalDonorsCount: Int = 0
)

data class CampaignAuditTotals(
    val totalCollected: Long = 0L,
    val verifiedTotal: Long = 0L,
    val pendingTotal: Long = 0L,
    val verifiedCount: Int = 0,
    val pendingCount: Int = 0,
    val totalSpent: Long = 0L,
    val remainingBalance: Long = 0L
)

internal fun jsonArrayToCampaigns(raw: String): List<FundCampaign> =
    runCatching {
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { add(FundCampaign.fromJson(it)) }
            }
        }
    }.getOrDefault(emptyList())

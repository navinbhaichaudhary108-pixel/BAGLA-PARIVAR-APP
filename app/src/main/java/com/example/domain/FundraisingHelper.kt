package com.example.domain

import android.net.Uri
import com.example.data.CampaignAuditTotals
import com.example.data.ContributionVerificationStatus
import com.example.data.FundCampaign
import com.example.data.FundCampaignStatus
import com.example.data.FundContribution
import com.example.data.FundDashboardFilter
import com.example.data.FundExpense
import com.example.data.FundraisingSummaryStats
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

object FundraisingHelper {

    val QUICK_AMOUNT_OPTIONS = listOf(101L, 251L, 501L, 1100L, 2100L, 5100L)

    val CAMPAIGN_CATEGORIES_GU = listOf(
        "મંદિર નિર્માણ",
        "ગૌશાળા સેવા",
        "શિક્ષણ સહાય",
        "તબીબી મદદ",
        "સ્નેહ મિલન / પ્રસંગ",
        "અન્ય સમાજ સેવા"
    )

    val CAMPAIGN_CATEGORIES_EN = listOf(
        "Temple Development",
        "Gaushala Seva",
        "Education Aid",
        "Medical Support",
        "Family Gathering",
        "Community Welfare"
    )

    fun computeDashboardSummary(campaigns: List<FundCampaign>): FundraisingSummaryStats {
        val totalRaised = campaigns.sumOf { it.collectedAmount.coerceAtLeast(0L) }
        val activeCount = campaigns.count { it.statusEnum() == FundCampaignStatus.ACTIVE }
        val donorsCount = campaigns.sumOf { it.donorCount.coerceAtLeast(0) }
        return FundraisingSummaryStats(
            totalCollected = totalRaised,
            activeCampaignsCount = activeCount,
            totalDonorsCount = donorsCount
        )
    }

    fun filterCampaigns(
        campaigns: List<FundCampaign>,
        filter: FundDashboardFilter,
        myContributedCampaignIds: Set<String>
    ): List<FundCampaign> {
        val filtered = when (filter) {
            FundDashboardFilter.ALL -> campaigns
            FundDashboardFilter.ACTIVE -> campaigns.filter { it.statusEnum() == FundCampaignStatus.ACTIVE }
            FundDashboardFilter.COMPLETED -> campaigns.filter { it.statusEnum() == FundCampaignStatus.COMPLETED }
            FundDashboardFilter.MY_CONTRIBUTIONS -> campaigns.filter { it.id in myContributedCampaignIds }
        }
        return filtered.sortedWith(
            compareBy<FundCampaign> { it.statusEnum() != FundCampaignStatus.ACTIVE }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }

    fun computeProgressFraction(collected: Long, target: Long): Float {
        if (target <= 0L) return 0f
        return (collected.toDouble() / target.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    fun computeProgressPercent(collected: Long, target: Long): Int {
        if (target <= 0L) return 0
        return ((collected.toDouble() / target.toDouble()) * 100.0).roundToInt().coerceIn(0, 999)
    }

    fun formatInrCurrency(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
        return "₹${formatter.format(amount)}"
    }

    fun computeCampaignAuditTotals(
        contributions: List<FundContribution>,
        expenses: List<FundExpense>
    ): CampaignAuditTotals {
        val verified = contributions.filter {
            it.verificationEnum() == ContributionVerificationStatus.VERIFIED
        }
        val pending = contributions.filter {
            it.verificationEnum() == ContributionVerificationStatus.PENDING
        }
        val verifiedTotal = verified.sumOf { it.amount.coerceAtLeast(0L) }
        val pendingTotal = pending.sumOf { it.amount.coerceAtLeast(0L) }
        val totalSpent = expenses.sumOf { it.amount.coerceAtLeast(0L) }
        return CampaignAuditTotals(
            totalCollected = verifiedTotal,
            verifiedTotal = verifiedTotal,
            pendingTotal = pendingTotal,
            verifiedCount = verified.size,
            pendingCount = pending.size,
            totalSpent = totalSpent,
            remainingBalance = verifiedTotal - totalSpent
        )
    }

    fun buildReceiptNumber(campaignId: String, sequenceHint: Int): String {
        val tag = campaignId.replace(Regex("[^A-Za-z0-9]"), "").take(4).uppercase().ifBlank { "BP" }
        val num = sequenceHint.coerceAtLeast(1).toString().padStart(4, '0')
        return "BP-$tag-$num"
    }

    fun buildUpiPaymentUri(
        upiId: String,
        payeeName: String,
        amount: Long,
        note: String = ""
    ): String {
        val cleanUpi = upiId.trim()
        if (cleanUpi.isEmpty()) return ""
        val encodedName = Uri.encode(payeeName.trim().ifBlank { "Bagla Parivar" })
        val amountPart = if (amount > 0L) "&am=$amount" else ""
        val notePart = note.trim().takeIf { it.isNotEmpty() }?.let { "&tn=${Uri.encode(it)}" }.orEmpty()
        return "upi://pay?pa=$cleanUpi&pn=$encodedName$amountPart&cu=INR$notePart"
    }

    fun buildWhatsAppReceiptText(
        contribution: FundContribution,
        campaignTitle: String,
        isGu: Boolean
    ): String = buildString {
        val donorDisplay = contribution.displayDonorName(isGu)
        val amountStr = formatInrCurrency(contribution.amount)
        val receiptNo = contribution.receiptNumber.ifBlank { "BP-${contribution.id.take(6).uppercase()}" }
        if (isGu) {
            appendLine("🙏 *બગલા પરિવાર — ડિજિટલ દાન રસીદ / આભાર પત્ર*")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("*અભિયાન:* $campaignTitle")
            appendLine("*દાતા:* $donorDisplay")
            if (contribution.villageOrCity.isNotBlank() && !contribution.anonymous) {
                appendLine("*ગામ / શહેર:* ${contribution.villageOrCity}")
            }
            appendLine("*રકમ:* $amountStr")
            appendLine("*તારીખ:* ${contribution.contributionDate}")
            appendLine("*રસીદ નં:* $receiptNo")
            if (contribution.utrNumber.isNotBlank()) {
                appendLine("*UTR / ટ્રાન્ઝેક્શન નં:* ${contribution.utrNumber.trim()}")
            }
            appendLine("*સ્થિતિ:* ${contribution.verificationEnum().guLabel}")
            if (contribution.note.isNotBlank()) {
                appendLine("*નોંધ:* ${contribution.note}")
            }
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("તમારા ઉદાર સહયોગ બદલ સમગ્ર બગલા પરિવાર વતી હાર્દિક આભાર! 🌿")
        } else {
            appendLine("🙏 *BAGLA PARIVAR — Digital Donation Receipt*")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("*Campaign:* $campaignTitle")
            appendLine("*Donor:* $donorDisplay")
            if (contribution.villageOrCity.isNotBlank() && !contribution.anonymous) {
                appendLine("*Location:* ${contribution.villageOrCity}")
            }
            appendLine("*Amount:* $amountStr")
            appendLine("*Date:* ${contribution.contributionDate}")
            appendLine("*Receipt No:* $receiptNo")
            if (contribution.utrNumber.isNotBlank()) {
                appendLine("*UTR / Transaction ID:* ${contribution.utrNumber.trim()}")
            }
            appendLine("*Status:* ${contribution.verificationEnum().enLabel}")
            if (contribution.note.isNotBlank()) {
                appendLine("*Note:* ${contribution.note}")
            }
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Heartfelt gratitude for your generous contribution to Bagla Parivar! 🌿")
        }
    }

    fun buildCampaignShareText(campaign: FundCampaign, isGu: Boolean): String = buildString {
        val collected = formatInrCurrency(campaign.collectedAmount)
        val target = formatInrCurrency(campaign.targetAmount)
        val pct = computeProgressPercent(campaign.collectedAmount, campaign.targetAmount)
        if (isGu) {
            appendLine("🌿 *બગલા પરિવાર — ફાળો / દાન અભિયાન*")
            appendLine("*અભિયાન:* ${campaign.title}")
            if (campaign.purpose.isNotBlank()) {
                appendLine("*હેતુ:* ${campaign.purpose}")
            }
            appendLine("*એકત્રિત રકમ:* $collected / $target ($pct%)")
            appendLine("*કુલ દાતાઓ:* ${campaign.donorCount}")
            if (campaign.endDate.isNotBlank()) {
                appendLine("*છેલ્લી તારીખ:* ${campaign.endDate}")
            }
            if (campaign.upiId.isNotBlank()) {
                appendLine("*UPI ID:* ${campaign.upiId}")
            }
            appendLine()
            appendLine("બગલા પરિવાર એપમાં 'ફાળો / દાન' વિભાગ ખોલીને આપનો સહયોગ નોંધાવો. 🙏")
        } else {
            appendLine("🌿 *BAGLA PARIVAR — Fundraising Campaign*")
            appendLine("*Campaign:* ${campaign.title}")
            if (campaign.purpose.isNotBlank()) {
                appendLine("*Purpose:* ${campaign.purpose}")
            }
            appendLine("*Raised:* $collected / $target ($pct%)")
            appendLine("*Donors:* ${campaign.donorCount}")
            if (campaign.endDate.isNotBlank()) {
                appendLine("*End Date:* ${campaign.endDate}")
            }
            if (campaign.upiId.isNotBlank()) {
                appendLine("*UPI ID:* ${campaign.upiId}")
            }
            appendLine()
            appendLine("Open 'Fundraising & Donations' in the Bagla Parivar app to contribute. 🙏")
        }
    }
}

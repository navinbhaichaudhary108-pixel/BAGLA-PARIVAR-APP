package com.example.data

import android.content.Context
import org.json.JSONArray

class FundraisingLocalStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        "bagla_fundraising_store",
        Context.MODE_PRIVATE
    )

    fun loadCampaigns(): List<FundCampaign> {
        val raw = prefs.getString("campaigns_json", null) ?: return emptyList()
        return jsonArrayToCampaigns(raw)
    }

    fun saveCampaigns(list: List<FundCampaign>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("campaigns_json", arr.toString()).apply()
    }

    fun loadContributions(campaignId: String): List<FundContribution> {
        val raw = prefs.getString("contrib_$campaignId", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(FundContribution.fromJson(it)) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveContributions(campaignId: String, list: List<FundContribution>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("contrib_$campaignId", arr.toString()).apply()
    }

    fun loadExpenses(campaignId: String): List<FundExpense> {
        val raw = prefs.getString("expense_$campaignId", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(FundExpense.fromJson(it)) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveExpenses(campaignId: String, list: List<FundExpense>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("expense_$campaignId", arr.toString()).apply()
    }

    fun loadMyContributedCampaignIds(userId: String): Set<String> {
        if (userId.isBlank()) return emptySet()
        return prefs.getStringSet("my_contrib_ids_$userId", emptySet())?.toSet() ?: emptySet()
    }

    fun addMyContributedCampaignId(userId: String, campaignId: String) {
        if (userId.isBlank() || campaignId.isBlank()) return
        val next = loadMyContributedCampaignIds(userId) + campaignId
        prefs.edit().putStringSet("my_contrib_ids_$userId", next).apply()
    }

    fun loadPendingCampaignIds(): Set<String> =
        prefs.getStringSet("pending_sync_campaign_ids", emptySet())?.toSet() ?: emptySet()

    fun markCampaignPendingSync(campaignId: String) {
        if (campaignId.isBlank()) return
        val next = loadPendingCampaignIds() + campaignId
        val deleted = loadDeletedCampaignIds() - campaignId
        prefs.edit()
            .putStringSet("pending_sync_campaign_ids", next)
            .putStringSet("pending_deleted_campaign_ids", deleted)
            .apply()
    }

    fun clearCampaignPendingSync(campaignId: String) {
        if (campaignId.isBlank()) return
        val next = loadPendingCampaignIds() - campaignId
        prefs.edit().putStringSet("pending_sync_campaign_ids", next).apply()
    }

    fun loadDeletedCampaignIds(): Set<String> =
        prefs.getStringSet("pending_deleted_campaign_ids", emptySet())?.toSet() ?: emptySet()

    fun markCampaignDeletedPendingSync(campaignId: String) {
        if (campaignId.isBlank()) return
        val nextDeleted = loadDeletedCampaignIds() + campaignId
        val nextPending = loadPendingCampaignIds() - campaignId
        prefs.edit()
            .putStringSet("pending_deleted_campaign_ids", nextDeleted)
            .putStringSet("pending_sync_campaign_ids", nextPending)
            .apply()
    }

    fun clearCampaignDeletedPendingSync(campaignId: String) {
        if (campaignId.isBlank()) return
        val next = loadDeletedCampaignIds() - campaignId
        prefs.edit().putStringSet("pending_deleted_campaign_ids", next).apply()
    }
}

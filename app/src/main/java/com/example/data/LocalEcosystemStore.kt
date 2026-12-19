package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject

/**
 * Device-local persistence for ecosystem collections (Businesses, Community Records,
 * Private Health Vault, Private Vyavahar Diary) and Accessibility/UI Preferences
 * (Font Scale, Festival Theme, Low-Data Mode, Notification Reminders).
 */
class LocalEcosystemStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val secureApiKeyStore = SecureApiKeyStore(context)

    // --- UI & ACCESSIBILITY PREFERENCES ---
    fun loadFontScale(): Float = prefs.getFloat(KEY_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.35f)
    fun saveFontScale(scale: Float) {
        prefs.edit().putFloat(KEY_FONT_SCALE, scale.coerceIn(0.85f, 1.35f)).apply()
    }

    fun hasSavedFestivalTheme(): Boolean = prefs.contains(KEY_FESTIVAL_THEME)

    fun loadFestivalTheme(): FestivalTheme =
        FestivalTheme.fromRaw(prefs.getString(KEY_FESTIVAL_THEME, FestivalTheme.CLASSIC.name))

    fun saveFestivalTheme(theme: FestivalTheme) {
        prefs.edit().putString(KEY_FESTIVAL_THEME, theme.name).apply()
    }

    fun loadDarkTheme(defaultDark: Boolean): Boolean =
        if (prefs.contains(KEY_DARK_THEME)) prefs.getBoolean(KEY_DARK_THEME, defaultDark) else defaultDark

    fun saveDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    }

    fun loadLowDataMode(): Boolean = prefs.getBoolean(KEY_LOW_DATA, false)
    fun saveLowDataMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LOW_DATA, enabled).apply()
    }

    fun loadMorningReminders(): Boolean = prefs.getBoolean(KEY_REMINDERS, true)
    fun saveMorningReminders(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMINDERS, enabled).apply()
    }

    // --- BULLETIN NOTIFICATIONS: PER-USER LAST SEEN & DISMISSED PINNED ---
    fun loadLastSeenNoticeTimestamp(userKey: String): Long {
        val safeKey = KEY_LAST_SEEN_NOTICE_PREFIX + userKey.trim().ifBlank { "default" }
        return prefs.getLong(safeKey, 0L)
    }

    fun saveLastSeenNoticeTimestamp(userKey: String, timestampMillis: Long) {
        val safeKey = KEY_LAST_SEEN_NOTICE_PREFIX + userKey.trim().ifBlank { "default" }
        prefs.edit().putLong(safeKey, timestampMillis.coerceAtLeast(0L)).apply()
    }

    fun loadDismissedPinnedNoticeIds(userKey: String): Set<String> {
        val safeKey = KEY_DISMISSED_PINNED_PREFIX + userKey.trim().ifBlank { "default" }
        return prefs.getStringSet(safeKey, emptySet())?.toSet().orEmpty()
    }

    fun saveDismissedPinnedNoticeIds(userKey: String, ids: Set<String>) {
        val safeKey = KEY_DISMISSED_PINNED_PREFIX + userKey.trim().ifBlank { "default" }
        prefs.edit().putStringSet(safeKey, ids.toSet()).apply()
    }

    // --- SARTHI AI DIRECT GEMINI API KEY (ANDROID KEYSTORE AES-256-GCM ENCRYPTED) ---
    fun loadGeminiApiKey(): String = secureApiKeyStore.loadGeminiApiKey()
    fun saveGeminiApiKey(apiKey: String) = secureApiKeyStore.saveGeminiApiKey(apiKey)
    fun clearGeminiApiKey() = secureApiKeyStore.clearGeminiApiKey()

    fun loadGeminiModel(): String = prefs.getString(KEY_GEMINI_MODEL, "").orEmpty().trim()
    fun saveGeminiModel(modelName: String) {
        val cleaned = modelName.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_GEMINI_MODEL).apply()
        } else {
            prefs.edit().putString(KEY_GEMINI_MODEL, cleaned).apply()
        }
    }

    fun loadLastSyncedCloudApiKey(): String = prefs.getString(KEY_LAST_CLOUD_GEMINI_KEY_HASH, "").orEmpty()
    fun saveLastSyncedCloudApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove(KEY_LAST_CLOUD_GEMINI_KEY_HASH).apply()
        } else {
            prefs.edit().putString(KEY_LAST_CLOUD_GEMINI_KEY_HASH, cleaned.hashCode().toString()).apply()
        }
    }

    // --- GITHUB REPOSITORY SLUG (FOR DIRECT GITHUB RELEASES APK DOWNLOAD) ---
    fun loadGitHubRepo(): String {
        val raw = prefs.getString(KEY_GITHUB_REPO, "").orEmpty().trim()
        if (raw.isBlank() || LEGACY_PLACEHOLDER_GITHUB_REPOS.any { it.equals(raw, ignoreCase = true) }) {
            return DEFAULT_GITHUB_REPO
        }
        return raw
    }

    fun saveGitHubRepo(repoInput: String) {
        val cleaned = repoInput.trim()
        if (
            cleaned.isEmpty() ||
            LEGACY_PLACEHOLDER_GITHUB_REPOS.any { it.equals(cleaned, ignoreCase = true) } ||
            cleaned.equals(DEFAULT_GITHUB_REPO, ignoreCase = true)
        ) {
            prefs.edit().remove(KEY_GITHUB_REPO).apply()
        } else {
            prefs.edit().putString(KEY_GITHUB_REPO, cleaned).apply()
        }
    }

    // --- BUSINESSES ---
    fun loadBusinesses(): List<FamilyBusiness> = runCatching {
        val raw = prefs.getString(KEY_BUSINESSES, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val ratingsObj = o.optJSONObject("ratingsByUser")
                val ratingsMap = buildMap<String, Long> {
                    if (ratingsObj != null) {
                        val keys = ratingsObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val v = ratingsObj.optLong(k, 0L)
                            if (v in 1L..5L) put(k, v)
                        }
                    }
                }
                add(
                    FamilyBusiness(
                        id = o.optString("id"),
                        businessName = o.optString("businessName"),
                        subtitle = o.optString("subtitle"),
                        ownerName = o.optString("ownerName"),
                        category = o.optString("category", "Shops"),
                        description = o.optString("description"),
                        phone = o.optString("phone"),
                        whatsappNumber = o.optString("whatsappNumber"),
                        address = o.optString("address"),
                        city = o.optString("city"),
                        mapsUrl = o.optString("mapsUrl"),
                        lat = if (o.has("lat") && !o.isNull("lat")) o.optDouble("lat").takeIf { !it.isNaN() } else null,
                        lng = if (o.has("lng") && !o.isNull("lng")) o.optDouble("lng").takeIf { !it.isNaN() } else null,
                        createdByUserId = o.optString("createdByUserId"),
                        openingHours = o.optString("openingHours"),
                        website = o.optString("website"),
                        familyDiscount = o.optString("familyDiscount"),
                        logoUri = o.optString("logoUri"),
                        verified = o.optBoolean("verified", false),
                        experienceYears = o.optInt("experienceYears", 0).coerceIn(0, 100),
                        recommendations = o.optLong("recommendations", 0L),
                        ratingSum = o.optLong("ratingSum", 0L),
                        ratingCount = o.optLong("ratingCount", 0L),
                        ratingsByUser = ratingsMap
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveBusinesses(list: List<FamilyBusiness>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("businessName", b.businessName)
                    put("subtitle", b.subtitle)
                    put("ownerName", b.ownerName)
                    put("category", b.category)
                    put("description", b.description)
                    put("phone", b.phone)
                    put("whatsappNumber", b.whatsappNumber)
                    put("address", b.address)
                    put("city", b.city)
                    put("mapsUrl", b.mapsUrl)
                    if (b.lat != null && b.lng != null) {
                        put("lat", b.lat)
                        put("lng", b.lng)
                    }
                    put("createdByUserId", b.createdByUserId)
                    put("openingHours", b.openingHours)
                    put("website", b.website)
                    put("familyDiscount", b.familyDiscount)
                    put("logoUri", b.logoUri)
                    put("verified", b.verified)
                    put("experienceYears", b.experienceYears)
                    put("recommendations", b.recommendations)
                    put("ratingSum", b.ratingSum)
                    put("ratingCount", b.ratingCount)
                    put("ratingsByUser", JSONObject().apply {
                        b.ratingsByUser.forEach { (k, v) -> put(k, v) }
                    })
                }
            )
        }
        prefs.edit().putString(KEY_BUSINESSES, arr.toString()).apply()
    }

    // --- PER-USER SINGLE-VOTE LIKED BUSINESS IDS ---
    fun loadLikedBusinessIds(userKey: String): Set<String> {
        val safeKey = KEY_LIKED_BUSINESSES_PREFIX + userKey.trim().ifBlank { "default" }
        return prefs.getStringSet(safeKey, emptySet())?.toSet().orEmpty()
    }

    fun saveLikedBusinessIds(userKey: String, ids: Set<String>) {
        val safeKey = KEY_LIKED_BUSINESSES_PREFIX + userKey.trim().ifBlank { "default" }
        prefs.edit().putStringSet(safeKey, ids.toSet()).apply()
    }

    // --- PER-USER ONE-BLESSING-PER-POST LOCAL GUARD (BAL GOPAL) ---
    fun loadBlessedBalGokulIds(userKey: String): Set<String> {
        val safeKey = KEY_BLESSED_BAL_GOPAL_PREFIX + userKey.trim().ifBlank { "default" }
        return prefs.getStringSet(safeKey, emptySet())?.toSet().orEmpty()
    }

    fun saveBlessedBalGokulIds(userKey: String, ids: Set<String>) {
        val safeKey = KEY_BLESSED_BAL_GOPAL_PREFIX + userKey.trim().ifBlank { "default" }
        prefs.edit().putStringSet(safeKey, ids.toSet()).apply()
    }

    // --- HERITAGE / KULDEVI HERO & DELETED COMMUNITY RECORDS ---
    fun isKuldeviHeroDeleted(): Boolean = prefs.getBoolean(KEY_KULDEVI_HERO_DELETED, false)

    fun setKuldeviHeroDeleted(deleted: Boolean) {
        prefs.edit().putBoolean(KEY_KULDEVI_HERO_DELETED, deleted).apply()
    }

    fun loadDeletedCommunityRecordIds(): Set<String> =
        prefs.getStringSet(KEY_DELETED_COMMUNITY_IDS, emptySet())?.toSet().orEmpty()

    fun markCommunityRecordDeleted(recordId: String) {
        val cleaned = recordId.trim()
        if (cleaned.isEmpty()) return
        val next = loadDeletedCommunityRecordIds() + cleaned
        prefs.edit().putStringSet(KEY_DELETED_COMMUNITY_IDS, next).apply()
        val remaining = loadCommunityRecords().filterNot { it.id == cleaned }
        saveCommunityRecords(remaining)
    }

    fun clearCommunityRecordDeleted(recordId: String) {
        val cleaned = recordId.trim()
        if (cleaned.isEmpty()) return
        val current = loadDeletedCommunityRecordIds()
        if (cleaned in current) {
            prefs.edit().putStringSet(KEY_DELETED_COMMUNITY_IDS, current - cleaned).apply()
        }
    }

    // --- COMMUNITY RECORDS ---
    fun loadCommunityRecords(): List<CommunityRecord> = runCatching {
        val raw = prefs.getString(KEY_COMMUNITY, null) ?: return emptyList()
        val deletedIds = loadDeletedCommunityRecordIds()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val createdSeconds = o.optLong("createdAtSeconds", 0L)
                val createdNanos = o.optInt("createdAtNanos", 0)
                val blessedArr = o.optJSONArray("blessedBy")
                val blessedList = if (blessedArr == null) emptyList() else buildList {
                    for (j in 0 until blessedArr.length()) {
                        val s = blessedArr.optString(j).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
                val recId = o.optString("id")
                if (recId in deletedIds) continue
                add(
                    CommunityRecord(
                        id = recId,
                        moduleType = o.optString("moduleType", "HERITAGE_STORY"),
                        category = o.optString("category"),
                        title = o.optString("title"),
                        gujaratiTitle = o.optString("gujaratiTitle"),
                        subtitle = o.optString("subtitle"),
                        details = o.optString("details"),
                        location = o.optString("location"),
                        eventDate = o.optString("eventDate"),
                        publicContact = o.optString("publicContact"),
                        whatsappNumber = o.optString("whatsappNumber"),
                        amountOrSeats = o.optString("amountOrSeats"),
                        upiId = o.optString("upiId"),
                        photoUri = o.optString("photoUri"),
                        status = o.optString("status", "ACTIVE"),
                        verified = o.optBoolean("verified", false),
                        consentGiven = o.optBoolean("consentGiven", false),
                        blessedBy = blessedList,
                        createdBy = o.optString("createdBy"),
                        createdAt = if (createdSeconds > 0L) Timestamp(createdSeconds, createdNanos) else null
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveCommunityRecords(list: List<CommunityRecord>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("moduleType", r.moduleType)
                    put("category", r.category)
                    put("title", r.title)
                    put("gujaratiTitle", r.gujaratiTitle)
                    put("subtitle", r.subtitle)
                    put("details", r.details)
                    put("location", r.location)
                    put("eventDate", r.eventDate)
                    put("publicContact", r.publicContact)
                    put("whatsappNumber", r.whatsappNumber)
                    put("amountOrSeats", r.amountOrSeats)
                    put("upiId", r.upiId)
                    put("photoUri", r.photoUri)
                    put("status", r.status)
                    put("verified", r.verified)
                    put("consentGiven", r.consentGiven)
                    put("blessedBy", JSONArray().apply { r.blessedBy.forEach { put(it) } })
                    put("createdBy", r.createdBy)
                    r.createdAt?.let { ts ->
                        put("createdAtSeconds", ts.seconds)
                        put("createdAtNanos", ts.nanoseconds)
                    }
                }
            )
        }
        prefs.edit().putString(KEY_COMMUNITY, arr.toString()).apply()
    }

    // --- PRIVATE HEALTH VAULT ---
    fun loadHealthRecords(): List<HealthRecord> = runCatching {
        val raw = prefs.getString(KEY_HEALTH, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    HealthRecord(
                        id = o.optString("id"),
                        memberName = o.optString("memberName"),
                        recordType = o.optString("recordType", "REPORT"),
                        title = o.optString("title"),
                        doctorName = o.optString("doctorName"),
                        doctorPhone = o.optString("doctorPhone"),
                        bloodGroup = o.optString("bloodGroup", "UNKNOWN"),
                        recordDate = o.optString("recordDate"),
                        notes = o.optString("notes"),
                        attachmentUri = o.optString("attachmentUri")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveHealthRecords(list: List<HealthRecord>) {
        val arr = JSONArray()
        list.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("memberName", h.memberName)
                    put("recordType", h.recordType)
                    put("title", h.title)
                    put("doctorName", h.doctorName)
                    put("doctorPhone", h.doctorPhone)
                    put("bloodGroup", h.bloodGroup)
                    put("recordDate", h.recordDate)
                    put("notes", h.notes)
                    put("attachmentUri", h.attachmentUri)
                }
            )
        }
        prefs.edit().putString(KEY_HEALTH, arr.toString()).apply()
    }

    // --- PRIVATE VYAVAHAR DIARY ---
    fun loadVyavaharEntries(): List<VyavaharEntry> = runCatching {
        val raw = prefs.getString(KEY_VYAVAHAR, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    VyavaharEntry(
                        id = o.optString("id"),
                        eventName = o.optString("eventName"),
                        personName = o.optString("personName"),
                        entryDate = o.optString("entryDate"),
                        amount = o.optDouble("amount", 0.0),
                        transactionType = o.optString("transactionType", "GIVEN"),
                        notes = o.optString("notes")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveVyavaharEntries(list: List<VyavaharEntry>) {
        val arr = JSONArray()
        list.forEach { v ->
            arr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("eventName", v.eventName)
                    put("personName", v.personName)
                    put("entryDate", v.entryDate)
                    put("amount", v.amount)
                    put("transactionType", v.transactionType)
                    put("notes", v.notes)
                }
            )
        }
        prefs.edit().putString(KEY_VYAVAHAR, arr.toString()).apply()
    }

    // --- SMART NOTES ---
    fun loadSmartNotes(): List<SmartNote> = runCatching {
        val raw = prefs.getString(KEY_SMART_NOTES, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    SmartNote(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        content = o.optString("content"),
                        category = o.optString("category", "PERSONAL"),
                        pinned = o.optBoolean("pinned", false)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveSmartNotes(list: List<SmartNote>) {
        val arr = JSONArray()
        list.forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("content", n.content)
                    put("category", n.category)
                    put("pinned", n.pinned)
                }
            )
        }
        prefs.edit().putString(KEY_SMART_NOTES, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "bagla_parivar_ecosystem_store"
        private const val KEY_FONT_SCALE = "ui_font_scale"
        private const val KEY_FESTIVAL_THEME = "ui_festival_theme"
        private const val KEY_DARK_THEME = "ui_dark_theme"
        private const val KEY_LOW_DATA = "ui_low_data_mode"
        private const val KEY_REMINDERS = "ui_morning_reminders"
        private const val KEY_BUSINESSES = "eco_businesses_json"
        private const val KEY_LIKED_BUSINESSES_PREFIX = "eco_liked_businesses_"
        private const val KEY_BLESSED_BAL_GOPAL_PREFIX = "eco_blessed_bal_gopal_"
        private const val KEY_COMMUNITY = "eco_community_json"
        private const val KEY_DELETED_COMMUNITY_IDS = "eco_deleted_community_ids"
        private const val KEY_KULDEVI_HERO_DELETED = "heritage_kuldevi_hero_deleted"
        private const val KEY_HEALTH = "eco_health_json"
        private const val KEY_VYAVAHAR = "eco_vyavahar_json"
        private const val KEY_SMART_NOTES = "eco_smart_notes_json"
        private const val KEY_GITHUB_REPO = "github_apk_repo_slug"
        private const val KEY_GEMINI_MODEL = "bagla_gemini_model"
        private const val KEY_LAST_CLOUD_GEMINI_KEY_HASH = "bagla_gemini_cloud_key_sig"
        private const val KEY_LAST_SEEN_NOTICE_PREFIX = "bulletin_last_seen_ms_"
        private const val KEY_DISMISSED_PINNED_PREFIX = "bulletin_dismissed_pinned_"
        private val LEGACY_PLACEHOLDER_GITHUB_REPOS = setOf(
            "baglaparivar/android",
            "YOUR_GITHUB_USERNAME/YOUR_REPO_NAME"
        )
        const val DEFAULT_GITHUB_REPO = "navinbhaichaudhary108-pixel/BAGLA-PARIVAR-APP"
    }
}

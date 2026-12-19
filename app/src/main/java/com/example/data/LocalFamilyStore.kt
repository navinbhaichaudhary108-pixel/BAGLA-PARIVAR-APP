package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Device-local JSON storage backed by app-private SharedPreferences.
 * Used ONLY when the user chooses to open the app without Gmail (Local Mode),
 * ensuring zero unauthenticated Firestore requests while keeping all family data
 * persistent across restarts on the phone.
 */
class LocalFamilyStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasSavedLanguage(): Boolean =
        prefs.contains(KEY_LANGUAGE) || prefs.contains(KEY_LEGACY_LANGUAGE)

    fun loadLanguage(): AppLanguage {
        val raw = prefs.getString(KEY_LANGUAGE, null)
            ?: prefs.getString(KEY_LEGACY_LANGUAGE, null)
        return AppLanguage.fromCode(raw)
    }

    fun saveLanguage(language: AppLanguage) {
        prefs.edit()
            .putString(KEY_LANGUAGE, language.code)
            .putString(KEY_LEGACY_LANGUAGE, language.code)
            .apply()
    }

    private fun jsonArrayToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun stringListToJsonArray(items: List<String>): JSONArray {
        val arr = JSONArray()
        items.forEach { if (it.isNotBlank()) arr.put(it) }
        return arr
    }

    private fun jsonArrayToSiblings(arr: JSONArray?): List<SiblingEntry> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val cleanId = obj.optString("memberId").trim()
                val cleanName = obj.optString("name").trim()
                val rel = SiblingEntry.normalizeRelation(obj.optString("relation"))
                val mode = SiblingEntry.normalizeMode(obj.optString("mode"), cleanId, cleanName)
                val entry = SiblingEntry(
                    relation = rel,
                    mode = mode,
                    memberId = if (mode == SiblingEntry.MODE_TREE) cleanId else "",
                    name = cleanName,
                    orderIndex = obj.optInt("orderIndex", i)
                )
                if (entry.hasContent()) add(entry)
            }
        }
    }

    private fun siblingsToJsonArray(items: List<SiblingEntry>): JSONArray {
        val arr = JSONArray()
        items.filter { it.hasContent() }.forEachIndexed { idx, s ->
            arr.put(
                JSONObject().apply {
                    put("relation", SiblingEntry.normalizeRelation(s.relation))
                    put("mode", SiblingEntry.normalizeMode(s.mode, s.memberId, s.name))
                    put("memberId", s.memberId.trim())
                    put("name", s.name.trim())
                    put("orderIndex", idx)
                }
            )
        }
        return arr
    }

    private fun jsonToMember(obj: JSONObject): FamilyMember = FamilyMember(
        id = obj.optString("id"),
        fullName = obj.optString("fullName"),
        gujaratiName = obj.optString("gujaratiName"),
        nickname = obj.optString("nickname"),
        fatherName = obj.optString("fatherName"),
        motherName = obj.optString("motherName"),
        branchName = obj.optString("branchName", "મુખ્ય શાખા"),
        generation = obj.optLong("generation", 1L),
        gender = obj.optString("gender", "MALE"),
        fatherId = obj.optString("fatherId"),
        motherId = obj.optString("motherId"),
        spouseId = obj.optString("spouseId"),
        siblings = jsonArrayToSiblings(obj.optJSONArray("siblings")),
        birthDate = obj.optString("birthDate"),
        deathDate = obj.optString("deathDate"),
        maritalStatus = obj.optString("maritalStatus", "SINGLE"),
        anniversaryDate = obj.optString("anniversaryDate"),
        bloodGroup = obj.optString("bloodGroup", "UNKNOWN"),
        phone = obj.optString("phone"),
        secondaryPhone = obj.optString("secondaryPhone"),
        whatsappNumber = obj.optString("whatsappNumber"),
        email = obj.optString("email"),
        village = obj.optString("village"),
        city = obj.optString("city"),
        taluka = obj.optString("taluka"),
        district = obj.optString("district"),
        state = obj.optString("state", "Gujarat"),
        country = obj.optString("country", "India"),
        pinCode = obj.optString("pinCode"),
        currentLocation = obj.optString("currentLocation"),
        address = obj.optString("address"),
        permanentAddress = obj.optString("permanentAddress"),
        currentAddress = obj.optString("currentAddress"),
        education = obj.optString("education"),
        profession = obj.optString("profession"),
        designation = obj.optString("designation"),
        businessName = obj.optString("businessName"),
        emergencyContact = obj.optString("emergencyContact"),
        lastDonatedDate = obj.optString("lastDonatedDate"),
        donorAvailable = obj.optBoolean("donorAvailable", true),
        instagramId = obj.optString("instagramId"),
        facebookUrl = obj.optString("facebookUrl"),
        youtubeUrl = obj.optString("youtubeUrl"),
        linkedinUrl = obj.optString("linkedinUrl"),
        twitterUrl = obj.optString("twitterUrl"),
        telegramUsername = obj.optString("telegramUsername"),
        otherSocialLinks = obj.optString("otherSocialLinks"),
        profilePhotoUri = obj.optString("profilePhotoUri"),
        galleryUris = jsonArrayToStringList(obj.optJSONArray("galleryUris")),
        contributions = obj.optString("contributions"),
        healthNotes = obj.optString("healthNotes"),
        memberRole = obj.optString("memberRole", "FAMILY_MEMBER"),
        hideSensitiveDates = obj.optBoolean("hideSensitiveDates", false),
        approvalStatus = obj.optString("approvalStatus", "APPROVED"),
        memberCode = com.example.domain.BaglaIdSystem.normalizeMemberId(
            obj.optString("memberCode").ifBlank {
                com.example.domain.MemberRelationshipNotes.extractMemberCode(obj.optString("contributions"))
            }
        ),
        familyCode = obj.optString("familyCode")
    )

    private fun memberToJson(m: FamilyMember): JSONObject = JSONObject().apply {
        put("id", m.id)
        put("fullName", m.fullName)
        put("gujaratiName", m.gujaratiName)
        put("nickname", m.nickname)
        put("fatherName", m.fatherName)
        put("motherName", m.motherName)
        put("branchName", m.branchName)
        put("generation", m.generation)
        put("gender", m.gender)
        put("fatherId", m.fatherId)
        put("motherId", m.motherId)
        put("spouseId", m.spouseId)
        put("siblings", siblingsToJsonArray(m.siblings))
        put("birthDate", m.birthDate)
        put("deathDate", m.deathDate)
        put("maritalStatus", m.maritalStatus)
        put("anniversaryDate", m.anniversaryDate)
        put("bloodGroup", m.bloodGroup)
        put("phone", m.phone)
        put("secondaryPhone", m.secondaryPhone)
        put("whatsappNumber", m.whatsappNumber)
        put("email", m.email)
        put("village", m.village)
        put("city", m.city)
        put("taluka", m.taluka)
        put("district", m.district)
        put("state", m.state)
        put("country", m.country)
        put("pinCode", m.pinCode)
        put("currentLocation", m.currentLocation)
        put("address", m.address)
        put("permanentAddress", m.permanentAddress)
        put("currentAddress", m.currentAddress)
        put("education", m.education)
        put("profession", m.profession)
        put("designation", m.designation)
        put("businessName", m.businessName)
        put("emergencyContact", m.emergencyContact)
        put("lastDonatedDate", m.lastDonatedDate)
        put("donorAvailable", m.donorAvailable)
        put("instagramId", m.instagramId)
        put("facebookUrl", m.facebookUrl)
        put("youtubeUrl", m.youtubeUrl)
        put("linkedinUrl", m.linkedinUrl)
        put("twitterUrl", m.twitterUrl)
        put("telegramUsername", m.telegramUsername)
        put("otherSocialLinks", m.otherSocialLinks)
        put("profilePhotoUri", m.profilePhotoUri)
        put("galleryUris", stringListToJsonArray(m.galleryUris))
        put("contributions", m.contributions)
        put("healthNotes", m.healthNotes)
        put("memberRole", m.memberRole)
        put("hideSensitiveDates", m.hideSensitiveDates)
        put("approvalStatus", m.approvalStatus)
        put("memberCode", m.memberCode)
        put("familyCode", m.familyCode)
    }

    fun loadMembers(): List<FamilyMember> = runCatching {
        val raw = prefs.getString(KEY_MEMBERS, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                add(jsonToMember(arr.getJSONObject(i)))
            }
        }
    }.getOrDefault(emptyList())

    fun saveMembers(members: List<FamilyMember>) {
        val arr = JSONArray()
        members.forEach { arr.put(memberToJson(it)) }
        prefs.edit().putString(KEY_MEMBERS, arr.toString()).apply()
    }

    fun loadMemberOverrides(): Map<String, FamilyMember> = runCatching {
        val raw = prefs.getString(KEY_MEMBER_OVERRIDES, null) ?: return emptyMap()
        val arr = JSONArray(raw)
        buildMap {
            for (i in 0 until arr.length()) {
                val m = jsonToMember(arr.getJSONObject(i))
                if (m.id.isNotBlank()) put(m.id, m)
            }
        }
    }.getOrDefault(emptyMap())

    fun saveMemberOverrides(overrides: Map<String, FamilyMember>) {
        val arr = JSONArray()
        overrides.values.forEach { m ->
            if (m.id.isNotBlank()) arr.put(memberToJson(m))
        }
        prefs.edit().putString(KEY_MEMBER_OVERRIDES, arr.toString()).apply()
    }

    fun loadDeletedMemberIds(): Set<String> =
        prefs.getStringSet(KEY_DELETED_MEMBER_IDS, emptySet())
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            .orEmpty()

    fun saveDeletedMemberIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_DELETED_MEMBER_IDS, ids.filter { it.isNotBlank() }.toSet()).apply()
    }

    private fun jsonToFamilyProfile(obj: JSONObject): FamilyProfile = FamilyProfile(
        id = obj.optString("id"),
        familyName = obj.optString("familyName"),
        gujaratiFamilyName = obj.optString("gujaratiFamilyName"),
        logoUri = obj.optString("logoUri"),
        coverPhotoUri = obj.optString("coverPhotoUri"),
        introduction = obj.optString("introduction"),
        mainVillage = obj.optString("mainVillage"),
        currentLocation = obj.optString("currentLocation"),
        history = obj.optString("history"),
        achievements = obj.optString("achievements"),
        contactInfo = obj.optString("contactInfo"),
        branchDetails = obj.optString("branchDetails"),
        galleryUris = jsonArrayToStringList(obj.optJSONArray("galleryUris")),
        familyCode = obj.optString("familyCode"),
        profileLevel = obj.optString("profileLevel", FamilyProfile.PROFILE_LEVEL_SUB_FAMILY),
        mainBranchName = obj.optString("mainBranchName"),
        parentProfileId = obj.optString("parentProfileId"),
        subFamilyCode = obj.optString("subFamilyCode"),
        linkStatus = obj.optString("linkStatus", FamilyProfile.LINK_STATUS_LINKED),
        parentAncestorMemberId = obj.optString("parentAncestorMemberId"),
        parentAncestorName = obj.optString("parentAncestorName"),
        headMemberId = obj.optString("headMemberId"),
        headMemberName = obj.optString("headMemberName"),
        ancestorClues = obj.optString("ancestorClues")
    )

    private fun familyProfileToJson(p: FamilyProfile): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("familyName", p.familyName)
        put("gujaratiFamilyName", p.gujaratiFamilyName)
        put("logoUri", p.logoUri)
        put("coverPhotoUri", p.coverPhotoUri)
        put("introduction", p.introduction)
        put("mainVillage", p.mainVillage)
        put("currentLocation", p.currentLocation)
        put("history", p.history)
        put("achievements", p.achievements)
        put("contactInfo", p.contactInfo)
        put("branchDetails", p.branchDetails)
        put("galleryUris", stringListToJsonArray(p.galleryUris))
        put("familyCode", p.familyCode)
        put("profileLevel", p.profileLevel)
        put("mainBranchName", p.mainBranchName)
        put("parentProfileId", p.parentProfileId)
        put("subFamilyCode", p.subFamilyCode)
        put("linkStatus", p.linkStatus)
        put("parentAncestorMemberId", p.parentAncestorMemberId)
        put("parentAncestorName", p.parentAncestorName)
        put("headMemberId", p.headMemberId)
        put("headMemberName", p.headMemberName)
        put("ancestorClues", p.ancestorClues)
    }

    fun loadFamilyProfiles(): List<FamilyProfile> = runCatching {
        val raw = prefs.getString(KEY_FAMILY_PROFILES, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                add(jsonToFamilyProfile(arr.getJSONObject(i)))
            }
        }
    }.getOrDefault(emptyList())

    fun saveFamilyProfiles(profiles: List<FamilyProfile>) {
        val arr = JSONArray()
        profiles.forEach { arr.put(familyProfileToJson(it)) }
        prefs.edit().putString(KEY_FAMILY_PROFILES, arr.toString()).apply()
    }

    fun loadFamilyProfileOverrides(): Map<String, FamilyProfile> = runCatching {
        val raw = prefs.getString(KEY_FAMILY_PROFILE_OVERRIDES, null) ?: return emptyMap()
        val arr = JSONArray(raw)
        buildMap {
            for (i in 0 until arr.length()) {
                val p = jsonToFamilyProfile(arr.getJSONObject(i))
                if (p.id.isNotBlank()) put(p.id, p)
            }
        }
    }.getOrDefault(emptyMap())

    fun saveFamilyProfileOverrides(overrides: Map<String, FamilyProfile>) {
        val arr = JSONArray()
        overrides.values.forEach { p ->
            if (p.id.isNotBlank()) arr.put(familyProfileToJson(p))
        }
        prefs.edit().putString(KEY_FAMILY_PROFILE_OVERRIDES, arr.toString()).apply()
    }

    fun loadDeletedFamilyProfileIds(): Set<String> =
        prefs.getStringSet(KEY_DELETED_FAMILY_PROFILE_IDS, emptySet())
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            .orEmpty()

    fun saveDeletedFamilyProfileIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_DELETED_FAMILY_PROFILE_IDS, ids.filter { it.isNotBlank() }.toSet()).apply()
    }

    fun loadActivityLogs(): List<ActivityLog> = runCatching {
        val raw = prefs.getString(KEY_ACTIVITY_LOGS, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    ActivityLog(
                        id = obj.optString("id"),
                        action = obj.optString("action"),
                        summary = obj.optString("summary"),
                        actorName = obj.optString("actorName"),
                        actorRole = obj.optString("actorRole", "FAMILY_MEMBER")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveActivityLogs(logs: List<ActivityLog>) {
        val arr = JSONArray()
        logs.take(50).forEach { log ->
            arr.put(
                JSONObject().apply {
                    put("id", log.id)
                    put("action", log.action)
                    put("summary", log.summary)
                    put("actorName", log.actorName)
                    put("actorRole", log.actorRole)
                }
            )
        }
        prefs.edit().putString(KEY_ACTIVITY_LOGS, arr.toString()).apply()
    }

    fun loadEvents(): List<FamilyEvent> = runCatching {
        val raw = prefs.getString(KEY_EVENTS, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val rsvpMap = mutableMapOf<String, String>()
                val rsvpObj = obj.optJSONObject("rsvpByUser")
                if (rsvpObj != null) {
                    val keys = rsvpObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        rsvpMap[k] = rsvpObj.optString(k)
                    }
                }
                add(
                    FamilyEvent(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        gujaratiTitle = obj.optString("gujaratiTitle"),
                        category = obj.optString("category", "EVENT"),
                        eventDate = obj.optString("eventDate"),
                        location = obj.optString("location"),
                        description = obj.optString("description"),
                        attachmentUri = obj.optString("attachmentUri"),
                        rsvpYes = obj.optLong("rsvpYes", 0L),
                        rsvpNo = obj.optLong("rsvpNo", 0L),
                        rsvpMaybe = obj.optLong("rsvpMaybe", 0L),
                        myRsvp = obj.optString("myRsvp"),
                        rsvpByUser = rsvpMap
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveEvents(events: List<FamilyEvent>) {
        val arr = JSONArray()
        events.forEach { ev ->
            arr.put(
                JSONObject().apply {
                    put("id", ev.id)
                    put("title", ev.title)
                    put("gujaratiTitle", ev.gujaratiTitle)
                    put("category", ev.category)
                    put("eventDate", ev.eventDate)
                    put("location", ev.location)
                    put("description", ev.description)
                    put("attachmentUri", ev.attachmentUri)
                    put("rsvpYes", ev.rsvpYes)
                    put("rsvpNo", ev.rsvpNo)
                    put("rsvpMaybe", ev.rsvpMaybe)
                    put("myRsvp", ev.myRsvp)
                    put("rsvpByUser", JSONObject(ev.rsvpByUser))
                }
            )
        }
        prefs.edit().putString(KEY_EVENTS, arr.toString()).apply()
    }

    fun loadGallery(): List<GalleryItem> = runCatching {
        val raw = prefs.getString(KEY_GALLERY, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    GalleryItem(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        albumName = obj.optString("albumName"),
                        photoUri = obj.optString("photoUri"),
                        capturedDate = obj.optString("capturedDate"),
                        notes = obj.optString("notes")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveGallery(items: List<GalleryItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("albumName", item.albumName)
                    put("photoUri", item.photoUri)
                    put("capturedDate", item.capturedDate)
                    put("notes", item.notes)
                }
            )
        }
        prefs.edit().putString(KEY_GALLERY, arr.toString()).apply()
    }

    fun exportBackupJson(
        members: List<FamilyMember>,
        profiles: List<FamilyProfile>,
        events: List<FamilyEvent>,
        gallery: List<GalleryItem>
    ): String {
        val root = JSONObject().apply {
            put("app", "BAGLA PARIVAR")
            put("version", "1.2.0")
            put("memberCount", members.size)
            put("familyProfileCount", profiles.size)
            put("eventCount", events.size)
            put("galleryCount", gallery.size)
            put("members", JSONArray().apply {
                members.forEach { m ->
                    put(
                        JSONObject().apply {
                            put("memberCode", m.memberCode)
                            put("familyCode", m.familyCode)
                            put("fullName", m.fullName)
                            put("gujaratiName", m.gujaratiName)
                            put("branchName", m.branchName)
                            put("generation", m.generation)
                            put("gender", m.gender)
                            put("birthDate", m.birthDate)
                            put("deathDate", m.deathDate)
                            put("bloodGroup", m.bloodGroup)
                            put("phone", m.phone)
                            put("village", m.village)
                            put("city", m.city)
                            put("district", m.district)
                            put("state", m.state)
                            put("education", m.education)
                            put("profession", m.profession)
                            put("businessName", m.businessName)
                        }
                    )
                }
            })
            put("familyProfiles", JSONArray().apply {
                profiles.forEach { p ->
                    put(
                        JSONObject().apply {
                            put("familyCode", p.familyCode)
                            put("familyName", p.familyName)
                            put("gujaratiFamilyName", p.gujaratiFamilyName)
                            put("mainVillage", p.mainVillage)
                            put("currentLocation", p.currentLocation)
                            put("introduction", p.introduction)
                        }
                    )
                }
            })
        }
        return root.toString(2)
    }

    fun loadIdRegistryStateJson(): String? = prefs.getString(KEY_ID_REGISTRY_STATE, null)

    fun saveIdRegistryStateJson(json: String) {
        prefs.edit().putString(KEY_ID_REGISTRY_STATE, json).apply()
    }

    companion object {
        private const val PREFS_NAME = "bagla_parivar_local_store"
        private const val KEY_LOCAL_MODE = "local_mode_enabled"
        private const val KEY_LANGUAGE = "bagla_app_lang"
        private const val KEY_LEGACY_LANGUAGE = "preferred_language"
        private const val KEY_MEMBERS = "local_members_json"
        private const val KEY_MEMBER_OVERRIDES = "local_member_overrides_json"
        private const val KEY_DELETED_MEMBER_IDS = "local_deleted_member_ids"
        private const val KEY_FAMILY_PROFILES = "local_family_profiles_json"
        private const val KEY_FAMILY_PROFILE_OVERRIDES = "local_family_profile_overrides_json"
        private const val KEY_DELETED_FAMILY_PROFILE_IDS = "local_deleted_family_profile_ids"
        private const val KEY_ACTIVITY_LOGS = "local_activity_logs_json"
        private const val KEY_EVENTS = "local_events_json"
        private const val KEY_GALLERY = "local_gallery_json"
        private const val KEY_ID_REGISTRY_STATE = "bagla_id_registry_state_json"
        private const val KEY_PERSONAL_USER_NAME = "personal_greeting_user_name"

        fun loadAppLanguage(context: Context): AppLanguage {
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val raw = sp.getString(KEY_LANGUAGE, null) ?: sp.getString(KEY_LEGACY_LANGUAGE, null)
            return AppLanguage.fromCode(raw)
        }

        fun saveAppLanguage(context: Context, language: AppLanguage) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANGUAGE, language.code)
                .putString(KEY_LEGACY_LANGUAGE, language.code)
                .apply()
        }

        fun loadPersonalUserName(context: Context): String =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_PERSONAL_USER_NAME, "")
                .orEmpty()
                .trim()

        fun savePersonalUserName(context: Context, name: String) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_PERSONAL_USER_NAME, name.trim())
                .apply()
        }

        fun isLocalModeEnabled(context: Context): Boolean =
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_LOCAL_MODE, false)

        fun setLocalModeEnabled(context: Context, enabled: Boolean) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_LOCAL_MODE, enabled)
                .apply()
        }
    }
}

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

    fun loadLanguage(): AppLanguage =
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.GUJARATI.code))

    fun saveLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun loadMembers(): List<FamilyMember> = runCatching {
        val raw = prefs.getString(KEY_MEMBERS, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    FamilyMember(
                        id = obj.optString("id"),
                        fullName = obj.optString("fullName"),
                        gujaratiName = obj.optString("gujaratiName"),
                        branchName = obj.optString("branchName", "મુખ્ય શાખા"),
                        generation = obj.optLong("generation", 1L),
                        gender = obj.optString("gender", "MALE"),
                        fatherId = obj.optString("fatherId"),
                        motherId = obj.optString("motherId"),
                        spouseId = obj.optString("spouseId"),
                        birthDate = obj.optString("birthDate"),
                        anniversaryDate = obj.optString("anniversaryDate"),
                        bloodGroup = obj.optString("bloodGroup", "UNKNOWN"),
                        phone = obj.optString("phone"),
                        address = obj.optString("address"),
                        city = obj.optString("city"),
                        education = obj.optString("education"),
                        profession = obj.optString("profession"),
                        businessName = obj.optString("businessName"),
                        healthNotes = obj.optString("healthNotes"),
                        approvalStatus = obj.optString("approvalStatus", "APPROVED")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveMembers(members: List<FamilyMember>) {
        val arr = JSONArray()
        members.forEach { m ->
            arr.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("fullName", m.fullName)
                    put("gujaratiName", m.gujaratiName)
                    put("branchName", m.branchName)
                    put("generation", m.generation)
                    put("gender", m.gender)
                    put("fatherId", m.fatherId)
                    put("motherId", m.motherId)
                    put("spouseId", m.spouseId)
                    put("birthDate", m.birthDate)
                    put("anniversaryDate", m.anniversaryDate)
                    put("bloodGroup", m.bloodGroup)
                    put("phone", m.phone)
                    put("address", m.address)
                    put("city", m.city)
                    put("education", m.education)
                    put("profession", m.profession)
                    put("businessName", m.businessName)
                    put("healthNotes", m.healthNotes)
                    put("approvalStatus", m.approvalStatus)
                }
            )
        }
        prefs.edit().putString(KEY_MEMBERS, arr.toString()).apply()
    }

    fun loadEvents(): List<FamilyEvent> = runCatching {
        val raw = prefs.getString(KEY_EVENTS, null) ?: return emptyList()
        val arr = JSONArray(raw)
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                add(
                    FamilyEvent(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        gujaratiTitle = obj.optString("gujaratiTitle"),
                        category = obj.optString("category", "EVENT"),
                        eventDate = obj.optString("eventDate"),
                        location = obj.optString("location"),
                        description = obj.optString("description"),
                        attachmentUri = obj.optString("attachmentUri")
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

    companion object {
        private const val PREFS_NAME = "bagla_parivar_local_store"
        private const val KEY_LOCAL_MODE = "local_mode_enabled"
        private const val KEY_LANGUAGE = "preferred_language"
        private const val KEY_MEMBERS = "local_members_json"
        private const val KEY_EVENTS = "local_events_json"
        private const val KEY_GALLERY = "local_gallery_json"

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

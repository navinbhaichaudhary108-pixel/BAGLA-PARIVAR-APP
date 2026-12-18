package com.example.firebase

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.data.AppRelease
import com.example.data.CommunityRecord
import com.example.data.FamilyAccessMember
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.GLOBAL_FAMILY_ID
import com.example.data.SiblingEntry
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/**
 * Official Cloud Firestore REST API v1 Fallback Client.
 *
 * When the Firebase Android Firestore SDK's gRPC transport reports `[UNAVAILABLE]` or
 * `Failed to get document because the client is offline`, this client performs authenticated
 * HTTPS REST calls directly against:
 * `https://firestore.googleapis.com/v1/projects/{projectId}/databases/{databaseId}/documents/...`
 * using the signed-in Google user's live Firebase ID token (`Authorization: Bearer <token>`).
 *
 * Automatically resolves `(default)` for custom Firebase projects (e.g., `bagla-parivar-c8a40`)
 * and the configured named database for AI Studio's provisioned project.
 */
class FirestoreRestFallbackClient(
    private val context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun resolveProjectId(): String {
        val fromApp = runCatching { FirebaseApp.getInstance().options.projectId }.getOrNull()
            ?.trim()
            .orEmpty()
        return if (fromApp.isNotBlank()) fromApp else DEFAULT_FALLBACK_PROJECT_ID
    }

    private fun resolveDatabaseId(projectId: String): String =
        resolveEffectiveFirestoreDatabaseId(context, projectId)

    private fun documentsBaseUrl(): String {
        val projectId = resolveProjectId()
        val databaseId = resolveDatabaseId(projectId)
        return "https://firestore.googleapis.com/v1/projects/${Uri.encode(projectId)}/databases/${Uri.encode(databaseId)}/documents"
    }

    private suspend fun requireIdToken(forceRefresh: Boolean = false): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Firebase Auth session is not active. Please sign in with Google.")
        val tokenResult = user.getIdToken(forceRefresh).await()
        return tokenResult.token?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Failed to obtain Firebase Auth ID token.")
    }

    private suspend fun executeRestRequest(
        method: String,
        url: String,
        bodyJson: String? = null,
        allow404: Boolean = false
    ): JSONObject? = withContext(Dispatchers.IO) {
        var token = requireIdToken(forceRefresh = false)
        var attempt = 0
        while (attempt < 2) {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")

            when (method) {
                "GET" -> reqBuilder.get()
                "DELETE" -> reqBuilder.delete()
                "PATCH" -> reqBuilder.patch((bodyJson ?: "{}").toRequestBody(jsonMediaType))
                "POST" -> reqBuilder.post((bodyJson ?: "{}").toRequestBody(jsonMediaType))
                else -> error("Unsupported HTTP method: $method")
            }

            httpClient.newCall(reqBuilder.build()).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (response.code == 401 && attempt == 0) {
                    token = requireIdToken(forceRefresh = true)
                    attempt++
                    return@use
                }
                if (response.code == 404 && allow404) {
                    return@withContext null
                }
                if (!response.isSuccessful) {
                    val errorMsg = extractRestErrorMessage(response.code, rawBody)
                    Log.w(TAG, "Firestore REST $method $url failed (${response.code}): $errorMsg")
                    throw IllegalStateException(errorMsg)
                }
                if (rawBody.isBlank()) return@withContext JSONObject()
                return@withContext JSONObject(rawBody)
            }
        }
        throw IllegalStateException("[UNAUTHENTICATED] Unable to refresh Firebase Auth token.")
    }

    private fun extractRestErrorMessage(httpCode: Int, rawBody: String): String {
        return runCatching {
            val root = JSONObject(rawBody)
            val errObj = root.optJSONObject("error")
            val status = errObj?.optString("status").orEmpty().ifBlank { "HTTP_$httpCode" }
            val message = errObj?.optString("message").orEmpty().ifBlank { rawBody.take(200) }
            "[$status] $message"
        }.getOrElse {
            "[HTTP_$httpCode] ${rawBody.take(200).ifBlank { "Firestore REST request failed" }}"
        }
    }

    /**
     * Lists all documents in a relative Firestore collection path (e.g. `families/bagla_parivar_global/members`).
     */
    suspend fun listCollectionDocuments(collectionPath: String): List<Pair<String, Map<String, Any?>>> {
        val base = documentsBaseUrl()
        val results = mutableListOf<Pair<String, Map<String, Any?>>>()
        var pageToken: String? = null

        do {
            val url = buildString {
                append("$base/$collectionPath?pageSize=300")
                if (!pageToken.isNullOrBlank()) {
                    append("&pageToken=${Uri.encode(pageToken)}")
                }
            }
            val json = executeRestRequest("GET", url, allow404 = true) ?: break
            val docs = json.optJSONArray("documents")
            if (docs != null) {
                for (i in 0 until docs.length()) {
                    val docObj = docs.optJSONObject(i) ?: continue
                    val fullName = docObj.optString("name")
                    val docId = fullName.substringAfterLast("/")
                    if (docId.isBlank()) continue
                    val fieldsObj = docObj.optJSONObject("fields") ?: JSONObject()
                    results += docId to decodeFieldsMap(fieldsObj)
                }
            }
            pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() }
        } while (!pageToken.isNullOrBlank() && results.size < 2000)

        return results
    }

    /**
     * Gets a single Firestore document by relative path, returning null if 404.
     */
    suspend fun getDocument(documentPath: String): Map<String, Any?>? {
        val url = "${documentsBaseUrl()}/$documentPath"
        val json = executeRestRequest("GET", url, allow404 = true) ?: return null
        val fieldsObj = json.optJSONObject("fields") ?: JSONObject()
        return decodeFieldsMap(fieldsObj)
    }

    /**
     * Upserts or partially updates a Firestore document via REST PATCH.
     * When `mergeFields` is true, passes `updateMask.fieldPaths` so existing fields are preserved.
     */
    suspend fun patchDocument(
        documentPath: String,
        fields: Map<String, Any?>,
        mergeFields: Boolean = false
    ) {
        val url = buildString {
            append("${documentsBaseUrl()}/$documentPath")
            if (mergeFields && fields.isNotEmpty()) {
                val queryParams = fields.keys.joinToString("&") { key ->
                    "updateMask.fieldPaths=${Uri.encode(key)}"
                }
                append("?$queryParams")
            }
        }
        val body = JSONObject().apply {
            put("fields", encodeFieldsMap(fields))
        }
        executeRestRequest("PATCH", url, body.toString())
    }

    /**
     * Deletes a Firestore document via REST DELETE.
     */
    suspend fun deleteDocument(documentPath: String) {
        val url = "${documentsBaseUrl()}/$documentPath"
        executeRestRequest("DELETE", url, allow404 = true)
    }

    // --- GLOBAL BAGLA PARIVAR HIGH-LEVEL REST OPERATIONS ---

    suspend fun ensureGlobalFamilyAndAccessRest(
        userId: String,
        displayName: String,
        email: String?,
        isBootstrappedAdmin: Boolean
    ) {
        val nowIso = currentUtcIsoTimestamp()
        val safeName = displayName.trim().ifBlank { "Bagla Member" }.take(100)
        val safeEmail = email?.trim()?.take(160).orEmpty()
        val desiredRole = if (isBootstrappedAdmin) "SUPER_ADMIN" else "FAMILY_MEMBER"

        // Ensure user profile doc
        val existingUser = runCatching { getDocument("users/$userId") }.getOrNull()
        if (existingUser == null) {
            patchDocument(
                documentPath = "users/$userId",
                fields = buildMap {
                    put("userId", userId)
                    put("displayName", safeName)
                    if (safeEmail.isNotBlank()) put("email", safeEmail)
                    put("preferredLanguage", "gu")
                    put("activeFamilyId", GLOBAL_FAMILY_ID)
                    put("createdAt", RestTimestamp(nowIso))
                    put("updatedAt", RestTimestamp(nowIso))
                }
            )
        }

        // Ensure global workspace doc
        val existingGlobal = runCatching { getDocument("families/$GLOBAL_FAMILY_ID") }.getOrNull()
        if (existingGlobal == null) {
            patchDocument(
                documentPath = "families/$GLOBAL_FAMILY_ID",
                fields = mapOf(
                    "familyName" to "Global Bagla Parivar",
                    "gujaratiFamilyName" to "ગ્લોબલ બગલા પરિવાર",
                    "joinCode" to "GLOBAL",
                    "createdBy" to userId,
                    "village" to "",
                    "createdAt" to RestTimestamp(nowIso),
                    "updatedAt" to RestTimestamp(nowIso)
                )
            )
        }

        // Ensure member access doc
        val existingAccess = runCatching {
            getDocument("families/$GLOBAL_FAMILY_ID/members_access/$userId")
        }.getOrNull()
        if (existingAccess == null) {
            val initialStatus = if (isBootstrappedAdmin) "APPROVED" else "PENDING"
            patchDocument(
                documentPath = "families/$GLOBAL_FAMILY_ID/members_access/$userId",
                fields = mapOf(
                    "uid" to userId,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "role" to desiredRole,
                    "status" to initialStatus,
                    "isApproved" to isBootstrappedAdmin,
                    "joinCode" to "GLOBAL",
                    "joinedAt" to RestTimestamp(nowIso),
                    "updatedAt" to RestTimestamp(nowIso)
                )
            )
        }
    }

    suspend fun listGlobalMembers(): List<FamilyMember> =
        listCollectionDocuments("families/$GLOBAL_FAMILY_ID/members")
            .map { (id, fields) -> mapToFamilyMember(id, fields) }
            .sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() })

    suspend fun listGlobalEvents(expectedUid: String): List<FamilyEvent> =
        listCollectionDocuments("families/$GLOBAL_FAMILY_ID/events")
            .map { (id, fields) ->
                val evt = mapToFamilyEvent(id, fields)
                val userChoice = evt.rsvpByUser[expectedUid]
                if (userChoice != null) evt.copy(myRsvp = userChoice) else evt
            }
            .sortedByDescending { it.eventDate }

    suspend fun listGlobalBusinesses(): List<FamilyBusiness> =
        listCollectionDocuments("families/$GLOBAL_FAMILY_ID/businesses")
            .map { (id, fields) -> mapToFamilyBusiness(id, fields) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }

    suspend fun listGlobalBulletins(): List<CommunityRecord> =
        listCollectionDocuments("families/$GLOBAL_FAMILY_ID/bulletins")
            .map { (id, fields) -> mapToCommunityRecord(id, fields) }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }

    suspend fun listGlobalPublishedReleases(): List<AppRelease> =
        listCollectionDocuments("families/$GLOBAL_FAMILY_ID/releases")
            .map { (id, fields) -> mapToAppRelease(id, fields) }
            .filter { it.releaseStatus == "PUBLISHED" }
            .sortedByDescending { it.versionCode }

    suspend fun listGlobalAccessMembers(): List<FamilyAccessMember> =
        listCollectionDocuments("families/$GLOBAL_FAMILY_ID/members_access")
            .map { (id, fields) -> mapToAccessMember(id, fields) }
            .sortedBy { it.displayName.lowercase() }

    suspend fun getMyGlobalAccessMember(uid: String): FamilyAccessMember? {
        val fields = getDocument("families/$GLOBAL_FAMILY_ID/members_access/$uid") ?: return null
        return mapToAccessMember(uid, fields)
    }

    // --- TYPED DOCUMENT MAPPERS ---

    private fun mapToFamilyMember(id: String, f: Map<String, Any?>): FamilyMember = FamilyMember(
        id = id,
        fullName = f.str("fullName"),
        gujaratiName = f.str("gujaratiName"),
        nickname = f.str("nickname"),
        fatherName = f.str("fatherName"),
        motherName = f.str("motherName"),
        branchName = f.str("branchName", "મુખ્ય શાખા"),
        generation = f.lng("generation", 1L),
        gender = f.str("gender", "MALE"),
        fatherId = f.str("fatherId"),
        motherId = f.str("motherId"),
        spouseId = f.str("spouseId"),
        siblings = f.siblingList("siblings"),
        birthDate = f.str("birthDate"),
        deathDate = f.str("deathDate"),
        maritalStatus = f.str("maritalStatus", "SINGLE"),
        anniversaryDate = f.str("anniversaryDate"),
        bloodGroup = f.str("bloodGroup", "UNKNOWN"),
        phone = f.str("phone"),
        secondaryPhone = f.str("secondaryPhone"),
        whatsappNumber = f.str("whatsappNumber"),
        email = f.str("email"),
        village = f.str("village"),
        city = f.str("city"),
        taluka = f.str("taluka"),
        district = f.str("district"),
        state = f.str("state", "Gujarat"),
        country = f.str("country", "India"),
        pinCode = f.str("pinCode"),
        currentLocation = f.str("currentLocation"),
        address = f.str("address"),
        permanentAddress = f.str("permanentAddress"),
        currentAddress = f.str("currentAddress"),
        education = f.str("education"),
        profession = f.str("profession"),
        designation = f.str("designation"),
        businessName = f.str("businessName"),
        emergencyContact = f.str("emergencyContact"),
        lastDonatedDate = f.str("lastDonatedDate"),
        donorAvailable = f.bool("donorAvailable", true),
        instagramId = f.str("instagramId"),
        facebookUrl = f.str("facebookUrl"),
        youtubeUrl = f.str("youtubeUrl"),
        linkedinUrl = f.str("linkedinUrl"),
        twitterUrl = f.str("twitterUrl"),
        telegramUsername = f.str("telegramUsername"),
        otherSocialLinks = f.str("otherSocialLinks"),
        profilePhotoUri = f.str("profilePhotoUri"),
        galleryUris = f.strList("galleryUris"),
        contributions = f.str("contributions"),
        healthNotes = f.str("healthNotes"),
        memberRole = f.str("memberRole", "FAMILY_MEMBER"),
        hideSensitiveDates = f.bool("hideSensitiveDates", false),
        approvalStatus = f.str("approvalStatus", "APPROVED"),
        memberCode = com.example.domain.BaglaIdSystem.normalizeMemberId(
            f.str("memberCode").ifBlank {
                com.example.domain.MemberRelationshipNotes.extractMemberCode(f.str("contributions"))
            }
        ),
        familyCode = f.str("familyCode"),
        createdBy = f.str("createdBy"),
        createdAt = f.ts("createdAt"),
        updatedAt = f.ts("updatedAt")
    )

    private fun mapToFamilyEvent(id: String, f: Map<String, Any?>): FamilyEvent = FamilyEvent(
        id = id,
        title = f.str("title"),
        gujaratiTitle = f.str("gujaratiTitle"),
        category = f.str("category", "EVENT"),
        eventDate = f.str("eventDate"),
        location = f.str("location"),
        description = f.str("description"),
        attachmentUri = f.str("attachmentUri"),
        rsvpYes = f.lng("rsvpYes", 0L),
        rsvpNo = f.lng("rsvpNo", 0L),
        rsvpMaybe = f.lng("rsvpMaybe", 0L),
        myRsvp = f.str("myRsvp"),
        rsvpByUser = f.strMap("rsvpByUser"),
        createdBy = f.str("createdBy"),
        createdAt = f.ts("createdAt"),
        updatedAt = f.ts("updatedAt")
    )

    private fun mapToFamilyBusiness(id: String, f: Map<String, Any?>): FamilyBusiness {
        val mapsUrl = f.str("mapsUrl")
        val website = f.str("website")
        val parsedCoords = com.example.domain.BusinessLocationHelper.parseCoordinatesFromInput(mapsUrl)
        val rawCreatedBy = f.str("createdBy")
        val parsedOwnerUid = rawCreatedBy.ifBlank {
            com.example.domain.BusinessLocationHelper.extractOwnerUidFromWebsite(website)
        }
        return FamilyBusiness(
            id = id,
            businessName = f.str("businessName"),
            subtitle = f.str("subtitle"),
            ownerName = f.str("ownerName"),
            category = f.str("category", "Shops"),
            description = f.str("description"),
            phone = f.str("phone"),
            whatsappNumber = f.str("whatsappNumber"),
            address = f.str("address"),
            city = f.str("city"),
            mapsUrl = mapsUrl,
            lat = parsedCoords?.first,
            lng = parsedCoords?.second,
            createdByUserId = parsedOwnerUid,
            openingHours = f.str("openingHours"),
            website = website,
            familyDiscount = f.str("familyDiscount"),
            logoUri = f.str("logoUri"),
            verified = f.bool("verified", false),
            experienceYears = f.lng("experienceYears", 0L).toInt().coerceIn(0, 100),
            recommendations = f.lng("recommendations", 0L),
            ratingSum = f.lng("ratingSum", 0L),
            ratingCount = f.lng("ratingCount", 0L),
            ratingsByUser = f.longMap("ratingsByUser"),
            createdBy = rawCreatedBy.ifBlank { parsedOwnerUid },
            createdAt = f.ts("createdAt"),
            updatedAt = f.ts("updatedAt")
        )
    }

    private fun mapToCommunityRecord(id: String, f: Map<String, Any?>): CommunityRecord = CommunityRecord(
        id = id,
        moduleType = f.str("moduleType", "HERITAGE_STORY"),
        category = f.str("category"),
        title = f.str("title"),
        gujaratiTitle = f.str("gujaratiTitle"),
        subtitle = f.str("subtitle"),
        details = f.str("details"),
        location = f.str("location"),
        eventDate = f.str("eventDate"),
        publicContact = f.str("publicContact"),
        whatsappNumber = f.str("whatsappNumber"),
        amountOrSeats = f.str("amountOrSeats"),
        upiId = f.str("upiId"),
        photoUri = f.str("photoUri"),
        status = f.str("status", "ACTIVE"),
        verified = f.bool("verified", false),
        consentGiven = f.bool("consentGiven", false),
        blessedBy = f.strList("blessedBy"),
        createdBy = f.str("createdBy"),
        createdAt = f.ts("createdAt"),
        updatedAt = f.ts("updatedAt")
    )

    private fun mapToAppRelease(id: String, f: Map<String, Any?>): AppRelease = AppRelease(
        id = id,
        versionName = f.str("versionName"),
        versionCode = f.lng("versionCode", 1L),
        buildNumber = f.lng("buildNumber", 1L),
        buildType = f.str("buildType", "RELEASE"),
        apkUrl = f.str("apkUrl"),
        apkSizeMb = f.dbl("apkSizeMb", 0.0),
        sha256Checksum = f.str("sha256Checksum"),
        releaseNotes = f.str("releaseNotes"),
        releaseStatus = f.str("releaseStatus", "DRAFT"),
        latestRelease = f.bool("latestRelease", false),
        minimumSupportedVersionCode = f.lng("minimumSupportedVersionCode", 1L),
        createdBy = f.str("createdBy"),
        createdAt = f.ts("createdAt"),
        updatedAt = f.ts("updatedAt"),
        publishedAt = f.ts("publishedAt")
    )

    private fun mapToAccessMember(id: String, f: Map<String, Any?>): FamilyAccessMember = FamilyAccessMember(
        id = id,
        uid = f.str("uid", id),
        displayName = f.str("displayName"),
        email = f.str("email"),
        role = f.str("role", "FAMILY_MEMBER"),
        status = f.str("status", "PENDING"),
        approvedFlag = f["isApproved"] as? Boolean,
        joinCode = f.str("joinCode", "GLOBAL"),
        joinedAt = f.ts("joinedAt"),
        updatedAt = f.ts("updatedAt")
    )

    // --- FIRESTORE REST JSON VALUE ENCODER / DECODER ---

    private data class RestTimestamp(val isoUtc: String)

    private fun encodeFieldsMap(fields: Map<String, Any?>): JSONObject {
        val out = JSONObject()
        fields.forEach { (key, value) ->
            val encoded = encodeValue(value)
            if (encoded != null) {
                out.put(key, encoded)
            }
        }
        return out
    }

    private fun encodeValue(value: Any?): JSONObject? = when (value) {
        null -> JSONObject().put("nullValue", JSONObject.NULL)
        is String -> JSONObject().put("stringValue", value)
        is Boolean -> JSONObject().put("booleanValue", value)
        is Int -> JSONObject().put("integerValue", value.toString())
        is Long -> JSONObject().put("integerValue", value.toString())
        is Float -> JSONObject().put("doubleValue", value.toDouble())
        is Double -> JSONObject().put("doubleValue", value)
        is RestTimestamp -> JSONObject().put("timestampValue", value.isoUtc)
        is Timestamp -> JSONObject().put("timestampValue", formatUtcIsoTimestamp(value.toDate()))
        is Date -> JSONObject().put("timestampValue", formatUtcIsoTimestamp(value))
        is FieldValue -> JSONObject().put("timestampValue", currentUtcIsoTimestamp())
        is List<*> -> {
            val arr = JSONArray()
            value.forEach { item ->
                encodeValue(item)?.let { arr.put(it) }
            }
            JSONObject().put("arrayValue", JSONObject().put("values", arr))
        }
        is Map<*, *> -> {
            val mapFields = JSONObject()
            value.forEach { (k, v) ->
                if (k is String) {
                    encodeValue(v)?.let { mapFields.put(k, it) }
                }
            }
            JSONObject().put("mapValue", JSONObject().put("fields", mapFields))
        }
        else -> JSONObject().put("stringValue", value.toString())
    }

    private fun decodeFieldsMap(fieldsObj: JSONObject): Map<String, Any?> {
        val out = mutableMapOf<String, Any?>()
        val keys = fieldsObj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val valObj = fieldsObj.optJSONObject(key) ?: continue
            out[key] = decodeValue(valObj)
        }
        return out
    }

    private fun decodeValue(obj: JSONObject): Any? = when {
        obj.has("stringValue") -> obj.optString("stringValue")
        obj.has("booleanValue") -> obj.optBoolean("booleanValue")
        obj.has("integerValue") -> obj.optString("integerValue").toLongOrNull() ?: obj.optLong("integerValue")
        obj.has("doubleValue") -> obj.optDouble("doubleValue")
        obj.has("timestampValue") -> parseUtcIsoTimestamp(obj.optString("timestampValue"))
        obj.has("nullValue") -> null
        obj.has("arrayValue") -> {
            val values = obj.optJSONObject("arrayValue")?.optJSONArray("values")
            if (values == null) emptyList<Any?>() else buildList {
                for (i in 0 until values.length()) {
                    val item = values.optJSONObject(i)
                    if (item != null) add(decodeValue(item))
                }
            }
        }
        obj.has("mapValue") -> {
            val mapFields = obj.optJSONObject("mapValue")?.optJSONObject("fields")
            if (mapFields == null) emptyMap<String, Any?>() else decodeFieldsMap(mapFields)
        }
        else -> null
    }

    private fun Map<String, Any?>.str(key: String, default: String = ""): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.lng(key: String, default: Long = 0L): Long = when (val v = this[key]) {
        is Long -> v
        is Int -> v.toLong()
        is Double -> v.toLong()
        is String -> v.toLongOrNull() ?: default
        else -> default
    }

    private fun Map<String, Any?>.dbl(key: String, default: Double = 0.0): Double = when (val v = this[key]) {
        is Double -> v
        is Float -> v.toDouble()
        is Long -> v.toDouble()
        is Int -> v.toDouble()
        is String -> v.toDoubleOrNull() ?: default
        else -> default
    }

    private fun Map<String, Any?>.bool(key: String, default: Boolean = false): Boolean = when (val v = this[key]) {
        is Boolean -> v
        is String -> v.equals("true", ignoreCase = true)
        else -> default
    }

    private fun Map<String, Any?>.ts(key: String): Timestamp? = this[key] as? Timestamp

    private fun Map<String, Any?>.strList(key: String): List<String> =
        (this[key] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

    private fun Map<String, Any?>.siblingList(key: String): List<SiblingEntry> {
        val raw = this[key] as? List<*> ?: return emptyList()
        return raw.mapIndexedNotNull { idx, item ->
            val map = item as? Map<*, *> ?: return@mapIndexedNotNull null
            val cleanId = (map["memberId"] as? String)?.trim().orEmpty()
            val cleanName = (map["name"] as? String)?.trim().orEmpty()
            val rel = SiblingEntry.normalizeRelation((map["relation"] as? String).orEmpty())
            val rawMode = (map["mode"] as? String).orEmpty()
            val mode = SiblingEntry.normalizeMode(rawMode, cleanId, cleanName)
            val orderIdx = when (val ord = map["orderIndex"]) {
                is Long -> ord.toInt()
                is Int -> ord
                is Double -> ord.toInt()
                else -> idx
            }
            val entry = SiblingEntry(
                relation = rel,
                mode = mode,
                memberId = if (mode == SiblingEntry.MODE_TREE) cleanId else "",
                name = cleanName,
                orderIndex = orderIdx
            )
            entry.takeIf { it.hasContent() }
        }
    }

    private fun Map<String, Any?>.strMap(key: String): Map<String, String> =
        (this[key] as? Map<*, *>)?.entries
            ?.mapNotNull { (k, v) ->
                if (k is String && v is String) k to v else null
            }?.toMap() ?: emptyMap()

    private fun Map<String, Any?>.longMap(key: String): Map<String, Long> =
        (this[key] as? Map<*, *>)?.entries
            ?.mapNotNull { (k, v) ->
                val num = when (v) {
                    is Long -> v
                    is Int -> v.toLong()
                    is Double -> v.toLong()
                    is String -> v.toLongOrNull()
                    else -> null
                }
                if (k is String && num != null) k to num else null
            }?.toMap() ?: emptyMap()

    companion object {
        private const val TAG = "FirestoreRestFallback"
        const val AI_STUDIO_PROVISIONED_PROJECT_ID = "gen-lang-client-0543257986"
        const val DEFAULT_FALLBACK_PROJECT_ID = "bagla-parivar-c8a40"
        const val DEFAULT_DATABASE_ID = "(default)"

        /**
         * Resolves the correct Firestore database ID for the active FirebaseApp project:
         * - AI Studio's provisioned project (`gen-lang-client-0543257986`) uses the named DB in
         *   `R.string.firestore_database_id`.
         * - Custom user Firebase projects injected via GitHub `GOOGLE_SERVICES_JSON` (such as
         *   `bagla-parivar-c8a40`) use `(default)`, avoiding `[UNAVAILABLE] client is offline`
         *   caused by connecting to a non-existent named database ID.
         */
        fun resolveEffectiveFirestoreDatabaseId(
            context: Context,
            projectId: String? = runCatching { FirebaseApp.getInstance().options.projectId }.getOrNull()
        ): String {
            val activeProject = projectId?.trim().orEmpty()
            val configuredDbId = runCatching {
                context.applicationContext.getString(R.string.firestore_database_id).trim()
            }.getOrDefault("")

            return if (activeProject == AI_STUDIO_PROVISIONED_PROJECT_ID && configuredDbId.isNotBlank()) {
                configuredDbId
            } else {
                DEFAULT_DATABASE_ID
            }
        }

        private fun formatUtcIsoTimestamp(date: Date): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(date)
        }

        private fun currentUtcIsoTimestamp(): String = formatUtcIsoTimestamp(Date())

        private fun parseUtcIsoTimestamp(raw: String): Timestamp? {
            if (raw.isBlank()) return null
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'"
            )
            // Trim nanoseconds beyond 3 fractional digits if present
            val normalized = raw.replace(Regex("""\.(\d{3})\d+Z$"""), ".$1Z")
            for (pattern in patterns) {
                val parsed = runCatching {
                    val sdf = SimpleDateFormat(pattern, Locale.US)
                    sdf.timeZone = TimeZone.getTimeZone("UTC")
                    sdf.parse(normalized)
                }.getOrNull()
                if (parsed != null) return Timestamp(parsed)
            }
            return null
        }
    }
}

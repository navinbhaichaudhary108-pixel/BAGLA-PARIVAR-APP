package com.example.data

import android.util.Log
import com.example.domain.BusinessLocationHelper
import com.example.domain.CloudPhotoEncoder
import com.example.firebase.FirestoreRestFallbackClient
import com.example.firebase.OperationType
import com.example.firebase.formatFirestoreError
import com.example.firebase.handleFirestoreError
import com.example.firebase.isOfflineOrUnavailable
import com.example.firebase.requireActiveFirebaseUser
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Modular Firestore repository extending BAGLA PARIVAR with:
 * - Shared or Personal Business Hub & Community Ecosystem Records (via FamilyDataScope)
 * - Atomic Event RSVP Transaction (per-user `rsvpByUser` map to prevent race conditions)
 * - Atomic Business Recommendation increment (`FieldValue.increment(1L)`)
 * - STRICT owner-only Private Health Vault & Private Vyavahar Diary (ALWAYS `/users/{uid}/...`)
 */
class EcosystemRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val restClient: FirestoreRestFallbackClient? = null
) {
    private suspend fun requireUserId(): String = requireActiveFirebaseUser(auth)

    private suspend fun requireAuthorizedForScope(scope: FamilyDataScope): String {
        val uid = requireUserId()
        if (scope is FamilyDataScope.Personal) {
            check(uid == scope.userId) { "Signed-in user mismatch" }
        } else if (scope is FamilyDataScope.SharedFamily) {
            require(scope.familyId.isNotBlank()) { "Family ID is required" }
        }
        return uid
    }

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

    // --- 1. BUSINESS HUB (SHARED FAMILY OR PERSONAL CLOUD) ---
    fun observeBusinesses(
        scope: FamilyDataScope,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FamilyBusiness>> = flow {
        val path = "${scope.rootPath()}/businesses"
        emitAll(
            scope.rootDoc(db).collection("businesses")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "businesses",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(FamilyBusiness::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { raw ->
                            val parsedCoords = if (BusinessLocationHelper.isValidCoordinates(raw.lat, raw.lng)) {
                                raw.lat!! to raw.lng!!
                            } else {
                                BusinessLocationHelper.parseCoordinatesFromInput(raw.mapsUrl)
                            }
                            val parsedOwnerUid = raw.createdBy.ifBlank {
                                raw.createdByUserId.ifBlank {
                                    BusinessLocationHelper.extractOwnerUidFromWebsite(raw.website)
                                }
                            }
                            raw.copy(
                                lat = parsedCoords?.first ?: raw.lat,
                                lng = parsedCoords?.second ?: raw.lng,
                                createdByUserId = parsedOwnerUid,
                                createdBy = raw.createdBy.ifBlank { parsedOwnerUid }
                            )
                        }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> handleStreamError(e, expectedUid, path, "businesses", onMetadata); throw e }
        )
    }

    internal fun buildBusinessFields(business: FamilyBusiness, includeRatingInit: Boolean = true): Map<String, Any> {
        val safeName = business.businessName.trim().take(160)
        require(safeName.isNotEmpty()) { "Business name is required" }
        val safeCat = business.category.trim()
            .takeIf { it.isNotEmpty() && it != CUSTOM_BUSINESS_CATEGORY_OPTION }
            ?.take(120)
            ?: DEFAULT_SELECTABLE_BUSINESS_CATEGORIES.first()
        return buildMap {
            put("businessName", safeName)
            put("subtitle", business.subtitle.trim().take(180))
            put("ownerName", business.ownerName.trim().take(120))
            put("category", safeCat)
            put("description", business.description.trim().take(800))
            put("phone", business.phone.trim().take(30))
            put("whatsappNumber", business.whatsappNumber.trim().take(30))
            put("address", business.address.trim().take(260))
            put("city", business.city.trim().take(80))
            val resolvedMapsUrl = when {
                BusinessLocationHelper.isValidCoordinates(business.lat, business.lng) ->
                    BusinessLocationHelper.buildGoogleMapsCoordinateUrl(business.lat!!, business.lng!!)
                else -> business.mapsUrl.trim()
            }.take(300)
            put("mapsUrl", resolvedMapsUrl)
            put("openingHours", business.openingHours.trim().take(120))
            val encodedWebsite = BusinessLocationHelper.encodeOwnerUidInWebsite(
                existingWebsite = business.website,
                ownerUid = business.createdByUserId
            ).take(240)
            put("website", encodedWebsite)
            put("familyDiscount", business.familyDiscount.trim().take(120))
            put("logoUri", CloudPhotoEncoder.encodeForCloudSync(business.logoUri, maxDimension = 360))
            put("verified", business.verified)
            put("experienceYears", business.experienceYears.coerceIn(0, 100))
            if (includeRatingInit) {
                val safeRecs = business.recommendations.coerceIn(0L, 100000L)
                val safeCount = business.ratingCount.coerceIn(0L, 100000L)
                val safeSum = business.ratingSum.coerceIn(0L, 500000L)
                put("recommendations", safeRecs)
                put("ratingCount", safeCount)
                put("ratingSum", safeSum)
                put("ratingsByUser", business.ratingsByUser)
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun saveBusiness(scope: FamilyDataScope, business: FamilyBusiness): Result<Unit> {
        val isEdit = business.id.isNotBlank()
        val col = scope.rootDoc(db).collection("businesses")
        val doc = if (isEdit) col.document(business.id) else col.document()
        return try {
            val uid = requireAuthorizedForScope(scope)
            runCatching { db.enableNetwork() }
            val effectiveBusiness = if (!isEdit && business.createdByUserId.isBlank()) {
                business.copy(createdByUserId = uid)
            } else business
            val fields = buildBusinessFields(effectiveBusiness, includeRatingInit = !isEdit)
            val createPayload = fields + mapOf(
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            try {
                if (isEdit) {
                    doc.update(fields).await()
                } else {
                    doc.set(createPayload).await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(
                    documentPath = doc.path,
                    fields = if (isEdit) fields else createPayload,
                    mergeFields = isEdit
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, doc.path)
            Result.failure(e)
        }
    }

    suspend fun rateBusinessAtomic(
        scope: FamilyDataScope,
        businessId: String,
        userId: String,
        stars: Int
    ): Result<Unit> {
        val path = "${scope.rootPath()}/businesses/$businessId"
        return try {
            val uid = userId.ifBlank { requireAuthorizedForScope(scope) }
            require(businessId.isNotBlank()) { "Business ID required" }
            val safeStars = stars.coerceIn(0, 5)
            val docRef = scope.rootDoc(db).collection("businesses").document(businessId)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val existingRecs = (snap.getLong("recommendations") ?: 0L).coerceAtLeast(0L)
                val existingCount = (snap.getLong("ratingCount") ?: 0L).coerceAtLeast(0L)
                val existingMap = ((snap.get("ratingsByUser") as? Map<*, *>)?.entries
                    ?.mapNotNull { (k, v) ->
                        val key = k as? String
                        val num = (v as? Number)?.toLong()?.coerceIn(1L, 5L)
                        if (key != null && num != null) key to num else null
                    }?.toMap() ?: emptyMap()).toMutableMap()

                // Preserve any legacy anonymous like count predating per-user ratings map
                val legacyBaseCount = (existingRecs - maxOf(existingCount, existingMap.size.toLong())).coerceAtLeast(0L)

                if (safeStars == 0) {
                    existingMap.remove(uid)
                } else {
                    existingMap[uid] = safeStars.toLong()
                }

                val nextCount = (legacyBaseCount + existingMap.size.toLong()).coerceIn(0L, 100000L)
                val nextSum = (legacyBaseCount * 5L + existingMap.values.sum()).coerceIn(0L, 500000L)
                tx.update(
                    docRef,
                    mapOf(
                        "ratingsByUser" to existingMap,
                        "ratingCount" to nextCount,
                        "ratingSum" to nextSum,
                        "recommendations" to nextCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recommendBusinessAtomic(
        scope: FamilyDataScope,
        businessId: String,
        delta: Long = 1L
    ): Result<Unit> {
        val uid = runCatching { requireAuthorizedForScope(scope) }.getOrDefault("")
        return rateBusinessAtomic(
            scope = scope,
            businessId = businessId,
            userId = uid,
            stars = if (delta > 0L) 5 else 0
        )
    }

    suspend fun deleteBusiness(scope: FamilyDataScope, id: String): Result<Unit> {
        val path = "${scope.rootPath()}/businesses/$id"
        return try {
            requireAuthorizedForScope(scope)
            try {
                scope.rootDoc(db).collection("businesses").document(id).delete().await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.deleteDocument(path)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 2. COMMUNITY BULLETINS & ECOSYSTEM RECORDS (SHARED GLOBAL FAMILY) ---
    fun observeCommunityRecords(
        scope: FamilyDataScope,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<CommunityRecord>> = flow {
        val path = "${scope.rootPath()}/bulletins"
        emitAll(
            scope.rootDoc(db).collection("bulletins")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "bulletins",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(CommunityRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> handleStreamError(e, expectedUid, path, "bulletins", onMetadata); throw e }
        )
    }

    internal fun buildCommunityRecordFields(record: CommunityRecord): Map<String, Any> {
        val safeTitle = record.title.trim().ifBlank { record.gujaratiTitle.trim() }.take(160)
        require(safeTitle.isNotEmpty()) { "Title is required" }
        val safeType = if (record.moduleType in COMMUNITY_MODULE_TYPES) record.moduleType else "HERITAGE_STORY"
        val safeStatus = if (record.status in listOf("ACTIVE", "PENDING", "RESOLVED", "CANCELLED", "ARCHIVED")) {
            record.status
        } else "ACTIVE"
        return buildMap {
            put("moduleType", safeType)
            put("category", record.category.trim().take(80))
            put("title", safeTitle)
            put("gujaratiTitle", record.gujaratiTitle.trim().take(160))
            put("subtitle", record.subtitle.trim().take(180))
            put("details", record.details.trim().take(2000))
            put("location", record.location.trim().take(160))
            put("eventDate", record.eventDate.trim().take(30))
            put("publicContact", record.publicContact.trim().take(40))
            put("whatsappNumber", record.whatsappNumber.trim().take(30))
            put("amountOrSeats", record.amountOrSeats.trim().take(80))
            put("upiId", record.upiId.trim().take(120))
            put("photoUri", CloudPhotoEncoder.encodeForCloudSync(record.photoUri, maxDimension = 640))
            put("status", safeStatus)
            put("verified", record.verified)
            put("consentGiven", record.consentGiven)
            put("blessedBy", record.blessedBy.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(500))
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun saveCommunityRecord(scope: FamilyDataScope, record: CommunityRecord): Result<Unit> {
        val isEdit = record.id.isNotBlank()
        val col = scope.rootDoc(db).collection("bulletins")
        val doc = if (isEdit) col.document(record.id) else col.document()
        return try {
            val uid = requireAuthorizedForScope(scope)
            runCatching { db.enableNetwork() }
            val fields = buildCommunityRecordFields(record)
            val createPayload = fields + mapOf(
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            try {
                if (isEdit) {
                    doc.set(fields + mapOf("createdBy" to uid), SetOptions.merge()).await()
                } else {
                    doc.set(createPayload).await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(
                    documentPath = doc.path,
                    fields = if (isEdit) fields else createPayload,
                    mergeFields = isEdit
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(
                "BalGopalFirestore",
                "Failing Firestore path: ${doc.path} | op=${if (isEdit) "UPDATE" else "CREATE"} | moduleType=${record.moduleType} | error=${formatFirestoreError(e)}",
                e
            )
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, doc.path)
            Result.failure(e)
        }
    }

    suspend fun deleteCommunityRecord(scope: FamilyDataScope, id: String): Result<Unit> {
        val path = "${scope.rootPath()}/bulletins/$id"
        return try {
            requireAuthorizedForScope(scope)
            try {
                scope.rootDoc(db).collection("bulletins").document(id).delete().await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.deleteDocument(path)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(
                "BalGopalFirestore",
                "Failing Firestore path: $path | op=DELETE | error=${formatFirestoreError(e)}",
                e
            )
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 3. PRIVATE HEALTH VAULT (STRICT OWNER-ONLY — NEVER SHARED) ---
    fun observeHealthRecords(
        userId: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<HealthRecord>> = flow {
        val path = "users/$userId/health_records"
        emitAll(
            db.collection("users").document(userId).collection("health_records")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "health_records",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(HealthRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> handleStreamError(e, userId, path, "health_records", onMetadata); throw e }
        )
    }

    internal fun buildHealthRecordFields(record: HealthRecord): Map<String, Any> {
        val safeTitle = record.title.trim().take(160)
        require(safeTitle.isNotEmpty()) { "Title is required" }
        val safeType = if (record.recordType in HEALTH_RECORD_TYPES) record.recordType else "REPORT"
        val safeBlood = if (record.bloodGroup in BLOOD_GROUPS) record.bloodGroup else "UNKNOWN"
        return buildMap {
            put("memberName", record.memberName.trim().take(120))
            put("recordType", safeType)
            put("title", safeTitle)
            put("doctorName", record.doctorName.trim().take(120))
            put("doctorPhone", record.doctorPhone.trim().take(30))
            put("bloodGroup", safeBlood)
            put("recordDate", record.recordDate.trim().take(30))
            put("notes", record.notes.trim().take(1200))
            put("attachmentUri", CloudPhotoEncoder.encodeForCloudSync(record.attachmentUri, maxDimension = 640))
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun saveHealthRecord(userId: String, record: HealthRecord): Result<Unit> {
        val isEdit = record.id.isNotBlank()
        val col = db.collection("users").document(userId).collection("health_records")
        val doc = if (isEdit) col.document(record.id) else col.document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val fields = buildHealthRecordFields(record)
            if (isEdit) {
                doc.update(fields).await()
            } else {
                doc.set(fields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, doc.path)
            Result.failure(e)
        }
    }

    suspend fun deleteHealthRecord(userId: String, id: String): Result<Unit> {
        val path = "users/$userId/health_records/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId).collection("health_records").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 4. PRIVATE VYAVAHAR DIARY (STRICT OWNER-ONLY — NEVER SHARED) ---
    fun observeVyavaharEntries(
        userId: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<VyavaharEntry>> = flow {
        val path = "users/$userId/vyavahar_entries"
        emitAll(
            db.collection("users").document(userId).collection("vyavahar_entries")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "vyavahar_entries",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(VyavaharEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.entryDate }
                }
                .catch { e -> handleStreamError(e, userId, path, "vyavahar_entries", onMetadata); throw e }
        )
    }

    internal fun buildVyavaharEntryFields(entry: VyavaharEntry): Map<String, Any> {
        val safeEvent = entry.eventName.trim().take(160)
        val safePerson = entry.personName.trim().take(120)
        require(safeEvent.isNotEmpty() && safePerson.isNotEmpty()) { "Event and person are required" }
        val safeType = if (entry.transactionType in listOf("GIVEN", "RECEIVED")) entry.transactionType else "GIVEN"
        val safeAmount = entry.amount.coerceIn(0.0, 100_000_000.0)
        return buildMap {
            put("eventName", safeEvent)
            put("personName", safePerson)
            put("entryDate", entry.entryDate.trim().take(20))
            put("amount", safeAmount)
            put("transactionType", safeType)
            put("notes", entry.notes.trim().take(500))
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun saveVyavaharEntry(userId: String, entry: VyavaharEntry): Result<Unit> {
        val isEdit = entry.id.isNotBlank()
        val col = db.collection("users").document(userId).collection("vyavahar_entries")
        val doc = if (isEdit) col.document(entry.id) else col.document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val fields = buildVyavaharEntryFields(entry)
            if (isEdit) {
                doc.update(fields).await()
            } else {
                doc.set(fields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, doc.path)
            Result.failure(e)
        }
    }

    suspend fun deleteVyavaharEntry(userId: String, id: String): Result<Unit> {
        val path = "users/$userId/vyavahar_entries/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId).collection("vyavahar_entries").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 4b. STRICT OWNER-ONLY SMART NOTES (ALWAYS `/users/{uid}/notes/{noteId}`) ---
    fun observeSmartNotes(
        userId: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<SmartNote>> = flow {
        val path = "users/$userId/notes"
        emitAll(
            db.collection("users").document(userId).collection("notes")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "smart_notes",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(SmartNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<SmartNote> { it.pinned }
                                .thenByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { e -> handleStreamError(e, userId, path, "smart_notes", onMetadata); throw e }
        )
    }

    internal fun buildSmartNoteFields(note: SmartNote): Map<String, Any> {
        val safeTitle = note.title.trim().take(160)
        require(safeTitle.isNotEmpty()) { "Note title is required" }
        val rawCategory = note.category.trim().uppercase()
        val safeCategory = if (rawCategory in SMART_NOTE_CATEGORIES) rawCategory else "PERSONAL"
        return buildMap {
            put("title", safeTitle)
            put("content", note.content.trim().take(4000))
            put("category", safeCategory)
            put("pinned", note.pinned)
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun saveSmartNote(userId: String, note: SmartNote): Result<SmartNote> {
        val isEdit = note.id.isNotBlank()
        val col = db.collection("users").document(userId).collection("notes")
        val doc = if (isEdit) col.document(note.id) else col.document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val fields = buildSmartNoteFields(note)
            if (isEdit) {
                doc.update(fields).await()
            } else {
                doc.set(fields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            val savedCategory = fields["category"] as? String ?: "PERSONAL"
            Result.success(
                note.copy(
                    id = doc.id,
                    title = fields["title"] as? String ?: note.title,
                    content = fields["content"] as? String ?: note.content,
                    category = savedCategory
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, doc.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSmartNote(userId: String, id: String): Result<Unit> {
        val path = "users/$userId/notes/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId).collection("notes").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 5. ATOMIC MULTI-USER EVENT RSVP TRANSACTION (WITH HEADCOUNT & GUEST LIST) ---
    suspend fun updateEventRsvpAtomic(
        scope: FamilyDataScope,
        eventId: String,
        choice: String,
        guestCount: Int = 1,
        memberName: String = ""
    ): Result<Unit> {
        val path = "${scope.rootPath()}/events/$eventId"
        return try {
            val uid = requireAuthorizedForScope(scope)
            require(eventId.isNotBlank()) { "Event ID required" }
            require(choice in listOf("YES", "NO", "MAYBE")) { "Invalid RSVP choice" }

            val docRef = scope.rootDoc(db).collection("events").document(eventId)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) throw IllegalStateException("Event not found")

                @Suppress("UNCHECKED_CAST")
                val rawMap = (snap.get("rsvpByUser") as? Map<String, Any?>).orEmpty()
                val updatedMap = rawMap.entries
                    .mapNotNull { (k, v) ->
                        val str = v as? String
                        if (str != null && com.example.domain.RsvpCodec.isValidEncodedValue(str)) k to str else null
                    }
                    .toMap()
                    .toMutableMap()

                val safeName = memberName.trim().ifBlank { auth.currentUser?.displayName.orEmpty() }
                updatedMap[uid] = com.example.domain.RsvpCodec.encodeValue(choice, guestCount, safeName)

                val (yesGuests, maybeCount, noCount) = com.example.domain.RsvpCodec.recomputeTotals(updatedMap)

                tx.update(
                    docRef,
                    mapOf(
                        "rsvpYes" to yesGuests,
                        "rsvpNo" to noCount,
                        "rsvpMaybe" to maybeCount,
                        "myRsvp" to choice,
                        "rsvpByUser" to updatedMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

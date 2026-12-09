package com.example.data

import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Modular Firestore repository extending BAGLA PARIVAR with Business Hub,
 * Community Ecosystem Records (Pride, Jobs, Rides, Support, Skills, Heritage,
 * Bal Gokul, Seva Exchange, Matrimonial, SOS History), Private Health Vault,
 * Private Vyavahar Diary, and Event RSVP persistence.
 */
class EcosystemRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun handleStreamError(error: Throwable, expectedUid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, OperationType.LIST, path)
        }
    }

    // --- 1. BUSINESS HUB ---
    fun observeBusinesses(userId: String): Flow<List<FamilyBusiness>> = flow {
        val path = "users/$userId/businesses"
        emitAll(
            db.collection("users").document(userId).collection("businesses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FamilyBusiness::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> handleStreamError(e, userId, path); throw e }
        )
    }

    suspend fun saveBusiness(userId: String, business: FamilyBusiness): Result<Unit> {
        val isEdit = business.id.isNotBlank()
        val col = db.collection("users").document(userId).collection("businesses")
        val doc = if (isEdit) col.document(business.id) else col.document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = business.businessName.trim().take(160)
            require(safeName.isNotEmpty()) { "Business name is required" }
            val safeCat = if (business.category in BUSINESS_CATEGORIES) business.category else "Shops"
            val fields = buildMap<String, Any> {
                put("businessName", safeName)
                put("ownerName", business.ownerName.trim().take(120))
                put("category", safeCat)
                put("description", business.description.trim().take(800))
                put("phone", business.phone.trim().take(30))
                put("whatsappNumber", business.whatsappNumber.trim().take(30))
                put("address", business.address.trim().take(260))
                put("city", business.city.trim().take(80))
                put("mapsUrl", business.mapsUrl.trim().take(300))
                put("openingHours", business.openingHours.trim().take(120))
                put("website", business.website.trim().take(240))
                put("familyDiscount", business.familyDiscount.trim().take(120))
                put("logoUri", business.logoUri.trim().take(500))
                put("verified", business.verified)
                put("recommendations", business.recommendations.coerceIn(0L, 100000L))
                put("updatedAt", FieldValue.serverTimestamp())
            }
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

    suspend fun deleteBusiness(userId: String, id: String): Result<Unit> {
        val path = "users/$userId/businesses/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId).collection("businesses").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 2. COMMUNITY ECOSYSTEM RECORDS ---
    fun observeCommunityRecords(userId: String): Flow<List<CommunityRecord>> = flow {
        val path = "users/$userId/community_records"
        emitAll(
            db.collection("users").document(userId).collection("community_records")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> handleStreamError(e, userId, path); throw e }
        )
    }

    suspend fun saveCommunityRecord(userId: String, record: CommunityRecord): Result<Unit> {
        val isEdit = record.id.isNotBlank()
        val col = db.collection("users").document(userId).collection("community_records")
        val doc = if (isEdit) col.document(record.id) else col.document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeTitle = record.title.trim().ifBlank { record.gujaratiTitle.trim() }.take(160)
            require(safeTitle.isNotEmpty()) { "Title is required" }
            val safeType = if (record.moduleType in COMMUNITY_MODULE_TYPES) record.moduleType else "HERITAGE_STORY"
            val safeStatus = if (record.status in listOf("ACTIVE", "PENDING", "RESOLVED", "CANCELLED", "ARCHIVED")) {
                record.status
            } else "ACTIVE"
            val fields = buildMap<String, Any> {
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
                put("photoUri", record.photoUri.trim().take(500))
                put("status", safeStatus)
                put("verified", record.verified)
                put("consentGiven", record.consentGiven)
                put("updatedAt", FieldValue.serverTimestamp())
            }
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

    suspend fun deleteCommunityRecord(userId: String, id: String): Result<Unit> {
        val path = "users/$userId/community_records/$id"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId).collection("community_records").document(id).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- 3. PRIVATE HEALTH VAULT (STRICT OWNER-ONLY) ---
    fun observeHealthRecords(userId: String): Flow<List<HealthRecord>> = flow {
        val path = "users/$userId/health_records"
        emitAll(
            db.collection("users").document(userId).collection("health_records")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HealthRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { e -> handleStreamError(e, userId, path); throw e }
        )
    }

    suspend fun saveHealthRecord(userId: String, record: HealthRecord): Result<Unit> {
        val isEdit = record.id.isNotBlank()
        val col = db.collection("users").document(userId).collection("health_records")
        val doc = if (isEdit) col.document(record.id) else col.document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeTitle = record.title.trim().take(160)
            require(safeTitle.isNotEmpty()) { "Title is required" }
            val safeType = if (record.recordType in HEALTH_RECORD_TYPES) record.recordType else "REPORT"
            val safeBlood = if (record.bloodGroup in BLOOD_GROUPS) record.bloodGroup else "UNKNOWN"
            val fields = buildMap<String, Any> {
                put("memberName", record.memberName.trim().take(120))
                put("recordType", safeType)
                put("title", safeTitle)
                put("doctorName", record.doctorName.trim().take(120))
                put("doctorPhone", record.doctorPhone.trim().take(30))
                put("bloodGroup", safeBlood)
                put("recordDate", record.recordDate.trim().take(30))
                put("notes", record.notes.trim().take(1200))
                put("attachmentUri", record.attachmentUri.trim().take(500))
                put("updatedAt", FieldValue.serverTimestamp())
            }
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

    // --- 4. PRIVATE VYAVAHAR DIARY (STRICT OWNER-ONLY) ---
    fun observeVyavaharEntries(userId: String): Flow<List<VyavaharEntry>> = flow {
        val path = "users/$userId/vyavahar_entries"
        emitAll(
            db.collection("users").document(userId).collection("vyavahar_entries")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VyavaharEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.entryDate }
                }
                .catch { e -> handleStreamError(e, userId, path); throw e }
        )
    }

    suspend fun saveVyavaharEntry(userId: String, entry: VyavaharEntry): Result<Unit> {
        val isEdit = entry.id.isNotBlank()
        val col = db.collection("users").document(userId).collection("vyavahar_entries")
        val doc = if (isEdit) col.document(entry.id) else col.document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeEvent = entry.eventName.trim().take(160)
            val safePerson = entry.personName.trim().take(120)
            require(safeEvent.isNotEmpty() && safePerson.isNotEmpty()) { "Event and person are required" }
            val safeType = if (entry.transactionType in listOf("GIVEN", "RECEIVED")) entry.transactionType else "GIVEN"
            val safeAmount = entry.amount.coerceIn(0.0, 100_000_000.0)
            val fields = buildMap<String, Any> {
                put("eventName", safeEvent)
                put("personName", safePerson)
                put("entryDate", entry.entryDate.trim().take(20))
                put("amount", safeAmount)
                put("transactionType", safeType)
                put("notes", entry.notes.trim().take(500))
                put("updatedAt", FieldValue.serverTimestamp())
            }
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

    // --- 5. EVENT RSVP UPDATE ---
    suspend fun updateEventRsvp(
        userId: String,
        event: FamilyEvent,
        choice: String
    ): Result<Unit> {
        val path = "users/$userId/family_events/${event.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(choice in listOf("YES", "NO", "MAYBE")) { "Invalid RSVP choice" }
            var yes = event.rsvpYes
            var no = event.rsvpNo
            var maybe = event.rsvpMaybe
            when (event.myRsvp) {
                "YES" -> yes = (yes - 1).coerceAtLeast(0L)
                "NO" -> no = (no - 1).coerceAtLeast(0L)
                "MAYBE" -> maybe = (maybe - 1).coerceAtLeast(0L)
            }
            when (choice) {
                "YES" -> yes += 1
                "NO" -> no += 1
                "MAYBE" -> maybe += 1
            }
            db.collection("users").document(userId)
                .collection("family_events").document(event.id)
                .update(
                    mapOf(
                        "rsvpYes" to yes,
                        "rsvpNo" to no,
                        "rsvpMaybe" to maybe,
                        "myRsvp" to choice,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

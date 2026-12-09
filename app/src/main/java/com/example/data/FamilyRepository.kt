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

class FamilyRepository(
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
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(userId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Bagla Member" }.take(100)
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (!email.isNullOrBlank()) put("email", email.trim().take(160))
                    put("preferredLanguage", "gu")
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(userId: String, language: AppLanguage): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId)
                .update(
                    mapOf(
                        "preferredLanguage" to language.code,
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

    fun observeFamilyMembers(userId: String): Flow<List<FamilyMember>> = flow {
        val path = "users/$userId/family_members"
        emitAll(
            db.collection("users").document(userId).collection("family_members")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FamilyMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() })
                }
                .catch { error ->
                    handleStreamError(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun saveFamilyMember(userId: String, member: FamilyMember): Result<String> {
        val isEdit = member.id.isNotBlank()
        val colRef = db.collection("users").document(userId).collection("family_members")
        val docRef = if (isEdit) colRef.document(member.id) else colRef.document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = member.fullName.trim().ifBlank { member.gujaratiName.trim() }.take(120)
            require(safeName.isNotEmpty()) { "Full name is required" }
            val safeBranch = member.branchName.trim().ifBlank { "મુખ્ય શાખા" }.take(80)
            val safeGen = member.generation.coerceIn(1L, 12L)
            val safeGender = if (member.gender in MEMBER_GENDERS) member.gender else "MALE"
            val safeMarital = if (member.maritalStatus in MARITAL_STATUSES) member.maritalStatus else "SINGLE"
            val safeBlood = if (member.bloodGroup in BLOOD_GROUPS) member.bloodGroup else "UNKNOWN"
            val safeRole = if (member.memberRole in MEMBER_ROLES) member.memberRole else "FAMILY_MEMBER"
            val safeStatus = if (member.approvalStatus in listOf("APPROVED", "PENDING", "ARCHIVED", "CORRECTION_REQUESTED", "REJECTED")) {
                member.approvalStatus
            } else "APPROVED"
            val safeGallery = member.galleryUris.map { it.trim().take(500) }.filter { it.isNotEmpty() }.take(30)

            val mutableFields = buildMap<String, Any> {
                put("fullName", safeName)
                put("gujaratiName", member.gujaratiName.trim().take(120))
                put("nickname", member.nickname.trim().take(80))
                put("fatherName", member.fatherName.trim().take(120))
                put("motherName", member.motherName.trim().take(120))
                put("branchName", safeBranch)
                put("generation", safeGen)
                put("gender", safeGender)
                put("fatherId", member.fatherId.trim().take(128))
                put("motherId", member.motherId.trim().take(128))
                put("spouseId", member.spouseId.trim().take(128))
                put("birthDate", member.birthDate.trim().take(20))
                put("deathDate", member.deathDate.trim().take(20))
                put("maritalStatus", safeMarital)
                put("anniversaryDate", member.anniversaryDate.trim().take(20))
                put("bloodGroup", safeBlood)
                put("phone", member.phone.trim().take(30))
                put("secondaryPhone", member.secondaryPhone.trim().take(30))
                put("whatsappNumber", member.whatsappNumber.trim().take(30))
                put("email", member.email.trim().take(160))
                put("village", member.village.trim().take(80))
                put("city", member.city.trim().take(80))
                put("taluka", member.taluka.trim().take(80))
                put("district", member.district.trim().take(80))
                put("state", member.state.trim().take(80))
                put("country", member.country.trim().take(80))
                put("pinCode", member.pinCode.trim().take(16))
                put("currentLocation", member.currentLocation.trim().take(140))
                put("address", member.address.trim().take(260))
                put("permanentAddress", member.permanentAddress.trim().take(260))
                put("currentAddress", member.currentAddress.trim().take(260))
                put("education", member.education.trim().take(140))
                put("profession", member.profession.trim().take(140))
                put("designation", member.designation.trim().take(120))
                put("businessName", member.businessName.trim().take(160))
                put("emergencyContact", member.emergencyContact.trim().take(40))
                put("lastDonatedDate", member.lastDonatedDate.trim().take(20))
                put("donorAvailable", member.donorAvailable)
                put("instagramId", member.instagramId.trim().take(120))
                put("facebookUrl", member.facebookUrl.trim().take(240))
                put("youtubeUrl", member.youtubeUrl.trim().take(240))
                put("linkedinUrl", member.linkedinUrl.trim().take(240))
                put("twitterUrl", member.twitterUrl.trim().take(240))
                put("telegramUsername", member.telegramUsername.trim().take(120))
                put("otherSocialLinks", member.otherSocialLinks.trim().take(300))
                put("profilePhotoUri", member.profilePhotoUri.trim().take(500))
                put("galleryUris", safeGallery)
                put("contributions", member.contributions.trim().take(600))
                put("healthNotes", member.healthNotes.trim().take(300))
                put("memberRole", safeRole)
                put("hideSensitiveDates", member.hideSensitiveDates)
                put("approvalStatus", safeStatus)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            if (isEdit) {
                docRef.update(mutableFields).await()
            } else {
                val createPayload = mutableFields.toMutableMap().apply {
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberLineage(
        userId: String,
        memberId: String,
        branchName: String,
        generation: Long
    ): Result<Unit> {
        val path = "users/$userId/family_members/$memberId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId)
                .collection("family_members").document(memberId)
                .update(
                    mapOf(
                        "branchName" to branchName.trim().ifBlank { "મુખ્ય શાખા" }.take(80),
                        "generation" to generation.coerceIn(1L, 12L),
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

    suspend fun updateMemberApproval(
        userId: String,
        memberId: String,
        approvalStatus: String
    ): Result<Unit> {
        val path = "users/$userId/family_members/$memberId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(memberId.isNotBlank()) { "Member ID required" }
            require(approvalStatus in listOf("APPROVED", "PENDING", "ARCHIVED", "CORRECTION_REQUESTED", "REJECTED")) { "Invalid status" }
            db.collection("users").document(userId)
                .collection("family_members").document(memberId)
                .update(
                    mapOf(
                        "approvalStatus" to approvalStatus,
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

    suspend fun deleteFamilyMember(userId: String, memberId: String): Result<Unit> {
        val path = "users/$userId/family_members/$memberId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(memberId.isNotBlank()) { "Member ID required" }
            db.collection("users").document(userId)
                .collection("family_members").document(memberId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeFamilyProfiles(userId: String): Flow<List<FamilyProfile>> = flow {
        val path = "users/$userId/family_profiles"
        emitAll(
            db.collection("users").document(userId).collection("family_profiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FamilyProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.familyName.lowercase() }
                }
                .catch { error ->
                    handleStreamError(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun saveFamilyProfile(userId: String, profile: FamilyProfile): Result<Unit> {
        val isEdit = profile.id.isNotBlank()
        val colRef = db.collection("users").document(userId).collection("family_profiles")
        val docRef = if (isEdit) colRef.document(profile.id) else colRef.document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = profile.familyName.trim().ifBlank { profile.gujaratiFamilyName.trim() }.take(140)
            require(safeName.isNotEmpty()) { "Family name is required" }
            val safeGallery = profile.galleryUris.map { it.trim().take(500) }.filter { it.isNotEmpty() }.take(30)

            val mutableFields = buildMap<String, Any> {
                put("familyName", safeName)
                put("gujaratiFamilyName", profile.gujaratiFamilyName.trim().take(140))
                put("logoUri", profile.logoUri.trim().take(500))
                put("coverPhotoUri", profile.coverPhotoUri.trim().take(500))
                put("introduction", profile.introduction.trim().take(1000))
                put("mainVillage", profile.mainVillage.trim().take(120))
                put("currentLocation", profile.currentLocation.trim().take(140))
                put("history", profile.history.trim().take(2000))
                put("achievements", profile.achievements.trim().take(1200))
                put("contactInfo", profile.contactInfo.trim().take(400))
                put("branchDetails", profile.branchDetails.trim().take(800))
                put("galleryUris", safeGallery)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (isEdit) {
                docRef.update(mutableFields).await()
            } else {
                val createPayload = mutableFields.toMutableMap().apply {
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyProfile(userId: String, profileId: String): Result<Unit> {
        val path = "users/$userId/family_profiles/$profileId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId)
                .collection("family_profiles").document(profileId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeActivityLogs(userId: String): Flow<List<ActivityLog>> = flow {
        val path = "users/$userId/activity_logs"
        emitAll(
            db.collection("users").document(userId).collection("activity_logs")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ActivityLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }.take(50)
                }
                .catch { error ->
                    handleStreamError(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun recordActivityLog(
        userId: String,
        action: String,
        summary: String,
        actorName: String,
        actorRole: String = "FAMILY_MEMBER"
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("activity_logs").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeRole = if (actorRole in MEMBER_ROLES) actorRole else "FAMILY_MEMBER"
            val payload = mapOf(
                "action" to action.trim().ifBlank { "UPDATE" }.take(80),
                "summary" to summary.trim().ifBlank { "Updated family record" }.take(400),
                "actorName" to actorName.trim().take(120),
                "actorRole" to safeRole,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeFamilyEvents(userId: String): Flow<List<FamilyEvent>> = flow {
        val path = "users/$userId/family_events"
        emitAll(
            db.collection("users").document(userId).collection("family_events")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FamilyEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.eventDate }
                }
                .catch { error ->
                    handleStreamError(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun saveFamilyEvent(userId: String, event: FamilyEvent): Result<Unit> {
        val isEdit = event.id.isNotBlank()
        val colRef = db.collection("users").document(userId).collection("family_events")
        val docRef = if (isEdit) colRef.document(event.id) else colRef.document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeTitle = event.title.trim().take(140)
            require(safeTitle.isNotEmpty()) { "Event title is required" }
            val safeDate = event.eventDate.trim().take(20)
            require(safeDate.length >= 4) { "Event date is required" }
            val safeCategory = if (event.category in EVENT_CATEGORIES) event.category else "EVENT"

            val mutableFields = buildMap<String, Any> {
                put("title", safeTitle)
                put("gujaratiTitle", event.gujaratiTitle.trim().take(140))
                put("category", safeCategory)
                put("eventDate", safeDate)
                put("location", event.location.trim().take(140))
                put("description", event.description.trim().take(600))
                put("attachmentUri", event.attachmentUri.trim().take(500))
                put("rsvpYes", event.rsvpYes.coerceIn(0L, 100000L))
                put("rsvpNo", event.rsvpNo.coerceIn(0L, 100000L))
                put("rsvpMaybe", event.rsvpMaybe.coerceIn(0L, 100000L))
                put("myRsvp", if (event.myRsvp in listOf("", "YES", "NO", "MAYBE")) event.myRsvp else "")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (isEdit) {
                docRef.update(mutableFields).await()
            } else {
                val createPayload = mutableFields.toMutableMap().apply {
                    put("createdAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyEvent(userId: String, eventId: String): Result<Unit> {
        val path = "users/$userId/family_events/$eventId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId)
                .collection("family_events").document(eventId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeGalleryItems(userId: String): Flow<List<GalleryItem>> = flow {
        val path = "users/$userId/gallery_items"
        emitAll(
            db.collection("users").document(userId).collection("gallery_items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GalleryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun addGalleryItem(userId: String, item: GalleryItem): Result<Unit> {
        val colRef = db.collection("users").document(userId).collection("gallery_items")
        val docRef = colRef.document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeTitle = item.title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Photo title is required" }
            val safeAlbum = item.albumName.trim().ifBlank { "પરિવાર" }.take(80)
            val safeUri = item.photoUri.trim().take(500)
            require(safeUri.isNotEmpty()) { "Photo URI is required" }

            val payload = mapOf(
                "title" to safeTitle,
                "albumName" to safeAlbum,
                "photoUri" to safeUri,
                "capturedDate" to item.capturedDate.trim().take(20),
                "notes" to item.notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGalleryItem(userId: String, itemId: String): Result<Unit> {
        val path = "users/$userId/gallery_items/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(userId)
                .collection("gallery_items").document(itemId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

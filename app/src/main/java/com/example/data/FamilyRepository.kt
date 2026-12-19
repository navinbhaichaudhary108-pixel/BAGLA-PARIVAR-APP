package com.example.data

import com.example.domain.CloudPhotoEncoder
import com.example.domain.MemberIdGenerator
import com.example.domain.MemberRelationshipNotes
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
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            onMetadata(
                StreamSyncMeta(
                    streamKey = streamKey,
                    isFromCache = true,
                    hasPendingWrites = false,
                    errorMessage = formatFirestoreError(exceptionToLog)
                )
            )
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    fun observeUserProfile(
        userId: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "user_profile",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleStreamError(error, userId, path, "user_profile", onMetadata)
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
                    put("activeFamilyId", GLOBAL_FAMILY_ID)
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
                .set(
                    mapOf(
                        "userId" to uid,
                        "preferredLanguage" to language.code,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    com.google.firebase.firestore.SetOptions.merge()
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

    suspend fun updateUserPreferences(
        userId: String,
        fontScale: Double? = null,
        festivalTheme: FestivalTheme? = null,
        lowDataMode: Boolean? = null,
        morningReminders: Boolean? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val updates = buildMap<String, Any> {
                if (fontScale != null) put("fontScale", fontScale.coerceIn(0.85, 1.35))
                if (festivalTheme != null) put("festivalTheme", festivalTheme.name)
                if (lowDataMode != null) put("lowDataMode", lowDataMode)
                if (morningReminders != null) put("morningReminders", morningReminders)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            if (updates.size > 1) {
                val docRef = db.collection("users").document(userId)
                try {
                    docRef.update(updates).await()
                } catch (updateError: Exception) {
                    val snap = runCatching { docRef.get().await() }.getOrNull()
                    if (snap == null || !snap.exists()) {
                        val baseProfile = buildMap<String, Any> {
                            put("userId", uid)
                            put("displayName", Firebase.auth.currentUser?.displayName?.trim()?.ifBlank { "Bagla Member" }?.take(100) ?: "Bagla Member")
                            Firebase.auth.currentUser?.email?.trim()?.takeIf { it.isNotBlank() }?.let {
                                put("email", it.take(160))
                            }
                            put("preferredLanguage", "gu")
                            put("activeFamilyId", GLOBAL_FAMILY_ID)
                            put("createdAt", FieldValue.serverTimestamp())
                            putAll(updates)
                        }
                        docRef.set(baseProfile).await()
                    } else {
                        throw updateError
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeFamilyMembers(
        scope: FamilyDataScope,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FamilyMember>> = flow {
        val path = "${scope.rootPath()}/members"
        emitAll(
            scope.rootDoc(db).collection("members")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "members",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.toObjects(
                        FamilyMember::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { m ->
                        val rawCode = m.memberCode.trim().ifBlank {
                            MemberRelationshipNotes.extractMemberCode(m.contributions)
                        }
                        val resolvedCode = com.example.domain.BaglaIdSystem.normalizeMemberId(rawCode)
                        if (resolvedCode.isNotBlank() && resolvedCode != m.memberCode) {
                            m.copy(memberCode = resolvedCode)
                        } else m
                    }.sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() })
                }
                .catch { error ->
                    handleStreamError(error, expectedUid, path, "members", onMetadata)
                    throw error
                }
        )
    }

    internal fun buildMemberMutableFields(
        member: FamilyMember,
        allowPrivilegedFields: Boolean = true
    ): Map<String, Any> {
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
        val safeGallery = member.galleryUris
            .map { CloudPhotoEncoder.encodeForCloudSync(it, maxDimension = 420, maxChars = CloudPhotoEncoder.MAX_ARRAY_PHOTO_CHARS) }
            .filter { it.isNotEmpty() }
            .take(30)

        return buildMap {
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
            val safeSiblings = member.siblings
                .filter { it.hasContent() }
                .take(40)
                .mapIndexed { idx, entry ->
                    val cleanId = entry.memberId.trim().take(128)
                    val cleanName = entry.name.trim().take(120)
                    val rel = SiblingEntry.normalizeRelation(entry.relation)
                    val mode = SiblingEntry.normalizeMode(entry.mode, cleanId, cleanName)
                    mapOf(
                        "relation" to rel,
                        "mode" to mode,
                        "memberId" to if (mode == SiblingEntry.MODE_TREE) cleanId else "",
                        "name" to cleanName,
                        "orderIndex" to idx
                    )
                }
            put("siblings", safeSiblings)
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
            put("profilePhotoUri", CloudPhotoEncoder.encodeForCloudSync(member.profilePhotoUri, maxDimension = 420))
            put("galleryUris", safeGallery)
            val rawEffectiveMemberCode = member.memberCode.trim().takeIf { MemberIdGenerator.isValidMemberCode(it) }
                ?: MemberRelationshipNotes.extractMemberCode(member.contributions)
            val effectiveMemberCode = com.example.domain.BaglaIdSystem.normalizeMemberId(rawEffectiveMemberCode)
            if (effectiveMemberCode.isNotBlank()) {
                put("memberCode", effectiveMemberCode)
            }
            val effectiveFamilyCode = member.familyCode.trim()
                .takeIf { com.example.domain.BaglaIdSystem.isValidFamilyId(it) }
                .orEmpty()
            if (effectiveFamilyCode.isNotBlank()) {
                put("familyCode", effectiveFamilyCode)
            }
            val encodedContributions = MemberRelationshipNotes.embedMemberCode(
                rawContributions = member.contributions.trim(),
                memberCode = effectiveMemberCode
            )
            put("contributions", encodedContributions.take(600))
            put("healthNotes", member.healthNotes.trim().take(300))
            put("hideSensitiveDates", member.hideSensitiveDates)
            if (allowPrivilegedFields) {
                put("memberRole", safeRole)
                put("approvalStatus", safeStatus)
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    /**
     * Atomically saves a family member, updates any lineage-affected relatives (branch & generation),
     * and appends an activity log entry inside a single Firestore WriteBatch.
     */
    suspend fun saveMemberWithLineageBatch(
        scope: FamilyDataScope,
        member: FamilyMember,
        lineageUpdates: List<Triple<String, String, Long>>,
        canModifyPrivilegedFields: Boolean,
        activityAction: String,
        activitySummary: String,
        actorName: String,
        actorRole: String,
        isPendingInitialRegistration: Boolean = false
    ): Result<String> {
        val isEdit = member.id.isNotBlank()
        val colRef = scope.rootDoc(db).collection("members")
        val docRef = if (isEdit) colRef.document(member.id) else colRef.document()
        val logRef = scope.rootDoc(db).collection("activity_logs").document()
        val path = docRef.path
        return try {
            val uid = requireAuthorizedForScope(scope)
            runCatching { db.enableNetwork() }
            val mutableFields = buildMemberMutableFields(
                member = member,
                allowPrivilegedFields = !isEdit || canModifyPrivilegedFields
            )
            val createPayload = mutableFields.toMutableMap().apply {
                put("createdBy", uid)
                if (isPendingInitialRegistration) {
                    put("memberRole", "FAMILY_MEMBER")
                    put("approvalStatus", "PENDING")
                } else {
                    if (!containsKey("memberRole")) put("memberRole", "FAMILY_MEMBER")
                    if (!containsKey("approvalStatus")) put("approvalStatus", "APPROVED")
                }
                put("createdAt", FieldValue.serverTimestamp())
            }
            val safeRole = if (actorRole in MEMBER_ROLES) actorRole else "FAMILY_MEMBER"
            val logPayload = mapOf(
                "action" to activityAction.trim().ifBlank { "MEMBER_SAVED" }.take(80),
                "summary" to activitySummary.trim().ifBlank { "Updated family member" }.take(400),
                "actorName" to actorName.trim().take(120),
                "actorRole" to safeRole,
                "createdAt" to FieldValue.serverTimestamp()
            )
            try {
                if (!isEdit && isPendingInitialRegistration) {
                    docRef.set(createPayload).await()
                } else {
                    val batch = db.batch()
                    if (isEdit) {
                        batch.update(docRef, mutableFields)
                    } else {
                        batch.set(docRef, createPayload)
                    }
                    lineageUpdates.take(400).forEach { (relId, newBranch, newGen) ->
                        if (relId.isNotBlank() && relId != docRef.id) {
                            batch.update(
                                colRef.document(relId),
                                mapOf(
                                    "branchName" to newBranch.trim().ifBlank { "મુખ્ય શાખા" }.take(80),
                                    "generation" to newGen.coerceIn(1L, 12L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                    batch.set(logRef, logPayload)
                    batch.commit().await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                // If the combined batch (lineage updates + activity_logs) failed, retry writing the primary member doc directly
                if (!isOfflineOrUnavailable(sdkErr)) {
                    val singleDocSaved = runCatching {
                        if (isEdit) {
                            docRef.update(mutableFields).await()
                        } else {
                            docRef.set(createPayload).await()
                        }
                    }.isSuccess
                    if (singleDocSaved) {
                        return Result.success(docRef.id)
                    }
                }
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(
                    documentPath = path,
                    fields = if (isEdit) mutableFields else createPayload,
                    mergeFields = isEdit
                )
                if (!isPendingInitialRegistration) {
                    lineageUpdates.take(400).forEach { (relId, newBranch, newGen) ->
                        if (relId.isNotBlank() && relId != docRef.id) {
                            runCatching {
                                rest.patchDocument(
                                    documentPath = "${scope.rootPath()}/members/$relId",
                                    fields = mapOf(
                                        "branchName" to newBranch.trim().ifBlank { "મુખ્ય શાખા" }.take(80),
                                        "generation" to newGen.coerceIn(1L, 12L),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    ),
                                    mergeFields = true
                                )
                            }
                        }
                    }
                    runCatching { rest.patchDocument(logRef.path, logPayload, mergeFields = false) }
                }
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically updates a single allowlisted field (e.g. `village`, `city`, `taluka`,
     * `district`, `state`, `country`, `branchName`, `currentLocation`) across multiple
     * family member documents using chunked Firestore WriteBatches (100% Spark Free plan compatible).
     */
    suspend fun bulkUpdateMembersFieldBatch(
        scope: FamilyDataScope,
        memberIds: List<String>,
        fieldKey: String,
        newValue: String,
        activitySummary: String,
        actorName: String,
        actorRole: String
    ): Result<Int> {
        val allowedFieldLimits = mapOf(
            "village" to 80,
            "city" to 80,
            "taluka" to 80,
            "district" to 80,
            "state" to 80,
            "country" to 80,
            "branchName" to 80,
            "currentLocation" to 140
        )
        val maxLen = allowedFieldLimits[fieldKey]
            ?: return Result.failure(IllegalArgumentException("Unsupported bulk update field: $fieldKey"))
        val safeValue = newValue.trim().take(maxLen)
        if (safeValue.isBlank()) {
            return Result.failure(IllegalArgumentException("Bulk update value cannot be blank."))
        }
        val cleanIds = memberIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanIds.isEmpty()) return Result.success(0)

        val colRef = scope.rootDoc(db).collection("members")
        val logRef = scope.rootDoc(db).collection("activity_logs").document()
        val path = colRef.path
        return try {
            requireAuthorizedForScope(scope)
            runCatching { db.enableNetwork() }
            val safeRole = if (actorRole in MEMBER_ROLES) actorRole else "ADMIN"
            val logPayload = mapOf(
                "action" to "MEMBERS_BULK_UPDATED",
                "summary" to activitySummary.trim().ifBlank {
                    "Bulk updated $fieldKey = '$safeValue' for ${cleanIds.size} members"
                }.take(400),
                "actorName" to actorName.trim().take(120),
                "actorRole" to safeRole,
                "createdAt" to FieldValue.serverTimestamp()
            )
            val updateFields = mapOf(
                fieldKey to safeValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val chunks = cleanIds.chunked(400)
            try {
                chunks.forEachIndexed { idx, chunk ->
                    val batch = db.batch()
                    chunk.forEach { memberId ->
                        batch.update(colRef.document(memberId), updateFields)
                    }
                    if (idx == chunks.lastIndex) {
                        batch.set(logRef, logPayload)
                    }
                    batch.commit().await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                cleanIds.forEach { memberId ->
                    rest.patchDocument(
                        documentPath = "${scope.rootPath()}/members/$memberId",
                        fields = updateFields,
                        mergeFields = true
                    )
                }
                runCatching { rest.patchDocument(logRef.path, logPayload, mergeFields = false) }
            }
            Result.success(cleanIds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically persists auto-migrated permanent Member IDs (`B-DDMM-XX-001`) into `contributions`
     * for existing members without modifying any other member fields or violating `firestore.rules`.
     */
    suspend fun migrateMemberCodesBatch(
        scope: FamilyDataScope,
        migratedMembers: List<FamilyMember>
    ): Result<Int> {
        if (migratedMembers.isEmpty()) return Result.success(0)
        val colRef = scope.rootDoc(db).collection("members")
        return try {
            requireAuthorizedForScope(scope)
            runCatching { db.enableNetwork() }
            val validBatch = migratedMembers.filter {
                it.id.isNotBlank() && MemberIdGenerator.isValidMemberCode(it.memberCode)
            }.take(400)
            if (validBatch.isEmpty()) return Result.success(0)

            try {
                val batch = db.batch()
                validBatch.forEach { m ->
                    val normalizedCode = com.example.domain.BaglaIdSystem.normalizeMemberId(m.memberCode)
                    val encoded = MemberRelationshipNotes.embedMemberCode(m.contributions, normalizedCode)
                    val updates = buildMap<String, Any> {
                        put("memberCode", normalizedCode)
                        if (com.example.domain.BaglaIdSystem.isValidFamilyId(m.familyCode)) {
                            put("familyCode", m.familyCode.trim())
                        }
                        put("contributions", encoded)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    batch.update(colRef.document(m.id), updates)
                }
                batch.commit().await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                validBatch.forEach { m ->
                    val normalizedCode = com.example.domain.BaglaIdSystem.normalizeMemberId(m.memberCode)
                    val encoded = MemberRelationshipNotes.embedMemberCode(m.contributions, normalizedCode)
                    val updates = buildMap<String, Any> {
                        put("memberCode", normalizedCode)
                        if (com.example.domain.BaglaIdSystem.isValidFamilyId(m.familyCode)) {
                            put("familyCode", m.familyCode.trim())
                        }
                        put("contributions", encoded)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    rest.patchDocument(
                        documentPath = "${scope.rootPath()}/members/${m.id}",
                        fields = updates,
                        mergeFields = true
                    )
                }
            }
            Result.success(validBatch.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${scope.rootPath()}/members")
            Result.failure(e)
        }
    }

    suspend fun updateMemberApproval(
        scope: FamilyDataScope,
        memberId: String,
        approvalStatus: String
    ): Result<Unit> {
        val path = "${scope.rootPath()}/members/$memberId"
        return try {
            requireAuthorizedForScope(scope)
            require(memberId.isNotBlank()) { "Member ID required" }
            require(approvalStatus in listOf("APPROVED", "PENDING", "ARCHIVED", "CORRECTION_REQUESTED", "REJECTED")) { "Invalid status" }
            val fields = mapOf(
                "approvalStatus" to approvalStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                scope.rootDoc(db).collection("members").document(memberId).update(fields).await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(path, fields, mergeFields = true)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyMember(scope: FamilyDataScope, memberId: String): Result<Unit> {
        val path = "${scope.rootPath()}/members/$memberId"
        return try {
            requireAuthorizedForScope(scope)
            require(memberId.isNotBlank()) { "Member ID required" }
            try {
                scope.rootDoc(db).collection("members").document(memberId).delete().await()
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

    fun observeFamilyProfiles(
        scope: FamilyDataScope,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FamilyProfile>> = flow {
        val path = "${scope.rootPath()}/family_profiles"
        emitAll(
            scope.rootDoc(db).collection("family_profiles")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "family_profiles",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.toObjects(
                        FamilyProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.familyName.lowercase() }
                }
                .catch { error ->
                    handleStreamError(error, expectedUid, path, "family_profiles", onMetadata)
                    throw error
                }
        )
    }

    internal fun buildFamilyProfileFields(profile: FamilyProfile): Map<String, Any> {
        val safeName = profile.familyName.trim().ifBlank { profile.gujaratiFamilyName.trim() }.take(140)
        require(safeName.isNotEmpty()) { "Family name is required" }
        val safeGallery = profile.galleryUris
            .map { CloudPhotoEncoder.encodeForCloudSync(it, maxDimension = 420, maxChars = CloudPhotoEncoder.MAX_ARRAY_PHOTO_CHARS) }
            .filter { it.isNotEmpty() }
            .take(30)
        val safeProfileLevel = if (profile.profileLevel in listOf(
                FamilyProfile.PROFILE_LEVEL_MAIN_BRANCH,
                FamilyProfile.PROFILE_LEVEL_SUB_FAMILY
            )
        ) profile.profileLevel else FamilyProfile.PROFILE_LEVEL_SUB_FAMILY
        val safeLinkStatus = if (profile.linkStatus in listOf(
                FamilyProfile.LINK_STATUS_LINKED,
                FamilyProfile.LINK_STATUS_UNLINKED
            )
        ) profile.linkStatus else FamilyProfile.LINK_STATUS_LINKED
        return buildMap {
            val safeFamilyCode = profile.familyCode.trim()
                .takeIf { com.example.domain.BaglaIdSystem.isValidFamilyId(it) }
                .orEmpty()
            if (safeFamilyCode.isNotBlank()) {
                put("familyCode", safeFamilyCode)
            }
            put("familyName", safeName)
            put("gujaratiFamilyName", profile.gujaratiFamilyName.trim().take(140))
            put("logoUri", CloudPhotoEncoder.encodeForCloudSync(profile.logoUri, maxDimension = 360))
            put("coverPhotoUri", CloudPhotoEncoder.encodeForCloudSync(profile.coverPhotoUri, maxDimension = 640))
            put("introduction", profile.introduction.trim().take(1000))
            put("mainVillage", profile.mainVillage.trim().take(120))
            put("currentLocation", profile.currentLocation.trim().take(140))
            put("history", profile.history.trim().take(2000))
            put("achievements", profile.achievements.trim().take(1200))
            put("contactInfo", profile.contactInfo.trim().take(400))
            put("branchDetails", profile.branchDetails.trim().take(800))
            put("galleryUris", safeGallery)
            put("profileLevel", safeProfileLevel)
            put("mainBranchName", profile.mainBranchName.trim().take(120))
            put("parentProfileId", profile.parentProfileId.trim().take(128))
            put("subFamilyCode", profile.subFamilyCode.trim().take(40))
            put("linkStatus", safeLinkStatus)
            put("parentAncestorMemberId", profile.parentAncestorMemberId.trim().take(128))
            put("parentAncestorName", profile.parentAncestorName.trim().take(140))
            put("headMemberId", profile.headMemberId.trim().take(128))
            put("headMemberName", profile.headMemberName.trim().take(140))
            put("ancestorClues", profile.ancestorClues.trim().take(1200))
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun saveFamilyProfile(scope: FamilyDataScope, profile: FamilyProfile): Result<Unit> {
        val isEdit = profile.id.isNotBlank()
        val colRef = scope.rootDoc(db).collection("family_profiles")
        val docRef = if (isEdit) colRef.document(profile.id) else colRef.document()
        val path = docRef.path
        return try {
            requireAuthorizedForScope(scope)
            runCatching { db.enableNetwork() }
            val mutableFields = buildFamilyProfileFields(profile)
            val createPayload = mutableFields + ("createdAt" to FieldValue.serverTimestamp())
            try {
                if (isEdit) {
                    docRef.update(mutableFields).await()
                } else {
                    docRef.set(createPayload).await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(
                    documentPath = path,
                    fields = if (isEdit) mutableFields else createPayload,
                    mergeFields = isEdit
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically persists auto-assigned permanent Family IDs (`BF-0001`, ...) for existing
     * `FamilyProfile` documents lacking one, without ever overwriting an existing `familyCode`.
     */
    suspend fun migrateFamilyCodesBatch(
        scope: FamilyDataScope,
        migratedProfiles: List<FamilyProfile>
    ): Result<Int> {
        if (migratedProfiles.isEmpty()) return Result.success(0)
        val colRef = scope.rootDoc(db).collection("family_profiles")
        return try {
            requireAuthorizedForScope(scope)
            val validBatch = migratedProfiles.filter {
                it.id.isNotBlank() && com.example.domain.BaglaIdSystem.isValidFamilyId(it.familyCode)
            }.take(400)
            if (validBatch.isEmpty()) return Result.success(0)
            val batch = db.batch()
            validBatch.forEach { fp ->
                batch.update(
                    colRef.document(fp.id),
                    mapOf(
                        "familyCode" to fp.familyCode.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(validBatch.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "${scope.rootPath()}/family_profiles")
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyProfile(scope: FamilyDataScope, profileId: String): Result<Unit> {
        val path = "${scope.rootPath()}/family_profiles/$profileId"
        return try {
            requireAuthorizedForScope(scope)
            scope.rootDoc(db).collection("family_profiles").document(profileId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeActivityLogs(
        scope: FamilyDataScope,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<ActivityLog>> = flow {
        val path = "${scope.rootPath()}/activity_logs"
        emitAll(
            scope.rootDoc(db).collection("activity_logs")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "activity_logs",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.toObjects(
                        ActivityLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }.take(60)
                }
                .catch { error ->
                    handleStreamError(error, expectedUid, path, "activity_logs", onMetadata)
                    throw error
                }
        )
    }

    suspend fun recordActivityLog(
        scope: FamilyDataScope,
        action: String,
        summary: String,
        actorName: String,
        actorRole: String = "FAMILY_MEMBER"
    ): Result<Unit> {
        val docRef = scope.rootDoc(db).collection("activity_logs").document()
        val path = docRef.path
        return try {
            requireAuthorizedForScope(scope)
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

    fun observeFamilyEvents(
        scope: FamilyDataScope,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FamilyEvent>> = flow {
        val path = "${scope.rootPath()}/events"
        emitAll(
            scope.rootDoc(db).collection("events")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "events",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.toObjects(
                        FamilyEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { evt ->
                        val userChoice = evt.rsvpByUser[expectedUid]
                        if (userChoice != null) evt.copy(myRsvp = userChoice) else evt
                    }.sortedByDescending { it.eventDate }
                }
                .catch { error ->
                    handleStreamError(error, expectedUid, path, "events", onMetadata)
                    throw error
                }
        )
    }

    internal fun buildFamilyEventFields(event: FamilyEvent): Map<String, Any> {
        val safeTitle = event.title.trim().take(140)
        require(safeTitle.isNotEmpty()) { "Event title is required" }
        val safeDate = event.eventDate.trim().take(20)
        require(safeDate.length >= 4) { "Event date is required" }
        val safeCategory = if (event.category in EVENT_CATEGORIES) event.category else "EVENT"
        return buildMap {
            put("title", safeTitle)
            put("gujaratiTitle", event.gujaratiTitle.trim().take(140))
            put("category", safeCategory)
            put("eventDate", safeDate)
            put("location", event.location.trim().take(140))
            put("description", event.description.trim().take(600))
            put("attachmentUri", CloudPhotoEncoder.encodeForCloudSync(event.attachmentUri, maxDimension = 640))
            put("rsvpYes", event.rsvpYes.coerceIn(0L, 100000L))
            put("rsvpNo", event.rsvpNo.coerceIn(0L, 100000L))
            put("rsvpMaybe", event.rsvpMaybe.coerceIn(0L, 100000L))
            put("myRsvp", if (event.myRsvp in listOf("", "YES", "NO", "MAYBE")) event.myRsvp else "")
            if (event.rsvpByUser.isNotEmpty()) {
                put(
                    "rsvpByUser",
                    event.rsvpByUser.filterValues { com.example.domain.RsvpCodec.isValidEncodedValue(it) }
                )
            }
            put("updatedAt", FieldValue.serverTimestamp())
        }
    }

    suspend fun saveFamilyEvent(scope: FamilyDataScope, event: FamilyEvent): Result<Unit> {
        val isEdit = event.id.isNotBlank()
        val colRef = scope.rootDoc(db).collection("events")
        val docRef = if (isEdit) colRef.document(event.id) else colRef.document()
        val path = docRef.path
        return try {
            val uid = requireAuthorizedForScope(scope)
            runCatching { db.enableNetwork() }
            val mutableFields = buildFamilyEventFields(event)
            val createPayload = mutableFields + mapOf(
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )
            try {
                if (isEdit) {
                    docRef.update(mutableFields).await()
                } else {
                    docRef.set(createPayload).await()
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(
                    documentPath = path,
                    fields = if (isEdit) mutableFields else createPayload,
                    mergeFields = isEdit
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isEdit) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFamilyEvent(scope: FamilyDataScope, eventId: String): Result<Unit> {
        val path = "${scope.rootPath()}/events/$eventId"
        return try {
            requireAuthorizedForScope(scope)
            try {
                scope.rootDoc(db).collection("events").document(eventId).delete().await()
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

    fun observeGalleryItems(
        scope: FamilyDataScope,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<GalleryItem>> = flow {
        val path = "${scope.rootPath()}/gallery_items"
        emitAll(
            scope.rootDoc(db).collection("gallery_items")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "gallery_items",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.toObjects(
                        GalleryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleStreamError(error, expectedUid, path, "gallery_items", onMetadata)
                    throw error
                }
        )
    }

    internal fun buildGalleryItemPayload(item: GalleryItem): Map<String, Any> {
        val safeTitle = item.title.trim().take(120)
        require(safeTitle.isNotEmpty()) { "Photo title is required" }
        val safeAlbum = item.albumName.trim().ifBlank { "પરિવાર" }.take(80)
        val safeUri = CloudPhotoEncoder.encodeForCloudSync(item.photoUri, maxDimension = 640)
        require(safeUri.isNotEmpty()) { "Photo URI is required" }
        return mapOf(
            "title" to safeTitle,
            "albumName" to safeAlbum,
            "photoUri" to safeUri,
            "capturedDate" to item.capturedDate.trim().take(20),
            "notes" to item.notes.trim().take(300),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    suspend fun addGalleryItem(scope: FamilyDataScope, item: GalleryItem): Result<Unit> {
        val colRef = scope.rootDoc(db).collection("gallery_items")
        val docRef = colRef.document()
        val path = docRef.path
        return try {
            val uid = requireAuthorizedForScope(scope)
            val payload = buildGalleryItemPayload(item) + ("createdBy" to uid)
            try {
                docRef.set(payload).await()
            } catch (e: FirebaseFirestoreException) {
                val uriStr = payload["photoUri"] as? String ?: ""
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && uriStr.length > 500) {
                    val fallbackUri = item.photoUri.trim().take(500)
                    if (fallbackUri.isNotEmpty()) {
                        docRef.set(payload + ("photoUri" to fallbackUri)).await()
                    } else throw e
                } else throw e
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGalleryItem(scope: FamilyDataScope, item: GalleryItem): Result<Unit> {
        if (item.id.isBlank()) return addGalleryItem(scope, item)
        val docRef = scope.rootDoc(db).collection("gallery_items").document(item.id)
        val path = docRef.path
        return try {
            requireAuthorizedForScope(scope)
            val safeTitle = item.title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Photo title is required" }
            val safeAlbum = item.albumName.trim().ifBlank { "પરિવાર" }.take(80)
            val safeUri = CloudPhotoEncoder.encodeForCloudSync(item.photoUri, maxDimension = 640)
            require(safeUri.isNotEmpty()) { "Photo URI is required" }
            val fields = mapOf<String, Any>(
                "title" to safeTitle,
                "albumName" to safeAlbum,
                "photoUri" to safeUri,
                "capturedDate" to item.capturedDate.trim().take(20),
                "notes" to item.notes.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                try {
                    docRef.update(fields).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && safeUri.length > 500) {
                        val fallbackUri = item.photoUri.trim().take(500)
                        if (fallbackUri.isNotEmpty()) {
                            docRef.update(fields + ("photoUri" to fallbackUri)).await()
                        } else throw e
                    } else throw e
                }
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(documentPath = path, fields = fields, mergeFields = true)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGalleryItem(scope: FamilyDataScope, itemId: String): Result<Unit> {
        val path = "${scope.rootPath()}/gallery_items/$itemId"
        return try {
            requireAuthorizedForScope(scope)
            scope.rootDoc(db).collection("gallery_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}

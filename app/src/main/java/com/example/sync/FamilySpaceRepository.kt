package com.example.sync

import com.example.data.EcosystemRepository
import com.example.data.FAMILY_ACCESS_STATUSES
import com.example.data.FamilyAccessMember
import com.example.data.FamilyDataScope
import com.example.data.FamilyJoinCode
import com.example.data.FamilyRepository
import com.example.data.FamilySpace
import com.example.data.LocalEcosystemStore
import com.example.data.LocalFamilyStore
import com.example.data.MEMBER_ROLES
import com.example.data.MigrationSummary
import com.example.data.StreamSyncMeta
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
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
import java.security.SecureRandom

/**
 * Manages Shared Multi-Member Family Spaces (`/families/{familyId}`), exact-code lookup
 * (`/family_join_codes/{joinCode}`), per-family RBAC (`/families/{familyId}/members_access/{uid}`),
 * and safe non-destructive one-tap migration from Personal Cloud or Local Device Mode.
 */
class FamilySpaceRepository(
    private val db: FirebaseFirestore,
    private val familyRepository: FamilyRepository,
    private val ecosystemRepository: EcosystemRepository,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val secureRandom = SecureRandom()

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun generateJoinCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = buildString(6) {
            repeat(6) { append(alphabet[secureRandom.nextInt(alphabet.length)]) }
        }
        return "BG$suffix"
    }

    fun observeFamilySpace(
        familyId: String,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<FamilySpace?> = flow {
        val path = "families/$familyId"
        emitAll(
            db.collection("families").document(familyId)
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "family_space",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    if (snap.exists()) {
                        snap.toObject(FamilySpace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeFamilyAccessMembers(
        familyId: String,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FamilyAccessMember>> = flow {
        val path = "families/$familyId/members_access"
        emitAll(
            db.collection("families").document(familyId).collection("members_access")
                .snapshots(MetadataChanges.INCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "family_access",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    snap.toObjects(FamilyAccessMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    /**
     * Atomically creates a new Shared Family Space, registers the creator as SUPER_ADMIN,
     * registers the exact invite code lookup, and binds `users/{uid}.activeFamilyId`.
     */
    suspend fun createSharedFamilySpace(
        familyName: String,
        gujaratiFamilyName: String,
        village: String,
        creatorDisplayName: String,
        creatorEmail: String?
    ): Result<FamilySpace> {
        val familyDoc = db.collection("families").document()
        val path = familyDoc.path
        return try {
            val uid = requireUserId()
            // Guarantee /users/{uid} exists before batch.update(userDoc, ...)
            familyRepository.ensureUserProfile(uid, creatorDisplayName, creatorEmail).getOrThrow()
            val safeEnName = familyName.trim().ifBlank { "Bagla Parivar" }.take(120)
            val safeGuName = gujaratiFamilyName.trim().ifBlank { "બગલા પરિવાર" }.take(120)
            val safeVillage = village.trim().take(80)
            val joinCode = generateJoinCode()

            val accessDoc = familyDoc.collection("members_access").document(uid)
            val codeDoc = db.collection("family_join_codes").document(joinCode)
            val userDoc = db.collection("users").document(uid)

            val batch = db.batch()
            batch.set(
                familyDoc,
                mapOf(
                    "familyName" to safeEnName,
                    "gujaratiFamilyName" to safeGuName,
                    "joinCode" to joinCode,
                    "createdBy" to uid,
                    "village" to safeVillage,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                accessDoc,
                mapOf(
                    "uid" to uid,
                    "displayName" to creatorDisplayName.trim().ifBlank { "Bagla Admin" }.take(100),
                    "email" to (creatorEmail?.trim()?.take(160) ?: ""),
                    "role" to "SUPER_ADMIN",
                    "status" to "APPROVED",
                    "joinCode" to joinCode,
                    "joinedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                codeDoc,
                mapOf(
                    "familyId" to familyDoc.id,
                    "familyName" to safeEnName,
                    "gujaratiFamilyName" to safeGuName,
                    "createdBy" to uid,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userDoc,
                mapOf(
                    "activeFamilyId" to familyDoc.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                FamilySpace(
                    id = familyDoc.id,
                    familyName = safeEnName,
                    gujaratiFamilyName = safeGuName,
                    joinCode = joinCode,
                    createdBy = uid,
                    village = safeVillage
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Joins an existing Shared Family Space by exact invite code (`/family_join_codes/{code}`).
     * Zero-trust rules verify that `joinCode` matches the family document's active code and enforce
     * non-privileged initial role (`FAMILY_MEMBER`).
     */
    suspend fun joinFamilyByCode(
        rawCode: String,
        displayName: String,
        email: String?
    ): Result<FamilyJoinCode> {
        val code = rawCode.trim().uppercase().replace(" ", "")
        val codePath = "family_join_codes/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 6..16 && code.matches(Regex("^[A-Z0-9]+$"))) {
                "અમાન્ય પરિવાર કોડ (Invalid invite code format)"
            }
            // Guarantee /users/{uid} exists before batch.update(userDoc, ...)
            familyRepository.ensureUserProfile(uid, displayName, email).getOrThrow()
            val codeSnap = db.collection("family_join_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("આ ઇન્વાઇટ કોડ મળ્યો નથી. કૃપા કરીને સાચો કોડ તપાસો."))
            }
            val invite = codeSnap.toObject(FamilyJoinCode::class.java)
                ?: return Result.failure(IllegalStateException("Invalid invite metadata"))
            if (!invite.active || invite.familyId.isBlank()) {
                return Result.failure(IllegalStateException("આ ઇન્વાઇટ કોડ હવે નિષ્ક્રિય છે."))
            }

            val familyId = invite.familyId
            val accessDoc = db.collection("families").document(familyId)
                .collection("members_access").document(uid)
            val existingAccess = runCatching { accessDoc.get().await() }.getOrNull()

            val batch = db.batch()
            if (existingAccess == null || !existingAccess.exists()) {
                batch.set(
                    accessDoc,
                    mapOf(
                        "uid" to uid,
                        "displayName" to displayName.trim().ifBlank { "Bagla Member" }.take(100),
                        "email" to (email?.trim()?.take(160) ?: ""),
                        "role" to "FAMILY_MEMBER",
                        "status" to "APPROVED",
                        "joinCode" to code,
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "activeFamilyId" to familyId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(invite)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, codePath)
            Result.failure(e)
        }
    }

    suspend fun switchToPersonalCloud(): Result<Unit> {
        val uid = runCatching { requireUserId() }.getOrElse { return Result.failure(it) }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "activeFamilyId" to "",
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

    suspend fun updateMemberAccessRole(
        familyId: String,
        targetUid: String,
        newRole: String,
        newStatus: String
    ): Result<Unit> {
        val path = "families/$familyId/members_access/$targetUid"
        return try {
            requireUserId()
            require(familyId.isNotBlank() && targetUid.isNotBlank())
            require(newRole in MEMBER_ROLES) { "Invalid role" }
            require(newStatus in FAMILY_ACCESS_STATUSES) { "Invalid status" }
            db.collection("families").document(familyId)
                .collection("members_access").document(targetUid)
                .update(
                    mapOf(
                        "role" to newRole,
                        "status" to newStatus,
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

    suspend fun hasPersonalCloudData(userId: String): Boolean {
        return try {
            val uid = requireUserId()
            if (uid != userId) return false
            val userDoc = db.collection("users").document(userId)
            val checks = listOf(
                "family_members",
                "family_profiles",
                "family_events",
                "businesses",
                "community_records"
            )
            checks.any { col ->
                !userDoc.collection(col).limit(1).get().await().isEmpty
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Non-destructively copies all shared collections from `/users/{uid}/...` into
     * `/families/{familyId}/...` using chunked WriteBatches. Preserves document IDs
     * so re-running is idempotent and NEVER deletes source personal records.
     * Private vaults (`health_records`, `vyavahar_entries`) are NEVER migrated to shared family.
     */
    suspend fun migratePersonalCloudToSharedFamily(
        userId: String,
        familyId: String
    ): Result<MigrationSummary> {
        val path = "families/$familyId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(familyId.isNotBlank()) { "Family ID required" }

            val srcRoot = db.collection("users").document(userId)
            val dstRoot = db.collection("families").document(familyId)

            val memberCount = copyCollectionBatch(srcRoot, dstRoot, "family_members")
            val profileCount = copyCollectionBatch(srcRoot, dstRoot, "family_profiles")
            val eventCount = copyCollectionBatch(srcRoot, dstRoot, "family_events")
            val galleryCount = copyCollectionBatch(srcRoot, dstRoot, "gallery_items")
            val businessCount = copyCollectionBatch(srcRoot, dstRoot, "businesses")
            val communityCount = copyCollectionBatch(srcRoot, dstRoot, "community_records")

            Result.success(
                MigrationSummary(
                    membersCopied = memberCount,
                    profilesCopied = profileCount,
                    eventsCopied = eventCount,
                    galleryCopied = galleryCount,
                    businessesCopied = businessCount,
                    communityCopied = communityCount
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun copyCollectionBatch(
        srcRoot: com.google.firebase.firestore.DocumentReference,
        dstRoot: com.google.firebase.firestore.DocumentReference,
        collectionName: String
    ): Int {
        val srcSnap = srcRoot.collection(collectionName).get().await()
        if (srcSnap.isEmpty) return 0
        val existingDstIds = dstRoot.collection(collectionName).get().await()
            .documents.map { it.id }.toSet()
        val docsToCreate = srcSnap.documents.filter { it.id !in existingDstIds }
        if (docsToCreate.isEmpty()) return 0
        var copied = 0
        docsToCreate.chunked(350).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { doc ->
                val data = doc.data?.toMutableMap() ?: return@forEach
                data["createdAt"] = FieldValue.serverTimestamp()
                data["updatedAt"] = FieldValue.serverTimestamp()
                if (collectionName == "family_members") {
                    data["memberRole"] = "FAMILY_MEMBER"
                }
                batch.set(dstRoot.collection(collectionName).document(doc.id), data)
                copied++
            }
            batch.commit().await()
        }
        return copied
    }

    /**
     * Non-destructively uploads device-local data (saved while using No-Gmail Local Mode)
     * into the user's active cloud scope (Shared Family or Personal Cloud).
     * Private Health Vault & Vyavahar Diary are ALWAYS uploaded strictly to `/users/{uid}/...`.
     */
    suspend fun migrateLocalDeviceToCloud(
        userId: String,
        targetScope: FamilyDataScope,
        localFamilyStore: LocalFamilyStore,
        localEcosystemStore: LocalEcosystemStore
    ): Result<MigrationSummary> {
        val path = targetScope.rootPath()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val targetRoot = targetScope.rootDoc(db)
            val privateRoot = db.collection("users").document(userId)

            val members = localFamilyStore.loadMembers()
            val profiles = localFamilyStore.loadFamilyProfiles()
            val events = localFamilyStore.loadEvents()
            val gallery = localFamilyStore.loadGallery()
            val businesses = localEcosystemStore.loadBusinesses()
            val community = localEcosystemStore.loadCommunityRecords()
            val health = localEcosystemStore.loadHealthRecords()
            val vyavahar = localEcosystemStore.loadVyavaharEntries()

            val existingMembers = targetRoot.collection("family_members").get().await().documents.map { it.id }.toSet()
            val existingProfiles = targetRoot.collection("family_profiles").get().await().documents.map { it.id }.toSet()
            val existingEvents = targetRoot.collection("family_events").get().await().documents.map { it.id }.toSet()
            val existingGallery = targetRoot.collection("gallery_items").get().await().documents.map { it.id }.toSet()
            val existingBiz = targetRoot.collection("businesses").get().await().documents.map { it.id }.toSet()
            val existingCom = targetRoot.collection("community_records").get().await().documents.map { it.id }.toSet()
            val existingHealth = privateRoot.collection("health_records").get().await().documents.map { it.id }.toSet()
            val existingVyavahar = privateRoot.collection("vyavahar_entries").get().await().documents.map { it.id }.toSet()

            val operations = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            var copiedMembers = 0
            var copiedProfiles = 0
            var copiedEvents = 0
            var copiedGallery = 0
            var copiedBiz = 0
            var copiedCom = 0
            var copiedHealth = 0
            var copiedVyavahar = 0

            members.forEach { m ->
                val docId = sanitizeDocId(m.id, "loc_mem")
                if (docId !in existingMembers) {
                    val safeMember = m.copy(memberRole = "FAMILY_MEMBER")
                    val payload = familyRepository.buildMemberMutableFields(safeMember, allowPrivilegedFields = true) +
                        ("createdAt" to FieldValue.serverTimestamp())
                    operations += targetRoot.collection("family_members").document(docId) to payload
                    copiedMembers++
                }
            }
            profiles.forEach { p ->
                val docId = sanitizeDocId(p.id, "loc_prof")
                if (docId !in existingProfiles) {
                    val payload = familyRepository.buildFamilyProfileFields(p) +
                        ("createdAt" to FieldValue.serverTimestamp())
                    operations += targetRoot.collection("family_profiles").document(docId) to payload
                    copiedProfiles++
                }
            }
            events.forEach { ev ->
                val docId = sanitizeDocId(ev.id, "loc_evt")
                if (docId !in existingEvents) {
                    val payload = familyRepository.buildFamilyEventFields(ev) +
                        ("createdAt" to FieldValue.serverTimestamp())
                    operations += targetRoot.collection("family_events").document(docId) to payload
                    copiedEvents++
                }
            }
            gallery.forEach { g ->
                if (g.title.isNotBlank() && g.photoUri.isNotBlank()) {
                    val docId = sanitizeDocId(g.id, "loc_gal")
                    if (docId !in existingGallery) {
                        operations += targetRoot.collection("gallery_items").document(docId) to
                            familyRepository.buildGalleryItemPayload(g)
                        copiedGallery++
                    }
                }
            }
            businesses.forEach { b ->
                if (b.businessName.isNotBlank()) {
                    val docId = sanitizeDocId(b.id, "loc_biz")
                    if (docId !in existingBiz) {
                        val payload = ecosystemRepository.buildBusinessFields(b) +
                            ("createdAt" to FieldValue.serverTimestamp())
                        operations += targetRoot.collection("businesses").document(docId) to payload
                        copiedBiz++
                    }
                }
            }
            community.forEach { c ->
                if (c.title.isNotBlank() || c.gujaratiTitle.isNotBlank()) {
                    val docId = sanitizeDocId(c.id, "loc_com")
                    if (docId !in existingCom) {
                        val payload = ecosystemRepository.buildCommunityRecordFields(c) +
                            ("createdAt" to FieldValue.serverTimestamp())
                        operations += targetRoot.collection("community_records").document(docId) to payload
                        copiedCom++
                    }
                }
            }
            // Private Health Vault & Vyavahar ALWAYS go to /users/{uid}/...
            health.forEach { h ->
                if (h.title.isNotBlank()) {
                    val docId = sanitizeDocId(h.id, "loc_hr")
                    if (docId !in existingHealth) {
                        val payload = ecosystemRepository.buildHealthRecordFields(h) +
                            ("createdAt" to FieldValue.serverTimestamp())
                        operations += privateRoot.collection("health_records").document(docId) to payload
                        copiedHealth++
                    }
                }
            }
            vyavahar.forEach { v ->
                if (v.eventName.isNotBlank() && v.personName.isNotBlank()) {
                    val docId = sanitizeDocId(v.id, "loc_vy")
                    if (docId !in existingVyavahar) {
                        val payload = ecosystemRepository.buildVyavaharEntryFields(v) +
                            ("createdAt" to FieldValue.serverTimestamp())
                        operations += privateRoot.collection("vyavahar_entries").document(docId) to payload
                        copiedVyavahar++
                    }
                }
            }

            operations.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { (ref, data) ->
                    batch.set(ref, data)
                }
                batch.commit().await()
            }

            Result.success(
                MigrationSummary(
                    membersCopied = copiedMembers,
                    profilesCopied = copiedProfiles,
                    eventsCopied = copiedEvents,
                    galleryCopied = copiedGallery,
                    businessesCopied = copiedBiz,
                    communityCopied = copiedCom,
                    healthCopied = copiedHealth,
                    vyavaharCopied = copiedVyavahar
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun sanitizeDocId(rawId: String, prefix: String): String {
        val cleaned = rawId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        return if (cleaned.isNotBlank()) cleaned else "${prefix}_${System.nanoTime()}"
    }
}

package com.example.sync

import android.util.Log
import com.example.data.EcosystemRepository
import com.example.data.FAMILY_ACCESS_STATUSES
import com.example.data.FamilyAccessMember
import com.example.data.FamilyDataScope
import com.example.data.FamilyMember
import com.example.data.FamilyRepository
import com.example.data.FamilySpace
import com.example.data.ForceSyncResult
import com.example.data.GLOBAL_BAGLA_SCOPE
import com.example.data.GLOBAL_FAMILY_ID
import com.example.data.LocalEcosystemStore
import com.example.data.LocalFamilyStore
import com.example.data.MEMBER_ROLES
import com.example.data.MigrationSummary
import com.example.data.StreamSyncMeta
import com.example.firebase.FirestoreRestFallbackClient
import com.example.firebase.OperationType
import com.example.firebase.formatFirestoreError
import com.example.firebase.handleFirestoreError
import com.example.firebase.isOfflineOrUnavailable
import com.example.firebase.requireActiveFirebaseUser
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Manages the single Global Shared Family Space (`families/bagla_parivar_global`),
 * connected member access roles (`families/bagla_parivar_global/members_access/{uid}`),
 * automatic idempotent migration, and direct manual Force Push/Pull sync against
 * `families/bagla_parivar_global/members` with automatic Cloud Firestore REST API fallback.
 */
class FamilySpaceRepository(
    private val db: FirebaseFirestore,
    private val familyRepository: FamilyRepository,
    private val ecosystemRepository: EcosystemRepository,
    private val auth: FirebaseAuth = Firebase.auth,
    private val restClient: FirestoreRestFallbackClient? = null
) {
    private suspend fun requireUserId(): String = requireActiveFirebaseUser(auth)

    fun observeFamilySpace(
        familyId: String = GLOBAL_FAMILY_ID,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<FamilySpace?> = flow {
        val path = "families/$familyId"
        emitAll(
            db.collection("families").document(familyId)
                .snapshots(MetadataChanges.EXCLUDE)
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
                        onMetadata(
                            StreamSyncMeta(
                                streamKey = "family_space",
                                isFromCache = true,
                                hasPendingWrites = false,
                                errorMessage = formatFirestoreError(ex)
                            )
                        )
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeFamilyAccessMembers(
        familyId: String = GLOBAL_FAMILY_ID,
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<FamilyAccessMember>> = flow {
        val path = "families/$familyId/members_access"
        emitAll(
            db.collection("families").document(familyId).collection("members_access")
                .snapshots(MetadataChanges.EXCLUDE)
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
                        onMetadata(
                            StreamSyncMeta(
                                streamKey = "family_access",
                                isFromCache = true,
                                hasPendingWrites = false,
                                errorMessage = formatFirestoreError(ex)
                            )
                        )
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeMyFamilyAccess(
        familyId: String = GLOBAL_FAMILY_ID,
        userId: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<FamilyAccessMember?> = flow {
        val path = "families/$familyId/members_access/$userId"
        emitAll(
            db.collection("families").document(familyId)
                .collection("members_access").document(userId)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snap ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "my_family_access",
                            isFromCache = snap.metadata.isFromCache,
                            hasPendingWrites = snap.metadata.hasPendingWrites()
                        )
                    )
                    if (snap.exists()) {
                        snap.toObject(FamilyAccessMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == userId) {
                        onMetadata(
                            StreamSyncMeta(
                                streamKey = "my_family_access",
                                isFromCache = true,
                                hasPendingWrites = false,
                                errorMessage = formatFirestoreError(ex)
                            )
                        )
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    /**
     * Ensures `families/bagla_parivar_global` exists, registers the signed-in Google account in
     * `members_access/{uid}` without invite codes, and returns any previous `activeFamilyId`.
     */
    suspend fun ensureGlobalFamilyMembership(
        userId: String,
        displayName: String,
        email: String?,
        isBootstrappedAdmin: Boolean
    ): Result<String> {
        val path = "families/$GLOBAL_FAMILY_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            runCatching { db.enableNetwork().await() }

            val userDocRef = db.collection("users").document(uid)
            val existingUserSnap = runCatching { userDocRef.get().await() }.getOrNull()
            val previousFamilyId = existingUserSnap?.getString("activeFamilyId")?.trim().orEmpty()

            familyRepository.ensureUserProfile(uid, displayName, email).getOrThrow()

            val globalDocRef = db.collection("families").document(GLOBAL_FAMILY_ID)
            val globalSnap = globalDocRef.get().await()
            if (!globalSnap.exists()) {
                globalDocRef.set(
                    mapOf(
                        "familyName" to "Global Bagla Parivar",
                        "gujaratiFamilyName" to "ગ્લોબલ બગલા પરિવાર",
                        "joinCode" to "GLOBAL",
                        "createdBy" to uid,
                        "village" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val accessDocRef = globalDocRef.collection("members_access").document(uid)
            val accessSnap = accessDocRef.get().await()
            val safeName = displayName.trim().ifBlank { "Bagla Member" }.take(100)
            val safeEmail = email?.trim()?.take(160).orEmpty()
            val desiredRole = if (isBootstrappedAdmin) "SUPER_ADMIN" else "FAMILY_MEMBER"
            val initialStatus = if (isBootstrappedAdmin) "APPROVED" else "PENDING"

            if (!accessSnap.exists()) {
                accessDocRef.set(
                    mapOf(
                        "uid" to uid,
                        "displayName" to safeName,
                        "email" to safeEmail,
                        "role" to desiredRole,
                        "status" to initialStatus,
                        "isApproved" to isBootstrappedAdmin,
                        "joinCode" to "GLOBAL",
                        "joinedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else if (isBootstrappedAdmin && (accessSnap.getString("role") != "SUPER_ADMIN" || accessSnap.getString("status") != "APPROVED")) {
                accessDocRef.update(
                    mapOf(
                        "role" to "SUPER_ADMIN",
                        "status" to "APPROVED",
                        "isApproved" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (previousFamilyId != GLOBAL_FAMILY_ID) {
                runCatching {
                    userDocRef.update(
                        mapOf(
                            "activeFamilyId" to GLOBAL_FAMILY_ID,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            Result.success(previousFamilyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val rest = restClient
            if (rest != null && isOfflineOrUnavailable(e)) {
                return try {
                    Log.w(TAG, "ensureGlobalFamilyMembership SDK offline -> falling back to Firestore REST API")
                    rest.ensureGlobalFamilyAndAccessRest(
                        userId = userId,
                        displayName = displayName,
                        email = email,
                        isBootstrappedAdmin = isBootstrappedAdmin
                    )
                    Result.success("")
                } catch (restErr: Exception) {
                    if (restErr is CancellationException) throw restErr
                    handleFirestoreError(restErr, OperationType.WRITE, path)
                    Result.failure(restErr)
                }
            }
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberAccessRole(
        familyId: String = GLOBAL_FAMILY_ID,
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
            val fields = mapOf(
                "role" to newRole,
                "status" to newStatus,
                "isApproved" to newStatus.equals("APPROVED", ignoreCase = true),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                db.collection("families").document(familyId)
                    .collection("members_access").document(targetUid)
                    .update(fields)
                    .await()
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

    /**
     * Direct Force Push & Pull sync against `families/bagla_parivar_global/members` (and other global collections).
     * Forces a live server round-trip (`Source.SERVER`), pushes any missing in-memory, local, personal,
     * or legacy members via direct `set(...)`, re-reads `families/bagla_parivar_global/members` from server,
     * and returns the exact verified cloud member count (or exact Firebase error code on failure).
     */
    suspend fun forcePushPullGlobalMembers(
        userId: String,
        displayName: String,
        email: String?,
        isBootstrappedAdmin: Boolean,
        isAdmin: Boolean,
        inMemoryMembers: List<FamilyMember>,
        localFamilyStore: LocalFamilyStore?,
        localEcosystemStore: LocalEcosystemStore?
    ): ForceSyncResult {
        val membersPath = "families/$GLOBAL_FAMILY_ID/members"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            runCatching { db.enableNetwork().await() }

            // 1. Ensure global space & user access doc exist (surface exact error if rules deny)
            val prevFamilyId = ensureGlobalFamilyMembership(
                userId = uid,
                displayName = displayName,
                email = email,
                isBootstrappedAdmin = isBootstrappedAdmin
            ).getOrThrow()

            val globalRoot = db.collection("families").document(GLOBAL_FAMILY_ID)
            val globalMembersCol = globalRoot.collection("members")

            // 2. Direct live server pull (`getDocs` from Source.SERVER)
            val serverSnapBefore = globalMembersCol.get(Source.SERVER).await()
            val existingGlobalIds = serverSnapBefore.documents.map { it.id }.toMutableSet()

            var pushedMembers = 0

            // 3. Direct push (`setDoc`) of any in-memory or local members missing from server
            val candidateMembers = buildList {
                addAll(inMemoryMembers)
                if (localFamilyStore != null) addAll(localFamilyStore.loadMembers())
            }
            for (member in candidateMembers) {
                if (member.fullName.isBlank() && member.gujaratiName.isBlank()) continue
                val docId = sanitizeDocId(member.id, "mem")
                if (docId !in existingGlobalIds) {
                    val safeMember = member.copy(memberRole = "FAMILY_MEMBER")
                    val payload = familyRepository.buildMemberMutableFields(
                        member = safeMember,
                        allowPrivilegedFields = true
                    ) + mapOf(
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    globalMembersCol.document(docId).set(payload).await()
                    existingGlobalIds += docId
                    pushedMembers++
                }
            }

            // 4. Also merge any missing records from personal UID path, legacy subcollections, and local store
            val migrationSummary = autoMigrateAllDataToGlobal(
                userId = uid,
                previousFamilyId = prevFamilyId,
                localFamilyStore = localFamilyStore,
                localEcosystemStore = localEcosystemStore,
                isAdmin = isAdmin
            ).getOrDefault(MigrationSummary())

            pushedMembers += migrationSummary.membersCopied
            val otherSynced = migrationSummary.totalCopied - migrationSummary.membersCopied

            // 5. Final verified server pull to get the exact authoritative cloud member count
            val serverSnapAfter = globalMembersCol.get(Source.SERVER).await()
            val syncedMembers = serverSnapAfter.toObjects(
                FamilyMember::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() })

            ForceSyncResult(
                success = true,
                totalCloudMembers = syncedMembers.size,
                pushedMembers = pushedMembers,
                otherRecordsSynced = otherSynced,
                usedRestFallback = false,
                syncedMembers = syncedMembers
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val rest = restClient
            if (rest != null && isOfflineOrUnavailable(e)) {
                return forcePushPullGlobalMembersViaRest(
                    rest = rest,
                    userId = userId,
                    displayName = displayName,
                    email = email,
                    isBootstrappedAdmin = isBootstrappedAdmin,
                    inMemoryMembers = inMemoryMembers,
                    localFamilyStore = localFamilyStore,
                    localEcosystemStore = localEcosystemStore
                )
            }
            handleFirestoreError(e, OperationType.WRITE, membersPath)
            ForceSyncResult(
                success = false,
                errorMessage = formatFirestoreError(e)
            )
        }
    }

    /**
     * Full Cloud Firestore REST API v1 fallback for Force Push & Pull sync when the Android SDK
     * reports `[UNAVAILABLE]` or `client is offline`.
     */
    private suspend fun forcePushPullGlobalMembersViaRest(
        rest: FirestoreRestFallbackClient,
        userId: String,
        displayName: String,
        email: String?,
        isBootstrappedAdmin: Boolean,
        inMemoryMembers: List<FamilyMember>,
        localFamilyStore: LocalFamilyStore?,
        localEcosystemStore: LocalEcosystemStore?
    ): ForceSyncResult {
        val membersPath = "families/$GLOBAL_FAMILY_ID/members"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            // 1. Ensure global space + member access via REST
            rest.ensureGlobalFamilyAndAccessRest(
                userId = uid,
                displayName = displayName,
                email = email,
                isBootstrappedAdmin = isBootstrappedAdmin
            )

            // 2. Pull existing global members via REST GET
            val existingDocs = rest.listGlobalMembers()
            val existingGlobalIds = existingDocs.map { it.id }.toMutableSet()

            // 3. Push any missing in-memory or local members via REST PATCH
            var pushedMembers = 0
            val candidateMembers = buildList {
                addAll(inMemoryMembers)
                if (localFamilyStore != null) addAll(localFamilyStore.loadMembers())
            }
            for (member in candidateMembers) {
                if (member.fullName.isBlank() && member.gujaratiName.isBlank()) continue
                val docId = sanitizeDocId(member.id, "mem")
                if (docId !in existingGlobalIds) {
                    val safeMember = member.copy(memberRole = "FAMILY_MEMBER")
                    val payload = familyRepository.buildMemberMutableFields(
                        member = safeMember,
                        allowPrivilegedFields = true
                    ) + mapOf(
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    rest.patchDocument("$membersPath/$docId", payload, mergeFields = false)
                    existingGlobalIds += docId
                    pushedMembers++
                }
            }

            // 4. Also push any missing local events, businesses, and bulletins via REST
            var otherSynced = 0
            if (localFamilyStore != null) {
                val existingEventIds = runCatching {
                    rest.listGlobalEvents(uid).map { it.id }.toMutableSet()
                }.getOrElse { mutableSetOf() }
                for (event in localFamilyStore.loadEvents()) {
                    if (event.title.isBlank() || event.eventDate.length < 4) continue
                    val docId = sanitizeDocId(event.id, "evt")
                    if (docId !in existingEventIds) {
                        val payload = familyRepository.buildFamilyEventFields(event) + mapOf(
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        runCatching {
                            rest.patchDocument("families/$GLOBAL_FAMILY_ID/events/$docId", payload, mergeFields = false)
                            existingEventIds += docId
                            otherSynced++
                        }
                    }
                }
            }
            if (localEcosystemStore != null) {
                val existingBizIds = runCatching {
                    rest.listGlobalBusinesses().map { it.id }.toMutableSet()
                }.getOrElse { mutableSetOf() }
                for (biz in localEcosystemStore.loadBusinesses()) {
                    if (biz.businessName.isBlank()) continue
                    val docId = sanitizeDocId(biz.id, "biz")
                    if (docId !in existingBizIds) {
                        val payload = ecosystemRepository.buildBusinessFields(biz) + mapOf(
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        runCatching {
                            rest.patchDocument("families/$GLOBAL_FAMILY_ID/businesses/$docId", payload, mergeFields = false)
                            existingBizIds += docId
                            otherSynced++
                        }
                    }
                }
                val existingBulIds = runCatching {
                    rest.listGlobalBulletins().map { it.id }.toMutableSet()
                }.getOrElse { mutableSetOf() }
                for (rec in localEcosystemStore.loadCommunityRecords()) {
                    if (rec.title.isBlank() && rec.gujaratiTitle.isBlank()) continue
                    val docId = sanitizeDocId(rec.id, "bul")
                    if (docId !in existingBulIds) {
                        val payload = ecosystemRepository.buildCommunityRecordFields(rec) + mapOf(
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        runCatching {
                            rest.patchDocument("families/$GLOBAL_FAMILY_ID/bulletins/$docId", payload, mergeFields = false)
                            existingBulIds += docId
                            otherSynced++
                        }
                    }
                }
            }

            // 5. Final authoritative pull of all global members via REST GET
            val allCloudMembers = rest.listGlobalMembers()
            ForceSyncResult(
                success = true,
                totalCloudMembers = allCloudMembers.size,
                pushedMembers = pushedMembers,
                otherRecordsSynced = otherSynced,
                usedRestFallback = true,
                syncedMembers = allCloudMembers
            )
        } catch (restErr: CancellationException) {
            throw restErr
        } catch (restErr: Exception) {
            handleFirestoreError(restErr, OperationType.WRITE, membersPath)
            ForceSyncResult(
                success = false,
                usedRestFallback = true,
                errorMessage = formatFirestoreError(restErr)
            )
        }
    }

    /**
     * Automatically migrates and merges any missing records into `families/bagla_parivar_global/{...}`
     * from device-local storage, personal UID paths, legacy subcollections, and legacy `/app_releases`.
     * Idempotent & non-destructive; private health & vyavahar vaults remain strictly under `/users/{uid}/...`.
     */
    suspend fun autoMigrateAllDataToGlobal(
        userId: String,
        previousFamilyId: String,
        localFamilyStore: LocalFamilyStore?,
        localEcosystemStore: LocalEcosystemStore?,
        isAdmin: Boolean
    ): Result<MigrationSummary> {
        val path = "families/$GLOBAL_FAMILY_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }

            val globalRoot = db.collection("families").document(GLOBAL_FAMILY_ID)
            val personalRoot = db.collection("users").document(userId)

            var membersCopied = 0
            var profilesCopied = 0
            var eventsCopied = 0
            var galleryCopied = 0
            var businessesCopied = 0
            var communityCopied = 0
            var releasesCopied = 0
            var healthCopied = 0
            var vyavaharCopied = 0

            // 1. Merge from local device storage
            if (localFamilyStore != null && localEcosystemStore != null) {
                val localResult = migrateLocalDeviceToCloud(
                    userId = userId,
                    targetScope = GLOBAL_BAGLA_SCOPE,
                    localFamilyStore = localFamilyStore,
                    localEcosystemStore = localEcosystemStore
                ).getOrNull()
                if (localResult != null) {
                    membersCopied += localResult.membersCopied
                    profilesCopied += localResult.profilesCopied
                    eventsCopied += localResult.eventsCopied
                    galleryCopied += localResult.galleryCopied
                    businessesCopied += localResult.businessesCopied
                    communityCopied += localResult.communityCopied
                    healthCopied += localResult.healthCopied
                    vyavaharCopied += localResult.vyavaharCopied
                }
            }

            // 2. Merge from personal UID cloud path (/users/{uid}/...) -> global collections
            val personalMerged = copyLegacySpaceToGlobal(personalRoot, globalRoot)
            membersCopied += personalMerged.membersCopied
            profilesCopied += personalMerged.profilesCopied
            eventsCopied += personalMerged.eventsCopied
            galleryCopied += personalMerged.galleryCopied
            businessesCopied += personalMerged.businessesCopied
            communityCopied += personalMerged.communityCopied

            // 3. Merge any legacy subcollection names directly under families/bagla_parivar_global
            membersCopied += copyCollectionBatchSafe(globalRoot, "family_members", globalRoot, "members", isMember = true)
            eventsCopied += copyCollectionBatchSafe(globalRoot, "family_events", globalRoot, "events")
            communityCopied += copyCollectionBatchSafe(globalRoot, "community_records", globalRoot, "bulletins")

            // 4. Merge from any previously active custom shared family space
            if (previousFamilyId.isNotBlank() && previousFamilyId != GLOBAL_FAMILY_ID) {
                val prevRoot = db.collection("families").document(previousFamilyId)
                val prevMerged = copyLegacySpaceToGlobal(prevRoot, globalRoot)
                membersCopied += prevMerged.membersCopied
                profilesCopied += prevMerged.profilesCopied
                eventsCopied += prevMerged.eventsCopied
                galleryCopied += prevMerged.galleryCopied
                businessesCopied += prevMerged.businessesCopied
                communityCopied += prevMerged.communityCopied
            }

            // 5. Admin-only: merge legacy root /app_releases -> families/bagla_parivar_global/releases
            if (isAdmin) {
                releasesCopied += copyRootReleasesToGlobalSafe(globalRoot)
            }

            Result.success(
                MigrationSummary(
                    membersCopied = membersCopied,
                    profilesCopied = profilesCopied,
                    eventsCopied = eventsCopied,
                    galleryCopied = galleryCopied,
                    businessesCopied = businessesCopied,
                    communityCopied = communityCopied,
                    releasesCopied = releasesCopied,
                    healthCopied = healthCopied,
                    vyavaharCopied = vyavaharCopied
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Auto-migration encountered error: ${e.message}")
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun copyLegacySpaceToGlobal(
        srcRoot: DocumentReference,
        globalRoot: DocumentReference
    ): MigrationSummary {
        val mLegacy = copyCollectionBatchSafe(srcRoot, "family_members", globalRoot, "members", isMember = true)
        val mNew = copyCollectionBatchSafe(srcRoot, "members", globalRoot, "members", isMember = true)
        val pCount = copyCollectionBatchSafe(srcRoot, "family_profiles", globalRoot, "family_profiles")
        val eLegacy = copyCollectionBatchSafe(srcRoot, "family_events", globalRoot, "events")
        val eNew = copyCollectionBatchSafe(srcRoot, "events", globalRoot, "events")
        val gCount = copyCollectionBatchSafe(srcRoot, "gallery_items", globalRoot, "gallery_items")
        val bCount = copyCollectionBatchSafe(srcRoot, "businesses", globalRoot, "businesses")
        val cLegacy = copyCollectionBatchSafe(srcRoot, "community_records", globalRoot, "bulletins")
        val cNew = copyCollectionBatchSafe(srcRoot, "bulletins", globalRoot, "bulletins")
        return MigrationSummary(
            membersCopied = mLegacy + mNew,
            profilesCopied = pCount,
            eventsCopied = eLegacy + eNew,
            galleryCopied = gCount,
            businessesCopied = bCount,
            communityCopied = cLegacy + cNew
        )
    }

    private suspend fun copyRootReleasesToGlobalSafe(globalRoot: DocumentReference): Int {
        return try {
            val srcSnap = db.collection("app_releases").get().await()
            if (srcSnap.isEmpty) return 0
            val existingIds = globalRoot.collection("releases").get().await()
                .documents.map { it.id }.toSet()
            val docsToCreate = srcSnap.documents.filter { it.id !in existingIds }
            if (docsToCreate.isEmpty()) return 0
            var copied = 0
            docsToCreate.chunked(350).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    val data = doc.data?.toMutableMap() ?: return@forEach
                    data["createdAt"] = data["createdAt"] ?: FieldValue.serverTimestamp()
                    data["updatedAt"] = FieldValue.serverTimestamp()
                    batch.set(globalRoot.collection("releases").document(doc.id), data)
                    copied++
                }
                batch.commit().await()
            }
            copied
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Skipped legacy app_releases migration: ${e.message}")
            0
        }
    }

    private suspend fun copyCollectionBatchSafe(
        srcRoot: DocumentReference,
        srcCollection: String,
        dstRoot: DocumentReference,
        dstCollection: String,
        isMember: Boolean = false
    ): Int {
        return try {
            val srcSnap = srcRoot.collection(srcCollection).get().await()
            if (srcSnap.isEmpty) return 0
            val existingDstIds = dstRoot.collection(dstCollection).get().await()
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
                    if (isMember) {
                        data["memberRole"] = (data["memberRole"] as? String)
                            ?.takeIf { it in MEMBER_ROLES } ?: "FAMILY_MEMBER"
                    }
                    batch.set(dstRoot.collection(dstCollection).document(doc.id), data)
                    copied++
                }
                batch.commit().await()
            }
            copied
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.d(TAG, "Skipped $srcCollection -> $dstCollection migration: ${e.message}")
            0
        }
    }

    suspend fun migrateLocalDeviceToCloud(
        userId: String,
        targetScope: FamilyDataScope = GLOBAL_BAGLA_SCOPE,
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

            if (members.isEmpty() && profiles.isEmpty() && events.isEmpty() && gallery.isEmpty() &&
                businesses.isEmpty() && community.isEmpty() && health.isEmpty() && vyavahar.isEmpty()
            ) {
                return Result.success(MigrationSummary())
            }

            val existingMembers = targetRoot.collection("members").get().await().documents.map { it.id }.toSet()
            val existingProfiles = targetRoot.collection("family_profiles").get().await().documents.map { it.id }.toSet()
            val existingEvents = targetRoot.collection("events").get().await().documents.map { it.id }.toSet()
            val existingGallery = targetRoot.collection("gallery_items").get().await().documents.map { it.id }.toSet()
            val existingBiz = targetRoot.collection("businesses").get().await().documents.map { it.id }.toSet()
            val existingCom = targetRoot.collection("bulletins").get().await().documents.map { it.id }.toSet()
            val existingHealth = privateRoot.collection("health_records").get().await().documents.map { it.id }.toSet()
            val existingVyavahar = privateRoot.collection("vyavahar_entries").get().await().documents.map { it.id }.toSet()

            val operations = mutableListOf<Pair<DocumentReference, Map<String, Any>>>()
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
                if (docId !in existingMembers && (m.fullName.isNotBlank() || m.gujaratiName.isNotBlank())) {
                    val safeMember = m.copy(memberRole = "FAMILY_MEMBER")
                    val payload = familyRepository.buildMemberMutableFields(safeMember, allowPrivilegedFields = true) + mapOf(
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    operations += targetRoot.collection("members").document(docId) to payload
                    copiedMembers++
                }
            }
            profiles.forEach { p ->
                val docId = sanitizeDocId(p.id, "loc_prof")
                if (docId !in existingProfiles && (p.familyName.isNotBlank() || p.gujaratiFamilyName.isNotBlank())) {
                    val payload = familyRepository.buildFamilyProfileFields(p) +
                        ("createdAt" to FieldValue.serverTimestamp())
                    operations += targetRoot.collection("family_profiles").document(docId) to payload
                    copiedProfiles++
                }
            }
            events.forEach { ev ->
                val docId = sanitizeDocId(ev.id, "loc_evt")
                if (docId !in existingEvents && ev.title.isNotBlank() && ev.eventDate.trim().length >= 4) {
                    val payload = familyRepository.buildFamilyEventFields(ev) + mapOf(
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    operations += targetRoot.collection("events").document(docId) to payload
                    copiedEvents++
                }
            }
            gallery.forEach { g ->
                if (g.title.isNotBlank() && g.photoUri.isNotBlank()) {
                    val docId = sanitizeDocId(g.id, "loc_gal")
                    if (docId !in existingGallery) {
                        operations += targetRoot.collection("gallery_items").document(docId) to
                            (familyRepository.buildGalleryItemPayload(g) + ("createdBy" to uid))
                        copiedGallery++
                    }
                }
            }
            businesses.forEach { b ->
                if (b.businessName.isNotBlank()) {
                    val docId = sanitizeDocId(b.id, "loc_biz")
                    if (docId !in existingBiz) {
                        val payload = ecosystemRepository.buildBusinessFields(b) + mapOf(
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        operations += targetRoot.collection("businesses").document(docId) to payload
                        copiedBiz++
                    }
                }
            }
            community.forEach { c ->
                if (c.title.isNotBlank() || c.gujaratiTitle.isNotBlank()) {
                    val docId = sanitizeDocId(c.id, "loc_com")
                    if (docId !in existingCom) {
                        val payload = ecosystemRepository.buildCommunityRecordFields(c) + mapOf(
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                        operations += targetRoot.collection("bulletins").document(docId) to payload
                        copiedCom++
                    }
                }
            }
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

    private companion object {
        const val TAG = "FamilySpaceRepo"
    }
}

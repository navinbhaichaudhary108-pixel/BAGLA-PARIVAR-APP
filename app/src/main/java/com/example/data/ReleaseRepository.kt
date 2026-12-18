package com.example.data

import com.example.auth.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.firebase.FirestoreRestFallbackClient
import com.example.firebase.OperationType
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

class ReleaseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val restClient: FirestoreRestFallbackClient? = null
) {
    private suspend fun requireUserId(): String = requireActiveFirebaseUser(auth)

    private fun releasesCollection() =
        db.collection("families").document(GLOBAL_FAMILY_ID).collection("releases")

    private val releasesPath: String = "families/$GLOBAL_FAMILY_ID/releases"

    fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email?.trim().equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) &&
            (user.isEmailVerified || user.providerData.any { it.providerId == "google.com" })
    }

    suspend fun checkIsAdmin(userId: String): Boolean {
        if (isBootstrappedAdmin()) return true
        return try {
            val doc = db.collection("admins").document(userId).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
    }

    /**
     * Real-time admin status observer on `/admins/{uid}` combined with bootstrapped admin email check.
     * Replaces one-shot `.get()` so admin role grants/revocations reflect live without app restart.
     */
    fun observeIsAdmin(
        userId: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<Boolean> = flow {
        if (isBootstrappedAdmin()) {
            emit(true)
            return@flow
        }
        val path = "admins/$userId"
        emitAll(
            db.collection("admins").document(userId)
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "admin_role",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.exists()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    emit(false)
                }
        )
    }

    // Aligned with firestore.rules: non-admin users MUST filter by releaseStatus == PUBLISHED
    fun observePublishedReleases(
        expectedUid: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<AppRelease>> = flow {
        val path = releasesPath
        emitAll(
            releasesCollection()
                .whereEqualTo("releaseStatus", "PUBLISHED")
                .snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "releases",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.toObjects(
                        AppRelease::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.versionCode }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // Aligned with firestore.rules: bootstrapped admin can list all; delegated admin lists createdBy == uid
    fun observeAdminReleases(
        userId: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<AppRelease>> = flow {
        val path = releasesPath
        val query = if (isBootstrappedAdmin()) {
            releasesCollection()
        } else {
            releasesCollection().whereEqualTo("createdBy", userId)
        }
        emitAll(
            query.snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "admin_releases",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.toObjects(
                        AppRelease::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.versionCode }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAdminBuilds(
        userId: String,
        onMetadata: (StreamSyncMeta) -> Unit = {}
    ): Flow<List<AppBuild>> = flow {
        val path = "app_builds"
        val query = if (isBootstrappedAdmin()) {
            db.collection("app_builds")
        } else {
            db.collection("app_builds").whereEqualTo("triggeredBy", userId)
        }
        emitAll(
            query.snapshots(MetadataChanges.EXCLUDE)
                .map { snapshot ->
                    onMetadata(
                        StreamSyncMeta(
                            streamKey = "admin_builds",
                            isFromCache = snapshot.metadata.isFromCache,
                            hasPendingWrites = snapshot.metadata.hasPendingWrites()
                        )
                    )
                    snapshot.toObjects(
                        AppBuild::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRelease(release: AppRelease): Result<Unit> {
        val docRef = releasesCollection().document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            val safeVersionName = release.versionName.trim().take(32)
            require(safeVersionName.isNotEmpty()) { "Version name is required" }
            val safeApkUrl = release.apkUrl.trim().take(500)
            require(safeApkUrl.startsWith("https://")) { "APK download URL must start with https://" }
            val safeBuildType = if (release.buildType in listOf("DEBUG", "RELEASE")) release.buildType else "RELEASE"
            val safeStatus = if (release.releaseStatus in listOf("DRAFT", "PUBLISHED", "ARCHIVED")) {
                release.releaseStatus
            } else "DRAFT"

            val payload = buildMap<String, Any> {
                put("versionName", safeVersionName)
                put("versionCode", release.versionCode.coerceIn(1L, 100000L))
                put("buildNumber", release.buildNumber.coerceIn(1L, 1000000L))
                put("buildType", safeBuildType)
                put("apkUrl", safeApkUrl)
                put("apkSizeMb", release.apkSizeMb.coerceIn(0.0, 500.0))
                put("sha256Checksum", release.sha256Checksum.trim().take(128))
                put("releaseNotes", release.releaseNotes.trim().take(1500))
                put("releaseStatus", safeStatus)
                put("latestRelease", release.latestRelease)
                put("minimumSupportedVersionCode", release.minimumSupportedVersionCode.coerceAtLeast(1L))
                put("createdBy", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
                if (safeStatus == "PUBLISHED") {
                    put("publishedAt", FieldValue.serverTimestamp())
                }
            }
            try {
                runCatching { db.enableNetwork() }
                docRef.set(payload).await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(path, payload, mergeFields = false)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateReleaseStatus(
        releaseId: String,
        newStatus: String,
        latestRelease: Boolean,
        minimumSupportedVersionCode: Long
    ): Result<Unit> {
        val path = "$releasesPath/$releaseId"
        return try {
            requireUserId()
            require(releaseId.isNotBlank()) { "Release ID required" }
            require(newStatus in listOf("DRAFT", "PUBLISHED", "ARCHIVED")) { "Invalid release status" }
            val updates = buildMap<String, Any> {
                put("releaseStatus", newStatus)
                put("latestRelease", latestRelease)
                put("minimumSupportedVersionCode", minimumSupportedVersionCode.coerceAtLeast(1L))
                put("updatedAt", FieldValue.serverTimestamp())
                if (newStatus == "PUBLISHED") {
                    put("publishedAt", FieldValue.serverTimestamp())
                }
            }
            try {
                releasesCollection().document(releaseId).update(updates).await()
            } catch (sdkErr: Exception) {
                if (sdkErr is CancellationException) throw sdkErr
                val rest = restClient ?: throw sdkErr
                if (!isOfflineOrUnavailable(sdkErr)) throw sdkErr
                rest.patchDocument(path, updates, mergeFields = true)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRelease(releaseId: String): Result<Unit> {
        val path = "$releasesPath/$releaseId"
        return try {
            requireUserId()
            try {
                releasesCollection().document(releaseId).delete().await()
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

    suspend fun recordBuildEntry(build: AppBuild): Result<Unit> {
        val docRef = db.collection("app_builds").document()
        val path = docRef.path
        return try {
            val uid = requireUserId()
            val safeVersionName = build.versionName.trim().ifBlank { "1.0.0" }.take(32)
            val safeType = if (build.buildType in listOf("DEBUG", "RELEASE")) build.buildType else "DEBUG"
            val safeStatus = if (build.buildStatus in listOf("QUEUED", "SUCCESS", "FAILED", "CONFIGURED")) {
                build.buildStatus
            } else "CONFIGURED"

            val payload = mapOf(
                "versionName" to safeVersionName,
                "versionCode" to build.versionCode.coerceIn(1L, 100000L),
                "buildType" to safeType,
                "buildStatus" to safeStatus,
                "logSummary" to build.logSummary.trim().take(2000),
                "artifactUrl" to build.artifactUrl.trim().take(500),
                "sha256Checksum" to build.sha256Checksum.trim().take(128),
                "triggeredBy" to uid,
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

    companion object {
        fun evaluateUpdate(
            installedVersionName: String,
            installedVersionCode: Long,
            publishedReleases: List<AppRelease>
        ): UpdateCheckResult {
            val latest = publishedReleases
                .filter { it.releaseStatus == "PUBLISHED" }
                .sortedWith(
                    compareByDescending<AppRelease> { it.latestRelease }
                        .thenByDescending { it.versionCode }
                )
                .firstOrNull()

            val updateAvailable = latest != null && latest.versionCode > installedVersionCode
            val mandatoryUpdate = latest != null && latest.minimumSupportedVersionCode > installedVersionCode

            return UpdateCheckResult(
                installedVersionName = installedVersionName,
                installedVersionCode = installedVersionCode,
                latestRelease = latest,
                updateAvailable = updateAvailable,
                mandatoryUpdate = mandatoryUpdate
            )
        }
    }
}

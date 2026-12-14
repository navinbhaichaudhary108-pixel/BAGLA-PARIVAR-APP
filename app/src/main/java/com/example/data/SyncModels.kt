package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

/**
 * Live real-time synchronization status computed from Firestore SnapshotMetadata
 * (isFromCache, hasPendingWrites) and listener health across all active streams.
 */
enum class SyncStatus(val guLabel: String, val enLabel: String) {
    ONLINE_SYNCED("લાઇવ સિંક ચાલુ", "Live Synced"),
    SYNCING("સિંક થઈ રહ્યું છે...", "Syncing..."),
    OFFLINE_CACHED("ઓફલાઇન કેશ", "Offline Cache"),
    LOCAL_ONLY("લોકલ મોડ", "Local Mode"),
    ERROR("સિંક ભૂલ", "Sync Issue");

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.GUJARATI) guLabel else enLabel
}

/**
 * Single shared global Firestore workspace for the entire BAGLA PARIVAR app:
 * `families/bagla_parivar_global/{members, events, businesses, bulletins, releases, ...}`
 */
const val GLOBAL_FAMILY_ID = "bagla_parivar_global"
val GLOBAL_BAGLA_SCOPE: FamilyDataScope.SharedFamily = FamilyDataScope.SharedFamily(GLOBAL_FAMILY_ID)

/**
 * Determines the Firestore document root for shared family collections.
 * All shared family data lives under `families/bagla_parivar_global/...`.
 * Private vaults (`health_records`, `vyavahar_entries`) ALWAYS remain under `/users/{uid}/...`.
 */
sealed interface FamilyDataScope {
    data class Personal(val userId: String) : FamilyDataScope
    data class SharedFamily(val familyId: String) : FamilyDataScope

    val isSharedFamily: Boolean
        get() = this is SharedFamily

    fun rootPath(): String = when (this) {
        is Personal -> "users/$userId"
        is SharedFamily -> "families/$familyId"
    }

    fun rootDoc(db: FirebaseFirestore): DocumentReference = when (this) {
        is Personal -> db.collection("users").document(userId)
        is SharedFamily -> db.collection("families").document(familyId)
    }
}

/**
 * Shared family workspace stored at `/families/{familyId}`.
 * Multiple authenticated family members with different Google accounts sync live here.
 */
@Keep
@IgnoreExtraProperties
data class FamilySpace(
    @DocumentId val id: String = "",
    val familyName: String = "Bagla Parivar",
    val gujaratiFamilyName: String = "બગલા પરિવાર",
    val joinCode: String = "",
    val createdBy: String = "",
    val village: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> gujaratiFamilyName.ifBlank { familyName }
        AppLanguage.ENGLISH -> familyName.ifBlank { gujaratiFamilyName }
    }
}

/**
 * Family membership & RBAC record stored at `/families/{familyId}/members_access/{uid}`.
 */
@Keep
@IgnoreExtraProperties
data class FamilyAccessMember(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "FAMILY_MEMBER",
    val status: String = "PENDING",
    @get:PropertyName("isApproved")
    @PropertyName("isApproved")
    val approvedFlag: Boolean? = null,
    val joinCode: String = "",
    @ServerTimestamp val joinedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.fromRaw(role)

    fun isApprovedMember(): Boolean =
        status.equals("APPROVED", ignoreCase = true) || approvedFlag == true

    fun isPendingMember(): Boolean =
        !isApprovedMember() && status.equals("PENDING", ignoreCase = true)
}

/**
 * Exact-code lookup record stored at `/family_join_codes/{joinCode}` (`allow list: if false`).
 */
@Keep
@IgnoreExtraProperties
data class FamilyJoinCode(
    @DocumentId val id: String = "",
    val familyId: String = "",
    val familyName: String = "",
    val gujaratiFamilyName: String = "",
    val createdBy: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Per-stream health snapshot emitted alongside Firestore snapshot data.
 */
data class StreamSyncMeta(
    val streamKey: String,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val errorMessage: String? = null
)

/**
 * Global real-time sync summary displayed in HomeScreen and Profile/Sync Center.
 */
data class SyncDiagnosticsState(
    val status: SyncStatus = SyncStatus.LOCAL_ONLY,
    val activeFamilyId: String = "",
    val activeFamilyName: String = "",
    val activeJoinCode: String = "",
    val connectedMemberCount: Int = 0,
    val activeListenerCount: Int = 0,
    val pendingWritesStreams: Int = 0,
    val lastSyncedAtMillis: Long = 0L,
    val lastErrorMessage: String? = null,
    val lastWriteError: String? = null,
    val isRestFallbackActive: Boolean = false,
    val canMigratePersonalToFamily: Boolean = false,
    val canMigrateLocalToCloud: Boolean = false,
    val isPendingApproval: Boolean = false
) {
    val isSharedFamilyActive: Boolean
        get() = activeFamilyId.isNotBlank()

    val effectiveErrorMessage: String?
        get() = lastWriteError?.takeIf { it.isNotBlank() } ?: lastErrorMessage?.takeIf { it.isNotBlank() }
}

/**
 * Summary of a safe one-tap data migration operation.
 */
data class MigrationSummary(
    val membersCopied: Int = 0,
    val profilesCopied: Int = 0,
    val eventsCopied: Int = 0,
    val galleryCopied: Int = 0,
    val businessesCopied: Int = 0,
    val communityCopied: Int = 0,
    val releasesCopied: Int = 0,
    val healthCopied: Int = 0,
    val vyavaharCopied: Int = 0
) {
    val totalCopied: Int
        get() = membersCopied + profilesCopied + eventsCopied + galleryCopied +
            businessesCopied + communityCopied + releasesCopied + healthCopied + vyavaharCopied
}

/**
 * Result of a manual Force Push/Pull sync against `families/bagla_parivar_global/members`.
 */
data class ForceSyncResult(
    val success: Boolean,
    val totalCloudMembers: Int = 0,
    val pushedMembers: Int = 0,
    val otherRecordsSynced: Int = 0,
    val usedRestFallback: Boolean = false,
    val syncedMembers: List<FamilyMember> = emptyList(),
    val errorMessage: String? = null
)

val FAMILY_ACCESS_STATUSES = listOf("APPROVED", "PENDING", "SUSPENDED")

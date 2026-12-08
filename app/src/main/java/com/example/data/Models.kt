package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String) {
    GUJARATI("gu"),
    ENGLISH("en");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: GUJARATI
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val preferredLanguage: String = "gu",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val gujaratiName: String = "",
    val branchName: String = "",
    val generation: Long = 1L,
    val gender: String = "MALE",
    val fatherId: String = "",
    val motherId: String = "",
    val spouseId: String = "",
    val birthDate: String = "",
    val anniversaryDate: String = "",
    val bloodGroup: String = "UNKNOWN",
    val phone: String = "",
    val address: String = "",
    val city: String = "",
    val education: String = "",
    val profession: String = "",
    val businessName: String = "",
    val healthNotes: String = "",
    val approvalStatus: String = "APPROVED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> gujaratiName.ifBlank { fullName }
        AppLanguage.ENGLISH -> fullName.ifBlank { gujaratiName }
    }
}

@Keep
@IgnoreExtraProperties
data class FamilyEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val gujaratiTitle: String = "",
    val category: String = "EVENT",
    val eventDate: String = "",
    val location: String = "",
    val description: String = "",
    val attachmentUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayTitle(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> gujaratiTitle.ifBlank { title }
        AppLanguage.ENGLISH -> title.ifBlank { gujaratiTitle }
    }
}

@Keep
@IgnoreExtraProperties
data class GalleryItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val albumName: String = "",
    val photoUri: String = "",
    val capturedDate: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppRelease(
    @DocumentId val id: String = "",
    val versionName: String = "",
    val versionCode: Long = 1L,
    val buildNumber: Long = 1L,
    val buildType: String = "RELEASE",
    val apkUrl: String = "",
    val apkSizeMb: Double = 0.0,
    val sha256Checksum: String = "",
    val releaseNotes: String = "",
    val releaseStatus: String = "DRAFT",
    val latestRelease: Boolean = false,
    val minimumSupportedVersionCode: Long = 1L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val publishedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppBuild(
    @DocumentId val id: String = "",
    val versionName: String = "",
    val versionCode: Long = 1L,
    val buildType: String = "DEBUG",
    val buildStatus: String = "CONFIGURED",
    val logSummary: String = "",
    val artifactUrl: String = "",
    val sha256Checksum: String = "",
    val triggeredBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class UpdateCheckResult(
    val installedVersionName: String,
    val installedVersionCode: Long,
    val latestRelease: AppRelease?,
    val updateAvailable: Boolean,
    val mandatoryUpdate: Boolean
)

val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-", "UNKNOWN")
val MEMBER_GENDERS = listOf("MALE", "FEMALE", "OTHER")
val EVENT_CATEGORIES = listOf("EVENT", "BIRTHDAY", "ANNIVERSARY", "ANNOUNCEMENT", "DOCUMENT")

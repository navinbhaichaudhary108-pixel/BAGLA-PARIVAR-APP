package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String) {
    GUJARATI("gu"),
    ENGLISH("en");

    fun toggled(): AppLanguage =
        if (this == GUJARATI) ENGLISH else GUJARATI

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: GUJARATI
    }
}

enum class UserRole(val guLabel: String, val enLabel: String) {
    SUPER_ADMIN("સુપર એડમિન", "Super Admin"),
    ADMIN("એડમિન", "Admin"),
    BRANCH_ADMIN("શાખા એડમિન", "Branch Admin"),
    FAMILY_MEMBER("વેરિફાઇડ સભ્ય", "Verified Member"),
    GUEST("મહેમાન (Guest)", "Guest"),
    READ_ONLY_MEMBER("ફક્ત વાંચન સભ્ય", "Read-Only Member");

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.GUJARATI) guLabel else enLabel

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FAMILY_MEMBER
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
    val role: String? = null,
    val preferredLanguage: String = "gu",
    val activeFamilyId: String = "",
    val fontScale: Double? = null,
    val festivalTheme: String? = null,
    val lowDataMode: Boolean? = null,
    val morningReminders: Boolean? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SiblingEntry(
    val relation: String = RELATION_ELDER_BROTHER,
    val mode: String = MODE_TREE,
    val memberId: String = "",
    val name: String = "",
    val orderIndex: Int = 0
) {
    fun hasContent(): Boolean = memberId.isNotBlank() || name.isNotBlank()

    fun isElderRelation(): Boolean =
        relation == RELATION_ELDER_BROTHER || relation == RELATION_ELDER_SISTER

    fun isYoungerRelation(): Boolean =
        relation == RELATION_YOUNGER_BROTHER || relation == RELATION_YOUNGER_SISTER

    fun isFemaleRelation(): Boolean =
        relation == RELATION_ELDER_SISTER || relation == RELATION_YOUNGER_SISTER

    companion object {
        const val RELATION_ELDER_BROTHER = "elder_brother"
        const val RELATION_YOUNGER_BROTHER = "younger_brother"
        const val RELATION_ELDER_SISTER = "elder_sister"
        const val RELATION_YOUNGER_SISTER = "younger_sister"

        const val MODE_TREE = "tree"
        const val MODE_MANUAL = "manual"

        val VALID_RELATIONS = listOf(
            RELATION_ELDER_BROTHER,
            RELATION_YOUNGER_BROTHER,
            RELATION_ELDER_SISTER,
            RELATION_YOUNGER_SISTER
        )

        fun normalizeRelation(raw: String): String = when (raw.trim().lowercase()) {
            RELATION_ELDER_BROTHER, "મોટો ભાઈ" -> RELATION_ELDER_BROTHER
            RELATION_YOUNGER_BROTHER, "નાનો ભાઈ" -> RELATION_YOUNGER_BROTHER
            RELATION_ELDER_SISTER, "મોટી બહેન", "મોટી બેન" -> RELATION_ELDER_SISTER
            RELATION_YOUNGER_SISTER, "નાની બહેન", "નાની બેન" -> RELATION_YOUNGER_SISTER
            else -> RELATION_ELDER_BROTHER
        }

        fun normalizeMode(raw: String, memberId: String, name: String): String = when (raw.trim().lowercase()) {
            MODE_TREE -> MODE_TREE
            MODE_MANUAL -> MODE_MANUAL
            else -> if (memberId.isBlank() && name.isNotBlank()) MODE_MANUAL else MODE_TREE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val gujaratiName: String = "",
    val nickname: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val branchName: String = "મુખ્ય શાખા",
    val generation: Long = 1L,
    val gender: String = "MALE",
    val fatherId: String = "",
    val motherId: String = "",
    val spouseId: String = "",
    val siblings: List<SiblingEntry> = emptyList(),
    val birthDate: String = "",
    val deathDate: String = "",
    val maritalStatus: String = "SINGLE",
    val anniversaryDate: String = "",
    val bloodGroup: String = "UNKNOWN",
    val phone: String = "",
    val secondaryPhone: String = "",
    val whatsappNumber: String = "",
    val email: String = "",
    val village: String = "",
    val city: String = "",
    val taluka: String = "",
    val district: String = "",
    val state: String = "Gujarat",
    val country: String = "India",
    val pinCode: String = "",
    val currentLocation: String = "",
    val address: String = "",
    val permanentAddress: String = "",
    val currentAddress: String = "",
    val education: String = "",
    val profession: String = "",
    val designation: String = "",
    val businessName: String = "",
    val emergencyContact: String = "",
    val lastDonatedDate: String = "",
    val donorAvailable: Boolean = true,
    val instagramId: String = "",
    val facebookUrl: String = "",
    val youtubeUrl: String = "",
    val linkedinUrl: String = "",
    val twitterUrl: String = "",
    val telegramUsername: String = "",
    val otherSocialLinks: String = "",
    val profilePhotoUri: String = "",
    val galleryUris: List<String> = emptyList(),
    val contributions: String = "",
    val healthNotes: String = "",
    val memberRole: String = "FAMILY_MEMBER",
    val hideSensitiveDates: Boolean = false,
    val approvalStatus: String = "APPROVED",
    val memberCode: String = "",
    val familyCode: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isDeceased: Boolean
        get() = deathDate.isNotBlank()

    fun displayName(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> gujaratiName.ifBlank { fullName }
        AppLanguage.ENGLISH -> fullName.ifBlank { gujaratiName }
    }

    /**
     * Formats the member's name with the respectful Gujarati "સ્વ. " prefix whenever
     * the member is deceased (has a recorded death date), while avoiding double prefixes.
     */
    fun respectfulDisplayName(language: AppLanguage): String {
        val base = displayName(language).trim()
        if (base.isBlank()) return if (language == AppLanguage.GUJARATI) "સભ્ય" else "Member"
        if (!isDeceased) return base
        val alreadyPrefixed = base.startsWith("સ્વ.") ||
            base.startsWith("સ્વ ") ||
            base.startsWith("Late ", ignoreCase = true) ||
            base.startsWith("Late.", ignoreCase = true)
        if (alreadyPrefixed) return base
        return "સ્વ. $base"
    }

    fun primaryLocation(): String = listOf(currentLocation, city, village, taluka, district)
        .firstOrNull { it.isNotBlank() }
        .orEmpty()
}

@Keep
@IgnoreExtraProperties
data class FamilyProfile(
    @DocumentId val id: String = "",
    val familyCode: String = "",
    val familyName: String = "",
    val gujaratiFamilyName: String = "",
    val logoUri: String = "",
    val coverPhotoUri: String = "",
    val introduction: String = "",
    val mainVillage: String = "",
    val currentLocation: String = "",
    val history: String = "",
    val achievements: String = "",
    val contactInfo: String = "",
    val branchDetails: String = "",
    val galleryUris: List<String> = emptyList(),
    // 3-Level Hierarchy (Master Tree -> Main Branch -> Independent Sub-Family) & Unlinked Branch Discovery
    val profileLevel: String = PROFILE_LEVEL_SUB_FAMILY,
    val mainBranchName: String = "",
    val parentProfileId: String = "",
    val subFamilyCode: String = "",
    val linkStatus: String = LINK_STATUS_LINKED,
    val parentAncestorMemberId: String = "",
    val parentAncestorName: String = "",
    val headMemberId: String = "",
    val headMemberName: String = "",
    val ancestorClues: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun displayTitle(language: AppLanguage): String = when (language) {
        AppLanguage.GUJARATI -> gujaratiFamilyName.ifBlank { familyName }
        AppLanguage.ENGLISH -> familyName.ifBlank { gujaratiFamilyName }
    }

    fun isMainBranchProfile(): Boolean = profileLevel == PROFILE_LEVEL_MAIN_BRANCH

    fun isUnlinkedBranch(): Boolean = linkStatus == LINK_STATUS_UNLINKED

    fun resolvedMainBranchName(): String =
        mainBranchName.trim().ifBlank {
            if (isMainBranchProfile()) gujaratiFamilyName.trim().ifBlank { familyName.trim() }
            else branchDetails.trim().lineSequence().firstOrNull()?.take(80).orEmpty()
        }

    fun effectiveSubId(): String = subFamilyCode.trim().ifBlank { familyCode.trim() }

    companion object {
        const val PROFILE_LEVEL_MAIN_BRANCH = "MAIN_BRANCH"
        const val PROFILE_LEVEL_SUB_FAMILY = "SUB_FAMILY"
        const val LINK_STATUS_LINKED = "LINKED"
        const val LINK_STATUS_UNLINKED = "UNLINKED_UNKNOWN_ANCESTOR"
    }
}

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val summary: String = "",
    val actorName: String = "",
    val actorRole: String = "FAMILY_MEMBER",
    @ServerTimestamp val createdAt: Timestamp? = null
)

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
    val rsvpYes: Long = 0L,
    val rsvpNo: Long = 0L,
    val rsvpMaybe: Long = 0L,
    val myRsvp: String = "",
    val rsvpByUser: Map<String, String> = emptyMap(),
    val createdBy: String = "",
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
    val createdBy: String = "",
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
val MARITAL_STATUSES = listOf("SINGLE", "MARRIED", "WIDOWED", "DIVORCED", "OTHER")
val MEMBER_ROLES = UserRole.entries.map { it.name }
val EVENT_CATEGORIES = listOf(
    "EVENT", "BIRTHDAY", "ANNIVERSARY", "WEDDING", "ENGAGEMENT",
    "RELIGIOUS", "GATHERING", "DEATH_ANNIVERSARY", "SHRADHANJALI", "BESNA",
    "ANNOUNCEMENT", "DOCUMENT"
)

val INDIAN_STATES = listOf(
    "Gujarat", "Maharashtra", "Rajasthan", "Madhya Pradesh", "Delhi",
    "Karnataka", "Tamil Nadu", "Uttar Pradesh", "Punjab", "Haryana",
    "West Bengal", "Telangana", "Andhra Pradesh", "Kerala", "Other"
)

val GUJARAT_DISTRICTS = listOf(
    "Banaskantha", "Mehsana", "Patan", "Sabarkantha", "Aravalli",
    "Gandhinagar", "Ahmedabad", "Surat", "Vadodara", "Rajkot",
    "Bhavnagar", "Jamnagar", "Junagadh", "Kutch", "Anand",
    "Kheda", "Bharuch", "Navsari", "Valsad", "Morbi",
    "Surendranagar", "Amreli", "Panchmahal", "Dahod", "Other"
)

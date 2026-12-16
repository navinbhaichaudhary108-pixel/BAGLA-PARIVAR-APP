package com.example.domain

import com.example.data.CommunityRecord
import com.example.data.FamilyMember

data class BalGokulCategorySpec(
    val code: String,
    val emoji: String,
    val guLabel: String,
    val enLabel: String
)

data class BalGokulBlessingResult(
    val alreadyBlessed: Boolean,
    val updatedRecord: CommunityRecord,
    val updatedLocalBlessedIds: Set<String>
)

/**
 * Pure JVM-testable domain helper for "બાળ ગોપાલ • બાળ પ્રતિભા મંચ":
 * - Normalized 5-category taxonomy (backward-compatible with legacy categories)
 * - Strict one-blessing-per-user tracking (`blessedBy` array + local fallback guard)
 * - Blessers summary formatting with Gujarati digits
 * - Star Kid of the Month ("મહિનાનો સ્ટાર બાળ ગોપાલ") selection
 * - Share text & child standard/village badge formatting
 */
object BalGokulHelper {

    const val CAT_ART = "ચિત્રકળા"
    const val CAT_SHLOKA = "શ્લોક & ભજન"
    const val CAT_STUDY = "અભ્યાસ & પરિણામ"
    const val CAT_SPORTS = "રમતગમત"
    const val CAT_OTHER = "અન્ય"

    val CATEGORIES: List<BalGokulCategorySpec> = listOf(
        BalGokulCategorySpec(CAT_ART, "🎨", "ચિત્રકળા", "Drawing & Art"),
        BalGokulCategorySpec(CAT_SHLOKA, "🕉️", "શ્લોક & ભજન", "Shloka & Bhajan"),
        BalGokulCategorySpec(CAT_STUDY, "📚", "અભ્યાસ & પરિણામ", "Study & Results"),
        BalGokulCategorySpec(CAT_SPORTS, "⚽", "રમતગમત", "Sports"),
        BalGokulCategorySpec(CAT_OTHER, "✨", "અન્ય", "Other")
    )

    val CATEGORY_CODES: List<String> = CATEGORIES.map { it.code }

    val QUICK_WISHES_GU = listOf(
        "ખૂબ આગળ વધો બેટા! 🙏",
        "શાબાશ! ઉત્તમ પ્રયાસ 🌟",
        "દાદાના આશીર્વાદ 🙏"
    )

    val QUICK_WISHES_EN = listOf(
        "Keep shining bright! 🙏",
        "Bravo! Great effort 🌟",
        "Elders' blessings 🙏"
    )

    private val GU_DIGITS = charArrayOf('૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯')

    fun toGujaratiDigits(value: Int): String =
        value.toString().map { ch ->
            if (ch in '0'..'9') GU_DIGITS[ch - '0'] else ch
        }.joinToString("")

    fun normalizeCategoryCode(rawCategory: String): String {
        val c = rawCategory.trim()
        return when {
            c.equals(CAT_ART, ignoreCase = true) ||
                c.contains("ચિત્ર", ignoreCase = true) ||
                c.contains("Drawing", ignoreCase = true) ||
                c.contains("Art", ignoreCase = true) -> CAT_ART

            c.equals(CAT_SHLOKA, ignoreCase = true) ||
                c.contains("શ્લોક", ignoreCase = true) ||
                c.contains("ભજન", ignoreCase = true) ||
                c.contains("Music", ignoreCase = true) ||
                c.contains("Speech", ignoreCase = true) -> CAT_SHLOKA

            c.equals(CAT_STUDY, ignoreCase = true) ||
                c.contains("અભ્યાસ", ignoreCase = true) ||
                c.contains("પરિણામ", ignoreCase = true) ||
                c.contains("Academic", ignoreCase = true) ||
                c.contains("Essay", ignoreCase = true) -> CAT_STUDY

            c.equals(CAT_SPORTS, ignoreCase = true) ||
                c.contains("રમત", ignoreCase = true) ||
                c.contains("Sports", ignoreCase = true) -> CAT_SPORTS

            else -> CAT_OTHER
        }
    }

    fun categorySpecFor(rawCategory: String): BalGokulCategorySpec {
        val norm = normalizeCategoryCode(rawCategory)
        return CATEGORIES.firstOrNull { it.code == norm } ?: CATEGORIES.last()
    }

    fun matchesCategory(recordCategory: String, selectedCode: String?): Boolean {
        if (selectedCode == null) return true
        return normalizeCategoryCode(recordCategory) == selectedCode
    }

    fun effectiveBlessingCount(record: CommunityRecord): Int {
        val numericCount = record.amountOrSeats.trim().toIntOrNull()?.coerceAtLeast(0) ?: 0
        val uniqueIdsCount = record.blessedBy
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .size
        return maxOf(numericCount, uniqueIdsCount)
    }

    fun hasUserBlessed(
        record: CommunityRecord,
        currentUserId: String,
        currentMemberId: String = "",
        localBlessedIds: Set<String> = emptySet()
    ): Boolean {
        if (record.id.isNotBlank() && record.id in localBlessedIds) return true
        val uid = currentUserId.trim()
        val mid = currentMemberId.trim()
        val ids = record.blessedBy.map { it.trim() }.filter { it.isNotEmpty() }
        if (uid.isNotEmpty() && uid in ids) return true
        if (mid.isNotEmpty() && mid in ids) return true
        return false
    }

    /**
     * Enforces the strict one-blessing-per-user rule.
     * Returns alreadyBlessed=true without modifying counts if the current user already blessed this post.
     */
    fun applySingleBlessing(
        record: CommunityRecord,
        currentUserId: String,
        currentUserName: String,
        currentMemberId: String = "",
        wishMessage: String = "",
        localBlessedIds: Set<String> = emptySet()
    ): BalGokulBlessingResult {
        if (hasUserBlessed(record, currentUserId, currentMemberId, localBlessedIds)) {
            return BalGokulBlessingResult(
                alreadyBlessed = true,
                updatedRecord = record,
                updatedLocalBlessedIds = localBlessedIds
            )
        }

        val actorId = currentUserId.trim()
            .ifBlank { currentMemberId.trim() }
            .ifBlank { "local_device" }

        val updatedBlessedBy = (record.blessedBy.map { it.trim() }.filter { it.isNotEmpty() } + actorId)
            .distinct()
            .take(500)

        val currentCount = effectiveBlessingCount(record)
        val nextCount = maxOf(currentCount + 1, updatedBlessedBy.size)

        val cleanName = currentUserName.replace("|", " ").trim().take(48)
        val existingNames = record.upiId.split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val mergedNames = if (cleanName.isNotEmpty()) {
            (listOf(cleanName) + existingNames.filterNot { it.equals(cleanName, ignoreCase = true) })
        } else {
            existingNames
        }
        val packedNames = packPipeNamesWithinLimit(mergedNames, maxLen = 120)

        val cleanWish = wishMessage.trim().take(40)
        val nextPublicContact = if (cleanWish.isNotEmpty()) cleanWish else record.publicContact

        val updatedRecord = record.copy(
            amountOrSeats = nextCount.toString(),
            blessedBy = updatedBlessedBy,
            upiId = packedNames,
            publicContact = nextPublicContact
        )
        val nextLocalIds = if (record.id.isNotBlank()) localBlessedIds + record.id else localBlessedIds
        return BalGokulBlessingResult(
            alreadyBlessed = false,
            updatedRecord = updatedRecord,
            updatedLocalBlessedIds = nextLocalIds
        )
    }

    private fun packPipeNamesWithinLimit(names: List<String>, maxLen: Int): String {
        val kept = mutableListOf<String>()
        var length = 0
        for (n in names) {
            val added = if (kept.isEmpty()) n.length else n.length + 1
            if (length + added > maxLen) break
            kept.add(n)
            length += added
        }
        return kept.joinToString("|")
    }

    fun buildBlessersSummaryLine(
        record: CommunityRecord,
        members: List<FamilyMember> = emptyList(),
        isGu: Boolean
    ): String {
        val count = effectiveBlessingCount(record)
        if (count <= 0) return ""

        val storedFirstName = record.upiId.split("|")
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() }

        val resolvedFirstName = storedFirstName ?: run {
            val firstUid = record.blessedBy.firstOrNull { it.isNotBlank() }
            if (firstUid != null) {
                members.firstOrNull { it.id == firstUid || it.createdBy == firstUid }
                    ?.let { m -> if (isGu) m.gujaratiName.ifBlank { m.fullName } else m.fullName.ifBlank { m.gujaratiName } }
                    ?.trim()
                    ?.takeIf { it.isNotEmpty() }
            } else null
        }

        return if (isGu) {
            when {
                !resolvedFirstName.isNullOrBlank() && count == 1 ->
                    "${resolvedFirstName}એ આશીર્વાદ આપ્યા છે 🙏"
                !resolvedFirstName.isNullOrBlank() && count > 1 ->
                    "$resolvedFirstName અને અન્ય ${toGujaratiDigits(count - 1)} વડીલોએ આશીર્વાદ આપ્યા છે"
                else ->
                    "${toGujaratiDigits(count)} વડીલોએ આશીર્વાદ આપ્યા છે"
            }
        } else {
            when {
                !resolvedFirstName.isNullOrBlank() && count == 1 ->
                    "Blessed by $resolvedFirstName 🙏"
                !resolvedFirstName.isNullOrBlank() && count > 1 ->
                    "$resolvedFirstName and ${count - 1} other elders blessed"
                else ->
                    "Blessed by $count elders"
            }
        }
    }

    /**
     * Picks the child post with the highest unique blessings count for "🌟 મહિનાનો સ્ટાર બાળ ગોપાલ".
     */
    fun selectStarKid(records: List<CommunityRecord>): CommunityRecord? {
        if (records.isEmpty()) return null
        return records.sortedWith(
            compareByDescending<CommunityRecord> { effectiveBlessingCount(it) }
                .thenByDescending { it.photoUri.isNotBlank() }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        ).firstOrNull()
    }

    fun buildShareTalentText(record: CommunityRecord, isGu: Boolean): String {
        val spec = categorySpecFor(record.category)
        val count = effectiveBlessingCount(record)
        val title = if (isGu) record.gujaratiTitle.ifBlank { record.title } else record.title.ifBlank { record.gujaratiTitle }
        return buildString {
            appendLine("🌟 બગલા પરિવાર — બાળ ગોપાલ")
            appendLine("${spec.emoji} ${if (isGu) spec.guLabel else spec.enLabel}")
            appendLine("🏆 $title")
            if (record.subtitle.isNotBlank()) appendLine("👧👦 ${record.subtitle.trim()}")
            if (record.location.isNotBlank()) appendLine("📍 ${record.location.trim()}")
            if (record.details.isNotBlank()) appendLine(record.details.trim())
            append("👏 કુલ આશીર્વાદ: ${if (isGu) toGujaratiDigits(count) else count.toString()}")
        }.trim()
    }
}

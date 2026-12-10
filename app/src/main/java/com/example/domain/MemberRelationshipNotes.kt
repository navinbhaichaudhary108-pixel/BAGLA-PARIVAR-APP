package com.example.domain

/**
 * Structured representation of extended family relationship links (manual Spouse name and
 * Elder/Younger Brother & Sister — each supporting either a linked member ID or manual name).
 * Encoded compactly inside FamilyMember.contributions alongside the permanent Member ID tag
 * `[MID]B-DDMM-XX-001[/MID]` so both persist seamlessly within Firestore's strict memberKeys()
 * schema without requiring un-deployed rules changes.
 */
data class ExtendedRelationshipsMeta(
    val spouseManualName: String = "",
    val elderBrotherId: String = "",
    val elderBrotherName: String = "",
    val youngerBrotherId: String = "",
    val youngerBrotherName: String = "",
    val elderSisterId: String = "",
    val elderSisterName: String = "",
    val youngerSisterId: String = "",
    val youngerSisterName: String = ""
) {
    fun isEmpty(): Boolean =
        spouseManualName.isBlank() &&
            elderBrotherId.isBlank() && elderBrotherName.isBlank() &&
            youngerBrotherId.isBlank() && youngerBrotherName.isBlank() &&
            elderSisterId.isBlank() && elderSisterName.isBlank() &&
            youngerSisterId.isBlank() && youngerSisterName.isBlank()
}

object MemberRelationshipNotes {

    private const val START_TAG = "[REL]"
    private const val END_TAG = "[/REL]"
    private const val MID_START_TAG = "[MID]"
    private const val MID_END_TAG = "[/MID]"

    /**
     * Extracts a permanent Member ID embedded via `[MID]B-1508-NK-001[/MID]` inside `contributions`.
     */
    fun extractMemberCode(rawContributions: String): String {
        val start = rawContributions.indexOf(MID_START_TAG)
        val end = rawContributions.indexOf(MID_END_TAG)
        if (start < 0 || end <= start) return ""
        val candidate = rawContributions.substring(start + MID_START_TAG.length, end).trim()
        return if (MemberIdGenerator.isValidMemberCode(candidate)) candidate else ""
    }

    /**
     * Strips any `[MID]...[/MID]` block from `rawContributions`.
     */
    fun stripMemberCodeTag(rawContributions: String): String {
        val start = rawContributions.indexOf(MID_START_TAG)
        val end = rawContributions.indexOf(MID_END_TAG)
        if (start < 0 || end <= start) return rawContributions.trim()
        return (rawContributions.substring(0, start) + rawContributions.substring(end + MID_END_TAG.length)).trim()
    }

    /**
     * Embeds `[MID]code[/MID]` cleanly inside `contributions` while preserving plain text and `[REL]` blocks,
     * staying safely within Firestore's 600-character limit on `contributions`.
     */
    fun embedMemberCode(rawContributions: String, memberCode: String): String {
        val withoutMid = stripMemberCodeTag(rawContributions)
        val cleanCode = memberCode.trim()
        if (!MemberIdGenerator.isValidMemberCode(cleanCode)) {
            return withoutMid.take(600)
        }
        val tag = "$MID_START_TAG$cleanCode$MID_END_TAG"
        if (withoutMid.isBlank()) return tag
        val maxBodyLen = (600 - tag.length - 1).coerceAtLeast(0)
        return "$tag\n${withoutMid.take(maxBodyLen)}"
    }

    fun parse(rawContributions: String): Pair<String, ExtendedRelationshipsMeta> {
        val cleaned = stripMemberCodeTag(rawContributions)
        val start = cleaned.indexOf(START_TAG)
        val end = cleaned.indexOf(END_TAG)
        if (start < 0 || end <= start) {
            return cleaned.trim() to ExtendedRelationshipsMeta()
        }

        val plain = (cleaned.substring(0, start) + cleaned.substring(end + END_TAG.length)).trim()
        val payload = cleaned.substring(start + START_TAG.length, end)
        val map = mutableMapOf<String, String>()
        payload.split('|').forEach { part ->
            val eq = part.indexOf('=')
            if (eq > 0) {
                val key = part.substring(0, eq).trim()
                val value = part.substring(eq + 1).trim()
                if (value.isNotEmpty()) map[key] = value
            }
        }
        return plain to ExtendedRelationshipsMeta(
            spouseManualName = map["sp"].orEmpty(),
            elderBrotherId = map["ebi"].orEmpty(),
            elderBrotherName = map["ebn"].orEmpty(),
            youngerBrotherId = map["ybi"].orEmpty(),
            youngerBrotherName = map["ybn"].orEmpty(),
            elderSisterId = map["esi"].orEmpty(),
            elderSisterName = map["esn"].orEmpty(),
            youngerSisterId = map["ysi"].orEmpty(),
            youngerSisterName = map["ysn"].orEmpty()
        )
    }

    fun extractPlainContributions(rawContributions: String): String = parse(rawContributions).first

    fun encode(plainContributions: String, meta: ExtendedRelationshipsMeta): String {
        val cleanPlain = extractPlainContributions(plainContributions).trim()
        if (meta.isEmpty()) return cleanPlain

        fun cleanVal(v: String): String = v.trim()
            .replace("|", " ")
            .replace("[/REL]", "")
            .replace("[REL]", "")
            .replace("[/MID]", "")
            .replace("[MID]", "")

        val entries = buildList {
            if (meta.spouseManualName.isNotBlank()) add("sp=${cleanVal(meta.spouseManualName)}")
            if (meta.elderBrotherId.isNotBlank()) add("ebi=${cleanVal(meta.elderBrotherId)}")
            if (meta.elderBrotherName.isNotBlank()) add("ebn=${cleanVal(meta.elderBrotherName)}")
            if (meta.youngerBrotherId.isNotBlank()) add("ybi=${cleanVal(meta.youngerBrotherId)}")
            if (meta.youngerBrotherName.isNotBlank()) add("ybn=${cleanVal(meta.youngerBrotherName)}")
            if (meta.elderSisterId.isNotBlank()) add("esi=${cleanVal(meta.elderSisterId)}")
            if (meta.elderSisterName.isNotBlank()) add("esn=${cleanVal(meta.elderSisterName)}")
            if (meta.youngerSisterId.isNotBlank()) add("ysi=${cleanVal(meta.youngerSisterId)}")
            if (meta.youngerSisterName.isNotBlank()) add("ysn=${cleanVal(meta.youngerSisterName)}")
        }
        val block = "$START_TAG${entries.joinToString("|")}$END_TAG"
        return if (cleanPlain.isBlank()) block else "$cleanPlain\n$block"
    }
}

package com.example.domain

import com.example.data.FamilyMember
import java.util.Locale

/**
 * Generates, validates, resolves, and migrates personalized permanent Bagla Parivar Member IDs.
 *
 * Format: `B-[DDMM]-[NameInitial][FatherInitial]-[SerialNumber]`
 * Examples:
 * - `B-1508-NK-001` (DOB 1995-08-15, Navin + father Kanabhai, serial 001)
 * - `B-0000-GL-002` (DOB missing, Gita + father Lalji, serial 002)
 * - `B-1508-NX-003` (DOB 1995-08-15, Navin, father name unavailable -> X, serial 003)
 */
object MemberIdGenerator {

    private val VALID_CODE_REGEX = Regex("^B-\\d{4}-[A-Z]{2}-\\d{3,}$")
    private val HONORIFIC_PREFIXES = setOf(
        "સ્વ.", "સ્વ", "late", "late.", "shri", "shree", "શ્રી", "શ્રીમતી",
        "mr", "mr.", "mrs", "mrs.", "ms", "ms.", "dr", "dr.", "smt", "smt."
    )

    private val GUJARATI_TO_ASCII_DIGITS = mapOf(
        '૦' to '0', '૧' to '1', '૨' to '2', '૩' to '3', '૪' to '4',
        '૫' to '5', '૬' to '6', '૭' to '7', '૮' to '8', '૯' to '9'
    )

    fun isValidMemberCode(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() && VALID_CODE_REGEX.matches(cleaned)
    }

    /**
     * Extracts the numeric serial part from a valid member code (e.g., `B-1508-NK-007` -> `7`).
     */
    fun extractSerialNumber(code: String?): Int? {
        if (!isValidMemberCode(code)) return null
        return code!!.trim().substringAfterLast('-').toIntOrNull()
    }

    /**
     * Extracts `DDMM` from supported DOB formats (`YYYY-MM-DD`, `DD-MM-YYYY`, `DD/MM/YYYY`, `DD.MM.YYYY`,
     * including Gujarati digits). Returns `"0000"` when DOB is missing or invalid.
     */
    fun extractDobDdMm(rawBirthDate: String?): String {
        val raw = rawBirthDate?.trim().orEmpty()
        if (raw.isBlank()) return "0000"

        val normalized = buildString(raw.length) {
            for (ch in raw) {
                append(GUJARATI_TO_ASCII_DIGITS[ch] ?: ch)
            }
        }
        val parts = normalized.split('-', '/', '.', ' ').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size < 3) return "0000"

        val p0 = parts[0].toIntOrNull()
        val p1 = parts[1].toIntOrNull()
        val p2 = parts[2].toIntOrNull()
        if (p0 == null || p1 == null || p2 == null) return "0000"

        val (day, month) = when {
            parts[0].length == 4 -> p2 to p1 // YYYY-MM-DD
            parts[2].length == 4 -> p0 to p1 // DD-MM-YYYY
            else -> return "0000"
        }

        if (day !in 1..31 || month !in 1..12) return "0000"
        return String.format(Locale.US, "%02d%02d", day, month)
    }

    /**
     * Extracts the first uppercase English ASCII initial (`A-Z`) from a name.
     * Strips leading honorifics (`સ્વ.`, `Late`, `Shri`, `Dr.`, etc.) and transliterates
     * Gujarati script when no English name is supplied.
     */
    fun extractFirstEnglishInitial(
        englishName: String?,
        gujaratiName: String? = null,
        fallback: Char = 'X'
    ): Char {
        val candidateRaw = englishName?.trim().orEmpty().takeIf { text ->
            text.any { it in 'A'..'Z' || it in 'a'..'z' }
        } ?: run {
            val gu = gujaratiName?.trim().orEmpty()
            if (gu.isNotBlank()) GujaratiTransliterator.transliterateToEnglish(gu) else ""
        }

        if (candidateRaw.isBlank()) return fallback

        val tokens = candidateRaw
            .replace("સ્વ.", " ")
            .replace("Late.", " ", ignoreCase = true)
            .split(Regex("\\s+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val firstMeaningful = tokens.firstOrNull { token ->
            token.lowercase(Locale.US) !in HONORIFIC_PREFIXES
        } ?: tokens.firstOrNull().orEmpty()

        val letter = firstMeaningful.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }
            ?: candidateRaw.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }

        return letter?.uppercaseChar() ?: fallback
    }

    /**
     * Generates a formatted ID `B-[DDMM]-[NameInitial][FatherInitial]-[SerialNumber]` for a member.
     */
    fun generateMemberCode(
        member: FamilyMember,
        allMembers: List<FamilyMember>,
        serialNumber: Int
    ): String {
        val ddmm = extractDobDdMm(member.birthDate)
        val nameInitial = extractFirstEnglishInitial(
            englishName = member.fullName,
            gujaratiName = member.gujaratiName,
            fallback = 'X'
        )
        val linkedFather = member.fatherId
            .takeIf { it.isNotBlank() }
            ?.let { fid -> allMembers.firstOrNull { it.id == fid } }

        val fatherInitial = when {
            linkedFather != null -> extractFirstEnglishInitial(
                englishName = linkedFather.fullName,
                gujaratiName = linkedFather.gujaratiName,
                fallback = 'X'
            )
            member.fatherName.isNotBlank() -> extractFirstEnglishInitial(
                englishName = member.fatherName,
                gujaratiName = member.fatherName,
                fallback = 'X'
            )
            else -> 'X'
        }

        val safeSerial = serialNumber.coerceAtLeast(1)
        val serialStr = String.format(Locale.US, "%03d", safeSerial)
        return "B-$ddmm-$nameInitial$fatherInitial-$serialStr"
    }

    /**
     * Computes the next unused sequential serial number across all existing members.
     */
    fun nextAvailableSerial(existingMembers: List<FamilyMember>): Int {
        val maxExisting = existingMembers
            .mapNotNull { extractSerialNumber(it.memberCode) }
            .maxOrNull() ?: 0
        return maxExisting + 1
    }

    /**
     * Generates a permanent ID for a newly registered member, preserving an existing valid ID
     * if the member already has one.
     */
    fun assignPermanentCodeIfMissing(
        member: FamilyMember,
        existingMembers: List<FamilyMember>
    ): FamilyMember {
        val existingStored = member.id
            .takeIf { it.isNotBlank() }
            ?.let { id -> existingMembers.firstOrNull { it.id == id } }

        val preservedCode = when {
            isValidMemberCode(existingStored?.memberCode) -> existingStored!!.memberCode.trim()
            isValidMemberCode(member.memberCode) -> member.memberCode.trim()
            else -> ""
        }
        if (preservedCode.isNotEmpty()) {
            return member.copy(memberCode = preservedCode)
        }

        val nextSerial = nextAvailableSerial(existingMembers)
        val newCode = generateMemberCode(member, existingMembers, nextSerial)
        return member.copy(memberCode = newCode)
    }

    /**
     * Deterministically migrates all members that do not yet have a valid permanent ID,
     * preserving every existing valid ID untouched and assigning unique sequential serial numbers
     * in registration order (`createdAt`, then `id`).
     *
     * Returns a pair of `(updatedFullList, onlyNewlyMigratedMembers)`.
     */
    fun migrateMissingMemberCodes(
        members: List<FamilyMember>
    ): Pair<List<FamilyMember>, List<FamilyMember>> {
        if (members.isEmpty()) return emptyList<FamilyMember>() to emptyList()

        val usedSerials = mutableSetOf<Int>()
        val validCodeById = mutableMapOf<String, String>()
        members.forEach { m ->
            if (isValidMemberCode(m.memberCode)) {
                val serial = extractSerialNumber(m.memberCode)
                if (serial != null && usedSerials.add(serial)) {
                    validCodeById[m.id] = m.memberCode.trim()
                }
            }
        }

        // Registration order: oldest createdAt first, then deterministic id tie-breaker
        val needsMigration = members
            .filter { it.id !in validCodeById }
            .sortedWith(
                compareBy<FamilyMember>(
                    { it.createdAt?.seconds ?: Long.MAX_VALUE },
                    { it.createdAt?.nanoseconds ?: Int.MAX_VALUE },
                    { it.id }
                )
            )

        if (needsMigration.isEmpty()) {
            return members to emptyList()
        }

        var nextSerial = (usedSerials.maxOrNull() ?: 0) + 1
        val assignedById = mutableMapOf<String, String>()
        for (m in needsMigration) {
            while (nextSerial in usedSerials) {
                nextSerial++
            }
            val code = generateMemberCode(m, members, nextSerial)
            usedSerials.add(nextSerial)
            assignedById[m.id] = code
            nextSerial++
        }

        val migratedList = mutableListOf<FamilyMember>()
        val updatedAll = members.map { m ->
            val newCode = assignedById[m.id]
            if (newCode != null) {
                val updated = m.copy(memberCode = newCode)
                migratedList.add(updated)
                updated
            } else {
                m
            }
        }
        return updatedAll to migratedList
    }

    /**
     * Resolves a displayable permanent Member ID for any member (guaranteed `B-DDMM-XX-NNN`).
     */
    fun resolveDisplayCode(
        member: FamilyMember,
        allMembers: List<FamilyMember> = emptyList()
    ): String {
        if (isValidMemberCode(member.memberCode)) {
            return member.memberCode.trim()
        }
        if (allMembers.isNotEmpty()) {
            val (resolvedAll, _) = migrateMissingMemberCodes(allMembers)
            resolvedAll.firstOrNull { it.id == member.id }?.memberCode?.takeIf { isValidMemberCode(it) }?.let {
                return it
            }
        }
        return generateMemberCode(member, allMembers, serialNumber = 1)
    }
}

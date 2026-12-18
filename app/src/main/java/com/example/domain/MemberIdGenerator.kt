package com.example.domain

import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import java.util.Locale

/**
 * Unified Bagla Parivar Family ID (`BF-0001`) & Member ID (`BPM-YY-ABC-0001`) generator,
 * validator, and backward-compatible legacy ID preserver (`BF-YYYY-XX-NNNN` & `B-DDMM-XX-NNN`).
 *
 * New Registrations:
 * - Family ID: `BF-0001`, `BF-0002`, ... (global monotonic counter; NEVER resets on new year).
 * - Member ID: `BPM-26-NKP-0001`, `BPM-26-RMC-0002`, `BPM-27-HBC-0001` (per-year global counter
 *   resetting to `0001` on Jan 1 IST; NOT per 3-letter code).
 *
 * Existing Records:
 * - Any existing valid ID (`BPM-YY-ABC-NNNN`, legacy `BF-YYYY-XX-NNNN`, or legacy `B-DDMM-XX-NNN`)
 *   is ALWAYS preserved untouched — never overwritten, modified, or reused.
 */
object MemberIdGenerator {

    private val GUJARATI_TO_ASCII_DIGITS = mapOf(
        '૦' to '0', '૧' to '1', '૨' to '2', '૩' to '3', '૪' to '4',
        '૫' to '5', '૬' to '6', '૭' to '7', '૮' to '8', '૯' to '9'
    )

    fun isValidMemberCode(code: String?): Boolean = BaglaIdSystem.isValidMemberId(code)

    fun isValidFamilyCode(code: String?): Boolean = BaglaIdSystem.isValidFamilyId(code)

    /**
     * Extracts the numeric serial part from any valid member code (`BPM-26-NKP-0007` -> `7`,
     * legacy `BF-2026-NK-0007` -> `7`, or legacy `B-1508-NK-007` -> `7`).
     */
    fun extractSerialNumber(code: String?): Int? = BaglaIdSystem.extractMemberSerial(code)

    /**
     * Extracts the registration year (`YYYY`) from a `BPM-YY-ABC-NNNN` or legacy `BF-YYYY-XX-NNNN` code.
     */
    fun extractRegistrationYear(code: String?): Int? = BaglaIdSystem.extractMemberYear(code)

    /**
     * Extracts `DDMM` from supported DOB formats (retained for legacy helper compatibility).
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
            parts[0].length == 4 -> p2 to p1
            parts[2].length == 4 -> p0 to p1
            else -> return "0000"
        }

        if (day !in 1..31 || month !in 1..12) return "0000"
        return String.format(Locale.US, "%02d%02d", day, month)
    }

    /**
     * Extracts the first uppercase English ASCII initial (`A-Z`) from a first name.
     */
    fun extractFirstEnglishInitial(
        englishName: String?,
        gujaratiName: String? = null,
        fallback: Char = 'X'
    ): Char = BaglaIdSystem.extractSingleFirstInitial(englishName, gujaratiName).first ?: fallback

    /**
     * Generates a formatted Member ID `BF-[YYYY]-[NameInitial][FatherInitial]-[Serial4]` for a member.
     */
    fun generateMemberCode(
        member: FamilyMember,
        allMembers: List<FamilyMember>,
        serialNumber: Int,
        registrationYear: Int = BaglaIdSystem.currentYear(),
        confirmedInitials: String? = null
    ): String {
        val initials = confirmedInitials?.trim()?.uppercase(Locale.US)
            ?.takeIf { BaglaIdSystem.INITIALS_REGEX.matches(it) }
            ?: BaglaIdSystem.resolveMemberAndFatherInitials(member, allMembers).suggestedInitials
        return BaglaIdSystem.formatMemberId(
            year = registrationYear,
            initials = initials,
            serial = serialNumber.coerceAtLeast(1)
        )
    }

    /**
     * Computes the next unused global sequential serial number for the specified registration year.
     * Respects `minSerialFloor` (e.g. from persisted counter / deleted-ID registry) so deleted
     * IDs are NEVER reused.
     */
    fun nextAvailableSerial(
        existingMembers: List<FamilyMember>,
        registrationYear: Int = BaglaIdSystem.currentYear(),
        minSerialFloor: Int = 0
    ): Int {
        val maxExistingForYear = existingMembers
            .filter { BaglaIdSystem.extractMemberYear(it.memberCode) == registrationYear }
            .mapNotNull { BaglaIdSystem.extractMemberSerial(it.memberCode) }
            .maxOrNull() ?: 0
        return maxOf(maxExistingForYear, minSerialFloor) + 1
    }

    /**
     * Computes the next unused global Family ID serial across all families (never resets on new year).
     */
    fun nextAvailableFamilySerial(
        existingFamilies: List<FamilyProfile>,
        minSerialFloor: Int = 0
    ): Int {
        val maxExisting = existingFamilies
            .mapNotNull { BaglaIdSystem.extractFamilySerial(it.familyCode) }
            .maxOrNull() ?: 0
        return maxOf(maxExisting, minSerialFloor) + 1
    }

    /**
     * Assigns a permanent Family ID (`BF-0001`) if missing, strictly preserving any already-assigned ID.
     */
    fun assignPermanentFamilyCodeIfMissing(
        profile: FamilyProfile,
        existingFamilies: List<FamilyProfile>,
        minSerialFloor: Int = 0
    ): FamilyProfile {
        val existingStored = profile.id
            .takeIf { it.isNotBlank() }
            ?.let { id -> existingFamilies.firstOrNull { it.id == id } }

        val preservedCode = when {
            isValidFamilyCode(existingStored?.familyCode) -> existingStored!!.familyCode.trim()
            isValidFamilyCode(profile.familyCode) -> profile.familyCode.trim()
            else -> ""
        }
        if (preservedCode.isNotEmpty()) {
            return profile.copy(familyCode = preservedCode)
        }

        val nextSerial = nextAvailableFamilySerial(existingFamilies, minSerialFloor)
        return profile.copy(familyCode = BaglaIdSystem.formatFamilyId(nextSerial))
    }

    /**
     * Assigns permanent `BF-0001` Family IDs to families lacking one while preserving all existing IDs untouched.
     */
    fun migrateMissingFamilyCodes(
        families: List<FamilyProfile>,
        minSerialFloor: Int = 0
    ): Pair<List<FamilyProfile>, List<FamilyProfile>> {
        if (families.isEmpty()) return emptyList<FamilyProfile>() to emptyList()

        val usedSerials = mutableSetOf<Int>()
        val validCodeById = mutableMapOf<String, String>()
        families.forEach { fp ->
            if (isValidFamilyCode(fp.familyCode)) {
                val serial = BaglaIdSystem.extractFamilySerial(fp.familyCode)
                if (serial != null && usedSerials.add(serial)) {
                    validCodeById[fp.id] = fp.familyCode.trim()
                }
            }
        }

        val needsMigration = families
            .filter { it.id !in validCodeById }
            .sortedWith(
                compareBy<FamilyProfile>(
                    { it.createdAt?.seconds ?: Long.MAX_VALUE },
                    { it.createdAt?.nanoseconds ?: Int.MAX_VALUE },
                    { it.id }
                )
            )
        if (needsMigration.isEmpty()) return families to emptyList()

        var nextSerial = maxOf(usedSerials.maxOrNull() ?: 0, minSerialFloor) + 1
        val assignedById = mutableMapOf<String, String>()
        for (fp in needsMigration) {
            while (nextSerial in usedSerials) nextSerial++
            usedSerials.add(nextSerial)
            assignedById[fp.id] = BaglaIdSystem.formatFamilyId(nextSerial)
            nextSerial++
        }

        val migratedList = mutableListOf<FamilyProfile>()
        val updatedAll = families.map { fp ->
            val newCode = assignedById[fp.id]
            if (newCode != null) {
                val updated = fp.copy(familyCode = newCode)
                migratedList.add(updated)
                updated
            } else fp
        }
        return updatedAll to migratedList
    }

    /**
     * Generates a permanent `BF-YYYY-XX-NNNN` Member ID for a newly registered member,
     * strictly preserving an existing valid ID (`BF-...` or legacy `B-...`) if the member already has one.
     */
    fun assignPermanentCodeIfMissing(
        member: FamilyMember,
        existingMembers: List<FamilyMember>,
        registrationYear: Int = BaglaIdSystem.currentYear(),
        confirmedInitials: String? = null,
        minSerialFloor: Int = 0
    ): FamilyMember {
        val existingStored = member.id
            .takeIf { it.isNotBlank() }
            ?.let { id -> existingMembers.firstOrNull { it.id == id } }

        val preservedCode = when {
            isValidMemberCode(existingStored?.memberCode) -> BaglaIdSystem.normalizeMemberId(existingStored!!.memberCode)
            isValidMemberCode(member.memberCode) -> BaglaIdSystem.normalizeMemberId(member.memberCode)
            else -> ""
        }
        if (preservedCode.isNotEmpty()) {
            return member.copy(memberCode = preservedCode)
        }

        val nextSerial = nextAvailableSerial(
            existingMembers = existingMembers,
            registrationYear = registrationYear,
            minSerialFloor = minSerialFloor
        )
        val newCode = generateMemberCode(
            member = member,
            allMembers = existingMembers,
            serialNumber = nextSerial,
            registrationYear = registrationYear,
            confirmedInitials = confirmedInitials
        )
        return member.copy(memberCode = newCode)
    }

    /**
     * Deterministically assigns permanent `BF-YYYY-XX-NNNN` IDs ONLY to members that do not yet
     * have ANY valid permanent ID. Existing valid IDs (both `BF-...` and legacy `B-...`) are
     * ALWAYS preserved completely untouched!
     */
    fun migrateMissingMemberCodes(
        members: List<FamilyMember>,
        registrationYear: Int = BaglaIdSystem.currentYear(),
        minSerialFloor: Int = 0
    ): Pair<List<FamilyMember>, List<FamilyMember>> {
        if (members.isEmpty()) return emptyList<FamilyMember>() to emptyList()

        val usedSerialsByYear = mutableMapOf<Int, MutableSet<Int>>()
        val validCodeById = mutableMapOf<String, String>()
        val upgradedTwoDigitById = mutableMapOf<String, String>()
        members.forEach { m ->
            if (isValidMemberCode(m.memberCode)) {
                val rawTrimmed = m.memberCode.trim()
                val normalized = BaglaIdSystem.normalizeMemberId(rawTrimmed)
                val yr = BaglaIdSystem.extractMemberYear(normalized)
                val serial = BaglaIdSystem.extractMemberSerial(normalized)
                if (yr != null && serial != null) {
                    val yearSet = usedSerialsByYear.getOrPut(yr) { mutableSetOf() }
                    if (yearSet.add(serial)) {
                        validCodeById[m.id] = normalized
                        if (normalized != rawTrimmed) {
                            upgradedTwoDigitById[m.id] = normalized
                        }
                    }
                } else {
                    // Legacy `B-DDMM-XX-NNN` ID: always preserve untouched!
                    validCodeById[m.id] = rawTrimmed
                }
            }
        }

        val needsMigration = members
            .filter { it.id !in validCodeById }
            .sortedWith(
                compareBy<FamilyMember>(
                    { it.createdAt?.seconds ?: Long.MAX_VALUE },
                    { it.createdAt?.nanoseconds ?: Int.MAX_VALUE },
                    { it.id }
                )
            )

        if (needsMigration.isEmpty() && upgradedTwoDigitById.isEmpty()) {
            return members to emptyList()
        }

        val yearSet = usedSerialsByYear.getOrPut(registrationYear) { mutableSetOf() }
        var nextSerial = maxOf(yearSet.maxOrNull() ?: 0, minSerialFloor) + 1
        val assignedById = mutableMapOf<String, String>().apply { putAll(upgradedTwoDigitById) }
        for (m in needsMigration) {
            while (nextSerial in yearSet) {
                nextSerial++
            }
            val code = generateMemberCode(
                member = m,
                allMembers = members,
                serialNumber = nextSerial,
                registrationYear = registrationYear
            )
            yearSet.add(nextSerial)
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
     * Resolves a displayable permanent Member ID for any member (upgrades 2-digit BPM-YY to BPM-YYYY
     * and preserves existing BPM-YYYY / legacy BF- / legacy B- codes).
     */
    fun resolveDisplayCode(
        member: FamilyMember,
        allMembers: List<FamilyMember> = emptyList()
    ): String {
        if (isValidMemberCode(member.memberCode)) {
            return BaglaIdSystem.normalizeMemberId(member.memberCode)
        }
        if (allMembers.isNotEmpty()) {
            val (resolvedAll, _) = migrateMissingMemberCodes(allMembers)
            resolvedAll.firstOrNull { it.id == member.id }?.memberCode?.takeIf { isValidMemberCode(it) }?.let {
                return BaglaIdSystem.normalizeMemberId(it)
            }
        }
        return generateMemberCode(member, allMembers, serialNumber = 1)
    }
}

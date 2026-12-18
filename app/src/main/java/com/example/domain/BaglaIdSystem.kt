package com.example.domain

import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Resolution details for Gujarati/English 3-letter Member ID code (`ABC`):
 *   A = Member First Name initial
 *   B = Father First Name initial
 *   C = Surname (અટક) initial
 *
 * Flags missing father's name, missing surname, or uncertain Gujarati-to-English spelling
 * so Admin MUST review & confirm the 3-letter code before permanent Member ID allocation.
 */
data class InitialsResolution(
    val memberInitial: Char,
    val fatherInitial: Char?,
    val surnameInitial: Char?,
    val suggestedInitials: String,
    val isFatherNameMissing: Boolean,
    val isSurnameMissing: Boolean,
    val isSpellingUncertain: Boolean,
    val requiresAdminConfirmation: Boolean,
    val reasonGu: String = "",
    val reasonEn: String = ""
)

enum class IdRecordType { FAMILY, MEMBER }

enum class IdRegistryStatus { ACTIVE, INACTIVE, DELETED }

data class FamilyIdRegistryEntry(
    val familyIdCode: String,
    val familyDocId: String,
    val familyName: String,
    val serial: Int,
    val status: IdRegistryStatus = IdRegistryStatus.ACTIVE,
    val createdBy: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val requestId: String = ""
)

data class MemberIdRegistryEntry(
    val memberIdCode: String,
    val memberDocId: String,
    val familyIdCode: String,
    val year: Int,
    val initials: String,
    val serial: Int,
    val status: IdRegistryStatus = IdRegistryStatus.ACTIVE,
    val createdBy: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val requestId: String = ""
)

data class IdGenerationHistoryEntry(
    val id: String,
    val type: IdRecordType,
    val allocatedId: String,
    val targetDocId: String,
    val displayName: String,
    val year: Int? = null,
    val actorUid: String = "",
    val actorName: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class YearWiseIdRecord(
    val year: Int,
    val memberCount: Int,
    val lastSerial: Int,
    val lastGeneratedMemberId: String
)

data class BaglaIdValidationReport(
    val totalFamiliesRegistered: Int,
    val totalMembersRegistered: Int,
    val currentYear: Int,
    val currentYearMembersRegistered: Int,
    val lastGeneratedFamilyId: String,
    val lastGeneratedMemberId: String,
    val duplicateFamilyIds: List<String>,
    val duplicateMemberIds: List<String>,
    val invalidFamilyIds: List<String>,
    val invalidMemberIds: List<String>,
    val history: List<IdGenerationHistoryEntry>,
    val yearWiseRecords: List<YearWiseIdRecord> = emptyList()
) {
    val isHealthy: Boolean
        get() = duplicateFamilyIds.isEmpty() &&
            duplicateMemberIds.isEmpty() &&
            invalidFamilyIds.isEmpty() &&
            invalidMemberIds.isEmpty()
}

/**
 * BAGLA PARIVAR – FINAL Authoritative Family ID (`BF-0001`) & Member ID (`BPM-YY-ABC-0001`) Rules Engine.
 *
 * Strictly enforces:
 * 1. Family ID format `BF-0001` with a single global monotonic counter (NEVER resets on new year; no year in Family ID).
 * 2. Member ID format `BPM-YY-ABC-0001` (e.g., `BPM-26-NKP-0001`, `BPM-26-RMC-0002`, `BPM-27-HBC-0001`):
 *    - `BPM` = Bagla Parivar Member
 *    - `YY`  = Last 2 digits of Calendar Year in India Standard Time (`Asia/Kolkata`)
 *    - `ABC` = 3 uppercase English initials in strict order:
 *              1. Member First Name initial
 *              2. Father First Name initial
 *              3. Surname (અટક) initial
 *    - `0001` = Single global 4-digit serial number per Calendar Year (resets to `0001` every Jan 1 IST; NOT per 3-letter code).
 * 3. Missing father name, missing surname, or uncertain Gujarati spelling flags `requiresAdminConfirmation = true`
 *    so a wrong initial is never auto-generated without Admin confirmation.
 * 4. Permanent IDs: never altered on rename, father/surname change, village change, death, or family transfer;
 *    never reused after deletion/inactivation; never overwrites existing valid IDs
 *    (including legacy `BF-YYYY-XX-NNNN` and `B-DDMM-XX-NNN` records).
 * 5. Thread-safe atomic allocation with idempotency keys to guarantee zero duplicate IDs under concurrent registrations.
 */
object BaglaIdSystem {

    val INDIA_TIMEZONE: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    val FAMILY_ID_REGEX = Regex("^BF-\\d{4,}$")
    val NEW_MEMBER_ID_REGEX = Regex("^BPM-\\d{4}-[A-Z]{3}-\\d{4,}$")
    val LEGACY_TWO_DIGIT_BPM_MEMBER_ID_REGEX = Regex("^BPM-\\d{2}-[A-Z]{3}-\\d{4,}$")
    val LEGACY_BF_MEMBER_ID_REGEX = Regex("^BF-\\d{4}-[A-Z]{2}-\\d{4,}$")
    val LEGACY_MEMBER_ID_REGEX = Regex("^B-\\d{4}-[A-Z]{2}-\\d{3,}$")
    val INITIALS_REGEX = Regex("^[A-Z]{3}$")

    private val HONORIFIC_PREFIXES = setOf(
        "સ્વ.", "સ્વ", "late", "late.", "shri", "shree", "શ્રી", "શ્રીમતી", "શ્રી.",
        "mr", "mr.", "mrs", "mrs.", "ms", "ms.", "dr", "dr.", "smt", "smt.",
        "ડો.", "ડૉ.", "ડો", "ડૉ", "કુમાર", "કુ.", "કુ"
    )

    // Gujarati starting character -> standard primary English initial
    private val GUJARATI_INITIAL_MAP: Map<Char, Char> = mapOf(
        'અ' to 'A', 'આ' to 'A', 'ઇ' to 'I', 'ઈ' to 'I', 'ઉ' to 'U', 'ઊ' to 'U',
        'ઋ' to 'R', 'એ' to 'E', 'ઐ' to 'A', 'ઓ' to 'O', 'ઔ' to 'A', 'ઍ' to 'E', 'ઑ' to 'O',
        'ક' to 'K', 'ખ' to 'K', 'ગ' to 'G', 'ઘ' to 'G', 'ઙ' to 'N',
        'ચ' to 'C', 'છ' to 'C', 'જ' to 'J', 'ઝ' to 'Z', 'ઞ' to 'N',
        'ટ' to 'T', 'ઠ' to 'T', 'ડ' to 'D', 'ઢ' to 'D', 'ણ' to 'N',
        'ત' to 'T', 'થ' to 'T', 'દ' to 'D', 'ધ' to 'D', 'ન' to 'N',
        'પ' to 'P', 'ફ' to 'F', 'બ' to 'B', 'ભ' to 'B', 'મ' to 'M',
        'ય' to 'Y', 'ર' to 'R', 'લ' to 'L', 'ળ' to 'L', 'વ' to 'V',
        'શ' to 'S', 'ષ' to 'S', 'સ' to 'S', 'હ' to 'H'
    )

    // Gujarati leading letters whose English first letter commonly varies across families
    // (e.g., ફ -> F/P, વ -> V/W, ઝ -> Z/J, ઐ/ઔ -> A/E/O, ઋ -> R/H)
    private val AMBIGUOUS_GUJARATI_LEADING_CHARS = setOf('ફ', 'વ', 'ઝ', 'ઐ', 'ઔ', 'ઋ')

    @Volatile
    private var pendingConfirmedInitials: String? = null

    fun setPendingConfirmedInitials(initials: String?) {
        val cleaned = initials?.trim()?.uppercase(Locale.US)
        pendingConfirmedInitials = cleaned?.takeIf { INITIALS_REGEX.matches(it) }
    }

    fun consumePendingConfirmedInitials(): String? {
        val value = pendingConfirmedInitials
        pendingConfirmedInitials = null
        return value
    }

    @Volatile
    private var pendingSubmissionRequestId: String? = null

    fun setPendingSubmissionRequestId(requestId: String?) {
        val cleaned = requestId?.trim()
        pendingSubmissionRequestId = cleaned?.takeIf { it.length in 4..128 }
    }

    fun consumePendingSubmissionRequestId(): String? {
        val value = pendingSubmissionRequestId
        pendingSubmissionRequestId = null
        return value
    }

    /**
     * Authoritative Calendar Year in India Standard Time (`Asia/Kolkata`).
     */
    fun currentYear(
        calendar: Calendar = Calendar.getInstance(INDIA_TIMEZONE)
    ): Int {
        calendar.timeZone = INDIA_TIMEZONE
        return calendar.get(Calendar.YEAR)
    }

    fun yearForEpochMillis(epochMillis: Long): Int {
        val cal = Calendar.getInstance(INDIA_TIMEZONE)
        cal.timeInMillis = epochMillis
        return cal.get(Calendar.YEAR)
    }

    fun isValidFamilyId(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() && FAMILY_ID_REGEX.matches(cleaned)
    }

    fun isNewMemberId(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() && NEW_MEMBER_ID_REGEX.matches(cleaned)
    }

    fun isLegacyTwoDigitBpmMemberId(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() && LEGACY_TWO_DIGIT_BPM_MEMBER_ID_REGEX.matches(cleaned)
    }

    fun isLegacyBfMemberId(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() && LEGACY_BF_MEMBER_ID_REGEX.matches(cleaned)
    }

    fun isLegacyMemberId(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() &&
            (LEGACY_TWO_DIGIT_BPM_MEMBER_ID_REGEX.matches(cleaned) ||
                LEGACY_BF_MEMBER_ID_REGEX.matches(cleaned) ||
                LEGACY_MEMBER_ID_REGEX.matches(cleaned))
    }

    fun isValidMemberId(code: String?): Boolean = isNewMemberId(code) || isLegacyMemberId(code)

    /**
     * Dynamically upgrades any existing 2-digit year Member ID (`BPM-26-GLP-0006`)
     * to the canonical 4-digit year format (`BPM-2026-GLP-0006`) while preserving
     * existing `BPM-YYYY-...`, `BF-YYYY-...`, and `B-DDMM-...` codes untouched.
     */
    fun normalizeMemberId(code: String?): String {
        val cleaned = code?.trim().orEmpty()
        if (cleaned.isEmpty()) return ""
        val upper = cleaned.uppercase(Locale.US)
        if (LEGACY_TWO_DIGIT_BPM_MEMBER_ID_REGEX.matches(upper)) {
            val parts = upper.split('-')
            val yy = parts.getOrNull(1)?.toIntOrNull()
            val initials = parts.getOrNull(2).orEmpty()
            val serialPart = parts.getOrNull(3).orEmpty()
            if (yy != null && initials.isNotEmpty() && serialPart.isNotEmpty()) {
                return String.format(Locale.US, "BPM-%04d-%s-%s", 2000 + yy, initials, serialPart)
            }
        }
        return cleaned
    }

    fun formatFamilyId(serial: Int): String {
        val safe = serial.coerceAtLeast(1)
        return String.format(Locale.US, "BF-%04d", safe)
    }

    /**
     * Formats a permanent Member ID in final `BPM-YYYY-ABC-0001` format (4-digit year, e.g. `BPM-2026-GLP-0006`).
     */
    fun formatMemberId(year: Int, initials: String, serial: Int): String {
        val safeYear = year.coerceIn(2000, 9999)
        val cleanInitials = initials.trim().uppercase(Locale.US)
        require(INITIALS_REGEX.matches(cleanInitials)) {
            "Member initials must be exactly 3 uppercase English letters (A-Z)"
        }
        val safeSerial = serial.coerceAtLeast(1)
        return String.format(Locale.US, "BPM-%04d-%s-%04d", safeYear, cleanInitials, safeSerial)
    }

    fun extractFamilySerial(code: String?): Int? {
        if (!isValidFamilyId(code)) return null
        return code!!.trim().substringAfter("BF-").toIntOrNull()
    }

    /**
     * Extracts 4-digit calendar year from `BPM-2026-NKP-0001` (-> `2026`),
     * legacy `BPM-26-NKP-0001` (-> `2026`), and preserved legacy `BF-2026-NK-0001` (-> `2026`).
     * Returns null for `B-DDMM-XX-NNN`.
     */
    fun extractMemberYear(code: String?): Int? {
        val cleaned = code?.trim().orEmpty()
        if (NEW_MEMBER_ID_REGEX.matches(cleaned)) {
            return cleaned.split('-').getOrNull(1)?.toIntOrNull()
        }
        if (LEGACY_TWO_DIGIT_BPM_MEMBER_ID_REGEX.matches(cleaned)) {
            val yy = cleaned.split('-').getOrNull(1)?.toIntOrNull() ?: return null
            return 2000 + yy
        }
        if (LEGACY_BF_MEMBER_ID_REGEX.matches(cleaned)) {
            return cleaned.split('-').getOrNull(1)?.toIntOrNull()
        }
        return null
    }

    fun extractMemberInitials(code: String?): String {
        val cleaned = code?.trim().orEmpty()
        return if (NEW_MEMBER_ID_REGEX.matches(cleaned) ||
            LEGACY_TWO_DIGIT_BPM_MEMBER_ID_REGEX.matches(cleaned) ||
            LEGACY_BF_MEMBER_ID_REGEX.matches(cleaned)
        ) {
            cleaned.split('-').getOrNull(2).orEmpty()
        } else {
            ""
        }
    }

    fun extractMemberSerial(code: String?): Int? {
        if (!isValidMemberId(code)) return null
        return code!!.trim().substringAfterLast('-').toIntOrNull()
    }

    /**
     * Splits a full name into clean tokens while skipping leading honorifics (સ્વ., શ્રી, Late, Dr., etc.).
     */
    fun tokenizeName(rawName: String?): List<String> {
        val raw = rawName?.trim().orEmpty()
        if (raw.isBlank()) return emptyList()
        val tokens = raw
            .replace("સ્વ.", " ")
            .replace("Late.", " ", ignoreCase = true)
            .split(Regex("[\\s,()\\[\\]]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val dropCount = tokens.takeWhile { it.lowercase(Locale.US) in HONORIFIC_PREFIXES }.size
        val remaining = tokens.drop(dropCount)
        return remaining.ifEmpty { tokens }
    }

    /**
     * Extracts ONLY the first name token from a full name (skipping honorifics).
     */
    fun extractFirstNameToken(rawName: String?): String = tokenizeName(rawName).firstOrNull().orEmpty()

    private fun stripPersonSuffix(token: String): String {
        val lower = token.trim().lowercase(Locale.US)
        val suffixes = listOf("ભાઈ", "બેન", "જી", "કુમાર", "કુમારી", "bhai", "ben", "ji", "kumar", "kumari")
        for (s in suffixes) {
            if (lower.endsWith(s) && lower.length > s.length) {
                return lower.removeSuffix(s)
            }
        }
        return lower
    }

    private fun tokensLookSamePerson(a: String?, b: String?): Boolean {
        val left = a?.trim().orEmpty()
        val right = b?.trim().orEmpty()
        if (left.isEmpty() || right.isEmpty()) return false
        return stripPersonSuffix(left) == stripPersonSuffix(right)
    }

    /**
     * Extracts the single uppercase English initial from a single name token (first name or surname),
     * reporting whether Gujarati spelling may be ambiguous when no English token is provided.
     */
    fun extractSingleTokenInitial(
        englishToken: String?,
        gujaratiToken: String?
    ): Pair<Char?, Boolean> {
        val engClean = englishToken?.trim().orEmpty()
        val engLetter = engClean.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }
        if (engLetter != null) {
            return engLetter.uppercaseChar() to false
        }

        val guClean = gujaratiToken?.trim().orEmpty()
        if (guClean.isBlank()) return null to false

        // Special Gujarati conjuncts: ક્ષ -> K (uncertain K/X), જ્ઞ -> G (uncertain G/J)
        if (guClean.length >= 3 && guClean[0] == 'ક' && guClean[1] == '્' && guClean[2] == 'ષ') {
            return 'K' to true
        }
        if (guClean.length >= 3 && guClean[0] == 'જ' && guClean[1] == '્' && guClean[2] == 'ઞ') {
            return 'G' to true
        }

        val firstGuChar = guClean.firstOrNull { it in GUJARATI_INITIAL_MAP }
        if (firstGuChar != null) {
            val mapped = GUJARATI_INITIAL_MAP.getValue(firstGuChar)
            val uncertain = firstGuChar in AMBIGUOUS_GUJARATI_LEADING_CHARS
            return mapped to uncertain
        }

        val transliterated = GujaratiTransliterator.transliterateToEnglish(guClean)
        val fallbackLetter = transliterated.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }?.uppercaseChar()
        return fallbackLetter to true
    }

    /**
     * Extracts the single uppercase English initial from a full name's first-name token.
     */
    fun extractSingleFirstInitial(
        englishName: String?,
        gujaratiName: String?
    ): Pair<Char?, Boolean> = extractSingleTokenInitial(
        englishToken = extractFirstNameToken(englishName),
        gujaratiToken = extractFirstNameToken(gujaratiName)
    )

    /**
     * Resolves the 3-letter Member ID code (`ABC`) in strict order:
     *   1. Member First Name initial (`A`)
     *   2. Father First Name initial (`B`)
     *   3. Surname / અટક initial (`C`)
     *
     * Examples:
     *   - `નવીન કાના પટેલ` -> `NKP`
     *   - `રમેશ મહેશ ચૌધરી` -> `RMC`
     *   - `કિરણ નાથા પરમાર` -> `KNP`
     *
     * If father's name is missing, surname is missing, OR Gujarati-to-English initial is uncertain,
     * sets `requiresAdminConfirmation = true` so Admin MUST review/confirm the 3-letter code before
     * permanent Member ID allocation.
     */
    fun resolveMemberAndFatherInitials(
        memberEnglishName: String?,
        memberGujaratiName: String?,
        fatherEnglishName: String?,
        fatherGujaratiName: String?,
        surnameEnglish: String? = null,
        surnameGujarati: String? = null
    ): InitialsResolution {
        val memEnTokens = tokenizeName(memberEnglishName)
        val memGuTokens = tokenizeName(memberGujaratiName)
        val fatEnTokens = tokenizeName(fatherEnglishName)
        val fatGuTokens = tokenizeName(fatherGujaratiName)

        // 1. Member First Name initial (A)
        val (mInitialRaw, mUncertain) = extractSingleTokenInitial(
            englishToken = memEnTokens.firstOrNull(),
            gujaratiToken = memGuTokens.firstOrNull()
        )

        // 2. Father First Name initial (B)
        val fatherEnToken = fatEnTokens.firstOrNull()
            ?: if (memEnTokens.size >= 3) memEnTokens[1] else null
        val fatherGuToken = fatGuTokens.firstOrNull()
            ?: if (memGuTokens.size >= 3) memGuTokens[1] else null
        val (fInitialRaw, fUncertain) = extractSingleTokenInitial(
            englishToken = fatherEnToken,
            gujaratiToken = fatherGuToken
        )

        // 3. Surname / અટક initial (C)
        val resolvedSurnameEn = extractFirstNameToken(surnameEnglish).takeIf { it.isNotBlank() }
            ?: when {
                memEnTokens.size >= 3 -> memEnTokens.last()
                memEnTokens.size == 2 && !tokensLookSamePerson(memEnTokens[1], fatherEnToken) -> memEnTokens[1]
                fatEnTokens.size >= 2 -> fatEnTokens.last()
                else -> null
            }
        val resolvedSurnameGu = extractFirstNameToken(surnameGujarati).takeIf { it.isNotBlank() }
            ?: when {
                memGuTokens.size >= 3 -> memGuTokens.last()
                memGuTokens.size == 2 && !tokensLookSamePerson(memGuTokens[1], fatherGuToken) -> memGuTokens[1]
                fatGuTokens.size >= 2 -> fatGuTokens.last()
                else -> null
            }
        val (sInitialRaw, sUncertain) = extractSingleTokenInitial(
            englishToken = resolvedSurnameEn,
            gujaratiToken = resolvedSurnameGu
        )

        val memberMissing = mInitialRaw == null
        val fatherMissing = fInitialRaw == null
        val surnameMissing = sInitialRaw == null
        val mChar = mInitialRaw ?: 'X'
        val fChar = fInitialRaw
        val sChar = sInitialRaw
        val suggested = "${mChar}${fChar ?: 'X'}${sChar ?: 'X'}"
        val uncertain = memberMissing || mUncertain || fUncertain || sUncertain
        val requiresConfirmation = memberMissing || fatherMissing || surnameMissing || uncertain

        val (reasonGu, reasonEn) = when {
            fatherMissing && surnameMissing ->
                "પિતાનું નામ અને અટક (Surname) ઉપલબ્ધ નથી — ખોટો અક્ષર ન બને તે માટે Admin દ્વારા 3 અક્ષરનો કોડ (${suggested}) ચકાસી ખાતરી કરવી જરૂરી છે." to
                    "Father's name and surname are missing — Admin must confirm the 3-letter code ($suggested) before generating Member ID."
            fatherMissing ->
                "પિતાનું નામ ઉપલબ્ધ નથી — કાયમી Member ID બનાવતા પહેલા Admin દ્વારા 3 અક્ષરનો કોડ (${suggested}) ચકાસી ખાતરી કરવી જરૂરી છે." to
                    "Father's name is missing — Admin must confirm the 3-letter code ($suggested) before generating Member ID."
            surnameMissing ->
                "અટક (Surname) ઉપલબ્ધ નથી — કાયમી Member ID બનાવતા પહેલા Admin દ્વારા 3 અક્ષરનો કોડ (${suggested}) ચકાસી ખાતરી કરવી જરૂરી છે." to
                    "Surname is missing — Admin must confirm the 3-letter code ($suggested) before generating Member ID."
            uncertain ->
                "ગુજરાતી નામ પરથી બનેલ 3 અક્ષરના કોડ (${suggested}) ના અંગ્રેજી સ્પેલિંગની Admin દ્વારા ખાતરી કરો અથવા સુધારો." to
                    "Please confirm or edit the 3-letter English code ($suggested) derived from Gujarati spelling before generating Member ID."
            else -> "" to ""
        }

        return InitialsResolution(
            memberInitial = mChar,
            fatherInitial = fChar,
            surnameInitial = sChar,
            suggestedInitials = suggested,
            isFatherNameMissing = fatherMissing,
            isSurnameMissing = surnameMissing,
            isSpellingUncertain = uncertain,
            requiresAdminConfirmation = requiresConfirmation,
            reasonGu = reasonGu,
            reasonEn = reasonEn
        )
    }

    fun resolveMemberAndFatherInitials(
        member: FamilyMember,
        allMembers: List<FamilyMember>
    ): InitialsResolution {
        val linkedFather = member.fatherId
            .takeIf { it.isNotBlank() }
            ?.let { fid -> allMembers.firstOrNull { it.id == fid } }

        val fatherEng = linkedFather?.fullName?.takeIf { it.isNotBlank() }
            ?: member.fatherName.takeIf { it.any { c -> c in 'A'..'Z' || c in 'a'..'z' } }
        val fatherGu = linkedFather?.gujaratiName?.takeIf { it.isNotBlank() }
            ?: member.fatherName.takeIf { it.isNotBlank() }

        return resolveMemberAndFatherInitials(
            memberEnglishName = member.fullName,
            memberGujaratiName = member.gujaratiName,
            fatherEnglishName = fatherEng,
            fatherGujaratiName = fatherGu
        )
    }

    /**
     * Resolves a displayable Family ID for a member (using the member's own `familyCode`, or matching
     * `FamilyProfile` by branch/name, falling back to `BF-0001` only for display when no profile exists yet).
     */
    fun resolveFamilyCodeForMember(
        member: FamilyMember,
        familyProfiles: List<FamilyProfile> = emptyList()
    ): String {
        if (isValidFamilyId(member.familyCode)) return member.familyCode.trim()
        val matched = familyProfiles.firstOrNull { fp ->
            isValidFamilyId(fp.familyCode) && (
                fp.branchDetails.contains(member.branchName, ignoreCase = true) ||
                    fp.familyName.equals(member.branchName, ignoreCase = true) ||
                    fp.gujaratiFamilyName.equals(member.branchName, ignoreCase = true)
                )
        } ?: familyProfiles.firstOrNull { isValidFamilyId(it.familyCode) }
        return matched?.familyCode?.trim()?.takeIf { isValidFamilyId(it) } ?: "BF-0001"
    }

    /**
     * Audits current families & members for duplicates, format validity, year-wise records,
     * and Admin dashboard metrics.
     */
    fun buildValidationReport(
        families: List<FamilyProfile>,
        members: List<FamilyMember>,
        history: List<IdGenerationHistoryEntry> = emptyList(),
        year: Int = currentYear()
    ): BaglaIdValidationReport {
        val familyCodes = families.mapNotNull { it.familyCode.trim().takeIf { c -> c.isNotEmpty() } }
        val duplicateFamilies = familyCodes.groupingBy { it }.eachCount().filter { it.value > 1 }.keys.sorted()
        val invalidFamilies = familyCodes.filterNot { isValidFamilyId(it) }.distinct().sorted()

        val memberCodes = members.mapNotNull { normalizeMemberId(it.memberCode).takeIf { c -> c.isNotEmpty() } }
        val duplicateMembers = memberCodes.groupingBy { it }.eachCount().filter { it.value > 1 }.keys.sorted()
        val invalidMembers = memberCodes.filterNot { isValidMemberId(it) }.distinct().sorted()

        val normalizedHistory = history.map { h ->
            if (h.type == IdRecordType.MEMBER) h.copy(allocatedId = normalizeMemberId(h.allocatedId)) else h
        }

        val yearMap = mutableMapOf<Int, MutableList<Pair<Int, String>>>()
        members.forEach { m ->
            val code = normalizeMemberId(m.memberCode)
            val yr = extractMemberYear(code)
            val serial = extractMemberSerial(code) ?: 0
            if (yr != null) {
                yearMap.getOrPut(yr) { mutableListOf() }.add(serial to code)
            }
        }
        // Also ensure years appearing in history are represented
        normalizedHistory.filter { it.type == IdRecordType.MEMBER && it.year != null }.forEach { h ->
            val yr = h.year!!
            if (yr !in yearMap) {
                yearMap[yr] = mutableListOf()
            }
        }

        val yearWiseRecords = yearMap.entries
            .sortedByDescending { it.key }
            .map { (yr, list) ->
                val maxEntry = list.maxByOrNull { it.first }
                val histLast = normalizedHistory.firstOrNull { it.type == IdRecordType.MEMBER && it.year == yr }?.allocatedId.orEmpty()
                val histSerial = extractMemberSerial(histLast) ?: 0
                val lastSerial = maxOf(maxEntry?.first ?: 0, histSerial)
                val lastId = when {
                    maxEntry != null && maxEntry.first >= histSerial -> maxEntry.second
                    histLast.isNotBlank() -> histLast
                    else -> maxEntry?.second.orEmpty()
                }
                YearWiseIdRecord(
                    year = yr,
                    memberCount = list.size,
                    lastSerial = lastSerial,
                    lastGeneratedMemberId = lastId
                )
            }

        val currentYearMembers = yearMap[year]?.size ?: 0

        val lastFamilyId = familyCodes
            .filter { isValidFamilyId(it) }
            .maxByOrNull { extractFamilySerial(it) ?: 0 }
            ?: history.firstOrNull { it.type == IdRecordType.FAMILY }?.allocatedId.orEmpty()

        val lastMemberId = memberCodes
            .filter { extractMemberYear(it) != null }
            .maxWithOrNull(
                compareBy<String>(
                    { extractMemberYear(it) ?: 0 },
                    { extractMemberSerial(it) ?: 0 }
                )
            )
            ?: normalizedHistory.firstOrNull { it.type == IdRecordType.MEMBER }?.allocatedId.orEmpty()

        return BaglaIdValidationReport(
            totalFamiliesRegistered = families.size,
            totalMembersRegistered = members.size,
            currentYear = year,
            currentYearMembersRegistered = currentYearMembers,
            lastGeneratedFamilyId = lastFamilyId,
            lastGeneratedMemberId = lastMemberId,
            duplicateFamilyIds = duplicateFamilies,
            duplicateMemberIds = duplicateMembers,
            invalidFamilyIds = invalidFamilies,
            invalidMemberIds = invalidMembers,
            history = normalizedHistory.sortedByDescending { it.createdAtMillis },
            yearWiseRecords = yearWiseRecords
        )
    }
}

/**
 * Thread-safe, atomic, idempotent ID allocation registry mirroring the server-side
 * Firestore transactions (`id_counters`, `id_registry_families`, `id_registry_members`,
 * `id_registry_member_serials`, `id_idempotency_keys`, `id_generation_history`).
 *
 * Used both as:
 * - Deterministic local/offline authoritative registry (synchronized lock, zero duplicates,
 *   permanent deleted-ID & serial reservation), and
 * - Test harness for all 12 Final Family/Member ID specification test cases including concurrency.
 */
class BaglaIdRegistryEngine {

    private val lock = Any()

    private var globalFamilyCounter: Int = 0
    private val yearlyMemberCounters = mutableMapOf<Int, Int>()
    private val resetMemberYearEpochs = mutableMapOf<Int, Int>()

    private val familyRegistry = LinkedHashMap<String, FamilyIdRegistryEntry>()
    private val memberRegistry = LinkedHashMap<String, MemberIdRegistryEntry>()
    private val reservedMemberYearSerials = mutableSetOf<String>()

    private val familyIdByDocId = mutableMapOf<String, String>()
    private val memberIdByDocId = mutableMapOf<String, String>()

    private val idempotencyCache = mutableMapOf<String, String>()
    private val historyLog = mutableListOf<IdGenerationHistoryEntry>()

    private fun serialKey(year: Int, serial: Int, resetEpoch: Int = 0): String =
        if (resetEpoch > 0) {
            String.format(Locale.US, "%04d_r%d_%04d", year, resetEpoch, serial)
        } else {
            String.format(Locale.US, "%04d_%04d", year, serial)
        }

    /**
     * Resets the yearly Member ID counter back to `0` so the very next newly registered member
     * starts cleanly from `0001` (`BPM-YY-ABC-0001`), while preserving all currently active
     * member IDs in the registry so zero duplicate IDs can ever be generated.
     */
    fun resetMemberCounter(
        year: Int = BaglaIdSystem.currentYear(),
        newEpoch: Int? = null
    ): Int = synchronized(lock) {
        val currentEpoch = resetMemberYearEpochs[year] ?: 0
        val nextEpoch = (newEpoch?.coerceAtLeast(1) ?: (currentEpoch + 1)).coerceAtLeast(1)
        resetMemberYearEpochs[year] = nextEpoch
        yearlyMemberCounters[year] = 0

        val yearPrefix = String.format(Locale.US, "%04d_", year)
        reservedMemberYearSerials.removeAll { it.startsWith(yearPrefix) }

        val deletedCodesForYear = memberRegistry.entries
            .filter { it.value.year == year && it.value.status == IdRegistryStatus.DELETED }
            .map { it.key }
        deletedCodesForYear.forEach { memberRegistry.remove(it) }

        val staleIdemKeys = idempotencyCache.keys.filter { it.startsWith("mem_") }
        staleIdemKeys.forEach { idempotencyCache.remove(it) }

        nextEpoch
    }

    /**
     * Synchronizes local counter and reset epoch state with the authoritative Firestore counter doc.
     */
    fun syncRemoteMemberCounter(
        year: Int = BaglaIdSystem.currentYear(),
        lastSerial: Int,
        resetEpoch: Int
    ) = synchronized(lock) {
        val safeSerial = lastSerial.coerceAtLeast(0)
        val safeEpoch = resetEpoch.coerceAtLeast(0)
        val localEpoch = resetMemberYearEpochs[year] ?: 0
        when {
            safeEpoch > localEpoch -> {
                resetMemberCounter(year = year, newEpoch = safeEpoch)
                yearlyMemberCounters[year] = safeSerial
            }
            safeEpoch == localEpoch -> {
                val cur = yearlyMemberCounters[year] ?: 0
                if (safeEpoch > 0) {
                    if (safeSerial > cur || cur == 0) {
                        yearlyMemberCounters[year] = safeSerial
                    }
                } else if (safeSerial > cur) {
                    yearlyMemberCounters[year] = safeSerial
                }
            }
        }
    }

    fun getMemberResetEpoch(year: Int = BaglaIdSystem.currentYear()): Int = synchronized(lock) {
        resetMemberYearEpochs[year] ?: 0
    }

    /**
     * Seeds existing families and members into the registry WITHOUT modifying or overwriting
     * any existing Family ID (`BF-0001`) or Member ID (`BPM-YY-ABC-NNNN`, legacy `BF-YYYY-XX-NNNN`,
     * or legacy `B-DDMM-XX-NNN`).
     *
     * When a year's Member ID counter has been explicitly reset by an Admin (`resetEpoch > 0`),
     * active existing member codes remain registered to prevent collisions, while `yearlyMemberCounters`
     * is NOT bumped back up to pre-reset higher serials so fresh numbering starts cleanly at `0001`.
     */
    fun seedFromExisting(
        families: List<FamilyProfile>,
        members: List<FamilyMember>
    ) = synchronized(lock) {
        families.forEach { fp ->
            val code = fp.familyCode.trim()
            if (BaglaIdSystem.isValidFamilyId(code)) {
                val serial = BaglaIdSystem.extractFamilySerial(code) ?: 0
                if (serial > globalFamilyCounter) globalFamilyCounter = serial
                if (code !in familyRegistry) {
                    familyRegistry[code] = FamilyIdRegistryEntry(
                        familyIdCode = code,
                        familyDocId = fp.id,
                        familyName = fp.familyName.ifBlank { fp.gujaratiFamilyName },
                        serial = serial,
                        status = IdRegistryStatus.ACTIVE
                    )
                }
                if (fp.id.isNotBlank()) familyIdByDocId[fp.id] = code
            }
        }
        members.forEach { m ->
            val code = BaglaIdSystem.normalizeMemberId(m.memberCode)
            if (BaglaIdSystem.isValidMemberId(code)) {
                val yr = BaglaIdSystem.extractMemberYear(code)
                val serial = BaglaIdSystem.extractMemberSerial(code) ?: 0
                if (yr != null) {
                    val isResetYear = (resetMemberYearEpochs[yr] ?: 0) > 0
                    if (!isResetYear) {
                        val currentMax = yearlyMemberCounters[yr] ?: 0
                        if (serial > currentMax) yearlyMemberCounters[yr] = serial
                        if (serial > 0) reservedMemberYearSerials.add(serialKey(yr, serial, 0))
                    }
                }
                if (code !in memberRegistry) {
                    memberRegistry[code] = MemberIdRegistryEntry(
                        memberIdCode = code,
                        memberDocId = m.id,
                        familyIdCode = m.familyCode,
                        year = yr ?: 0,
                        initials = BaglaIdSystem.extractMemberInitials(code),
                        serial = serial,
                        status = IdRegistryStatus.ACTIVE
                    )
                }
                if (m.id.isNotBlank()) memberIdByDocId[m.id] = code
            }
        }
    }

    /**
     * Atomically allocates the next permanent global Family ID (`BF-0001`, `BF-0002`, ...).
     * - Never resets across years.
     * - Never overwrites an already-assigned Family ID.
     * - Never reuses a deleted/inactive Family ID.
     * - Duplicate requests with the same `requestId` return the exact same Family ID (idempotent).
     */
    fun allocateFamilyId(
        familyDocId: String,
        familyName: String,
        existingFamilyCode: String = "",
        requestId: String = "fam_${UUID.randomUUID()}",
        actorUid: String = "",
        actorName: String = ""
    ): String = synchronized(lock) {
        val cleanReqId = requestId.trim()
        if (cleanReqId.isNotEmpty()) {
            idempotencyCache[cleanReqId]?.let { return it }
        }

        // Preserve existing permanent Family ID — NEVER overwrite
        if (BaglaIdSystem.isValidFamilyId(existingFamilyCode)) {
            val existing = existingFamilyCode.trim()
            val serial = BaglaIdSystem.extractFamilySerial(existing) ?: 0
            if (serial > globalFamilyCounter) globalFamilyCounter = serial
            if (existing !in familyRegistry) {
                familyRegistry[existing] = FamilyIdRegistryEntry(
                    familyIdCode = existing,
                    familyDocId = familyDocId,
                    familyName = familyName,
                    serial = serial,
                    status = IdRegistryStatus.ACTIVE,
                    createdBy = actorUid,
                    requestId = cleanReqId
                )
            }
            if (familyDocId.isNotBlank()) familyIdByDocId[familyDocId] = existing
            if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = existing
            return existing
        }

        if (familyDocId.isNotBlank()) {
            familyIdByDocId[familyDocId]?.let { existing ->
                if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = existing
                return existing
            }
        }

        var nextSerial = globalFamilyCounter + 1
        var candidate = BaglaIdSystem.formatFamilyId(nextSerial)
        while (candidate in familyRegistry) {
            nextSerial += 1
            candidate = BaglaIdSystem.formatFamilyId(nextSerial)
        }
        globalFamilyCounter = nextSerial

        val now = System.currentTimeMillis()
        familyRegistry[candidate] = FamilyIdRegistryEntry(
            familyIdCode = candidate,
            familyDocId = familyDocId,
            familyName = familyName,
            serial = nextSerial,
            status = IdRegistryStatus.ACTIVE,
            createdBy = actorUid,
            createdAtMillis = now,
            requestId = cleanReqId
        )
        if (familyDocId.isNotBlank()) familyIdByDocId[familyDocId] = candidate
        if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = candidate
        historyLog.add(
            IdGenerationHistoryEntry(
                id = "hist_${UUID.randomUUID().toString().take(8)}",
                type = IdRecordType.FAMILY,
                allocatedId = candidate,
                targetDocId = familyDocId,
                displayName = familyName.ifBlank { candidate },
                year = null,
                actorUid = actorUid,
                actorName = actorName,
                createdAtMillis = now
            )
        )
        candidate
    }

    /**
     * Atomically allocates the next permanent per-year global Member ID (`BPM-YY-ABC-0001`).
     * - Resets serial to `0001` automatically every Jan 1 IST for each new `registrationYear`.
     * - Uses a single global counter per year (NOT per 3-letter code).
     * - Preserves any already-assigned permanent Member ID (`BPM-...`, legacy `BF-...`, or legacy `B-...`).
     * - Never reuses deleted/inactive Member IDs or serial numbers.
     * - Idempotent on `requestId`.
     * - When `enforceAdminConfirmation = true`, refuses to auto-generate if father name/surname is missing
     *   or spelling is uncertain without an explicitly confirmed 3-letter `confirmedInitials`.
     */
    fun allocateMemberId(
        member: FamilyMember,
        allMembers: List<FamilyMember>,
        registrationYear: Int = BaglaIdSystem.currentYear(),
        confirmedInitials: String? = null,
        requestId: String = "mem_${UUID.randomUUID()}",
        actorUid: String = "",
        actorName: String = "",
        enforceAdminConfirmation: Boolean = false
    ): String = synchronized(lock) {
        val cleanReqId = requestId.trim()
        if (cleanReqId.isNotEmpty()) {
            idempotencyCache[cleanReqId]?.let { return it }
        }

        // Preserve any already-assigned permanent Member ID (never changes on rename, death, transfer!)
        if (BaglaIdSystem.isValidMemberId(member.memberCode)) {
            val preserved = BaglaIdSystem.normalizeMemberId(member.memberCode)
            if (member.id.isNotBlank()) memberIdByDocId[member.id] = preserved
            if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = preserved
            return preserved
        }
        if (member.id.isNotBlank()) {
            memberIdByDocId[member.id]?.let { existing ->
                val normalizedExisting = BaglaIdSystem.normalizeMemberId(existing)
                if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = normalizedExisting
                return normalizedExisting
            }
            allMembers.firstOrNull { it.id == member.id && BaglaIdSystem.isValidMemberId(it.memberCode) }
                ?.memberCode?.let { rawExisting ->
                    val existing = BaglaIdSystem.normalizeMemberId(rawExisting)
                    memberIdByDocId[member.id] = existing
                    if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = existing
                    return existing
                }
        }

        val cleanConfirmed = confirmedInitials?.trim()?.uppercase(Locale.US)
            ?.takeIf { BaglaIdSystem.INITIALS_REGEX.matches(it) }
        val resolution = BaglaIdSystem.resolveMemberAndFatherInitials(member, allMembers)
        if (enforceAdminConfirmation && resolution.requiresAdminConfirmation && cleanConfirmed == null) {
            throw IllegalStateException(
                resolution.reasonEn.ifBlank {
                    "Admin confirmation of the 3-letter Member+Father+Surname code (ABC) is required."
                }
            )
        }
        val resolvedInitials = cleanConfirmed ?: resolution.suggestedInitials

        val epoch = resetMemberYearEpochs[registrationYear] ?: 0
        val activeMemberCodes = allMembers
            .map { BaglaIdSystem.normalizeMemberId(it.memberCode).uppercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .toSet()

        var nextSerial = (yearlyMemberCounters[registrationYear] ?: 0) + 1
        var candidate = BaglaIdSystem.formatMemberId(registrationYear, resolvedInitials, nextSerial)
        var sKey = serialKey(registrationYear, nextSerial, epoch)
        while (
            candidate.uppercase(Locale.US) in activeMemberCodes ||
            (epoch == 0 && candidate in memberRegistry) ||
            (epoch > 0 && memberRegistry[candidate]?.status == IdRegistryStatus.ACTIVE) ||
            sKey in reservedMemberYearSerials
        ) {
            nextSerial += 1
            candidate = BaglaIdSystem.formatMemberId(registrationYear, resolvedInitials, nextSerial)
            sKey = serialKey(registrationYear, nextSerial, epoch)
        }
        yearlyMemberCounters[registrationYear] = nextSerial
        reservedMemberYearSerials.add(sKey)

        val now = System.currentTimeMillis()
        memberRegistry[candidate] = MemberIdRegistryEntry(
            memberIdCode = candidate,
            memberDocId = member.id,
            familyIdCode = member.familyCode,
            year = registrationYear,
            initials = resolvedInitials,
            serial = nextSerial,
            status = IdRegistryStatus.ACTIVE,
            createdBy = actorUid,
            createdAtMillis = now,
            requestId = cleanReqId
        )
        if (member.id.isNotBlank()) memberIdByDocId[member.id] = candidate
        if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = candidate
        historyLog.add(
            IdGenerationHistoryEntry(
                id = "hist_${UUID.randomUUID().toString().take(8)}",
                type = IdRecordType.MEMBER,
                allocatedId = candidate,
                targetDocId = member.id,
                displayName = member.gujaratiName.ifBlank { member.fullName }.ifBlank { candidate },
                year = registrationYear,
                actorUid = actorUid,
                actorName = actorName,
                createdAtMillis = now
            )
        )
        candidate
    }

    /**
     * Marks a Family ID as DELETED while keeping it permanently reserved in the registry
     * so it can NEVER be reused.
     */
    fun markFamilyDeleted(familyIdCode: String) = synchronized(lock) {
        val code = familyIdCode.trim()
        val entry = familyRegistry[code]
        if (entry != null) {
            familyRegistry[code] = entry.copy(status = IdRegistryStatus.DELETED)
        } else if (BaglaIdSystem.isValidFamilyId(code)) {
            val serial = BaglaIdSystem.extractFamilySerial(code) ?: 0
            if (serial > globalFamilyCounter) globalFamilyCounter = serial
            familyRegistry[code] = FamilyIdRegistryEntry(
                familyIdCode = code,
                familyDocId = "",
                familyName = "",
                serial = serial,
                status = IdRegistryStatus.DELETED
            )
        }
    }

    /**
     * Marks a Member ID as DELETED while keeping it permanently reserved in the registry
     * so it can NEVER be reused.
     */
    fun markMemberDeleted(memberIdCode: String) = synchronized(lock) {
        val code = BaglaIdSystem.normalizeMemberId(memberIdCode)
        val entry = memberRegistry[code]
        if (entry != null) {
            memberRegistry[code] = entry.copy(status = IdRegistryStatus.DELETED)
            if (entry.year > 0 && entry.serial > 0) {
                reservedMemberYearSerials.add(serialKey(entry.year, entry.serial))
            }
        } else if (BaglaIdSystem.isValidMemberId(code)) {
            val yr = BaglaIdSystem.extractMemberYear(code)
            val serial = BaglaIdSystem.extractMemberSerial(code) ?: 0
            if (yr != null) {
                val cur = yearlyMemberCounters[yr] ?: 0
                if (serial > cur) yearlyMemberCounters[yr] = serial
                if (serial > 0) reservedMemberYearSerials.add(serialKey(yr, serial))
            }
            memberRegistry[code] = MemberIdRegistryEntry(
                memberIdCode = code,
                memberDocId = "",
                familyIdCode = "",
                year = yr ?: 0,
                initials = BaglaIdSystem.extractMemberInitials(code),
                serial = serial,
                status = IdRegistryStatus.DELETED
            )
        }
    }

    /**
     * Updates a member's profile (rename, father/surname change, death date, family transfer, etc.)
     * while guaranteeing their permanent Member ID NEVER changes.
     */
    fun preserveMemberIdOnUpdate(
        existingMember: FamilyMember,
        updatedMember: FamilyMember
    ): FamilyMember = synchronized(lock) {
        val permanentId = when {
            BaglaIdSystem.isValidMemberId(existingMember.memberCode) -> BaglaIdSystem.normalizeMemberId(existingMember.memberCode)
            existingMember.id.isNotBlank() && memberIdByDocId.containsKey(existingMember.id) ->
                BaglaIdSystem.normalizeMemberId(memberIdByDocId.getValue(existingMember.id))
            else -> BaglaIdSystem.normalizeMemberId(updatedMember.memberCode)
        }
        updatedMember.copy(memberCode = permanentId)
    }

    fun getHistory(): List<IdGenerationHistoryEntry> = synchronized(lock) {
        historyLog.sortedByDescending { it.createdAtMillis }
    }

    fun getGlobalFamilyCounter(): Int = synchronized(lock) { globalFamilyCounter }

    fun getYearlyMemberCounter(year: Int): Int = synchronized(lock) { yearlyMemberCounters[year] ?: 0 }

    fun isFamilyIdAllocated(code: String): Boolean = synchronized(lock) { code.trim() in familyRegistry }

    fun isMemberIdAllocated(code: String): Boolean = synchronized(lock) { code.trim() in memberRegistry }

    /**
     * Records a Family ID allocated via Firestore atomic transaction so local counters,
     * reservations, and Admin history stay immediately synchronized.
     */
    fun recordExternalFamilyAllocation(
        familyIdCode: String,
        familyDocId: String,
        familyName: String,
        actorUid: String = "",
        actorName: String = ""
    ) = synchronized(lock) {
        val code = familyIdCode.trim()
        if (!BaglaIdSystem.isValidFamilyId(code)) return@synchronized
        val serial = BaglaIdSystem.extractFamilySerial(code) ?: 0
        if (serial > globalFamilyCounter) globalFamilyCounter = serial
        val isNew = code !in familyRegistry
        val now = System.currentTimeMillis()
        familyRegistry[code] = FamilyIdRegistryEntry(
            familyIdCode = code,
            familyDocId = familyDocId,
            familyName = familyName,
            serial = serial,
            status = IdRegistryStatus.ACTIVE,
            createdBy = actorUid,
            createdAtMillis = now
        )
        if (familyDocId.isNotBlank()) familyIdByDocId[familyDocId] = code
        if (isNew) {
            historyLog.add(
                IdGenerationHistoryEntry(
                    id = "hist_${UUID.randomUUID().toString().take(8)}",
                    type = IdRecordType.FAMILY,
                    allocatedId = code,
                    targetDocId = familyDocId,
                    displayName = familyName.ifBlank { code },
                    year = null,
                    actorUid = actorUid,
                    actorName = actorName,
                    createdAtMillis = now
                )
            )
        }
    }

    /**
     * Records a Member ID allocated via Firestore atomic transaction so local counters,
     * reservations, and Admin history stay immediately synchronized.
     */
    fun recordExternalMemberAllocation(
        memberIdCode: String,
        memberDocId: String,
        familyIdCode: String,
        displayName: String,
        actorUid: String = "",
        actorName: String = ""
    ) = synchronized(lock) {
        val code = BaglaIdSystem.normalizeMemberId(memberIdCode)
        if (!BaglaIdSystem.isValidMemberId(code)) return@synchronized
        val yr = BaglaIdSystem.extractMemberYear(code)
        val serial = BaglaIdSystem.extractMemberSerial(code) ?: 0
        if (yr != null) {
            val epoch = resetMemberYearEpochs[yr] ?: 0
            val cur = yearlyMemberCounters[yr] ?: 0
            if (serial > cur) yearlyMemberCounters[yr] = serial
            if (serial > 0) reservedMemberYearSerials.add(serialKey(yr, serial, epoch))
        }
        val isNew = code !in memberRegistry
        val now = System.currentTimeMillis()
        memberRegistry[code] = MemberIdRegistryEntry(
            memberIdCode = code,
            memberDocId = memberDocId,
            familyIdCode = familyIdCode,
            year = yr ?: 0,
            initials = BaglaIdSystem.extractMemberInitials(code),
            serial = serial,
            status = IdRegistryStatus.ACTIVE,
            createdBy = actorUid,
            createdAtMillis = now
        )
        if (memberDocId.isNotBlank()) memberIdByDocId[memberDocId] = code
        if (isNew) {
            historyLog.add(
                IdGenerationHistoryEntry(
                    id = "hist_${UUID.randomUUID().toString().take(8)}",
                    type = IdRecordType.MEMBER,
                    allocatedId = code,
                    targetDocId = memberDocId,
                    displayName = displayName.ifBlank { code },
                    year = yr,
                    actorUid = actorUid,
                    actorName = actorName,
                    createdAtMillis = now
                )
            )
        }
    }

    /**
     * Serializes monotonic counters, permanently deleted/reserved IDs, and recent generation history
     * into JSON so local storage never reuses deleted IDs even across app restarts.
     */
    fun exportStateJson(): String = synchronized(lock) {
        val root = org.json.JSONObject()
        root.put("globalFamilyCounter", globalFamilyCounter)

        val yearlyObj = org.json.JSONObject()
        yearlyMemberCounters.forEach { (yr, count) -> yearlyObj.put(yr.toString(), count) }
        root.put("yearlyMemberCounters", yearlyObj)

        val resetEpochsObj = org.json.JSONObject()
        resetMemberYearEpochs.forEach { (yr, ep) -> resetEpochsObj.put(yr.toString(), ep) }
        root.put("resetMemberYearEpochs", resetEpochsObj)

        val deletedFamiliesArr = org.json.JSONArray()
        familyRegistry.values
            .filter { it.status == IdRegistryStatus.DELETED }
            .forEach { deletedFamiliesArr.put(it.familyIdCode) }
        root.put("deletedFamilyIds", deletedFamiliesArr)

        val deletedMembersArr = org.json.JSONArray()
        memberRegistry.values
            .filter { it.status == IdRegistryStatus.DELETED }
            .forEach { deletedMembersArr.put(it.memberIdCode) }
        root.put("deletedMemberIds", deletedMembersArr)

        val histArr = org.json.JSONArray()
        historyLog.sortedByDescending { it.createdAtMillis }.take(150).forEach { h ->
            histArr.put(
                org.json.JSONObject().apply {
                    put("id", h.id)
                    put("type", h.type.name)
                    put("allocatedId", h.allocatedId)
                    put("targetDocId", h.targetDocId)
                    put("displayName", h.displayName)
                    if (h.year != null) put("year", h.year)
                    put("actorUid", h.actorUid)
                    put("actorName", h.actorName)
                    put("createdAtMillis", h.createdAtMillis)
                }
            )
        }
        root.put("history", histArr)
        root.toString()
    }

    /**
     * Restores persisted counters, reset epochs, deleted-ID reservations, and generation history from JSON.
     */
    fun importStateJson(raw: String?) = synchronized(lock) {
        if (raw.isNullOrBlank()) return@synchronized
        runCatching {
            val root = org.json.JSONObject(raw)
            val savedFamCounter = root.optInt("globalFamilyCounter", 0)
            if (savedFamCounter > globalFamilyCounter) globalFamilyCounter = savedFamCounter

            val resetEpochsObj = root.optJSONObject("resetMemberYearEpochs")
            if (resetEpochsObj != null) {
                val rKeys = resetEpochsObj.keys()
                while (rKeys.hasNext()) {
                    val key = rKeys.next()
                    val yr = key.toIntOrNull() ?: continue
                    val ep = resetEpochsObj.optInt(key, 0)
                    if (ep > (resetMemberYearEpochs[yr] ?: 0)) {
                        resetMemberYearEpochs[yr] = ep
                    }
                }
            }

            val yearlyObj = root.optJSONObject("yearlyMemberCounters")
            if (yearlyObj != null) {
                val keys = yearlyObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val yr = key.toIntOrNull() ?: continue
                    val count = yearlyObj.optInt(key, 0).coerceAtLeast(0)
                    val cur = yearlyMemberCounters[yr] ?: 0
                    val isResetYear = (resetMemberYearEpochs[yr] ?: 0) > 0
                    if (isResetYear) {
                        yearlyMemberCounters[yr] = count
                    } else if (count > cur) {
                        yearlyMemberCounters[yr] = count
                    }
                }
            }

            val deletedFam = root.optJSONArray("deletedFamilyIds")
            if (deletedFam != null) {
                for (i in 0 until deletedFam.length()) {
                    markFamilyDeleted(deletedFam.optString(i))
                }
            }

            val deletedMem = root.optJSONArray("deletedMemberIds")
            if (deletedMem != null) {
                for (i in 0 until deletedMem.length()) {
                    markMemberDeleted(deletedMem.optString(i))
                }
            }

            val histArr = root.optJSONArray("history")
            if (histArr != null) {
                val existingIds = historyLog.map { it.id }.toMutableSet()
                for (i in 0 until histArr.length()) {
                    val obj = histArr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { continue }
                    if (id in existingIds) continue
                    existingIds.add(id)
                    val type = runCatching { IdRecordType.valueOf(obj.optString("type", "MEMBER")) }
                        .getOrDefault(IdRecordType.MEMBER)
                    val rawAllocatedId = obj.optString("allocatedId")
                    val cleanAllocatedId = if (type == IdRecordType.MEMBER) {
                        BaglaIdSystem.normalizeMemberId(rawAllocatedId)
                    } else {
                        rawAllocatedId
                    }
                    historyLog.add(
                        IdGenerationHistoryEntry(
                            id = id,
                            type = type,
                            allocatedId = cleanAllocatedId,
                            targetDocId = obj.optString("targetDocId"),
                            displayName = obj.optString("displayName"),
                            year = if (obj.has("year")) obj.optInt("year") else null,
                            actorUid = obj.optString("actorUid"),
                            actorName = obj.optString("actorName"),
                            createdAtMillis = obj.optLong("createdAtMillis", 0L)
                        )
                    )
                }
            }
        }
    }
}

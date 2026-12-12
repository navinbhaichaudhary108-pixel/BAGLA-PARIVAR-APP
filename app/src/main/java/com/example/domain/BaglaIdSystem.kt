package com.example.domain

import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Resolution details for Gujarati/English Member + Father first-name initials.
 * Flags missing father's name or ambiguous Gujarati transliteration so Admin can
 * review & confirm the 2-letter initials before permanent Member ID allocation.
 */
data class InitialsResolution(
    val memberInitial: Char,
    val fatherInitial: Char?,
    val suggestedInitials: String,
    val isFatherNameMissing: Boolean,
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
    val history: List<IdGenerationHistoryEntry>
) {
    val isHealthy: Boolean
        get() = duplicateFamilyIds.isEmpty() &&
            duplicateMemberIds.isEmpty() &&
            invalidFamilyIds.isEmpty() &&
            invalidMemberIds.isEmpty()
}

/**
 * BAGLA PARIVAR – Authoritative Family ID (`BF-0001`) & Member ID (`BF-YYYY-NK-0001`) Rules Engine.
 *
 * Strictly enforces:
 * 1. Family ID format `BF-0001` with a single global monotonic counter (NEVER resets on new year).
 * 2. Member ID format `BF-YYYY-NK-0001` with a single per-year global counter resetting to `0001`
 *    each January 1 (NOT per initials).
 * 3. Gujarati-to-English first-name + father's first-name initials ONLY (never surname), with
 *    missing-father and spelling-uncertainty flags requiring Admin confirmation.
 * 4. Permanent IDs: never altered on rename, father rename, surname/village change, death, or
 *    family transfer; never reused after deletion/inactivation; never overwrites existing valid IDs
 *    (including legacy `B-DDMM-XX-NNN` records).
 * 5. Thread-safe atomic allocation with idempotency keys to guarantee zero duplicate IDs under
 *    concurrent Admin registrations.
 */
object BaglaIdSystem {

    val FAMILY_ID_REGEX = Regex("^BF-\\d{4,}$")
    val NEW_MEMBER_ID_REGEX = Regex("^BF-\\d{4}-[A-Z]{2}-\\d{4,}$")
    val LEGACY_MEMBER_ID_REGEX = Regex("^B-\\d{4}-[A-Z]{2}-\\d{3,}$")
    val INITIALS_REGEX = Regex("^[A-Z]{2}$")

    private val HONORIFIC_PREFIXES = setOf(
        "સ્વ.", "સ્વ", "late", "late.", "shri", "shree", "શ્રી", "શ્રીમતી",
        "mr", "mr.", "mrs", "mrs.", "ms", "ms.", "dr", "dr.", "smt", "smt.",
        "કુમાર", "કુ.", "કુ"
    )

    // Gujarati starting character -> standard primary English initial
    private val GUJARATI_INITIAL_MAP: Map<Char, Char> = mapOf(
        'અ' to 'A', 'આ' to 'A', 'ઇ' to 'I', 'ઈ' to 'I', 'ઉ' to 'U', 'ઊ' to 'U',
        'ઋ' to 'R', 'એ' to 'E', 'ઐ' to 'A', 'ઓ' to 'O', 'ઔ' to 'A', 'ઍ' to 'E', 'ઑ' to 'O',
        'ક' to 'K', 'ખ' to 'K', 'ગ' to 'G', 'ઘ' to 'G', 'ઙ' to 'N',
        'ચ' to 'C', 'છ' to 'C', 'જ' to 'J', 'ઝ' to 'J', 'ઞ' to 'N',
        'ટ' to 'T', 'ઠ' to 'T', 'ડ' to 'D', 'ઢ' to 'D', 'ણ' to 'N',
        'ત' to 'T', 'થ' to 'T', 'દ' to 'D', 'ધ' to 'D', 'ન' to 'N',
        'પ' to 'P', 'ફ' to 'F', 'બ' to 'B', 'ભ' to 'B', 'મ' to 'M',
        'ય' to 'Y', 'ર' to 'R', 'લ' to 'L', 'ળ' to 'L', 'વ' to 'V',
        'શ' to 'S', 'ષ' to 'S', 'સ' to 'S', 'હ' to 'H'
    )

    // Gujarati leading letters whose English first letter commonly varies across families
    // (e.g., ફ -> F/P, વ -> V/W, જ -> J/Z, ઐ/ઔ -> A/E/O, ઋ -> R/H, ઝ -> Z/J)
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

    fun currentYear(calendar: Calendar = Calendar.getInstance()): Int = calendar.get(Calendar.YEAR)

    fun isValidFamilyId(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() && FAMILY_ID_REGEX.matches(cleaned)
    }

    fun isNewMemberId(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() && NEW_MEMBER_ID_REGEX.matches(cleaned)
    }

    fun isLegacyMemberId(code: String?): Boolean {
        val cleaned = code?.trim().orEmpty()
        return cleaned.isNotEmpty() && LEGACY_MEMBER_ID_REGEX.matches(cleaned)
    }

    fun isValidMemberId(code: String?): Boolean = isNewMemberId(code) || isLegacyMemberId(code)

    fun formatFamilyId(serial: Int): String {
        val safe = serial.coerceAtLeast(1)
        return String.format(Locale.US, "BF-%04d", safe)
    }

    fun formatMemberId(year: Int, initials: String, serial: Int): String {
        val safeYear = year.coerceIn(1900, 9999)
        val cleanInitials = initials.trim().uppercase(Locale.US)
        require(INITIALS_REGEX.matches(cleanInitials)) {
            "Member initials must be exactly 2 uppercase English letters (A-Z)"
        }
        val safeSerial = serial.coerceAtLeast(1)
        return String.format(Locale.US, "BF-%04d-%s-%04d", safeYear, cleanInitials, safeSerial)
    }

    fun extractFamilySerial(code: String?): Int? {
        if (!isValidFamilyId(code)) return null
        return code!!.trim().substringAfter("BF-").toIntOrNull()
    }

    fun extractMemberYear(code: String?): Int? {
        if (!isNewMemberId(code)) return null
        val parts = code!!.trim().split('-')
        return parts.getOrNull(1)?.toIntOrNull()
    }

    fun extractMemberSerial(code: String?): Int? {
        if (!isValidMemberId(code)) return null
        return code!!.trim().substringAfterLast('-').toIntOrNull()
    }

    /**
     * Extracts ONLY the first name token from a full name (skipping honorifics like સ્વ., શ્રી, Late, Dr.).
     * Never uses middle name or surname.
     */
    fun extractFirstNameToken(rawName: String?): String {
        val raw = rawName?.trim().orEmpty()
        if (raw.isBlank()) return ""
        val tokens = raw
            .replace("સ્વ.", " ")
            .replace("Late.", " ", ignoreCase = true)
            .split(Regex("[\\s,]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        return tokens.firstOrNull { token ->
            token.lowercase(Locale.US) !in HONORIFIC_PREFIXES
        } ?: tokens.firstOrNull().orEmpty()
    }

    /**
     * Extracts the single uppercase English initial from a first-name token, reporting whether
     * spelling may be ambiguous when derived purely from Gujarati script.
     */
    fun extractSingleFirstInitial(
        englishName: String?,
        gujaratiName: String?
    ): Pair<Char?, Boolean> {
        val engFirst = extractFirstNameToken(englishName)
        val engLetter = engFirst.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }
        if (engLetter != null) {
            return engLetter.uppercaseChar() to false
        }

        val guFirst = extractFirstNameToken(gujaratiName)
        if (guFirst.isBlank()) return null to false

        // Check special conjuncts ક્ષ -> K (uncertain K/X) and જ્ઞ -> G (uncertain G/J)
        if (guFirst.length >= 3 && guFirst[0] == 'ક' && guFirst[1] == '્' && guFirst[2] == 'ષ') {
            return 'K' to true
        }
        if (guFirst.length >= 3 && guFirst[0] == 'જ' && guFirst[1] == '્' && guFirst[2] == 'ઞ') {
            return 'G' to true
        }

        val firstGuChar = guFirst.firstOrNull { it in GUJARATI_INITIAL_MAP }
        if (firstGuChar != null) {
            val mapped = GUJARATI_INITIAL_MAP.getValue(firstGuChar)
            val uncertain = firstGuChar in AMBIGUOUS_GUJARATI_LEADING_CHARS
            return mapped to uncertain
        }

        val transliterated = GujaratiTransliterator.transliterateToEnglish(guFirst)
        val fallbackLetter = transliterated.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }?.uppercaseChar()
        return fallbackLetter to true
    }

    /**
     * Resolves Member + Father first-name English initials (`NK`, `RM`, `KN`, `HB`) using ONLY
     * the member's first name and father's first name (never surname).
     *
     * If father's name is missing OR Gujarati spelling is uncertain, sets `requiresAdminConfirmation = true`
     * so Admin is prompted to confirm/edit the 2-letter initials before assigning a permanent Member ID.
     */
    fun resolveMemberAndFatherInitials(
        memberEnglishName: String?,
        memberGujaratiName: String?,
        fatherEnglishName: String?,
        fatherGujaratiName: String?
    ): InitialsResolution {
        val (mInitialRaw, mUncertain) = extractSingleFirstInitial(memberEnglishName, memberGujaratiName)
        val (fInitialRaw, fUncertain) = extractSingleFirstInitial(fatherEnglishName, fatherGujaratiName)

        val memberMissing = mInitialRaw == null
        val fatherMissing = fInitialRaw == null
        val mChar = mInitialRaw ?: 'X'
        val fChar = fInitialRaw
        val suggested = if (fChar != null) "$mChar$fChar" else "${mChar}X"
        val uncertain = memberMissing || mUncertain || fUncertain
        val requiresConfirmation = fatherMissing || uncertain

        val (reasonGu, reasonEn) = when {
            fatherMissing && uncertain ->
                "પિતાનું નામ ઉપલબ્ધ નથી અને અંગ્રેજી અક્ષરની ખાતરી જરૂરી છે — કૃપા કરીને 2 અક્ષરના Initials ચકાસો." to
                    "Father's name is unavailable and English initial needs verification — please confirm 2-letter initials."
            fatherMissing ->
                "પિતાનું નામ ઉપલબ્ધ નથી — કાયમી Member ID બનાવતા પહેલા Admin દ્વારા Initials ની ખાતરી જરૂરી છે." to
                    "Father's name is unavailable — Admin must confirm the 2-letter initials before assigning a permanent Member ID."
            uncertain ->
                "ગુજરાતી નામના અંગ્રેજી Initials (${suggested}) ની ખાતરી કરો અથવા જરૂર મુજબ સુધારો." to
                    "Please verify or edit the suggested English initials ($suggested) before assigning a permanent Member ID."
            else -> "" to ""
        }

        return InitialsResolution(
            memberInitial = mChar,
            fatherInitial = fChar,
            suggestedInitials = suggested,
            isFatherNameMissing = fatherMissing,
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
     * Audits current families & members for duplicates, format validity, and Admin dashboard metrics.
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

        val memberCodes = members.mapNotNull { it.memberCode.trim().takeIf { c -> c.isNotEmpty() } }
        val duplicateMembers = memberCodes.groupingBy { it }.eachCount().filter { it.value > 1 }.keys.sorted()
        val invalidMembers = memberCodes.filterNot { isValidMemberId(it) }.distinct().sorted()

        val currentYearMembers = members.count { m ->
            extractMemberYear(m.memberCode) == year
        }

        val lastFamilyId = familyCodes
            .filter { isValidFamilyId(it) }
            .maxByOrNull { extractFamilySerial(it) ?: 0 }
            ?: history.firstOrNull { it.type == IdRecordType.FAMILY }?.allocatedId.orEmpty()

        val lastMemberId = memberCodes
            .filter { isNewMemberId(it) }
            .maxWithOrNull(
                compareBy<String>(
                    { extractMemberYear(it) ?: 0 },
                    { extractMemberSerial(it) ?: 0 }
                )
            )
            ?: history.firstOrNull { it.type == IdRecordType.MEMBER }?.allocatedId.orEmpty()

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
            history = history.sortedByDescending { it.createdAtMillis }
        )
    }
}

/**
 * Thread-safe, atomic, idempotent ID allocation registry mirroring the server-side
 * Firestore transactions (`id_counters`, `id_registry_families`, `id_registry_members`,
 * `id_idempotency_keys`, `id_generation_history`).
 *
 * Used both as:
 * - Deterministic local/offline authoritative registry (synchronized lock, zero duplicates,
 *   permanent deleted-ID reservation), and
 * - Test harness for all 12 Family/Member ID specification test cases including concurrency.
 */
class BaglaIdRegistryEngine {

    private val lock = Any()

    private var globalFamilyCounter: Int = 0
    private val yearlyMemberCounters = mutableMapOf<Int, Int>()

    private val familyRegistry = LinkedHashMap<String, FamilyIdRegistryEntry>()
    private val memberRegistry = LinkedHashMap<String, MemberIdRegistryEntry>()

    private val familyIdByDocId = mutableMapOf<String, String>()
    private val memberIdByDocId = mutableMapOf<String, String>()

    private val idempotencyCache = mutableMapOf<String, String>()
    private val historyLog = mutableListOf<IdGenerationHistoryEntry>()

    /**
     * Seeds existing families and members into the registry WITHOUT modifying or overwriting
     * any existing Family ID (`BF-0001`) or Member ID (`BF-YYYY-XX-NNNN` or legacy `B-DDMM-XX-NNN`),
     * advancing counters strictly above the highest existing serials.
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
            val code = m.memberCode.trim()
            if (BaglaIdSystem.isValidMemberId(code)) {
                val yr = BaglaIdSystem.extractMemberYear(code)
                val serial = BaglaIdSystem.extractMemberSerial(code) ?: 0
                if (yr != null) {
                    val currentMax = yearlyMemberCounters[yr] ?: 0
                    if (serial > currentMax) yearlyMemberCounters[yr] = serial
                }
                if (code !in memberRegistry) {
                    memberRegistry[code] = MemberIdRegistryEntry(
                        memberIdCode = code,
                        memberDocId = m.id,
                        familyIdCode = m.familyCode,
                        year = yr ?: 0,
                        initials = if (BaglaIdSystem.isNewMemberId(code)) code.split('-')[2] else "",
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
     * Atomically allocates the next permanent per-year global Member ID (`BF-YYYY-NK-0001`).
     * - Resets serial to `0001` automatically every Jan 1 for each new `registrationYear`.
     * - Uses a single global counter per year (NOT per initials).
     * - Preserves any already-assigned permanent Member ID (new `BF-...` or legacy `B-...`).
     * - Never reuses deleted/inactive Member IDs.
     * - Idempotent on `requestId`.
     */
    fun allocateMemberId(
        member: FamilyMember,
        allMembers: List<FamilyMember>,
        registrationYear: Int = BaglaIdSystem.currentYear(),
        confirmedInitials: String? = null,
        requestId: String = "mem_${UUID.randomUUID()}",
        actorUid: String = "",
        actorName: String = ""
    ): String = synchronized(lock) {
        val cleanReqId = requestId.trim()
        if (cleanReqId.isNotEmpty()) {
            idempotencyCache[cleanReqId]?.let { return it }
        }

        // Preserve any already-assigned permanent Member ID (never changes on rename, death, transfer!)
        if (BaglaIdSystem.isValidMemberId(member.memberCode)) {
            val preserved = member.memberCode.trim()
            if (member.id.isNotBlank()) memberIdByDocId[member.id] = preserved
            if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = preserved
            return preserved
        }
        if (member.id.isNotBlank()) {
            memberIdByDocId[member.id]?.let { existing ->
                if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = existing
                return existing
            }
            allMembers.firstOrNull { it.id == member.id && BaglaIdSystem.isValidMemberId(it.memberCode) }
                ?.memberCode?.trim()?.let { existing ->
                    memberIdByDocId[member.id] = existing
                    if (cleanReqId.isNotEmpty()) idempotencyCache[cleanReqId] = existing
                    return existing
                }
        }

        val resolvedInitials = confirmedInitials?.trim()?.uppercase(Locale.US)
            ?.takeIf { BaglaIdSystem.INITIALS_REGEX.matches(it) }
            ?: BaglaIdSystem.resolveMemberAndFatherInitials(member, allMembers).suggestedInitials

        var nextSerial = (yearlyMemberCounters[registrationYear] ?: 0) + 1
        var candidate = BaglaIdSystem.formatMemberId(registrationYear, resolvedInitials, nextSerial)
        while (candidate in memberRegistry) {
            nextSerial += 1
            candidate = BaglaIdSystem.formatMemberId(registrationYear, resolvedInitials, nextSerial)
        }
        yearlyMemberCounters[registrationYear] = nextSerial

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
        val code = memberIdCode.trim()
        val entry = memberRegistry[code]
        if (entry != null) {
            memberRegistry[code] = entry.copy(status = IdRegistryStatus.DELETED)
        } else if (BaglaIdSystem.isValidMemberId(code)) {
            val yr = BaglaIdSystem.extractMemberYear(code)
            val serial = BaglaIdSystem.extractMemberSerial(code) ?: 0
            if (yr != null) {
                val cur = yearlyMemberCounters[yr] ?: 0
                if (serial > cur) yearlyMemberCounters[yr] = serial
            }
            memberRegistry[code] = MemberIdRegistryEntry(
                memberIdCode = code,
                memberDocId = "",
                familyIdCode = "",
                year = yr ?: 0,
                initials = if (BaglaIdSystem.isNewMemberId(code)) code.split('-')[2] else "",
                serial = serial,
                status = IdRegistryStatus.DELETED
            )
        }
    }

    /**
     * Updates a member's profile (rename, death date, family transfer, etc.) while guaranteeing
     * their permanent Member ID NEVER changes.
     */
    fun preserveMemberIdOnUpdate(
        existingMember: FamilyMember,
        updatedMember: FamilyMember
    ): FamilyMember = synchronized(lock) {
        val permanentId = when {
            BaglaIdSystem.isValidMemberId(existingMember.memberCode) -> existingMember.memberCode.trim()
            existingMember.id.isNotBlank() && memberIdByDocId.containsKey(existingMember.id) ->
                memberIdByDocId.getValue(existingMember.id)
            else -> updatedMember.memberCode.trim()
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
     * Records a Family ID allocated authoritatively by a Cloud Function so local counters,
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
     * Records a Member ID allocated authoritatively by a Cloud Function so local counters,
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
        val code = memberIdCode.trim()
        if (!BaglaIdSystem.isValidMemberId(code)) return@synchronized
        val yr = BaglaIdSystem.extractMemberYear(code)
        val serial = BaglaIdSystem.extractMemberSerial(code) ?: 0
        if (yr != null) {
            val cur = yearlyMemberCounters[yr] ?: 0
            if (serial > cur) yearlyMemberCounters[yr] = serial
        }
        val isNew = code !in memberRegistry
        val now = System.currentTimeMillis()
        memberRegistry[code] = MemberIdRegistryEntry(
            memberIdCode = code,
            memberDocId = memberDocId,
            familyIdCode = familyIdCode,
            year = yr ?: 0,
            initials = if (BaglaIdSystem.isNewMemberId(code)) code.split('-')[2] else "",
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
     * Restores persisted counters, deleted-ID reservations, and generation history from JSON.
     */
    fun importStateJson(raw: String?) = synchronized(lock) {
        if (raw.isNullOrBlank()) return@synchronized
        runCatching {
            val root = org.json.JSONObject(raw)
            val savedFamCounter = root.optInt("globalFamilyCounter", 0)
            if (savedFamCounter > globalFamilyCounter) globalFamilyCounter = savedFamCounter

            val yearlyObj = root.optJSONObject("yearlyMemberCounters")
            if (yearlyObj != null) {
                val keys = yearlyObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val yr = key.toIntOrNull() ?: continue
                    val count = yearlyObj.optInt(key, 0)
                    val cur = yearlyMemberCounters[yr] ?: 0
                    if (count > cur) yearlyMemberCounters[yr] = count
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
                    historyLog.add(
                        IdGenerationHistoryEntry(
                            id = id,
                            type = type,
                            allocatedId = obj.optString("allocatedId"),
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


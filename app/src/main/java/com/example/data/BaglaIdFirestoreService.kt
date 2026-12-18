package com.example.data

import com.example.domain.BaglaIdSystem
import com.example.domain.IdGenerationHistoryEntry
import com.example.domain.IdRecordType
import com.example.domain.YearWiseIdRecord
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * 100% Firebase Spark (Free) Plan Direct Firestore Atomic ID Allocation Service for BAGLA PARIVAR.
 *
 * Replaces all paid Cloud Functions with direct client-side Firestore atomic transactions
 * (`db.runTransaction`) backed by monotonic, append-only Firestore Security Rules:
 * - `allocateFamilyIdAtomic`: Global monotonic `BF-0001` counter (never resets, never reuses deleted IDs).
 * - `allocateMemberIdAtomic`: IST (`Asia/Kolkata`) per-year global `BPM-YY-ABC-0001` counter
 *   (resets to `0001` every Jan 1 IST, 3-letter Member+Father+Surname initials, serial lock + idempotency).
 * - `markIdRecordDeletedDirect`: Marks deleted IDs permanently `DELETED` in the registry (never deleted or reused).
 * - `validateIdRegistryDirect`: Reads live counters, registries, year-wise records, and history directly from Firestore.
 */
class BaglaIdFirestoreService(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private companion object {
        const val DEFAULT_FAMILY_GROUP_ID = "bagla_parivar_global"
        val SAFE_DOC_ID_REGEX = Regex("[^A-Za-z0-9_\\-]")
    }

    private fun extractFamilyGroupId(scopePath: String): String {
        val raw = scopePath.substringAfter("families/", DEFAULT_FAMILY_GROUP_ID)
            .substringBefore("/")
            .trim()
        return sanitizeDocId(raw).ifBlank { DEFAULT_FAMILY_GROUP_ID }
    }

    private fun sanitizeDocId(raw: String): String =
        raw.trim().replace(SAFE_DOC_ID_REGEX, "_").take(100)

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Firebase Auth sign-in required.")

    /**
     * Atomically allocates a globally unique, monotonic `BF-0001` Family ID directly in Firestore
     * using `db.runTransaction` (Spark-plan compatible, zero Cloud Functions).
     */
    suspend fun allocateFamilyIdAtomic(
        requestId: String,
        familyDocId: String,
        familyName: String,
        existingFamilyCode: String = "",
        existingFamilies: List<FamilyProfile> = emptyList(),
        scopePath: String = "families/$DEFAULT_FAMILY_GROUP_ID"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = requireUid()
            // Preserve existing valid Family ID untouched
            if (BaglaIdSystem.isValidFamilyId(existingFamilyCode)) {
                return@runCatching existingFamilyCode.trim()
            }

            val familyGroupId = extractFamilyGroupId(scopePath)
            val safeFamilyDocId = sanitizeDocId(familyDocId)
            val safeRequestId = sanitizeDocId(requestId)
            val cleanName = familyName.trim().take(120)

            val maxObservedSerial = existingFamilies
                .mapNotNull { BaglaIdSystem.extractFamilySerial(it.familyCode) }
                .maxOrNull() ?: 0

            val rootRef = db.collection("families").document(familyGroupId)
            val counterRef = rootRef.collection("id_counters").document("families")
            val registryCol = rootRef.collection("id_registry_families")
            val historyCol = rootRef.collection("id_generation_history")
            val idempotencyRef = safeRequestId.takeIf { it.isNotBlank() }?.let {
                rootRef.collection("id_idempotency_keys").document("fam_$it")
            }

            db.runTransaction { tx ->
                // 1. All reads MUST happen before any writes in Firestore transactions
                if (safeFamilyDocId.isNotBlank()) {
                    val targetSnap = tx.get(rootRef.collection("family_profiles").document(safeFamilyDocId))
                    val stored = targetSnap.getString("familyCode").orEmpty().trim()
                    if (BaglaIdSystem.isValidFamilyId(stored)) {
                        return@runTransaction stored
                    }
                }

                if (idempotencyRef != null) {
                    val idemSnap = tx.get(idempotencyRef)
                    val prevAllocated = idemSnap.getString("allocatedId").orEmpty().trim()
                    if (idemSnap.exists() && BaglaIdSystem.isValidFamilyId(prevAllocated)) {
                        return@runTransaction prevAllocated
                    }
                }

                val counterSnap = tx.get(counterRef)
                val currentCounter = (counterSnap.getLong("lastSerial") ?: 0L).toInt()
                var candidateSerial = maxOf(currentCounter, maxObservedSerial) + 1
                var allocatedId = BaglaIdSystem.formatFamilyId(candidateSerial)

                // Collision-check against permanent registry (including deleted Family IDs)
                for (attempt in 0 until 25) {
                    val regSnap = tx.get(registryCol.document(allocatedId))
                    if (!regSnap.exists()) break
                    candidateSerial += 1
                    allocatedId = BaglaIdSystem.formatFamilyId(candidateSerial)
                }

                // 2. Atomic writes
                val now = FieldValue.serverTimestamp()
                val counterPayload = hashMapOf<String, Any>(
                    "scope" to "FAMILIES",
                    "lastSerial" to candidateSerial,
                    "lastGeneratedId" to allocatedId,
                    "updatedAt" to now
                )
                tx.set(counterRef, counterPayload)

                val registryPayload = hashMapOf<String, Any>(
                    "familyCode" to allocatedId,
                    "serial" to candidateSerial,
                    "familyDocId" to safeFamilyDocId,
                    "familyName" to cleanName,
                    "status" to "ACTIVE",
                    "createdByUid" to uid,
                    "createdAt" to now,
                    "updatedAt" to now
                )
                tx.set(registryCol.document(allocatedId), registryPayload)

                if (idempotencyRef != null) {
                    tx.set(
                        idempotencyRef,
                        hashMapOf<String, Any>(
                            "type" to "FAMILY",
                            "allocatedId" to allocatedId,
                            "createdByUid" to uid,
                            "createdAt" to now
                        )
                    )
                }

                tx.set(
                    historyCol.document(),
                    hashMapOf<String, Any>(
                        "type" to "FAMILY",
                        "allocatedId" to allocatedId,
                        "year" to 0,
                        "serial" to candidateSerial,
                        "entityDocId" to safeFamilyDocId,
                        "displayName" to cleanName.ifBlank { allocatedId },
                        "createdByUid" to uid,
                        "createdAt" to now
                    )
                )

                allocatedId
            }.await()
        }
    }

    /**
     * Atomically allocates a globally unique per-year `BPM-YY-ABC-0001` Member ID directly in Firestore
     * using `db.runTransaction` (Spark-plan compatible, zero Cloud Functions).
     */
    suspend fun allocateMemberIdAtomic(
        requestId: String,
        memberDocId: String,
        fullName: String,
        gujaratiName: String,
        fatherEnglishName: String,
        fatherGujaratiName: String,
        surnameEnglish: String = "",
        surnameGujarati: String = "",
        confirmedInitials: String? = null,
        existingMemberCode: String = "",
        existingMembers: List<FamilyMember> = emptyList(),
        registrationYear: Int = BaglaIdSystem.currentYear(),
        scopePath: String = "families/$DEFAULT_FAMILY_GROUP_ID"
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = requireUid()
            // Preserve existing valid Member ID (upgrading BPM-26-... -> BPM-2026-..., legacy BF-..., legacy B-... untouched)
            if (BaglaIdSystem.isValidMemberId(existingMemberCode)) {
                return@runCatching BaglaIdSystem.normalizeMemberId(existingMemberCode)
            }

            val resolution = BaglaIdSystem.resolveMemberAndFatherInitials(
                memberEnglishName = fullName,
                memberGujaratiName = gujaratiName,
                fatherEnglishName = fatherEnglishName,
                fatherGujaratiName = fatherGujaratiName,
                surnameEnglish = surnameEnglish,
                surnameGujarati = surnameGujarati
            )
            val cleanConfirmed = confirmedInitials?.trim()?.uppercase(Locale.US)
                ?.takeIf { BaglaIdSystem.INITIALS_REGEX.matches(it) }
            val effectiveInitials = cleanConfirmed ?: resolution.suggestedInitials
            require(BaglaIdSystem.INITIALS_REGEX.matches(effectiveInitials)) {
                "Member ID requires valid 3-letter uppercase English initials (ABC)."
            }

            val familyGroupId = extractFamilyGroupId(scopePath)
            val safeMemberDocId = sanitizeDocId(memberDocId)
            val safeRequestId = sanitizeDocId(requestId)
            val displayName = gujaratiName.trim().ifBlank { fullName.trim() }.ifBlank { effectiveInitials }.take(120)

            val existingMemberCodes = existingMembers
                .map { BaglaIdSystem.normalizeMemberId(it.memberCode).uppercase(Locale.US) }
                .filter { it.isNotEmpty() }
                .toSet()

            val maxObservedYearSerial = existingMembers
                .filter { BaglaIdSystem.extractMemberYear(it.memberCode) == registrationYear }
                .mapNotNull { BaglaIdSystem.extractMemberSerial(it.memberCode) }
                .maxOrNull() ?: 0

            val rootRef = db.collection("families").document(familyGroupId)
            val counterRef = rootRef.collection("id_counters").document("members_$registrationYear")
            val memberRegistryCol = rootRef.collection("id_registry_members")
            val serialRegistryCol = rootRef.collection("id_registry_member_serials")
            val historyCol = rootRef.collection("id_generation_history")

            db.runTransaction { tx ->
                // 1. All reads MUST happen before any writes in Firestore transactions
                if (safeMemberDocId.isNotBlank()) {
                    val targetSnap = tx.get(rootRef.collection("members").document(safeMemberDocId))
                    val stored = BaglaIdSystem.normalizeMemberId(targetSnap.getString("memberCode"))
                    if (BaglaIdSystem.isValidMemberId(stored)) {
                        return@runTransaction stored
                    }
                }

                // Read authoritative counter first so we know current lastSerial & Admin resetEpoch
                val counterSnap = tx.get(counterRef)
                val currentCounter = (counterSnap.getLong("lastSerial") ?: 0L).toInt()
                val resetEpoch = (counterSnap.getLong("resetEpoch") ?: 0L).toInt().coerceAtLeast(0)
                val existingResetByUid = counterSnap.getString("resetByUid").orEmpty().trim()

                val idempotencyRef = safeRequestId.takeIf { it.isNotBlank() }?.let {
                    val docId = if (resetEpoch > 0) "mem_r${resetEpoch}_$it" else "mem_$it"
                    rootRef.collection("id_idempotency_keys").document(docId)
                }

                if (idempotencyRef != null) {
                    val idemSnap = tx.get(idempotencyRef)
                    val prevAllocated = BaglaIdSystem.normalizeMemberId(idemSnap.getString("allocatedId"))
                    if (idemSnap.exists() &&
                        BaglaIdSystem.isValidMemberId(prevAllocated) &&
                        prevAllocated.uppercase(Locale.US) !in existingMemberCodes
                    ) {
                        return@runTransaction prevAllocated
                    }
                }

                // When Admin has reset the counter (resetEpoch > 0), start strictly from currentCounter + 1
                // (0 -> 1 -> 0001, 1 -> 2 -> 0002, ...) instead of jumping back to pre-reset max serial.
                var candidateSerial = if (resetEpoch > 0) {
                    currentCounter + 1
                } else {
                    maxOf(currentCounter, maxObservedYearSerial) + 1
                }
                var allocatedId = BaglaIdSystem.formatMemberId(registrationYear, effectiveInitials, candidateSerial)
                var serialKey = if (resetEpoch > 0) {
                    String.format(Locale.US, "%04d_r%d_%04d", registrationYear, resetEpoch, candidateSerial)
                } else {
                    String.format(Locale.US, "%04d_%04d", registrationYear, candidateSerial)
                }
                var reusableDeletedRegistryExists = false

                // Collision-check against active existing members, member registry, and epoch-scoped serial lock
                for (attempt in 0 until 50) {
                    if (allocatedId.uppercase(Locale.US) in existingMemberCodes) {
                        candidateSerial += 1
                        allocatedId = BaglaIdSystem.formatMemberId(registrationYear, effectiveInitials, candidateSerial)
                        serialKey = if (resetEpoch > 0) {
                            String.format(Locale.US, "%04d_r%d_%04d", registrationYear, resetEpoch, candidateSerial)
                        } else {
                            String.format(Locale.US, "%04d_%04d", registrationYear, candidateSerial)
                        }
                        continue
                    }

                    val regSnap = tx.get(memberRegistryCol.document(allocatedId))
                    val serialSnap = tx.get(serialRegistryCol.document(serialKey))

                    val regExists = regSnap.exists()
                    val regStatus = regSnap.getString("status").orEmpty()
                    val regEpoch = (regSnap.getLong("resetEpoch") ?: 0L).toInt()
                    val canReactivateDeletedAfterReset =
                        regExists && resetEpoch > 0 && regStatus == "DELETED" && resetEpoch > regEpoch

                    val regBlocks = regExists && !canReactivateDeletedAfterReset
                    if (!regBlocks && !serialSnap.exists()) {
                        reusableDeletedRegistryExists = canReactivateDeletedAfterReset
                        break
                    }

                    candidateSerial += 1
                    allocatedId = BaglaIdSystem.formatMemberId(registrationYear, effectiveInitials, candidateSerial)
                    serialKey = if (resetEpoch > 0) {
                        String.format(Locale.US, "%04d_r%d_%04d", registrationYear, resetEpoch, candidateSerial)
                    } else {
                        String.format(Locale.US, "%04d_%04d", registrationYear, candidateSerial)
                    }
                }

                // 2. Atomic writes
                val now = FieldValue.serverTimestamp()
                val counterPayload = hashMapOf<String, Any>(
                    "scope" to "MEMBERS",
                    "year" to registrationYear,
                    "lastSerial" to candidateSerial,
                    "lastGeneratedId" to allocatedId,
                    "updatedAt" to now
                )
                if (resetEpoch > 0) {
                    counterPayload["resetEpoch"] = resetEpoch
                }
                if (existingResetByUid.isNotBlank()) {
                    counterPayload["resetByUid"] = existingResetByUid
                }
                tx.set(counterRef, counterPayload)

                if (reusableDeletedRegistryExists) {
                    tx.update(
                        memberRegistryCol.document(allocatedId),
                        mapOf(
                            "memberDocId" to safeMemberDocId,
                            "displayName" to displayName,
                            "status" to "ACTIVE",
                            "resetEpoch" to resetEpoch,
                            "updatedAt" to now
                        )
                    )
                } else {
                    val memberRegPayload = hashMapOf<String, Any>(
                        "memberCode" to allocatedId,
                        "year" to registrationYear,
                        "initials" to effectiveInitials,
                        "serial" to candidateSerial,
                        "memberDocId" to safeMemberDocId,
                        "displayName" to displayName,
                        "status" to "ACTIVE",
                        "createdByUid" to uid,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                    if (resetEpoch > 0) {
                        memberRegPayload["resetEpoch"] = resetEpoch
                    }
                    tx.set(memberRegistryCol.document(allocatedId), memberRegPayload)
                }

                val serialPayload = hashMapOf<String, Any>(
                    "year" to registrationYear,
                    "serial" to candidateSerial,
                    "memberCode" to allocatedId,
                    "createdByUid" to uid,
                    "createdAt" to now
                )
                if (resetEpoch > 0) {
                    serialPayload["resetEpoch"] = resetEpoch
                }
                tx.set(serialRegistryCol.document(serialKey), serialPayload)

                if (idempotencyRef != null) {
                    tx.set(
                        idempotencyRef,
                        hashMapOf<String, Any>(
                            "type" to "MEMBER",
                            "allocatedId" to allocatedId,
                            "year" to registrationYear,
                            "initials" to effectiveInitials,
                            "createdByUid" to uid,
                            "createdAt" to now
                        )
                    )
                }

                tx.set(
                    historyCol.document(),
                    hashMapOf<String, Any>(
                        "type" to "MEMBER",
                        "allocatedId" to allocatedId,
                        "year" to registrationYear,
                        "serial" to candidateSerial,
                        "entityDocId" to safeMemberDocId,
                        "displayName" to displayName,
                        "createdByUid" to uid,
                        "createdAt" to now
                    )
                )

                allocatedId
            }.await()
        }
    }

    /**
     * Admin-only Spark-Plan atomic transaction to reset the yearly Member ID counter (`members_YYYY`)
     * back to `0` (incrementing `resetEpoch`), so the very next newly added member starts fresh
     * from `0001` (`BPM-YY-ABC-0001`) without touching any existing member documents.
     */
    suspend fun resetMemberIdCounterAtomic(
        registrationYear: Int = BaglaIdSystem.currentYear(),
        scopePath: String = "families/$DEFAULT_FAMILY_GROUP_ID"
    ): Result<MemberCounterResetResult> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = requireUid()
            val familyGroupId = extractFamilyGroupId(scopePath)
            val rootRef = db.collection("families").document(familyGroupId)
            val counterRef = rootRef.collection("id_counters").document("members_$registrationYear")

            db.runTransaction { tx ->
                val snap = tx.get(counterRef)
                val previousSerial = (snap.getLong("lastSerial") ?: 0L).toInt()
                val nextResetEpoch = ((snap.getLong("resetEpoch") ?: 0L).toInt() + 1).coerceAtLeast(1)

                tx.set(
                    counterRef,
                    hashMapOf<String, Any>(
                        "scope" to "MEMBERS",
                        "year" to registrationYear,
                        "lastSerial" to 0,
                        "lastGeneratedId" to "",
                        "resetEpoch" to nextResetEpoch,
                        "resetByUid" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                MemberCounterResetResult(
                    year = registrationYear,
                    previousSerial = previousSerial,
                    resetEpoch = nextResetEpoch
                )
            }.await()
        }
    }

    /**
     * Marks a deleted Family ID or Member ID as `DELETED` inside Firestore's permanent registry
     * without deleting the registry record or decrementing any counter, ensuring deleted IDs
     * are never reused.
     */
    suspend fun markIdRecordDeletedDirect(
        recordType: String,
        allocatedId: String,
        scopePath: String = "families/$DEFAULT_FAMILY_GROUP_ID"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val uid = requireUid()
            val cleanId = allocatedId.trim()
            val isFamily = recordType.equals("FAMILY", ignoreCase = true)
            if (isFamily && !BaglaIdSystem.isValidFamilyId(cleanId)) return@runCatching
            if (!isFamily && !BaglaIdSystem.isValidMemberId(cleanId)) return@runCatching

            val familyGroupId = extractFamilyGroupId(scopePath)
            val rootRef = db.collection("families").document(familyGroupId)
            val colName = if (isFamily) "id_registry_families" else "id_registry_members"
            val docRef = rootRef.collection(colName).document(cleanId)

            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val now = FieldValue.serverTimestamp()
                if (snap.exists()) {
                    if (snap.getString("status") == "ACTIVE") {
                        tx.update(
                            docRef,
                            mapOf(
                                "status" to "DELETED",
                                "deletedByUid" to uid,
                                "updatedAt" to now
                            )
                        )
                    }
                } else {
                    if (isFamily) {
                        tx.set(
                            docRef,
                            hashMapOf<String, Any>(
                                "familyCode" to cleanId,
                                "serial" to (BaglaIdSystem.extractFamilySerial(cleanId) ?: 1),
                                "familyDocId" to "",
                                "familyName" to "",
                                "status" to "DELETED",
                                "createdByUid" to uid,
                                "deletedByUid" to uid,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    } else {
                        tx.set(
                            docRef,
                            hashMapOf<String, Any>(
                                "memberCode" to cleanId,
                                "year" to (BaglaIdSystem.extractMemberYear(cleanId) ?: 0),
                                "initials" to BaglaIdSystem.extractMemberInitials(cleanId),
                                "serial" to (BaglaIdSystem.extractMemberSerial(cleanId) ?: 1),
                                "memberDocId" to "",
                                "displayName" to "",
                                "status" to "DELETED",
                                "createdByUid" to uid,
                                "deletedByUid" to uid,
                                "createdAt" to now,
                                "updatedAt" to now
                            )
                        )
                    }
                }
            }.await()
            Unit
        }
    }

    /**
     * Reads live ID generation history, counters, and year-wise records directly from Firestore
     * (100% Spark-plan compatible, zero Cloud Functions).
     */
    suspend fun fetchIdHistoryAndAuditDirect(
        scopePath: String = "families/$DEFAULT_FAMILY_GROUP_ID"
    ): Result<SparkIdRegistryAudit> = withContext(Dispatchers.IO) {
        runCatching {
            requireUid()
            val familyGroupId = extractFamilyGroupId(scopePath)
            val rootRef = db.collection("families").document(familyGroupId)
            val currentYear = BaglaIdSystem.currentYear()

            val countersSnap = rootRef.collection("id_counters").get().await()
            val historySnap = rootRef.collection("id_generation_history")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .get()
                .await()

            var lastFamilyId = ""
            var lastMemberId = ""
            var currentYearLastSerial = 0
            var currentYearResetEpoch = 0
            val yearWiseList = mutableListOf<YearWiseIdRecord>()

            countersSnap.documents.forEach { doc ->
                val id = doc.id
                if (id == "families") {
                    lastFamilyId = doc.getString("lastGeneratedId").orEmpty().trim()
                } else if (id.startsWith("members_")) {
                    val yr = (doc.getLong("year") ?: id.removePrefix("members_").toLongOrNull() ?: 0L).toInt()
                    val lastSerial = (doc.getLong("lastSerial") ?: 0L).toInt()
                    val resetEp = (doc.getLong("resetEpoch") ?: 0L).toInt().coerceAtLeast(0)
                    val lastGen = BaglaIdSystem.normalizeMemberId(doc.getString("lastGeneratedId"))
                    if (yr >= 2000) {
                        yearWiseList.add(
                            YearWiseIdRecord(
                                year = yr,
                                memberCount = lastSerial,
                                lastSerial = lastSerial,
                                lastGeneratedMemberId = lastGen
                            )
                        )
                        if (yr == currentYear) {
                            currentYearLastSerial = lastSerial
                            currentYearResetEpoch = resetEp
                            if (lastGen.isNotBlank()) {
                                lastMemberId = lastGen
                            }
                        }
                    }
                }
            }

            val sortedYears = yearWiseList.sortedByDescending { it.year }
            if (lastMemberId.isBlank() && currentYearResetEpoch == 0 && sortedYears.isNotEmpty()) {
                lastMemberId = sortedYears.first().lastGeneratedMemberId
            }

            val historyEntries = historySnap.documents.mapNotNull { doc ->
                val rawAllocatedId = doc.getString("allocatedId").orEmpty().trim()
                if (rawAllocatedId.isEmpty()) return@mapNotNull null
                val type = if (doc.getString("type").equals("FAMILY", ignoreCase = true)) {
                    IdRecordType.FAMILY
                } else {
                    IdRecordType.MEMBER
                }
                val allocatedId = if (type == IdRecordType.MEMBER) {
                    BaglaIdSystem.normalizeMemberId(rawAllocatedId)
                } else {
                    rawAllocatedId
                }
                val yr = (doc.getLong("year") ?: 0L).toInt().takeIf { it >= 2000 }
                val millis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                IdGenerationHistoryEntry(
                    id = doc.id,
                    type = type,
                    allocatedId = allocatedId,
                    targetDocId = doc.getString("entityDocId").orEmpty(),
                    displayName = doc.getString("displayName").orEmpty(),
                    year = yr,
                    actorUid = doc.getString("createdByUid").orEmpty(),
                    actorName = "",
                    createdAtMillis = millis
                )
            }

            SparkIdRegistryAudit(
                currentYear = currentYear,
                lastGeneratedFamilyId = lastFamilyId,
                lastGeneratedMemberId = lastMemberId,
                currentYearLastSerial = currentYearLastSerial,
                currentYearResetEpoch = currentYearResetEpoch,
                yearWiseRecords = sortedYears,
                history = historyEntries
            )
        }
    }
}

data class MemberCounterResetResult(
    val year: Int,
    val previousSerial: Int,
    val resetEpoch: Int
)

data class SparkIdRegistryAudit(
    val currentYear: Int,
    val lastGeneratedFamilyId: String,
    val lastGeneratedMemberId: String,
    val currentYearLastSerial: Int = 0,
    val currentYearResetEpoch: Int = 0,
    val yearWiseRecords: List<YearWiseIdRecord>,
    val history: List<IdGenerationHistoryEntry>
)

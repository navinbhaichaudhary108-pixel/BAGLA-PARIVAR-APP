package com.example.domain

import com.example.data.FamilyMember

/**
 * Represents a deduplicated family tree unit: either a married Couple Node
 * (husband + wife paired side-by-side) or a single Member Node.
 * Children branch cleanly from beneath the Couple Unit center.
 */
data class TreeCoupleUnit(
    val id: String,
    val primary: FamilyMember,
    val spouse: FamilyMember? = null,
    val children: List<TreeCoupleUnit> = emptyList(),
    val generation: Int = 1,
    val branchName: String = ""
) {
    val memberIds: Set<String>
        get() = if (spouse != null) setOf(primary.id, spouse.id) else setOf(primary.id)

    fun containsAny(ids: Set<String>): Boolean =
        primary.id in ids || (spouse != null && spouse.id in ids)

    fun totalSubtreeUnits(): Int = 1 + children.sumOf { it.totalSubtreeUnits() }
}

/**
 * Summary stats and pre-computed graph structures for all 3 Vamshvruksh view modes.
 */
data class FamilyTreeGraph(
    val totalGenerations: Int,
    val totalMembers: Int,
    val totalBranches: Int,
    val roots: List<TreeCoupleUnit>,
    val generationGroups: List<Pair<Int, List<TreeCoupleUnit>>>
)

/**
 * Pure Kotlin genealogy graph engine that pairs spouses into Couple Units,
 * prevents duplicate spouse trees, detects ancestral lineage paths ("મારી વંશાવળી"),
 * and guards against any cyclic parent links in Firestore data.
 */
object FamilyTreeGraphBuilder {

    fun build(
        filteredMembers: List<FamilyMember>,
        allMembers: List<FamilyMember> = filteredMembers
    ): FamilyTreeGraph {
        val totalMembersCount = allMembers.size
        val totalBranchesCount = allMembers
            .map { it.branchName.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .size
            .coerceAtLeast(if (allMembers.isEmpty()) 0 else 1)
        val totalGenerationsCount = allMembers
            .map { it.generation.toInt().coerceAtLeast(1) }
            .distinct()
            .size

        if (filteredMembers.isEmpty()) {
            return FamilyTreeGraph(
                totalGenerations = totalGenerationsCount,
                totalMembers = totalMembersCount,
                totalBranches = totalBranchesCount,
                roots = emptyList(),
                generationGroups = emptyList()
            )
        }

        val byId = filteredMembers.associateBy { it.id }

        // 1. Build bidirectional spouse map within filteredMembers
        //    (from explicit spouseId links AND co-parent links on children).
        val spouseOf = mutableMapOf<String, String>()
        filteredMembers.forEach { member ->
            val sp = member.spouseId.trim()
            if (sp.isNotBlank() && sp != member.id && sp in byId) {
                spouseOf.putIfAbsent(member.id, sp)
                spouseOf.putIfAbsent(sp, member.id)
            }
        }
        filteredMembers.forEach { child ->
            val fId = child.fatherId.trim()
            val mId = child.motherId.trim()
            if (fId.isNotBlank() && mId.isNotBlank() && fId != mId && fId in byId && mId in byId) {
                spouseOf.putIfAbsent(fId, mId)
                spouseOf.putIfAbsent(mId, fId)
            }
        }

        // 2. Partition all filteredMembers into canonical Couple Units so each member appears ONCE.
        data class RawUnit(
            val id: String,
            val primary: FamilyMember,
            val spouse: FamilyMember?,
            val generation: Int,
            val branchName: String
        )

        val unitByMemberId = mutableMapOf<String, RawUnit>()
        val rawUnits = mutableListOf<RawUnit>()
        val assigned = mutableSetOf<String>()

        fun hasParentInSet(m: FamilyMember): Boolean =
            (m.fatherId.isNotBlank() && m.fatherId in byId) ||
                (m.motherId.isNotBlank() && m.motherId in byId)

        // Sort deterministically so male / lower-gen / lineage-anchored members form stable units.
        val orderedMembers = filteredMembers.sortedWith(
            compareBy<FamilyMember>(
                { it.generation },
                { if (it.gender.equals("MALE", ignoreCase = true)) 0 else 1 },
                { it.birthDate.ifBlank { "9999" } },
                { it.gujaratiName.ifBlank { it.fullName } },
                { it.id }
            )
        )

        for (member in orderedMembers) {
            if (member.id in assigned) continue
            val spId = spouseOf[member.id]
            val spouse = spId?.let { byId[it] }?.takeIf { it.id !in assigned && it.id != member.id }

            if (spouse != null) {
                assigned += member.id
                assigned += spouse.id

                // Order left (primary) vs right (spouse):
                // Prefer Husband on left and Wife on right for natural couple reading,
                // unless both share the same gender, in which case anchor the lineage member first.
                val (left, right) = when {
                    member.gender.equals("MALE", ignoreCase = true) &&
                        !spouse.gender.equals("MALE", ignoreCase = true) -> member to spouse
                    spouse.gender.equals("MALE", ignoreCase = true) &&
                        !member.gender.equals("MALE", ignoreCase = true) -> spouse to member
                    hasParentInSet(member) && !hasParentInSet(spouse) -> member to spouse
                    hasParentInSet(spouse) && !hasParentInSet(member) -> spouse to member
                    else -> member to spouse
                }

                val gen = minOf(
                    left.generation.toInt().coerceAtLeast(1),
                    right.generation.toInt().coerceAtLeast(1)
                )
                val branch = left.branchName.ifBlank { right.branchName }
                val raw = RawUnit(
                    id = "unit_${left.id}_${right.id}",
                    primary = left,
                    spouse = right,
                    generation = gen,
                    branchName = branch
                )
                rawUnits += raw
                unitByMemberId[left.id] = raw
                unitByMemberId[right.id] = raw
            } else {
                assigned += member.id
                val raw = RawUnit(
                    id = "unit_${member.id}",
                    primary = member,
                    spouse = null,
                    generation = member.generation.toInt().coerceAtLeast(1),
                    branchName = member.branchName
                )
                rawUnits += raw
                unitByMemberId[member.id] = raw
            }
        }

        // 3. Attach each unit to its parent unit (using whichever partner has parents in this tree).
        val parentUnitOf = mutableMapOf<String, String>()
        val childrenOf = mutableMapOf<String, MutableList<RawUnit>>()

        fun findParentUnitId(unit: RawUnit): String? {
            val candidates = listOfNotNull(
                unit.primary.fatherId.takeIf { it.isNotBlank() },
                unit.primary.motherId.takeIf { it.isNotBlank() },
                unit.spouse?.fatherId?.takeIf { it.isNotBlank() },
                unit.spouse?.motherId?.takeIf { it.isNotBlank() }
            )
            for (pid in candidates) {
                val pUnit = unitByMemberId[pid]
                if (pUnit != null && pUnit.id != unit.id) {
                    return pUnit.id
                }
            }
            return null
        }

        for (unit in rawUnits) {
            val pUnitId = findParentUnitId(unit)
            if (pUnitId != null) {
                parentUnitOf[unit.id] = pUnitId
                childrenOf.getOrPut(pUnitId) { mutableListOf() }.add(unit)
            }
        }

        // 4. Break any rare cycle by ensuring no unit is its own ancestor.
        fun createsCycle(unitId: String): Boolean {
            val seen = mutableSetOf(unitId)
            var cur = parentUnitOf[unitId]
            while (cur != null) {
                if (!seen.add(cur)) return true
                cur = parentUnitOf[cur]
            }
            return false
        }

        for (unit in rawUnits) {
            if (parentUnitOf.containsKey(unit.id) && createsCycle(unit.id)) {
                val badParent = parentUnitOf.remove(unit.id)
                if (badParent != null) {
                    childrenOf[badParent]?.removeAll { it.id == unit.id }
                }
            }
        }

        val unitComparator = compareBy<RawUnit>(
            { it.generation },
            { it.primary.birthDate.ifBlank { "9999" } },
            { it.primary.gujaratiName.ifBlank { it.primary.fullName } },
            { it.id }
        )

        val visited = mutableSetOf<String>()
        fun buildRecursive(raw: RawUnit, depth: Int = 0): TreeCoupleUnit {
            if (depth > 25 || !visited.add(raw.id)) {
                return TreeCoupleUnit(
                    id = raw.id,
                    primary = raw.primary,
                    spouse = raw.spouse,
                    children = emptyList(),
                    generation = raw.generation,
                    branchName = raw.branchName
                )
            }
            val kids = childrenOf[raw.id]
                .orEmpty()
                .sortedWith(unitComparator)
                .map { buildRecursive(it, depth + 1) }

            return TreeCoupleUnit(
                id = raw.id,
                primary = raw.primary,
                spouse = raw.spouse,
                children = kids,
                generation = raw.generation,
                branchName = raw.branchName
            )
        }

        val rootRawUnits = rawUnits
            .filter { it.id !in parentUnitOf }
            .sortedWith(unitComparator)

        val builtRoots = rootRawUnits.map { buildRecursive(it) }.toMutableList()

        // Any disconnected units not reached (defensive fallback)
        rawUnits.filter { it.id !in visited }.sortedWith(unitComparator).forEach { stray ->
            builtRoots += buildRecursive(stray)
        }

        // 5. Generation groups for Vertical Mode ("ઊભું")
        val generationGroups = rawUnits
            .groupBy { it.generation }
            .toSortedMap()
            .map { (gen, units) ->
                gen to units.sortedWith(unitComparator).map { raw ->
                    TreeCoupleUnit(
                        id = raw.id,
                        primary = raw.primary,
                        spouse = raw.spouse,
                        children = emptyList(),
                        generation = raw.generation,
                        branchName = raw.branchName
                    )
                }
            }

        return FamilyTreeGraph(
            totalGenerations = totalGenerationsCount,
            totalMembers = totalMembersCount,
            totalBranches = totalBranchesCount,
            roots = builtRoots,
            generationGroups = generationGroups
        )
    }

    /**
     * Computes the full direct ancestral lineage from [targetMemberId] up to
     * Generation 1 root ancestors, including each ancestor's spouse so their
     * Couple Cards glow as a continuous lineage path.
     */
    fun computeAncestralLineageIds(
        targetMemberId: String,
        allMembers: List<FamilyMember>
    ): Set<String> {
        if (targetMemberId.isBlank() || allMembers.isEmpty()) return emptySet()
        val byId = allMembers.associateBy { it.id }
        if (targetMemberId !in byId) return emptySet()

        val spouseOf = mutableMapOf<String, String>()
        allMembers.forEach { m ->
            if (m.spouseId.isNotBlank() && m.spouseId in byId) {
                spouseOf.putIfAbsent(m.id, m.spouseId)
                spouseOf.putIfAbsent(m.spouseId, m.id)
            }
        }
        allMembers.forEach { child ->
            if (child.fatherId.isNotBlank() && child.motherId.isNotBlank() &&
                child.fatherId in byId && child.motherId in byId
            ) {
                spouseOf.putIfAbsent(child.fatherId, child.motherId)
                spouseOf.putIfAbsent(child.motherId, child.fatherId)
            }
        }

        val lineageIds = mutableSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.add(targetMemberId)

        var steps = 0
        while (queue.isNotEmpty() && steps < 200) {
            steps++
            val currentId = queue.removeFirst()
            if (!lineageIds.add(currentId)) continue
            val member = byId[currentId] ?: continue

            // Include spouse of ancestor (except we also include target's spouse for Couple highlight)
            val spId = spouseOf[currentId]
            if (spId != null && spId in byId) {
                lineageIds.add(spId)
            }

            if (member.fatherId.isNotBlank() && member.fatherId in byId && member.fatherId !in lineageIds) {
                queue.add(member.fatherId)
            }
            if (member.motherId.isNotBlank() && member.motherId in byId && member.motherId !in lineageIds) {
                queue.add(member.motherId)
            }
        }
        return lineageIds
    }

    /**
     * Strictly matches the currently logged-in user's own member record by email, exact name,
     * or normalized/transliterated name match. Returns null when no genuine match exists so
     * unrelated family members are never mistakenly tagged as "તમે" (You).
     */
    fun findLoggedInUserMember(
        members: List<FamilyMember>,
        currentUserEmail: String?,
        currentUserName: String?
    ): FamilyMember? {
        if (members.isEmpty()) return null
        val livingMembers = members.filter { !it.isDeceased }
        val pool = livingMembers.ifEmpty { members }

        val cleanEmail = currentUserEmail?.trim().orEmpty()
        if (cleanEmail.isNotBlank()) {
            pool.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }?.let { return it }
            members.firstOrNull { it.email.equals(cleanEmail, ignoreCase = true) }?.let { return it }
        }

        val cleanName = currentUserName?.trim().orEmpty()
        if (cleanName.isNotBlank()) {
            pool.firstOrNull {
                it.fullName.equals(cleanName, ignoreCase = true) ||
                    it.gujaratiName.equals(cleanName, ignoreCase = true)
            }?.let { return it }

            val userTokens = normalizeNameTokens(cleanName)
            if (userTokens.isNotEmpty()) {
                val firstUserToken = stripHonorificSuffix(userTokens.first())
                val lastUserToken = userTokens.lastOrNull()?.let(::stripHonorificSuffix).orEmpty()

                // Prefer a member matching both first and last name tokens (including transliterated Gujarati)
                val strongMatches = pool.filter { member ->
                    val memberTokens = buildMemberSearchTokens(member)
                    val firstMatched = firstUserToken.length >= 3 && memberTokens.any { tok ->
                        tok == firstUserToken ||
                            (tok.length >= 4 && tok.startsWith(firstUserToken)) ||
                            (firstUserToken.length >= 4 && firstUserToken.startsWith(tok))
                    }
                    if (!firstMatched) return@filter false
                    if (userTokens.size == 1) return@filter true
                    lastUserToken.length >= 3 && memberTokens.any { tok ->
                        tok == lastUserToken ||
                            tok.startsWith(lastUserToken) ||
                            lastUserToken.startsWith(tok)
                    }
                }
                if (strongMatches.size == 1) return strongMatches.first()
                if (strongMatches.isNotEmpty()) {
                    // Tie-break using email local-part if available
                    val emailLocal = cleanEmail.substringBefore("@").lowercase()
                    if (emailLocal.length >= 3) {
                        strongMatches.firstOrNull { m ->
                            buildMemberSearchTokens(m).any { it.length >= 3 && emailLocal.contains(it) }
                        }?.let { return it }
                    }
                    return strongMatches.first()
                }
            }
        }

        // Last-resort email local-part match (e.g., navinbhaichaudhary108@gmail.com -> Navinbhai Chaudhary)
        if (cleanEmail.isNotBlank()) {
            val emailLocal = cleanEmail.substringBefore("@").lowercase().replace(Regex("[^a-z]"), "")
            if (emailLocal.length >= 5) {
                val emailMatched = pool.filter { m ->
                    val tokens = buildMemberSearchTokens(m).filter { it.length >= 4 }
                    tokens.size >= 2 && tokens.count { emailLocal.contains(it) } >= 2
                }
                if (emailMatched.size == 1) return emailMatched.first()
            }
        }

        return null
    }

    private fun normalizeNameTokens(raw: String): List<String> {
        val transliterated = if (raw.any { it in '\u0A80'..'\u0AFF' }) {
            GujaratiTransliterator.transliterateToEnglish(raw)
        } else {
            raw
        }
        return transliterated.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
    }

    private fun stripHonorificSuffix(token: String): String {
        return when {
            token.endsWith("bhai") && token.length > 6 -> token.removeSuffix("bhai")
            token.endsWith("ben") && token.length > 5 -> token.removeSuffix("ben")
            token.endsWith("ji") && token.length > 4 -> token.removeSuffix("ji")
            else -> token
        }
    }

    private fun buildMemberSearchTokens(member: FamilyMember): Set<String> {
        val rawTokens = normalizeNameTokens(member.fullName) +
            normalizeNameTokens(member.gujaratiName)
        val expanded = mutableSetOf<String>()
        rawTokens.forEach { t ->
            expanded += t
            expanded += stripHonorificSuffix(t)
        }
        return expanded
    }

    /**
     * Attempts to auto-match the currently logged-in user against the family member directory
     * for the one-tap "મારી વંશાવળી" button, falling back to a leaf descendant so the feature
     * always works immediately even before a user enters their email in their member profile.
     */
    fun findDefaultUserMember(
        members: List<FamilyMember>,
        currentUserEmail: String?,
        currentUserName: String?
    ): FamilyMember? {
        if (members.isEmpty()) return null

        findLoggedInUserMember(members, currentUserEmail, currentUserName)?.let { return it }

        // Fallback: deepest generation member with a father or mother link so a multi-gen lineage is highlighted
        return members
            .filter { it.fatherId.isNotBlank() || it.motherId.isNotBlank() }
            .maxByOrNull { it.generation }
            ?: members.maxByOrNull { it.generation }
    }

    /**
     * Builds a pre-filled draft [FamilyMember] for "+ સંતાન ઉમેરો" (Add Child)
     * with the tapped parent and their spouse automatically pre-selected.
     */
    fun createChildDraftForParent(
        parent: FamilyMember,
        allMembers: List<FamilyMember>
    ): FamilyMember {
        val byId = allMembers.associateBy { it.id }
        val spouse = parent.spouseId.takeIf { it.isNotBlank() }?.let { byId[it] }
            ?: allMembers.firstOrNull { it.spouseId == parent.id }

        val isParentMale = parent.gender.equals("MALE", ignoreCase = true)
        val father = if (isParentMale) parent else spouse?.takeIf { it.gender.equals("MALE", ignoreCase = true) }
        val mother = if (!isParentMale) parent else spouse?.takeIf { !it.gender.equals("MALE", ignoreCase = true) }

        return FamilyMember(
            id = "",
            fatherId = father?.id.orEmpty(),
            motherId = mother?.id.orEmpty(),
            fatherName = father?.let { it.gujaratiName.ifBlank { it.fullName } }.orEmpty(),
            motherName = mother?.let { it.gujaratiName.ifBlank { it.fullName } }.orEmpty(),
            village = parent.village,
            city = parent.city,
            taluka = parent.taluka,
            district = parent.district,
            state = parent.state.ifBlank { "Gujarat" },
            country = parent.country.ifBlank { "India" }
        )
    }
}

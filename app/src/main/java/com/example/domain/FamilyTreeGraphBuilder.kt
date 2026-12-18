package com.example.domain

import com.example.data.FamilyMember
import com.example.data.SiblingEntry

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

        // Sort deterministically so lower-gen / older / male lineage-anchored members form stable units.
        val orderedMembers = filteredMembers.sortedWith(
            compareBy<FamilyMember>(
                { it.generation },
                { if (it.gender.equals("MALE", ignoreCase = true)) 0 else 1 },
                { parseBirthDateKey(it.birthDate) ?: Int.MAX_VALUE },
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
        val unitById = rawUnits.associateBy { it.id }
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

        // Resolve the actual lineage child inside a RawUnit for a given parent unit
        // (essential for married daughters whose husband sits on `primary` and daughter on `spouse`).
        fun childMemberForParent(unit: RawUnit, parentUnit: RawUnit?): FamilyMember {
            val sp = unit.spouse ?: return unit.primary
            if (parentUnit != null) {
                val pIds = setOfNotNull(parentUnit.primary.id, parentUnit.spouse?.id)
                val primaryIsChild = unit.primary.fatherId in pIds || unit.primary.motherId in pIds
                val spouseIsChild = sp.fatherId in pIds || sp.motherId in pIds
                if (spouseIsChild && !primaryIsChild) return sp
                if (primaryIsChild && !spouseIsChild) return unit.primary
            }
            val primaryHasParents = hasParentInSet(unit.primary)
            val spouseHasParents = hasParentInSet(sp)
            return if (spouseHasParents && !primaryHasParents) sp else unit.primary
        }

        fun sortUnits(units: List<RawUnit>, parentUnit: RawUnit?): List<RawUnit> =
            sortBySeniorityGeneric(
                items = units,
                subjectOf = { childMemberForParent(it, parentUnit) },
                memberIdsOf = { setOfNotNull(it.primary.id, it.spouse?.id) },
                tieIdOf = { it.id }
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
            val kids = sortUnits(childrenOf[raw.id].orEmpty(), raw)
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

        val rootRawUnits = sortUnits(rawUnits.filter { it.id !in parentUnitOf }, null)

        val builtRoots = rootRawUnits.map { buildRecursive(it) }.toMutableList()

        // Any disconnected units not reached (defensive fallback)
        sortUnits(rawUnits.filter { it.id !in visited }, null).forEach { stray ->
            builtRoots += buildRecursive(stray)
        }

        // 5. Generation groups for Vertical Mode ("ઊભું"):
        // Preserve Left-to-Right tree traversal seniority order within every generation so
        // siblings under each parent appear elder-to-younger consistently across all views.
        val treeOrderByUnitId = mutableMapOf<String, Int>()
        fun recordBfsOrder(rootsToWalk: List<TreeCoupleUnit>) {
            val queue = ArrayDeque<TreeCoupleUnit>()
            rootsToWalk.forEach { queue.addLast(it) }
            var idx = 0
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                if (!treeOrderByUnitId.containsKey(cur.id)) {
                    treeOrderByUnitId[cur.id] = idx++
                }
                cur.children.forEach { queue.addLast(it) }
            }
        }
        recordBfsOrder(builtRoots)

        val generationGroups = rawUnits
            .groupBy { it.generation }
            .toSortedMap()
            .map { (gen, units) ->
                val ordered = sortUnits(units, null).sortedWith(
                    compareBy(
                        { treeOrderByUnitId[it.id] ?: Int.MAX_VALUE },
                        { parseBirthDateKey(childMemberForParent(it, unitById[parentUnitOf[it.id]]).birthDate) ?: Int.MAX_VALUE },
                        { it.primary.gujaratiName.ifBlank { it.primary.fullName } }
                    )
                )
                gen to ordered.map { raw ->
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
     * Sorts a list of [FamilyMember]s strictly from Eldest to Youngest (Left to Right):
     * 1. Parsed birth year / date (oldest first) when available
     * 2. Relative sibling declarations (`elder_*` before self; `younger_*` after self) + `orderIndex`
     * 3. Deterministic name/ID fallback
     */
    fun sortMembersBySeniority(
        members: List<FamilyMember>,
        referenceMembers: List<FamilyMember> = members
    ): List<FamilyMember> {
        if (members.size <= 1) return members
        return sortBySeniorityGeneric(
            items = members,
            subjectOf = { it },
            memberIdsOf = { setOf(it.id) },
            tieIdOf = { it.id },
            extraContextMembers = referenceMembers
        )
    }

    /**
     * Parses a birth date string (supporting `YYYY-MM-DD`, `DD/MM/YYYY`, `DD-MM-YYYY`, `MM/YYYY`,
     * 4-digit year strings, and Gujarati/Devanagari digits) into an integer `YYYYMMDD` key for seniority comparison.
     */
    fun parseBirthDateKey(raw: String): Int? {
        val trimmed = normalizeDigits(raw).trim()
        if (trimmed.isBlank()) return null

        val ymdMatch = Regex("""(\d{4})[-/.](\d{1,2})[-/.](\d{1,2})""").find(trimmed)
        if (ymdMatch != null) {
            val y = ymdMatch.groupValues[1].toIntOrNull() ?: return null
            val m = ymdMatch.groupValues[2].toIntOrNull()?.coerceIn(1, 12) ?: 6
            val d = ymdMatch.groupValues[3].toIntOrNull()?.coerceIn(1, 31) ?: 15
            if (y in 1750..2150) return y * 10000 + m * 100 + d
        }

        val dmyMatch = Regex("""(\d{1,2})[-/.](\d{1,2})[-/.](\d{4})""").find(trimmed)
        if (dmyMatch != null) {
            val p1 = dmyMatch.groupValues[1].toIntOrNull() ?: return null
            val p2 = dmyMatch.groupValues[2].toIntOrNull() ?: return null
            val y = dmyMatch.groupValues[3].toIntOrNull() ?: return null
            if (y in 1750..2150) {
                val (d, m) = if (p2 <= 12) p1 to p2 else p2 to p1
                return y * 10000 + m.coerceIn(1, 12) * 100 + d.coerceIn(1, 31)
            }
        }

        val ymMatch = Regex("""(\d{4})[-/.](\d{1,2})""").find(trimmed)
        if (ymMatch != null) {
            val y = ymMatch.groupValues[1].toIntOrNull() ?: return null
            val m = ymMatch.groupValues[2].toIntOrNull()?.coerceIn(1, 12) ?: 6
            if (y in 1750..2150) return y * 10000 + m * 100 + 15
        }

        val myMatch = Regex("""(\d{1,2})[-/.](\d{4})""").find(trimmed)
        if (myMatch != null) {
            val m = myMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 12) ?: 6
            val y = myMatch.groupValues[2].toIntOrNull() ?: return null
            if (y in 1750..2150) return y * 10000 + m * 100 + 15
        }

        val yearOnly = Regex("""\b(1[7-9]\d{2}|20\d{2}|21\d{2})\b""").find(trimmed)
            ?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (yearOnly != null) {
            return yearOnly * 10000 + 615
        }
        return null
    }

    private fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '૦'..'૯' -> sb.append(('0'.code + (ch.code - '૦'.code)).toChar())
                in '०'..'९' -> sb.append(('0'.code + (ch.code - '०'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun <T> sortBySeniorityGeneric(
        items: List<T>,
        subjectOf: (T) -> FamilyMember,
        memberIdsOf: (T) -> Set<String>,
        tieIdOf: (T) -> String,
        extraContextMembers: List<FamilyMember> = emptyList()
    ): List<T> {
        if (items.size <= 1) return items
        val n = items.size
        val subjects = items.map(subjectOf)
        val dobKeys = subjects.map { parseBirthDateKey(it.birthDate) }
        val memberSets = items.map(memberIdsOf)

        fun normName(s: String): String = s.trim().lowercase()

        fun findMatchingItemIndex(entry: SiblingEntry, ownerIdx: Int): Int? {
            val targetId = entry.memberId.trim()
            if (targetId.isNotBlank()) {
                for (j in 0 until n) {
                    if (j != ownerIdx && targetId in memberSets[j]) return j
                }
            }
            val targetName = normName(entry.name)
            if (targetName.isNotBlank()) {
                for (j in 0 until n) {
                    if (j == ownerIdx) continue
                    val cand = subjects[j]
                    if (normName(cand.gujaratiName) == targetName || normName(cand.fullName) == targetName) {
                        return j
                    }
                }
            }
            return null
        }

        val adj = Array(n) { linkedSetOf<Int>() }
        val relativeTierHint = IntArray(n) { 0 } // -1 elder referenced, 0 neutral, +1 younger referenced
        val orderHint = IntArray(n) { Int.MAX_VALUE }

        fun reaches(start: Int, goal: Int): Boolean {
            val seen = BooleanArray(n)
            val q = ArrayDeque<Int>()
            q.addLast(start)
            seen[start] = true
            while (q.isNotEmpty()) {
                val cur = q.removeFirst()
                if (cur == goal) return true
                for (nxt in adj[cur]) {
                    if (!seen[nxt]) {
                        seen[nxt] = true
                        q.addLast(nxt)
                    }
                }
            }
            return false
        }

        fun tryAddEdge(elderIdx: Int, youngerIdx: Int) {
            if (elderIdx == youngerIdx) return
            // Never override an explicit opposing DOB comparison
            val dobE = dobKeys[elderIdx]
            val dobY = dobKeys[youngerIdx]
            if (dobE != null && dobY != null && dobE > dobY) return
            if (!reaches(youngerIdx, elderIdx)) {
                adj[elderIdx].add(youngerIdx)
            }
        }

        // 1. Birth date edges (highest priority when both DOBs exist)
        for (i in 0 until n) {
            val dobI = dobKeys[i] ?: continue
            for (j in 0 until n) {
                if (i == j) continue
                val dobJ = dobKeys[j] ?: continue
                if (dobI < dobJ) {
                    tryAddEdge(i, j)
                }
            }
        }

        // 2. Relative sibling declaration edges & tier/order hints
        for (i in 0 until n) {
            val sibs = MemberRelationshipNotes.resolveSiblings(subjects[i])
            sibs.forEachIndexed { idx, entry ->
                val targetIdx = findMatchingItemIndex(entry, i) ?: return@forEachIndexed
                val effectiveOrder = if (entry.orderIndex >= 0) entry.orderIndex else idx
                if (entry.isElderRelation()) {
                    tryAddEdge(targetIdx, i)
                    relativeTierHint[targetIdx] = minOf(relativeTierHint[targetIdx], -1)
                    orderHint[targetIdx] = minOf(orderHint[targetIdx], effectiveOrder)
                } else if (entry.isYoungerRelation()) {
                    tryAddEdge(i, targetIdx)
                    if (relativeTierHint[targetIdx] == 0) relativeTierHint[targetIdx] = 1
                    orderHint[targetIdx] = minOf(orderHint[targetIdx], effectiveOrder)
                }
            }
        }

        // Also incorporate hints from any external reference members (e.g., for subset sorting)
        if (extraContextMembers.isNotEmpty()) {
            val extraSubjectIds = subjects.map { it.id }.toSet()
            extraContextMembers.filter { it.id !in extraSubjectIds }.forEach { ext ->
                MemberRelationshipNotes.resolveSiblings(ext).forEachIndexed { idx, entry ->
                    val targetIdx = findMatchingItemIndex(entry, -1) ?: return@forEachIndexed
                    val effectiveOrder = if (entry.orderIndex >= 0) entry.orderIndex else idx
                    if (entry.isElderRelation()) {
                        relativeTierHint[targetIdx] = minOf(relativeTierHint[targetIdx], -1)
                        orderHint[targetIdx] = minOf(orderHint[targetIdx], effectiveOrder)
                    } else if (entry.isYoungerRelation()) {
                        if (relativeTierHint[targetIdx] == 0) relativeTierHint[targetIdx] = 1
                        orderHint[targetIdx] = minOf(orderHint[targetIdx], effectiveOrder)
                    }
                }
            }
        }

        // 3. Kahn's topological sort with deterministic seniority tie-breaker
        val inDegree = IntArray(n)
        for (u in 0 until n) {
            for (v in adj[u]) inDegree[v]++
        }

        val ready = java.util.PriorityQueue<Int>(
            compareBy<Int>(
                { dobKeys[it] ?: Int.MAX_VALUE },
                { relativeTierHint[it] },
                { orderHint[it] },
                { subjects[it].generation },
                { subjects[it].gujaratiName.ifBlank { subjects[it].fullName }.lowercase() },
                { tieIdOf(items[it]) }
            )
        )
        for (i in 0 until n) {
            if (inDegree[i] == 0) ready.add(i)
        }

        val sortedIndices = ArrayList<Int>(n)
        while (ready.isNotEmpty()) {
            val cur = ready.poll()!!
            sortedIndices.add(cur)
            for (nxt in adj[cur]) {
                inDegree[nxt]--
                if (inDegree[nxt] == 0) {
                    ready.add(nxt)
                }
            }
        }

        // Defensive fallback if any remaining indices (should never happen because cycle checks prevent it)
        if (sortedIndices.size < n) {
            val emitted = sortedIndices.toSet()
            for (i in 0 until n) {
                if (i !in emitted) sortedIndices.add(i)
            }
        }
        return sortedIndices.map { items[it] }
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

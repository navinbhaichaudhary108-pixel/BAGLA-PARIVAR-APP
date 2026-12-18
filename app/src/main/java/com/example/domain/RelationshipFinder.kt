package com.example.domain

import com.example.data.AppLanguage
import com.example.data.FamilyMember
import kotlin.math.abs

enum class EtiquetteTone {
    ELDER,
    YOUNGER,
    SPOUSE,
    PEER
}

data class RelationshipPathStep(
    val member: FamilyMember,
    val isCommonAncestor: Boolean = false,
    val incomingEdgeGu: String = "",
    val incomingEdgeEn: String = ""
)

data class SameGenerationPeer(
    val member: FamilyMember,
    val relationGu: String,
    val relationEn: String,
    val isDirectSibling: Boolean
)

data class ImmediateFamilyMember(
    val member: FamilyMember,
    val relationGu: String,
    val relationEn: String,
    val groupKey: String // "PARENT", "SPOUSE", "SIBLING", "CHILD"
)

data class RelationshipResult(
    val connected: Boolean,
    val gujaratiTitle: String,
    val englishTitle: String,
    val gujaratiSentence: String = "",
    val englishSentence: String = "",
    val gujaratiPath: String,
    val englishPath: String,
    val commonAncestorGu: String? = null,
    val commonAncestorEn: String? = null,
    val commonAncestorId: String? = null,
    val generationDifference: Int = 0,
    val etiquetteGu: String = "",
    val etiquetteEn: String = "",
    val etiquetteTone: EtiquetteTone = EtiquetteTone.PEER,
    val pathSteps: List<RelationshipPathStep> = emptyList(),
    val pathMemberIds: Set<String> = emptySet(),
    val fromMemberNameGu: String = "",
    val toMemberNameGu: String = "",
    val fromMemberNameEn: String = "",
    val toMemberNameEn: String = ""
)

object RelationshipFinder {

    const val NOT_AVAILABLE_GU = "આ બંને સભ્યો વચ્ચેનો સંબંધ ડેટાબેઝમાં ઉપલબ્ધ નથી."
    const val NOT_AVAILABLE_EN = "The relationship between these two members is not available in the database."

    private enum class EdgeType { FATHER, MOTHER, CHILD, SPOUSE }

    private data class Step(val targetId: String, val edge: EdgeType)

    fun findRelationship(
        members: List<FamilyMember>,
        fromId: String,
        toId: String,
        language: AppLanguage
    ): RelationshipResult {
        val normalized = FamilyLineageEngine.recalculateAll(members)
        val byId = normalized.associateBy { it.id }

        val from = byId[fromId] ?: return notConnected()
        val to = byId[toId] ?: return notConnected()

        val fromGu = from.displayName(AppLanguage.GUJARATI)
        val toGu = to.displayName(AppLanguage.GUJARATI)
        val fromEn = from.displayName(AppLanguage.ENGLISH)
        val toEn = to.displayName(AppLanguage.ENGLISH)

        if (fromId == toId) {
            return RelationshipResult(
                connected = true,
                gujaratiTitle = "પોતે જ (સમાન સભ્ય)",
                englishTitle = "Same Person",
                gujaratiSentence = "બંને જગ્યાએ એક જ સભ્ય ($fromGu) પસંદ કરેલ છે.",
                englishSentence = "Both selections refer to the same member ($fromEn).",
                gujaratiPath = fromGu,
                englishPath = fromEn,
                generationDifference = 0,
                etiquetteGu = "સમાન સભ્ય • અન્ય સભ્ય પસંદ કરીને સંબંધ જાણો",
                etiquetteEn = "Same Member • Pick another member to inspect the relation.",
                etiquetteTone = EtiquetteTone.PEER,
                pathSteps = listOf(RelationshipPathStep(member = from, isCommonAncestor = true)),
                pathMemberIds = setOf(from.id),
                fromMemberNameGu = fromGu,
                toMemberNameGu = toGu,
                fromMemberNameEn = fromEn,
                toMemberNameEn = toEn
            )
        }

        val genDiff = abs(from.generation - to.generation).toInt()
        val commonAncestor = findNearestCommonAncestor(from, to, byId)
        val ancestorGu = commonAncestor?.displayName(AppLanguage.GUJARATI)
        val ancestorEn = commonAncestor?.displayName(AppLanguage.ENGLISH)
        val ancestorId = commonAncestor?.id

        // 1. Direct spouse check
        if (from.spouseId == to.id || to.spouseId == from.id) {
            val gu = if (isFemale(to)) "પત્ની" else "પતિ"
            val en = if (isFemale(to)) "Wife" else "Husband"
            return buildConnectedResult(
                from = from,
                to = to,
                guTitle = gu,
                enTitle = en,
                rawPath = listOf(from.id to null, to.id to EdgeType.SPOUSE),
                byId = byId,
                commonAncestorId = ancestorId,
                ancestorGu = ancestorGu,
                ancestorEn = ancestorEn,
                genDiff = genDiff,
                toneOverride = EtiquetteTone.SPOUSE
            )
        }

        // 2. Direct father / mother check
        if (from.fatherId == to.id) {
            return buildConnectedResult(
                from = from,
                to = to,
                guTitle = "પિતા",
                enTitle = "Father",
                rawPath = listOf(from.id to null, to.id to EdgeType.FATHER),
                byId = byId,
                commonAncestorId = to.id,
                ancestorGu = toGu,
                ancestorEn = toEn,
                genDiff = genDiff,
                toneOverride = EtiquetteTone.ELDER
            )
        }
        if (from.motherId == to.id) {
            return buildConnectedResult(
                from = from,
                to = to,
                guTitle = "માતા",
                enTitle = "Mother",
                rawPath = listOf(from.id to null, to.id to EdgeType.MOTHER),
                byId = byId,
                commonAncestorId = to.id,
                ancestorGu = toGu,
                ancestorEn = toEn,
                genDiff = genDiff,
                toneOverride = EtiquetteTone.ELDER
            )
        }

        // 3. Direct child check
        if (to.fatherId == from.id || to.motherId == from.id) {
            val gu = if (isFemale(to)) "પુત્રી" else "પુત્ર"
            val en = if (isFemale(to)) "Daughter" else "Son"
            return buildConnectedResult(
                from = from,
                to = to,
                guTitle = gu,
                enTitle = en,
                rawPath = listOf(from.id to null, to.id to EdgeType.CHILD),
                byId = byId,
                commonAncestorId = from.id,
                ancestorGu = fromGu,
                ancestorEn = fromEn,
                genDiff = genDiff,
                toneOverride = EtiquetteTone.YOUNGER
            )
        }

        // 4. Direct siblings check (with elder/younger મોટાભાઈ / નાનાભાઈ / બહેન detection)
        val shareFather = from.fatherId.isNotBlank() && from.fatherId == to.fatherId
        val shareMother = from.motherId.isNotBlank() && from.motherId == to.motherId
        if (shareFather || shareMother) {
            val sharedParentId = if (shareFather) from.fatherId else from.motherId
            val parentEdge = if (shareFather) EdgeType.FATHER else EdgeType.MOTHER
            val birthCmp = compareBirthOrder(from, to) // > 0 means `to` is older than `from`
            val (gu, en, tone) = when {
                isFemale(to) && birthCmp != null && birthCmp > 0 ->
                    Triple("મોટી બહેન", "Elder Sister", EtiquetteTone.ELDER)
                isFemale(to) && birthCmp != null && birthCmp < 0 ->
                    Triple("નાની બહેન", "Younger Sister", EtiquetteTone.YOUNGER)
                isFemale(to) ->
                    Triple("બહેન", "Sister", EtiquetteTone.PEER)
                birthCmp != null && birthCmp > 0 ->
                    Triple("મોટાભાઈ", "Elder Brother", EtiquetteTone.ELDER)
                birthCmp != null && birthCmp < 0 ->
                    Triple("નાનાભાઈ", "Younger Brother", EtiquetteTone.YOUNGER)
                else ->
                    Triple("મોટાભાઈ / નાનાભાઈ", "Brother", EtiquetteTone.PEER)
            }
            val rawPath = if (sharedParentId in byId) {
                listOf(from.id to null, sharedParentId to parentEdge, to.id to EdgeType.CHILD)
            } else {
                listOf(from.id to null, to.id to EdgeType.CHILD)
            }
            val parent = byId[sharedParentId]
            return buildConnectedResult(
                from = from,
                to = to,
                guTitle = gu,
                enTitle = en,
                rawPath = rawPath,
                byId = byId,
                commonAncestorId = parent?.id ?: ancestorId,
                ancestorGu = parent?.displayName(AppLanguage.GUJARATI) ?: ancestorGu,
                ancestorEn = parent?.displayName(AppLanguage.ENGLISH) ?: ancestorEn,
                genDiff = genDiff,
                toneOverride = tone
            )
        }

        // 5. Build adjacency list for BFS traversal over verified database relationships ONLY
        val graph = mutableMapOf<String, MutableList<Step>>()
        normalized.forEach { m ->
            if (m.fatherId.isNotBlank() && byId.containsKey(m.fatherId)) {
                graph.getOrPut(m.id) { mutableListOf() }.add(Step(m.fatherId, EdgeType.FATHER))
                graph.getOrPut(m.fatherId) { mutableListOf() }.add(Step(m.id, EdgeType.CHILD))
            }
            if (m.motherId.isNotBlank() && byId.containsKey(m.motherId)) {
                graph.getOrPut(m.id) { mutableListOf() }.add(Step(m.motherId, EdgeType.MOTHER))
                graph.getOrPut(m.motherId) { mutableListOf() }.add(Step(m.id, EdgeType.CHILD))
            }
            if (m.spouseId.isNotBlank() && byId.containsKey(m.spouseId)) {
                graph.getOrPut(m.id) { mutableListOf() }.add(Step(m.spouseId, EdgeType.SPOUSE))
                graph.getOrPut(m.spouseId) { mutableListOf() }.add(Step(m.id, EdgeType.SPOUSE))
            }
        }

        val queue = ArrayDeque<List<Pair<String, EdgeType?>>>()
        val visited = mutableSetOf(fromId)
        queue.add(listOf(fromId to null))

        while (queue.isNotEmpty()) {
            val path = queue.removeFirst()
            val currentId = path.last().first
            if (currentId == toId) {
                return interpretPath(path, byId, from, to, ancestorId, ancestorGu, ancestorEn, genDiff)
            }
            for (step in graph[currentId].orEmpty()) {
                if (visited.add(step.targetId)) {
                    queue.add(path + (step.targetId to step.edge))
                }
            }
        }

        // Strict accuracy rule: NEVER guess a relationship if no verified path exists in the database
        return notConnected(genDiff, fromGu, toGu, fromEn, toEn)
    }

    /**
     * Returns all members in the same generation as [referenceMemberId] (brothers, sisters,
     * cousins, in-law peers) with their exact computed Gujarati & English relationship titles.
     */
    fun findSameGenerationPeers(
        members: List<FamilyMember>,
        referenceMemberId: String,
        language: AppLanguage
    ): List<SameGenerationPeer> {
        if (referenceMemberId.isBlank() || members.isEmpty()) return emptyList()
        val normalized = FamilyLineageEngine.recalculateAll(members)
        val ref = normalized.firstOrNull { it.id == referenceMemberId } ?: return emptyList()

        return normalized
            .filter { it.id != ref.id && it.generation == ref.generation && it.id != ref.spouseId && ref.id != it.spouseId }
            .map { candidate ->
                val rel = findRelationship(normalized, ref.id, candidate.id, language)
                val isSibling = (ref.fatherId.isNotBlank() && ref.fatherId == candidate.fatherId) ||
                    (ref.motherId.isNotBlank() && ref.motherId == candidate.motherId)
                val relGu = if (rel.connected) {
                    rel.gujaratiTitle
                } else {
                    if (isFemale(candidate)) "પિતરાઈ બહેન (સમપેઢી)" else "પિતરાઈ ભાઈ (સમપેઢી)"
                }
                val relEn = if (rel.connected) {
                    rel.englishTitle
                } else {
                    if (isFemale(candidate)) "Cousin Sister (Same Gen)" else "Cousin Brother (Same Gen)"
                }
                SameGenerationPeer(
                    member = candidate,
                    relationGu = relGu,
                    relationEn = relEn,
                    isDirectSibling = isSibling
                )
            }
            .sortedWith(
                compareByDescending<SameGenerationPeer> { it.isDirectSibling }
                    .thenBy { it.member.branchName }
                    .thenBy { it.member.displayName(language) }
            )
    }

    /**
     * Returns the immediate family circle for [referenceMemberId]:
     * Parents (માતા-પિતા), Spouse (જીવનસાથી), Siblings (ભાઈ-બહેન), and Children (સંતાનો).
     */
    fun findImmediateFamilyCircle(
        members: List<FamilyMember>,
        referenceMemberId: String,
        language: AppLanguage
    ): List<ImmediateFamilyMember> {
        if (referenceMemberId.isBlank() || members.isEmpty()) return emptyList()
        val normalized = FamilyLineageEngine.recalculateAll(members)
        val byId = normalized.associateBy { it.id }
        val ref = byId[referenceMemberId] ?: return emptyList()

        val result = mutableListOf<ImmediateFamilyMember>()
        val seenIds = mutableSetOf(ref.id)

        fun addIfPresent(member: FamilyMember?, gu: String, en: String, group: String) {
            if (member != null && seenIds.add(member.id)) {
                result.add(ImmediateFamilyMember(member = member, relationGu = gu, relationEn = en, groupKey = group))
            }
        }

        // 1. Parents
        addIfPresent(byId[ref.fatherId], "પિતા", "Father", "PARENT")
        addIfPresent(byId[ref.motherId], "માતા", "Mother", "PARENT")

        // 2. Spouse
        val spouse = byId[ref.spouseId] ?: normalized.firstOrNull { it.spouseId == ref.id }
        if (spouse != null) {
            val spGu = if (isFemale(spouse)) "પત્ની (જીવનસાથી)" else "પતિ (જીવનસાથી)"
            val spEn = if (isFemale(spouse)) "Wife (Spouse)" else "Husband (Spouse)"
            addIfPresent(spouse, spGu, spEn, "SPOUSE")
        }

        // 3. Siblings (same father or same mother, or explicit SiblingEntry links), sorted Elder -> Younger
        val directSiblings = normalized.filter { cand ->
            cand.id != ref.id && (
                (ref.fatherId.isNotBlank() && cand.fatherId == ref.fatherId) ||
                    (ref.motherId.isNotBlank() && cand.motherId == ref.motherId)
                )
        }
        val refExplicitByTarget = MemberRelationshipNotes.resolveSiblings(ref)
            .filter { it.memberId.isNotBlank() }
            .associateBy { it.memberId }
        val combinedSiblings = (directSiblings + normalized.filter { it.id in refExplicitByTarget && it.id != ref.id })
            .distinctBy { it.id }

        FamilyTreeGraphBuilder.sortMembersBySeniority(combinedSiblings, normalized)
            .forEach { sib ->
                val cmp = compareBirthOrder(ref, sib)
                val explicitEntry = refExplicitByTarget[sib.id]
                val isOlder = when {
                    cmp != null && cmp != 0 -> cmp > 0
                    explicitEntry != null -> explicitEntry.isElderRelation()
                    else -> null
                }
                val (gu, en) = when {
                    isFemale(sib) && isOlder == true -> "મોટી બહેન" to "Elder Sister"
                    isFemale(sib) && isOlder == false -> "નાની બહેન" to "Younger Sister"
                    isFemale(sib) -> "બહેન" to "Sister"
                    isOlder == true -> "મોટાભાઈ" to "Elder Brother"
                    isOlder == false -> "નાનાભાઈ" to "Younger Brother"
                    else -> "ભાઈ" to "Brother"
                }
                addIfPresent(sib, gu, en, "SIBLING")
            }

        // 4. Children, sorted Elder -> Younger
        val children = normalized.filter { cand -> cand.fatherId == ref.id || cand.motherId == ref.id }
        FamilyTreeGraphBuilder.sortMembersBySeniority(children, normalized)
            .forEach { child ->
                val gu = if (isFemale(child)) "પુત્રી" else "પુત્ર"
                val en = if (isFemale(child)) "Daughter" else "Son"
                addIfPresent(child, gu, en, "CHILD")
            }

        return result
    }

    private fun findNearestCommonAncestor(
        a: FamilyMember,
        b: FamilyMember,
        byId: Map<String, FamilyMember>
    ): FamilyMember? {
        fun ancestorDistances(start: FamilyMember): Map<String, Int> {
            val dist = mutableMapOf<String, Int>()
            val queue = ArrayDeque<Pair<String, Int>>()
            queue.add(start.id to 0)
            dist[start.id] = 0
            while (queue.isNotEmpty()) {
                val (currId, d) = queue.removeFirst()
                val curr = byId[currId] ?: continue
                listOf(curr.fatherId, curr.motherId)
                    .filter { it.isNotBlank() && byId.containsKey(it) }
                    .forEach { parentId ->
                        if (!dist.containsKey(parentId)) {
                            dist[parentId] = d + 1
                            queue.add(parentId to (d + 1))
                        }
                    }
            }
            return dist
        }

        val distA = ancestorDistances(a)
        val distB = ancestorDistances(b)
        val commonIds = distA.keys.intersect(distB.keys)
        if (commonIds.isEmpty()) return null
        val bestId = commonIds.minByOrNull { id -> (distA[id] ?: 999) + (distB[id] ?: 999) }
        return bestId?.let { byId[it] }
    }

    private fun interpretPath(
        path: List<Pair<String, EdgeType?>>,
        byId: Map<String, FamilyMember>,
        from: FamilyMember,
        target: FamilyMember,
        ancestorId: String?,
        ancestorGu: String?,
        ancestorEn: String?,
        genDiff: Int
    ): RelationshipResult {
        val edges = path.drop(1).mapNotNull { it.second }
        val targetFemale = isFemale(target)
        val fromFemale = isFemale(from)

        val (guTitle, enTitle, toneOverride) = when (edges) {
            // Grandparents
            listOf(EdgeType.FATHER, EdgeType.FATHER) ->
                Triple("દાદા", "Paternal Grandfather", EtiquetteTone.ELDER)
            listOf(EdgeType.FATHER, EdgeType.MOTHER) ->
                Triple("દાદી", "Paternal Grandmother", EtiquetteTone.ELDER)
            listOf(EdgeType.MOTHER, EdgeType.FATHER) ->
                Triple("નાના", "Maternal Grandfather", EtiquetteTone.ELDER)
            listOf(EdgeType.MOTHER, EdgeType.MOTHER) ->
                Triple("નાની", "Maternal Grandmother", EtiquetteTone.ELDER)

            // Great-grandparents
            listOf(EdgeType.FATHER, EdgeType.FATHER, EdgeType.FATHER) ->
                Triple("પરદાદા", "Paternal Great-Grandfather", EtiquetteTone.ELDER)
            listOf(EdgeType.FATHER, EdgeType.FATHER, EdgeType.MOTHER) ->
                Triple("પરદાદી", "Paternal Great-Grandmother", EtiquetteTone.ELDER)
            listOf(EdgeType.MOTHER, EdgeType.FATHER, EdgeType.FATHER),
            listOf(EdgeType.MOTHER, EdgeType.MOTHER, EdgeType.FATHER) ->
                Triple("પરનાના", "Maternal Great-Grandfather", EtiquetteTone.ELDER)
            listOf(EdgeType.MOTHER, EdgeType.FATHER, EdgeType.MOTHER),
            listOf(EdgeType.MOTHER, EdgeType.MOTHER, EdgeType.MOTHER) ->
                Triple("પરનાની", "Maternal Great-Grandmother", EtiquetteTone.ELDER)

            // Grandchildren
            listOf(EdgeType.CHILD, EdgeType.CHILD) -> {
                val midChild = path.getOrNull(1)?.first?.let { byId[it] }
                val isDaughtersChild = midChild != null && isFemale(midChild)
                val gu = when {
                    isDaughtersChild && targetFemale -> "દોહિત્રી"
                    isDaughtersChild -> "દોહિત્ર"
                    targetFemale -> "પૌત્રી"
                    else -> "પૌત્ર"
                }
                val en = if (targetFemale) "Granddaughter" else "Grandson"
                Triple(gu, en, EtiquetteTone.YOUNGER)
            }

            // Great-grandchildren (પરપૌત્ર / પરપૌત્રી / પરદોહિત્ર)
            listOf(EdgeType.CHILD, EdgeType.CHILD, EdgeType.CHILD) -> {
                val firstChild = path.getOrNull(1)?.first?.let { byId[it] }
                val isDaughterLine = firstChild != null && isFemale(firstChild)
                val gu = when {
                    isDaughterLine && targetFemale -> "પરદોહિત્રી"
                    isDaughterLine -> "પરદોહિત્ર"
                    targetFemale -> "પરપૌત્રી"
                    else -> "પરપૌત્ર"
                }
                val en = if (targetFemale) "Great-Granddaughter" else "Great-Grandson"
                Triple(gu, en, EtiquetteTone.YOUNGER)
            }

            // Father's siblings: મોટા બાપા / કાકા / ફોઈ
            listOf(EdgeType.FATHER, EdgeType.FATHER, EdgeType.CHILD),
            listOf(EdgeType.FATHER, EdgeType.MOTHER, EdgeType.CHILD) -> {
                if (targetFemale) {
                    Triple("ફોઈ", "Paternal Aunt (Foi)", EtiquetteTone.ELDER)
                } else {
                    val father = path.getOrNull(1)?.first?.let { byId[it] }
                    val cmp = father?.let { compareBirthOrder(it, target) }
                    when {
                        cmp != null && cmp > 0 -> Triple("મોટા બાપા", "Elder Paternal Uncle", EtiquetteTone.ELDER)
                        cmp != null && cmp < 0 -> Triple("કાકા", "Paternal Uncle (Kaka)", EtiquetteTone.ELDER)
                        else -> Triple("કાકા / મોટા બાપા", "Paternal Uncle", EtiquetteTone.ELDER)
                    }
                }
            }

            // Father's sibling's spouse: મોટી બા / કાકી / ફુઆ
            listOf(EdgeType.FATHER, EdgeType.FATHER, EdgeType.CHILD, EdgeType.SPOUSE),
            listOf(EdgeType.FATHER, EdgeType.MOTHER, EdgeType.CHILD, EdgeType.SPOUSE) -> {
                val fatherSibling = path.getOrNull(3)?.first?.let { byId[it] }
                if (fatherSibling != null && isFemale(fatherSibling)) {
                    Triple("ફુઆ", "Paternal Aunt's Husband (Fua)", EtiquetteTone.ELDER)
                } else {
                    val father = path.getOrNull(1)?.first?.let { byId[it] }
                    val cmp = if (father != null && fatherSibling != null) compareBirthOrder(father, fatherSibling) else null
                    when {
                        cmp != null && cmp > 0 -> Triple("મોટી બા", "Elder Paternal Aunt (Moti Ba)", EtiquetteTone.ELDER)
                        cmp != null && cmp < 0 -> Triple("કાકી", "Paternal Aunt (Kaki)", EtiquetteTone.ELDER)
                        else -> Triple("કાકી / મોટી બા", "Paternal Aunt (Kaki)", EtiquetteTone.ELDER)
                    }
                }
            }

            // Mother's siblings: મામા / માસી
            listOf(EdgeType.MOTHER, EdgeType.FATHER, EdgeType.CHILD),
            listOf(EdgeType.MOTHER, EdgeType.MOTHER, EdgeType.CHILD) -> {
                if (targetFemale) {
                    Triple("માસી", "Maternal Aunt (Masi)", EtiquetteTone.ELDER)
                } else {
                    Triple("મામા", "Maternal Uncle (Mama)", EtiquetteTone.ELDER)
                }
            }

            // Mother's sibling's spouse: મામી / માસા
            listOf(EdgeType.MOTHER, EdgeType.FATHER, EdgeType.CHILD, EdgeType.SPOUSE),
            listOf(EdgeType.MOTHER, EdgeType.MOTHER, EdgeType.CHILD, EdgeType.SPOUSE) -> {
                val momSibling = path.getOrNull(3)?.first?.let { byId[it] }
                if (momSibling != null && isFemale(momSibling)) {
                    Triple("માસા", "Maternal Aunt's Husband (Masa)", EtiquetteTone.ELDER)
                } else {
                    Triple("મામી", "Maternal Uncle's Wife (Mami)", EtiquetteTone.ELDER)
                }
            }

            // Sibling's spouse: ભાભી / બનેવી
            listOf(EdgeType.FATHER, EdgeType.CHILD, EdgeType.SPOUSE),
            listOf(EdgeType.MOTHER, EdgeType.CHILD, EdgeType.SPOUSE) -> {
                val sibling = path.getOrNull(2)?.first?.let { byId[it] }
                if (targetFemale) {
                    val cmp = sibling?.let { compareBirthOrder(from, it) }
                    val tone = if (cmp != null && cmp < 0) EtiquetteTone.YOUNGER else EtiquetteTone.ELDER
                    Triple("ભાભી", "Sister-in-law (Bhabhi)", tone)
                } else {
                    Triple("બનેવી", "Brother-in-law (Banevi)", EtiquetteTone.PEER)
                }
            }

            // Sibling's children: ભત્રીજો / ભત્રીજી / ભાણેજ / ભાણેજી
            listOf(EdgeType.FATHER, EdgeType.CHILD, EdgeType.CHILD),
            listOf(EdgeType.MOTHER, EdgeType.CHILD, EdgeType.CHILD) -> {
                val sibling = path.getOrNull(2)?.first?.let { byId[it] }
                val isSistersChild = sibling != null && isFemale(sibling)
                val gu = when {
                    isSistersChild && targetFemale -> "ભાણેજી"
                    isSistersChild -> "ભાણેજ"
                    targetFemale -> "ભત્રીજી"
                    else -> "ભત્રીજો"
                }
                val en = if (targetFemale) "Niece" else "Nephew"
                Triple(gu, en, EtiquetteTone.YOUNGER)
            }

            // Spouse's sibling's children (દિયર/જેઠ/સાળા ના સંતાન -> ભત્રીજો/ભત્રીજી, નણંદ/સાળી ના સંતાન -> ભાણેજ/ભાણેજી)
            listOf(EdgeType.SPOUSE, EdgeType.FATHER, EdgeType.CHILD, EdgeType.CHILD),
            listOf(EdgeType.SPOUSE, EdgeType.MOTHER, EdgeType.CHILD, EdgeType.CHILD) -> {
                val spSibling = path.getOrNull(3)?.first?.let { byId[it] }
                val viaSister = spSibling != null && isFemale(spSibling)
                val gu = when {
                    viaSister && targetFemale -> "ભાણેજી"
                    viaSister -> "ભાણેજ"
                    targetFemale -> "ભત્રીજી"
                    else -> "ભત્રીજો"
                }
                val en = if (targetFemale) "Niece" else "Nephew"
                Triple(gu, en, EtiquetteTone.YOUNGER)
            }

            // Parents-in-law & Grandparents-in-law
            listOf(EdgeType.SPOUSE, EdgeType.FATHER) ->
                Triple("સસરા", "Father-in-law", EtiquetteTone.ELDER)
            listOf(EdgeType.SPOUSE, EdgeType.MOTHER) ->
                Triple("સાસુ", "Mother-in-law", EtiquetteTone.ELDER)
            listOf(EdgeType.SPOUSE, EdgeType.FATHER, EdgeType.FATHER) ->
                Triple("દાદા સસરા", "Grandfather-in-law", EtiquetteTone.ELDER)
            listOf(EdgeType.SPOUSE, EdgeType.FATHER, EdgeType.MOTHER) ->
                Triple("દાદી સાસુ", "Grandmother-in-law", EtiquetteTone.ELDER)

            // Spouse's siblings: જેઠ / દિયર / નણંદ / સાળો / સાળી
            listOf(EdgeType.SPOUSE, EdgeType.FATHER, EdgeType.CHILD),
            listOf(EdgeType.SPOUSE, EdgeType.MOTHER, EdgeType.CHILD) -> {
                val spouse = path.getOrNull(1)?.first?.let { byId[it] }
                when {
                    fromFemale && !targetFemale -> {
                        val cmp = spouse?.let { compareBirthOrder(it, target) }
                        when {
                            cmp != null && cmp > 0 -> Triple("જેઠ", "Husband's Elder Brother (Jeth)", EtiquetteTone.ELDER)
                            cmp != null && cmp < 0 -> Triple("દિયર", "Husband's Younger Brother (Diyar)", EtiquetteTone.YOUNGER)
                            else -> Triple("દિયર / જેઠ", "Husband's Brother (Diyar / Jeth)", EtiquetteTone.PEER)
                        }
                    }
                    fromFemale && targetFemale ->
                        Triple("નણંદ", "Husband's Sister (Nanand)", EtiquetteTone.PEER)
                    !fromFemale && targetFemale ->
                        Triple("સાળી", "Wife's Sister (Sali)", EtiquetteTone.PEER)
                    else ->
                        Triple("સાળો", "Wife's Brother (Salo)", EtiquetteTone.PEER)
                }
            }

            // Spouse's sibling's spouse: જેઠાણી / દેરાણી / નણંદોઈ / સાઢુભાઈ
            listOf(EdgeType.SPOUSE, EdgeType.FATHER, EdgeType.CHILD, EdgeType.SPOUSE),
            listOf(EdgeType.SPOUSE, EdgeType.MOTHER, EdgeType.CHILD, EdgeType.SPOUSE) -> {
                val spouse = path.getOrNull(1)?.first?.let { byId[it] }
                val spouseSibling = path.getOrNull(3)?.first?.let { byId[it] }
                when {
                    fromFemale && targetFemale && spouse != null && spouseSibling != null -> {
                        val cmp = compareBirthOrder(spouse, spouseSibling)
                        when {
                            cmp != null && cmp > 0 -> Triple("જેઠાણી", "Elder Co-Sister (Jethani)", EtiquetteTone.ELDER)
                            cmp != null && cmp < 0 -> Triple("દેરાણી", "Younger Co-Sister (Derani)", EtiquetteTone.YOUNGER)
                            else -> Triple("જેઠાણી / દેરાણી", "Co-Sister (Jethani / Derani)", EtiquetteTone.PEER)
                        }
                    }
                    fromFemale && !targetFemale && spouseSibling != null && isFemale(spouseSibling) ->
                        Triple("નણંદોઈ", "Husband's Sister's Husband (Nanandoi)", EtiquetteTone.PEER)
                    !fromFemale && !targetFemale && spouseSibling != null && isFemale(spouseSibling) ->
                        Triple("સાઢુભાઈ", "Co-Brother-in-law (Sadhu)", EtiquetteTone.PEER)
                    else ->
                        Triple("સગા-સંબંધી (સાસરિયાં)", "In-law Relative", EtiquetteTone.PEER)
                }
            }

            // Child's spouse: પુત્રવધૂ / જમાઈ
            listOf(EdgeType.CHILD, EdgeType.SPOUSE) -> {
                if (targetFemale) {
                    Triple("પુત્રવધૂ", "Daughter-in-law", EtiquetteTone.YOUNGER)
                } else {
                    Triple("જમાઈ", "Son-in-law", EtiquetteTone.YOUNGER)
                }
            }

            // Grandchild's spouse: પૌત્રવધૂ / પૌત્રી-જમાઈ
            listOf(EdgeType.CHILD, EdgeType.CHILD, EdgeType.SPOUSE) -> {
                if (targetFemale) {
                    Triple("પૌત્રવધૂ", "Grandson's Wife", EtiquetteTone.YOUNGER)
                } else {
                    Triple("પૌત્રી જમાઈ", "Granddaughter's Husband", EtiquetteTone.YOUNGER)
                }
            }

            // Vevai / Vevan (વેવાઈ / વેવાણ): Child's Spouse's Father / Mother
            listOf(EdgeType.CHILD, EdgeType.SPOUSE, EdgeType.FATHER) ->
                Triple("વેવાઈ", "Child's Father-in-law (Vevai)", EtiquetteTone.PEER)
            listOf(EdgeType.CHILD, EdgeType.SPOUSE, EdgeType.MOTHER) ->
                Triple("વેવાણ", "Child's Mother-in-law (Vevan)", EtiquetteTone.PEER)

            else -> {
                val upCount = edges.count { it == EdgeType.FATHER || it == EdgeType.MOTHER }
                val downCount = edges.count { it == EdgeType.CHILD }
                val spouseCount = edges.count { it == EdgeType.SPOUSE }
                when {
                    upCount >= 4 && downCount == 0 && spouseCount == 0 -> {
                        val gu = if (targetFemale) "વડદાદી (${upCount}મી પેઢી)" else "વડદાદા (${upCount}મી પેઢી)"
                        val en = if (targetFemale) "Great-Ancestor Grandmother" else "Great-Ancestor Grandfather"
                        Triple(gu, en, EtiquetteTone.ELDER)
                    }
                    downCount >= 4 && upCount == 0 && spouseCount == 0 -> {
                        val gu = if (targetFemale) "વડપૌત્રી" else "વડપૌત્ર"
                        val en = if (targetFemale) "Great-Granddescendant (Female)" else "Great-Granddescendant (Male)"
                        Triple(gu, en, EtiquetteTone.YOUNGER)
                    }
                    upCount == 2 && downCount == 2 && spouseCount == 0 -> {
                        val gu = if (targetFemale) "પિતરાઈ બહેન" else "પિતરાઈ ભાઈ"
                        val en = if (targetFemale) "Cousin Sister" else "Cousin Brother"
                        Triple(gu, en, EtiquetteTone.PEER)
                    }
                    upCount == 2 && downCount == 2 && spouseCount == 1 && edges.last() == EdgeType.SPOUSE -> {
                        val gu = if (targetFemale) "પિતરાઈ ભાભી" else "પિતરાઈ બનેવી"
                        val en = if (targetFemale) "Cousin's Wife (Bhabhi)" else "Cousin's Husband"
                        Triple(gu, en, EtiquetteTone.PEER)
                    }
                    upCount == 2 && downCount == 3 && spouseCount == 0 -> {
                        val gu = if (targetFemale) "પિતરાઈ ભત્રીજી / ભાણેજી" else "પિતરાઈ ભત્રીજો / ભાણેજ"
                        val en = if (targetFemale) "Cousin's Daughter (Niece)" else "Cousin's Son (Nephew)"
                        Triple(gu, en, EtiquetteTone.YOUNGER)
                    }
                    upCount == 3 && downCount == 2 && spouseCount == 0 -> {
                        val gu = if (targetFemale) "ફોઈ / કાકી (પિતરાઈ પક્ષ)" else "કાકા / મોટા બાપા (પિતરાઈ પક્ષ)"
                        val en = if (targetFemale) "First Cousin Once Removed (Elder)" else "First Cousin Once Removed (Elder)"
                        Triple(gu, en, EtiquetteTone.ELDER)
                    }
                    upCount == 3 && downCount == 3 && spouseCount == 0 -> {
                        val gu = if (targetFemale) "દૂરના પિતરાઈ બહેન" else "દૂરના પિતરાઈ ભાઈ"
                        val en = if (targetFemale) "Second Cousin Sister" else "Second Cousin Brother"
                        Triple(gu, en, EtiquetteTone.PEER)
                    }
                    else -> {
                        val tone = when {
                            target.generation < from.generation -> EtiquetteTone.ELDER
                            target.generation > from.generation -> EtiquetteTone.YOUNGER
                            else -> EtiquetteTone.PEER
                        }
                        Triple("પરિવારજન (${edges.size} કડી)", "Family Relative (${edges.size} steps)", tone)
                    }
                }
            }
        }

        // If common ancestor wasn't found via parent-only BFS (e.g., in-law path), find highest-gen member in path
        val effectiveAncestorId = ancestorId ?: path
            .mapNotNull { byId[it.first] }
            .minByOrNull { it.generation }
            ?.takeIf { it.id != from.id && it.id != target.id }
            ?.id
        val effAncGu = ancestorGu ?: effectiveAncestorId?.let { byId[it]?.displayName(AppLanguage.GUJARATI) }
        val effAncEn = ancestorEn ?: effectiveAncestorId?.let { byId[it]?.displayName(AppLanguage.ENGLISH) }

        return buildConnectedResult(
            from = from,
            to = target,
            guTitle = guTitle,
            enTitle = enTitle,
            rawPath = path,
            byId = byId,
            commonAncestorId = effectiveAncestorId,
            ancestorGu = effAncGu,
            ancestorEn = effAncEn,
            genDiff = genDiff,
            toneOverride = toneOverride
        )
    }

    private fun buildConnectedResult(
        from: FamilyMember,
        to: FamilyMember,
        guTitle: String,
        enTitle: String,
        rawPath: List<Pair<String, EdgeType?>>,
        byId: Map<String, FamilyMember>,
        commonAncestorId: String?,
        ancestorGu: String?,
        ancestorEn: String?,
        genDiff: Int,
        toneOverride: EtiquetteTone? = null
    ): RelationshipResult {
        val fromGu = from.displayName(AppLanguage.GUJARATI)
        val toGu = to.displayName(AppLanguage.GUJARATI)
        val fromEn = from.displayName(AppLanguage.ENGLISH)
        val toEn = to.displayName(AppLanguage.ENGLISH)

        val tone = toneOverride ?: when {
            to.generation < from.generation -> EtiquetteTone.ELDER
            to.generation > from.generation -> EtiquetteTone.YOUNGER
            else -> EtiquetteTone.PEER
        }

        val (etiquetteGu, etiquetteEn) = when (tone) {
            EtiquetteTone.ELDER ->
                "વડીલ સંબંધ • મળતી વખતે પગે લાગવું / જય શ્રી કૃષ્ણ કહેવું યોગ્ય રહેશે" to
                    "Elder Relative • Touching feet or greeting with 'Jai Shri Krishna' is respectful."
            EtiquetteTone.YOUNGER ->
                "નાના સંબંધ • સ્નેહ અને આશીર્વાદ આપવા" to
                    "Younger Relative • Offer affection, warmth, and blessings."
            EtiquetteTone.SPOUSE ->
                "જીવનસાથી સંબંધ • પરસ્પર પ્રેમ, આદર અને સાથ નિભાવવો" to
                    "Life Partner • Cherish with mutual love, respect, and companionship."
            EtiquetteTone.PEER ->
                "સમવયસ્ક સંબંધ • પ્રેમથી જય શ્રી કૃષ્ણ કહીને સ્નેહ જાળવવો" to
                    "Same Generation • Greet warmly with 'Jai Shri Krishna' and respect."
        }

        val steps = rawPath.mapNotNull { (id, edge) ->
            val m = byId[id] ?: return@mapNotNull null
            val (edgeGu, edgeEn) = when (edge) {
                EdgeType.FATHER -> "પિતા" to "Father"
                EdgeType.MOTHER -> "માતા" to "Mother"
                EdgeType.CHILD -> if (isFemale(m)) "પુત્રી" to "Daughter" else "પુત્ર" to "Son"
                EdgeType.SPOUSE -> if (isFemale(m)) "પત્ની" to "Wife" else "પતિ" to "Husband"
                null -> "" to ""
            }
            RelationshipPathStep(
                member = m,
                isCommonAncestor = commonAncestorId != null && m.id == commonAncestorId && rawPath.size >= 3,
                incomingEdgeGu = edgeGu,
                incomingEdgeEn = edgeEn
            )
        }

        val guChain = steps.joinToString(" → ") { it.member.displayName(AppLanguage.GUJARATI) }
        val enChain = steps.joinToString(" → ") { it.member.displayName(AppLanguage.ENGLISH) }

        return RelationshipResult(
            connected = true,
            gujaratiTitle = guTitle,
            englishTitle = enTitle,
            gujaratiSentence = "$toGu એ $fromGu ના $guTitle થાય.",
            englishSentence = "$toEn is $fromEn's $enTitle.",
            gujaratiPath = guChain,
            englishPath = enChain,
            commonAncestorGu = ancestorGu,
            commonAncestorEn = ancestorEn,
            commonAncestorId = commonAncestorId,
            generationDifference = genDiff,
            etiquetteGu = etiquetteGu,
            etiquetteEn = etiquetteEn,
            etiquetteTone = tone,
            pathSteps = steps,
            pathMemberIds = steps.map { it.member.id }.toSet(),
            fromMemberNameGu = fromGu,
            toMemberNameGu = toGu,
            fromMemberNameEn = fromEn,
            toMemberNameEn = toEn
        )
    }

    private fun isFemale(member: FamilyMember): Boolean =
        member.gender.equals("FEMALE", ignoreCase = true)

    /**
     * Compares birth order of [reference] vs [other].
     * Returns > 0 if [other] is OLDER than [reference], < 0 if [other] is YOUNGER, or null if unknown.
     */
    private fun compareBirthOrder(reference: FamilyMember, other: FamilyMember): Int? {
        val refKey = parseSortableBirthKey(reference.birthDate) ?: return null
        val otherKey = parseSortableBirthKey(other.birthDate) ?: return null
        return refKey.compareTo(otherKey) // Smaller YYYYMMDD = older; if otherKey < refKey => > 0 (other is older)
    }

    private fun parseSortableBirthKey(raw: String): Int? {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return null
        val nums = Regex("\\d+").findAll(cleaned).mapNotNull { it.value.toIntOrNull() }.toList()
        if (nums.isEmpty()) return null
        return when {
            nums.size >= 3 && nums[0] in 1800..2100 ->
                nums[0] * 10000 + nums[1].coerceIn(1, 12) * 100 + nums[2].coerceIn(1, 31)
            nums.size >= 3 && nums[2] in 1800..2100 ->
                nums[2] * 10000 + nums[1].coerceIn(1, 12) * 100 + nums[0].coerceIn(1, 31)
            else -> nums.firstOrNull { it in 1800..2100 }?.let { it * 10000 }
        }
    }

    private fun notConnected(
        genDiff: Int = 0,
        fromGu: String = "",
        toGu: String = "",
        fromEn: String = "",
        toEn: String = ""
    ): RelationshipResult = RelationshipResult(
        connected = false,
        gujaratiTitle = NOT_AVAILABLE_GU,
        englishTitle = NOT_AVAILABLE_EN,
        gujaratiSentence = NOT_AVAILABLE_GU,
        englishSentence = NOT_AVAILABLE_EN,
        gujaratiPath = "સભ્યોની પ્રોફાઇલમાં પિતા, માતા અથવા જીવનસાથી લિંક કરવાથી ચોક્કસ સંબંધ અને સામાન્ય પૂર્વજ દેખાશે.",
        englishPath = "Link father, mother, or spouse in member profiles to compute exact kinship and common ancestor.",
        commonAncestorGu = null,
        commonAncestorEn = null,
        generationDifference = genDiff,
        fromMemberNameGu = fromGu,
        toMemberNameGu = toGu,
        fromMemberNameEn = fromEn,
        toMemberNameEn = toEn
    )
}

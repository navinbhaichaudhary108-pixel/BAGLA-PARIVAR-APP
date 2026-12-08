package com.example.domain

import com.example.data.AppLanguage
import com.example.data.FamilyMember
import kotlin.math.abs

data class RelationshipResult(
    val connected: Boolean,
    val gujaratiTitle: String,
    val englishTitle: String,
    val gujaratiPath: String,
    val englishPath: String,
    val commonAncestorGu: String? = null,
    val commonAncestorEn: String? = null,
    val generationDifference: Int = 0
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

        if (fromId == toId) {
            return RelationshipResult(
                connected = true,
                gujaratiTitle = "પોતે જ (સમાન સભ્ય)",
                englishTitle = "Same Person",
                gujaratiPath = "બંને જગ્યાએ એક જ સભ્ય પસંદ કરેલ છે.",
                englishPath = "Both selections point to the same family member.",
                generationDifference = 0
            )
        }
        val from = byId[fromId] ?: return notConnected()
        val to = byId[toId] ?: return notConnected()
        val genDiff = abs(from.generation - to.generation).toInt()
        val commonAncestor = findNearestCommonAncestor(from, to, byId)
        val ancestorGu = commonAncestor?.displayName(AppLanguage.GUJARATI)
        val ancestorEn = commonAncestor?.displayName(AppLanguage.ENGLISH)

        // Direct checks first for crystal-clear Gujarati kinship labels
        if (from.spouseId == to.id || to.spouseId == from.id) {
            val gu = if (to.gender == "FEMALE") "પત્ની (જીવનસાથી)" else "પતિ (જીવનસાથી)"
            val en = if (to.gender == "FEMALE") "Wife (Spouse)" else "Husband (Spouse)"
            return RelationshipResult(
                connected = true,
                gujaratiTitle = gu,
                englishTitle = en,
                gujaratiPath = "${from.displayName(AppLanguage.GUJARATI)} → $gu → ${to.displayName(AppLanguage.GUJARATI)}",
                englishPath = "${from.displayName(AppLanguage.ENGLISH)} → $en → ${to.displayName(AppLanguage.ENGLISH)}",
                commonAncestorGu = ancestorGu,
                commonAncestorEn = ancestorEn,
                generationDifference = genDiff
            )
        }
        if (from.fatherId == to.id) {
            return RelationshipResult(
                connected = true,
                gujaratiTitle = "પિતા",
                englishTitle = "Father",
                gujaratiPath = "${from.displayName(AppLanguage.GUJARATI)} → પિતા → ${to.displayName(AppLanguage.GUJARATI)}",
                englishPath = "${from.displayName(AppLanguage.ENGLISH)} → Father → ${to.displayName(AppLanguage.ENGLISH)}",
                commonAncestorGu = to.displayName(AppLanguage.GUJARATI),
                commonAncestorEn = to.displayName(AppLanguage.ENGLISH),
                generationDifference = genDiff
            )
        }
        if (from.motherId == to.id) {
            return RelationshipResult(
                connected = true,
                gujaratiTitle = "માતા",
                englishTitle = "Mother",
                gujaratiPath = "${from.displayName(AppLanguage.GUJARATI)} → માતા → ${to.displayName(AppLanguage.GUJARATI)}",
                englishPath = "${from.displayName(AppLanguage.ENGLISH)} → Mother → ${to.displayName(AppLanguage.ENGLISH)}",
                commonAncestorGu = to.displayName(AppLanguage.GUJARATI),
                commonAncestorEn = to.displayName(AppLanguage.ENGLISH),
                generationDifference = genDiff
            )
        }
        if (to.fatherId == from.id || to.motherId == from.id) {
            val gu = if (to.gender == "FEMALE") "પુત્રી" else "પુત્ર"
            val en = if (to.gender == "FEMALE") "Daughter" else "Son"
            return RelationshipResult(
                connected = true,
                gujaratiTitle = gu,
                englishTitle = en,
                gujaratiPath = "${from.displayName(AppLanguage.GUJARATI)} → $gu → ${to.displayName(AppLanguage.GUJARATI)}",
                englishPath = "${from.displayName(AppLanguage.ENGLISH)} → $en → ${to.displayName(AppLanguage.ENGLISH)}",
                commonAncestorGu = from.displayName(AppLanguage.GUJARATI),
                commonAncestorEn = from.displayName(AppLanguage.ENGLISH),
                generationDifference = genDiff
            )
        }
        // Siblings check
        val shareFather = from.fatherId.isNotBlank() && from.fatherId == to.fatherId
        val shareMother = from.motherId.isNotBlank() && from.motherId == to.motherId
        if (shareFather || shareMother) {
            val gu = if (to.gender == "FEMALE") "બહેન" else "ભાઈ"
            val en = if (to.gender == "FEMALE") "Sister" else "Brother"
            return RelationshipResult(
                connected = true,
                gujaratiTitle = gu,
                englishTitle = en,
                gujaratiPath = "${from.displayName(AppLanguage.GUJARATI)} → $gu → ${to.displayName(AppLanguage.GUJARATI)}",
                englishPath = "${from.displayName(AppLanguage.ENGLISH)} → $en → ${to.displayName(AppLanguage.ENGLISH)}",
                commonAncestorGu = ancestorGu,
                commonAncestorEn = ancestorEn,
                generationDifference = genDiff
            )
        }

        // Build adjacency list for BFS traversal over verified database relationships ONLY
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
                return interpretPath(path, byId, to, ancestorGu, ancestorEn, genDiff)
            }
            for (step in graph[currentId].orEmpty()) {
                if (visited.add(step.targetId)) {
                    queue.add(path + (step.targetId to step.edge))
                }
            }
        }

        // Strict accuracy rule: NEVER guess a relationship if no verified path exists in the database
        return notConnected(genDiff)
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
        target: FamilyMember,
        ancestorGu: String?,
        ancestorEn: String?,
        genDiff: Int
    ): RelationshipResult {
        val edges = path.drop(1).mapNotNull { it.second }
        val (guTitle, enTitle) = when (edges) {
            listOf(EdgeType.FATHER, EdgeType.FATHER) -> "દાદા" to "Paternal Grandfather"
            listOf(EdgeType.FATHER, EdgeType.MOTHER) -> "દાદી" to "Paternal Grandmother"
            listOf(EdgeType.MOTHER, EdgeType.FATHER) -> "નાના" to "Maternal Grandfather"
            listOf(EdgeType.MOTHER, EdgeType.MOTHER) -> "નાની" to "Maternal Grandmother"
            listOf(EdgeType.CHILD, EdgeType.CHILD) ->
                (if (target.gender == "FEMALE") "પૌત્રી / દોહિત્રી" else "પૌત્ર / દોહિત્ર") to
                    (if (target.gender == "FEMALE") "Granddaughter" else "Grandson")
            listOf(EdgeType.FATHER, EdgeType.FATHER, EdgeType.CHILD),
            listOf(EdgeType.FATHER, EdgeType.MOTHER, EdgeType.CHILD) ->
                (if (target.gender == "FEMALE") "ફોઈ" else "કાકા / મોટા પપ્પા") to
                    (if (target.gender == "FEMALE") "Paternal Aunt" else "Paternal Uncle")
            listOf(EdgeType.MOTHER, EdgeType.FATHER, EdgeType.CHILD),
            listOf(EdgeType.MOTHER, EdgeType.MOTHER, EdgeType.CHILD) ->
                (if (target.gender == "FEMALE") "માસી" else "મામા") to
                    (if (target.gender == "FEMALE") "Maternal Aunt" else "Maternal Uncle")
            listOf(EdgeType.FATHER, EdgeType.CHILD, EdgeType.CHILD),
            listOf(EdgeType.MOTHER, EdgeType.CHILD, EdgeType.CHILD) ->
                (if (target.gender == "FEMALE") "ભત્રીજી / ભાણેજ" else "ભત્રીજો / ભાણેજ") to
                    (if (target.gender == "FEMALE") "Niece" else "Nephew")
            listOf(EdgeType.SPOUSE, EdgeType.FATHER) -> "સસરા" to "Father-in-law"
            listOf(EdgeType.SPOUSE, EdgeType.MOTHER) -> "સાસુ" to "Mother-in-law"
            listOf(EdgeType.SPOUSE, EdgeType.FATHER, EdgeType.CHILD),
            listOf(EdgeType.SPOUSE, EdgeType.MOTHER, EdgeType.CHILD) ->
                (if (target.gender == "FEMALE") "સાળી / નણંદ" else "સાળો / દિયર / જેઠ") to
                    (if (target.gender == "FEMALE") "Sister-in-law" else "Brother-in-law")
            listOf(EdgeType.CHILD, EdgeType.SPOUSE) ->
                (if (target.gender == "FEMALE") "પુત્રવધૂ" else "જમાઈ") to
                    (if (target.gender == "FEMALE") "Daughter-in-law" else "Son-in-law")
            else -> {
                if (edges.count { it == EdgeType.FATHER || it == EdgeType.MOTHER } == 2 &&
                    edges.count { it == EdgeType.CHILD } == 2
                ) {
                    "પિતરાઈ ભાઈ / બહેન" to "Cousin"
                } else {
                    "પરિવારજન (${edges.size} કડી)" to "Family Relative (${edges.size} steps)"
                }
            }
        }

        val guChain = path.joinToString(" → ") { (id, _) ->
            byId[id]?.displayName(AppLanguage.GUJARATI).orEmpty()
        }
        val enChain = path.joinToString(" → ") { (id, _) ->
            byId[id]?.displayName(AppLanguage.ENGLISH).orEmpty()
        }
        return RelationshipResult(
            connected = true,
            gujaratiTitle = guTitle,
            englishTitle = enTitle,
            gujaratiPath = guChain,
            englishPath = enChain,
            commonAncestorGu = ancestorGu,
            commonAncestorEn = ancestorEn,
            generationDifference = genDiff
        )
    }

    private fun notConnected(genDiff: Int = 0): RelationshipResult = RelationshipResult(
        connected = false,
        gujaratiTitle = NOT_AVAILABLE_GU,
        englishTitle = NOT_AVAILABLE_EN,
        gujaratiPath = "સભ્યોની પ્રોફાઇલમાં પિતા, માતા અથવા જીવનસાથી લિંક કરવાથી ચોક્કસ સંબંધ અને સામાન્ય પૂર્વજ દેખાશે.",
        englishPath = "Link father, mother, or spouse in member profiles to compute exact kinship and common ancestor.",
        commonAncestorGu = null,
        commonAncestorEn = null,
        generationDifference = genDiff
    )
}

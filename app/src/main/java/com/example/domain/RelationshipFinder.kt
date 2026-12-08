package com.example.domain

import com.example.data.AppLanguage
import com.example.data.FamilyMember

data class RelationshipResult(
    val gujaratiTitle: String,
    val englishTitle: String,
    val gujaratiPath: String,
    val englishPath: String
)

object RelationshipFinder {

    private enum class EdgeType { FATHER, MOTHER, CHILD, SPOUSE }

    private data class Step(val targetId: String, val edge: EdgeType)

    fun findRelationship(
        members: List<FamilyMember>,
        fromId: String,
        toId: String,
        language: AppLanguage
    ): RelationshipResult {
        if (fromId == toId) {
            return RelationshipResult(
                gujaratiTitle = "પોતે જ (સમાન સભ્ય)",
                englishTitle = "Same Person",
                gujaratiPath = "બંને જગ્યાએ એક જ સભ્ય પસંદ કરેલ છે.",
                englishPath = "Both selections point to the same family member."
            )
        }
        val byId = members.associateBy { it.id }
        val from = byId[fromId] ?: return notConnected()
        val to = byId[toId] ?: return notConnected()

        // Direct checks first for crystal-clear Gujarati kinship labels
        if (from.spouseId == to.id || to.spouseId == from.id) {
            val gu = if (to.gender == "FEMALE") "પત્ની (જીવનસાથી)" else "પતિ (જીવનસાથી)"
            val en = if (to.gender == "FEMALE") "Wife (Spouse)" else "Husband (Spouse)"
            return RelationshipResult(gu, en, "${from.displayName(AppLanguage.GUJARATI)} → $gu → ${to.displayName(AppLanguage.GUJARATI)}", "${from.displayName(AppLanguage.ENGLISH)} → $en → ${to.displayName(AppLanguage.ENGLISH)}")
        }
        if (from.fatherId == to.id) {
            return RelationshipResult("પિતા", "Father", "${from.displayName(AppLanguage.GUJARATI)} ના પિતા ${to.displayName(AppLanguage.GUJARATI)} છે.", "${to.displayName(AppLanguage.ENGLISH)} is the Father of ${from.displayName(AppLanguage.ENGLISH)}.")
        }
        if (from.motherId == to.id) {
            return RelationshipResult("માતા", "Mother", "${from.displayName(AppLanguage.GUJARATI)} ના માતા ${to.displayName(AppLanguage.GUJARATI)} છે.", "${to.displayName(AppLanguage.ENGLISH)} is the Mother of ${from.displayName(AppLanguage.ENGLISH)}.")
        }
        if (to.fatherId == from.id || to.motherId == from.id) {
            val gu = if (to.gender == "FEMALE") "પુત્રી" else "પુત્ર"
            val en = if (to.gender == "FEMALE") "Daughter" else "Son"
            return RelationshipResult(gu, en, "${to.displayName(AppLanguage.GUJARATI)}, ${from.displayName(AppLanguage.GUJARATI)} ના $gu છે.", "${to.displayName(AppLanguage.ENGLISH)} is the $en of ${from.displayName(AppLanguage.ENGLISH)}.")
        }
        // Siblings check
        val shareFather = from.fatherId.isNotBlank() && from.fatherId == to.fatherId
        val shareMother = from.motherId.isNotBlank() && from.motherId == to.motherId
        if (shareFather || shareMother) {
            val gu = if (to.gender == "FEMALE") "બહેન" else "ભાઈ"
            val en = if (to.gender == "FEMALE") "Sister" else "Brother"
            return RelationshipResult(gu, en, "${from.displayName(AppLanguage.GUJARATI)} અને ${to.displayName(AppLanguage.GUJARATI)} સગા ભાઈ-બહેન છે.", "${from.displayName(AppLanguage.ENGLISH)} and ${to.displayName(AppLanguage.ENGLISH)} are siblings ($en).")
        }

        // Build adjacency list for BFS traversal
        val graph = mutableMapOf<String, MutableList<Step>>()
        members.forEach { m ->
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
                return interpretPath(path, byId, to, language)
            }
            for (step in graph[currentId].orEmpty()) {
                if (visited.add(step.targetId)) {
                    queue.add(path + (step.targetId to step.edge))
                }
            }
        }

        // Branch-level fallback when explicit parent links aren't set yet
        if (from.branchName.equals(to.branchName, ignoreCase = true)) {
            return RelationshipResult(
                gujaratiTitle = "એક જ શાખા (${from.branchName}) ના પરિવારજન",
                englishTitle = "Same Family Branch (${from.branchName})",
                gujaratiPath = "બંને સભ્યો '${from.branchName}' શાખામાં છે. ચોક્કસ સંબંધ માટે પિતા/માતા/જીવનસાથી લિંક ઉમેરો.",
                englishPath = "Both belong to '${from.branchName}' branch. Link father/mother/spouse profiles for exact kinship."
            )
        }
        return notConnected()
    }

    private fun interpretPath(
        path: List<Pair<String, EdgeType?>>,
        byId: Map<String, FamilyMember>,
        target: FamilyMember,
        language: AppLanguage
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
        return RelationshipResult(guTitle, enTitle, guChain, enChain)
    }

    private fun notConnected(): RelationshipResult = RelationshipResult(
        gujaratiTitle = "સીધો વંશાવળી સંબંધ હજી લિંક નથી",
        englishTitle = "No direct tree link yet",
        gujaratiPath = "સભ્યોની પ્રોફાઇલમાં પિતા, માતા અથવા જીવનસાથી પસંદ કરવાથી સંબંધ આપમેળે શોધાઈ જશે.",
        englishPath = "Link father, mother, or spouse in member profiles to compute exact kinship."
    )
}

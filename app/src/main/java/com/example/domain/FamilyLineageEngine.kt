package com.example.domain

import com.example.data.AppLanguage
import com.example.data.FamilyMember

data class LineageDetails(
    val calculatedGeneration: Long,
    val calculatedBranch: String,
    val fatherLineage: List<FamilyMember>,
    val motherLineage: List<FamilyMember>,
    val ancestors: List<FamilyMember>,
    val descendants: List<FamilyMember>,
    val siblings: List<FamilyMember>,
    val children: List<FamilyMember>,
    val spouse: FamilyMember?
)

/**
 * Automatic Family Branch & Generation Management Engine.
 * Calculates Generation Number (Pedhi) and Family Branch (Shakha) strictly from
 * verified parent-child and spouse relationships without requiring manual input.
 */
object FamilyLineageEngine {

    private const val DEFAULT_MAIN_BRANCH = "મુખ્ય શાખા"

    /**
     * Recalculates generation and branchName for every member in the family dataset.
     * - Root ancestors (no father/mother in database) start at Generation 1.
     * - Children inherit max(fatherGen, motherGen) + 1.
     * - Spouses without parents in the database align with their partner's generation.
     * - Branch name flows automatically from the highest paternal (or maternal) ancestor,
     *   or from the spouse's lineage if married into the family.
     */
    fun recalculateAll(members: List<FamilyMember>): List<FamilyMember> {
        if (members.isEmpty()) return emptyList()
        val byId = members.associateBy { it.id }

        val genMemo = mutableMapOf<String, Long>()
        fun computeGen(id: String, visiting: MutableSet<String>): Long {
            genMemo[id]?.let { return it }
            val m = byId[id] ?: return 1L
            if (!visiting.add(id)) return 1L // cycle guard

            val parentGens = listOfNotNull(
                m.fatherId.takeIf { it.isNotBlank() && it != id && byId.containsKey(it) }?.let { computeGen(it, visiting) },
                m.motherId.takeIf { it.isNotBlank() && it != id && byId.containsKey(it) }?.let { computeGen(it, visiting) }
            )

            val computed = if (parentGens.isNotEmpty()) {
                (parentGens.max() + 1L).coerceAtMost(12L)
            } else {
                // No parents recorded; align with spouse if spouse has parent lineage
                val spouse = m.spouseId.takeIf { it.isNotBlank() && it != id }?.let { byId[it] }
                if (spouse != null && (byId.containsKey(spouse.fatherId) || byId.containsKey(spouse.motherId))) {
                    computeGen(spouse.id, visiting)
                } else {
                    1L
                }
            }
            visiting.remove(id)
            genMemo[id] = computed
            return computed
        }

        // Compute base generations
        members.forEach { computeGen(it.id, mutableSetOf()) }

        // Second pass: if a root member has a spouse with a higher calculated generation, align them
        val finalGens = genMemo.toMutableMap()
        members.forEach { m ->
            val hasParent = byId.containsKey(m.fatherId) || byId.containsKey(m.motherId)
            if (!hasParent && m.spouseId.isNotBlank() && byId.containsKey(m.spouseId)) {
                val spouseGen = finalGens[m.spouseId] ?: 1L
                if (spouseGen > (finalGens[m.id] ?: 1L)) {
                    finalGens[m.id] = spouseGen
                }
            }
        }

        // Compute branch name automatically from highest ancestor (paternal preferred, then maternal, then spouse)
        val branchMemo = mutableMapOf<String, String>()
        fun computeBranch(id: String, visiting: MutableSet<String>): String {
            branchMemo[id]?.let { return it }
            val m = byId[id] ?: return DEFAULT_MAIN_BRANCH
            if (!visiting.add(id)) return DEFAULT_MAIN_BRANCH

            val father = m.fatherId.takeIf { it.isNotBlank() && it != id }?.let { byId[it] }
            val mother = m.motherId.takeIf { it.isNotBlank() && it != id }?.let { byId[it] }
            val spouse = m.spouseId.takeIf { it.isNotBlank() && it != id }?.let { byId[it] }

            val derived = when {
                father != null -> {
                    val fatherRootGen = finalGens[father.id] ?: 1L
                    if (fatherRootGen == 1L) {
                        formatBranchFromAncestor(father)
                    } else {
                        computeBranch(father.id, visiting)
                    }
                }
                mother != null -> {
                    val motherRootGen = finalGens[mother.id] ?: 1L
                    if (motherRootGen == 1L) {
                        formatBranchFromAncestor(mother)
                    } else {
                        computeBranch(mother.id, visiting)
                    }
                }
                spouse != null && (byId.containsKey(spouse.fatherId) || byId.containsKey(spouse.motherId)) -> {
                    computeBranch(spouse.id, visiting)
                }
                else -> {
                    // Check if this person is a root ancestor with descendants
                    val hasChildren = members.any { it.fatherId == id || it.motherId == id }
                    if (hasChildren) {
                        formatBranchFromAncestor(m)
                    } else if (spouse != null && members.any { it.fatherId == spouse.id || it.motherId == spouse.id }) {
                        formatBranchFromAncestor(spouse)
                    } else {
                        DEFAULT_MAIN_BRANCH
                    }
                }
            }

            visiting.remove(id)
            branchMemo[id] = derived
            return derived
        }

        return members.map { m ->
            val gen = (finalGens[m.id] ?: 1L).coerceIn(1L, 12L)
            val branch = computeBranch(m.id, mutableSetOf()).ifBlank { DEFAULT_MAIN_BRANCH }
            m.copy(generation = gen, branchName = branch)
        }.sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() })
    }

    /**
     * Previews auto-calculated Generation & Branch for a candidate member before saving.
     */
    fun previewForCandidate(
        candidate: FamilyMember,
        existingMembers: List<FamilyMember>
    ): Pair<Long, String> {
        val tempId = candidate.id.ifBlank { "__preview_candidate__" }
        val normalized = candidate.copy(id = tempId)
        val combined = existingMembers.filterNot { it.id == tempId } + normalized
        val recalculated = recalculateAll(combined)
        val match = recalculated.firstOrNull { it.id == tempId }
        return (match?.generation ?: 1L) to (match?.branchName ?: DEFAULT_MAIN_BRANCH)
    }

    fun getLineageDetails(member: FamilyMember, allMembers: List<FamilyMember>): LineageDetails {
        val recalculated = recalculateAll(allMembers)
        val byId = recalculated.associateBy { it.id }
        val target = byId[member.id] ?: member

        val fatherLineage = buildList {
            var cur = byId[target.fatherId]
            val seen = mutableSetOf(target.id)
            while (cur != null && seen.add(cur.id)) {
                add(cur)
                cur = byId[cur.fatherId]
            }
        }

        val motherLineage = buildList {
            var cur = byId[target.motherId]
            val seen = mutableSetOf(target.id)
            while (cur != null && seen.add(cur.id)) {
                add(cur)
                cur = byId[cur.fatherId] ?: byId[cur.motherId]
            }
        }

        val ancestors = mutableListOf<FamilyMember>()
        val ancestorSeen = mutableSetOf(target.id)
        val ancestorQueue = ArrayDeque<FamilyMember>()
        byId[target.fatherId]?.let { if (ancestorSeen.add(it.id)) ancestorQueue.addLast(it) }
        byId[target.motherId]?.let { if (ancestorSeen.add(it.id)) ancestorQueue.addLast(it) }
        while (ancestorQueue.isNotEmpty()) {
            val curr = ancestorQueue.removeFirst()
            ancestors.add(curr)
            byId[curr.fatherId]?.let { if (ancestorSeen.add(it.id)) ancestorQueue.addLast(it) }
            byId[curr.motherId]?.let { if (ancestorSeen.add(it.id)) ancestorQueue.addLast(it) }
        }

        val children = getChildren(target, recalculated)
        val siblings = getSiblings(target, recalculated)
        val spouse = getSpouse(target, recalculated)

        val descendants = mutableListOf<FamilyMember>()
        val descSeen = mutableSetOf(target.id)
        val descQueue = ArrayDeque<FamilyMember>()
        children.forEach { if (descSeen.add(it.id)) descQueue.addLast(it) }
        while (descQueue.isNotEmpty()) {
            val curr = descQueue.removeFirst()
            descendants.add(curr)
            getChildren(curr, recalculated).forEach { child ->
                if (descSeen.add(child.id)) descQueue.addLast(child)
            }
        }

        return LineageDetails(
            calculatedGeneration = target.generation,
            calculatedBranch = target.branchName.ifBlank { DEFAULT_MAIN_BRANCH },
            fatherLineage = fatherLineage,
            motherLineage = motherLineage,
            ancestors = ancestors,
            descendants = descendants,
            siblings = siblings,
            children = children,
            spouse = spouse
        )
    }

    fun getChildren(member: FamilyMember, allMembers: List<FamilyMember>): List<FamilyMember> =
        FamilyTreeGraphBuilder.sortMembersBySeniority(
            members = allMembers.filter { it.id != member.id && (it.fatherId == member.id || it.motherId == member.id) },
            referenceMembers = allMembers
        )

    fun getSiblings(member: FamilyMember, allMembers: List<FamilyMember>): List<FamilyMember> {
        val parentLinked = if (member.fatherId.isBlank() && member.motherId.isBlank()) {
            emptyList()
        } else {
            allMembers.filter { other ->
                other.id != member.id && (
                    (member.fatherId.isNotBlank() && other.fatherId == member.fatherId) ||
                        (member.motherId.isNotBlank() && other.motherId == member.motherId)
                    )
            }
        }
        val explicitSiblingIds = MemberRelationshipNotes.resolveSiblings(member)
            .mapNotNull { it.memberId.takeIf { id -> id.isNotBlank() } }
            .toSet()
        val combined = (parentLinked + allMembers.filter { it.id != member.id && it.id in explicitSiblingIds })
            .distinctBy { it.id }
        return FamilyTreeGraphBuilder.sortMembersBySeniority(
            members = combined,
            referenceMembers = allMembers
        )
    }

    fun getSpouse(member: FamilyMember, allMembers: List<FamilyMember>): FamilyMember? {
        if (member.spouseId.isNotBlank()) {
            allMembers.firstOrNull { it.id == member.spouseId }?.let { return it }
        }
        return allMembers.firstOrNull { it.spouseId == member.id && it.id != member.id }
    }

    /**
     * Detects potential duplicate records before saving a new/edited family member.
     */
    fun findPotentialDuplicates(
        candidate: FamilyMember,
        existingMembers: List<FamilyMember>
    ): List<FamilyMember> {
        val normEn = candidate.fullName.trim().lowercase()
        val normGu = candidate.gujaratiName.trim().lowercase()
        val normPhone = candidate.phone.filter { it.isDigit() }.takeLast(10)
        return existingMembers.filter { existing ->
            if (candidate.id.isNotBlank() && existing.id == candidate.id) return@filter false
            val sameEn = normEn.length >= 3 && existing.fullName.trim().lowercase() == normEn
            val sameGu = normGu.length >= 2 && existing.gujaratiName.trim().lowercase() == normGu
            val samePhone = normPhone.length >= 10 &&
                existing.phone.filter { it.isDigit() }.takeLast(10) == normPhone
            val sameDobAndFirstWord = candidate.birthDate.isNotBlank() &&
                existing.birthDate == candidate.birthDate &&
                normEn.split(" ").firstOrNull()?.takeIf { it.length >= 3 } ==
                existing.fullName.trim().lowercase().split(" ").firstOrNull()
            sameEn || sameGu || samePhone || sameDobAndFirstWord
        }
    }

    private fun formatBranchFromAncestor(ancestor: FamilyMember): String {
        val primary = ancestor.displayName(AppLanguage.GUJARATI).trim()
            .split(" ")
            .firstOrNull()
            ?.take(28)
            .orEmpty()
        return if (primary.isNotBlank()) "$primary શાખા" else DEFAULT_MAIN_BRANCH
    }
}

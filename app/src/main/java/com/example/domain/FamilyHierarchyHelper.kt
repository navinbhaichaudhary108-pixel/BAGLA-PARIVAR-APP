package com.example.domain

import com.example.data.AppLanguage
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile

enum class VamshvrukshFilterMode {
    MASTER,
    VILLAGE,
    BRANCH_OR_SUBFAMILY
}

data class BranchSubFamilyOption(
    val id: String,
    val label: String,
    val isSubFamily: Boolean,
    val mainBranchName: String,
    val profileId: String? = null,
    val memberCount: Int = 0
)

data class MainBranchHierarchyGroup(
    val branchName: String,
    val mainBranchProfile: FamilyProfile?,
    val subFamilyProfiles: List<FamilyProfile>,
    val totalMembersInBranch: Int
)

data class FamilyHierarchyOverview(
    val totalVillages: Int,
    val mainBranchGroups: List<MainBranchHierarchyGroup>,
    val unlinkedBranches: List<FamilyProfile>,
    val totalSubFamilies: Int
)

/**
 * Pure Kotlin domain engine for Bagla Parivar's 3-Level Hierarchy:
 * - Level 1: Master Combined Tree ("બગલા પરિવાર મુખ્ય વંશવૃક્ષ")
 * - Level 2: Main Branch (e.g., "ગોવદાભાઈ શાખા")
 * - Level 3: Independent Sub-Family Profiles (e.g., "જગશીભાઈ ગોવદાભાઈ પરિવાર", "ભીખાભાઈ ગોવદાભાઈ પરિવાર")
 * Plus Unlinked Village Branch Discovery ("🔍 વડવા કડી શોધમાં (અન્ય ગામ શાખાઓ)")
 */
object FamilyHierarchyHelper {

    fun extractAllVillages(
        members: List<FamilyMember>,
        profiles: List<FamilyProfile>
    ): List<Pair<String, Int>> {
        val counts = linkedMapOf<String, Int>()
        val canonicalByLower = mutableMapOf<String, String>()

        fun registerVillage(raw: String, increment: Int) {
            val clean = raw.trim()
            if (clean.isBlank()) return
            val key = clean.lowercase()
            val canonical = canonicalByLower.getOrPut(key) { clean }
            counts[canonical] = (counts[canonical] ?: 0) + increment
        }

        members.forEach { m ->
            registerVillage(m.village, 1)
        }
        profiles.forEach { fp ->
            registerVillage(fp.mainVillage, 0)
        }

        return counts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key.lowercase() })
            .map { it.key to it.value }
    }

    fun extractMainBranchNames(
        members: List<FamilyMember>,
        profiles: List<FamilyProfile>
    ): List<String> {
        val seen = linkedMapOf<String, String>()
        fun addName(raw: String) {
            val clean = raw.trim()
            if (clean.isBlank()) return
            seen.putIfAbsent(clean.lowercase(), clean)
        }
        members.forEach { addName(it.branchName) }
        profiles.filter { !it.isUnlinkedBranch() }.forEach { fp ->
            addName(fp.resolvedMainBranchName())
        }
        return seen.values.toList()
    }

    /**
     * Collects a member's spouse and all descendants (plus spouses of descendants) so
     * Level 3 Sub-Family profiles (e.g. જગશીભાઈ પરિવાર, ભીખાભાઈ પરિવાર) cleanly isolate
     * their own household members while remaining connected inside the Master Tree.
     */
    fun collectSubtreeWithSpouses(
        rootMemberId: String,
        allMembers: List<FamilyMember>
    ): List<FamilyMember> {
        if (rootMemberId.isBlank() || allMembers.isEmpty()) return emptyList()
        val byId = allMembers.associateBy { it.id }
        if (rootMemberId !in byId) return emptyList()

        val spouseMap = mutableMapOf<String, MutableSet<String>>()
        allMembers.forEach { m ->
            if (m.spouseId.isNotBlank() && m.spouseId in byId) {
                spouseMap.getOrPut(m.id) { mutableSetOf() }.add(m.spouseId)
                spouseMap.getOrPut(m.spouseId) { mutableSetOf() }.add(m.id)
            }
            if (m.fatherId.isNotBlank() && m.motherId.isNotBlank() &&
                m.fatherId in byId && m.motherId in byId
            ) {
                spouseMap.getOrPut(m.fatherId) { mutableSetOf() }.add(m.motherId)
                spouseMap.getOrPut(m.motherId) { mutableSetOf() }.add(m.fatherId)
            }
        }

        val childrenByParent = mutableMapOf<String, MutableList<FamilyMember>>()
        allMembers.forEach { m ->
            if (m.fatherId.isNotBlank()) childrenByParent.getOrPut(m.fatherId) { mutableListOf() }.add(m)
            if (m.motherId.isNotBlank()) childrenByParent.getOrPut(m.motherId) { mutableListOf() }.add(m)
        }

        val collectedIds = linkedSetOf<String>()
        val queue = ArrayDeque<String>()
        queue.addLast(rootMemberId)

        var safety = 0
        while (queue.isNotEmpty() && safety < 500) {
            safety++
            val currentId = queue.removeFirst()
            if (!collectedIds.add(currentId)) continue

            spouseMap[currentId].orEmpty().forEach { spId ->
                if (spId !in collectedIds) {
                    collectedIds.add(spId)
                    childrenByParent[spId].orEmpty().forEach { ch ->
                        if (ch.id !in collectedIds) queue.addLast(ch.id)
                    }
                }
            }

            childrenByParent[currentId].orEmpty().forEach { child ->
                if (child.id !in collectedIds) {
                    queue.addLast(child.id)
                }
            }
        }

        return collectedIds.mapNotNull { byId[it] }
            .sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() })
    }

    /**
     * Resolves the specific members belonging to a FamilyProfile card (Main Branch, Sub-Family, or Unlinked Village Branch).
     */
    fun resolveMembersForProfile(
        profile: FamilyProfile,
        allMembers: List<FamilyMember>
    ): List<FamilyMember> {
        if (allMembers.isEmpty()) return emptyList()
        val matched = linkedMapOf<String, FamilyMember>()

        // 1. Direct household head subtree (ideal for Level 3 independent sub-families)
        if (profile.headMemberId.isNotBlank()) {
            collectSubtreeWithSpouses(profile.headMemberId, allMembers).forEach { m ->
                matched[m.id] = m
            }
        }

        // 2. Members explicitly assigned this profile's permanent Family ID
        val cleanCode = profile.familyCode.trim()
        if (cleanCode.isNotBlank()) {
            allMembers.filter { it.familyCode.equals(cleanCode, ignoreCase = true) }.forEach { m ->
                matched[m.id] = m
            }
        }

        // 3. For Main Branch profiles, include parent ancestor subtree or matching branchName
        if (profile.isMainBranchProfile()) {
            if (profile.parentAncestorMemberId.isNotBlank()) {
                collectSubtreeWithSpouses(profile.parentAncestorMemberId, allMembers).forEach { m ->
                    matched[m.id] = m
                }
            }
            val branchKey = profile.resolvedMainBranchName()
            if (branchKey.isNotBlank()) {
                allMembers.filter {
                    it.branchName.equals(branchKey, ignoreCase = true) ||
                        it.branchName.contains(branchKey, ignoreCase = true)
                }.forEach { m -> matched[m.id] = m }
            }
        }

        // 4. For Unlinked Village Branches or profiles without explicit headMemberId/familyCode matches
        if (matched.isEmpty()) {
            val villageKey = profile.mainVillage.trim()
            val titleGu = profile.gujaratiFamilyName.trim()
            val titleEn = profile.familyName.trim()
            val mainBranchKey = profile.resolvedMainBranchName()

            allMembers.filter { m ->
                val branchMatches = (titleGu.isNotBlank() && m.branchName.equals(titleGu, ignoreCase = true)) ||
                    (titleEn.isNotBlank() && m.branchName.equals(titleEn, ignoreCase = true)) ||
                    (!profile.isUnlinkedBranch() && mainBranchKey.isNotBlank() && m.branchName.equals(mainBranchKey, ignoreCase = true))
                val villageMatches = profile.isUnlinkedBranch() &&
                    villageKey.isNotBlank() &&
                    m.village.equals(villageKey, ignoreCase = true)
                branchMatches || villageMatches
            }.forEach { m -> matched[m.id] = m }
        }

        return matched.values.sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { it.fullName.lowercase() })
    }

    /**
     * Resolves events relevant to a specific FamilyProfile (matching its title, main branch, or village).
     */
    fun resolveEventsForProfile(
        profile: FamilyProfile,
        allEvents: List<FamilyEvent>
    ): List<FamilyEvent> {
        if (allEvents.isEmpty()) return emptyList()
        val keywords = listOf(
            profile.gujaratiFamilyName.trim(),
            profile.familyName.trim(),
            profile.mainVillage.trim(),
            profile.resolvedMainBranchName()
        ).filter { it.length >= 3 }.distinct()

        if (keywords.isEmpty()) return allEvents

        val matched = allEvents.filter { ev ->
            val haystack = "${ev.title} ${ev.gujaratiTitle} ${ev.location} ${ev.description}".lowercase()
            keywords.any { kw -> haystack.contains(kw.lowercase()) }
        }
        return matched
    }

    /**
     * Detects root-level (parentless) members inside an unlinked village branch so that when an
     * admin clicks "🔗 વડવા સાથે જોડો", the entire branch attaches under the chosen Master Tree ancestor.
     */
    fun findCandidateBranchRoots(
        profile: FamilyProfile,
        allMembers: List<FamilyMember>
    ): List<FamilyMember> {
        val branchMembers = resolveMembersForProfile(profile, allMembers)
        if (branchMembers.isEmpty()) return emptyList()
        val branchIds = branchMembers.map { it.id }.toSet()
        val roots = branchMembers.filter { m ->
            (m.fatherId.isBlank() || m.fatherId !in branchIds) &&
                (m.motherId.isBlank() || m.motherId !in branchIds)
        }
        return (if (roots.isNotEmpty()) roots else branchMembers)
            .sortedWith(compareBy<FamilyMember> { it.generation }.thenBy { if (it.gender.equals("MALE", true)) 0 else 1 })
    }

    /**
     * Generates a clean hierarchical sub-ID (e.g., "BF-0001-01", "BF-0001-02") for Level 3 sub-families
     * under a Level 2 Main Branch profile while preserving the global permanent BF-XXXX Family ID.
     */
    fun computeSubFamilyCode(
        profile: FamilyProfile,
        allProfiles: List<FamilyProfile>
    ): String {
        if (profile.subFamilyCode.isNotBlank()) return profile.subFamilyCode.trim()
        if (profile.isMainBranchProfile() || profile.isUnlinkedBranch()) return profile.familyCode.trim()

        val parent = profile.parentProfileId.takeIf { it.isNotBlank() }?.let { pid ->
            allProfiles.firstOrNull { it.id == pid }
        } ?: profile.resolvedMainBranchName().takeIf { it.isNotBlank() }?.let { branchName ->
            allProfiles.firstOrNull {
                it.id != profile.id &&
                    it.isMainBranchProfile() &&
                    it.resolvedMainBranchName().equals(branchName, ignoreCase = true)
            }
        }

        val parentCode = parent?.familyCode?.trim().orEmpty()
        if (parentCode.isBlank()) return profile.familyCode.trim()

        val existingSiblings = allProfiles.filter {
            it.id != profile.id &&
                !it.isMainBranchProfile() &&
                (it.parentProfileId == parent?.id ||
                    it.resolvedMainBranchName().equals(parent?.resolvedMainBranchName().orEmpty(), ignoreCase = true))
        }
        val maxSubIndex = existingSiblings.mapNotNull { sib ->
            val sub = sib.subFamilyCode.trim()
            if (sub.startsWith("$parentCode-")) {
                sub.removePrefix("$parentCode-").toIntOrNull()
            } else null
        }.maxOrNull() ?: existingSiblings.size

        val nextNum = (maxSubIndex + 1).coerceAtLeast(1)
        return "$parentCode-${nextNum.toString().padStart(2, '0')}"
    }

    /**
     * Organizes all FamilyProfiles into the 3-Level Hierarchy overview for FamilyProfileScreen.
     */
    fun buildHierarchyOverview(
        profiles: List<FamilyProfile>,
        allMembers: List<FamilyMember>
    ): FamilyHierarchyOverview {
        val unlinked = profiles.filter { it.isUnlinkedBranch() }
            .sortedBy { it.mainVillage.ifBlank { it.familyName }.lowercase() }

        val linked = profiles.filter { !it.isUnlinkedBranch() }

        val groupedMap = linkedMapOf<String, MutableList<FamilyProfile>>()
        linked.forEach { fp ->
            val branchKey = fp.resolvedMainBranchName().ifBlank { "મુખ્ય શાખા" }
            groupedMap.getOrPut(branchKey) { mutableListOf() }.add(fp)
        }

        val mainGroups = groupedMap.entries.map { (branchName, list) ->
            val mainProfile = list.firstOrNull { it.isMainBranchProfile() }
            val subProfiles = list.filter { it.id != mainProfile?.id }
                .sortedBy { it.displayTitle(AppLanguage.GUJARATI).lowercase() }
            val branchMembersCount = allMembers.count {
                it.branchName.equals(branchName, ignoreCase = true)
            }.let { direct ->
                if (direct > 0) direct
                else list.flatMap { resolveMembersForProfile(it, allMembers) }.distinctBy { it.id }.size
            }
            MainBranchHierarchyGroup(
                branchName = branchName,
                mainBranchProfile = mainProfile,
                subFamilyProfiles = subProfiles,
                totalMembersInBranch = branchMembersCount
            )
        }.sortedWith(compareByDescending<MainBranchHierarchyGroup> { it.totalMembersInBranch }.thenBy { it.branchName })

        val villagesCount = extractAllVillages(allMembers, profiles).size
        val subFamilyCount = mainGroups.sumOf { it.subFamilyProfiles.size }

        return FamilyHierarchyOverview(
            totalVillages = villagesCount,
            mainBranchGroups = mainGroups,
            unlinkedBranches = unlinked,
            totalSubFamilies = subFamilyCount
        )
    }

    /**
     * Builds the Level 2 Main Branch + Level 3 Sub-Family options for the
     * "🌿 શાખા / કુટુંબ મુજબ" filter pill bar on the Vamshvruksh screen.
     */
    fun extractBranchAndSubFamilyOptions(
        members: List<FamilyMember>,
        profiles: List<FamilyProfile>,
        language: AppLanguage
    ): List<BranchSubFamilyOption> {
        val options = mutableListOf<BranchSubFamilyOption>()
        val mainBranchNames = extractMainBranchNames(members, profiles)

        mainBranchNames.forEach { branchName ->
            val count = members.count { it.branchName.equals(branchName, ignoreCase = true) }
            val matchingMainProfile = profiles.firstOrNull {
                !it.isUnlinkedBranch() &&
                    it.isMainBranchProfile() &&
                    it.resolvedMainBranchName().equals(branchName, ignoreCase = true)
            }
            options += BranchSubFamilyOption(
                id = "branch:$branchName",
                label = branchName,
                isSubFamily = false,
                mainBranchName = branchName,
                profileId = matchingMainProfile?.id,
                memberCount = count
            )

            // Nested Level 3 Sub-Families under this Main Branch
            val subFamilies = profiles.filter { fp ->
                !fp.isUnlinkedBranch() &&
                    !fp.isMainBranchProfile() &&
                    fp.resolvedMainBranchName().equals(branchName, ignoreCase = true)
            }
            subFamilies.forEach { sub ->
                val subCount = resolveMembersForProfile(sub, members).size
                options += BranchSubFamilyOption(
                    id = "sub:${sub.id}",
                    label = sub.displayTitle(language),
                    isSubFamily = true,
                    mainBranchName = branchName,
                    profileId = sub.id,
                    memberCount = subCount
                )
            }
        }

        // Any linked sub-family profiles whose mainBranchName wasn't already added
        val addedProfileIds = options.mapNotNull { it.profileId }.toSet()
        profiles.filter { !it.isUnlinkedBranch() && it.id !in addedProfileIds }.forEach { fp ->
            val subCount = resolveMembersForProfile(fp, members).size
            options += BranchSubFamilyOption(
                id = "sub:${fp.id}",
                label = fp.displayTitle(language),
                isSubFamily = !fp.isMainBranchProfile(),
                mainBranchName = fp.resolvedMainBranchName(),
                profileId = fp.id,
                memberCount = subCount
            )
        }

        return options
    }

    /**
     * Filters members for the Vamshvruksh tree canvas according to the active
     * filter pill (Master / Village / Branch or Sub-Family) plus search query.
     */
    fun filterMembersForVamshvruksh(
        members: List<FamilyMember>,
        profiles: List<FamilyProfile>,
        filterMode: VamshvrukshFilterMode,
        selectedVillage: String?,
        selectedBranchOption: BranchSubFamilyOption?,
        searchQuery: String
    ): List<FamilyMember> {
        val baseFiltered = when (filterMode) {
            VamshvrukshFilterMode.MASTER -> members

            VamshvrukshFilterMode.VILLAGE -> {
                val targetVillage = selectedVillage?.trim().orEmpty()
                if (targetVillage.isBlank()) {
                    members
                } else {
                    val villageProfiles = profiles.filter {
                        it.mainVillage.equals(targetVillage, ignoreCase = true)
                    }
                    val profileMemberIds = villageProfiles
                        .flatMap { resolveMembersForProfile(it, members) }
                        .map { it.id }
                        .toSet()
                    members.filter { m ->
                        m.village.equals(targetVillage, ignoreCase = true) ||
                            m.currentLocation.contains(targetVillage, ignoreCase = true) ||
                            m.id in profileMemberIds
                    }
                }
            }

            VamshvrukshFilterMode.BRANCH_OR_SUBFAMILY -> {
                if (selectedBranchOption == null) {
                    members
                } else if (selectedBranchOption.isSubFamily && !selectedBranchOption.profileId.isNullOrBlank()) {
                    val targetProfile = profiles.firstOrNull { it.id == selectedBranchOption.profileId }
                    if (targetProfile != null) {
                        val subMembers = resolveMembersForProfile(targetProfile, members)
                        // Also include immediate parent ancestor if linked so the sub-family clearly shows its connection
                        val ancestor = targetProfile.parentAncestorMemberId.takeIf { it.isNotBlank() }?.let { aid ->
                            members.firstOrNull { it.id == aid }
                        }
                        if (ancestor != null && subMembers.none { it.id == ancestor.id }) {
                            listOf(ancestor) + subMembers
                        } else {
                            subMembers
                        }
                    } else {
                        members.filter { it.branchName.equals(selectedBranchOption.mainBranchName, ignoreCase = true) }
                    }
                } else {
                    val targetBranch = selectedBranchOption.mainBranchName.trim()
                    val branchProfileIds = profiles
                        .filter { !it.isUnlinkedBranch() && it.resolvedMainBranchName().equals(targetBranch, ignoreCase = true) }
                        .flatMap { resolveMembersForProfile(it, members) }
                        .map { it.id }
                        .toSet()
                    members.filter { m ->
                        m.branchName.equals(targetBranch, ignoreCase = true) ||
                            m.id in branchProfileIds
                    }
                }
            }
        }

        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) return baseFiltered

        return baseFiltered.filter { m ->
            m.fullName.lowercase().contains(q) ||
                m.gujaratiName.lowercase().contains(q) ||
                m.branchName.lowercase().contains(q) ||
                m.village.lowercase().contains(q) ||
                m.city.lowercase().contains(q) ||
                m.memberCode.lowercase().contains(q)
        }
    }
}

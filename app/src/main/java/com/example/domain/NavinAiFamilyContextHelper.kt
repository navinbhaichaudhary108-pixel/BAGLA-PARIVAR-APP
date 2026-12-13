package com.example.domain

import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile

/**
 * Lightweight local keyword search & compact context builder for Navin AI.
 *
 * 1. Prevents token-per-minute (TPM) rate limits by sending ONLY query-relevant family records
 *    (or a compact 3-line summary for general non-family prompts) instead of dumping the entire
 *    raw family database on every API call.
 * 2. Provides instant, rich local Markdown fallback responses for direct family queries
 *    (member lookup, blood group donors, village/city directory, businesses, stats, birthdays,
 *    events, incomplete profiles) whenever the Gemini API is temporarily rate-limited.
 */
data class LocalFamilyFallbackResult(
    val markdownText: String,
    val matchedMembers: List<FamilyMember>,
    val matchedBusinesses: List<FamilyBusiness>
)

object NavinAiFamilyContextHelper {

    private val BLOOD_GROUPS = listOf("ab+", "ab-", "a+", "a-", "b+", "b-", "o+", "o-")

    private val FAMILY_INTENT_KEYWORDS = listOf(
        "પરિવાર", "બગલા", "સભ્ય", "સભ્યો", "વંશવૃક્ષ", "પેઢી", "સંબંધ", "શાખા",
        "બ્લડ", "લોહી", "રક્તદાન", "ડોનર", "ગામ", "શહેર", "જિલ્લો", "તાલુકો",
        "નંબર", "મોબાઈલ", "ફોન", "સરનામું", "બિઝનેસ", "વ્યવસાય", "દુકાન", "ઓફિસ",
        "ડૉક્ટર", "ડોક્ટર", "વકીલ", "એન્જિનિયર", "શિક્ષક", "પ્રસંગ", "કાર્યક્રમ", "મેળાવડો",
        "સૂચના", "જન્મદિવસ", "વર્ષગાંઠ", "પુણ્યતિથિ", "સગપણ", "બાયોડેટા", "અધૂરી", "અધૂરા",
        "રત્નો", "વારસો", "ગોકુળ", "પિતા", "માતા", "પત્ની", "પતિ", "ભાઈ", "બહેન", "પુત્ર", "પુત્રી",
        "family", "parivar", "bagla", "member", "members", "tree", "relation", "branch",
        "blood", "donor", "village", "city", "phone", "number", "contact", "business", "shop",
        "doctor", "event", "birthday", "anniversary", "incomplete", "missing", "sagpan", "biodata",
        "father", "mother", "spouse", "brother", "sister", "heritage", "pride"
    )

    private val BROAD_OVERVIEW_KEYWORDS = listOf(
        "કુલ", "કેટલા", "કેટલી", "બધા", "બધી", "યાદી", "લિસ્ટ", "માહિતી", "વિગત", "આંકડા",
        "સૌથી વધુ", "total", "how many", "all ", "list", "summary", "stats", "count", "overview"
    )

    private val BIRTHDAY_KEYWORDS = listOf(
        "જન્મદિવસ", "birthday", "વર્ષગાંઠ", "anniversary", "પુણ્યતિથિ", "punyatithi"
    )

    private val EVENT_KEYWORDS = listOf(
        "પ્રસંગ", "કાર્યક્રમ", "મેળાવડો", "સૂચના", "event", "events", "notice", "notices", "rsvp"
    )

    private val BUSINESS_KEYWORDS = listOf(
        "બિઝનેસ", "વ્યવસાય", "દુકાન", "ઓફિસ", "સેવા", "વિઝિટિંગ", "ડિસ્કાઉન્ટ",
        "business", "shop", "office", "service", "store", "lic", "clinic", "hospital"
    )

    private val INCOMPLETE_KEYWORDS = listOf(
        "અધૂરી", "અધૂરા", "બાકી", "incomplete", "missing"
    )

    private val COMMUNITY_KEYWORDS = listOf(
        "રત્નો", "વારસો", "ગોકુળ", "સગપણ", "કારપૂલ", "નોકરી", "મદદ", "ગૌરવ",
        "heritage", "pride", "vip", "bal gokul", "ride", "carpool", "matrimonial", "job", "career", "support"
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "that", "this", "what", "who", "where", "when", "how",
        "are", "was", "were", "have", "has", "can", "you", "your", "our", "about", "tell", "give",
        "show", "find", "list", "please", "pls", "details", "info", "information",
        "અને", "માં", "ના", "ની", "નું", "ના", "ને", "થી", "પર", "છે", "છો", "હતા", "હતી",
        "કોણ", "ક્યાં", "કયા", "કઈ", "કેટલા", "કેટલી", "આપો", "જણાવો", "બતાવો", "શોધો", "માટે",
        "વિશે", "સાથે", "તમે", "મારા", "અમારા", "બધા", "બધી", "કૃપા", "કરીને", "કેવી", "રીતે"
    )

    private val LOCATION_AND_ROLE_SYNONYMS = mapOf(
        "અમદાવાદ" to listOf("ahmedabad", "અમદાવાદ"),
        "ahmedabad" to listOf("ahmedabad", "અમદાવાદ"),
        "પાલનપુર" to listOf("palanpur", "પાલનપુર"),
        "palanpur" to listOf("palanpur", "પાલનપુર"),
        "રાણેસરી" to listOf("ranesari", "રાણેસરી"),
        "ranesari" to listOf("ranesari", "રાણેસરી"),
        "થરાદ" to listOf("tharad", "થરાદ"),
        "tharad" to listOf("tharad", "થરાદ"),
        "ડીસા" to listOf("deesa", "ડીસા"),
        "deesa" to listOf("deesa", "ડીસા"),
        "સુરત" to listOf("surat", "સુરત"),
        "surat" to listOf("surat", "સુરત"),
        "રાજકોટ" to listOf("rajkot", "રાજકોટ"),
        "rajkot" to listOf("rajkot", "રાજકોટ"),
        "મહેસાણા" to listOf("mehsana", "મહેસાણા"),
        "mehsana" to listOf("mehsana", "મહેસાણા"),
        "જૂનાગઢ" to listOf("junagadh", "જૂનાગઢ"),
        "junagadh" to listOf("junagadh", "જૂનાગઢ"),
        "ગાંધીનગર" to listOf("gandhinagar", "ગાંધીનગર"),
        "gandhinagar" to listOf("gandhinagar", "ગાંધીનગર"),
        "ડૉક્ટર" to listOf("doctor", "mbbs", "md", "bams", "bhms", "dr.", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
        "ડોક્ટર" to listOf("doctor", "mbbs", "md", "bams", "bhms", "dr.", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
        "doctor" to listOf("doctor", "mbbs", "md", "bams", "bhms", "dr.", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
        "એન્જિનિયર" to listOf("engineer", "b.tech", "be", "એન્જિનિયર"),
        "engineer" to listOf("engineer", "b.tech", "be", "એન્જિનિયર"),
        "શિક્ષક" to listOf("teacher", "professor", "શિક્ષક"),
        "teacher" to listOf("teacher", "professor", "શિક્ષક"),
        "વકીલ" to listOf("lawyer", "advocate", "વકીલ"),
        "ખેતી" to listOf("farmer", "farming", "agriculture", "ખેતી", "ખેડૂત")
    )

    private fun extractBloodGroup(queryLower: String): String? =
        BLOOD_GROUPS.firstOrNull { bg ->
            Regex("(?<![a-z])${Regex.escape(bg)}(?![a-z])").containsMatchIn(queryLower)
        }

    private fun extractSearchTokens(queryLower: String): Set<String> {
        val tokens = mutableSetOf<String>()
        LOCATION_AND_ROLE_SYNONYMS.forEach { (key, expanded) ->
            if (key in queryLower) tokens.addAll(expanded)
        }
        queryLower.split(Regex("[\\s,?।.!/:;\"'()\\-]+"))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in STOP_WORDS }
            .forEach { tokens.add(it) }
        return tokens
    }

    private fun memberSearchBlob(m: FamilyMember): String = listOf(
        m.fullName, m.gujaratiName, m.nickname, m.village, m.city, m.taluka,
        m.district, m.state, m.currentLocation, m.profession, m.designation,
        m.businessName, m.education, m.branchName, m.bloodGroup, m.fatherName, m.motherName
    ).joinToString(" ").lowercase()

    private fun searchMembersByKeywords(
        queryLower: String,
        tokens: Set<String>,
        members: List<FamilyMember>,
        limit: Int
    ): List<FamilyMember> {
        if (members.isEmpty()) return emptyList()
        val blood = extractBloodGroup(queryLower)
        if (blood != null) {
            return members.filter { it.bloodGroup.equals(blood, ignoreCase = true) && !it.isDeceased }
                .take(limit)
        }
        if (tokens.isEmpty()) return emptyList()

        return members
            .mapNotNull { member ->
                val blob = memberSearchBlob(member)
                val fullLower = member.fullName.lowercase()
                val guLower = member.gujaratiName.lowercase()
                var score = 0
                if (fullLower.length >= 3 && fullLower in queryLower) score += 10
                if (guLower.length >= 2 && guLower in queryLower) score += 10
                tokens.forEach { token ->
                    if (token.length >= 2 && token in blob) {
                        score += if (token in fullLower || token in guLower) 4 else 2
                    }
                }
                if (score > 0) member to score else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
    }

    private fun searchBusinessesByKeywords(
        tokens: Set<String>,
        businesses: List<FamilyBusiness>,
        limit: Int
    ): List<FamilyBusiness> {
        if (businesses.isEmpty() || tokens.isEmpty()) return emptyList()
        return businesses
            .mapNotNull { b ->
                val blob = listOf(
                    b.businessName, b.ownerName, b.subtitle, b.category,
                    b.city, b.address, b.description
                ).joinToString(" ").lowercase()
                val score = tokens.count { it.length >= 2 && it in blob }
                if (score > 0) b to score else null
            }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
    }

    private fun formatCompactMemberLine(
        m: FamilyMember,
        byId: Map<String, FamilyMember>,
        language: AppLanguage
    ): String {
        val (_, extRel) = MemberRelationshipNotes.parse(m.contributions)
        val father = byId[m.fatherId]?.displayName(language) ?: m.fatherName
        val mother = byId[m.motherId]?.displayName(language) ?: m.motherName
        val spouse = byId[m.spouseId]?.displayName(language) ?: extRel.spouseManualName
        val location = listOf(m.village, m.city, m.currentLocation, m.district)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(", ")
        val parts = mutableListOf<String>()
        parts += "${m.fullName}${if (m.gujaratiName.isNotBlank()) " (${m.gujaratiName})" else ""}"
        if (m.branchName.isNotBlank()) parts += "Branch:${m.branchName}"
        parts += if (m.isDeceased) "Deceased" else "Living"
        if (m.bloodGroup.isNotBlank() && m.bloodGroup != "UNKNOWN") parts += "Blood:${m.bloodGroup}"
        if (location.isNotBlank()) parts += "Loc:$location"
        if (m.phone.isNotBlank()) parts += "Ph:${m.phone}"
        if (m.profession.isNotBlank()) parts += "Prof:${m.profession}"
        if (m.businessName.isNotBlank()) parts += "Biz:${m.businessName}"
        if (m.birthDate.isNotBlank()) parts += "DOB:${m.birthDate}"
        if (father.isNotBlank()) parts += "Father:$father"
        if (mother.isNotBlank()) parts += "Mother:$mother"
        if (spouse.isNotBlank()) parts += "Spouse:$spouse"
        return "• ${parts.joinToString(" | ")}"
    }

    /**
     * Builds a token-optimized family context containing ONLY relevant matching records
     * (or a compact summary for general questions) to stay well within Gemini TPM limits.
     */
    fun buildCompactFamilyContext(
        query: String,
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        events: List<FamilyEvent>,
        businesses: List<FamilyBusiness>,
        communityRecords: List<CommunityRecord>,
        matchedMembers: List<FamilyMember>,
        matchedBusinesses: List<FamilyBusiness>,
        language: AppLanguage
    ): String {
        val q = query.lowercase()
        val tokens = extractSearchTokens(q)
        val (todayGu, todayEn) = ContactAndExportHelpers.formatTodayGujaratiAndEnglish()
        val livingCount = members.count { !it.isDeceased }
        val deceasedCount = members.size - livingCount

        val sb = StringBuilder()
        sb.appendLine("TODAY: $todayGu ($todayEn) | UI: ${if (language == AppLanguage.GUJARATI) "Gujarati" else "English"}")
        sb.appendLine("BAGLA PARIVAR COUNTS: Members=${members.size} (Living=$livingCount, Deceased=$deceasedCount) | Profiles=${familyProfiles.size} | Businesses=${businesses.size} | Events=${events.size}")

        val keywordMembers = searchMembersByKeywords(q, tokens, members, limit = 12)
        val combinedMembers = (matchedMembers + keywordMembers).distinctBy { it.id }.take(15)
        val keywordBusinesses = searchBusinessesByKeywords(tokens, businesses, limit = 8)
        val combinedBusinesses = (matchedBusinesses + keywordBusinesses).distinctBy { it.id }.take(8)

        val hasFamilyIntent = FAMILY_INTENT_KEYWORDS.any { it in q } ||
            extractBloodGroup(q) != null ||
            combinedMembers.isNotEmpty() ||
            combinedBusinesses.isNotEmpty()

        // Pure general AI prompt (coding, math, recipes, letters, photo/PDF Q&A with no family hits):
        // send ONLY the compact 2-line metadata so we don't waste thousands of tokens!
        if (!hasFamilyIntent) {
            return sb.toString().trim()
        }

        val normalized = FamilyLineageEngine.recalculateAll(members)
        val byId = normalized.associateBy { it.id }

        // Include matched members + immediate linked relatives (parents/spouse) for accurate lineage answers
        if (combinedMembers.isNotEmpty()) {
            val enrichedIds = linkedSetOf<String>()
            combinedMembers.forEach { m ->
                enrichedIds.add(m.id)
                if (m.fatherId.isNotBlank()) enrichedIds.add(m.fatherId)
                if (m.motherId.isNotBlank()) enrichedIds.add(m.motherId)
                if (m.spouseId.isNotBlank()) enrichedIds.add(m.spouseId)
            }
            val selectedMembers = enrichedIds.mapNotNull { byId[it] }.take(18)
            sb.appendLine("MATCHING FAMILY MEMBERS (${selectedMembers.size} of ${normalized.size}):")
            selectedMembers.forEach { m ->
                sb.appendLine(formatCompactMemberLine(m, byId, language))
            }
        } else if (BROAD_OVERVIEW_KEYWORDS.any { it in q } || listOf("પરિવાર", "સભ્ય", "ગામ", "શાખા", "family", "member", "village", "branch").any { it in q }) {
            // Compact aggregated statistics + up to 15 representative member rows
            val topVillages = normalized
                .mapNotNull { it.village.ifBlank { it.city }.trim().takeIf { v -> v.isNotBlank() } }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(8)
                .joinToString(", ") { "${it.key}:${it.value}" }
            val bloodSummary = normalized
                .filter { !it.isDeceased && it.bloodGroup.isNotBlank() && it.bloodGroup != "UNKNOWN" }
                .groupingBy { it.bloodGroup }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .joinToString(", ") { "${it.key}:${it.value}" }
            val branchSummary = normalized
                .mapNotNull { it.branchName.trim().takeIf { b -> b.isNotBlank() } }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(8)
                .joinToString(", ") { "${it.key}:${it.value}" }

            if (topVillages.isNotBlank()) sb.appendLine("VILLAGES: $topVillages")
            if (bloodSummary.isNotBlank()) sb.appendLine("BLOOD GROUPS (Living): $bloodSummary")
            if (branchSummary.isNotBlank()) sb.appendLine("BRANCHES: $branchSummary")
            if (normalized.isNotEmpty()) {
                sb.appendLine("DIRECTORY SAMPLE (${minOf(15, normalized.size)} of ${normalized.size}):")
                normalized.take(15).forEach { m ->
                    sb.appendLine(formatCompactMemberLine(m, byId, language))
                }
            }
        }

        // Birthdays / Anniversaries / Punyatithi (only when queried)
        if (BIRTHDAY_KEYWORDS.any { it in q }) {
            val upcoming = FamilyInsightsHelper.upcomingCelebrations(normalized).take(10)
            if (upcoming.isNotEmpty()) {
                sb.appendLine("UPCOMING CELEBRATIONS:")
                upcoming.forEach { c ->
                    val kind = if (c.isBirthday) "Birthday" else "Anniversary"
                    sb.appendLine("• ${c.member.displayName(language)} | $kind | ${c.dateString} | In ${c.daysRemaining}d")
                }
            }
            val punyatithi = FamilyInsightsHelper.upcomingDeathAnniversaries(normalized).take(6)
            if (punyatithi.isNotEmpty()) {
                sb.appendLine("UPCOMING PUNYATITHI:")
                punyatithi.forEach { d ->
                    sb.appendLine("• સ્વ. ${d.member.displayName(language)} | ${d.member.deathDate} | In ${d.daysRemaining}d")
                }
            }
        }

        // Incomplete profiles (only when queried)
        if (INCOMPLETE_KEYWORDS.any { it in q }) {
            val incomplete = normalized.filter { m ->
                m.phone.isBlank() || m.bloodGroup == "UNKNOWN" || m.birthDate.isBlank()
            }
            sb.appendLine("INCOMPLETE PROFILES (${incomplete.size}): ${incomplete.take(15).joinToString(", ") { it.displayName(language) }}")
        }

        // Relevant Family Profiles
        val matchedProfiles = familyProfiles.filter { fp ->
            val blob = "${fp.familyName} ${fp.gujaratiFamilyName} ${fp.mainVillage} ${fp.currentLocation}".lowercase()
            tokens.any { it in blob }
        }
        val profilesToInclude = when {
            matchedProfiles.isNotEmpty() -> matchedProfiles.take(6)
            listOf("શાખા", "પ્રોફાઈલ", "પ્રોફાઇલ", "વારસો", "પરિવાર", "branch", "profile", "heritage").any { it in q } -> familyProfiles.take(6)
            else -> emptyList()
        }
        if (profilesToInclude.isNotEmpty()) {
            sb.appendLine("FAMILY PROFILES (${profilesToInclude.size} of ${familyProfiles.size}):")
            profilesToInclude.forEach { fp ->
                sb.appendLine("• ${fp.familyName} (${fp.gujaratiFamilyName}) | Village:${fp.mainVillage} | Loc:${fp.currentLocation} | ${fp.introduction.take(90)}")
            }
        }

        // Relevant Businesses
        val businessesToInclude = when {
            combinedBusinesses.isNotEmpty() -> combinedBusinesses
            BUSINESS_KEYWORDS.any { it in q } -> businesses.take(10)
            else -> emptyList()
        }
        if (businessesToInclude.isNotEmpty()) {
            sb.appendLine("FAMILY BUSINESSES (${businessesToInclude.size} of ${businesses.size}):")
            businessesToInclude.forEach { b ->
                sb.appendLine("• ${b.businessName} [${b.category}] | Owner:${b.ownerName} | City:${b.city} | Ph:${b.phone} | Disc:${b.familyDiscount}")
            }
        }

        // Relevant Events (only when queried or matching keywords)
        val matchedEvents = events.filter { ev ->
            val blob = "${ev.title} ${ev.gujaratiTitle} ${ev.category} ${ev.location} ${ev.description}".lowercase()
            tokens.any { it in blob }
        }
        val eventsToInclude = when {
            matchedEvents.isNotEmpty() -> matchedEvents.take(6)
            EVENT_KEYWORDS.any { it in q } -> events.take(8)
            else -> emptyList()
        }
        if (eventsToInclude.isNotEmpty()) {
            sb.appendLine("FAMILY EVENTS (${eventsToInclude.size} of ${events.size}):")
            eventsToInclude.forEach { ev ->
                sb.appendLine("• [${ev.category}] ${ev.title} (${ev.gujaratiTitle}) | Date:${ev.eventDate} | Loc:${ev.location} | RSVP:${ev.rsvpYes}")
            }
        }

        // Relevant Community Records (only when queried)
        if (COMMUNITY_KEYWORDS.any { it in q } && communityRecords.isNotEmpty()) {
            val matchedComm = communityRecords.filter { r ->
                val blob = "${r.moduleType} ${r.category} ${r.title} ${r.gujaratiTitle} ${r.subtitle} ${r.location}".lowercase()
                tokens.any { it in blob }
            }.ifEmpty { communityRecords.take(8) }.take(8)
            sb.appendLine("COMMUNITY & HERITAGE (${matchedComm.size}):")
            matchedComm.forEach { r ->
                sb.appendLine("• [${r.moduleType}] ${r.title} (${r.gujaratiTitle}) | ${r.subtitle} | Loc:${r.location} | Ph:${r.publicContact}")
            }
        }

        return sb.toString().trim()
    }

    /**
     * Generates an instant, clean Markdown reply directly from the local family database when
     * the user asks a direct family query and Gemini API is temporarily rate-limited/overloaded.
     * Returns null for general non-family prompts so normal retry UX is shown instead.
     */
    fun buildLocalFamilyFallbackReply(
        query: String,
        members: List<FamilyMember>,
        events: List<FamilyEvent>,
        businesses: List<FamilyBusiness>,
        matchedMembers: List<FamilyMember>,
        matchedBusinesses: List<FamilyBusiness>,
        language: AppLanguage
    ): LocalFamilyFallbackResult? {
        val isGu = language == AppLanguage.GUJARATI
        val q = query.lowercase()
        val tokens = extractSearchTokens(q)
        val blood = extractBloodGroup(q)

        val keywordMembers = searchMembersByKeywords(q, tokens, members, limit = 10)
        val effectiveMembers = (matchedMembers + keywordMembers).distinctBy { it.id }.take(10)
        val keywordBusinesses = searchBusinessesByKeywords(tokens, businesses, limit = 6)
        val effectiveBusinesses = (matchedBusinesses + keywordBusinesses).distinctBy { it.id }.take(6)

        val isBloodQuery = blood != null || listOf("બ્લડ", "લોહી", "રક્તદાન", "blood", "donor").any { it in q }
        val isBirthdayQuery = BIRTHDAY_KEYWORDS.any { it in q } &&
            !listOf("શુભેચ્છા", "લખો", "સંદેશ", "wish").any { it in q }
        val isEventQuery = EVENT_KEYWORDS.any { it in q }
        val isIncompleteQuery = INCOMPLETE_KEYWORDS.any { it in q }
        val isBusinessQuery = BUSINESS_KEYWORDS.any { it in q }
        val isStatsQuery = (BROAD_OVERVIEW_KEYWORDS.any { it in q } &&
            listOf("પરિવાર", "સભ્ય", "સભ્યો", "ગામ", "શાખા", "family", "member", "village").any { it in q })
        val isDirectFamilyQuery = effectiveMembers.isNotEmpty() ||
            effectiveBusinesses.isNotEmpty() ||
            isBloodQuery ||
            isBirthdayQuery ||
            isEventQuery ||
            isIncompleteQuery ||
            isBusinessQuery ||
            isStatsQuery

        if (!isDirectFamilyQuery) return null

        val normalized = FamilyLineageEngine.recalculateAll(members)
        val byId = normalized.associateBy { it.id }
        val sb = StringBuilder()

        if (isGu) {
            sb.appendLine("જય શ્રી કૃષ્ણ!")
            sb.appendLine()
            sb.appendLine("## ⚡ બગલા પરિવાર લોકલ ડેટાબેઝ પરિણામ (Instant Family Search)")
            sb.appendLine("- *નોંધ: હાલમાં AI સર્વર વ્યસ્ત હોવાથી તમારા પરિવારના ઓફલાઈન ડેટાબેઝમાંથી સીધી અને ચોક્કસ માહિતી રજૂ કરવામાં આવી છે.*")
        } else {
            sb.appendLine("Jay Shri Krishna!")
            sb.appendLine()
            sb.appendLine("## ⚡ Bagla Parivar Instant Family Database Result")
            sb.appendLine("- *Note: The AI server is temporarily busy, so here are the live results directly from your family directory.*")
        }
        sb.appendLine()

        var addedSection = false

        // 1. Blood group donor search
        if (isBloodQuery) {
            val donors = if (blood != null) {
                normalized.filter { !it.isDeceased && it.bloodGroup.equals(blood, ignoreCase = true) }
            } else {
                normalized.filter { !it.isDeceased && it.bloodGroup.isNotBlank() && it.bloodGroup != "UNKNOWN" }
            }.take(12)

            addedSection = true
            val titleBlood = blood?.uppercase() ?: if (isGu) "ઉપલબ્ધ" else "Available"
            if (isGu) {
                sb.appendLine("### 🩸 રક્તદાતા યાદી ($titleBlood Blood Donors)")
                if (donors.isEmpty()) {
                    sb.appendLine("- હાલમાં **$titleBlood** બ્લડ ગ્રુપ ધરાવતા કોઈ સક્રિય સભ્ય નોંધાયેલા નથી. કૃપા કરીને સભ્ય પ્રોફાઈલમાં બ્લડ ગ્રુપ અપડેટ કરો.")
                } else {
                    sb.appendLine("| નામ | બ્લડ ગ્રુપ | ગામ / શહેર | મોબાઈલ |")
                    sb.appendLine("| --- | --- | --- | --- |")
                    donors.forEach { m ->
                        val loc = m.village.ifBlank { m.city.ifBlank { m.currentLocation.ifBlank { "-" } } }
                        val ph = m.phone.ifBlank { "-" }
                        sb.appendLine("| ${m.displayName(language)} | ${m.bloodGroup} | $loc | $ph |")
                    }
                }
            } else {
                sb.appendLine("### 🩸 Blood Donors ($titleBlood)")
                if (donors.isEmpty()) {
                    sb.appendLine("- No active members found with **$titleBlood** blood group yet.")
                } else {
                    sb.appendLine("| Name | Blood Group | Village / City | Mobile |")
                    sb.appendLine("| --- | --- | --- | --- |")
                    donors.forEach { m ->
                        val loc = m.village.ifBlank { m.city.ifBlank { m.currentLocation.ifBlank { "-" } } }
                        val ph = m.phone.ifBlank { "-" }
                        sb.appendLine("| ${m.displayName(language)} | ${m.bloodGroup} | $loc | $ph |")
                    }
                }
            }
            sb.appendLine()
        }

        // 2. Direct Member / Village / Profession / Lineage search
        if (!isBloodQuery && effectiveMembers.isNotEmpty()) {
            addedSection = true
            if (isGu) {
                sb.appendLine("### 👨‍👩‍👧‍👦 મળેલા પરિવારના સભ્યો (${effectiveMembers.size})")
                sb.appendLine("| નામ | ગામ / શાખા | વ્યવસાય | બ્લડ ગ્રુપ | મોબાઈલ |")
                sb.appendLine("| --- | --- | --- | --- | --- |")
                effectiveMembers.forEach { m ->
                    val loc = listOf(m.village, m.city, m.branchName).filter { it.isNotBlank() }.distinct().take(2).joinToString(" • ").ifBlank { "-" }
                    val prof = m.profession.ifBlank { m.businessName.ifBlank { "-" } }
                    val bg = m.bloodGroup.takeIf { it.isNotBlank() && it != "UNKNOWN" } ?: "-"
                    val ph = m.phone.ifBlank { "-" }
                    sb.appendLine("| ${m.displayName(language)} | $loc | $prof | $bg | $ph |")
                }
                if (effectiveMembers.size <= 3) {
                    sb.appendLine()
                    sb.appendLine("### 🌳 કુટુંબ અને સંબંધ વિગતો (Family Lineage)")
                    effectiveMembers.forEach { m ->
                        val father = byId[m.fatherId]?.displayName(language) ?: m.fatherName
                        val mother = byId[m.motherId]?.displayName(language) ?: m.motherName
                        val spouse = byId[m.spouseId]?.displayName(language) ?: MemberRelationshipNotes.parse(m.contributions).second.spouseManualName
                        sb.appendLine("- **${m.displayName(language)}:**")
                        if (father.isNotBlank()) sb.appendLine("  - પિતા: $father")
                        if (mother.isNotBlank()) sb.appendLine("  - માતા: $mother")
                        if (spouse.isNotBlank()) sb.appendLine("  - જીવનસાથી: $spouse")
                        if (m.branchName.isNotBlank()) sb.appendLine("  - શાખા: ${m.branchName}")
                    }
                }
            } else {
                sb.appendLine("### 👨‍👩‍👧‍👦 Matching Family Members (${effectiveMembers.size})")
                sb.appendLine("| Name | Village / Branch | Profession | Blood | Mobile |")
                sb.appendLine("| --- | --- | --- | --- | --- |")
                effectiveMembers.forEach { m ->
                    val loc = listOf(m.village, m.city, m.branchName).filter { it.isNotBlank() }.distinct().take(2).joinToString(" • ").ifBlank { "-" }
                    val prof = m.profession.ifBlank { m.businessName.ifBlank { "-" } }
                    val bg = m.bloodGroup.takeIf { it.isNotBlank() && it != "UNKNOWN" } ?: "-"
                    val ph = m.phone.ifBlank { "-" }
                    sb.appendLine("| ${m.displayName(language)} | $loc | $prof | $bg | $ph |")
                }
            }
            sb.appendLine()
        }

        // 3. Businesses
        val fallbackBusinesses = when {
            effectiveBusinesses.isNotEmpty() -> effectiveBusinesses
            isBusinessQuery -> businesses.take(8)
            else -> emptyList()
        }
        if (fallbackBusinesses.isNotEmpty() || isBusinessQuery) {
            addedSection = true
            if (isGu) {
                sb.appendLine("### 💼 પરિવારના વ્યવસાયો (${fallbackBusinesses.size})")
                if (fallbackBusinesses.isEmpty()) {
                    sb.appendLine("- હાલમાં આ શોધ મુજબ કોઈ બિઝનેસ નોંધાયેલો નથી.")
                } else {
                    sb.appendLine("| બિઝનેસ નામ | માલિક | શ્રેણી | શહેર | મોબાઈલ |")
                    sb.appendLine("| --- | --- | --- | --- | --- |")
                    fallbackBusinesses.forEach { b ->
                        sb.appendLine("| ${b.businessName} | ${b.ownerName.ifBlank { "-" }} | ${b.category.ifBlank { "-" }} | ${b.city.ifBlank { "-" }} | ${b.phone.ifBlank { "-" }} |")
                    }
                }
            } else {
                sb.appendLine("### 💼 Family Businesses (${fallbackBusinesses.size})")
                if (fallbackBusinesses.isEmpty()) {
                    sb.appendLine("- No matching businesses found in the directory.")
                } else {
                    sb.appendLine("| Business | Owner | Category | City | Mobile |")
                    sb.appendLine("| --- | --- | --- | --- | --- |")
                    fallbackBusinesses.forEach { b ->
                        sb.appendLine("| ${b.businessName} | ${b.ownerName.ifBlank { "-" }} | ${b.category.ifBlank { "-" }} | ${b.city.ifBlank { "-" }} | ${b.phone.ifBlank { "-" }} |")
                    }
                }
            }
            sb.appendLine()
        }

        // 4. Birthdays / Anniversaries
        if (isBirthdayQuery) {
            addedSection = true
            val upcoming = FamilyInsightsHelper.upcomingCelebrations(normalized).take(8)
            if (isGu) {
                sb.appendLine("### 🎂 આવનારા જન્મદિવસ અને વર્ષગાંઠ")
                if (upcoming.isEmpty()) {
                    sb.appendLine("- હાલમાં કોઈ આવનારા જન્મદિવસ કે વર્ષગાંઠની તારીખ નોંધાયેલ નથી.")
                } else {
                    upcoming.forEach { c ->
                        val type = if (c.isBirthday) "જન્મદિવસ" else "લગ્ન વર્ષગાંઠ"
                        val whenLabel = if (c.daysRemaining == 0) "આજે!" else "${c.daysRemaining} દિવસ પછી"
                        sb.appendLine("- **${c.member.displayName(language)}** — $type (${c.dateString} • $whenLabel)")
                    }
                }
            } else {
                sb.appendLine("### 🎂 Upcoming Birthdays & Anniversaries")
                if (upcoming.isEmpty()) {
                    sb.appendLine("- No upcoming birthdays or anniversaries recorded yet.")
                } else {
                    upcoming.forEach { c ->
                        val type = if (c.isBirthday) "Birthday" else "Anniversary"
                        val whenLabel = if (c.daysRemaining == 0) "Today!" else "in ${c.daysRemaining} days"
                        sb.appendLine("- **${c.member.displayName(language)}** — $type (${c.dateString} • $whenLabel)")
                    }
                }
            }
            sb.appendLine()
        }

        // 5. Events
        if (isEventQuery) {
            addedSection = true
            if (isGu) {
                sb.appendLine("### 📅 પરિવારના પ્રસંગો (${events.size})")
                if (events.isEmpty()) {
                    sb.appendLine("- હાલમાં કોઈ આગામી પ્રસંગ નોંધાયેલ નથી.")
                } else {
                    events.take(8).forEach { ev ->
                        sb.appendLine("- **${ev.displayTitle(language)}** — ${ev.eventDate} • ${ev.location.ifBlank { "-" }}")
                    }
                }
            } else {
                sb.appendLine("### 📅 Family Events (${events.size})")
                if (events.isEmpty()) {
                    sb.appendLine("- No upcoming family events added yet.")
                } else {
                    events.take(8).forEach { ev ->
                        sb.appendLine("- **${ev.displayTitle(language)}** — ${ev.eventDate} • ${ev.location.ifBlank { "-" }}")
                    }
                }
            }
            sb.appendLine()
        }

        // 6. Incomplete profiles
        if (isIncompleteQuery) {
            addedSection = true
            val incomplete = normalized.filter { m ->
                m.phone.isBlank() || m.bloodGroup == "UNKNOWN" || m.birthDate.isBlank()
            }
            if (isGu) {
                sb.appendLine("### 📋 અધૂરી પ્રોફાઈલ ધરાવતા સભ્યો (${incomplete.size})")
                if (incomplete.isEmpty()) {
                    sb.appendLine("- અભિનંદન! બધા સભ્યોની મુખ્ય માહિતી પૂર્ણ છે.")
                } else {
                    incomplete.take(12).forEach { m ->
                        val missing = buildList {
                            if (m.phone.isBlank()) add("મોબાઈલ")
                            if (m.bloodGroup == "UNKNOWN") add("બ્લડ ગ્રુપ")
                            if (m.birthDate.isBlank()) add("જન્મ તારીખ")
                        }.joinToString(", ")
                        sb.appendLine("- **${m.displayName(language)}** — બાકી: $missing")
                    }
                }
            } else {
                sb.appendLine("### 📋 Incomplete Member Profiles (${incomplete.size})")
                if (incomplete.isEmpty()) {
                    sb.appendLine("- Great news! All member profiles have complete core details.")
                } else {
                    incomplete.take(12).forEach { m ->
                        val missing = buildList {
                            if (m.phone.isBlank()) add("Phone")
                            if (m.bloodGroup == "UNKNOWN") add("Blood Group")
                            if (m.birthDate.isBlank()) add("Birth Date")
                        }.joinToString(", ")
                        sb.appendLine("- **${m.displayName(language)}** — Missing: $missing")
                    }
                }
            }
            sb.appendLine()
        }

        // 7. Family Overview / Stats
        if (isStatsQuery || !addedSection) {
            val living = normalized.count { !it.isDeceased }
            val deceased = normalized.size - living
            val topVillages = normalized
                .mapNotNull { it.village.ifBlank { it.city }.trim().takeIf { v -> v.isNotBlank() } }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(6)

            if (isGu) {
                sb.appendLine("### 📊 બગલા પરિવાર સારાંશ (Family Overview)")
                sb.appendLine("- **કુલ નોંધાયેલા સભ્યો:** ${normalized.size} (જીવંત: $living • સ્વર્ગસ્થ વડીલો: $deceased)")
                sb.appendLine("- **પરિવારના વ્યવસાયો:** ${businesses.size} | **પ્રસંગો:** ${events.size}")
                if (topVillages.isNotEmpty()) {
                    sb.appendLine("- **મુખ્ય ગામ / શહેર:** ${topVillages.joinToString(", ") { "${it.key} (${it.value})" }}")
                }
            } else {
                sb.appendLine("### 📊 Bagla Parivar Summary")
                sb.appendLine("- **Total Registered Members:** ${normalized.size} (Living: $living • Deceased Elders: $deceased)")
                sb.appendLine("- **Family Businesses:** ${businesses.size} | **Events:** ${events.size}")
                if (topVillages.isNotEmpty()) {
                    sb.appendLine("- **Top Villages / Cities:** ${topVillages.joinToString(", ") { "${it.key} (${it.value})" }}")
                }
            }
        }

        return LocalFamilyFallbackResult(
            markdownText = sb.toString().trim(),
            matchedMembers = effectiveMembers.take(6),
            matchedBusinesses = fallbackBusinesses.take(4)
        )
    }
}

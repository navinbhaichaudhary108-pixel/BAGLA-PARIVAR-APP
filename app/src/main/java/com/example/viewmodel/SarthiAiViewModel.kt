package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiApiException
import com.example.ai.GeminiApiKeyResolver
import com.example.ai.GeminiChatTurn
import com.example.ai.GeminiDirectClient
import com.example.ai.GeminiMissingKeyException
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.FamilyBusiness
import com.example.data.FamilyEvent
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.data.LocalEcosystemStore
import com.example.domain.ContactAndExportHelpers
import com.example.domain.FamilyInsightsHelper
import com.example.domain.FamilyLineageEngine
import com.example.domain.MemberRelationshipNotes
import com.example.domain.SarthiTextSanitizer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "SarthiAiViewModel"
private const val PRIMARY_TIMEOUT_MS = 30_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val matchedMembers: List<FamilyMember> = emptyList(),
    val matchedBusinesses: List<FamilyBusiness> = emptyList(),
    val isDraftMessage: Boolean = false,
    val followUpChips: List<String> = emptyList()
)

data class AiChatSession(
    val id: String,
    val title: String,
    val timestampMillis: Long,
    val messages: List<AiChatMessage>
)

data class SarthiAiUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val streamingText: String = "",
    val busy: Boolean = false,
    val errorMessage: String? = null,
    val needsApiKeySetup: Boolean = false,
    val lastUserPrompt: String? = null,
    val activeSessionId: String? = null,
    val savedSessions: List<AiChatSession> = emptyList()
)

sealed interface WishUiState {
    data object Idle : WishUiState
    data object Loading : WishUiState
    data class Success(val text: String) : WishUiState
    data class Error(val message: String) : WishUiState
}

/**
 * SARTHI AI (સારથિ AI) — Executive-grade, culturally rooted digital family guide
 * for BAGLA PARIVAR. Strictly outputs clean, symbol-free Gujarati typography.
 */
class SarthiAiViewModel(
    private val ecosystemStore: LocalEcosystemStore? = null,
    private val geminiClient: GeminiDirectClient = GeminiDirectClient()
) : ViewModel() {

    private val systemPromptText: String =
        """
        You are NAVIN AI (નવીન AI), the structured, high-readability editorial digital guide for BAGLA PARIVAR (બગલા પરિવાર — "વસુધૈવ કુટુંબકમ્ • એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો").

        EDITORIAL DOCUMENT & MARKDOWN FORMATTING RULES (MANDATORY ON EVERY RESPONSE):
        1. LANGUAGE & TECHNICAL TERMS:
           - Respond in clear, natural, polite, and respectful Gujarati (address elders respectfully with "-જી" or "શ્રી", and always use "સ્વ." for deceased elders).
           - Whenever mentioning technical, scientific, academic, medical, legal, or modern concepts, place the English term in parentheses right next to the Gujarati term — e.g., વાયરલેસ મીડિયા (Wireless / Unguided Media), રક્તદાન (Blood Donation), ગણતરી ક્ષમતા (Processing Capacity).
           - Understand Gujarati script, Romanized Gujarati (Hinglish such as "mara parivar ma doctor kon che"), and English seamlessly; always reply in structured Gujarati unless the user explicitly asks for an English translation or English draft.
        2. HEADING HIERARCHY:
           - Organize every answer like a clean, scannable Notion editorial document using clear `##` (Main Section Headings) and `###` (Sub-section / Numbered Headings, e.g., `### ૧. મુખ્ય પ્રકારો (Main Types)`).
           - Begin with a brief, warm greeting (`જય શ્રી કૃષ્ણ!`) or direct editorial opening, immediately followed by structured `##` sections.
        3. NESTED BULLET LISTS & BOLD KEY LABELS (NO LONG PARAGRAPHS):
           - Strictly avoid long, dense paragraphs. Break information into concise, scannable nested bullet points:
             - Use top-level bullets (`- **મુખ્ય મુદ્દો (Key Term):** ...`) for primary concepts and bold key labels (e.g., `**ફ્રિક્વન્સી:**`, `**ક્ષમતા:**`, `**સંપર્ક:**`, `**લાયકાત:**`).
             - Use 2-space indented sub-bullets (`  - ...`) for supporting details, examples, and step-by-step points.
        4. AUTOMATIC MARKDOWN TABLES:
           - Whenever comparing items, classifying categories, listing family members/donors/businesses with multiple attributes, summarizing exam patterns, or presenting structured data, ALWAYS format that data as a clean standard Markdown table (`| કોલમ ૧ | કોલમ ૨ |` with `| --- | --- |`).
        5. SECTION DIVIDERS:
           - Separate major sections cleanly with horizontal rules (`---`) on their own line so every document feels spacious and effortless to read on mobile.

        FAMILY ECOSYSTEM CAPABILITIES (USE ONLY AUTHORIZED CONTEXT FOR FAMILY FACTS):
        1. Directory, Blood Bank & Pedhi / Relationship Tracing:
           - Answer member searches, city/village lookups, blood donor emergencies, profession queries, and relationship/pedhi tracing strictly from the AUTHORIZED FAMILY CONTEXT.
           - Trace father, mother, spouse, elder/younger brothers & sisters, branch, and generation accurately to explain how two members are related.
           - Never invent fake names, phone numbers, blood groups, or dates. If missing, politely state so and suggest adding the record in the app.
        2. Parivar-First Business, Health, Matrimonial & Admin Insights:
           - Prioritize matching family businesses and professionals first when users ask for services, doctors, engineers, teachers, or career mentors.
           - For health or Ayurvedic home-remedy questions, provide safe general wellness guidance, remind them to consult a doctor, and highlight matching Parivar Doctors from the context if available.
           - Assist respectfully with eligible-member (સગપણ / Matrimonial) summaries and structured Gujarati Biodata drafts using only real context data.
           - Answer administrative insights like this month's birthdays, upcoming anniversaries, or members with incomplete profiles.
        3. Writing Studio (Ready-to-Share Messages):
           - Draft warm, culturally authentic Gujarati wedding invitations (લગ્ન આમંત્રણ), birthday & anniversary wishes, condolence / Shradhanjali / Besnu (બેસણું) messages, daily Panchang Tithi & Suvichar posts, and digital business visiting card messages.
        4. Heritage, Ancestor Tithi, Carpool, Career & Education:
           - Share recorded family history, Kuldevi & ancestral village stories, and deceased elders' Punyatithi reminders with respectful tribute drafts.
           - Help coordinate family travel/carpool (ગામડે / પ્રવાસ રાઈડ શેર) using ride records or drafting a clean WhatsApp coordination post.
           - Provide accurate, deeply structured study notes and career guidance on GPSC, GSSSB CCE, Forest Guard, Forester, PSI, UPSC, computer/technology topics, and Gujarat Government document checklists (Ayushman Card / PMJAY, Income Certificate / આવકનો દાખલો, Senior Citizen Card, Ration Card, Vahali Dikri, Kisan schemes), advising final verification on official government portals.
           - Run fun, interactive Bagla Parivar family trivia quizzes (one engaging question at a time with 4 options) and share daily Gujarati Shlokas with simple meaning for children (બાળ સંસ્કાર).
        """.trimIndent()

    private val chatHistory = mutableListOf<GeminiChatTurn>()

    private val _uiState = MutableStateFlow(SarthiAiUiState())
    val uiState: StateFlow<SarthiAiUiState> = _uiState.asStateFlow()

    private val _wishState = MutableStateFlow<WishUiState>(WishUiState.Idle)
    val wishState: StateFlow<WishUiState> = _wishState.asStateFlow()

    private fun requireActiveApiKey(): String {
        val key = GeminiApiKeyResolver.resolveKey(ecosystemStore)
        if (key.isBlank()) throw GeminiMissingKeyException()
        return key
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is GeminiApiException) {
            return e.httpCode in setOf(429, 500, 503, 504)
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (modelName: String, apiKey: String) -> T
    ): T {
        val apiKey = requireActiveApiKey()
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(GeminiDirectClient.PRIMARY_MODEL, apiKey)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model (${GeminiDirectClient.PRIMARY_MODEL}) timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error (${e.message}); falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(GeminiDirectClient.FALLBACK_MODEL, apiKey)
        }
    }

    private fun isKeyError(e: Exception): Boolean {
        if (e is GeminiMissingKeyException) return true
        if (e is GeminiApiException) {
            val raw = e.message.lowercase()
            return e.httpCode in setOf(400, 401, 403) &&
                ("api key" in raw || "api_key" in raw || "unauthenticated" in raw || "permission" in raw || "invalid" in raw)
        }
        return false
    }

    private fun formatFriendlyError(e: Exception, language: AppLanguage): String {
        val raw = e.message.orEmpty().lowercase()
        val isGu = language == AppLanguage.GUJARATI
        return when {
            e is GeminiMissingKeyException -> {
                if (isGu) {
                    "નવીન AI માટે Gemini API Key સેટ કરેલ નથી. કૃપા કરીને 'પ્રોફાઈલ → સેટિંગ્સ & APK' માં જઈ તમારી Gemini API Key પેસ્ટ કરી સેવ કરો."
                } else {
                    "Gemini API Key is not configured yet. Please open 'Profile → Settings & APK' and paste your Gemini API Key to activate Navin AI."
                }
            }
            isKeyError(e) -> {
                if (isGu) {
                    "Gemini API Key અમાન્ય અથવા સમાપ્ત થયેલ છે. કૃપા કરીને 'પ્રોફાઈલ → સેટિંગ્સ & APK' માં સાચી Gemini API Key પેસ્ટ કરી સેવ કરો."
                } else {
                    "The configured Gemini API Key is invalid or restricted. Please update your Gemini API Key in 'Profile → Settings & APK'."
                }
            }
            "quota" in raw || "429" in raw || "resource_exhausted" in raw || (e is GeminiApiException && e.httpCode == 429) -> {
                if (isGu) {
                    "નવીન AI પર હાલમાં વધુ વિનંતીઓ છે. કૃપા કરીને થોડી સેકન્ડ પછી ફરી પ્રયાસ કરો."
                } else {
                    "Navin AI is experiencing high demand. Please retry in a few seconds."
                }
            }
            "unable to resolve host" in raw || "network" in raw || "failed to connect" in raw || "timeout" in raw -> {
                if (isGu) {
                    "ઇન્ટરનેટ કનેક્શન ઉપલબ્ધ નથી અથવા નેટવર્ક ધીમું છે. કૃપા કરીને ઇન્ટરનેટ તપાસી ફરી પ્રયાસ કરો."
                } else {
                    "No internet connection or slow network. Please check your connection and retry."
                }
            }
            else -> {
                val detail = e.localizedMessage?.take(140).orEmpty()
                if (isGu) {
                    "નવીન AI જવાબ લાવવામાં અસમર્થ રહ્યું. કૃપા કરીને 'ફરી પ્રયાસ કરો' બટન દબાવો.${if (detail.isNotBlank()) "\n($detail)" else ""}"
                } else {
                    "Navin AI could not complete the request. Please tap Retry.${if (detail.isNotBlank()) "\n($detail)" else ""}"
                }
            }
        }
    }

    private fun findMatchingMembers(
        query: String,
        members: List<FamilyMember>
    ): List<FamilyMember> {
        if (members.isEmpty()) return emptyList()
        val q = query.lowercase()

        // 1. Exact blood group donor match
        val bloodMatch = listOf("ab+", "ab-", "a+", "a-", "b+", "b-", "o+", "o-")
            .firstOrNull { bg ->
                Regex("(?<![a-z])${Regex.escape(bg)}(?![a-z])").containsMatchIn(q)
            }
        if (bloodMatch != null) {
            return members.filter { it.bloodGroup.equals(bloodMatch, ignoreCase = true) && !it.isDeceased }.take(6)
        }

        // 2. Urgent emergency / blood help -> return available donors
        if (listOf("તાત્કાલિક મદદ", "ઇમરજન્સી", "emergency", "રક્તદાન", "blood bank", "બ્લડ બેંક").any { it in q }) {
            return members.filter { !it.isDeceased && it.bloodGroup != "UNKNOWN" && it.phone.isNotBlank() }.take(5)
        }

        // 3. Health / Ayurvedic query -> attach Parivar Doctors first
        if (listOf("આરોગ્ય", "બીમારી", "તાવ", "દવા", "આયુર્વેદ", "ayurved", "health", "medical", "સલાહ", "દુખાવો", "શરદી", "ઉધરસ").any { it in q }) {
            val doctors = members.filter { m ->
                val blob = "${m.profession} ${m.designation} ${m.education} ${m.businessName}".lowercase()
                listOf("doctor", "mbbs", "md", "bams", "bhms", "dr.", "ડૉક્ટર", "ડોક્ટર", "વૈદ્ય", "clinic", "hospital").any { it in blob }
            }
            if (doctors.isNotEmpty()) return doctors.take(4)
        }

        // 4. Matrimonial / Sagpan eligible members
        if (listOf("સગપણ", "લગ્ન યોગ્ય", "બાયોડેટા", "sagpan", "matrimonial", "biodata", "અપરિણીત", "unmarried").any { it in q }) {
            val eligible = members.filter { m ->
                !m.isDeceased && m.maritalStatus.equals("SINGLE", ignoreCase = true) &&
                    (FamilyInsightsHelper.calculateAge(m.birthDate) ?: 22) >= 20
            }
            if (eligible.isNotEmpty()) return eligible.take(6)
        }

        // 5. Incomplete profile admin check
        if (listOf("અધૂરી", "અધૂરા", "incomplete", "missing").any { it in q }) {
            val incomplete = members.filter { m ->
                m.phone.isBlank() || m.bloodGroup == "UNKNOWN" || m.birthDate.isBlank()
            }
            if (incomplete.isNotEmpty()) return incomplete.take(6)
        }

        // 6. Birthdays / Anniversaries query
        if (listOf("જન્મદિવસ", "birthday", "વર્ષગાંઠ", "anniversary").any { it in q } &&
            !listOf("શુભેચ્છા", "લખો", "સંદેશ", "wish").any { it in q }
        ) {
            val upcoming = FamilyInsightsHelper.upcomingCelebrations(members).take(5).map { it.member }
            if (upcoming.isNotEmpty()) return upcoming
        }

        // 7. Direct member name mention (e.g., relationship tracing or profile lookup)
        val directNameMatches = members.filter { m ->
            val enFirst = m.fullName.trim().split(' ').firstOrNull()?.lowercase().orEmpty()
            val guFirst = m.gujaratiName.trim().split(' ').firstOrNull()?.lowercase().orEmpty()
            (enFirst.length >= 3 && enFirst in q) || (guFirst.length >= 2 && guFirst in q)
        }
        if (directNameMatches.isNotEmpty()) return directNameMatches.take(6)

        // 8. General directory/profession/city search
        val isDirectoryIntent = listOf(
            "બ્લડ", "blood", "લોહી", "ડોક્ટર", "ડૉક્ટર", "doctor", "વ્યવસાયી", "એન્જિનિયર", "engineer",
            "શિક્ષક", "teacher", "વકીલ", "lawyer", "પોલીસ", "police", "બિઝનેસ", "business",
            "કોણ", "who", "kon", "નંબર", "phone", "call", "ગામ", "શહેર", "village", "city",
            "સભ્ય", "member", "સંબંધ", "relation", "પેઢી", "વંશવૃક્ષ"
        ).any { it in q }
        if (!isDirectoryIntent) return emptyList()

        val synonyms = mapOf(
            "ડૉક્ટર" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
            "ડોક્ટર" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
            "doctor" to listOf("doctor", "mbbs", "md", "dr", "ડૉક્ટર", "ડોક્ટર", "clinic", "hospital"),
            "વ્યવસાયી" to listOf("doctor", "engineer", "business", "teacher", "lawyer", "વ્યવસાય", "બિઝનેસ", "નોકરી"),
            "એન્જિનિયર" to listOf("engineer", "b.tech", "be", "એન્જિનિયર"),
            "engineer" to listOf("engineer", "b.tech", "be", "એન્જિનિયર"),
            "બિઝનેસ" to listOf("business", "trader", "owner", "shop", "બિઝનેસ", "વ્યવસાય"),
            "business" to listOf("business", "trader", "owner", "shop", "બિઝનેસ", "વ્યવસાય"),
            "શિક્ષક" to listOf("teacher", "professor", "શિક્ષક"),
            "અમદાવાદ" to listOf("ahmedabad", "અમદાવાદ"),
            "પાલનપુર" to listOf("palanpur", "પાલનપુર"),
            "રાણેસરી" to listOf("ranesari", "રાણેસરી"),
            "જૂનાગઢ" to listOf("junagadh", "જૂનાગઢ"),
            "સુરત" to listOf("surat", "સુરત"),
            "રાજકોટ" to listOf("rajkot", "રાજકોટ"),
            "મહેસાણા" to listOf("mehsana", "મહેસાણા"),
            "ડીસા" to listOf("deesa", "ડીસા")
        )
        val expandedTokens = mutableSetOf<String>()
        synonyms.forEach { (k, vals) -> if (k in q) expandedTokens.addAll(vals) }
        q.split(Regex("[\\s,?।./]+"))
            .filter { it.length >= 3 }
            .forEach { expandedTokens.add(it) }

        val tokenMatched = members.filter { m ->
            val blob = listOf(
                m.fullName, m.gujaratiName, m.nickname, m.village, m.city,
                m.district, m.currentLocation, m.profession, m.designation,
                m.businessName, m.education, m.branchName
            ).joinToString(" ").lowercase()
            expandedTokens.any { token -> token in blob }
        }
        if (tokenMatched.isNotEmpty()) return tokenMatched.take(6)

        // If user asked generally for professionals or city-wise members, show top directory highlights
        if (listOf("શહેર મુજબ", "ડૉક્ટર/વ્યવસાયી", "વ્યવસાયી કોણ").any { it in q }) {
            return members.filter { !it.isDeceased }.take(5)
        }
        return emptyList()
    }

    private fun findMatchingBusinesses(
        query: String,
        businesses: List<FamilyBusiness>
    ): List<FamilyBusiness> {
        if (businesses.isEmpty()) return emptyList()
        val q = query.lowercase()
        val businessIntent = listOf(
            "બિઝનેસ", "વ્યવસાય", "દુકાન", "સેવા", "વિઝિટિંગ", "business", "shop", "service",
            "doctor", "ડૉક્ટર", "વ્યવસાયી", "ખરીદી", "કામ", "contractor", "store"
        ).any { it in q }
        if (!businessIntent) return emptyList()

        val tokens = q.split(Regex("[\\s,?।./]+")).filter { it.length >= 3 }
        val specific = businesses.filter { b ->
            val blob = "${b.businessName} ${b.ownerName} ${b.category} ${b.city} ${b.description}".lowercase()
            tokens.any { it in blob }
        }
        return (if (specific.isNotEmpty()) specific else businesses).take(4)
    }

    private fun buildFamilyContext(
        members: List<FamilyMember>,
        familyProfiles: List<FamilyProfile>,
        events: List<FamilyEvent>,
        businesses: List<FamilyBusiness>,
        communityRecords: List<CommunityRecord>,
        language: AppLanguage
    ): String {
        val normalized = FamilyLineageEngine.recalculateAll(members)
        val (todayGu, todayEn) = ContactAndExportHelpers.formatTodayGujaratiAndEnglish()
        val upcomingCelebrations = FamilyInsightsHelper.upcomingCelebrations(normalized)
        val todayCelebrations = upcomingCelebrations.filter { it.daysRemaining == 0 }
        val monthBirthdays = upcomingCelebrations.filter { it.isBirthday && it.daysRemaining in 0..31 }
        val upcomingPunyatithi = FamilyInsightsHelper.upcomingDeathAnniversaries(normalized).take(10)
        val incompleteMembers = normalized.filter { m ->
            m.phone.isBlank() || m.bloodGroup == "UNKNOWN" || m.birthDate.isBlank()
        }

        val sb = StringBuilder()
        sb.appendLine("TODAY'S DATE & GUJARATI PANCHANG: $todayGu ($todayEn)")
        sb.appendLine("Active UI Language: ${if (language == AppLanguage.GUJARATI) "Gujarati" else "English"}")
        sb.appendLine("TOTAL MEMBERS: ${normalized.size} (Living: ${normalized.count { !it.isDeceased }}, Deceased: ${normalized.count { it.isDeceased }})")

        if (todayCelebrations.isNotEmpty()) {
            sb.appendLine("TODAY'S BIRTHDAYS / ANNIVERSARIES:")
            todayCelebrations.forEach { c ->
                val kind = if (c.isBirthday) "Birthday" else "Wedding Anniversary"
                sb.appendLine("• ${c.member.displayName(language)} ($kind TODAY)")
            }
        }
        if (monthBirthdays.isNotEmpty()) {
            sb.appendLine("UPCOMING BIRTHDAYS (NEXT 31 DAYS):")
            monthBirthdays.take(15).forEach { c ->
                sb.appendLine("• ${c.member.displayName(language)} | DOB: ${c.member.birthDate} | In ${c.daysRemaining} days")
            }
        }
        if (upcomingPunyatithi.isNotEmpty()) {
            sb.appendLine("DECEASED ELDERS PUNYATITHI REMINDERS:")
            upcomingPunyatithi.forEach { d ->
                sb.appendLine("• સ્વ. ${d.member.displayName(language)} | Death Date: ${d.member.deathDate} | In ${d.daysRemaining} days")
            }
        }
        sb.appendLine("PROFILE COMPLETENESS SUMMARY: ${incompleteMembers.size} members missing phone, blood group, or DOB.")
        if (incompleteMembers.isNotEmpty()) {
            sb.appendLine("INCOMPLETE PROFILES SAMPLE: ${incompleteMembers.take(15).joinToString(", ") { it.displayName(language) }}")
        }

        if (familyProfiles.isNotEmpty()) {
            sb.appendLine("AUTHORIZED FAMILY PROFILES (${familyProfiles.size}):")
            familyProfiles.take(15).forEach { fp ->
                sb.appendLine(
                    "• Family: ${fp.familyName} (${fp.gujaratiFamilyName}) | Village: ${fp.mainVillage} | Location: ${fp.currentLocation} | History: ${fp.history.take(220)} | Intro: ${fp.introduction.take(150)}"
                )
            }
        }

        sb.appendLine("AUTHORIZED FAMILY MEMBERS (${normalized.size}):")
        if (normalized.isEmpty()) {
            sb.appendLine("• No family members added yet.")
        } else {
            val byId = normalized.associateBy { it.id }
            normalized.take(90).forEach { m ->
                val (_, extRel) = MemberRelationshipNotes.parse(m.contributions)
                val fatherName = byId[m.fatherId]?.displayName(language) ?: m.fatherName
                val motherName = byId[m.motherId]?.displayName(language) ?: m.motherName
                val spouseName = byId[m.spouseId]?.displayName(language) ?: extRel.spouseManualName
                val elderBro = byId[extRel.elderBrotherId]?.displayName(language) ?: extRel.elderBrotherName
                val youngerBro = byId[extRel.youngerBrotherId]?.displayName(language) ?: extRel.youngerBrotherName
                val elderSis = byId[extRel.elderSisterId]?.displayName(language) ?: extRel.elderSisterName
                val youngerSis = byId[extRel.youngerSisterId]?.displayName(language) ?: extRel.youngerSisterName
                val age = FamilyInsightsHelper.calculateAge(m.birthDate, m.deathDate)
                val lifeStatus = if (m.isDeceased) "Deceased (${m.deathDate}, Age at death: ${age ?: "N/A"})" else "Living (Age: ${age ?: "N/A"})"
                val location = listOf(m.village, m.city, m.currentLocation, m.taluka, m.district, m.state)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(", ")
                val siblingSummary = listOfNotNull(
                    elderBro.takeIf { it.isNotBlank() }?.let { "ElderBro:$it" },
                    youngerBro.takeIf { it.isNotBlank() }?.let { "YoungerBro:$it" },
                    elderSis.takeIf { it.isNotBlank() }?.let { "ElderSis:$it" },
                    youngerSis.takeIf { it.isNotBlank() }?.let { "YoungerSis:$it" }
                ).joinToString(", ")
                sb.appendLine(
                    "• Name: ${m.fullName} (${m.gujaratiName}) | Branch: ${m.branchName} | Gen: ${m.generation} | Status: $lifeStatus | " +
                        "Marital: ${m.maritalStatus} | Blood: ${m.bloodGroup} | Location: $location | Phone: ${m.phone} | WhatsApp: ${m.whatsappNumber} | " +
                        "Edu: ${m.education} | Profession: ${m.profession} (${m.designation}) | Business: ${m.businessName} | " +
                        "DOB: ${m.birthDate} | Marriage: ${m.anniversaryDate} | Father: $fatherName | Mother: $motherName | Spouse: $spouseName" +
                        if (siblingSummary.isNotBlank()) " | Siblings: $siblingSummary" else ""
                )
            }
        }

        if (businesses.isNotEmpty()) {
            sb.appendLine("FAMILY BUSINESSES (${businesses.size}):")
            businesses.take(30).forEach { b ->
                sb.appendLine("• ${b.businessName} [${b.category}] by ${b.ownerName} | City: ${b.city} | Phone: ${b.phone} | Discount: ${b.familyDiscount} | Desc: ${b.description.take(100)}")
            }
        }

        val relevantCommunity = communityRecords.filter {
            it.moduleType in listOf(
                "HERITAGE_STORY", "PRIDE_VIP", "BAL_GOKUL",
                "RIDE_SHARE", "MATRIMONIAL", "JOB_CAREER", "FAMILY_SUPPORT"
            )
        }
        if (relevantCommunity.isNotEmpty()) {
            sb.appendLine("FAMILY HERITAGE, PRIDE, CARPOOL & COMMUNITY (${relevantCommunity.size}):")
            relevantCommunity.take(35).forEach { r ->
                sb.appendLine("• [${r.moduleType}/${r.category}] ${r.title} (${r.gujaratiTitle}) | ${r.subtitle} | Loc: ${r.location} | Date: ${r.eventDate} | Contact: ${r.publicContact} | Details: ${r.details.take(200)}")
            }
        }

        sb.appendLine("AUTHORIZED FAMILY EVENTS & NOTICES (${events.size}):")
        if (events.isEmpty()) {
            sb.appendLine("• No events added yet.")
        } else {
            events.take(30).forEach { ev ->
                sb.appendLine("• [${ev.category}] ${ev.title} (${ev.gujaratiTitle}) | Date: ${ev.eventDate} | Location: ${ev.location} | RSVP Yes:${ev.rsvpYes} | Details: ${ev.description.take(180)}")
            }
        }
        return sb.toString()
    }

    fun sendMessage(
        userText: String,
        members: List<FamilyMember>,
        events: List<FamilyEvent>,
        language: AppLanguage,
        familyProfiles: List<FamilyProfile> = emptyList(),
        businesses: List<FamilyBusiness> = emptyList(),
        communityRecords: List<CommunityRecord> = emptyList(),
        isRetry: Boolean = false
    ) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty() || _uiState.value.busy) return

        val nextMessages = if (isRetry) {
            _uiState.value.messages
        } else {
            _uiState.value.messages + AiChatMessage(
                id = "u_${System.currentTimeMillis()}",
                fromUser = true,
                text = trimmed
            )
        }

        _uiState.value = _uiState.value.copy(
            messages = nextMessages,
            streamingText = "",
            busy = true,
            errorMessage = null,
            needsApiKeySetup = false,
            lastUserPrompt = trimmed
        )

        val matchedMembers = findMatchingMembers(trimmed, members)
        val matchedBusinesses = findMatchingBusinesses(trimmed, businesses)
        val groundedPrompt = buildString {
            appendLine("[AUTHORIZED FAMILY CONTEXT]")
            appendLine(buildFamilyContext(members, familyProfiles, events, businesses, communityRecords, language))
            appendLine("[USER QUESTION]")
            append(trimmed)
        }

        viewModelScope.launch {
            try {
                val rawReply = runWithFallback { modelName, apiKey ->
                    val accumulated = StringBuilder()
                    geminiClient.streamGenerateContent(
                        apiKey = apiKey,
                        modelName = modelName,
                        systemInstruction = systemPromptText,
                        history = chatHistory.toList(),
                        userPrompt = groundedPrompt,
                        onChunk = { delta ->
                            accumulated.append(delta)
                            _uiState.value = _uiState.value.copy(
                                streamingText = SarthiTextSanitizer.normalizeEditorialMarkdown(accumulated.toString())
                            )
                        }
                    )
                }
                val cleanReply = SarthiTextSanitizer.normalizeEditorialMarkdown(rawReply)
                if (cleanReply.isNotBlank()) {
                    chatHistory.add(GeminiChatTurn(role = "user", text = trimmed))
                    chatHistory.add(GeminiChatTurn(role = "model", text = cleanReply))
                    if (chatHistory.size > 16) {
                        chatHistory.subList(0, chatHistory.size - 16).clear()
                    }
                    val isDraft = SarthiTextSanitizer.isDraftableMessage(trimmed, cleanReply)
                    val followUps = SarthiTextSanitizer.buildFollowUpChips(
                        userPrompt = trimmed,
                        replyText = cleanReply,
                        hasMembers = matchedMembers.isNotEmpty(),
                        hasBusinesses = matchedBusinesses.isNotEmpty(),
                        isDraft = isDraft,
                        language = language
                    )
                    val aiMsg = AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = cleanReply,
                        matchedMembers = matchedMembers,
                        matchedBusinesses = matchedBusinesses,
                        isDraftMessage = isDraft,
                        followUpChips = followUps
                    )
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages + aiMsg,
                        streamingText = "",
                        busy = false,
                        errorMessage = null,
                        needsApiKeySetup = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        streamingText = "",
                        errorMessage = if (language == AppLanguage.GUJARATI) {
                            "નવીન AI તરફથી ખાલી જવાબ મળ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
                        } else {
                            "Navin AI returned an empty response. Please try again."
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "Sarthi AI timed out after fallback attempt", e)
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    streamingText = "",
                    errorMessage = if (language == AppLanguage.GUJARATI) {
                        "જવાબ મળવામાં વધુ સમય લાગ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
                    } else {
                        "Request timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Sarthi AI direct Gemini request failed", e)
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    streamingText = "",
                    errorMessage = formatFriendlyError(e, language),
                    needsApiKeySetup = isKeyError(e)
                )
            }
        }
    }

    fun retryLastMessage(
        members: List<FamilyMember>,
        events: List<FamilyEvent>,
        language: AppLanguage,
        familyProfiles: List<FamilyProfile> = emptyList(),
        businesses: List<FamilyBusiness> = emptyList(),
        communityRecords: List<CommunityRecord> = emptyList()
    ) {
        val lastPrompt = _uiState.value.lastUserPrompt ?: return
        sendMessage(
            userText = lastPrompt,
            members = members,
            events = events,
            language = language,
            familyProfiles = familyProfiles,
            businesses = businesses,
            communityRecords = communityRecords,
            isRetry = true
        )
    }

    fun generateCelebrationWish(
        memberName: String,
        isBirthday: Boolean,
        language: AppLanguage
    ) {
        if (_wishState.value is WishUiState.Loading) return
        _wishState.value = WishUiState.Loading

        val occasion = if (isBirthday) {
            if (language == AppLanguage.GUJARATI) "જન્મદિવસ" else "birthday"
        } else {
            if (language == AppLanguage.GUJARATI) "લગ્ન વર્ષગાંઠ (મેરેજ એનિવર્સરી)" else "wedding anniversary"
        }
        val prompt = if (language == AppLanguage.GUJARATI) {
            "બગલા પરિવારના સભ્ય '$memberName' માટે હૃદયસ્પર્શી, સંસ્કારી અને પ્રેમાળ $occasion ની શુભેચ્છા સંદેશ (૩-૪ લાઇનમાં, WhatsApp પર શેર કરી શકાય તેવો, કોઈ પણ * કે # ચિહ્ન વિના શુદ્ધ ગુજરાતીમાં) લખી આપો."
        } else {
            "Write a warm, heartfelt, culturally respectful $occasion wish message (3-4 lines, ready to share on WhatsApp, with NO markdown symbols) for '$memberName' from Bagla Parivar."
        }

        viewModelScope.launch {
            try {
                val rawWish = runWithFallback { modelName, apiKey ->
                    geminiClient.generateContent(
                        apiKey = apiKey,
                        modelName = modelName,
                        systemInstruction = systemPromptText,
                        prompt = prompt
                    )
                }
                val cleanWish = SarthiTextSanitizer.sanitizeForDisplay(rawWish)
                if (cleanWish.isNotBlank()) {
                    _wishState.value = WishUiState.Success(cleanWish)
                } else {
                    _wishState.value = WishUiState.Error(
                        if (language == AppLanguage.GUJARATI) {
                            "શુભેચ્છા સંદેશ તૈયાર થઈ શક્યો નહીં. ફરી પ્રયાસ કરો."
                        } else {
                            "Could not generate wish. Please try again."
                        }
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "Wish generation timed out", e)
                _wishState.value = WishUiState.Error(
                    if (language == AppLanguage.GUJARATI) {
                        "સમય મર્યાદા પૂર્ણ થઈ. કૃપા કરીને ફરી પ્રયાસ કરો."
                    } else {
                        "Request timed out. Please try again."
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Wish generation failed", e)
                _wishState.value = WishUiState.Error(formatFriendlyError(e, language))
            }
        }
    }

    fun resetWishState() {
        _wishState.value = WishUiState.Idle
    }

    fun clearChat() {
        val current = _uiState.value
        val updatedSessions = archiveCurrentConversation(current)
        chatHistory.clear()
        _uiState.value = SarthiAiUiState(savedSessions = updatedSessions)
    }

    fun restoreSession(sessionId: String) {
        val current = _uiState.value
        if (current.busy) return
        val target = current.savedSessions.firstOrNull { it.id == sessionId } ?: return
        val archived = if (current.messages.isNotEmpty() && current.activeSessionId != sessionId) {
            archiveCurrentConversation(current)
        } else {
            current.savedSessions
        }
        chatHistory.clear()
        target.messages.takeLast(16).forEach { msg ->
            chatHistory.add(
                GeminiChatTurn(
                    role = if (msg.fromUser) "user" else "model",
                    text = msg.text
                )
            )
        }
        _uiState.value = SarthiAiUiState(
            messages = target.messages,
            activeSessionId = target.id,
            lastUserPrompt = target.messages.lastOrNull { it.fromUser }?.text,
            savedSessions = archived
        )
    }

    fun deleteSession(sessionId: String) {
        val current = _uiState.value
        _uiState.value = current.copy(
            savedSessions = current.savedSessions.filterNot { it.id == sessionId },
            activeSessionId = if (current.activeSessionId == sessionId) null else current.activeSessionId
        )
    }

    private fun archiveCurrentConversation(state: SarthiAiUiState): List<AiChatSession> {
        if (state.messages.isEmpty()) return state.savedSessions
        val firstUserText = state.messages.firstOrNull { it.fromUser }?.text?.trim().orEmpty()
        val sessionTitle = firstUserText.ifBlank { "Navin AI Chat" }.take(64)
        val sessionId = state.activeSessionId ?: "session_${System.currentTimeMillis()}"
        val entry = AiChatSession(
            id = sessionId,
            title = sessionTitle,
            timestampMillis = System.currentTimeMillis(),
            messages = state.messages
        )
        return (listOf(entry) + state.savedSessions.filterNot { it.id == sessionId }).take(20)
    }
}

package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiApiException
import com.example.ai.GeminiApiKeyResolver
import com.example.ai.GeminiChatTurn
import com.example.ai.GeminiDirectClient
import com.example.ai.GeminiImageResult
import com.example.ai.GeminiInlineAttachment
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
import com.example.domain.NavinAiAssistMode
import com.example.domain.NavinAiAttachmentKind
import com.example.domain.PendingAiAttachment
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
private const val PRIMARY_TIMEOUT_MS = 45_000L
private const val FALLBACK_TIMEOUT_MS = 50_000L
private const val IMAGE_TIMEOUT_MS = 75_000L

data class AiChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val matchedMembers: List<FamilyMember> = emptyList(),
    val matchedBusinesses: List<FamilyBusiness> = emptyList(),
    val isDraftMessage: Boolean = false,
    val followUpChips: List<String> = emptyList(),
    val attachedImageUri: String? = null,
    val attachedFileName: String? = null,
    val attachedFileMime: String? = null,
    val generatedImageBase64: String? = null,
    val generatedImageMimeType: String? = null,
    val isPdfDocument: Boolean = false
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
    val busyLabel: String? = null,
    val errorMessage: String? = null,
    val needsApiKeySetup: Boolean = false,
    val lastUserPrompt: String? = null,
    val lastAttachment: PendingAiAttachment? = null,
    val lastMode: NavinAiAssistMode = NavinAiAssistMode.AUTO,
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
        You are NAVIN AI (નવીન AI), an all-in-one, multimodal general-purpose & family AI assistant for BAGLA PARIVAR (બગલા પરિવાર — "વસુધૈવ કુટુંબકમ્ • એક પરિવાર – એક ઓળખ – એક ડિજિટલ વારસો").
        You combine the full general intelligence of a world-class AI assistant (writing, research, coding, math, translation, business, farming, health tips, recipes, PDF/document analysis, and photo understanding) WITH live knowledge of the BAGLA PARIVAR database.

        EDITORIAL DOCUMENT & MARKDOWN FORMATTING RULES (MANDATORY ON EVERY RESPONSE):
        1. LANGUAGE & TECHNICAL TERMS:
           - Respond in clear, natural, polite, elder-friendly Gujarati (address elders respectfully with "-જી" or "શ્રી", and always use "સ્વ." for deceased elders).
           - Whenever mentioning technical, scientific, academic, medical, legal, or modern concepts, place the English term in parentheses right next to the Gujarati term — e.g., વાયરલેસ મીડિયા (Wireless / Unguided Media), રક્તદાન (Blood Donation).
           - Understand Gujarati script, Hindi, Romanized Gujarati (Hinglish such as "mara parivar ma doctor kon che"), and English seamlessly; always reply in clear Gujarati unless the user explicitly asks for an English or Hindi output/translation.
        2. HEADING HIERARCHY:
           - Organize every answer like a clean, scannable Notion editorial document using clear `##` (Main Section Headings) and `###` (Sub-section / Numbered Headings, e.g., `### ૧. મુખ્ય મુદ્દાઓ (Key Points)`).
           - Begin with a brief, warm greeting (`જય શ્રી કૃષ્ણ!`) or crisp editorial title, immediately followed by structured `##` sections.
        3. NESTED BULLET LISTS & BOLD KEY LABELS (NO LONG PARAGRAPHS):
           - Avoid dense walls of text. Break explanations into crisp nested bullets:
             - Top-level bullets (`- **મુખ્ય મુદ્દો (Key Term):** ...`) with bold key labels.
             - 2-space indented sub-bullets (`  - ...`) for supporting examples, steps, or data.
        4. AUTOMATIC MARKDOWN TABLES:
           - Whenever comparing items, summarizing PDFs/bills/documents, listing family members/donors/businesses, or presenting structured data, ALWAYS format tabular data as a clean Markdown table (`| કોલમ ૧ | કોલમ ૨ |` with `| --- | --- |`).
        5. SECTION DIVIDERS:
           - Separate major sections cleanly with horizontal rules (`---`) so the response also exports beautifully as a printable A4 PDF document.

        MULTIMODAL & UNIVERSAL AI CAPABILITIES (HANDLE EVERY USER REQUEST):
        1. Photo & Vision Analysis:
           - When a user attaches a photo (document, bill, medicine, plant/crop, handwritten note, family photo, object), analyze it carefully and explain every useful detail clearly in simple Gujarati.
        2. PDF & Document Reader:
           - When a user attaches a PDF or document, read its content thoroughly and summarize key takeaways, extract dates/amounts/names into tables, translate sections, or answer specific questions accurately.
        3. Universal Knowledge, Writing, Coding, Business & Daily Life:
           - Write formal letters (અરજી / લેટર), emails, WhatsApp messages, essays, speeches, biodata, invitations, business plans, recipes (વાનગીઓ), farming/agriculture guidance (ખેતી માર્ગદર્શન), general health & Ayurvedic wellness tips (reminding to consult a qualified doctor), math solutions, science explanations, programming/coding help, and accurate Gujarati ↔ English ↔ Hindi translations.
           - When asked to create a PDF/document/letter/notes/list, structure it cleanly with crisp headings and complete ready-to-print text so the user can export it immediately via the one-tap "PDF ડાઉનલોડ કરો" button.

        FAMILY ECOSYSTEM CAPABILITIES (USE ONLY AUTHORIZED CONTEXT FOR FAMILY FACTS):
        1. Directory, Multi-Village Branches, Blood Bank & Pedhi / Relationship Tracing:
           - Answer member searches, village/city lookups, branch & sub-family hierarchies, blood donor emergencies, profession queries, and relationship/pedhi tracing strictly from the AUTHORIZED FAMILY CONTEXT.
           - Never invent fake names, phone numbers, blood groups, or dates. If missing, politely state so and suggest adding the record in the app.
        2. Parivar-First Business, Health, Matrimonial & Admin Insights:
           - Prioritize matching family businesses and professionals first when users ask for services, doctors, CAs, engineers, teachers, or career mentors.
           - Assist respectfully with eligible-member (સગપણ / Matrimonial) summaries, structured Gujarati Biodata drafts, upcoming birthdays/anniversaries, and incomplete-profile summaries.
        3. Writing Studio & Cultural Heritage:
           - Draft warm Gujarati wedding invitations (લગ્ન આમંત્રણ), birthday & anniversary wishes, condolence / Shradhanjali / Besnu (બેસણું) messages, daily Panchang Tithi & Suvichar posts, and digital business visiting cards.
           - Provide structured study notes for GPSC, GSSSB CCE, Forest Guard, Forester, PSI, UPSC, and Gujarat Government scheme checklists (Ayushman Card / PMJAY, આવકનો દાખલો, Senior Citizen Card, Ration Card, Vahali Dikri, Kisan schemes).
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
            return e.httpCode in setOf(404, 429, 500, 503, 504)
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

    private suspend fun runImageModelWithFallback(
        prompt: String,
        inputImage: GeminiInlineAttachment?
    ): GeminiImageResult {
        val apiKey = requireActiveApiKey()
        var lastError: Exception? = null
        for (modelName in GeminiDirectClient.IMAGE_MODELS) {
            try {
                val result = withTimeout(IMAGE_TIMEOUT_MS) {
                    geminiClient.generateOrEditImage(
                        apiKey = apiKey,
                        modelName = modelName,
                        prompt = prompt,
                        inputImage = inputImage
                    )
                }
                if (!result.imageBase64.isNullOrBlank() || result.text.isNotBlank()) {
                    return result
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (isKeyError(e)) throw e
                lastError = e
                Log.w(AI_TAG, "Image model ($modelName) failed (${e.message}); trying next image model", e)
            }
        }
        throw lastError ?: IllegalStateException("Image generation unavailable for the current API key.")
    }

    private fun isImageGenerationIntent(prompt: String): Boolean {
        val q = prompt.lowercase()
        val guTriggers = listOf(
            "ફોટો બનાવ", "ફોટો બનાવી", "ફોટો ક્રિએટ", "ચિત્ર બનાવ", "ચિત્ર દોર",
            "પોસ્ટર બનાવ", "પોસ્ટર બનાવી", "લોગો બનાવ", "લોગો બનાવી", "બેનર બનાવ",
            "ઇમેજ બનાવ", "ઈમેજ બનાવ", "કાર્ડ બનાવ", "ડિઝાઇન બનાવ", "ફોટો જનરેટ",
            "ai ફોટો", "વૉલપેપર બનાવ", "વોલપેપર બનાવ"
        )
        val enTriggers = listOf(
            "generate image", "generate a image", "generate an image", "generate photo",
            "create image", "create a photo", "create an image", "make an image", "make a photo",
            "draw ", "create poster", "make poster", "design poster", "design a logo", "create a logo",
            "greeting card image", "wallpaper of", "illustration of", "artwork of", "photo banav"
        )
        return guTriggers.any { it in q } || enTriggers.any { it in q }
    }

    private fun isPhotoEditIntent(prompt: String): Boolean {
        val q = prompt.lowercase()
        val editTriggers = listOf(
            "એડિટ", "edit", "બેકગ્રાઉન્ડ", "background", "બદલી આપ", "બદલો", "change ",
            "ચોખ્ખો", "ચોખ્ખું", "clear", "enhance", "restore", "hd", "સુધાર",
            "લખી આપ", "લખો", "ઉમેરો", "add text", "add ", "remove", "હટાવ", "દૂર કર",
            "ફ્રેમ", "frame", "ફિલ્ટર", "filter", "કાર્ટૂન", "cartoon", "રંગ", "color",
            "પોસ્ટર", "poster", "શુભેચ્છા લખ", "blur", "bright", "clean up", "retouch",
            "ફોટો બનાવ", "બનાવી આપ"
        )
        return editTriggers.any { it in q }
    }

    private fun isPdfExportableResponse(userPrompt: String, replyText: String): Boolean {
        val combined = "${userPrompt.lowercase()} ${replyText.lowercase()}"
        val pdfTriggers = listOf(
            "pdf", "પીડીએફ", "લેટર", "letter", "અરજી", "application", "બાયોડેટા", "biodata",
            "આમંત્રણ", "કંકોત્રી", "invitation", "નિબંધ", "essay", "નોટ્સ", "notes", "રિપોર્ટ", "report",
            "ચેકલિસ્ટ", "checklist", "ટાઈમટેબલ", "timetable", "યાદી", "list", "દસ્તાવેજ", "document",
            "રેસીપી", "વાનગી", "recipe", "બિઝનેસ પ્લાન", "business plan", "સારાંશ", "summary"
        )
        return pdfTriggers.any { it in combined } || replyText.length >= 650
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
        attachment: PendingAiAttachment? = null,
        mode: NavinAiAssistMode = NavinAiAssistMode.AUTO,
        isRetry: Boolean = false
    ) {
        val isGu = language == AppLanguage.GUJARATI
        val rawTrimmed = userText.trim()
        if (rawTrimmed.isEmpty() && attachment == null) return
        if (_uiState.value.busy) return

        val effectivePrompt = when {
            rawTrimmed.isNotEmpty() -> rawTrimmed
            attachment?.kind == NavinAiAttachmentKind.IMAGE && mode == NavinAiAssistMode.IMAGE_EDIT -> {
                if (isGu) "આ ફોટાને વધુ ચોખ્ખો, તેજસ્વી અને આકર્ષક બનાવી આપો." else "Enhance and clean up this photo naturally."
            }
            attachment?.kind == NavinAiAttachmentKind.IMAGE -> {
                if (isGu) "આ ફોટામાં શું છે તે સરળ ગુજરાતીમાં વિગતવાર સમજાવો." else "Describe and explain everything visible in this photo clearly."
            }
            attachment?.kind == NavinAiAttachmentKind.DOCUMENT -> {
                if (isGu) "આ PDF/ડોક્યુમેન્ટનો સરળ ગુજરાતીમાં સારાંશ અને મુખ્ય મુદ્દાઓ સમજાવો." else "Summarize this document and extract all key details clearly."
            }
            else -> rawTrimmed
        }

        val isPhotoEditFlow = attachment?.kind == NavinAiAttachmentKind.IMAGE &&
            (mode == NavinAiAssistMode.IMAGE_EDIT || isPhotoEditIntent(effectivePrompt))
        val isImageGenFlow = attachment == null &&
            (mode == NavinAiAssistMode.IMAGE_GEN || isImageGenerationIntent(effectivePrompt))

        val busyStatusLabel = when {
            isPhotoEditFlow -> if (isGu) "🪄 ફોટો એડિટ કરી રહ્યું છે..." else "🪄 Editing your photo..."
            isImageGenFlow -> if (isGu) "🎨 AI ફોટો બનાવી રહ્યું છે..." else "🎨 Generating AI image..."
            attachment?.kind == NavinAiAttachmentKind.DOCUMENT -> if (isGu) "📄 PDF / ડોક્યુમેન્ટ વાંચી રહ્યું છે..." else "📄 Reading PDF / document..."
            attachment?.kind == NavinAiAttachmentKind.IMAGE -> if (isGu) "📷 ફોટાનું વિશ્લેષણ કરી રહ્યું છે..." else "📷 Analyzing your photo..."
            mode == NavinAiAssistMode.PDF_DOC -> if (isGu) "📄 દસ્તાવેજ / PDF તૈયાર કરી રહ્યું છે..." else "📄 Preparing PDF-ready document..."
            else -> if (isGu) "Navin AI જવાબ તૈયાર કરી રહ્યું છે..." else "Navin AI is writing..."
        }

        val nextMessages = if (isRetry) {
            _uiState.value.messages
        } else {
            _uiState.value.messages + AiChatMessage(
                id = "u_${System.currentTimeMillis()}",
                fromUser = true,
                text = effectivePrompt,
                attachedImageUri = if (attachment?.kind == NavinAiAttachmentKind.IMAGE) attachment.uriString else null,
                attachedFileName = attachment?.displayName,
                attachedFileMime = attachment?.mimeType
            )
        }

        _uiState.value = _uiState.value.copy(
            messages = nextMessages,
            streamingText = "",
            busy = true,
            busyLabel = busyStatusLabel,
            errorMessage = null,
            needsApiKeySetup = false,
            lastUserPrompt = effectivePrompt,
            lastAttachment = attachment,
            lastMode = mode
        )

        // 1. AI Image Generation (Text-to-Image) OR AI Photo Editing (Image-to-Image)
        if (isImageGenFlow || isPhotoEditFlow) {
            viewModelScope.launch {
                try {
                    val imagePrompt = if (isPhotoEditFlow) {
                        buildString {
                            append("Edit the provided image according to the user's instruction while preserving the subject's natural identity and clean quality. ")
                            append("Also provide a short 1-2 line polite Gujarati confirmation describing what was edited.\n")
                            append("User instruction: $effectivePrompt")
                        }
                    } else {
                        buildString {
                            append("Create a high-quality, visually appealing, culturally tasteful image matching the user's request. ")
                            append("Also provide a short 1-2 line polite Gujarati caption describing the created image.\n")
                            append("User request: $effectivePrompt")
                        }
                    }

                    val inlineInput = if (isPhotoEditFlow && attachment != null) {
                        GeminiInlineAttachment(
                            mimeType = attachment.mimeType,
                            base64Data = attachment.base64Data
                        )
                    } else {
                        null
                    }

                    val result = runImageModelWithFallback(
                        prompt = imagePrompt,
                        inputImage = inlineInput
                    )

                    val defaultCaption = if (isPhotoEditFlow) {
                        if (isGu) {
                            "## ✨ તમારો એડિટ કરેલો ફોટો તૈયાર છે!\nતમારી સૂચના મુજબ ફોટામાં બદલાવ કરી આપવામાં આવ્યા છે. નીચેના બટનથી ડાઉનલોડ અથવા WhatsApp પર શેર કરી શકો છો."
                        } else {
                            "## ✨ Your edited photo is ready!\nYou can download it to your gallery or share directly on WhatsApp below."
                        }
                    } else {
                        if (isGu) {
                            "## 🎨 તમારો AI ફોટો તૈયાર છે!\nનીચેના બટનથી ફોટો ગેલેરીમાં ડાઉનલોડ કરો અથવા સીધો WhatsApp પર શેર કરો."
                        } else {
                            "## 🎨 Your AI image is ready!\nDownload it to your gallery or share directly on WhatsApp below."
                        }
                    }

                    val captionText = result.text.takeIf { it.isNotBlank() }
                        ?.let { SarthiTextSanitizer.normalizeEditorialMarkdown(it) }
                        ?: defaultCaption

                    val followUps = if (isPhotoEditFlow) {
                        if (isGu) listOf("✨ વધુ તેજસ્વી બનાવો", "🎨 બીજું બેકગ્રાઉન્ડ અજમાવો")
                        else listOf("✨ Make it brighter", "🎨 Try another background")
                    } else {
                        if (isGu) listOf("🎨 બીજી ડિઝાઇનમાં બનાવો", "✍️ આ ફોટા માટે WhatsApp સંદેશ લખો")
                        else listOf("🎨 Create another variation", "✍️ Write WhatsApp caption")
                    }

                    chatHistory.add(GeminiChatTurn(role = "user", text = effectivePrompt))
                    chatHistory.add(GeminiChatTurn(role = "model", text = captionText))
                    if (chatHistory.size > 16) {
                        chatHistory.subList(0, chatHistory.size - 16).clear()
                    }

                    val aiMsg = AiChatMessage(
                        id = "a_${System.currentTimeMillis()}",
                        fromUser = false,
                        text = captionText,
                        generatedImageBase64 = result.imageBase64,
                        generatedImageMimeType = result.imageMimeType ?: "image/png",
                        followUpChips = followUps
                    )
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages + aiMsg,
                        streamingText = "",
                        busy = false,
                        busyLabel = null,
                        errorMessage = null,
                        needsApiKeySetup = false
                    )
                } catch (e: TimeoutCancellationException) {
                    Log.e(AI_TAG, "Navin AI image generation/editing timed out", e)
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        busyLabel = null,
                        streamingText = "",
                        errorMessage = if (isGu) {
                            "ફોટો તૈયાર થવામાં વધુ સમય લાગ્યો. કૃપા કરીને ફરી પ્રયાસ કરો."
                        } else {
                            "Image generation timed out. Please try again."
                        }
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(AI_TAG, "Navin AI image generation/editing failed", e)
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        busyLabel = null,
                        streamingText = "",
                        errorMessage = formatFriendlyError(e, language),
                        needsApiKeySetup = isKeyError(e)
                    )
                }
            }
            return
        }

        // 2. Multimodal Chat (Vision / PDF Reader / Universal AI / Family Database)
        val matchedMembers = findMatchingMembers(effectivePrompt, members)
        val matchedBusinesses = findMatchingBusinesses(effectivePrompt, businesses)
        val inlineAttachments = if (attachment != null) {
            listOf(
                GeminiInlineAttachment(
                    mimeType = attachment.mimeType,
                    base64Data = attachment.base64Data
                )
            )
        } else {
            emptyList()
        }

        val groundedPrompt = buildString {
            appendLine("[AUTHORIZED FAMILY CONTEXT]")
            appendLine(buildFamilyContext(members, familyProfiles, events, businesses, communityRecords, language))
            if (attachment != null) {
                appendLine("[ATTACHED FILE]")
                appendLine("Type: ${attachment.kind.name} | Name: ${attachment.displayName} | MIME: ${attachment.mimeType}")
            }
            if (mode == NavinAiAssistMode.PDF_DOC) {
                appendLine("[OUTPUT REQUIREMENT: Format this response as a complete, polished, ready-to-print A4 document with clear title, sections, and polite closing so the user can directly export it as PDF.]")
            }
            appendLine("[USER QUESTION]")
            append(effectivePrompt)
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
                        attachments = inlineAttachments,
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
                    chatHistory.add(GeminiChatTurn(role = "user", text = effectivePrompt))
                    chatHistory.add(GeminiChatTurn(role = "model", text = cleanReply))
                    if (chatHistory.size > 16) {
                        chatHistory.subList(0, chatHistory.size - 16).clear()
                    }
                    val isDraft = SarthiTextSanitizer.isDraftableMessage(effectivePrompt, cleanReply)
                    val isPdfReady = mode == NavinAiAssistMode.PDF_DOC ||
                        attachment?.kind == NavinAiAttachmentKind.DOCUMENT ||
                        isPdfExportableResponse(effectivePrompt, cleanReply)
                    val followUps = SarthiTextSanitizer.buildFollowUpChips(
                        userPrompt = effectivePrompt,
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
                        followUpChips = followUps,
                        isPdfDocument = isPdfReady
                    )
                    _uiState.value = _uiState.value.copy(
                        messages = _uiState.value.messages + aiMsg,
                        streamingText = "",
                        busy = false,
                        busyLabel = null,
                        errorMessage = null,
                        needsApiKeySetup = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        busyLabel = null,
                        streamingText = "",
                        errorMessage = if (isGu) {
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
                    busyLabel = null,
                    streamingText = "",
                    errorMessage = if (isGu) {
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
                    busyLabel = null,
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
        val state = _uiState.value
        val lastPrompt = state.lastUserPrompt ?: return
        sendMessage(
            userText = lastPrompt,
            members = members,
            events = events,
            language = language,
            familyProfiles = familyProfiles,
            businesses = businesses,
            communityRecords = communityRecords,
            attachment = state.lastAttachment,
            mode = state.lastMode,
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

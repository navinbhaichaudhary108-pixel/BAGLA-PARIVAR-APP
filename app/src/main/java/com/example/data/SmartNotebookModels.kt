package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class NotebookSourceType(val guLabel: String, val enLabel: String, val emoji: String) {
    PDF("PDF દસ્તાવેજ", "PDF Document", "📄"),
    PHOTO_OCR("ફોટો OCR સ્કેન", "Photo OCR Scan", "📷"),
    WEB_LINK("વેબસાઇટ લિંક", "Website Link", "🌐"),
    YOUTUBE("YouTube વિડિઓ", "YouTube Video", "▶️"),
    VOICE_NOTE("વૉઇસ નોટ", "Voice Note", "🎙️"),
    PASTED_TEXT("લખાણ / નોંધ", "Pasted Text", "📝"),
    AUDIO_FILE("ઓડિયો ફાઈલ", "Audio File", "🎧"),
    DRIVE_FILE("Google Drive ફાઈલ", "Google Drive", "📁"),
    PLAY_BOOK("Play Books / પુસ્તક", "Play Books", "📖"),
    TEXTBOOK("પાઠ્યપુસ્તક", "Textbook", "📚"),
    WEB_RESEARCH("વેબ રિસર્ચ", "Web Research", "🔎");

    companion object {
        fun fromRaw(raw: String?): NotebookSourceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PASTED_TEXT
    }
}

enum class SourceSearchScope(
    val enTitle: String,
    val guTitle: String,
    val enDesc: String,
    val guDesc: String
) {
    WEB("Web", "વેબ", "Best sources from the web", "વેબ પરથી શ્રેષ્ઠ સોર્સ"),
    DRIVE("Drive", "ડ્રાઇવ", "Your content from Google Drive", "Google Drive પરની તમારી સામગ્રી")
}

enum class ResearchMode(
    val enTitle: String,
    val guTitle: String,
    val enDesc: String,
    val guDesc: String
) {
    FAST("Fast Research", "ફાસ્ટ રિસર્ચ", "Great for quick results", "ઝડપી પરિણામો માટે ઉત્તમ"),
    DEEP("Deep Research", "ડીપ રિસર્ચ", "In-depth report and results", "ઊંડાણપૂર્વકનો રિપોર્ટ અને પરિણામો")
}

enum class ChatResponseStyle(val guLabel: String, val enLabel: String, val promptHint: String) {
    BALANCED("સંતુલિત", "Balanced", "Give a clear, balanced, well-structured answer."),
    CONCISE("ટૂંકો સારાંશ", "Concise", "Keep the answer brief and straight to the point with short bullet points."),
    DETAILED("વિગતવાર", "Detailed", "Provide a thorough, detailed explanation with examples from the sources."),
    EXAM_TUTOR("પરીક્ષા માર્ગદર્શક", "Exam Tutor", "Explain like a friendly exam tutor highlighting high-yield facts and likely MCQs.")
}

enum class ChatResponseLength(val guLabel: String, val enLabel: String, val promptHint: String) {
    SHORT("ટૂંકો", "Short", "Keep response concise (under ~120 words)."),
    NORMAL("સામાન્ય", "Normal", "Keep response moderate length (~150-300 words)."),
    LONG("લાંબો", "Long", "Provide a comprehensive answer (~350-600 words).")
}

val AUDIO_OVERVIEW_LANGUAGES = listOf(
    "ગુજરાતી", "हिन्दी", "English", "मराठी", "বাংলা",
    "ಕನ್ನಡ", "മലയാളം", "ਪੰਜਾਬੀ", "தமிழ்", "తెలుగు"
)

enum class StudioToolType(
    val emoji: String,
    val guTitle: String,
    val enTitle: String,
    val guSubtitle: String,
    val enSubtitle: String,
    val guCategory: String,
    val enCategory: String,
    val isNew: Boolean = false
) {
    AUDIO("🎧", "ઓડિયો ઓવરવ્યુ", "Audio Overview", "૨-હોસ્ટ પોડકાસ્ટ સારાંશ", "2-Host Audio Overview", "ઓડિયો", "Audio", isNew = true),
    SLIDE_DECK("📊", "સ્લાઇડ ડેક", "Slide Deck", "૬-૧૦ સ્લાઇડ પ્રેઝન્ટેશન & PDF", "6–10 Slide Deck & PDF", "વિઝ્યુઅલ", "Visual"),
    VIDEO("🎬", "વિડિઓ ઓવરવ્યુ", "Video Overview", "દ્રશ્ય-આધારિત વિડિઓ એક્સપ્લેનર", "Illustrated Video Explainer", "વિઝ્યુઅલ", "Visual"),
    MIND_MAP("🧠", "માઇન્ડ મેપ", "Mind Map", "ઇન્ટરેક્ટિવ માઇન્ડ મેપ & PNG", "Interactive Tree & PNG", "વિઝ્યુઅલ", "Visual"),
    REPORTS("📝", "રિપોર્ટ્સ", "Reports", "વિગતવાર નોટ્સ, PYQ & PDF", "Detailed Notes & PDF", "નોટ્સ & રિપોર્ટ", "Notes & Report"),
    FLASHCARDS("🗂️", "ફ્લેશકાર્ડ્સ", "Flashcards", "ટૅપ-ટુ-ફ્લિપ Q&A કાર્ડ્સ", "Tap-to-Flip Study Cards", "અભ્યાસ & કાર્ડ્સ", "Study & Cards"),
    QUIZ("❓", "ક્વિઝ", "Quiz", "પરીક્ષાલક્ષી MCQ અને સ્કોરકાર્ડ", "Exam MCQs & Scorecard", "અભ્યાસ & ક્વિઝ", "Study & Quiz"),
    INFOGRAPHIC("📈", "ઇન્ફોગ્રાફિક", "Infographic", "વિઝ્યુઅલ આંકડા & PNG શેર", "Visual Stats & PNG Share", "વિઝ્યુઅલ", "Visual"),
    SITES("🌐", "સાઇટ્સ", "Sites", "વેબ-સ્ટાઇલ સ્ટડી ગાઇડ પેજ", "Web-style Study Guide Page", "વેબ & ગાઇડ", "Web & Guide"),
    COMICS("💬", "કોમિક્સ", "Comics", "૪-૬ પેનલ ગુજરાતી કોમિક સ્ટોરી", "4–6 Panel Story Strip", "વિઝ્યુઅલ", "Visual", isNew = true);

    companion object {
        fun fromRaw(raw: String?): StudioToolType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: REPORTS
    }
}

enum class NotebookFilterTab(val guLabel: String, val enLabel: String) {
    ALL("બધી", "All"),
    MY_NOTEBOOKS("મારી નોટબુક", "My Notebooks"),
    SHARED("શેર કરેલી", "Shared"),
    DOWNLOADED("ડાઉનલોડ કરેલ", "Downloaded"),
    PINNED("પિન કરેલી", "Pinned"),
    STUDY("અભ્યાસ", "Study")
}

enum class NotebookRevisionStatus(val guLabel: String, val enLabel: String) {
    NEW("નવું", "New"),
    NEEDS_REVISION("રિવિઝન બાકી", "Needs Revision"),
    MASTERED("પાકું થઈ ગયું", "Mastered");

    fun next(): NotebookRevisionStatus = when (this) {
        NEW -> NEEDS_REVISION
        NEEDS_REVISION -> MASTERED
        MASTERED -> NEW
    }

    companion object {
        fun fromRaw(raw: String?): NotebookRevisionStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NEW
    }
}

data class NotebookSource(
    val id: String,
    val title: String,
    val type: NotebookSourceType,
    val contentText: String,
    val uriOrUrl: String = "",
    val summary: String = "",
    val selected: Boolean = true,
    val addedAtMillis: Long = System.currentTimeMillis(),
    val translatedPages: Map<String, String> = emptyMap(),
    val pageCountHint: Int = 0,
    val dimensionsLabel: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("type", type.name)
        put("contentText", contentText)
        put("uriOrUrl", uriOrUrl)
        put("summary", summary)
        put("selected", selected)
        put("addedAtMillis", addedAtMillis)
        put("translatedPages", JSONObject().apply { translatedPages.forEach { (k, v) -> put(k, v) } })
        put("pageCountHint", pageCountHint)
        put("dimensionsLabel", dimensionsLabel)
    }

    companion object {
        fun fromJson(o: JSONObject): NotebookSource {
            val transObj = o.optJSONObject("translatedPages")
            val transMap = buildMap<String, String> {
                if (transObj != null) {
                    val keys = transObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = transObj.optString(k)
                        if (v.isNotEmpty()) put(k, v)
                    }
                }
            }
            return NotebookSource(
                id = o.optString("id"),
                title = o.optString("title"),
                type = NotebookSourceType.fromRaw(o.optString("type")),
                contentText = o.optString("contentText"),
                uriOrUrl = o.optString("uriOrUrl"),
                summary = o.optString("summary"),
                selected = o.optBoolean("selected", true),
                addedAtMillis = o.optLong("addedAtMillis", System.currentTimeMillis()),
                translatedPages = transMap,
                pageCountHint = o.optInt("pageCountHint", 0),
                dimensionsLabel = o.optString("dimensionsLabel")
            )
        }
    }
}

data class NotebookChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val citedSourceTitles: List<String> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val feedback: Int = 0
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("fromUser", fromUser)
        put("text", text)
        put("citedSourceTitles", JSONArray().apply { citedSourceTitles.forEach { put(it) } })
        put("timestampMillis", timestampMillis)
        put("feedback", feedback)
    }

    companion object {
        fun fromJson(o: JSONObject): NotebookChatMessage {
            val cites = mutableListOf<String>()
            val arr = o.optJSONArray("citedSourceTitles")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) cites.add(v)
                }
            }
            return NotebookChatMessage(
                id = o.optString("id"),
                fromUser = o.optBoolean("fromUser", false),
                text = o.optString("text"),
                citedSourceTitles = cites,
                timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis()),
                feedback = o.optInt("feedback", 0)
            )
        }
    }
}

data class StudioOutput(
    val id: String,
    val toolType: StudioToolType,
    val title: String,
    val sourceCount: Int,
    val payloadJson: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val completedCount: Int = 0,
    val totalCount: Int = 0,
    val feedback: Int = 0,
    val flashcardStatuses: Map<String, String> = emptyMap(),
    val quizSelections: Map<String, Int> = emptyMap(),
    val quizScore: Int = 0
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("toolType", toolType.name)
        put("title", title)
        put("sourceCount", sourceCount)
        put("payloadJson", payloadJson)
        put("createdAtMillis", createdAtMillis)
        put("completedCount", completedCount)
        put("totalCount", totalCount)
        put("feedback", feedback)
        put("flashcardStatuses", JSONObject().apply { flashcardStatuses.forEach { (k, v) -> put(k, v) } })
        put("quizSelections", JSONObject().apply { quizSelections.forEach { (k, v) -> put(k, v) } })
        put("quizScore", quizScore)
    }

    companion object {
        fun fromJson(o: JSONObject): StudioOutput {
            val fcObj = o.optJSONObject("flashcardStatuses")
            val fcMap = buildMap<String, String> {
                if (fcObj != null) {
                    val keys = fcObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = fcObj.optString(k)
                        if (v.isNotEmpty()) put(k, v)
                    }
                }
            }
            val qzObj = o.optJSONObject("quizSelections")
            val qzMap = buildMap<String, Int> {
                if (qzObj != null) {
                    val keys = qzObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        put(k, qzObj.optInt(k, -1))
                    }
                }
            }
            return StudioOutput(
                id = o.optString("id"),
                toolType = StudioToolType.fromRaw(o.optString("toolType")),
                title = o.optString("title"),
                sourceCount = o.optInt("sourceCount", 0),
                payloadJson = o.optString("payloadJson"),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                completedCount = o.optInt("completedCount", 0),
                totalCount = o.optInt("totalCount", 0),
                feedback = o.optInt("feedback", 0),
                flashcardStatuses = fcMap,
                quizSelections = qzMap,
                quizScore = o.optInt("quizScore", 0)
            )
        }
    }
}

enum class FlashcardMastery {
    UNSEEN, KNOW, DONT_KNOW, UNSURE;

    companion object {
        fun fromRaw(raw: String?): FlashcardMastery =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNSEEN
    }
}

enum class FlashcardFilter(val enLabel: String, val guLabel: String) {
    TODAYS_SET("Today's set", "આજનો સેટ"),
    DONT_KNOW("Don't know", "આવડતું નથી"),
    KNOW("Know", "આવડે છે"),
    ALL("All", "બધા")
}

data class ReportSection(val heading: String, val bodyMarkdown: String)

data class SmartNotebook(
    val id: String,
    val title: String,
    val emoji: String = "📓",
    val sources: List<NotebookSource> = emptyList(),
    val chatMessages: List<NotebookChatMessage> = emptyList(),
    val studioOutputs: List<StudioOutput> = emptyList(),
    val autoSummary: String = "",
    val suggestedQuestions: List<String> = emptyList(),
    val isShared: Boolean = false,
    val isDownloaded: Boolean = false,
    val isPinned: Boolean = false,
    val isStudy: Boolean = false,
    val revisionStatus: NotebookRevisionStatus = NotebookRevisionStatus.NEW,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val summaryFeedback: Int = 0,
    val preferredAudioLanguage: String = "ગુજરાતી",
    val immersiveAudioPromoDismissed: Boolean = false
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("emoji", emoji)
        put("sources", JSONArray().apply { sources.forEach { put(it.toJson()) } })
        put("chatMessages", JSONArray().apply { chatMessages.forEach { put(it.toJson()) } })
        put("studioOutputs", JSONArray().apply { studioOutputs.forEach { put(it.toJson()) } })
        put("autoSummary", autoSummary)
        put("suggestedQuestions", JSONArray().apply { suggestedQuestions.forEach { put(it) } })
        put("isShared", isShared)
        put("isDownloaded", isDownloaded)
        put("isPinned", isPinned)
        put("isStudy", isStudy)
        put("revisionStatus", revisionStatus.name)
        put("createdAtMillis", createdAtMillis)
        put("updatedAtMillis", updatedAtMillis)
        put("summaryFeedback", summaryFeedback)
        put("preferredAudioLanguage", preferredAudioLanguage)
        put("immersiveAudioPromoDismissed", immersiveAudioPromoDismissed)
    }

    companion object {
        fun fromJson(o: JSONObject): SmartNotebook {
            val sourcesArr = o.optJSONArray("sources")
            val sourcesList = buildList {
                if (sourcesArr != null) {
                    for (i in 0 until sourcesArr.length()) {
                        sourcesArr.optJSONObject(i)?.let { add(NotebookSource.fromJson(it)) }
                    }
                }
            }
            val chatArr = o.optJSONArray("chatMessages")
            val chatList = buildList {
                if (chatArr != null) {
                    for (i in 0 until chatArr.length()) {
                        chatArr.optJSONObject(i)?.let { add(NotebookChatMessage.fromJson(it)) }
                    }
                }
            }
            val studioArr = o.optJSONArray("studioOutputs")
            val studioList = buildList {
                if (studioArr != null) {
                    for (i in 0 until studioArr.length()) {
                        studioArr.optJSONObject(i)?.let { add(StudioOutput.fromJson(it)) }
                    }
                }
            }
            val questionsArr = o.optJSONArray("suggestedQuestions")
            val questionsList = buildList {
                if (questionsArr != null) {
                    for (i in 0 until questionsArr.length()) {
                        val q = questionsArr.optString(i).trim()
                        if (q.isNotEmpty()) add(q)
                    }
                }
            }
            return SmartNotebook(
                id = o.optString("id"),
                title = o.optString("title"),
                emoji = o.optString("emoji").ifBlank { "📓" },
                sources = sourcesList,
                chatMessages = chatList,
                studioOutputs = studioList,
                autoSummary = o.optString("autoSummary"),
                suggestedQuestions = questionsList,
                isShared = o.optBoolean("isShared", false),
                isDownloaded = o.optBoolean("isDownloaded", false),
                isPinned = o.optBoolean("isPinned", false),
                isStudy = o.optBoolean("isStudy", false),
                revisionStatus = NotebookRevisionStatus.fromRaw(o.optString("revisionStatus")),
                createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
                summaryFeedback = o.optInt("summaryFeedback", 0),
                preferredAudioLanguage = o.optString("preferredAudioLanguage").ifBlank { "ગુજરાતી" },
                immersiveAudioPromoDismissed = o.optBoolean("immersiveAudioPromoDismissed", false)
            )
        }
    }
}

// --- Structured Payload Data Models for the 9 Studio Generators ---

data class AudioDialogueTurn(val speaker: String, val text: String)
data class AudioOverviewPayload(val title: String, val durationLabel: String, val turns: List<AudioDialogueTurn>)

data class VideoScene(val title: String, val visualPrompt: String, val bulletPoints: List<String>, val narration: String)
data class VideoExplainerPayload(val title: String, val scenes: List<VideoScene>)

data class MindMapBranch(val title: String, val children: List<String>)
data class MindMapPayload(val centralTopic: String, val branches: List<MindMapBranch>)

data class DeckSlide(val title: String, val subtitle: String, val bullets: List<String>, val takeaway: String)
data class SlideDeckPayload(val deckTitle: String, val slides: List<DeckSlide>)

data class FlashcardItem(val frontQuestion: String, val backAnswer: String, val hint: String)
data class FlashcardsPayload(val deckTitle: String, val cards: List<FlashcardItem>)

data class QuizQuestionItem(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)
data class QuizPayload(val quizTitle: String, val questions: List<QuizQuestionItem>)

data class InfographicStat(val value: String, val label: String)
data class InfographicRow(val topic: String, val detail: String)
data class InfographicPayload(
    val title: String,
    val subtitle: String,
    val stats: List<InfographicStat>,
    val comparisons: List<InfographicRow>,
    val keyTakeaway: String
)

data class ReportPayload(val title: String, val reportMarkdown: String)

data class ComicPanel(val panelNumber: Int, val setting: String, val speaker: String, val dialogue: String, val caption: String)
data class ComicsPayload(val storyTitle: String, val panels: List<ComicPanel>)

data class SiteSection(val heading: String, val summary: String, val highlights: List<String>)
data class SitesPayload(val siteTitle: String, val tagline: String, val heroSummary: String, val sections: List<SiteSection>)

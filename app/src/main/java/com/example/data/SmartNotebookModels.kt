package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class NotebookSourceType(val guLabel: String, val enLabel: String, val emoji: String) {
    PDF("PDF દસ્તાવેજ", "PDF Document", "📄"),
    PHOTO_OCR("ફોટો OCR સ્કેન", "Photo OCR Scan", "📷"),
    WEB_LINK("વેબસાઇટ લિંક", "Website Link", "🌐"),
    YOUTUBE("YouTube વિડિઓ", "YouTube Video", "▶️"),
    VOICE_NOTE("વૉઇસ નોટ", "Voice Note", "🎙️"),
    PASTED_TEXT("લખાણ / નોંધ", "Pasted Text", "📝");

    companion object {
        fun fromRaw(raw: String?): NotebookSourceType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PASTED_TEXT
    }
}

enum class StudioToolType(
    val emoji: String,
    val guTitle: String,
    val enTitle: String,
    val guSubtitle: String,
    val enSubtitle: String,
    val guCategory: String,
    val enCategory: String
) {
    AUDIO("🎧", "Audio", "Audio", "૨-હોસ્ટ ગુજરાતી ઓડિયો સારાંશ", "2-Host Audio Overview", "ઓડિયો", "Audio"),
    VIDEO("🎬", "Video", "Video", "દ્રશ્ય-આધારિત વિડિઓ એક્સપ્લેનર", "Illustrated Video Explainer", "વિઝ્યુઅલ", "Visual"),
    MIND_MAP("🧠", "Mind Map", "Mind Map", "ઇન્ટરેક્ટિવ માઇન્ડ મેપ & PNG", "Interactive Tree & PNG", "વિઝ્યુઅલ", "Visual"),
    SLIDE_DECK("📊", "Slide Deck", "Slide Deck", "૬-૧૦ સ્લાઇડ પ્રેઝન્ટેશન & PDF", "6–10 Slide Deck & PDF", "વિઝ્યુઅલ", "Visual"),
    FLASHCARDS("🗂️", "Flashcards", "Flashcards", "ટૅપ-ટુ-ફ્લિપ Q&A કાર્ડ્સ", "Tap-to-Flip Study Cards", "અભ્યાસ & કાર્ડ્સ", "Study & Cards"),
    QUIZ("❓", "Quiz", "Quiz", "પરીક્ષાલક્ષી MCQ અને સ્કોરકાર્ડ", "Exam MCQs & Scorecard", "અભ્યાસ & ક્વિઝ", "Study & Quiz"),
    INFOGRAPHIC("📈", "Infographic", "Infographic", "વિઝ્યુઅલ આંકડા & PNG શેર", "Visual Stats & PNG Share", "વિઝ્યુઅલ", "Visual"),
    REPORTS("📝", "Reports", "Reports", "વિગતવાર નોટ્સ, PYQ & PDF", "Detailed Notes & PDF", "નોટ્સ & રિપોર્ટ", "Notes & Report"),
    COMICS("💬", "Comics", "Comics", "૪-૬ પેનલ ગુજરાતી કોમિક સ્ટોરી", "4–6 Panel Story Strip", "વિઝ્યુઅલ", "Visual");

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
    val addedAtMillis: Long = System.currentTimeMillis()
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
    }

    companion object {
        fun fromJson(o: JSONObject): NotebookSource = NotebookSource(
            id = o.optString("id"),
            title = o.optString("title"),
            type = NotebookSourceType.fromRaw(o.optString("type")),
            contentText = o.optString("contentText"),
            uriOrUrl = o.optString("uriOrUrl"),
            summary = o.optString("summary"),
            selected = o.optBoolean("selected", true),
            addedAtMillis = o.optLong("addedAtMillis", System.currentTimeMillis())
        )
    }
}

data class NotebookChatMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val citedSourceTitles: List<String> = emptyList(),
    val timestampMillis: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("fromUser", fromUser)
        put("text", text)
        put("citedSourceTitles", JSONArray().apply { citedSourceTitles.forEach { put(it) } })
        put("timestampMillis", timestampMillis)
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
                timestampMillis = o.optLong("timestampMillis", System.currentTimeMillis())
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
    val totalCount: Int = 0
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
    }

    companion object {
        fun fromJson(o: JSONObject): StudioOutput = StudioOutput(
            id = o.optString("id"),
            toolType = StudioToolType.fromRaw(o.optString("toolType")),
            title = o.optString("title"),
            sourceCount = o.optInt("sourceCount", 0),
            payloadJson = o.optString("payloadJson"),
            createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
            completedCount = o.optInt("completedCount", 0),
            totalCount = o.optInt("totalCount", 0)
        )
    }
}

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
    val updatedAtMillis: Long = System.currentTimeMillis()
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
                updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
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

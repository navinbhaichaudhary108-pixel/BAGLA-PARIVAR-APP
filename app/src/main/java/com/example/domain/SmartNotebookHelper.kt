package com.example.domain

import com.example.data.AudioDialogueTurn
import com.example.data.AudioOverviewPayload
import com.example.data.ComicPanel
import com.example.data.ComicsPayload
import com.example.data.DeckSlide
import com.example.data.FlashcardItem
import com.example.data.FlashcardsPayload
import com.example.data.InfographicPayload
import com.example.data.InfographicRow
import com.example.data.InfographicStat
import com.example.data.MindMapBranch
import com.example.data.MindMapPayload
import com.example.data.NotebookFilterTab
import com.example.data.NotebookSource
import com.example.data.QuizPayload
import com.example.data.QuizQuestionItem
import com.example.data.ReportPayload
import com.example.data.SlideDeckPayload
import com.example.data.SmartNotebook
import com.example.data.StudioToolType
import com.example.data.VideoExplainerPayload
import com.example.data.VideoScene
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure JVM-testable domain helpers for "📓 બગલા સ્માર્ટ નોટબુક":
 * - Filtering (All, My Notebooks, Shared, Downloaded) and search
 * - Active source context packaging & inline citation extraction
 * - Resilient JSON extraction & parsing for all 9 Studio generators
 * - Date & source-count formatting
 */
object SmartNotebookHelper {

    val NOTEBOOK_EMOJIS = listOf("📓", "📚", "⚖️", "🌳", "🩺", "🏛️", "🧠", "📜", "🔬", "🌱")

    fun filterNotebooks(
        notebooks: List<SmartNotebook>,
        tab: NotebookFilterTab,
        query: String
    ): List<SmartNotebook> {
        val byTab = when (tab) {
            NotebookFilterTab.ALL -> notebooks
            NotebookFilterTab.MY_NOTEBOOKS -> notebooks.filter { !it.isShared }
            NotebookFilterTab.SHARED -> notebooks.filter { it.isShared }
            NotebookFilterTab.DOWNLOADED -> notebooks.filter { it.isDownloaded }
            NotebookFilterTab.PINNED -> notebooks.filter { it.isPinned }
            NotebookFilterTab.STUDY -> notebooks.filter { isNotebookStudy(it) }
        }
        val q = query.trim().lowercase()
        val searched = if (q.isEmpty()) {
            byTab
        } else {
            byTab.filter { nb ->
                nb.title.lowercase().contains(q) ||
                    nb.autoSummary.lowercase().contains(q) ||
                    nb.sources.any { s ->
                        s.title.lowercase().contains(q) || s.contentText.lowercase().contains(q)
                    }
            }
        }
        return searched.sortedWith(
            compareByDescending<SmartNotebook> { it.isPinned }
                .thenByDescending { it.updatedAtMillis }
        )
    }

    fun isNotebookStudy(notebook: SmartNotebook): Boolean =
        notebook.isStudy || notebook.studioOutputs.any {
            it.toolType == StudioToolType.QUIZ ||
                it.toolType == StudioToolType.FLASHCARDS ||
                it.toolType == StudioToolType.REPORTS ||
                it.toolType == StudioToolType.MIND_MAP ||
                it.toolType == StudioToolType.SLIDE_DECK
        }

    fun isStudyOrientedTitleOrEmoji(title: String, emoji: String): Boolean {
        if (emoji in setOf("📚", "🧠", "🔬", "⚖️", "📜")) return true
        val lower = title.lowercase()
        return listOf("exam", "study", "quiz", "notes", "syllabus", "અભ્યાસ", "પરીક્ષા", "નોટ્સ", "કાયદા", "ક્વિઝ")
            .any { it in lower }
    }

    fun computeInitialProgressTotal(toolType: StudioToolType, payloadJson: String): Int =
        runCatching {
            when (toolType) {
                StudioToolType.QUIZ -> parseQuizPayload(payloadJson).questions.size
                StudioToolType.FLASHCARDS -> parseFlashcardsPayload(payloadJson).cards.size
                else -> 0
            }
        }.getOrDefault(0)

    fun formatStudioProgressPill(output: com.example.data.StudioOutput, isGu: Boolean): String? {
        if (output.toolType != StudioToolType.QUIZ && output.toolType != StudioToolType.FLASHCARDS) return null
        val total = if (output.totalCount > 0) {
            output.totalCount
        } else {
            computeInitialProgressTotal(output.toolType, output.payloadJson)
        }
        if (total <= 0) return null
        val done = output.completedCount.coerceIn(0, total)
        return if (isGu) "$done/$total પૂર્ણ" else "$done/$total Done"
    }

    fun formatNotebookMetaLine(sourceCount: Int, timestampMillis: Long, isGu: Boolean): String {
        val dateStr = SimpleDateFormat("MMMM dd, yyyy", Locale.US).format(Date(timestampMillis))
        val sourceText = if (isGu) {
            "$sourceCount સ્ત્રોત"
        } else {
            if (sourceCount == 1) "1 source" else "$sourceCount sources"
        }
        return "$sourceText • $dateStr"
    }

    fun buildGroundedSourceContext(
        sources: List<NotebookSource>,
        maxTotalChars: Int = 25_000
    ): String {
        val active = sources.filter { it.selected && it.contentText.isNotBlank() }
        if (active.isEmpty() || maxTotalChars <= 0) return ""
        val perSourceCap = (maxTotalChars / active.size.coerceAtLeast(1)).coerceIn(1_500, 12_000)
        return buildString {
            active.forEachIndexed { idx, src ->
                if (length >= maxTotalChars) return@forEachIndexed
                appendLine("=== [સ્ત્રોત ${idx + 1}: ${src.title}] (${src.type.enLabel}) ===")
                if (src.uriOrUrl.isNotBlank()) {
                    appendLine("URL/Ref: ${src.uriOrUrl}")
                }
                appendLine(src.contentText.trim().take(perSourceCap))
                appendLine()
            }
        }.trim().take(maxTotalChars)
    }

    fun extractCitedSourceTitles(replyText: String, sources: List<NotebookSource>): List<String> {
        val active = sources.filter { it.selected }
        if (active.isEmpty() || replyText.isBlank()) return emptyList()
        val found = LinkedHashSet<String>()
        val bracketRegex = Regex("\\[(?:સ્ત્રોત|Source)\\s*(\\d+)(?::[^\\]]*)?\\]", RegexOption.IGNORE_CASE)
        bracketRegex.findAll(replyText).forEach { m ->
            val idx = m.groupValues[1].toIntOrNull()?.minus(1) ?: -1
            if (idx in active.indices) {
                found.add(active[idx].title)
            }
        }
        active.forEach { src ->
            if (src.title.length >= 3 && replyText.contains(src.title, ignoreCase = true)) {
                found.add(src.title)
            }
        }
        if (found.isEmpty() && active.size == 1) {
            found.add(active.first().title)
        }
        return found.toList()
    }

    fun stripJsonCodeFence(raw: String): String {
        val unfenced = raw
            .replace(Regex("```json", RegexOption.IGNORE_CASE), "")
            .replace("```", "")
            .trim()
        val firstBrace = unfenced.indexOf('{')
        val lastBrace = unfenced.lastIndexOf('}')
        val firstBracket = unfenced.indexOf('[')
        val lastBracket = unfenced.lastIndexOf(']')

        if (firstBracket >= 0 && lastBracket > firstBracket &&
            (firstBrace < 0 || (firstBracket < firstBrace && lastBracket > lastBrace))
        ) {
            return unfenced.substring(firstBracket, lastBracket + 1).trim()
        }
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return unfenced.substring(firstBrace, lastBrace + 1).trim()
        }
        val match = Regex("""\{[\s\S]*\}|\[[\s\S]*\]""").find(unfenced)
        return match?.value?.trim() ?: unfenced
    }

    fun extractJsonSafely(raw: String): String = stripJsonCodeFence(raw)

    fun normalizeStudioJson(
        toolType: StudioToolType,
        rawResponse: String,
        notebookTitle: String
    ): String {
        val extracted = extractJsonSafely(rawResponse)
        if (extracted.startsWith("{")) {
            return JSONObject(extracted).toString()
        }
        if (extracted.startsWith("[")) {
            val arr = JSONArray(extracted)
            val wrapperKey = when (toolType) {
                StudioToolType.AUDIO -> "turns"
                StudioToolType.VIDEO -> "scenes"
                StudioToolType.MIND_MAP -> "branches"
                StudioToolType.SLIDE_DECK -> "slides"
                StudioToolType.FLASHCARDS -> "cards"
                StudioToolType.QUIZ -> "questions"
                StudioToolType.INFOGRAPHIC -> "stats"
                StudioToolType.REPORTS -> {
                    val joined = (0 until arr.length()).joinToString("\n\n") { idx -> arr.optString(idx) }
                    return JSONObject()
                        .put("title", "${toolType.guTitle} — $notebookTitle")
                        .put("reportMarkdown", joined.ifBlank { rawResponse.trim() })
                        .toString()
                }
                StudioToolType.COMICS -> "panels"
            }
            return JSONObject()
                .put("title", "${toolType.guTitle} — $notebookTitle")
                .put(wrapperKey, arr)
                .toString()
        }
        if (toolType == StudioToolType.REPORTS && rawResponse.isNotBlank()) {
            return JSONObject()
                .put("title", "${toolType.guTitle} — $notebookTitle")
                .put("reportMarkdown", rawResponse.trim())
                .toString()
        }
        return JSONObject(extracted).toString()
    }

    fun isYouTubeUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        return "youtube.com/" in lower || "youtu.be/" in lower
    }

    fun parseAudioPayload(jsonText: String): AudioOverviewPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        val arr = o.optJSONArray("turns") ?: JSONArray()
        val turns = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val text = item.optString("text").trim()
                if (text.isNotEmpty()) {
                    add(
                        AudioDialogueTurn(
                            speaker = item.optString("speaker").ifBlank { if (i % 2 == 0) "આરવ" else "મીરા" },
                            text = text
                        )
                    )
                }
            }
        }
        return AudioOverviewPayload(
            title = o.optString("title").ifBlank { "ઓડિયો સારાંશ" },
            durationLabel = o.optString("durationLabel").ifBlank { "${(turns.size * 18 / 60).coerceAtLeast(1)} મિનિટ" },
            turns = turns
        )
    }

    fun parseVideoPayload(jsonText: String): VideoExplainerPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        val arr = o.optJSONArray("scenes") ?: JSONArray()
        val scenes = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val bulletsArr = item.optJSONArray("bulletPoints") ?: JSONArray()
                val bullets = (0 until bulletsArr.length()).mapNotNull {
                    bulletsArr.optString(it).trim().takeIf { s -> s.isNotEmpty() }
                }
                add(
                    VideoScene(
                        title = item.optString("title").ifBlank { "દ્રશ્ય ${i + 1}" },
                        visualPrompt = item.optString("visualPrompt"),
                        bulletPoints = bullets,
                        narration = item.optString("narration")
                    )
                )
            }
        }
        return VideoExplainerPayload(
            title = o.optString("title").ifBlank { "વિડિઓ એક્સપ્લેનર" },
            scenes = scenes
        )
    }

    fun parseMindMapPayload(jsonText: String): MindMapPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        val arr = o.optJSONArray("branches") ?: JSONArray()
        val branches = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val cArr = item.optJSONArray("children") ?: JSONArray()
                val children = (0 until cArr.length()).mapNotNull {
                    cArr.optString(it).trim().takeIf { s -> s.isNotEmpty() }
                }
                val branchTitle = item.optString("title").trim()
                if (branchTitle.isNotEmpty()) {
                    add(MindMapBranch(title = branchTitle, children = children))
                }
            }
        }
        return MindMapPayload(
            centralTopic = o.optString("centralTopic").ifBlank { "મુખ્ય વિષય" },
            branches = branches
        )
    }

    fun parseSlideDeckPayload(jsonText: String): SlideDeckPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        val arr = o.optJSONArray("slides") ?: JSONArray()
        val slides = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val bArr = item.optJSONArray("bullets") ?: JSONArray()
                val bullets = (0 until bArr.length()).mapNotNull {
                    bArr.optString(it).trim().takeIf { s -> s.isNotEmpty() }
                }
                add(
                    DeckSlide(
                        title = item.optString("title").ifBlank { "સ્લાઇડ ${i + 1}" },
                        subtitle = item.optString("subtitle"),
                        bullets = bullets,
                        takeaway = item.optString("takeaway")
                    )
                )
            }
        }
        return SlideDeckPayload(
            deckTitle = o.optString("deckTitle").ifBlank { "પ્રેઝન્ટેશન ડેક" },
            slides = slides
        )
    }

    fun parseFlashcardsPayload(jsonText: String): FlashcardsPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        val arr = o.optJSONArray("cards") ?: JSONArray()
        val cards = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val q = item.optString("frontQuestion").trim()
                val a = item.optString("backAnswer").trim()
                if (q.isNotEmpty() && a.isNotEmpty()) {
                    add(
                        FlashcardItem(
                            frontQuestion = q,
                            backAnswer = a,
                            hint = item.optString("hint").trim()
                        )
                    )
                }
            }
        }
        return FlashcardsPayload(
            deckTitle = o.optString("deckTitle").ifBlank { "ફ્લેશકાર્ડ્સ" },
            cards = cards
        )
    }

    fun parseQuizPayload(jsonText: String): QuizPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        val arr = o.optJSONArray("questions") ?: JSONArray()
        val questions = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                val optsArr = item.optJSONArray("options") ?: JSONArray()
                val opts = (0 until optsArr.length()).mapNotNull {
                    optsArr.optString(it).trim().takeIf { s -> s.isNotEmpty() }
                }
                val q = item.optString("question").trim()
                if (q.isNotEmpty() && opts.size >= 2) {
                    val idx = item.optInt("correctIndex", 0).coerceIn(0, opts.lastIndex)
                    add(
                        QuizQuestionItem(
                            question = q,
                            options = opts,
                            correctIndex = idx,
                            explanation = item.optString("explanation").trim()
                        )
                    )
                }
            }
        }
        return QuizPayload(
            quizTitle = o.optString("quizTitle").ifBlank { "પરીક્ષા ક્વિઝ" },
            questions = questions
        )
    }

    fun parseInfographicPayload(jsonText: String): InfographicPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        val statsArr = o.optJSONArray("stats") ?: JSONArray()
        val stats = buildList {
            for (i in 0 until statsArr.length()) {
                val item = statsArr.optJSONObject(i) ?: continue
                val value = item.optString("value").trim()
                val label = item.optString("label").trim()
                if (value.isNotEmpty() || label.isNotEmpty()) {
                    add(InfographicStat(value = value, label = label))
                }
            }
        }
        val rowsArr = o.optJSONArray("comparisons") ?: JSONArray()
        val rows = buildList {
            for (i in 0 until rowsArr.length()) {
                val item = rowsArr.optJSONObject(i) ?: continue
                val topic = item.optString("topic").trim()
                val detail = item.optString("detail").trim()
                if (topic.isNotEmpty()) {
                    add(InfographicRow(topic = topic, detail = detail))
                }
            }
        }
        return InfographicPayload(
            title = o.optString("title").ifBlank { "ઇન્ફોગ્રાફિક સારાંશ" },
            subtitle = o.optString("subtitle"),
            stats = stats,
            comparisons = rows,
            keyTakeaway = o.optString("keyTakeaway")
        )
    }

    fun parseReportPayload(jsonText: String): ReportPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        return ReportPayload(
            title = o.optString("title").ifBlank { "અભ્યાસ રિપોર્ટ" },
            reportMarkdown = o.optString("reportMarkdown")
        )
    }

    fun parseComicsPayload(jsonText: String): ComicsPayload {
        val o = JSONObject(stripJsonCodeFence(jsonText))
        val arr = o.optJSONArray("panels") ?: JSONArray()
        val panels = buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                add(
                    ComicPanel(
                        panelNumber = item.optInt("panelNumber", i + 1),
                        setting = item.optString("setting"),
                        speaker = item.optString("speaker").ifBlank { "પાત્ર" },
                        dialogue = item.optString("dialogue"),
                        caption = item.optString("caption")
                    )
                )
            }
        }
        return ComicsPayload(
            storyTitle = o.optString("storyTitle").ifBlank { "ગુજરાતી કોમિક વાર્તા" },
            panels = panels
        )
    }

    fun buildNotebookShareText(notebook: SmartNotebook, isGu: Boolean): String = buildString {
        appendLine("📓 બગલા સ્માર્ટ નોટબુક — ${notebook.title}")
        appendLine(formatNotebookMetaLine(notebook.sources.size, notebook.updatedAtMillis, isGu))
        if (notebook.autoSummary.isNotBlank()) {
            appendLine()
            appendLine(if (isGu) "📌 સારાંશ:" else "📌 Summary:")
            appendLine(notebook.autoSummary.trim())
        }
        if (notebook.sources.isNotEmpty()) {
            appendLine()
            appendLine(if (isGu) "📚 સ્ત્રોતો:" else "📚 Sources:")
            notebook.sources.forEachIndexed { i, src ->
                appendLine("${i + 1}. ${src.type.emoji} ${src.title}")
            }
        }
    }.trim()

    fun buildStudioShareSummary(toolType: StudioToolType, title: String, payloadJson: String, isGu: Boolean): String =
        runCatching {
            when (toolType) {
                StudioToolType.AUDIO -> {
                    val p = parseAudioPayload(payloadJson)
                    buildString {
                        appendLine("🎧 બગલા સ્માર્ટ નોટબુક — ${p.title}")
                        p.turns.take(8).forEach { appendLine("${it.speaker}: ${it.text}") }
                    }
                }
                StudioToolType.VIDEO -> {
                    val p = parseVideoPayload(payloadJson)
                    buildString {
                        appendLine("🎬 ${p.title}")
                        p.scenes.forEachIndexed { idx, s -> appendLine("${idx + 1}. ${s.title} — ${s.narration}") }
                    }
                }
                StudioToolType.MIND_MAP -> {
                    val p = parseMindMapPayload(payloadJson)
                    buildString {
                        appendLine("🧠 માઇન્ડ મેપ: ${p.centralTopic}")
                        p.branches.forEach { b -> appendLine("• ${b.title}: ${b.children.joinToString(", ")}") }
                    }
                }
                StudioToolType.SLIDE_DECK -> {
                    val p = parseSlideDeckPayload(payloadJson)
                    buildString {
                        appendLine("📊 ${p.deckTitle}")
                        p.slides.forEachIndexed { idx, s -> appendLine("Slide ${idx + 1}: ${s.title}") }
                    }
                }
                StudioToolType.FLASHCARDS -> {
                    val p = parseFlashcardsPayload(payloadJson)
                    buildString {
                        appendLine("🗂️ ${p.deckTitle}")
                        p.cards.take(6).forEachIndexed { idx, c -> appendLine("Q${idx + 1}: ${c.frontQuestion}\nA: ${c.backAnswer}") }
                    }
                }
                StudioToolType.QUIZ -> {
                    val p = parseQuizPayload(payloadJson)
                    buildString {
                        appendLine("❓ ${p.quizTitle} (${p.questions.size} પ્રશ્નો)")
                        p.questions.take(5).forEachIndexed { idx, q -> appendLine("${idx + 1}. ${q.question}") }
                    }
                }
                StudioToolType.INFOGRAPHIC -> {
                    val p = parseInfographicPayload(payloadJson)
                    buildString {
                        appendLine("📈 ${p.title}")
                        p.stats.forEach { appendLine("• ${it.value} — ${it.label}") }
                        if (p.keyTakeaway.isNotBlank()) appendLine("💡 ${p.keyTakeaway}")
                    }
                }
                StudioToolType.REPORTS -> {
                    val p = parseReportPayload(payloadJson)
                    "📝 ${p.title}\n\n${p.reportMarkdown.take(1500)}"
                }
                StudioToolType.COMICS -> {
                    val p = parseComicsPayload(payloadJson)
                    buildString {
                        appendLine("💬 ${p.storyTitle}")
                        p.panels.forEach { appendLine("Panel ${it.panelNumber} (${it.speaker}): ${it.dialogue}") }
                    }
                }
            }
        }.getOrElse {
            "${toolType.emoji} $title (${if (isGu) "બગલા સ્માર્ટ નોટબુક" else "Bagla Smart Notebook"})"
        }.trim()
}

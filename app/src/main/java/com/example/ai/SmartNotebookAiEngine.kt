package com.example.ai

import com.example.data.AppLanguage
import com.example.data.LocalEcosystemStore
import com.example.data.NotebookChatMessage
import com.example.data.NotebookSource
import com.example.data.StudioToolType
import com.example.domain.ContactAndExportHelpers
import com.example.domain.SmartNotebookHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class NotebookSummaryAndQuestions(
    val summary: String,
    val suggestedQuestions: List<String>
)

data class ExtractedWebContent(
    val title: String,
    val text: String,
    val isYouTube: Boolean
)

/**
 * Gemini-powered AI engine for "📓 બગલા સ્માર્ટ નોટબુક":
 * - Grounded Q&A with inline source citations (`gemini-2.5-flash` primary + failover)
 * - Photo OCR & PDF content extraction via Gemini multimodal attachments
 * - Website & YouTube link metadata/text extraction + AI summarization
 * - All 9 Studio Generators returning strictly structured JSON
 */
class SmartNotebookAiEngine(
    private val ecosystemStore: LocalEcosystemStore,
    private val geminiClient: GeminiDirectClient = GeminiDirectClient()
) {
    private val webHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val modelChain = listOf(
        "gemini-2.5-flash",
        GeminiDirectClient.PRIMARY_MODEL,
        GeminiDirectClient.SECONDARY_FALLBACK_MODEL,
        GeminiDirectClient.FALLBACK_MODEL
    ).distinct()

    private fun requireApiKey(): String {
        val key = GeminiApiKeyResolver.resolveKey(ecosystemStore)
        if (key.isBlank()) throw GeminiMissingKeyException()
        return key
    }

    private suspend fun <T> runWithModelFailover(
        timeoutPerAttemptMs: Long = 35_000L,
        block: suspend (model: String, apiKey: String) -> T
    ): T {
        val apiKey = requireApiKey()
        var lastError: Exception? = null
        for (model in modelChain) {
            try {
                return withTimeout(timeoutPerAttemptMs) {
                    block(model, apiKey)
                }
            } catch (e: GeminiApiException) {
                lastError = e
                if (e.httpCode in setOf(400, 401, 403)) throw e
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Gemini request failed")
    }

    suspend fun extractTextFromAttachment(
        attachment: GeminiInlineAttachment,
        isPdf: Boolean,
        language: AppLanguage
    ): Pair<String, String> {
        val isGu = language == AppLanguage.GUJARATI
        val sys = if (isGu) {
            "તમે ચોક્કસ ગુજરાતી અને અંગ્રેજી OCR અને દસ્તાવેજ નિષ્ણાત છો. આપેલ ફોટો અથવા PDF માંથી બધું લખાણ સ્પષ્ટ રીતે કાઢી આપો અને અંતે ૩ લીટીનો ગુજરાતી સારાંશ આપો."
        } else {
            "You are an accurate Gujarati/English OCR and document reader. Extract all readable text faithfully and provide a 3-line summary."
        }
        val prompt = if (isPdf) {
            """
            Read the attached PDF document thoroughly.
            Return ONLY valid JSON with keys:
            {
              "extractedText": "Full clean extracted text and key points from the PDF (preserve Gujarati/English accurately)",
              "summary": "Concise 2-3 sentence summary in ${if (isGu) "Gujarati" else "English"}"
            }
            """.trimIndent()
        } else {
            """
            Perform high-accuracy OCR on the attached photo/page (handwritten or printed Gujarati/English/Hindi).
            Return ONLY valid JSON with keys:
            {
              "extractedText": "Complete accurately transcribed text from the image",
              "summary": "Concise 2-3 sentence summary in ${if (isGu) "Gujarati" else "English"}"
            }
            """.trimIndent()
        }
        val raw = runWithModelFailover(timeoutPerAttemptMs = 45_000L) { model, key ->
            geminiClient.generateContent(
                apiKey = key,
                modelName = model,
                systemInstruction = sys,
                prompt = prompt,
                attachments = listOf(attachment)
            )
        }
        return runCatching {
            val o = JSONObject(SmartNotebookHelper.stripJsonCodeFence(raw))
            val text = o.optString("extractedText").trim().ifBlank { raw.trim() }
            val sum = o.optString("summary").trim()
            text to sum
        }.getOrElse {
            raw.trim() to raw.trim().take(240)
        }
    }

    suspend fun fetchWebOrYouTubeSource(rawUrl: String): ExtractedWebContent = withContext(Dispatchers.IO) {
        val safeUrl = ContactAndExportHelpers.sanitizeExternalWebUrl(rawUrl, allowBareDomain = true)
            ?: throw IllegalArgumentException("માન્ય વેબસાઇટ અથવા YouTube લિંક દાખલ કરો.")
        val isYt = SmartNotebookHelper.isYouTubeUrl(safeUrl)

        if (isYt) {
            val oembedUrl = "https://www.youtube.com/oembed?url=${URLEncoder.encode(safeUrl, "UTF-8")}&format=json"
            val req = Request.Builder()
                .url(oembedUrl)
                .header("User-Agent", "BaglaParivarApp/1.0")
                .get()
                .build()
            val meta = runCatching {
                webHttpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else JSONObject(resp.body?.string().orEmpty())
                }
            }.getOrNull()
            val title = meta?.optString("title").orEmpty().trim().ifBlank { "YouTube Video" }
            val author = meta?.optString("author_name").orEmpty().trim()
            val body = buildString {
                appendLine("YouTube Video: $title")
                if (author.isNotBlank()) appendLine("Channel: $author")
                appendLine("Link: $safeUrl")
            }.trim()
            return@withContext ExtractedWebContent(title = title, text = body, isYouTube = true)
        }

        val req = Request.Builder()
            .url(safeUrl)
            .header("User-Agent", "Mozilla/5.0 (Android; BaglaParivarNotebook/1.0)")
            .get()
            .build()
        val html = webHttpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("લિંક ખોલી શકાઈ નથી (HTTP ${resp.code})")
            resp.body?.string().orEmpty().take(180_000)
        }
        val title = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace(Regex("\\s+"), " ")?.trim()
            .orEmpty()
            .ifBlank { runCatching { java.net.URI(safeUrl).host.orEmpty() }.getOrDefault("Web Article") }

        val cleanedText = html
            .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(12_000)

        ExtractedWebContent(
            title = title.take(90),
            text = cleanedText.ifBlank { "URL: $safeUrl" },
            isYouTube = false
        )
    }

    suspend fun summarizeSource(source: NotebookSource, language: AppLanguage): String {
        val isGu = language == AppLanguage.GUJARATI
        val prompt = """
            Summarize the following source in ${if (isGu) "clear, bullet-friendly Gujarati (3-4 crisp lines)" else "3-4 crisp lines in English"}:
            Title: ${source.title}
            Content:
            ${source.contentText.take(8_000)}
        """.trimIndent()
        return runWithModelFailover { model, key ->
            geminiClient.generateContent(
                apiKey = key,
                modelName = model,
                systemInstruction = "You are a concise study assistant.",
                prompt = prompt
            )
        }
    }

    suspend fun generateNotebookOverview(
        notebookTitle: String,
        sources: List<NotebookSource>,
        language: AppLanguage
    ): NotebookSummaryAndQuestions {
        val isGu = language == AppLanguage.GUJARATI
        val context = SmartNotebookHelper.buildGroundedSourceContext(sources, maxTotalChars = 16_000)
        if (context.isBlank()) {
            return NotebookSummaryAndQuestions("", emptyList())
        }
        val prompt = """
            Notebook Title: $notebookTitle
            Based ONLY on the sources below, return ONLY valid JSON:
            {
              "summary": "Clear 3-4 sentence overview in ${if (isGu) "natural Gujarati" else "English"} summarizing key ideas across these sources.",
              "suggestedQuestions": [
                "Short insightful question 1 in ${if (isGu) "Gujarati" else "English"}",
                "Short insightful question 2 in ${if (isGu) "Gujarati" else "English"}",
                "Short insightful question 3 in ${if (isGu) "Gujarati" else "English"}"
              ]
            }

            SOURCES:
            $context
        """.trimIndent()
        val raw = runWithModelFailover { model, key ->
            geminiClient.generateContent(
                apiKey = key,
                modelName = model,
                systemInstruction = "Return strictly valid JSON only.",
                prompt = prompt
            )
        }
        return runCatching {
            val o = JSONObject(SmartNotebookHelper.stripJsonCodeFence(raw))
            val qArr = o.optJSONArray("suggestedQuestions")
            val qs = buildList {
                if (qArr != null) {
                    for (i in 0 until qArr.length()) {
                        val s = qArr.optString(i).trim()
                        if (s.isNotEmpty()) add(s)
                    }
                }
            }.take(3)
            NotebookSummaryAndQuestions(
                summary = o.optString("summary").trim(),
                suggestedQuestions = qs
            )
        }.getOrElse {
            NotebookSummaryAndQuestions(summary = raw.trim().take(500), suggestedQuestions = emptyList())
        }
    }

    suspend fun askGroundedQuestionStream(
        notebookTitle: String,
        sources: List<NotebookSource>,
        history: List<NotebookChatMessage>,
        question: String,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): String {
        val isGu = language == AppLanguage.GUJARATI
        val sourceContext = SmartNotebookHelper.buildGroundedSourceContext(sources)
        val systemInstruction = """
            You are "બગલા સ્માર્ટ નોટબુક AI" (Google NotebookLM-style grounded study & document assistant).
            Notebook: $notebookTitle
            STRICT GROUNDING RULES:
            1. Answer strictly using the PROVIDED SOURCES below.
            2. Always cite supporting sources inline using [સ્ત્રોત 1], [સ્ત્રોત 2], etc.
            3. If the sources do not contain the answer, clearly state that in ${if (isGu) "polite Gujarati" else "English"} instead of inventing facts.
            4. Respond in clean, well-structured ${if (isGu) "Gujarati (with key English terms in parentheses)" else "English"} using crisp bullet points.

            PROVIDED SOURCES:
            $sourceContext
        """.trimIndent()

        val chatTurns = history.takeLast(6).map { msg ->
            GeminiChatTurn(role = if (msg.fromUser) "user" else "model", text = msg.text)
        }
        return runWithModelFailover(timeoutPerAttemptMs = 45_000L) { model, key ->
            geminiClient.streamGenerateContent(
                apiKey = key,
                modelName = model,
                systemInstruction = systemInstruction,
                history = chatTurns,
                userPrompt = question,
                onChunk = onChunk
            )
        }
    }

    suspend fun generateStudioOutput(
        toolType: StudioToolType,
        notebookTitle: String,
        sources: List<NotebookSource>,
        language: AppLanguage
    ): Pair<String, String> {
        val isGu = language == AppLanguage.GUJARATI
        val langLabel = if (isGu) "Gujarati (with key English technical terms in parentheses)" else "English"
        val sourceContext = SmartNotebookHelper.buildGroundedSourceContext(sources, maxTotalChars = 20_000)
        if (sourceContext.isBlank()) {
            throw IllegalStateException(
                if (isGu) "પહેલાં ઓછામાં ઓછો એક સ્ત્રોત (Source) ઉમેરો અને પસંદ કરો."
                else "Please add and select at least one source first."
            )
        }

        val schemaInstruction = when (toolType) {
            StudioToolType.AUDIO -> """
                Generate a 2-host conversational study podcast script in $langLabel between hosts "આરવ" and "મીરા" (8 to 10 engaging turns).
                Return ONLY valid JSON:
                {
                  "title": "Catchy Audio Overview title",
                  "durationLabel": "3 મિનિટ",
                  "turns": [
                    {"speaker": "આરવ", "text": "..."},
                    {"speaker": "મીરા", "text": "..."}
                  ]
                }
            """.trimIndent()

            StudioToolType.VIDEO -> """
                Generate a 5-scene illustrated visual explainer slideshow script in $langLabel.
                Return ONLY valid JSON:
                {
                  "title": "Video Explainer title",
                  "scenes": [
                    {
                      "title": "Scene heading",
                      "visualPrompt": "Short vivid visual theme description",
                      "bulletPoints": ["Point 1", "Point 2", "Point 3"],
                      "narration": "2-sentence spoken narration in $langLabel"
                    }
                  ]
                }
            """.trimIndent()

            StudioToolType.MIND_MAP -> """
                Generate a hierarchical Mind Map in $langLabel with 4 to 6 main branches and 3 to 4 concise child nodes each.
                Return ONLY valid JSON:
                {
                  "centralTopic": "Core topic (max 5 words)",
                  "branches": [
                    {"title": "Branch 1", "children": ["Subtopic A", "Subtopic B", "Subtopic C"]}
                  ]
                }
            """.trimIndent()

            StudioToolType.SLIDE_DECK -> """
                Generate a structured 7-slide presentation deck in $langLabel.
                Return ONLY valid JSON:
                {
                  "deckTitle": "Presentation title",
                  "slides": [
                    {
                      "title": "Slide heading",
                      "subtitle": "Short subtitle",
                      "bullets": ["Concise point 1", "Concise point 2", "Concise point 3"],
                      "takeaway": "One-line key takeaway"
                    }
                  ]
                }
            """.trimIndent()

            StudioToolType.FLASHCARDS -> """
                Generate 8 high-retention study flashcards in $langLabel.
                Return ONLY valid JSON:
                {
                  "deckTitle": "Flashcards set title",
                  "cards": [
                    {"frontQuestion": "Clear question", "backAnswer": "Crisp accurate answer", "hint": "Short memory cue"}
                  ]
                }
            """.trimIndent()

            StudioToolType.QUIZ -> """
                Generate 6 exam-oriented multiple-choice questions (GPSC/school/college standard) in $langLabel with 4 options each.
                Return ONLY valid JSON:
                {
                  "quizTitle": "Quiz title",
                  "questions": [
                    {
                      "question": "Question text",
                      "options": ["Option A", "Option B", "Option C", "Option D"],
                      "correctIndex": 0,
                      "explanation": "Clear explanation citing the key concept"
                    }
                  ]
                }
            """.trimIndent()

            StudioToolType.INFOGRAPHIC -> """
                Generate a high-impact visual Infographic summary in $langLabel with 4 KPI stats and 4 comparison/insight rows.
                Return ONLY valid JSON:
                {
                  "title": "Infographic headline",
                  "subtitle": "Short deck subtitle",
                  "stats": [{"value": "4+", "label": "Key metric"}],
                  "comparisons": [{"topic": "Topic", "detail": "Crisp comparison or takeaway"}],
                  "keyTakeaway": "One strong concluding insight"
                }
            """.trimIndent()

            StudioToolType.REPORTS -> """
                Generate a thorough, publication-grade study report & PYQ/exam analysis in $langLabel using clean Markdown headings (##, ###), bullet lists, and tables.
                Return ONLY valid JSON:
                {
                  "title": "Formal Study Report Title",
                  "reportMarkdown": "## ૧. મુખ્ય સારાંશ\n..."
                }
            """.trimIndent()

            StudioToolType.COMICS -> """
                Generate a fun, memorable 5-panel educational comic strip story in $langLabel explaining the topic simply through relatable characters ("દાદાજી" & "આરવ" or "શિક્ષક" & "વિદ્યાર્થી").
                Return ONLY valid JSON:
                {
                  "storyTitle": "Comic Story Title",
                  "panels": [
                    {
                      "panelNumber": 1,
                      "setting": "Brief scene backdrop (e.g., ગામનો ચોરો / શાળા વર્ગખંડ)",
                      "speaker": "Character name",
                      "dialogue": "Crisp conversational speech bubble text",
                      "caption": "Short narration caption"
                    }
                  ]
                }
            """.trimIndent()
        }

        val prompt = """
            Notebook: $notebookTitle
            $schemaInstruction

            STRICTLY GROUND ALL CONTENT IN THESE SOURCES:
            $sourceContext
        """.trimIndent()

        val raw = runWithModelFailover(timeoutPerAttemptMs = 55_000L) { model, key ->
            geminiClient.generateContent(
                apiKey = key,
                modelName = model,
                systemInstruction = "You are Bagla Smart Notebook Studio AI. Return strictly valid raw JSON matching the exact schema without extra commentary.",
                prompt = prompt
            )
        }
        val cleanJson = SmartNotebookHelper.stripJsonCodeFence(raw)
        val obj = JSONObject(cleanJson)
        val resolvedTitle = obj.optString("title")
            .ifBlank { obj.optString("deckTitle") }
            .ifBlank { obj.optString("quizTitle") }
            .ifBlank { obj.optString("storyTitle") }
            .ifBlank { obj.optString("centralTopic") }
            .ifBlank { "${toolType.guTitle} — $notebookTitle" }
        return resolvedTitle to cleanJson
    }
}

package com.example.ai

import com.example.data.AppLanguage
import com.example.data.ChatResponseLength
import com.example.data.ChatResponseStyle
import com.example.data.LocalEcosystemStore
import com.example.data.NotebookChatMessage
import com.example.data.NotebookSource
import com.example.data.ResearchMode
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

data class WebResearchResult(
    val query: String,
    val mode: ResearchMode,
    val reportText: String,
    val summary: String,
    val discoveredSources: List<GroundingSource>
)

/**
 * Gemini-powered AI engine for "📓 બગલા સ્માર્ટ નોટબુક":
 * - Grounded Q&A with inline source citations (`gemini-3-flash-preview` -> `gemini-2.5-flash` -> `gemini-2.0-flash`)
 * - Photo OCR & PDF content extraction via Gemini multimodal attachments
 * - Website & YouTube link metadata/text extraction + AI summarization
 * - All 9 Studio Generators using `callGeminiStudio` + regex JSON extraction
 */
class SmartNotebookAiEngine(
    val ecosystemStore: LocalEcosystemStore,
    private val geminiClient: GeminiDirectClient = GeminiDirectClient.shared
) {
    private val webHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(18, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun hasConfiguredApiKey(): Boolean = GeminiApiKeyResolver.resolveKey(ecosystemStore).isNotBlank()

    private fun requireApiKey(): String {
        val key = GeminiApiKeyResolver.resolveKey(ecosystemStore)
        if (key.isBlank()) throw GeminiMissingKeyException()
        return key
    }

    suspend fun extractTextFromAttachment(
        attachment: GeminiInlineAttachment,
        isPdf: Boolean,
        language: AppLanguage,
        isAudio: Boolean = false
    ): Pair<String, String> {
        val isGu = language == AppLanguage.GUJARATI
        val sys = when {
            isAudio && isGu -> "તમે ચોક્કસ ગુજરાતી, હિન્દી અને અંગ્રેજી ઓડિયો ટ્રાન્સક્રિપ્શન નિષ્ણાત છો. ઓડિયોમાં બોલાયેલ બધી વિગતો લખો અને ૩ લીટીનો સારાંશ આપો."
            isAudio -> "You are an accurate audio transcription specialist. Transcribe all spoken words faithfully and provide a 3-line summary."
            isGu -> "તમે ચોક્કસ ગુજરાતી અને અંગ્રેજી OCR અને દસ્તાવેજ નિષ્ણાત છો. આપેલ ફોટો અથવા PDF માંથી બધું લખાણ સ્પષ્ટ રીતે કાઢી આપો અને અંતે ૩ લીટીનો ગુજરાતી સારાંશ આપો."
            else -> "You are an accurate Gujarati/English OCR and document reader. Extract all readable text faithfully and provide a 3-line summary."
        }
        val prompt = when {
            isAudio -> """
            Listen carefully to the attached audio recording and transcribe/summarize its key content.
            Return ONLY valid JSON with keys:
            {
              "extractedText": "Complete accurate transcription and key spoken points from the audio",
              "summary": "Concise 2-3 sentence summary in ${if (isGu) "Gujarati" else "English"}"
            }
            """.trimIndent()
            isPdf -> """
            Read the attached document thoroughly.
            Return ONLY valid JSON with keys:
            {
              "extractedText": "Full clean extracted text and key points from the document (preserve Gujarati/English accurately)",
              "summary": "Concise 2-3 sentence summary in ${if (isGu) "Gujarati" else "English"}"
            }
            """.trimIndent()
            else -> """
            Perform high-accuracy OCR on the attached photo/page (handwritten or printed Gujarati/English/Hindi).
            Return ONLY valid JSON with keys:
            {
              "extractedText": "Complete accurately transcribed text from the image",
              "summary": "Concise 2-3 sentence summary in ${if (isGu) "Gujarati" else "English"}"
            }
            """.trimIndent()
        }
        val raw = geminiClient.generateGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = sys,
            prompt = prompt,
            attachments = listOf(attachment),
            expectsJson = true,
            timeoutPerAttemptMs = 45_000L,
            store = ecosystemStore
        )
        return runCatching {
            val o = JSONObject(SmartNotebookHelper.extractJsonSafely(raw))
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

    suspend fun performWebResearch(
        query: String,
        mode: ResearchMode,
        language: AppLanguage
    ): WebResearchResult {
        val isGu = language == AppLanguage.GUJARATI
        val langInstr = if (isGu) "natural Gujarati (with key English terms in parentheses)" else "clear English"
        val depthInstr = when (mode) {
            ResearchMode.FAST -> """
                Perform FAST RESEARCH using live web search.
                Provide a crisp, well-organized synthesis in $langInstr with:
                - 4 to 6 high-signal bullet takeaways (**Label:** detail)
                - Verified facts, dates, and primary source highlights.
            """.trimIndent()
            ResearchMode.DEEP -> """
                Perform DEEP RESEARCH using live web search.
                Produce an in-depth, structured research report in $langInstr with:
                - ## Overview & Context
                - ## Key Findings & Data Points
                - ## Detailed Analysis & Perspectives
                - ## Practical Summary / Takeaways
                Cite specific facts, dates, figures, and authoritative references thoroughly.
            """.trimIndent()
        }
        val streamRes = geminiClient.streamGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = "You are Bagla Smart Notebook Web Researcher. Ground every claim using live Google Search results.",
            history = emptyList(),
            userPrompt = "Topic / Query: $query\n\n$depthInstr",
            enableGoogleSearch = true,
            timeoutPerAttemptMs = if (mode == ResearchMode.DEEP) 60_000L else 40_000L,
            store = ecosystemStore,
            onChunk = {}
        )
        val fullBody = buildString {
            appendLine(streamRes.text.trim())
            if (streamRes.groundingSources.isNotEmpty()) {
                appendLine()
                appendLine(if (isGu) "### 🔗 વેબ સોર્સ લિંક્સ" else "### 🔗 Web Source References")
                streamRes.groundingSources.forEach { src ->
                    appendLine("- **${src.title.ifBlank { src.uri }}**: ${src.uri}")
                }
            }
        }.trim()
        val firstSummary = streamRes.text.trim()
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .take(3)
            .joinToString(" ")
            .take(220)
            .ifBlank { fullBody.take(200) }

        return WebResearchResult(
            query = query.trim(),
            mode = mode,
            reportText = fullBody,
            summary = firstSummary,
            discoveredSources = streamRes.groundingSources
        )
    }

    suspend fun summarizeSource(source: NotebookSource, language: AppLanguage): String {
        val isGu = language == AppLanguage.GUJARATI
        val prompt = """
            Summarize the following source in ${if (isGu) "clear Gujarati (3-4 crisp bullet points using **Label:** Value format)" else "3-4 crisp English bullet points using **Label:** Value format"}:
            Title: ${source.title}
            Content:
            ${source.contentText.take(8_000)}
        """.trimIndent()
        return geminiClient.generateGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = "You are a concise study and daily-life assistant.",
            prompt = prompt,
            expectsJson = false,
            timeoutPerAttemptMs = 45_000L,
            store = ecosystemStore
        )
    }

    suspend fun generateSourceChecklistAndSummary(source: NotebookSource, language: AppLanguage): String {
        val isGu = language == AppLanguage.GUJARATI
        val prompt = if (isGu) {
            """
            આપેલ સ્ત્રોત માટે દૈનિક જીવન અને વિદ્યાર્થીઓ માટે ખૂબ જ ઉપયોગી "ટૂંકો સારાંશ અને એક્શન ચેકલિસ્ટ" ગુજરાતીમાં બનાવો.
            ફોર્મેટિંગ નિયમ: દરેક મુદ્દામાં **લેબલ:** સામાન્ય સમજૂતી લખો (દા.ત., - **મુખ્ય મુદ્દો:** ... અને ☑ **ચેકલિસ્ટ 1:** ...).

            શીર્ષક: ${source.title}
            વિગત:
            ${source.contentText.take(9_000)}
            """.trimIndent()
        } else {
            """
            Create a practical "Concise Summary & Actionable Checklist" for students and daily life from the source below.
            Formatting rule: Use **Label:** normal explanation format on bullet lines (e.g., - **Key Insight:** ... and ☑ **Action 1:** ...).

            Title: ${source.title}
            Content:
            ${source.contentText.take(9_000)}
            """.trimIndent()
        }
        return geminiClient.generateGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = "You are Bagla Smart Notebook assistant. Output clean bullet points and actionable checklist items with **Bold Label:** normal text.",
            prompt = prompt,
            expectsJson = false,
            timeoutPerAttemptMs = 45_000L,
            store = ecosystemStore
        )
    }

    suspend fun generateNotebookOverview(
        notebookTitle: String,
        sources: List<NotebookSource>,
        language: AppLanguage
    ): NotebookSummaryAndQuestions {
        val isGu = language == AppLanguage.GUJARATI
        val context = SmartNotebookHelper.buildGroundedSourceContext(sources, maxTotalChars = 25_000)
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
        val raw = geminiClient.generateGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = "Return strictly valid raw JSON only.",
            prompt = prompt,
            expectsJson = true,
            timeoutPerAttemptMs = 45_000L,
            store = ecosystemStore
        )
        return runCatching {
            val o = JSONObject(SmartNotebookHelper.extractJsonSafely(raw))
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
        responseStyle: ChatResponseStyle = ChatResponseStyle.BALANCED,
        responseLength: ChatResponseLength = ChatResponseLength.NORMAL,
        onChunk: (String) -> Unit
    ): String {
        val isGu = language == AppLanguage.GUJARATI
        val sourceContext = SmartNotebookHelper.buildGroundedSourceContext(sources, maxTotalChars = 25_000)
        val citeExample = if (isGu) "[સ્ત્રોત 1], [સ્ત્રોત 2]" else "[Source 1], [Source 2]"
        val systemInstruction = """
            You are "${if (isGu) "બગલા સ્માર્ટ નોટબુક AI" else "Bagla Smart Notebook AI"}" (Google NotebookLM-style grounded study & document assistant).
            Notebook: $notebookTitle
            RESPONSE STYLE: ${responseStyle.promptHint}
            RESPONSE LENGTH: ${responseLength.promptHint}
            STRICT GROUNDING RULES:
            1. Answer strictly using the PROVIDED SOURCES below.
            2. Always cite supporting sources inline using $citeExample, etc.
            3. Highlight key concepts using **bold** markdown.
            4. If the sources do not contain the answer, clearly state that in ${if (isGu) "polite Gujarati" else "English"} instead of inventing facts.
            5. Respond in clean, well-structured ${if (isGu) "Gujarati (with key English terms in parentheses)" else "English"} using crisp bullet points.

            PROVIDED SOURCES:
            $sourceContext
        """.trimIndent()

        val chatTurns = history.takeLast(6).map { msg ->
            GeminiChatTurn(role = if (msg.fromUser) "user" else "model", text = msg.text)
        }
        return geminiClient.streamGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = systemInstruction,
            history = chatTurns,
            userPrompt = question,
            enableGoogleSearch = false,
            timeoutPerAttemptMs = 45_000L,
            store = ecosystemStore,
            onChunk = onChunk
        ).text
    }

    suspend fun generateStudioOutput(
        toolType: StudioToolType,
        notebookTitle: String,
        sources: List<NotebookSource>,
        language: AppLanguage,
        audioLanguageOverride: String? = null,
        immersiveAudio: Boolean = false
    ): Pair<String, String> {
        val isGu = language == AppLanguage.GUJARATI
        val langLabel = if (toolType == StudioToolType.AUDIO && !audioLanguageOverride.isNullOrBlank()) {
            audioLanguageOverride
        } else if (isGu) {
            "Gujarati (with key English technical terms in parentheses)"
        } else {
            "English"
        }
        val sourceContext = SmartNotebookHelper.buildGroundedSourceContext(sources, maxTotalChars = 25_000)
        if (sourceContext.isBlank()) {
            throw IllegalStateException(
                if (isGu) "પહેલાં ઓછામાં ઓછો એક સ્ત્રોત (Source) ઉમેરો અને પસંદ કરો."
                else "Please add and select at least one source first."
            )
        }

        val schemaInstruction = when (toolType) {
            StudioToolType.AUDIO -> {
                val host1 = if (isGu) "આરવ" else "Aarav"
                val host2 = if (isGu) "મીરા" else "Meera"
                val durationSample = if (immersiveAudio) {
                    if (isGu) "5 મિનિટ (ઇમર્સિવ)" else "5 mins (Immersive)"
                } else {
                    if (isGu) "3 મિનિટ" else "3 mins"
                }
                val toneLine = if (immersiveAudio) {
                    "Make it an IMMERSIVE deep-dive podcast with vivid storytelling, thoughtful back-and-forth reactions, and 10 to 12 lively turns."
                } else {
                    "Make it an engaging 2-host conversational study podcast (8 to 10 turns)."
                }
                """
                Generate a 2-host conversational study podcast script strictly in $langLabel between hosts "$host1" and "$host2".
                $toneLine
                Return ONLY valid JSON:
                {
                  "title": "Catchy Audio Overview title",
                  "durationLabel": "$durationSample",
                  "turns": [
                    {"speaker": "$host1", "text": "..."},
                    {"speaker": "$host2", "text": "..."}
                  ]
                }
                """.trimIndent()
            }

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

            StudioToolType.REPORTS -> {
                val sampleHeading = if (isGu) "## ૧. મુખ્ય સારાંશ" else "## 1. Executive Summary"
                """
                Generate a thorough, publication-grade study report & PYQ/exam analysis in $langLabel using clean Markdown headings (##, ###), bullet lists, and tables.
                Return ONLY valid JSON:
                {
                  "title": "Formal Study Report Title",
                  "reportMarkdown": "$sampleHeading\n..."
                }
                """.trimIndent()
            }

            StudioToolType.SITES -> """
                Generate a clean, web-style interactive study guide microsite in $langLabel with 4 to 5 well-structured sections.
                Return ONLY valid JSON:
                {
                  "siteTitle": "Study Guide Site Title",
                  "tagline": "Short crisp subtitle",
                  "heroSummary": "2-sentence overview of the topic",
                  "sections": [
                    {
                      "heading": "Section heading",
                      "summary": "Clear 2-3 sentence explanation",
                      "highlights": ["Key fact 1", "Key fact 2", "Key fact 3"]
                    }
                  ]
                }
            """.trimIndent()

            StudioToolType.COMICS -> {
                val charHint = if (isGu) "(\"દાદાજી\" & \"આરવ\" or \"શિક્ષક\" & \"વિદ્યાર્થી\")" else "(\"Dadaji\" & \"Aarav\" or \"Teacher\" & \"Student\")"
                val settingHint = if (isGu) "ગામનો ચોરો / શાળા વર્ગખંડ" else "Village Courtyard / Classroom"
                """
                Generate a fun, memorable 5-panel educational comic strip story in $langLabel explaining the topic simply through relatable characters $charHint.
                Return ONLY valid JSON:
                {
                  "storyTitle": "Comic Story Title",
                  "panels": [
                    {
                      "panelNumber": 1,
                      "setting": "Brief scene backdrop (e.g., $settingHint)",
                      "speaker": "Character name",
                      "dialogue": "Crisp conversational speech bubble text",
                      "caption": "Short narration caption"
                    }
                  ]
                }
                """.trimIndent()
            }
        }

        val prompt = """
            Notebook: $notebookTitle
            $schemaInstruction

            STRICTLY GROUND ALL CONTENT IN THESE SOURCES:
            $sourceContext
        """.trimIndent()

        val raw = geminiClient.generateGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = "You are Bagla Smart Notebook Studio AI. Follow the JSON shape in the prompt strictly and do not add extra commentary.",
            prompt = prompt,
            expectsJson = true,
            timeoutPerAttemptMs = 55_000L,
            store = ecosystemStore
        )
        val cleanJson = SmartNotebookHelper.normalizeStudioJson(
            toolType = toolType,
            rawResponse = raw,
            notebookTitle = notebookTitle
        )
        val obj = JSONObject(cleanJson)
        val resolvedTitle = obj.optString("title")
            .ifBlank { obj.optString("deckTitle") }
            .ifBlank { obj.optString("quizTitle") }
            .ifBlank { obj.optString("storyTitle") }
            .ifBlank { obj.optString("siteTitle") }
            .ifBlank { obj.optString("centralTopic") }
            .ifBlank { "${if (isGu) toolType.guTitle else toolType.enTitle} — $notebookTitle" }
        return resolvedTitle to cleanJson
    }

    suspend fun translateSourcePage(
        pageText: String,
        targetLanguageLabel: String,
        sourceTitle: String
    ): String {
        val clean = pageText.trim()
        if (clean.isEmpty()) return ""
        val prompt = """
            Translate the following document page faithfully into $targetLanguageLabel.
            Preserve headings, numbers, bullet points, legal/technical terms (keep key terms in parentheses when helpful), and paragraph structure.
            Do NOT add commentary—return ONLY the translated text.

            Document: $sourceTitle
            Text:
            ${clean.take(10_000)}
        """.trimIndent()
        return geminiClient.generateGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = "You are a precise bilingual document translator specializing in Gujarati and English.",
            prompt = prompt,
            expectsJson = false,
            timeoutPerAttemptMs = 45_000L,
            store = ecosystemStore
        ).trim()
    }

    suspend fun explainFlashcard(
        question: String,
        answer: String,
        sources: List<NotebookSource>,
        language: AppLanguage
    ): String {
        val isGu = language == AppLanguage.GUJARATI
        val ctx = SmartNotebookHelper.buildGroundedSourceContext(sources, maxTotalChars = 10_000)
        val prompt = """
            Explain this flashcard concept clearly in 3-4 short, memorable sentences in ${if (isGu) "natural Gujarati (with key English terms in parentheses)" else "clear English"} so a student deeply understands WHY the answer is correct.
            Question: $question
            Answer: $answer
            ${if (ctx.isNotBlank()) "Reference context:\n$ctx" else ""}
        """.trimIndent()
        return geminiClient.generateGeminiResponse(
            apiKey = requireApiKey(),
            systemInstruction = "You are a warm, crisp study tutor inside Bagla Smart Notebook.",
            prompt = prompt,
            expectsJson = false,
            timeoutPerAttemptMs = 35_000L,
            store = ecosystemStore
        ).trim()
    }
}

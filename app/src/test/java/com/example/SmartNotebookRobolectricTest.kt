package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.NotebookSource
import com.example.data.NotebookSourceType
import com.example.data.SmartNotebook
import com.example.data.SmartNotebookStore
import com.example.domain.SmartNotebookHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartNotebookRobolectricTest {

    @Test
    fun allNineStudioParsersAndFileStoreRoundTrip() {
        val audio = SmartNotebookHelper.parseAudioPayload(
            """{"title":"ગીર ઓડિયો","durationLabel":"3 મિનિટ","turns":[{"speaker":"આરવ","text":"નમસ્તે!"},{"speaker":"મીરા","text":"જય શ્રી કૃષ્ણ!"}]}"""
        )
        assertEquals("ગીર ઓડિયો", audio.title)
        assertEquals(2, audio.turns.size)

        val video = SmartNotebookHelper.parseVideoPayload(
            """{"title":"ગીર વિડિઓ","scenes":[{"title":"પરિચય","visualPrompt":"જંગલ","bulletPoints":["સિંહ"],"narration":"આ ગીર છે"}]}"""
        )
        assertEquals(1, video.scenes.size)

        val mindMap = SmartNotebookHelper.parseMindMapPayload(
            """{"centralTopic":"ગીર","branches":[{"title":"વન્યજીવ","children":["સિંહ","દીપડો"]}]}"""
        )
        assertEquals("ગીર", mindMap.centralTopic)
        assertEquals(2, mindMap.branches.first().children.size)

        val slides = SmartNotebookHelper.parseSlideDeckPayload(
            """{"deckTitle":"ગીર સ્લાઇડ્સ","slides":[{"title":"મુખ્ય","subtitle":"સારાંશ","bullets":["મુદ્દો ૧"],"takeaway":"સંરક્ષણ"}]}"""
        )
        assertEquals(1, slides.slides.size)

        val cards = SmartNotebookHelper.parseFlashcardsPayload(
            """{"deckTitle":"કાર્ડ્સ","cards":[{"frontQuestion":"કયા વર્ષે?","backAnswer":"૧૯૭૨","hint":"વન્યજીવ"}]}"""
        )
        assertEquals("૧૯૭૨", cards.cards.first().backAnswer)

        val quiz = SmartNotebookHelper.parseQuizPayload(
            """{"quizTitle":"ક્વિઝ","questions":[{"question":"સિંહ ક્યાં મળે?","options":["ગીર","કચ્છ","ડાંગ","નર્મદા"],"correctIndex":0,"explanation":"ગીરમાં"}]}"""
        )
        assertEquals(0, quiz.questions.first().correctIndex)

        val info = SmartNotebookHelper.parseInfographicPayload(
            """{"title":"આંકડા","subtitle":"સારાંશ","stats":[{"value":"૧૯૭૨","label":"કાયદો"}],"comparisons":[{"topic":"ગીર","detail":"સિંહ"}],"keyTakeaway":"બચાવો"}"""
        )
        assertEquals("૧૯૭૨", info.stats.first().value)

        val report = SmartNotebookHelper.parseReportPayload(
            """{"title":"અભ્યાસ નોટ્સ","reportMarkdown":"# મુખ્ય\n- મુદ્દો"}"""
        )
        assertTrue(report.reportMarkdown.contains("મુદ્દો"))

        val comics = SmartNotebookHelper.parseComicsPayload(
            """{"storyTitle":"જંગલ વાર્તા","panels":[{"panelNumber":1,"setting":"ગીર","speaker":"આરવ","dialogue":"ચાલો શીખીએ","caption":"દ્રશ્ય ૧"}]}"""
        )
        assertEquals(1, comics.panels.size)

        // Verify SmartNotebookStore atomic file persistence round-trip
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SmartNotebookStore(context)
        val notebook = SmartNotebook(
            id = "nb_persist_1",
            title = "ફોરેસ્ટ ગાર્ડ નોટ્સ",
            sources = listOf(
                NotebookSource(
                    id = "s1",
                    title = "ગુજરાત વનરક્ષક માર્ગદર્શિકા",
                    type = NotebookSourceType.PDF,
                    contentText = "ગીર રાષ્ટ્રીય ઉદ્યાન એશિયાઈ સિંહોનું નિવાસસ્થાન છે."
                )
            ),
            isDownloaded = true
        )
        store.saveNotebooks(listOf(notebook))
        val loaded = store.loadNotebooks()
        assertEquals(1, loaded.size)
        assertEquals("nb_persist_1", loaded.first().id)
        assertEquals("ફોરેસ્ટ ગાર્ડ નોટ્સ", loaded.first().title)
        assertTrue(loaded.first().isDownloaded)

        // Verify normalizeStudioJson handles bare arrays, prose wrappers, and raw markdown reports
        val bareQuizJson = SmartNotebookHelper.normalizeStudioJson(
            toolType = com.example.data.StudioToolType.QUIZ,
            rawResponse = "Sure! Here is your quiz:\n```json\n[{\"question\":\"સિંહ ક્યાં મળે?\",\"options\":[\"ગીર\",\"કચ્છ\"],\"correctIndex\":0,\"explanation\":\"ગીરમાં\"}]\n```",
            notebookTitle = "ગીર નોટ્સ"
        )
        val parsedBareQuiz = SmartNotebookHelper.parseQuizPayload(bareQuizJson)
        assertEquals(1, parsedBareQuiz.questions.size)
        assertEquals("સિંહ ક્યાં મળે?", parsedBareQuiz.questions.first().question)

        val rawReportJson = SmartNotebookHelper.normalizeStudioJson(
            toolType = com.example.data.StudioToolType.REPORTS,
            rawResponse = "## મુખ્ય સારાંશ\n- ગીર એશિયાઈ સિંહોનું ઘર છે.",
            notebookTitle = "ગીર નોટ્સ"
        )
        val parsedRawReport = SmartNotebookHelper.parseReportPayload(rawReportJson)
        assertTrue(parsedRawReport.reportMarkdown.contains("મુખ્ય સારાંશ"))

        // Verify /v1beta/models auto-detection selects verified gemini-*-flash models supporting generateContent
        val modelsApiPayload = """
            {
              "models": [
                {"name": "models/embedding-001", "supportedGenerationMethods": ["embedContent"]},
                {"name": "models/gemini-2.5-flash-image", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-2.5-flash-lite", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/gemini-2.5-flash-002", "supportedGenerationMethods": ["generateContent", "countTokens"]},
                {"name": "models/gemini-2.5-pro", "supportedGenerationMethods": ["generateContent"]}
              ]
            }
        """.trimIndent()
        val selected = com.example.ai.GeminiDirectClient.selectAvailableFlashModelsFromJson(
            rawJson = modelsApiPayload,
            alreadyTried = setOf("gemini-3-flash-preview", "gemini-2.5-flash", "gemini-2.0-flash")
        )
        assertEquals("gemini-2.5-flash-002", selected.first())
        assertTrue("gemini-2.5-flash-image" !in selected)
        assertTrue("embedding-001" !in selected)
    }

    @Test
    fun pinnedStudyFiltersRevisionCycleAndProgressPillRoundTrip() {
        val quizPayload = """{"quizTitle":"ક્વિઝ","questions":[
            {"question":"Q1","options":["A","B"],"correctIndex":0,"explanation":"E1"},
            {"question":"Q2","options":["A","B"],"correctIndex":1,"explanation":"E2"},
            {"question":"Q3","options":["A","B"],"correctIndex":0,"explanation":"E3"}
        ]}""".trimIndent()
        val quizOutput = com.example.data.StudioOutput(
            id = "out_quiz_1",
            toolType = com.example.data.StudioToolType.QUIZ,
            title = "વનરક્ષક ક્વિઝ",
            sourceCount = 1,
            payloadJson = quizPayload,
            completedCount = 2,
            totalCount = 3
        )
        assertEquals("2/3 પૂર્ણ", SmartNotebookHelper.formatStudioProgressPill(quizOutput, isGu = true))
        assertEquals("2/3 Done", SmartNotebookHelper.formatStudioProgressPill(quizOutput, isGu = false))

        var status = com.example.data.NotebookRevisionStatus.NEW
        status = status.next()
        assertEquals(com.example.data.NotebookRevisionStatus.NEEDS_REVISION, status)
        status = status.next()
        assertEquals(com.example.data.NotebookRevisionStatus.MASTERED, status)
        status = status.next()
        assertEquals(com.example.data.NotebookRevisionStatus.NEW, status)

        val pinnedStudyNb = SmartNotebook(
            id = "nb_pinned_study",
            title = "ગીર પરીક્ષા નોટ્સ",
            isPinned = true,
            isStudy = true,
            revisionStatus = com.example.data.NotebookRevisionStatus.NEEDS_REVISION,
            studioOutputs = listOf(quizOutput),
            updatedAtMillis = 1_000L
        )
        val recentUnpinnedNb = SmartNotebook(
            id = "nb_recent",
            title = "દૈનિક નોટ્સ",
            isPinned = false,
            isStudy = false,
            updatedAtMillis = 5_000L
        )

        val allSorted = SmartNotebookHelper.filterNotebooks(
            listOf(recentUnpinnedNb, pinnedStudyNb),
            com.example.data.NotebookFilterTab.ALL,
            ""
        )
        assertEquals("nb_pinned_study", allSorted.first().id)
        assertEquals(
            listOf("nb_pinned_study"),
            SmartNotebookHelper.filterNotebooks(allSorted, com.example.data.NotebookFilterTab.PINNED, "").map { it.id }
        )
        assertEquals(
            listOf("nb_pinned_study"),
            SmartNotebookHelper.filterNotebooks(allSorted, com.example.data.NotebookFilterTab.STUDY, "").map { it.id }
        )

        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = SmartNotebookStore(context)
        store.saveNotebooks(listOf(pinnedStudyNb))
        val reloaded = store.loadNotebooks().first()
        assertTrue(reloaded.isPinned)
        assertTrue(reloaded.isStudy)
        assertEquals(com.example.data.NotebookRevisionStatus.NEEDS_REVISION, reloaded.revisionStatus)
        assertEquals(2, reloaded.studioOutputs.first().completedCount)
        assertEquals(3, reloaded.studioOutputs.first().totalCount)
    }
}

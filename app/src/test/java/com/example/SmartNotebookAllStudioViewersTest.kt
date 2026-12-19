package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.AppLanguage
import com.example.data.NotebookSource
import com.example.data.NotebookSourceType
import com.example.data.StudioOutput
import com.example.data.StudioToolType
import com.example.domain.SmartNotebookHelper
import com.example.ui.components.SmartNotebookStudioViewerDialog
import com.example.ui.components.SourceWorkbenchDialog
import com.example.ui.theme.BaglaParivarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class SmartNotebookAllStudioViewersTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleSource = NotebookSource(
        id = "src_pdf_1",
        title = "Gujarat_History.pdf",
        type = NotebookSourceType.PDF,
        contentText = "Page 1 content about Gir Lion Sanctuary.\n\n--- Page 2 ---\n\nPage 2 content about Rani ki Vav stepwell."
    )

    @Test
    fun flashcardsViewer_filterCountsFlipExplainAndMasteryButtons() {
        val json = """
            {
              "deckTitle": "Gir Flashcards",
              "cards": [
                {"frontQuestion": "Where do Asiatic lions live?", "backAnswer": "Gir National Park", "hint": "In Gujarat"},
                {"frontQuestion": "Which stepwell is in Patan?", "backAnswer": "Rani ki Vav", "hint": "UNESCO site"}
              ]
            }
        """.trimIndent()
        var savedMap: Map<String, String> = emptyMap()
        var savedFeedback = 0
        val baseOut = StudioOutput("fc_1", StudioToolType.FLASHCARDS, "Gir Flashcards", 1, json)

        composeTestRule.setContent {
            BaglaParivarTheme {
                var fb by remember { mutableIntStateOf(0) }
                SmartNotebookStudioViewerDialog(
                    output = baseOut.copy(feedback = fb),
                    language = AppLanguage.ENGLISH,
                    sources = listOf(sampleSource),
                    onDismiss = {},
                    onShareText = { _, _ -> },
                    onFeedbackChange = { fb = it; savedFeedback = it },
                    onUpdateFlashcardStatuses = { map, _ -> savedMap = map },
                    onExplainFlashcard = { _, _, cb -> cb(Result.success("Gir is the sole wild habitat.")) }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Common Chrome
        composeTestRule.onNodeWithTag("studio_viewer_back_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_view_source_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_edit_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_share_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_open_new_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_regenerate_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_overflow_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_close_btn").assertIsDisplayed()
        composeTestRule.onNodeWithText("Good content").assertIsDisplayed().performClick()
        assertEquals(1, savedFeedback)

        // Filter pills initially
        composeTestRule.onNodeWithText("Today's set (2)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Don't know (0)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Know (0)").assertIsDisplayed()
        composeTestRule.onNodeWithText("All (2)").assertIsDisplayed()

        // See answer & Explain
        composeTestRule.onNodeWithTag("flashcard_see_answer_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Gir National Park").assertIsDisplayed()
        composeTestRule.onNodeWithTag("flashcard_explain_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Gir is the sole wild habitat.").assertIsDisplayed()

        // Mark Know -> Know count increments to 1
        composeTestRule.onNodeWithTag("flashcard_know_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Know (1)").assertIsDisplayed()
        assertEquals("KNOW", savedMap["0"])

        // Mark Don't Know on card 2
        composeTestRule.onNodeWithTag("flashcard_dont_know_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Don't know (1)").assertIsDisplayed()
        assertEquals("DONT_KNOW", savedMap["1"])
    }

    @Test
    fun quizViewer_answersNextAndScorecard() {
        val json = """
            {
              "quizTitle": "Gujarat Quiz",
              "questions": [
                {"question": "Capital of Gujarat?", "options": ["Gandhinagar", "Surat", "Rajkot", "Vadodara"], "correctIndex": 0, "explanation": "Gandhinagar is the capital."},
                {"question": "Famous stepwell?", "options": ["Hawa Mahal", "Rani ki Vav", "Charminar", "India Gate"], "correctIndex": 1, "explanation": "Located in Patan."}
              ]
            }
        """.trimIndent()
        var lastScore = -1
        var lastAnswered = 0
        val out = StudioOutput("qz_1", StudioToolType.QUIZ, "Gujarat Quiz", 1, json)

        composeTestRule.setContent {
            BaglaParivarTheme {
                SmartNotebookStudioViewerDialog(
                    output = out,
                    language = AppLanguage.ENGLISH,
                    sources = listOf(sampleSource),
                    onDismiss = {},
                    onShareText = { _, _ -> },
                    onUpdateQuizProgress = { sels, score, _ ->
                        lastAnswered = sels.size
                        lastScore = score
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("1 / 2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quiz_option_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Correct! ✓").assertIsDisplayed()
        assertEquals(1, lastAnswered)
        assertEquals(1, lastScore)

        composeTestRule.onNodeWithTag("quiz_next_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("2 / 2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quiz_option_1").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, lastScore)

        composeTestRule.onNodeWithTag("quiz_next_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Score: 2 / 2 correct").assertIsDisplayed()
    }

    @Test
    fun reportsViewer_collapsibleSectionsAndReportFeedbackLabels() {
        val json = """
            {
              "title": "Heritage Lesson",
              "reportMarkdown": "## Introduction\nGujarat has rich heritage.\n\n## Key Facts\n- **Gir:** Home of Asiatic Lions."
            }
        """.trimIndent()
        val out = StudioOutput("rp_1", StudioToolType.REPORTS, "Heritage Lesson", 1, json)

        composeTestRule.setContent {
            BaglaParivarTheme {
                SmartNotebookStudioViewerDialog(
                    output = out,
                    language = AppLanguage.ENGLISH,
                    sources = listOf(sampleSource),
                    onDismiss = {},
                    onShareText = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Good report").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bad report").assertIsDisplayed()
        composeTestRule.onNodeWithTag("report_section_header_0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Gujarat has rich heritage.").assertIsDisplayed()

        // Collapse section 0
        composeTestRule.onNodeWithTag("report_section_header_0").performClick()
        composeTestRule.waitForIdle()
        assertTrue(SmartNotebookHelper.parseReportSections(
            "## Introduction\nBody A\n\n## Next\nBody B", "Intro"
        ).size == 2)
    }

    @Test
    fun comicsInfographicAndSlideDeckViewers_renderAndToggleModes() {
        val comicsJson = """
            {
              "storyTitle": "Lion Tale",
              "panels": [
                {"panelNumber": 1, "setting": "Gir Forest", "speaker": "Aarav", "dialogue": "Look at the lion!", "caption": "Morning safari."}
              ]
            }
        """.trimIndent()
        val infographicJson = """
            {
              "title": "Gir Stats",
              "subtitle": "Key metrics",
              "stats": [{"value": "674", "label": "Lions"}, {"value": "1412", "label": "Sq Km"}],
              "comparisons": [{"topic": "Habitat", "detail": "Dry deciduous forest"}],
              "keyTakeaway": "Conservation success story"
            }
        """.trimIndent()
        val slidesJson = """
            {
              "deckTitle": "Gir Deck",
              "slides": [
                {"title": "Title Slide", "subtitle": "Overview", "bullets": ["Point 1"], "takeaway": "Intro"},
                {"title": "Origins Flow", "subtitle": "Steps", "bullets": ["Step A", "Step B"], "takeaway": "Sequence"}
              ]
            }
        """.trimIndent()

        var activeOut by mutableStateOf(StudioOutput("cm_1", StudioToolType.COMICS, "Lion Tale", 1, comicsJson))
        composeTestRule.setContent {
            BaglaParivarTheme {
                SmartNotebookStudioViewerDialog(
                    output = activeOut,
                    language = AppLanguage.ENGLISH,
                    sources = listOf(sampleSource),
                    onDismiss = {},
                    onShareText = { _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("comic_panel_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_play_btn").assertIsDisplayed()

        // Switch to Infographic
        composeTestRule.runOnIdle {
            activeOut = StudioOutput("ig_1", StudioToolType.INFOGRAPHIC, "Gir Stats", 1, infographicJson)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("infographic_zoom_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("infographic_zoom_in_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("120%").assertIsDisplayed()

        // Switch to Slide Deck & toggle Play Slideshow
        composeTestRule.runOnIdle {
            activeOut = StudioOutput("sd_1", StudioToolType.SLIDE_DECK, "Gir Deck", 1, slidesJson)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slide_deck_vertical_list").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_play_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("slide_deck_slideshow_mode").assertIsDisplayed()
    }

    @Test
    fun sourceWorkbench_displaysGoldTagFoliosAndLiveTranslationProgress() {
        composeTestRule.setContent {
            BaglaParivarTheme {
                var src by remember { mutableStateOf(sampleSource) }
                SourceWorkbenchDialog(
                    source = src,
                    isGu = false,
                    dark = false,
                    onDismiss = {},
                    onTranslatePage = { idx, _, _, cb ->
                        val next = src.translatedPages.toMutableMap().apply { put(idx.toString(), "ગીર સિંહ અભયારણ્ય") }
                        src = src.copy(translatedPages = next)
                        cb(Result.success("ગીર સિંહ અભયારણ્ય"))
                    },
                    onSaveManualTranslation = { _, _, _, _ -> }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("source_workbench_gold_tag").assertIsDisplayed()
        composeTestRule.onNodeWithText("SOURCE WORKBENCH").assertIsDisplayed()
        composeTestRule.onNodeWithText("0 / 2 Pages").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workbench_translate_page_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1 / 2 Pages").assertIsDisplayed()
    }
}

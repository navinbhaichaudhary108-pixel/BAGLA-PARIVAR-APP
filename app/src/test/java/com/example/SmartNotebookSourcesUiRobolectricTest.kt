package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.ai.SmartNotebookAiEngine
import com.example.data.AppLanguage
import com.example.data.LocalEcosystemStore
import com.example.data.SmartNotebook
import com.example.data.SmartNotebookStore
import com.example.ui.screens.SmartNotebookWorkspaceScreen
import com.example.ui.theme.BaglaParivarTheme
import com.example.viewmodel.SmartNotebookViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SmartNotebookSourcesUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var appContext: Context

    @Before
    fun resetStores() {
        appContext = ApplicationProvider.getApplicationContext()
        appContext.getSharedPreferences("bagla_ecosystem_store", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun notebookLmSourcesLayout_tabsDropdownsModalSheetAndCreateNoteWork() {
        val notebookStore = SmartNotebookStore(appContext)
        val initialNotebook = SmartNotebook(
            id = "nb_ui_test_1",
            title = "",
            sources = emptyList()
        )
        notebookStore.saveNotebooks(listOf(initialNotebook))

        val aiEngine = SmartNotebookAiEngine(LocalEcosystemStore(appContext))
        val viewModel = SmartNotebookViewModel(notebookStore, aiEngine, appContext)
        viewModel.openNotebook("nb_ui_test_1")

        composeTestRule.setContent {
            BaglaParivarTheme {
                val state by viewModel.uiState.collectAsState()
                val nb = state.activeNotebook ?: initialNotebook
                SmartNotebookWorkspaceScreen(
                    notebook = nb,
                    language = AppLanguage.ENGLISH,
                    busy = state.busy,
                    busyLabel = state.busyLabel,
                    streamingReply = state.streamingReply,
                    viewModel = viewModel,
                    onOpenApiKeySettings = {},
                    onBackToHome = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Header controls and fallback title
        composeTestRule.onNodeWithTag("workspace_editable_title").assertIsDisplayed()
        composeTestRule.onNodeWithText("Untitled note...").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_new_note_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_share_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_overflow_btn").assertIsDisplayed()

        // 2. 3-tab segmented switcher
        composeTestRule.onNodeWithTag("workspace_tab_0").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sources").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_tab_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chat").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workspace_tab_2").assertIsDisplayed()
        composeTestRule.onNodeWithText("Studio").assertIsDisplayed()

        // 3. Action pills & Search bar with dual dropdowns
        composeTestRule.onNodeWithTag("sources_add_sources_pill_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sources_create_note_pill_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_research_search_box").assertIsDisplayed()
        composeTestRule.onNodeWithText("Search the web for new sources").assertIsDisplayed()

        // Switch Scope dropdown: Web -> Drive
        composeTestRule.onNodeWithTag("tab_scope_dropdown_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Best sources from the web").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your content from Google Drive").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_scope_opt_drive").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Search Drive for new sources").assertIsDisplayed()

        // Switch Research Mode dropdown: Fast Research -> Deep Research
        composeTestRule.onNodeWithTag("tab_mode_dropdown_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Great for quick results").assertIsDisplayed()
        composeTestRule.onNodeWithText("In-depth report and results").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tab_mode_opt_deep").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Deep Research").assertIsDisplayed()

        // 4. Create Note pill adds a custom note source & removes empty state
        composeTestRule.onNodeWithTag("sources_empty_state_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sources_create_note_pill_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_note_title_input").performTextInput("Field Study Notes")
        composeTestRule.onNodeWithTag("create_note_body_input").performTextInput("Important conservation points for Forest Guard exam.")
        composeTestRule.onNodeWithTag("create_note_save_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("sources_empty_state_card").assertDoesNotExist()
        composeTestRule.onNodeWithText("Sources (1)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sources_lazy_list").performScrollToNode(hasText("Field Study Notes", substring = true))
        composeTestRule.onNodeWithText("Field Study Notes", substring = true).assertIsDisplayed()

        // 5. "+ Add sources" pill opens modal bottom sheet with all 6 pills + dashed upload zone
        composeTestRule.onNodeWithTag("sources_lazy_list").performScrollToIndex(0)
        composeTestRule.onNodeWithTag("sources_add_sources_pill_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("add_sources_modal_sheet").assertExists()
        composeTestRule.onNodeWithText("Create Audio and Video Overviews from your documents").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_upload_files_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_websites_youtube_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_play_books_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_drive_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_textbooks_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_copied_text_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("modal_drag_drop_upload_zone").performScrollTo().assertIsDisplayed()

        // Open Play Books dialog from modal & add a source
        composeTestRule.onNodeWithTag("modal_play_books_btn").performScrollTo().performClick()
        composeTestRule.mainClock.advanceTimeBy(300)
        composeTestRule.onNodeWithTag("play_books_title_input").performTextInput("Gir Lion Ecology")
        composeTestRule.onNodeWithTag("play_books_notes_input").performTextInput("Asiatic lions inhabit Gir National Park in Gujarat.")
        composeTestRule.onNodeWithTag("play_books_save_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Sources (2)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sources_lazy_list").performScrollToNode(hasText("Gir Lion Ecology", substring = true))
        composeTestRule.onAllNodesWithText("Gir Lion Ecology", substring = true).onFirst().assertIsDisplayed()
        val finalSources = viewModel.uiState.value.activeNotebook?.sources.orEmpty()
        assertEquals(2, finalSources.size)
        assertTrue(finalSources.any { it.title == "Field Study Notes" })
        assertTrue(finalSources.any { it.title == "Gir Lion Ecology" })
    }
}

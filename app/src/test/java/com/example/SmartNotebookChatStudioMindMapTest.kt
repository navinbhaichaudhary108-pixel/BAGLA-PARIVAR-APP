package com.example

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.ai.SmartNotebookAiEngine
import com.example.data.AppLanguage
import com.example.data.LocalEcosystemStore
import com.example.data.NotebookChatMessage
import com.example.data.NotebookSource
import com.example.data.NotebookSourceType
import com.example.data.SmartNotebook
import com.example.data.SmartNotebookStore
import com.example.data.StudioOutput
import com.example.data.StudioToolType
import com.example.ui.components.SmartNotebookStudioViewerDialog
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
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class SmartNotebookChatStudioMindMapTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var appContext: Context

    @Before
    fun resetPrefs() {
        appContext = ApplicationProvider.getApplicationContext()
        appContext.getSharedPreferences("bagla_ecosystem_store", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun chatTab_summaryActionsStyleDialogAndDisclaimer_andStudioTab10Tools() {
        val notebookStore = SmartNotebookStore(appContext)
        val source = NotebookSource(
            id = "src_1",
            title = "Gir Wildlife Guide",
            type = NotebookSourceType.PDF,
            contentText = "Gir National Park is home to the **Asiatic Lion** and rich biodiversity."
        )
        val aiMsg = NotebookChatMessage(
            id = "m_ai_1",
            fromUser = false,
            text = "The **Asiatic Lion** lives exclusively in Gir, Gujarat."
        )
        val nb = SmartNotebook(
            id = "nb_cs_1",
            title = "Gir Ecology Study",
            sources = listOf(source),
            chatMessages = listOf(aiMsg),
            autoSummary = "This guide covers **Asiatic Lions** in Gujarat."
        )
        notebookStore.saveNotebooks(listOf(nb))

        val vm = SmartNotebookViewModel(notebookStore, SmartNotebookAiEngine(LocalEcosystemStore(appContext)), appContext)
        vm.openNotebook("nb_cs_1")

        composeTestRule.setContent {
            BaglaParivarTheme {
                val state by vm.uiState.collectAsState()
                val activeNb = state.activeNotebook ?: nb
                SmartNotebookWorkspaceScreen(
                    notebook = activeNb,
                    language = AppLanguage.ENGLISH,
                    busy = state.busy,
                    busyLabel = state.busyLabel,
                    streamingReply = state.streamingReply,
                    viewModel = vm,
                    onOpenApiKeySettings = {},
                    onBackToHome = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Opens on Chat tab when sources exist
        composeTestRule.onNodeWithTag("chat_source_summary_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_header_meta_subtitle", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("summary_pin_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("summary_copy_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("summary_thumbs_up_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("summary_thumbs_down_btn").assertIsDisplayed()
        composeTestRule.waitForIdle()
        assertEquals(1, vm.uiState.value.activeNotebook?.summaryFeedback)

        // Pin summary saves a new note source
        composeTestRule.onNodeWithTag("summary_pin_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(2, vm.uiState.value.activeNotebook?.sources?.size)

        // Floating input bar & disclaimer
        composeTestRule.onNodeWithTag("chat_floating_input_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ask a question or create something").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_source_counter_pill").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chat_disclaimer_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("Navin AI Notebook can make mistakes, so double-check it.").assertIsDisplayed()

        // Style settings dialog
        composeTestRule.onNodeWithTag("chat_style_settings_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("chat_style_opt_exam_tutor").performClick()
        composeTestRule.onNodeWithTag("chat_len_opt_short").performClick()
        composeTestRule.onNodeWithTag("chat_style_apply_btn").performClick()
        composeTestRule.waitForIdle()

        // Switch to Studio tab
        composeTestRule.onNodeWithTag("workspace_tab_2").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("studio_languages_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Create an Audio Overview in:").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_immersive_promo_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_immersive_try_btn").assertIsDisplayed()

        // Verify all 10 Studio tools exist in the grid
        val expectedTools = listOf(
            "audio", "slide_deck", "video", "mind_map", "reports",
            "flashcards", "quiz", "infographic", "sites", "comics"
        )
        expectedTools.forEach { t ->
            composeTestRule.onNodeWithTag("studio_lazy_list")
                .performScrollToNode(hasTestTag("studio_tool_$t"))
            composeTestRule.onNodeWithTag("studio_tool_$t").assertIsDisplayed()
        }

        // Empty state message
        composeTestRule.onNodeWithTag("studio_lazy_list")
            .performScrollToNode(hasTestTag("studio_empty_output_state"))
        composeTestRule.onNodeWithText("Things you create will land here").assertIsDisplayed()

        // Dismiss Immersive Audio promo banner
        composeTestRule.onNodeWithTag("studio_lazy_list")
            .performScrollToNode(hasTestTag("studio_immersive_promo_banner"))
        composeTestRule.onNodeWithTag("studio_immersive_dismiss_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.uiState.value.activeNotebook?.immersiveAudioPromoDismissed == true)
    }

    @Test
    fun interactiveMindMapViewer_expandCollapseZoomSourceBadgeAndFeedback() {
        val mindMapJson = """
            {
              "centralTopic": "Gir Conservation",
              "branches": [
                {"title": "Habitat", "children": ["Dry Deciduous", "Waterholes"]},
                {"title": "Wildlife", "children": ["Asiatic Lion", "Leopard"]}
              ]
            }
        """.trimIndent()
        val output = StudioOutput(
            id = "st_mm_1",
            toolType = StudioToolType.MIND_MAP,
            title = "Gir Mind Map",
            sourceCount = 1,
            payloadJson = mindMapJson
        )
        val notebookStore = SmartNotebookStore(appContext)
        val src = NotebookSource(
            id = "s1",
            title = "Gir Report PDF",
            type = NotebookSourceType.PDF,
            contentText = "Gir ecology facts"
        )
        val nb = SmartNotebook(
            id = "nb_mm_1",
            title = "Gir Notes",
            sources = listOf(src),
            studioOutputs = listOf(output)
        )
        notebookStore.saveNotebooks(listOf(nb))
        val vm = SmartNotebookViewModel(notebookStore, SmartNotebookAiEngine(LocalEcosystemStore(appContext)), appContext)
        vm.openNotebook("nb_mm_1")
        vm.openStudioOutput(output)

        composeTestRule.setContent {
            BaglaParivarTheme {
                val state by vm.uiState.collectAsState()
                val activeOut = state.activeStudioOutput ?: output
                SmartNotebookStudioViewerDialog(
                    output = activeOut,
                    language = AppLanguage.ENGLISH,
                    sources = listOf(src),
                    onDismiss = {},
                    onShareText = { _, _ -> },
                    onRegenerate = {},
                    onFeedbackChange = { r -> vm.setStudioOutputFeedback("nb_mm_1", activeOut.id, r) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("interactive_mind_map_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_back_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_share_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_fullscreen_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_regenerate_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_overflow_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("studio_viewer_close_btn").assertIsDisplayed()

        // Source badge
        composeTestRule.onNodeWithTag("mind_map_view_source_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("View 1 source").assertIsDisplayed()

        // Left floating controls
        composeTestRule.onNodeWithTag("mind_map_expand_collapse_all_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_zoom_in_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_zoom_out_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mind_map_download_btn").assertIsDisplayed()

        // Dynamic branch collapse & re-expand (via branch chevron)
        composeTestRule.onNodeWithTag("mind_map_leaf_0_0").assertExists()
        composeTestRule.onNodeWithTag("mind_map_branch_chevron_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mind_map_leaf_0_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mind_map_branch_chevron_0").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mind_map_leaf_0_0").assertExists()

        // Expand/Collapse All button on left floating panel
        composeTestRule.onNodeWithTag("mind_map_expand_collapse_all_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mind_map_leaf_0_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mind_map_expand_collapse_all_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mind_map_leaf_0_0").assertExists()

        // Bottom feedback pills persist rating
        composeTestRule.onNodeWithTag("mind_map_good_content_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, vm.uiState.value.activeNotebook?.studioOutputs?.first()?.feedback)

        composeTestRule.onNodeWithTag("mind_map_bad_content_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(-1, vm.uiState.value.activeNotebook?.studioOutputs?.first()?.feedback)

        // Fullscreen toggle
        composeTestRule.onNodeWithTag("mind_map_fullscreen_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mind_map_exit_fullscreen_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("View 1 source").onFirst().assertIsDisplayed()
    }
}

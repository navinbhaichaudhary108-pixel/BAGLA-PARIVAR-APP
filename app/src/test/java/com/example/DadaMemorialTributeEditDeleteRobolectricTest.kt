package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.LocalEcosystemStore
import com.example.ui.screens.DADA_MEMORIAL_TRIBUTE_CATEGORY
import com.example.ui.screens.DadaMemorialScreen
import com.example.ui.theme.BaglaParivarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DadaMemorialTributeEditDeleteRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var appContext: Context

    @Before
    fun resetPrefs() {
        appContext = ApplicationProvider.getApplicationContext()
        appContext.getSharedPreferences("bagla_parivar_ecosystem_store", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun tributeCards_editAndDelete_unlockedForNonAdmin_updatesCountAndPersists() {
        val store = LocalEcosystemStore(appContext)
        val initialTributes = listOf(
            CommunityRecord(
                id = "tribute_1",
                moduleType = "HERITAGE_STORY",
                category = DADA_MEMORIAL_TRIBUTE_CATEGORY,
                title = "નવીનભાઈ કાનાભાઈ ચૌધરી",
                gujaratiTitle = "નવીનભાઈ કાનાભાઈ ચૌધરી",
                subtitle = "પૌત્ર",
                eventDate = "2026-12-18",
                details = "દાદાના આશીર્વાદ સદા અમારી સાથે રહે. 🙏",
                createdBy = "other_user"
            ),
            CommunityRecord(
                id = "tribute_2",
                moduleType = "HERITAGE_STORY",
                category = DADA_MEMORIAL_TRIBUTE_CATEGORY,
                title = "રમેશભાઈ પટેલ",
                gujaratiTitle = "રમેશભાઈ પટેલ",
                subtitle = "પરિવારજન",
                eventDate = "2026-12-17",
                details = "સદાય સ્મરણમાં 💐",
                createdBy = "other_user"
            ),
            CommunityRecord(
                id = "tribute_3",
                moduleType = "HERITAGE_STORY",
                category = DADA_MEMORIAL_TRIBUTE_CATEGORY,
                title = "સીતાબેન",
                gujaratiTitle = "સીતાબેન",
                subtitle = "પરિવારજન",
                eventDate = "2026-12-16",
                details = "भावभीनी श्रद्धांजलि 🕯️",
                createdBy = "other_user"
            )
        )
        var recordsState by mutableStateOf(initialTributes)
        val savedIds = mutableListOf<String>()
        val deletedIds = mutableListOf<String>()

        composeTestRule.setContent {
            BaglaParivarTheme {
                DadaMemorialScreen(
                    language = AppLanguage.GUJARATI,
                    records = recordsState,
                    isAdmin = false,
                    currentUserId = "member_99",
                    currentUserName = "નવીનભાઈ",
                    onSaveRecord = { saved, done ->
                        savedIds.add(saved.id)
                        recordsState = recordsState.map { if (it.id == saved.id) saved else it }
                        done()
                    },
                    onDeleteRecord = { id ->
                        deletedIds.add(id)
                        recordsState = recordsState.filterNot { it.id == id }
                    },
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Verify initial message counter "૩ સંદેશ"
        composeTestRule.onNodeWithTag("dada_memorial_main_list")
            .performScrollToNode(hasTestTag("dada_tributes_count_text"))
        composeTestRule.onNodeWithText("૩ સંદેશ").assertIsDisplayed()

        // 2. Verify Edit and Delete buttons visible even when isAdmin = false
        composeTestRule.onNodeWithTag("dada_memorial_main_list")
            .performScrollToNode(hasTestTag("dada_tribute_card_tribute_1"))
        composeTestRule.onNodeWithTag("dada_tribute_edit_tribute_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dada_tribute_delete_tribute_1").assertIsDisplayed()

        // 3. Edit message card
        composeTestRule.onNodeWithTag("dada_tribute_edit_tribute_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dada_tribute_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dada_tribute_name_input").performTextClearance()
        composeTestRule.onNodeWithTag("dada_tribute_name_input").performTextInput("નવીનભાઈ ચૌધરી")
        composeTestRule.onNodeWithTag("dada_tribute_relation_input").performTextClearance()
        composeTestRule.onNodeWithTag("dada_tribute_relation_input").performTextInput("પૌત્ર & સંચાલક")
        composeTestRule.onNodeWithTag("dada_tribute_message_input").performTextClearance()
        composeTestRule.onNodeWithTag("dada_tribute_message_input").performTextInput("દાદા આપની સ્મૃતિ અમને હંમેશા પ્રેરણા આપે છે. 🙏💐")

        composeTestRule.onNodeWithTag("dada_tribute_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("સંદેશ સફળતાપૂર્વક અપડેટ થઈ ગયો.", ShadowToast.getTextOfLatestToast())
        assertTrue(savedIds.contains("tribute_1"))
        val override = store.loadCommunityRecordOverrides()["tribute_1"]
        assertEquals("નવીનભાઈ ચૌધરી", override?.gujaratiTitle)
        assertEquals("પૌત્ર & સંચાલક", override?.subtitle)
        assertEquals("દાદા આપની સ્મૃતિ અમને હંમેશા પ્રેરણા આપે છે. 🙏💐", override?.details)
        composeTestRule.onNodeWithText("નવીનભાઈ ચૌધરી").assertIsDisplayed()
        composeTestRule.onNodeWithText("દાદા આપની સ્મૃતિ અમને હંમેશા પ્રેરણા આપે છે. 🙏💐").assertIsDisplayed()

        // 4. Delete a tribute message with Gujarati confirmation dialog
        composeTestRule.onNodeWithTag("dada_memorial_main_list")
            .performScrollToNode(hasTestTag("dada_tribute_card_tribute_2"))
        composeTestRule.onNodeWithTag("dada_tribute_delete_tribute_2").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("સંદેશ ડીલીટ કરો").assertIsDisplayed()
        composeTestRule.onNodeWithText("શું તમે ખરેખર આ સ્મૃતિ સંદેશ ડીલીટ કરવા માંગો છો?").assertIsDisplayed()
        composeTestRule.onNodeWithText("રદ કરો").assertIsDisplayed()
        composeTestRule.onNodeWithText("હા, ડીલીટ કરો").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dada_tribute_confirm_delete_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("સંદેશ સફળતાપૂર્વક ડીલીટ થઈ ગયો.", ShadowToast.getTextOfLatestToast())
        assertTrue(deletedIds.contains("tribute_2"))
        assertTrue(store.loadDeletedCommunityRecordIds().contains("tribute_2"))

        // 5. Verify counter decreased from ૩ સંદેશ -> ૨ સંદેશ
        composeTestRule.onNodeWithTag("dada_memorial_main_list")
            .performScrollToNode(hasTestTag("dada_tributes_count_text"))
        composeTestRule.onNodeWithText("૨ સંદેશ").assertIsDisplayed()

        // 6. Verify quick prayer chips remain intact
        composeTestRule.onNodeWithTag("dada_memorial_main_list")
            .performScrollToNode(hasTestTag("dada_quick_chip_0"))
        composeTestRule.onNodeWithText("ॐ શાંતિ 🙏").assertIsDisplayed()
        composeTestRule.onNodeWithText("સદાય સ્મરણમાં 💐").assertIsDisplayed()
    }
}

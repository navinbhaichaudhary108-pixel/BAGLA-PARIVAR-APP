package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.LocalEcosystemStore
import com.example.domain.FamilyHeritageHelper
import com.example.ui.screens.HeritageAndBalGokulScreen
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
class HeritageCustomCategoriesRobolectricTest {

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
    fun heritageScreen_createCustomCategory_editCardIntoCustomCategory_renameAndDeleteCategory() {
        val store = LocalEcosystemStore(appContext)
        val initialElder = CommunityRecord(
            id = "heritage_dada_1",
            moduleType = "HERITAGE_STORY",
            category = FamilyHeritageHelper.CAT_ELDERS,
            title = "દાદાની જીવનગાથા",
            gujaratiTitle = "દાદાની જીવનગાથા",
            subtitle = "સ્વ. જગશીભાઈ ગોવદાભાઈ પટેલ",
            details = "પરિવારના મોભી અને પ્રેરણાસ્ત્રોત",
            location = "રાણેસરી"
        )
        store.saveCommunityRecords(listOf(initialElder))
        var recordsState by mutableStateOf(store.loadCommunityRecords())

        composeTestRule.setContent {
            BaglaParivarTheme {
                HeritageAndBalGokulScreen(
                    language = AppLanguage.GUJARATI,
                    records = recordsState,
                    members = emptyList(),
                    initialTab = 0,
                    isAdmin = false,
                    currentUserId = "member_1",
                    currentUserName = "સભ્ય",
                    onSaveRecord = { saved, done ->
                        val nextId = saved.id.ifBlank { "saved_${recordsState.size}" }
                        val rec = saved.copy(id = nextId)
                        recordsState = listOf(rec) + recordsState.filterNot { it.id == nextId }
                        store.saveCommunityRecords(recordsState)
                        done()
                    },
                    onDeleteRecord = {},
                    onOpenSarthiAi = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Scroll to filter bar and verify default chips are visible
        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasTestTag("heritage_category_chips"))
        composeTestRule.onNodeWithTag("heritage_cat_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heritage_category_chips")
            .performScrollToNode(hasTestTag("heritage_cat_${FamilyHeritageHelper.CAT_KULDEVI}"))
        composeTestRule.onNodeWithTag("heritage_cat_${FamilyHeritageHelper.CAT_KULDEVI}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heritage_category_chips")
            .performScrollToNode(hasTestTag("heritage_cat_${FamilyHeritageHelper.CAT_ELDERS}"))
        composeTestRule.onNodeWithTag("heritage_cat_${FamilyHeritageHelper.CAT_ELDERS}").assertIsDisplayed()

        // 2. Scroll to "+ કેટેગરી" pill and create a custom category
        composeTestRule.onNodeWithTag("heritage_category_chips")
            .performScrollToNode(hasTestTag("heritage_add_category_btn"))
        composeTestRule.onNodeWithTag("heritage_add_category_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heritage_category_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("heritage_category_emoji_input").performTextClearance()
        composeTestRule.onNodeWithTag("heritage_category_emoji_input").performTextInput("📖")
        composeTestRule.onNodeWithTag("heritage_category_name_input").performTextInput("મંદિર ઇતિહાસ")
        composeTestRule.onNodeWithTag("heritage_category_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("નવી કેટેગરી ઉમેરાઈ ગઈ!", ShadowToast.getTextOfLatestToast())
        val savedCategories = store.loadCustomHeritageCategories()
        assertEquals(1, savedCategories.size)
        val customCat = savedCategories.first()
        assertEquals("📖", customCat.emoji)
        assertEquals("મંદિર ઇતિહાસ", customCat.guLabel)

        // 3. Switch back to "બધા" to verify "+ નવો વારસો ઉમેરો" shows the new custom category
        composeTestRule.onNodeWithTag("heritage_category_chips")
            .performScrollToNode(hasTestTag("heritage_cat_all"))
        composeTestRule.onNodeWithTag("heritage_cat_all").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasTestTag("heritage_add_bottom_button"))
        composeTestRule.onNodeWithTag("heritage_add_bottom_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("heritage_dialog_cat_${customCat.code}")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("રદ કરો").performClick()
        composeTestRule.waitForIdle()

        // 4. Edit existing "દાદાની જીવનગાથા" card and assign it to the custom category
        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasTestTag("heritage_story_card_heritage_dada_1"))
        composeTestRule.onNodeWithTag("heritage_edit_heritage_dada_1").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("heritage_dialog_cat_${customCat.code}")
            .performScrollTo()
            .performClick()

        composeTestRule.onNodeWithTag("heritage_title_input").performScrollTo()
        composeTestRule.onNodeWithTag("heritage_title_input").performTextClearance()
        composeTestRule.onNodeWithTag("heritage_title_input").performTextInput("દાદાજીનું જીવનચરિત્ર")

        composeTestRule.onNodeWithTag("heritage_subtitle_input").performScrollTo()
        composeTestRule.onNodeWithTag("heritage_subtitle_input").performTextClearance()
        composeTestRule.onNodeWithTag("heritage_subtitle_input").performTextInput("સ્વ. જગશીભાઈ પટેલ")

        composeTestRule.onNodeWithTag("heritage_location_input").performScrollTo()
        composeTestRule.onNodeWithTag("heritage_location_input").performTextClearance()
        composeTestRule.onNodeWithTag("heritage_location_input").performTextInput("https://maps.google.com/?q=Ranesari")

        composeTestRule.onNodeWithTag("heritage_details_input").performScrollTo()
        composeTestRule.onNodeWithTag("heritage_details_input").performTextClearance()
        composeTestRule.onNodeWithTag("heritage_details_input").performTextInput("અપડેટ કરેલ પરિવારની જીવનગાથા.")

        composeTestRule.onNodeWithTag("heritage_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!", ShadowToast.getTextOfLatestToast())
        val updatedRec = recordsState.first { it.id == "heritage_dada_1" }
        assertEquals(customCat.code, updatedRec.category)
        assertEquals("દાદાજીનું જીવનચરિત્ર", updatedRec.gujaratiTitle)
        assertEquals("https://maps.google.com/?q=Ranesari", updatedRec.location)
        composeTestRule.onNodeWithText("📖 મંદિર ઇતિહાસ", substring = true).assertIsDisplayed()

        // 5. Long-press custom category chip to rename it
        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasTestTag("heritage_category_chips"))
        composeTestRule.onNodeWithTag("heritage_category_chips")
            .performScrollToNode(hasTestTag("heritage_cat_${customCat.code}"))
        composeTestRule.onNodeWithTag("heritage_cat_${customCat.code}")
            .performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heritage_category_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("heritage_category_name_input").performTextClearance()
        composeTestRule.onNodeWithTag("heritage_category_name_input").performTextInput("કુળ ઇતિહાસ")
        composeTestRule.onNodeWithTag("heritage_category_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("કેટેગરી સફળતાપૂર્વક અપડેટ થઈ ગઈ!", ShadowToast.getTextOfLatestToast())
        assertEquals("કુળ ઇતિહાસ", store.loadCustomHeritageCategories().first().guLabel)
        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasTestTag("heritage_story_card_heritage_dada_1"))
        composeTestRule.onNodeWithText("📖 કુળ ઇતિહાસ", substring = true).assertIsDisplayed()

        // 6. Long-press custom category chip again and delete it
        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasTestTag("heritage_category_chips"))
        composeTestRule.onNodeWithTag("heritage_category_chips")
            .performScrollToNode(hasTestTag("heritage_cat_${customCat.code}"))
        composeTestRule.onNodeWithTag("heritage_cat_${customCat.code}")
            .performTouchInput { longClick() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heritage_category_delete_btn").performScrollTo()
        composeTestRule.onNodeWithTag("heritage_category_delete_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heritage_confirm_delete_category_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("કેટેગરી ડીલીટ થઈ ગઈ.", ShadowToast.getTextOfLatestToast())
        assertTrue(store.loadCustomHeritageCategories().isEmpty())
        assertTrue(store.loadDeletedHeritageCategoryIds().contains(customCat.id))
        // After deleting the active category, the screen resets filter to "બધા" so the card remains visible
        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasText("દાદાજીનું જીવનચરિત્ર"))
        composeTestRule.onNodeWithText("દાદાજીનું જીવનચરિત્ર").assertIsDisplayed()
    }
}

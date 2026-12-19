package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.LocalEcosystemStore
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
class HeritageVarsoDeleteRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var appContext: Context

    @Before
    fun resetEcosystemPrefs() {
        appContext = ApplicationProvider.getApplicationContext()
        appContext.getSharedPreferences("bagla_ecosystem_store", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun varsoTab_deleteChamundaMaaHeroAndArchiveCard_persistsAcrossRestart() {
        val store = LocalEcosystemStore(appContext)
        val initialArchive = CommunityRecord(
            id = "heritage_story_1",
            moduleType = "HERITAGE_STORY",
            category = "TEMPLE",
            title = "Ranesari Temple History",
            gujaratiTitle = "રાણેસરી મંદિર ઇતિહાસ",
            subtitle = "જૂનો શિલાલેખ",
            details = "વર્ષ ૧૯૨૦ નો પારિવારિક ઇતિહાસ",
            location = "રાણેસરી",
            createdBy = "other_uid"
        )
        store.saveCommunityRecords(listOf(initialArchive))

        var recordsState by mutableStateOf(store.loadCommunityRecords())
        val deletedIds = mutableListOf<String>()
        var showScreen by mutableStateOf(true)

        composeTestRule.setContent {
            BaglaParivarTheme {
                if (showScreen) {
                    HeritageAndBalGokulScreen(
                        language = AppLanguage.GUJARATI,
                        records = recordsState,
                        members = emptyList(),
                        initialTab = 0,
                        isAdmin = false,
                        currentUserId = "bob_uid",
                        currentUserName = "બોબભાઈ",
                        onSaveRecord = { _, onDone -> onDone() },
                        onDeleteRecord = { id ->
                            deletedIds.add(id)
                            store.markCommunityRecordDeleted(id)
                            recordsState = store.loadCommunityRecords()
                        },
                        onOpenSarthiAi = {},
                        onBack = {}
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // 1. Pinned "ચામુંડા માઁ" hero card and its delete button are displayed even for non-admin
        composeTestRule.onNodeWithTag("pinned_kuldevi_golden_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("ચામુંડા માઁ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kuldevi_hero_delete_btn").assertIsDisplayed()

        // 2. Tap delete -> confirmation dialog appears with exact Gujarati title & message
        composeTestRule.onNodeWithTag("kuldevi_hero_delete_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("વિગત ડીલીટ કરો").assertIsDisplayed()
        composeTestRule.onNodeWithText("શું તમે ખરેખર \"ચામુંડા માઁ\" ને કાયમ માટે ડીલીટ કરવા માંગો છો?").assertIsDisplayed()

        // 3. Cancel keeps the card intact
        composeTestRule.onNodeWithTag("heritage_cancel_delete_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pinned_kuldevi_golden_banner").assertIsDisplayed()

        // 4. Confirm delete -> removes "ચામુંડા માઁ" immediately & shows success Toast
        composeTestRule.onNodeWithTag("kuldevi_hero_delete_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("heritage_confirm_delete_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pinned_kuldevi_golden_banner").assertDoesNotExist()
        composeTestRule.onNodeWithText("ચામુંડા માઁ").assertDoesNotExist()
        assertTrue(store.isKuldeviHeroDeleted())
        assertEquals("સફળતાપૂર્વક ડીલીટ થઈ ગયું.", ShadowToast.getTextOfLatestToast())

        // 5. Scroll to archive card & delete it as non-admin too
        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasTestTag("heritage_story_card_heritage_story_1"))
        composeTestRule.onNodeWithTag("heritage_delete_heritage_story_1").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("વિગત ડીલીટ કરો").assertIsDisplayed()
        composeTestRule.onNodeWithText("શું તમે ખરેખર \"રાણેસરી મંદિર ઇતિહાસ\" ને કાયમ માટે ડીલીટ કરવા માંગો છો?").assertIsDisplayed()

        composeTestRule.onNodeWithTag("heritage_confirm_delete_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("heritage_story_card_heritage_story_1").assertDoesNotExist()
        assertTrue("heritage_story_1" in deletedIds)
        assertTrue("heritage_story_1" in store.loadDeletedCommunityRecordIds())
        assertEquals("સફળતાપૂર્વક ડીલીટ થઈ ગયું.", ShadowToast.getTextOfLatestToast())

        // 6. Simulate app restart by recreating screen with freshly loaded store records
        showScreen = false
        composeTestRule.waitForIdle()
        recordsState = LocalEcosystemStore(appContext).loadCommunityRecords()
        showScreen = true
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pinned_kuldevi_golden_banner").assertDoesNotExist()
        composeTestRule.onNodeWithText("ચામુંડા માઁ").assertDoesNotExist()
        composeTestRule.onNodeWithTag("heritage_story_card_heritage_story_1").assertDoesNotExist()
    }
}

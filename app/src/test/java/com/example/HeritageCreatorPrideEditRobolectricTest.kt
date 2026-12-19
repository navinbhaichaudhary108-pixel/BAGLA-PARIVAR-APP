package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.data.LocalEcosystemStore
import com.example.domain.FamilyHeritageHelper
import com.example.domain.FamilyPrideMetadata
import com.example.domain.PrideDepartmentType
import com.example.domain.PrideStructuredInfo
import com.example.ui.screens.AppCreatorScreen
import com.example.ui.screens.FamilyPrideScreen
import com.example.ui.screens.HeritageAndBalGokulScreen
import com.example.ui.theme.BaglaParivarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class HeritageCreatorPrideEditRobolectricTest {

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
    fun heritageScreen_editKuldeviHeroAndArchiveCard_updatesImmediatelyAndPersists() {
        val store = LocalEcosystemStore(appContext)
        val initialArchive = CommunityRecord(
            id = "heritage_elder_1",
            moduleType = "HERITAGE_STORY",
            category = FamilyHeritageHelper.CAT_ELDERS,
            title = "દાદાજીની જીવનગાથા",
            gujaratiTitle = "દાદાજીની જીવનગાથા",
            subtitle = "સ્વ. જગશીભાઈ",
            details = "પ્રેરણાદાયી જીવન",
            location = "રાણેસરી"
        )
        store.saveCommunityRecords(listOf(initialArchive))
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

        // 1. Both Edit and Delete icons appear on Kuldevi Hero card even for non-admin
        composeTestRule.onNodeWithTag("kuldevi_hero_edit_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kuldevi_hero_delete_btn").assertIsDisplayed()

        // 2. Edit Kuldevi hero card
        composeTestRule.onNodeWithTag("kuldevi_hero_edit_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("kuldevi_hero_edit_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("kuldevi_edit_title_input").performTextClearance()
        composeTestRule.onNodeWithTag("kuldevi_edit_title_input").performTextInput("શ્રી ચામુંડા માતાજી ધામ")
        composeTestRule.onNodeWithTag("kuldevi_edit_gotra_input").performTextClearance()
        composeTestRule.onNodeWithTag("kuldevi_edit_gotra_input").performTextInput("બગલા ગોત્ર")
        composeTestRule.onNodeWithTag("kuldevi_edit_village_input").performTextClearance()
        composeTestRule.onNodeWithTag("kuldevi_edit_village_input").performTextInput("રાણેસરી ગામ")
        composeTestRule.onNodeWithTag("kuldevi_edit_details_input").performTextClearance()
        composeTestRule.onNodeWithTag("kuldevi_edit_details_input").performTextInput("નવી આરતી સમય: સવારે ૬ વાગ્યે")
        composeTestRule.onNodeWithTag("kuldevi_edit_maps_input").performTextClearance()
        composeTestRule.onNodeWithTag("kuldevi_edit_maps_input").performTextInput("https://maps.google.com/?q=Ranesari")

        composeTestRule.onNodeWithTag("kuldevi_hero_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!", ShadowToast.getTextOfLatestToast())
        composeTestRule.onNodeWithText("શ્રી ચામુંડા માતાજી ધામ").assertIsDisplayed()
        composeTestRule.onNodeWithText("બગલા ગોત્ર").assertIsDisplayed()
        composeTestRule.onNodeWithText("રાણેસરી ગામ").assertIsDisplayed()

        val savedHero = store.loadKuldeviHeroOverride()
        assertNotNull(savedHero)
        assertEquals("શ્રી ચામુંડા માતાજી ધામ", savedHero?.kuldeviName)
        assertEquals("https://maps.google.com/?q=Ranesari", savedHero?.mapsQueryOrUrl)

        // 3. Archive card Edit button is also visible for non-admin
        composeTestRule.onNodeWithTag("heritage_main_list")
            .performScrollToNode(hasTestTag("heritage_story_card_heritage_elder_1"))
        composeTestRule.onNodeWithTag("heritage_edit_heritage_elder_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("heritage_delete_heritage_elder_1").assertIsDisplayed()
    }

    @Test
    fun appCreatorScreen_editProfileAndPurpose_updatesUiAndPersists() {
        val store = LocalEcosystemStore(appContext)
        val syncedRecords = mutableListOf<CommunityRecord>()

        composeTestRule.setContent {
            BaglaParivarTheme {
                AppCreatorScreen(
                    language = AppLanguage.GUJARATI,
                    currentUserName = "નવીન ચૌધરી",
                    members = emptyList(),
                    familyProfiles = emptyList(),
                    onBack = {},
                    onSaveCreatorProfile = { syncedRecords.add(it) }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("app_creator_edit_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("creator_profile_card_edit_btn").assertIsDisplayed()

        composeTestRule.onNodeWithTag("app_creator_edit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("creator_edit_dialog").assertIsDisplayed()

        composeTestRule.onNodeWithTag("creator_edit_name_input").performScrollTo()
        composeTestRule.onNodeWithTag("creator_edit_name_input").performTextClearance()
        composeTestRule.onNodeWithTag("creator_edit_name_input").performTextInput("નવીનભાઈ ચૌધરી")

        composeTestRule.onNodeWithTag("creator_edit_location_input").performScrollTo()
        composeTestRule.onNodeWithTag("creator_edit_location_input").performTextClearance()
        composeTestRule.onNodeWithTag("creator_edit_location_input").performTextInput("ગીર સોમનાથ")

        composeTestRule.onNodeWithTag("creator_edit_purpose_input").performScrollTo()
        composeTestRule.onNodeWithTag("creator_edit_purpose_input").performTextClearance()
        composeTestRule.onNodeWithTag("creator_edit_purpose_input").performTextInput("પરિવારની એકતા અને વારસાનું જતન.")

        composeTestRule.onNodeWithTag("creator_edit_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!", ShadowToast.getTextOfLatestToast())
        composeTestRule.onNodeWithText("નવીનભાઈ ચૌધરી").assertIsDisplayed()
        composeTestRule.onNodeWithText("ફરજનું સ્થળ: ગીર સોમનાથ").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasText("પરિવારની એકતા અને વારસાનું જતન."))
        composeTestRule.onNodeWithText("પરિવારની એકતા અને વારસાનું જતન.").assertIsDisplayed()

        val saved = store.loadAppCreatorOverride()
        assertNotNull(saved)
        assertEquals("નવીનભાઈ ચૌધરી", saved?.name)
        assertEquals("ગીર સોમનાથ", saved?.workLocation)
        assertEquals("પરિવારની એકતા અને વારસાનું જતન.", saved?.purposeText)
        assertTrue(syncedRecords.isNotEmpty())
    }

    @Test
    fun familyPrideScreen_editAndPhotoRemoveUnlockedForNonAdmin() {
        val base = CommunityRecord(
            id = "pride_1",
            moduleType = "PRIDE_VIP",
            title = "Navinbhai Kanabhai Chaudhari",
            gujaratiTitle = "નવીનભાઈ કાનાભાઈ ચૌધરી",
            publicContact = "9876543210",
            whatsappNumber = "9876543210",
            photoUri = "content://media/external/images/123",
            status = "ACTIVE",
            verified = true
        )
        val initialRecord = FamilyPrideMetadata.applyToRecord(
            base,
            PrideStructuredInfo(
                departmentType = PrideDepartmentType.FOREST,
                displayDepartment = "ફોરેસ્ટ",
                degreeOrDesignation = "વનરક્ષક",
                nativeVillage = "રાણેસરી",
                postingLocation = "જૂનાગઢ",
                beat = "ગીર ઉત્તર",
                range = "સાસણ"
            )
        )
        var recordsState by mutableStateOf(listOf(initialRecord))
        val savedCallbacks = mutableListOf<CommunityRecord>()

        composeTestRule.setContent {
            BaglaParivarTheme {
                FamilyPrideScreen(
                    language = AppLanguage.GUJARATI,
                    records = recordsState,
                    isAdmin = false,
                    onSaveRecord = { saved, done ->
                        savedCallbacks.add(saved)
                        recordsState = listOf(saved)
                        done()
                    },
                    onDeleteRecord = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Edit and Delete buttons visible even when isAdmin = false
        composeTestRule.onNodeWithTag("pride_edit_pride_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pride_delete_pride_1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("pride_edit_pride_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("pride_add_edit_dialog").assertIsDisplayed()

        // Remove Photo button is shown for existing photoUri
        composeTestRule.onNodeWithTag("pride_dialog_photo_remove_btn").performScrollTo()
        composeTestRule.onNodeWithTag("pride_dialog_photo_remove_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pride_dialog_photo_remove_btn").performClick()

        // Update posting location and save
        composeTestRule.onNodeWithTag("pride_input_posting_location").performScrollTo()
        composeTestRule.onNodeWithTag("pride_input_posting_location").performTextClearance()
        composeTestRule.onNodeWithTag("pride_input_posting_location").performTextInput("ગાંધીનગર")

        composeTestRule.onNodeWithTag("pride_dialog_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals("માહિતી સફળતાપૂર્વક અપડેટ થઈ ગઈ!", ShadowToast.getTextOfLatestToast())
        assertEquals(1, savedCallbacks.size)
        assertEquals("", savedCallbacks.first().photoUri)
        val parsed = FamilyPrideMetadata.parse(savedCallbacks.first())
        assertEquals("ગાંધીનગર", parsed.postingLocation)
    }
}

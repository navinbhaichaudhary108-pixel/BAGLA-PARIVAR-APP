package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.AppLanguage
import com.example.data.CommunityRecord
import com.example.ui.screens.DADA_MEMORIAL_DONATION_CATEGORY
import com.example.ui.screens.DADA_MEMORIAL_PROFILE_CATEGORY
import com.example.ui.screens.DadaMemorialScreen
import com.example.ui.screens.normalizeDadaMemorialName
import com.example.ui.theme.BaglaParivarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DadaMemorialRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dadaMemorial_headerOmShantiAndDonationsFlow() {
        var savedDonation by mutableStateOf<CommunityRecord?>(null)
        val existingDonation = CommunityRecord(
            id = "don_1",
            moduleType = "HERITAGE_STORY",
            category = DADA_MEMORIAL_DONATION_CATEGORY,
            title = "નવીનભાઈ ચૌધરી",
            gujaratiTitle = "નવીનભાઈ ચૌધરી",
            subtitle = "ગૌશાળા નિભાવ ફંડ",
            details = "ગૌશાળા નિભાવ ફંડ",
            amountOrSeats = "₹૫,૧૦૧",
            eventDate = "2026-10-30",
            location = "રાણેસરી",
            createdBy = "uid_1"
        )

        val unspacedProfile = CommunityRecord(
            id = "dada_profile_1",
            moduleType = "HERITAGE_STORY",
            category = DADA_MEMORIAL_PROFILE_CATEGORY,
            title = "Jagshibhai Govdabhai Patel",
            gujaratiTitle = "સ્વ.જગશીભાઈ ગોવદાભાઈ પટેલ"
        )
        assertEquals("સ્વ. જગશીભાઈ ગોવદાભાઈ પટેલ", normalizeDadaMemorialName("સ્વ.જગશીભાઈ ગોવદાભાઈ પટેલ"))
        assertEquals("સ્વ. જગશીભાઈ ગોવદાભાઈ પટેલ", normalizeDadaMemorialName("સ્વ.  જગશીભાઈ ગોવદાભાઈ પટેલ"))

        composeTestRule.setContent {
            BaglaParivarTheme {
                DadaMemorialScreen(
                    language = AppLanguage.GUJARATI,
                    records = listOfNotNull(unspacedProfile, existingDonation, savedDonation),
                    isAdmin = false,
                    currentUserId = "uid_1",
                    currentUserName = "રમેશભાઈ પટેલ",
                    onSaveRecord = { rec, onDone ->
                        savedDonation = rec.copy(id = rec.id.ifBlank { "don_new_1" }, createdBy = "uid_1")
                        onDone()
                    },
                    onDeleteRecord = {},
                    onBack = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // 1. Top badge shows ONLY "🙏 ભાવભીની શ્રદ્ધાંજલિ", old subtitle is absent, and સ્વ. has a single space
        composeTestRule.onNodeWithText("🙏 ભાવભીની શ્રદ્ધાંજલિ").assertIsDisplayed()
        composeTestRule.onNodeWithText("🙏 ભાવભીની શ્રદ્ધાંજલિ • ॐ શાંતિ").assertDoesNotExist()
        composeTestRule.onNodeWithText("બગલા પરિવારના વડીલ આધારસ્તંભ").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dada_memorial_hero_name")
            .assertIsDisplayed()
            .assertTextEquals("સ્વ. જગશીભાઈ ગોવદાભાઈ પટેલ")

        // 2. Centered "॥ ૐ શાંતિ ॥" is shown directly beneath name
        composeTestRule.onNodeWithTag("dada_memorial_om_shanti_line").assertIsDisplayed()
        composeTestRule.onNodeWithText("॥ ૐ શાંતિ ॥").assertIsDisplayed()

        // 3. Switch to 4th tab "દાદાની યાદમાં દાન"
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("dada_memorial_tab_3"))
        composeTestRule.onNodeWithTag("dada_memorial_tab_3").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("dada_memorial_add_donation_btn"))
        composeTestRule.onNodeWithTag("dada_memorial_add_donation_btn")
            .assertIsDisplayed()
            .assertTextEquals("દાનની વિગત ઉમેરો")
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("dada_donation_card_don_1"))
        composeTestRule.onNodeWithTag("dada_donation_card_don_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("donation_edit_don_1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("donation_delete_don_1").assertIsDisplayed()

        // 4. Open Add Donation form, fill fields, and save
        composeTestRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasTestTag("dada_memorial_add_donation_btn"))
        composeTestRule.onNodeWithTag("dada_memorial_add_donation_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("donation_purpose_input").performTextInput("અન્નક્ષેત્ર સેવા")
        composeTestRule.onNodeWithTag("donation_amount_input").performTextInput("₹૧૧,૦૦૦")
        composeTestRule.onNodeWithTag("donation_save_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(DADA_MEMORIAL_DONATION_CATEGORY, savedDonation?.category)
        assertEquals("અન્નક્ષેત્ર સેવા", savedDonation?.details)
        assertEquals("₹૧૧,૦૦૦", savedDonation?.amountOrSeats)
    }
}

package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.SiblingEntry
import com.example.ui.components.UnifiedSiblingsCard
import com.example.ui.screens.MemberRegistrationDialog
import com.example.ui.theme.BaglaParivarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UnifiedSiblingsRegistrationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun registrationDialog_usesUnifiedSiblingsCardWithoutFourLegacyCardsAndSavesMultipleSiblings() {
        var savedMember: FamilyMember? = null
        val existingTreeBrother = FamilyMember(
            id = "mem_eb_1",
            fullName = "Mohanbhai Chaudhary",
            gujaratiName = "મોહનભાઈ ચૌધરી",
            gender = "MALE",
            generation = 2
        )

        composeTestRule.setContent {
            BaglaParivarTheme {
                MemberRegistrationDialog(
                    initial = null,
                    allMembers = listOf(existingTreeBrother),
                    language = AppLanguage.GUJARATI,
                    onDismiss = {},
                    onSave = { savedMember = it }
                )
            }
        }
        composeTestRule.waitForIdle()

        // Enter required Gujarati full name (First Father Surname)
        composeTestRule.onNodeWithTag("member_full_name_input").performScrollTo().performTextInput("નવીનભાઈ કાનાભાઈ ચૌધરી")

        // Legacy 4 separate sibling cards must NOT exist
        composeTestRule.onNodeWithTag("rel_elder_brother_open_picker").assertDoesNotExist()
        composeTestRule.onNodeWithTag("rel_younger_brother_open_picker").assertDoesNotExist()
        composeTestRule.onNodeWithTag("rel_elder_sister_open_picker").assertDoesNotExist()
        composeTestRule.onNodeWithTag("rel_younger_sister_open_picker").assertDoesNotExist()

        // Expand unified siblings toggle -> seeds 1 unified card + 1st row
        composeTestRule.onNodeWithTag("toggle_siblings_section_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("unified_siblings_card").assertExists()
        composeTestRule.onNodeWithTag("sibling_row_0").assertExists()

        // Fill row 0 as manual Elder Brother
        composeTestRule.onNodeWithTag("sibling_row_0_rel_elder_brother").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sibling_row_0_rel_younger_sister").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sibling_row_0_mode_manual").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sibling_row_0_manual_input").performScrollTo().performTextInput("કિશનભાઈ")

        // Add row 1 dynamically via "+ બીજા ભાઈ / બહેન ઉમેરો"
        composeTestRule.onNodeWithTag("add_another_sibling_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sibling_row_1").assertExists()

        // Select Younger Sister in row 1 & enter manual name
        composeTestRule.onNodeWithTag("sibling_row_1_rel_younger_sister").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sibling_row_1_mode_manual").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sibling_row_1_manual_input").performScrollTo().performTextInput("મીરાબેન")

        // Add row 2 and then remove row 2 via '×' button
        composeTestRule.onNodeWithTag("add_another_sibling_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sibling_row_2").assertExists()
        composeTestRule.onNodeWithTag("sibling_row_2_remove").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sibling_row_2").assertDoesNotExist()

        // Fixed bottom buttons remain intact and saving persists structured siblings list
        composeTestRule.onNodeWithTag("cancel_member_dialog_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("save_member_dialog_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        val saved = savedMember
        assertNotNull("Expected savedMember to be populated", saved)
        assertEquals(2, saved!!.siblings.size)
        assertEquals(SiblingEntry.RELATION_ELDER_BROTHER, saved.siblings[0].relation)
        assertEquals(SiblingEntry.MODE_MANUAL, saved.siblings[0].mode)
        assertEquals("કિશનભાઈ", saved.siblings[0].name)
        assertEquals(0, saved.siblings[0].orderIndex)
        assertEquals(SiblingEntry.RELATION_YOUNGER_SISTER, saved.siblings[1].relation)
        assertEquals("મીરાબેન", saved.siblings[1].name)
        assertEquals(1, saved.siblings[1].orderIndex)
    }

    @Test
    fun unifiedSiblingsCard_englishLabelsRenderFullRelationNamesWithoutTruncation() {
        composeTestRule.setContent {
            BaglaParivarTheme {
                UnifiedSiblingsCard(
                    siblings = listOf(SiblingEntry(relation = SiblingEntry.RELATION_ELDER_BROTHER)),
                    members = emptyList(),
                    language = AppLanguage.ENGLISH,
                    onSiblingsChange = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Elder Brother").assertIsDisplayed()
        composeTestRule.onNodeWithText("Younger Brother").assertIsDisplayed()
        composeTestRule.onNodeWithText("Elder Sister").assertIsDisplayed()
        composeTestRule.onNodeWithText("Younger Sister").assertIsDisplayed()
        composeTestRule.onNodeWithText("+ Add Another Sibling").assertIsDisplayed()
    }
}

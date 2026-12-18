package com.example

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.data.FamilyProfile
import com.example.ui.screens.DigitalIdCardScreen
import com.example.ui.theme.BaglaParivarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DigitalIdCardMemberIdTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun digitalIdCardDisplaysFullFourDigitYearMemberIdEverywhere() {
        val sampleMember = FamilyMember(
            id = "mem_govda_01",
            fullName = "Govadabhai Laljibhai Patel",
            gujaratiName = "ગોવદાભાઈ લાલજીભાઈ પટેલ",
            branchName = "ગોવદાભાઈ શાખા",
            generation = 1,
            gender = "MALE",
            bloodGroup = "O+",
            village = "રાણેસરી",
            city = "રાણેસરી",
            familyCode = "BF-0001",
            memberCode = "BPM-26-GLP-0006"
        )
        val familyProfile = FamilyProfile(
            id = "fam_1",
            familyCode = "BF-0001",
            familyName = "ગોવદાભાઈ પરિવાર",
            gujaratiFamilyName = "ગોવદાભાઈ પરિવાર"
        )

        composeTestRule.setContent {
            BaglaParivarTheme {
                DigitalIdCardScreen(
                    language = AppLanguage.GUJARATI,
                    members = listOf(sampleMember),
                    familyProfiles = listOf(familyProfile),
                    initialMemberId = sampleMember.id,
                    onBack = {}
                )
            }
        }

        // 1. Top Member Selector Dropdown
        composeTestRule.onNodeWithText("ગોવદાભાઈ શાખા • પેઢી ૧ • BPM-2026-GLP-0006").assertExists()

        // 2. ID Card Header Badge (Top-Right Tag)
        composeTestRule.onNodeWithText("Member ID: BPM-2026-GLP-0006").assertExists()

        // 3. ID Card Details (Member ID field) & Bottom Copy Card Widget (મેમ્બર ID)
        composeTestRule.onAllNodesWithText("BPM-2026-GLP-0006").assertCountEquals(2)

        // Ensure zero legacy 2-digit "BPM-26-GLP-0006" renders anywhere
        composeTestRule.onAllNodesWithText("BPM-26-GLP-0006", substring = true).assertCountEquals(0)
    }
}

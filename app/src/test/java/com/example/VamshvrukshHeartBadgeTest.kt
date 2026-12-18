package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.AppLanguage
import com.example.data.FamilyMember
import com.example.domain.TreeCoupleUnit
import com.example.ui.components.ClassicTopDownVisualTreeCanvas
import com.example.ui.components.CoupleTreeCard
import com.example.ui.theme.BaglaParivarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VamshvrukshHeartBadgeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleCoupleUnit(
        unitId: String = "couple_1",
        withChildren: Boolean = false
    ): TreeCoupleUnit {
        val husband = FamilyMember(
            id = "h1",
            fullName = "Kanabhai Chaudhary",
            gujaratiName = "કાનાભાઈ ચૌધરી",
            generation = 1,
            gender = "MALE",
            spouseId = "w1"
        )
        val wife = FamilyMember(
            id = "w1",
            fullName = "Gitaben Chaudhary",
            gujaratiName = "ગીતાબેન ચૌધરી",
            generation = 1,
            gender = "FEMALE",
            spouseId = "h1"
        )
        val childCouple = if (withChildren) {
            listOf(
                TreeCoupleUnit(
                    id = "couple_2",
                    primary = FamilyMember(
                        id = "h2",
                        fullName = "Navinbhai Chaudhary",
                        gujaratiName = "નવીનભાઈ ચૌધરી",
                        generation = 2,
                        gender = "MALE",
                        fatherId = "h1",
                        motherId = "w1",
                        spouseId = "w2"
                    ),
                    spouse = FamilyMember(
                        id = "w2",
                        fullName = "Rekhaben Chaudhary",
                        gujaratiName = "રેખાબેન ચૌધરી",
                        generation = 2,
                        gender = "FEMALE",
                        spouseId = "h2"
                    ),
                    generation = 2
                )
            )
        } else {
            emptyList()
        }
        return TreeCoupleUnit(
            id = unitId,
            primary = husband,
            spouse = wife,
            children = childCouple,
            generation = 1
        )
    }

    @Test
    fun verticalListCoupleCardShowsCenteredHeartBadge() {
        val couple = sampleCoupleUnit(unitId = "vert_1")
        composeTestRule.setContent {
            BaglaParivarTheme {
                CoupleTreeCard(
                    unit = couple,
                    language = AppLanguage.GUJARATI,
                    highlightedLineageIds = emptySet(),
                    onMemberClick = {},
                    fillFullWidth = true,
                    compactTreeNode = false
                )
            }
        }
        composeTestRule.onNodeWithTag("spouse_heart_badge_vert_1").assertIsDisplayed()
    }

    @Test
    fun horizontalTreeCoupleCardShowsHighlightedHeartBadge() {
        val couple = sampleCoupleUnit(unitId = "horiz_1")
        composeTestRule.setContent {
            BaglaParivarTheme(darkTheme = true) {
                CoupleTreeCard(
                    unit = couple,
                    language = AppLanguage.GUJARATI,
                    highlightedLineageIds = setOf("h1", "w1"),
                    onMemberClick = {},
                    fillFullWidth = false,
                    compactTreeNode = true
                )
            }
        }
        composeTestRule.onNodeWithTag("spouse_heart_badge_horiz_1").assertIsDisplayed()
    }

    @Test
    fun singleMemberCardDoesNotShowHeartBadge() {
        val singleUnit = TreeCoupleUnit(
            id = "single_1",
            primary = FamilyMember(
                id = "s1",
                fullName = "Single Member",
                gujaratiName = "એકલ સભ્ય",
                generation = 1,
                gender = "MALE"
            ),
            spouse = null,
            generation = 1
        )
        composeTestRule.setContent {
            BaglaParivarTheme {
                CoupleTreeCard(
                    unit = singleUnit,
                    language = AppLanguage.GUJARATI,
                    highlightedLineageIds = emptySet(),
                    onMemberClick = {},
                    fillFullWidth = true,
                    compactTreeNode = false
                )
            }
        }
        composeTestRule.onNodeWithTag("spouse_heart_badge_single_1").assertDoesNotExist()
    }

    @Test
    fun topDownVisualTreeRendersHeartBadgeForEveryCoupleBar() {
        val rootCouple = sampleCoupleUnit(unitId = "root_1", withChildren = true)
        composeTestRule.setContent {
            BaglaParivarTheme {
                ClassicTopDownVisualTreeCanvas(
                    roots = listOf(rootCouple),
                    language = AppLanguage.GUJARATI,
                    highlightedLineageIds = setOf("h1", "w1", "h2", "w2"),
                    onMemberClick = {},
                    isFullScreen = false,
                    onToggleFullScreen = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("spouse_heart_badge_topdown_0").assertExists()
        composeTestRule.onNodeWithTag("spouse_heart_badge_topdown_1").assertExists()
    }
}

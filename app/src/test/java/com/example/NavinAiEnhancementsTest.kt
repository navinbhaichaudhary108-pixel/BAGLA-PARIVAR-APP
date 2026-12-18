package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.example.ai.GeminiDirectClient
import com.example.data.ContributionVerificationStatus
import com.example.data.FundCampaign
import com.example.data.FundCampaignStatus
import com.example.data.FundContribution
import com.example.data.FundDashboardFilter
import com.example.data.FundExpense
import com.example.domain.FundraisingHelper
import com.example.ui.components.NavinAiBanyanEmblem
import com.example.ui.components.NavinAiNavBadgeIcon
import com.example.ui.screens.NavinAiWorkspaceMode
import com.example.ui.screens.NavinAiWorkspaceModeToggle
import com.example.ui.theme.BaglaParivarTheme
import com.example.viewmodel.SarthiAiViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NavinAiEnhancementsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun buildChatRequestBody_includesGoogleSearchToolWhenEnabled() {
        val body = GeminiDirectClient.buildChatRequestBody(
            systemInstruction = "Be helpful",
            history = emptyList(),
            userPrompt = "ગુજરાતની સરકારી યોજનાઓ જણાવો",
            enableGoogleSearch = true
        )
        val tools = body.optJSONArray("tools")
        assertNotNull("tools array must be present when enableGoogleSearch=true", tools)
        assertEquals(1, tools!!.length())
        assertTrue(tools.getJSONObject(0).has("googleSearch"))
    }

    @Test
    fun buildChatRequestBody_omitsToolsWhenSearchDisabled() {
        val body = GeminiDirectClient.buildChatRequestBody(
            systemInstruction = "Be helpful",
            history = emptyList(),
            userPrompt = "બગલા પરિવારના સભ્યો",
            enableGoogleSearch = false
        )
        assertFalse("tools must be omitted when enableGoogleSearch=false", body.has("tools"))
    }

    @Test
    fun extractGroundingMetadata_parsesSafeWebSourcesAndRejectsUnsafeSchemes() {
        val sampleChunk = """
            {
              "candidates": [
                {
                  "groundingMetadata": {
                    "webSearchQueries": ["Gujarat PMJAY scheme 2026"],
                    "groundingChunks": [
                      {"web": {"uri": "https://digitalgujarat.gov.in/schemes", "title": "Digital Gujarat"}},
                      {"web": {"uri": "javascript:alert(1)", "title": "Bad Link"}},
                      {"web": {"uri": "https://pmjay.gov.in/about", "title": "PM-JAY Official"}}
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val (sources, queries) = GeminiDirectClient.extractGroundingMetadataFromChunk(sampleChunk)
        assertEquals(2, sources.size)
        assertEquals("Digital Gujarat", sources[0].title)
        assertEquals("https://digitalgujarat.gov.in/schemes", sources[0].uri)
        assertEquals("PM-JAY Official", sources[1].title)
        assertEquals(listOf("Gujarat PMJAY scheme 2026"), queries)
    }

    @Test
    fun shouldEnableGoogleSearch_detectsLiveQueriesAndSkipsPureFamilyQueries() {
        assertTrue(SarthiAiViewModel.shouldEnableGoogleSearch("ગુજરાતની સરકારી યોજનાઓ કઈ છે?"))
        assertTrue(SarthiAiViewModel.shouldEnableGoogleSearch("આજનું હવામાન કેવું છે?"))
        assertTrue(SarthiAiViewModel.shouldEnableGoogleSearch("GPSC exam date 2026"))
        assertTrue(SarthiAiViewModel.shouldEnableGoogleSearch("PM Kisan yojana status"))

        assertFalse(SarthiAiViewModel.shouldEnableGoogleSearch("બગલા પરિવારના સભ્ય બતાવો"))
        assertFalse(SarthiAiViewModel.shouldEnableGoogleSearch("વંશવૃક્ષ બતાવો"))
        assertFalse(SarthiAiViewModel.shouldEnableGoogleSearch("જન્મદિવસ શુભેચ્છા લખો"))
        assertFalse(SarthiAiViewModel.shouldEnableGoogleSearch("સરકારી યોજના", hasAttachment = true))
    }

    @Test
    fun fundraisingHelper_computesSummaryAuditAndUpiCorrectly() {
        val c1 = FundCampaign(
            id = "fc_1",
            title = "મંદિર નિર્માણ ફાળો",
            targetAmount = 100_000L,
            collectedAmount = 25_000L,
            spentAmount = 5_000L,
            donorCount = 4,
            upiId = "bagla@okaxis",
            status = FundCampaignStatus.ACTIVE.name
        )
        val c2 = FundCampaign(
            id = "fc_2",
            title = "ગૌશાળા સહાય",
            targetAmount = 50_000L,
            collectedAmount = 50_000L,
            spentAmount = 48_000L,
            donorCount = 12,
            status = FundCampaignStatus.COMPLETED.name
        )
        val summary = FundraisingHelper.computeDashboardSummary(listOf(c1, c2))
        assertEquals(75_000L, summary.totalCollected)
        assertEquals(1, summary.activeCampaignsCount)
        assertEquals(16, summary.totalDonorsCount)

        assertEquals(1, FundraisingHelper.filterCampaigns(listOf(c1, c2), FundDashboardFilter.ACTIVE, emptySet()).size)
        assertEquals(1, FundraisingHelper.filterCampaigns(listOf(c1, c2), FundDashboardFilter.COMPLETED, emptySet()).size)
        assertEquals(1, FundraisingHelper.filterCampaigns(listOf(c1, c2), FundDashboardFilter.MY_CONTRIBUTIONS, setOf("fc_1")).size)

        assertEquals(25, FundraisingHelper.computeProgressPercent(25_000L, 100_000L))
        assertEquals(0.25f, FundraisingHelper.computeProgressFraction(25_000L, 100_000L), 0.001f)

        val contribs = listOf(
            FundContribution(id = "d1", amount = 1_100L, verificationStatus = ContributionVerificationStatus.VERIFIED.name),
            FundContribution(id = "d2", amount = 501L, verificationStatus = ContributionVerificationStatus.PENDING.name, anonymous = true)
        )
        val expenses = listOf(
            FundExpense(id = "e1", title = "સામગ્રી", amount = 400L)
        )
        val audit = FundraisingHelper.computeCampaignAuditTotals(contribs, expenses)
        assertEquals(1_601L, audit.totalCollected)
        assertEquals(1, audit.verifiedCount)
        assertEquals(1, audit.pendingCount)
        assertEquals(400L, audit.totalSpent)
        assertEquals(1_201L, audit.remainingBalance)
        assertEquals("ગુપ્ત દાતા", contribs[1].displayDonorName(isGu = true))

        val upiUri = FundraisingHelper.buildUpiPaymentUri("bagla@okaxis", "Bagla Parivar", 501L, "Seva")
        assertTrue(upiUri.startsWith("upi://pay?pa=bagla@okaxis"))
        assertTrue(upiUri.contains("am=501"))
    }

    @Test
    fun navinAiClassicEmblemAndNavigationIcons_renderWithoutError() {
        composeTestRule.setContent {
            BaglaParivarTheme {
                Column {
                    NavinAiBanyanEmblem(
                        size = 40.dp,
                        showGoldenLeafAccents = false,
                        contentDescriptionText = "Navin AI Header Logo",
                        modifier = Modifier.testTag("test_header_emblem")
                    )
                    NavinAiBanyanEmblem(
                        size = 72.dp,
                        showGoldenLeafAccents = true,
                        contentDescriptionText = "Navin AI Center Logo",
                        modifier = Modifier.testTag("test_center_emblem")
                    )
                    NavinAiNavBadgeIcon(
                        selected = true,
                        isDark = false,
                        modifier = Modifier.testTag("test_nav_active")
                    )
                    NavinAiNavBadgeIcon(
                        selected = false,
                        isDark = false,
                        modifier = Modifier.testTag("test_nav_inactive")
                    )
                    NavinAiWorkspaceModeToggle(
                        selectedMode = NavinAiWorkspaceMode.AGENT,
                        isGu = true,
                        isDark = false,
                        onSelectMode = {}
                    )
                }
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("test_header_emblem").assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_center_emblem").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Navin AI Header Logo").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Navin AI Center Logo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_nav_active").assertIsDisplayed()
        composeTestRule.onNodeWithTag("test_nav_inactive").assertIsDisplayed()
        composeTestRule.onNodeWithText("💬 સામાન્ય ચેટ").assertIsDisplayed()
        composeTestRule.onNodeWithText("સ્માર્ટ એજન્ટ").assertIsDisplayed()
    }
}

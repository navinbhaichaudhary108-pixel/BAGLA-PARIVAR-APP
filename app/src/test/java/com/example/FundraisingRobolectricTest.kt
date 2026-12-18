package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppLanguage
import com.example.data.FundraisingLocalStore
import com.example.ui.screens.FundraisingRootScreen
import com.example.ui.theme.BaglaParivarTheme
import com.example.viewmodel.FundraisingViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
class FundraisingRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var appContext: Context

    @Before
    fun clearStore() {
        appContext = ApplicationProvider.getApplicationContext()
        appContext.getSharedPreferences("bagla_fundraising_store", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun fundraising_createCampaign_contribute_verifyReceipt_and_addExpense() {
        val vm = FundraisingViewModel(
            appContext = appContext,
            uid = "admin_test",
            isLocalMode = true,
            isAdmin = true,
            repository = null,
            localStore = FundraisingLocalStore(appContext)
        )

        composeTestRule.setContent {
            BaglaParivarTheme {
                FundraisingRootScreen(
                    viewModel = vm,
                    language = AppLanguage.GUJARATI,
                    isAdmin = true,
                    currentUserName = "નવીનભાઈ ચૌધરી",
                    currentUserVillage = "રાણેસરી",
                    onBack = {}
                )
            }
        }

        // 1. Dashboard renders summary banner, all 4 filter chips, & empty state with single "+ નવું અભિયાન" button (FAB hidden)
        composeTestRule.onNodeWithTag("fundraising_summary_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fund_filter_all").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fund_filter_active").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fund_filter_completed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fund_filter_my_contributions").assertIsDisplayed()
        composeTestRule.onNodeWithTag("fundraising_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_campaign_fab").assertDoesNotExist()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("empty_add_campaign_btn"))
        composeTestRule.onNodeWithTag("empty_add_campaign_btn")
            .assertIsDisplayed()
            .assertTextEquals("+ નવું અભિયાન")

        // 2. Create campaign via empty state button; FAB appears once campaigns exist
        composeTestRule.onNodeWithTag("empty_add_campaign_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("campaign_title_input").performTextInput("મંદિર જીર્ણોદ્ધાર ફાળો")
        composeTestRule.onNodeWithTag("campaign_target_input").performScrollTo().performTextInput("50000")
        composeTestRule.onNodeWithTag("campaign_upi_input").performScrollTo().performTextInput("bagla@okaxis")
        composeTestRule.onNodeWithTag("campaign_save_btn").performClick()

        composeTestRule.waitForIdle()
        assertEquals("નવું ફાળો અભિયાન સફળતાપૂર્વક શરૂ થઈ ગયું!", ShadowToast.getTextOfLatestToast())
        assertNull(vm.uiState.value.errorMessage)
        composeTestRule.onNodeWithTag("add_campaign_fab")
            .assertIsDisplayed()
            .assertTextEquals("+ નવું અભિયાન")
        val createdCampaignId = vm.uiState.value.campaigns.first().id

        // 3. Contribute via 2-step bottom sheet
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("contribute_btn_$createdCampaignId"))
        composeTestRule.onNodeWithTag("contribute_btn_$createdCampaignId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("quick_amount_1100").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("contrib_next_step_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("contrib_donor_name_input").performScrollTo().performTextReplacement("રમેશભાઈ પટેલ")
        composeTestRule.onNodeWithTag("contrib_note_input").performScrollTo().performTextInput("દાદાની સ્મૃતિમાં")
        composeTestRule.onNodeWithTag("contrib_submit_btn").performScrollTo().performClick()

        composeTestRule.waitForIdle()

        // 4. Branded Digital Receipt Card appears after contribution submission
        composeTestRule.onNodeWithText("ડિજિટલ દાન રસીદ / આભાર કાર્ડ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("whatsapp_share_receipt_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("receipt_close_btn").performClick()

        composeTestRule.waitForIdle()

        // 5. Donors List tab shows donor & amount, then switch to Expenses & Audit tab
        val contribId = vm.uiState.value.contributionsByCampaign[createdCampaignId]!!.first().id
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("donor_card_$contribId"))
        composeTestRule.onNodeWithTag("donor_card_$contribId").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("રમેશભાઈ પટેલ").onFirst().assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("tab_expenses_audit"))
        composeTestRule.onNodeWithTag("tab_expenses_audit").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("add_expense_btn"))
        composeTestRule.onNodeWithTag("audit_totals_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_expense_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("expense_title_input").performTextInput("રંગરોગાન ખર્ચ")
        composeTestRule.onNodeWithTag("expense_amount_input").performScrollTo().performTextInput("300")
        composeTestRule.onNodeWithTag("expense_save_btn").performClick()

        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("expense_card_${vm.uiState.value.expensesByCampaign[createdCampaignId]!!.first().id}"))
        composeTestRule.onNodeWithText("રંગરોગાન ખર્ચ").assertIsDisplayed()
    }

    @Test
    fun fundraising_nonAdminCloudFallback_savesCampaignWithoutPermissionDeniedError() {
        val localStore = FundraisingLocalStore(appContext)
        val vm = FundraisingViewModel(
            appContext = appContext,
            uid = "",
            isLocalMode = false,
            isAdmin = false,
            repository = null,
            localStore = localStore
        )

        composeTestRule.setContent {
            BaglaParivarTheme {
                FundraisingRootScreen(
                    viewModel = vm,
                    language = AppLanguage.GUJARATI,
                    isAdmin = false,
                    currentUserName = "સભ્ય",
                    onBack = {}
                )
            }
        }

        // Non-admin user can launch campaign creation and save without any "પરવાનગી નથી" error
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("empty_add_campaign_btn"))
        composeTestRule.onNodeWithTag("empty_add_campaign_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("campaign_title_input").performTextInput("સમાજ ભવન ફાળો")
        composeTestRule.onNodeWithTag("campaign_target_input").performScrollTo().performTextInput("25000")
        composeTestRule.onNodeWithTag("campaign_save_btn").performClick()
        composeTestRule.waitForIdle()

        // Dialog closes immediately, toast confirms launch, campaign appears in UI & local persistent store
        composeTestRule.onNodeWithTag("campaign_dialog_error").assertDoesNotExist()
        assertEquals("નવું ફાળો અભિયાન સફળતાપૂર્વક શરૂ થઈ ગયું!", ShadowToast.getTextOfLatestToast())
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(1, vm.uiState.value.campaigns.size)
        assertEquals("સમાજ ભવન ફાળો", vm.uiState.value.campaigns.first().title)
        assertEquals(1, localStore.loadCampaigns().size)
        assertTrue(localStore.loadPendingCampaignIds().contains(vm.uiState.value.campaigns.first().id))
        composeTestRule.onNodeWithText("સમાજ ભવન ફાળો").assertIsDisplayed()
    }
}

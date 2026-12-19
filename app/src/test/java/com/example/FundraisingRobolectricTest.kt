package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.util.Base64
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
import com.example.data.ContributionVerificationStatus
import com.example.data.FundCampaign
import com.example.data.FundContribution
import com.example.data.FundraisingLocalStore
import com.example.domain.FundQrCodeExporter
import com.example.domain.FundraisingHelper
import com.example.ui.screens.FundraisingRootScreen
import com.example.ui.theme.BaglaParivarTheme
import com.example.viewmodel.FundraisingViewModel
import java.io.ByteArrayOutputStream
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

        // 3. Contribute via 2-step bottom sheet (Step 1: pay first notice + UPI button)
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("contribute_btn_$createdCampaignId"))
        composeTestRule.onNodeWithTag("contribute_btn_$createdCampaignId").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("contrib_step1_payment_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_amount_1100").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("launch_upi_app_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("contrib_next_step_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("contrib_step2_payment_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("contrib_donor_name_input").performScrollTo().performTextReplacement("રમેશભાઈ પટેલ")
        composeTestRule.onNodeWithTag("contrib_utr_input").performScrollTo().performTextInput("412345678901")
        composeTestRule.onNodeWithTag("contrib_note_input").performScrollTo().performTextInput("દાદાની સ્મૃતિમાં")
        composeTestRule.onNodeWithTag("contrib_submit_btn").performScrollTo().performClick()

        composeTestRule.waitForIdle()

        // New contribution MUST start as PENDING even for Admin, and confirmed total stays 0
        val createdContrib = vm.uiState.value.contributionsByCampaign[createdCampaignId]!!.first()
        val contribId = createdContrib.id
        assertEquals(ContributionVerificationStatus.PENDING.name, createdContrib.verificationStatus)
        assertEquals("412345678901", createdContrib.utrNumber)
        assertEquals(0L, vm.uiState.value.campaigns.first { it.id == createdCampaignId }.collectedAmount)
        assertEquals(0, vm.uiState.value.campaigns.first { it.id == createdCampaignId }.donorCount)

        // 4. Branded Digital Receipt Card appears showing Pending badge + UTR
        composeTestRule.onNodeWithText("ડિજિટલ દાન રસીદ / આભાર કાર્ડ").assertIsDisplayed()
        composeTestRule.onNodeWithTag("receipt_status_badge").assertTextEquals("⏳ ચકાસણી બાકી")
        composeTestRule.onNodeWithText("412345678901").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("whatsapp_share_receipt_btn").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("receipt_close_btn").performClick()

        composeTestRule.waitForIdle()

        // 5. Donors List tab shows donor, pending summary, UTR, then Admin verifies it
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("detail_pending_summary_pill"))
        composeTestRule.onNodeWithTag("detail_pending_summary_pill").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("donor_card_$contribId"))
        composeTestRule.onNodeWithTag("donor_card_$contribId").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("રમેશભાઈ પટેલ").onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithTag("donor_utr_$contribId").assertIsDisplayed()

        // Admin taps green checkmark to verify -> status becomes VERIFIED and confirmed total becomes 1100
        composeTestRule.onNodeWithTag("verify_contrib_btn_$contribId").performClick()
        composeTestRule.waitForIdle()
        assertEquals(
            ContributionVerificationStatus.VERIFIED.name,
            vm.uiState.value.contributionsByCampaign[createdCampaignId]!!.first().verificationStatus
        )
        assertEquals(1100L, vm.uiState.value.campaigns.first { it.id == createdCampaignId }.collectedAmount)
        assertEquals(1, vm.uiState.value.campaigns.first { it.id == createdCampaignId }.donorCount)

        // Switch to Expenses & Audit tab and verify single-plus "ખર્ચ ઉમેરો" button
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("tab_expenses_audit"))
        composeTestRule.onNodeWithTag("tab_expenses_audit").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("add_expense_btn"))
        composeTestRule.onNodeWithTag("audit_totals_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("add_expense_btn")
            .assertIsDisplayed()
            .assertTextEquals("ખર્ચ ઉમેરો")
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
    fun fundraising_auditTotals_upiUri_and_receiptText_handlePendingAndUtr() {
        val pending = FundContribution(
            id = "p1",
            amount = 501L,
            utrNumber = "UTR111222333",
            verificationStatus = ContributionVerificationStatus.PENDING.name
        )
        val verified = FundContribution(
            id = "v1",
            amount = 1100L,
            utrNumber = "UTR444555666",
            verificationStatus = ContributionVerificationStatus.VERIFIED.name
        )
        val audit = FundraisingHelper.computeCampaignAuditTotals(listOf(pending, verified), emptyList())
        assertEquals(1100L, audit.totalCollected)
        assertEquals(1100L, audit.verifiedTotal)
        assertEquals(501L, audit.pendingTotal)
        assertEquals(1, audit.verifiedCount)
        assertEquals(1, audit.pendingCount)
        assertEquals(1100L, audit.remainingBalance)

        // JSON round-trip preserves utrNumber
        val decoded = FundContribution.fromJson(pending.toJson())
        assertEquals("UTR111222333", decoded.utrNumber)

        // UPI URI format matches upi://pay?pa={upiId}&pn={campaignTitle}&am={amount}&cu=INR
        val uri = FundraisingHelper.buildUpiPaymentUri("bagla@okaxis", "Mandir Fund", 1100L)
        assertEquals("upi://pay?pa=bagla@okaxis&pn=Mandir%20Fund&am=1100&cu=INR", uri)

        // WhatsApp receipt includes UTR
        val waTextGu = FundraisingHelper.buildWhatsAppReceiptText(pending, "મંદિર ફાળો", true)
        assertTrue(waTextGu.contains("UTR111222333"))
        assertTrue(waTextGu.contains("⏳ ચકાસણી બાકી"))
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

    @Test
    fun fundraising_viewQrModal_showsActions_and_handlesMissingUpiAppAndDecode() {
        val sampleBmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.BLACK)
        }
        val baos = ByteArrayOutputStream()
        sampleBmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
        sampleBmp.recycle()
        val dataUri = "data:image/png;base64," + Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

        // Verify base64 QR decode + safe filename + share caption + UPI URI without amount
        val decoded = FundQrCodeExporter.decodeQrBitmap(appContext, dataUri)
        assertTrue(decoded != null && decoded.width == 16 && decoded.height == 16)
        decoded?.recycle()
        assertTrue(FundQrCodeExporter.buildSafeFileName("મંદિર નિર્માણ", 123L).endsWith("_123.png"))
        val caption = FundQrCodeExporter.buildQrShareCaption("મંદિર નિર્માણ", "bagla@okaxis", true)
        assertTrue(caption.contains("મંદિર નિર્માણ"))
        assertTrue(caption.contains("bagla@okaxis"))
        assertEquals(
            "upi://pay?pa=bagla@okaxis&pn=Mandir%20Nirman&cu=INR",
            FundraisingHelper.buildUpiPaymentUri("bagla@okaxis", "Mandir Nirman", 0L)
        )

        val localStore = FundraisingLocalStore(appContext)
        val campaign = FundCampaign(
            id = "fc_mandir_qr",
            title = "મંદિર નિર્માણ",
            targetAmount = 100000L,
            upiId = "bagla@okaxis",
            qrCodeUri = dataUri
        )
        localStore.saveCampaigns(listOf(campaign))

        val vm = FundraisingViewModel(
            appContext = appContext,
            uid = "member_test",
            isLocalMode = true,
            isAdmin = false,
            repository = null,
            localStore = localStore
        )
        vm.selectCampaign(campaign.id)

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

        // Open enhanced QR modal from "QR જુઓ" button
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("detail_view_qr_btn"))
        composeTestRule.onNodeWithTag("detail_view_qr_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("qr_payment_modal").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_modal_title").assertTextEquals("મંદિર નિર્માણ")
        composeTestRule.onNodeWithTag("qr_modal_image_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_modal_upi_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_modal_copy_upi_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("qr_modal_download_btn").performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("QR ડાઉનલોડ કરો")
        composeTestRule.onNodeWithTag("qr_modal_pay_upi_btn").performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("UPI થી પેમેન્ટ કરો")
        composeTestRule.onNodeWithTag("qr_modal_share_btn").performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("QR શેર કરો")

        // No UPI app installed in Robolectric -> exact Gujarati toast
        composeTestRule.onNodeWithTag("qr_modal_pay_upi_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals("ફોનમાં કોઈ UPI એપ મળી નથી", ShadowToast.getTextOfLatestToast())

        // Close modal
        composeTestRule.onNodeWithTag("qr_modal_close_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("qr_payment_modal").assertDoesNotExist()
    }
}

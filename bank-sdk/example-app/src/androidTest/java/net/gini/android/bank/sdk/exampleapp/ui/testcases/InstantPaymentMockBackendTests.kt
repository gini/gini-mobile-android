package net.gini.android.bank.sdk.exampleapp.ui.testcases

import net.gini.android.bank.sdk.exampleapp.ui.resources.CreditNoteFixtures
import net.gini.android.bank.sdk.exampleapp.ui.resources.InstantPaymentFixtures
import net.gini.android.bank.sdk.exampleapp.ui.screens.InstantPaymentScreen
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockBackend
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockInstantPayment
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The "Instant Payment disabled" half of the Xray folder "Instant Payment" (PP-3891), driven by
 * [UiTestMockBackend]. The enabled half runs against the real API in [InstantPaymentTests].
 *
 * | Xray | Document type | Test |
 * |---|---|---|
 * | PP-3024, PP-3025, PP-3032, PP-3033 | remittance slip / plain invoice | [test01_disabled_invoice_showsBlank] |
 * | PP-3026, PP-3029 | Return Assistant | [test02_disabled_returnAssistant_showsBlank] |
 * | PP-3027, PP-3028 | Skonto | [test03_disabled_skonto_showsBlank] |
 * | PP-3030, PP-3031 | Return Assistant + Skonto | [test04_disabled_returnAssistantSkonto_showsBlank] |
 * | PP-3036, PP-3037 | imported ("Open with") | [test05_disabled_openWith_showsBlank] |
 * | — (spec R6a) | the edited value reaches the feedback | [test06_editedValue_isSentInTransferSummary] |
 *
 * ## Why the mock, and what these tests do not prove
 *
 * The Instant Payment flag is a backend client-configuration flag; the example app's client has it
 * on, and a device cannot switch it off. On the client the flag only feeds an analytics user
 * property (`GiniCaptureFragment`): whether the Extractions screen shows a value depends only on
 * whether the backend sends an `instantPayment` extraction. These tests serve the flag **off** and
 * no `instantPayment` extraction — what the backend is assumed to send then (spec Q2, not yet
 * confirmed by the backend team) — and check that the client shows a blank, editable row and
 * leaves the key out of the transfer summary.
 *
 * So they prove the client side only. **The backend gate itself is not tested.** Each pair of Xray
 * keys ("instant payment present" / "not present" on the document) shares a test, because with the
 * flag off the backend response, and so the screen, is the same for both. The uploaded file only
 * gives the picker something to select; the mock never reads it.
 */
class InstantPaymentMockBackendTests : InstantPaymentTestBase() {

    /**
     * PP-3024, PP-3025, PP-3032, PP-3033: flag off, a remittance slip or plain invoice — with or
     * without the box. The row is blank and editable, and the transfer summary carries no
     * `instantPayment`. Matches Xray (client side; see the class KDoc).
     */
    @Test
    fun test01_disabled_invoice_showsBlank() {
        armDisabled(UiTestMockScenario.INVOICE)
        assertCase(ANY_IMAGE, Entry.IMAGE_UPLOAD, emptyList(), InstantPaymentScreen.BLANK)

        sendTransferSummary()
        val feedback = UiTestMockBackend.lastFeedbackExtractionValues
        assertNotNull("The SDK sent no feedback after the transfer summary", feedback)
        assertFalse(
            "A blank instant payment must not be sent, but the feedback had $feedback",
            feedback!!.containsKey(InstantPaymentScreen.INSTANT_PAYMENT)
        )
    }

    /** PP-3026, PP-3029: flag off, a Return Assistant invoice. Blank after the RA. Matches Xray. */
    @Test
    fun test02_disabled_returnAssistant_showsBlank() {
        armDisabled(UiTestMockScenario.RETURN_ASSISTANT)
        assertCase(ANY_IMAGE, Entry.IMAGE_UPLOAD, listOf(FlowScreen.RETURN_ASSISTANT), InstantPaymentScreen.BLANK)
    }

    /** PP-3027, PP-3028: flag off, a Skonto invoice. Blank after the Skonto screen. Matches Xray. */
    @Test
    fun test03_disabled_skonto_showsBlank() {
        armDisabled(UiTestMockScenario.SKONTO)
        assertCase(ANY_IMAGE, Entry.IMAGE_UPLOAD, listOf(FlowScreen.SKONTO), InstantPaymentScreen.BLANK)
    }

    /**
     * PP-3030, PP-3031: flag off, a Return Assistant + Skonto invoice. The SDK opens the RA with
     * its Skonto row — the mock's claimable discount, switched on — not the Skonto screen. Blank.
     * Matches Xray.
     */
    @Test
    fun test04_disabled_returnAssistantSkonto_showsBlank() {
        armDisabled(UiTestMockScenario.SKONTO_RETURN_ASSISTANT)
        assertCase(
            ANY_IMAGE,
            Entry.IMAGE_UPLOAD,
            listOf(FlowScreen.RETURN_ASSISTANT_WITH_SKONTO),
            InstantPaymentScreen.BLANK
        )
        assertTrue("The claimable Skonto discount must be switched on", returnAssistantSkontoOn == true)
    }

    /** PP-3036, PP-3037: flag off, a document opened from another app. Blank. Matches Xray. */
    @Test
    fun test05_disabled_openWith_showsBlank() {
        armDisabled(UiTestMockScenario.INVOICE)
        assertCase(
            InstantPaymentFixtures.REMITTANCE_SLIP_TICKED,
            Entry.OPEN_WITH,
            emptyList(),
            InstantPaymentScreen.BLANK
        )
    }

    /**
     * Spec R6a (no Xray key of its own; backs PP-3004): flag on, the backend sends `true`, the user
     * changes it to `false`, and the transfer summary reports `false`.
     */
    @Test
    fun test06_editedValue_isSentInTransferSummary() {
        armInstantPaymentMock(
            UiTestMockScenario.INVOICE,
            instantPaymentEnabled = true,
            instantPayment = UiTestMockInstantPayment.TRUE
        )
        assertCase(ANY_IMAGE, Entry.IMAGE_UPLOAD, emptyList(), InstantPaymentFixtures.TICKED)

        instantPaymentScreen.replaceInstantPayment(InstantPaymentFixtures.NOT_TICKED)
        sendTransferSummary()

        val feedback = UiTestMockBackend.lastFeedbackExtractionValues
        assertNotNull("The SDK sent no feedback after the transfer summary", feedback)
        assertEquals(
            "Feedback instantPayment, in $feedback",
            InstantPaymentFixtures.NOT_TICKED,
            feedback!![InstantPaymentScreen.INSTANT_PAYMENT]
        )
    }

    private fun armDisabled(scenario: UiTestMockScenario) = armInstantPaymentMock(
        scenario,
        instantPaymentEnabled = false,
        instantPayment = UiTestMockInstantPayment.ABSENT
    )

    /**
     * Taps "transfer summary" and waits until the Extractions screen has closed.
     * `ExtractionsActivity` sends the summary — which reaches the mock's `sendFeedback`
     * synchronously — before it finishes, so the feedback is recorded once the screen is gone.
     */
    private fun sendTransferSummary() {
        extractionScreen.clickTransferSummaryButton()
        assertTrue(
            "The Extractions screen did not close after the transfer summary",
            extractionScreen.waitForExtractionScreenToClose()
        )
    }

    private companion object {
        /** Something for the photo picker to select; the mock never looks at the bytes. */
        const val ANY_IMAGE = CreditNoteFixtures.PLAIN_INVOICE_ASSET
    }
}

package net.gini.android.bank.sdk.exampleapp.ui.testcases

import net.gini.android.bank.sdk.exampleapp.ui.resources.InstantPaymentFixtures
import net.gini.android.bank.sdk.exampleapp.ui.resources.InstantPaymentFixtures.NOT_TICKED
import net.gini.android.bank.sdk.exampleapp.ui.resources.InstantPaymentFixtures.TICKED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The "Instant Payment enabled" half of the Xray folder "Instant Payment", against the
 * **real** Gini API. The example app's client has the backend Instant Payment flag on, so the API
 * extracts `instantPayment` from each document, and the test checks the `instantPayment` row of the
 * Extractions screen (Xray's "Transfer Summary"). The disabled half, which needs the flag off, is
 * in [InstantPaymentMockBackendTests].
 *
 * | Document | Expected | Test |
 * |---|---|---|
 * | remittance slip, box ticked | `true` | [test01_remittanceSlip_ticked_showsTrue] |
 * | remittance slip, box empty | `false` | [test02_remittanceSlip_empty_showsFalse] |
 * | remittance slip without box | `false` | [test03_remittanceSlip_withoutBox_showsFalse] |
 * | plain invoice without box | `false` | [test04_plainInvoice_withoutBox_showsFalse] |
 * | RA, box ticked | `true` | [test05_returnAssistant_ticked_showsTrue] |
 * | RA, box empty | `false` | [test06_returnAssistant_empty_showsFalse] |
 * | RA without box | `false` | [test07_returnAssistant_withoutBox_showsFalse] |
 * | Skonto, instant | `true` | [test08_skonto_instant_showsTrue] |
 * | Skonto, not instant | `false` | [test09_skonto_notInstant_showsFalse] |
 * | Skonto without box | `false` | [test10_skonto_withoutBox_showsFalse] |
 * | RA + Skonto, box ticked | `true` | [test11_returnAssistantSkonto_ticked_showsTrue] |
 * | RA + Skonto without box | `false` | [test12_returnAssistantSkonto_withoutBox_showsFalse] |
 * | imported, box ticked | `true` | [test13_openWith_ticked_showsTrue] |
 * | imported, box empty | `false` | [test14_openWith_empty_showsFalse] |
 * | imported without box | `false` | [test15_openWith_withoutBox_showsFalse] |
 * | the field is editable | edit `true` → `false` | [test16_instantPaymentRow_isEditable] |
 *
 * "RA + Skonto, box empty" is not automated: no committed document with an empty box is read by
 * the API as RA + Skonto.
 *
 * ## Android differs from Xray
 * - **A document without the box shows `false`, not blank.** The API sends `instantPayment = false`
 *   whenever the flag is on and the box is missing. For a document without the box, some Xray
 *   cases expect blank and their twins expect `false`, for the same document type. These tests
 *   assert `false`.
 * - **"Take photo"** is replaced by an upload: on BrowserStack the camera only sees the device rack.
 * - **Skonto (test08, test09):** the documents' Skonto has expired, so the SDK first shows the
 *   "discount period has expired" dialog; the test dismisses it. test08's instant flag comes from
 *   the document's EPC QR code — QA's Skonto slip with a ticked box extracts `false`.
 *
 * The documents and their values are in [InstantPaymentFixtures].
 */
class InstantPaymentTests : InstantPaymentTestBase() {

    /** A remittance slip with the box ticked shows `true`. Matches Xray. */
    @Test
    fun test01_remittanceSlip_ticked_showsTrue() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_TICKED, Entry.PDF_UPLOAD, emptyList(), TICKED
    )

    /** A remittance slip with the box empty shows `false`. Matches Xray. */
    @Test
    fun test02_remittanceSlip_empty_showsFalse() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_EMPTY, Entry.IMAGE_UPLOAD, emptyList(), NOT_TICKED
    )

    /**
     * A remittance slip without the box shows `false`. Some Xray cases expect blank (see the class
     * KDoc).
     */
    @Test
    fun test03_remittanceSlip_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_WITHOUT_BOX, Entry.IMAGE_UPLOAD, emptyList(), NOT_TICKED
    )

    /** A plain invoice (no RA, no Skonto) without the box shows `false`. Matches Xray. */
    @Test
    fun test04_plainInvoice_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.PLAIN_INVOICE_WITHOUT_BOX, Entry.IMAGE_UPLOAD, emptyList(), NOT_TICKED
    )

    /** A Return Assistant invoice with the box ticked shows `true` after the RA. */
    @Test
    fun test05_returnAssistant_ticked_showsTrue() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_TICKED, Entry.IMAGE_UPLOAD, RA, TICKED
    )

    /** A Return Assistant invoice with the box empty shows `false`. */
    @Test
    fun test06_returnAssistant_empty_showsFalse() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_EMPTY, Entry.IMAGE_UPLOAD, RA, NOT_TICKED
    )

    /**
     * A Return Assistant invoice without the box shows `false`. Some Xray cases expect blank (see
     * the class KDoc).
     */
    @Test
    fun test07_returnAssistant_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_WITHOUT_BOX, Entry.IMAGE_UPLOAD, RA, NOT_TICKED
    )

    /** A Skonto invoice requesting an instant transfer shows `true` after the Skonto screen. */
    @Test
    fun test08_skonto_instant_showsTrue() = assertCase(
        InstantPaymentFixtures.SKONTO_INSTANT, Entry.IMAGE_UPLOAD, SKONTO, TICKED
    )

    /** The same Skonto invoice without instant payment shows `false`. */
    @Test
    fun test09_skonto_notInstant_showsFalse() = assertCase(
        InstantPaymentFixtures.SKONTO_NOT_INSTANT, Entry.IMAGE_UPLOAD, SKONTO, NOT_TICKED
    )

    /**
     * A Skonto invoice without the box shows `false`. Some Xray cases expect blank (see the class
     * KDoc).
     */
    @Test
    fun test10_skonto_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.SKONTO_WITHOUT_BOX, Entry.IMAGE_UPLOAD, SKONTO, NOT_TICKED
    )

    /**
     * An RA + Skonto invoice with the box ticked shows `true`. The API returns valid
     * `lineItems` for it only sometimes, so the route is the Return Assistant **with its Skonto
     * row**, or the standalone Skonto screen; either proves the discount was extracted.
     */
    @Test
    fun test11_returnAssistantSkonto_ticked_showsTrue() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_SKONTO_TICKED,
        Entry.PDF_UPLOAD,
        TICKED,
        RA_OR_SKONTO_DESCRIPTION,
        ::isRaOrSkonto
    )

    /**
     * An RA + Skonto invoice without the box shows `false`. Some Xray cases expect blank (see the
     * class KDoc). Route as in [test11_returnAssistantSkonto_ticked_showsTrue].
     */
    @Test
    fun test12_returnAssistantSkonto_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_SKONTO_WITHOUT_BOX,
        Entry.PDF_UPLOAD,
        NOT_TICKED,
        RA_OR_SKONTO_DESCRIPTION,
        ::isRaOrSkonto
    )

    /** A remittance slip with the box ticked, opened from another app, shows `true`. */
    @Test
    fun test13_openWith_ticked_showsTrue() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_TICKED, Entry.OPEN_WITH, emptyList(), TICKED
    )

    /** A remittance slip with the box empty, opened from another app, shows `false`. */
    @Test
    fun test14_openWith_empty_showsFalse() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_EMPTY, Entry.OPEN_WITH, emptyList(), NOT_TICKED
    )

    /**
     * A remittance slip without the box, opened from another app, shows `false`. Xray
     * expects blank (see the class KDoc).
     */
    @Test
    fun test15_openWith_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_WITHOUT_BOX, Entry.OPEN_WITH, emptyList(), NOT_TICKED
    )

    /**
     * The instant payment field is editable — enabled, and a new value replaces the
     * extracted `true`.
     */
    @Test
    fun test16_instantPaymentRow_isEditable() {
        assertCase(InstantPaymentFixtures.REMITTANCE_SLIP_TICKED, Entry.PDF_UPLOAD, emptyList(), TICKED)

        instantPaymentScreen.replaceInstantPayment(NOT_TICKED)

        val row = instantPaymentScreen.instantPaymentRow()
        assertEquals("The edited value must be shown", NOT_TICKED, row?.value)
        assertTrue("The row must stay editable", row?.isEditable == true)
    }

    private fun isRaOrSkonto(route: List<FlowScreen>): Boolean = route == RA_WITH_SKONTO || route == SKONTO

    private companion object {
        val RA = listOf(FlowScreen.RETURN_ASSISTANT)
        val RA_WITH_SKONTO = listOf(FlowScreen.RETURN_ASSISTANT_WITH_SKONTO)
        val SKONTO = listOf(FlowScreen.SKONTO)
        const val RA_OR_SKONTO_DESCRIPTION = "the Return Assistant with a Skonto row, or the Skonto screen"
    }
}

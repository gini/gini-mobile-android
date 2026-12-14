package net.gini.android.bank.sdk.exampleapp.ui.testcases

import net.gini.android.bank.sdk.exampleapp.ui.resources.InstantPaymentFixtures
import net.gini.android.bank.sdk.exampleapp.ui.resources.InstantPaymentFixtures.NOT_TICKED
import net.gini.android.bank.sdk.exampleapp.ui.resources.InstantPaymentFixtures.TICKED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The "Instant Payment enabled" half of the Xray folder "Instant Payment" (PP-3891), against the
 * **real** Gini API. The example app's client has the backend Instant Payment flag on, so the API
 * extracts `instantPayment` from each document, and the test checks the `instantPayment` row of the
 * Extractions screen (Xray's "Transfer Summary"). The disabled half, which needs the flag off, is
 * in [InstantPaymentMockBackendTests].
 *
 * | Xray | Document | Expected | Test |
 * |---|---|---|---|
 * | PP-1975, PP-3005 | remittance slip, box ticked | `true` | [test01_remittanceSlip_ticked_showsTrue] |
 * | PP-1976, PP-3006 | remittance slip, box empty | `false` | [test02_remittanceSlip_empty_showsFalse] |
 * | PP-1962, PP-1977, PP-3007 | remittance slip without box | `false` | [test03_remittanceSlip_withoutBox_showsFalse] |
 * | PP-3017 | plain invoice without box | `false` | [test04_plainInvoice_withoutBox_showsFalse] |
 * | PP-3008 | RA, box ticked | `true` | [test05_returnAssistant_ticked_showsTrue] |
 * | PP-3009 | RA, box empty | `false` | [test06_returnAssistant_empty_showsFalse] |
 * | PP-1965, PP-3010 | RA without box | `false` | [test07_returnAssistant_withoutBox_showsFalse] |
 * | PP-3011 | Skonto, instant | `true` | [test08_skonto_instant_showsTrue] |
 * | PP-3012 | Skonto, not instant | `false` | [test09_skonto_notInstant_showsFalse] |
 * | PP-1968, PP-3013 | Skonto without box | `false` | [test10_skonto_withoutBox_showsFalse] |
 * | PP-3014 | RA + Skonto, box ticked | `true` | [test11_returnAssistantSkonto_ticked_showsTrue] |
 * | PP-1971, PP-3016 | RA + Skonto without box | `false` | [test12_returnAssistantSkonto_withoutBox_showsFalse] |
 * | PP-3021 | imported, box ticked | `true` | [test13_openWith_ticked_showsTrue] |
 * | PP-3022 | imported, box empty | `false` | [test14_openWith_empty_showsFalse] |
 * | PP-3023 | imported without box | `false` | [test15_openWith_withoutBox_showsFalse] |
 * | PP-3004 | the field is editable | edit `true` → `false` | [test16_instantPaymentRow_isEditable] |
 *
 * PP-3015 (RA + Skonto, box empty) is not automated: no committed document with an empty box is
 * read by the API as RA + Skonto.
 *
 * ## Android differs from Xray
 * - **A document without the box shows `false`, not blank.** The API sends `instantPayment = false`
 *   whenever the flag is on and the box is missing. Xray expects blank in PP-1962, PP-1965,
 *   PP-1968, PP-1971, PP-1977 and PP-3023, but `false` in their twins PP-3007, PP-3010, PP-3013,
 *   PP-3016 and PP-3017. These tests assert `false`.
 * - **"Take photo"** is replaced by an upload: on BrowserStack the camera only sees the device rack.
 * - **Skonto (PP-3011, PP-3012):** the documents' Skonto has expired, so the SDK first shows the
 *   "discount period has expired" dialog; the test dismisses it. PP-3011's instant flag comes from
 *   the document's EPC QR code — QA's Skonto slip with a ticked box extracts `false`.
 *
 * The documents and their values are in [InstantPaymentFixtures].
 */
class InstantPaymentTests : InstantPaymentTestBase() {

    /** PP-1975, PP-3005: a remittance slip with the box ticked shows `true`. Matches Xray. */
    @Test
    fun test01_remittanceSlip_ticked_showsTrue() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_TICKED, Entry.PDF_UPLOAD, emptyList(), TICKED
    )

    /** PP-1976, PP-3006: a remittance slip with the box empty shows `false`. Matches Xray. */
    @Test
    fun test02_remittanceSlip_empty_showsFalse() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_EMPTY, Entry.IMAGE_UPLOAD, emptyList(), NOT_TICKED
    )

    /**
     * PP-1962, PP-1977, PP-3007: a remittance slip without the box shows `false`. Matches PP-3007;
     * PP-1962 and PP-1977 expect blank (see the class KDoc).
     */
    @Test
    fun test03_remittanceSlip_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_WITHOUT_BOX, Entry.IMAGE_UPLOAD, emptyList(), NOT_TICKED
    )

    /** PP-3017: a plain invoice (no RA, no Skonto) without the box shows `false`. Matches Xray. */
    @Test
    fun test04_plainInvoice_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.PLAIN_INVOICE_WITHOUT_BOX, Entry.IMAGE_UPLOAD, emptyList(), NOT_TICKED
    )

    /** PP-3008: a Return Assistant invoice with the box ticked shows `true` after the RA. */
    @Test
    fun test05_returnAssistant_ticked_showsTrue() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_TICKED, Entry.IMAGE_UPLOAD, RA, TICKED
    )

    /** PP-3009: a Return Assistant invoice with the box empty shows `false`. */
    @Test
    fun test06_returnAssistant_empty_showsFalse() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_EMPTY, Entry.IMAGE_UPLOAD, RA, NOT_TICKED
    )

    /**
     * PP-1965, PP-3010: a Return Assistant invoice without the box shows `false`. Matches PP-3010;
     * PP-1965 expects blank.
     */
    @Test
    fun test07_returnAssistant_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_WITHOUT_BOX, Entry.IMAGE_UPLOAD, RA, NOT_TICKED
    )

    /** PP-3011: a Skonto invoice requesting an instant transfer shows `true` after the Skonto screen. */
    @Test
    fun test08_skonto_instant_showsTrue() = assertCase(
        InstantPaymentFixtures.SKONTO_INSTANT, Entry.IMAGE_UPLOAD, SKONTO, TICKED
    )

    /** PP-3012: the same Skonto invoice without instant payment shows `false`. */
    @Test
    fun test09_skonto_notInstant_showsFalse() = assertCase(
        InstantPaymentFixtures.SKONTO_NOT_INSTANT, Entry.IMAGE_UPLOAD, SKONTO, NOT_TICKED
    )

    /**
     * PP-1968, PP-3013: a Skonto invoice without the box shows `false`. Matches PP-3013; PP-1968
     * expects blank.
     */
    @Test
    fun test10_skonto_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.SKONTO_WITHOUT_BOX, Entry.IMAGE_UPLOAD, SKONTO, NOT_TICKED
    )

    /**
     * PP-3014: an RA + Skonto invoice with the box ticked shows `true`. The API returns valid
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
     * PP-1971, PP-3016: an RA + Skonto invoice without the box shows `false`. Matches PP-3016;
     * PP-1971 expects blank. Route as in [test11_returnAssistantSkonto_ticked_showsTrue].
     */
    @Test
    fun test12_returnAssistantSkonto_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.RETURN_ASSISTANT_SKONTO_WITHOUT_BOX,
        Entry.PDF_UPLOAD,
        NOT_TICKED,
        RA_OR_SKONTO_DESCRIPTION,
        ::isRaOrSkonto
    )

    /** PP-3021: a remittance slip with the box ticked, opened from another app, shows `true`. */
    @Test
    fun test13_openWith_ticked_showsTrue() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_TICKED, Entry.OPEN_WITH, emptyList(), TICKED
    )

    /** PP-3022: a remittance slip with the box empty, opened from another app, shows `false`. */
    @Test
    fun test14_openWith_empty_showsFalse() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_EMPTY, Entry.OPEN_WITH, emptyList(), NOT_TICKED
    )

    /**
     * PP-3023: a remittance slip without the box, opened from another app, shows `false`. Xray
     * expects blank (see the class KDoc).
     */
    @Test
    fun test15_openWith_withoutBox_showsFalse() = assertCase(
        InstantPaymentFixtures.REMITTANCE_SLIP_WITHOUT_BOX, Entry.OPEN_WITH, emptyList(), NOT_TICKED
    )

    /**
     * PP-3004: the instant payment field is editable — enabled, and a new value replaces the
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

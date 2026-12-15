package net.gini.android.bank.sdk.exampleapp.ui.resources

/**
 * The documents of the Xray Instant Payment suite and the `instantPayment` value the
 * real Gini API extracts from each one for the example app's client, which has the backend
 * Instant Payment flag on.
 *
 * The documents are mocked invoices that QA prepared for these cases (originals in the team's
 * `instant-payment-invoices` folder), downscaled to JPEG where the PNG was over 2 MB. The values
 * were measured against the real API on Pixel 9 and Pixel 10 Pro (the Instant Payment spec in
 * `specs/`, "Phase 0 results"). Two facts from that run shape the suite:
 * - **A document without the "Echtzeitüberweisung" box comes back `false`, never without the
 *   key.** So the Extractions screen shows `false` for it, where several Xray cases expect blank.
 * - The Skonto documents print 2024/2025 dates, so the SDK shows the "discount period has expired"
 *   dialog before the Skonto screen.
 *
 * A failure that names a missing `lineItems`, `skontoDiscounts` or `instantPayment` for one of
 * these is the API changing, not the SDK — check the document against the API first.
 */
object InstantPaymentFixtures {

    /** A remittance slip (BARTH GmbH) with the box ticked. Extracts `true`; no RA, no Skonto. */
    const val REMITTANCE_SLIP_TICKED = "instant_payment_remslip_true.pdf"

    /** A remittance slip (Hilcona Feinkost) with the box present and empty. Extracts `false`. */
    const val REMITTANCE_SLIP_EMPTY = "instant_payment_remslip_false.jpeg"

    /**
     * A remittance slip without the box — the slip printed at the bottom of
     * [RETURN_ASSISTANT_WITHOUT_BOX], cropped so no line items remain. Extracts `false`.
     */
    const val REMITTANCE_SLIP_WITHOUT_BOX = "instant_payment_remslip_absent.jpeg"

    /** A Wish/Klarna invoice (line items → Return Assistant) whose slip has the box ticked. `true`. */
    const val RETURN_ASSISTANT_TICKED = "instant_payment_ra_true.jpeg"

    /** The same invoice with the box empty. Extracts `false`. */
    const val RETURN_ASSISTANT_EMPTY = "instant_payment_ra_false.jpeg"

    /** The original Wish/Klarna invoice, whose slip has no box. Extracts `false`. */
    const val RETURN_ASSISTANT_WITHOUT_BOX = "instant_payment_ra_absent.jpeg"

    /**
     * A Skonto invoice whose EPC QR code requests an instant transfer — the instant flag comes
     * from the QR code, not from a slip box. Extracts `true`. (QA's Skonto slip with a ticked box
     * extracts `false`, so it cannot drive this case.)
     */
    const val SKONTO_INSTANT = "instant_payment_skonto_qr_ip.jpeg"

    /** The same Skonto invoice with an EPC QR code without instant payment. Extracts `false`. */
    const val SKONTO_NOT_INSTANT = "instant_payment_skonto_qr_no_ip.jpeg"

    /**
     * A Klarna invoice with line items, a Skonto term and a slip with the box ticked. Extracts
     * `true`. The API does not always return valid `lineItems` for it, so the SDK opens either the
     * Return Assistant or (after the expired dialog) the Skonto screen.
     */
    const val RETURN_ASSISTANT_SKONTO_TICKED = "instant_payment_ra_skonto_true.pdf"

    /** A Klarna invoice with line items, a gift-card discount and Skonto, without the box. `false`. */
    const val RETURN_ASSISTANT_SKONTO_WITHOUT_BOX = "instant_payment_ra_skonto_absent.pdf"

    /** An existing plain invoice without the box: no RA, no Skonto. Extracts `false`. */
    const val PLAIN_INVOICE_WITHOUT_BOX = CreditNoteFixtures.PLAIN_INVOICE_ASSET

    /** An existing claimable Skonto invoice (2028) without the box. Extracts `false`. */
    const val SKONTO_WITHOUT_BOX = SkontoFixtures.VALID_ASSET

    /** The value the Extractions screen shows for a ticked box. */
    const val TICKED = "true"

    /** The value it shows for an empty box **and** for a document without one. */
    const val NOT_TICKED = "false"
}

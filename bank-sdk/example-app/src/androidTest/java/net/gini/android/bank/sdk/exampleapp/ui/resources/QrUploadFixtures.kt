package net.gini.android.bank.sdk.exampleapp.ui.resources

import java.math.BigDecimal

/**
 * The QR code fixtures of the Xray "QR Code" cases that reach the SDK as a file (PP-3509):
 * [QrUploadFixtures] names the assets, and [VALID_EUR]/[NOT_EUR] hold the payment data their QR
 * codes carry.
 *
 * Every `qr_*` asset is rendered by `src/androidTest/scripts/fixtures/gen_qr_fixtures.py`: one A4
 * page with the QR code and the caption "TESTDATEN - PP-3509 - keine echte Rechnung", saved as PNG
 * and as PDF. The values here must match that script. The caption carries no IBAN, amount or name,
 * so every extracted payment field comes from the QR code.
 *
 * All of it is test data: made-up recipients and the public sample IBANs of the GiroCode and Swiss
 * QR bill documentation.
 */
object QrUploadFixtures {

    /** The name prefix every generated QR fixture shares. */
    const val ASSET_PREFIX = "qr_"

    /** GiroCode (EPC069-12) payment QR code in EUR. */
    const val VALID_EUR_PDF = "qr_valid_eur.pdf"
    const val VALID_EUR_PNG = "qr_valid_eur.png"

    /** GiroCode layout, but malformed: wrong IBAN check digits and an empty recipient. */
    const val INVALID_PDF = "qr_invalid.pdf"
    const val INVALID_PNG = "qr_invalid.png"

    /** Swiss QR bill (SPC 0200) in CHF. */
    const val NOT_EUR_PDF = "qr_not_eur.pdf"
    const val NOT_EUR_PNG = "qr_not_eur.png"

    /** eps e-payment QR code (`epspayment://` URL, the format `EPSPaymentParser` reads). */
    const val EPS_PDF = "qr_eps.pdf"
    const val EPS_PNG = "qr_eps.png"

    /** A QR code with plain text and no payment data. */
    const val NO_PAYMENT_DATA_PDF = "qr_no_payment_data.pdf"
    const val NO_PAYMENT_DATA_PNG = "qr_no_payment_data.png"

    /** No QR code, irrelevant content; the existing fixtures `NoResultsTests` uses. */
    const val IRRELEVANT_PDF = "test-pdf-no-results.pdf"
    const val IRRELEVANT_PNG = "image-no-result.png"

    const val PDF_MIME_TYPE = "application/pdf"
    const val PNG_MIME_TYPE = "image/png"

    /**
     * Payment data a QR fixture carries.
     *
     * Empty strings and a null [amount] mean the extraction screen must show that field empty.
     *
     * @param amount null when the extraction screen must show no amount
     * @param purpose the QR code's remittance text. The Xray cases call it "Reference"; the Gini
     *   API returns it as `paymentPurpose` and leaves `paymentReference` empty (seen on
     *   BrowserStack 2026-12-10 for both GiroCode and the Swiss QR bill).
     */
    data class QrPayment(
        val iban: String,
        val recipient: String,
        val amount: BigDecimal?,
        val purpose: String
    )

    /** What `qr_valid_eur` encodes. */
    val VALID_EUR = QrPayment(
        iban = "DE02120300000000202051",
        recipient = "Gini Testdaten GmbH",
        amount = BigDecimal("12.34"),
        purpose = "PP-3509 Testdaten"
    )

    /**
     * What the extraction screen shows for `qr_invalid`. The QR code is a GiroCode with wrong IBAN
     * check digits and an empty recipient; the Gini API drops the invalid IBAN and still returns
     * the amount and the purpose, so the extraction screen opens with IBAN and recipient empty
     * (seen on BrowserStack 2026-12-10). The Xray cases PP-2677/PP-2679 expect the No Results
     * screen instead.
     */
    val INVALID = QrPayment(
        iban = "",
        recipient = "",
        amount = BigDecimal("12.34"),
        purpose = "PP-3509 Testdaten"
    )

    /**
     * What `qr_not_eur` encodes. The QR code holds 12.34 CHF, but the backend drops
     * `amountToPay` for a currency other than EUR (PP-2732), so no amount is expected.
     */
    val NOT_EUR = QrPayment(
        iban = "CH9300762011623852957",
        recipient = "Gini Testdaten AG",
        amount = null,
        purpose = "PP-3509 Testdaten"
    )
}

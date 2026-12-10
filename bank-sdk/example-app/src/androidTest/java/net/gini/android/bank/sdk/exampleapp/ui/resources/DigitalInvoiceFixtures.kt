package net.gini.android.bank.sdk.exampleapp.ui.resources

import java.math.BigDecimal

/**
 * Fixture data for the Return Assistant (digital invoice) tests on [RA_ASSET] (PP-4163).
 *
 * Read from the rendered page of `Testrechnung-RA-1.pdf` (Klarna / ZOETOP, a scan, analysed
 * by the real backend):
 *
 * | Position | Qty | Price |
 * |---|---|---|
 * | Jeans mit Riss, geradem Beinschnitt ohne Tasche | 1 | 19,00 |
 * | T-Shirt mit gerollten Ärmeln und Buchstaben Grafik | 1 | 5,99 |
 * | Transportversicherung | 1 | 1,99 |
 * | Versandkosten (add-on, "Other charges") | – | 4,50 |
 * | Gesamtsumme | | 31,48 |
 *
 * The constants below are what the API **extracts** from that page, measured on BrowserStack
 * (build 57b22947, Pixel 9 and Pixel 10 Pro): only the two articles come back as `lineItems`;
 * "Transportversicherung" (1,99) is folded into the "Other charges" add-on together with
 * "Versandkosten" (4,50), which therefore reads 6,49. The total is unchanged at 31,48. A test that
 * compares against them prints everything it read on failure.
 */
object DigitalInvoiceFixtures {

    const val RA_ASSET = "Testrechnung-RA-1.pdf"

    /**
     * A stable substring of each extracted line item's description, in printed order. Substrings
     * rather than full names because the OCR'd description of a scan may differ in punctuation.
     * "Transportversicherung" is not among them: the API returns it as part of the add-on.
     */
    val RA_LINE_ITEM_MARKERS = listOf("Jeans", "T-Shirt")

    /** The quantity printed for every position, including the first one. */
    const val RA_LINE_ITEM_QUANTITY = 1

    /** The "Other charges" add-on: "Transportversicherung" 1,99 + "Versandkosten" 4,50. */
    val RA_OTHER_CHARGES: BigDecimal = BigDecimal("6.49")

    /** "Gesamtsumme": 19,00 + 5,99 + 1,99 + 4,50. */
    val RA_TOTAL: BigDecimal = BigDecimal("31.48")
}

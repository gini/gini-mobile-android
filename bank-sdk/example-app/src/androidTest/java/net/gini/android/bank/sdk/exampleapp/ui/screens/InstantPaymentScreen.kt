package net.gini.android.bank.sdk.exampleapp.ui.screens

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue

/**
 * The `instantPayment` row of the example app's Extractions screen — the "Transfer Summary" of the
 * Xray Instant Payment cases (PP-3891). Built on [ExtractionScreen], which it only reads.
 *
 * `ExtractionsActivity` always shows an `instantPayment` row for a SEPA result: it is one of the
 * seven fields of `editableSpecificExtractions`, and a missing one is added with the value `""`.
 * So "blank" in Xray is the value `""`, never a missing row, and the row is always editable.
 */
class InstantPaymentScreen(private val extractionScreen: ExtractionScreen = ExtractionScreen()) {

    /** The `instantPayment` row, or `null` when the list has none (never the case for SEPA). */
    fun instantPaymentRow(): ExtractionScreen.ExtractionRow? =
        extractionScreen.readAllExtractionRows()[INSTANT_PAYMENT]

    /**
     * Asserts that the row shows exactly [expected] (`"true"`, `"false"` or `""` for blank) and is
     * editable. [document] names the fixture in the failure message, together with every row on
     * screen, so an API change can be told from an SDK regression.
     */
    fun assertInstantPayment(expected: String, document: String) {
        assertTrue(
            "The Extractions screen did not appear for $document",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        val rows = extractionScreen.readAllExtractionRows()
        val row = rows[INSTANT_PAYMENT]
        assertNotNull("No '$INSTANT_PAYMENT' row for $document. Rows: $rows", row)
        assertEquals(
            "Unexpected '$INSTANT_PAYMENT' value for $document. Rows: $rows",
            expected,
            row!!.value
        )
        assertTrue("The '$INSTANT_PAYMENT' row must be editable for $document", row.isEditable)
    }

    /** Replaces the row's value, as a user typing into it would. */
    fun replaceInstantPayment(value: String) {
        extractionScreen.replaceExtractionFieldValue(INSTANT_PAYMENT, value)
    }

    companion object {
        /** The extraction key, which `ExtractionsAdapter` also uses as the row's label. */
        const val INSTANT_PAYMENT = "instantPayment"

        /** What Xray calls a "blank" instant payment field. */
        const val BLANK = ""
    }
}

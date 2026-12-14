package net.gini.android.bank.sdk.exampleapp.ui.resources

import net.gini.android.bank.sdk.exampleapp.ui.screens.ExtractionScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.NoResultScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import java.math.BigDecimal

/**
 * The two results the QR file cases of PP-3509 end in, shared by `QrUploadTests` and
 * `QrOpenWithTests`: the extraction screen with the QR code's payment data, or the No Results
 * screen of an imported document.
 */
object QrResultAssertions {

    private const val IBAN = "iban"
    private const val RECIPIENT = "paymentRecipient"
    private const val AMOUNT = "amountToPay"
    private const val PURPOSE = "paymentPurpose"

    /**
     * Asserts that the extraction screen shows [expected]: IBAN, recipient and purpose equal the
     * fixture's values, and the amount equals it too. All four rows must be shown; a field the
     * fixture leaves empty (an empty string, or a null [QrUploadFixtures.QrPayment.amount]) must be
     * shown as an empty row.
     *
     * The Xray cases name the fields "IBAN, Recipient, Amount, Reference". Their "Reference" is the
     * QR code's remittance text, which the Gini API returns as `paymentPurpose`;
     * `paymentReference` stays empty for these QR codes, so it is not asserted.
     *
     * All rows are read once ([ExtractionScreen.readAllExtractionRows]), so a failure lists every
     * row that was on screen.
     */
    fun assertExtractions(expected: QrUploadFixtures.QrPayment, context: String) {
        val extractionScreen = ExtractionScreen()
        assertTrue(
            "$context: the extraction screen did not appear.",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        val rows = extractionScreen.readAllExtractionRows()
        val expectedText = mapOf(IBAN to expected.iban, RECIPIENT to expected.recipient, PURPOSE to expected.purpose)
        // All four rows must be on screen, also those the fixture expects empty: otherwise a
        // missing row would read as an empty value below and pass.
        ExtractionRowExpectations.assertRows(
            rows,
            expectedText.keys + AMOUNT,
            requireFilled = false,
            requireEditable = false,
            context = context
        )
        val onScreen = rows.mapValues { it.value.value }
        expectedText.forEach { (key, value) ->
            val shown = rows[key]?.value.orEmpty().trim().let { if (key == IBAN) it.replace(" ", "") else it }
            assertEquals("$context: $key. Rows: $onScreen", value, shown)
        }
        val amount = rows[AMOUNT]?.value.orEmpty()
        if (expected.amount == null) {
            assertTrue("$context: amountToPay must be empty, was '$amount'. Rows: $onScreen", amount.isBlank())
        } else {
            assertAmount(expected.amount, amount, "$context. Rows: $onScreen")
        }
    }

    private fun assertAmount(expected: BigDecimal, onScreen: String, context: String) {
        val actual = runCatching { AmountText.parse(onScreen) }.getOrElse {
            fail("$context: amountToPay '$onScreen' is not a number.")
            return
        }
        assertEquals("$context: amountToPay '$onScreen'", 0, expected.compareTo(actual))
    }

    /**
     * Asserts the No Results screen of an imported document: its title and the Enter manually
     * button are shown, and Retake images is not — that button exists only for camera-sourced
     * documents (`NoResultsFragmentImpl.shouldAllowRetakeImages`).
     */
    fun assertImportNoResults(context: String) {
        val noResultScreen = NoResultScreen()
        if (!noResultScreen.waitForNoResultScreen(net.gini.android.capture.R.string.gc_title_no_results)) {
            val extractionScreen = ExtractionScreen()
            if (extractionScreen.isExtractionScreenDisplayedNow()) {
                val rows = extractionScreen.readAllExtractionRows().mapValues { it.value.value }
                fail("$context: expected the No Results screen, but the extraction screen opened. Rows: $rows")
            }
            fail("$context: the No Results screen did not appear.")
        }
        assertTrue(
            "$context: No Results title",
            noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_title_no_results)
        )
        assertTrue(
            "$context: Enter manually button",
            noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_noresults_enter_manually)
        )
        assertFalse(
            "$context: an imported document must not offer Retake images",
            noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_noresults_retake_images)
        )
    }
}

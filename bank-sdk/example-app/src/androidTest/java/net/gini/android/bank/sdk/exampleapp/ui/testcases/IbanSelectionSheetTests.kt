package net.gini.android.bank.sdk.exampleapp.ui.testcases

import androidx.test.platform.app.InstrumentationRegistry
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocaleRule
import net.gini.android.bank.sdk.exampleapp.ui.screens.FraudWarningScreen
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockFraudData
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Rule
import org.junit.Test
import net.gini.android.capture.R as CaptureR

/**
 * The IBAN selection sheet that "Proceed anyway" opens on the fraud prevention warning
 * (PP-3970), driven by [net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockBackend].
 * Portrait, light mode.
 *
 * Xray test cases covered:
 *
 * | Xray       | What                                                   | Test |
 * |------------|--------------------------------------------------------|------|
 * | TC-026/027 | sheet content, QR-vs-printed                           | [test1_selectionContentQrVsPrinted] |
 * | PP-4026    | English content, combined; none preselected            | [test2_selectionContentCombined] |
 * | TC-028     | back closes only the sheet, the warning stays          | [test3_backClosesOnlyTheSelection] |
 * | PP-4029    | "Continue" unchosen: error, rows marked invalid        | [test4_continueWithoutSelectionShowsError] |
 * | TC-030     | QR code IBAN chosen: iban = QR code IBAN, bic kept     | [test5_selectQrIbanKeepsBic] |
 * | TC-031     | printed IBAN chosen: iban = printed IBAN, bic empty    | [test6_selectPrintedIbanClearsBic] |
 * | PP-4027    | sheet content in German, combined; no IBAN preselected | [test7_german_selectionContentCombined] |
 * | PP-4028    | the back gesture closes only the sheet                 | [test8_backGestureClosesOnlyTheSelection] |
 * | PP-4028    | a swipe down closes only the sheet                     | [test9_swipeDownClosesOnlyTheSelection] |
 *
 * PP-4026, PP-4028 and PP-4029 are the Xray keys of TC-027, TC-028 and TC-029, so
 * [test3_backClosesOnlyTheSelection] is the back-key part of PP-4028.
 * The landscape + dark counterparts of PP-4026 and PP-4027 are in [FraudWarningLandscapeTests].
 *
 * What the choice does comes from `ChosenIbanExtractions.apply`: the QR code IBAN equals the
 * backend's `iban`, so the extractions are handed on unchanged; any other IBAN replaces `iban`
 * and removes `bic`, which belongs to the backend's IBAN. The example app re-adds a missing
 * `bic` as an empty row, so "bic empty" is checked as an empty value.
 *
 * ## Gestures (PP-4028)
 *
 * The back gesture is an edge swipe from the left edge at mid-height. It is the system back
 * gesture only with gesture navigation, so [test8_backGestureClosesOnlyTheSelection] is skipped on
 * a device with button navigation; the back key ([test3_backClosesOnlyTheSelection]) runs
 * everywhere. The swipe down starts on the sheet's drag handle, not at the top of the screen
 * (the status bar). It is a phone gesture: on a tablet the selection is a dialog without one, so
 * [test9_swipeDownClosesOnlyTheSelection] is skipped there.
 *
 * Tests that name a language set it with [AppLocaleRule] and `@AppLocale` (Android 13+, skipped
 * below) and resolve the expected texts in that language only.
 */
class IbanSelectionSheetTests : FraudWarningTestBase() {

    /** Wraps the activity rule, so the app is launched already in the test's language. */
    @get:Rule(order = Int.MIN_VALUE + 1)
    val appLocaleRule = AppLocaleRule()

    /** TC-026: the QR code IBAN and the printed IBAN with their labels, no country hints. */
    @Test
    fun test1_selectionContentQrVsPrinted() {
        openSelection(UiTestMockScenario.FRAUD_QR_MISMATCH, FraudWarningScreen.Type.QR_VS_PRINTED)

        assertEquals(
            "IBAN selection is missing texts",
            emptyList<String>(),
            ibanSelection.missingTexts(
                ibanSelection.expectedTexts(
                    qrIban = UiTestMockFraudData.QR_IBAN,
                    printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN)
                )
            )
        )
    }

    /**
     * PP-4026 (TC-027), in English: in the combined case each IBAN also carries its country hint,
     * and no IBAN is chosen when the sheet opens.
     */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test2_selectionContentCombined() {
        assertLanguageReady(english, selectionKeyTexts)
        openSelection(UiTestMockScenario.FRAUD_COMBINED, FraudWarningScreen.Type.COMBINED)

        assertSelectionTextsAndNoPreselection(
            ibanSelection.expectedTexts(
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = english,
                hintCountryCodes = COMBINED_HINT_COUNTRIES
            ),
            ibans = COMBINED_IBANS,
            what = "English IBAN selection"
        )
    }

    /** TC-028: back closes the selection and returns to the warning, which stays open. */
    @Test
    fun test3_backClosesOnlyTheSelection() {
        openSelection(UiTestMockScenario.FRAUD_QR_MISMATCH, FraudWarningScreen.Type.QR_VS_PRINTED)

        ibanSelection.pressBack()

        assertTrue("IBAN selection did not close on back", ibanSelection.waitForSheetGone())
        assertTrue(
            "Fraud warning must stay open after the selection closed",
            fraudWarning.waitForWarning(FraudWarningScreen.Type.QR_VS_PRINTED, ELEMENT_TIMEOUT)
        )
        assertFalse(
            "Extraction screen must not open",
            extractionScreen.isExtractionScreenDisplayedNow()
        )
    }

    /**
     * PP-4029 (TC-029): "Continue" with no IBAN chosen shows the error and keeps the sheet open,
     * and every IBAN row is marked invalid with the error message — the accessible counterpart of
     * the red rows (`semantics { error(...) }` → `isContentInvalid` / `error`). The rows are not
     * marked before "Continue".
     */
    @Test
    fun test4_continueWithoutSelectionShowsError() {
        openSelection(UiTestMockScenario.FRAUD_QR_MISMATCH, FraudWarningScreen.Type.QR_VS_PRINTED)
        assertTrue(
            "IBAN rows not found in the accessibility tree",
            waitUntil(ELEMENT_TIMEOUT) { ibanSelection.rowErrorStates(QR_VS_PRINTED_IBANS).all { it.found } }
        )
        ibanSelection.rowErrorStates(QR_VS_PRINTED_IBANS).forEach { row ->
            assertFalse("IBAN row ${row.iban} must not be invalid before Continue", row.isContentInvalid)
        }

        assertTrue("\"Continue\" not found", ibanSelection.clickContinue())

        assertTrue("Selection error did not appear", ibanSelection.waitForError())
        assertTrue("IBAN selection must stay open", ibanSelection.isSheetDisplayed())
        assertFalse(
            "Extraction screen must not open",
            extractionScreen.isExtractionScreenDisplayedNow()
        )
        assertEveryRowMarkedAsError(QR_VS_PRINTED_IBANS)
    }

    /** TC-030: the QR code IBAN is the backend's IBAN, so iban and bic are handed on as they are. */
    @Test
    fun test5_selectQrIbanKeepsBic() {
        openSelection(UiTestMockScenario.FRAUD_QR_MISMATCH, FraudWarningScreen.Type.QR_VS_PRINTED)

        chooseAndContinue(UiTestMockFraudData.QR_IBAN)

        assertEquals(
            "iban must be the QR code IBAN",
            UiTestMockFraudData.QR_IBAN,
            extractionScreen.extractionFieldValue("iban")
        )
        assertEquals(
            "bic must be kept for the QR code IBAN",
            UiTestMockFraudData.QR_BIC,
            extractionScreen.extractionFieldValue("bic")
        )
    }

    /** TC-031: a printed IBAN replaces iban, and the QR code IBAN's bic is removed. */
    @Test
    fun test6_selectPrintedIbanClearsBic() {
        openSelection(UiTestMockScenario.FRAUD_QR_MISMATCH, FraudWarningScreen.Type.QR_VS_PRINTED)

        chooseAndContinue(UiTestMockFraudData.PRINTED_IBAN)

        assertEquals(
            "iban must be the chosen printed IBAN",
            UiTestMockFraudData.PRINTED_IBAN,
            extractionScreen.extractionFieldValue("iban")
        )
        assertTrue(
            "bic must be empty after choosing a printed IBAN",
            extractionScreen.extractionFieldValue("bic").isNullOrEmpty()
        )
    }

    /**
     * PP-4027: the combined selection in German — title, labels, both IBANs with their German
     * country hints, footnote and "Weiter" — with no IBAN chosen when the sheet opens.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test7_german_selectionContentCombined() {
        assertLanguageReady(german, warningKeyTexts(FraudWarningScreen.Type.COMBINED) + selectionKeyTexts)
        openSelection(UiTestMockScenario.FRAUD_COMBINED, FraudWarningScreen.Type.COMBINED)

        assertSelectionTextsAndNoPreselection(
            ibanSelection.expectedTexts(
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = german,
                hintCountryCodes = COMBINED_HINT_COUNTRIES
            ),
            ibans = COMBINED_IBANS,
            what = "German IBAN selection"
        )
    }

    /**
     * PP-4028 (TC-028): the system back gesture — an edge swipe from the left at mid-height —
     * closes the selection and returns to the warning, which stays open. Skipped with button
     * navigation (see the class KDoc).
     */
    @Test
    fun test8_backGestureClosesOnlyTheSelection() {
        assumeGestureNavigation()
        openSelection(UiTestMockScenario.FRAUD_QR_MISMATCH, FraudWarningScreen.Type.QR_VS_PRINTED)

        assertTrue("Back gesture could not be performed", ibanSelection.performBackGesture())

        assertOnlySelectionClosed("the back gesture")
    }

    /**
     * PP-4028 (TC-028): a swipe down on the sheet, from its drag handle, closes the selection and
     * returns to the warning, which stays open. Skipped on a tablet (see the class KDoc).
     */
    @Test
    fun test9_swipeDownClosesOnlyTheSelection() {
        Assume.assumeFalse(
            "On a tablet the IBAN selection is a dialog, which has no swipe gesture",
            InstrumentationRegistry.getInstrumentation().targetContext.resources
                .getBoolean(CaptureR.bool.gc_is_tablet)
        )
        openSelection(UiTestMockScenario.FRAUD_QR_MISMATCH, FraudWarningScreen.Type.QR_VS_PRINTED)

        assertTrue("Swipe down could not be performed", ibanSelection.swipeDown())

        assertOnlySelectionClosed("a swipe down")
    }

    private fun openSelection(scenario: UiTestMockScenario, type: FraudWarningScreen.Type) {
        processWithScenario(scenario)
        assertWarningShown(type)
        assertTrue("\"Proceed anyway\" not found", fraudWarning.clickProceedAnyway())
        assertTrue("IBAN selection did not open", ibanSelection.waitForSheet())
    }

    /** After [actionName], the selection is gone, the QR-vs-printed warning open, no extractions. */
    private fun assertOnlySelectionClosed(actionName: String) {
        assertTrue("IBAN selection did not close on $actionName", ibanSelection.waitForSheetGone())
        assertTrue(
            "Fraud warning must stay open after $actionName closed the selection",
            fraudWarning.waitForWarning(FraudWarningScreen.Type.QR_VS_PRINTED, ELEMENT_TIMEOUT)
        )
        assertFalse(
            "Extraction screen must not open after $actionName",
            extractionScreen.isExtractionScreenDisplayedNow()
        )
    }

    /**
     * Every row of [ibans] is marked invalid with the sheet's error message. Polled, because the
     * accessibility tree catches up with the recomposition a moment after the error line shows.
     */
    private fun assertEveryRowMarkedAsError(ibans: List<String>) {
        val errorText = ibanSelection.errorText
        val allMarked = waitUntil(ELEMENT_TIMEOUT) {
            ibanSelection.rowErrorStates(ibans).all { it.found && it.isContentInvalid && it.error == errorText }
        }
        assertTrue(
            "Every IBAN row must be marked invalid with \"$errorText\": ${ibanSelection.rowErrorStates(ibans)}",
            allMarked
        )
    }

    /** Chooses [iban], confirms, and waits until both sheets are gone and the extractions show. */
    private fun chooseAndContinue(iban: String) {
        assertTrue("IBAN row $iban not found", ibanSelection.selectIban(iban))
        assertTrue("\"Continue\" not found", ibanSelection.clickContinue())
        assertTrue(
            "Extraction screen did not appear",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        assertFalse("IBAN selection must be closed", ibanSelection.isSheetDisplayed())
        assertFalse("Fraud warning must be closed", fraudWarning.isAnyWarningDisplayed())
    }

    private companion object {
        const val ELEMENT_TIMEOUT = 5_000L

        val QR_VS_PRINTED_IBANS = listOf(UiTestMockFraudData.QR_IBAN, UiTestMockFraudData.PRINTED_IBAN)

        /** The rows of the combined case, top to bottom. */
        val COMBINED_IBANS = listOf(UiTestMockFraudData.QR_IBAN, UiTestMockFraudData.PRINTED_IBAN)

        /** Both IBANs are from another country than the sender (DE), so both carry a hint. */
        val COMBINED_HINT_COUNTRIES = listOf(
            UiTestMockFraudData.QR_IBAN.take(2),
            UiTestMockFraudData.PRINTED_IBAN.take(2)
        )
    }
}

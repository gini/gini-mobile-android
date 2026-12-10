package net.gini.android.bank.sdk.exampleapp.ui.testcases

import androidx.test.core.app.ApplicationProvider.getApplicationContext
import java.util.Locale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocaleRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.LandscapeDarkModeRule
import net.gini.android.bank.sdk.exampleapp.ui.screens.FraudWarningScreen
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockFraudData
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The fraud prevention warning (PP-3970) and its IBAN selection sheet with the device turned to
 * landscape on the SDK's camera screen, in dark mode, driven by
 * [net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockBackend]. The portrait tests run
 * in light mode; these cover the other combination.
 *
 * Xray test cases covered:
 *
 * | Xray       | What                                     | Test |
 * |------------|------------------------------------------|------|
 * | TC-007/008 | QR-vs-printed warning content            | [test1_landscapeDark_qrVsPrintedWarningContent] |
 * | TC-009/010 | country warning content                  | [test2_landscapeDark_countryWarningContent] |
 * | TC-011/012 | combined warning content                 | [test3_landscapeDark_combinedWarningContent] |
 * | PP-4018    | English drop-down, buttons scroll        | [test4_landscapeDark_protectionRowExpandsAndCollapses] |
 * | TC-020     | "Cancel transfer" ends the flow          | [test5_landscapeDark_cancelTransfer] |
 * | TC-024     | "Proceed anyway", country: extractions   | [test6_landscapeDark_proceedAnywayCountry] |
 * | TC-026     | selection content, QR-vs-printed         | [test7_landscapeDark_selectionContentQrVsPrinted] |
 * | PP-4026    | English selection, none preselected      | [test8_landscapeDark_selectionContentCombined] |
 * | TC-031     | printed IBAN chosen: shown, bic empty    | [test9_landscapeDark_continueWithPrintedIban] |
 * | PP-4008    | QR-vs-printed warning in German          | [test10_landscapeDark_german_qrVsPrintedWarningContent] |
 * | PP-4010    | country warning in German, protection    | [test11_landscapeDark_german_countryWarningContent] |
 * | PP-4012    | combined warning in German               | [test12_landscapeDark_german_combinedWarningContent] |
 * | PP-4019    | German drop-down, buttons scroll | [test13_landscapeDark_german_protectionRowExpandsAndCollapses] |
 * | PP-4027    | German selection, none preselected       | [test14_landscapeDark_german_selectionContentCombined] |
 *
 * PP-4018 and PP-4026 map to TC-018/019 and TC-027; both also check that the buttons scroll with
 * the content and that no IBAN is preselected. Tests 1–3 resolve their texts in the language the
 * app runs in. Tests that name a language set it with [AppLocaleRule] and `@AppLocale`
 * (Android 13+, skipped below), resolve the expected texts in that language only, and check that
 * the key texts differ from English. The portrait + light counterparts are in
 * [FraudWarningContentTests] and [IbanSelectionSheetTests].
 *
 * ## Setup, as in [IngredientBrandLandscapeTests]
 *
 * [LandscapeDarkModeRule] switches dark mode on and starts the app in portrait, because the
 * example app's main screen hides its "Photo payment" button in landscape. The test opens the SDK
 * in portrait and turns the device on the camera screen, so the Analysis screen and the warning
 * open already in landscape and are never rotated. Phones are not forced to portrait (the example
 * app never calls `ActivityHelper.forcePortraitOrientationOnPhones`).
 *
 * The document is imported as a PDF through the SDK's file picker, the import path
 * [IngredientBrandLandscapeTests.test8_landscapeDark_pdf_showsBadgeAndGiniMark] already runs in
 * landscape. The portrait fraud tests use the photo picker instead; the mock ignores the bytes
 * either way, and the warning does not depend on the document type
 * (`AnalysisScreenPresenter`, `SUCCESS_WITH_EXTRACTIONS`).
 *
 * ## The sheets in landscape
 *
 * - The warning (`GiniBottomSheetScaffold`) is full width, starts below the status bar, and keeps
 *   out of the three-button navigation bar, which is at the side in landscape. Its content
 *   scrolls; the window is short, so most texts and both buttons are reached by scrolling, which
 *   [FraudWarningScreen] does for every lookup.
 * - The selection is a bottom sheet, not the tablet dialog: `IBANSelectionSheet` asks
 *   `isTablet()`, which reads `gc_is_tablet`, true only in `values-sw600dp`. The smallest width
 *   does not change on rotation, so a phone in landscape is still not a tablet.
 * - The protection text can open below the bottom edge of the sheet in landscape, so the drop-down
 *   tests look for it by scrolling ([FraudWarningScreen.waitForTextScrolling]).
 * - The IBAN selection is taller than the window, and it is never scrolled up, so its texts and
 *   the radio state of its rows are read in one walk down the sheet
 *   ([net.gini.android.bank.sdk.exampleapp.ui.screens.IbanSelectionScreen.walkTextsAndRows]).
 */
class FraudWarningLandscapeTests : FraudWarningTestBase() {

    /** Wraps the activity rule, so the app is launched already in dark mode and in portrait. */
    @get:Rule(order = Int.MIN_VALUE + 1)
    val landscapeDarkMode = LandscapeDarkModeRule()

    /** Wraps the activity rule, so the app is launched already in the test's language. */
    @get:Rule(order = Int.MIN_VALUE + 1)
    val appLocaleRule = AppLocaleRule()

    @Before
    fun checkDarkMode() {
        // Skipped, not failed, where the device does not let a test switch dark mode, as in
        // IngredientBrandLandscapeTests.
        Assume.assumeTrue(
            "Dark mode could not be switched on for this device",
            landscapeDarkMode.isDarkModeOn()
        )
    }

    /** TC-007 / TC-008: title, description, the QR code IBAN and the printed IBAN. */
    @Test
    fun test1_landscapeDark_qrVsPrintedWarningContent() {
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_QR_MISMATCH,
            FraudWarningScreen.Type.QR_VS_PRINTED
        )

        assertEquals(
            "QR-vs-printed warning is missing texts in landscape",
            emptyList<String>(),
            fraudWarning.missingTexts(
                fraudWarning.expectedQrVsPrintedTexts(
                    qrIban = UiTestMockFraudData.QR_IBAN,
                    printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN)
                )
            )
        )
    }

    /** TC-009 / TC-010: title, description, the sender line and the document IBAN with its hint. */
    @Test
    fun test2_landscapeDark_countryWarningContent() {
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_COUNTRY_MISMATCH,
            FraudWarningScreen.Type.COUNTRY
        )

        assertEquals(
            "Country warning is missing texts in landscape",
            emptyList<String>(),
            fraudWarning.missingTexts(
                fraudWarning.expectedCountryTexts(
                    senderName = UiTestMockFraudData.SENDER,
                    senderCountryCode = UiTestMockFraudData.CREDITOR_COUNTRY,
                    iban = UiTestMockFraudData.QR_IBAN
                )
            )
        )
    }

    /** TC-011 / TC-012: title, description, the sender card, both IBANs and their hints. */
    @Test
    fun test3_landscapeDark_combinedWarningContent() {
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_COMBINED,
            FraudWarningScreen.Type.COMBINED
        )

        assertEquals(
            "Combined warning is missing texts in landscape",
            emptyList<String>(),
            fraudWarning.missingTexts(
                fraudWarning.expectedCombinedTexts(
                    senderName = UiTestMockFraudData.SENDER,
                    senderCountryCode = UiTestMockFraudData.CREDITOR_COUNTRY,
                    qrIban = UiTestMockFraudData.QR_IBAN,
                    printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN)
                )
            )
        )
    }

    /**
     * PP-4018 (TC-018 / TC-019), in English: the warning's English texts; the protection text
     * starts collapsed, opens on a tap, closes on the next; and both buttons scroll with the
     * content instead of being pinned below it.
     */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test4_landscapeDark_protectionRowExpandsAndCollapses() {
        assertDropDownInLandscape(english)
    }

    /** TC-020: "Cancel transfer" is reachable in landscape and ends the flow. */
    @Test
    fun test5_landscapeDark_cancelTransfer() {
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_QR_MISMATCH,
            FraudWarningScreen.Type.QR_VS_PRINTED
        )

        assertTrue("\"Cancel transfer\" not found", fraudWarning.clickCancelTransfer())

        assertTrue("Fraud warning did not close", fraudWarning.waitForWarningGone())
        idlingResource.waitForIdle()
        assertTrue("Landing page did not appear", mainScreen.assertDescriptionTitle())
        assertFalse(
            "Extraction screen must not open after \"Cancel transfer\"",
            extractionScreen.isExtractionScreenDisplayedNow()
        )
    }

    /**
     * TC-024: "Proceed anyway" is reachable in landscape; on the country warning it goes straight
     * to the Extractions screen with the backend's IBAN and BIC.
     */
    @Test
    fun test6_landscapeDark_proceedAnywayCountry() {
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_COUNTRY_MISMATCH,
            FraudWarningScreen.Type.COUNTRY
        )

        assertTrue("\"Proceed anyway\" not found", fraudWarning.clickProceedAnyway())

        assertTrue(
            "Extraction screen did not appear",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        assertFalse("IBAN selection must not open", ibanSelection.isSheetDisplayed())
        assertEquals(
            "iban must be the backend's IBAN",
            UiTestMockFraudData.QR_IBAN,
            extractionScreen.extractionFieldValue("iban")
        )
        assertEquals(
            "bic must be kept",
            UiTestMockFraudData.QR_BIC,
            extractionScreen.extractionFieldValue("bic")
        )
    }

    /** TC-026: the QR code IBAN and the printed IBAN with their labels, no country hints. */
    @Test
    fun test7_landscapeDark_selectionContentQrVsPrinted() {
        openSelectionInLandscape(
            UiTestMockScenario.FRAUD_QR_MISMATCH,
            FraudWarningScreen.Type.QR_VS_PRINTED
        )

        assertEquals(
            "IBAN selection is missing texts in landscape",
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
    fun test8_landscapeDark_selectionContentCombined() {
        assertSelectionContentInLandscape(english)
    }

    /**
     * TC-031: "Continue" with the printed IBAN chosen reaches the Extractions screen with that
     * IBAN; the QR code IBAN's bic is removed, which the example app shows as an empty row.
     */
    @Test
    fun test9_landscapeDark_continueWithPrintedIban() {
        openSelectionInLandscape(
            UiTestMockScenario.FRAUD_QR_MISMATCH,
            FraudWarningScreen.Type.QR_VS_PRINTED
        )

        assertTrue(
            "Printed IBAN row not found",
            ibanSelection.selectIban(UiTestMockFraudData.PRINTED_IBAN)
        )
        assertTrue("\"Continue\" not found", ibanSelection.clickContinue())

        assertTrue(
            "Extraction screen did not appear",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        assertFalse("IBAN selection must be closed", ibanSelection.isSheetDisplayed())
        assertFalse("Fraud warning must be closed", fraudWarning.isAnyWarningDisplayed())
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
     * PP-4008: the QR-vs-printed warning in German — title, description, the protection row
     * folded, the list title, both labels, both IBANs and both buttons.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test10_landscapeDark_german_qrVsPrintedWarningContent() {
        assertLanguageReady(german, warningKeyTexts(FraudWarningScreen.Type.QR_VS_PRINTED))
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_QR_MISMATCH,
            FraudWarningScreen.Type.QR_VS_PRINTED
        )

        assertWarningTexts(
            fraudWarning.expectedQrVsPrintedTexts(
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = german
            ),
            "German QR-vs-printed warning in landscape"
        )
        assertProtectionCollapsedIn(german)
    }

    /**
     * PP-4010: the country warning in German — the sender line and the hint with German country
     * names — and tapping "Wie schütze ich mich?" shows the German protection text.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test11_landscapeDark_german_countryWarningContent() {
        assertLanguageReady(german, warningKeyTexts(FraudWarningScreen.Type.COUNTRY))
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_COUNTRY_MISMATCH,
            FraudWarningScreen.Type.COUNTRY
        )

        assertWarningTexts(
            fraudWarning.expectedCountryTexts(
                senderName = UiTestMockFraudData.SENDER,
                senderCountryCode = UiTestMockFraudData.CREDITOR_COUNTRY,
                iban = UiTestMockFraudData.QR_IBAN,
                locale = german
            ),
            "German country warning in landscape"
        )
        assertProtectionCollapsedIn(german)
        assertProtectionOpensIn(german)
    }

    /** PP-4012: the combined warning in German — the sender card, both IBANs and their hints. */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test12_landscapeDark_german_combinedWarningContent() {
        assertLanguageReady(german, warningKeyTexts(FraudWarningScreen.Type.COMBINED))
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_COMBINED,
            FraudWarningScreen.Type.COMBINED
        )

        assertWarningTexts(
            fraudWarning.expectedCombinedTexts(
                senderName = UiTestMockFraudData.SENDER,
                senderCountryCode = UiTestMockFraudData.CREDITOR_COUNTRY,
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = german
            ),
            "German combined warning in landscape"
        )
        assertProtectionCollapsedIn(german)
    }

    /**
     * PP-4019: the drop-down of [test4_landscapeDark_protectionRowExpandsAndCollapses] in German,
     * including the check that both buttons scroll with the content.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test13_landscapeDark_german_protectionRowExpandsAndCollapses() {
        assertDropDownInLandscape(german)
    }

    /**
     * PP-4027: the combined selection in German — title, labels, both IBANs with their German
     * country hints, footnote and "Weiter" — with no IBAN chosen when the sheet opens.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test14_landscapeDark_german_selectionContentCombined() {
        assertSelectionContentInLandscape(german)
    }

    /**
     * The drop-down test of PP-4018 / PP-4019 on the QR-vs-printed warning in [locale]: the
     * warning's texts in that language, then [assertProtectionDropDownIn], which looks for the
     * protection text by scrolling (it can open below the bottom edge of the sheet in landscape).
     */
    private fun assertDropDownInLandscape(locale: Locale) {
        assertLanguageReady(locale, warningKeyTexts(FraudWarningScreen.Type.QR_VS_PRINTED))
        openWarningInLandscape(
            UiTestMockScenario.FRAUD_QR_MISMATCH,
            FraudWarningScreen.Type.QR_VS_PRINTED
        )

        assertWarningTexts(
            fraudWarning.expectedQrVsPrintedTexts(
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = locale
            ),
            "QR-vs-printed warning in $locale in landscape"
        )
        assertProtectionDropDownIn(locale)
    }

    /**
     * The combined selection in [locale] (PP-4026, PP-4027): every text, and no IBAN preselected,
     * read in one walk down the sheet, which is taller than the window here and never scrolled up.
     */
    private fun assertSelectionContentInLandscape(locale: Locale) {
        assertLanguageReady(locale, warningKeyTexts(FraudWarningScreen.Type.COMBINED) + selectionKeyTexts)
        openSelectionInLandscape(
            UiTestMockScenario.FRAUD_COMBINED,
            FraudWarningScreen.Type.COMBINED
        )

        assertSelectionTextsAndNoPreselection(
            ibanSelection.expectedTexts(
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = locale,
                hintCountryCodes = listOf(
                    UiTestMockFraudData.QR_IBAN.take(2),
                    UiTestMockFraudData.PRINTED_IBAN.take(2)
                )
            ),
            ibans = listOf(UiTestMockFraudData.QR_IBAN, UiTestMockFraudData.PRINTED_IBAN),
            what = "IBAN selection in $locale in landscape"
        )
    }

    /**
     * Arms the mock with [scenario], opens the SDK in portrait, turns the device to landscape on
     * the camera screen, imports a PDF, and waits for the warning of [type], still in landscape.
     */
    private fun openWarningInLandscape(scenario: UiTestMockScenario, type: FraudWarningScreen.Type) {
        armMockBackend(scenario, fraudSignalsEnabled = true)
        runCatching { pdfUploader.copyPdfToDownloads(getApplicationContext(), ANY_PDF) }

        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        assertTrue("Camera screen did not appear", captureScreen.checkScanTextDisplayed())
        landscapeDarkMode.rotateToLandscape()
        assertTrue("Device is not in landscape", landscapeDarkMode.isLandscape())

        captureScreen.clickFilesButton()
        captureScreen.clickFilesLabelled(filesAppLabel())
        pdfUploader.uploadPdfFromFiles(ANY_PDF)
        idlingResource.waitForIdle()

        assertWarningShown(type)
        assertTrue("Device is not in landscape", landscapeDarkMode.isLandscape())
    }

    /** [openWarningInLandscape], then "Proceed anyway" and wait for the IBAN selection. */
    private fun openSelectionInLandscape(
        scenario: UiTestMockScenario,
        type: FraudWarningScreen.Type
    ) {
        openWarningInLandscape(scenario, type)
        assertTrue("\"Proceed anyway\" not found", fraudWarning.clickProceedAnyway())
        assertTrue("IBAN selection did not open", ibanSelection.waitForSheet())
        assertFalse(
            "Extraction screen must not open before an IBAN is chosen",
            extractionScreen.isExtractionScreenDisplayedNow()
        )
    }

    /**
     * The Files app's label in the SDK's app chooser, in the language the app runs in: the German
     * tests set the per-app language, and the label follows it.
     */
    private fun filesAppLabel(): String {
        val language = getApplicationContext<android.content.Context>()
            .resources.configuration.locales[0].language
        return if (language == german.language) FILES_LABEL_GERMAN else FILES_LABEL_ENGLISH
    }

    private companion object {
        const val FILES_LABEL_ENGLISH = "Files"
        const val FILES_LABEL_GERMAN = "Dateien"

        /** The mock never reads it; the same PDF as IngredientBrandLandscapeTests. */
        const val ANY_PDF = "sample.pdf"
    }
}

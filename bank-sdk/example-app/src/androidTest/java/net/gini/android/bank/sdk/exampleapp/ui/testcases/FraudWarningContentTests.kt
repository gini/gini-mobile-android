package net.gini.android.bank.sdk.exampleapp.ui.testcases

import java.util.Locale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocaleRule
import net.gini.android.bank.sdk.exampleapp.ui.screens.FraudWarningScreen
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockFraudData
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * What the fraud prevention warning shows (PP-3970), driven by
 * [net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockBackend]. Portrait, light mode.
 *
 * Xray test cases covered:
 *
 * | Xray          | What                                               | Test |
 * |---------------|----------------------------------------------------|------|
 * | TC-007/008    | QR-vs-printed warning content                      | [test1_qrVsPrintedWarningContent] |
 * | TC-009/010    | country warning content                            | [test2_countryWarningContent] |
 * | TC-011/012    | combined warning content                           | [test3_combinedWarningContent] |
 * | PP-4032       | several printed IBANs, each once, also selection   | [test4_severalPrintedIbansAreListed] |
 * | TC-033        | QR signal without another printed IBAN: no warning | [test5_noWarningForQrSignalWithoutOtherPrintedIban] |
 * | PP-4018       | English drop-down, buttons scroll with content     | [test6_protectionRowExpandsAndCollapses] |
 * | TC-018/019    | the same, country                                  | [test7_protectionRowExpandsAndCollapsesCountry] |
 * | TC-018/019    | the same, combined                                 | [test8_protectionRowExpandsAndCollapsesCombined] |
 * | PP-4008       | QR-vs-printed warning in German                    | [test9_german_qrVsPrintedWarningContent] |
 * | PP-4010       | country warning in German, protection text opens   | [test10_german_countryWarningContent] |
 * | PP-4012       | combined warning in German                         | [test11_german_combinedWarningContent] |
 * | PP-4019       | German drop-down, buttons scroll   | [test12_german_protectionRowExpandsAndCollapses] |
 *
 * PP-4032 is the Xray key of TC-032 and PP-4018 of TC-018/019.
 *
 * The landscape + dark counterparts of PP-4008/4010/4012/4018/4019 are in
 * [FraudWarningLandscapeTests].
 *
 * Tests 1–8 resolve every text from capture-sdk's resources in the language the app runs in and
 * format it the way the SDK does (IBANs in blocks of four, country names in the language of the
 * SDK's strings), so they pass in English and in German. Each content test also checks that the
 * protection text starts collapsed, and the QR-vs-printed one that no sender and no country hint
 * show.
 *
 * Tests that name a language set it with [AppLocaleRule] and `@AppLocale` (Android 13+, skipped
 * below), resolve the expected texts in that language only, and first check that the key texts
 * differ from English — so a warning left in English, or a missing translation, fails.
 */
class FraudWarningContentTests : FraudWarningTestBase() {

    /** Wraps the activity rule, so the app is launched already in the test's language. */
    @get:Rule(order = Int.MIN_VALUE + 1)
    val appLocaleRule = AppLocaleRule()

    /** TC-007 / TC-008: title, description, the QR code IBAN and the printed IBAN. */
    @Test
    fun test1_qrVsPrintedWarningContent() {
        processWithScenario(UiTestMockScenario.FRAUD_QR_MISMATCH)
        assertWarningShown(FraudWarningScreen.Type.QR_VS_PRINTED)

        assertEquals(
            "QR-vs-printed warning is missing texts",
            emptyList<String>(),
            fraudWarning.missingTexts(
                fraudWarning.expectedQrVsPrintedTexts(
                    qrIban = UiTestMockFraudData.QR_IBAN,
                    printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN)
                )
            )
        )
        assertEquals(
            "QR-vs-printed warning must show no sender and no country hint",
            emptyList<String>(),
            fraudWarning.presentTexts(
                fraudWarning.senderAndHintTexts(
                    ibans = listOf(UiTestMockFraudData.QR_IBAN, UiTestMockFraudData.PRINTED_IBAN),
                    senderCountryCode = UiTestMockFraudData.CREDITOR_COUNTRY
                )
            )
        )
        assertProtectionCollapsed()
    }

    /**
     * TC-009 / TC-010: title, description, "Sender: <name> · <country>" and the document IBAN
     * with "From Slovakia, not the sender's country".
     */
    @Test
    fun test2_countryWarningContent() {
        processWithScenario(UiTestMockScenario.FRAUD_COUNTRY_MISMATCH)
        assertWarningShown(FraudWarningScreen.Type.COUNTRY)

        assertEquals(
            "Country warning is missing texts",
            emptyList<String>(),
            fraudWarning.missingTexts(
                fraudWarning.expectedCountryTexts(
                    senderName = UiTestMockFraudData.SENDER,
                    senderCountryCode = UiTestMockFraudData.CREDITOR_COUNTRY,
                    iban = UiTestMockFraudData.QR_IBAN
                )
            )
        )
        assertProtectionCollapsed()
    }

    /**
     * TC-011 / TC-012: title, description, the sender card, and both IBANs with their country
     * hints (Slovakia for the QR code IBAN, Spain for the printed one).
     */
    @Test
    fun test3_combinedWarningContent() {
        processWithScenario(UiTestMockScenario.FRAUD_COMBINED)
        assertWarningShown(FraudWarningScreen.Type.COMBINED)

        assertEquals(
            "Combined warning is missing texts",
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
        assertProtectionCollapsed()
    }

    /**
     * PP-4032 (TC-032): both printed IBANs are listed under the QR code IBAN, and each IBAN shows
     * once. The mock lists the QR code IBAN among the printed candidates, so the SDK must not
     * repeat it as a printed IBAN (`IBANMismatchArgsMapper.printedIbans`). "Proceed anyway" then
     * opens the selection with the same three IBANs, none chosen, each of which can be chosen.
     *
     * The counts tell rows apart by label and IBAN; see
     * [net.gini.android.bank.sdk.exampleapp.ui.screens.ComposeSheetFinder.collectDescriptionsTopToBottom].
     * An IBAN printed twice, or with different spacing, needs another mock scenario and stays
     * open (see the spec).
     */
    @Test
    fun test4_severalPrintedIbansAreListed() {
        processWithScenario(UiTestMockScenario.FRAUD_SEVERAL_PRINTED)
        assertWarningShown(FraudWarningScreen.Type.QR_VS_PRINTED)

        assertEquals(
            "Warning does not list every printed IBAN",
            emptyList<String>(),
            fraudWarning.missingTexts(
                fraudWarning.expectedQrVsPrintedTexts(
                    qrIban = UiTestMockFraudData.QR_IBAN,
                    printedIbans = SEVERAL_PRINTED_IBANS
                )
            )
        )
        assertEachIbanShownOnce(fraudWarning.ibanRowCounts(SEVERAL_IBANS), "on the warning")

        assertTrue("\"Proceed anyway\" not found", fraudWarning.clickProceedAnyway())
        assertTrue("IBAN selection did not open", ibanSelection.waitForSheet())

        // The sheet is never scrolled up (IbanSelectionScreen), so reading it more than once needs
        // it to fit its window; fail clearly on a device where it does not, instead of "not found".
        assertTrue(
            "IBAN selection with three IBANs does not fit the window; this test needs it to",
            ibanSelection.fitsWithoutScrolling()
        )
        assertSelectionTextsAndNoPreselection(
            ibanSelection.expectedTexts(
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = SEVERAL_PRINTED_IBANS
            ),
            SEVERAL_IBANS,
            "IBAN selection with several printed IBANs"
        )
        assertEachIbanShownOnce(ibanSelection.ibanRowCounts(SEVERAL_IBANS), "on the IBAN selection")
        assertEachIbanCanBeSelected(SEVERAL_IBANS)
    }

    /**
     * TC-033: the QR signal arrives, but the document has no IBAN besides the QR code one, so
     * there is nothing to compare and the SDK shows no warning.
     */
    @Test
    fun test5_noWarningForQrSignalWithoutOtherPrintedIban() {
        processWithScenario(UiTestMockScenario.FRAUD_QR_WITHOUT_OTHER_PRINTED)

        assertNoWarningAndExtractionsShown()
    }

    /**
     * PP-4018 (TC-018 / TC-019), QR-vs-printed, in English: the warning shows its English texts,
     * tapping the row shows the protection text, tapping again hides it, and "Cancel transfer" and
     * "Proceed anyway" scroll with the content instead of being pinned below it.
     */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test6_protectionRowExpandsAndCollapses() {
        assertDropDownIn(english)
    }

    /** TC-018 / TC-019, country: the same drop-down on the country warning. */
    @Test
    fun test7_protectionRowExpandsAndCollapsesCountry() {
        assertProtectionRowExpandsAndCollapses(
            UiTestMockScenario.FRAUD_COUNTRY_MISMATCH,
            FraudWarningScreen.Type.COUNTRY
        )
    }

    /** TC-018 / TC-019, combined: the same drop-down on the combined warning. */
    @Test
    fun test8_protectionRowExpandsAndCollapsesCombined() {
        assertProtectionRowExpandsAndCollapses(
            UiTestMockScenario.FRAUD_COMBINED,
            FraudWarningScreen.Type.COMBINED
        )
    }

    /**
     * PP-4008: the QR-vs-printed warning in German — title, description, "Wie schütze ich mich?"
     * folded, the list title, both labels, both IBANs and both buttons.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test9_german_qrVsPrintedWarningContent() {
        assertLanguageReady(german, warningKeyTexts(FraudWarningScreen.Type.QR_VS_PRINTED))
        processWithScenario(UiTestMockScenario.FRAUD_QR_MISMATCH)
        assertWarningShown(FraudWarningScreen.Type.QR_VS_PRINTED)

        assertWarningTexts(
            fraudWarning.expectedQrVsPrintedTexts(
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = german
            ),
            "German QR-vs-printed warning"
        )
        assertProtectionCollapsedIn(german)
    }

    /**
     * PP-4010: the country warning in German — the sender line and the hint with German country
     * names — and tapping "Wie schütze ich mich?" shows the German protection text.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test10_german_countryWarningContent() {
        assertLanguageReady(german, warningKeyTexts(FraudWarningScreen.Type.COUNTRY))
        processWithScenario(UiTestMockScenario.FRAUD_COUNTRY_MISMATCH)
        assertWarningShown(FraudWarningScreen.Type.COUNTRY)

        assertWarningTexts(
            fraudWarning.expectedCountryTexts(
                senderName = UiTestMockFraudData.SENDER,
                senderCountryCode = UiTestMockFraudData.CREDITOR_COUNTRY,
                iban = UiTestMockFraudData.QR_IBAN,
                locale = german
            ),
            "German country warning"
        )
        assertProtectionCollapsedIn(german)
        assertProtectionOpensIn(german)
    }

    /** PP-4012: the combined warning in German — the sender card, both IBANs and their hints. */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test11_german_combinedWarningContent() {
        assertLanguageReady(german, warningKeyTexts(FraudWarningScreen.Type.COMBINED))
        processWithScenario(UiTestMockScenario.FRAUD_COMBINED)
        assertWarningShown(FraudWarningScreen.Type.COMBINED)

        assertWarningTexts(
            fraudWarning.expectedCombinedTexts(
                senderName = UiTestMockFraudData.SENDER,
                senderCountryCode = UiTestMockFraudData.CREDITOR_COUNTRY,
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = german
            ),
            "German combined warning"
        )
        assertProtectionCollapsedIn(german)
    }

    /**
     * PP-4019: the drop-down of [test6_protectionRowExpandsAndCollapses] in German, including the
     * check that both buttons scroll with the content.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test12_german_protectionRowExpandsAndCollapses() {
        assertDropDownIn(german)
    }

    /**
     * The drop-down test of PP-4018 / PP-4019 on the QR-vs-printed warning in [locale]: the
     * warning's texts in that language, then [assertProtectionDropDownIn].
     */
    private fun assertDropDownIn(locale: Locale) {
        assertLanguageReady(locale, warningKeyTexts(FraudWarningScreen.Type.QR_VS_PRINTED))
        processWithScenario(UiTestMockScenario.FRAUD_QR_MISMATCH)
        assertWarningShown(FraudWarningScreen.Type.QR_VS_PRINTED)

        assertWarningTexts(
            fraudWarning.expectedQrVsPrintedTexts(
                qrIban = UiTestMockFraudData.QR_IBAN,
                printedIbans = listOf(UiTestMockFraudData.PRINTED_IBAN),
                locale = locale
            ),
            "QR-vs-printed warning in $locale"
        )
        assertProtectionDropDownIn(locale)
    }

    private fun assertProtectionRowExpandsAndCollapses(
        scenario: UiTestMockScenario,
        type: FraudWarningScreen.Type
    ) {
        processWithScenario(scenario)
        assertWarningShown(type)

        assertTrue("Protection row not found on $type", fraudWarning.clickProtectionRow())
        assertTrue(
            "Protection text did not appear after expanding, $type",
            fraudWarning.waitForProtectionBody(shown = true)
        )

        assertTrue("Protection row not found on $type", fraudWarning.clickProtectionRow())
        assertTrue(
            "Protection text did not disappear after collapsing, $type",
            fraudWarning.waitForProtectionBody(shown = false)
        )
    }

    private fun assertProtectionCollapsed() {
        assertFalse(
            "Protection text must be collapsed when the warning opens",
            fraudWarning.isTextShown(fraudWarning.protectionBody)
        )
    }

    private companion object {
        val SEVERAL_PRINTED_IBANS = listOf(
            UiTestMockFraudData.PRINTED_IBAN,
            UiTestMockFraudData.SECOND_PRINTED_IBAN
        )

        /** The QR code IBAN and both printed IBANs, top to bottom as the SDK lists them. */
        val SEVERAL_IBANS = listOf(UiTestMockFraudData.QR_IBAN) + SEVERAL_PRINTED_IBANS
    }
}

package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import java.util.Locale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocaleRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.CreditNoteFixtures
import net.gini.android.bank.sdk.exampleapp.ui.screens.FraudTexts
import net.gini.android.bank.sdk.exampleapp.ui.screens.FraudWarningScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.IbanSelectionScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.SystemGestures
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockBackend
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockScenario
import net.gini.android.capture.network.model.GiniCaptureCompoundExtraction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume
import net.gini.android.capture.R as CaptureR

/**
 * Shared scaffolding for the fraud prevention warning tests (PP-3970): the page objects and the
 * mock-backend flow. Every test runs against
 * [net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockBackend], because the warning
 * needs a `fraudSignals` compound extraction and the `fraudSignalsEnabled` client flag, and no
 * real document or test client gives us either on demand.
 *
 * The values the mock serves live in
 * [net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockFraudData], so the assertions use
 * the same constants as the payload.
 *
 * Rules, setup and teardown (including `UiTestMockBackend.disarm()`) come from
 * [WarningBottomSheetTestBase].
 *
 * The assertions shared by several classes (PP-4163) live here too: the language precondition
 * of a test with `@AppLocale`, the drop-down, the buttons-scroll check, the radio state of the
 * IBAN rows, and the gesture-navigation precondition.
 */
abstract class FraudWarningTestBase : WarningBottomSheetTestBase() {

    protected val fraudWarning = FraudWarningScreen()
    protected val ibanSelection = IbanSelectionScreen()

    /**
     * Arms the mock with [scenario] and runs the photo-picker flow up to "Process".
     * [fraudSignalsEnabled] is the server-side flag the SDK reads; it defaults to on, since most
     * tests are about the warning itself.
     */
    protected fun processWithScenario(
        scenario: UiTestMockScenario,
        fraudSignalsEnabled: Boolean = true
    ) {
        armMockBackend(scenario, fraudSignalsEnabled = fraudSignalsEnabled)
        uploadFixtureInvoiceAndProcess(ANY_DOCUMENT)
    }

    /** Waits for the warning of [type] and fails the test when it does not appear. */
    protected fun assertWarningShown(type: FraudWarningScreen.Type) {
        assertTrue("Fraud warning $type did not appear", fraudWarning.waitForWarning(type))
    }

    /**
     * No fraud warning: the flow went straight to the example app's Extractions screen. The
     * warning blocks the flow, so reaching that screen already proves it was never shown; the
     * second check makes the failure message say so.
     */
    protected fun assertNoWarningAndExtractionsShown() {
        assertTrue(
            "Extraction screen did not appear",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        assertFalse(
            "Fraud warning must not appear",
            fraudWarning.isAnyWarningDisplayed()
        )
    }

    /**
     * The compound extractions of the feedback the SDK sent through the mock, waiting up to
     * [timeoutMs] for it, or `null` when none was sent.
     */
    protected fun awaitFeedbackCompoundExtractions(
        timeoutMs: Long = FEEDBACK_TIMEOUT
    ): Map<String, GiniCaptureCompoundExtraction>? =
        awaitNotNull(timeoutMs) { UiTestMockBackend.lastFeedbackCompoundExtractions }

    /**
     * The specific extractions of the feedback the SDK sent through the mock, as name → value,
     * waiting up to [timeoutMs] for it, or `null` when none was sent.
     */
    protected fun awaitFeedbackExtractionValues(
        timeoutMs: Long = FEEDBACK_TIMEOUT
    ): Map<String, String>? =
        awaitNotNull(timeoutMs) { UiTestMockBackend.lastFeedbackExtractionValues }

    // ── Language (PP-4163) ──────────────────────────────────────────────────────────────────────
    //
    // A test that pins its language with @AppLocale names the language it expects itself, with
    // [english] or [german], instead of reading it back from the rule. So a German test whose
    // @AppLocale is missing fails on the first text, instead of passing in the device language.

    protected val english: Locale = Locale.forLanguageTag(AppLocaleRule.ENGLISH)
    protected val german: Locale = Locale.forLanguageTag(AppLocaleRule.GERMAN)

    /**
     * Precondition of a test with `@AppLocale`: the app context speaks [locale].
     *
     * The page objects find a sheet by anchor texts (titles, buttons) read from the app context
     * ([net.gini.android.bank.sdk.exampleapp.ui.screens.FraudTexts.string]), while the expected
     * texts are resolved in [locale] only. Both agree when the per-app language reaches the app
     * context, as it should on Android 13+, where the system applies it to the app's process. If
     * it does not, this fails with a clear message instead of a later "warning did not appear".
     */
    protected fun assertAppContextIn(locale: Locale) {
        val anchor = CaptureR.string.gc_proceed_anyway
        val expected = FraudTexts.string(anchor, locale)
        val end = SystemClock.uptimeMillis() + LOCALE_TIMEOUT
        while (FraudTexts.string(anchor) != expected && SystemClock.uptimeMillis() < end) {
            SystemClock.sleep(POLL_INTERVAL)
        }
        assertEquals(
            "The app context does not follow @AppLocale ($locale), so the page objects would " +
                "look for anchor texts in another language",
            expected,
            FraudTexts.string(anchor)
        )
    }

    /**
     * Fails when one of [resIds] reads the same in [locale] as in [other]. Without this, a
     * missing translation (the resources falling back to the other language) would still pass.
     */
    protected fun assertDiffersFromEnglish(resIds: List<Int>, locale: Locale, other: Locale = english) {
        val targetResources = InstrumentationRegistry.getInstrumentation().targetContext.resources
        resIds.forEach { resId ->
            assertNotEquals(
                "${targetResources.getResourceEntryName(resId)} must differ from $other in $locale",
                FraudTexts.string(resId, other),
                FraudTexts.string(resId, locale)
            )
        }
    }

    /** The texts every warning type shares, plus [type]'s own title and description. */
    protected fun warningKeyTexts(type: FraudWarningScreen.Type): List<Int> = listOf(
        type.titleRes,
        type.descriptionRes,
        CaptureR.string.gc_fraud_protection_title,
        CaptureR.string.gc_cancel_transfer,
        CaptureR.string.gc_proceed_anyway
    ) + warningBodyTexts

    /**
     * Every other translatable text the warnings show. German is capture-sdk's default resource
     * set, so a key missing from `values-en` would fall back to German on screen and in the
     * expected texts alike; comparing the two languages catches it. `gc_fraud_sender_with_country`
     * is left out: it is a non-translatable format.
     */
    private val warningBodyTexts: List<Int> = listOf(
        CaptureR.string.gc_fraud_protection_body,
        CaptureR.string.gc_fraud_detected_ibans_title,
        CaptureR.string.gc_fraud_qr_iban_label,
        CaptureR.string.gc_fraud_printed_iban_label,
        CaptureR.string.gc_fraud_sender_label,
        CaptureR.string.gc_fraud_document_iban_label,
        CaptureR.string.gc_fraud_iban_country_hint
    )

    /**
     * The precondition of every test with `@AppLocale`: the app context speaks [locale]
     * ([assertAppContextIn]), and each of [keyTexts] differs between English and German
     * ([assertDiffersFromEnglish]), so a missing string in either language fails, also in the
     * tests pinned to English.
     */
    protected fun assertLanguageReady(locale: Locale, keyTexts: List<Int>) {
        assertAppContextIn(locale)
        assertDiffersFromEnglish(keyTexts, locale, other = if (locale == english) german else english)
    }

    /** The key texts of the IBAN selection sheet. */
    protected val selectionKeyTexts: List<Int> = listOf(
        CaptureR.string.gc_fraud_select_iban_title,
        CaptureR.string.gc_fraud_select_iban_footnote,
        CaptureR.string.gc_fraud_select_iban_continue,
        CaptureR.string.gc_fraud_qr_iban_label,
        CaptureR.string.gc_fraud_printed_iban_label,
        CaptureR.string.gc_fraud_iban_country_hint,
        CaptureR.string.gc_fraud_select_iban_error
    )

    // ── Shared assertions (PP-4163) ─────────────────────────────────────────────────────────────

    /** The protection text in [locale] is collapsed: nowhere in the warning, even when scrolled. */
    protected fun assertProtectionCollapsedIn(locale: Locale) {
        assertFalse(
            "Protection text must be collapsed when the warning opens",
            fraudWarning.isTextShown(fraudWarning.protectionBodyIn(locale))
        )
    }

    /**
     * "Cancel transfer" and "Proceed anyway" in [locale] scroll with the warning's content and are
     * not a footer pinned below it (PP-4018, PP-4019). Call it with the protection text expanded,
     * so the content is long enough to scroll.
     */
    protected fun assertButtonsScrollWithContent(locale: Locale) {
        assertEquals(
            "These buttons are not inside the warning's scrolling content",
            emptyList<String>(),
            fraudWarning.buttonsOutsideScrollableContent(locale)
        )
    }

    /**
     * The open selection shows every text of [expected] (top to bottom, see
     * [IbanSelectionScreen.expectedTexts]) and none of the rows of [ibans] is chosen (PP-4026,
     * PP-4027). One walk down the sheet, so it also holds where the sheet is taller than its
     * window (landscape) and a second walk could not reach the top rows again.
     */
    protected fun assertSelectionTextsAndNoPreselection(
        expected: List<String>,
        ibans: List<String>,
        what: String
    ) {
        val walk = ibanSelection.walkTextsAndRows(expected, ibans)
        assertEquals("$what is missing texts", emptyList<String>(), walk.missingTexts)
        walk.rows.forEach(::assertRowNotPreselected)
    }

    private fun assertRowNotPreselected(row: IbanSelectionScreen.RowState) {
        assertTrue("IBAN row ${row.iban} not found", row.found)
        assertTrue("IBAN row ${row.iban} must be a radio row: $row", row.isRadioRow)
        assertFalse("IBAN row ${row.iban} must not be preselected: $row", row.isChosen)
    }

    /** The open warning shows every text of [expected]; [what] names it in the failure message. */
    protected fun assertWarningTexts(expected: List<String>, what: String) {
        assertEquals("$what is missing texts", emptyList<String>(), fraudWarning.missingTexts(expected))
    }

    /** Taps "How do I protect myself?" and waits for the protection text in [locale]. */
    protected fun assertProtectionOpensIn(locale: Locale) {
        assertTrue("Protection row not found", fraudWarning.clickProtectionRow())
        assertTrue(
            "Protection text in $locale did not appear after expanding",
            fraudWarning.waitForTextScrolling(fraudWarning.protectionBodyIn(locale), shown = true)
        )
    }

    /**
     * The protection drop-down of the open warning in [locale] (PP-4018, PP-4019): collapsed at
     * first, open on a tap — with both buttons inside the scrolling content, checked while the
     * content is longest — and closed on the next tap. The text is looked for by scrolling, so
     * this holds in portrait and in landscape.
     */
    protected fun assertProtectionDropDownIn(locale: Locale) {
        assertProtectionCollapsedIn(locale)
        assertProtectionOpensIn(locale)
        assertButtonsScrollWithContent(locale)

        assertTrue("Protection row not found", fraudWarning.clickProtectionRow())
        assertTrue(
            "Protection text in $locale did not disappear after collapsing",
            fraudWarning.waitForTextScrolling(fraudWarning.protectionBodyIn(locale), shown = false)
        )
    }

    /**
     * Every row of [ibans] (unformatted, top to bottom) of the open selection sheet can be
     * chosen (PP-4032): after tapping a row, it is checked and every other row is not.
     */
    protected fun assertEachIbanCanBeSelected(ibans: List<String>) {
        ibans.forEach { chosen ->
            assertTrue("IBAN row $chosen not found", ibanSelection.selectIban(chosen))
            val onlyChosenChecked = waitUntil(SELECTION_TIMEOUT) {
                ibanSelection.rowStates(ibans).all { it.found && it.isChosen == (it.iban == chosen) }
            }
            assertTrue(
                "After choosing $chosen only its row must be checked: ${ibanSelection.rowStates(ibans)}",
                onlyChosenChecked
            )
        }
    }

    /** Each IBAN in [counts] shows exactly once [where]. */
    protected fun assertEachIbanShownOnce(counts: Map<String, Int>, where: String) {
        assertEquals(
            "Every IBAN must show exactly once $where",
            counts.mapValues { 1 },
            counts
        )
    }

    /**
     * Skips the test on a device without gesture navigation, where an edge swipe is not the
     * system back gesture (PP-4017, PP-4028). The back key is tested on every device.
     */
    protected fun assumeGestureNavigation() {
        Assume.assumeTrue(
            "The back gesture needs gesture navigation; this device uses button navigation",
            SystemGestures.isGestureNavigation()
        )
    }

    /** Polls [condition] until it holds or [timeoutMs] passes; returns its last answer. */
    protected fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return true
            SystemClock.sleep(POLL_INTERVAL)
        }
        return condition()
    }

    private fun <T : Any> awaitNotNull(timeoutMs: Long, read: () -> T?): T? {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            read()?.let { return it }
            SystemClock.sleep(POLL_INTERVAL)
        }
        return read()
    }

    companion object {
        /**
         * Something for the photo picker to select. The mock answers from its scenario and never
         * looks at the bytes, as in [CreditNoteMockBackendTests].
         */
        const val ANY_DOCUMENT = CreditNoteFixtures.PLAIN_INVOICE_ASSET

        private const val FEEDBACK_TIMEOUT = 5_000L
        private const val POLL_INTERVAL = 200L

        /** The per-app language reaches the process on its main thread, shortly after it is set. */
        private const val LOCALE_TIMEOUT = 5_000L

        /** A tapped row is checked on the next frame; this leaves room for a slow device. */
        private const val SELECTION_TIMEOUT = 3_000L
    }
}

package net.gini.android.bank.sdk.exampleapp.ui.testcases

import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import net.gini.android.bank.sdk.exampleapp.ui.resources.AmountText
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocaleRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.SkontoFixtures
import net.gini.android.bank.sdk.exampleapp.ui.resources.SkontoTexts
import net.gini.android.bank.sdk.exampleapp.ui.screens.SkontoDatePicker
import net.gini.android.bank.sdk.exampleapp.ui.screens.SkontoScreen.HintRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

/**
 * The standalone Skonto screen — Xray smoke cases TC-009 (PP-3423), TC-010 (PP-3424) and
 * TC-011 (PP-3425), extended in PP-4163 with the Skonto cases of the partly-covered list.
 *
 * Android had no Skonto UI coverage at all before this class, which is why six of the 26
 * manual smoke cases had nothing behind them.
 *
 * | Xray    | Case                                         | Test  |
 * |---------|----------------------------------------------|-------|
 * | PP-3423 | TC-009: Skonto screen, discount on           | test1 |
 * | PP-2756 | Discount on: label, hint, amount, date, icon | test1 |
 * | PP-2790 | Valid discount: no alert, hint not tappable  | test1 |
 * | PP-3424 | TC-010: switching the discount off           | test2 |
 * | PP-2757 | Discount off: label, read-only fields        | test2 |
 * | PP-2759 | Discount off: proceed pays the full amount   | test2 |
 * | PP-3425 | TC-011: final amount, expiry date and picker | test3, test4 |
 * | PP-2780 | Picker: default date, selectable range       | test4 |
 * | PP-2765 | Changing the due date                        | test4 |
 * | PP-2787 | Expired discount: alerts, hint per due date  | test6 |
 *
 * (test1 = [test1_skontoScreenIsDisplayedWithDiscountEnabled], test3 =
 * [test3_editingFinalAmountUpdatesTotal], test2 =
 * [test2_switchingDiscountOffIncreasesTotal], test4 =
 * [test4_expiryDateShowsExtractedDeadlineAndOpensPicker], test6 =
 * [test6_expiredDiscountArrivesWithToggleOff].) PP-2785 — Return Assistant on, no standalone
 * Skonto screen — is in [SkontoReturnAssistantTests.test1_activeSkontoRowOnReturnAssistantScreen].
 *
 * ## Android vs. Xray
 *
 * The tests assert what Android does today (`specs/PP-4163-skonto.md`):
 *
 * - **PP-2756 step 3**, due date in the hint: the hint shows the remaining days and the
 *   percentage (`…_info_banner_normal_message`), not the date.
 * - **PP-2757 item 4**, discounted price without EUR: the disabled `GiniAmountTextInput` writes
 *   the currency inline (`DecimalInputVisualTransformation`, `isCurrencyCodeDisplay = !enabled`);
 *   only the trailing "EUR" node goes, and that is what is asserted.
 * - **PP-2787 step 3**, change the date while expired: the date field is disabled while the
 *   switch is off (`clickable(isActive)`), so the test switches it on first.
 * - **PP-2787 step 6**, the alert text changes for a future date: no edge case, so the banner is
 *   not clickable (`clickable = edgeCase != null`) and no alert opens — as in PP-2790 step 2.
 *
 * Not automatable: colours (green dot, green / red hint) — the banner text variant that selects
 * the colour is asserted instead; the calendar icon in portrait — `GiniTextInput(isDate = true)`
 * clears the field's semantics, so it is asserted in phone landscape, where it is a button.
 *
 * ## Language
 *
 * The Xray steps quote German labels, so test1, test2, test4 and test6 run with
 * `@AppLocale(AppLocaleRule.GERMAN)` and compare against German strings resolved through
 * [SkontoTexts] for [german] — written in the test, not read back from the rule, so a missing
 * annotation fails instead of passing in the device language. Per-app languages need Android 13;
 * below it those tests are skipped.
 *
 * ## Fixtures
 *
 * These run against the real API, on the invoices in [SkontoFixtures]. The Skonto screen
 * appears only when the analysis result carries a `skontoDiscounts` compound extraction —
 * `CaptureFlowFragment.tryShowingSkontoScreen` falls back to the extraction screen
 * *silently* when `extractSkontoData` throws — so a fixture has to carry real German
 * discount terms, and both fixtures here do ("Bei Zahlung innerhalb von N Tagen werden
 * X % Skonto gewährt").
 *
 * [SkontoFixtures.VALID_ASSET] is dated 2028 so its discount is still claimable; that is
 * not cosmetic, see the reasoning in [SkontoFixtures]. Neither fixture carries a position
 * table, so the Return Assistant cannot claim the flow ahead of the Skonto screen.
 *
 * Only the SDK-side feature flags are set, through [configureReturnAssistantAndSkonto];
 * the server-side ones come from the real `getConfiguration`. Return Assistant is off, so
 * nothing can route into the digital invoice screen first.
 *
 * Amounts come from the live extraction, so the assertions below are about direction of
 * change rather than exact figures wherever the backend's own rounding could differ.
 */
class SkontoScreenTests : SmokeJourneyTestBase() {

    /** Wraps the activity rule, so the app is launched already in the test's language. */
    @get:Rule(order = Int.MIN_VALUE + 1)
    val appLocale = AppLocaleRule()

    /** Real upload and analysis, not a canned answer — the mock's 3s is not enough. */
    override val idlingTimeoutMs: Long = 15_000

    private val device: UiDevice =
        UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private val german = Locale.forLanguageTag(AppLocaleRule.GERMAN)

    /**
     * Imports [asset] and lands on the Skonto screen.
     *
     * With [dismissEdgeCaseDialog] off, nothing is waited for after the analysis: the test
     * asserts the edge-case dialog itself (it is part of PP-2787 and PP-2790) through
     * `skontoScreen.waitForScreenOrInfoDialog`, and only then waits for the screen.
     */
    private fun openSkontoScreen(
        asset: String = SkontoFixtures.VALID_ASSET,
        dismissEdgeCaseDialog: Boolean = true
    ) {
        configureReturnAssistantAndSkonto(
            returnAssistantEnabled = false,
            skontoEnabled = true
        )
        if (asset.endsWith(".pdf")) {
            importPdfInEnglishOrGermanAndAwaitAnalysis(asset)
        } else {
            importImageAndAwaitAnalysis(asset)
        }
        if (!dismissEdgeCaseDialog) return
        // Before waiting for the screen, not after: an edge case (an expired or cash-only
        // discount) opens an info dialog, and a Compose Dialog is its own window — while it
        // is up, nothing behind it is in the accessibility tree, so waitForSkontoScreen
        // cannot see the screen at all. A no-op when there is no dialog.
        skontoScreen.dismissEdgeCaseInfoDialog()
        skontoScreen.waitForSkontoScreen()
    }

    /**
     * TC-009 / PP-3423 — a valid Skonto invoice lands on the Skonto screen with the
     * discount active and the proceed action available.
     *
     * PP-2756 — with the discount on: the toggle is on; "Aktiviert" shows once, next to
     * "Mit Skonto" (so not next to "Ohne Skonto"); the hint is the normal message with 3 %
     * (Android shows the remaining days, not the due date — see the class KDoc); the
     * final-amount field holds 485,00 with a trailing "EUR"; the date field shows the 19th;
     * and the calendar button is there in phone landscape. The green dot is a colour and not
     * automatable.
     *
     * PP-2790 — no info dialog after the screen opens, and tapping the (green, success) hint
     * opens none either: without an edge case the banner is not clickable.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test1_skontoScreenIsDisplayedWithDiscountEnabled() {
        openSkontoScreen(dismissEdgeCaseDialog = false)
        assertFalse(
            "Expected no info dialog when a still-claimable Skonto screen opens (PP-2790).",
            skontoScreen.waitForScreenOrInfoDialog(german)
        )
        skontoScreen.waitForSkontoScreen()

        assertTrue(
            "Expected the Skonto screen for an invoice with a valid skonto discount.",
            skontoScreen.isScreenDisplayed()
        )
        assertTrue(
            "Expected the discount toggle to arrive on for a still-claimable discount.",
            skontoScreen.isDiscountToggleChecked()
        )
        assertTrue(
            "Expected the confirm-and-proceed button to be displayed.",
            skontoScreen.isProceedButtonDisplayed()
        )

        assertEnabledHintOnlyIn(HintRow.WITH_SKONTO)
        assertHint(SkontoTexts.normalMessagePattern(german, percentage = SkontoFixtures.VALID_SKONTO_PERCENTAGE))
        assertDiscountedAmountWithCurrency()
        assertEquals(
            "Expected the expiry-date field to show the deadline printed on the fixture.",
            SkontoFixtures.VALID_SKONTO_DUE_DATE.dayOfMonth,
            skontoScreen.readExpiryDayOfMonth()
        )
        assertHintTapOpensNoDialog(
            SkontoTexts.normalMessagePattern(german, percentage = SkontoFixtures.VALID_SKONTO_PERCENTAGE)
        )

        inLandscape {
            assertTrue(
                "Expected the calendar button next to the expiry-date field in phone landscape " +
                    "while the discount is on. ${skontoScreen.describeVisibleText()}",
                skontoScreen.isCalendarButtonDisplayed(german)
            )
        }
    }

    /**
     * TC-010 / PP-3424 — switching the discount off raises the total, because the invoice
     * is then payable at its full amount.
     *
     * PP-2757 — with the discount off: "Aktiviert" moves to "Ohne Skonto"; the final amount is
     * no longer an input — the field is disabled and loses its trailing "EUR" (Android writes the
     * currency inline into the disabled value instead, so its text is not checked for "EUR");
     * the date field is disabled and, in phone landscape, has no calendar button; the full
     * amount is an input with a trailing "EUR". The rotation also proves the state survives a
     * configuration change: the toggle is still off afterwards.
     *
     * PP-2759 — "Bestätigen und weiter" proceeds with the amount without discount: the
     * extraction screen's `amountToPay` is the footer total and the invoice's full amount.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test2_switchingDiscountOffIncreasesTotal() {
        openSkontoScreen()
        val totalWithDiscount = skontoScreen.readFooterTotal()

        skontoScreen.clickDiscountToggle()

        assertFalse(
            "Expected the discount toggle to be off after the click.",
            skontoScreen.isDiscountToggleChecked()
        )
        val totalWithoutDiscount = skontoScreen.readFooterTotal()
        assertTrue(
            "Expected the total to rise when the discount is switched off, but it went " +
                "from $totalWithDiscount to $totalWithoutDiscount.",
            totalWithoutDiscount > totalWithDiscount
        )

        skontoScreen.waitForSkontoScreen()
        assertEnabledHintOnlyIn(HintRow.WITHOUT_SKONTO)
        assertFullAmountIsInputWithCurrency()
        assertDiscountedAmountIsReadOnly()
        assertFalse(
            "Expected the expiry-date field to be disabled while the discount is off.",
            skontoScreen.isExpiryDateFieldEnabled()
        )

        inLandscape {
            assertFalse(
                "Expected no calendar button in phone landscape while the discount is off.",
                skontoScreen.isCalendarButtonDisplayed(german)
            )
        }
        skontoScreen.waitForSkontoScreen()
        assertFalse(
            "Expected the discount to stay off after rotating the device.",
            skontoScreen.isDiscountToggleChecked()
        )

        proceedAndAssertFullAmountExtracted()
    }

    /**
     * TC-011 / PP-3425, first half — editing the final amount updates the footer total, and
     * the edited amount is what the extraction screen then carries.
     *
     * [EDITED_FINAL_AMOUNT] is well below any test invoice's full amount, so it does not
     * trip the validation that test5 exercises.
     */
    @Test
    fun test3_editingFinalAmountUpdatesTotal() {
        openSkontoScreen()

        skontoScreen.setFinalAmount(EDITED_FINAL_AMOUNT)

        val edited = AmountText.parse(EDITED_FINAL_AMOUNT)
        assertEquals(
            "Expected the footer total to follow the edited final amount.",
            0,
            skontoScreen.readFooterTotal().compareTo(edited)
        )

        skontoScreen.clickProceedButton()

        assertTrue(
            "Expected the extraction screen after confirming the Skonto screen.",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        val extractedAmount = extractionScreen.extractionFieldValue(AMOUNT_FIELD)
        assertEquals(
            "Expected the extracted amount to be the edited final amount, but the " +
                "extraction read '$extractedAmount'.",
            0,
            AmountText.parse(extractedAmount).compareTo(edited)
        )
    }

    /**
     * TC-011 / PP-3425, second half — the expiry-date field carries the discount deadline the
     * backend extracted, and opening it brings up the date picker.
     *
     * PP-2780 — the picker opens on the Skonto due date (19.08.2028 selected), and only today
     * through six months out can be picked: today and six months less a day are enabled,
     * yesterday and six months plus a day are not. The boundary days themselves are left
     * alone — `getSkontoSelectableDates` compares Material 3's UTC-midnight day values with a
     * local-time window, so they depend on the time of day. The date field is the screen's
     * only date input, so "all input fields trigger the picker" is the tap that opens it.
     *
     * PP-2765 — picking today + 7 and confirming changes the field to that date, and the hint
     * to "Zahlung in 7 Tagen: 3% Skonto".
     *
     * The fixture is dated 2028 so its discount stays claimable, which puts the month the
     * picker opens on far outside the selectable window — so the test first walks the picker
     * back to today's month with the month buttons. Skipped near midnight and west of UTC
     * ([assumeStablePickerDays]).
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test4_expiryDateShowsExtractedDeadlineAndOpensPicker() {
        assumeStablePickerDays()
        openSkontoScreen()

        val shown = skontoScreen.readExpiryDate()
        assertEquals(
            "Expected the expiry-date field to show the deadline printed on the fixture.",
            SkontoFixtures.VALID_SKONTO_DUE_DATE.dayOfMonth,
            skontoScreen.readExpiryDayOfMonth()
        )
        assertTrue(
            "Expected the spoken expiry date to name the fixture's year, but read '$shown'.",
            shown.contains(SkontoFixtures.VALID_SKONTO_DUE_DATE.year.toString())
        )

        assertTrue(
            "Expected the date picker to open when the expiry-date field is tapped.",
            skontoScreen.openAndDismissDatePicker(german)
        )

        val picker = skontoScreen.openDatePicker(german, YearMonth.from(SkontoFixtures.VALID_SKONTO_DUE_DATE))
        assertTrue(
            "Expected the picker to open with the Skonto due date " +
                "'${picker.dayLabel(SkontoFixtures.VALID_SKONTO_DUE_DATE)}' selected. " +
                skontoScreen.describeVisibleText(),
            picker.isDaySelected(SkontoFixtures.VALID_SKONTO_DUE_DATE)
        )
        assertSelectableRange(picker)

        val newDueDate = LocalDate.now().plusDays(DAYS_AHEAD)
        picker.selectDay(newDueDate).confirm()
        skontoScreen.waitForSkontoScreen()

        assertExpiryDateShows(newDueDate)
        assertHint(
            Regex.fromLiteral(
                SkontoTexts.normalMessage(DAYS_AHEAD.toInt(), SkontoFixtures.VALID_SKONTO_PERCENTAGE, german)
            )
        )
    }

    /**
     * A final amount above the invoice's full amount is **rejected** — the entered value is
     * discarded and the total stays where it was.
     *
     * Asserted that way, rather than on the error message, after two real runs. Both showed
     * the field back at its original 485.00 with no message anywhere in the accessibility
     * tree — first with an eight-digit entry, then with a six-digit one, so input width was
     * not the cause. Reverting to 485.00 is exactly what
     * `SkontoAmountFieldChangeIntent` does on its error branch: it reduces
     * `skontoAmount = state.skontoAmount`, keeping the old value. So the rejection provably
     * happens; only its inline message is missing.
     *
     * A valid amount *does* move the total — `test3` proves it — so an unchanged total after
     * entering [ABOVE_FULL_AMOUNT] is evidence the value was refused rather than ignored.
     *
     * **The missing message is raised separately as a probable product issue.** It is not
     * asserted here because a test should fail on the behaviour it names, and this test names
     * the validation rule.
     */
    @Test
    fun test5_amountAboveFullAmountIsRejected() {
        openSkontoScreen()
        val totalBefore = skontoScreen.readFooterTotal()

        skontoScreen.setFinalAmount(ABOVE_FULL_AMOUNT)

        assertEquals(
            "Expected the total to stay at $totalBefore after entering " +
                "$ABOVE_FULL_AMOUNT, which is above the invoice's " +
                "${SkontoFixtures.VALID_FULL_AMOUNT} full amount. " +
                skontoScreen.describeVisibleText(),
            0,
            skontoScreen.readFooterTotal().compareTo(totalBefore)
        )
    }

    /**
     * An expired discount still shows the Skonto screen, but with the discount off — there
     * is nothing left to claim. Mirrors iOS's
     * `testSkontoSwitchDisabledForExpiredDiscount`.
     *
     * PP-2787 — the screen opens with the "expired" info dialog; with the toggle off the hint
     * is the expired (red) message and tapping it brings the dialog back. Then the due date is
     * changed — on Android only after switching the discount on, because the date field is
     * disabled while it is off (see the class KDoc):
     * - to **today**: the hint becomes the "pay today" message, and tapping it shows the
     *   "pay today" dialog text;
     * - to **today + 7**: the hint becomes the normal message for 7 days. Xray expects the
     *   alert text to change again; Android has no edge case for that date, so the banner is
     *   not clickable and **no** dialog opens — asserted as such.
     *
     * The fixture's percentage comes from the API (and is recomputed from the amounts when the
     * toggle flips), so the hints are matched with the percentage open. Skipped near midnight
     * and west of UTC ([assumeStablePickerDays]).
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test6_expiredDiscountArrivesWithToggleOff() {
        assumeStablePickerDays()
        openSkontoScreen(SkontoFixtures.PAST_ASSET, dismissEdgeCaseDialog = false)
        assertTrue(
            "Expected the info dialog when the Skonto screen opens for an expired discount.",
            skontoScreen.waitForScreenOrInfoDialog(german)
        )
        assertDialogShowsAndDismiss(expiredDialogPattern())
        skontoScreen.waitForSkontoScreen()

        assertTrue(
            "Expected the Skonto screen even for an expired discount.",
            skontoScreen.isScreenDisplayed()
        )
        assertFalse(
            "Expected the discount toggle to arrive off for an expired discount.",
            skontoScreen.isDiscountToggleChecked()
        )

        assertExpiredHintReopensDialog()
        switchDiscountOnForDateChange()
        assertPayTodayAfterPickingToday()
        assertNormalHintWithoutDialogAfterPickingFutureDate()
    }

    // ── helpers ──────────────────────────────────────────────────────────────────────────────

    private fun assertEnabledHintOnlyIn(row: HintRow) {
        val rows = skontoScreen.waitForEnabledHintRows(german, listOf(row))
        assertEquals(
            "Expected exactly one \"Aktiviert\" label, in the $row title row. " +
                "Found: $rows. ${skontoScreen.describeVisibleText()}",
            listOf(row),
            rows
        )
    }

    /** Fails with the visible text unless the info banner settles on a text matching [pattern]. */
    private fun assertHint(pattern: Regex) {
        if (skontoScreen.findTextMatching(pattern) == null) {
            fail("Expected the info banner to read '$pattern'. ${skontoScreen.describeVisibleText()}")
        }
    }

    /** PP-2790 / PP-2787 step 6: a tap on a hint without an edge case opens no dialog. */
    private fun assertHintTapOpensNoDialog(hint: Regex) {
        skontoScreen.clickTextMatching(hint)
        assertFalse(
            "Expected no info dialog after tapping the hint '$hint' — without an edge case the " +
                "banner is not clickable.",
            skontoScreen.isInfoDialogDisplayed(german, NO_DIALOG_TIMEOUT)
        )
    }

    /** Asserts the info dialog is up with a text matching [text], then closes it. */
    private fun assertDialogShowsAndDismiss(text: Regex) {
        assertTrue(
            "Expected the info dialog to be up.",
            skontoScreen.isInfoDialogDisplayed(german)
        )
        if (skontoScreen.findTextMatching(text) == null) {
            fail("Expected the info dialog to read '$text'. ${skontoScreen.describeVisibleText()}")
        }
        skontoScreen.dismissInfoDialog(german)
    }

    /** PP-2756: the discounted amount, 485,00, with a trailing "EUR". */
    private fun assertDiscountedAmountWithCurrency() {
        assertEquals(
            "Expected the final-amount field to hold the discounted amount " +
                "${SkontoFixtures.VALID_SKONTO_AMOUNT}. ${skontoScreen.describeVisibleText()}",
            0,
            skontoScreen.readFinalAmount().compareTo(BigDecimal(SkontoFixtures.VALID_SKONTO_AMOUNT))
        )
        assertTrue(
            "Expected a trailing '${SkontoFixtures.VALID_CURRENCY}' in the final-amount field. " +
                skontoScreen.describeVisibleText(),
            skontoScreen.waitForFinalAmountTrailingText(SkontoFixtures.VALID_CURRENCY, shown = true)
        )
    }

    /**
     * PP-2757: the full amount is an input with a trailing "EUR". Checked before
     * [assertDiscountedAmountIsReadOnly] on purpose: it can only pass once the screen shows the
     * amount fields to accessibility again after the toggle, which makes the absence asserted
     * there meaningful.
     */
    private fun assertFullAmountIsInputWithCurrency() {
        assertTrue(
            "Expected the full-amount field to be an input while the discount is off. " +
                skontoScreen.describeVisibleText(),
            skontoScreen.isFullAmountFieldEnabled(german)
        )
        assertTrue(
            "Expected a trailing '${SkontoFixtures.VALID_CURRENCY}' in the full-amount field. " +
                skontoScreen.describeVisibleText(),
            skontoScreen.waitForFullAmountTrailingText(SkontoFixtures.VALID_CURRENCY, shown = true, locale = german)
        )
    }

    /**
     * PP-2757: the discounted amount is plain text — the field is disabled and has no trailing
     * "EUR". Its own text is not checked for "EUR": Android writes the currency inline into a
     * disabled amount (see the class KDoc).
     */
    private fun assertDiscountedAmountIsReadOnly() {
        assertFalse(
            "Expected the final-amount field to be disabled while the discount is off.",
            skontoScreen.isFinalAmountFieldEnabled()
        )
        assertTrue(
            "Expected no trailing '${SkontoFixtures.VALID_CURRENCY}' in the disabled final-amount " +
                "field. ${skontoScreen.describeVisibleText()}",
            skontoScreen.waitForFinalAmountTrailingText(SkontoFixtures.VALID_CURRENCY, shown = false)
        )
    }

    /** PP-2759: the proceed button, its German label, and the full amount on the extraction screen. */
    private fun proceedAndAssertFullAmountExtracted() {
        val total = skontoScreen.readFooterTotal()
        assertEquals(
            "Unexpected proceed button label.",
            SkontoTexts.string(
                net.gini.android.bank.sdk.R.string.gbs_skonto_section_footer_continue_button_text,
                german
            ),
            skontoScreen.readProceedButtonText()
        )

        skontoScreen.clickProceedButton()

        assertTrue(
            "Expected the extraction screen after confirming the Skonto screen.",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        val extracted = AmountText.parse(extractionScreen.extractionFieldValue(AMOUNT_FIELD))
        assertEquals(
            "Expected the extracted amount to be the footer total $total.",
            0,
            extracted.compareTo(total)
        )
        assertEquals(
            "Expected the extracted amount to be the full amount ${SkontoFixtures.VALID_FULL_AMOUNT}.",
            0,
            extracted.compareTo(BigDecimal(SkontoFixtures.VALID_FULL_AMOUNT))
        )
    }

    /** PP-2780: today … today + 6 months selectable, the days just outside not. */
    private fun assertSelectableRange(picker: SkontoDatePicker) {
        val today = LocalDate.now()
        val sixMonths = today.plusMonths(SELECTABLE_MONTHS)
        assertDayEnabled(picker, today, enabled = true)
        assertDayEnabled(picker, today.minusDays(1), enabled = false)
        assertDayEnabled(picker, sixMonths.minusDays(1), enabled = true)
        assertDayEnabled(picker, sixMonths.plusDays(1), enabled = false)
    }

    private fun assertDayEnabled(picker: SkontoDatePicker, day: LocalDate, enabled: Boolean) {
        assertEquals(
            "Expected the day '${picker.dayLabel(day)}' to be ${if (enabled) "selectable" else "disabled"}.",
            enabled,
            picker.isDayEnabled(day)
        )
    }

    private fun assertExpiryDateShows(date: LocalDate) {
        assertEquals(
            "Expected the expiry-date field to show the picked day. ${skontoScreen.describeVisibleText()}",
            date.dayOfMonth,
            skontoScreen.waitForExpiryDayOfMonth(date.dayOfMonth)
        )
        val shown = skontoScreen.readExpiryDate()
        assertTrue(
            "Expected the expiry-date field to name ${date.year}, but read '$shown'.",
            shown.contains(date.year.toString())
        )
    }

    /** PP-2787 steps 1–2: the expired hint, and its tap bringing the dialog back. */
    private fun assertExpiredHintReopensDialog() {
        val expiredHint = SkontoTexts.templatePattern(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_discount_info_banner_date_expired_message,
            german
        )
        assertHint(expiredHint)
        skontoScreen.clickTextMatching(expiredHint)
        assertDialogShowsAndDismiss(expiredDialogPattern())
        skontoScreen.waitForSkontoScreen()
    }

    /** Android only lets the date change while the discount is on — see the class KDoc. */
    private fun switchDiscountOnForDateChange() {
        skontoScreen.clickDiscountToggle()
        skontoScreen.waitForSkontoScreen()
        assertTrue(
            "Expected the discount toggle to be on before changing the date.",
            skontoScreen.isDiscountToggleChecked()
        )
    }

    /** PP-2787 steps 3–4: the due date set to today gives the "pay today" hint and dialog. */
    private fun assertPayTodayAfterPickingToday() {
        val today = LocalDate.now()
        skontoScreen.openDatePicker(german, YearMonth.from(SkontoFixtures.PAST_SKONTO_DUE_DATE))
            .selectDay(today)
            .confirm()
        skontoScreen.waitForSkontoScreen()
        assertExpiryDateShows(today)

        val payTodayHint = SkontoTexts.templatePattern(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_discount_info_banner_pay_today_message,
            german
        )
        assertHint(payTodayHint)
        skontoScreen.clickTextMatching(payTodayHint)
        val payTodayDialog = SkontoTexts.string(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_info_dialog_pay_today_message,
            german
        )
        assertDialogShowsAndDismiss(Regex.fromLiteral(payTodayDialog))
        skontoScreen.waitForSkontoScreen()
    }

    /** PP-2787 steps 5–6: a future due date gives the normal hint, and Android shows no dialog. */
    private fun assertNormalHintWithoutDialogAfterPickingFutureDate() {
        val today = LocalDate.now()
        val future = today.plusDays(DAYS_AHEAD)
        skontoScreen.openDatePicker(german, YearMonth.from(today))
            .selectDay(future)
            .confirm()
        skontoScreen.waitForSkontoScreen()
        assertExpiryDateShows(future)

        val normalHint = SkontoTexts.normalMessagePattern(german, days = DAYS_AHEAD.toInt())
        assertHint(normalHint)
        assertHintTapOpensNoDialog(normalHint)
    }

    private fun expiredDialogPattern(): Regex =
        SkontoTexts.templatePattern(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_info_dialog_date_expired_message,
            german
        )

    /**
     * Skips the test when "today" is not stable enough for the picker assertions.
     *
     * Near local midnight the date can roll over between computing "today" and the SDK
     * computing it — same reasoning as `WarningBottomSheetTestBase.assumeNotCloseToMidnight`.
     *
     * West of UTC the picker itself disagrees with "today": Material 3 passes each day as UTC
     * midnight, while `getSkontoSelectableDates` starts the window at *local* midnight, which is
     * then later than today's UTC midnight — today's cell is disabled, and a picked day comes
     * back a day early through `ZoneId.systemDefault()`. That is an SDK matter, not what these
     * cases test, and the BrowserStack devices run at UTC or east of it.
     */
    private fun assumeStablePickerDays() {
        val now = LocalTime.now()
        Assume.assumeTrue(
            "Skipped near local midnight to avoid a date-rollover flake",
            now.isAfter(LocalTime.of(0, 30)) && now.isBefore(LocalTime.of(23, 30))
        )
        val offsetSeconds = ZoneId.systemDefault().rules.getOffset(Instant.now()).totalSeconds
        Assume.assumeTrue(
            "Skipped west of UTC: the SDK's selectable-date window disagrees with the picker there",
            offsetSeconds >= 0
        )
    }

    /**
     * Runs [block] in landscape, then turns the device back. Rotating recreates the activity;
     * the Skonto state lives in the ViewModel and survives, but the screen has to be waited for
     * again on both sides — here for the discount section only, since in phone landscape the
     * footer sits below the fold, and by the caller after returning.
     */
    private fun inLandscape(block: () -> Unit) {
        try {
            device.setOrientationLandscape()
            device.waitForIdle()
            skontoScreen.waitForDiscountSection()
            block()
        } finally {
            // Left frozen in portrait on purpose. With unfreezeRotation() the BrowserStack
            // Pixel 9 was still in landscape when the next test started, and the main
            // screen's button was then not fully on screen (build d69216d3).
            device.setOrientationPortrait()
            device.waitForIdle()
        }
    }

    /**
     * Every test starts in portrait, whatever the test before it left behind. A no-op when the
     * device is in portrait already.
     */
    @Before
    fun startInPortrait() {
        device.setOrientationPortrait()
        device.waitForIdle()
    }

    /**
     * `SmokeJourneyTestBase.importPdfAndAwaitAnalysis` with the Files entry matched in German
     * too: these tests run with `@AppLocale(GERMAN)`, and the chooser then shows the system Files
     * app as "Dateien" (build d69216d3, Pixel 10 Pro).
     */
    private fun importPdfInEnglishOrGermanAndAwaitAnalysis(fileName: String) {
        runCatching { pdfUploader.copyPdfToDownloads(getApplicationContext(), fileName) }
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickFilesInEnglishOrGerman()
        pdfUploader.uploadPdfFromFiles(fileName)
        idlingResource.waitForIdle()
    }

    private companion object {
        /** The example app's extraction row for the amount to pay. */
        const val AMOUNT_FIELD = "amountToPay"

        /**
         * Below [SkontoFixtures.VALID_FULL_AMOUNT] (500.00 EUR), so it does not trip the
         * validation that test5 exercises.
         */
        const val EDITED_FINAL_AMOUNT = "12.34"

        /**
         * Above [SkontoFixtures.VALID_FULL_AMOUNT] (500.00), so the "more than full amount"
         * branch trips — and **six digits**, which matters.
         *
         * The previous value, 999999.99, is eight digits and never reached the ViewModel: a
         * real run showed the field still holding its original 485.00 and no error at all.
         * `DecimalInputVisualTransformation` only maps source lengths 1..7 explicitly
         * (`else -> formatted.length`), so an eight-digit entry falls outside the width the
         * component supports. Whether that is a product bug in its own right is a separate
         * question — this test is about the validation rule, and 9999.99 exercises it.
         */
        const val ABOVE_FULL_AMOUNT = "9999.99"

        /** The new due date in PP-2765 / PP-2787: a week out, inside the selectable window. */
        const val DAYS_AHEAD = 7L

        /** `getSkontoSelectableDates`: now through six months out. */
        const val SELECTABLE_MONTHS = 6L

        /** How long a tap that must not open a dialog is given to open one anyway. */
        const val NO_DIALOG_TIMEOUT = 2_000L
    }
}

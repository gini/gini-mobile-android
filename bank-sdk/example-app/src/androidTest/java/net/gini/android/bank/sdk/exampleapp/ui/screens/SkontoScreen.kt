package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.os.SystemClock
import androidx.test.espresso.Espresso
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import net.gini.android.bank.sdk.exampleapp.ui.resources.AmountText
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources
import net.gini.android.bank.sdk.exampleapp.ui.resources.SkontoTexts
import java.math.BigDecimal
import java.time.YearMonth
import java.util.Locale

/**
 * Page object for the standalone Skonto screen (`SkontoFragment`).
 *
 * The screen is Jetpack Compose, so its controls are addressed by Compose test tag rather
 * than by view id. `SkontoFragment` opts its Compose root into
 * `testTagsAsResourceId`, which surfaces each tag to UiAutomator as the node's
 * resource-id — so a tag is matched with `By.res("<tag>")`, taking the bare tag string
 * and *not* a `package:id/name` form the way [AppResources.resId] builds for XML views.
 *
 * The tag literals below are a deliberate copy of `SkontoTestTags` in
 * `bank-sdk/sdk/src/main/java/net/gini/android/bank/sdk/capture/skonto/SkontoTestTags.kt`.
 * That object is `internal` to `bank-sdk:sdk`, so this module cannot import it; the two
 * must be edited together and are greppable by the literal string.
 *
 * Everything that is *not* tagged is matched by a string resolved from the SDK's own
 * `R.string` at runtime, never by a hard-coded German or English literal — the screen's
 * copy is translated, and the date-picker dialog is a separate Compose root that does not
 * inherit the `testTagsAsResourceId` opt-in.
 */
class SkontoScreen {

    private val device: UiDevice =
        UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun sdkString(resId: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(resId)

    // region element lookup

    private fun requireTagged(tag: String, timeout: Long = DEFAULT_TIMEOUT): UiObject2 =
        device.wait(Until.findObject(By.res(tag)), timeout)
            ?: error(
                "No node with Compose test tag '$tag'. ${describeCurrentScreen()}"
            )

    /**
     * Names the screen actually on display, for the failure message.
     *
     * Worth the effort because the interesting failure is almost never "the tag is missing".
     * `CaptureFlowFragment.tryShowingSkontoScreen` falls back to the extraction screen
     * *silently* whenever `extractSkontoData` throws — which it does for any analysis result
     * without a `skontoDiscounts` compound extraction. A message that only blamed the test
     * tag sent a whole BrowserStack run's diagnosis in the wrong direction once already.
     */
    private fun describeCurrentScreen(): String {
        val onExtractionScreen =
            device.hasObject(By.res(AppResources.resId("transfer_summary")))
        val onDigitalInvoice = device.hasObject(By.res(AppResources.resId("line_items")))
        val onSkontoScreen = device.hasObject(By.res(DISCOUNT_TITLE))

        return when {
            onExtractionScreen -> "The EXTRACTION screen is showing instead of the Skonto " +
                "screen, so the SDK never routed to Skonto: the analysis result carried no " +
                "`skontoDiscounts` compound extraction, or the skonto flags were off. Check " +
                "that the fixture still extracts skonto (SkontoFixtures — a regenerated " +
                "fixture must be re-validated against the API) and that BOTH the SDK-side " +
                "flag and the backend's client-configuration flag are enabled."

            onDigitalInvoice -> "The DIGITAL INVOICE screen is showing: the result carried " +
                "`lineItems`, so the Return Assistant claimed the flow before Skonto."

            onSkontoScreen -> "The Skonto screen IS showing, so this particular tag is " +
                "genuinely missing — check SkontoTestTags and its use in SkontoScreenContent."

            else -> "No recognised screen is showing (not Skonto, extraction or digital " +
                "invoice). The flow may still be analysing, or it hit an error or " +
                "no-results screen."
        }
    }

    /**
     * Waits for the Skonto screen to settle. Anchored on the discount section title, which
     * the screen cannot render without, rather than on the footer — the footer animates in
     * and is the last thing to appear.
     */
    fun waitForSkontoScreen(): SkontoScreen {
        requireTagged(DISCOUNT_TITLE, SCREEN_TIMEOUT)
        // Wait for the two elements the tests actually interact with, not just the title.
        // The title appears as soon as the section composes, while the amount field and the
        // animated footer settle a moment later — acting before then makes an edit or a read
        // race the initial composition.
        requireTagged(FINAL_AMOUNT_FIELD, SCREEN_TIMEOUT)
        requireTagged(FOOTER_TOTAL, SCREEN_TIMEOUT)
        return this
    }

    /** Whether the Skonto screen is on screen right now. Safe for a negative assertion. */
    fun isScreenDisplayed(): Boolean =
        device.wait(Until.hasObject(By.res(DISCOUNT_TITLE)), DEFAULT_TIMEOUT) == true

    // endregion

    // region discount toggle

    fun isDiscountToggleChecked(): Boolean = requireTagged(DISCOUNT_SWITCH).isChecked

    fun clickDiscountToggle(): SkontoScreen {
        val toggle = requireTagged(DISCOUNT_SWITCH)
        val before = toggle.isChecked
        toggle.click()
        // The switch state drives a recomposition of the whole section, so wait for the
        // flip rather than reading straight back and racing it.
        device.wait(Until.findObject(By.res(DISCOUNT_SWITCH).checked(!before)), DEFAULT_TIMEOUT)
            ?: error("Discount toggle did not change from checked=$before after the click.")
        return this
    }

    // endregion

    // region amounts

    /**
     * Reads the footer total, once it has stopped moving, as a number.
     *
     * `FooterSection` animates the total through `animateFloatAsState` and formats the text
     * from the animating value, so a single read lands on an in-flight frame and compares the
     * wrong number. This polls until two consecutive reads agree, which is what makes the
     * before/after comparisons in the tests meaningful.
     *
     * Returned as [BigDecimal] rather than [String] because those comparisons need an
     * ordering, and "1.234,56 €" against "1.334,56 €" is not one.
     */
    fun readFooterTotal(): BigDecimal {
        var previous = AmountText.parse(requireTagged(FOOTER_TOTAL).text)
        val deadline = SystemClock.uptimeMillis() + ANIMATION_SETTLE_TIMEOUT
        while (SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(ANIMATION_POLL_INTERVAL)
            val current = AmountText.parse(requireTagged(FOOTER_TOTAL).text)
            if (current.compareTo(previous) == 0) return current
            previous = current
        }
        return previous
    }

    /**
     * Types [value] into the final-amount field and dismisses the keyboard.
     *
     * `GiniAmountTextInput` recomputes on every keystroke, so nothing here waits for focus
     * loss — the keyboard is closed only so it cannot cover a later assertion. Closed with
     * `Espresso.closeSoftKeyboard()` rather than `device.pressBack()`: if the keyboard
     * happens to be down already (hardware keyboard on a device rack, or the IME dismissed
     * by the accessibility set-text), a back press reaches the activity and pops the Skonto
     * screen, and every later failure then points at the wrong cause. Closing the keyboard
     * is a no-op when it is not showing.
     */
    fun setFinalAmount(value: String): SkontoScreen {
        val field = requireTagged(FINAL_AMOUNT_FIELD)
        field.click()
        field.text = value
        Espresso.closeSoftKeyboard()
        return this
    }

    // endregion

    // region expiry date

    /**
     * The expiry date as the field exposes it to accessibility — a *spoken* date such as
     * "7th of September 2026" (English) or "7. September 2026" (other locales), followed by
     * the field's label.
     *
     * Read from `contentDescription`, not `text`, because `GiniTextInput` applies
     * `Modifier.clearAndSetSemantics { contentDescription = getSpokenDateForTalkBack(text) + labelText }`
     * when `isDate = true` — to stop TalkBack reading the date twice. `clearAndSetSemantics`
     * wipes the descendants' semantics, so the node has **no text property at all** and
     * reading `.text` returns empty. That is what made the first attempt at this fail with
     * "Could not read a day of month from expiry date ''".
     */
    fun readExpiryDate(): String = requireTagged(EXPIRY_DATE_FIELD).contentDescription ?: ""

    /**
     * The day-of-month currently shown in the expiry-date field.
     *
     * Taken as the first run of digits in the spoken date, which both locale formats lead
     * with ("7th of September…", "7. September…").
     */
    fun readExpiryDayOfMonth(): Int {
        val spoken = readExpiryDate()
        return DAY_PREFIX.find(spoken)?.value?.toIntOrNull()
            ?: error(
                "Could not read a day of month from the expiry-date field's " +
                    "contentDescription '$spoken'."
            )
    }

    /**
     * Opens the expiry-date picker, confirms it appeared, and dismisses it again.
     *
     * The dialog is `GiniDatePickerDialog` — a Material 3 `DatePicker` in its own Compose
     * root — so its nodes carry no test tags and are matched by the SDK's own
     * `gc_date_picker_select` and `gc_date_picker_cancel` strings.
     *
     * Returns whether it opened, so a test can assert on it.
     *
     * There is deliberately no "pick a day" counterpart. `getSkontoSelectableDates` limits
     * the picker to now through six months out, while a fixture whose discount is still
     * claimable has to be dated years ahead — so no day in the month the picker opens on is
     * selectable, and a tap on one silently does nothing. Changing the date stays a manual
     * step.
     */
    fun openAndDismissDatePicker(): Boolean {
        val selectLabel = sdkString(net.gini.android.capture.R.string.gc_date_picker_select)
        openExpiryDatePicker(selectLabel)

        val cancelLabel = sdkString(net.gini.android.capture.R.string.gc_date_picker_cancel)
        val cancel = device.wait(Until.findObject(By.text(cancelLabel)), DEFAULT_TIMEOUT)
            ?: error("Date picker opened but has no '$cancelLabel' button to dismiss it.")
        cancel.click()
        device.wait(Until.gone(By.text(selectLabel)), DEFAULT_TIMEOUT)
        return true
    }

    /**
     * Opens the expiry-date picker, waiting for its confirm button to prove it opened.
     *
     * Needs more than a plain click. The field is a `readOnly` Compose text field whose
     * `.clickable` never fires — `BasicTextField` consumes the tap first — which is exactly
     * why the SDK opens the picker from an interaction source instead:
     *
     * ```
     * val pressed by dueDateOnClickSource.collectIsPressedAsState()
     * LaunchedEffect(key1 = pressed) { if (pressed) onDatePickerVisibilityChanged(true) }
     * ```
     *
     * `collectIsPressedAsState()` is only true *while the press is held*, and UiAutomator's
     * `click()` is a down-up fast enough that the recomposition may never observe it. So a
     * click is tried first and a long click — a real press-and-hold — is the fallback. The
     * field is `readOnly` and `focusable(false)`, so a hold raises no text-selection UI.
     */
    private fun openExpiryDatePicker(selectLabel: String) {
        val field = requireTagged(EXPIRY_DATE_FIELD)
        field.click()
        if (device.wait(Until.hasObject(By.text(selectLabel)), PICKER_OPEN_TIMEOUT) == true) return

        requireTagged(EXPIRY_DATE_FIELD).longClick()
        if (device.wait(Until.hasObject(By.text(selectLabel)), PICKER_OPEN_TIMEOUT) == true) return

        error(
            "Date picker did not open after a click and a long click on the expiry-date " +
                "field — no '$selectLabel' button appeared. ${describeVisibleText()}"
        )
    }

    /**
     * Dismisses the edge-case info dialog if it is up.
     *
     * The SDK opens it whenever `SkontoScreenState.Ready.edgeCaseInfoDialogVisible` is set —
     * an expired discount, a cash-only discount, or the last claimable day. It is a Compose
     * `Dialog`, i.e. its own semantics owner, so it does not inherit the screen's
     * `testTagsAsResourceId` opt-in and has to be matched by the SDK's own OK-button string.
     * A no-op when no dialog is showing.
     */
    fun dismissEdgeCaseInfoDialog(): SkontoScreen {
        val okLabel = sdkString(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_info_dialog_ok_button_text
        )
        device.wait(Until.findObject(By.text(okLabel)), DEFAULT_TIMEOUT)?.let { button ->
            button.click()
            device.wait(Until.gone(By.text(okLabel)), DEFAULT_TIMEOUT)
        }
        return this
    }

    /**
     * Whether the inline validation error for [resId] is showing under the amount field.
     * The message carries a `%1$s` placeholder in some cases, so only the literal prefix
     * before the first placeholder is matched.
     *
     * **Deliberately uncalled.** `SkontoScreenTests` test5 asserts that an amount above the
     * invoice total is *rejected*, not that the error is announced, because
     * `..._skonto_amount_more_than_full_amount` reaches the accessibility tree on neither
     * device — reproduced across two builds with two input widths. This helper is the
     * assertion that test should make once that is fixed; it stays so the fix is a one-line
     * change rather than a rewrite.
     */
    fun isAmountValidationErrorDisplayed(resId: Int): Boolean {
        val message = sdkString(resId).substringBefore("%1\$s").trim()
        return device.wait(Until.hasObject(By.textContains(message)), DEFAULT_TIMEOUT) == true
    }

    /**
     * Every piece of text currently in the accessibility tree, for a failure message.
     *
     * Exists because "the expected error was not displayed" is not a diagnosis: it does not
     * say whether the error is absent, worded differently, or rendered somewhere this
     * selector cannot see. It has already earned its keep twice — it is what revealed that
     * Material 3 labels a day cell with a full date, and that an eight-digit amount never
     * reaches the field. Call it only on the failure path; it walks the whole tree.
     */
    fun describeVisibleText(): String {
        val texts = device.findObjects(By.textContains(""))
            .mapNotNull { it.text?.takeIf(String::isNotBlank) }
            .distinct()
        val descriptions = device.findObjects(By.clazz(".*".toPattern()))
            .mapNotNull { it.contentDescription?.takeIf(String::isNotBlank) }
            .distinct()
        return "Visible text: $texts; contentDescriptions: $descriptions"
    }

    fun isProceedButtonDisplayed(): Boolean =
        device.wait(Until.hasObject(By.res(PROCEED_BUTTON)), DEFAULT_TIMEOUT) == true

    fun clickProceedButton(): SkontoScreen {
        requireTagged(PROCEED_BUTTON).click()
        return this
    }

    // endregion

    // region Screen state, in a given locale
    //
    // Everything below resolves its strings for the Locale the test names (SkontoTexts.string),
    // not through sdkString, so a German test compares against German whatever language the
    // instrumentation context reports.

    /**
     * Whether the Skonto screen is on screen at this instant — no waiting. For a negative
     * assertion on another screen (the Return Assistant screen), where [isScreenDisplayed] would
     * spend its whole timeout before reporting the expected `false`.
     */
    fun isScreenDisplayedNow(): Boolean = device.hasObject(By.res(DISCOUNT_TITLE))

    /**
     * Waits for the discount section only. [waitForSkontoScreen] also needs the footer, which in
     * phone landscape moves into the scrolling column below the fold and is not in the
     * accessibility tree until scrolled to.
     */
    fun waitForDiscountSection(): SkontoScreen {
        requireTagged(DISCOUNT_TITLE, SCREEN_TIMEOUT)
        return this
    }

    /**
     * Waits until either the Skonto screen or its edge-case info dialog is up, and returns
     * whether it was the dialog.
     *
     * Needed because the two exclude each other in the accessibility tree: while the dialog — a
     * Compose `Dialog`, its own window — is up, nothing of the screen behind it is visible, so a
     * plain [waitForSkontoScreen] would time out on a screen that is there. When the screen shows
     * first, the dialog still gets [DIALOG_ABSENT_TIMEOUT] to appear: both come from the same
     * initial state, but the dialog's window attaches a frame or two later.
     */
    fun waitForScreenOrInfoDialog(locale: Locale): Boolean {
        val okButton = By.text(infoDialogOkLabel(locale))
        val deadline = SystemClock.uptimeMillis() + SCREEN_TIMEOUT
        var dialogShown: Boolean? = null
        while (dialogShown == null && SystemClock.uptimeMillis() < deadline) {
            dialogShown = when {
                device.wait(Until.hasObject(okButton), ANIMATION_POLL_INTERVAL) == true -> true
                device.hasObject(By.res(DISCOUNT_TITLE)) -> isInfoDialogDisplayed(locale, DIALOG_ABSENT_TIMEOUT)
                else -> null
            }
        }
        return dialogShown
            ?: error("Neither the Skonto screen nor its info dialog appeared. ${describeCurrentScreen()}")
    }

    /** Whether the edge-case info dialog is up, recognised by its OK button in [locale]. */
    fun isInfoDialogDisplayed(locale: Locale, timeout: Long = DEFAULT_TIMEOUT): Boolean =
        device.wait(Until.hasObject(By.text(infoDialogOkLabel(locale))), timeout) == true

    /**
     * Closes the edge-case info dialog with its OK button in [locale]. Unlike
     * [dismissEdgeCaseInfoDialog] this is not a no-op without a dialog: a test calling it has
     * just asserted the dialog, so a missing one is a failure.
     */
    fun dismissInfoDialog(locale: Locale): SkontoScreen {
        val okButton = By.text(infoDialogOkLabel(locale))
        val button = device.wait(Until.findObject(okButton), DEFAULT_TIMEOUT)
            ?: error("No info dialog to dismiss. ${describeVisibleText()}")
        button.click()
        device.wait(Until.gone(okButton), DEFAULT_TIMEOUT)
        return this
    }

    private fun infoDialogOkLabel(locale: Locale): String =
        SkontoTexts.string(net.gini.android.bank.sdk.R.string.gbs_skonto_section_info_dialog_ok_button_text, locale)

    /**
     * The first node whose whole text matches [pattern], or `null` after [timeout].
     *
     * Used for the info banner and the info dialog, neither of which has a test tag (the dialog
     * is its own Compose root). The banner's percentage is drawn from an `animateFloatAsState`,
     * so its text passes through in-between values for a moment; waiting for a match, rather than
     * reading once, is what lets the assertion see the settled text.
     */
    fun findTextMatching(pattern: Regex, timeout: Long = DEFAULT_TIMEOUT): UiObject2? =
        device.wait(Until.findObject(By.text(pattern.toPattern())), timeout)

    /**
     * Taps the node whose text matches [pattern] — the info banner. The banner's `Row` is the
     * clickable and its `Text` the node carrying the text; a tap on the text lands inside the
     * row, which is what a user's tap does too.
     */
    fun clickTextMatching(pattern: Regex): SkontoScreen {
        val node = findTextMatching(pattern)
            ?: error("No text matching '$pattern' to tap. ${describeVisibleText()}")
        node.click()
        return this
    }

    /** Which title row a "• Aktiviert" / "• Active" label sits in. */
    enum class HintRow { WITH_SKONTO, WITHOUT_SKONTO, ELSEWHERE }

    /**
     * The row of every "• Aktiviert" label on screen, waiting up to [ANIMATION_SETTLE_TIMEOUT]
     * for the list to become [expected] and returning the last list read.
     *
     * The label sits in an `AnimatedVisibility` in each section's title row, so right after the
     * toggle the outgoing label can still be on screen next to the incoming one. A label belongs
     * to a row when its vertical centre lies within that row's title — the label and the title
     * are vertically centred in the same `Row`. The "Mit Skonto" title is found by its tag, the
     * "Ohne Skonto" title by its text in [locale].
     */
    fun waitForEnabledHintRows(locale: Locale, expected: List<HintRow>): List<HintRow> {
        var rows = enabledHintRows(locale)
        pollUntil(ANIMATION_SETTLE_TIMEOUT) {
            rows = enabledHintRows(locale)
            rows == expected
        }
        return rows
    }

    private fun enabledHintRows(locale: Locale): List<HintRow> {
        // The resource starts with spaces and a bullet ("  •  Aktiviert"); match the trimmed text.
        val label = SkontoTexts.string(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_discount_hint_label_enabled,
            locale
        ).trim()
        val withoutTitleText = SkontoTexts.string(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_without_discount_title,
            locale
        )
        val withTitle = device.findObject(By.res(DISCOUNT_TITLE))?.visibleBounds
        val withoutTitle = device.findObject(By.text(withoutTitleText))?.visibleBounds
        return device.findObjects(By.textContains(label)).map { node ->
            val centreY = node.visibleCenter.y
            when {
                withTitle != null && centreY in withTitle.top..withTitle.bottom -> HintRow.WITH_SKONTO
                withoutTitle != null && centreY in withoutTitle.top..withoutTitle.bottom -> HintRow.WITHOUT_SKONTO
                else -> HintRow.ELSEWHERE
            }
        }
    }

    /**
     * The final-amount field's value as a number. The field reports its *displayed* text — the
     * `DecimalInputVisualTransformation` output, with the currency appended while it is disabled —
     * which [AmountText.parse] reads either way.
     */
    fun readFinalAmount(): BigDecimal = AmountText.parse(requireTagged(FINAL_AMOUNT_FIELD).text)

    /**
     * Whether the final-amount field accepts input. A disabled Compose `TextField` reports
     * `isEnabled = false`; it is disabled exactly while the discount is off.
     */
    fun isFinalAmountFieldEnabled(): Boolean = requireTagged(FINAL_AMOUNT_FIELD).isEnabled

    /**
     * Whether the expiry-date field opens its picker.
     *
     * Not the text field's own enabled state: `GiniTextInput(isDate = true)` wraps the field in
     * `clearAndSetSemantics`, which drops every semantics property set inside it, the text
     * field's `disabled` included. What survives is what the Skonto screen puts *outside* that
     * wrapper — in portrait, `Modifier.clickable(isActive)`, which marks the node disabled while
     * the discount is off. So in portrait this reads exactly "the discount is on".
     */
    fun isExpiryDateFieldEnabled(): Boolean = requireTagged(EXPIRY_DATE_FIELD).isEnabled

    /** Whether the full-amount ("Betrag ohne Abzug") field accepts input. */
    fun isFullAmountFieldEnabled(locale: Locale): Boolean = requireFullAmountField(locale).isEnabled

    /**
     * Waits until the final-amount field's trailing [text] (the currency code) is [shown] or
     * not, and returns whether that state was reached. See [hasTrailingText].
     *
     * The field itself has to be found for either answer: for a second after the toggle the
     * screen hides both amount fields from accessibility (`hideFieldsForTalkBack`), and a field
     * that is not there must not pass as "no trailing text".
     */
    fun waitForFinalAmountTrailingText(text: String, shown: Boolean): Boolean =
        pollUntil(ANIMATION_SETTLE_TIMEOUT) {
            device.findObject(By.res(FINAL_AMOUNT_FIELD))?.let { hasTrailingText(it, text) == shown } ?: false
        }

    /** [waitForFinalAmountTrailingText] for the full-amount field. */
    fun waitForFullAmountTrailingText(text: String, shown: Boolean, locale: Locale): Boolean =
        pollUntil(ANIMATION_SETTLE_TIMEOUT) {
            findFullAmountField(locale)?.let { hasTrailingText(it, text) == shown } ?: false
        }

    /**
     * Whether [field] shows [text] as its trailing content — the "EUR" after an amount.
     *
     * The trailing `Text` lives in the text field's decoration box, so in the accessibility tree
     * it is a descendant of the field's node; that is checked first. As a fallback, any node with
     * exactly [text] whose centre lies inside the field's bounds also counts, in case a Compose
     * version reports it outside the field's subtree. Exact text, so the field's own value — which
     * carries the currency inline while disabled ("485,00 EUR") — never counts as trailing.
     */
    private fun hasTrailingText(field: UiObject2, text: String): Boolean {
        if (field.hasObject(By.text(text))) return true
        val bounds = field.visibleBounds
        return device.findObjects(By.text(text)).any { bounds.contains(it.visibleCenter.x, it.visibleCenter.y) }
    }

    /**
     * The full-amount field: the text field that is neither tagged field. It has no tag, so it is
     * picked as the untagged `EditText` whose subtree holds its label, falling back to the lowest
     * untagged `EditText` — the "Ohne Skonto" section is below the discount section.
     */
    private fun findFullAmountField(locale: Locale): UiObject2? {
        val label = SkontoTexts.string(
            net.gini.android.bank.sdk.R.string.gbs_skonto_section_without_discount_field_amount_hint,
            locale
        )
        val candidates = device.findObjects(By.clazz(EDIT_TEXT))
            .filter { it.resourceName != FINAL_AMOUNT_FIELD && it.resourceName != EXPIRY_DATE_FIELD }
        return candidates.firstOrNull { it.hasObject(By.text(label)) }
            ?: candidates.maxByOrNull { it.visibleBounds.top }
    }

    private fun requireFullAmountField(locale: Locale): UiObject2 {
        var field: UiObject2? = null
        pollUntil(DEFAULT_TIMEOUT) {
            field = findFullAmountField(locale)
            field != null
        }
        return field ?: error("No full-amount text field on the Skonto screen. ${describeVisibleText()}")
    }

    /**
     * The proceed button's label. `GiniButton` is a Material `Button` whose `Text` is a child
     * node, so the label is read from the button itself or, failing that, from its descendants.
     */
    fun readProceedButtonText(): String {
        val button = requireTagged(PROCEED_BUTTON)
        return button.text?.takeIf(String::isNotBlank)
            ?: button.findObjects(By.textContains(""))
                .mapNotNull { it.text?.takeIf(String::isNotBlank) }
                .joinToString(" ")
    }

    /**
     * The expiry-date field's day of month once it reads [expectedDay], or the last value read
     * after [DEFAULT_TIMEOUT]. A picked date reaches the field through the ViewModel, a moment
     * after the picker closes.
     */
    fun waitForExpiryDayOfMonth(expectedDay: Int): Int {
        var day = readExpiryDayOfMonth()
        pollUntil(DEFAULT_TIMEOUT) {
            day = readExpiryDayOfMonth()
            day == expectedDay
        }
        return day
    }

    /**
     * Whether the calendar button is next to the expiry-date field, in **phone landscape**.
     *
     * Only there is it in the accessibility tree: in portrait the calendar is a plain icon inside
     * the date field, and `GiniTextInput(isDate = true)` clears the field's semantics; in phone
     * landscape `SkontoDueDateInputSection` moves it out as an `IconButton` with the
     * `gbs_skonto_calendar_icon_content_description` description, shown while the discount is on.
     *
     * Landscape leaves little height, so the screen is scrolled until the date field is in view
     * (and a little further, so a button beside a field at the bottom edge is not clipped) before
     * looking. Fails when the date field itself cannot be found — then a "no button" answer would
     * mean nothing.
     */
    fun isCalendarButtonDisplayed(locale: Locale): Boolean {
        val description = SkontoTexts.string(
            net.gini.android.bank.sdk.R.string.gbs_skonto_calendar_icon_content_description,
            locale
        )
        scrollDownUntil(By.res(EXPIRY_DATE_FIELD))
            ?: error("The expiry-date field is not on screen, even after scrolling. ${describeVisibleText()}")
        device.findObject(By.scrollable(true))?.scroll(Direction.DOWN, EXTRA_SCROLL_PERCENT)
        return device.wait(Until.hasObject(By.desc(description)), CALENDAR_BUTTON_TIMEOUT) == true
    }

    private fun scrollDownUntil(selector: BySelector): UiObject2? {
        var found = device.findObject(selector)
        val scrollable = device.findObject(By.scrollable(true))
        var canScroll = scrollable != null
        var scrolls = 0
        while (found == null && canScroll && scrolls < MAX_SCROLLS) {
            canScroll = scrollable?.scroll(Direction.DOWN, SCROLL_PERCENT) == true
            found = device.findObject(selector)
            scrolls++
        }
        return found
    }

    /**
     * Opens the expiry-date picker and returns its page object. [displayedMonth] is the month
     * of the date the field shows right now: the picker opens on it, and [SkontoDatePicker]
     * navigates from there.
     */
    fun openDatePicker(locale: Locale, displayedMonth: YearMonth): SkontoDatePicker {
        openExpiryDatePicker(SkontoTexts.string(net.gini.android.capture.R.string.gc_date_picker_select, locale))
        return SkontoDatePicker(this, locale, displayedMonth).awaitDisplayedMonth()
    }

    /** [openAndDismissDatePicker] with the picker's buttons in [locale]. */
    fun openAndDismissDatePicker(locale: Locale): Boolean {
        val selectLabel = SkontoTexts.string(net.gini.android.capture.R.string.gc_date_picker_select, locale)
        openExpiryDatePicker(selectLabel)

        val cancelLabel = SkontoTexts.string(net.gini.android.capture.R.string.gc_date_picker_cancel, locale)
        val cancel = device.wait(Until.findObject(By.text(cancelLabel)), DEFAULT_TIMEOUT)
            ?: error("Date picker opened but has no '$cancelLabel' button to dismiss it.")
        cancel.click()
        device.wait(Until.gone(By.text(selectLabel)), DEFAULT_TIMEOUT)
        return true
    }

    /**
     * Polls [condition] until it holds or [timeout] passes; the same settle loop as
     * [readFooterTotal]. A node recomposed between lookup and read throws
     * [StaleObjectException], which counts as "not yet".
     */
    private fun pollUntil(timeout: Long, condition: () -> Boolean): Boolean {
        val deadline = SystemClock.uptimeMillis() + timeout
        var holds = evaluate(condition)
        while (!holds && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(ANIMATION_POLL_INTERVAL)
            holds = evaluate(condition)
        }
        return holds
    }

    private fun evaluate(condition: () -> Boolean): Boolean =
        try {
            condition()
        } catch (ignored: StaleObjectException) {
            false
        }

    // endregion

    private companion object {
        const val DEFAULT_TIMEOUT = 5_000L

        /**
         * How long to wait for the Skonto screen's own composition, *not* for the analysis
         * that precedes it — `SkontoScreenTests` runs against the real API and does its
         * waiting through `SmokeJourneyTestBase.idlingTimeoutMs`, so by the time these
         * lookups run the navigation has already happened.
         *
         * Deliberately not the 30s an earlier revision used: six tests each burning 30s
         * before failing is what starved a BrowserStack session and left most of the class
         * unreported.
         */
        const val SCREEN_TIMEOUT = 10_000L

        /** Long enough for the footer's animateFloatAsState to come to rest. */
        const val ANIMATION_SETTLE_TIMEOUT = 5_000L
        const val ANIMATION_POLL_INTERVAL = 150L

        /** Per attempt at opening the date picker; two attempts are made. */
        const val PICKER_OPEN_TIMEOUT = 3_000L

        /** Leading digits of a spoken date ("19th of August 2028", "19. August 2028"). */
        val DAY_PREFIX = "^\\d{1,2}".toRegex()

        // Mirrors SkontoTestTags in bank-sdk:sdk — see the class KDoc.
        const val DISCOUNT_SWITCH = "skontoDiscountSwitch"
        const val DISCOUNT_TITLE = "skontoDiscountTitle"
        const val FINAL_AMOUNT_FIELD = "skontoFinalAmountField"
        const val EXPIRY_DATE_FIELD = "skontoExpiryDateField"
        const val FOOTER_TOTAL = "skontoFooterTotal"
        const val PROCEED_BUTTON = "skontoProceedButton"

        /** How long the info dialog gets to appear once the screen is up (see waitForScreenOrInfoDialog). */
        const val DIALOG_ABSENT_TIMEOUT = 1_500L

        /** For the landscape calendar button, once its field is in view. */
        const val CALENDAR_BUTTON_TIMEOUT = 2_000L

        const val SCROLL_PERCENT = 0.5f
        const val EXTRA_SCROLL_PERCENT = 0.3f
        const val MAX_SCROLLS = 6

        const val EDIT_TEXT = "android.widget.EditText"
    }
}

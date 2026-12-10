package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import java.util.Locale
import net.gini.android.capture.R as CaptureR

/**
 * Page object for the capture SDK's IBAN selection sheet (`IBANSelectionSheet`), which "Proceed
 * anyway" opens on top of the QR-vs-printed and combined fraud warnings.
 *
 * On phones it is a `ModalBottomSheet`, on tablets a `Dialog`; either way it has its own window,
 * no test tags, and repeats the warning's labels and IBANs. Every lookup is therefore scoped to
 * the sheet's window (see [ComposeSheetFinder]) and resolved from capture-sdk's string resources
 * at runtime (see [FraudTexts]).
 *
 * The sheet is never scrolled upwards: it is a draggable bottom sheet on phones, and a downward
 * swipe at the top of its content would drag it closed.
 */
class IbanSelectionScreen {

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private val title: String
        get() = FraudTexts.string(CaptureR.string.gc_fraud_select_iban_title)

    private val continueLabel: String
        get() = FraudTexts.string(CaptureR.string.gc_fraud_select_iban_continue)

    val errorText: String
        get() = FraudTexts.string(CaptureR.string.gc_fraud_select_iban_error)

    private val finder = ComposeSheetFinder(
        anchorTexts = {
            listOf(
                title,
                FraudTexts.string(CaptureR.string.gc_fraud_select_iban_footnote),
                continueLabel
            )
        },
        canScrollUp = false,
        spokenForm = FraudTexts::spokenFormOf
    )

    fun waitForSheet(timeoutMs: Long = SHEET_TIMEOUT): Boolean = finder.waitUntilShown(timeoutMs)

    fun isSheetDisplayed(): Boolean = finder.isShown()

    fun waitForSheetGone(timeoutMs: Long = SHEET_TIMEOUT): Boolean = finder.waitUntilGone(timeoutMs)

    /**
     * What the sheet shows for [qrIban] and [printedIbans]: the title, the QR code IBAN and every
     * printed IBAN with their labels, the footnote and "Continue". [hintCountryCodes] are the
     * countries whose "From <country>, not the sender's country" hint must show, in the combined
     * case; empty for the QR-vs-printed case.
     *
     * The texts are listed top to bottom, as `IBANSelectionSheet` lays them out: each hint right
     * below the IBAN of its country, footnote and "Continue" last. [missingTexts] only scrolls
     * down, so a text listed after one further down the sheet could be out of view already.
     */
    fun expectedTexts(
        qrIban: String,
        printedIbans: List<String>,
        hintCountryCodes: List<String> = emptyList()
    ): List<String> {
        val hintCodes = hintCountryCodes.map { it.uppercase() }
        val ibanCountries = (listOf(qrIban) + printedIbans).map(FraudTexts::ibanCountry)
        // A code that matches no row is still expected, so a wrong code fails instead of vanishing.
        val unmatchedHints = hintCodes.filterNot { it in ibanCountries }
            .map(FraudTexts::countryHint)
        return listOf(title, FraudTexts.string(CaptureR.string.gc_fraud_qr_iban_label)) +
            rowTexts(qrIban, hintCodes) +
            FraudTexts.string(CaptureR.string.gc_fraud_printed_iban_label) +
            printedIbans.flatMap { rowTexts(it, hintCodes) } +
            unmatchedHints +
            FraudTexts.string(CaptureR.string.gc_fraud_select_iban_footnote) +
            continueLabel
    }

    /** One row's IBAN and, when its country is in [hintCodes], the country hint below it. */
    private fun rowTexts(iban: String, hintCodes: List<String>): List<String> {
        val country = FraudTexts.ibanCountry(iban)
        val hint = if (country in hintCodes) FraudTexts.countryHint(country) else null
        return listOfNotNull(FraudTexts.formatIban(iban), hint)
    }

    /** The texts of [expected] the sheet does not show. Empty when all are there. */
    fun missingTexts(expected: List<String>): List<String> =
        expected.filter { finder.scrollToText(it) == null }

    /** Taps the row of [iban], given unformatted. Returns whether a row was tapped. */
    fun selectIban(iban: String): Boolean = finder.clickText(FraudTexts.formatIban(iban))

    fun clickContinue(): Boolean = finder.clickText(continueLabel)

    /** Waits for "Select an IBAN to continue" under the rows. */
    fun waitForError(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            if (finder.scrollToText(errorText) != null) return true
            SystemClock.sleep(POLL_INTERVAL)
        }
        return finder.scrollToText(errorText) != null
    }

    fun pressBack() {
        device.pressBack()
    }

    // ── Additions for PP-4163 ───────────────────────────────────────────────────────────────────

    /**
     * The radio state of one IBAN row as the accessibility tree reports it. A row is
     * `selectable(role = Role.RadioButton)` with merged semantics, which Compose exposes as one
     * checkable node whose child holds the spoken IBAN as its content description.
     *
     * @property found whether a row for the IBAN was found in the sheet at all
     */
    data class RowState(
        val iban: String,
        val found: Boolean,
        val isRadioRow: Boolean = false,
        val isChecked: Boolean = false,
        val isSelected: Boolean = false,
    ) {
        /**
         * Whether the row is the chosen one. Compose reports a `selectable` row with
         * `Role.RadioButton` as selected on some versions and as checked on others, so either counts.
         */
        val isChosen: Boolean get() = isChecked || isSelected
    }

    /**
     * The error marking of one IBAN row: `semantics { error(message) }` on the row, reported as
     * `isContentInvalid` and `error` (see [AccessibilityTree]).
     *
     * @property found whether a checkable row around the spoken IBAN was found on screen
     */
    data class RowErrorState(
        val iban: String,
        val found: Boolean,
        val isContentInvalid: Boolean = false,
        val error: String? = null,
    )

    /** [expectedTexts], every text and country name resolved in [locale] only. */
    fun expectedTexts(
        qrIban: String,
        printedIbans: List<String>,
        locale: Locale,
        hintCountryCodes: List<String> = emptyList()
    ): List<String> {
        val hintCodes = hintCountryCodes.map { it.uppercase() }
        val ibanCountries = (listOf(qrIban) + printedIbans).map(FraudTexts::ibanCountry)
        val unmatchedHints = hintCodes.filterNot { it in ibanCountries }
            .map { FraudTexts.countryHint(it, locale) }
        return listOf(
            FraudTexts.string(CaptureR.string.gc_fraud_select_iban_title, locale),
            FraudTexts.string(CaptureR.string.gc_fraud_qr_iban_label, locale)
        ) +
            rowTextsIn(qrIban, hintCodes, locale) +
            FraudTexts.string(CaptureR.string.gc_fraud_printed_iban_label, locale) +
            printedIbans.flatMap { rowTextsIn(it, hintCodes, locale) } +
            unmatchedHints +
            FraudTexts.string(CaptureR.string.gc_fraud_select_iban_footnote, locale) +
            FraudTexts.string(CaptureR.string.gc_fraud_select_iban_continue, locale)
    }

    private fun rowTextsIn(iban: String, hintCodes: List<String>, locale: Locale): List<String> {
        val country = FraudTexts.ibanCountry(iban)
        val hint = if (country in hintCodes) FraudTexts.countryHint(country, locale) else null
        return listOfNotNull(FraudTexts.formatIban(iban), hint)
    }

    /**
     * The radio state of the row of each of [ibans] (unformatted), in order. Scrolls down to each
     * row, never up (see the class KDoc), so list the IBANs top to bottom and call this before
     * anything that scrolls to the footer.
     */
    fun rowStates(ibans: List<String>): List<RowState> = ibans.map { iban ->
        finder.scrollToText(FraudTexts.formatIban(iban))
            ?.let { rowStateOf(iban, it) }
            ?: RowState(iban, found = false)
    }

    /** The result of [walkTextsAndRows]. */
    data class TextsAndRows(val missingTexts: List<String>, val rows: List<RowState>)

    /**
     * Whether the whole sheet fits its window. Only then can it be read more than once: it is
     * never scrolled up, so a second walk could not reach rows already scrolled past.
     */
    fun fitsWithoutScrolling(): Boolean = !finder.hasScrollableContent()

    /**
     * [missingTexts] and [rowStates] in one walk down the sheet: each text of [expected] is
     * looked up in order, and when it is the formatted IBAN of one of [ibans] (unformatted), the
     * radio state of that row is read right there. For a sheet taller than its window
     * (landscape), where a second walk could not reach the top rows again, since the sheet is
     * never scrolled up. A row of [ibans] the walk never met is reported as not found.
     */
    fun walkTextsAndRows(expected: List<String>, ibans: List<String>): TextsAndRows {
        val ibanByText = ibans.associateBy(FraudTexts::formatIban)
        val missing = mutableListOf<String>()
        val rows = mutableMapOf<String, RowState>()
        for (text in expected) {
            val node = finder.scrollToText(text)
            val iban = ibanByText[text]
            if (node == null) {
                missing += text
            } else if (iban != null) {
                rows[iban] = rowStateOf(iban, node)
            }
        }
        return TextsAndRows(missing, ibans.map { rows[it] ?: RowState(it, found = false) })
    }

    private fun rowStateOf(iban: String, described: UiObject2): RowState =
        try {
            val row = radioRowOf(described)
            RowState(
                iban = iban,
                found = true,
                isRadioRow = row != null,
                isChecked = row?.isChecked == true,
                isSelected = row?.isSelected == true
            )
        } catch (_: StaleObjectException) {
            RowState(iban, found = false)
        }

    /**
     * The error marking of the row of each of [ibans] (unformatted), read from the accessibility
     * tree. Only checkable rows count, which keeps out the same IBAN's row on the warning behind
     * the sheet: the warning's rows are not selectable.
     */
    fun rowErrorStates(ibans: List<String>): List<RowErrorState> = ibans.map { iban ->
        AccessibilityTree.nodesWithDescriptionContaining(FraudTexts.spokenIban(iban))
            .firstOrNull { it.isCheckable }
            ?.let {
                RowErrorState(
                    iban = iban,
                    found = true,
                    isContentInvalid = it.isContentInvalid,
                    error = it.error
                )
            }
            ?: RowErrorState(iban, found = false)
    }

    /**
     * The radio row around [described], the node whose content description holds the spoken
     * IBAN. `GiniLabeledValue` merges its own semantics, so that node is a child of the
     * `selectable(role = Role.RadioButton)` row, which carries the checkable/checked state (and
     * the error) but no description. `null` when no checkable node is that close above it.
     */
    private fun radioRowOf(described: UiObject2): UiObject2? =
        generateSequence(described) { it.parent }
            .take(MAX_ROW_LEVELS_UP + 1)
            .firstOrNull { it.isCheckable }

    /**
     * How often each of [ibans] (unformatted) shows as a row of the sheet, counted while the
     * sheet is walked from where it is (the top, right after it opened) to the bottom. See
     * [ComposeSheetFinder.collectDescriptionsTopToBottom] for the limitation.
     */
    fun ibanRowCounts(ibans: List<String>): Map<String, Int> {
        val spoken = ibans.associateWith(FraudTexts::spokenIban)
        val rows = finder.collectDescriptionsTopToBottom(spoken.values.toList())
        return spoken.mapValues { (_, spokenIban) -> rows.count { spokenIban in it } }
    }

    /**
     * The system back gesture: an edge swipe from the left, see [SystemGestures]. A back gesture
     * only with gesture navigation.
     */
    fun performBackGesture(): Boolean = SystemGestures.backSwipeFromLeftEdge()

    /**
     * Swipes the sheet down from its drag handle / title area. On a phone that drags the sheet
     * closed; the tablet dialog has no such gesture. Returns `false` when the sheet is not open.
     */
    fun swipeDown(): Boolean = finder.swipeDownFromTop()

    private companion object {
        /** The row sits right above the node with the IBAN's description; a little slack. */
        const val MAX_ROW_LEVELS_UP = 3
        const val SHEET_TIMEOUT = 10_000L
        const val ELEMENT_TIMEOUT = 5_000L
        const val POLL_INTERVAL = 200L
    }
}

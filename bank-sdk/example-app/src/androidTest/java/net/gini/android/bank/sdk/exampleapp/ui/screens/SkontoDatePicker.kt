package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.os.SystemClock
import android.text.format.DateFormat
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import net.gini.android.bank.sdk.exampleapp.ui.resources.SkontoTexts
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.util.Locale
import androidx.compose.material3.R as Material3R
import net.gini.android.capture.R as CaptureR

/**
 * Page object for the Skonto screen's expiry-date picker (`GiniDatePickerDialog`), opened with
 * [SkontoScreen.openDatePicker].
 *
 * The dialog is a Material 3 `DatePicker` (`showModeToggle = false`) in its own Compose root, so
 * nothing in it carries a test tag. Everything is matched by what Material 3 itself puts into the
 * accessibility tree, in the language the test names ([locale]):
 *
 * - **Day cells** carry their full date as text, not the bare day number — the day number's own
 *   `Text` is `clearAndSetSemantics {}`, and the cell sets `text = <description>` on itself. The
 *   description is the date formatted with `DatePickerDefaults.YearMonthWeekdayDaySkeleton`
 *   (`yMMMMEEEEd`) in UTC, e.g. "Samstag, 19. August 2028"; today's cell is prefixed with
 *   "Heute, ". [dayLabel] builds it the way Material 3's `CalendarModelImpl` does
 *   (`DateFormat.getBestDateTimePattern` + `DateTimeFormatter`), and a cell is matched by a
 *   full-text pattern with an optional "<prefix>, " so the today marker does not hide a cell.
 * - **Month navigation** is the two arrow buttons, whose icons carry Material 3's
 *   `m3c_date_picker_switch_to_previous_month` / `..._next_month` descriptions.
 * - **Confirm / cancel** are the SDK's `gc_date_picker_select` / `gc_date_picker_cancel`.
 *
 * The picker shows one month at a time and UiAutomator only sees what is on screen, so the page
 * object tracks which month is showing ([displayedMonth]) and steps there one click at a time.
 * The picker opens on the month of the date it was given — the field's current due date — which
 * is why [SkontoScreen.openDatePicker] needs that month.
 *
 * **Selected state.** A day cell is a `Surface(selected = …)`, i.e. `Modifier.selectable`. Compose
 * reports `selected` as `AccessibilityNodeInfo.isSelected` only for `Role.Tab`; for any other role
 * it reports it as checkable + checked. Both are read, so the check does not hinge on which one
 * this Compose version uses.
 */
class SkontoDatePicker(
    private val skontoScreen: SkontoScreen,
    private val locale: Locale,
    displayedMonth: YearMonth,
) {

    private val device: UiDevice =
        UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private val dayLabelFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, DAY_LABEL_SKELETON), locale)
            .withDecimalStyle(DecimalStyle.of(locale))

    /** The month the picker is showing, as far as this page object has navigated it. */
    var displayedMonth: YearMonth = displayedMonth
        private set

    /** The accessibility label Material 3 gives [date]'s day cell, without the "today" prefix. */
    fun dayLabel(date: LocalDate): String = date.format(dayLabelFormatter)

    private fun daySelector(date: LocalDate): BySelector =
        By.text(Regex(OPTIONAL_PREFIX + Regex.escape(dayLabel(date))).toPattern())

    /**
     * Fails unless the picker shows [displayedMonth]. Called once on opening, so a wrong starting
     * month — a fixture whose extracted due date moved — fails here with the visible text, rather
     * than as a confusing navigation failure several clicks later.
     */
    internal fun awaitDisplayedMonth(): SkontoDatePicker {
        val anchor = displayedMonth.atDay(ANCHOR_DAY)
        device.wait(Until.findObject(daySelector(anchor)), OPEN_TIMEOUT)
            ?: error(
                "The date picker is not showing $displayedMonth: no day cell labelled " +
                    "'${dayLabel(anchor)}'. ${skontoScreen.describeVisibleText()}"
            )
        return this
    }

    /**
     * Steps the picker month by month until it shows [target], waiting after every click for the
     * new month's cells to arrive and the old month's to leave — the month list animates, and a
     * click during the animation would step from the wrong month.
     */
    fun showMonth(target: YearMonth): SkontoDatePicker {
        var clicks = 0
        while (displayedMonth != target) {
            check(clicks < MAX_MONTH_CLICKS) {
                "Gave up after $clicks month clicks: the picker shows $displayedMonth, not $target. " +
                    skontoScreen.describeVisibleText()
            }
            stepMonth(forward = target.isAfter(displayedMonth))
            clicks++
        }
        return this
    }

    private fun stepMonth(forward: Boolean) {
        val from = displayedMonth
        val to = if (forward) from.plusMonths(1) else from.minusMonths(1)
        val buttonLabel = SkontoTexts.string(
            if (forward) {
                Material3R.string.m3c_date_picker_switch_to_next_month
            } else {
                Material3R.string.m3c_date_picker_switch_to_previous_month
            },
            locale
        )
        val button = device.wait(Until.findObject(By.desc(buttonLabel)), DEFAULT_TIMEOUT)
            ?: error("The date picker has no '$buttonLabel' button. ${skontoScreen.describeVisibleText()}")
        button.click()

        device.wait(Until.findObject(daySelector(to.atDay(ANCHOR_DAY))), MONTH_SWITCH_TIMEOUT)
            ?: error(
                "After '$buttonLabel' the picker did not show $to (from $from). " +
                    skontoScreen.describeVisibleText()
            )
        device.wait(Until.gone(daySelector(from.atDay(ANCHOR_DAY))), MONTH_SWITCH_TIMEOUT)
        displayedMonth = to
    }

    /** Whether [date]'s day cell can be picked. Navigates to its month first. */
    fun isDayEnabled(date: LocalDate): Boolean = requireDayCell(date).isEnabled

    /** Whether [date]'s day cell is the selected one. Navigates to its month first. */
    fun isDaySelected(date: LocalDate): Boolean = isSelected(requireDayCell(date))

    /**
     * Taps [date]'s day cell and waits for it to become the selected one. Only selects it in the
     * picker — [confirm] hands it to the Skonto screen.
     */
    fun selectDay(date: LocalDate): SkontoDatePicker {
        requireDayCell(date).click()
        val selected = pollUntil {
            device.findObject(daySelector(date))?.let { isSelected(it) } == true
        }
        check(selected) {
            "Tapped the day cell '${dayLabel(date)}' but it did not become selected — is the day " +
                "outside the selectable range? ${skontoScreen.describeVisibleText()}"
        }
        return this
    }

    /** Taps the picker's select button and waits for the dialog to close. */
    fun confirm() {
        val selectLabel = SkontoTexts.string(CaptureR.string.gc_date_picker_select, locale)
        val button = device.wait(Until.findObject(By.text(selectLabel)), DEFAULT_TIMEOUT)
            ?: error("The date picker has no '$selectLabel' button. ${skontoScreen.describeVisibleText()}")
        button.click()
        device.wait(Until.gone(By.text(selectLabel)), DEFAULT_TIMEOUT)
    }

    /**
     * [date]'s day cell, after navigating to its month. Matched by text first, which is where
     * Material 3 puts the label. A content description is the fallback, limited to a checkable
     * or clickable node because the picker's headline also carries the selected date in full in
     * its content description ("Aktuelle Auswahl: …") and must not be mistaken for a cell.
     */
    private fun requireDayCell(date: LocalDate): UiObject2 {
        showMonth(YearMonth.from(date))
        val label = dayLabel(date)
        return device.wait(Until.findObject(daySelector(date)), DEFAULT_TIMEOUT)
            ?: device.findObjects(By.descContains(label)).firstOrNull { it.isCheckable || it.isClickable }
            ?: error("No day cell labelled '$label' in $displayedMonth. ${skontoScreen.describeVisibleText()}")
    }

    private fun isSelected(cell: UiObject2): Boolean = cell.isChecked || cell.isSelected

    /**
     * Polls [condition] until it holds or [timeout] passes. A node that recomposes between the
     * lookup and the read throws [StaleObjectException]; that counts as "not yet".
     */
    private fun pollUntil(timeout: Long = DEFAULT_TIMEOUT, condition: () -> Boolean): Boolean {
        val deadline = SystemClock.uptimeMillis() + timeout
        var holds = evaluate(condition)
        while (!holds && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(POLL_INTERVAL)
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

    private companion object {
        const val DEFAULT_TIMEOUT = 5_000L
        const val OPEN_TIMEOUT = 5_000L

        /** Per month step: the switch is a short scroll animation, not a load. */
        const val MONTH_SWITCH_TIMEOUT = 3_000L
        const val POLL_INTERVAL = 150L

        /**
         * Enough to walk from the valid fixture's August 2028 back to today and on to today + 7
         * months; a cap only so that a lost month count fails instead of clicking forever.
         */
        const val MAX_MONTH_CLICKS = 48

        /** A day every month has; its cell proves which month is showing. */
        const val ANCHOR_DAY = 15

        /** `DatePickerDefaults.YearMonthWeekdayDaySkeleton` in Material 3. */
        const val DAY_LABEL_SKELETON = "yMMMMEEEEd"

        /** Material 3 prefixes some cells' labels ("Heute, …"); the date itself always ends it. */
        const val OPTIONAL_PREFIX = "(?:.+, )?"
    }
}

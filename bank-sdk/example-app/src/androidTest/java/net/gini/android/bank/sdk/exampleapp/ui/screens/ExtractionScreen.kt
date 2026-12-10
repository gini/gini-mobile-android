package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.view.ViewGroup
import android.widget.EditText
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.NoMatchingViewException
import androidx.test.espresso.PerformException
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withHint
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiScrollable
import androidx.test.uiautomator.UiSelector
import net.gini.android.bank.sdk.exampleapp.R
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources
import org.hamcrest.Matchers.allOf

class ExtractionScreen {

    // The extraction screen only appears after the Gini API returns results, which can
    // take noticeably longer on remote/BrowserStack devices than the fixed IdlingResource
    // sleep. Wait for the transfer-summary button to actually exist before interacting,
    // so slow network responses don't cause a NoMatchingViewException.
    private fun waitForExtractionScreen() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        // Resolve the package at runtime — the app-under-test's applicationId varies by
        // flavor (e.g. paymentProvider flavors), so don't hard-code it into the resourceId.
        device.findObject(
            UiSelector().resourceId(AppResources.resId("transfer_summary"))
        ).waitForExists(EXTRACTION_TIMEOUT)
    }

    fun clickTransferSummaryButton(): ExtractionScreen {
        waitForExtractionScreen()
        onView(withId(R.id.transfer_summary)).perform(click())
        return this
    }

    fun editTransferSummaryFields(hint: String, value: String) {
        waitForExtractionScreen()
        onView(allOf(withId(R.id.text_value), withHint(hint)))
            .perform(click())
            .perform(replaceText(value))
    }

    fun assertExtractionScreenIsDisplayed(): Boolean {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        return device.findObject(
            UiSelector().resourceId(AppResources.resId("transfer_summary"))
        ).waitForExists(EXTRACTION_TIMEOUT)
    }

    /** Like [assertExtractionScreenIsDisplayed], but checks the current screen without waiting. */
    fun isExtractionScreenDisplayedNow(): Boolean {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        return device.findObject(
            UiSelector().resourceId(AppResources.resId("transfer_summary"))
        ).exists()
    }

    // The scheduled-payment indicator is GONE unless ExtractionsActivity was launched for
    // a CaptureResult.SchedulePayment; a GONE view is absent from the accessibility tree,
    // so exists() distinguishes the schedule path from the pay-now Success path.
    fun isScheduledPaymentIndicatorDisplayed(): Boolean {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        return device.findObject(
            UiSelector().resourceId(AppResources.resId("text_scheduled_payment_indicator"))
        ).exists()
    }

    fun checkTransferSummaryButtonIsClickable(): Boolean {
        waitForExtractionScreen()
        var isTransferSummaryButtonClickable = false
        // When the view isn't found Espresso passes a null view plus the exception, so the
        // view must be null-guarded — otherwise a missing extraction screen surfaces as an
        // opaque NullPointerException instead of a plain assertion failure.
        onView(withId(R.id.transfer_summary))  .check { view, noViewFoundException ->
            if (noViewFoundException == null || (view != null && view.isClickable())) {
                isTransferSummaryButtonClickable = true
            }
        }
        return isTransferSummaryButtonClickable
    }

    /**
     * Value of the extraction row whose label is [extractionName] (the raw extraction key, e.g.
     * "amountToPay"), or null when the extraction is not in the result at all.
     *
     * The rows live in a RecyclerView, so a row that is merely off-screen is absent from the
     * view hierarchy and indistinguishable from a missing extraction. This scrolls the list from
     * the top and only reports null once the list can no longer scroll, so a null here means
     * "no such row anywhere in the list" rather than "not currently visible".
     *
     * Null is NOT how you detect a stripped extraction. The example app re-adds every missing
     * SEPA field as an empty editable row, so keys like `amountToPay` come back as "" and never
     * as null. Use [isExtractionFieldFilled] for that assertion.
     *
     * Matching is on the TextInputLayout hint via Espresso's withHint (EditText.getHint()) rather
     * than on the accessibility node's hintText, so it does not depend on how Material forwards
     * the hint to the accessibility tree.
     */
    fun extractionFieldValue(extractionName: String): String? {
        waitForExtractionScreen()
        val list = UiScrollable(
            UiSelector().resourceId(AppResources.resId("recyclerview_extractions"))
        ).setAsVerticalList()

        runCatching { list.scrollToBeginning(MAX_LIST_SWIPES) }

        do {
            readVisibleFieldValue(extractionName)?.let { return it }
        } while (runCatching { list.scrollForward() }.getOrDefault(false))

        return readVisibleFieldValue(extractionName)
    }

    /**
     * True when the extraction is present and carries a non-blank value.
     *
     * Always ask this rather than "is the row present". The example app re-adds every missing
     * SEPA field as an empty editable row, so an `amountToPay` row exists even after the SDK
     * has stripped the extraction — presence proves nothing, the value does.
     */
    fun isExtractionFieldFilled(extractionName: String): Boolean =
        extractionFieldValue(extractionName)?.isNotBlank() == true

    /**
     * Reads the row currently in the hierarchy, or null when it is not bound. A
     * NoMatchingViewException here means "not on screen", which the caller resolves by
     * scrolling — it is not a test failure.
     */
    private fun readVisibleFieldValue(extractionName: String): String? {
        var value: String? = null
        try {
            onView(allOf(withId(R.id.text_value), withHint(extractionName)))
                .check { view, noViewFoundException ->
                    if (noViewFoundException == null && view is EditText) {
                        value = view.text.toString()
                    }
                }
        } catch (_: NoMatchingViewException) {
            return null
        }
        return value
    }

    /**
     * One extraction row as `ExtractionsActivity` renders it.
     *
     * [isEditable] is the row's `EditText.isEnabled`: `ExtractionsAdapter.onBindViewHolder` sets
     * `isEnabled = name in editableSpecificExtractions` and nothing else, so an enabled field is
     * exactly what the example app means by "editable".
     */
    data class ExtractionRow(val value: String, val isEditable: Boolean)

    /**
     * Every extraction row in the list, keyed by its label — the raw extraction key, which
     * `ExtractionsAdapter` sets as the TextInputLayout hint.
     *
     * The rows live in a RecyclerView, so this scrolls from the top to the end and records the
     * rows bound at each step. A key missing from the result is not in the list at all — not
     * merely off-screen. One pass reads everything, so a test can report all missing keys at once.
     */
    fun readAllExtractionRows(): Map<String, ExtractionRow> {
        waitForExtractionScreen()
        val rows = linkedMapOf<String, ExtractionRow>()
        val list = UiScrollable(
            UiSelector().resourceId(AppResources.resId("recyclerview_extractions"))
        ).setAsVerticalList()

        runCatching { list.scrollToBeginning(MAX_LIST_SWIPES) }

        var swipes = 0
        do {
            collectBoundRows(rows)
        } while (swipes++ < MAX_LIST_SWIPES && runCatching { list.scrollForward() }.getOrDefault(false))

        collectBoundRows(rows)
        return rows
    }

    /**
     * Replaces the text of the row labelled [extractionName] with [value], scrolling the list
     * until the row is on screen.
     *
     * Uses `replaceText` (a plain `setText`), which fires the adapter's TextWatcher, so the new
     * value reaches `ExtractionsActivity.valueChanged` and therefore the map the transfer summary
     * is built from. Unlike [editTransferSummaryFields] it does not assume the row is visible
     * without scrolling, which matters after [readAllExtractionRows] left the list at its end.
     *
     * @throws AssertionError when no row with that label exists anywhere in the list.
     */
    fun replaceExtractionFieldValue(extractionName: String, value: String) {
        waitForExtractionScreen()
        val list = UiScrollable(
            UiSelector().resourceId(AppResources.resId("recyclerview_extractions"))
        ).setAsVerticalList()

        runCatching { list.scrollToBeginning(MAX_LIST_SWIPES) }

        var swipes = 0
        do {
            if (tryReplaceVisibleFieldValue(extractionName, value)) return
        } while (swipes++ < MAX_LIST_SWIPES && runCatching { list.scrollForward() }.getOrDefault(false))

        if (!tryReplaceVisibleFieldValue(extractionName, value)) {
            throw AssertionError(
                "No '$extractionName' row on the extraction screen, so its value could not be edited."
            )
        }
    }

    /**
     * Waits until the extraction screen has closed — `ExtractionsActivity` calls `finish()` right
     * after sending the transfer summary. True once the transfer-summary action is gone.
     */
    fun waitForExtractionScreenToClose(): Boolean {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        return device.findObject(
            UiSelector().resourceId(AppResources.resId("transfer_summary"))
        ).waitUntilGone(EXTRACTION_TIMEOUT)
    }

    /** Records every extraction row currently attached to the RecyclerView. */
    private fun collectBoundRows(into: MutableMap<String, ExtractionRow>) {
        onView(withId(R.id.recyclerview_extractions)).check { view, noViewFoundException ->
            if (noViewFoundException != null) throw noViewFoundException
            val list = view as ViewGroup
            for (index in 0 until list.childCount) {
                // The last item is the TransactionDocsView, which has no text_value field.
                val field = list.getChildAt(index).findViewById<EditText>(R.id.text_value) ?: continue
                val name = field.hint?.toString().orEmpty()
                if (name.isNotEmpty()) {
                    into[name] = ExtractionRow(field.text.toString(), field.isEnabled)
                }
            }
        }
    }

    private fun tryReplaceVisibleFieldValue(extractionName: String, value: String): Boolean =
        try {
            onView(allOf(withId(R.id.text_value), withHint(extractionName), isDisplayed()))
                .perform(replaceText(value))
            true
        } catch (_: NoMatchingViewException) {
            false
        } catch (_: PerformException) {
            false
        }

    companion object {
        private const val EXTRACTION_TIMEOUT = 30_000L
        private const val MAX_LIST_SWIPES = 20
    }
}


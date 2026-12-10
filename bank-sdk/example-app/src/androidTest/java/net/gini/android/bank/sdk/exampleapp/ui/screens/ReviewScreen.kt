package net.gini.android.bank.sdk.exampleapp.ui.screens

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiSelector
import com.google.android.material.tabs.TabLayout
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources
import org.hamcrest.Matchers.allOf

class ReviewScreen {
    fun assertReviewTitleIsDisplayed(): ReviewScreen {
        // By resource, not by "Review": the title follows the app's language (PP-3877).
        onView(withText(net.gini.android.capture.R.string.gc_title_review)).check(matches(isDisplayed()))
        return this
    }

    fun clickProcessButton(): ReviewScreen {
        onView(
            allOf(
                withId(net.gini.android.capture.R.id.gc_button_next),
                withText(net.gini.android.capture.R.string.gc_process_documents)
            )
        )
                .perform(click())
        return this
    }

    fun clickCancelButton(): ReviewScreen {
        onView(
            allOf(withContentDescription("Close")))
                .perform(click())
        return this
    }

    fun clickDeleteButton(): ReviewScreen {
        onView(
            allOf(withId(net.gini.android.capture.R.id.gc_button_delete), withContentDescription("Delete page")))
            .perform(click())
        return this
    }

    fun clickAddMorePagesButton(): ReviewScreen {
        onView(withId(net.gini.android.capture.R.id.gc_add_page)).perform(click())
        return this
    }

    fun pinchToZoomInvoice(): ReviewScreen {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val documentPage = device.findObject(UiSelector().descriptionContains("Document page"))
        documentPage.click()
        documentPage.pinchOut(100, 50)
        return this
    }

    /**
     * Number of pages the Review screen holds, read from its page-indicator dots.
     *
     * `MultiPageReviewFragment.setupTabIndicator` adds exactly one tab to the
     * `gc_tab_indicator` TabLayout per document in the multi-page document, and removes the
     * tab again when a page is deleted — so the tab count is the page count. The count is read
     * rather than the dots' visibility: the indicator is made INVISIBLE (not removed) for a
     * single page, so visibility alone cannot tell one page from many.
     *
     * Espresso reads it on the main thread after the app is idle, so it reflects the bound
     * screen. Throws the underlying [androidx.test.espresso.NoMatchingViewException] when the
     * Review screen is not showing.
     */
    fun pageCount(): Int {
        var count = -1
        val tabIndicator = onView(withId(net.gini.android.capture.R.id.gc_tab_indicator))
        tabIndicator.check { view, noViewFoundException ->
            if (noViewFoundException != null) throw noViewFoundException
            check(view is TabLayout) {
                "Expected gc_tab_indicator to be a TabLayout, but it is ${view?.javaClass?.name}"
            }
            count = view.tabCount
        }
        return count
    }

    /**
     * Waits until the Process button is enabled, i.e. every page has finished uploading.
     *
     * `MultiPageReviewFragment.uploadDocument` disables the button while any page's upload is
     * still running (`updateNextButtonVisibility`), and an Espresso click on a disabled button
     * is silently lost. One page usually finishes before the test taps; with several pages a
     * tap can land in between and the flow never moves on (seen on BrowserStack).
     *
     * Returns false when the button is still disabled after [timeoutMs].
     */
    fun waitForProcessButtonEnabled(timeoutMs: Long = PROCESS_ENABLED_TIMEOUT_MS): Boolean {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        return device.findObject(
            UiSelector()
                .resourceId(AppResources.resId("gc_button_next"))
                .enabled(true)
        ).waitForExists(timeoutMs)
    }

    private companion object {
        /** Uploads of a few pages over the real API; generous for slow remote devices. */
        const val PROCESS_ENABLED_TIMEOUT_MS = 30_000L
    }
}

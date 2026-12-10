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
import net.gini.android.capture.review.RotatableTouchImageViewContainer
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

    /**
     * Taps the page shown on the Review screen, which opens it full screen.
     *
     * `PreviewPagesAdapter` sets the click listener on the page's `gc_image_container`; the
     * click calls `MultiPageReviewFragment.onPageClicked`, which navigates to
     * `ZoomInPreviewFragment`. Found by id rather than by its "Document page" description,
     * so the tap works in every app language.
     */
    fun clickDocumentPage(): ReviewScreen {
        onView(allOf(withId(net.gini.android.capture.R.id.gc_image_container), isDisplayed()))
            .perform(click())
        return this
    }

    /**
     * Whether the full-screen zoom preview (`ZoomInPreviewFragment`) is shown: its image
     * container `gc_rotatable_img_container` and its close button `gc_action_close`
     * (`gc_fragment_zoom_in_preview.xml`) are both on screen.
     *
     * Returns false when either is still missing after [timeoutMs].
     */
    fun isZoomPreviewShown(timeoutMs: Long = ZOOM_PREVIEW_TIMEOUT_MS): Boolean {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val imageContainer = device.findObject(
            UiSelector().resourceId(AppResources.resId("gc_rotatable_img_container"))
        )
        val closeButton = device.findObject(
            UiSelector().resourceId(AppResources.resId("gc_action_close"))
        )
        return imageContainer.waitForExists(timeoutMs) && closeButton.waitForExists(timeoutMs)
    }

    /**
     * Pinches out on the image of the full-screen zoom preview.
     *
     * The target is the `TouchImageView` inside `gc_rotatable_img_container` — the view that
     * handles the zoom gesture — so the pinch can never land on the Review page the preview
     * replaced. Unlike [pinchToZoomInvoice], this does not tap first: call it once
     * [isZoomPreviewShown] is true.
     *
     * The pinch spreads the fingers over most of the image width: `TouchImageView` zooms through
     * a `ScaleGestureDetector`, which ignores the gesture until the fingers are further apart
     * than the system's minimum scaling span.
     */
    fun pinchOutZoomPreview(): ReviewScreen {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        val previewImage = device.findObject(
            UiSelector()
                .resourceId(AppResources.resId("gc_rotatable_img_container"))
                .childSelector(UiSelector().className(IMAGE_VIEW_CLASS))
        )
        check(previewImage.waitForExists(ZOOM_PREVIEW_TIMEOUT_MS)) {
            "The zoom preview's image is not on screen, so it cannot be pinched."
        }
        check(previewImage.pinchOut(PINCH_OUT_PERCENT, PINCH_OUT_STEPS)) {
            "The pinch-out gesture on the zoom preview's image could not be injected."
        }
        return this
    }

    /**
     * The zoom of the full-screen preview image, as `TouchImageView.getCurrentZoom()` reports it:
     * 1.0 at rest, above 1.0 once the image is zoomed in.
     *
     * Read through `RotatableTouchImageViewContainer.getTouchImageView()`, because the
     * `TouchImageView` itself has no id. Espresso reads it on the main thread after the app is
     * idle. Throws the underlying [androidx.test.espresso.NoMatchingViewException] when the
     * zoom preview is not showing.
     */
    fun zoomPreviewCurrentZoom(): Float {
        var zoom = Float.NaN
        onView(withId(net.gini.android.capture.R.id.gc_rotatable_img_container))
            .check { view, noViewFoundException ->
                if (noViewFoundException != null) throw noViewFoundException
                check(view is RotatableTouchImageViewContainer) {
                    "Expected gc_rotatable_img_container to be a RotatableTouchImageViewContainer, " +
                        "but it is ${view?.javaClass?.name}"
                }
                zoom = view.touchImageView.currentZoom
            }
        return zoom
    }

    private companion object {
        /** Uploads of a few pages over the real API; generous for slow remote devices. */
        const val PROCESS_ENABLED_TIMEOUT_MS = 30_000L

        /** Navigation from the Review screen to the zoom preview; generous for remote devices. */
        const val ZOOM_PREVIEW_TIMEOUT_MS = 5_000L

        /** Accessibility class name of `TouchImageView` (an `AppCompatImageView`). */
        const val IMAGE_VIEW_CLASS = "android.widget.ImageView"

        /** Fingers end 90% of the half-width from the centre — well past the minimum scaling span. */
        const val PINCH_OUT_PERCENT = 90

        /** Gesture steps (about 5 ms each), slow enough for the scale detector to follow. */
        const val PINCH_OUT_STEPS = 50
    }
}

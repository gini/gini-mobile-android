package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.view.View
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.IdlingRegistry
import androidx.test.espresso.UiController
import androidx.test.espresso.ViewAction
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiSelector
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.anyOf
import org.hamcrest.Matchers.not

class CaptureScreen {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    /**
     * Whether the camera screen is shown. Checked by its shutter button, which every camera
     * layout has (phone and tablet, portrait and landscape). The "Scan" text is still accepted,
     * but it is not enough on its own: the tablet camera layouts (layout-sw600dp*) have no view
     * with exactly that text at that index, so tablet runs never found the camera screen.
     */
    fun checkScanTextDisplayed(): Boolean {
        val shutterButton = device.findObject(
            UiSelector().resourceId(AppResources.resId("gc_button_camera_trigger"))
        )
        if (shutterButton.waitForExists(CAMERA_SCREEN_TIMEOUT_MS)) return true
        val scanText = device.findObject(
            UiSelector()
                .className("android.widget.TextView")
                .text("Scan")
                .index(1)
        )
        return scanText.exists()
    }

    fun assertCameraTitle(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_camera_title)).check(matches(withText(net.gini.android.capture.R.string.gc_camera_info_label_invoice_and_qr)))
        return this
    }

    fun clickCameraButton(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_button_camera_trigger)).perform(click())
        return this
    }

    fun clickHelpButton(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_action_show_onboarding)).perform(click())
        return this
    }

    fun clickCancelButton(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_navigation_bar)).perform(click())
        return this
    }

    fun assertFlashIconIsDisplayed(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_camera_flash_button_subtitle)).check(
            matches(
                isDisplayed()
            )
        )
        return this
    }

    fun assertFlashIconIsOn(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_camera_flash_button_subtitle)).check(
            matches(
                withText(net.gini.android.capture.R.string.gc_camera_flash_on_subtitle)
            )
        )
        return this
    }

    fun assertFlashIconIsOff(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_camera_flash_button_subtitle)).check(
            matches(
                withText(net.gini.android.capture.R.string.gc_camera_flash_off_subtitle)
            )
        )
        return this
    }

    fun clickFilesButton(): CaptureScreen {
        // Use performClick() directly instead of a touch-based click to bypass the
        // View.isEnabled() check. When isEnabled==false, onTouchEvent() silently consumes
        // the touch without calling the OnClickListener. performClick() calls the listener
        // directly regardless of enabled state.
        onView(withId(net.gini.android.capture.R.id.gc_button_import))
            .perform(object : ViewAction {
                override fun getConstraints(): Matcher<View> = isDisplayed()
                override fun getDescription() = "click files button via performClick"
                override fun perform(uiController: UiController, view: View) {
                    view.performClick()
                    uiController.loopMainThreadUntilIdle()
                }
            })
        return this
    }

    fun clickPhotos(): CaptureScreen {
        withIdlingResource()
        // Where the system photo picker exists (API 33+, FileChooserFragment), the entry is the
        // SDK's own string and follows the app's language (PP-3877). The "Photos" literal stays
        // for older devices, where the entry is the gallery app's own label.
        onView(
            allOf(
                withId(net.gini.android.capture.R.id.gc_app_label),
                anyOf(
                    withText(net.gini.android.capture.R.string.gc_file_chooser_fotos_section_header),
                    withText("Photos")
                )
            )
        ).perform(click())
        return this
    }

    fun clickFiles(): CaptureScreen {
        withIdlingResource()
        onView(
            allOf(withId(net.gini.android.capture.R.id.gc_app_label), withText("Files")))
            .perform(click())
        return this
    }

    /**
     * [clickFiles] for the Files app entry labelled [label]. The entry shows the system Files
     * app's own label, which follows the app's language: "Dateien" in German.
     */
    fun clickFilesLabelled(label: String): CaptureScreen {
        withIdlingResource()
        onView(
            allOf(withId(net.gini.android.capture.R.id.gc_app_label), withText(label))
        ).perform(click())
        return this
    }

    /**
     * [clickFiles] for a test that runs the app in German (`@AppLocale`). The entry is the system
     * Files app's own label, and the chooser loads it in the app's language: "Dateien" in German,
     * so the English-only [clickFiles] finds nothing (PP-4163, `SkontoScreenTests#test6`).
     */
    fun clickFilesInEnglishOrGerman(): CaptureScreen {
        withIdlingResource()
        onView(
            allOf(
                withId(net.gini.android.capture.R.id.gc_app_label),
                anyOf(withText(FILES_APP_LABEL_EN), withText(FILES_APP_LABEL_DE))
            )
        ).perform(click())
        return this
    }

    fun withIdlingResource() {
        val idlingResource = SimpleIdlingResource(500)
        IdlingRegistry.getInstance().register(idlingResource)
        idlingResource.waitForIdle()
    }

    /** The camera screen is up: its trigger button is shown. */
    fun assertCameraTriggerIsDisplayed(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_button_camera_trigger)).check(matches(isDisplayed()))
        return this
    }

    /** Neither the flash button nor its On/Off subtitle is shown on the camera screen. */
    fun assertFlashButtonIsNotDisplayed(): CaptureScreen {
        onView(withId(net.gini.android.capture.R.id.gc_button_flash)).check(matches(not(isDisplayed())))
        onView(withId(net.gini.android.capture.R.id.gc_camera_flash_button_subtitle))
            .check(matches(not(isDisplayed())))
        return this
    }

    private companion object {
        /** The same wait the "Scan" text check used on its own before. */
        const val CAMERA_SCREEN_TIMEOUT_MS = 5_000L

        /** The system Files app's label, as the file chooser shows it in each app language. */
        const val FILES_APP_LABEL_EN = "Files"
        const val FILES_APP_LABEL_DE = "Dateien"
    }
}

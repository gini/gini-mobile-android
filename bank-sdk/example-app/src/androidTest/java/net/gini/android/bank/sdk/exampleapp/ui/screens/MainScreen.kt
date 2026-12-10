package net.gini.android.bank.sdk.exampleapp.ui.screens

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiSelector
import net.gini.android.bank.sdk.exampleapp.R
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources

class MainScreen {
    fun assertDescriptionTitle(): Boolean {
        var isDescriptionTitleDisplayed = false
        onView(withId(R.id.tv_exampleOfPhotoPayment))
            .check { view, _ ->
                if (view.isShown()) {
                    isDescriptionTitleDisplayed = true
                }
            }
        return isDescriptionTitleDisplayed
    }

    fun clickPhotoPaymentButton() {
        onView(withId(R.id.button_startScanner)).perform(click())
    }

    fun clickSettingButton() {
        onView(withId(R.id.text_giniBankVersion)).perform(scrollTo(), click())
    }

    /**
     * Whether the main screen is shown, checked by its photo-payment button. Waits with
     * UiAutomator, so it also covers the return from another activity (e.g. the configuration
     * screen), which Espresso does not wait for.
     */
    fun waitUntilShown(): Boolean =
        UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            .findObject(UiSelector().resourceId(AppResources.resId("button_startScanner")))
            .waitForExists(MAIN_SCREEN_TIMEOUT_MS)

    private companion object {
        const val MAIN_SCREEN_TIMEOUT_MS = 5_000L
    }
}

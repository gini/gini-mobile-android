package net.gini.android.bank.sdk.exampleapp.ui.screens

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withResourceName
import net.gini.android.bank.sdk.exampleapp.R
import org.hamcrest.CoreMatchers.allOf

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
     * Taps the camera icon at the end of the "Enter your IBAN" field, the second entry point
     * (`MainActivity` starts the SDK with `EntryPoint.FIELD` from `setEndIconOnClickListener`).
     *
     * The icon is the `CheckableImageButton` Material inflates from `design_text_input_end_icon.xml`
     * with the id `text_input_end_icon`. It is matched by resource name inside `til_fieldEntryPoint`,
     * so no other field's end icon can match and the test does not compile against Material's `R`.
     */
    fun clickIbanFieldCameraIcon() {
        onView(
            allOf(
                withResourceName(TEXT_INPUT_END_ICON),
                isDescendantOfA(withId(R.id.til_fieldEntryPoint))
            )
        ).perform(click())
    }

    private companion object {
        /** Material's id of the end icon of a `TextInputLayout`. */
        const val TEXT_INPUT_END_ICON = "text_input_end_icon"
    }
}
package net.gini.android.bank.sdk.exampleapp.ui.screens

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import net.gini.android.bank.sdk.exampleapp.R

class ConfigurationScreen {

    fun scrollToAnalysisText(): ConfigurationScreen {
        onView(withText("Analysis"))
            .perform(scrollTo())
        return this
    }

    fun clickFlashToggleToEnable() {
        onView(ViewMatchers.withId(R.id.switch_flashOnByDefault)).perform(
            closeSoftKeyboard(),
            click()
        )
    }

    fun assertFlashToggleIsDisable(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_flashOnByDefault)).check(matches(isDisplayed()))
        return this
    }

    fun clickTransactionDocsSwitch(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_transactionDocsFeature))
            .perform(closeSoftKeyboard(), scrollTo(), click())
        return this
    }

    fun scrollToUICustomizationText(): ConfigurationScreen {
        onView(withText("UI customization"))
            .perform(scrollTo())
        return this
    }

    fun scrollToProductTagSwitch(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_product_tag_cx))
            .perform(scrollTo())
        return this
    }

    fun assertProductTagSwitchIsChecked(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_product_tag_cx))
            .check(matches(ViewMatchers.isChecked()))
        return this
    }

    fun assertProductTagSwitchIsUnchecked(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_product_tag_cx))
            .check(matches(ViewMatchers.isNotChecked()))
        return this
    }

    fun clickProductTagCxSwitch(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_product_tag_cx))
            .perform(closeSoftKeyboard(), scrollTo(), click())
        return this
    }

    /**
     * The Credit Note Hint switch is the last toggle in the feature-toggle block, so it
     * needs a scroll before it can be read or clicked.
     */
    fun scrollToCreditNoteHintSwitch(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_creditNoteHint))
            .perform(closeSoftKeyboard(), scrollTo())
        return this
    }

    fun assertCreditNoteHintSwitchIsChecked(): ConfigurationScreen {
        scrollToCreditNoteHintSwitch()
        onView(ViewMatchers.withId(R.id.switch_creditNoteHint))
            .check(matches(ViewMatchers.isChecked()))
        return this
    }

    fun assertCreditNoteHintSwitchIsUnchecked(): ConfigurationScreen {
        scrollToCreditNoteHintSwitch()
        onView(ViewMatchers.withId(R.id.switch_creditNoteHint))
            .check(matches(ViewMatchers.isNotChecked()))
        return this
    }

    /**
     * Kept for completeness, but do NOT use it to drive the flag in a test — set the flag with
     * `CreditNoteHintConfigurator` instead. `scrollTo()` parks this switch flush against the
     * bottom of the ScrollView viewport, where on some devices the navigation bar swallows the
     * tap and the app loses the foreground (see that class for the full story). Reading the
     * switch is safe; tapping it is not.
     */
    fun clickCreditNoteHintSwitch(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_creditNoteHint))
            .perform(closeSoftKeyboard(), scrollTo(), click())
        return this
    }

    /**
     * Reads (never taps) the "QR code scanning" switch. `ConfigurationActivity` binds it to
     * `ExampleAppBankConfiguration.isQrCodeEnabled`, which defaults to true.
     */
    fun assertQrCodeScanningSwitchIsChecked(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_qrCodeScanning))
            .perform(closeSoftKeyboard(), scrollTo())
            .check(matches(ViewMatchers.isChecked()))
        return this
    }

    /**
     * Reads (never taps) the "QR code scanning only" switch. `ConfigurationActivity` binds it to
     * `ExampleAppBankConfiguration.isOnlyQrCodeEnabled`, which defaults to false.
     */
    fun assertOnlyQrCodeScanningSwitchIsUnchecked(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_onlyQRCodeScanning))
            .perform(closeSoftKeyboard(), scrollTo())
            .check(matches(ViewMatchers.isNotChecked()))
        return this
    }

    /** PP-2944: the "Flash default state" switch, scrolled into view, is off. */
    fun assertFlashOnByDefaultSwitchIsOff(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_flashOnByDefault))
            .perform(closeSoftKeyboard(), scrollTo())
            .check(matches(ViewMatchers.isNotChecked()))
        return this
    }

    /** The "Display flash button" switch, scrolled into view, is on. */
    fun assertDisplayFlashButtonSwitchIsOn(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_displayFlashButton))
            .perform(closeSoftKeyboard(), scrollTo())
            .check(matches(ViewMatchers.isChecked()))
        return this
    }

    fun clickDisplayFlashButtonSwitch(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_displayFlashButton))
            .perform(closeSoftKeyboard(), scrollTo(), click())
        return this
    }

    /**
     * The "Help" block (layout_help_toggles) sits in the middle of the screen, so its switches
     * need a scroll before they can be read. These methods only read the switches; they never tap
     * them, so the configuration is left as it is.
     */
    fun scrollToHelpToggles(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_supportedFormatsScreen))
            .perform(closeSoftKeyboard(), scrollTo())
        return this
    }

    fun assertSupportedFormatsScreenSwitchIsChecked(): ConfigurationScreen {
        scrollToHelpToggles()
        onView(ViewMatchers.withId(R.id.switch_supportedFormatsScreen))
            .check(matches(ViewMatchers.isChecked()))
        return this
    }

    fun assertCustomHelpMenuItemsSwitchIsUnchecked(): ConfigurationScreen {
        onView(ViewMatchers.withId(R.id.switch_customHelpMenuItems))
            .perform(closeSoftKeyboard(), scrollTo())
            .check(matches(ViewMatchers.isNotChecked()))
        return this
    }
}

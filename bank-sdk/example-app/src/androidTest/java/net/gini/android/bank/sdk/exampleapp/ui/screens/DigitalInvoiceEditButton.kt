package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.widget.TextView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiCollection
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiSelector
import androidx.test.uiautomator.Until
import org.hamcrest.Matchers.allOf
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources

class DigitalInvoiceEditButton {

    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    fun checkEditButtonTitleIsDisplayed() :Boolean {
        // The digital-invoice content is rendered from the network extraction result, which
        // can be slow on remote devices. Wait for the Edit button to exist before checking,
        // so a slow render doesn't fail the lookup.
        // Resolve the package at runtime (the applicationId varies by flavor) rather than
        // hard-coding it into the resourceId.
        val editButton = device.findObject(
            UiSelector().className("android.widget.TextView")
                .text("Edit")
                .resourceId(AppResources.resId("gbs_edit_button"))
        )
        return editButton.waitForExists(DIGITAL_INVOICE_TIMEOUT) && editButton.isEnabled
    }

    fun clickEditButtonOnDigitalInvoiceScreen() {
        val uiCollection =
            UiCollection(UiSelector().className("android.view.ViewGroup"))
        val editButton = uiCollection.getChildByInstance(
            UiSelector().className("android.widget.TextView")
                .text("Edit")
                .resourceId(AppResources.resId("gbs_edit_button")), 0)
        if(editButton.exists() && editButton.isEnabled) {
            editButton.click()
        }
    }

    fun checkElementTitleIsDisplayed(resourceId: Int): Boolean {
        var isElementTitleDisplayed = false
        onView(withText(resourceId))
            .check { view, _ ->
                if (view.isShown()) {
                    isElementTitleDisplayed = true
                }
            }
        return isElementTitleDisplayed
    }

    fun editElementTextOnArticleBottomSheet(resourceId: Int, text: String) {
        onView((withId(resourceId))).perform(click()).perform(replaceText(text))
    }

    fun removeTextFromElementOnArticleBottomSheet(resourceId: Int) {
        onView((withId(resourceId))).perform(click()).perform(clearText())
    }

    fun verifyInlineErrorOnElement(resourceId: Int, inlineError: String): Boolean {
        var isInlineErrorDisplayed = false
        onView(allOf(withId(resourceId),
            withText(inlineError)))
            .check { view, _ ->
            if (view.isShown()) {
                isInlineErrorDisplayed = true
            }
        }
            return isInlineErrorDisplayed
    }

    fun clickSaveButtonOnEditArticleBottomSheet() {
        onView(withText(net.gini.android.bank.sdk.R.string.gbs_digital_invoice_line_item_details_save)).perform(click())
    }

    fun clickCancelButtonOnEditArticleBottomSheet() {
        onView(withId(net.gini.android.bank.sdk.R.id.gbs_close_bottom_sheet)).perform(click())
    }

    fun saveNameValueOnDigitalInvoiceScreen() {
        val uiCollection =
            UiCollection(UiSelector().className("android.view.ViewGroup"))
        val textView = uiCollection.getChildByInstance(
            UiSelector().className("android.widget.TextView")
                .resourceId("R.id.gbs_description")
            , 0)
        if(textView.exists() && textView.isEnabled) {
            textView.text
        }
    }

    fun checkNameIsUpdated(text: String): Boolean {
        val uiCollection =
            UiCollection(UiSelector().className("android.view.ViewGroup"))
        val textView = uiCollection.getChildByInstance(
            UiSelector().className("android.widget.TextView")
                .resourceId(AppResources.resId("gbs_description"))
            , 0)
        if (textView.exists()) {
            val actualText = textView.text.replace(Regex("\\d+x\\s*"), "")
            if (actualText == text) {
                return true
            }
        }
        return false
    }

    fun checkUnitPriceIsUpdated(text: String): Boolean {
        val uiCollection =
            UiCollection(UiSelector().className("android.view.ViewGroup"))
        val textView = uiCollection.getChildByInstance(
            UiSelector().className("android.widget.TextView")
                .resourceId(AppResources.resId("gbs_per_unit"))
            , 0)
        if (textView.exists()) {
            val actualText = textView.text
            val expectedText = "€$text per unit"
            if (actualText == expectedText) {
                return true
            }
        }
        return false
    }

    fun checkQuantityIsUpdated(text: String): Boolean {
        val uiCollection =
            UiCollection(UiSelector().className("android.view.ViewGroup"))
        val textView = uiCollection.getChildByInstance(
            UiSelector().className("android.widget.TextView")
                .resourceId(AppResources.resId("gbs_description"))
            , 0)
        if (textView.exists()) {
            val actualText = extractQuantity(textView.text)
            if (actualText == text) {
                return true
            }
        }
        return false
    }

    fun clickPlusToIncreaseQuantity(increaseTimes: Int){
        for (i in 1 until increaseTimes) {
            onView(withId(net.gini.android.bank.sdk.R.id.gbs_add_quantity))
                .perform((click()))
        }
    }

    fun clickMinusToDecreaseQuantity(decreaseTimes: Int){
        for (i in 4 downTo decreaseTimes) {
            onView(withId(net.gini.android.bank.sdk.R.id.gbs_remove_quantity))
                .perform((click()))
        }
    }

    fun checkCurrencyForUnitPrice(): Boolean {
        var isCurrencyEuro = false
        onView(allOf(withId(net.gini.android.bank.sdk.R.id.gbs_drop_down_selection_value), withText("EUR")))
            .check { view, _ ->
                if (view.isShown()) {
                    isCurrencyEuro = true
                }
            }
        return isCurrencyEuro
    }

    private fun extractQuantity(input: String): String? {
        val regex = Regex("""^(\d+)x""")
        val matchResult = regex.find(input)
        return matchResult?.groups?.get(1)?.value
    }

    /**
     * Taps the edit sheet's + button exactly [times] times.
     *
     * [clickPlusToIncreaseQuantity] taps one time fewer than it is given (its loop is
     * `1 until increaseTimes`) and other tests rely on that, so it is left alone. PP-2850 asks
     * for exactly five taps, which is what this one does.
     */
    fun clickPlusToIncreaseQuantityExactly(times: Int) {
        repeat(times) {
            onView(withId(net.gini.android.bank.sdk.R.id.gbs_add_quantity)).perform(click())
        }
    }

    /**
     * The edit sheet's quantity field as text, or `null` when the sheet is not open.
     *
     * Read through Espresso, so it runs after the main thread has settled: typing a quantity
     * below 1 makes `LineItemDetailsScreenPresenter.setQuantity` coerce it and
     * `DigitalInvoiceBottomSheet.showQuantity` rewrite the field, all on the main thread.
     */
    fun readQuantityField(): String? = readTextOf(net.gini.android.bank.sdk.R.id.gbs_quantity_edit_txt)

    /** The edit sheet's name field as text, or `null` when the sheet is not open. */
    fun readNameField(): String? = readTextOf(net.gini.android.bank.sdk.R.id.gbs_article_name_edit_txt)

    private fun readTextOf(resourceId: Int): String? {
        var text: String? = null
        onView(withId(resourceId)).check { view, _ -> text = (view as? TextView)?.text?.toString() }
        return text
    }

    /**
     * Waits for the edit sheet to be dismissed (after Save or Close) and returns whether it went.
     *
     * The rows behind the sheet stay in the accessibility tree while it is open, so reading a
     * row without this could read it before the sheet's result was applied.
     */
    fun waitForEditSheetToClose(): Boolean =
        device.wait(Until.gone(By.res(AppResources.resId(CLOSE_BUTTON))), DIGITAL_INVOICE_TIMEOUT)

    /**
     * The first line-item row's description text as rendered, e.g. "1x Jeans mit Riss, …",
     * or `null` when no line-item row is on screen.
     *
     * `LineItemsAdapter` writes `"${quantity}x ${description}"` into `gbs_description`; the
     * first match in the hierarchy is the top row of the list.
     */
    fun readFirstRowText(): String? {
        val selector = By.res(AppResources.resId(ROW_DESCRIPTION))
        device.wait(Until.hasObject(selector), DIGITAL_INVOICE_TIMEOUT)
        return device.findObject(selector)?.text
    }

    /**
     * Whether a line-item row containing [text] appears within [timeoutMs].
     *
     * For a negative check after Close (PP-2853): a row read straight after the sheet closes
     * can still be the outgoing ViewHolder of a `DiffUtil` change animation, so "the row still
     * reads the old text" alone proves nothing. Waiting for the *discarded* text and seeing it
     * never arrive does.
     */
    fun waitForRowContaining(text: String, timeoutMs: Long = DISCARDED_EDIT_TIMEOUT): Boolean =
        device.wait(Until.hasObject(By.res(AppResources.resId(ROW_DESCRIPTION)).textContains(text)), timeoutMs)

    /**
     * Waits for the first row to stop reading [previousText] and returns whether it did.
     *
     * Saving the sheet rebinds the row through `DiffUtil`, and the change animation keeps the
     * old row on screen for a moment — so a row read straight after Save can still be the old
     * one. Waiting for the exact old text to be gone avoids that. A `false` return is not a
     * failure by itself: the caller's assertion on the value read afterwards reports it.
     */
    fun waitForFirstRowTextToChangeFrom(previousText: String): Boolean =
        device.wait(
            Until.gone(By.res(AppResources.resId(ROW_DESCRIPTION)).text(previousText)),
            DIGITAL_INVOICE_TIMEOUT
        )

    /** "6x Jeans …" → 6; `null` when the text does not start with a quantity. */
    fun quantityFromRowText(rowText: String): Int? =
        ROW_TEXT_FORMAT.find(rowText)?.groupValues?.get(1)?.toIntOrNull()

    /** "6x Jeans …" → "Jeans …"; `null` when the text does not start with a quantity. */
    fun nameFromRowText(rowText: String): String? =
        ROW_TEXT_FORMAT.find(rowText)?.groupValues?.get(2)

    companion object {
        private const val DIGITAL_INVOICE_TIMEOUT = 15_000L

        /** Long enough for a saved edit to be rebound into the list. */
        private const val DISCARDED_EDIT_TIMEOUT = 3_000L

        /** `gbs_item_digital_invoice_line_item.xml`: holds "Nx name". */
        private const val ROW_DESCRIPTION = "gbs_description"

        /** `gbs_edit_item_bottom_sheet.xml`: the sheet's close (cancel) button. */
        private const val CLOSE_BUTTON = "gbs_close_bottom_sheet"

        /** `LineItemsAdapter`: `"${quantity}x ${description}"`. */
        private val ROW_TEXT_FORMAT = Regex("""^(\d+)x (.*)$""", RegexOption.DOT_MATCHES_ALL)
    }
}
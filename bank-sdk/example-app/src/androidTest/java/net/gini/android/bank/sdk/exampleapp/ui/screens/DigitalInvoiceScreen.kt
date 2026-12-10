package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.os.SystemClock
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiCollection
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.UiSelector
import androidx.test.uiautomator.Until
import net.gini.android.bank.sdk.exampleapp.ui.resources.AmountText
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources
import org.hamcrest.Matchers.allOf
import java.util.regex.Pattern


class DigitalInvoiceScreen {
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
    private var initialValue: String? = null
    private var updatedValue: String? = null

    /**
     * Whether the Digital Invoice (Return Assistant) screen is on screen right now.
     *
     * Absence-safe, unlike [checkDigitalInvoiceTitleIsDisplayed], which throws
     * `UiObjectNotFoundException` when the screen is not there and matches a hard-coded English
     * title — neither works for a negative assertion. Matched on the `line_items` list instead:
     * a view id, so it is locale-independent, and it is the one view the screen cannot render
     * without.
     */
    fun isScreenDisplayed(): Boolean =
        device.findObject(UiSelector().resourceId(AppResources.resId("line_items"))).exists()

    fun checkDigitalInvoiceTitleIsDisplayed(): Boolean {
        val uiCollection =
            UiCollection(UiSelector().className("android.view.ViewGroup"))

        val digitalInvoiceText = uiCollection.getChildByInstance(
            UiSelector().className("android.widget.TextView").text("Digital invoice"), 0)

        return digitalInvoiceText.isEnabled
    }

    fun checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed(): Boolean {
        val onboardingScreenText = device.findObject(
            UiSelector()
                .className("android.widget.TextView")
                .text("Digital invoice")
                .resourceId(AppResources.resId("onboarding_text_1"))
        )
        return onboardingScreenText.waitForExists(ONBOARDING_TIMEOUT)
    }

    fun checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed(): Boolean {
        val onboardingScreenButton = device.findObject(
            UiSelector()
                .className("android.widget.Button")
                .text("Get Started")
                .resourceId(AppResources.resId("done_button"))
        )
        return onboardingScreenButton.waitForExists(ONBOARDING_TIMEOUT)
    }

    fun clickGetStartedButtonOnOnboardingScreen() {
        val onboardingScreenButton = device.findObject(
            UiSelector()
                .className("android.widget.Button")
                .text("Get Started")
                .resourceId(AppResources.resId("done_button"))
        )
        if (onboardingScreenButton.waitForExists(ONBOARDING_TIMEOUT) && onboardingScreenButton.isClickable) {
            onboardingScreenButton.click()
        }
    }

    fun clickCancelButton() {
        val cancelButton = device.findObject(
            UiSelector()
                .className("android.widget.ImageButton")
                .descriptionContains("Close")
        )
        if(cancelButton.exists() && cancelButton.isClickable()){
            cancelButton.click()
        }
    }

    fun assertOtherChargesDisplayed() : Boolean {
        // The digital-invoice content comes from the network extraction result; wait for the
        // "other charges" label to render before asserting so a slow render doesn't fail it.
        val text = InstrumentationRegistry.getInstrumentation().targetContext
            .getString(net.gini.android.bank.sdk.R.string.gbs_digital_invoice_addon_other_charges)
        device.findObject(UiSelector().textContains(text)).waitForExists(15_000L)

        var isOtherChargesDisplayed = false
        onView(withText(net.gini.android.bank.sdk.R.string.gbs_digital_invoice_addon_other_charges))
            .check { view,_ ->
                if (view != null && view.isShown()) {
                    isOtherChargesDisplayed = true
                }
            }
        return isOtherChargesDisplayed
    }

    fun clickProceedButton() {
        onView(withText(net.gini.android.bank.sdk.R.string.gbs_proceed)).perform(click())
    }

    /**
     * The Skonto discount row, or `null` when it is not on screen.
     *
     * Scoped by *content*, not by index, because the Skonto row and a line-item row share
     * every structural id — both roots are `gsb_line_item` and both switches are
     * `gbs_enable_switch` (see `gbs_item_digital_invoice_skonto.xml` and
     * `gbs_item_digital_invoice_line_item.xml`). The only reliable difference is what each
     * row contains: the Skonto row's `gbs_per_unit` always reads the SDK's
     * `gbs_skonto_screen_title` ("Skonto"), where a line item's shows its unit price.
     *
     * Not matched on `gbs_skonto_amount`, although it is unique to the Skonto row: the adapter
     * sets it GONE whenever the discount is off, and a GONE view is not in the accessibility
     * tree — so a row switched off, expired or cash-only would not be found. Nor on a missing
     * `gbs_description`: a line-item row whose top is scrolled out of view has none either.
     *
     * The existing [clickArticleSwitch] disambiguates with `.index(1)` instead, which is why
     * it stopped working once a Skonto row joined the list — a positional selector indexes
     * into a live list. It is left alone because other suites depend on it.
     */
    private fun skontoRow(): UiObject2? {
        device.wait(Until.hasObject(By.res(AppResources.resId(ROW_ROOT))), SKONTO_ROW_TIMEOUT)
        return device.findObjects(By.res(AppResources.resId(ROW_ROOT)))
            .firstOrNull { row ->
                row.findObject(By.res(AppResources.resId(SKONTO_ROW_TITLE)).text(skontoTitle())) != null
            }
    }

    private fun skontoTitle(): String =
        InstrumentationRegistry.getInstrumentation().targetContext
            .getString(net.gini.android.bank.sdk.R.string.gbs_skonto_screen_title)

    private fun requireSkontoRow(): UiObject2 =
        skontoRow() ?: error("No Skonto row on the digital invoice screen.")

    private fun UiObject2.childText(id: String): String? =
        findObject(By.res(AppResources.resId(id)))?.text

    /** The saved amount on the Skonto row, e.g. "-1,26 EUR", or `null` while the discount is off. */
    fun skontoRowAmountText(): String? = requireSkontoRow().childText(SKONTO_ROW_AMOUNT)

    /** The grey info text on the Skonto row, or `null` when the row shows none. */
    fun skontoRowMessageText(): String? = requireSkontoRow().childText(SKONTO_ROW_MESSAGE)

    /**
     * The Skonto row's Edit button, or `null` when the row has none.
     *
     * The Skonto row is the last item of the list, and Edit is its bottom view. With both the
     * saved amount and the info text shown (an active discount with an edge case, e.g. "pay
     * today") the row is tall enough that Edit sits below the visible list, where UiAutomator does
     * not see it — so the list is scrolled to its end once before giving up.
     */
    private fun skontoRowEditButton(): UiObject2? {
        requireSkontoRow().findObject(By.res(AppResources.resId(EDIT_BUTTON)))?.let { return it }
        device.findObject(By.res(AppResources.resId(LINE_ITEMS)))?.scroll(Direction.DOWN, 1f)
        return requireSkontoRow().findObject(By.res(AppResources.resId(EDIT_BUTTON)))
    }

    private fun requireSkontoRowEditButton(): UiObject2 =
        skontoRowEditButton() ?: error("The Skonto row has no $EDIT_BUTTON.")

    fun isSkontoRowEditButtonDisplayed(): Boolean = skontoRowEditButton() != null

    /** `false` while the discount is off: the adapter disables the Edit button then. */
    fun isSkontoRowEditButtonEnabled(): Boolean = requireSkontoRowEditButton().isEnabled

    /** Opens the Skonto screen of the Return Assistant. */
    fun clickSkontoRowEditButton() {
        requireSkontoRowEditButton().click()
    }

    /** The footer's "… sparen" / "Save …" text, or `null` while the discount is off. */
    fun footerSkontoSavedAmountText(): String? =
        device.findObject(By.res(AppResources.resId(FOOTER_SAVED_AMOUNT)))?.text

    /** The footer's "…% Skonto" label, or `null` while the discount is off. */
    fun footerSkontoDiscountLabelText(): String? =
        device.findObject(By.res(AppResources.resId(FOOTER_DISCOUNT_LABEL)))?.text

    /** A line-item row (the first one), identified by the description only it carries. */
    private fun lineItemRow(): UiObject2? {
        device.wait(Until.hasObject(By.res(AppResources.resId(ROW_ROOT))), SKONTO_ROW_TIMEOUT)
        return device.findObjects(By.res(AppResources.resId(ROW_ROOT)))
            .firstOrNull { row ->
                row.findObject(By.res(AppResources.resId(LINE_ITEM_MARKER))) != null
            }
    }

    private fun UiObject2.enableSwitch(): UiObject2 =
        findObject(By.res(AppResources.resId(ENABLE_SWITCH)))
            ?: error("Row has no $ENABLE_SWITCH — the row layout changed.")

    fun isSkontoRowDisplayed(): Boolean = skontoRow() != null

    fun isSkontoRowToggleChecked(): Boolean = requireSkontoRow().enableSwitch().isChecked

    /**
     * Flips the Skonto row's toggle and waits for the flip to land.
     *
     * Safe to verify by re-finding the row: there is only ever one Skonto row and switching
     * it off does not remove it from the list.
     */
    fun clickSkontoRowSwitch(): DigitalInvoiceScreen {
        val target = skontoRow() ?: error("No Skonto row on the digital invoice screen.")
        val before = target.enableSwitch().isChecked
        target.enableSwitch().click()
        val deadline = System.currentTimeMillis() + SKONTO_ROW_TIMEOUT
        while (System.currentTimeMillis() < deadline) {
            // Re-found each poll: toggling rebinds the RecyclerView and stales the old node.
            if (skontoRow()?.enableSwitch()?.isChecked == !before) return this
            SystemClock.sleep(SWITCH_POLL_INTERVAL)
        }
        error(
            "The Skonto toggle did not change from checked=$before after the click."
        )
    }

    /**
     * Flips the first line item's toggle.
     *
     * Deliberately does **not** verify the switch state afterwards. Switching an item off
     * rebinds the list — the neighbouring test is literally called
     * `test2_disableToggleSwitchToRemoveItemFromList` — so "the first row carrying a
     * description" is a *different* row after the click, and polling it waits forever on a
     * still-enabled sibling. That is what made an earlier version of this time out.
     *
     * The caller asserts the consequence instead, with [waitForTotalToChangeFrom]: the total
     * moving is the observable behaviour the test is about, and it cannot pass without the
     * click having landed.
     */
    fun clickLineItemSwitch(): DigitalInvoiceScreen {
        val target = lineItemRow() ?: error("No line-item row on the digital invoice screen.")
        target.enableSwitch().click()
        return this
    }

    /**
     * Waits for the footer total to move away from [previous] and returns the new value.
     *
     * The total is what proves a toggle took effect, so it is polled rather than read once —
     * the list rebinds and the footer recomputes a moment after the tap.
     */
    fun waitForTotalToChangeFrom(previous: java.math.BigDecimal): java.math.BigDecimal {
        val deadline = System.currentTimeMillis() + SKONTO_ROW_TIMEOUT
        while (System.currentTimeMillis() < deadline) {
            val current = readTotalIntegralPart()
            if (current.compareTo(previous) != 0) return current
            SystemClock.sleep(SWITCH_POLL_INTERVAL)
        }
        error("The total stayed at $previous — the toggle had no effect.")
    }

    fun clickArticleSwitch(): DigitalInvoiceScreen {
        val articleSwitch = device.findObject(
            UiSelector()
                .className("android.widget.Switch")
                .resourceId(AppResources.resId("gbs_enable_switch"))
                .index(1)
        )
        if(articleSwitch.exists() && articleSwitch.isClickable){
            articleSwitch.click()
        }
        return this
    }

    fun  checkItemIsEnabledFromDigitalScreen(): Boolean {
        val lineItem = device.findObject(UiSelector()
            .className("android.view.ViewGroup")
            .resourceId(AppResources.resId("gsb_line_item"))
            .index(0))
        return lineItem.isEnabled
    }

    fun clickHelpButtonOnDigitalInvoiceScreen() {
        val helpButton = device.findObject(
            UiSelector()
                .className("android.widget.Button")
                .descriptionContains("Help")
        )
        if(helpButton.exists()){
            helpButton.click()
        }
    }

    fun verifyHelpTextOnNextScreen(): Boolean {
        val helpText = device.findObject(
            UiSelector()
                .className("android.widget.TextView")
                .text("Help")
        )
        return helpText.exists()
    }

    fun verifyFirstTitleOnHelpScreen(): Boolean {
        var isFirstTitleDisplayed = false
        onView(
            allOf(withId(net.gini.android.bank.sdk.R.id.gbs_help_title),
                withText("1. How does a digital invoice work?")
            )
        )
            .check { view, _ ->
                if (view.isShown()) {
                    isFirstTitleDisplayed = true
                }
            }
        return isFirstTitleDisplayed
    }

    fun checkTotalTitleIsDisplayed(): Boolean {
        var isTotalTitleDisplayed = false
        onView(
            allOf(withId(net.gini.android.bank.sdk.R.id.total_label),
                withText("Total")
            )
        )
            .check { view, _ ->
                if (view.isShown()) {
                    isTotalTitleDisplayed = true
                }
            }
        return isTotalTitleDisplayed
    }

    fun checkTotalPriceIsDisplayed() : Boolean{
        var isTotalPriceDisplayed = false
        onView((withId(net.gini.android.bank.sdk.R.id.gross_price_total_integral_part)))
            .check { view, _ ->
                if (view.isShown()) {
                    isTotalPriceDisplayed = true
                }
            }
        return isTotalPriceDisplayed
    }

    /**
     * The footer total as a number, so a test can assert which *direction* it moved.
     *
     * [storeInitialPrice] / [storeUpdatedPrice] / [verifyTotalSumValue] only prove the total
     * changed. TC-013 asks for more than that — a line item off must *reduce* the total and
     * the discount off must *raise* it — so this reads the value instead of comparing strings.
     *
     * Reads only the integral part, which is the view the existing helpers use too. That is
     * enough for a direction comparison and avoids depending on how the fractional part and
     * currency symbol are split across views.
     */
    fun readTotalIntegralPart(): java.math.BigDecimal {
        var raw: String? = null
        onView(withId(net.gini.android.bank.sdk.R.id.gross_price_total_integral_part))
            .check { view, _ -> raw = (view as? TextView)?.text?.toString() }
        // Was a bare cast, which threw "null cannot be cast to non-null type TextView" when
        // the flow had not reached the digital invoice screen at all — an NPE that named the
        // cast rather than the cause.
        return AmountText.parse(
            raw ?: error(
                "No digital-invoice total on screen: the flow is not on the digital invoice " +
                    "screen. The analysis result may have carried no lineItems, so the " +
                    "Return Assistant never claimed the flow."
            )
        )
    }

    fun storeInitialPrice() {
        onView(withId(net.gini.android.bank.sdk.R.id.gross_price_total_integral_part))
            .check { view, _ ->
                val totalTextView = view as TextView
                initialValue = totalTextView.text.toString()
            }
    }

    fun verifyTotalSumValue(): Boolean{
        var isSumDifferent = false
            if(initialValue!=updatedValue) {
            isSumDifferent = true
        }
        return isSumDifferent
    }

    fun storeUpdatedPrice() {
        onView(withId(net.gini.android.bank.sdk.R.id.gross_price_total_integral_part))
            .check { view, _ ->
                val totalTextView = view as TextView
                updatedValue = totalTextView.text.toString()
            }
    }

    /**
     * What the digital invoice onboarding shows in its illustration slot
     * (`digital_invoice_image_container`, an `InjectedViewContainer`), or `null` when the slot
     * is not on screen.
     *
     * The container itself is an empty `ConstraintLayout`; the illustration is the view the
     * `OnboardingIllustrationAdapter` injects into it on `onStart` — an `ImageView` by default,
     * a custom view when the example app's custom illustration is on. So "the image is shown"
     * is read as: the container is shown, has a size, and holds at least one child that has a
     * size too. Read through Espresso, which sees views the accessibility tree may leave out.
     */
    fun readOnboardingImageSlot(): OnboardingImageSlot? {
        var slot: OnboardingImageSlot? = null
        onView(withId(net.gini.android.bank.sdk.R.id.digital_invoice_image_container))
            .check { view, _ ->
                val container = view as? ViewGroup ?: return@check
                val child = if (container.childCount > 0) container.getChildAt(0) else null
                slot = OnboardingImageSlot(
                    isShown = container.isShown,
                    width = container.width,
                    height = container.height,
                    childCount = container.childCount,
                    firstChildClass = child?.javaClass?.simpleName,
                    firstChildWidth = child?.width ?: 0,
                    firstChildHeight = child?.height ?: 0,
                    // The default adapter adds a MATCH_PARENT ImageView, which has a size even
                    // with no drawable — so an ImageView must also hold one. Any other view (a
                    // custom illustration adapter) counts as content.
                    firstChildHasContent = child?.let { (it as? ImageView)?.drawable != null || it !is ImageView } ?: false
                )
            }
        return slot
    }

    /** Snapshot of the onboarding illustration slot; see [readOnboardingImageSlot]. */
    data class OnboardingImageSlot(
        val isShown: Boolean,
        val width: Int,
        val height: Int,
        val childCount: Int,
        val firstChildClass: String?,
        val firstChildWidth: Int,
        val firstChildHeight: Int,
        val firstChildHasContent: Boolean
    )

    /** One row of the digital invoice list: its label as rendered and its price, if readable. */
    data class PricedRow(val label: String, val price: java.math.BigDecimal?)

    /**
     * Every line item and add-on of the digital invoice list.
     *
     * [lineItems] are the rows carrying `gbs_description` (label "Nx name"), [addons] the rows
     * carrying `gbs_addon_name` (label "Other charges", …). [describe] prints both, for
     * failure messages.
     */
    data class ListContent(val lineItems: List<PricedRow>, val addons: List<PricedRow>) {
        fun describe(): String =
            "line items ${lineItems.joinToString(prefix = "[", postfix = "]") { "'${it.label}'=${it.price}" }}, " +
                "add-ons ${addons.joinToString(prefix = "[", postfix = "]") { "'${it.label}'=${it.price}" }}"
    }

    /**
     * Reads every line-item and add-on row of the list, scrolling through it.
     *
     * A `RecyclerView` only has the rows on screen in the hierarchy, and three line items plus
     * an add-on need not all fit on a phone, so the list is scrolled to the top and then down
     * step by step until it cannot scroll further, collecting rows on the way. Rows are keyed
     * by their label, so a row seen on two pages counts once — two rows with the very same
     * label would collapse into one. A price stays `null` only if its row was never seen with
     * the price on screen.
     */
    fun readListContent(): ListContent {
        device.wait(Until.hasObject(By.res(AppResources.resId(LINE_ITEM_MARKER))), LIST_TIMEOUT)
        val lineItems = LinkedHashMap<String, java.math.BigDecimal?>()
        val addons = LinkedHashMap<String, java.math.BigDecimal?>()
        val list = device.findObject(By.res(AppResources.resId(LINE_ITEMS)))
        if (list != null) {
            var upScrolls = 0
            while (upScrolls < MAX_LIST_SCROLLS && list.scroll(Direction.UP, 1f)) upScrolls++
        }
        collectVisibleRows(lineItems, addons)
        if (list != null) {
            var downScrolls = 0
            while (downScrolls < MAX_LIST_SCROLLS && list.scroll(Direction.DOWN, LIST_SCROLL_STEP)) {
                downScrolls++
                collectVisibleRows(lineItems, addons)
            }
            // scroll() returns false once the end is reached, after the last step was made.
            collectVisibleRows(lineItems, addons)
        }
        return ListContent(
            lineItems.map { (label, price) -> PricedRow(label, price) },
            addons.map { (label, price) -> PricedRow(label, price) }
        )
    }

    private fun collectVisibleRows(
        lineItems: MutableMap<String, java.math.BigDecimal?>,
        addons: MutableMap<String, java.math.BigDecimal?>
    ) {
        device.findObjects(By.res(AppResources.resId(ROW_ROOT))).forEach { row ->
            // The Skonto row shares the root id but has no description; skip it.
            val label = row.childText(LINE_ITEM_MARKER) ?: return@forEach
            if (lineItems[label] == null) {
                lineItems[label] = row.amountOrNull(LINE_ITEM_PRICE_INTEGRAL, LINE_ITEM_PRICE_FRACTIONAL)
            }
        }
        // The add-on row's root has no id, so each add-on is found by its name and read
        // through the name's parent.
        device.findObjects(By.res(AppResources.resId(ADDON_NAME))).forEach { name ->
            val label = name.text ?: return@forEach
            if (addons[label] == null) {
                addons[label] = name.parent?.amountOrNull(ADDON_PRICE_INTEGRAL, ADDON_PRICE_FRACTIONAL)
            }
        }
    }

    /**
     * A price split across two views, as the SDK renders it: the integral part with the
     * currency symbol and sign ("€19", "-€9", "€1,234") and the fractional part with its
     * decimal separator (".00", ",48"). Joined they read like "€19.00", which [AmountText.parse]
     * reads; the sign is applied here because [AmountText.parse] drops it.
     */
    private fun UiObject2.amountOrNull(integralId: String, fractionalId: String): java.math.BigDecimal? {
        val integral = childText(integralId) ?: return null
        val fractional = childText(fractionalId) ?: return null
        return signedAmount(integral, fractional)
    }

    private fun signedAmount(integral: String, fractional: String): java.math.BigDecimal {
        val value = AmountText.parse(integral + fractional)
        return if (integral.trim().startsWith("-")) value.negate() else value
    }

    /** The first line-item row's description as rendered ("Nx name"), for failure messages. */
    fun readFirstLineItemLabel(): String? = lineItemRow()?.childText(LINE_ITEM_MARKER)

    /**
     * The first line-item row's gross price (quantity × unit price) at full precision.
     *
     * This is the row [clickArticleSwitch] toggles: both pick the first line-item row from the
     * top while no Skonto row is in the list.
     */
    fun readFirstLineItemGrossPrice(): java.math.BigDecimal {
        val row = lineItemRow() ?: error("No line-item row on the digital invoice screen.")
        return row.amountOrNull(LINE_ITEM_PRICE_INTEGRAL, LINE_ITEM_PRICE_FRACTIONAL)
            ?: error(
                "The first line-item row '${row.childText(LINE_ITEM_MARKER)}' shows no gross price " +
                    "($LINE_ITEM_PRICE_INTEGRAL / $LINE_ITEM_PRICE_FRACTIONAL)."
            )
    }

    /**
     * The footer total as rendered, integral and fractional part joined, e.g. "€31.48".
     *
     * Read through Espresso: both views are `importantForAccessibility="no"`. The joined text
     * is also what the fragment sets as `total_price_group`'s content description.
     */
    fun readTotalText(): String {
        var integral: String? = null
        var fractional: String? = null
        onView(withId(net.gini.android.bank.sdk.R.id.gross_price_total_integral_part))
            .check { view, _ -> integral = (view as? TextView)?.text?.toString() }
        onView(withId(net.gini.android.bank.sdk.R.id.gross_price_total_fractional_part))
            .check { view, _ -> fractional = (view as? TextView)?.text?.toString() }
        return (integral ?: error("No digital-invoice total (integral part) on screen.")) +
            (fractional ?: error("No digital-invoice total (fractional part) on screen."))
    }

    /** The footer total at full precision, unlike [readTotalIntegralPart]. */
    fun readTotal(): java.math.BigDecimal = AmountText.parse(readTotalText())

    /**
     * Waits for the footer total to stop reading [previousText] and returns the total then.
     *
     * Waits on `total_price_group`'s content description, which the fragment updates together
     * with the two total views. If the wait times out the current total is returned anyway, so
     * the caller's assertion reports the value rather than this method throwing.
     */
    fun waitForTotalTextToChangeFrom(previousText: String): java.math.BigDecimal {
        val notPrevious = Pattern.compile("^(?!${Pattern.quote(previousText)}\$).+\$", Pattern.DOTALL)
        device.wait(
            Until.hasObject(By.res(AppResources.resId(TOTAL_PRICE_GROUP)).desc(notPrevious)),
            SKONTO_ROW_TIMEOUT
        )
        return readTotal()
    }

    companion object {
        // The digital-invoice onboarding screen only appears after the Gini API returns the
        // extraction, which can be slow on remote/BrowserStack devices. Wait generously.
        private const val ONBOARDING_TIMEOUT = 30_000L

        /** Shared by both row layouts, hence the content-scoped lookups above. */
        private const val ROW_ROOT = "gsb_line_item"
        private const val ENABLE_SWITCH = "gbs_enable_switch"

        /** Always on a line-item row, never on the Skonto row. */
        private const val LINE_ITEM_MARKER = "gbs_description"

        /** On the Skonto row it holds the Skonto title; on a line item, the unit price. */
        private const val SKONTO_ROW_TITLE = "gbs_per_unit"

        // Views of the Skonto row (gbs_item_digital_invoice_skonto.xml) and the footer
        // (gbs_fragment_digital_invoice.xml).
        private const val SKONTO_ROW_AMOUNT = "gbs_skonto_amount"
        private const val SKONTO_ROW_MESSAGE = "gbs_message"
        private const val EDIT_BUTTON = "gbs_edit_button"
        private const val LINE_ITEMS = "line_items"
        private const val FOOTER_SAVED_AMOUNT = "skonto_saved_amount"
        private const val FOOTER_DISCOUNT_LABEL = "skonto_discount_label"

        private const val SKONTO_ROW_TIMEOUT = 5_000L
        private const val SWITCH_POLL_INTERVAL = 150L

        // Line-item row prices (gbs_item_digital_invoice_line_item.xml).
        private const val LINE_ITEM_PRICE_INTEGRAL = "gbs_gross_price_integral_part"
        private const val LINE_ITEM_PRICE_FRACTIONAL = "gbs_gross_price_fractional_part"

        // Add-on rows (gbs_item_digital_invoice_addon.xml).
        private const val ADDON_NAME = "gbs_addon_name"
        private const val ADDON_PRICE_INTEGRAL = "gbs_addon_price_total_integral_part"
        private const val ADDON_PRICE_FRACTIONAL = "gbs_addon_price_total_fractional_part"

        /** Footer group whose content description is the joined total. */
        private const val TOTAL_PRICE_GROUP = "total_price_group"

        /** The list renders from the network extraction result, so allow for a slow device. */
        private const val LIST_TIMEOUT = 15_000L
        private const val LIST_SCROLL_STEP = 0.5f
        private const val MAX_LIST_SCROLLS = 10
    }
}
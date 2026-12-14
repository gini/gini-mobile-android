package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.os.SystemClock
import android.util.Log
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import net.gini.android.bank.sdk.exampleapp.ui.resources.InstantPaymentOpenWith
import net.gini.android.bank.sdk.exampleapp.ui.resources.LightPortraitModeRule
import net.gini.android.bank.sdk.exampleapp.ui.screens.InstantPaymentScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.SkontoScreen
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockBackend
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockClientConfiguration
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockInstantPayment
import net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockScenario
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import java.util.regex.Pattern

/**
 * Shared setup of the Xray Instant Payment suites (PP-3891): [InstantPaymentTests] against the
 * real backend and [InstantPaymentMockBackendTests] against
 * [net.gini.android.bank.sdk.exampleapp.uitestsupport.UiTestMockBackend].
 *
 * Every case ends on the Extractions screen ("Transfer Summary" in Xray) and checks its
 * `instantPayment` row. Depending on the document the SDK first opens the Return Assistant
 * (`lineItems`) or the Skonto screen (`skontoDiscounts`); [openAndReachExtractions] walks through
 * them and returns which ones appeared, so each test can also assert that its document really
 * took the RA or Skonto route — otherwise an RA case could pass as a plain invoice.
 *
 * Portrait for the whole test ([LightPortraitModeRule]); the Return Assistant and Skonto are on
 * and the client-side hints are off, so no warning sheet sits between analysis and the result.
 */
abstract class InstantPaymentTestBase : WarningBottomSheetTestBase() {

    @get:Rule(order = Int.MIN_VALUE + 1)
    val lightPortraitMode = LightPortraitModeRule()

    protected val instantPaymentScreen = InstantPaymentScreen(extractionScreen)

    /**
     * Whether the Skonto row's discount was switched on when the walk left a
     * [FlowScreen.RETURN_ASSISTANT_WITH_SKONTO]; `null` when no Return Assistant had a Skonto row.
     */
    protected var returnAssistantSkontoOn: Boolean? = null
        private set
    private val skontoScreen = SkontoScreen()
    private val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    /** The OK button of the SDK's Skonto info dialog, in the device language. */
    private val skontoDialogOkText: String
        get() = InstrumentationRegistry.getInstrumentation().targetContext
            .getString(net.gini.android.bank.sdk.R.string.gbs_skonto_section_info_dialog_ok_button_text)

    /** How a test hands the document to the SDK. */
    protected enum class Entry {
        /** Files → photo picker, then Process on the review screen. */
        IMAGE_UPLOAD,

        /** Files → document picker; a PDF has no review screen. */
        PDF_UPLOAD,

        /** "Open with" from another app — the Xray "Import" cases. */
        OPEN_WITH,
    }

    /** A screen the SDK showed between the analysis and the Extractions screen. */
    protected enum class FlowScreen {
        /** The Return Assistant without a Skonto row. */
        RETURN_ASSISTANT,

        /**
         * The Return Assistant with a Skonto row — an RA + Skonto document. Kept apart from
         * [RETURN_ASSISTANT] so an RA + Skonto case cannot pass when the discount is missing, and
         * an RA-only case fails when a discount shows up.
         */
        RETURN_ASSISTANT_WITH_SKONTO,

        SKONTO,

        /**
         * The Skonto info dialog for a discount whose date has passed
         * (`gbs_skonto_section_info_dialog_date_expired_message`). The API keeps the Skonto of
         * the committed documents, which print 2024/2025 dates, so the SDK shows it first.
         */
        SKONTO_EXPIRED_DIALOG,

        /**
         * The transaction-docs "Add an attachment to this transaction?" dialog. The base class
         * switches transaction docs off, so it should not come up; if it does (the device kept an
         * earlier setting), the walk answers "Don't attach", so no attach setting is persisted.
         */
        ATTACH_DOCUMENT_DIALOG,
    }

    /**
     * Arms the mock backend with [scenario], the backend Instant Payment flag and the
     * `instantPayment` extraction it returns. Separate from [armMockBackend], which the other
     * suites share and which stays unchanged. Disarmed by the base class teardown.
     */
    protected fun armInstantPaymentMock(
        scenario: UiTestMockScenario,
        instantPaymentEnabled: Boolean,
        instantPayment: UiTestMockInstantPayment
    ) {
        UiTestMockBackend.arm(
            scenario = scenario,
            clientConfiguration = UiTestMockClientConfiguration(instantPaymentEnabled = instantPaymentEnabled),
            instantPayment = instantPayment
        )
    }

    /**
     * Turns the Return Assistant and Skonto on and the hints off, hands [asset] to the SDK through
     * [entry], and walks to the Extractions screen.
     *
     * @return the RA / Skonto screens that appeared on the way, in order
     */
    protected fun openAndReachExtractions(asset: String, entry: Entry): List<FlowScreen> {
        configureReturnAssistantAndSkonto(returnAssistantEnabled = true, skontoEnabled = true)
        configureHints(paymentDueHintEnabled = false, paymentScheduleHintEnabled = false)
        configureCreditNoteHint(false)
        when (entry) {
            Entry.IMAGE_UPLOAD -> uploadFixtureInvoiceAndProcess(asset)
            Entry.PDF_UPLOAD -> uploadFixturePdfAndProcess(asset)
            Entry.OPEN_WITH -> InstantPaymentOpenWith.openWith(activityRule.scenario, asset)
        }
        return walkToExtractions(asset).also { Log.i(LOG_TAG, "$asset via $entry: $it") }
    }

    /**
     * [openAndReachExtractions], then asserts that the document took [expectedRoute] — the RA and
     * Skonto screens, in order, so an RA case cannot pass as a plain invoice — and that the row
     * shows [expectedInstantPayment] and is editable. The two dialogs are left out of the
     * comparison: whether they show depends on dates and settings, not on the document type.
     */
    protected fun assertCase(
        asset: String,
        entry: Entry,
        expectedRoute: List<FlowScreen>,
        expectedInstantPayment: String
    ) = assertCase(asset, entry, expectedInstantPayment, "exactly $expectedRoute") { it == expectedRoute }

    /**
     * Like the other [assertCase], for a document whose route the API does not keep stable:
     * [routeMatches] gets the RA / Skonto screens that appeared and [routeDescription] says what
     * was expected, for the failure message.
     */
    protected fun assertCase(
        asset: String,
        entry: Entry,
        expectedInstantPayment: String,
        routeDescription: String,
        routeMatches: (List<FlowScreen>) -> Boolean
    ) {
        val route = openAndReachExtractions(asset, entry).filter { it in ROUTE_SCREENS }
        assertTrue("$asset took the route $route, expected $routeDescription", routeMatches(route))
        instantPaymentScreen.assertInstantPayment(expectedInstantPayment, asset)
    }

    /**
     * Follows the SDK from the analysis to the Extractions screen: dismisses the RA onboarding and
     * taps Proceed on the RA and Skonto screens. Waits on the UI, never on a fixed delay. Fails with
     * the visible text when no known screen appears within [STEP_TIMEOUT_MS] — a No Results or
     * error screen, for instance.
     */
    private fun walkToExtractions(asset: String): List<FlowScreen> {
        val flow = mutableListOf<FlowScreen>()
        returnAssistantSkontoOn = null // a RetryRule retry must not see the failed attempt's value
        repeat(MAX_STEPS) {
            awaitAnyFlowScreen()
            when {
                extractionScreen.isExtractionScreenDisplayedNow() -> return flow

                device.hasObject(By.text(dontAttachText)) -> {
                    flow += FlowScreen.ATTACH_DOCUMENT_DIALOG
                    device.findObject(By.text(dontAttachText)).click()
                    device.wait(Until.gone(By.text(dontAttachText)), STEP_TIMEOUT_MS)
                }

                device.hasObject(By.text(skontoDialogOkText)) -> {
                    flow += FlowScreen.SKONTO_EXPIRED_DIALOG
                    device.findObject(By.text(skontoDialogOkText)).click()
                    device.wait(Until.gone(By.text(skontoDialogOkText)), STEP_TIMEOUT_MS)
                }

                // Clicked by resource id: DigitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen
                // matches the English "Get Started" and does nothing in another device language.
                device.hasObject(By.res(RA_ONBOARDING_BUTTON)) -> {
                    device.findObject(By.res(RA_ONBOARDING_BUTTON)).click()
                    awaitGone(RA_ONBOARDING_BUTTON, "the Return Assistant onboarding")
                }

                digitalInvoiceScreen.isScreenDisplayed() -> {
                    if (digitalInvoiceScreen.isSkontoRowDisplayed()) {
                        flow += FlowScreen.RETURN_ASSISTANT_WITH_SKONTO
                        returnAssistantSkontoOn = digitalInvoiceScreen.isSkontoRowToggleChecked()
                    } else {
                        flow += FlowScreen.RETURN_ASSISTANT
                    }
                    digitalInvoiceScreen.clickProceedButton()
                    awaitGone(RA_LINE_ITEMS, "the Return Assistant")
                }

                // The expired-date info dialog is a separate window that attaches a moment after
                // the Skonto screen; give it that moment, or "proceed" would hit the dialog.
                skontoScreen.isScreenDisplayedNow() &&
                    device.wait(Until.hasObject(By.text(skontoDialogOkText)), DIALOG_GRACE_MS) != true -> {
                    flow += FlowScreen.SKONTO
                    skontoScreen.clickProceedButton()
                    awaitGone(SKONTO_TITLE, "the Skonto screen")
                }

                // The dialog came up during the grace wait: the next round dismisses it.
                device.hasObject(By.text(skontoDialogOkText)) -> Unit

                else -> fail(
                    "No RA, Skonto or Extractions screen for $asset after $flow. " +
                        skontoScreen.describeVisibleText()
                )
            }
        }
        fail("The Extractions screen did not appear for $asset after $flow")
        return flow
    }

    /**
     * Waits until a screen [walkToExtractions] knows is up: one of [ANY_FLOW_SCREEN], or the Skonto
     * info dialog or the attach dialog, which have no resource id. Each round is a UiAutomator wait, not a sleep.
     */
    private fun awaitAnyFlowScreen() {
        val deadline = SystemClock.uptimeMillis() + STEP_TIMEOUT_MS
        while (SystemClock.uptimeMillis() < deadline) {
            if (device.wait(Until.hasObject(By.res(ANY_FLOW_SCREEN)), POLL_MS) == true) return
            if (device.hasObject(By.text(skontoDialogOkText))) return
            if (device.hasObject(By.text(dontAttachText))) return
        }
    }

    /** "Don't attach" of the transaction-docs attach dialog, in the device language. */
    private val dontAttachText: String
        get() = InstrumentationRegistry.getInstrumentation().targetContext
            .getString(net.gini.android.bank.sdk.R.string.gbs_td_attach_document_dialog_cancel_button_text)

    /**
     * Waits until the screen just left is gone, so the next step cannot tap it again, and fails
     * right away if the tap did not leave it — instead of a route mismatch several steps later.
     */
    private fun awaitGone(screen: Pattern, name: String) {
        assertTrue(
            "The tap did not leave $name. ${skontoScreen.describeVisibleText()}",
            device.wait(Until.gone(By.res(screen)), STEP_TIMEOUT_MS) == true
        )
    }

    private companion object {
        /** Onboarding, RA and Skonto, Extractions: a few steps; the bound only stops a loop. */
        const val MAX_STEPS = 8

        /** Analysis against the real API can take long on BrowserStack devices. */
        const val STEP_TIMEOUT_MS = 45_000L

        /** One UiAutomator wait inside [awaitAnyFlowScreen]. */
        const val POLL_MS = 1_000L

        /** How long the Skonto screen gets to show its info dialog before "proceed" is tapped. */
        const val DIALOG_GRACE_MS = 2_000L

        /** Logcat tag of the route each walk took, for reading BrowserStack device logs. */
        const val LOG_TAG = "InstantPaymentTest"


        /** The screens that show which route a document took; the dialogs are not among them. */
        val ROUTE_SCREENS = setOf(
            FlowScreen.RETURN_ASSISTANT,
            FlowScreen.RETURN_ASSISTANT_WITH_SKONTO,
            FlowScreen.SKONTO
        )

        val RA_ONBOARDING_BUTTON: Pattern = Pattern.compile(".*:id/done_button")
        val RA_LINE_ITEMS: Pattern = Pattern.compile(".*:id/line_items")
        val SKONTO_TITLE: Pattern = Pattern.compile(".*skontoDiscountTitle")

        val ANY_FLOW_SCREEN: Pattern =
            Pattern.compile(".*(:id/transfer_summary|:id/line_items|:id/done_button|skontoDiscountTitle)")
    }
}

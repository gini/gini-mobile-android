package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.IdlingRegistry
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.AmountText
import net.gini.android.bank.sdk.exampleapp.ui.resources.DigitalInvoiceFixtures
import net.gini.android.bank.sdk.exampleapp.ui.resources.PdfUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.RetryRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.ReturnAssistantSkontoConfigurator
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ConfigurationScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.DigitalInvoiceScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ExtractionScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import java.math.BigDecimal

/**
 * Test class for Digital Invoice Screen.
 *
 * Runs on [DigitalInvoiceFixtures.RA_ASSET].
 *
 * | Xray | Case | Test |
 * |---|---|---|
 * | PP-2857 | onboarding shows text, button and illustration | [test1_digitalInvoiceOnboardingScreenIsDisplayed] |
 * | PP-2879 | RA on: "Get started" lists every position | [test1_digitalInvoiceOnboardingScreenIsDisplayed] |
 * | PP-2858 | item off: greyed out, price subtracted | [test2_disableToggleSwitchToRemoveItemFromList] |
 * | PP-2863 | other charges shown and in the total | [test5_verifyAdditionalChargesOnDigitalInvoice] |
 */
class DigitalInvoiceScreenTests {
    @get:Rule(order = Int.MIN_VALUE)
    val retryRule = RetryRule()

    @get:Rule
    val activityRule = activityScenarioRule<MainActivity>()

    @get:Rule
    val grantPermissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private val configurationScreen = ConfigurationScreen()
    private val mainScreen = MainScreen()
    private val onboardingScreen = OnboardingScreen()
    private val captureScreen = CaptureScreen()
    private val digitalInvoiceScreen = DigitalInvoiceScreen()
    private val extractionScreen = ExtractionScreen()
    private val pdfUploader = PdfUploader()
    private lateinit var idlingResource: SimpleIdlingResource

    @Before
    fun setup() {
        idlingResource = SimpleIdlingResource(10000)
        IdlingRegistry.getInstance().register(idlingResource)
    }

    private fun clickPhotoPaymentAndUploadFile() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickFiles()
        pdfUploader.uploadPdfFromFiles(DigitalInvoiceFixtures.RA_ASSET)
        idlingResource.waitForIdle()
    }

    /**
     * PP-2857: the digital invoice onboarding shows its text, button **and** illustration.
     * PP-2879: with the Return Assistant on, "Get started" leads to the digital invoice listing
     * every position of the invoice.
     *
     * The Return Assistant is enabled explicitly (Skonto off — the fixture has none), so the
     * test does not depend on the example app's defaults. The positions are matched by a stable
     * substring each ([DigitalInvoiceFixtures.RA_LINE_ITEM_MARKERS]); on failure the message
     * lists every line item and add-on read.
     *
     * "All items" means all items the API extracts as line items: the two articles. The printed
     * "Transportversicherung" position comes back inside the "Other charges" add-on (build
     * 57b22947), which test5 checks.
     */
    @Test
    fun test1_digitalInvoiceOnboardingScreenIsDisplayed() {
        ReturnAssistantSkontoConfigurator.applyFeatureConfiguration(
            activityRule.scenario,
            returnAssistantEnabled = true,
            skontoEnabled = false
        )
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenTextVisible =
            digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)

        val imageSlot = digitalInvoiceScreen.readOnboardingImageSlot()
        assertNotNull("No digital_invoice_image_container on the onboarding screen.", imageSlot)
        assertTrue("Onboarding illustration slot is not shown: $imageSlot.", imageSlot!!.isShown)
        assertTrue(
            "Onboarding illustration slot has no size: $imageSlot.",
            imageSlot.width > 0 && imageSlot.height > 0
        )
        assertTrue(
            "Onboarding illustration slot holds no illustration: $imageSlot.",
            imageSlot.childCount >= 1 && imageSlot.firstChildWidth > 0 && imageSlot.firstChildHeight > 0 &&
                imageSlot.firstChildHasContent
        )

        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val content = digitalInvoiceScreen.readListContent()
        DigitalInvoiceFixtures.RA_LINE_ITEM_MARKERS.forEach { marker ->
            assertTrue(
                "No line item containing '$marker' on the digital invoice; read ${content.describe()}.",
                content.lineItems.any { it.label.contains(marker) }
            )
        }
        assertEquals(
            "Number of line-item rows (with gbs_description); read ${content.describe()}.",
            DigitalInvoiceFixtures.RA_LINE_ITEM_MARKERS.size,
            content.lineItems.size
        )
    }

    /**
     * PP-2858: switching a line item off greys it out and subtracts its price from the total.
     *
     * "Greyed out" is asserted as the row's disabled state, which is what greys it. The total is
     * read at full precision before and after, and must drop by exactly the first row's gross
     * price.
     */
    @Test
    fun test2_disableToggleSwitchToRemoveItemFromList() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        // Espresso first: it waits out the idling resource, so the screen has settled before
        // the row is read through UiAutomator.
        val totalTextBefore = digitalInvoiceScreen.readTotalText()
        val totalBefore = AmountText.parse(totalTextBefore)
        val itemLabel = digitalInvoiceScreen.readFirstLineItemLabel()
        val itemPrice = digitalInvoiceScreen.readFirstLineItemGrossPrice()

        // The row-based switch, so the row priced above is the row switched off.
        digitalInvoiceScreen.clickLineItemSwitch()
        // Wait for the total first: the enabled state is read after the list has rebound.
        val totalAfter = digitalInvoiceScreen.waitForTotalTextToChangeFrom(totalTextBefore)
        val isItemEnabled = digitalInvoiceScreen.checkItemIsEnabledFromDigitalScreen()
        assertEquals(false, isItemEnabled)

        val expected = totalBefore.subtract(itemPrice)
        assertTrue(
            "Total after switching off '$itemLabel' (gross $itemPrice): expected $totalBefore - $itemPrice = " +
                "$expected, read $totalAfter (before: '$totalTextBefore').",
            totalAfter.compareTo(expected) == 0
        )
    }


    @Test
    fun test3_enableToggleSwitchAndVerifyAnItemIsAddedBackToList() {
        mainScreen.clickSettingButton()
        configurationScreen.scrollToUICustomizationText()
        pressBack()
        clickPhotoPaymentAndUploadFile()
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()
        digitalInvoiceScreen.clickArticleSwitch()
        idlingResource.waitForIdle()
        idlingResource.waitForIdle()
        digitalInvoiceScreen.clickArticleSwitch()
        val isItemEnabled = digitalInvoiceScreen.checkItemIsEnabledFromDigitalScreen()
        assertEquals(true, isItemEnabled)
    }

    @Test
    fun test4_differenceInTotalAmountWithSwitchEnabledOrDisabled() {
        mainScreen.clickSettingButton()
        configurationScreen.scrollToUICustomizationText()
        pressBack()
        clickPhotoPaymentAndUploadFile()
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()
        digitalInvoiceScreen.clickArticleSwitch()
        idlingResource.waitForIdle()
        idlingResource.waitForIdle()

        val isTotalTitleVisible = digitalInvoiceScreen.checkTotalTitleIsDisplayed()
        assertEquals(true, isTotalTitleVisible)

        val isTotalPriceVisible = digitalInvoiceScreen.checkTotalPriceIsDisplayed()
        assertEquals(true, isTotalPriceVisible)

        digitalInvoiceScreen.storeInitialPrice()
        val hasTotalSumDistinct = digitalInvoiceScreen.verifyTotalSumValue()
        assertEquals(true, hasTotalSumDistinct)

        digitalInvoiceScreen.clickArticleSwitch()
        idlingResource.waitForIdle()

        val isTotalPriceReAppear = digitalInvoiceScreen.checkTotalPriceIsDisplayed()
        assertEquals(true, isTotalPriceReAppear)

        digitalInvoiceScreen.storeUpdatedPrice()
        val hasTotalSumChanged = digitalInvoiceScreen.verifyTotalSumValue()
        assertEquals(true, hasTotalSumChanged)
        idlingResource.waitForIdle()
    }

    /**
     * PP-2863: other charges are shown and included in the total.
     *
     * The fixture has no tax line, so "taxes" is not checked. The "Other charges" add-on must
     * read [DigitalInvoiceFixtures.RA_OTHER_CHARGES], and the footer total must equal the sum
     * of every line item's gross price plus every add-on — and the printed
     * [DigitalInvoiceFixtures.RA_TOTAL]. The SDK computes the total from the extracted amount
     * to pay, not from the rows, so the sum check is not circular.
     */
    @Test
    fun test5_verifyAdditionalChargesOnDigitalInvoice() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()
        val isDisplayed = digitalInvoiceScreen.assertOtherChargesDisplayed()
        idlingResource.waitForIdle()
        assertEquals(true, isDisplayed)

        val content = digitalInvoiceScreen.readListContent()
        val otherChargesLabel = InstrumentationRegistry.getInstrumentation().targetContext
            .getString(net.gini.android.bank.sdk.R.string.gbs_digital_invoice_addon_other_charges)
        val otherCharges = content.addons.firstOrNull { it.label == otherChargesLabel }
        assertNotNull("No '$otherChargesLabel' add-on row; read ${content.describe()}.", otherCharges)
        assertTrue(
            "'$otherChargesLabel' add-on: expected ${DigitalInvoiceFixtures.RA_OTHER_CHARGES}, " +
                "read ${otherCharges!!.price}; all rows ${content.describe()}.",
            otherCharges.price?.compareTo(DigitalInvoiceFixtures.RA_OTHER_CHARGES) == 0
        )

        val rows = content.lineItems + content.addons
        assertTrue(
            "A row's price could not be read; read ${content.describe()}.",
            rows.all { it.price != null }
        )
        val sumOfRows = rows.mapNotNull { it.price }.fold(BigDecimal.ZERO) { sum, price -> sum.add(price) }

        val totalText = digitalInvoiceScreen.readTotalText()
        val total = AmountText.parse(totalText)
        assertTrue(
            "Total '$totalText' ($total) is not the sum of line items and add-ons ($sumOfRows); " +
                "read ${content.describe()}.",
            total.compareTo(sumOfRows) == 0
        )
        assertTrue(
            "Total '$totalText' ($total) is not the printed ${DigitalInvoiceFixtures.RA_TOTAL}.",
            total.compareTo(DigitalInvoiceFixtures.RA_TOTAL) == 0
        )
    }

    @Test
    fun test6_checkTransferSummaryButtonIsClickableAfterClickOnProceedButton() {
        mainScreen.clickSettingButton()
        configurationScreen.clickTransactionDocsSwitch()
        pressBack()
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()
        digitalInvoiceScreen.clickProceedButton()
        val isTransferSummaryButtonVisible =
            extractionScreen.checkTransferSummaryButtonIsClickable()
        assertEquals(true, isTransferSummaryButtonVisible)
    }

    @Test
    fun test7_clickHelpButtonAndVerifyContentOnHelpScreen() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()
        digitalInvoiceScreen.clickHelpButtonOnDigitalInvoiceScreen()
        val isHelpTextVisible = digitalInvoiceScreen.verifyHelpTextOnNextScreen()
        assertEquals(true, isHelpTextVisible)

        val isFirstTitleTextVisible = digitalInvoiceScreen.verifyFirstTitleOnHelpScreen()
        assertEquals(true, isFirstTitleTextVisible)
    }

    @Test
    fun test8_checkMainScreenTitleIsDisplayedAfterClickOnCancelButton() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()
        digitalInvoiceScreen.clickCancelButton()
        val isDescriptionTitleVisible = mainScreen.assertDescriptionTitle()
        assertEquals(true, isDescriptionTitleVisible)
    }

}
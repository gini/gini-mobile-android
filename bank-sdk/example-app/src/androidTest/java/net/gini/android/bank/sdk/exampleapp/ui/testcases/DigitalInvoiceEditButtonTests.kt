package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import android.content.Context
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.IdlingRegistry
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.rule.GrantPermissionRule
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.DigitalInvoiceFixtures
import net.gini.android.bank.sdk.exampleapp.ui.resources.PdfUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.RetryRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.DigitalInvoiceEditButton
import net.gini.android.bank.sdk.exampleapp.ui.screens.DigitalInvoiceScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Assume
import org.junit.Before
import org.junit.Ignore
import org.junit.Rule
import org.junit.Test
import java.util.Properties

/**
 * Test class for Edit button on Digital Invoice Screen.
 *
 * Runs on [DigitalInvoiceFixtures.RA_ASSET]; every case edits the first line item.
 *
 * | Xray | Case | Test |
 * |---|---|---|
 * | PP-2850 | + tapped 5× raises the quantity by 5 | [test4_increaseQuantityByTappingPlus] |
 * | PP-2851 | quantity 0 is not accepted, minimum is 1 | [test6_verifyThatMinimumQuantityIs1] |
 * | PP-2853 | closing the sheet discards changes | [test8_clickCancelButtonAndVerifyItemDetailsRemainUnchanged] |
 */
class DigitalInvoiceEditButtonTests {
    @get:Rule(order = Int.MIN_VALUE)
    val retryRule = RetryRule()

    @get:Rule
    val activityRule = activityScenarioRule<MainActivity>()

    @get: Rule
    val grantPermissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private val mainScreen = MainScreen()
    private val onboardingScreen = OnboardingScreen()
    private val captureScreen = CaptureScreen()
    private val digitalInvoiceScreen = DigitalInvoiceScreen()
    private val digitalInvoiceEditButton = DigitalInvoiceEditButton()
    private val pdfUploader = PdfUploader()
    private lateinit var idlingResource: SimpleIdlingResource
    private val increaseQuantity = 5
    private val decreaseQuantity = 2

    val testProperties = Properties().apply {
        // On CI / BrowserStack the generated test.properties may be absent from the
        // test APK. A missing file must mean "run the test" (see cancelTestIfRunOnCi),
        // so swallow the error instead of aborting the whole test class at construction.
        runCatching {
            getApplicationContext<Context>().resources.assets
                .open("test.properties").use { load(it) }
        }
    }

    private fun cancelTestIfRunOnCi() {
        val ignoreTests = testProperties["ignoreLocalTests"] as? String
        Assume.assumeTrue(ignoreTests != "true")
    }

    @Before
    fun setup() {
        cancelTestIfRunOnCi()
        idlingResource = SimpleIdlingResource(10000)
        IdlingRegistry.getInstance().register(idlingResource)
    }

    @After
    fun tearDown() {
        IdlingRegistry.getInstance().unregister(idlingResource)
    }

    private fun clickPhotoPaymentAndUploadFile() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickFiles()
        pdfUploader.uploadPdfFromFiles(DigitalInvoiceFixtures.RA_ASSET)
        idlingResource.waitForIdle()
    }

    @Test
    fun test1_verifyNameIsUpdatedAfterEditing() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible = digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)

        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()

        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)
        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()

        val isEditArticleTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)
        val isNameTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_name)
        assertEquals(true, isNameTextVisible)

        digitalInvoiceEditButton.editElementTextOnArticleBottomSheet(net.gini.android.bank.sdk.R.id.gbs_article_name_edit_txt, "Testing")
        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()
        idlingResource.waitForIdle()

        val isDigitalInvoiceTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTitleIsDisplayed()
        assertEquals(true, isDigitalInvoiceTextVisible)
        val isNameFieldUpdated = digitalInvoiceEditButton.checkNameIsUpdated("Testing")
          assertEquals(true, isNameFieldUpdated)
    }

    @Test
    fun test2_verifyUnitPriceIsUpdatedAfterEditing() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible = digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)
        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()
        val isEditArticleTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)

        val isUnitPriceTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_unit_price)
        assertEquals(true, isUnitPriceTextVisible)
        digitalInvoiceEditButton.editElementTextOnArticleBottomSheet(net.gini.android.bank.sdk.R.id.gbs_unit_price_edit_txt, "10.00")
        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()
        idlingResource.waitForIdle()

        val isDigitalInvoiceTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTitleIsDisplayed()
        assertEquals(true, isDigitalInvoiceTextVisible)
        val isUnitPriceFieldUpdated = digitalInvoiceEditButton.checkUnitPriceIsUpdated("10.00")
        assertEquals(true, isUnitPriceFieldUpdated)
    }

    @Test
    fun test3_verifyQuantityIsUpdatedAfterEditing() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible = digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)
        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()
        val isEditArticleTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)

        val isQuantityTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_quantity)
        assertEquals(true, isQuantityTextVisible)
        digitalInvoiceEditButton.editElementTextOnArticleBottomSheet(net.gini.android.bank.sdk.R.id.gbs_quantity_edit_txt, "4")
        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()
        idlingResource.waitForIdle()

        val isDigitalInvoiceTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTitleIsDisplayed()
        assertEquals(true, isDigitalInvoiceTextVisible)
        val isQuantityFieldUpdated = digitalInvoiceEditButton.checkQuantityIsUpdated("4")
        assertEquals(true, isQuantityFieldUpdated)
    }

    /**
     * PP-2850: tapping + five times raises the quantity by five.
     *
     * Reads the first row's quantity first (the fixture prints 1), taps + exactly five times,
     * and checks both the sheet's field and, after saving, the row ("6x …"). The previous
     * helper tapped one time fewer than asked, so the old assertion compared against 5.
     */
    @Test
    fun test4_increaseQuantityByTappingPlus() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible = digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)

        val rowTextBefore = digitalInvoiceEditButton.readFirstRowText()
        assertNotNull("No line-item row on the digital invoice screen.", rowTextBefore)
        val initialQuantity = digitalInvoiceEditButton.quantityFromRowText(rowTextBefore!!)
        assertEquals(
            "First row quantity before editing (row read: '$rowTextBefore').",
            DigitalInvoiceFixtures.RA_LINE_ITEM_QUANTITY,
            initialQuantity
        )
        val expectedQuantity = initialQuantity!! + increaseQuantity

        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()
        val isEditArticleTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)

        val isQuantityTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_quantity)
        assertEquals(true, isQuantityTextVisible)
        digitalInvoiceEditButton.clickPlusToIncreaseQuantityExactly(increaseQuantity)

        val quantityField = digitalInvoiceEditButton.readQuantityField()
        assertEquals(
            "Quantity field after tapping + $increaseQuantity times from $initialQuantity " +
                "(field read: '$quantityField').",
            "$expectedQuantity",
            quantityField
        )

        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()
        assertTrue("The edit sheet did not close after Save.", digitalInvoiceEditButton.waitForEditSheetToClose())
        digitalInvoiceEditButton.waitForFirstRowTextToChangeFrom(rowTextBefore)

        val rowTextAfter = digitalInvoiceEditButton.readFirstRowText()
        val quantityAfter = rowTextAfter?.let { digitalInvoiceEditButton.quantityFromRowText(it) }
        assertEquals(
            "First row quantity after saving (row read: '$rowTextAfter', before: '$rowTextBefore').",
            expectedQuantity,
            quantityAfter
        )
        assertTrue(
            "checkQuantityIsUpdated disagrees with the row read: '$rowTextAfter'.",
            digitalInvoiceEditButton.checkQuantityIsUpdated("$expectedQuantity")
        )
    }

    @Test
    fun test5_decreaseQuantityByTappingMinus() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible = digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)
        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()
        val isEditArticleTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)

        val isQuantityTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_quantity)
        assertEquals(true, isQuantityTextVisible)
        digitalInvoiceEditButton.clickPlusToIncreaseQuantity(increaseQuantity)
        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()

        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()
        idlingResource.waitForIdle()
        digitalInvoiceEditButton.clickMinusToDecreaseQuantity(decreaseQuantity)
        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()
        idlingResource.waitForIdle()

        val isDigitalInvoiceTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTitleIsDisplayed()
        assertEquals(true, isDigitalInvoiceTextVisible)
        val isQuantityFieldUpdated = digitalInvoiceEditButton.checkQuantityIsUpdated("$decreaseQuantity")
        assertEquals(true, isQuantityFieldUpdated)
    }

    /**
     * PP-2851: the quantity cannot go below 1.
     *
     * Types 0 into the quantity field; the sheet must put 1 back, and the row must read "1x …"
     * after saving. Replaces `assertNotEquals(1, Boolean)`, which compared an Int with a
     * Boolean and could never fail.
     */
    @Test
    fun test6_verifyThatMinimumQuantityIs1() {
        clickPhotoPaymentAndUploadFile()
        val isOnboardingScreenTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible = digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)
        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()
        val isEditArticleTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)

        val isQuantityTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_quantity)
        assertEquals(true, isQuantityTextVisible)
        // + once first (field 2), so the field does not already read 1: if the typed 0 were
        // dropped instead of coerced, the field would stay at 2 and the row would save as 2x.
        digitalInvoiceEditButton.clickPlusToIncreaseQuantityExactly(1)
        digitalInvoiceEditButton.editElementTextOnArticleBottomSheet(net.gini.android.bank.sdk.R.id.gbs_quantity_edit_txt, "0")

        // LineItemDetailsScreenPresenter.setQuantity coerces 0 to MIN_QUANTITY (1) and
        // DigitalInvoiceBottomSheet.showQuantity rewrites the field, on the main thread —
        // Espresso's read runs after that has settled.
        val quantityField = digitalInvoiceEditButton.readQuantityField()
        assertEquals(
            "Quantity field after typing 0 (field read: '$quantityField').",
            "$MIN_QUANTITY",
            quantityField
        )

        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()
        assertTrue("The edit sheet did not close after Save.", digitalInvoiceEditButton.waitForEditSheetToClose())

        val isDigitalInvoiceTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTitleIsDisplayed()
        assertEquals(true, isDigitalInvoiceTextVisible)
        val rowTextAfter = digitalInvoiceEditButton.readFirstRowText()
        val quantityAfter = rowTextAfter?.let { digitalInvoiceEditButton.quantityFromRowText(it) }
        assertEquals(
            "First row quantity after saving quantity 0 (row read: '$rowTextAfter').",
            MIN_QUANTITY,
            quantityAfter
        )
    }

    @Test
    fun test7_checkCurrencyForUnitPrice() {
        clickPhotoPaymentAndUploadFile()

        val isOnboardingScreenTextVisible = digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible = digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)
        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()
        val isEditArticleTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)
        idlingResource.waitForIdle()
        val isUnitPriceTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_unit_price)
        assertEquals(true, isUnitPriceTextVisible)
        idlingResource.waitForIdle()
        val isCurrencyEuroVisible = digitalInvoiceEditButton.checkCurrencyForUnitPrice()
        assertEquals(true, isCurrencyEuroVisible)
    }

    /**
     * PP-2853: changes made in the edit sheet are discarded when it is closed.
     *
     * Reads the first row's name and quantity, opens Edit, raises the quantity by one and
     * replaces the name, then closes the sheet with its close button. The row must still show
     * the name and quantity read before. Replaces an `if (initialName == updatedName)` that
     * compared `Unit` with `Unit` and asserted nothing about the row.
     */
    @Test
    fun test8_clickCancelButtonAndVerifyItemDetailsRemainUnchanged() {
        clickPhotoPaymentAndUploadFile()

        val isOnboardingScreenTextVisible =
            digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)

        val rowTextBefore = digitalInvoiceEditButton.readFirstRowText()
        assertNotNull("No line-item row on the digital invoice screen.", rowTextBefore)
        val nameBefore = digitalInvoiceEditButton.nameFromRowText(rowTextBefore!!)
        val quantityBefore = digitalInvoiceEditButton.quantityFromRowText(rowTextBefore)
        assertNotNull("Could not read a name from the first row '$rowTextBefore'.", nameBefore)
        assertNotNull("Could not read a quantity from the first row '$rowTextBefore'.", quantityBefore)

        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()

        val isEditArticleTextVisible =
            digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)
        val isNameTextVisible =
            digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_name)
        assertEquals(true, isNameTextVisible)

        // + first: typing the name opens the keyboard, which may cover the quantity row.
        digitalInvoiceEditButton.clickPlusToIncreaseQuantityExactly(1)
        digitalInvoiceEditButton.editElementTextOnArticleBottomSheet(
            net.gini.android.bank.sdk.R.id.gbs_article_name_edit_txt,
            CHANGED_NAME
        )

        // Prove the sheet really holds changes, so an unchanged row means "discarded".
        val quantityField = digitalInvoiceEditButton.readQuantityField()
        assertEquals(
            "Quantity field after one tap on + (field read: '$quantityField').",
            "${quantityBefore!! + 1}",
            quantityField
        )
        val nameField = digitalInvoiceEditButton.readNameField()
        assertEquals("Name field after editing (field read: '$nameField').", CHANGED_NAME, nameField)

        digitalInvoiceEditButton.clickCancelButtonOnEditArticleBottomSheet()
        assertTrue("The edit sheet did not close after Close.", digitalInvoiceEditButton.waitForEditSheetToClose())

        assertFalse(
            "The discarded name '$CHANGED_NAME' reached the row after Close.",
            digitalInvoiceEditButton.waitForRowContaining(CHANGED_NAME)
        )
        val rowTextAfter = digitalInvoiceEditButton.readFirstRowText()
        val nameAfter = rowTextAfter?.let { digitalInvoiceEditButton.nameFromRowText(it) }
        val quantityAfter = rowTextAfter?.let { digitalInvoiceEditButton.quantityFromRowText(it) }
        assertEquals(
            "First row name after closing the sheet (row read: '$rowTextAfter', before: '$rowTextBefore').",
            nameBefore,
            nameAfter
        )
        assertEquals(
            "First row quantity after closing the sheet (row read: '$rowTextAfter', before: '$rowTextBefore').",
            quantityBefore,
            quantityAfter
        )
    }

    @Test
    fun test9_verifyInlineErrorWhenNameFieldIsEmpty() {
        clickPhotoPaymentAndUploadFile()
        idlingResource.waitForIdle()
        val isOnboardingScreenTextVisible =
            digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)
        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()

        val isEditArticleTextVisible =
            digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)
        val isNameTextVisible =
            digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_name)
        assertEquals(true, isNameTextVisible)

        digitalInvoiceEditButton.removeTextFromElementOnArticleBottomSheet(net.gini.android.bank.sdk.R.id.gbs_article_name_edit_txt)
        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()
        idlingResource.waitForIdle()
        val isInlineErrorVisible =
            digitalInvoiceEditButton.verifyInlineErrorOnElement(net.gini.android.bank.sdk.R.id.gbs_name_error_textView, "Please enter the article name.")
        assertEquals(true, isInlineErrorVisible)
    }

    @Test
    fun test10_verifyInlineErrorWhenUnitPriceFieldIsEmpty() {
        clickPhotoPaymentAndUploadFile()

        val isOnboardingScreenTextVisible =
            digitalInvoiceScreen.checkDigitalInvoiceTextOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenTextVisible)
        val isOnboardingScreenButtonVisible =
            digitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed()
        assertEquals(true, isOnboardingScreenButtonVisible)
        digitalInvoiceScreen.clickGetStartedButtonOnOnboardingScreen()
        idlingResource.waitForIdle()

        val isEditButtonVisible = digitalInvoiceEditButton.checkEditButtonTitleIsDisplayed()
        assertEquals(true, isEditButtonVisible)
        digitalInvoiceEditButton.clickEditButtonOnDigitalInvoiceScreen()

        val isEditArticleTextVisible =
            digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_edit_article)
        assertEquals(true, isEditArticleTextVisible)
        val isUnitPriceTextVisible = digitalInvoiceEditButton.checkElementTitleIsDisplayed(net.gini.android.bank.sdk.R.string.gbs_unit_price)
        assertEquals(true, isUnitPriceTextVisible)

        digitalInvoiceEditButton.removeTextFromElementOnArticleBottomSheet(net.gini.android.bank.sdk.R.id.gbs_unit_price_edit_txt)
        digitalInvoiceEditButton.clickSaveButtonOnEditArticleBottomSheet()
        idlingResource.waitForIdle()
        val isInlineErrorVisible =
            digitalInvoiceEditButton.verifyInlineErrorOnElement(net.gini.android.bank.sdk.R.id.gbs_price_error_textView, "Please enter the article price.")
        assertEquals(true, isInlineErrorVisible)
    }

    private companion object {
        /** `LineItemDetailsScreenPresenter`'s `MIN_QUANTITY`, which is internal to the SDK. */
        const val MIN_QUANTITY = 1

        /** The name typed into the sheet before it is closed without saving (PP-2853). */
        const val CHANGED_NAME = "Changed by test"
    }
}
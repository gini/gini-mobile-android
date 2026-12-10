package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import android.content.Context
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.IdlingRegistry
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.test.uiautomator.UiDevice
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.ExtractionRowExpectations
import net.gini.android.bank.sdk.exampleapp.ui.resources.ImageUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.PdfUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.RetryRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.ReturnAssistantSkontoConfigurator
import net.gini.android.bank.sdk.exampleapp.ui.resources.SavedTransactionsReader
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ConfigurationScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ExtractionScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ReviewScreen
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Properties


/**
 * Test class for Extraction screen.
 */
class ExtractionScreenTests {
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
    private val imageUploader = ImageUploader()
    private val reviewScreen = ReviewScreen()
    private val extractionScreen = ExtractionScreen()
    private val configurationScreen = ConfigurationScreen()
    private val pdfUploader = PdfUploader()
    private lateinit var idlingResource: SimpleIdlingResource

    private fun grantStoragePermission() {
        val device: UiDevice = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        device.executeShellCommand("pm grant net.gini.android.bank.sdk.exampleapp android.permission.READ_EXTERNAL_STORAGE")
        device.executeShellCommand("pm grant net.gini.android.bank.sdk.exampleapp android.permission.WRITE_EXTERNAL_STORAGE")
    }

    val testProperties = Properties().apply {
        // On CI / BrowserStack the generated test.properties may be absent from the
        // test APK. A missing file must mean "run the test" (see cancelTestIfRunOnCi),
        // so swallow the error instead of aborting the whole test class at construction.
        runCatching {
            getApplicationContext<Context>().resources.assets
                .open("test.properties").use { load(it) }
        }
    }

    @Before
    fun setup() {
        cancelTestIfRunOnCi()
        grantStoragePermission()
        idlingResource = SimpleIdlingResource(2000)
        IdlingRegistry.getInstance().register(idlingResource)
        mainScreen.clickSettingButton()
        configurationScreen.clickTransactionDocsSwitch()
        pressBack()
    }

    @Test
    fun test1_clickTransferSummaryButton() {
        chooseAndUploadImageFromPhotos()
        idlingResource.waitForIdle()
        reviewScreen.assertReviewTitleIsDisplayed()
        reviewScreen.clickProcessButton()
        idlingResource.waitForIdle()
        extractionScreen.clickTransferSummaryButton()
    }

    @Test
    fun test2_editIbanFieldAndCheckTransferSummaryButtonClickable() {
        chooseAndUploadImageFromPhotos()
        idlingResource.waitForIdle()
        reviewScreen.assertReviewTitleIsDisplayed()
        reviewScreen.clickProcessButton()
        idlingResource.waitForIdle()
        extractionScreen.editTransferSummaryFields("iban", "DE48120400000180115890")
        extractionScreen.checkTransferSummaryButtonIsClickable()
    }

    @Test
    fun test3_editAmountFieldAndCheckTransferSummaryButtonClickable() {
        chooseAndUploadImageFromPhotos()
        idlingResource.waitForIdle()
        reviewScreen.assertReviewTitleIsDisplayed()
        reviewScreen.clickProcessButton()
        idlingResource.waitForIdle()
        extractionScreen.editTransferSummaryFields("amountToPay", "200:EUR")
        extractionScreen.checkTransferSummaryButtonIsClickable()
    }

    @Test
    fun test4_editPurposeFieldAndCheckTransferSummaryButtonClickable() {
        chooseAndUploadImageFromPhotos()
        idlingResource.waitForIdle()
        reviewScreen.assertReviewTitleIsDisplayed()
        reviewScreen.clickProcessButton()
        idlingResource.waitForIdle()
        extractionScreen.editTransferSummaryFields("paymentPurpose", "Rent")
        extractionScreen.checkTransferSummaryButtonIsClickable()
    }

    @Test
    fun test5_editRecipientFieldAndCheckTransferSummaryButtonClickable() {
        chooseAndUploadImageFromPhotos()
        idlingResource.waitForIdle()
        reviewScreen.assertReviewTitleIsDisplayed()
        reviewScreen.clickProcessButton()
        idlingResource.waitForIdle()
        extractionScreen.editTransferSummaryFields("paymentRecipient", "Zalando Gmbh & Co. KG")
        extractionScreen.checkTransferSummaryButtonIsClickable()
    }

    @Test
    fun test6_pressBackOnTransferSummaryAndShowsMainScreenOnSubsequentLaunches() {
        chooseAndUploadImageFromPhotos()
        idlingResource.waitForIdle()
        reviewScreen.assertReviewTitleIsDisplayed()
        reviewScreen.clickProcessButton()
        pressBack()
        mainScreen.assertDescriptionTitle()
    }

    /**
     * Xray PP-2464 (PP-4163) — SEPA regression on the transaction summary: a SEPA invoice PDF
     * shows the SEPA rows editable and no CX rows; IBAN and purpose can be edited; "Transfer
     * summary" hands the edited values on.
     *
     * Asserted:
     * - each key of [SEPA_EDITABLE_KEYS] has a row whose field is enabled (all failing keys are
     *   reported together), and `iban` is filled — the example app pads missing SEPA keys with
     *   empty rows, so only a filled value proves the backend analysed the document;
     * - none of [CX_ONLY_KEYS] has a row. In SEPA mode `ExtractionsActivity` never flattens the
     *   `crossBorderPayment` compound extraction, so these can only appear if the backend returned
     *   them as plain specific extractions, or if that SEPA/CX split regresses;
     * - after editing, the rows show [EDITED_IBAN] and [EDITED_PURPOSE] (read back from the
     *   list; that the edit reached the activity's extraction map is proven by the stored
     *   transaction below);
     * - after tapping "Transfer summary", the screen closes and the example app has stored one
     *   more transaction whose `iban` and `paymentPurpose` are the edited values. That record is
     *   written from the same `SepaFields` object passed to `GiniBank.sendTransferSummary`
     *   (see [SavedTransactionsReader]).
     *
     * Not asserted: that the Gini backend received the feedback — `sendTransferSummary` gives the
     * app no result to observe. The case's Skonto / Return Assistant steps are conditional; they
     * are switched off here and `sepa_invoice.pdf` is the fixture the smoke journeys use for the
     * plain extraction screen.
     *
     * The IBAN is typed with spaces, exactly as the case gives it: the row is a plain
     * `inputType="text"` field with no formatting, and the app passes the text on verbatim.
     */
    @Test
    fun test7_sepaRowsEditableWithoutCxRowsAndEditedValuesAreSentInTransferSummary() {
        ReturnAssistantSkontoConfigurator.applyFeatureConfiguration(
            activityRule.scenario,
            returnAssistantEnabled = false,
            skontoEnabled = false
        )
        runCatching { pdfUploader.copyPdfToDownloads(getApplicationContext(), SEPA_INVOICE_PDF) }
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickFiles()
        pdfUploader.uploadPdfFromFiles(SEPA_INVOICE_PDF)
        idlingResource.waitForIdle()
        assertTrue(
            "Expected the extraction screen after analysing $SEPA_INVOICE_PDF.",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )

        val rows = extractionScreen.readAllExtractionRows()
        ExtractionRowExpectations.assertRows(
            rows = rows,
            expectedKeys = SEPA_EDITABLE_KEYS,
            requireFilled = false,
            requireEditable = true,
            context = "PP-2464 SEPA rows, $SEPA_INVOICE_PDF"
        )
        assertTrue(
            "Expected the IBAN row to be filled for $SEPA_INVOICE_PDF, but it is '${rows["iban"]?.value}'.",
            rows["iban"]?.value?.isNotBlank() == true
        )
        ExtractionRowExpectations.assertRowsAbsent(
            rows = rows,
            unexpectedKeys = CX_ONLY_KEYS,
            context = "PP-2464 CX rows in SEPA mode, $SEPA_INVOICE_PDF"
        )

        extractionScreen.replaceExtractionFieldValue("iban", EDITED_IBAN)
        extractionScreen.replaceExtractionFieldValue("paymentPurpose", EDITED_PURPOSE)

        val editedRows = extractionScreen.readAllExtractionRows()
        assertEquals(EDITED_IBAN, editedRows["iban"]?.value)
        assertEquals(EDITED_PURPOSE, editedRows["paymentPurpose"]?.value)

        val storedBefore = SavedTransactionsReader.readAll().size
        extractionScreen.clickTransferSummaryButton()
        assertTrue(
            "Expected the extraction screen to close after tapping Transfer summary.",
            extractionScreen.waitForExtractionScreenToClose()
        )

        val stored = SavedTransactionsReader.readAll()
        assertEquals(
            "Expected exactly one transaction to be stored by Transfer summary.",
            storedBefore + 1,
            stored.size
        )
        assertEquals(EDITED_IBAN, stored.last().iban)
        assertEquals(EDITED_PURPOSE, stored.last().paymentPurpose)
    }

    private fun chooseAndUploadImageFromPhotos() {
        imageUploader.copyImageToDownloads(getApplicationContext(), "test_image.jpeg")
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickPhotos()
        imageUploader.uploadImageFromPhotos()
        imageUploader.clickAddButton()
    }

    private fun cancelTestIfRunOnCi() {
        val ignoreTests = testProperties["ignoreLocalTests"] as? String
        Assume.assumeTrue(ignoreTests != "true")
    }

    @After
    fun tearDown() {
        IdlingRegistry.getInstance().unregister(idlingResource)
    }

    private companion object {
        const val SEPA_INVOICE_PDF = "sepa_invoice.pdf"

        /** The SEPA rows PP-2464 requires present and editable — the app's seven editable keys. */
        val SEPA_EDITABLE_KEYS = listOf(
            "iban",
            "bic",
            "amountToPay",
            "paymentRecipient",
            "paymentPurpose",
            "paymentReference",
            "instantPayment"
        )

        /** CX rows that must not appear for a SEPA invoice in SEPA mode. */
        val CX_ONLY_KEYS = listOf("creditorAccountNumber", "creditorCountry", "instructedAmount")

        const val EDITED_IBAN = "DE89 3704 0044 0532 0130 00"
        const val EDITED_PURPOSE = "Test"
    }
}
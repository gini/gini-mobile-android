package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.test.uiautomator.UiDevice
import net.gini.android.bank.sdk.exampleapp.ui.ConfigurationViewModel
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ConfigurationScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ExtractionScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources
import net.gini.android.bank.sdk.exampleapp.ui.resources.ExtractionRowExpectations
import net.gini.android.bank.sdk.exampleapp.ui.resources.PdfUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.RetryRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.ReturnAssistantSkontoConfigurator
import net.gini.android.bank.sdk.exampleapp.ui.resources.TransactionDocsConfigurator
import net.gini.android.capture.GiniCapture
import net.gini.android.capture.ProductTag
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.util.Properties

/**
 * Tests for productTag configuration in GiniBankConfiguration.
 *
 * sepaExtractions and cxExtractions are set via the Configuration screen UI toggle.
 * autoDetectExtractions and OtherProductTag have no UI toggle, so they are set by
 * accessing the ConfigurationViewModel directly through the activity.
 * All values are confirmed via GiniCapture.getInstance().productTag once the SDK
 * is running (after clickPhotoPaymentButton()).
 *
 * test1–5 and test9 are network-free. test6–8 (PP-4163, Xray PP-2448/2449/2450) import a PDF
 * and analyse it on the real Gini backend; they are skipped where `test.properties` sets
 * `ignoreLocalTests=true` and their extra setup lives in `prepareRealBackendImport`, which
 * test1–5 never call.
 */
class ProductTagConfigurationTests {

    @get:Rule(order = Int.MIN_VALUE)
    val retryRule = RetryRule()

    @get:Rule
    val activityRule = activityScenarioRule<MainActivity>()

    @get:Rule
    val grantPermissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private val mainScreen = MainScreen()
    private val onboardingScreen = OnboardingScreen()
    private val configurationScreen = ConfigurationScreen()
    private val captureScreen = CaptureScreen()
    private val extractionScreen = ExtractionScreen()
    private val pdfUploader = PdfUploader()

    private val testProperties = Properties().apply {
        // On CI / BrowserStack the generated test.properties may be absent from the test APK.
        // A missing file must mean "run the test" — see prepareRealBackendImport.
        runCatching {
            getApplicationContext<Context>().resources.assets
                .open("test.properties").use { load(it) }
        }
    }

    @After
    fun resetProductTag() {
        // These tests change the SDK's global product tag; reset it to the default
        // (SepaExtractions) so they don't pollute the configuration for tests that run
        // afterwards. Wrapped defensively so a reset hiccup can't fail an otherwise-green test.
        runCatching { setProductTag(ProductTag.SepaExtractions) }
    }

    // ─────────────────────────────────────────────────────────────────────────

    /**
     * When no productTag is configured the SDK defaults to SepaExtractions.
     */
    @Test
    fun test1_defaultProductTagIsSepaExtractions() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()

        assertEquals(ProductTag.SepaExtractions, GiniCapture.getInstance().productTag)
    }

    /**
     * SepaExtractions can be set explicitly via the Configuration screen:
     * toggle CX on, then toggle it back off before starting the SDK.
     */
    @Test
    fun test2_sepaExtractionsCanBeSet() {
        mainScreen.clickSettingButton()
        configurationScreen.clickProductTagCxSwitch()  // SEPA → CX
        configurationScreen.clickProductTagCxSwitch()  // CX → SEPA (explicit)
        configurationScreen.assertProductTagSwitchIsUnchecked()
        pressBack()

        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()

        assertEquals(ProductTag.SepaExtractions, GiniCapture.getInstance().productTag)
    }

    /**
     * CxExtractions can be set via the Configuration screen toggle.
     */
    @Test
    fun test3_cxExtractionsCanBeSet() {
        mainScreen.clickSettingButton()
        configurationScreen.clickProductTagCxSwitch()  // SEPA → CX
        configurationScreen.assertProductTagSwitchIsChecked()
        pressBack()

        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()

        assertEquals(ProductTag.CxExtractions, GiniCapture.getInstance().productTag)
    }

    /**
     * AutoDetectExtractions can be set programmatically (no UI toggle exists for it).
     * The value is confirmed in the running SDK instance.
     */
    @Test
    fun test4_autoDetectExtractionsCanBeSet() {
        setProductTag(ProductTag.AutoDetectExtractions)

        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()

        val productTag = GiniCapture.getInstance().productTag
        assertEquals(ProductTag.AutoDetectExtractions, productTag)
        assertEquals("autoDetectExtractions", productTag.value)
    }

    /**
     * A custom/dynamic productTag value (OtherProductTag) can be set programmatically.
     * The string value is preserved and confirmed in the running SDK instance.
     */
    @Test
    fun test5_customProductTagCanBeSet() {
        val customValue = "myCustomProductTag"
        setProductTag(ProductTag.OtherProductTag(customValue))

        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()

        val productTag = GiniCapture.getInstance().productTag
        assertEquals(ProductTag.OtherProductTag(customValue), productTag)
        assertEquals(customValue, productTag.value)
    }

    // ── PP-4163 CX Payment cases (real Gini backend from here on, except test9) ──

    /**
     * Xray PP-2448 — with the default product tag (SEPA, no settings touched), a SEPA invoice PDF
     * reaches the extraction screen with the SEPA rows filled.
     *
     * Asserted: the SDK ran with [ProductTag.SepaExtractions], and each key of [SEPA_SUMMARY_KEYS]
     * has a row with a non-blank value. All failing keys are reported together.
     *
     * Not asserted: that a row merely exists. The example app adds every missing key of its seven
     * editable SEPA fields as an empty row (`ExtractionsActivity.setUpRecyclerView`), so presence
     * proves nothing for those; a filled value does. `paymentDueDate` and `paymentState` are not
     * padded — they appear only when the backend returns them. The case lists the keys as "e.g.";
     * a key `sepa_invoice.pdf` does not produce shows up in the failure message.
     *
     * Return Assistant and Skonto are off so the PDF lands on the plain extraction screen.
     */
    @Test
    fun test6_defaultProductTagShowsSepaRowsForSepaInvoice() {
        prepareRealBackendImport()

        importPdfToExtractionScreen(SEPA_INVOICE_PDF)

        assertEquals(ProductTag.SepaExtractions, GiniCapture.getInstance().productTag)
        ExtractionRowExpectations.assertRows(
            rows = extractionScreen.readAllExtractionRows(),
            expectedKeys = SEPA_SUMMARY_KEYS,
            requireFilled = true,
            requireEditable = false,
            context = "PP-2448 default tag, $SEPA_INVOICE_PDF"
        )
    }

    /**
     * Xray PP-2449 — SEPA set explicitly in the settings (CX switch on, then off again, as in
     * [test2_sepaExtractionsCanBeSet]); a SEPA invoice PDF then shows the SEPA rows filled.
     *
     * Asserted: the CX switch ends unchecked, the SDK ran with [ProductTag.SepaExtractions], and
     * each key of [SEPA_SUMMARY_KEYS] has a row with a non-blank value (all failures reported
     * together). Same limits as [test6_defaultProductTagShowsSepaRowsForSepaInvoice].
     */
    @Test
    fun test7_explicitSepaProductTagShowsSepaRowsForSepaInvoice() {
        prepareRealBackendImport()

        mainScreen.clickSettingButton()
        configurationScreen.clickProductTagCxSwitch()  // SEPA → CX
        configurationScreen.clickProductTagCxSwitch()  // CX → SEPA (explicit)
        configurationScreen.assertProductTagSwitchIsUnchecked()
        pressBack()

        importPdfToExtractionScreen(SEPA_INVOICE_PDF)

        assertEquals(ProductTag.SepaExtractions, GiniCapture.getInstance().productTag)
        ExtractionRowExpectations.assertRows(
            rows = extractionScreen.readAllExtractionRows(),
            expectedKeys = SEPA_SUMMARY_KEYS,
            requireFilled = true,
            requireEditable = false,
            context = "PP-2449 explicit SEPA tag, $SEPA_INVOICE_PDF"
        )
    }

    /**
     * Xray PP-2450 — with the CX switch on, a cross-border invoice PDF shows the CX rows, all
     * editable.
     *
     * Asserted: the SDK ran with [ProductTag.CxExtractions], and each key of [CX_KEYS] has a row
     * that is filled and editable (`EditText.isEnabled`). All failing keys are reported together.
     *
     * In CX mode `ExtractionsActivity` shows only the first option of the `crossBorderPayment`
     * compound extraction, drops blank values, and enables every row it shows — so "present"
     * already implies "filled and editable" there; the test checks all three anyway, which keeps
     * it meaningful if that code changes. The keys are the case's "e.g." list; which of them the
     * backend returns for `cx_invoice.pdf` is decided by the backend, and a missing one is named in
     * the failure message.
     *
     * Not asserted: that a value can actually be typed into the rows, or the transfer summary.
     */
    @Test
    fun test8_cxProductTagShowsEditableCxRowsForCrossBorderInvoice() {
        prepareRealBackendImport()

        mainScreen.clickSettingButton()
        configurationScreen.clickProductTagCxSwitch()  // SEPA → CX
        configurationScreen.assertProductTagSwitchIsChecked()
        pressBack()

        importPdfToExtractionScreen(CX_INVOICE_PDF)

        assertEquals(ProductTag.CxExtractions, GiniCapture.getInstance().productTag)
        ExtractionRowExpectations.assertRows(
            rows = extractionScreen.readAllExtractionRows(),
            expectedKeys = CX_KEYS,
            requireFilled = true,
            requireEditable = true,
            context = "PP-2450 CX tag, $CX_INVOICE_PDF"
        )
    }

    /**
     * Xray PP-2471 — SEPA set explicitly (CX on, then off) with QR scanning on: the camera's
     * info label reads "Scan invoice or QR code".
     *
     * Asserted: the CX switch ends unchecked; the settings show "QR code scanning" checked and
     * "QR code scanning only" unchecked (read, not tapped — both are the example app's defaults);
     * the running SDK has SEPA, QR scanning on and QR-only off; and the `gc_camera_title` view
     * shows `gc_camera_info_label_invoice_and_qr` (compared by resource, so it holds in any
     * device language).
     *
     * Network-free: it stops at the camera.
     *
     * Phone-only: `gc_camera_title` exists in the phone camera layouts only (`layout`,
     * `layout-land`); on a tablet the label sits in the top bar instead. If the device cannot load
     * the QR detector, `CameraFragmentImpl.onQRCodeReaderFail` switches the label to "invoice only"
     * and this test may fail, depending on whether that detector error arrives before the label
     * is asserted.
     */
    @Test
    fun test9_explicitSepaWithQrScanningShowsInvoiceAndQrCameraLabel() {
        mainScreen.clickSettingButton()
        configurationScreen.clickProductTagCxSwitch()  // SEPA → CX
        configurationScreen.clickProductTagCxSwitch()  // CX → SEPA (explicit)
        configurationScreen.assertProductTagSwitchIsUnchecked()
        configurationScreen.assertQrCodeScanningSwitchIsChecked()
        configurationScreen.assertOnlyQrCodeScanningSwitchIsUnchecked()
        pressBack()

        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()

        assertTrue("Expected the camera screen.", captureScreen.checkScanTextDisplayed())
        val giniCapture = GiniCapture.getInstance()
        assertEquals(ProductTag.SepaExtractions, giniCapture.productTag)
        assertTrue("Expected QR code scanning to be enabled.", giniCapture.isQRCodeScanningEnabled)
        assertFalse("Expected QR-only scanning to be off.", giniCapture.isOnlyQRCodeScanning)
        captureScreen.assertCameraTitle()
    }

    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Setup for the real-backend import tests only — test1–5 never call it, so they stay
     * network-free and unchanged.
     *
     * Skips the test where `test.properties` says `ignoreLocalTests=true` (same rule as
     * `SmokeJourneyTestBase`), grants storage access for the file picker, switches Return
     * Assistant and Skonto off so a SEPA invoice lands on the plain extraction screen, and
     * switches Transaction Docs off so the "add an attachment" dialog does not cover the rows.
     * Must run before the settings screen is opened: the settings screen returns the
     * configuration it was started with, so flags set afterwards could be overwritten.
     */
    private fun prepareRealBackendImport() {
        val ignoreTests = testProperties["ignoreLocalTests"] as? String
        assumeTrue(ignoreTests != "true")
        grantStoragePermission()
        ReturnAssistantSkontoConfigurator.applyFeatureConfiguration(
            activityRule.scenario,
            returnAssistantEnabled = false,
            skontoEnabled = false
        )
        TransactionDocsConfigurator.applyTransactionDocsConfiguration(
            activityRule.scenario,
            transactionDocsEnabled = false
        )
    }

    /**
     * Imports [fileName] through the SDK's Files picker and waits for the extraction screen.
     * Same steps as `SmokeJourneyTestBase.importPdfAndAwaitAnalysis`, including the wrapped copy
     * into Downloads (BrowserStack may already hold a shell-owned file of that name).
     */
    private fun importPdfToExtractionScreen(fileName: String) {
        runCatching { pdfUploader.copyPdfToDownloads(getApplicationContext(), fileName) }
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickFiles()
        pdfUploader.uploadPdfFromFiles(fileName)
        assertTrue(
            "Expected the extraction screen after analysing $fileName.",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
    }

    private fun grantStoragePermission() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        device.executeShellCommand(
            "pm grant ${AppResources.packageName} android.permission.READ_EXTERNAL_STORAGE"
        )
        device.executeShellCommand(
            "pm grant ${AppResources.packageName} android.permission.WRITE_EXTERNAL_STORAGE"
        )
    }

    /**
     * Sets the productTag on MainActivity's ConfigurationViewModel directly.
     * Used for values that have no toggle in the Configuration screen UI
     * (AutoDetectExtractions, OtherProductTag).
     * ViewModelProvider returns the same scoped instance that MainActivity uses internally.
     */
    private fun setProductTag(productTag: ProductTag) {
        activityRule.scenario.onActivity { activity ->
            val vm = ViewModelProvider(activity)[ConfigurationViewModel::class.java]
            vm.setConfiguration(vm.configurationFlow.value.copy(productTag = productTag))
        }
    }

    private companion object {
        const val SEPA_INVOICE_PDF = "sepa_invoice.pdf"

        /** Cross-border invoice, copied unchanged from gini-mobile-ios (see the PP-4163 spec). */
        const val CX_INVOICE_PDF = "cx_invoice.pdf"

        /** The SEPA rows named in PP-2448 / PP-2449 ("e.g." list). */
        val SEPA_SUMMARY_KEYS = listOf(
            "iban",
            "bic",
            "amountToPay",
            "paymentRecipient",
            "paymentPurpose",
            "instantPayment",
            "paymentDueDate",
            "paymentState"
        )

        /** The CX rows named in PP-2450 ("e.g." list). */
        val CX_KEYS = listOf(
            "creditorName",
            "creditorAccountNumber",
            "instructedAmount",
            "currency",
            "creditorCountry"
        )
    }
}

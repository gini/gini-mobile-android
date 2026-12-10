package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import android.os.Build
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.IdlingRegistry
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.rule.GrantPermissionRule
import kotlinx.coroutines.runBlocking
import net.gini.android.bank.sdk.GiniBank
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.ImageUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.LightPortraitModeRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.PdfUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.QrResultAssertions
import net.gini.android.bank.sdk.exampleapp.ui.resources.QrUploadFixtures
import net.gini.android.bank.sdk.exampleapp.ui.resources.RetryRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.ReturnAssistantSkontoConfigurator
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import net.gini.android.bank.sdk.exampleapp.ui.screens.AnalysisScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ReviewScreen
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Xray "QR Code" cases in which a QR code reaches the SDK through the in-app upload (PP-3509):
 * camera screen → Files → the system file picker for a PDF, or Photos → the system photo picker
 * for a picture. The "Open with" variants of the same files are in [QrOpenWithTests].
 *
 * The QR codes are test data rendered by `gen_qr_fixtures.py` (see [QrUploadFixtures]). An
 * imported file is never read by the SDK's own QR parser — that only runs on the camera — so the
 * Gini API extracts the payment data, and these tests run against the real backend.
 *
 * Where Android differs from the Xray steps (the full list is the "Android vs Xray" table of
 * `specs/PP-3509-feature.md`):
 * - PDF tests: a PDF skips the Review screen and goes straight to analysis, so the "Review screen
 *   with Process" step of the PDF cases does not exist on Android.
 * - Extraction tests: the Xray field "Reference" is the QR code's remittance text, which the Gini
 *   API returns as `paymentPurpose` ([QrResultAssertions.assertExtractions]).
 * - All tests: the "Add an attachment to this transaction?" dialog is not asserted: it is switched
 *   off with `setAlwaysAttachSetting(true)` (decision of 2026-12-10), like in [ImportPdfImageTests].
 * - The invalid QR code opens the extraction screen, not No Results (test02, test04).
 *
 * Return Assistant and Skonto are switched off, as in
 * [ImportPdfImageTests.test5_uploadMultiplePagesValidInvoiceShowsExtractions], so a result can
 * only land on the extraction screen or the No Results screen.
 */
class QrUploadTests {

    @get:Rule(order = Int.MIN_VALUE)
    val retryRule = RetryRule()

    @get:Rule(order = Int.MIN_VALUE + 1)
    val lightPortraitMode = LightPortraitModeRule()

    @get:Rule
    val activityRule = activityScenarioRule<MainActivity>()

    @get:Rule
    val grantPermissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private val mainScreen = MainScreen()
    private val onboardingScreen = OnboardingScreen()
    private val captureScreen = CaptureScreen()
    private val imageUploader = ImageUploader()
    private val pdfUploader = PdfUploader()
    private val reviewScreen = ReviewScreen()
    private val analysisScreen = AnalysisScreen()
    private lateinit var idlingResource: SimpleIdlingResource

    @Before
    fun setup() {
        idlingResource = SimpleIdlingResource(IDLE_MS)
        IdlingRegistry.getInstance().register(idlingResource)
    }

    @After
    fun tearDown() {
        IdlingRegistry.getInstance().unregister(idlingResource)
    }

    /** PP-2675 — a valid payment QR code as PDF opens the extraction screen with its IBAN, recipient, amount and purpose (Xray: "Reference"). */
    @Test
    fun test01_uploadValidQrPdf_showsExtractions() {
        uploadPdf(QrUploadFixtures.VALID_EUR_PDF)
        QrResultAssertions.assertExtractions(QrUploadFixtures.VALID_EUR, "PP-2675 valid QR PDF")
    }

    /**
     * PP-2677 — a malformed payment QR code as PDF.
     *
     * Android differs from Xray: the case expects the No Results screen, but the Gini API only
     * drops the invalid IBAN and the empty recipient and still returns amount and purpose, so the
     * extraction screen opens with IBAN and recipient empty ([QrUploadFixtures.INVALID]). The test
     * asserts what the app does.
     */
    @Test
    fun test02_uploadInvalidQrPdf_showsExtractionsWithoutIbanAndRecipient() {
        uploadPdf(QrUploadFixtures.INVALID_PDF)
        QrResultAssertions.assertExtractions(QrUploadFixtures.INVALID, "PP-2677 invalid QR PDF")
    }

    /**
     * PP-2678 — a valid payment QR code as a photo: Review screen, Process, then the extraction
     * screen with its IBAN, recipient, amount and purpose (Xray: "Reference").
     */
    @Test
    fun test03_uploadValidQrPhoto_showsExtractions() {
        uploadPhotoAndProcess(QrUploadFixtures.VALID_EUR_PNG)
        QrResultAssertions.assertExtractions(QrUploadFixtures.VALID_EUR, "PP-2678 valid QR photo")
    }

    /**
     * PP-2679 — a malformed payment QR code as a photo: Review, Process, then the extraction
     * screen with IBAN and recipient empty. Same difference from Xray as
     * [test02_uploadInvalidQrPdf_showsExtractionsWithoutIbanAndRecipient].
     */
    @Test
    fun test04_uploadInvalidQrPhoto_showsExtractionsWithoutIbanAndRecipient() {
        uploadPhotoAndProcess(QrUploadFixtures.INVALID_PNG)
        QrResultAssertions.assertExtractions(QrUploadFixtures.INVALID, "PP-2679 invalid QR photo")
    }

    /**
     * PP-3204 — a valid QR code in a currency other than EUR (CHF) as PDF: the extraction screen
     * shows IBAN, recipient and purpose (Xray: "Reference"), and `amountToPay` stays empty (backend rule PP-2732).
     */
    @Test
    fun test05_uploadNotEurQrPdf_showsExtractionsWithoutAmount() {
        uploadPdf(QrUploadFixtures.NOT_EUR_PDF)
        QrResultAssertions.assertExtractions(QrUploadFixtures.NOT_EUR, "PP-3204 non-EUR QR PDF")
    }

    /** PP-3205 — the photo variant of [test05_uploadNotEurQrPdf_showsExtractionsWithoutAmount]. */
    @Test
    fun test06_uploadNotEurQrPhoto_showsExtractionsWithoutAmount() {
        uploadPhotoAndProcess(QrUploadFixtures.NOT_EUR_PNG)
        QrResultAssertions.assertExtractions(QrUploadFixtures.NOT_EUR, "PP-3205 non-EUR QR photo")
    }

    /** PP-3214 — a QR code without payment data as PDF: Analysis screen, then the No Results screen. */
    @Test
    fun test07_uploadNoPaymentDataQrPdf_showsNoResults() {
        uploadPdf(QrUploadFixtures.NO_PAYMENT_DATA_PDF)
        assertAnalysisScreen("PP-3214")
        QrResultAssertions.assertImportNoResults("PP-3214 QR without payment data, PDF")
    }

    /**
     * PP-3215 — a QR code without payment data as PNG: Review, Process, then the No Results
     * screen. The Analysis screen the case names is not asserted: the picture was uploaded while
     * the Review screen was open, so analysis lasts well under a second (0.6 s on BrowserStack)
     * and cannot be caught reliably.
     */
    @Test
    fun test08_uploadNoPaymentDataQrPng_showsNoResults() {
        uploadPhotoAndProcess(QrUploadFixtures.NO_PAYMENT_DATA_PNG)
        QrResultAssertions.assertImportNoResults("PP-3215 QR without payment data, PNG")
    }

    /** PP-3274 — a valid EPS QR code as PDF: Analysis screen, then the No Results screen. */
    @Test
    fun test09_uploadEpsQrPdf_showsNoResults() {
        uploadPdf(QrUploadFixtures.EPS_PDF)
        assertAnalysisScreen("PP-3274")
        QrResultAssertions.assertImportNoResults("PP-3274 EPS QR PDF")
    }

    /**
     * PP-3275 — a valid EPS QR code as a picture: Review, Process, then the No Results screen.
     * The Analysis screen is not asserted, for the reason given in
     * [test08_uploadNoPaymentDataQrPng_showsNoResults].
     */
    @Test
    fun test10_uploadEpsQrPhoto_showsNoResults() {
        uploadPhotoAndProcess(QrUploadFixtures.EPS_PNG)
        QrResultAssertions.assertImportNoResults("PP-3275 EPS QR picture")
    }

    /** Opens the capture flow with Return Assistant and Skonto off, and the attach dialog suppressed. */
    private fun openCaptureFlow() {
        ReturnAssistantSkontoConfigurator.applyFeatureConfiguration(
            activityRule.scenario,
            returnAssistantEnabled = false,
            skontoEnabled = false
        )
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        // giniTransactionDocs exists only once the Photo payment flow set the capture
        // configuration; see ImportPdfImageTests.attachTransactionDocsWithoutAsking.
        runBlocking { GiniBank.giniTransactionDocs.transactionDocsSettings.setAlwaysAttachSetting(true) }
        captureScreen.clickFilesButton()
    }

    /** Files → the system file picker → [asset], which the test copied into Downloads first. */
    private fun uploadPdf(asset: String) {
        // MediaStore.Downloads needs Android 10; the BrowserStack devices run Android 16.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pdfUploader.copyPdfToDownloads(getApplicationContext(), asset)
        }
        openCaptureFlow()
        captureScreen.clickFilesInEnglishOrGerman()
        pdfUploader.uploadPdfFromFiles(asset)
    }

    /**
     * Photos → the system photo picker → [asset] → Review screen → Process.
     *
     * The fixture is put into the gallery as `image/png`, after the app's own pictures of other
     * types and its earlier `qr_*` pictures were removed, so it is the newest own photo — the one [ImageUploader.uploadImageFromPhotos]
     * taps. If the picker is still open when anything fails, it is closed again, as in
     * [ImportPdfImageTests.test6_uploadGifPhoto].
     */
    private fun uploadPhotoAndProcess(asset: String) {
        imageUploader.deleteOwnImagesExceptMimeType(getApplicationContext(), QrUploadFixtures.PNG_MIME_TYPE)
        // Earlier tests' qr_* PNGs survive the line above. Remove them, so a No Results test
        // cannot pass on a stale QR picture.
        imageUploader.deleteOwnImagesNameContaining(getApplicationContext(), QrUploadFixtures.ASSET_PREFIX)
        imageUploader.copyImageToGalleryWithMimeType(getApplicationContext(), asset, QrUploadFixtures.PNG_MIME_TYPE)
        openCaptureFlow()
        captureScreen.clickPhotos()

        var reachedReview = false
        try {
            imageUploader.uploadImageFromPhotos()
            imageUploader.clickAddButton()
            idlingResource.waitForIdle()
            reviewScreen.assertReviewTitleIsDisplayed()
            reachedReview = true
        } finally {
            if (!reachedReview) imageUploader.dismissPicker()
        }
        assertTrue(
            "Expected the Process button to become enabled once the picture finished uploading.",
            reviewScreen.waitForProcessButtonEnabled()
        )
        reviewScreen.clickProcessButton()
    }

    private fun assertAnalysisScreen(xrayKey: String) {
        assertTrue("$xrayKey: the Analysis screen did not appear.", analysisScreen.waitForAnalysisScreen())
    }

    private companion object {
        const val IDLE_MS = 2_000L
    }
}

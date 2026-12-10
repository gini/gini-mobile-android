package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.IdlingRegistry
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.rule.GrantPermissionRule
import kotlinx.coroutines.runBlocking
import net.gini.android.bank.sdk.GiniBank
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.ImageUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.PdfUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.RetryRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.ReturnAssistantSkontoConfigurator
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ExtractionScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ReviewScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Test class for Import PDF and Photos.
 *
 * No automation for step 4 and 5, since it is not part of our SDK
 *
 * Also covers a multi-page photo upload through to extraction
 * ([test5_uploadMultiplePagesValidInvoiceShowsExtractions], PP-2956) and the GIF photo format
 * ([test6_uploadGifPhoto], PP-2967).
 */
class ImportPdfImageTests {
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
    private val pdfUploader = PdfUploader()
    private val reviewScreen = ReviewScreen()
    private val extractionScreen = ExtractionScreen()
    private lateinit var idlingResource: SimpleIdlingResource


    @Before
    fun setup() {
        idlingResource = SimpleIdlingResource(2000)
        IdlingRegistry.getInstance().register(idlingResource)
    }

    /**
     * Makes the SDK attach the document without asking.
     *
     * With always-attach off, `CaptureFlowFragment.tryShowAttachDocToTransactionDialog` puts an
     * "Add an attachment to this transaction?" dialog over the extraction screen, so the
     * transfer-summary button never becomes visible.
     *
     * Two constraints decide where this can be called from:
     *  - `GiniBank.giniTransactionDocs` only exists after `setCaptureConfiguration()`, which the
     *    example app calls when the Photo payment flow starts — so this cannot run in `@Before`.
     *  - the value is persisted in a DataStore, so setting it once here holds for the rest of the
     *    flow even though `setCaptureConfiguration()` recreates the transaction-docs instance.
     *
     * Setting the value beats toggling the switch in the settings screen: a toggle flips whatever
     * the current state happens to be, which differs between a local device (the setting persists
     * between runs) and BrowserStack (`clearPackageData` resets it), and it avoids the
     * settings-screen `pressBack()` that makes ProductTagConfigurationTests throw
     * NoActivityResumedException.
     */
    private fun attachTransactionDocsWithoutAsking() {
        runBlocking {
            GiniBank.giniTransactionDocs.transactionDocsSettings.setAlwaysAttachSetting(true)
        }
    }

    @Test
    fun test1_uploadPhoto() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickPhotos()
        imageUploader.uploadImageFromPhotos()
        imageUploader.clickAddButton()
        idlingResource.waitForIdle()
        reviewScreen.assertReviewTitleIsDisplayed()
    }

    @Test
    fun test2_cancelUploadedPhoto() {
        test1_uploadPhoto()
        reviewScreen.clickCancelButton()
        mainScreen.assertDescriptionTitle()
    }

    /**
     * Imports a PDF that BrowserStack injected into the device's Downloads folder
     * (uploaded as `SamplePDF` by `bs_build_and_upload.sh`), and asserts the SDK
     * actually analysed it.
     *
     * Unlike an image, a PDF skips the review step and goes straight to analysis, so the
     * extraction screen — not the review screen — is what proves the import worked.
     */
    @Test
    fun test3_uploadPdf() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        attachTransactionDocsWithoutAsking()
        captureScreen.clickFilesButton()
        captureScreen.clickFiles()
        pdfUploader.uploadPdfFromFiles("sample.pdf")
        idlingResource.waitForIdle()
        assertEquals(true, extractionScreen.checkTransferSummaryButtonIsClickable())
    }

    /**
     * Imports a real `.heic` photo through the gallery — the flow PP-3499 is about.
     *
     * Before that ticket the SDK refused HEIC outright and the user got the
     * "file type not supported" dialog instead of ever reaching review. Reaching the
     * review screen is therefore what proves the import worked, the same way it does for
     * a JPEG in [test1_uploadPhoto].
     *
     * The photo goes in through the **Photos** entry, not Files: the SDK opens the Files
     * entry with `type = application/pdf` (`FileChooserFragment.createGetPdfDocumentIntent`),
     * so a HEIC is not even listed there.
     *
     * The asset is inserted into MediaStore with its true `image/heic` type — storing it as
     * anything else would make this pass without exercising HEIC at all.
     *
     * Also PP-2967 (photo upload formats) — the HEIC format.
     */
    @Test
    fun test4_uploadHeicPhoto() {
        imageUploader.copyImageToDownloads(getApplicationContext(), "invoice.heic")
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickPhotos()
        imageUploader.uploadImageFromPhotos()
        imageUploader.clickAddButton()
        idlingResource.waitForIdle()
        reviewScreen.assertReviewTitleIsDisplayed()
    }

    /**
     * PP-2956 — a multi-page valid invoice uploaded through the in-app upload option is analysed
     * and the user lands on the extraction screen with the payment fields filled. The "open with"
     * entry path of the same case is `OpenWithTest#opening_images_with_*_launches_Bank_SDK`.
     *
     * Two copies of `sepa_invoice.png` are put into the gallery and both are picked in the SDK's
     * multi-select photo picker (`PickMultipleVisualMedia`). The Review screen must hold both
     * pages before Process is tapped — otherwise the picker silently took one photo and the test
     * would be a single-page upload with a multi-page name.
     *
     * Return Assistant and Skonto are switched off, as in `SmokeJourneyTests`: with them on, the
     * SEPA invoice can route to the digital-invoice or Skonto screen instead of the extraction
     * screen. The IBAN is asserted as non-empty rather than against a literal — it comes from the
     * live backend.
     */
    @Test
    fun test5_uploadMultiplePagesValidInvoiceShowsExtractions() {
        imageUploader.copyImagesToGallery(getApplicationContext(), SEPA_INVOICE_IMAGE, PAGE_COUNT)
        ReturnAssistantSkontoConfigurator.applyFeatureConfiguration(
            activityRule.scenario,
            returnAssistantEnabled = false,
            skontoEnabled = false
        )
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        attachTransactionDocsWithoutAsking()
        captureScreen.clickFilesButton()
        captureScreen.clickPhotos()

        // The picker is a separate activity: if anything between opening it and reaching the
        // Review screen fails, it must be closed again, or the next test inherits a foreground
        // that is not the app (see ImageUploader.dismissPicker).
        var reachedReview = false
        try {
            val selection = imageUploader.selectPhotosFromPicker(PAGE_COUNT)
            assertEquals(
                "Expected the photo picker to hold both invoice pages before confirming.",
                PAGE_COUNT,
                selection.accepted
            )
            imageUploader.clickAddButton()
            idlingResource.waitForIdle()
            reviewScreen.assertReviewTitleIsDisplayed()
            reachedReview = true
        } finally {
            if (!reachedReview) imageUploader.dismissPicker()
        }

        assertEquals(
            "Expected the Review screen to show both imported pages.",
            PAGE_COUNT,
            reviewScreen.pageCount()
        )

        assertTrue(
            "Expected the Process button to become enabled once both pages finished uploading.",
            reviewScreen.waitForProcessButtonEnabled()
        )
        reviewScreen.clickProcessButton()
        idlingResource.waitForIdle()

        assertTrue(
            "Expected the extraction screen after analysing the two-page SEPA invoice.",
            extractionScreen.assertExtractionScreenIsDisplayed()
        )
        assertTrue(
            "Expected the IBAN extraction to be filled for a valid two-page SEPA invoice.",
            extractionScreen.isExtractionFieldFilled(IBAN_FIELD)
        )
    }

    /**
     * PP-2967 — photo upload formats: GIF. Same bar as [test4_uploadHeicPhoto] — the Review
     * screen is reached through Files → Photos.
     *
     * GIF is a supported import type (`FileImportValidator`, `MimeType.IMAGE_GIF`). The asset is
     * inserted into MediaStore as `image/gif` through
     * [ImageUploader.copyImageToGalleryWithMimeType]: [ImageUploader.copyImageToDownloads] would
     * record a `.gif` as `image/png`, and the test would then pass without importing a GIF.
     * For the same reason the other pictures this app put into the gallery (HEIC, PNG, JPEG of
     * earlier tests) are removed first, so the GIF is the only own photo the picker can offer.
     */
    @Test
    fun test6_uploadGifPhoto() {
        imageUploader.deleteOwnImagesExceptMimeType(getApplicationContext(), GIF_MIME_TYPE)
        imageUploader.copyImageToGalleryWithMimeType(
            getApplicationContext(),
            GIF_INVOICE_IMAGE,
            GIF_MIME_TYPE
        )
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickPhotos()

        // Close the picker again if the import fails before the Review screen (see test5).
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
    }

    private companion object {
        const val SEPA_INVOICE_IMAGE = "sepa_invoice.png"

        /** Pages of the multi-page upload in [test5_uploadMultiplePagesValidInvoiceShowsExtractions]. */
        const val PAGE_COUNT = 2

        /** `sepa_invoice.png` converted to GIF; test APK asset only. */
        const val GIF_INVOICE_IMAGE = "sepa_invoice.gif"
        const val GIF_MIME_TYPE = "image/gif"

        /** The example app's extraction row for the payee's IBAN. */
        const val IBAN_FIELD = "iban"
    }
}
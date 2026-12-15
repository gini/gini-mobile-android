package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import android.os.Build
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.IdlingRegistry
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.ImageUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.PdfUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.RetryRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.NoResultScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ReviewScreen
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Test class for No Result screen, reached by importing a document (the Xray import cases)
 * against the real Gini API. The camera-sourced cases of the same Xray folder are in
 * [NoResultsMockBackendTests].
 */
class NoResultsTests {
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
    private val noResultScreen = NoResultScreen()
    private lateinit var idlingResource: SimpleIdlingResource

    @Before
    fun setup() {
        idlingResource = SimpleIdlingResource(5000)
        IdlingRegistry.getInstance().register(idlingResource)
    }

    /**
     * TC-020 (smoke) and the upload half of the matching No Results case. The camera half is
     * [ErrorAndNoResultScreenMockBackendTests.test9_cameraPhotoNoResults_showsNoResultScreen].
     *
     * Single-page invalid invoice uploaded as a picture. On Android the expected result
     * is the No Results screen, not the "Error" dialog the case names: the SDK analyses a readable
     * non-invoice and finds nothing to extract (decided 2026-12-09). An error dialog only appears
     * for a technically broken file (password-protected, too large, too many pages), which is not
     * what this case is about.
     */
    @Test
    fun test1_uploadInvalidImageAndClickEnterManuallyButton_NavigatesToMainScreen() {
        imageUploader.copyImageToDownloads(getApplicationContext(), "image-no-result.png")
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickPhotos()
        imageUploader.uploadImageFromPhotos()
        imageUploader.clickAddButton()
        idlingResource.waitForIdle()
        reviewScreen.clickProcessButton()
        // Wait for the no-result screen to load (depends on the network response) before asserting.
        noResultScreen.waitForNoResultScreen(net.gini.android.capture.R.string.gc_title_no_results)
        val isNoResultTitleVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_title_no_results)
        assertEquals(true, isNoResultTitleVisible)

        val isNoResultHeaderVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_noresults_header)
        assertEquals(true, isNoResultHeaderVisible)

        val isUsefulTipsVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_useful_tips)
        assertEquals(true, isUsefulTipsVisible)

        val isGoodLightingTitleVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_photo_tip_good_lighting_title)
        assertEquals(true, isGoodLightingTitleVisible)

        val isFlattenTitleVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_photo_tip_flatten_the_page_title)
        assertEquals(true, isFlattenTitleVisible)

        val isParallelTitleVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_photo_tip_parallel_title)
        assertEquals(true, isParallelTitleVisible)

        val isPositionInTheFrameTitleVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_photo_tip_align_title)
        assertEquals(true, isPositionInTheFrameTitleVisible)

        val isMultiPagesTitleVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_photo_tip_multiple_pages_title)
        assertEquals(true, isMultiPagesTitleVisible)

        idlingResource.waitForIdle()
        val isEnterManuallyButtonVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_noresults_enter_manually)
        assertEquals(true, isEnterManuallyButtonVisible)

        // Retake images exists only for camera-sourced documents (NoResultsFragmentImpl.shouldAllowRetakeImages);
        // an import must not show it. The camera variants live in NoResultsMockBackendTests.
        val isRetakeImagesButtonVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_noresults_retake_images)
        assertEquals(false, isRetakeImagesButtonVisible)

        noResultScreen.clickEnterManuallyButton()

        val isDescriptionTitleVisible = mainScreen.assertDescriptionTitle()
        assertEquals(true, isDescriptionTitleVisible)
    }


    /**
     * TC-021 (smoke) and the non-invoice file case. That case expects an error dialog for a
     * non-invoice file, but on Android a valid non-invoice PDF opens the No Results screen.
     */
    @Test
    fun test2_uploadInvalidPdfAndClickEnterManuallyButton_NavigatesToMainScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            pdfUploader.copyPdfToDownloads(context, "test-pdf-no-results.pdf")
        }
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        captureScreen.clickFilesButton()
        captureScreen.clickFiles()
        pdfUploader.uploadPdfFromFiles("test-pdf-no-results.pdf")
        idlingResource.waitForIdle()
        // Wait for the no-result screen to load (depends on the network response) before asserting.
        noResultScreen.waitForNoResultScreen(net.gini.android.capture.R.string.gc_title_no_results)
        val isNoResultTitleVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_title_no_results)
        assertEquals(true, isNoResultTitleVisible)

        val isNoResultHeaderVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_noresults_header)
        assertEquals(true, isNoResultHeaderVisible)

        val isSupportedFormatVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_supported_format_section_header)
        assertEquals(true, isSupportedFormatVisible)

        val isComputerGeneratedInvoiceTextVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_supported_format_printed_invoices)
        assertEquals(true, isComputerGeneratedInvoiceTextVisible)

        val isOneSidedPhotoTextVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_supported_format_single_page_as_jpeg_png_gif)
        assertEquals(true, isOneSidedPhotoTextVisible)

        val isPdfDocumentTextVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_supported_format_pdf)
        assertEquals(true, isPdfDocumentTextVisible)

        val isQRCodeTextVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_supported_format_qr_code)
        assertEquals(true, isQRCodeTextVisible)

        val isMonitorScreenPhotosTextVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_unsupported_format_photos_of_screens)
        assertEquals(true, isMonitorScreenPhotosTextVisible)

        val isNotSupportedFormatVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_unsupported_format_section_header)
        assertEquals(true, isNotSupportedFormatVisible)

        val isHandwritingTextVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_unsupported_format_handwriting)
        assertEquals(true, isHandwritingTextVisible)

        idlingResource.waitForIdle()
        val isEnterManuallyButtonVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_noresults_enter_manually)
        assertEquals(true, isEnterManuallyButtonVisible)

        // Retake images exists only for camera-sourced documents (NoResultsFragmentImpl.shouldAllowRetakeImages);
        // an import must not show it. The camera variants live in NoResultsMockBackendTests.
        val isRetakeImagesButtonVisible = noResultScreen.checkElementWithTextIsDisplayed(net.gini.android.capture.R.string.gc_noresults_retake_images)
        assertEquals(false, isRetakeImagesButtonVisible)

        noResultScreen.clickEnterManuallyButton()

        val isDescriptionTitleVisible = mainScreen.assertDescriptionTitle()
        assertEquals(true, isDescriptionTitleVisible)
    }
}

package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import android.content.Context
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.IdlingRegistry
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.test.uiautomator.UiDevice
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.ImageUploader
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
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
 * Test class for Review screen.
 *
 * PP-4163 added assertions for the Xray Review cases: zoom preview and zoom level (PP-2881,
 * test2), return to the app on cancel (PP-2883, test4) and a second page added from the camera
 * screen (PP-2885, test6).
 */
class ReviewScreenTests {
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

    private fun cancelTestIfRunOnCi() {
        val ignoreTests = testProperties["ignoreLocalTests"] as? String
        Assume.assumeTrue(ignoreTests != "true")
    }

    @Before
    fun setup() {
        cancelTestIfRunOnCi()
        grantStoragePermission()
        idlingResource = SimpleIdlingResource(2000)
        IdlingRegistry.getInstance().register(idlingResource)
        imageUploader.copyImageToDownloads(getApplicationContext(), "test_image.jpeg")
    }

    /** PP-2967 — photo upload formats: JPEG imported via Files → Photos reaches the Review screen. */
    @Test
    fun test1_reviewUploadedInvoice() {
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
     * PP-2881 — tapping the uploaded page shows it full screen, and a pinch-out there zooms the
     * invoice.
     *
     * The tap opens `ZoomInPreviewFragment`, which is asserted by its own views. The pinch goes
     * to the preview's `TouchImageView`, not to the Review page the preview replaced, and
     * `TouchImageView.getCurrentZoom()` — 1 at rest — must be above 1 afterwards.
     *
     * [test3_clickCloseButtonForZoomedInvoice] continues from the zoomed preview.
     */
    @Test
    fun test2_pinchToZoomInvoice() {
        test1_reviewUploadedInvoice()
        reviewScreen.clickDocumentPage()
        assertTrue(
            "Expected the full-screen zoom preview after tapping the page on the Review screen.",
            reviewScreen.isZoomPreviewShown()
        )
        reviewScreen.pinchOutZoomPreview()
        val zoom = reviewScreen.zoomPreviewCurrentZoom()
        assertTrue(
            "Expected the invoice to be zoomed in after a pinch-out, but the zoom is $zoom.",
            zoom > UNZOOMED
        )
    }

    @Test
    fun test3_clickCloseButtonForZoomedInvoice() {
        test2_pinchToZoomInvoice()
        reviewScreen.clickCancelButton()
        reviewScreen.assertReviewTitleIsDisplayed()
    }

    /** PP-2883 — cancelling the uploaded invoice on the Review screen returns to the app. */
    @Test
    fun test4_cancelUploadedInvoice() {
        test1_reviewUploadedInvoice()
        reviewScreen.clickCancelButton()
        assertTrue(
            "Expected the example app's main screen after cancelling the uploaded invoice.",
            mainScreen.assertDescriptionTitle()
        )
    }

    @Test
    fun test5_deleteUploadedInvoice() {
        test1_reviewUploadedInvoice()
        reviewScreen.clickDeleteButton()
        captureScreen.assertCameraTitle()
    }

    /**
     * PP-2885 — "+" on the Review screen goes back to the camera, and a page added there is
     * appended to the same document: the Review screen then holds two pages.
     *
     * The second page is imported through Files → Photos rather than shot with the camera:
     * BrowserStack cannot inject camera images, so a shot would be of the device rack. In the
     * add-pages camera the Files button is still shown (`CameraFragmentImpl.initViews`) and
     * offers images only (`showFileChooser`, multi-page state).
     */
    @Test
    fun test6_addMorePagesToUploadedInvoice() {
        test1_reviewUploadedInvoice()
        reviewScreen.clickAddMorePagesButton()
        captureScreen.assertCameraTitle()

        imageUploader.copyImageToDownloads(getApplicationContext(), SECOND_PAGE_IMAGE)
        captureScreen.clickFilesButton()
        captureScreen.clickPhotos()

        // The picker is a separate activity: close it again if the import fails before the
        // Review screen, or the next test inherits a foreground that is not the app
        // (see ImageUploader.dismissPicker).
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

        assertEquals(
            "Expected the Review screen to show the uploaded page plus the added one.",
            PAGES_AFTER_ADDING_ONE,
            reviewScreen.pageCount()
        )
    }

    @After
    fun tearDown() {
        IdlingRegistry.getInstance().unregister(idlingResource)
    }

    private companion object {
        /** `TouchImageView.getCurrentZoom()` of an image that is not zoomed. */
        const val UNZOOMED = 1f

        /** Picture added as the second page in [test6_addMorePagesToUploadedInvoice]. */
        const val SECOND_PAGE_IMAGE = "sepa_invoice.png"

        /** The page from [test1_reviewUploadedInvoice] plus the one added in test6. */
        const val PAGES_AFTER_ADDING_ONE = 2
    }
}
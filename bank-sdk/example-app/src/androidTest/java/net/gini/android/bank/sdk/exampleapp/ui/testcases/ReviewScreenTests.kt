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
import org.junit.Assume
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.Properties


/**
 * Test class for Review screen.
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

    @Test
    fun test2_pinchToZoomInvoice() {
        test1_reviewUploadedInvoice()
        reviewScreen.pinchToZoomInvoice()
    }

    @Test
    fun test3_clickCloseButtonForZoomedInvoice() {
        test2_pinchToZoomInvoice()
        reviewScreen.clickCancelButton()
        reviewScreen.assertReviewTitleIsDisplayed()
    }

    @Test
    fun test4_cancelUploadedInvoice() {
        test1_reviewUploadedInvoice()
        reviewScreen.clickCancelButton()
        mainScreen.assertDescriptionTitle()
    }

    @Test
    fun test5_deleteUploadedInvoice() {
        test1_reviewUploadedInvoice()
        reviewScreen.clickDeleteButton()
        captureScreen.assertCameraTitle()
    }

    @Test
    fun test6_addMorePagesToUploadedInvoice() {
        test1_reviewUploadedInvoice()
        reviewScreen.clickAddMorePagesButton()
        captureScreen.assertCameraTitle()
    }

    @After
    fun tearDown() {
        IdlingRegistry.getInstance().unregister(idlingResource)
    }

}
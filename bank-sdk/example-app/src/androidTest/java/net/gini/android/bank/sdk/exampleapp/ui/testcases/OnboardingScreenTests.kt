package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import android.app.Activity
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.IdlingRegistry
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.OnboardingConfigurator
import net.gini.android.bank.sdk.exampleapp.ui.resources.SimpleIdlingResource
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Test class for onboarding screen flow: the pages in order (PP-3410, PP-2980–PP-2983), both entry
 * points with the page's text and image (PP-2664), and "onboarding at first launch" (PP-2987).
 *
 * Every test starts from a fresh install: the Test Orchestrator clears the package data before each
 * test (`clearPackageData`), so the onboarding shows on the first SDK start of every test.
 */
class OnboardingScreenTests {
    @get:Rule
    val activityRule = activityScenarioRule<MainActivity>()

    @get: Rule
    val grantPermissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private val mainScreen = MainScreen()
    private val onboardingScreen = OnboardingScreen()
    private val captureScreen = CaptureScreen()
    private lateinit var idlingResource: SimpleIdlingResource

    @Before
    fun setUp() {
        idlingResource = SimpleIdlingResource(2000)
        IdlingRegistry.getInstance().register(idlingResource)
    }

    /** PP-2980: page 1 "Flat paper"; the title assertion is the agreed bar (decided 2026-12-09). */
    @Test
    fun test1_assertFlatPaperTitle() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.checkOnboardingScreenTitle(net.gini.android.capture.R.string.gc_onboarding_align_corners_title)
    }

    /** PP-2981: page 2 "Good lighting"; the title assertion is the agreed bar (decided 2026-12-09). */
    @Test
    fun test2_clickNextButtonAndAssertGoodLightningTitle() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickNextButton()
        onboardingScreen.checkOnboardingScreenTitle(net.gini.android.capture.R.string.gc_onboarding_lighting_title)
    }

    /** PP-2982: page 3 "Multiple pages"; the title assertion is the agreed bar (decided 2026-12-09). */
    @Test
    fun test3_clickNextButtonAndAssertAddMultiPageTitle() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickNextButton()
        idlingResource.waitForIdle()
        onboardingScreen.clickNextButton()
        onboardingScreen.checkOnboardingScreenTitle(net.gini.android.capture.R.string.gc_onboarding_multipage_title)
    }

    /** PP-2983: page 4 "QR code"; the title assertion is the agreed bar (decided 2026-12-09). */
    @Test
    fun test4_clickNextButtonAndAssertQRCodeTitle() {
        mainScreen.clickPhotoPaymentButton()
        idlingResource.waitForIdle()
        onboardingScreen.clickNextButton()
        idlingResource.waitForIdle()
        onboardingScreen.clickNextButton()
        idlingResource.waitForIdle()
        onboardingScreen.clickNextButton()
        idlingResource.waitForIdle()
        onboardingScreen.checkOnboardingScreenTitle(net.gini.android.capture.R.string.gc_onboarding_qr_code_title)
    }

    @Test
    fun test5_assertNextButton() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.checkNextButtonText()
    }

    @Test
    fun test6_assertSkipButton() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.checkSkipButtonText()
    }

    @Test
    fun test7_assertGetStartedButton() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickNextButton()
        onboardingScreen.clickNextButton()
        onboardingScreen.clickNextButton()
        onboardingScreen.checkGetStartedButton()
    }

    /** PP-2664 (button entry point, first launch): the onboarding opens on page 1. */
    @Test
    fun test8a_assertOnboardingOnFirstLaunch() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.checkOnboardingScreenTitle(net.gini.android.capture.R.string.gc_onboarding_align_corners_title)
        onboardingScreen.checkSkipButtonText()
    }

    @Test
    fun test8_skipsOnboardingAndShowsCameraScreenOnSubsequentLaunches() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        pressBack()
        mainScreen.assertDescriptionTitle()
        mainScreen.clickPhotoPaymentButton()
        captureScreen.assertCameraTitle()
    }

    /**
     * PP-2664 (IBAN field entry point): the camera icon of the "Enter your IBAN" field opens the
     * onboarding, and page 1 shows its title, body text and illustration.
     */
    @Test
    fun test9_ibanFieldCameraIcon_showsOnboardingWithTextAndImage() {
        mainScreen.clickIbanFieldCameraIcon()
        onboardingScreen.waitForPage(net.gini.android.capture.R.string.gc_onboarding_align_corners_title)
        onboardingScreen.checkPageMessage(net.gini.android.capture.R.string.gc_onboarding_align_corners_message)
        onboardingScreen.checkPageIllustrationDisplayed(
            net.gini.android.capture.R.string.gc_onboarding_align_corners_title
        )
    }

    /**
     * PP-2987, plus the relaunch half of PP-2664: with "onboarding at first launch" on and "at every
     * launch" off, the onboarding shows on the first SDK start and not after a relaunch.
     *
     * The process is not killed: Espresso runs inside the app's process, and the Orchestrator's
     * `clearPackageData` would wipe the stored flag between tests anyway. The closest equivalent is
     * used instead: every activity of the app is closed, a new MainActivity is launched and a new
     * SDK session is started (GiniBank is configured again). In-memory singletons survive this,
     * unlike a kill, but the onboarding decision reads only the SDK configuration, which is
     * rebuilt, and the SharedPreferences event (`OncePerInstallEvent.SHOW_ONBOARDING`). That
     * event is the part a process kill keeps.
     */
    @Test
    fun test10_firstRunSwitchOn_showsOnboardingOnlyOnFirstLaunch() {
        OnboardingConfigurator.applyOnboardingConfiguration(
            activityRule.scenario,
            atFirstRun = true,
            atEveryLaunch = false
        )
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.waitForPage(net.gini.android.capture.R.string.gc_onboarding_align_corners_title)
        onboardingScreen.clickSkipButton()
        assertTrue("Camera screen not shown after Skip", captureScreen.checkScanTextDisplayed())

        // Back on the camera cancels the capture flow and finishes the SDK's activity; closing the
        // scenario then destroys MainActivity, so no activity of the app is left.
        pressBack()
        assertTrue("Main screen not shown after leaving the camera", mainScreen.assertDescriptionTitle())
        activityRule.scenario.close()
        assertNoAppActivityResumed()

        val relaunchedScenario = ActivityScenario.launch(MainActivity::class.java)
        try {
            OnboardingConfigurator.applyOnboardingConfiguration(
                relaunchedScenario,
                atFirstRun = true,
                atEveryLaunch = false
            )
            mainScreen.clickPhotoPaymentButton()
            assertTrue(
                "Camera screen not shown on the second launch",
                captureScreen.checkScanTextDisplayed()
            )
            assertFalse(
                "Onboarding shown again on the second launch, although only 'at first launch' is on",
                onboardingScreen.isOnboardingShown(ONBOARDING_ABSENT_TIMEOUT_MS)
            )
        } finally {
            relaunchedScenario.close()
        }
    }

    /**
     * Fails if an activity of the app is still in the foreground. The SDK's finished activity may
     * get `onDestroy` a little later (the system delivers it when idle), so "destroyed" is only
     * guaranteed for MainActivity, by `ActivityScenario.close()`.
     */
    private fun assertNoAppActivityResumed() {
        var resumed: Collection<Activity> = emptyList()
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            resumed = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
        }
        assertTrue("Activities still resumed after closing the app: $resumed", resumed.isEmpty())
    }

    @After
    fun tearDown() {
        IdlingRegistry.getInstance().unregister(idlingResource)
    }

    private companion object {
        /**
         * How long the second launch waits for an onboarding that must not appear. The onboarding
         * is opened from `GiniCaptureFragment.onViewCreated`, right with the camera, so this only
         * covers a late navigation.
         */
        const val ONBOARDING_ABSENT_TIMEOUT_MS = 3_000L
    }
}
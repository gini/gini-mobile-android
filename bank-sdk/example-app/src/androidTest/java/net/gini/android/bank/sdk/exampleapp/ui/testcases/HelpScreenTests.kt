package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import androidx.annotation.StringRes
import androidx.test.espresso.Espresso.pressBackUnconditionally
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.rule.GrantPermissionRule
import com.google.common.truth.Truth.assertWithMessage
import java.util.Locale
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocaleRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.HelpTexts
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.ConfigurationScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.HelpScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import net.gini.android.capture.DocumentImportEnabledFileTypes
import net.gini.android.capture.GiniCapture
import net.gini.android.capture.di.CaptureSdkJavaInterop
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import net.gini.android.capture.R as CaptureR

/**
 * The Xray folder "/Banking Project/Help menu" (PP-3243…PP-3253, ticket PP-3885): the help menu
 * and its three sub-screens, each in English and in German, and the Back button of each screen.
 *
 * Feature "Help" (ticket PP-4163) adds:
 * - PP-2936: the help option with the example app's default help configuration (`test12`).
 * - PP-2937: every text of the photo tips screen, tip titles and descriptions (`test03`, `test05`).
 * - PP-2938: every row of the supported formats screen for the example app's default
 *   configuration (`test06`, `test08`).
 *
 * Each test sets the example app's per-app language itself ([AppLocaleRule]), with
 * `@AppLocale(AppLocaleRule.ENGLISH)` or `@AppLocale(AppLocaleRule.GERMAN)`. So the result does
 * not depend on the device language. The expected texts are resolved by [HelpTexts] for the
 * language the test names and compared as plain strings, which is what lets a screen in the
 * wrong language fail.
 *
 * Per-app languages need Android 13 or newer. On older devices every test is skipped.
 */
class HelpScreenTests {

    /** Wraps the activity rule, so the app is launched already in the test's language. */
    @get:Rule(order = Int.MIN_VALUE + 1)
    val appLocale = AppLocaleRule()

    @get:Rule
    val activityRule = activityScenarioRule<MainActivity>()

    @get: Rule
    val grantPermissionRule: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.CAMERA)

    private val mainScreen = MainScreen()
    private val onboardingScreen = OnboardingScreen()
    private val captureScreen = CaptureScreen()
    private val helpScreen = HelpScreen()
    private val configurationScreen = ConfigurationScreen()

    // The language each test expects is written in the test, not read back from the rule. So a
    // German test whose @AppLocale is missing fails on the first title, instead of passing in the
    // device language.
    private val english = Locale.forLanguageTag(AppLocaleRule.ENGLISH)
    private val german = Locale.forLanguageTag(AppLocaleRule.GERMAN)

    /** PP-3243: the help menu shows its title and the three options, in order. */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test01_helpMenu_showsTitleAndThreeItems() {
        openHelpMenu(english)
        helpScreen.assertHelpItems(helpItemTitles(english))
    }

    /** PP-3244: Back on the help menu opens the camera screen. */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test02_helpMenu_back_opensCamera() {
        openHelpMenu(english)
        helpScreen.clickBackButton()
        assertTrue("Camera screen shown after Back", captureScreen.checkScanTextDisplayed())
    }

    /**
     * PP-3245: "Tips for best results from photos" in English.
     * PP-2937: every text of the tips screen (tip titles and descriptions), in English.
     */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test03_photoTips_english() {
        openHelpMenu(english)
        openPhotoTips(english)
        assertPhotoTipsContent(english)
    }

    /** PP-3246: Back on the photo tips screen opens the help menu. */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test04_photoTips_back_opensHelpMenu() {
        openHelpMenu(english)
        openPhotoTips(english)
        backToHelpMenu(english)
    }

    /**
     * PP-3247: "Tipps für beste Ergebnisse" in German.
     * PP-2937: every text of the tips screen (tip titles and descriptions), in German.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test05_photoTips_german() {
        openHelpMenu(german)
        openPhotoTips(german)
        assertPhotoTipsContent(german)
    }

    /**
     * PP-3248: "Supported formats" in English.
     * PP-2938: every row the screen lists for the example app's default configuration, in English.
     */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test06_supportedFormats_english() {
        openHelpMenu(english)
        val eInvoiceEnabled = eInvoiceEnabled()
        openSupportedFormats(english)
        assertSupportedFormatsContent(english, eInvoiceEnabled)
    }

    /** PP-3249: Back on the supported formats screen opens the help menu. */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test07_supportedFormats_back_opensHelpMenu() {
        openHelpMenu(english)
        openSupportedFormats(english)
        backToHelpMenu(english)
    }

    /**
     * PP-3250: "Unterstützte Formate" in German.
     * PP-2938: every row the screen lists for the example app's default configuration, in German.
     */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test08_supportedFormats_german() {
        openHelpMenu(german)
        val eInvoiceEnabled = eInvoiceEnabled()
        openSupportedFormats(german)
        assertSupportedFormatsContent(german, eInvoiceEnabled)
    }

    /** PP-3251: "Import documents from other apps" in English. */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test09_fileImport_english() {
        openHelpMenu(english)
        openFileImport(english)
        assertFileImportContent(english)
    }

    /** PP-3252: Back on the file import screen opens the help menu. */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test10_fileImport_back_opensHelpMenu() {
        openHelpMenu(english)
        openFileImport(english)
        backToHelpMenu(english)
    }

    /** PP-3253: "Dokumente von anderen Apps importieren" in German. */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test11_fileImport_german() {
        openHelpMenu(german)
        openFileImport(german)
        assertFileImportContent(german)
    }

    /**
     * PP-2936: with the example app's default help configuration (Configuration screen:
     * "supported formats screen" on, "custom help items" off) the camera screen shows the help
     * button, and it opens the help menu with exactly the three default options.
     *
     * Android has no Help on/off switch: the camera screen hides the help button only in
     * "only QR code scanning" mode (CameraFragmentImpl.isHelpMenuVisible), which is off by
     * default. The configuration screen is only read, never changed, and left with Back.
     */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test12_defaultHelpConfiguration_showsHelpButtonAndThreeItems() {
        mainScreen.clickSettingButton()
        configurationScreen.assertSupportedFormatsScreenSwitchIsChecked()
        configurationScreen.assertCustomHelpMenuItemsSwitchIsUnchecked()
        // Back runs ConfigurationActivity.returnToMainActivity, which hands the unchanged
        // configuration back. Unconditionally: the main screen is then checked with a wait.
        pressBackUnconditionally()
        assertTrue("Main screen shown after the configuration screen", mainScreen.waitUntilShown())

        openCamera()
        helpScreen.assertHelpButtonDisplayed(
            HelpTexts.string(CaptureR.string.gc_menu_item_help_button_content_description, english)
        )
        openHelpFromCamera(english)
        helpScreen.assertHelpItems(helpItemTitles(english))
    }

    /** The common start: main screen → camera screen → help menu, confirmed by its title. */
    private fun openHelpMenu(locale: Locale) {
        openCamera()
        openHelpFromCamera(locale)
    }

    private fun openCamera() {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        assertTrue("Camera screen shown", captureScreen.checkScanTextDisplayed())
    }

    private fun openHelpFromCamera(locale: Locale) {
        helpScreen.openFromCamera()
        HelpTexts.assertLanguagesDiffer()
        helpScreen.waitForTitle(HelpTexts.string(CaptureR.string.gc_title_help, locale))
    }

    private fun helpItemTitles(locale: Locale): List<String> = listOf(
        HelpTexts.string(CaptureR.string.gc_help_item_photo_tips_title, locale),
        HelpTexts.string(CaptureR.string.gc_help_item_supported_formats_title, locale),
        HelpTexts.string(CaptureR.string.gc_help_item_file_import_guide_title, locale)
    )

    private fun openPhotoTips(locale: Locale) =
        openSubScreen(CaptureR.string.gc_help_item_photo_tips_title, CaptureR.string.gc_title_photo_tips, locale)

    private fun openSupportedFormats(locale: Locale) = openSubScreen(
        CaptureR.string.gc_help_item_supported_formats_title,
        CaptureR.string.gc_title_supported_formats,
        locale
    )

    private fun openFileImport(locale: Locale) = openSubScreen(
        CaptureR.string.gc_help_item_file_import_guide_title,
        CaptureR.string.gc_title_file_import,
        locale
    )

    /** Taps the help item and waits for the sub-screen's title, before anything else is checked. */
    private fun openSubScreen(@StringRes itemTitle: Int, @StringRes screenTitle: Int, locale: Locale) {
        helpScreen.clickHelpItem(HelpTexts.string(itemTitle, locale))
        helpScreen.waitForTitle(HelpTexts.string(screenTitle, locale))
    }

    /** Taps Back on a sub-screen and checks that the help menu is shown, not the camera screen. */
    private fun backToHelpMenu(locale: Locale) {
        helpScreen.clickBackButton()
        helpScreen.waitForTitle(HelpTexts.string(CaptureR.string.gc_title_help, locale))
        helpScreen.assertHelpItems(helpItemTitles(locale))
    }

    /**
     * PP-2937: the tips in PhotoTipsAdapter's order, each a title then its description. Five tips,
     * because multi-page is on in the example app's default configuration. No header: the help
     * screen builds the adapter with `showHeader = false` (PhotoTipsHelpFragment), so
     * "Useful tips" (gc_useful_tips) is GONE there; it is only shown on the No results screen.
     * The exact list check fails if it ever appears.
     */
    private fun assertPhotoTipsContent(locale: Locale) {
        assertWithMessage("Multi-page (the fifth tip) is on in the example app's default configuration")
            .that(GiniCapture.getInstance().isMultiPageEnabled)
            .isTrue()
        val expected = listOf(
            CaptureR.string.gc_photo_tip_good_lighting_title,
            CaptureR.string.gc_photo_tip_lighting,
            CaptureR.string.gc_photo_tip_flatten_the_page_title,
            CaptureR.string.gc_photo_tip_flat,
            CaptureR.string.gc_photo_tip_align_title,
            CaptureR.string.gc_photo_tip_align,
            CaptureR.string.gc_photo_tip_parallel_title,
            CaptureR.string.gc_photo_tip_parallel,
            CaptureR.string.gc_photo_tip_multiple_pages_title,
            CaptureR.string.gc_photo_tip_multipage
        ).map { HelpTexts.string(it, locale) }
        expected.forEach { helpScreen.assertListContains("gc_tips_recycleview", it) }
        helpScreen.assertListShowsExactly("gc_tips_recycleview", expected)
    }

    /**
     * PP-2938: the rows SupportedFormatsAdapter lists when the screen is opened from the help menu
     * (`SupportedFormatsAdapter(false)`, not a QR code document), for the example app's default
     * configuration: file import on with PDF and images, QR code scanning on.
     *
     * "Photos of monitors or screens" is in the supported section (the adapter adds it there,
     * with the supported icon). The e-invoice row comes from the backend client configuration,
     * not from the example app, so the expectation reads the same flag the adapter reads:
     * [eInvoiceEnabledBefore] was read before the screen was opened, and the flag must still be
     * the same afterwards. The camera fetches that configuration when it opens, so otherwise the
     * response could change the flag between the adapter reading it and the test reading it.
     */
    private fun assertSupportedFormatsContent(locale: Locale, eInvoiceEnabledBefore: Boolean) {
        val giniCapture = GiniCapture.getInstance()
        assertWithMessage("File import is on in the example app's default configuration")
            .that(giniCapture.isFileImportEnabled)
            .isTrue()
        assertWithMessage("Document import file types of the example app's default configuration")
            .that(giniCapture.documentImportEnabledFileTypes)
            .isEqualTo(DocumentImportEnabledFileTypes.PDF_AND_IMAGES)
        assertWithMessage("QR code scanning is on in the example app's default configuration")
            .that(giniCapture.isQRCodeScanningEnabled)
            .isTrue()
        val eInvoiceEnabled = eInvoiceEnabledBefore
        val expected = buildList {
            add(CaptureR.string.gc_supported_format_section_header)
            add(CaptureR.string.gc_supported_format_printed_invoices)
            add(CaptureR.string.gc_supported_format_single_page_as_jpeg_png_gif)
            add(CaptureR.string.gc_supported_format_pdf)
            add(CaptureR.string.gc_supported_format_qr_code)
            add(CaptureR.string.gc_photos_of_monitors_or_screens)
            if (eInvoiceEnabled) add(CaptureR.string.gc_supported_format_e_invoices)
            add(CaptureR.string.gc_unsupported_format_section_header)
            add(CaptureR.string.gc_unsupported_format_handwriting)
        }.map { HelpTexts.string(it, locale) }
        expected.forEach { helpScreen.assertListContains("gc_formats_list", it) }
        helpScreen.assertListShowsExactly("gc_formats_list", expected)
        assertWithMessage(
            "The backend client configuration changed the e-invoice flag while Supported formats " +
                "was opening; the expected list may not match the screen"
        ).that(eInvoiceEnabled()).isEqualTo(eInvoiceEnabledBefore)
    }

    /** The e-invoice flag of the backend client configuration, as `SupportedFormatsAdapter` reads it. */
    private fun eInvoiceEnabled(): Boolean =
        CaptureSdkJavaInterop.getEInvoiceFeatureEnabledUseCase().invoke()

    private fun assertFileImportContent(locale: Locale) {
        listOf(
            CaptureR.string.gc_file_import_section_1_title,
            CaptureR.string.gc_file_import_section_1_body,
            CaptureR.string.gc_file_import_section_2_title,
            CaptureR.string.gc_file_import_section_2_body
        ).forEach { helpScreen.assertScreenContains(HelpTexts.string(it, locale)) }
    }
}

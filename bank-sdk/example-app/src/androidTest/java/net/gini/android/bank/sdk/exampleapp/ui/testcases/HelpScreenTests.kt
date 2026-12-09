package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.Manifest
import androidx.annotation.StringRes
import androidx.test.ext.junit.rules.activityScenarioRule
import androidx.test.rule.GrantPermissionRule
import java.util.Locale
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocale
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppLocaleRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.HelpTexts
import net.gini.android.bank.sdk.exampleapp.ui.screens.CaptureScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.HelpScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.MainScreen
import net.gini.android.bank.sdk.exampleapp.ui.screens.OnboardingScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import net.gini.android.capture.R as CaptureR

/**
 * The Xray folder "/Banking Project/Help menu" (PP-3243…PP-3253, ticket PP-3885): the help menu
 * and its three sub-screens, each in English and in German, and the Back button of each screen.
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

    /** PP-3245: "Tips for best results from photos" in English. */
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

    /** PP-3247: "Tipps für beste Ergebnisse" in German. */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test05_photoTips_german() {
        openHelpMenu(german)
        openPhotoTips(german)
        assertPhotoTipsContent(german)
    }

    /** PP-3248: "Supported formats" in English. */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test06_supportedFormats_english() {
        openHelpMenu(english)
        openSupportedFormats(english)
        assertSupportedFormatsContent(english)
    }

    /** PP-3249: Back on the supported formats screen opens the help menu. */
    @Test
    @AppLocale(AppLocaleRule.ENGLISH)
    fun test07_supportedFormats_back_opensHelpMenu() {
        openHelpMenu(english)
        openSupportedFormats(english)
        backToHelpMenu(english)
    }

    /** PP-3250: "Unterstützte Formate" in German. */
    @Test
    @AppLocale(AppLocaleRule.GERMAN)
    fun test08_supportedFormats_german() {
        openHelpMenu(german)
        openSupportedFormats(german)
        assertSupportedFormatsContent(german)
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

    /** The common start: main screen → camera screen → help menu, confirmed by its title. */
    private fun openHelpMenu(locale: Locale) {
        mainScreen.clickPhotoPaymentButton()
        onboardingScreen.clickSkipButtonIfPresent()
        assertTrue("Camera screen shown", captureScreen.checkScanTextDisplayed())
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

    private fun assertPhotoTipsContent(locale: Locale) {
        listOf(
            CaptureR.string.gc_photo_tip_good_lighting_title,
            CaptureR.string.gc_photo_tip_flatten_the_page_title,
            CaptureR.string.gc_photo_tip_align_title,
            CaptureR.string.gc_photo_tip_parallel_title,
            CaptureR.string.gc_photo_tip_multiple_pages_title
        ).forEach { helpScreen.assertListContains("gc_tips_recycleview", HelpTexts.string(it, locale)) }
    }

    private fun assertSupportedFormatsContent(locale: Locale) {
        listOf(
            CaptureR.string.gc_supported_format_section_header,
            CaptureR.string.gc_supported_format_printed_invoices,
            CaptureR.string.gc_supported_format_single_page_as_jpeg_png_gif,
            CaptureR.string.gc_supported_format_pdf,
            CaptureR.string.gc_supported_format_qr_code,
            CaptureR.string.gc_unsupported_format_section_header
        ).forEach { helpScreen.assertListContains("gc_formats_list", HelpTexts.string(it, locale)) }
    }

    private fun assertFileImportContent(locale: Locale) {
        listOf(
            CaptureR.string.gc_file_import_section_1_title,
            CaptureR.string.gc_file_import_section_1_body,
            CaptureR.string.gc_file_import_section_2_title,
            CaptureR.string.gc_file_import_section_2_body
        ).forEach { helpScreen.assertScreenContains(HelpTexts.string(it, locale)) }
    }
}

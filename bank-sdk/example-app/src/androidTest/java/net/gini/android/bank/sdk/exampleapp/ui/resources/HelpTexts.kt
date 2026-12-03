package net.gini.android.bank.sdk.exampleapp.ui.resources

import android.content.res.Configuration
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.truth.Truth.assertWithMessage
import java.util.Locale
import net.gini.android.capture.R as CaptureR

/**
 * The texts of the capture SDK's help screens in a given language.
 *
 * Every string is read from capture-sdk's resources in a configuration that has only the asked
 * locale. So the expected text does not depend on the language the app is showing, and a help
 * screen in the wrong language fails the comparison.
 */
internal object HelpTexts {

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    fun string(@StringRes resId: Int, locale: Locale): String {
        val configuration = Configuration(targetContext.resources.configuration).apply {
            setLocales(LocaleList(locale))
        }
        return targetContext.createConfigurationContext(configuration).getString(resId)
    }

    /**
     * Fails when a help title reads the same in English and in German. Without this, a build
     * whose two languages resolve to the same strings would pass the German tests.
     */
    fun assertLanguagesDiffer() {
        val english = Locale.forLanguageTag(AppLocaleRule.ENGLISH)
        val german = Locale.forLanguageTag(AppLocaleRule.GERMAN)
        listOf(
            CaptureR.string.gc_title_help,
            CaptureR.string.gc_help_item_photo_tips_title,
            CaptureR.string.gc_help_item_supported_formats_title,
            CaptureR.string.gc_help_item_file_import_guide_title
        ).forEach { resId ->
            assertWithMessage(targetContext.resources.getResourceEntryName(resId))
                .that(string(resId, english))
                .isNotEqualTo(string(resId, german))
        }
    }
}

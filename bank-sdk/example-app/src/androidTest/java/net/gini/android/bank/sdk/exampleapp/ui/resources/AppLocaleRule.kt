package net.gini.android.bank.sdk.exampleapp.ui.resources

import android.os.Build
import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.Assume
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement

/**
 * The per-app language a test runs in, as a tag of the example app's `res/xml/locale_configs.xml`.
 * A test without this annotation runs in [AppLocaleRule.ENGLISH].
 */
@Retention(AnnotationRetention.RUNTIME)
@Target(AnnotationTarget.FUNCTION)
annotation class AppLocale(val tag: String)

/**
 * Sets the example app's per-app language for one test, so the test does not depend on the
 * device language.
 *
 * Give it an order below the activity rule's, so the language is set before the app starts. The
 * system applies the switch asynchronously, so the rule waits until the system reports the
 * requested language, and fails the test when it does not: a language test must never go on in
 * the device language. The language is cleared again after the test, pass or fail.
 *
 * Per-app languages exist from Android 13 on. On older devices the test is skipped.
 */
class AppLocaleRule : TestRule {

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    override fun apply(base: Statement, description: Description): Statement {
        val tag = description.getAnnotation(AppLocale::class.java)?.tag ?: ENGLISH
        return object : Statement() {
            override fun evaluate() {
                Assume.assumeTrue(
                    "Per-app language needs Android 13+",
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                )
                try {
                    setAppLocale(tag)
                    base.evaluate()
                } finally {
                    // Without --locales the command sets an empty list. An empty string cannot be
                    // passed instead: executeShellCommand splits on spaces and keeps the quotes.
                    // Best effort: a failure here must not replace the failure of the test.
                    runCatching {
                        device.executeShellCommand("cmd locale set-app-locales ${AppResources.packageName}")
                    }
                }
            }
        }
    }

    private fun setAppLocale(tag: String) {
        val packageName = AppResources.packageName
        device.executeShellCommand("cmd locale set-app-locales $packageName --locales $tag")
        val end = SystemClock.uptimeMillis() + APPLY_TIMEOUT_MS
        var reported = reportedAppLocales(packageName)
        while (!reported.contains("[$tag]") && SystemClock.uptimeMillis() < end) {
            SystemClock.sleep(POLL_MS)
            reported = reportedAppLocales(packageName)
        }
        if (!reported.contains("[$tag]")) {
            throw AssertionError("App locale '$tag' not applied, system reports: $reported")
        }
    }

    /** Reads e.g. `Locales for <package> for user 0 are [de-DE]`. */
    private fun reportedAppLocales(packageName: String): String =
        device.executeShellCommand("cmd locale get-app-locales $packageName").trim()

    companion object {
        const val ENGLISH = "en-GB"
        const val GERMAN = "de-DE"

        private const val APPLY_TIMEOUT_MS = 5_000L
        private const val POLL_MS = 200L
    }
}

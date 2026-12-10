package net.gini.android.bank.sdk.exampleapp.ui.resources

import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import org.junit.rules.ExternalResource

/**
 * Light mode and portrait for the whole test — the counterpart of [LandscapeDarkModeRule] for the
 * Xray cases that name "portrait + light" as their setup (e.g. PP-3125).
 *
 * Both are set before the app starts, so declare it so that it wraps the activity rule:
 *
 *     @get:Rule(order = Int.MIN_VALUE + 1)
 *     val lightPortraitMode = LightPortraitModeRule()
 *
 * Nothing else guarantees either setting: the device may still be in dark mode or landscape from
 * an earlier test (or the previous [RetryRule] attempt). Portrait rather than "natural": a tablet's
 * natural orientation is landscape. A test proves its own precondition with [isLightModeOn] and
 * [isPortrait].
 *
 * Both settings are system-wide, so [after] restores the previous night mode and releases the
 * rotation even when the test fails.
 */
class LightPortraitModeRule : ExternalResource() {

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private var previousNightMode: String? = null

    override fun before() {
        previousNightMode = currentNightMode()
        val changed = previousNightMode != NIGHT_NO || !isPortrait()
        device.setOrientationPortrait()
        check(waitUntil { isPortrait() }) { "The device did not turn to portrait" }
        device.executeShellCommand("cmd uimode night $NIGHT_NO")
        check(waitUntil { isLightModeOn() }) { "Light mode could not be switched on" }
        if (changed) SystemClock.sleep(SETTLE_MS)
    }

    override fun after() {
        val restore = previousNightMode?.takeIf { it in RESTORABLE_NIGHT_MODES } ?: NIGHT_NO
        device.executeShellCommand("cmd uimode night $restore")
        device.unfreezeRotation()
    }

    /** `true` when the device reports night mode "no", i.e. light mode. */
    fun isLightModeOn(): Boolean = currentNightMode() == NIGHT_NO

    fun isPortrait(): Boolean = device.displayHeight > device.displayWidth

    /** `cmd uimode night` prints e.g. "Night mode: no"; this returns the value after the colon. */
    private fun currentNightMode(): String =
        device.executeShellCommand("cmd uimode night").substringAfter(":").trim()

    private fun waitUntil(condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + APPLY_TIMEOUT_MS
        while (!condition() && SystemClock.uptimeMillis() < end) {
            SystemClock.sleep(POLL_MS)
        }
        return condition()
    }

    private companion object {
        const val NIGHT_NO = "no"
        val RESTORABLE_NIGHT_MODES = setOf("yes", "no", "auto")

        const val APPLY_TIMEOUT_MS = 5_000L
        const val POLL_MS = 200L

        /** Lets a configuration change finish before the app starts. */
        const val SETTLE_MS = 1_500L
    }
}

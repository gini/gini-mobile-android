package net.gini.android.bank.sdk.exampleapp.ui.screens

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice

/**
 * The system back gesture, for the fraud warning and IBAN selection tests (PP-4017, PP-4028).
 *
 * The back gesture is an edge swipe: a swipe from the left edge of the screen towards the middle.
 * It is a system back gesture only with gesture navigation. With three-button navigation the same
 * swipe is an ordinary horizontal swipe on whatever is under the finger, so a test that needs the
 * gesture to mean "back" asks [isGestureNavigation] first. The back key is a separate check
 * (`pressBack` on the page objects) and works on every device.
 */
internal object SystemGestures {

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    /**
     * Whether the device uses gesture navigation: the secure setting `navigation_mode` is 2
     * (`NAV_BAR_MODE_GESTURAL`; 0 is three-button, 1 two-button). Read through the shell, because
     * an app targeting Android 12+ may not read that hidden setting itself.
     */
    fun isGestureNavigation(): Boolean =
        device.executeShellCommand("settings get secure navigation_mode").trim() == GESTURAL_MODE

    /** Swipes from the left edge of the screen, at mid-height, to the middle of the screen. */
    fun backSwipeFromLeftEdge(): Boolean {
        val y = device.displayHeight / 2
        return device.swipe(EDGE_X, y, device.displayWidth / 2, y, SWIPE_STEPS)
    }

    private const val GESTURAL_MODE = "2"

    /** One pixel in from the edge: inside the system's back zone, which starts at the edge. */
    private const val EDGE_X = 1

    /** About 100 ms (5 ms per step), the speed of a quick back swipe. */
    private const val SWIPE_STEPS = 20
}

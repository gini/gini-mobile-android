package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.widget.ProgressBar
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Configurator
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import net.gini.android.bank.sdk.exampleapp.ui.resources.AppResources
import kotlin.math.abs

/**
 * The capture SDK's Analysis screen, and the parts of the camera screen's QR code overlay that
 * show the same Gini ingredient brand elements.
 *
 * Everything is looked up with UiAutomator and explicit timeouts, like [ExtractionScreen]: these
 * elements appear and disappear while an analysis runs, so a lookup must wait for them instead of
 * failing on the first frame. Only views that are VISIBLE are in the UiAutomator tree, so "not
 * displayed" below means GONE or INVISIBLE.
 *
 * The ids and strings belong to capture-sdk; they are merged into the app, so they resolve through
 * [AppResources] like the example app's own ids.
 */
class AnalysisScreen {

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private val targetContext
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val poweredByGini: BySelector
        get() = By.res(AppResources.resId("gc_powered_by_gini"))

    /** The Gini mark is found by its TalkBack description, which is also what R8 asserts on. */
    private val giniLoadingIndicator: BySelector
        get() = By.desc(giniLoadingIndicatorDescription)

    val giniLoadingIndicatorDescription: String
        get() = targetContext.getString(
            net.gini.android.capture.R.string.gc_gini_loading_indicator_content_description
        )

    fun waitForAnalysisScreen(timeoutMs: Long = SCREEN_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { device.hasObject(By.res(AppResources.resId("gc_analysis_overlay"))) }

    fun isPoweredByGiniDisplayed(): Boolean = device.hasObject(poweredByGini)

    fun waitForPoweredByGini(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { isPoweredByGiniDisplayed() }

    fun waitForPoweredByGiniGone(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { !isPoweredByGiniDisplayed() }

    fun poweredByGiniBounds(): Rect? = device.findObject(poweredByGini)?.visibleBounds

    fun rootBounds(): Rect? =
        device.findObject(By.res(AppResources.resId("gc_layout_root")))?.visibleBounds

    fun analysisMessageBounds(): Rect? =
        device.findObject(By.res(AppResources.resId("gc_analysis_message")))?.visibleBounds

    fun isGiniLoadingIndicatorDisplayed(): Boolean = device.hasObject(giniLoadingIndicator)

    fun waitForGiniLoadingIndicator(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { isGiniLoadingIndicatorDisplayed() }

    fun giniLoadingIndicator(): UiObject2? = device.findObject(giniLoadingIndicator)

    /**
     * The capture SDK's own indicator: a plain ProgressBar inside the injected container. The
     * Analysis screen and the camera screen name that container differently.
     */
    fun isDefaultLoadingIndicatorDisplayed(): Boolean =
        LOADING_INDICATOR_CONTAINERS.any { container ->
            device.findObject(By.res(AppResources.resId(container)))
                ?.hasObject(By.clazz(ProgressBar::class.java)) == true
        }

    fun waitForDefaultLoadingIndicator(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { isDefaultLoadingIndicatorDisplayed() }

    /** The example app's Lottie indicator, used when "Screen custom loading indicator" is on. */
    fun isCustomLoadingIndicatorDisplayed(): Boolean =
        device.hasObject(By.res(AppResources.resId("animationView")))

    fun waitForCustomLoadingIndicator(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { isCustomLoadingIndicatorDisplayed() }

    fun isTipDisplayed(): Boolean =
        device.hasObject(By.res(AppResources.resId("gc_analysis_hint_container")))

    fun waitForTip(timeoutMs: Long = TIP_TIMEOUT): Boolean = waitUntil(timeoutMs) { isTipDisplayed() }

    fun currentTipHeadline(): String? =
        device.findObject(By.res(AppResources.resId("gc_analysis_hint_headline")))?.text

    /**
     * Waits until the tip headline differs from [previous], i.e. the next tip has slid in. The
     * tips cycle every few seconds, so this bounds the wait for one full cycle.
     */
    fun waitForNextTip(previous: String?, timeoutMs: Long = TIP_TIMEOUT): Boolean =
        waitUntil(timeoutMs) {
            val current = currentTipHeadline()
            current != null && current != previous
        }

    /**
     * The invoice education on the Analysis screen, shown by `AnimatedEducationMessageWithIntro`.
     * It is Compose text, which UiAutomator reports either as text or merged into a content
     * description, so both are checked.
     */
    fun isInvoiceEducationDisplayed(): Boolean = educationTexts().any { hasTextOrDescription(it) }

    fun waitForInvoiceEducation(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { isInvoiceEducationDisplayed() }

    fun waitForInvoiceEducationGone(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { !isInvoiceEducationDisplayed() }

    /**
     * The QR code education on the camera screen: the 1.5 s intro, then one of the two 3 s
     * messages. All three are checked — the intro alone is on screen too briefly to be caught
     * reliably by polling.
     */
    fun waitForQrCodeEducation(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean {
        val texts = listOf(
            net.gini.android.capture.R.string.gc_qr_education_intro_message,
            net.gini.android.capture.R.string.gc_qr_education_photo_doc_message,
            net.gini.android.capture.R.string.gc_qr_education_upload_picture_message
        ).map { targetContext.getString(it) }
        return waitUntil(timeoutMs) { texts.any { hasTextOrDescription(it) } }
    }

    /** The "QR code detected" popup on the camera screen. */
    fun waitForQrCodeDetected(timeoutMs: Long): Boolean =
        waitUntil(timeoutMs) {
            hasTextOrDescription(
                targetContext.getString(net.gini.android.capture.R.string.gc_qr_code_detected)
            )
        }

    /** Waits for any view whose text or content description contains the string [resId]. */
    fun waitForText(resId: Int, timeoutMs: Long = SCREEN_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { hasTextOrDescription(targetContext.getString(resId)) }

    /** Waits for the view with the resource id [idName] (a capture-sdk id), e.g. a screen header. */
    fun waitForView(idName: String, timeoutMs: Long = SCREEN_TIMEOUT): Boolean =
        waitUntil(timeoutMs) { device.hasObject(By.res(AppResources.resId(idName))) }

    fun poweredByGiniContentDescription(): String? = device.findObject(poweredByGini)?.contentDescription

    /**
     * Checks the badge against the design (Figma 35002:11096, portrait and landscape): centred,
     * [BADGE_BOTTOM_MARGIN_DP] above the bottom edge of the Analysis screen, clear of the analysis
     * message. Returns what is wrong, or `null` when it is in place.
     */
    fun badgePlacementProblem(): String? {
        val badge = poweredByGiniBounds() ?: return "Powered by Gini badge is not shown"
        val root = rootBounds() ?: return "Analysis screen root not found"
        val tolerance = dpToPx(POSITION_TOLERANCE_DP)
        if (abs(badge.centerX() - root.centerX()) > tolerance) {
            return "Badge is not horizontally centred: badge=$badge root=$root"
        }
        val bottomGap = root.bottom - badge.bottom
        if (abs(bottomGap - dpToPx(BADGE_BOTTOM_MARGIN_DP)) > tolerance) {
            return "Badge must sit ${BADGE_BOTTOM_MARGIN_DP}dp above the bottom edge, gap was ${bottomGap}px"
        }
        val message = analysisMessageBounds()
        if (message != null && Rect.intersects(badge, message)) {
            return "Badge overlaps the analysis message: badge=$badge message=$message"
        }
        return null
    }

    fun tipBounds(): Rect? =
        device.findObject(By.res(AppResources.resId("gc_analysis_hint_container")))?.visibleBounds

    /**
     * The loading indicator on screen, whichever one it is: the Gini mark, the capture SDK's
     * ProgressBar, or the example app's Lottie indicator.
     */
    fun loadingIndicatorBounds(): Rect? =
        giniLoadingIndicator()?.visibleBounds
            ?: LOADING_INDICATOR_CONTAINERS.firstNotNullOfOrNull { container ->
                device.findObject(By.res(AppResources.resId(container)))
                    ?.findObject(By.clazz(ProgressBar::class.java))?.visibleBounds
            }
            ?: device.findObject(By.res(AppResources.resId("animationView")))?.visibleBounds

    /**
     * Waits until the tip card has stopped sliding in: it animates up from below the screen, so
     * its bounds are only final once two reads in a row agree.
     */
    fun waitForTipSettled(timeoutMs: Long = ELEMENT_TIMEOUT): Boolean {
        var previous: Rect? = null
        return waitUntil(timeoutMs) {
            val current = tipBounds()
            val settled = current != null && current == previous
            previous = current
            settled
        }
    }

    /**
     * Checks that the tip card leaves the loading indicator and the analysis message uncovered,
     * as in the design (Figma 35002:11528, landscape with a tip). Call it after
     * [waitForTipSettled]. Returns what is wrong, or `null` when nothing is covered.
     */
    fun tipOverlapProblem(): String? {
        val tip = tipBounds() ?: return "Tip card is not shown"
        val indicator = loadingIndicatorBounds()
        if (indicator != null && Rect.intersects(tip, indicator)) {
            return "Tip card covers the loading indicator: tip=$tip indicator=$indicator"
        }
        val message = analysisMessageBounds()
        if (message != null && Rect.intersects(tip, message)) {
            return "Tip card covers the analysis message: tip=$tip message=$message"
        }
        return null
    }

    fun dpToPx(dp: Int): Int = (dp * targetContext.resources.displayMetrics.density).toInt()

    /** The upload message of the invoice education, `gc_invoice_education_message`. */
    val invoiceEducationMessage: String
        get() = targetContext.getString(net.gini.android.capture.R.string.gc_invoice_education_message)

    /**
     * The TalkBack text of the education's "analyzing…" line, which `EducationMessage` appends to
     * the column's content description: "<message>\n<this>".
     */
    val invoiceEducationLoadingDescription: String
        get() = targetContext.getString(
            net.gini.android.capture.R.string.gc_invoice_education_content_description
        )

    /**
     * The column of the education's main message (image, message, "analyzing…" line). It is the
     * only node whose content description holds [invoiceEducationMessage]; the intro's column
     * carries the intro text instead.
     */
    fun invoiceEducationBounds(): Rect? =
        device.findObject(By.descContains(invoiceEducationMessage))?.visibleBounds

    /**
     * Waits for the education's main message and returns its column's content description, or
     * `null` when the message did not appear within [timeoutMs].
     */
    fun waitForInvoiceEducationMessageDescription(timeoutMs: Long = ELEMENT_TIMEOUT): String? {
        var description: String? = null
        pollUntil(timeoutMs, EDUCATION_POLL_INTERVAL) {
            description = device.findObject(By.descContains(invoiceEducationMessage))?.contentDescription
            description != null
        }
        return description
    }

    /**
     * Checks that the "analyzing" + dots line under the education's main message animates
     * (`animatedCharsLoadingIndicatorAsState`, one step every 400 ms). The line is cleared from
     * semantics, so its pixels are compared: [EDUCATION_FRAME_COUNT] screenshots
     * [EDUCATION_FRAME_INTERVAL_MS] apart, each cropped to the bottom [EDUCATION_LOADING_BAND_DP]
     * of the column (the line sits 40 dp below the message, at the column's bottom edge). The last
     * two crops must differ while the message stays on screen: they are taken at least
     * [EDUCATION_FRAME_INTERVAL_MS] after the message was found, past any fade-in, and the dots
     * change every 400 ms, so only the dots can make them differ. The first crop may still hold
     * fade residue and is not compared.
     *
     * All frames must fall into the 3 s message phase, so this waits for the message itself (not
     * the intro) and adds no settle time. Call it as soon as possible after the education
     * appeared. Returns what is wrong, or `null` when the dots animate.
     */
    fun invoiceEducationLoadingAnimationProblem(timeoutMs: Long = ELEMENT_TIMEOUT): String? {
        val message = invoiceEducationMessage
        val description = waitForInvoiceEducationMessageDescription(timeoutMs)
            ?: return "Invoice education message \"$message\" did not appear"
        val seenAt = SystemClock.uptimeMillis()
        val bounds = invoiceEducationBounds()
            ?: return "Invoice education message was gone before the first frame " +
                "(too late in the 3 s message phase)"
        val bandHeight = minOf(dpToPx(EDUCATION_LOADING_BAND_DP), bounds.height())
        val band = Rect(bounds.left, bounds.bottom - bandHeight, bounds.right, bounds.bottom)

        val frames = mutableListOf<IntArray>()
        repeat(EDUCATION_FRAME_COUNT) { index ->
            if (index > 0) SystemClock.sleep(EDUCATION_FRAME_INTERVAL_MS)
            frames += screenshotPixels(band)
                ?: return "Screenshot ${index + 1} could not be taken or cropped to $band"
        }

        val descriptionAfter = device.findObject(By.descContains(message))?.contentDescription
        if (descriptionAfter != description) {
            return "The education message changed or ended while the frames were taken " +
                "(before: \"$description\", after: \"$descriptionAfter\"), so they were not all " +
                "inside the 3 s message phase; frames ended ${SystemClock.uptimeMillis() - seenAt}ms " +
                "after the message was found"
        }
        if (frames[frames.size - 2].contentEquals(frames.last())) {
            return "The \"analyzing\" dots did not animate: the last two crops of $band, " +
                "${EDUCATION_FRAME_INTERVAL_MS}ms apart, were identical"
        }
        return null
    }

    /**
     * Polls every [EDUCATION_POLL_INTERVAL] ms from now on and returns `true` when the string
     * [firstResId] was seen before [thenResId] appeared — e.g. the education's 1.5 s intro
     * (`gc_qr_education_intro_message`) before its upload message (`gc_invoice_education_message`).
     * Returns `false` when [thenResId] showed up without [firstResId] alone before it (both at
     * once does not count as an order), or did not show up within [timeoutMs]. Call it right after
     * "Process": the intro is short.
     */
    fun waitForEducationSequence(firstResId: Int, thenResId: Int, timeoutMs: Long = SCREEN_TIMEOUT): Boolean {
        val first = targetContext.getString(firstResId)
        val then = targetContext.getString(thenResId)
        // Every UiAutomator query first waits until the UI has been idle for 500 ms. The running
        // education animation keeps it busy, so each poll would take far longer than the 1.5 s
        // intro. The idle wait is switched off while polling and restored afterwards.
        val configurator = Configurator.getInstance()
        val idleTimeout = configurator.waitForIdleTimeout
        configurator.waitForIdleTimeout = 0
        try {
            var firstSeen = false
            val end = SystemClock.uptimeMillis() + timeoutMs
            while (SystemClock.uptimeMillis() < end) {
                if (hasTextOrDescription(then)) return firstSeen
                if (hasTextOrDescription(first)) firstSeen = true
                SystemClock.sleep(EDUCATION_POLL_INTERVAL)
            }
            return false
        } finally {
            configurator.waitForIdleTimeout = idleTimeout
        }
    }

    /**
     * The ARGB pixels of [region] in a fresh screenshot, or `null` when none could be taken. Both
     * bitmaps are recycled here.
     */
    private fun screenshotPixels(region: Rect): IntArray? {
        val screenshot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            ?: return null
        val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            screenshot.config == Bitmap.Config.HARDWARE
        val readable: Bitmap = if (isHardware) {
            // getPixels needs a software bitmap.
            val copy: Bitmap? = screenshot.copy(Bitmap.Config.ARGB_8888, false)
            screenshot.recycle()
            copy ?: return null
        } else {
            screenshot
        }
        try {
            val crop = Rect(region)
            if (!crop.intersect(0, 0, readable.width, readable.height) || crop.isEmpty) return null
            val pixels = IntArray(crop.width() * crop.height())
            readable.getPixels(pixels, 0, crop.width(), crop.left, crop.top, crop.width(), crop.height())
            return pixels
        } finally {
            readable.recycle()
        }
    }

    private fun pollUntil(timeoutMs: Long, intervalMs: Long, condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return true
            SystemClock.sleep(intervalMs)
        }
        return condition()
    }

    private fun educationTexts(): List<String> = listOf(
        targetContext.getString(net.gini.android.capture.R.string.gc_qr_education_intro_message),
        targetContext.getString(net.gini.android.capture.R.string.gc_invoice_education_message)
    )

    private fun hasTextOrDescription(value: String): Boolean =
        device.hasObject(By.textContains(value)) || device.hasObject(By.descContains(value))

    private fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return true
            SystemClock.sleep(POLL_INTERVAL)
        }
        return condition()
    }

    private companion object {
        /** Analysis screen, then camera screen (QR code overlay). */
        val LOADING_INDICATOR_CONTAINERS = listOf(
            "gc_injected_loading_indicator_container",
            "gc_injected_loading_indicator"
        )

        const val BADGE_BOTTOM_MARGIN_DP = 16
        const val POSITION_TOLERANCE_DP = 2

        const val SCREEN_TIMEOUT = 30_000L
        const val ELEMENT_TIMEOUT = 10_000L

        // The first tip slides in 5 s after the Analysis screen starts; the cycle adds 4.5 s.
        const val TIP_TIMEOUT = 15_000L
        const val POLL_INTERVAL = 200L

        /** The education's intro lasts 1.5 s and its message 3 s, so those waits poll faster. */
        const val EDUCATION_POLL_INTERVAL = 50L

        /**
         * Three frames ~450 ms apart (plus screenshot time) end well inside the 3 s message. The
         * dots take one step per 400 ms in a 1.6 s cycle, so two consecutive frames (450–1 200 ms
         * apart) always show a different count.
         */
        const val EDUCATION_FRAME_COUNT = 3
        const val EDUCATION_FRAME_INTERVAL_MS = 450L

        /** The "analyzing…" line (caption, ~18 dp) at the bottom of the column, below a 40 dp gap. */
        const val EDUCATION_LOADING_BAND_DP = 40
    }
}

package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.os.SystemClock
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import java.util.regex.Pattern

/**
 * UiAutomator lookups inside one Compose modal window (a `ModalBottomSheet` or a `Dialog`) that
 * has no test tags, such as the capture SDK's fraud warning and IBAN selection sheet.
 *
 * ## Why every lookup is scoped to the sheet
 *
 * The IBAN selection sheet opens in its own window on top of the warning's window, and both list
 * the same labels and IBANs. A global `By.text(...)` may return the node in the warning behind,
 * and a click on its coordinates would land on the selection sheet's scrim and dismiss it. So
 * every lookup first finds the sheet's container and searches inside it only.
 *
 * The container is found from an anchor text the sheet always shows (its title, its buttons):
 * walking up from the anchor, it is the highest ancestor that does not start at the top of the
 * window. Both sheets sit below the status bar, while their window root and the scrim span the
 * whole window from y = 0.
 *
 * ## Scrolling
 *
 * Nodes scrolled out of the viewport are not visible to UiAutomator, so a lookup scrolls the
 * sheet's scrollable column until the node shows up. [canScrollUp] must be `false` for a sheet
 * that can be dragged down: a downward swipe on content that is already at the top would drag
 * the sheet and could dismiss it.
 *
 * ## Values that are spoken differently
 *
 * A row that sets a spoken value (`GiniLabeledValue` with `valueContentDescription`, used for
 * every IBAN) clears its texts from the accessibility tree and exposes one content description
 * instead: "label, spoken value, hint". The written value is then in no node at all, so a lookup
 * also tries [spokenForm] of the text against the content descriptions.
 *
 * @param anchorTexts texts of which at least one is on screen whenever the sheet is open
 * @param canScrollUp whether a downward swipe is safe on this sheet
 * @param spokenForm how a text is written in a content description when it differs from the text
 * on screen, or `null` when it does not
 */
internal class ComposeSheetFinder(
    private val anchorTexts: () -> List<String>,
    private val canScrollUp: Boolean,
    private val spokenForm: (String) -> String? = { null },
) {

    private val device: UiDevice
        get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private var lastContainer: UiObject2? = null

    fun isShown(): Boolean = anchor() != null

    fun waitUntilShown(timeoutMs: Long): Boolean = waitUntil(timeoutMs) { isShown() }

    fun waitUntilGone(timeoutMs: Long): Boolean = waitUntil(timeoutMs) { !isShown() }

    /**
     * The sheet's container, or `null` when the sheet is not open. See the class KDoc for how it
     * is found.
     */
    private fun container(): UiObject2? {
        var node = anchor() ?: return lastContainerIfAttached()
        try {
            while (true) {
                val parent = node.parent ?: break
                if (parent.visibleBounds.top <= 0) break
                node = parent
            }
        } catch (_: StaleObjectException) {
            return lastContainerIfAttached()
        }
        lastContainer = node
        return node
    }

    /**
     * The container found last, while it is still on screen. In landscape the sheet's middle
     * part (sender, IBAN list) can fill the whole window with no anchor text in view; the
     * container is then still the one found before the scroll.
     */
    private fun lastContainerIfAttached(): UiObject2? =
        try {
            lastContainer?.takeIf { !it.visibleBounds.isEmpty }
        } catch (_: StaleObjectException) {
            null
        }

    /**
     * The node with exactly [text], or whose content description contains it or its
     * [spokenForm]; no scrolling.
     */
    fun findTextNow(text: String): UiObject2? =
        findNow(By.text(text))
            ?: findNow(By.descContains(text))
            ?: spokenForm(text)?.let { findNow(By.descContains(it)) }

    /**
     * Like [findTextNow], but scrolls the sheet until the node is on screen. Returns `null` when
     * the sheet holds no such text anywhere.
     */
    fun scrollToText(text: String): UiObject2? {
        findTextNow(text)?.let { return it }
        if (canScrollUp) {
            var upSteps = 0
            while (upSteps < MAX_SCROLLS && scrollStep(Direction.UP)) {
                upSteps++
                findTextNow(text)?.let { return it }
            }
            findTextNow(text)?.let { return it }
        }
        var downSteps = 0
        while (downSteps < MAX_SCROLLS && scrollStep(Direction.DOWN)) {
            downSteps++
            findTextNow(text)?.let { return it }
        }
        return findTextNow(text)
    }

    /** Scrolls to the node with [text] and taps it. Returns whether a node was tapped. */
    fun clickText(text: String): Boolean {
        val node = scrollToText(text) ?: return false
        return try {
            node.click()
            true
        } catch (_: StaleObjectException) {
            false
        }
    }

    /**
     * Whether the node with [text] sits inside the sheet's scrolling column, i.e. scrolls with the
     * content instead of being fixed below it. Scrolls to the node first.
     *
     * The column is found as the scrollable node in the sheet. Compose marks a `verticalScroll`
     * node scrollable only while its content is taller than the viewport; for content that fits,
     * the node is looked up by the class name Compose gives a vertical scroll container
     * ([SCROLL_VIEW_CLASS]). Returns `false` when neither is found, so call it when the content is
     * long (e.g. with the fraud warning's protection text expanded).
     */
    /**
     * Whether the sheet's content is taller than its window, so it can scroll. Compose marks a
     * `verticalScroll` node scrollable only while it has somewhere to scroll.
     */
    fun hasScrollableContent(): Boolean =
        try {
            container()?.hasObject(By.scrollable(true)) == true
        } catch (_: StaleObjectException) {
            false
        }

    fun isInsideScrollableContent(text: String): Boolean {
        if (scrollToText(text) == null) return false
        return try {
            val box = container()
            val scrollable = box?.findObject(By.scrollable(true))
                ?: box?.findObject(By.clazz(SCROLL_VIEW_CLASS))
            scrollable?.hasObject(By.text(text)) == true
        } catch (_: StaleObjectException) {
            false
        }
    }

    /**
     * The distinct content descriptions in the sheet that contain any of [needles], collected
     * while the sheet is walked from top to bottom, in the order they were first seen.
     *
     * Used to count IBAN rows: a row exposes one description, "label, spoken IBAN, hint", and is
     * off the accessibility tree once scrolled out of view, so the sheet is scrolled through and
     * every viewport is read. The walk starts at the top when [canScrollUp] allows it, otherwise
     * where the sheet is now (call it right after the sheet opened).
     *
     * Limitation: rows are told apart by their description only. Two rows with the same label,
     * IBAN and hint read the same and count once, so this proves that an IBAN is not repeated
     * under a *different* label (the QR code IBAN listed again as a printed one), not that an
     * identical row is never repeated.
     */
    fun collectDescriptionsTopToBottom(needles: List<String>): List<String> {
        if (canScrollUp) {
            var upSteps = 0
            while (upSteps < MAX_SCROLLS && scrollStep(Direction.UP)) upSteps++
        }
        val seen = LinkedHashSet<String>()
        var downSteps = 0
        do {
            seen += visibleDescriptions().filter { description -> needles.any { it in description } }
            val moved = downSteps < MAX_SCROLLS && scrollStep(Direction.DOWN)
            downSteps++
        } while (moved)
        return seen.toList()
    }

    /**
     * Swipes down on the sheet, starting just below its top edge (the drag handle or the title,
     * never the status bar above the sheet) and ending near the bottom of the screen. Returns
     * `false` when the sheet is not open.
     */
    fun swipeDownFromTop(): Boolean {
        val bounds = try {
            container()?.visibleBounds
        } catch (_: StaleObjectException) {
            null
        }
        if (bounds == null || bounds.isEmpty) return false
        val startY = bounds.top + (bounds.height() * SWIPE_START_FRACTION).toInt()
        val endY = (device.displayHeight * SWIPE_END_FRACTION).toInt()
        return device.swipe(bounds.centerX(), startY, bounds.centerX(), endY, SWIPE_STEPS)
    }

    private fun visibleDescriptions(): List<String> =
        try {
            container()?.findObjects(By.desc(ANY_TEXT)).orEmpty()
                .filterNot { it.visibleBounds.isEmpty }
                .mapNotNull { it.contentDescription }
        } catch (_: StaleObjectException) {
            emptyList()
        }

    private fun anchor(): UiObject2? =
        anchorTexts().firstNotNullOfOrNull { text ->
            try {
                device.findObject(By.text(text))?.takeIf { !it.visibleBounds.isEmpty }
            } catch (_: StaleObjectException) {
                null
            }
        }

    private fun findNow(selector: BySelector): UiObject2? =
        try {
            container()?.findObject(selector)?.takeIf { !it.visibleBounds.isEmpty }
        } catch (_: StaleObjectException) {
            null
        }

    /**
     * Scrolls the sheet one step. Returns whether the content moved, judged by the texts on
     * screen: `UiObject2.scroll`'s own "can scroll further" answer is unreliable for Compose and
     * stopped the search before the footer buttons in landscape.
     */
    private fun scrollStep(direction: Direction): Boolean {
        return try {
            val box = container() ?: return false
            val scrollable = box.findObject(By.scrollable(true))
                ?: box.takeIf { it.isScrollable }
                ?: return false
            val before = visibleTexts(box)
            scrollable.scroll(direction, SCROLL_PERCENT)
            val after = container()?.let(::visibleTexts) ?: return false
            after != before
        } catch (_: StaleObjectException) {
            false
        }
    }

    /**
     * The texts and content descriptions in [box] that are on screen, with their positions, as a
     * scroll snapshot. The descriptions count too: an IBAN row has no text node, and a viewport
     * that holds only such rows would otherwise look the same before and after a scroll.
     */
    private fun visibleTexts(box: UiObject2): List<String> =
        (box.findObjects(By.text(ANY_TEXT)) + box.findObjects(By.desc(ANY_TEXT)))
            .filterNot { it.visibleBounds.isEmpty }
            .map { "${it.text}|${it.contentDescription}@${it.visibleBounds.top}" }

    private fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            if (condition()) return true
            SystemClock.sleep(POLL_INTERVAL)
        }
        return condition()
    }

    private companion object {
        const val MAX_SCROLLS = 10
        const val SCROLL_PERCENT = 0.6f
        const val POLL_INTERVAL = 200L
        val ANY_TEXT: Pattern = Pattern.compile(".+", Pattern.DOTALL)

        /** The class name Compose reports for a vertically scrolling node. */
        const val SCROLL_VIEW_CLASS = "android.widget.ScrollView"

        /** [swipeDownFromTop] starts this far into the sheet, as a share of its height. */
        const val SWIPE_START_FRACTION = 0.04f

        /** [swipeDownFromTop] ends this far down the screen, as a share of its height. */
        const val SWIPE_END_FRACTION = 0.9f

        /** About 100 ms (5 ms per step): a fling, which closes a draggable sheet. */
        const val SWIPE_STEPS = 20
    }
}

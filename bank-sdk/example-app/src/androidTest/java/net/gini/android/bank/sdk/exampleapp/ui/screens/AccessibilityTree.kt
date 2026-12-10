package net.gini.android.bank.sdk.exampleapp.ui.screens

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry

/**
 * Reads accessibility state that UiAutomator's `UiObject2` does not expose, straight from the
 * `AccessibilityNodeInfo` tree of every window on screen (PP-4029).
 *
 * The IBAN selection sheet marks each row as invalid with `semantics { error(message) }` when
 * "Continue" is tapped without a choice. Compose reports that as
 * `AccessibilityNodeInfo.isContentInvalid` and `AccessibilityNodeInfo.error`, which only this
 * tree has.
 *
 * The windows come from `UiAutomation.getWindows`, which needs the interactive-windows flag that
 * UiAutomator sets on the shared `UiAutomation`; when the list is empty the active window's root
 * is used instead.
 */
internal object AccessibilityTree {

    /** What a test needs to know about one node. */
    data class NodeState(
        val contentDescription: String,
        val isCheckable: Boolean,
        val isChecked: Boolean,
        val isContentInvalid: Boolean,
        val error: String?,
    )

    /** Every node, in every window, whose content description contains [text]. */
    fun nodesWithDescriptionContaining(text: String): List<NodeState> {
        val found = mutableListOf<NodeState>()
        windowRoots().forEach { collect(it, text, found, depth = 0) }
        return found
    }

    private fun windowRoots(): List<AccessibilityNodeInfo> {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        val roots = automation.windows.mapNotNull { it.root }
        return roots.ifEmpty { listOfNotNull(automation.rootInActiveWindow) }
    }

    private fun collect(
        node: AccessibilityNodeInfo,
        text: String,
        found: MutableList<NodeState>,
        depth: Int
    ) {
        val description = node.contentDescription?.toString()
        if (description != null && text in description) {
            // A merged child carries the description; the checkable row above it carries the
            // state (see IbanSelectionScreen). Read the nearest checkable node, else the node itself.
            val row = generateSequence(node) { it.parent }
                .take(MAX_ROW_LEVELS_UP + 1)
                .firstOrNull { it.isCheckable } ?: node
            // isChecked is deprecated on API 36 in favour of getChecked(), which older devices lack.
            @Suppress("DEPRECATION")
            val checked = row.isChecked
            found += NodeState(
                contentDescription = description,
                isCheckable = row.isCheckable,
                isChecked = checked,
                isContentInvalid = row.isContentInvalid,
                error = row.error?.toString()
            )
        }
        if (depth >= MAX_DEPTH) return
        for (index in 0 until node.childCount) {
            node.getChild(index)?.let { collect(it, text, found, depth + 1) }
        }
    }

    /** Far deeper than any Compose sheet; only guards against a cycle in a broken tree. */
    private const val MAX_DEPTH = 64

    /** How far above the described node the checkable row may sit. */
    private const val MAX_ROW_LEVELS_UP = 3
}

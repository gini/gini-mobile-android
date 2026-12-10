package net.gini.android.bank.sdk.exampleapp.ui.resources

import net.gini.android.bank.sdk.exampleapp.ui.screens.ExtractionScreen.ExtractionRow
import org.junit.Assert.fail

/**
 * Assertions over the rows read by `ExtractionScreen.readAllExtractionRows`.
 *
 * Each check collects every failing key and fails once, listing all of them together with the
 * rows that were on screen. The keys the backend returns depend on the document, so one device
 * run should show every key a fixture lacks rather than stopping at the first.
 *
 * Mind how `ExtractionsActivity` builds the list before choosing a check:
 * - **SEPA** (`isCxExtractions == false`): the seven keys of `editableSpecificExtractions`
 *   (iban, bic, amountToPay, paymentRecipient, paymentPurpose, paymentReference, instantPayment)
 *   are always shown — missing ones are added as empty rows — and only those seven are enabled.
 *   Any other key the backend returns is shown disabled. So for those seven, "a row exists"
 *   proves nothing about the backend; [assertRows] with `requireFilled = true` does.
 * - **CX** (`isCxExtractions == true`): only the first `crossBorderPayment` option is shown,
 *   only keys with a non-blank value, and every shown row is enabled.
 */
object ExtractionRowExpectations {

    /**
     * Fails once, listing every key of [expectedKeys] that has no row, or — when requested — whose
     * row is empty ([requireFilled]) or disabled ([requireEditable]).
     */
    fun assertRows(
        rows: Map<String, ExtractionRow>,
        expectedKeys: Collection<String>,
        requireFilled: Boolean,
        requireEditable: Boolean,
        context: String
    ) {
        val problems = expectedKeys.mapNotNull { key ->
            val row = rows[key]
            val issues = buildList {
                if (row == null) {
                    add("no row")
                } else {
                    if (requireFilled && row.value.isBlank()) add("row is empty")
                    if (requireEditable && !row.isEditable) add("row is not editable")
                }
            }
            if (issues.isEmpty()) null else "$key (${issues.joinToString()})"
        }
        if (problems.isNotEmpty()) {
            fail(
                "$context: ${problems.size} of ${expectedKeys.size} expected rows failed: " +
                    "${problems.joinToString("; ")}. Rows on screen: ${describe(rows)}"
            )
        }
    }

    /** Fails once, listing every key of [unexpectedKeys] that does have a row. */
    fun assertRowsAbsent(
        rows: Map<String, ExtractionRow>,
        unexpectedKeys: Collection<String>,
        context: String
    ) {
        val present = unexpectedKeys.filter { it in rows }
        if (present.isNotEmpty()) {
            fail(
                "$context: rows that must not be shown are present: ${present.joinToString()}. " +
                    "Rows on screen: ${describe(rows)}"
            )
        }
    }

    private fun describe(rows: Map<String, ExtractionRow>): String =
        if (rows.isEmpty()) {
            "none"
        } else {
            rows.entries.joinToString(prefix = "[", postfix = "]") { (key, row) ->
                "$key='${row.value}'${if (row.isEditable) "" else " (disabled)"}"
            }
        }
}

package net.gini.android.bank.sdk.exampleapp.ui.resources

import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import java.io.File

/**
 * Reads the transactions the example app stores when the user taps "Transfer summary".
 *
 * ## Why this is the observable for "transfer summary sent"
 *
 * `ExtractionsActivity.sendTransferSummaryAndClose` (SEPA branch) reads the row values once into
 * a `SepaFields` and passes that same object to both `ExtractionsViewModel.saveTransactionData`
 * and `GiniBank.sendTransferSummary`. `saveTransactionData` runs `SaveTransactionDataIntent`, which
 * appends a `Transaction` to `TransactionDocsStorage` — the JSON file read here. The feedback
 * request itself goes to the Gini API from the SDK with no hook a test can read, so this file is
 * the closest thing to it: it proves which values the app handed to `sendTransferSummary`, not
 * that the backend received them.
 *
 * The file lives in the app's cache dir; the instrumentation runs in the app's process, so the
 * test can read it directly. Under BrowserStack's `clearPackageData` it starts absent every test.
 */
object SavedTransactionsReader {

    /** Name used by `TransactionDocsStorage`. */
    private const val STORAGE_FILE_NAME = "transaction_docs_data.json"

    /** The fields of the example app's `Transaction` that the tests assert on. */
    data class SavedTransaction(
        val iban: String,
        val bic: String,
        val amount: String,
        val paymentRecipient: String,
        val paymentPurpose: String,
        val paymentReference: String
    )

    /** All stored transactions, oldest first; empty when the file does not exist yet. */
    fun readAll(): List<SavedTransaction> {
        val file = File(
            InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
            STORAGE_FILE_NAME
        )
        if (!file.exists()) return emptyList()
        val text = file.readText()
        if (text.isBlank()) return emptyList()
        val array = JSONArray(text)
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            SavedTransaction(
                iban = item.optString("iban"),
                bic = item.optString("bic"),
                amount = item.optString("amount"),
                paymentRecipient = item.optString("paymentRecipient"),
                paymentPurpose = item.optString("paymentPurpose"),
                paymentReference = item.optString("paymentReference")
            )
        }
    }
}

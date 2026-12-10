package net.gini.android.bank.sdk.exampleapp.ui.resources

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import net.gini.android.bank.sdk.exampleapp.ExampleApp
import net.gini.android.bank.sdk.exampleapp.test.getAssetFileStorageUri
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity

/**
 * The "Import" entry of the Xray Instant Payment cases (PP-3021 … PP-3023, PP-3036, PP-3037): a
 * document opened in the example app from another app ("Open with"), i.e. an `ACTION_VIEW` intent
 * to [MainActivity], which configures the Bank SDK and starts it with the document.
 *
 * The intent goes to the test's already running [MainActivity]: it is `singleTask`, so Android hands
 * the intent to that instance (`onNewIntent`) — the one whose `ConfigurationViewModel` the test has
 * configured. A separately launched instance would have its own view model with the defaults
 * (hints and transaction docs on), and the test's settings would not apply.
 *
 * The intent is built the way `OpenWithTest` builds it (that class belongs to another lane, so it
 * is not reused): the asset is copied to the app's files dir by [getAssetFileStorageUri] and sent
 * as its `file://` URI. Unlike `OpenWithTest` the file is not deleted afterwards — that test
 * simulates a revoked permission, these tests need the document analysed.
 *
 * The open-with [androidx.test.espresso.idling.CountingIdlingResource] of [ExampleApp] is drained
 * before the launch but deliberately **not** registered with Espresso: it only goes idle when the
 * Extractions screen opens, so a registered resource would block every Espresso action on the
 * Return Assistant or Skonto screen in between. The callers wait on the UI instead.
 */
object InstantPaymentOpenWith {

    /**
     * Opens [assetName] with the running [MainActivity] of [scenario]. The mock backend, if the
     * test uses it, must be armed before this call: the activity configures the SDK while it
     * handles the intent.
     */
    fun openWith(scenario: ActivityScenario<MainActivity>, assetName: String) {
        drainIdlingResource()
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            setDataAndType(getAssetFileStorageUri(assetName), mimeTypeOf(assetName))
        }
        scenario.onActivity { it.startActivity(intent) }
    }

    /**
     * Brings the open-with counter back to zero. A run that never reached the Extractions screen
     * (a failed attempt before a [RetryRule] retry) leaves it raised.
     */
    private fun drainIdlingResource() {
        val app = ApplicationProvider.getApplicationContext<ExampleApp>()
        var remaining = MAX_DRAIN_DECREMENTS
        while (!app.idlingResourceForOpenWith.isIdleNow && remaining-- > 0) {
            app.decrementIdlingResourceForOpenWith()
        }
    }

    private fun mimeTypeOf(assetName: String): String = when {
        assetName.endsWith(".pdf", ignoreCase = true) -> "application/pdf"
        assetName.endsWith(".png", ignoreCase = true) -> "image/png"
        assetName.endsWith(".jpeg", ignoreCase = true) ||
            assetName.endsWith(".jpg", ignoreCase = true) -> "image/jpeg"
        else -> error("No MIME type for $assetName")
    }

    /** One count per launch at most, so a small bound is ample; it only guards against a loop. */
    private const val MAX_DRAIN_DECREMENTS = 10
}

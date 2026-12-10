package net.gini.android.bank.sdk.exampleapp.ui.testcases

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import net.gini.android.bank.sdk.GiniBank
import net.gini.android.bank.sdk.exampleapp.test.getAssetFileStorageUri
import net.gini.android.bank.sdk.exampleapp.ui.MainActivity
import net.gini.android.bank.sdk.exampleapp.ui.resources.LightPortraitModeRule
import net.gini.android.bank.sdk.exampleapp.ui.resources.QrResultAssertions
import net.gini.android.bank.sdk.exampleapp.ui.resources.QrUploadFixtures
import net.gini.android.bank.sdk.exampleapp.ui.resources.RetryRule
import net.gini.android.bank.sdk.exampleapp.ui.screens.AnalysisScreen
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * Xray "QR Code" cases in which a QR code file is opened with the app (PP-3509): "Open with" /
 * "Share with" from another app. The in-app upload variants are in [QrUploadTests].
 *
 * Steps 3–5 of these cases — the system's action list, the share sheet and choosing the app —
 * are Android system UI. The tests send what the share sheet sends instead: an `ACTION_VIEW`
 * Intent with the file's Uri and mime type, to [MainActivity], the activity listed under the
 * app's own name. That is the route [OpenWithTest] uses.
 *
 * The open-with idling resource of `ExampleApp` is deliberately not registered: only
 * `ExtractionsActivity` releases it, so on a No Results outcome Espresso would wait for it until
 * its timeout. The result screens are awaited with UiAutomator instead.
 *
 * The "Add an attachment to this transaction?" dialog is switched off with
 * `setAlwaysAttachSetting(true)`, as in [OpenWithTest].
 */
class QrOpenWithTests {

    @get:Rule(order = Int.MIN_VALUE)
    val retryRule = RetryRule()

    @get:Rule(order = Int.MIN_VALUE + 1)
    val lightPortraitMode = LightPortraitModeRule()

    private val analysisScreen = AnalysisScreen()
    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        scenario?.close()
    }

    /** PP-3265 — a valid payment QR code as PDF: Analysis screen, then the extraction screen with its payment data. */
    @Test
    fun test01_openValidQrPdf_showsExtractions() {
        openWith(QrUploadFixtures.VALID_EUR_PDF, QrUploadFixtures.PDF_MIME_TYPE)
        QrResultAssertions.assertExtractions(QrUploadFixtures.VALID_EUR, "PP-3265 open with valid QR PDF")
    }

    /** PP-3266 — a valid payment QR code as a picture: Analysis screen, then the extraction screen with its payment data. */
    @Test
    fun test02_openValidQrPicture_showsExtractions() {
        openWith(QrUploadFixtures.VALID_EUR_PNG, QrUploadFixtures.PNG_MIME_TYPE)
        QrResultAssertions.assertExtractions(QrUploadFixtures.VALID_EUR, "PP-3266 open with valid QR picture")
    }

    /** PP-3268 — a QR code without payment data as PDF: Analysis screen, then the No Results screen. */
    @Test
    fun test03_openNoPaymentDataQrPdf_showsNoResults() {
        openWith(QrUploadFixtures.NO_PAYMENT_DATA_PDF, QrUploadFixtures.PDF_MIME_TYPE)
        QrResultAssertions.assertImportNoResults("PP-3268 open with QR without payment data, PDF")
    }

    /** PP-3269 — a QR code without payment data as a picture: Analysis screen, then the No Results screen. */
    @Test
    fun test04_openNoPaymentDataQrPicture_showsNoResults() {
        openWith(QrUploadFixtures.NO_PAYMENT_DATA_PNG, QrUploadFixtures.PNG_MIME_TYPE)
        QrResultAssertions.assertImportNoResults("PP-3269 open with QR without payment data, picture")
    }

    /** PP-3271 — a PDF with irrelevant content (no invoice, no QR code): Analysis screen, then the No Results screen. */
    @Test
    fun test05_openIrrelevantPdf_showsNoResults() {
        openWith(QrUploadFixtures.IRRELEVANT_PDF, QrUploadFixtures.PDF_MIME_TYPE)
        QrResultAssertions.assertImportNoResults("PP-3271 open with irrelevant PDF")
    }

    /** PP-3272 — a picture with irrelevant content: Analysis screen, then the No Results screen. */
    @Test
    fun test06_openIrrelevantPicture_showsNoResults() {
        openWith(QrUploadFixtures.IRRELEVANT_PNG, QrUploadFixtures.PNG_MIME_TYPE)
        QrResultAssertions.assertImportNoResults("PP-3272 open with irrelevant picture")
    }

    /** PP-3276 — a valid EPS QR code as PDF: Analysis screen, then the No Results screen. */
    @Test
    fun test07_openEpsQrPdf_showsNoResults() {
        openWith(QrUploadFixtures.EPS_PDF, QrUploadFixtures.PDF_MIME_TYPE)
        QrResultAssertions.assertImportNoResults("PP-3276 open with EPS QR PDF")
    }

    /** PP-3277 — a valid EPS QR code as a picture: Analysis screen, then the No Results screen. */
    @Test
    fun test08_openEpsQrPicture_showsNoResults() {
        openWith(QrUploadFixtures.EPS_PNG, QrUploadFixtures.PNG_MIME_TYPE)
        QrResultAssertions.assertImportNoResults("PP-3277 open with EPS QR picture")
    }

    /**
     * Opens [asset] with [MainActivity] as the share sheet would, and waits until the SDK is
     * analysing it. A file opened with the app goes straight to analysis — a picture too: unlike
     * the in-app upload, there is no Review screen (seen on BrowserStack 2026-12-10).
     */
    private fun openWith(asset: String, mimeType: String) {
        val intent = Intent(ApplicationProvider.getApplicationContext(), MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            setDataAndType(getAssetFileStorageUri(asset), mimeType)
        }
        scenario = ActivityScenario.launch(intent)
        // MainActivity set the capture configuration while handling the Intent, so
        // giniTransactionDocs exists now.
        runBlocking { GiniBank.giniTransactionDocs.transactionDocsSettings.setAlwaysAttachSetting(true) }
        assertTrue("$asset: the Analysis screen did not appear.", analysisScreen.waitForAnalysisScreen())
    }
}

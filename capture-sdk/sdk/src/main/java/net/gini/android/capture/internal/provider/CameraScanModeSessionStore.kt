package net.gini.android.capture.internal.provider

import java.util.concurrent.atomic.AtomicReference

/**
 * Remembers the camera mode the user picked in the unsupported QR code dialog for one capture
 * session.
 *
 * The camera screen is created again every time the user comes back to it — from Help, Error,
 * No-results or Review — because those navigation actions pop the camera fragment off the back
 * stack. Fields of `CameraFragmentImpl` therefore do not survive the round trip, and without this
 * store the camera would fall back to the default mode (PP-4108).
 *
 * Values have the same meaning as `CameraFragmentImpl.mOnlyQRCodeScanningRuntimeOverride`:
 * `null` = no choice made (use the `GiniCapture` configuration), `true` = "Scan another QR code"
 * (QR-only), `false` = "Take photo of document" (document capture, QR detection off).
 *
 * The session boundary is the lifetime of `GiniCaptureViewModel`, which calls [reset] when it is
 * cleared. This class is a process-wide Koin singleton, so without the reset a picked mode would
 * leak into the next capture session.
 */
internal class CameraScanModeSessionStore {

    private val onlyQrCodeScanningOverride = AtomicReference<Boolean?>(null)

    fun get(): Boolean? = onlyQrCodeScanningOverride.get()

    fun set(onlyQrCodeScanning: Boolean) {
        onlyQrCodeScanningOverride.set(onlyQrCodeScanning)
    }

    fun reset() {
        onlyQrCodeScanningOverride.set(null)
    }
}

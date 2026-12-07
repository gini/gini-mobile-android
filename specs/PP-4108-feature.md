# PP-4108: [Android] Camera mode chosen in the unsupported-QR dialog is lost after returning from Help

Status: implemented
Ticket: https://ginis.atlassian.net/browse/PP-4108

## Problem

When the user scans a QR code that has no payment data, the camera shows the unsupported-QR
dialog. It offers two choices:

- **"Scan another QR code"** (`gc_unsupported_qr_code_dialog_scan_qr_code`) switches the camera
  to QR-only mode. There is no capture button and the title reads "QR-Code scannen".
- **"Take photo of document"** (`gc_unsupported_qr_code_dialog_capture_document`) switches the
  camera to document mode. QR detection is off and the title reads "Scan an invoice"
  (`gc_camera_info_label_only_invoice`).

If the user then opens Help (the "?" button in the top bar) and goes back, the camera is in the
default mode again: "Scan invoice or QR code", capture button visible, QR detection on. The
user's choice is lost. iOS keeps the choice.

**Root cause (confirmed in code):**

- The choice is stored only in fields of `CameraFragmentImpl`: `mOnlyQRCodeScanningRuntimeOverride`
  and `mQRCodeScanningDisabledByUser`
  (`capture-sdk/sdk/src/main/java/net/gini/android/capture/camera/CameraFragmentImpl.java:215-217`).
  They are set in `enableOnlyQRScanning()` / `enableDocumentCapture()` (`:432-456`).
- The action `to_help_fragment` in `capture-sdk/sdk/src/main/res/navigation/gc_nav_graph.xml:191-199`
  uses `popUpTo=camera, popUpToInclusive=true`. This removes the camera fragment from the back
  stack. The nav graph comment explains why: otherwise the camera preview does not restart.
- `HelpFragment.navigateBackToCamera()`
  (`capture-sdk/sdk/src/main/java/net/gini/android/capture/help/HelpFragment.kt:112-115`)
  navigates with `HelpFragmentDirections.toCameraFragment()`. That creates a **new**
  `CameraFragment`. Its `CameraFragmentImpl` has no saved state, so the override is `null` and
  the camera shows the default mode.
- The Error and No-results screens return to the camera the same way (`to_camera_fragment` in
  `gc_nav_graph.xml:304-312` and `:321-329`), so the choice is lost there too.

**Why iOS works:** iOS pushes Help on top of the same `CameraViewController`. Its
`isQRScanFlowActive` field survives (iOS `main`,
`CaptureSDK/.../Screens/Camera/Camera/CameraViewController.swift`).

## Requirements

- **R1 (MUST, happy):** Given the integrator has not set QR-only scanning and QR scanning is
  enabled, and the user chose "Scan another QR code" in the unsupported-QR dialog, when the user
  opens Help and goes back (top-bar back button or system back), then the camera is in QR-only
  mode: `isOnlyQRCodeScanningEnabled()` is `true`, the camera pane (`mPaneWrapper`) is `GONE`,
  and the top-bar title is `gc_camera_info_label_only_qr`.
- **R2 (MUST, happy):** Given the same setup, and the user chose "Take photo of document", when
  the user opens Help and goes back, then the camera is in document mode:
  `isOnlyQRCodeScanningEnabled()` is `false`, `mQRCodeScanningDisabledByUser` is `true` (so
  `onPaymentQRCodeDataAvailable` / `onNonPaymentQRCodeDetected` ignore QR codes), and the hint
  text is `gc_camera_info_label_only_invoice`.
- **R3 (MUST, happy):** Given the user chose one of the two modes, when the camera screen is
  created again **in the same capture session** after Error, No-results, or Review (add pages /
  first page), then the camera is in the chosen mode, exactly as in R1 / R2.
- **R4 (MUST, entry/session boundary):** Given a capture session in which the user chose a mode,
  when that session ends (`GiniCaptureViewModel.onCleared()`) and a new capture flow starts, then
  the camera starts in the default mode derived from the `GiniCapture` configuration (no override).
- **R5 (MUST, error path):** Given the integrator set `setOnlyQRCodeScanning(true)` and
  `setQRCodeScanningEnabled(true)`, when any stored mode exists, then the integrator setting wins:
  `isOnlyQRCodeScanningEnabled()` is `true`, and the stored value is never `false` for this
  session (`enableDocumentCapture()` keeps its early return at `CameraFragmentImpl.java:443-449`).
- **R6 (MUST, happy):** Given the user chose "Scan another QR code" (runtime QR-only), the Help
  "?" menu item (`R.menu.gc_camera`, `gc_action_show_onboarding`) is visible in the camera top
  bar, also after returning from Help. Given the integrator set QR-only scanning, the "?" item is
  **not** shown. This matches iOS.
- **R7 (MUST, async/restore):** Given the camera fragment is recreated from `savedInstanceState`
  (configuration change or process death while the camera is on screen), when it is restored,
  then the value from `savedInstanceState` is used, as today (`restoreSavedState`,
  `CameraFragmentImpl.java:519-531`). The new store must not override a restored value. The
  restored value is copied into the store, so after process death the next camera screen of the
  session (for example after Help) also starts in it (PR review finding).

## Affected modules

- `capture-sdk:sdk` — all code changes.
- `bank-sdk:sdk` — no code change. It gets the fix through its `capture-sdk:sdk` dependency.
- `bank-sdk:example-app` — no code change. It is used for the manual check on a real device.

## Public API impact

None. All new declarations are `internal`. No nav-graph argument is added, so the safeargs
classes in `capture-sdk/sdk/api/sdk.api` (`CameraFragmentDirections`, `HelpFragmentDirections`)
do not change. `apiCheck` must pass without `apiDump`.

## Technical conventions

1. **Language:** the new class is Kotlin and `internal`, under `src/main/java/`. The only legacy
   Java file that may be touched is `capture-sdk/.../camera/CameraFragmentImpl.java`, because the
   mode fields and the top-bar menu logic live there. Keep the edits there minimal. Read and write
   the store through a small helper in the Kotlin base class `CameraFragmentExtension.kt`, which
   already injects `UnsupportedQrWarningSessionPin` from Koin (`:64-65`). Do not convert Java.
   Do not touch `HelpFragment.kt` or `gc_nav_graph.xml`.
2. **UI:** no new UI, no Compose, and no XML layouts added or removed. The only visible change
   is the R6 menu condition.
3. **Architecture:** the camera screen is legacy fragment+impl code (`CameraFragment` →
   `CameraFragmentImpl` → `CameraFragmentExtension`). It stays as it is. The session boundary
   follows the existing MVVM precedent: `GiniCaptureViewModel`
   (`capture-sdk/.../GiniCaptureViewModel.kt`) calls `reset()` on session-scoped singletons in
   `onCleared()`. There are no new state/intent/effect classes.
4. **DI and async:** register the store as a `single {}` in the capture-sdk isolated Koin context
   (`getGiniCaptureKoin()`), in `capture-sdk/.../di/ClientConfigurationModule.kt` next to
   `UnsupportedQrWarningSessionPin` (same lifetime pattern). Add it as a constructor parameter of
   `GiniCaptureViewModel` and resolve it in the factory in `GiniCaptureFragment.kt:85-95`
   (`getGiniCaptureKoin().get()`). No coroutines are needed. The store is read and written on the
   main thread, but it uses `AtomicReference` like the pin, so it is safe if that changes. No
   LiveData, RxJava, or Hilt.
5. **Strings/resources:** none added or changed.
6. **Quality gates:** `./gradlew capture-sdk:sdk:testDebugUnitTest`, `capture-sdk:sdk:lint`,
   `capture-sdk:sdk:detekt`, `capture-sdk:sdk:ktlintCheck`, and `capture-sdk:sdk:apiCheck` are
   clean (or run `/gini-check`). The new class has full line coverage from its own unit test
   (Jacoco/Sonar).

## Design

**New class:**
`capture-sdk/sdk/src/main/java/net/gini/android/capture/internal/provider/CameraScanModeSessionStore.kt`

```kotlin
/**
 * Remembers the camera mode the user picked in the unsupported-QR dialog for one capture session.
 * Session boundary = GiniCaptureViewModel.onCleared() → reset().
 * null = no choice (use the GiniCapture configuration); true = QR-only; false = document capture.
 */
internal class CameraScanModeSessionStore {
    private val onlyQrCodeScanningOverride = AtomicReference<Boolean?>(null)
    fun get(): Boolean? = onlyQrCodeScanningOverride.get()
    fun set(onlyQrCodeScanning: Boolean) = onlyQrCodeScanningOverride.set(onlyQrCodeScanning)
    fun reset() = onlyQrCodeScanningOverride.set(null)
}
```

The store keeps the same `Boolean?` meaning as `mOnlyQRCodeScanningRuntimeOverride`.
`mQRCodeScanningDisabledByUser` is derived from it: `false` (document mode) means "QR disabled
by user", which matches `enableDocumentCapture()` / `enableOnlyQRScanning()`.

**Data flow:**

1. **Write:** at the end of `enableOnlyQRScanning()` and `enableDocumentCapture()` (after the
   integrator-QR-only early return), the impl calls the helper to `set(true)` / `set(false)`.
2. **Read:** in `CameraFragmentImpl.onCreate(savedInstanceState)` (`:503-512`), after
   `restoreSavedState`:
   - If `savedInstanceState` set the override, keep it (R7).
   - Otherwise, if the store holds a value, set `mOnlyQRCodeScanningRuntimeOverride` from it and
     set `mQRCodeScanningDisabledByUser = (value == false)`.
   - Skip the store when the integrator set QR-only scanning (R5).

   `onCreate` runs before `onCreateView`, so the existing code applies the mode with no other
   changes:
   - `onCreateView` → `initOnlyQRScanning()` and `setQRDisabledTexts()` (`:536-555`)
   - `onViewCreated` → `updateCameraUIForCurrentMode()` when the override is not null (`:557-567`)
   - `onStart` skips the IBAN filter in QR-only mode (`:741-749`)
3. **Reset:** `GiniCaptureViewModel.onCleared()` calls `cameraScanModeSessionStore.reset()` next
   to `unsupportedQrWarningSessionPin.reset()` (R4).
4. **Help button (R6):** in `setTopBarInjectedViewContainer()` (`CameraFragmentImpl.java:1090`, the menu guard at `:1123`),
   the guard `if (!isOnlyQRCodeScanningEnabled())` around `setMenuResource(R.menu.gc_camera)`
   changes to a check of the **integrator** setting only:
   `!(GiniCapture.hasInstance() && GiniCapture.getInstance().isOnlyQRCodeScanning() && GiniCapture.getInstance().isQRCodeScanningEnabled())`.
   Add it as a private helper, for example `isIntegratorOnlyQRCodeScanning()`, and reuse it in
   `enableDocumentCapture()`.

**Unchanged on purpose:**

- The nav graph, including the `popUpTo` workaround for the camera preview.
- `HelpFragment`, `ErrorFragment`, `NoResultsFragment`.
- `onSaveInstanceState`.

## Test plan

Stack: JUnit4, Robolectric (`AndroidJUnit4`), Google Truth, MockK / Mockito-Kotlin. Match the
file being extended. Every new class gets a unit test.

| Test class | New / extend | Tests (≈) | Covers |
|---|---|---|---|
| `capture-sdk/sdk/src/test/java/net/gini/android/capture/internal/provider/CameraScanModeSessionStoreTest.kt` | **new** (plain JUnit4 + Truth, like `UnsupportedQrWarningSessionPinTest`) | 3 | starts `null`; `set(true)`/`set(false)` are returned by `get()`; `reset()` returns to `null` — R4 |
| `capture-sdk/sdk/src/test/java/net/gini/android/capture/camera/CameraFragmentImplTest.kt` | **extend** (Robolectric; register `single { CameraScanModeSessionStore() }` in the existing `koinTestModule`, `:81-88`) | 6 | `enableOnlyQRScanning` stores `true` and `enableDocumentCapture` stores `false` (write path); a **new** `CameraFragmentImplWithoutQRCodeReader` whose `onCreate(null)` runs with the store at `true` reports `isOnlyQRCodeScanningEnabledForTest() == true` — R1/R3; same with `false` → override `false` and `mQRCodeScanningDisabledByUser == true` — R2/R3; a `savedInstanceState` with override `true` wins over a store holding `false` — R7; with integrator QR-only, `enableDocumentCapture()` leaves the store unchanged and a new impl stays QR-only — R5 |
| `capture-sdk/sdk/src/test/java/net/gini/android/capture/GiniCaptureViewModelTest.kt` | **extend** | 1 | clearing the `ViewModelStore` resets the camera scan mode store — R4 (same shape as `clearing the ViewModel releases the pinned warning type…`, `:92-110`) |
| `CameraFragmentImplTest.kt` (same class) | **extend** | 2 | R6: with runtime QR-only, the top-bar adapter gets `setMenuResource(R.menu.gc_camera)`; with integrator QR-only, it does not. Use a new recording fake `NavigationBarTopAdapter` set through the `GiniCapture.Builder` (no such fake exists in the test yet; the loading-indicator fake at `:402-420` is the model to copy) |

That is about 12 new tests in total. R1/R2 are proven at the impl level: "a new impl in the same
session restores the mode" is exactly what happens on the way back from Help, because
`HelpFragmentDirections.toCameraFragment()` creates a new fragment.

**Manual verification on a real device (requested by the user):** at the end of `/gini-build`,
build `bank-sdk:example-app` (`./gradlew bank-sdk:example-app:installDevExampleAppDebug`, or the
variant the user names), install it on the user's connected device with `adb`, and walk the
ticket steps. Do this for both choices and for both back paths (top-bar back and system back).
Take an `adb` screenshot after each step. Also check that the Help "?" stays visible in "Scan
another QR code" mode (R6).

The camera steps need the user's hands. Claude must **stop and ask the user** each time one is
needed, then wait for the user to say it is done before continuing:
- pointing the camera at a non-payment QR code (to open the unsupported-QR dialog),
- pointing it at a payment QR code (to check that QR detection is on or off),
- taking a photo of a document (to check the capture button in document mode).

Claude never fakes these steps.

### Not tested

- **Espresso UI test:** none of the `bank-sdk:example-app` UI tests can feed a QR code to the
  live camera, so the dialog cannot be reached automatically. The real-device check above
  replaces it.
- **Navigation behavior itself** (that `toCameraFragment()` creates a new fragment): this is
  framework behavior. The unit tests simulate it by creating a new impl.
- **Process death while Help is on screen:** the camera is not in the back stack then, and the
  Koin store does not survive process death, so the mode resets to default. This is accepted as
  an edge case and left to manual QA, if QA wants it.

## Out of scope

- Changing `gc_nav_graph.xml`, including the camera-preview `popUpTo` workaround, or keeping the
  camera fragment in the back stack the way iOS does.
- Any public API or safeargs argument change.
- Persisting the mode across process death beyond what `onSaveInstanceState` already covers.
- The `TODO` in `setQRDisabledTexts()` for tablets in QR-only mode (`CameraFragmentImpl.java:~2365`).
- iOS changes (iOS already behaves correctly).

## Open questions

None. Decisions taken with the user:

- **Fix approach:** a session store reset by `GiniCaptureViewModel`, chosen over a nav argument
  or keeping the camera fragment in the back stack.
- **Scope:** keep the mode on every return to the camera in the session, not only from Help.
- **Help button:** keep "?" visible in runtime QR-only mode, matching iOS.
- **Testing:** unit tests, plus a manual check by Claude on the user's real device instead of an
  Espresso test.

## Implementation plan
- [x] 1. `capture-sdk:sdk` — add `internal/provider/CameraScanModeSessionStore.kt` + `CameraScanModeSessionStoreTest` (R4)
- [x] 2. `capture-sdk:sdk` — register the store in `di/ClientConfigurationModule.kt`, inject into `GiniCaptureViewModel` (factory in `GiniCaptureFragment.kt`), reset in `onCleared()`; extend `GiniCaptureViewModelTest` (R4)
- [x] 3. `capture-sdk:sdk` — `CameraFragmentExtension.kt` store helpers; `CameraFragmentImpl.java` writes in `enableOnlyQRScanning`/`enableDocumentCapture`, restores in `onCreate` (saved state wins, integrator QR-only wins); extend `CameraFragmentImplTest` (R1, R2, R3, R5, R7)
- [x] 4. `capture-sdk:sdk` — Help menu guard in `setTopBarInjectedViewContainer()` checks the integrator QR-only setting only; extend `CameraFragmentImplTest` (R6)

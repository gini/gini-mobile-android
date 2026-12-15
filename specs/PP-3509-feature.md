# PP-3509: [Android] UI Automation for Xray QR Code cases via file upload and Open with

Status: implemented
Ticket: https://ginis.atlassian.net/browse/PP-3509

Cases: `~/Desktop/pp-xray-cleanup/tickets/ticket3_qr_file_upload_open_with_18.csv` (18 Xray cases, exported
2026-12-08). Earlier decisions read first: `specs/PP-4163-import-upload-open-with.md` (import tests, picker
handling, mime types), `specs/PP-3920-feature.md` (No Results: an imported document never shows "Retake
images"). Camera QR scanning, Save Photos Locally and QR Education frequency/offline are out of scope
(decision of 2026-12-08).

## Problem

QA runs 18 Xray cases by hand. In each one a QR code reaches the Bank SDK as a **file**, either through the
in-app upload (camera screen → Files → "Upload files" for a PDF or "Photos" for a picture) or through
Android's "Open with"/share into the example app. The cases cover a valid EUR payment QR, a malformed
payment QR, a non-EUR QR, an EPS QR, a QR without payment data, and a file with irrelevant content. The
expected result is either the extraction screen with the payment fields, or the No Results screen. No
case needs a physical QR code in front of the camera: an imported file is never parsed by the SDK's local
QR parser (that only runs in `CameraFragmentImpl`), and the Gini API extracts the payment data. So every
case can run on BrowserStack against the real backend. The goal is instrumented UI tests that walk each
case's steps and assert each expected result. Each test names its Xray key(s) in KDoc, so regressions are
caught in CI instead of in manual QA.

## Requirements

Device setup for every test: portrait and light mode via `LightPortraitModeRule`, which wraps the activity
rule. Return Assistant and Skonto are off for the upload cases
(`ReturnAssistantSkontoConfigurator`, as in `ImportPdfImageTests#test5`). Attach-to-transaction is
suppressed (`setAlwaysAttachSetting(true)`; decision 2026-12-10). Fixture values (IBAN, recipient, amount,
reference) are the constants in `QrUploadFixtures`, the same values the generator script encodes.

**Upload entry (camera screen → Files)**

- R1 (MUST, entry): Given the example app on its main screen, when the test taps Photo payment, skips
  onboarding if shown and taps the Files button, then the upload menu opens. "Files" opens the system file
  picker filtered to PDF; "Photos" opens the system photo picker.
- R2 (MUST, happy): Given `qr_valid_eur.pdf` in Downloads, when it is chosen through Files, then the
  extraction screen opens. `iban`, `paymentRecipient`, `amountToPay` and `paymentPurpose` (the Xray "Reference", see "Android vs Xray") equal
  `QrUploadFixtures.VALID_EUR` (amount compared with `AmountText.parse`). Covers PP-2675.
- R3 (MUST, happy): Given `qr_valid_eur.png` as the newest own picture in the gallery, when it is chosen
  through Photos, then the Review screen is shown. When Process is tapped, then the extraction screen opens
  with the same four fields equal to `QrUploadFixtures.VALID_EUR`. Covers PP-2678.
- R4 (MUST, error) — *as built: the app opens the extraction screen with IBAN and recipient empty; see
  "Android vs Xray"*: Given `qr_invalid.pdf`, when it is chosen through Files, then the No Results screen
  appears. Its title is `gc_title_no_results` and it shows `gc_noresults_enter_manually` and not
  `gc_noresults_retake_images`. Covers PP-2677.
- R5 (MUST, error) — *as built: extraction screen with IBAN and recipient empty, as R4*: Given `qr_invalid.png`, when it is chosen through Photos and Process is tapped, then the
  No Results screen appears, asserted as in R4. Covers PP-2679.
- R6 (MUST, happy): Given `qr_not_eur.pdf`, when it is chosen through Files, then the extraction screen
  opens with `iban`, `paymentRecipient` and `paymentPurpose` equal to `QrUploadFixtures.NOT_EUR`, and
  `amountToPay` is **not filled** (its row value is blank; backend rule PP-2732). Covers
  PP-3204.
- R7 (MUST, happy): Given `qr_not_eur.png` through Photos → Review → Process, then the result is the same as
  R6. Covers PP-3205.
- R8 (MUST, error): Given `qr_no_payment_data.pdf` through Files, then the No Results screen appears,
  asserted as in R4. Covers PP-3214.
- R9 (MUST, error): Given `qr_no_payment_data.png` through Photos → Review → Process, then the No Results
  screen appears, asserted as in R4. Covers PP-3215.
- R10 (MUST, error): Given `qr_eps.pdf` through Files, then the app shows the screen the Xray case expects
  (No Results). If the app shows something else, the test asserts what the app does, and the spec's
  "Android vs Xray" table records it (see R19). Covers PP-3274.
- R11 (MUST, error): Given `qr_eps.png` through Photos → Review → Process, then the same rule as R10 applies.
  Covers PP-3275.

**Open with entry**

- R12 (MUST, entry): Given a fixture copied to app storage (`getAssetFileStorageUri`), when `MainActivity`
  is launched with `Intent.ACTION_VIEW` and `setDataAndType(uri, mime)`, the same route
  `OpenWithTest.launchActivityForOpenWith` uses, then the Bank SDK starts its analysis. `MainActivity` is the
  activity whose intent filter carries the app's own label in the share sheet. Steps 3–5 of the Xray cases
  (system share sheet, choosing the app) are Android system UI: not automated, and recorded as such.
- R13 (MUST, happy): Given `qr_valid_eur.pdf` opened with the app, then the extraction screen opens with the
  four fields equal to `QrUploadFixtures.VALID_EUR`. Covers PP-3265.
- R14 (MUST, happy): Given `qr_valid_eur.png` (`image/png`) opened with the app, then the result is as R13.
  Covers PP-3266. (As built: an opened picture goes straight to analysis, no Review screen.)
- R15 (MUST, error): Given `qr_no_payment_data.pdf` / `qr_no_payment_data.png` opened with the app, then
  the No Results screen appears, asserted as in R4. Covers PP-3268 and PP-3269.
- R16 (MUST, error): Given the existing irrelevant-content fixtures `test-pdf-no-results.pdf` /
  `image-no-result.png` opened with the app, then the No Results screen appears, asserted as in R4. Covers
  PP-3271 and PP-3272.
- R17 (MUST, error): Given `qr_eps.pdf` / `qr_eps.png` opened with the app, then the same rule as R10
  applies. Covers PP-3276 and PP-3277.

**Async / waiting**

- R18 (MUST, async): Given any of the flows above, while the backend analyses, then the Analysis screen
  (`AnalysisScreen.waitForAnalysisScreen`) is asserted for the cases whose Xray steps name it (PP-3214,
  PP-3265–PP-3277; for the uploaded pictures PP-3215/PP-3275 it lasts about 0.6 s and is not asserted, see
  "Android vs Xray"). The result screen is then awaited with UiAutomator timeouts
  (`NoResultScreen.waitForNoResultScreen`, the `ExtractionScreen` waits). Tests never use `Thread.sleep`
  for app state. The open-with tests do **not** register `ExampleApp.idlingResourceForOpenWith`: only
  `ExtractionsActivity` releases it, so on a No Results outcome Espresso would block until its timeout
  (see the KDoc of `OpenWithTest#opening_unsupported_file_with_MainActivity_does_not_start_Bank_SDK`).

**Documentation of differences**

- R19 (MUST): Given a case where Android's behaviour differs from the Xray text, then the test KDoc states
  the difference, and the "Android vs Xray" table in this spec gets a row. Known differences, verified in
  code:
  - PDF upload (PP-2675, PP-3204): Xray expects the Review screen and Process. On Android a PDF skips
    Review and goes straight to Analysis (`ImportPdfImageTests#test3_uploadPdf` KDoc).
  - The attach dialog (step 6/7 of PP-2675, PP-2678, PP-3204, PP-3205) is suppressed by decision and not
    asserted.
  - Open with steps 3–5 are system UI, not automated (R12).

## Affected modules

- `bank-sdk:example-app`, **androidTest source set only**
  (`bank-sdk/example-app/src/androidTest/**`). No change to `bank-sdk/example-app/src/main`, `bank-sdk:sdk`,
  `capture-sdk:*` or any other module.

## Public API impact

None. Only instrumented-test sources, test assets and BrowserStack scripts change. No `api/*.api` dump is
touched.

## Technical conventions

1. **Language:** Kotlin for all new test code. No Java touched. Test classes need no visibility
   modifiers; new helper objects in `ui/resources` follow their neighbours (public `object`/`class`, as
   `SkontoFixtures` and `CreditNoteFixtures` are).
2. **UI:** no production UI. No XML layouts or Compose added.
3. **Architecture:** page-object pattern: tests in `ui/testcases`, screens in `ui/screens`, fixtures and
   helpers in `ui/resources`. Reuse `MainScreen`, `OnboardingScreen`, `CaptureScreen`, `ReviewScreen`,
   `AnalysisScreen`, `ExtractionScreen`, `NoResultScreen`, `PdfUploader`, `ImageUploader`,
   `ExtractionRowExpectations`, `AmountText`, `ReturnAssistantSkontoConfigurator`, `RetryRule`,
   `LightPortraitModeRule`.
4. **DI / async:** none in production. Test waits use UiAutomator `waitForExists`/`Until`, the existing
   page-object waits, or `SimpleIdlingResource` as in `ImportPdfImageTests`. No new `Thread.sleep`, and
   `OpenWithTest`'s `Thread.sleep(200)` + file-delete helper is not copied. `runBlocking` only for the
   `setAlwaysAttachSetting(true)` call, as in the existing tests.
5. **Strings:** every SDK text is asserted by resource id (`net.gini.android.capture.R.string.*`), never as
   a literal, so the tests pass in any device locale. The Xray texts are English, and no case names a
   language, so no `AppLocaleRule`/`@AppLocale` is used. Text belonging to the system picker (not the SDK)
   keeps the existing English/German fallbacks in `ImageUploader`/`CaptureScreen`.
6. **Quality gates:** `./gradlew bank-sdk:example-app:assembleDevExampleAppDebugAndroidTest` and
   `bank-sdk:example-app:ktlintCheck` are green. `bank-sdk:example-app:detekt` adds no new findings in
   androidTest (its existing `src/main` findings are known, see the PP-4163 spec). Jacoco/Sonar coverage
   does not apply to instrumented test code.

### Constraints (from the developer, 2026-12-10, binding for /gini-build)

**Setup**
- Work ONLY in `/Users/mahdiabolfazli/AndroidStudioProjects/gini-worktree-2`.
- `git status` must be clean apart from untracked files you did not make; never stage those.
- Branch: `PP-3509-QR-Upload-Open-With-UI-Automation`, created from `origin/PP-4163-Help-UI-Automation`
  (upstream tracking removed on purpose). #1054 merged on 2026-12-10, and `origin/release/bank-sdk-4.10.0`
  was merged in (fast-forward to `a0e93f1d3`), so the PR targets `release/bank-sdk-4.10.0` with no
  dependency.
- Where the CSV is unclear, read the live Xray cases in Jira (ginis.atlassian.net).
- Out of scope: camera QR scanning, Save Photos Locally, QR Education frequency/offline.

**Parallel lane (PP-3891, Instant Payment, runs in gini-worktree-1 at the same time)**
- This lane owns: `OpenWithTest`, `ImportPdfImageTests`, `NoResultsTests`, `NoResultsMockBackendTests`,
  `NoResultScreen`, `PdfUploader`, `ImageUploader` and every new QR test class.
- Don't touch `bank-sdk/example-app/src/main` at all, `uitestsupport/UiTestMockNetworkService.kt` in
  particular (PP-3891 owns it). If a case needs a mock-backend change, **stop and ask**.
- Shared page objects (`screens/`, `resources/`, `ExtractionScreen` in particular): additions only. Don't
  rename, reorder or change existing methods. Prefer NEW files (`QrUploadFixtures`, etc.) over adding to
  `ExtractionScreen`.
- New test assets get a `qr_` prefix.
- System photo picker: never select its views by resource id alone (the Mainline picker has none); extend
  `ImageUploader`'s content-description fallbacks. The Files app is "Dateien" in German
  (`CaptureScreen.clickFilesInEnglishOrGerman` / `clickFilesLabelled`).

**Test rules**
- Each test's KDoc names its Xray key(s). One key maps to exactly one test; one test may cover several
  keys. *Superseded on 2026-12-15 after review of PR #1059: the UI test code cites no ticket keys any
  more; the case → test map is `specs/ui-test-xray-map.md` and the tables in this spec.*
- Assert every expected result of the Xray case (extracted fields, No Results screen, error dialogs). Where
  the app differs from Xray, the test asserts what the app does and the spec records the difference.
- German texts in Xray: run with `AppLocaleRule`/`@AppLocale(GERMAN)` and resolve texts from `R.string`;
  never hard-code translations. (No case in this ticket has German texts.)
- Never `Thread.sleep` for app state. Wait on the UI (UiAutomator `Until` / idling resources).
- Start every test in portrait and leave the device in portrait.
- Test data only: the generated QR codes carry clearly fake test data (below). Never real invoices or real
  payees.

**Build and run**
- Gradle on JDK 17:
  `-Dorg.gradle.java.home=/Library/Java/JavaVirtualMachines/amazon-corretto-17.jdk/Contents/Home`. For
  `bs_build_and_upload.sh`, export `GRADLE_OPTS` with the same flag.
- Only one Gradle build at a time across the two lanes, where possible.
- BrowserStack (Pixel 9 + Pixel 10 Pro, Android 16) via `bs_build_and_upload.sh <Class…>`. Add a
  `bs_run_group_qr.sh`. Never print, echo or write `BS_USER`/`BS_KEY`.
- Green = both devices pass. Stop and report after 3 red rounds on the same test.

**Secrets**
- Never read `.env`/dotenv files, `local.properties`, `test.properties` or keystores. Never use 1Password.

**Finish**
- Self-review with `code-reviewer`, fix the real findings, re-run BrowserStack.
- Commit locally: `test(bank-sdk): <subject>` / body / `PP-3509`. **No** Co-Authored-By trailer.
- Don't push, open a PR or post to Jira (labels/comments) until the developer asks. Hand over: case → test
  table, BrowserStack build ids, Android-vs-Xray differences, not-automatable cases, open questions.

## Design

### Test fixtures (first task)

Decision 2026-12-10: the fixtures are **generated** with clearly fake test data. They ship as test-APK
assets (`src/androidTest/assets/`) and are copied onto the device by the test at run time. That matches
`NoResultsTests` (`PdfUploader.copyPdfToDownloads`) and `ImportPdfImageTests#test6`
(`ImageUploader.copyImageToGalleryWithMimeType`). `bs_build_and_upload.sh`'s upload-media list stays
unchanged. This differs from the ticket text ("add them to the BrowserStack custom file upload"), and the
PR description says so.

New generator `src/androidTest/scripts/fixtures/gen_qr_fixtures.py`, in the style of the existing
`gen_invoice_*.py`: module docstring explaining every fixture, PIL for the page, output into
`../../assets/`. It needs a QR library that is not installed today. Use `segno` (pure Python), and note
`pip install segno pillow` in the docstring. Each fixture is one A4 page at 150 dpi: the QR code centred,
with the caption "TESTDATEN - PP-3509 - keine echte Rechnung" underneath. The caption contains no IBAN,
amount or name, so OCR cannot produce a payment field: every extraction must come from the QR code. The
PDF variant is the same page saved with PIL as PDF. The picture variant is PNG (`image/png`).

| Asset (`qr_` prefix) | QR content | Expected (Xray) | Cases |
| --- | --- | --- | --- |
| `qr_valid_eur.pdf` / `.png` | GiroCode / EPC069-12 (`BCD`, version 002, UTF-8, SCT): BIC `BYLADEM1001`, recipient `Gini Testdaten GmbH`, IBAN `DE02120300000000202051` (the test IBAN the existing fixtures already use), amount `EUR12.34`, remittance `PP-3509 Testdaten` | extraction screen, 4 fields | PP-2675, PP-2678, PP-3265, PP-3266 |
| `qr_invalid.pdf` / `.png` | **Malformed payment QR** (decision 2026-12-10): `BCD` header and layout, but the IBAN check digits are wrong (`DE00120300000000202051`) and the recipient line is empty | No Results | PP-2677, PP-2679 |
| `qr_not_eur.pdf` / `.png` | Swiss QR bill (`SPC`, version 0200) in **CHF**: the Swiss IG sample IBAN `CH9300762011623852957` (built: a plain IBAN, because reference type NON does not allow the QR-IBAN `CH4431999123000889012` first planned), creditor `Gini Testdaten AG`, amount `12.34`, currency `CHF`, unstructured message `PP-3509 Testdaten` | extraction screen; `amountToPay` empty | PP-3204, PP-3205 |
| `qr_eps.pdf` / `.png` | `epspayment://eps.or.at/?transactionid=pp3509-testdaten` (the scheme `EPSPaymentParser` accepts) | No Results | PP-3274–PP-3277 |
| `qr_no_payment_data.pdf` / `.png` | plain text `PP-3509 Testdaten – kein Zahlungs-QR-Code` | No Results | PP-3214, PP-3215, PP-3268, PP-3269 |
| existing `test-pdf-no-results.pdf` / `image-no-result.png` | no QR, irrelevant content (already proven to end in No Results in `NoResultsTests`) | No Results | PP-3271, PP-3272 |

Validation step before writing the tests: run each fixture once against the real backend, through a
temporary local run of the new test with its assertions in place. Record the screen and the four field
values per fixture. If `qr_not_eur` (SPC/CHF) ends in No Results or in a CX (`crossBorderPayment`) list,
retry with a Czech `SPD*1.0` code in **CZK** (`CZ6508000000192000145399`, amount `12.34`, currency `CZK`,
message `PP-3509 Testdaten`). If neither gives the Xray result, the test asserts what the app does and the
difference is recorded (R19). (settled — was LOW: which non-EUR QR formats the backend extracts since PP-2732
is not verifiable from this repo; settled by the validation run, see Open questions.)

`QrUploadFixtures` (new, `ui/resources/QrUploadFixtures.kt`): `object` with the asset names and one
`data class QrPayment(iban, recipient, amount: BigDecimal?, purpose)` constant per payment
fixture (`VALID_EUR`, `NOT_EUR`, and as built `INVALID` for the observed invalid-QR result), plus `QrResultAssertions` (shared result checks). Its KDoc points at `gen_qr_fixtures.py`, and the values must match it.

### Tests

**New `ui/testcases/QrUploadTests.kt`.** Rules: `RetryRule` (order `Int.MIN_VALUE`),
`LightPortraitModeRule` (order `Int.MIN_VALUE + 1`), `activityScenarioRule<MainActivity>()`,
`GrantPermissionRule(CAMERA)`. Same structure as `ImportPdfImageTests`/`NoResultsTests`.

- PDF path: `PdfUploader().copyPdfToDownloads(context, asset)` → `mainScreen.clickPhotoPaymentButton()` →
  `onboardingScreen.clickSkipButtonIfPresent()` → `attachTransactionDocsWithoutAsking()` (a private copy of
  the `ImportPdfImageTests` helper) → `captureScreen.clickFilesButton()` →
  `captureScreen.clickFilesInEnglishOrGerman()` → `pdfUploader.uploadPdfFromFiles(asset)`.
- Picture path: `imageUploader.deleteOwnImagesExceptMimeType(context, "image/png")` +
  `copyImageToGalleryWithMimeType(context, asset, "image/png")`, so the fixture is the newest own picture →
  … → `captureScreen.clickPhotos()` → `uploadImageFromPhotos()` → `clickAddButton()`, inside the
  `reachedReview`/`dismissPicker()` try/finally from `ImportPdfImageTests#test6` →
  `reviewScreen.assertReviewTitleIsDisplayed()` → `waitForProcessButtonEnabled()` → `clickProcessButton()`.
- RA/Skonto off via `ReturnAssistantSkontoConfigurator.applyFeatureConfiguration(activityRule.scenario,
  false, false)` before Photo payment.
- Result helpers (private in the class): `assertExtractionsEqual(fixture)` uses `readAllExtractionRows()` +
  `ExtractionRowExpectations` for presence, and `extractionFieldValue` for the exact values (IBAN compared
  with spaces removed, amount through `AmountText.parse`). `assertImportNoResults()` waits with
  `waitForNoResultScreen(gc_title_no_results)` and asserts the title, `gc_noresults_enter_manually`, and the
  absence of `gc_noresults_retake_images`.
- About 10 tests, one per Xray key (PP-2675, 2677, 2678, 2679, 3204, 3205, 3214, 3215, 3274, 3275). That
  is above the usual 3–6, because the ticket's acceptance criterion is a named test per Xray case. Each test
  is ~5 lines over shared private helpers.

**New `ui/testcases/QrOpenWithTests.kt`.** Rules: `RetryRule`, `LightPortraitModeRule`. No activity rule:
`ActivityScenario.launch<MainActivity>(intent)` per test, as `OpenWithTest` does.

- Private `openWithMainActivity(asset, mime)`: `getAssetFileStorageUri(asset)` → `Intent(ACTION_VIEW)` with
  `setDataAndType` → `ActivityScenario.launch`. Then `GiniBank.giniTransactionDocs` attach setting is set to
  always-attach. It must be set after launch, because `giniTransactionDocs` exists only after the capture
  configuration (see the `ImportPdfImageTests` KDoc). Waiting for it is UI-based: as built it is set right after
  `ActivityScenario.launch` returns (`configureGiniBank()` runs synchronously in `onCreate`).
- No open-with idling resource registered (R18). The `ExtractionScreen`/`NoResultScreen`/`AnalysisScreen`
  UiAutomator waits carry the timing.
- As built: an opened picture goes straight to analysis (no Review screen, seen on BrowserStack), so
  `openWith` only waits for the Analysis screen.
- 8 tests, one per Xray key (PP-3265, 3266, 3268, 3269, 3271, 3272, 3276, 3277).

**KDoc cross-references only (no behaviour change):** no existing test is remapped. `OpenWithTest` and
`NoResultsTests` stay as they are.

**BrowserStack:** new `src/androidTest/scripts/bs_run_group_qr.sh` (copy of `bs_run_group_import.sh`)
running `QrUploadTests QrOpenWithTests`. Add one entry for it in `bs_run_all_groups.sh` (an addition) and
one row in `bs_build_and_upload.md`'s group table.

## Test plan

| Requirement | Test (class#method, `bank-sdk:example-app` androidTest) |
| --- | --- |
| R1, R2 | `QrUploadTests#test01_uploadValidQrPdf_showsExtractions` (PP-2675) |
| R4 | `QrUploadTests#test02_uploadInvalidQrPdf_showsExtractionsWithoutIbanAndRecipient` (PP-2677; see Android vs Xray) |
| R1, R3 | `QrUploadTests#test03_uploadValidQrPhoto_showsExtractions` (PP-2678) |
| R5 | `QrUploadTests#test04_uploadInvalidQrPhoto_showsExtractionsWithoutIbanAndRecipient` (PP-2679; see Android vs Xray) |
| R6 | `QrUploadTests#test05_uploadNotEurQrPdf_showsExtractionsWithoutAmount` (PP-3204) |
| R7 | `QrUploadTests#test06_uploadNotEurQrPhoto_showsExtractionsWithoutAmount` (PP-3205) |
| R8, R18 | `QrUploadTests#test07_uploadNoPaymentDataQrPdf_showsNoResults` (PP-3214) |
| R9 | `QrUploadTests#test08_uploadNoPaymentDataQrPng_showsNoResults` (PP-3215) |
| R10 | `QrUploadTests#test09_uploadEpsQrPdf_showsNoResults` (PP-3274) |
| R11 | `QrUploadTests#test10_uploadEpsQrPhoto_showsNoResults` (PP-3275) |
| R12, R13, R18 | `QrOpenWithTests#test01_openValidQrPdf_showsExtractions` (PP-3265) |
| R12, R14, R18 | `QrOpenWithTests#test02_openValidQrPicture_showsExtractions` (PP-3266) |
| R15, R18 | `QrOpenWithTests#test03_openNoPaymentDataQrPdf_showsNoResults` (PP-3268), `#test04_openNoPaymentDataQrPicture_showsNoResults` (PP-3269) |
| R16, R18 | `QrOpenWithTests#test05_openIrrelevantPdf_showsNoResults` (PP-3271), `#test06_openIrrelevantPicture_showsNoResults` (PP-3272) |
| R17, R18 | `QrOpenWithTests#test07_openEpsQrPdf_showsNoResults` (PP-3276), `#test08_openEpsQrPicture_showsNoResults` (PP-3277) |
| R19 | KDoc on each affected test + the "Android vs Xray" table filled in this spec at hand-over |

Stack: JUnit4, AndroidX Test (`ActivityScenario`, `activityScenarioRule`, `GrantPermissionRule`), Espresso
via the existing page objects, UiAutomator for system pickers and waits, run under the AndroidX Test
Orchestrator. Both classes are **new**, because extending `ImportPdfImageTests`/`OpenWithTest` would add 18
tests to classes another flow owns, and the developer prefers new files. Method names follow the
`testNN_` ordering of the neighbouring classes. If the validation run shows an EPS case reaching an
extraction screen, rename that method to say what it asserts. New helper `QrUploadFixtures` holds
constants only: no unit test (instrumented-test helper; there is no `src/test` for androidTest helpers).

Verification: BrowserStack via `bs_run_group_qr.sh` on Pixel 9 + Pixel 10 Pro (Android 16). Green = 18/18
on both devices. Plus `assembleDevExampleAppDebugAndroidTest` and `ktlintCheck`.

### Not tested
- System share sheet and "choose app" (Open with steps 3–5): Android system UI. The intent the share sheet
  sends is launched directly.
- The attach-to-transaction dialog in the upload cases: suppressed by decision (2026-12-10).
- The Review screen for PDF uploads: Android has none for PDFs (R19).
- That the extracted values match a *real* invoice: the fixtures are synthetic by design.
- Camera QR scanning, Save Photos Locally, QR Education frequency/offline: out of scope.

## Out of scope

- Any change to `bank-sdk/example-app/src/main`, the mock backend (`uitestsupport/`), `bank-sdk:sdk` or
  `capture-sdk`. If a case can only pass with one, stop and ask.
- Re-mapping or editing existing tests (`OpenWithTest`, `NoResultsTests`, `ImportPdfImageTests`) beyond
  additive KDoc.
- Pushing, opening the PR, and Jira labels (`android-automated`) / comments: only when the developer asks.
- Camera-based QR cases.

## Open questions

All settled by the BrowserStack validation rounds (2026-12-10, decision: settle via BrowserStack and
assert what the app does):

1. **Non-EUR:** the Swiss QR bill (SPC, CHF) is extracted from an uploaded or opened file and shown on
   the SEPA extraction list; `amountToPay` is dropped (PP-2732). The Czech fallback was not needed.
2. **EPS:** an EPS QR code (PDF and picture, upload and open with) ends on the No Results screen, as in
   Xray.
3. **Opened picture:** a picture opened with the app goes straight to analysis — no Review screen.

## Android vs Xray

| Xray | Xray expects | Android does | Test asserts |
| --- | --- | --- | --- |
| PP-2675, PP-2678, PP-3204, PP-3205, PP-3265, PP-3266 | field "Reference" filled | the QR code's remittance text is returned as `paymentPurpose`; `paymentReference` stays empty | `paymentPurpose` equals the fixture; `paymentReference` not asserted |
| PP-2677, PP-2679 | No Results screen for an invalid QR code | the Gini API drops the invalid IBAN and the empty recipient but returns amount, BIC and purpose, so the **extraction screen** opens with IBAN and recipient empty | extraction screen, `iban`/`paymentRecipient` empty, amount 12.34, purpose (`QrUploadFixtures.INVALID`); tests renamed `..._showsExtractionsWithoutIbanAndRecipient` |
| PP-2675, PP-3204 | Review screen + Process for a PDF | a PDF skips Review and goes to analysis | the result screen |
| PP-2675, PP-2678, PP-3204, PP-3205 | "Add an attachment…" dialog | suppressed (decision 2026-12-10) | not asserted |
| PP-3215, PP-3275 | Analysis screen | shown for about 0.6 s: the picture was uploaded while the Review screen was open | not asserted (cannot be caught reliably); the result screen is |
| PP-3265–PP-3277 | action list, share sheet, choose the app | Android system UI | the `ACTION_VIEW` Intent is sent to `MainActivity` directly |
| PP-3266, PP-3269, PP-3272, PP-3277 | (no Review step named) | an opened picture goes straight to analysis | Analysis screen, then the result |

## Implementation plan
- [x] 1. Fixture generator `src/androidTest/scripts/fixtures/gen_qr_fixtures.py` + the 10 `qr_*` assets in `src/androidTest/assets/` (R2–R17)
- [x] 2. `ui/resources/QrUploadFixtures.kt`: asset names + `VALID_EUR`/`NOT_EUR` expected values (R2, R3, R6, R7, R13, R14)
- [x] 3. `ui/testcases/QrUploadTests.kt`: 10 upload tests (R1–R11, R18, R19)
- [x] 4. `ui/testcases/QrOpenWithTests.kt`: 8 open-with tests (R12–R19)
- [x] 5. `scripts/bs_run_group_qr.sh` + entry in `bs_run_all_groups.sh` + row in `bs_build_and_upload.md`
- [x] 6. Gates: `assembleDevExampleAppDebugAndroidTest`, `ktlintCheck`, `detekt` (no new androidTest findings)
- [x] 7. BrowserStack validation round (settles Open questions 1–3), adjust assertions, fill the Android vs Xray table; green on Pixel 9 + Pixel 10 Pro
- [x] 8. `code-reviewer` self-review, fix real findings, BrowserStack re-run, local commit (no trailer)

## Result

- BrowserStack (`bs_run_group_qr.sh`, Pixel 9 + Pixel 10 Pro, Android 16):
  - round 1 `235aeeb93608e2bcc8280a5bffc08a276f357eeb`: validation round, 5/18 on each device (settled the open questions);
  - round 2 `e59a217e0af7aa158e9b973eaeb1390e56d924df`: 16/18 (the invalid QR opened the extraction screen);
  - round 3 `25843f1348fb0fa1cc15026b6917a05b045c20e9`: 18/18 on both devices;
  - round 4 `525801bb91f160b85a1c141fa3fd654017715830` (after the self-review fixes): 18/18 on both devices, no
    `RetryRule` retry in either device log.
- Gates: `assembleDevExampleAppDebugAndroidTest` and `ktlintCheck` green; `detekt` reports only the 15
  existing `src/main` issues.
- Self-review (`code-reviewer`): fixed — photo No Results tests could pass on a stale `qr_*.png`
  (`ImageUploader.deleteOwnImagesNameContaining`, an addition), class KDoc, spec drift. Not changed:
  `AnalysisScreen.waitForAnalysisScreen` may miss a short analysis on a **local** run with animations on
  (BrowserStack disables animations); not verified locally — no device was connected.
- Not automatable: none. Steps 3–5 of the Open with cases (system share sheet) are replaced by the Intent
  the share sheet sends.


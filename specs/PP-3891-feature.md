# PP-3891: [Android] UI Automation for the Xray Instant Payment Test Suite

Status: implemented
Ticket: https://ginis.atlassian.net/browse/PP-3891

## Problem

The 36 Xray cases in the "Instant Payment" folder are run by hand on every release. Each one uploads,
captures or imports a document and checks the `instantPayment` row on the example app's Extractions
screen (the "Transfer Summary" in Xray). The row should read `true`, `false` or blank, depending on
three things: whether the document's "Zur Ausführung als Echtzeitüberweisung bitte ankreuzen" box is
ticked, the document type (remittance slip, RA, Skonto, RA + Skonto, plain, imported), and the backend
"Instant Payment" client flag. PP-3004 also checks that the row is editable. The goal is to run these
cases as UI tests on BrowserStack.

What the client actually does (verified in this session, HIGH):
- `isInstantPaymentEnabled` reaches the client in `Configuration`
  (`capture-sdk/sdk/.../internal/network/Configuration.kt:13`), but the only reader is the Amplitude
  user property in `capture-sdk/sdk/.../GiniCaptureFragment.kt:181`. **The SDK never filters, sets or
  changes the `instantPayment` extraction.** Whether the extraction exists is the backend's decision.
- The RA and Skonto flows pass the original specific-extraction map through:
  `DigitalInvoiceScreenPresenter.kt:194` → `onPayInvoice(digitalInvoice.extractions, …)`, and
  `skonto/viewmodel/subintent/OpenExtractionsScreenSubIntent.kt` → `onPayInvoiceWithSkonto(skontoExtractionsHandler.getExtractions(), …)`.
  `CaptureFlowFragment.kt:455-478` forwards both maps unchanged.
- `bank-sdk/example-app/.../ui/ExtractionsActivity.kt:60-68` always shows an `instantPayment` row for
  SEPA results (key `instantPayment`, editable). If the key is missing, the row is added with value `""`.
  `sendTransferSummaryAndClose` sends `instantPayment.toBooleanStrictOrNull()`, so blank → `null`.
- `CxExtractionsFilter` removes `instantPayment` in CX mode (not part of this suite).

So the "Disabled" half of the matrix tests a backend rule. Only the real backend can show what it does
with a document. The mock backend can only show that the client renders and forwards whatever it
receives.

## Constraints (from the user — /gini-build MUST follow every line)

### Setup
- C1. Work ONLY in `/Users/mahdiabolfazli/AndroidStudioProjects/gini-worktree-1`.
- C2. `git status` must be clean apart from untracked files you did not make; never stage those.
- C3. Branch: on 2026-12-10, PR #1054 (`PP-4163-Help-UI-Automation` → `release/bank-sdk-4.10.0`) was
  still **OPEN**. Check again at build start:
  - If merged: `git fetch origin && git checkout -b PP-3891-Instant-Payment-UI-Automation origin/release/bank-sdk-4.10.0`.
  - If not merged: `git fetch origin && git checkout -b PP-3891-Instant-Payment-UI-Automation origin/PP-4163-Help-UI-Automation`,
    note "Depends on #1054" for the PR description, and merge `origin/release/bank-sdk-4.10.0` in once
    #1054 is merged.
  - PR #1042 (PP-3916, the ticket's prerequisite) has been merged since 2026-12-08, so its mock and
    fixtures are on the base.
- C4. The case list with steps is `~/Desktop/pp-xray-cleanup/tickets/ticket2_instant_payment_36.csv`.
  Where the CSV is unclear, read the live Xray case in Jira (ginis.atlassian.net).

### Parallel lane (PP-3509 runs at the same time in gini-worktree-2)
- C5. PP-3509 owns `OpenWithTest`, `ImportPdfImageTests`, `NoResultsTests`, `NoResultsMockBackendTests`,
  `NoResultScreen`, `PdfUploader`, `ImageUploader` and any new QR test class. **Do not edit them.**
  Calling their existing public methods (e.g. through `WarningBottomSheetTestBase`) is fine. If you
  need a helper they keep private (e.g. `OpenWithTest.launchActivityForOpenWith`), write your own in a
  new file.
- C6. This lane owns every change to `bank-sdk/example-app/src/main/.../uitestsupport/UiTestMockNetworkService.kt`
  **and** `.../uitestsupport/UiTestMockBackend.kt` (the user confirmed both). Both are in `src/main`:
  treat them as production code. Real, working code only, no stubs or placeholders. The real (non-UI-test)
  app path must behave exactly as before. Implement only the change approved in "Design → Mock backend
  change" below, and have `code-reviewer` review it before commit.
- C7. Shared page objects (`ui/screens/`, `ui/resources/`, `ExtractionScreen` in particular): additions
  only. Don't rename, reorder or change existing methods. That covers `WarningBottomSheetTestBase.armMockBackend`
  too: don't add parameters to it, arm the mock from a new helper instead. Prefer NEW files
  (`InstantPaymentFixtures`, an `InstantPaymentScreen` page object, `InstantPaymentTestBase`) over
  editing shared ones.
- C8. New test assets get an `instant_payment_` prefix.

### Test rules
- C9. Each test's KDoc names its Xray key(s). One Xray key maps to exactly one test; a test may cover
  several keys.
- C10. Assert every expected result of the Xray case. Where the app differs from Xray, the test asserts
  what the app does, and the spec's "Android vs Xray differences" table records it (case, Xray text,
  actual behaviour).
- C11. Xray texts in German: run with `AppLocaleRule`/`@AppLocale(GERMAN)` and resolve texts from
  `R.string`, never hard-code translations. (This suite asserts extraction keys and raw values only,
  which the example app does not localise, so no locale rule is expected. If a test needs an SDK text,
  this rule applies.)
- C12. Never `Thread.sleep` for app state; wait on the UI (UiAutomator `Until` / idling resources).
- C13. Start every test in portrait and leave the device in portrait (`LightPortraitModeRule`,
  `order = Int.MIN_VALUE + 1`).

### Build and run
- C14. Run Gradle on JDK 17: `-Dorg.gradle.java.home=/Library/Java/JavaVirtualMachines/amazon-corretto-17.jdk/Contents/Home`.
  For `bs_build_and_upload.sh`, export `GRADLE_OPTS` with the same flag.
- C15. Where possible, run only one Gradle build at a time across the two lanes.
- C16. BrowserStack (Google Pixel 9 + Google Pixel 10 Pro, Android 16) via
  `bank-sdk/example-app/src/androidTest/scripts/bs_build_and_upload.sh <Class…>`. Add
  `bs_run_group_instantpayment.sh` modelled on `bs_run_group_skontora.sh`. Never print, echo or write
  `BS_USER`/`BS_KEY`.
- C17. Green = both devices pass. Stop and report after 3 red rounds on the same test.

### Secrets
- C18. Never read `.env`/dotenv files, `local.properties`, `test.properties` or keystores; never use 1Password.

### Finish
- C19. Self-review with `code-reviewer`, fix real findings, re-run BrowserStack.
- C20. Commit locally as `test(bank-sdk): <subject>` / body / `PP-3891`, with **no** `Co-Authored-By`
  trailer.
- C21. Don't push, open a PR or post to Jira until the user asks. Hand over: a case → test table,
  BrowserStack build ids, Android-vs-Xray differences, not-automatable cases, open questions.

### Decisions from the clarifying questions (2026-12-10)
- D1. **Route: real backend wherever possible.** The mock backend covers what the real backend can't
  drive: the Disabled half (a server flag can't be flipped from the device) and any Enabled cell whose
  document doesn't extract as needed (see Phase 0).
- D2. **The absent-checkbox value is decided by the real backend**, not by Xray. Phase 0 records
  whether the backend sends `instantPayment=false` or leaves the key out for a document without the box,
  and the tests and the mock's "absent" payload follow that result.
- D3. **Assets:** the user put mocked, publishable invoices in `~/Desktop/pp-xray-cleanup/instant-payment-invoices/`.
  Use only the invoice images/PDFs in its subfolders and the remittance-slip files at its root that are
  listed under "Candidate assets". The folder also holds unrelated personal and office files (CV,
  handover docs, decks, videos, xlsx). Never open, copy or publish those.
- D4. The mock files (`UiTestMockBackend.kt`, `UiTestMockNetworkService.kt`) are owned by this lane.

## Requirements

R1 (MUST, entry): Given the example app on the main screen in portrait, when a test uploads a fixture
(Files → photo picker or PDF picker), captures a photo, or opens a document via "Open with" (ACTION_VIEW
to `MainActivity`), then the flow reaches the Extractions screen (`ExtractionScreen.assertExtractionScreenIsDisplayed()`
is true). For RA documents that means after the RA onboarding and "Proceed" on the RA screen, and for
Skonto documents after "Proceed" on the Skonto screen.

R2 (MUST, happy): Given the real backend and a document from Phase 0 that extracts `instantPayment = "true"`,
when the flow reaches the Extractions screen, then the `instantPayment` row's value is exactly `true`
and the row is editable. Covers PP-1975, PP-3005, PP-3008, PP-3011, PP-3014, PP-3021.

R3 (MUST, happy): Given the real backend and a document from Phase 0 that extracts `instantPayment = "false"`
(box present, not ticked), then the row's value is exactly `false` and the row is editable. Covers
PP-1976, PP-3006, PP-3009, PP-3012, PP-3015, PP-3022.

R4 (MUST, happy): Given the real backend and a document without the instant-payment box, then the
row shows what Phase 0 recorded for such documents (`false` or blank). The value is per document type,
since the backend may treat RA, Skonto and plain documents differently. Covers PP-1962, PP-1965,
PP-1968, PP-1971, PP-1977, PP-3007, PP-3010, PP-3013, PP-3016, PP-3017, PP-3023. Where this differs
from the Xray text (Xray contradicts itself: PP-1977 says blank, PP-3007 says `false` for the same
document), the case goes into "Android vs Xray differences".

R5 (MUST, happy): Given the mock backend armed with `instantPaymentEnabled = false` and an analysis
result without an `instantPayment` extraction (what the backend sends when the flag is off; see
Open question Q2), then the row is blank and editable. Covers PP-3024 … PP-3033, PP-3036, PP-3037,
with the document type set by the scenario (INVOICE / RETURN_ASSISTANT / SKONTO /
SKONTO_RETURN_ASSISTANT) and entry by upload or "Open with". The class KDoc and the handover state that
these tests check how the client renders an absent extraction, not the backend gate.

R6 (MUST, happy): Given the Extractions screen with an `instantPayment` row (PP-3004), when the test
replaces the value (`true` → `false`, or blank → `true`) through `ExtractionScreen.replaceExtractionFieldValue`,
then the row shows the new value.
R6a (SHOULD, happy): On the mock route, after "transfer summary" is tapped, `UiTestMockBackend.lastFeedbackExtractionValues["instantPayment"]`
equals the edited value. A blank row must not put the key in the feedback (`GiniCapture.java:255`).

R7 (MUST, error): Given a real-backend test whose document doesn't produce the expected shape (no
`lineItems` for an RA case, no `skontoDiscounts` for a Skonto case, or a missing `instantPayment` key
where Phase 0 saw one), then the test fails with a message naming the document and listing the visible
rows (`ExtractionScreen.readAllExtractionRows()`). This separates an API change from an SDK
regression. It must never pass or skip silently.

R8 (MUST, error): Given a mock test, when the SDK opens a screen other than the expected one (e.g. the
Skonto screen instead of RA), then the test fails with the visible text of that screen (precedent:
`SkontoReturnAssistantMockBackendTests.openReturnAssistant`).

R9 (MUST, async): Analysis is asynchronous. Every wait for the Analysis → RA/Skonto/Extractions
transition uses the existing `idlingResource.waitForIdle()` and UiAutomator `Until` waits in the page
objects. A wait that times out fails with the visible text. No `Thread.sleep`.

R10 (MUST, entry): Given the mock change, when the app runs without an armed mock (every normal run),
then `ConfigurationViewModel` uses the real network service exactly as before and no new code path
runs. The default values of every new mock field are the ones existing tests see today (no
`instantPayment` extraction, `isInstantPaymentEnabled = false`).

## Phase 0 — real-backend probe (first build step, before any test is written)

1. Copy the candidate assets (below) into `bank-sdk/example-app/src/androidTest/assets/` with
   `instant_payment_` names. Downscale the PNGs over 2 MB to about 1600 px on the long edge as JPEG
   (`sips`), so the test APK stays small. Keep every PDF as is.
2. Write a temporary probe class `InstantPaymentProbeTests` (real backend): one test per asset that
   reaches the Extractions screen (through RA/Skonto as needed) and writes `readAllExtractionRows()`,
   plus which screens appeared (RA? Skonto?), to logcat under the tag `PP3891Probe`. Run it on
   BrowserStack (one build, both devices) and read the device logs. **Delete the probe class before
   committing**; it never ships.
3. Record the results in this spec under "Phase 0 results" (asset → instantPayment value or absent,
   RA yes/no, Skonto yes/no), and finalise the route table. A cell with no matching asset falls back
   to the mock route. A case that neither route can drive is "not automatable", with the reason.
4. **Checkpoint:** show the user the final route table and the differences found, and wait for their
   OK before writing the tests.

Phase 0 also answers D2 (absent box → `false` or missing key). It also shows whether the example app's
real backend client has Instant Payment enabled: if the marked remittance slip comes back `true`, it is
enabled. If it comes back absent or blank, the client has the feature off and every "Enabled" cell
moves to the mock. Report that to the user before going on.

### Candidate assets (root: `~/Desktop/pp-xray-cleanup/instant-payment-invoices/`)

| Cell | Candidate (source) | Proposed asset name |
|---|---|---|
| Remittance slip, box ticked | `active-instant-payment-remslips.pdf` (BARTH GmbH slip; the same slip as the iOS fixture, where the backend returns `true` + `docType=RemittanceSlip`) | `instant_payment_remslip_true.pdf` |
| Remittance slip, box empty | `remslip-not active.png` (Hilcona slip, box present and empty); alt. `remslip_ip_4-not-active.png` | `instant_payment_remslip_false.jpeg` |
| Remittance slip / plain, no box | `NO INSTANT PAYMENT in Embedded invoice/2a038250-….jpg` (Wish/Klarna slip without the box; it also has 3 line items, so it may open RA); plain fallback: existing `sepa_invoice.pdf` | `instant_payment_ra_absent.jpeg` |
| RA, ticked | `Instant payment TRUE- …/RA + instantPayment.png` | `instant_payment_ra_true.jpeg` |
| RA, empty | `Instant payment FALSE - …/RA + instantPayment - FALSE.png` | `instant_payment_ra_false.jpeg` |
| RA, no box | `NO INSTANT PAYMENT …/RA+ giftcard-addon.jpg` | `instant_payment_ra_giftcard_absent.jpeg` |
| Skonto, ticked | `Skonto invoices/Skonto + remsplis with instant payment Active.png` | `instant_payment_skonto_true.jpeg` |
| Skonto, empty / no box | `Skonto invoices/Skonto + EPC NO instant payment QRcode.png` (EPC QR, no slip: probe decides false vs absent); no box: existing `skonto_valid.jpeg` | `instant_payment_skonto_qr_no_ip.jpeg` |
| RA + Skonto, ticked | `Instant payment TRUE- …/RA + Valid Skonto invoice + instant payment.pdf` | `instant_payment_ra_skonto_true.pdf` |
| RA + Skonto, empty | `Instant payment FALSE - …/RA+Skonto-instant-payment-FALSE.png` | `instant_payment_ra_skonto_false.jpeg` |
| RA + Skonto, no box | `NO INSTANT PAYMENT …/RA+ giftcard-addon+Skonto.pdf` | `instant_payment_ra_skonto_absent.pdf` |

Known risk (confidence: LOW — the probe confirms): the RA + Skonto documents print Skonto dates in
2024/2025, and the API drops an expired Skonto (see `SkontoFixtures` KDoc). If the probe shows no
`skontoDiscounts`, the RA + Skonto and Skonto cells take the mock route, and the spec records the
missing claimable document as an open question. Copy only the files Phase 0 actually needs into the
repo; drop unused candidates before committing.

## Route table (tentative; finalised in Phase 0)

R = real backend (`InstantPaymentTests`), M = mock backend (`InstantPaymentMockBackendTests`).
"Expected (Xray)" is copied from the CSV; "Assert" is what the test checks after Phase 0.

| Xray | Doc type | Flag | IP on doc | Entry | Expected (Xray) | Route | Planned test |
|---|---|---|---|---|---|---|---|
| PP-1975, PP-3005 | Remittance slip | on | true | upload | true | R | `test01_remittanceSlip_ticked_showsTrue` |
| PP-1976, PP-3006 | Remittance slip | on | false | upload | false | R | `test02_remittanceSlip_unticked_showsFalse` |
| PP-1962, PP-1977, PP-3007 | Remittance slip | on | no box | upload | blank (1962, 1977) / false (3007) | R | `test03_remittanceSlip_withoutBox` |
| PP-3017 | Plain (no RA/Skonto) | on | no box | upload | false | R | `test04_plainInvoice_withoutBox` |
| PP-3008 | RA | on | true | upload | true | R | `test05_returnAssistant_ticked_showsTrue` |
| PP-3009 | RA | on | false | upload | false | R | `test06_returnAssistant_unticked_showsFalse` |
| PP-1965, PP-3010 | RA | on | no box | upload | blank (1965) / false (3010) | R | `test07_returnAssistant_withoutBox` |
| PP-3011 | Skonto | on | true | upload | true | R (M if no Skonto) | `test08_skonto_ticked_showsTrue` |
| PP-3012 | Skonto | on | false | upload | false | R / M | `test09_skonto_unticked_showsFalse` |
| PP-1968, PP-3013 | Skonto | on | no box | upload | blank (1968) / false (3013) | R / M | `test10_skonto_withoutBox` |
| PP-3014 | RA + Skonto | on | true | PDF upload | true | R / M | `test11_raSkonto_ticked_showsTrue` |
| PP-3015 | RA + Skonto | on | false | upload | false | R / M | `test12_raSkonto_unticked_showsFalse` |
| PP-1971, PP-3016 | RA + Skonto | on | no box | PDF upload | blank (1971) / false (3016) | R / M | `test13_raSkonto_withoutBox` |
| PP-3021 | Imported | on | true | Open with | true | R | `test14_openWith_ticked_showsTrue` |
| PP-3022 | Imported | on | false | Open with | false | R | `test15_openWith_unticked_showsFalse` |
| PP-3023 | Imported | on | no box | Open with | blank | R | `test16_openWith_withoutBox` |
| PP-3004 | any | on | true | upload | row editable | R | `test17_instantPaymentRow_isEditable` |
| PP-3024, PP-3032 | Remittance slip / plain, IP present | off | — | upload | blank | M (INVOICE) | `test01_disabled_invoice_showsBlank` |
| PP-3025, PP-3033 | Remittance slip / plain, no IP | off | — | upload | blank | M (INVOICE) | covered by `test01` (same payload) |
| PP-3026, PP-3029 | RA | off | — | upload | blank | M (RETURN_ASSISTANT) | `test02_disabled_returnAssistant_showsBlank` |
| PP-3027, PP-3028 | Skonto | off | — | upload | blank | M (SKONTO) | `test03_disabled_skonto_showsBlank` |
| PP-3030, PP-3031 | RA + Skonto | off | — | upload | blank | M (SKONTO_RETURN_ASSISTANT) | `test04_disabled_raSkonto_showsBlank` |
| PP-3036, PP-3037 | Imported | off | — | Open with | blank | M (INVOICE) | `test05_disabled_openWith_showsBlank` |
| (R6a, SHOULD) | — | on | true | upload | feedback carries edit | M | `test06_editedValue_isSentInTransferSummary` |

Notes on the Disabled rows: with the flag off, "IP present on the document" and "IP not present" lead to
the same backend response (no extraction; Q2). That is why pairs of keys share one test. The test KDoc
says that the document-side variation is not observable on the client.

"Take photo" in Xray: the tests upload the document through the Files button rather than the camera.
On BrowserStack the camera only sees the device rack (`WarningBottomSheetTestBase.takePhotoAndProcess`
KDoc), so a photo can't carry a specific document. Recorded as a difference for every "Take photo" case.

## Affected modules

- `bank-sdk:example-app`. Only module touched.
  - `src/main/java/net/gini/android/bank/sdk/exampleapp/uitestsupport/UiTestMockBackend.kt` (additive)
  - `src/main/java/net/gini/android/bank/sdk/exampleapp/uitestsupport/UiTestMockNetworkService.kt` (additive)
  - `src/androidTest/...`: new test classes, page object and fixtures; new assets; a new BrowserStack script.
- No change to `bank-sdk:sdk`, `capture-sdk:*` or the API libraries.

## Public API impact

None. `bank-sdk:example-app` isn't published and has no `api/*.api` dump. The mock types are
public in the example app only so the androidTest source set can reach them (existing precedent:
`UiTestMockFraudData`, `UiTestMockSkontoData`). No SDK `apiCheck` is affected.

## Technical conventions

1. **Language:** Kotlin. New mock types follow the existing file: top-level declarations used by tests
   are public (androidTest needs them), helpers are `private`/`internal`. No Java is touched.
2. **UI:** none. No layouts, Compose or resources are added to `src/main`.
3. **Architecture:** none in production. Tests follow the existing page-object pattern
   (`ui/screens/*` + `ui/resources/*` + `ui/testcases/*`) and the mock-scenario pattern described in the
   `UiTestMockBackend` KDoc ("Add a case to UiTestMockScenario and give it a payload").
4. **DI / async:** the example app uses Hilt (allowed there). The mock is wired in
   `ConfigurationViewModel.kt:126-129` through `UiTestMockBackend.isArmed`. No change to the wiring.
   The mock delivers on the main thread as today.
5. **Strings:** no new string resources. Tests compare extraction keys and raw values (`true`/`false`/`""`),
   which `ExtractionsActivity` shows unlocalised.
6. **Quality gates:** `./gradlew bank-sdk:example-app:ktlintCheck` and `bank-sdk:example-app:detekt`
   (both on JDK 17) must be clean for the touched files. Also compile the test APK
   (`assembleDevExampleAppDebugAndroidTest`, the variant `bs_build_and_upload.sh` builds; check the
   script). Jacoco/Sonar don't apply to androidTest code. `src/main` changes are exercised only by the new
   instrumented tests; there is no unit-test source set for `uitestsupport/`, so no unit test is added
   (precedent: PP-3916 added scenarios without unit tests).

## Design

### Mock backend change (src/main — for the user's review before implementation)

All additions. Every default keeps today's behaviour, and nothing runs unless a test arms the mock.

`UiTestMockBackend.kt`
- New enum, appended at the end of the file:
  ```kotlin
  /**
   * What the mocked backend returns as the `instantPayment` extraction. ABSENT leaves the key out,
   * like a backend whose Instant Payment flag is off or a document without the box (PP-3891).
   */
  enum class UiTestMockInstantPayment(val extractionValue: String?) {
      TRUE("true"), FALSE("false"), ABSENT(null)
  }
  ```
- `UiTestMockBackend`: new `@Volatile var instantPayment: UiTestMockInstantPayment = UiTestMockInstantPayment.ABSENT`.
  `arm(...)` gets a new **last** parameter `instantPayment: UiTestMockInstantPayment = UiTestMockInstantPayment.ABSENT`
  and assigns it. `disarm()` resets it to `ABSENT`. `networkService()` passes it on.
- `UiTestMockClientConfiguration`: new **last** property `val instantPaymentEnabled: Boolean = false`,
  plus one KDoc sentence (it is the server-side flag; on the client it only feeds the analytics user
  property).
- `UiTestMockScenario`: three new entries appended after `SKONTO_RETURN_ASSISTANT_CASH_TODAY`, each with KDoc:
  - `RETURN_ASSISTANT`: the invoice plus two `lineItems` that add up to the amount to pay, no Skonto. Opens RA.
  - `SKONTO`: the invoice plus a claimable `skontoDiscounts` (14 days, Unspecified), no line items.
    Opens the Skonto screen.
  - `SKONTO_RETURN_ASSISTANT`: both of the above (claimable). Opens RA with the Skonto row.

`UiTestMockNetworkService.kt`
- Constructor: new last parameter `instantPayment: UiTestMockInstantPayment = UiTestMockInstantPayment.ABSENT`.
- `getConfiguration`: `isInstantPaymentEnabled = clientConfiguration.instantPaymentEnabled`
  (replaces the hard-coded `false` at line 123; the default `false` keeps it identical).
- `invoiceExtractions()`: after the four base fields, if `instantPayment.extractionValue != null` add
  `"instantPayment" to extraction("instantPayment", value, "text")`. The entity is `text`, the shape the
  real backend sends (verified in the iOS fixture
  `result_Gini_invoice_example_instant_payment_remslips.json`: `{"entity":"text","value":"true"}`).
  Fraud scenarios are unchanged (`fraudInvoiceExtractions` doesn't read it).
- `compoundExtractions()`: add the three scenarios. `RETURN_ASSISTANT` → the two-line-item `lineItems`
  already built for `SKONTO_RETURN_ASSISTANT_*` (extract that block into a private `twoLineItems()` and
  reuse it, without changing its values). `SKONTO` → `skontoDiscounts()` with its defaults (claimable).
  `SKONTO_RETURN_ASSISTANT` → `twoLineItems()` + `skontoDiscounts()`.
- The exhaustive `when`s `isCreditNote` and `isFraudScenario` list the three new entries under `false`.
  `skontoTerms()` stays as is (its `else` branch covers them, and they don't call it).

Real app path: `UiTestMockBackend.scenario` stays `null` in a normal run, so `ConfigurationViewModel`
never builds a `UiTestMockNetworkService` and none of this runs (R10).

Order: implement the mock change, run `code-reviewer` on it (C6), then build the mock tests on it.

### Test code (src/androidTest, all new files unless stated)

- `ui/resources/InstantPaymentFixtures.kt`: `object InstantPaymentFixtures` with the asset-name
  constants Phase 0 keeps, the value each one extracts (from Phase 0), and KDoc per asset (source
  document, what is printed, why it was picked).
- `ui/screens/InstantPaymentScreen.kt`: a small page object on top of `ExtractionScreen` (reused, not
  modified): `instantPaymentRow(): ExtractionScreen.ExtractionRow?` (from `readAllExtractionRows()["instantPayment"]`)
  and `assertInstantPayment(expected: String, document: String)`. The assert checks that the row exists,
  that its value equals `expected`, and that `isEditable` is true. On failure it lists every row (R7).
- `ui/resources/InstantPaymentOpenWith.kt`: the "Open with" entry. It builds an `ACTION_VIEW` intent
  for `MainActivity` with a content URI of the asset, copied the way `OpenWithTest` does (read it; don't
  edit it), and handles the open-with idling resource like `OpenWithTest.resetIdlingResourceForOpenWith`.
  (confidence: LOW — how `OpenWithTest` exposes the asset as a URI was not read in detail; the builder
  reads `OpenWithTest.kt:186-210` first.)
- `ui/testcases/InstantPaymentTestBase.kt`: `abstract class InstantPaymentTestBase : WarningBottomSheetTestBase()`.
  It adds `LightPortraitModeRule` and the helpers:
  `armInstantPaymentMock(scenario, instantPaymentEnabled, instantPayment)`, which calls `UiTestMockBackend.arm`
  directly so `armMockBackend` stays untouched;
  `reachExtractionsViaReturnAssistant()` (RA onboarding → `digitalInvoiceScreen.clickProceedButton()`);
  `reachExtractionsViaSkonto()` (`SkontoScreen().clickProceedButton()`).
  `configureReturnAssistantAndSkonto(true, true)` comes from the base class. Teardown disarming is
  already in the base class.
- `ui/testcases/InstantPaymentTests.kt`: the real-backend tests from the route table, one `@Test` per row.
  KDoc per test names its Xray keys and any Android-vs-Xray difference; the class KDoc holds the full
  table (precedent: `SkontoReturnAssistantMockBackendTests`).
- `ui/testcases/InstantPaymentMockBackendTests.kt`: the mock tests from the route table, plus any
  Enabled cell Phase 0 moves to the mock.
- `src/androidTest/scripts/bs_run_group_instantpayment.sh`: runs both classes, with a header explaining
  which class uses which backend (modelled on `bs_run_group_skontora.sh`).

Explicit test methods instead of one JUnit `Parameterized` class (the ticket prefers parametrised).
Every Xray key still has to sit in a test's KDoc (C9), and BrowserStack runs and the 3-strikes rule (C17)
filter by `Class#method`. A shared private helper `assertCase(asset, entry, flow, expected)` keeps
each test to about 3 lines, which gives most of the benefit of a parametrised class.

## Test plan

| Requirement | Test(s) | Stack |
|---|---|---|
| R1 | every test (entry + `assertExtractionScreenIsDisplayed`) | Espresso + UiAutomator, `activityScenarioRule<MainActivity>` |
| R2 | `InstantPaymentTests.test01/05/08/11/14` | as above, real backend |
| R3 | `InstantPaymentTests.test02/06/09/12/15` | real backend |
| R4 | `InstantPaymentTests.test03/04/07/10/13/16` | real backend |
| R5 | `InstantPaymentMockBackendTests.test01…05` | mock backend |
| R6 | `InstantPaymentTests.test17` | real backend |
| R6a | `InstantPaymentMockBackendTests.test06` | mock backend, `UiTestMockBackend.lastFeedbackExtractionValues` |
| R7 | failure message in `InstantPaymentScreen.assertInstantPayment`; proven by the probe run | — |
| R8 | failure message in the base helpers (`describeVisibleText()`) | — |
| R9 | idling resource + `Until` waits in reused page objects; reviewed by `code-reviewer` | — |
| R10 | existing mock suites (`FraudFeedbackTests`, `SkontoReturnAssistantMockBackendTests`, `CreditNoteMockBackendTests`) re-run green on BrowserStack after the mock change, plus `code-reviewer` | — |

Counts: `InstantPaymentTests` about 17 tests, `InstantPaymentMockBackendTests` about 6 (up to about 12
if Phase 0 moves Enabled cells to the mock). That is more than a focused class usually has because the
Xray matrix asks for it: each test is one cell of the matrix, and keys that share a cell share a test.
Both classes are new; there is no neighbouring Instant Payment class to extend. Shared helpers go in
`InstantPaymentTestBase`.

BrowserStack: `bs_run_group_instantpayment.sh` for the two new classes. After the mock change, also
run `bs_build_and_upload.sh FraudFeedbackTests SkontoReturnAssistantMockBackendTests CreditNoteMockBackendTests`
once as a regression check on the mock.

### Not tested
- **The backend's Instant Payment gate** (Disabled cases). The flag can't be flipped from the device, and
  the client doesn't read it for display. The mock tests prove only how the client handles an absent
  extraction. Left to backend tests / manual QA with a disabled client.
- **Camera capture of a specific document.** BrowserStack cameras see the rack; the upload route is used
  instead.
- **The Amplitude `InstantPaymentEnabled` user property.** Checked in Amplitude, out of this suite
  (the ticket already excludes the analytics cases).
- **CX mode removing `instantPayment`.** Covered by the unit test `CxExtractionsFilterTest`; not part of this folder.
- No unit tests for the `uitestsupport` additions (no unit-test precedent for that package). They
  are exercised by the instrumented suites above.

## Android vs Xray differences (filled during the build)

Known before the build:
- All "Take photo" cases: uploaded through Files instead of the camera (see above).
- PP-1977 vs PP-3007 (and the pairs 1965/3010, 1968/3013, 1971/3016): Xray expects blank in one case and
  `false` in the other for the same document. The test asserts what the real backend returns in Phase 0,
  and the case that disagrees is listed here.
- Disabled cases PP-3024 … PP-3037: the client shows blank only because the backend sends no
  extraction; the tests can't check the backend side.

| Case | Xray text | Actual Android behaviour |
|---|---|---|
| PP-1962, PP-1977 | remittance slip without the box → instant payment field blank | `false` (`test03_remittanceSlip_withoutBox_showsFalse`) |
| PP-1965 | RA invoice without the box → blank | `false` (`test07_returnAssistant_withoutBox_showsFalse`) |
| PP-1968 | Skonto invoice without the box → blank | `false` (`test10_skonto_withoutBox_showsFalse`) |
| PP-1971 | RA + Skonto invoice without the box → blank | `false` (`test12_returnAssistantSkonto_withoutBox_showsFalse`) |
| PP-3023 | imported document without the box → blank | `false` (`test15_openWith_withoutBox_showsFalse`) |
| all "Take photo" cases | capture with the camera | uploaded through Files; BrowserStack's camera sees the rack |
| PP-3011, PP-3012, PP-3014 (sometimes) | Skonto screen, then Transfer Summary | the "discount period has expired" dialog comes first (the documents print 2024/2025 dates); dismissed by the test |
| PP-3011 | Skonto invoice with the box ticked → `true` | QA's ticked-box Skonto slip extracts `false`; the test uses a Skonto invoice whose EPC QR code requests an instant transfer |
| PP-3014, PP-1971/PP-3016 | RA + Skonto: the Return Assistant opens | the API returns valid `lineItems` for these documents only sometimes; the SDK then opens the Skonto screen. The tests accept either route |
| PP-3024 … PP-3037 (disabled) | flag off → blank | blank and editable, key not sent — proven against the mock only; the backend gate itself is untested (Q2) |

Not automatable: **PP-3015** (RA + Skonto, box empty) — no committed document with an empty box is read by
the API as RA + Skonto; the user declined a mock substitute.

## Phase 0 results (2026-12-10)

Real backend, devExampleApp client. Builds `8c53a7ecaa296d740af22ad7c4ae62b3119d02ee` (round 1) and
`ea9bc0e2633bd818ca61c07372281a2e26c2dff9` (round 2); Pixel 9 and Pixel 10 Pro gave the same values.
"Flow" lists the screens between analysis and Extractions.

| Asset | instantPayment | Flow | Notes |
|---|---|---|---|
| `instant_payment_remslip_true.pdf` | `true` | — | BARTH slip, box ticked. **The client has Instant Payment enabled.** |
| `instant_payment_remslip_false.jpeg` | `false` | — | Hilcona slip, box present and empty |
| `instant_payment_remslip_false_alt.jpeg` | `false` | — | second empty-box slip; not needed |
| `instant_payment_remslip_absent.jpeg` | `false` | — | the slip cropped from the Wish/Klarna invoice: no box, no line items |
| `test_image.jpeg` (existing) | `false` | — | plain invoice, no box |
| `invoice_no_due_date.jpeg` (existing) | `false` | — | plain invoice; not needed |
| `instant_payment_ra_true.jpeg` | `true` | RA (no Skonto row) | |
| `instant_payment_ra_false.jpeg` | `false` | RA (no Skonto row) | |
| `instant_payment_ra_absent.jpeg` | `false` | RA (no Skonto row) | full Wish/Klarna invoice, slip without box |
| `instant_payment_ra_giftcard_absent.jpeg` | `false` | RA (no Skonto row) | not needed |
| `instant_payment_skonto_qr_ip.jpeg` | `true` | expired-Skonto dialog → Skonto | the instant flag comes from the EPC QR code, not a slip box |
| `instant_payment_skonto_qr_no_ip.jpeg` | `false` | expired-Skonto dialog → Skonto | EPC QR without instant payment |
| `instant_payment_skonto_true.jpeg` | **`false`** | expired-Skonto dialog → Skonto | box ticked, but the API extracts `false`; unusable for "true" |
| `skonto_valid.jpeg` (existing) | `false` | Skonto | no box, claimable (2028) |
| `instant_payment_ra_skonto_true.pdf` | `true` | **unstable**: round 1 RA with Skonto row, round 2 expired-Skonto dialog → Skonto | the API returns valid `lineItems` only sometimes |
| `instant_payment_ra_skonto_false.jpeg` | `false` | RA, **no** Skonto row | no Skonto extracted, so it is RA only |
| `instant_payment_ra_skonto_absent.pdf` | `false` | RA with Skonto row (round 1 only) | |
| `sepa_invoice.pdf` (existing) | `false` | RA with Skonto row | the OTTO RA + Skonto invoice, not a plain one |
| `sepa_invoice.png` (existing) | `false` | RA | not needed |
| Open with (`remslip_true/false/absent`) | not reached | attach-document dialog | the walk now answers "Don't attach"; verified in the test runs |

Answers:
- **D2 / absent box:** with the flag on, the backend sends `instantPayment = false` for every document
  without the box (plain, slip, RA, Skonto, RA + Skonto). It never leaves the key out. So Xray's
  "false" for PP-3007/3010/3013/3016/3017 holds, and its "blank" for PP-1962/1965/1968/1971/1977/3023
  does not.
- **Q1:** the client has Instant Payment enabled.
- **Q3:** the Skonto-only documents are expired, so the SDK shows the "discount period has expired"
  dialog before the Skonto screen. The test walk dismisses it with `gbs_skonto_section_info_dialog_ok_button_text`.
- The SDK also shows the transaction-docs attach dialog on the Open-with path. The walk answers
  `gbs_td_attach_document_dialog_cancel_button_text`.

## Final route table (approved by the user 2026-12-10)

R = real backend (`InstantPaymentTests`), M = mock (`InstantPaymentMockBackendTests`).

| Xray | Asset / scenario | Entry | Assert | Route |
|---|---|---|---|---|
| PP-1975, PP-3005 | `instant_payment_remslip_true.pdf` | PDF upload | `true`, no RA/Skonto | R |
| PP-1976, PP-3006 | `instant_payment_remslip_false.jpeg` | image upload | `false` | R |
| PP-1962, PP-1977, PP-3007 | `instant_payment_remslip_absent.jpeg` | image upload | `false` (1962/1977 differ: Xray blank) | R |
| PP-3017 | `test_image.jpeg` | image upload | `false` | R |
| PP-3008 | `instant_payment_ra_true.jpeg` | image upload | `true`, RA | R |
| PP-3009 | `instant_payment_ra_false.jpeg` | image upload | `false`, RA | R |
| PP-1965, PP-3010 | `instant_payment_ra_absent.jpeg` | image upload | `false`, RA (1965 differs) | R |
| PP-3011 | `instant_payment_skonto_qr_ip.jpeg` | image upload | `true`, expired dialog → Skonto | R |
| PP-3012 | `instant_payment_skonto_qr_no_ip.jpeg` | image upload | `false`, expired dialog → Skonto | R |
| PP-1968, PP-3013 | `skonto_valid.jpeg` | image upload | `false`, Skonto (1968 differs) | R |
| PP-3014 | `instant_payment_ra_skonto_true.pdf` | PDF upload | `true`; flow must contain RA or Skonto (API unstable) | R |
| PP-3015 | — | — | — | **not automatable** (user decision): no committed RA + Skonto document with an empty box is read by the API as Skonto; `instant_payment_ra_skonto_false.jpeg` extracts no Skonto. A mock test was offered and declined. |
| PP-1971, PP-3016 | `instant_payment_ra_skonto_absent.pdf` | PDF upload | `false`; flow must contain RA or Skonto (1971 differs) | R |
| PP-3021 | `instant_payment_remslip_true.pdf` | Open with | `true` | R |
| PP-3022 | `instant_payment_remslip_false.jpeg` | Open with | `false` | R |
| PP-3023 | `instant_payment_remslip_absent.jpeg` | Open with | `false` (differs: Xray blank) | R |
| PP-3004 | `instant_payment_remslip_true.pdf` | PDF upload | row editable: `true` → `false` | R |
| PP-3024 … PP-3033, PP-3036, PP-3037 | mock, flag off, key absent | as in the tentative table | blank | M |
| (R6a) | mock INVOICE + TRUE, edit to `false` | image upload | feedback carries `false` | M |

Checkpoint decisions (user, 2026-12-10): assert `false` and record the six "blank" cases as differences;
RA + Skonto on the real backend, accepting either RA or Skonto as the route; PP-3015 is not automatable
(no mock); PP-3011 uses the EPC-QR Skonto document. The ticked-box Skonto slip
(`Skonto + remsplis with instant payment Active.png`) extracts `false`, which is a handover note
for QA/backend.

Assets to keep: remslip_true.pdf, remslip_false.jpeg, remslip_absent.jpeg, ra_true.jpeg, ra_false.jpeg,
ra_absent.jpeg, skonto_qr_ip.jpeg, skonto_qr_no_ip.jpeg, ra_skonto_true.pdf, ra_skonto_absent.pdf.
Assets to drop: remslip_false_alt, ra_giftcard_absent, skonto_true, ra_skonto_false.

## Out of scope

- Any SDK change (`bank-sdk:sdk`, `capture-sdk:*`). If a case fails because of an SDK bug, report it
  and assert the current behaviour (C10).
- The 13 Instant Payment Xray cases outside this ticket's 36 (Charles, Amplitude/Kibana, camera QR).
- EPC-QR-based instant payment (QR scanning needs a physical code). The QR-only candidate is used only
  if it ends up on the upload route.
- Editing `OpenWithTest`, `ImportPdfImageTests`, `NoResultsTests`, `NoResultsMockBackendTests`,
  `NoResultScreen`, `PdfUploader`, `ImageUploader` (PP-3509).
- Jira labels/comments, push, PR (only when the user asks, C21).
- Confluence / automation-evaluation recount.

## Open questions

- Q1. **Does the example app's real backend client have Instant Payment enabled?** Not verifiable
  without credentials (C18). Phase 0 answers it: if the ticked remittance slip comes back absent, every
  Enabled cell moves to the mock, and the user decides whether that's acceptable.
- Q2. **What does the backend send when the flag is off?** The mock assumes the `instantPayment` key is
  missing. (confidence: LOW — no disabled client is available to observe; confirm with the backend team.
  If it sends `false` instead, R5's expected value changes.) **User decision 2026-12-10:** build the
  Disabled tests on "key absent" and keep Q2 open in the handover for the backend team.
- Q3. **Claimable Skonto documents with the box:** the Skonto and RA + Skonto candidates print
  2024/2025 dates. If the API drops their Skonto, a 2028-dated variant (like `ra_skonto_valid_2028.pdf`)
  would let those cells use the real backend. Until one exists they use the mock.
- Q4. **The "Open with" URI helper** (LOW above): the builder reads `OpenWithTest` before writing
  `InstantPaymentOpenWith`.

## Build decisions (2026-12-10, /gini-build)

- PR #1054 merged 2026-12-10 13:13 UTC, so the branch `PP-3891-Instant-Payment-UI-Automation` was created
  from `origin/release/bank-sdk-4.10.0` (a0e93f1d3). Its upstream was unset so a bare `git push` can't
  hit the release branch.
- The user approved the "Mock backend change" Design section as written.
- Q2: Disabled tests assume the key is absent (see Open questions).
- Phase 0 probe: one BrowserStack build on both devices, approved.
- Step 2 review (code-reviewer, 2026-12-10): no blockers or warnings. Two KDoc nits applied: the
  `instantPayment` field KDoc now also names NO_RESULTS/ANALYSIS_ERROR, and the `UiTestMockSkontoData` /
  `REMAINING_DAYS` KDoc names the new scenarios that share them. These are doc-only lines outside the
  approved diff.

- Mock change, as built (differs from the approved Design in two places, both found during the build):
  the line items stay inlined in the existing `SKONTO_RETURN_ASSISTANT_*` branch instead of a
  `twoLineItems()` helper (the helper put `UiTestMockNetworkService` over detekt's function limit);
  and `SKONTO_RETURN_ASSISTANT` serves the real API's `skontoPercentageDiscountedCalculated`,
  `skontoAmountToPayCalculated` and `skontoDueDateCalculated` (flag `withCalculatedValues`, off for
  every existing scenario), because `DigitalInvoiceScreenPresenter.sendTransferSummary` throws without
  the first one when "proceed" is tapped with Skonto on (BrowserStack build
  7c7775f002f263d285a488717136ad24a2da28be). Existing scenarios' payloads are unchanged. Reviewed by
  code-reviewer: no findings.
- "Open with" sends the intent to the running, configured `MainActivity` (`singleTask` →
  `onNewIntent`) instead of `ActivityScenario.launch`, so the test's settings (hints and transaction
  docs off) apply on that path too (code-reviewer finding).

## Implementation plan
- [x] 1. Phase 0: copy the candidate invoices as `instant_payment_*` assets, write the temporary
      `InstantPaymentProbeTests`, run it on BrowserStack, record "Phase 0 results", finalise the route
      table, then **checkpoint with the user** (R2, R3, R4)
- [x] 2. Mock backend change in `bank-sdk:example-app` src/main (`UiTestMockBackend.kt`,
      `UiTestMockNetworkService.kt`) exactly as in Design, then a `code-reviewer` pass on it (R5, R6a, R10)
- [x] 3. Test support: `InstantPaymentFixtures`, `InstantPaymentScreen`, `InstantPaymentOpenWith`,
      `InstantPaymentTestBase` (R1, R7, R8, R9)
- [x] 4. `InstantPaymentTests` (real backend) per the final route table (R2, R3, R4, R6, R7)
- [x] 5. `InstantPaymentMockBackendTests` (R5, R6a, R8, plus any Enabled cell moved to the mock)
- [x] 6. `bs_run_group_instantpayment.sh`; both classes green on Pixel 9 + Pixel 10 Pro; one regression
      run of the existing mock suites (R10)
- [x] 7. Delete the probe class and unused assets; ktlint/detekt/compile gate; `code-reviewer`; fix;
      re-run BrowserStack; fill the differences table

## Verification (2026-12-10)
- BrowserStack, Pixel 9 + Pixel 10 Pro, Android 16:
  - `7c7775f002f263d285a488717136ad24a2da28be` — both classes: 21/22 (mock RA + Skonto failed: missing `*Calculated` Skonto values)
  - `604dcbb9082bdff0381712ae003b69b619ecd697` — the fixed test: green
  - `f4158a11d09a305b5726460e1dc795ce97c6a587` — both classes after the review fixes: **22/22 on both devices**
  - `05171fafb1b1efb4e89a2d4098a87e9726b5a4f7` — regression: SkontoReturnAssistantMockBackendTests, FraudSkontoTests,
    FraudFeedbackTests, CreditNoteMockBackendTests, ErrorAndNoResultScreenMockBackendTests: **28/28 on both devices**
- `bank-sdk:example-app:ktlintCheck` and the androidTest compile: clean. `bank-sdk:example-app:detekt` fails on
  HEAD already (not in CI); the touched files add no finding — `TooManyFunctions` on `UiTestMockNetworkService`
  is at HEAD's count.
- code-reviewer: src/main mock change clean; 2 warnings + 3 nits in the tests, all fixed (see Build decisions).


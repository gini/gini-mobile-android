# PP-4119: [Android] Use sentence case consistently for English UI strings across the SDK

Status: implemented
Ticket: https://ginis.atlassian.net/browse/PP-4119

## Problem

The English texts of the Capture SDK and the Bank SDK mix two capitalisation styles. Most
strings are sentence case ("Proceed anyway", "Cancel transfer", "Document marked as paid"), but
some buttons, titles and labels are title case ("Schedule Payment", "Back To Camera",
"Get Started"), and a few body texts capitalise common nouns mid-sentence ("your Banking App",
"this Transaction"). On one sheet the user sees "Schedule Payment" above "Proceed anyway".

All English texts of both SDKs shall be sentence case: only the first word of a sentence and
proper nouns are capitalised. Only values change; no resource key is renamed. A guard test keeps
title case from coming back.

Two facts differ from the ticket text:

- The English strings are in `values-en/strings.xml`. `values/strings.xml` is German in both
  modules and is not touched.
- The ticket's example "Proceed Anyway" is already "Proceed anyway" (`gc_proceed_anyway`). The
  real offenders are listed under Design.

## Requirements

- **R1 (MUST, entry):** Given an integrator runs any SDK screen through the existing facades
  (`GiniBank`, `GiniCapture`) with an English device locale and no string overrides, when a
  screen shows one of the 19 strings listed under Design, then it shows the new value from that
  table. There is no new public call, callback or configuration.
- **R2 (MUST, happy):** Given `capture-sdk/sdk/src/main/res/values-en/strings.xml`, when the
  change is applied, then the 12 keys of table A have exactly the "new value" of that table, and
  every other value in the file is byte-identical to before.
- **R3 (MUST, happy):** Given `bank-sdk/sdk/src/main/res/values-en/strings.xml`, when the change
  is applied, then the 7 keys of table B have exactly the "new value" of that table, and every
  other value in the file is byte-identical to before.
- **R4 (MUST, happy):** Given both `values-en/strings.xml` files before and after the change,
  when their `name` attributes are compared, then the key sets are identical (no key added,
  removed or renamed), and placeholders (`%1$s`, `%1$d`, `%2$s`) are unchanged in every edited
  value.
- **R5 (MUST, happy):** Given the words "Gini", "Skonto" and "Gutschrift" and the acronyms
  "IBAN", "QR", "PDF", "XML", when the change is applied, then their capitalisation is unchanged
  in every string. The 12 bank-sdk strings that contain "Skonto" are not edited.
- **R6 (MUST, happy):** Given the German files `capture-sdk/sdk/src/main/res/values/strings.xml`
  and `bank-sdk/sdk/src/main/res/values/strings.xml`, when the change is applied, then
  `git diff` shows no change in them.
- **R7 (MUST, happy):** Given the deprecated key `gc_dismiss_message`, when the change is
  applied, then its English value is "Dismiss message", and the deprecation comment above it is
  unchanged.
- **R8 (MUST, happy):** Given the new guard test `EnglishStringsSentenceCaseTest` in
  `capture-sdk:sdk` and in `bank-sdk:sdk`, when it runs against the changed `values-en` files,
  then it passes.
- **R9 (MUST, error):** Given a `values-en` string or plurals item in which a word that is not
  the first word of a sentence starts with an uppercase letter followed by a lowercase letter
  and is not in the allow-list (for example the value "Schedule Payment"), when
  `EnglishStringsSentenceCaseTest` runs, then it fails with an assertion message that names the
  resource key and the offending word, e.g. `gc_schedule_payment: "Payment"`. All offenders of
  a file are reported in one failure, not only the first. Each part of a hyphen compound is
  checked on its own ("E-Invoices" reports `"Invoices"`), and words joined by a non-breaking
  space are checked as separate words.
- **R10 (MUST, happy):** Given the guard's rule, when a value holds an all-caps acronym
  ("IBAN", "QR", "IBANs"), a format placeholder, a word that follows `.`, `!`, `?`, `:` or a
  line break, or a word that directly follows an opening quotation mark `“` (a quoted Android UI
  label such as “Clear defaults”), then the guard does not flag that word. The same holds for
  a word after a typographic ellipsis `…`, a word that opens with another quotation mark
  (`"`, `'`, `‘`, `„`), an allow-listed word with a suffix ("Gini’s", "Skonto-related"), and
  the word after a bullet or dash token (a token without a letter or digit is not a word).
- **R11 (MUST, happy):** Given the `bank-sdk:example-app` UI tests that hard-code the old text,
  when the change is applied, then `OnboardingScreen.checkGetStartedButton` matches
  "Get started", and `DigitalInvoiceScreen.checkDigitalInvoiceButtonOnOnboardingScreenIsDisplayed`
  and `clickGetStartedButtonOnOnboardingScreen` select the button by the text "Get started".
- **R12 (SHOULD, happy):** Given code comments and KDoc that quote an old label ("Schedule
  Payment", "Back To Camera"), when the change is applied, then they quote the new label. The
  affected files are listed under Design.

## Affected modules

- `capture-sdk:sdk` — 12 English values change; one new unit test class.
- `bank-sdk:sdk` — 7 English values change; one new unit test class. It also shows the
  capture-sdk strings, because it depends on `capture-sdk:sdk`.
- `bank-sdk:example-app` — only `src/androidTest` (three hard-coded texts and two comments).

No other module changes. `capture-sdk:default-network` has no English strings.

## Public API impact

None. No Kotlin or Java declaration changes, so `capture-sdk/sdk/api/sdk.api` and
`bank-sdk/sdk/api/sdk.api` need no re-pinning.

String resource keys are customisation surface for integrators, and none is added, removed or
renamed. What an integrator can notice:

- An integrator who overrides a string keeps their own text.
- An integrator who does not override it sees the new default text.
- An integrator's own UI test that matches a default SDK text literally (e.g. "Get Started")
  fails until it is updated. This belongs in the release notes of both SDKs.

## Technical conventions

1. **Language.** No new production class. The two new test classes are Kotlin. Two legacy Java
   files in `capture-sdk:sdk` may be touched for R12, comments only, no code:
   `analysis/AnalysisFragment.java` (line 279) and `analysis/warning/WarningType.java`
   (line 49).
2. **UI.** No Compose code, no XML layout and no drawable is added, removed or changed. The
   hard-coded `android:text="Retrieving invoice"` and similar literals in layouts are not part of
   this ticket.
3. **Architecture.** No ViewModel, state, intent or effect class is added or changed. The
   pattern question does not apply.
4. **DI and async.** No Koin binding, no coroutine, no Flow is touched.
5. **Strings/resources.** Only `values-en/strings.xml` of the two modules. `values/` (German),
   `values-en/plurals.xml` (bank-sdk, already sentence case) and all other folders stay as they
   are. Edit the value only: keep the key, the placeholders, the escapes (`\'`, `\n`) and the
   typographic characters (`’`, `“`, `”`) of the existing value.
6. **Quality gates.** `ktlintCheck` and `detekt` clean for `capture-sdk:sdk`, `bank-sdk:sdk` and
   `bank-sdk:example-app`. `lint` must stay clean (a values-only change adds no missing or extra
   translation). No production code is added, so there is no new-class coverage expectation;
   Sonar coverage is unaffected.

## Design

### Table A — `capture-sdk/sdk/src/main/res/values-en/strings.xml`

| Line | Key | Old value | New value |
|---|---|---|---|
| 17 | `gc_camera_error_no_permission_button_title` | Give Access | Give access |
| 46 | `gc_error_back_to_camera` | Back To Camera | Back to camera |
| 100 | `gc_supported_format_e_invoices` | E-Invoices: XRechnung (XML), ZUGFeRD (PDF) | E-invoices: XRechnung (XML), ZUGFeRD (PDF) |
| 106 | `gc_file_import_section_1_body` | … redirect the file to the Banking App, use the “Share” button. | … redirect the file to the banking app, use the “Share” button. |
| 108 | `gc_file_import_section_2_body` | Please select your Banking App from the list … | Please select your banking app from the list … |
| 122 | `gc_get_started` | Get Started | Get started |
| 135 | `gc_second_illustration_description` | Select Banking App from the list … | Select banking app from the list … |
| 223 | `gc_document_marked_credit_note_title` | Credit Note Warning | Credit note warning |
| 225 | `gc_warning_title_dialog` | Warning Dialog | Warning dialog |
| 237 | `gc_dismiss_message` (deprecated) | Dismiss Message | Dismiss message |
| 244 | `gc_schedule_payment_hint_desc` | … proceed with this Transaction now … | … proceed with this transaction now … |
| 245 | `gc_schedule_payment` | Schedule Payment | Schedule payment |

Count of edited keys in this file: **12**. `gc_supported_format_e_invoices` was added during
the build: the first scan missed a capital after a hyphen; the self-review found it and the user
approved the extra row.

"…" stands for the unchanged rest of the value; change only the words shown.

### Table B — `bank-sdk/sdk/src/main/res/values-en/strings.xml`

| Line | Key | Old value | New value |
|---|---|---|---|
| 3 | `gbs_title_digital_invoice` | Digital Invoice | Digital invoice |
| 25 | `gbs_digital_invoice_onboarding_done_button_title` | Get Started | Get started |
| 28 | `gbs_edit_article` | Edit Article | Edit article |
| 46 | `page_number_invoice_preview_description` | Invoice preview - Page %1$d | Invoice preview - page %1$d |
| 102 | `gbs_skonto_invoice_preview_try_again` | Try Again | Try again |
| 119 | `gbs_td_invoice_preview_info_text_amount` | Amount to Pay: %1$s | Amount to pay: %1$s |
| 121 | `gbs_td_invoice_preview_info_text_due_date` | Invoice Due Date: %1$s | Invoice due date: %1$s |

Count of edited keys in this file: **7**. Total: **19 keys**.

How the list was made: every `<string>` of both files was scanned in this session for a word
that starts with a capital and does not open a sentence, and the hits were read one by one. The
strings left alone are the "Skonto" ones, “Gutschrift”, and the quoted Android settings labels in
`gc_file_import_default_app_dialog_message` (“Clear defaults”, “Advanced”, “Open by default”),
which name what the user sees in system settings.

### Guard test

One class per module, same logic, no shared helper (there is no test-helper module common to
`capture-sdk:sdk` and `bank-sdk:sdk`; the duplicated logic is about 40 lines):

- `capture-sdk/sdk/src/test/java/net/gini/android/capture/EnglishStringsSentenceCaseTest.kt`
- `bank-sdk/sdk/src/test/java/net/gini/android/bank/sdk/EnglishStringsSentenceCaseTest.kt`

Each is a plain JUnit4 test with Truth, no Robolectric runner. It:

1. Parses the module's `src/main/res/values-en/strings.xml` (and, in bank-sdk, also
   `values-en/plurals.xml`) with `javax.xml.parsers.DocumentBuilderFactory`, reading the file by
   its path relative to the module directory
   (confidence: LOW — the Gradle unit-test working directory is expected to be the module
   directory; confirmed when `./gradlew capture-sdk:sdk:testDebugUnitTest --tests '*EnglishStringsSentenceCaseTest'`
   finds the file. See Open questions for the fallback.)
2. For every `<string>` and every plurals `<item>`, takes the text content (child tags stripped),
   skips values that are a pure resource reference (`@string/…`), and splits it into sentences at
   `.`, `!`, `?`, `:` and line breaks (`\n`).
3. In each sentence, skips the first word, then flags every word that matches
   `^[A-Z][a-z]` after leading punctuation is removed, unless the word directly follows `“` or
   is in the allow-list.
4. Collects all hits as `key: "word"` and asserts the list is empty, so the failure message
   lists every offender.

Hardened during the build (user decision after the self-review): `…` also ends a sentence; words
are split on non-breaking spaces too; a token without a letter or digit is not a word; a word
that opens with any quotation mark (`“`, `"`, `'`, `‘`, `„`) is skipped; each part of a hyphen
compound is checked on its own; the allow-list is compared with the word's leading letters, so
"Gini’s" passes. Known limits, left as they are: a single capital letter word ("Scan A code")
and a capital after an abbreviation period ("e.g. Payment") are not reported.

Allow-list, a `private val` set in the test with one comment per entry saying why it is a proper
noun: `Gini`, `Skonto`, `Gutschrift`. If the first run flags another word, add it only when it
is a proper noun or brand name; otherwise fix the string and add a row to table A or B in the PR
description.

The rule functions (`sentences`, `offendingWords`) are `private` members of the test class. They
get two direct tests with literal input so R9 and R10 are proven independently of the current
resource files.

### Existing code that quotes the old texts

Read in this session:

- `bank-sdk/example-app/src/androidTest/java/net/gini/android/bank/sdk/exampleapp/ui/screens/OnboardingScreen.kt:49`
  — `withText("Get Started")` → `"Get started"` (R11).
- `bank-sdk/example-app/src/androidTest/java/net/gini/android/bank/sdk/exampleapp/ui/screens/DigitalInvoiceScreen.kt:62`
  and `:72` — `UiSelector().text("Get Started")` → `"Get started"` (R11).
- Comments only (R12): `capture-sdk/sdk/src/main/java/net/gini/android/capture/analysis/AnalysisFragment.java:279`,
  `.../analysis/warning/WarningType.java:49`,
  `capture-sdk/sdk/src/test/java/net/gini/android/capture/analysis/AnalysisFragmentTest.kt:410,432`,
  `.../analysis/AnalysisScreenPresenterTest.kt` (six "Schedule Payment" comments),
  `bank-sdk/example-app/src/androidTest/.../testcases/ErrorAndNoResultScreenMockBackendTests.kt:24,88`,
  `.../testcases/ErrorScreenTests.kt:144`.

Not to be changed: assertion messages such as `"Schedule Payment sheet did not appear"` in
`SchedulePaymentBottomSheetTests.kt` name the feature, not the label. The unit tests and UI
screen objects that resolve the text through `R.string.*` (`WarningBottomSheetTest.kt`,
`ErrorScreen.kt`, `WarningBottomSheetScreen.kt`, `DigitalInvoiceEditButtonTests.kt`) follow the
new values without an edit.

Observation, no action: `DigitalInvoiceScreen.kt:43` already looks for a `TextView` with the
text "Digital invoice", while `gbs_title_digital_invoice` is "Digital Invoice" today. After this
change both the title and `gbs_digital_invoice_onboarding_text_1` read "Digital invoice".

## Test plan

Stack: JUnit4 + Google Truth for the two new classes (both modules already have
`testImplementation(libs.junit)` and `libs.truth`). No production class is added, so the "every
new class gets a unit test" rule has nothing to apply to.

| Test class | New / extended | Tests | Proves |
|---|---|---|---|
| `capture-sdk/sdk/src/test/java/net/gini/android/capture/EnglishStringsSentenceCaseTest.kt` | new | 3 | R2, R5, R7, R8, R9, R10 |
| `bank-sdk/sdk/src/test/java/net/gini/android/bank/sdk/EnglishStringsSentenceCaseTest.kt` | new | 3 | R3, R5, R8, R9, R10 |
| `bank-sdk/example-app/src/androidTest/.../ui/screens/OnboardingScreen.kt`, `DigitalInvoiceScreen.kt` | edited screen objects, no new test | 0 | R1, R11 through the existing onboarding and digital invoice UI tests that call them |

The three tests of each new class:

1. `english strings use sentence case` — runs the rule over the real `values-en` file(s) and
   expects no offender (R8; with tables A and B applied this also proves R2/R3 for the changed
   keys, R5 through the allow-list, R7 in capture-sdk).
2. `a capitalised word inside a sentence is reported with its key` — literal input
   `"gc_schedule_payment" to "Schedule Payment"` and a second entry with two offenders; expects
   exactly `gc_schedule_payment: "Payment"` plus both words of the second entry (R9).
3. `acronyms, sentence starts, quoted labels and allow-listed nouns are accepted` — literal
   inputs "IBAN detected", "Tip: Take a photo", "Tap “Clear defaults” now",
   "With Skonto discount", "Service is unavailable. Try again"; expects no offender (R10, R5).

R4 and R6 are proven by the diff, not by a test: `git diff --stat` must list only the two
`values-en/strings.xml` files under `src/main/res`, and each changed line keeps its `name`.
The reviewer checks this; `/gini-build` states the result in its summary.

Commands: `./gradlew capture-sdk:sdk:testDebugUnitTest bank-sdk:sdk:testDebugUnitTest`, then
`lint`, `detekt`, `ktlintCheck` for `capture-sdk:sdk`, `bank-sdk:sdk` and
`bank-sdk:example-app` (or `/gini-check`).

### Not tested

- No test asserts the 19 new values one by one; that would only copy the table into code. The
  guard proves the property, the diff proves the values.
- The edited example-app UI tests need a device or emulator and are not part of
  `testDebugUnitTest`. Run the onboarding and digital invoice UI tests locally or with
  `/gini-connected-check` before the PR; otherwise state in the PR that they were not run.
- Manual QA with an English device: camera permission screen ("Give access"), onboarding last
  page ("Get started"), error screen ("Back to camera"), credit note warning title, schedule
  payment sheet (button and description), file import help page, digital invoice title and
  onboarding button, edit line item sheet title, Skonto invoice preview error ("Try again"),
  transaction docs invoice preview info texts. TalkBack reads `gc_warning_title_dialog` and
  `page_number_invoice_preview_description`.
- German texts: unchanged, not re-tested.

## Out of scope

- `internal-payment-sdk:sdk` (e.g. `gps_more_information_fragment_title` "More Information") and
  `health-sdk:sdk`.
- `bank-sdk:example-app` production strings and its hard-coded "Amount to Pay:" literals in
  `TransactionDetailsScreen.kt` and `TransactionDocsScreen.kt`.
- German strings, and any rewording beyond capitalisation (e.g. the missing article in
  "Select banking app from the list").
- Lowercase-first values (`gc_education_loading` "analyzing",
  `gc_invoice_education_content_description`, the `…_file_type` fragments) — they are inserted
  into other sentences or are a separate question; the guard does not check the first word.
- Hard-coded `android:text` literals in layouts.
- Renaming, adding or removing resource keys; removing deprecated keys.
- The iOS twin PP-4120.
- Version bumps and release notes (the integrator note under "Public API impact" goes into the
  release notes when the release is cut).

## Open questions

1. **Guard test file path** (the LOW marker under Design). If the unit-test working directory is
   not the module directory, read the strings through Robolectric instead:
   `@RunWith(AndroidJUnit4::class)`, `@Config(qualifiers = "en")`, and iterate the `gc_`/`gbs_`
   fields of the module's `R.string` class. `/gini-build` decides by running the test once; no
   user decision is needed.
2. **PR base.** The branch sits on `release/bank-sdk-4.9.0` plus the five PP-4115 commits
   (`912162ab9`…`ac07ad31d`). Whether PP-4119 goes into 4.9.0 or to `main` is the user's call
   when opening the PR; it does not change the spec.

## Implementation plan
- [x] 1. Add the guard test `EnglishStringsSentenceCaseTest` to `capture-sdk:sdk` and `bank-sdk:sdk` (fails on the current values) (R8, R9, R10)
- [x] 2. Apply table A to `capture-sdk/sdk/src/main/res/values-en/strings.xml`; capture-sdk guard passes (R1, R2, R4, R5, R6, R7, R8)
- [x] 3. Apply table B to `bank-sdk/sdk/src/main/res/values-en/strings.xml`; bank-sdk guard passes (R1, R3, R4, R5, R6, R8)
- [x] 4. Update the hard-coded texts in `bank-sdk:example-app` androidTest screen objects (`OnboardingScreen.kt`, `DigitalInvoiceScreen.kt`) (R11)
- [x] 5. Update comments and KDoc that quote an old label (capture-sdk main + test, example-app androidTest) (R12)
- [x] 6. Harden the guard rule in both `EnglishStringsSentenceCaseTest` classes (ellipsis, hyphen parts, quote marks, allow-list suffixes, non-breaking spaces) with literal test cases (R9, R10)
- [x] 7. Change `gc_supported_format_e_invoices` to "E-invoices: …" (table A, row added) (R1, R2)

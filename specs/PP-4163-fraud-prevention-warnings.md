# PP-4163 — Fraud Prevention Warnings (lane A, feature 1)

Branch `PP-4163-Fraud-Prevention-Warnings-UI-Automation`, from `origin/release/bank-sdk-4.10.0`.
Source: the Xray cases PP-4006, PP-4008, PP-4010, PP-4012, PP-4017, PP-4018, PP-4019, PP-4026,
PP-4027, PP-4028, PP-4029, PP-4032 (Feature "Fraud Prevention Warnings", ticket PP-4163).

Earlier decisions this builds on (PP-3970 suite KDoc, `bs_run_group_fraud.sh`, PP-3885 spec):
- Every Fraud test runs on `UiTestMockBackend`; the uploaded bytes are ignored. Mock data in
  `UiTestMockFraudData` (QR IBAN SK…, printed ES…, second printed AT…, sender country DE).
- Language: per-app locale via `AppLocaleRule` + `@AppLocale(…)` (API 33+, skipped below). Expected
  texts are resolved in a configuration that holds only the target locale (as `HelpTexts.string`),
  and German texts must differ from English, so a missing translation fails.
- Orientation/theme: portrait tests run light; `FraudWarningLandscapeTests` runs landscape + dark
  (`LandscapeDarkModeRule`, rotation on the camera screen, PDF import).
- The Xray keys PP-40xx map 1:1 to the suite's old `TC-0xx` labels.

## Case → test → gap

| Xray | Case | Existing test | Gap → what this branch adds |
|---|---|---|---|
| PP-4006 | not a fraud invoice | `FraudSignalsFlagTests#test4_noWarningForOrdinaryInvoiceWithFlagOn` | assert the extraction fields are filled (iban, amountToPay, paymentRecipient, paymentPurpose) |
| PP-4008 | QR_PRINTED_IBAN_MISMATCH DE | `FraudWarningContentTests#test1`, `FraudWarningLandscapeTests#test1` | new German test portrait-light + landscape-dark: German title, description, protection folded, list title, labels, both IBANs, both buttons; German ≠ English |
| PP-4010 | IBAN_COUNTRY_MISMATCH DE | `FraudWarningContentTests#test2`, `#test7`, `FraudWarningLandscapeTests#test2` | the same in German for the country warning, plus tapping "Wie schütze ich mich?" shows the German protection text |
| PP-4012 | Combined DE | `FraudWarningContentTests#test3`, `FraudWarningLandscapeTests#test3` | the same in German for the combined warning (sender card, hints) |
| PP-4017 | tapping outside / back / gesture / swipe | `FraudWarningActionsTests#test1/8/9` (back key) | add the back gesture (edge swipe) and a swipe-down on the warning; both must keep it open |
| PP-4018 | protection drop-down EN | `FraudWarningContentTests#test6`, `FraudWarningLandscapeTests#test4` | pin English (`@AppLocale(ENGLISH)`); assert the buttons are inside the scrolling content (not a fixed footer) |
| PP-4019 | protection drop-down DE | same as PP-4018 | German drop-down test portrait-light + landscape-dark, incl. buttons-scroll check |
| PP-4026 | IBAN selection sheet EN | `IbanSelectionSheetTests#test2`, `FraudWarningLandscapeTests#test8` | pin English; assert no IBAN is preselected |
| PP-4027 | IBAN selection sheet DE | same as PP-4026 | German selection content test portrait-light + landscape-dark, incl. no preselection |
| PP-4028 | selection sheet back / gesture / swipe-down | `IbanSelectionSheetTests#test3` (back key) | add back gesture and swipe-down on the sheet: only the sheet closes, warning stays |
| PP-4029 | Continue without selection | `IbanSelectionSheetTests#test4` | assert every IBAN row is marked as error (a11y `contentInvalid`/error, which `IBANSelectionSheet` sets with the error colour) |
| PP-4032 | several printed IBANs | `FraudWarningContentTests#test4` | assert the QR code IBAN is not repeated as a printed IBAN (the mock lists it among the candidates) and each IBAN shows once; "Proceed anyway" → the selection sheet lists the same IBANs and each can be selected |

## Not automated (recorded, not faked)

- **Layout/theme correctness** ("no distortion or overlap", "theme styling applied") in every
  orientation/theme (PP-4008/4010/4012/4018/4019/4026/4027): visual; the repo has no screenshot
  testing. Tests prove the texts are present and every element is reachable and tappable.
- **Portrait + dark and landscape + light** combinations: the suite runs portrait-light and
  landscape-dark only (one rule each); the other two stay manual.
- **PP-4017 tap outside**: the warning fills its window below the status bar, so on a phone there is
  no scrim to tap (unchanged from PP-3970).
- **PP-4017/4028 back gesture**: performed as an edge swipe. On a device with three-button
  navigation that swipe is not a system back gesture, so the step is only truly exercised on
  gesture-navigation devices; the back key is asserted separately on every device.
- **PP-4032 de-duplication of an IBAN printed twice / with different spacing**: needs a mock
  scenario whose candidates repeat a printed IBAN. The mock backend
  (`example-app/src/main/.../uitestsupport`) is outside lane A's files, so it is left as an open
  point for the developer (one new `UiTestMockScenario` entry would close it). The SDK does
  de-duplicate (`IBANMismatchArgsMapper.printedIbans`: `distinctBy(normalizeIban)`).

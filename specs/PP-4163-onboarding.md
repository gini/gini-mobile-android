# PP-4163 — Onboarding (lane C, feature 2)

Ticket: PP-4163 · Plan: `~/Desktop/pp-xray-cleanup/tickets/PP-4163-parallel-plan.md` ·
Cases: `ticket1_partly_covered_50.csv`, Feature = "Onboarding" (6 cases) ·
Branch: `PP-4163-Onboarding-UI-Automation` (from `origin/release/bank-sdk-4.10.0`)

Earlier decisions read first: `specs/PP-3883-feature.md` (onboarding asserted by `capture-sdk` string ids,
`OnboardingScreen.waitForPage` UiAutomator wait, 500 ms Next debounce, `OnboardingScreenTests` stays as
is and runs in the ui + smoke + onboarding shards). Plan decision 2026-12-09: **PP-2980–2983 need only a
title assertion.** No case states a language or orientation → device default, portrait.

## SDK facts this relies on

- `GiniCaptureFragment` shows the onboarding when `showOnboarding` (every launch) is on, or when
  `showOnboardingAtFirstRun` is on **and** `OncePerInstallEventStore` has no `SHOW_ONBOARDING` event. The
  event is saved in SharedPreferences when the onboarding is first shown, so it survives a process kill
  and is wiped only by clearing app data (the Orchestrator's `clearPackageData` does that per test).
- Example app: `ExampleAppBankConfiguration.isOnboardingAtFirstRunEnabled` (default `true`) /
  `isOnboardingAtEveryLaunchEnabled` (default `false`), forwarded by `ConfigurationViewModel` as
  `showOnboardingAtFirstRun` / `showOnboarding`. The settings switch
  `switchOnboardingScreensAtFirstRun` writes exactly this flag (`ConfigurationActivity.kt:414`).
- Second entry point: the camera end icon of `til_fieldEntryPoint` ("Enter your IBAN") →
  `startSDK(EntryPoint.FIELD)` (`MainActivity.kt:151`).

## Case → test → gap

| Xray | Case (expected) | Covered today | Gap | Plan |
| --- | --- | --- | --- | --- |
| PP-2664 | Tap the button **or the field** → onboarding with text and image | `OnboardingScreenTests#test1`–`test8`, `OnboardingNavigationTests#test1` (button only, titles only) | IBAN-field entry point never used; page image/body text never asserted; relaunch not a fresh start | **New** `OnboardingScreenTests#test9_ibanFieldCameraIcon_showsOnboardingWithTextAndImage`: entry via the field's camera icon → page 1 title, body text (`gc_message`) and the injected illustration `ImageView` (content description = page title, inside `gc_injected_icon_container`) displayed with a drawable. Relaunch half: shared with PP-2987's new test. |
| PP-2980 | Page 1 "Flat paper" | `OnboardingScreenTests#test1_assertFlatPaperTitle` | none (title-only decided) | KDoc names PP-2980 |
| PP-2981 | Page 2 "Good lighting" | `#test2_clickNextButtonAndAssertGoodLightningTitle` | none | KDoc names PP-2981 |
| PP-2982 | Page 3 "Multiple pages" | `#test3_clickNextButtonAndAssertAddMultiPageTitle` | none | KDoc names PP-2982 |
| PP-2983 | Page 4 "QR code" | `#test4_clickNextButtonAndAssertQRCodeTitle` | none | KDoc names PP-2983 |
| PP-2987 | First-launch switch **on** → onboarding on 1st launch | `#test8a`, `#test8` (switch left at default; re-entry without closing the app) | Switch not set; no fresh app start | **New** `OnboardingScreenTests#test10_firstRunSwitchOn_showsOnboardingOnlyOnFirstLaunch`: set first-run = on, every-launch = off (new `OnboardingConfigurator`, the switch's own flag) → onboarding page 1 on first SDK start → Skip → close the activity scenario completely → launch a **new** `MainActivity` → set the same flags → photo payment → camera screen shown and the onboarding is **not** shown. |

## Not automatable (recorded, not faked)

- **Killing the process.** An Espresso test runs inside the app's process, so the app cannot be force-stopped
  and relaunched within one test, and the Orchestrator's `clearPackageData` wipes the stored flag between
  tests. test10 closes the activity, launches a new one and starts a new SDK session instead. In-memory
  singletons survive this (unlike a kill), but the onboarding decision reads only the rebuilt SDK
  configuration and the SharedPreferences event, and that event is the part a kill keeps.
- The settings **switch is not tapped**: tapping settings switches is the known flaky path in this suite
  (`ConfigurationScreen.clickCreditNoteHintSwitch` KDoc). The configurator sets the very flag the switch
  writes.

## Shared infrastructure (additions only)

- `ui/resources/OnboardingConfigurator.kt` (new file).
- `ui/screens/MainScreen.kt`: new `clickIbanFieldCameraIcon()`.
- `ui/screens/OnboardingScreen.kt`: new assertions for the page body text / illustration and "onboarding not
  shown" if needed.

## Result

- New tests: `OnboardingScreenTests#test9_ibanFieldCameraIcon_showsOnboardingWithTextAndImage` (PP-2664) and
  `#test10_firstRunSwitchOn_showsOnboardingOnlyOnFirstLaunch` (PP-2987 + relaunch half of PP-2664). The KDoc
  of test1–4 names PP-2980–PP-2983 (title only, as decided), and test8a names PP-2664.
- Additions to shared code: `OnboardingConfigurator` (new), `MainScreen.clickIbanFieldCameraIcon()`,
  `OnboardingScreen.checkPageMessage()` / `checkPageIllustrationDisplayed()` / `isOnboardingShown()`.
- BrowserStack (`OnboardingScreenTests`, Pixel 9 + Pixel 10 Pro, Android 16): build
  `2add3700bc61f2f95b70c32729ebe66b9ec7f09c`, green, 11/11 on each device.
- Gates: `assembleDevExampleAppDebugAndroidTest` and `ktlintCheck` are green. The self-review found two
  documentation overclaims (test10 KDoc, the test9 row in this spec); both are fixed.

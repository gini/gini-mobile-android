# PP-3885: [Android] UI Automation for Xray Help menu Test Suite

Status: implemented (6/6), not committed yet
Ticket: https://ginis.atlassian.net/browse/PP-3885
Related: PP-3886 (iOS twin, Backlog) · PP-2671 (epic "Mobile Automation Expansion - UI") ·
precedent spec `specs/PP-3883-feature.md` (Onboarding Screens suite) ·
Xray folder `/Banking Project/Help menu` (11 tests, PP-3243..PP-3253)

## Problem

The Xray folder "Help menu" holds eleven manual cases for the capture-sdk help screens: the help list
(`HelpFragment`) and its three sub-screens (photo tips, supported formats, file import guide), each in
English and German, plus the Back button of each screen. The PM wants all of them run as UI automation
on BrowserStack, aligned with iOS, so the help menu no longer needs a manual pass every release.

Facts that shape the work (verified on 2026-11-27, branch `PP-3885-Help-menu-UI-Automation`, which sits on
`release/bank-sdk-4.10.0`):

1. **The eleven Xray cases have titles only.** Their Jira descriptions are empty and Xray steps are not
   readable through the Jira API. The ticket's "Xray csv files:" line is empty. By decision, this spec
   derives the steps from the titles plus what the screens show in code. Xray is not changed.
2. **The three "already automated" cases prove almost nothing.** `HelpScreenTests.test2`–`test4` tap one
   help item and then Back. They never assert which screen opened, and never assert where Back lands.
3. **Today's assertions are language-blind.** `HelpScreen` matches text with `withText(R.string.…)`,
   which Espresso resolves in the view's own resources. Such a check passes in any language, so it
   cannot cover an "English" or a "German" case.
4. **German is the default language of the SDK.** `capture-sdk/sdk/src/main/res/values/strings.xml` is
   German, `values-en/strings.xml` is English, and there is no `values-de`. The example app declares
   `en-GB` and `de-DE` in `res/xml/locale_configs.xml` (`android:localeConfig` in its manifest), so the
   per-app language of Android 13+ can be used. The app itself never calls `setApplicationLocales`.
5. **BrowserStack runs on two Android 16 devices** (`DEVICE_1`/`DEVICE_2` in `bs_build_and_upload.sh:95-96`),
   in English, with `clearPackageData` and no language parameter.
6. **The help list depends on the configuration.** `HelpItemsAdapter` always adds Photo tips, adds
   Supported formats when `isSupportedFormatsHelpScreenEnabled`, adds File import when file import is
   enabled, and then any custom items. The example app's defaults (`ExampleAppBankConfiguration`) switch
   both on and add no custom item, so a fresh install shows exactly three items in that order.
7. **Nothing here needs the network or a camera image.** No `RetryRule`, no mock backend.

## Xray case mapping (the deliverable table)

| Xray | Case (title) | Decision | Android test (`HelpScreenTests.`) |
| --- | --- | --- | --- |
| PP-3243 | Help Menu Screen | automated, BrowserStack | `test01_helpMenu_showsTitleAndThreeItems` |
| PP-3244 | Help Menu Screen > Back button | automated, BrowserStack | `test02_helpMenu_back_opensCamera` |
| PP-3245 | "Tips for best results from photos" option > English | automated, BrowserStack | `test03_photoTips_english` |
| PP-3246 | "Tips for best results from photos" option > Back button | automated, BrowserStack | `test04_photoTips_back_opensHelpMenu` |
| PP-3247 | "Tipps für bessere Ergebnisse" option > German | automated, BrowserStack | `test05_photoTips_german` |
| PP-3248 | "Supported formats" option > English | automated, BrowserStack | `test06_supportedFormats_english` |
| PP-3249 | "Supported formats" option > Back button | automated, BrowserStack | `test07_supportedFormats_back_opensHelpMenu` |
| PP-3250 | "Unterstützte Formate" option > German | automated, BrowserStack | `test08_supportedFormats_german` |
| PP-3251 | "Import documents from other apps" option > English | automated, BrowserStack | `test09_fileImport_english` |
| PP-3252 | "Import documents from other apps" option > Back button | automated, BrowserStack | `test10_fileImport_back_opensHelpMenu` |
| PP-3253 | "Dokumente von anderen Apps importieren" option > German | automated, BrowserStack | `test11_fileImport_german` |

No case stays manual. iOS today (`GiniHelpScreenUITests` in gini-mobile-ios `main`, read by test name
only): `testHelpScreenTipsButton`, `testHelpScreenSupportedFormatsButton`,
`testHelpScreenImportDocumentsButton`, `testHelpScreenHasNoBottomNavigation`. No iOS test name mentions
German or the Back button; the exact iOS gap list is worked out when the PP-3886 comment is drafted (R14).

## Decisions taken (confirmed with the user on 2026-11-27)

1. **Steps come from the titles plus the code.** Xray is not edited; no step CSV is produced.
2. **Language cases switch the app's language inside the test.** Each test sets the example app's per-app
   locale (`en-GB` or `de-DE`) before the activity starts, and asserts texts resolved for that locale. The
   device language does not matter. No second BrowserStack build.
3. **`HelpScreenTests` is rewritten in place.** `test2`–`test4` are replaced by the eleven tests above.
   One class covers the whole folder.
4. **PP-3247's title is an Xray typo.** It says "Half Menu Screen" and "Tipps für bessere Ergebnisse";
   the app's string is "Tipps für beste Ergebnisse" (`gc_help_item_photo_tips_title`). The app is right.
   The tests assert the app's string, and the Jira comment tells QA about both typos.
   Found on 2026-12-03: the iOS page object `HelpScreen.swift` uses "Tipps für bessere Ergebnisse",
   the Xray wording. So that part is a wording difference between the platforms, not a typo; only
   "Half Menu Screen" is one. The Jira comment says so.
5. **Carried over from PP-3883 (not asked again):** camera permission is pre-granted with
   `GrantPermissionRule`; the folder gets its own `bs_run_group_help.sh`; Jira comments and labels are
   drafted first and posted only after the user confirms.

## Requirements

Terms used below:

- *Expected text of `X` in locale L* means `HelpTexts.string(R.string.X, L)`: the string resolved from the
  target app's resources in a configuration whose only locale is L (see Design). It is compared as a
  plain `String`, never through `withText(resId)`.
- *Top bar title* is the title of the `Toolbar` `gc_navigation_bar`.
- *Help menu shown* means: top bar title equals the expected text of `gc_title_help`, and the list
  `gc_help_items` shows the three item titles of R3.
- *Camera screen shown* means `CaptureScreen.checkScanTextDisplayed()` returns `true`.
- Every test starts with: photo-payment button → `OnboardingScreen.clickSkipButtonIfPresent()` → camera
  screen shown → tap the help button `gc_action_show_onboarding`.

- **R1 (MUST, entry):** Given the example-app test APK and a device with Android 13 or newer, when
  `./gradlew bank-sdk:example-app:connectedDevExampleAppDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=net.gini.android.bank.sdk.exampleapp.ui.testcases.HelpScreenTests`
  is run, then the eleven tests of the table run under the Test Orchestrator and pass. The result is the
  same whether the device language is English or German.
- **R2 (MUST, entry – shards):** Given the new script `bs_run_group_help.sh`, when it is run, then one
  BrowserStack build named `group-help-<timestamp>` runs `HelpScreenTests` only, and the script's comment
  names the Xray case of every test. `HelpScreenTests` stays in the `ui` group of `bs_run_group_ui.sh`
  and `bs_run_all_groups.sh`; no new `run_group` is added to `bs_run_all_groups.sh` (the class is already
  in exactly one of its groups). `bs_run_group_smoke.sh` and `bs_run_release.sh` are not changed.
- **R3 (MUST, happy – PP-3243):** Given locale `en-GB`, when the help button is tapped on the camera
  screen, then the top bar title is the expected text of `gc_title_help` ("Help"), and `gc_help_items`
  has exactly three rows whose `gc_help_item_title` texts are, in this order, the expected texts of
  `gc_help_item_photo_tips_title`, `gc_help_item_supported_formats_title` and
  `gc_help_item_file_import_guide_title`.
- **R4 (MUST, happy – PP-3244):** Given the help menu shown, when the top bar Back button is tapped, then
  the camera screen is shown.
- **R5 (MUST, happy – PP-3245 / PP-3247):** Given locale L (`en-GB` in `test03`, `de-DE` in `test05`) and
  the help menu shown, when the row with the expected text of `gc_help_item_photo_tips_title` is tapped,
  then the top bar title is the expected text of `gc_title_photo_tips`, and the list
  `gc_tips_recycleview` contains a `gc_tip_title` with the expected text of each of
  `gc_photo_tip_good_lighting_title`, `gc_photo_tip_flatten_the_page_title`, `gc_photo_tip_align_title`,
  `gc_photo_tip_parallel_title` and `gc_photo_tip_multiple_pages_title` (the list is scrolled to each).
- **R6 (MUST, happy – PP-3248 / PP-3250):** Given locale L (`en-GB` in `test06`, `de-DE` in `test08`) and
  the help menu shown, when the row with the expected text of `gc_help_item_supported_formats_title` is
  tapped, then the top bar title is the expected text of `gc_title_supported_formats`, and the list
  `gc_formats_list` contains (scrolled to each) the expected texts of
  `gc_supported_format_section_header`, `gc_supported_format_printed_invoices`,
  `gc_supported_format_single_page_as_jpeg_png_gif`, `gc_supported_format_pdf`,
  `gc_supported_format_qr_code` and `gc_unsupported_format_section_header`.
- **R7 (MUST, happy – PP-3251 / PP-3253):** Given locale L (`en-GB` in `test09`, `de-DE` in `test11`) and
  the help menu shown, when the row with the expected text of `gc_help_item_file_import_guide_title` is
  tapped, then the top bar title is the expected text of `gc_title_file_import`, and the screen contains
  (scrolled to each) the expected texts of `gc_file_import_section_1_title`,
  `gc_file_import_section_1_body`, `gc_file_import_section_2_title` and
  `gc_file_import_section_2_body`.
- **R8 (MUST, happy – PP-3246 / PP-3249 / PP-3252):** Given a sub-screen opened as in R5, R6 or R7 (locale
  `en-GB`) and its top bar title confirmed, when the top bar Back button is tapped, then the help menu is
  shown (not the camera screen).
- **R9 (MUST, error – language not applied):** Given a language test, when the per-app locale reported by
  the system after the switch is not the requested tag, then the test **fails** before the app starts,
  with the message `App locale '<tag>' not applied, system reports: <output>`. It does not continue in
  the device language.
- **R10 (MUST, error – no vacuous language pass):** Given the texts of R3 and R5–R7, when the expected
  text of a help item title in `en-GB` equals its expected text in `de-DE`, then the test fails on a
  precondition assert that names the resource. The guard covers `gc_title_help`,
  `gc_help_item_photo_tips_title`, `gc_help_item_supported_formats_title` and
  `gc_help_item_file_import_guide_title`. So a build where both languages resolve to the same strings
  cannot pass the German tests.
- **R11 (MUST, error – wrong screen):** Given any test, when the screen that opens is not the expected one,
  then the test fails on the top bar title wait with
  `AssertionError("Help screen title '<expected>' not shown within 5000 ms")`. No Back tap and no content
  check runs before the title of the screen under test is confirmed.
- **R12 (MUST, error – unsupported device):** Given a device below Android 13 (API 33), when the class
  runs, then every test is reported as skipped through a JUnit `Assume` with the message
  `Per-app language needs Android 13+`. It is not reported as passed.
- **R13 (MUST, async):** Given a screen change is a Navigation-component transaction, when a test asserts a
  screen after a tap, then it first waits for that screen's top bar title with a UiAutomator
  `waitForExists` (timeout `HELP_SCREEN_TIMEOUT_MS = 5_000`), and only then runs the content checks. Given
  the locale switch is applied by the system asynchronously, the rule polls the reported app locale for up
  to `APPLY_TIMEOUT_MS = 5_000` before R9 fails.
- **R14 (MUST, entry – Jira):** Given the mapping table above, when the implementation is done, then
  (a) the table is posted as a comment on PP-3885, with a note on the two typos in PP-3247's title;
  (b) a comment on PP-3886 lists which of the eleven cases the four iOS tests cover and which are gaps,
  after reading the bodies of `GiniHelpScreenUITests`; (c) PP-3243..PP-3253 get the label
  `android-automated`, merged with their existing labels (all eleven have none today). All three are
  drafted and shown to the user first, and posted only after the user confirms.
- **R15 (SHOULD, entry – stale docs):** Given `bs_build_and_upload.sh` names
  `HelpScreenTests#test7_clickHelpButtonAndVerifyContentOnHelpScreen` in two comments (lines 11 and 101),
  a method that does not exist, when the class is rewritten, then both examples name
  `HelpScreenTests#test01_helpMenu_showsTitleAndThreeItems`.
- **R16 (MUST, error – cleanup):** Given a test that set a per-app locale, when it ends (pass or fail),
  then the rule clears the per-app locale, so later classes on a local device run in the device language
  again.

## Affected modules

- `bank-sdk:example-app` — `src/androidTest` only: one test class rewritten, one page object rewritten,
  one new rule and one new helper under `ui/resources`, one new BrowserStack script, two script files
  updated. No `src/main` change.
- `gradle/libs.versions.toml` — added during the build, confirmed as needed by the user on 2026-12-03:
  `androidx-test` 1.6.1 → 1.7.0, `androidx-test-runner` 1.6.2 → 1.7.0, `androidx-test-junit`
  1.2.1 → 1.3.0, `espresso` 3.6.1 → 3.7.0. The catalog is shared, so every module's tests pick it up.
- `capture-sdk:sdk` — read only (the screens under test: `help/HelpFragment.kt`,
  `help/PhotoTipsHelpFragment.kt`, `help/SupportedFormatsHelpFragment.kt`,
  `help/FileImportHelpFragment.kt`, their adapters and layouts). No change.

## Public API impact

None. No production source set changes, and no `api/*.api` dump is touched. The feature has no public
entry point: an integrator's users reach the help screens through the camera screen of
`GiniBank`/`GiniCapture`, and this ticket only tests them.

## Technical conventions

1. **Language:** Kotlin, under
   `bank-sdk/example-app/src/androidTest/java/net/gini/android/bank/sdk/exampleapp/ui/`. Test classes and
   page objects are plain public classes like their neighbours (JUnit needs the test class public). No
   legacy Java is touched; `SupportedFormatsAdapter.java` and `AnalysisHint.java` are read only.
2. **UI:** no UI added or changed; no XML layout added or removed; no Compose.
3. **Architecture (test code):** page objects in `ui/screens/*`, test classes in `ui/testcases/*`, rules
   and helpers in `ui/resources/*`. No state, intent or effect classes. `HelpScreenTests` keeps
   `activityScenarioRule<MainActivity>()` and `GrantPermissionRule.grant(Manifest.permission.CAMERA)`,
   and adds `AppLocaleRule` with `@get:Rule(order = Int.MIN_VALUE + 1)` so it runs before the activity
   starts (precedent: `FraudWarningLandscapeTests.kt:65-66` with `LandscapeDarkModeRule`). It does not
   extend `WarningBottomSheetTestBase` and has no `RetryRule`.
4. **DI / async:** none. Waits use UiAutomator `waitForExists` and a poll loop like
   `LandscapeDarkModeRule.waitUntil`. No `Thread.sleep`, no `SimpleIdlingResource`.
5. **Strings/resources:** no new strings or assets. Expected texts come from
   `net.gini.android.capture.R.string.*`, resolved per locale by `HelpTexts`. Locale folders that exist
   in `capture-sdk:sdk`: `values` (German) and `values-en`. Resource-id selectors for UiAutomator use
   `AppResources.resId(name)` (`ui/resources/AppResources.kt:19`).
6. **Quality gates:** CI runs ktlint/detekt/lint for `bank-sdk:sdk` only (`bank-sdk.check.yml`). The gate
   for this change is that `bank-sdk:example-app:assembleDevExampleAppDebug` and
   `assembleDevExampleAppDebugAndroidTest` compile, plus the instrumented run. Jacoco/Sonar do not cover
   `androidTest`. Keep the neighbours' formatting.
7. **Comments in test code** follow the suite's convention: a class KDoc on the locale switch and the
   Android 13 precondition, and a one-line `/** PP-xxxx: … */` on each test naming its Xray case. Script
   comments name the Xray cases and add no class or test counts.
8. **Gradle** runs on JDK 17. No new dependency: `espresso-contrib` is not in the example app, so list
   scrolling uses UiAutomator `UiScrollable` (precedent: `ui/screens/ExtractionScreen.kt`).

## Design

### `AppLocaleRule` (new) — `ui/resources/AppLocaleRule.kt`

A JUnit `TestRule` (it needs the test's `Description`, so not `ExternalResource`). A small annotation in
the same file, `@AppLocale(val tag: String)`, marks a test method; a test without it runs in
`AppLocaleRule.ENGLISH = "en-GB"`. `AppLocaleRule.GERMAN = "de-DE"`. Both tags are the ones in the
example app's `res/xml/locale_configs.xml`.

`apply(base, description)`:

1. `Assume.assumeTrue("Per-app language needs Android 13+", Build.VERSION.SDK_INT >= 33)` (R12).
2. `UiDevice.executeShellCommand("cmd locale set-app-locales <pkg> --locales <tag>")`,
   where `<pkg>` is `InstrumentationRegistry.getInstrumentation().targetContext.packageName`
   (`net.gini.android.bank.sdk.exampleapp` for the dev flavor).
   Verified on 2026-11-27 on a Galaxy S24 Ultra (API 37, system languages `en-US,de-DE`): with `de-DE`
   the main screen, the camera screen and the help menu are German ("Hilfe", "Tipps für beste
   Ergebnisse", …); with `en-GB` they are English; the switch also applies to the running app. `--user`
   is left out: the current user is the default, and the option takes a numeric id.
3. Poll `cmd locale get-app-locales <pkg>` until its output contains `[<tag>]` (the output reads
   `Locales for <pkg> for user 0 are [de-DE]`), up to
   `APPLY_TIMEOUT_MS`; otherwise throw the `AssertionError` of R9 (R13).
4. `base.evaluate()` in `try`; in `finally` run `set-app-locales <pkg>` with no `--locales` option (R16;
   verified: the system then reports `[]`). Changed during the build: `--locales ""` sent through
   `UiDevice.executeShellCommand` keeps the quotes and leaves the app on `[und]`.

The rule exposes no locale. Changed during the build (self-review): each test names its expected locale
itself (`english` / `german` fields of `HelpScreenTests`), so a German test whose `@AppLocale` is missing
fails on the help menu title instead of passing in English.

### `HelpTexts` (new) — `ui/resources/HelpTexts.kt`

An `object` like `screens/FraudTexts.kt`. `string(@StringRes resId: Int, locale: Locale): String` returns
`targetContext.createConfigurationContext(Configuration(targetContext.resources.configuration).apply { setLocales(LocaleList(locale)) }).getString(resId)`.
The explicit configuration makes the expected text independent of what the running app shows, which is
what makes R5–R7 able to fail. `assertLanguagesDiffer()` implements the guard of R10 with Truth
`assertWithMessage(<resource name>)`.

### `HelpScreen` page object (rewrite) — `ui/screens/HelpScreen.kt`

The six item methods (`clickTipsForBestResults`, `assertTipsForBestResultsExists`, …) are only used by
`HelpScreenTests` and are replaced. `clickBackButton()` stays as it is (it finds the navigation button by
`gc_back_button_description`; `DefaultNavigationBarTopAdapter.setNavButtonType` sets that description,
`NavigationBarTopAdapter.kt:98-110`). New methods, each returning `HelpScreen`:

- `waitForTitle(expected: String)` — UiAutomator `waitForExists(HELP_SCREEN_TIMEOUT_MS)` on
  `UiSelector().text(expected)` inside `resourceId(AppResources.resId("gc_navigation_bar"))`; on timeout
  the `AssertionError` of R11. The title is `Toolbar.title`
  (`DefaultNavigationBarTopAdapter.setTitle`, `NavigationBarTopAdapter.kt:94-96`). The example app only
  swaps in `CustomNavigationBarTopAdapter` behind a configuration switch that is off by default
  (`ConfigurationViewModel.kt:248`).
- `assertHelpItems(expectedTitles: List<String>)` — reads the `gc_help_item_title` children of
  `gc_help_items` in order and compares the list with Truth `containsExactlyElementsIn(...).inOrder()` (R3).
- `clickHelpItem(title: String)` — `onView(allOf(withId(gc_help_item_title), withText(title), isDescendantOfA(withId(gc_help_items)))).perform(click())`.
- `assertListContains(listId: String, text: String)` — `UiScrollable(resourceId(listId)).scrollIntoView(UiSelector().text(text))`
  and assert it returned `true`, with a message naming the text. Used with `gc_tips_recycleview` (R5) and
  `gc_formats_list` (R6).
- `assertScreenContains(text: String)` — `onView(withText(text)).perform(scrollTo()).check(matches(isDisplayed()))`
  for the file import screen, whose content is a `ScrollView` (`gc_fragment_file_import_help.xml:21`) (R7).

Constant: `HELP_SCREEN_TIMEOUT_MS = 5_000L` as `const val` in a `private companion object`.

### `HelpScreenTests` (rewrite) — `ui/testcases/HelpScreenTests.kt`

Fields: `mainScreen`, `onboardingScreen`, `captureScreen`, `helpScreen`, as today. A private
`openHelpMenu()` does the common start (photo-payment button, skip onboarding, assert camera, tap help,
`HelpTexts.assertLanguagesDiffer()`, `waitForTitle(gc_title_help in the test's locale)`). The help button
is clicked with `HelpScreen.openFromCamera()` (a `performClick`, as `CaptureScreen.clickFilesButton`): the
camera screen can block the main thread for over a second at start, which turned Espresso's tap into a
long press in one run. The German tests carry
`@AppLocale(AppLocaleRule.GERMAN)`.

| Test | Steps after `openHelpMenu()` | Requirements |
| --- | --- | --- |
| `test01_helpMenu_showsTitleAndThreeItems` | `assertHelpItems` with the three titles | R3, R11 |
| `test02_helpMenu_back_opensCamera` | `clickBackButton()`; `assertTrue(captureScreen.checkScanTextDisplayed())` | R4 |
| `test03_photoTips_english` / `test05_photoTips_german` | `clickHelpItem`, `waitForTitle(gc_title_photo_tips)`, five `assertListContains` | R5, R9, R10, R13 |
| `test06_supportedFormats_english` / `test08_supportedFormats_german` | `clickHelpItem`, `waitForTitle(gc_title_supported_formats)`, six `assertListContains` | R6, R9, R10, R13 |
| `test09_fileImport_english` / `test11_fileImport_german` | `clickHelpItem`, `waitForTitle(gc_title_file_import)`, four `assertScreenContains` | R7, R9, R10, R13 |
| `test04_…`, `test07_…`, `test10_…_back_opensHelpMenu` | open the sub-screen, `waitForTitle` of it, `clickBackButton()`, `waitForTitle(gc_title_help)`, `assertHelpItems` | R8, R11 |

Each language pair shares one private function taking the locale, so English and German differ only in
the annotation.

SDK paths: the help button navigates to `HelpFragment`; an item tap calls
`HelpFragment.launchHelpScreen` → `HelpFragmentDirections.to…HelpFragment()`; Back on a sub-screen is
`popBackStack()`; Back on the help menu is `HelpFragmentDirections.toCameraFragment()`
(`HelpFragment.kt:103-115`). Each screen builds its own `IntervalClickListener`, so the 500 ms debounce
of one Back button does not swallow the Back tap on the next screen.

### BrowserStack scripts / docs — `bank-sdk/example-app/src/androidTest/scripts/`

- `bs_run_group_help.sh` (new, executable): modelled on `bs_run_group_onboarding.sh`. An array with
  `HelpScreenTests` and a comment naming the Xray case of each test; build name
  `group-help-<timestamp>`; header says no network is needed and that the language is switched per test.
- `bs_build_and_upload.sh`: add `bs_run_group_help.sh` to the wrapper list in the header (lines 13-23)
  and fix the two stale examples (R15).
- `bs_build_and_upload.md`: a "Help menu shard (PP-3885)" section with a table row for the new script,
  after "Onboarding shard (PP-3883)".
- `bs_run_group_ui.sh`, `bs_run_all_groups.sh`: unchanged.

### Jira (R14, after user confirmation)

Comments on PP-3885 and PP-3886, and the label `android-automated` on PP-3243..PP-3253, merged with
existing labels. Site `ginis.atlassian.net`.

## Test plan

The deliverable *is* the instrumented tests. No production class is added, so no unit test is added;
`AppLocaleRule` and `HelpTexts` are test helpers and are exercised by every test of the class.
Stack: JUnit4 + Espresso + UiAutomator (`waitForExists`, `UiScrollable`) + Truth + `ActivityScenarioRule`
+ `GrantPermissionRule`, matching the other classes in `ui/testcases`.

| Test class | New / extends | Tests | Requirements |
| --- | --- | --- | --- |
| `HelpScreenTests` | rewritten in place (decision 3) | 11 | R1, R3–R13, R16 |

Eleven tests is above the 3–6 band for a focused class. It is one test per Xray case, which is what the
ticket's first acceptance criterion asks for and what the Jira mapping needs; the six language tests are
three shared functions run in two locales.

Verification steps for /gini-build, in this order:

1. The locale switch itself is already proven by hand (see Design → `AppLocaleRule`). Nothing to probe.
2. `./gradlew bank-sdk:example-app:assembleDevExampleAppDebug bank-sdk:example-app:assembleDevExampleAppDebugAndroidTest`
   compiles (JDK 17).
3. Local run of R1's command (one class). All 11 pass. Run once with the device in English and once in
   German.
4. Local negative checks, not committed: (a) remove `@AppLocale` from `test05` — it must fail on the
   title wait (R11 proves the German assertions are real); (b) make the rule request the tag `fr-FR` —
   the test must fail with R9's message.
5. BrowserStack: `bs_run_group_help.sh` (`BS_USER`/`BS_KEY` from the shell environment). The build in
   project `gini-mobile-android` shows the class passing on both default devices (R2).
6. Jira drafts (R14) are shown to the user and posted only after confirmation.

### Not tested

- Tip body texts, tip images, the format icons and the two file-import illustrations. The Xray titles
  name the option and the language only; titles and section texts prove both.
- Configuration-dependent rows of the formats screen: the QR-type rows, the Wero row, "E-Invoices" and
  "Photos of monitors or screens". They depend on backend configuration flags
  (`SupportedFormatsAdapter.java:23-24`) and are not stable on a fresh install.
- The "only illustrations" snackbar of the file import screen (shown once, 500 ms after the screen opens).
- Custom help items, a help menu with one item only (it opens that item directly), the custom top bar and
  the bottom navigation bar. They need configuration switches and are not in this folder.
- The system Back key. The titles say "Back button"; the tests use the top bar button.
- Landscape, tablet layouts, TalkBack and font scaling (WCAG folders). Analytics events.
- Devices below Android 13: the class is skipped there (R12). Left to manual QA if such a device matters.

## Out of scope

- Any change to `capture-sdk`, `bank-sdk:sdk` or the example app's `src/main`.
- A language parameter in `bs_build_and_upload.sh` or a second BrowserStack build.
- Changes to other test classes, `bs_run_group_ui.sh`, `bs_run_all_groups.sh`, `bs_run_group_smoke.sh`
  or `bs_run_release.sh`.
- Writing steps into the Xray cases, fixing their titles, or producing an import CSV.
- The iOS implementation (PP-3886). Only the gap list is produced.

## Open questions

1. **English-only device (minor).** The locale switch was verified on a device whose system languages
   are `en-US,de-DE`. BrowserStack devices have English only. German comes from the default `values`
   folder, which needs no German system language, so the same result is expected there; the first
   BrowserStack run of `bs_run_group_help.sh` (verification step 5) confirms it. If the German tests
   fail only there, raise the "separate German BrowserStack build" fallback with the user.
   **Resolved on 2026-12-03:** BrowserStack build `group-help-20261203-180608`
   (id `a8bdc21ab0b6e02d17adeb9a6976e6e016cb9142`, project `gini-mobile-android`) passed 11/11 on
   Google Pixel 9 and Google Pixel 10 Pro (Android 16), German tests included. No fallback needed.

## Implementation plan
- [x] 1. `bank-sdk:example-app` androidTest: new `ui/resources/AppLocaleRule.kt` (+ `@AppLocale`) and `ui/resources/HelpTexts.kt` (requirements 9, 10, 12, 13, 16)
- [x] 2. `bank-sdk:example-app` androidTest: rewrite the page object `ui/screens/HelpScreen.kt` (requirements 11, 13)
- [x] 3. `bank-sdk:example-app` androidTest: rewrite `ui/testcases/HelpScreenTests.kt` with the eleven tests (requirements 1, 3, 4, 5, 6, 7, 8)
- [x] 4. Scripts and docs: new `bs_run_group_help.sh`, update `bs_build_and_upload.sh` and `bs_build_and_upload.md` (requirements 2, 15)
- [x] 5. Verify locally: both APKs compile, the class passes with the device in English and in German, the two negative checks fail as specified (requirements 1, 9, 11)
- [x] 6. BrowserStack run of `bs_run_group_help.sh`; Jira drafts shown to the user and posted only after the user confirms (requirements 2, 14)
  Posted on 2026-12-03: comment 70167 on PP-3885, comment 70168 on PP-3886, label `android-automated` on PP-3243..PP-3253.

# PP-4163 — Help (lane A, feature 2)

Branch `PP-4163-Help-UI-Automation`, from `origin/release/bank-sdk-4.10.0`.
Source: the Xray cases PP-2936, PP-2937, PP-2938 (Feature "Help", ticket PP-4163).

Builds on `specs/PP-3885-feature.md`: `HelpScreenTests` sets the per-app language with `AppLocaleRule`
(`@AppLocale(ENGLISH|GERMAN)`), expected texts come from `HelpTexts.string(resId, locale)` (a
configuration that holds only that locale), and `HelpTexts.assertLanguagesDiffer()` guards against an
English fallback. The help screens are local SDK UI; only the e-invoice row of Supported formats follows the backend client configuration, which the camera fetches when it opens.

## Case → test → gap

| Xray | Case | Existing test | Gap → what this branch adds |
|---|---|---|---|
| PP-2936 | Help option shown with the default help config | `HelpScreenTests#test01_helpMenu_showsTitleAndThreeItems` (taps the camera help button) | Android has no Help on/off switch: the camera screen always offers Help. Add a test that checks the example app's default help configuration (Configuration screen: "supported formats screen" on, "custom help items" off), then the help button is displayed on the camera screen and opens the menu with exactly the three default items. |
| PP-2937 | Tips screen texts | `#test03_photoTips_english`, `#test05_photoTips_german` (title + 5 tip titles) | Also assert the five tip descriptions in EN and DE, and that the list shows exactly the five title/description pairs in order (the "Useful tips" header is not shown here: `PhotoTipsHelpFragment` builds the adapter without it). |
| PP-2938 | Supported formats screen texts (`isSupportedFormatsHelpScreenEnabled = true`) | `#test06_supportedFormats_english`, `#test08_supportedFormats_german` (headers + 4 entries) | Assert every entry the SDK lists for the example app's configuration (`SupportedFormatsAdapter`): supported entries incl. the QR code entry, "photos of monitors or screens" (the SDK lists it in the supported section), the unsupported entry (handwriting) and the e-invoice entry when e-invoice is on, in EN and DE. |

## Not automated

- "Text matches the Figma design" (PP-2937, PP-2938): the tests assert that every text the SDK ships
  for these screens is shown in the right language; pixel/layout comparison with Figma is visual and
  stays manual.

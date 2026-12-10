# PP-4163 — Skonto (lane B, feature 1)

Ticket: https://ginis.atlassian.net/browse/PP-4163 · Plan: `~/Desktop/pp-xray-cleanup/tickets/PP-4163-parallel-plan.md`
Branch: `PP-4163-Skonto-UI-Automation` (from `origin/release/bank-sdk-4.10.0`)
Cases: 8 rows of `ticket1_partly_covered_50.csv` (Feature = Skonto). Full Xray steps taken from
`test-cases/pp-4157.csv` / `tickets-ios/ios_ticket5_skonto_32.csv` (the CSV only carries step 1).
Earlier decisions: `specs/PP-3916-feature.md` (real backend for Skonto + RA, mock for date edge cases,
colours not tested, SDK strings resolved at runtime).

## Language and orientation

The Xray steps quote German labels ("Mit Skonto", "Aktiviert", "Ohne Skonto", "Zahlung fortsetzen" — Android's button reads "Bestätigen und weiter", see mismatches),
so every extended test runs with `@AppLocale(AppLocaleRule.GERMAN)` and compares against the
German string resolved from the SDK's `R.string` (not `withText(R.string…)`). No case names an
orientation: portrait, except the calendar icon, which only has semantics in phone landscape
(see gaps). Both BrowserStack devices are phones on Android 16 (Pixel 9, Pixel 10 Pro).

## Case → test → gap

Fixtures: `skonto_valid.jpeg` (500,00 € full, 485,00 € after 3 %, due 19.08.2028) and
`skonto_past.pdf` (expired, due 08.08.2025, percentage from the API).

| Xray | Step / expected | Test | Today | Added |
|---|---|---|---|---|
| PP-2756 | toggle ON | `SkontoScreenTests#test1_…` | yes | – |
| PP-2756 | "Aktiviert" next to "Mit Skonto" | test1 | no | label shown once, in the "Mit Skonto" row |
| PP-2756 | due date + percentage in hint | test1 | no | hint = German normal message with "3%" (Android shows remaining days, not the date) |
| PP-2756 | discounted amount, EUR | test1 | no | final-amount field = 485,00, trailing "EUR" |
| PP-2756 | due date in date field | test1 / test4 | yes (test4) | asserted in test1 too |
| PP-2756 | calendar icon | test1 | no | phone landscape: calendar button present |
| PP-2756 | no "Aktiviert" next to "Ohne Skonto" | test1 | no | label count = 1 |
| PP-2756 | green dot | – | – | **not automatable**: colour |
| PP-2790 | toggle on, no alert after open | test1 | toggle only | no info dialog before any dismiss |
| PP-2790 | hint green | – | – | colour **not automatable**; hint text is the normal (success) message |
| PP-2790 | tap hint → no alert | test1 | no | tap banner, no dialog |
| PP-2757 | toggle OFF | `#test2_…` | yes | – |
| PP-2757 | no "Aktiviert" next to "Mit Skonto" | test2 | no | label only in the "Ohne Skonto" row |
| PP-2757 | discounted price is text, no EUR | test2 | no | final-amount field disabled, no trailing "EUR" node (see mismatch) |
| PP-2757 | due date is text, no calendar icon | test2 | no | date field disabled; landscape: no calendar button |
| PP-2757 | full price is input with EUR | test2 | no | full-amount field enabled, trailing "EUR" |
| PP-2759 | tap "Zahlung fortsetzen" → amount without discount | test2 | no | proceed button text (German), extraction `amountToPay` = 500.00 |
| PP-2765 | change due date → value changed | `#test4_…` | no | pick today + 7 in the picker, field shows it |
| PP-2780 | picker defaults to Skonto due date | test4 | no | 19.08.2028 day cell selected |
| PP-2780 | selectable today … today + 6 months | test4 | no | yesterday disabled, today enabled, +6 months − 1 day enabled, +6 months + 1 day disabled |
| PP-2780 | all input fields trigger picker | test4 | yes | the date field is the only date input; tap opens the picker |
| PP-2785 | RA on → Skonto screen not displayed | `SkontoReturnAssistantTests#test1_…` | implied | standalone Skonto screen absent on the RA screen |
| PP-2787 | toggle off, alert after open | `#test6_…` | toggle only | info dialog with the German "expired" text |
| PP-2787 | hint red | – | – | colour **not automatable**; hint text is the expired (error) message |
| PP-2787 | tap hint → alert | test6 | no | dialog again |
| PP-2787 | date → today → hint "last day" | test6 | no | hint = pay-today message (switch turned on first, see mismatch) |
| PP-2787 | tap hint → alert text changes | test6 | no | dialog = pay-today dialog text |
| PP-2787 | date → future → hint OK | test6 | no | hint = normal message, 7 days |
| PP-2787 | tap hint → alert text changes | test6 | no | **Android: no alert** (see mismatch) |

## Android vs. Xray mismatches (tests assert Android)

| Xray | Xray expects | Android today (code) |
|---|---|---|
| PP-2756 step 3 | due date in hint | hint shows remaining days + percentage (`…_info_banner_normal_message`) |
| PP-2757 item 4 | discounted price without EUR | disabled `GiniAmountTextInput` adds the currency inline (`DecimalInputVisualTransformation`, `isCurrencyCodeDisplay = !enabled`); the trailing "EUR" node is gone |
| PP-2787 step 3 | change date while expired | the date field is disabled while the switch is off (`clickable(isActive)`); the test switches it on first |
| PP-2787 step 6 | alert text changes for a future date | no edge case → banner not clickable (`clickable = edgeCase != null`), no alert — same as PP-2790 step 2 |
| PP-2759 | button "Zahlung fortsetzen" | the button reads "Bestätigen und weiter" (`gbs_skonto_section_footer_continue_button_text`); the test asserts that label |
| PP-2785 | Skonto screen never shown with RA on | holds only when the invoice also extracts line items; with Skonto only, the standalone screen still shows |

## Not automatable

- Colours: green dot / green hint (PP-2756, PP-2790), red hint (PP-2787). Not exposed to UiAutomator;
  the banner text variant that selects the colour is asserted instead.
- Calendar icon in portrait: `GiniTextInput(isDate = true)` clears the field's semantics, so the icon is
  not in the tree; it is asserted in phone landscape, where it is a button with a content description.

## Date sensitivity

test4 and test6 compute "today" and skip within 30 minutes of local midnight. They also skip when the
device clock is west of UTC: `getSkontoSelectableDates` starts the window at local midnight while Material 3
passes each day as UTC midnight, so today is not selectable there. Not skipped on BrowserStack (both runs).

## Known limitations

- The calendar-button checks (test1 present, test2 absent) assume a phone: on a tablet the SDK shows no
  landscape calendar button, so test1 would fail and test2's check would prove nothing. Both BrowserStack
  devices are phones.
- PP-2785: `openReturnAssistant()` already fails when the standalone Skonto screen shows instead of the
  RA screen; the extra `isScreenDisplayedNow()` check in test1 states that explicitly.

## Result

BrowserStack green on Pixel 9 + Pixel 10 Pro (Android 16): `SkontoScreenTests` build
`45e4f39825f2cde63f1c23fec79661cfe625d455` (6/6 each), `SkontoReturnAssistantTests` build
`d69216d33f7e498d7ff0f74c24ee2f3937ded5e6` (5/5 each).

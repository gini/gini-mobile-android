# PP-4163 — Return Assistant (lane B, feature 2)

Ticket: https://ginis.atlassian.net/browse/PP-4163 · Plan: `~/Desktop/pp-xray-cleanup/tickets/PP-4163-parallel-plan.md`
Branch: `PP-4163-Return-Assistant-UI-Automation`, cut from `PP-4163-Skonto-UI-Automation` (rule 4: both touch the
Skonto/RA page objects; rebase onto `release/bank-sdk-4.10.0` once the Skonto PR merges).
Cases: 7 rows of `ticket1_partly_covered_50.csv` (Feature = Return Assistant); full steps from `test-cases/pp-4157.csv`.

## Language and orientation

No case quotes German or names an orientation: device language, portrait — as the existing classes run.
Expected SDK texts are resolved from `R.string`, not hard-coded.

## Fixture

`Testrechnung-RA-1.pdf` (Klarna / ZOETOP, scan, real backend), read from the rendered page:

| Position | Qty | Price |
|---|---|---|
| Jeans mit Riss, geradem Beinschnitt ohne Tasche | 1 | 19,00 |
| T-Shirt mit gerollten Ärmeln und Buchstaben Grafik | 1 | 5,99 |
| Transportversicherung | 1 | 1,99 |
| Versandkosten (add-on, "Other charges") | – | 4,50 |
| Gesamtsumme | | 31,48 |

## Case → test → gap

| Xray | Expected | Test | Gap today | Added |
|---|---|---|---|---|
| PP-2850 | + tapped 5× → quantity up by 5 | `DigitalInvoiceEditButtonTests#test4_increaseQuantityByTappingPlus` | helper taps 4× (1 → 5) | tap exactly 5×: field 1 → 6, row shows 6× after save |
| PP-2851 | quantity 0 → cannot go below 1 | `#test6_verifyThatMinimumQuantityIs1` | `assertNotEquals(1, Boolean)` always passes | after typing 0 the field reads 1; after save the row shows 1× |
| PP-2853 | change, cancel → details intact | `#test8_clickCancelButtonAndVerifyItemDetailsRemainUnchanged` | nothing changed before cancel; name reader returns `Unit` | edit name + quantity, cancel; row name and quantity equal the values read before |
| PP-2857 | onboarding text **and image** | `DigitalInvoiceScreenTests#test1_digitalInvoiceOnboardingScreenIsDisplayed` | image not asserted | `digital_invoice_image_container` shown with a non-empty illustration |
| PP-2879 | RA on → digital invoice with all items | `DigitalInvoiceScreenTests#test1_…` | RA not set; items not checked | RA enabled explicitly; after "Get started" the two extracted articles are listed, nothing else (see mismatches) |
| PP-2858 | switch off → greyed out, subtracted from total | `#test2_disableToggleSwitchToRemoveItemFromList` | direction/amount not asserted | total after = total before − that item's gross price; row disabled |
| PP-2863 | other charges shown, total includes them | `#test5_verifyAdditionalChargesOnDigitalInvoice` | total not checked | add-on row 6,49; total = sum of line items + add-ons = 31,48 |

## Not automatable

- "Greyed out" (PP-2858) as a colour: asserted as the row's disabled state, which is what greys it.
- Taxes (PP-2863): the fixture has no tax line; the total is checked to include the add-on.

## Mismatches (tests assert what the app shows)

| Xray | Xray expects | Android today |
|---|---|---|
| PP-2879 | all invoice positions listed | the API extracts the two articles as line items; the printed "Transportversicherung" (1,99) is folded into the "Other charges" add-on, so the list has 2 items (BrowserStack build 57b22947) |
| PP-2863 | other charges shown | "Other charges" reads 6,49 = Transportversicherung 1,99 + Versandkosten 4,50; total 31,48 as printed |

## Result

BrowserStack green on Pixel 9 + Pixel 10 Pro (Android 16), both classes in one build:
`b6b3ba7edd3568e608a93c477ee90323945c5584` (18/18 each). Self-review fixes applied before that run:
test8 waits for the discarded name and fails if it reaches the row; test1 requires the illustration
to have content; test6 taps + before typing 0; test2 uses the row-based switch.

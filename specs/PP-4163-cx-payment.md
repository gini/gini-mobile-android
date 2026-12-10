# PP-4163 — CX Payment (lane C, feature 4)

Ticket: PP-4163 · Plan: `~/Desktop/pp-xray-cleanup/tickets/PP-4163-parallel-plan.md` ·
Cases: `ticket1_partly_covered_50.csv`, Feature = "CX Payment" (5 cases) ·
Branch: `PP-4163-CX-Payment-UI-Automation`, **from `PP-4163-Review-UI-Automation`** (plan rule 4; that branch
is stacked on the Import branch). PR must say "depends on" the Review PR.

No case states a language or orientation → device default, portrait.

## Test document

- SEPA: existing `sepa_invoice.pdf`.
- Cross-border: `cx_invoice.pdf`, copied unchanged from the public `gini-mobile-ios` repo
  (`BankSDK/GiniBankSDKExample/GiniBankSDKExampleUITests/TestSamples/TestSamplesForBS/cx_invoice.pdf`, commit
  ba876828a), where the iOS UI tests already use it. Chosen 2026-12-10 instead of the unpublished
  `CrossBorder_2025_Q3` documents, which look like real invoices.

## Case → test → gap

| Xray | Expected | Covered today | Plan |
| --- | --- | --- | --- |
| PP-2448 | Default tag (SEPA): import SEPA invoice → Transaction Summary shows SEPA rows (iban, bic, amountToPay, paymentRecipient, paymentPurpose, instantPayment, paymentDueDate, paymentState — "e.g.") | ProductTagConfigurationTests#test1 (tag only), SmokeJourneyTests#test1 (IBAN only) | New test: default settings → import → assert the SEPA rows |
| PP-2449 | Explicit SEPA (CX on → off) → import SEPA invoice → SEPA rows | ProductTagConfigurationTests#test2 (tag only) | New test: toggle CX on/off in settings → import → SEPA rows |
| PP-2450 | CX on → import cross-border invoice → rows creditorName, creditorAccountNumber, instructedAmount, currency, creditorCountry ("e.g."), all editable | ProductTagConfigurationTests#test3 (tag only) | New test: CX on → import `cx_invoice.pdf` → CX rows present and editable |
| PP-2464 | SEPA regression: rows iban, bic, amountToPay, paymentRecipient, paymentPurpose, paymentReference, instantPayment present + editable; no creditorAccountNumber/creditorCountry/instructedAmount; Skonto/RA routing if triggered; edit IBAN + purpose, Done → transfer summary sent with new values | ExtractionScreenTests#test2–5 (edit single rows) | New test: SEPA rows present + editable, CX rows absent, edit IBAN `DE89 3704 0044 0532 0130 00` + purpose "Test" → values shown, Transfer summary tapped. Steps 5/6 are conditional; `sepa_invoice.pdf` triggers neither (Skonto/RA routing is lane B's tests). "Sent with the new values" only if observable without a production change. |
| PP-2471 | SEPA explicit, QR on → camera label "Scan invoice or QR code" | ReviewScreenTests#test5/test6 (label reached via Review) | New test: settings CX on → off → Photopayment → label equals `gc_camera_info_label_invoice_and_qr` |

Row lists marked "e.g." are asserted for the keys the backend actually returns for the document; any listed key
the document does not produce is recorded here and in Jira, not silently dropped.

## Result

- New tests: `ProductTagConfigurationTests#test6` (PP-2448), `#test7` (PP-2449), `#test8` (PP-2450),
  `#test9` (PP-2471, network-free) and `ExtractionScreenTests#test7` (PP-2464). No existing test changed or renamed.
- Every example row the cases list came back filled for these documents, so nothing was dropped:
  `sepa_invoice.pdf` → iban, bic, amountToPay, paymentRecipient, paymentPurpose, instantPayment, paymentDueDate,
  paymentState; `cx_invoice.pdf` → creditorName, creditorAccountNumber, instructedAmount, currency,
  creditorCountry (all editable).
- Code facts that bound the checks: in SEPA mode the example app pads the 7 editable keys with empty rows,
  so SEPA rows are asserted *filled*; "editable" = the row's EditText is enabled; CX keys cannot become rows in
  SEPA mode, so the PP-2464 "absent" check guards the SEPA/CX split.
- PP-2464 "sent with the new values": the backend call returns nothing the app can observe. The test checks
  the transaction the example app stores from the same object it passes to `GiniBank.sendTransferSummary`
  (proves what was sent, not what the backend received). Steps 5/6 (Skonto/Return Assistant routing) are
  conditional and not triggered by `sepa_invoice.pdf`; lane B's Skonto/RA tests cover those screens.
- BrowserStack (Pixel 9 + Pixel 10 Pro, Android 16), green: `ProductTagConfigurationTests`
  `c4169aa6af8724f4e48b52232092239303b7249c` (9/9 per device), `ExtractionScreenTests#test7`
  `945a2948e7358b86575a3833bf09df101cad205a` (1/1 per device). All status codes 0 (none skipped).
- Gates: `assembleDevExampleAppDebugAndroidTest`, `ktlintCheck` green. Self-review: one open warning
  (example-key lists) resolved by the run; two KDoc overclaims fixed.

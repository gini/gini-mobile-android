# PP-4163 — Import, Upload and Open With (lane C, feature 1)

Ticket: PP-4163 · Plan: `~/Desktop/pp-xray-cleanup/tickets/PP-4163-parallel-plan.md` ·
Cases: `ticket1_partly_covered_50.csv`, Feature = "Import, Upload and Open With" (3 cases) ·
Branch: `PP-4163-Import-Upload-and-Open-With-UI-Automation` (from `origin/release/bank-sdk-4.10.0`)

Earlier decisions read first: `specs/PP-3920-feature.md` (No Results: import-sourced documents never show
"Retake images"; mock backend only for camera-sourced cases), `specs/PP-3499-feature.md` (HEIC import goes
through Photos, MediaStore entry must carry the real mime type), `specs/PP-3918-feature.md` /
`PP-3478` (file-import error dialogs). No case states a language or an orientation, so the tests run in the
device default (portrait), and strings are asserted by `net.gini.android.capture.R.string.*` like their
neighbours.

## Case → test → gap

| Xray | Case (expected result) | Covered today | Gap | Plan |
| --- | --- | --- | --- | --- |
| PP-2956 | Upload a multiple-pages valid invoice → analysed by the backend, fields extracted, user lands on the extraction screen | `OpenWithTest#opening_images_with_{Main,Splash,CaptureFlowHost}Activity_launches_Bank_SDK`: two JPEGs through *open with*, extractions list displayed | Not uploaded through the in-app upload option; no extracted value asserted | **New** `ImportPdfImageTests#test5_uploadMultiplePagesValidInvoiceShowsExtractions`: two pages of `sepa_invoice.png` put into the gallery, both picked in the SDK's photo picker (Files → Photos, multi-select), Review screen shows both pages, Process → extraction screen with the IBAN extraction filled. Open-with tests get the key in KDoc as the second entry path. |
| PP-2958 | Upload a single-page invalid invoice → an "Error" dialog | `NoResultsTests#test1` (non-invoice picture → No Results, all screen texts asserted, Enter manually → main screen) | The case expects an error dialog; Android shows No Results for a readable non-invoice | **Decided 2026-12-09 (developer): the Android expected result is the No Results screen.** Mapped to `NoResultsTests#test1` (KDoc). No new test. QA is asked on PP-2958 to update the expected result. The error dialog (technically broken file) is not part of this case. |
| PP-2967 | Photo upload formats (Files → Photos); no expected result given | JPEG: `ReviewScreenTests#test1_reviewUploadedInvoice` (review reached); PNG: `SmokeJourneyTests#test2_uploadPictureShowsExtractions` (extraction); HEIC: `ImportPdfImageTests#test4_uploadHeicPhoto` (review reached) | No GIF import | **New** `ImportPdfImageTests#test6_uploadGifPhoto`: a GIF invoice asset (`sepa_invoice.gif`, converted from `sepa_invoice.png`) inserted into MediaStore as `image/gif`, imported via Photos → Review screen reached (same bar as JPEG/HEIC). GIF is a supported import type (`FileImportValidator`, `MimeType.IMAGE_GIF`; uploaded as-is per `PhotoFactory`). KDoc names PP-2967 on all four format tests. |

## Shared infrastructure (additions only)

- `ui/resources/ImageUploader.kt`: the private `mimeTypeOf` maps unknown extensions to `image/png`, so a
  `.gif` would be stored as PNG and the test would pass for the wrong reason. Rule 3 forbids changing it;
  add a **new** public method that inserts an asset with an explicit mime type instead.
- `ui/screens/ReviewScreen.kt`: add (only) what is needed to read the number of pages on the Review screen.
- New asset `src/androidTest/assets/sepa_invoice.gif` (test APK only).

## Not automatable / not automated

None. PP-2958's "Error dialog" wording does not match Android; the developer decided that the No Results
screen is the expected result (2026-12-09).

## BrowserStack

Classes changed with runtime effect: `ImportPdfImageTests` (2 new tests). KDoc-only: `OpenWithTest`,
`NoResultsTests`, `ReviewScreenTests`, `SmokeJourneyTests`. `NoResultsTests` is also run, for the PP-2958 evidence.
Run: `ImportPdfImageTests` (and the KDoc-only classes are not re-run).

## Result

- New tests: `ImportPdfImageTests#test5_uploadMultiplePagesValidInvoiceShowsExtractions` (PP-2956) and
  `#test6_uploadGifPhoto` (PP-2967). KDoc mappings were added in `OpenWithTest`, `NoResultsTests`,
  `ReviewScreenTests` and `SmokeJourneyTests`.
- Additions to shared code: `ReviewScreen.pageCount()` (tab count of `gc_tab_indicator`, one tab per page,
  `MultiPageReviewFragment.setupTabIndicator`), `ImageUploader.copyImageToGalleryWithMimeType()` and
  `ImageUploader.deleteOwnImagesExceptMimeType()`. The second one leaves the GIF as the only own picture, so
  test6 cannot pass on another format.
- test5 turns Return Assistant and Skonto off, for the same reason as `SmokeJourneyTests`: otherwise the
  SEPA invoice can route to the Skonto or digital-invoice screen.
- `ReviewScreen.waitForProcessButtonEnabled()` was added too: the SDK keeps Process disabled until every
  page has uploaded, and a tap on it before then is ignored (this made test5 red on the Pixel 9 in round 3).
- BrowserStack (ImportPdfImageTests, Pixel 9 + Pixel 10 Pro, Android 16). The final green build is
  `fa7e2d98e7b3d3a5031d7f6d6b473ea015735eda`, 6/6 on each device. Earlier rounds:
  - `b7e7b385…`: green.
  - `9f798764…`: red, because the Gini API was returning "Service is unavailable".
  - `90fef864…`: red, test5 on the Pixel 9 only (the Process race above).
- PP-2958 evidence: `NoResultsTests` on BrowserStack, build `a83c407c9bb3aa14f479e2d7761f3a6ed8ddf92c`, green on both
  devices (2/2 each).
- Gates: `assembleDevExampleAppDebugAndroidTest` and `ktlintCheck` are green. `bank-sdk:example-app:detekt`
  fails on 15 existing issues, all in `src/main`, none of them in files this change touches.

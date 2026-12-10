# PP-4163 — Review (lane C, feature 3)

Ticket: PP-4163 · Plan: `~/Desktop/pp-xray-cleanup/tickets/PP-4163-parallel-plan.md` ·
Cases: `ticket1_partly_covered_50.csv`, Feature = "Review" (3 cases) ·
Branch: `PP-4163-Review-UI-Automation`, **from `PP-4163-Import-Upload-and-Open-With-UI-Automation`**
(plan rule 4: the Import commit a32ba3d12 also touches `ReviewScreenTests`/`ReviewScreen` and is not merged
yet). PR must say "depends on" the Import PR and be rebased once that merges.

Earlier decisions: `specs/PP-4163-import-upload-open-with.md` (`ReviewScreen.pageCount()` counts the
`gc_tab_indicator` tabs; the SDK keeps Process disabled until all pages have uploaded). No case states a
language or orientation → device default, portrait. No other spec touched `ReviewScreenTests`.

## SDK facts

- Tapping a page on the Review screen opens `ZoomInPreviewFragment` (`gc_fragment_zoom_in_preview.xml`:
  `RotatableTouchImageViewContainer` `gc_rotatable_img_container` + close button `gc_action_close`). The
  image is a `com.ortiz.touch.TouchImageView`; `getCurrentZoom()` is 1.0 at rest and grows with a pinch-out.
- The Review screen's "+" (`gc_add_page`) returns to the camera with the document kept; a page added from
  there (camera shot or Files → Photos import) is appended to the same multi-page document.

## Case → test → gap

| Xray | Case (expected) | Covered today | Gap | Plan |
| --- | --- | --- | --- | --- |
| PP-2881 | Tap the page → full screen with pinch-to-zoom; invoice is zoomed | `ReviewScreenTests#test2_pinchToZoomInvoice` (taps + pinches, asserts nothing) | Full-screen view and zoom never asserted | **Extend test2**: after the tap, assert the zoom preview is shown; pinch out **on the preview image**; assert `TouchImageView.getCurrentZoom() > 1`. New `ReviewScreen` methods (additions). test3 calls test2 and keeps working. |
| PP-2883 | Cancel the uploaded invoice → back to the app | `ReviewScreenTests#test4_cancelUploadedInvoice` (result of the main-screen check discarded) | No assertion | **Extend test4**: `assertTrue(mainScreen.assertDescriptionTitle())` with a message. |
| PP-2885 | Add more pages | `ReviewScreenTests#test6_addMorePagesToUploadedInvoice` (stops at the camera) | No second page added | **Extend test6**: from the camera, import a second picture through Files → Photos, then assert the Review screen shows **2** pages (`ReviewScreen.pageCount()`). A camera shot is not used: BrowserStack cannot inject camera images (the shot would be of the device rack). |

## Shared infrastructure (additions only)

- `ui/screens/ReviewScreen.kt`: new zoom-preview methods (shown? / pinch on preview / current zoom).

## Result

- Extended `ReviewScreenTests#test2_pinchToZoomInvoice` (PP-2881), `#test4_cancelUploadedInvoice` (PP-2883) and
  `#test6_addMorePagesToUploadedInvoice` (PP-2885). No test added or renamed.
- test2 no longer calls `ReviewScreen.pinchToZoomInvoice()`. After the tap its "Document page" selector also
  matches the preview image, so its pinch would pre-zoom the preview and make the zoom assertion
  meaningless. The method is unchanged (additions-only rule) and is now unused; deleting it is up to the developer.
- Additions to shared code: `ReviewScreen.clickDocumentPage()`, `isZoomPreviewShown()`,
  `pinchOutZoomPreview()`, `zoomPreviewCurrentZoom()`.
- BrowserStack (`ReviewScreenTests`, Pixel 9 + Pixel 10 Pro, Android 16): build
  `7253ad3ccc175a8920746548b4a57bbe163e272f`, green, 6/6 on each device.
- Gates: `assembleDevExampleAppDebugAndroidTest` and `ktlintCheck` are green. The self-review found nothing.

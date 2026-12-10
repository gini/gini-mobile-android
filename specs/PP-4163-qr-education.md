# PP-4163 — QR Education (lane A, feature 3)

Branch `PP-4163-QR-Education-UI-Automation`, from `origin/release/bank-sdk-4.10.0`.
Source: the Xray cases PP-1578, PP-3125 (Feature "QR Education", ticket PP-4163).

Builds on `specs/PP-3478-feature.md` / `PP-3918-feature.md` and the KDoc of
`IngredientBrandEducationTests`: the invoice education on the Analysis screen needs the mock's
`isQrCodeEducationEnabled`, a camera photo (photo flow type; BrowserStack's camera sees the device
rack — never assert on the photo), the first two analyses, and system animations ON
(`BS_DISABLE_ANIMATIONS=false`, as `bs_run_group_ingredientbrand_education.sh` sets).

SDK UI (`AnimatedEducationMessageWithIntro` / `EducationMessage`): the intro "In case you didn't
know..." for 1.5 s, then the message (`gc_invoice_education_message`, "You can upload PDFs, images,
or GIFs") for 3 s. Under each message a text "analyzing" + 0–3 animated dots
(`animatedCharsLoadingIndicatorAsState`, one step every 400 ms). That text is cleared from semantics;
the column's content description is "<message>\n<gc_invoice_education_content_description>".

## Case → test → gap

| Xray | Case | Existing test | Gap → what this branch adds |
|---|---|---|---|
| PP-1578 | FÜ education shown with 3-dots animation; no tips at the bottom | `IngredientBrandEducationTests#test1`, `#test2` (education shown, no tip) | Assert the loading part: the education's description carries "analyzing invoice in progress", and the dots animate — screenshots of the education message area taken a few hundred ms apart during the message must differ while the message stays the same. Keep the "no tip" assertion. |
| PP-3125 | Take photo, portrait + light: intro, then "You can upload PDFs, images, or GIFs" | `IngredientBrandEducationTests#test1` (either text) | New test: light mode and portrait pinned (assert both), then the intro message is seen first and the upload message after it, in that order. |

## Not automated

- What the dots look like (spacing, font) and the fade between intro and message: visual, manual.

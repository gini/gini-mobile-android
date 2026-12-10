# bs_build_and_upload.sh

Builds the `example-app` and Espresso test suite APKs, uploads them to BrowserStack along with media files, and triggers a test run. By default runs the full `net.gini.android.bank.sdk.exampleapp.ui.testcases` package on both target devices; pass a fully qualified class name as `$1` to run a single class.

---

## Parameters

### Positional arguments

| Argument | Default | Description |
|---|---|---|
| `$1` — `TEST_CLASS` | _(none)_ | Fully qualified test class to run (e.g. `net.gini.android.bank.sdk.exampleapp.ui.testcases.CaptureScreenTests`). Omit to run the entire package. |

### Environment variables

| Variable | Default | Description |
|---|---|---|
| `BS_USER` | `<your_browserstack_user_name>` | BrowserStack username |
| `BS_KEY` | `<your_browserstack_access_key>` | BrowserStack access key |
| `BS_PROJECT` | `gini-mobile-android` | BrowserStack App Automate project the build lands in. The default is the everyday project — this script and every `bs_run_group_*.sh` wrapper go there, so day-to-day runs stay in one place. The exception is `bs_run_release.sh`, which sets this to a per-release project (`GiniBankSDK-Android-<version>`) for release sign-off; see [Release sign-off](#release-sign-off). Override it per run to name a project yourself. Mirrors the iOS convention (`BS_PROJECT` in the iOS repo's `bs_shared.sh`). |
| `BUILD_NAME` | `local-<timestamp>` | Build name inside the project. The `bs_run_group_*.sh` wrappers set this to `group-<feature>-<timestamp>`. |
| `BS_DISABLE_ANIMATIONS` | `true` | Value sent as `disableAnimations`. Only `bs_run_group_ingredientbrand_education.sh` sets it to `false`: the education message is a Compose animation that ends at once with animations off. |

### Release sign-off

Two projects, two jobs:

| Script | Project | When |
|---|---|---|
| `bs_build_and_upload.sh`, `bs_run_group_*.sh`, `bs_run_all_groups.sh` | `gini-mobile-android` | Every day. The default — nothing to set. |
| `bs_run_release.sh` | `GiniBankSDK-Android-<next version>` | Near a release. One project per release, named after the version being prepared, so that sign-off stays together in the dashboard and is still findable months after it ships. |

`bs_run_release.sh` runs only the shards in the release's scope, and takes the version from a `RELEASE_VERSION` constant near the top of the file. That version is the **next** release — the one being prepared, the one the sign-off clears for shipping — not the one already out. Both the version and the scope are edited **by hand** each release cycle: the scope is a decision, and the version comes from the release plan, not from the repo. `bank-sdk/sdk/gradle.properties` can't supply it, because the suite runs against the release branch before the version bump lands there, and the branch name (`release/bank-sdk-4.5`) carries only the minor line.

`RELEASE_VERSION` ships as the placeholder `4.x.x`, and the script **refuses to run** while it is still that, rather than filing the sign-off under a project nobody will look in. So the first step of a release cycle is to set it to the planned version — the release/RC ticket says what that is:

```bash
RELEASE_VERSION="4.6.0"   # full version, including the patch — not 4.6
```

Builds then land in `GiniBankSDK-Android-4.6.0`, waiting there before 4.6.0 actually ships. Commit that edit together with the scope edit, so the next person on the release branch runs the right thing. For a one-off run under another name — an RC, or a re-run you want kept apart — pass the project instead of editing the file; it wins over `RELEASE_VERSION`:

```bash
BS_USER="myuser" BS_KEY="mykey" BS_PROJECT="GiniBankSDK-Android-4.6.0-RC1" ./bs_run_release.sh
```

### Fixed (not parameterised)

| Value | Description |
|---|---|
| `camera_injection_image.jpeg` (androidTest assets) | Camera injection file (`CaptureInjectionImage`) |
| `Testrechnung-RA-1.pdf` | PDF used in file picker upload tests (`UploadPDF`) |
| `sample.pdf` | PDF used in file picker upload tests (`SamplePDF`) — a copy of Gini's anonymised example invoice (`Gini_invoice_example.pdf`); keep test documents free of real names, addresses and bank details |
| `Google Pixel 9-16.0` | Target BrowserStack device 1 |
| `Google Pixel 10 Pro-16.0` | Target BrowserStack device 2 |
| `net.gini.android.bank.sdk.exampleapp.ui.testcases` | Default test package (runs all test classes) |

All three media files are always uploaded. BrowserStack places them in the device's Downloads folder where the Espresso tests retrieve them via the system file picker.

---

### Ingredient brand shards (PP-3478)

| Script | Classes | Notes |
|---|---|---|
| `bs_run_group_ingredientbrand.sh` | `IngredientBrandTests`, `IngredientBrandConfigurationTests`, `IngredientBrandLandscapeTests`, `IngredientBrandQrOverlayTests` | Mock backend. The QR tests need a real QR code in front of the camera, so they always show as **skipped** on BrowserStack — expected. |
| `bs_run_group_ingredientbrand_education.sh` | `IngredientBrandEducationTests`, `IngredientBrandLandscapeEducationTests` | Mock backend, camera photos, **animations on** (`BS_DISABLE_ANIMATIONS=false`). |

Both are also triggered by `bs_run_all_groups.sh`.

### Skonto + Return Assistant shard (PP-3916)

| Script | Classes | Notes |
|---|---|---|
| `bs_run_group_skontora.sh` | `SkontoReturnAssistantTests`, `SkontoReturnAssistantMockBackendTests` | Every test mapped to the Xray folder "Skonto + RA" (PP-2807…PP-2815), one test per case. `SkontoReturnAssistantTests` runs against the **real** backend with `ra_skonto_valid_2028.pdf` (the OTTO invoice: two line items and 3 % Skonto, dated 2028 because the API drops an expired Skonto). `SkontoReturnAssistantMockBackendTests` covers the date edge cases on the mock backend, which computes the due date from today; they skip themselves within 30 minutes of local midnight. |

Also triggered by `bs_run_all_groups.sh`.

### Onboarding shard (PP-3883)

| Script | Classes | Notes |
|---|---|---|
| `bs_run_group_onboarding.sh` | `OnboardingScreenTests`, `OnboardingNavigationTests` | Every test mapped to the Xray folder "Onboarding Screens" (PP-3410…PP-3414), in one build; each entry names its cases. `OnboardingScreenTests` walks the pages with Next (PP-3410); `OnboardingNavigationTests` swipes back and forth (PP-3411) and checks that Skip on pages 1–3 and Get Started open the camera (PP-3412…PP-3414). No network. Every case needs a fresh install, which the `clearPackageData` flag in the build payload provides. |

`bs_run_all_groups.sh` runs only `OnboardingNavigationTests` in its `onboarding` group, because `OnboardingScreenTests` already runs in its `ui` group.

### Help menu shard (PP-3885)

| Script | Classes | Notes |
|---|---|---|
| `bs_run_group_help.sh` | `HelpScreenTests` | Every test mapped to the Xray folder "Help menu" (PP-3243…PP-3253), in one build; the script names the case of each test. The help menu and its three sub-screens (photo tips, supported formats, file import), each in English and in German, plus the Back button of each screen. Each test sets the example app's per-app language itself before the app starts, so the device language does not matter and there is no second build (needs Android 13+). No network. |

`bs_run_all_groups.sh` has no `help` group, because `HelpScreenTests` already runs in its `ui` group.

### Error and No Results screens shard (PP-3918)

| Script | Classes | Notes |
|---|---|---|
| `bs_run_group_errorscreens.sh` | `ErrorAndNoResultScreenMockBackendTests`, `ErrorScreenTests`, `NoResultsTests`, `FileImportErrorDialogTests`, `OpenWithTest#opening_unsupported_file_…` | Every test mapped to the Xray folder "Error & No result screens" (PP-2895…PP-2917), in one build; each entry names its cases. The mock-backend class forces each error screen, including no internet. Whole classes because BrowserStack rejects a `class` filter of 1000+ characters; this brings in two tests outside the set (`ErrorScreenTests#test3`, `FileImportErrorDialogTests#test3`). `ErrorScreenTests#test2`–`#test4` skip themselves on BrowserStack (the network can't be switched off). `bs_run_all_groups.sh` runs only the mock-backend class here, because the other classes already run in its import and extraction groups. |

### QR code file shard (PP-3509)

| Script | Classes | Notes |
|---|---|---|
| `bs_run_group_qr.sh` | `QrUploadTests`, `QrOpenWithTests` | The Xray "QR Code" cases in which the QR code arrives as a file: uploaded through Files / Photos, or opened with the app (an `ACTION_VIEW` Intent to `MainActivity`, the route `OpenWithTest` uses). Real Gini API. The `qr_*` assets are test data from `fixtures/gen_qr_fixtures.py`; the tests copy them into Downloads / the gallery themselves, so nothing extra is uploaded to BrowserStack. |

Also triggered by `bs_run_all_groups.sh` (shard `qr`).

### No Result screen shard (PP-3920)

| Script | Classes | Notes |
|---|---|---|
| `bs_run_group_extraction.sh` | `NoResultsTests`, `NoResultsMockBackendTests` (alongside the other extraction classes) | `NoResultsTests` imports an image / a PDF against the real Gini API. `NoResultsMockBackendTests` takes camera photos on the mock backend (`NO_RESULTS` scenario, empty extractions) — the only way to reach the **Retake images** button, which exists for camera-sourced documents only. Its three QR tests (`test6`–`test8`) need a real QR code in front of the camera, so they always show as **skipped** on BrowserStack — expected; run them on a local device with `sepa_payment_qr_poster.png` in view. |

Also triggered by `bs_run_all_groups.sh` (shard `extraction`) and, as its own `noresults` shard, by `bs_run_release.sh`.

---

### Credit Note shard (PP-3877)

| Script | Classes | Notes |
|---|---|---|
| `bs_run_group_creditnote.sh` | `CreditNoteWarningTests`, `CreditNoteLocaleFontScaleTests`, `CreditNoteLandscapeDarkTests` | Real backend, real document (`credit_note.png`). Need the `/configurations` flag `creditNoteHintEnabled` on for the API client. Expected **skips**: `CreditNoteLocaleFontScaleTests` below Android 13, its 200 % font tests where the device refuses the font size, the dark + landscape test where dark mode cannot be switched. |
| | `CreditNoteMockBackendTests` | Mock backend. No network and no server flag. |

The same four classes run in the `creditnote` group of `bs_run_all_groups.sh` and `bs_run_release.sh`. They cover 15 of the 18 cases of the Xray folder "Credit Note Feature"; the three TalkBack cases stay manual.

---

## Output APKs

Both are written by Gradle into the `bank-sdk/example-app/build/outputs/apk/` folder:

- `devExampleApp/debug/example-app-dev-exampleApp-debug.apk` — app under test
- `androidTest/devExampleApp/debug/example-app-dev-exampleApp-debug-androidTest.apk` — Espresso test suite

---

## Usage examples

### Run with all defaults (full package, both devices)
```bash
cd bank-sdk/example-app/src/androidTest/scripts
./bs_build_and_upload.sh
```

### Run a single test class
```bash
./bs_build_and_upload.sh net.gini.android.bank.sdk.exampleapp.ui.testcases.DigitalInvoiceEditButtonTests
```

### Run with custom BrowserStack credentials
```bash
BS_USER="my_bs_username" BS_KEY="my_bs_key" ./bs_build_and_upload.sh
```

### Run with custom credentials and a single test class
```bash
BS_USER="my_bs_username" BS_KEY="my_bs_key" ./bs_build_and_upload.sh net.gini.android.bank.sdk.exampleapp.ui.testcases.CaptureScreenTests
```

### Export credentials for the session, then run multiple times
```bash
export BS_USER="my_bs_username"
export BS_KEY="my_bs_key"

./bs_build_and_upload.sh net.gini.android.bank.sdk.exampleapp.ui.testcases.DigitalInvoiceEditButtonTests
./bs_build_and_upload.sh net.gini.android.bank.sdk.exampleapp.ui.testcases.CaptureScreenTests
```

---

## What the script does

| Step | Description |
|---|---|
| 1 | Validates that all three media files exist before starting the build |
| 2 | Builds the app APK and test suite APK using Gradle (`assembleDevExampleAppDebug` + `assembleDevExampleAppDebugAndroidTest`) |
| 3 | Validates that both APK outputs exist |
| 4 | Uploads `camera_injection_image.jpeg` to BrowserStack as `CaptureInjectionImage` (camera injection) |
| 5 | Uploads `Testrechnung-RA-1.pdf` to BrowserStack as `UploadPDF` (file picker tests) |
| 6 | Uploads `sample.pdf` to BrowserStack as `SamplePDF` (file picker tests) |
| 7 | Uploads the app APK to the Espresso app endpoint |
| 8 | Uploads the test suite APK to the Espresso test-suite endpoint |
| 9 | Triggers the test run on both devices — scoped to `$1` (single class) if provided, otherwise the full package |

---

## Manual Debug Steps

Use these commands to upload and trigger tests individually from Terminal — useful when debugging a single step without re-running the full script.

Set your credentials first:
```bash
export BS_USER="your_browserstack_username"
export BS_KEY="your_browserstack_access_key"
```

---

### Step 1 — Upload camera injection image

```bash
curl -u "$BS_USER:$BS_KEY" \
  -X POST "https://api-cloud.browserstack.com/app-automate/upload-media" \
  -F "file=@/path/to/camera_injection_image.jpeg" \
  -F "custom_id=CaptureInjectionImage"
```

Copy the `media_url` from the response (e.g. `media://abc123...`). You will need it in Step 6.

---

### Step 2 — Upload test PDF

```bash
curl -u "$BS_USER:$BS_KEY" \
  -X POST "https://api-cloud.browserstack.com/app-automate/upload-media" \
  -F "file=@/path/to/Testrechnung-RA-1.pdf" \
  -F "custom_id=UploadPDF"
```

Copy the `media_url`. You will need it in Step 6.

---

### Step 3 — Upload sample PDF

```bash
curl -u "$BS_USER:$BS_KEY" \
  -X POST "https://api-cloud.browserstack.com/app-automate/upload-media" \
  -F "file=@/path/to/sample.pdf" \
  -F "custom_id=SamplePDF"
```

Copy the `media_url`. You will need it in Step 6.

---

### Step 4 — Upload app APK

```bash
curl -u "$BS_USER:$BS_KEY" \
  -X POST "https://api-cloud.browserstack.com/app-automate/espresso/v2/app" \
  -F "file=@/path/to/example-app-dev-exampleApp-debug.apk"
```

Copy the `app_url` from the response (e.g. `bs://abc123...`). You will need it in Step 6.

> The script outputs the APK to `bank-sdk/example-app/build/outputs/apk/devExampleApp/debug/`.

---

### Step 5 — Upload test suite APK

```bash
curl -u "$BS_USER:$BS_KEY" \
  -X POST "https://api-cloud.browserstack.com/app-automate/espresso/v2/test-suite" \
  -F "file=@/path/to/example-app-dev-exampleApp-debug-androidTest.apk"
```

Copy the `test_suite_url` from the response (e.g. `bs://def456...`). You will need it in Step 6.

> The script outputs the test APK to `bank-sdk/example-app/build/outputs/apk/androidTest/devExampleApp/debug/`.

---

### Step 6 — Trigger test build

Replace `APP_URL`, `TEST_SUITE_URL`, `IMAGE_URL`, `PDF_URL`, and `SAMPLE_PDF_URL` with the values copied from the steps above.

**Run the full package:**
```bash
curl -u "$BS_USER:$BS_KEY" \
  -X POST "https://api-cloud.browserstack.com/app-automate/espresso/v2/build" \
  -H "Content-Type: application/json" \
  -d '{
    "project": "gini-mobile-android",
    "devices": ["Google Pixel 9-16.0", "Google Pixel 10 Pro-16.0"],
    "app": "APP_URL",
    "testSuite": "TEST_SUITE_URL",
    "package": ["net.gini.android.bank.sdk.exampleapp.ui.testcases"],
    "uploadMedia": ["IMAGE_URL", "PDF_URL", "SAMPLE_PDF_URL"]
  }'
```

**Run a single class:**
```bash
curl -u "$BS_USER:$BS_KEY" \
  -X POST "https://api-cloud.browserstack.com/app-automate/espresso/v2/build" \
  -H "Content-Type: application/json" \
  -d '{
    "project": "gini-mobile-android",
    "devices": ["Google Pixel 9-16.0", "Google Pixel 10 Pro-16.0"],
    "app": "APP_URL",
    "testSuite": "TEST_SUITE_URL",
    "class": ["net.gini.android.bank.sdk.exampleapp.ui.testcases.DigitalInvoiceEditButtonTests"],
    "uploadMedia": ["IMAGE_URL", "PDF_URL", "SAMPLE_PDF_URL"]
  }'
```

---

## `class` vs `package` explained

The `class` and `package` fields tell BrowserStack which tests to run from the uploaded test suite. Without either, BrowserStack runs every test in the APK.

| Field | Value | What runs |
|---|---|---|
| `package` | `net.gini.android.bank.sdk.exampleapp.ui.testcases` | All test classes in the package |
| `class` | `...testcases.DigitalInvoiceEditButtonTests` | Only `DigitalInvoiceEditButtonTests` |
| `class` | `...testcases.CaptureScreenTests` | Only `CaptureScreenTests` |

Multiple class names can be passed in the array to run a subset of classes.

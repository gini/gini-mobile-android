# PP-4163 — Camera (lane A, feature 4)

Branch `PP-4163-Camera-UI-Automation`, from `origin/release/bank-sdk-4.10.0`.
Source: the Xray case PP-2944 (Feature "Camera", ticket PP-4163).

Example app configuration (Camera section): "Display flash button" (`switch_displayFlashButton`,
default on → `GiniCapture.Builder#setFlashButtonEnabled`) and "Flash default state"
(`switch_flashOnByDefault`, default off → `setFlashOnByDefault`). In the SDK the flash button group
(`gc_camera_flash_button_group`) is `gone` by default and only made visible when the device has a
flash and the flash button is enabled (`CameraFragmentImpl.initFlashButton`).

BrowserStack's camera photographs the device rack: no assertion on photo content.

## Case → test → gap

| Xray | Case | Existing test | Gap → what this branch adds |
|---|---|---|---|
| PP-2944 | Flash default setting = off → "Flash should NOT be visible on the camera screen" | `CaptureScreenTests#test3_flashIsOffByDefault` (only checks the switch is displayed, then flash button shows Off) | The case is read two ways, both covered: `test5_flashDefaultSettingOff_switchOffAndFlashOff` asserts the "Flash default state" switch is **off** (and "Display flash button" on) by default and the camera opens with the flash Off; `test6_displayFlashButtonOff_flashButtonNotVisible` turns "Display flash button" off and asserts no flash button and no On/Off subtitle on the camera screen. |

## Not automated

- Whether the torch actually lights: hardware, manual.
- Devices without flash hardware: the tests are skipped there (`assumeFlashAvailable`).

## Open question for QA

The case title says "default setting off" but its expected result says the flash must not be
*visible*. On Android a flash default of "off" leaves the button visible with "Off"; the button is
hidden only by "Display flash button". Both behaviours are tested; the case text could be split or
clarified.

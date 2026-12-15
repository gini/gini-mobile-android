#!/bin/bash
set -e
#
# Help menu — every test mapped to the Xray folder "/Banking Project/Help menu"
# and to the feature "Help", as ONE BrowserStack build. The full case → test mapping is in
# specs/ui-test-xray-map.md.
#
# Like bs_run_group_onboarding.sh, this is a selection by Xray case, not a slice of the suite:
# HelpScreenTests also runs in the ui group. Only the camera start reaches the backend (client configuration: the e-invoice row of Supported formats follows it).
#
# The language is switched per test: each test sets the example app's per-app language (English,
# or German for the German cases) before the app starts, so the device language does not matter
# and no second build is needed. This needs Android 13 or newer.
#
# Usage:
#   BS_USER="myuser" BS_KEY="mykey" ./bs_run_group_help.sh
#
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

export BUILD_NAME="${BUILD_NAME:-group-help-$(date +%Y%m%d-%H%M%S)}"

# An array, like bs_run_group_smoke.sh, so each entry can carry the cases it covers.
HELP_TESTS=(
  # test01 (help menu: title and the three options)
  # test02 (help menu: Back opens the camera)
  # test03 (photo tips, English)                test04 (photo tips: Back opens the help menu)
  # test05 (photo tips, German)
  # test06 (supported formats, English)         test07 (supported formats: Back)
  # test08 (supported formats, German)
  # test09 (file import, English)               test10 (file import: Back)
  # test11 (file import, German)
  # test12 (default help configuration: help button and the three options)
  HelpScreenTests
)

"$SCRIPT_DIR/bs_build_and_upload.sh" "${HELP_TESTS[@]}"

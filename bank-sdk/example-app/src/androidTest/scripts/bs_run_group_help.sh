#!/bin/bash
set -e
#
# Help menu — every test mapped to the Xray folder "/Banking Project/Help menu"
# (PP-3243…PP-3253, ticket PP-3885) and to the feature "Help" (PP-2936, PP-2937, PP-2938,
# ticket PP-4163), as ONE BrowserStack build. The full case → test tables are in
# specs/PP-3885-feature.md and specs/PP-4163-help.md.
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
  # test01 PP-3243 (help menu: title and the three options)
  # test02 PP-3244 (help menu: Back opens the camera)
  # test03 PP-3245 + PP-2937 (photo tips, English) test04 PP-3246 (photo tips: Back opens the help menu)
  # test05 PP-3247 + PP-2937 (photo tips, German)
  # test06 PP-3248 + PP-2938 (supported formats, English) test07 PP-3249 (supported formats: Back)
  # test08 PP-3250 + PP-2938 (supported formats, German)
  # test09 PP-3251 (file import, English)       test10 PP-3252 (file import: Back)
  # test11 PP-3253 (file import, German)
  # test12 PP-2936 (default help configuration: help button and the three options)
  HelpScreenTests
)

"$SCRIPT_DIR/bs_build_and_upload.sh" "${HELP_TESTS[@]}"

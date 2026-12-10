#!/bin/bash
set -e
#
# Fraud prevention warning tests (PP-3970): the IBAN mismatch warning and the IBAN selection
# sheet of the capture SDK.
#
# Every class runs against the canned backend (UiTestMockBackend), so no network, no server
# flag and no special document is needed. The mock serves the `fraudSignalsEnabled` client flag
# and the `fraudSignals` compound extraction; the uploaded image (test_image.jpeg) only gives the
# photo picker something to select, and the landscape class imports sample.pdf instead.
#
#   FraudSignalsFlagTests        5 tests: when the warning must NOT appear (flag off, unknown
#                                code, no fraudSignals, ordinary invoice with its extractions
#                                filled, analysis error).
#   FraudWarningContentTests    12 tests: texts of the three warning types, several printed
#                                IBANs (each once, also on the selection, each selectable), the
#                                protection drop-down on every type (English pinned, buttons
#                                scroll with the content), and the German warnings.
#   FraudWarningActionsTests    11 tests: back press on every type, "Cancel transfer",
#                                "Proceed anyway", back gesture and swipe-down on the warning.
#   FraudFeedbackTests           4 tests: the feedback after the warning — chosen IBAN, BIC and
#                                no fraudSignals — for every type.
#   IbanSelectionSheetTests      9 tests: the selection sheet: content in English and German
#                                (no IBAN preselected), back key, back gesture, swipe-down, error
#                                (rows marked invalid), chosen IBAN + BIC.
#   FraudWarningLandscapeTests  14 tests: dark mode, device turned to landscape on the camera
#                                screen: warning content in English and German, drop-down, both
#                                buttons, selection content and "Continue". Skipped where dark
#                                mode cannot be set.
#   FraudSkontoTests             4 tests: a Skonto invoice opened with "Open with": the warning
#                                leads to the Skonto screen, and the Skonto and transfer summary
#                                feedbacks after it.
#
# 59 tests in total. Each class is a separate argument; bs_build_and_upload.sh passes them to
# BrowserStack as its `class` list. (For a local adb run under the Test Orchestrator, filter ONE
# class at a time — two comma-separated classes start 0 tests.)
#
# Xray (PP-4163): PP-4006, PP-4008, PP-4010, PP-4012, PP-4017, PP-4018, PP-4019, PP-4026,
# PP-4027, PP-4028, PP-4029, PP-4032. The tests that pin a language (@AppLocale) need
# Android 13+ and are skipped below.
#
# Manual remainder:
# - PP-4017 outside tap: the full-height warning leaves no scrim to tap on a phone, only the
#   system status bar.
# - PP-4017 / PP-4028 back gesture: performed as an edge swipe from the left edge, which is a
#   system back gesture only with gesture navigation. Those two tests are skipped on a device with
#   button navigation; the back key is tested on every device. The selection's swipe-down test is
#   skipped on a tablet (the selection is a dialog there).
# - Layout and theme ("no distortion or overlap"), and the portrait + dark and landscape + light
#   combinations: visual, no screenshot testing in the repo.
# - PP-4032 de-duplication of an IBAN printed twice or with different spacing: needs a new mock
#   scenario.
#
# Usage:
#   BS_USER="myuser" BS_KEY="mykey" ./bs_run_group_fraud.sh
#
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

export BUILD_NAME="${BUILD_NAME:-group-fraud-$(date +%Y%m%d-%H%M%S)}"

"$SCRIPT_DIR/bs_build_and_upload.sh" \
  FraudSignalsFlagTests \
  FraudWarningContentTests \
  FraudWarningActionsTests \
  FraudFeedbackTests \
  IbanSelectionSheetTests \
  FraudWarningLandscapeTests \
  FraudSkontoTests

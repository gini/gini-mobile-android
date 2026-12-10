#!/bin/bash
set -e
#
# Instant Payment tests (PP-3891): the Xray folder "Instant Payment" (35 of its 36 cases;
# PP-3015 is not automatable, see specs/PP-3891-feature.md). Two classes, and they fail for
# different reasons — check which one is red first.
#
#   InstantPaymentTests              16 tests, REAL backend, flag ON (the example app's client):
#                                    remittance slip, plain invoice, Return Assistant, Skonto,
#                                    RA + Skonto and "Open with", each with the "Echtzeitüberweisung"
#                                    box ticked, empty or missing, plus the editable field (PP-3004).
#                                    The documents are instant_payment_*.{pdf,jpeg} plus test_image.jpeg
#                                    and skonto_valid.jpeg; their expected values are in
#                                    InstantPaymentFixtures. A failure that names a value or a route
#                                    the API no longer returns is the API, not the SDK.
#   InstantPaymentMockBackendTests   6 tests, canned backend (UiTestMockBackend), flag OFF and no
#                                    instantPayment extraction (PP-3024 … PP-3037), plus the edited
#                                    value in the transfer summary. A device cannot switch the
#                                    backend flag off, which is why these need the mock.
#
# The documents travel in the test APK and are copied into Downloads (or the app's files dir for
# "Open with") by the tests.
#
# Usage:
#   BS_USER="myuser" BS_KEY="mykey" ./bs_run_group_instantpayment.sh
#
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

export BUILD_NAME="${BUILD_NAME:-group-instantpayment-$(date +%Y%m%d-%H%M%S)}"

"$SCRIPT_DIR/bs_build_and_upload.sh" \
  InstantPaymentTests \
  InstantPaymentMockBackendTests

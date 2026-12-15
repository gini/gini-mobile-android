#!/bin/bash
set -e
#
# QR codes that reach the SDK as a file: in-app upload (QrUploadTests) and
# "Open with" (QrOpenWithTests). Real Gini API; the QR fixtures are test data rendered by
# fixtures/gen_qr_fixtures.py and copied onto the device by the tests themselves.
#
# Case → test table: specs/ui-test-xray-map.md.
#
# Usage:
#   BS_USER="myuser" BS_KEY="mykey" ./bs_run_group_qr.sh
#
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

export BUILD_NAME="${BUILD_NAME:-group-qr-$(date +%Y%m%d-%H%M%S)}"

"$SCRIPT_DIR/bs_build_and_upload.sh" \
  QrUploadTests \
  QrOpenWithTests

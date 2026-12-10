#!/bin/bash
set -e
#
# QR codes that reach the SDK as a file (PP-3509): in-app upload (QrUploadTests) and
# "Open with" (QrOpenWithTests). Real Gini API; the QR fixtures are test data rendered by
# fixtures/gen_qr_fixtures.py and copied onto the device by the tests themselves.
#
# Xray keys: PP-2675, PP-2677, PP-2678, PP-2679, PP-3204, PP-3205, PP-3214, PP-3215, PP-3274,
# PP-3275 (QrUploadTests); PP-3265, PP-3266, PP-3268, PP-3269, PP-3271, PP-3272, PP-3276,
# PP-3277 (QrOpenWithTests).
#
# Usage:
#   BS_USER="myuser" BS_KEY="mykey" ./bs_run_group_qr.sh
#
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

export BUILD_NAME="${BUILD_NAME:-group-qr-$(date +%Y%m%d-%H%M%S)}"

"$SCRIPT_DIR/bs_build_and_upload.sh" \
  QrUploadTests \
  QrOpenWithTests

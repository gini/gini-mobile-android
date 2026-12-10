#!/bin/bash
set -e
#
# Shard 3/6 — Extraction / review / results / product-tag tests (network extraction).
#
# NoResultsMockBackendTests (PP-3920) runs on the mock backend; its three QR tests need a real
# QR code in front of the camera, so they always show as skipped on BrowserStack — expected.
#
# PP-4163: NoResultsTests#test1 covers Xray PP-2958 (invalid invoice -> No Results screen).
#
# Usage:
#   BS_USER="myuser" BS_KEY="mykey" ./bs_run_group_extraction.sh
#
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

export BUILD_NAME="${BUILD_NAME:-group-extraction-$(date +%Y%m%d-%H%M%S)}"

"$SCRIPT_DIR/bs_build_and_upload.sh" \
  ExtractionScreenTests \
  ReviewScreenTests \
  NoResultsTests \
  NoResultsMockBackendTests \
  ProductTagConfigurationTests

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
# PP-4163 CX Payment: ProductTagConfigurationTests#test6 (PP-2448), #test7 (PP-2449),
# #test8 (PP-2450, cx_invoice.pdf), #test9 (PP-2471, camera label, network-free) and
# ExtractionScreenTests#test7 (PP-2464). test6-8 and ExtractionScreenTests#test7 use the real
# Gini backend; their row assertions list every expected key the document lacks in one failure.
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

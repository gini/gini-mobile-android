#!/bin/bash
set -e
#
# Shard 2/6 — Digital-invoice tests (network extraction of line items).
#
# These are isolated in their own build on purpose: they need the digital-invoice
# onboarding/flow to trigger cleanly, which is unreliable when run in one giant
# invocation alongside the other ~130 tests. On their own they pass reliably.
#
#   DigitalInvoiceScreenTests       8 tests. Xray (PP-4163): onboarding text + image and all
#                                   positions listed (PP-2857, PP-2879), switching an item off
#                                   lowers the total by its price (PP-2858), other charges are
#                                   in the total (PP-2863). Fixture Testrechnung-RA-1.pdf.
#   DigitalInvoiceEditButtonTests  10 tests. Xray (PP-4163): + tapped 5 times (PP-2850),
#                                   quantity 0 becomes 1 (PP-2851), cancel keeps the item
#                                   unchanged (PP-2853).
#
# Usage:
#   BS_USER="myuser" BS_KEY="mykey" ./bs_run_group_digitalinvoice.sh
#
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"

export BUILD_NAME="${BUILD_NAME:-group-digitalinvoice-$(date +%Y%m%d-%H%M%S)}"

"$SCRIPT_DIR/bs_build_and_upload.sh" \
  DigitalInvoiceScreenTests \
  DigitalInvoiceEditButtonTests

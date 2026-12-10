#!/usr/bin/env python3
"""Render the QR code fixtures of the PP-3509 UI tests (QrUploadTests, QrOpenWithTests).

Every fixture is one A4 page at 150 dpi: a QR code in the middle and the caption
"TESTDATEN - PP-3509 - keine echte Rechnung" under it. Each one is written twice, as
`<name>.png` (picture cases) and `<name>.pdf` (PDF cases, the same page as a raster PDF).

All payment data is test data: the recipients are made up ("Gini Testdaten ..."), and the
IBANs are the public sample IBANs of the standards' own documentation. The caption carries
no IBAN, amount or name, so the Gini API can only extract payment fields from the QR code.

| Fixture              | QR content                                                        |
| -------------------- | ----------------------------------------------------------------- |
| qr_valid_eur         | GiroCode / EPC069-12 (BCD 002, SCT) in EUR                        |
| qr_invalid           | GiroCode layout, but wrong IBAN check digits and no recipient     |
| qr_not_eur           | Swiss QR bill (SPC 0200) in CHF                                   |
| qr_eps               | eps e-payment URL (`epspayment://`, see EPSPaymentParser)         |
| qr_no_payment_data   | plain text, not a payment QR code                                 |

The expected values must match QrUploadFixtures in the tests.

Needs `segno` and `pillow`:
    python3 -m venv /tmp/qrvenv && /tmp/qrvenv/bin/pip install segno pillow
    /tmp/qrvenv/bin/python gen_qr_fixtures.py

NOTE: a different font or library version produces different bytes -- a regenerated
fixture must be re-validated against the Gini API (run QrUploadTests and QrOpenWithTests).
"""
import io
import os

import segno
from PIL import Image, ImageDraw, ImageFont

OUT_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "assets")

W, H = 1240, 1754  # A4 at 150 dpi
QR_SIZE = 620  # upper bound of the QR code's side, quiet zone included
CAPTION = "TESTDATEN - PP-3509 - keine echte Rechnung"

FONTS = [
    "/System/Library/Fonts/Helvetica.ttc",  # macOS
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",  # Linux
    "C:/Windows/Fonts/arial.ttf",  # Windows
]

# GiroCode / EPC069-12, version 002, UTF-8. Line order: service tag, version, character set,
# identification, BIC, name, IBAN, amount, purpose, structured reference, unstructured
# remittance. DE02 1203 0000 0000 2020 51 is the sample IBAN the other fixtures use too.
VALID_EUR = "\n".join([
    "BCD", "002", "1", "SCT",
    "BYLADEM1001",
    "Gini Testdaten GmbH",
    "DE02120300000000202051",
    "EUR12.34",
    "",
    "",
    "PP-3509 Testdaten",
])

# Same layout, but malformed: the IBAN check digits are wrong (00) and the name is empty.
INVALID = "\n".join([
    "BCD", "002", "1", "SCT",
    "BYLADEM1001",
    "",
    "DE00120300000000202051",
    "EUR12.34",
    "",
    "",
    "PP-3509 Testdaten",
])

# Swiss QR bill, Implementation Guidelines 2.0: SPC, 0200, coding 1, IBAN, creditor (7 lines,
# structured address), ultimate creditor (7 empty lines), amount, currency, ultimate debtor
# (7 empty lines), reference type NON, empty reference, message, trailer EPD.
# CH93 0076 2011 6238 5295 7 is the sample IBAN of the Swiss IG; a plain IBAN (not a QR-IBAN)
# is what reference type NON requires.
NOT_EUR = "\n".join(
    ["SPC", "0200", "1", "CH9300762011623852957"]
    + ["S", "Gini Testdaten AG", "Teststrasse", "1", "8000", "Zuerich", "CH"]
    + [""] * 7
    + ["12.34", "CHF"]
    + [""] * 7
    + ["NON", "", "PP-3509 Testdaten", "EPD"]
)

EPS = "epspayment://eps.or.at/?transactionid=pp3509-testdaten"

NO_PAYMENT_DATA = "PP-3509 Testdaten - kein Zahlungs-QR-Code"

FIXTURES = {
    "qr_valid_eur": VALID_EUR,
    "qr_invalid": INVALID,
    "qr_not_eur": NOT_EUR,
    "qr_eps": EPS,
    "qr_no_payment_data": NO_PAYMENT_DATA,
}


def font(size):
    for path in FONTS:
        if os.path.exists(path):
            return ImageFont.truetype(path, size)
    return ImageFont.load_default()


def qr_image(content):
    # Error correction M is what GiroCode and the Swiss QR bill prescribe.
    qr = segno.make(content, error="m", micro=False, encoding="utf-8")
    border = 4
    # A whole number of pixels per module, so every module has the same size (no resampling).
    scale = max(1, QR_SIZE // (qr.symbol_size(scale=1, border=border)[0]))
    buffer = io.BytesIO()
    qr.save(buffer, kind="png", scale=scale, border=border)
    buffer.seek(0)
    return Image.open(buffer).convert("RGB")


def render(content):
    page = Image.new("RGB", (W, H), "white")
    qr = qr_image(content)
    top = 420
    page.paste(qr, ((W - qr.width) // 2, top))
    draw = ImageDraw.Draw(page)
    caption_font = font(30)
    width = draw.textlength(CAPTION, font=caption_font)
    draw.text(((W - width) / 2, top + qr.height + 60), CAPTION, font=caption_font, fill="black")
    return page


def main():
    for name, content in FIXTURES.items():
        page = render(content)
        png = os.path.join(OUT_DIR, f"{name}.png")
        pdf = os.path.join(OUT_DIR, f"{name}.pdf")
        page.save(png, "PNG", optimize=True)
        page.save(pdf, "PDF", resolution=150.0)
        print(f"wrote {os.path.relpath(png)} and {os.path.relpath(pdf)}")


if __name__ == "__main__":
    main()

import base64, io, sys
import cv2, numpy as np
import qrcode
from qrcode.constants import ERROR_CORRECT_L, ERROR_CORRECT_M, ERROR_CORRECT_Q, ERROR_CORRECT_H

LV = {"L": ERROR_CORRECT_L, "M": ERROR_CORRECT_M, "Q": ERROR_CORRECT_Q, "H": ERROR_CORRECT_H}
CASES = [
    ("Hello", "M", 4),
    ("https://example.com/path?q=1&r=2", "L", 4),
    ("WIFI:T:WPA;S:Net;P:pass;;", "Q", 6),
    ("Gr\u00fc\u00dfe \u2603 \u65e5\u672c\u8a9e", "M", 6),
    ("0123456789012345678901234567890123456789", "H", 4),
    ("The quick brown fox jumps over the lazy dog. " * 3, "M", 8),
    ("BEGIN:VCARD\nVERSION:3.0\nFN:Ada Lovelace\nTEL:+15550100\nEND:VCARD", "L", 4),
]

def png(text, lv, box):
    q = qrcode.QRCode(error_correction=LV[lv], box_size=box, border=4)
    q.add_data(text.encode("utf-8"))
    q.make(fit=True)
    b = io.BytesIO()
    q.make_image().save(b, format="PNG", optimize=True)
    return b.getvalue(), q.version

det = cv2.QRCodeDetector()
for text, lv, box in CASES:
    data, ver = png(text, lv, box)
    img = cv2.imdecode(np.frombuffer(data, np.uint8), cv2.IMREAD_GRAYSCALE)
    got, _, _ = det.detectAndDecode(img)
    if got != text:
        print("python decode mismatch", repr(text), repr(got), file=sys.stderr)
        sys.exit(1)
    lit = "".join(c if 32 <= ord(c) < 127 and c not in '"\\' else "\\n" if c == "\n" else "\\u%04x" % ord(c) for c in text)
    print('        {"%s", "%s", "%s"},' % (lit, lv, base64.b64encode(data).decode()))

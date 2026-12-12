import base64, hashlib
import bcrypt
from argon2.low_level import hash_secret, Type

SALT = b"0123456789abcdef"
PWS = ["password", "p\u00e4ssw\u00f6rd \u2713", ""]
BC64 = "./ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

def b64(x):
    return base64.b64encode(x).decode().rstrip("=")

def bc_salt(s):
    bits = "".join(format(c, "08b") for c in s)
    bits += "0" * (-len(bits) % 6)
    return "".join(BC64[int(bits[i:i + 6], 2)] for i in range(0, len(bits), 6))[:22]

def rows():
    kinds = (("argon2id", Type.ID), ("argon2i", Type.I), ("argon2d", Type.D))
    for name, t in kinds:
        for m, tc, p in ((19456, 2, 1), (64, 3, 4), (8, 1, 1)):
            for pw in PWS:
                yield (name, str(m), str(tc), str(p), pw, hash_secret(pw.encode(), SALT, tc, m, p, 32, t).decode())
    for ln, r, p in ((4, 1, 1), (8, 4, 2), (10, 8, 1), (15, 8, 1)):
        for pw in PWS:
            d = hashlib.scrypt(pw.encode(), salt=SALT, n=2 ** ln, r=r, p=p, dklen=32, maxmem=2 ** 30)
            yield ("scrypt", str(ln), str(r), str(p), pw, "$scrypt$ln=%d,r=%d,p=%d$%s$%s" % (ln, r, p, b64(SALT), b64(d)))
    for cost in (4, 5, 10):
        for pw in PWS + ["a" * 72]:
            h = bcrypt.hashpw(pw.encode(), ("$2b$%02d$" % cost + bc_salt(SALT)).encode()).decode()
            yield ("bcrypt", str(cost), "", "", pw, h)

if __name__ == "__main__":
    for r in rows():
        print("\t".join(r))

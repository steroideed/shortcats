import hashlib, sys
from Crypto.Hash import MD4, RIPEMD160, KMAC128, KMAC256, cSHAKE128, cSHAKE256, SHA512
import blake3

INPUTS = ["", "abc", "The quick brown fox jumps over the lazy dog", "h\u00e9llo \u65e5\u672c"]
KEY = "0123456789abcdef0123456789abcdef"

def u(s):
    return s.encode("utf-8")

def rows():
    for i in INPUTS:
        b = u(i)
        yield ("MD4", i, "", MD4.new(b).hexdigest())
        yield ("RIPEMD-160", i, "", RIPEMD160.new(b).hexdigest())
        yield ("SHA-512/224", i, "", SHA512.new(b, truncate="224").hexdigest())
        yield ("SHA-512/256", i, "", SHA512.new(b, truncate="256").hexdigest())
        for n in (160, 256, 384, 512):
            yield ("BLAKE2b-%d" % n, i, "", hashlib.blake2b(b, digest_size=n // 8).hexdigest())
            yield ("BLAKE2b-%d" % n, i, KEY, hashlib.blake2b(b, key=u(KEY), digest_size=n // 8).hexdigest())
        for n in (128, 160, 224, 256):
            yield ("BLAKE2s-%d" % n, i, "", hashlib.blake2s(b, digest_size=n // 8).hexdigest())
            yield ("BLAKE2s-%d" % n, i, KEY, hashlib.blake2s(b, key=u(KEY), digest_size=n // 8).hexdigest())
        yield ("BLAKE3", i, "", blake3.blake3(b).hexdigest())
        yield ("BLAKE3", i, KEY, blake3.blake3(b, key=u(KEY)).hexdigest())

if __name__ == "__main__":
    for r in rows():
        print("\t".join(r))

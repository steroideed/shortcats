package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bouncycastle.crypto.Digest;
import org.bouncycastle.crypto.Xof;
import org.bouncycastle.crypto.digests.Blake2bDigest;
import org.bouncycastle.crypto.digests.Blake2sDigest;
import org.bouncycastle.crypto.digests.Blake3Digest;
import org.bouncycastle.crypto.digests.CSHAKEDigest;
import org.bouncycastle.crypto.digests.KeccakDigest;
import org.bouncycastle.crypto.digests.MD4Digest;
import org.bouncycastle.crypto.digests.RIPEMD128Digest;
import org.bouncycastle.crypto.digests.RIPEMD160Digest;
import org.bouncycastle.crypto.digests.RIPEMD256Digest;
import org.bouncycastle.crypto.digests.RIPEMD320Digest;
import org.bouncycastle.crypto.digests.SHA3Digest;
import org.bouncycastle.crypto.digests.SHA512tDigest;
import org.bouncycastle.crypto.digests.SHAKEDigest;
import org.bouncycastle.crypto.digests.SHA256Digest;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.generators.OpenBSDBCrypt;
import org.bouncycastle.crypto.generators.PKCS5S2ParametersGenerator;
import org.bouncycastle.crypto.generators.SCrypt;
import org.bouncycastle.crypto.macs.HMac;
import org.bouncycastle.crypto.macs.KMAC;
import org.bouncycastle.crypto.params.Argon2Parameters;
import org.bouncycastle.crypto.params.Blake3Parameters;
import org.bouncycastle.crypto.params.KeyParameter;

final class Extra {
    interface Sink {
        void update(byte[] b, int o, int n);

        byte[] done();
    }

    static final String[] HASHES = {
        "MD4", "SHA-512/224", "SHA-512/256",
        "RIPEMD-128", "RIPEMD-160", "RIPEMD-256", "RIPEMD-320",
        "BLAKE2b-160", "BLAKE2b-256", "BLAKE2b-384", "BLAKE2b-512",
        "BLAKE2s-128", "BLAKE2s-160", "BLAKE2s-224", "BLAKE2s-256",
        "BLAKE3", "cSHAKE128", "cSHAKE256", "KMAC128", "KMAC256"};

    static final List<String> PLAIN = Arrays.asList("MD4", "SHA-512/224", "SHA-512/256", "RIPEMD-128", "RIPEMD-160", "RIPEMD-256", "RIPEMD-320", "SHA3-224", "SHA3-256", "SHA3-384", "SHA3-512");

    static boolean sha3(String a) {
        return a.startsWith("SHA3-");
    }

    static boolean handles(String a) {
        return Arrays.asList(HASHES).contains(a) || sha3(a) || a.startsWith("Keccak-") || a.startsWith("SHAKE");
    }

    static boolean keyed(String a) {
        return Arrays.asList(HASHES).contains(a) && !a.startsWith("cSHAKE") || sha3(a);
    }

    static boolean xof(String a) {
        return a.equals("BLAKE3") || a.equals("SHAKE128") || a.equals("SHAKE256") || a.startsWith("cSHAKE") || a.startsWith("KMAC");
    }

    static boolean custom(String a) {
        return a.startsWith("cSHAKE") || a.startsWith("KMAC");
    }

    static int bits(String a) {
        int i = a.length();
        while (i > 0 && Character.isDigit(a.charAt(i - 1))) i--;
        return Integer.parseInt(a.substring(i));
    }

    static Digest plain(String a) {
        switch (a) {
            case "MD4": return new MD4Digest();
            case "SHA-512/224": return new SHA512tDigest(224);
            case "SHA-512/256": return new SHA512tDigest(256);
            case "SHA3-224": case "SHA3-256": case "SHA3-384": case "SHA3-512": return new SHA3Digest(bits(a));
            case "RIPEMD-128": return new RIPEMD128Digest();
            case "RIPEMD-160": return new RIPEMD160Digest();
            case "RIPEMD-256": return new RIPEMD256Digest();
            default: return new RIPEMD320Digest();
        }
    }

    static Sink of(final Digest d) {
        return new Sink() {
            public void update(byte[] b, int o, int n) {
                d.update(b, o, n);
            }

            public byte[] done() {
                byte[] r = new byte[d.getDigestSize()];
                d.doFinal(r, 0);
                return r;
            }
        };
    }

    static Sink of(final Xof x, final int len) {
        return new Sink() {
            public void update(byte[] b, int o, int n) {
                x.update(b, o, n);
            }

            public byte[] done() {
                byte[] r = new byte[len];
                x.doFinal(r, 0, len);
                return r;
            }
        };
    }

    static byte[] pbkdf2(byte[] pw, byte[] salt, int it, int len) {
        PKCS5S2ParametersGenerator g = new PKCS5S2ParametersGenerator(new SHA256Digest());
        g.init(pw, salt, it);
        return ((KeyParameter) g.generateDerivedParameters(len * 8)).getKey();
    }

    static Sink sink(String a, String key, String fname, String custom, int outLen) {
        byte[] k = key.getBytes(StandardCharsets.UTF_8);
        if (PLAIN.contains(a)) {
            if (k.length == 0) return of(plain(a));
            final HMac h = new HMac(plain(a));
            h.init(new KeyParameter(k));
            return new Sink() {
                public void update(byte[] b, int o, int n) {
                    h.update(b, o, n);
                }

                public byte[] done() {
                    byte[] r = new byte[h.getMacSize()];
                    h.doFinal(r, 0);
                    return r;
                }
            };
        }
        if (a.startsWith("Keccak-")) return of(new KeccakDigest(bits(a)));
        if (a.startsWith("SHAKE")) return of(new SHAKEDigest(bits(a)), outLen > 0 ? outLen : bits(a) / 4);
        if (a.startsWith("BLAKE2b-")) {
            if (k.length > 64) throw new IllegalArgumentException("BLAKE2b key can be up to 64 bytes");
            return of(new Blake2bDigest(k.length == 0 ? null : k, bits(a) / 8, null, null));
        }
        if (a.startsWith("BLAKE2s-")) {
            if (k.length > 32) throw new IllegalArgumentException("BLAKE2s key can be up to 32 bytes");
            return of(new Blake2sDigest(k.length == 0 ? null : k, bits(a) / 8, null, null));
        }
        if (a.equals("BLAKE3")) {
            if (k.length != 0 && k.length != 32) throw new IllegalArgumentException("BLAKE3 key must be 32 bytes");
            Blake3Digest d = new Blake3Digest(256);
            if (k.length == 32) d.init(Blake3Parameters.key(k));
            return of(d, outLen > 0 ? outLen : 32);
        }
        if (a.startsWith("cSHAKE")) {
            int b = bits(a);
            return of(new CSHAKEDigest(b, fname.getBytes(StandardCharsets.UTF_8), custom.getBytes(StandardCharsets.UTF_8)), outLen > 0 ? outLen : b / 4);
        }
        if (k.length == 0) throw new IllegalArgumentException("KMAC needs a key");
        int b = bits(a);
        final KMAC m = new KMAC(b, custom.getBytes(StandardCharsets.UTF_8));
        m.init(new KeyParameter(k));
        final int len = outLen > 0 ? outLen : b / 4;
        return new Sink() {
            public void update(byte[] x, int o, int n) {
                m.update(x, o, n);
            }

            public byte[] done() {
                byte[] r = new byte[len];
                m.doFinal(r, 0, len);
                return r;
            }
        };
    }

    static final int MAX_MEM_KIB = 262144;
    static final String[] ARGON_NAMES = {"argon2d", "argon2i", "argon2id"};
    static final Pattern ARGON = Pattern.compile("\\$(argon2(?:id|i|d))(?:\\$v=(\\d{1,3}))?\\$m=(\\d{1,10}),t=(\\d{1,10}),p=(\\d{1,10})\\$([A-Za-z0-9+/]+)\\$([A-Za-z0-9+/]+)");
    static final Pattern SCRYPT = Pattern.compile("\\$scrypt\\$ln=(\\d{1,10}),r=(\\d{1,10}),p=(\\d{1,10})\\$([A-Za-z0-9+/]+)\\$([A-Za-z0-9+/]+)");
    static final Pattern BCRYPT = Pattern.compile("\\$2[aby]\\$(\\d\\d)\\$[./A-Za-z0-9]{53}");

    static IllegalArgumentException unsupported() {
        return new IllegalArgumentException("Not a supported password hash");
    }

    static void argonLimits(int mem, int passes, int lanes) {
        if (lanes < 1 || lanes > 64) throw new IllegalArgumentException("Parallelism must be 1 to 64");
        if (passes < 1 || passes > 10) throw new IllegalArgumentException("Passes must be 1 to 10");
        if (mem < 8 || mem > MAX_MEM_KIB || mem < 8 * lanes) throw new IllegalArgumentException("Memory must be 8 to 262,144 KiB and at least 8 times Parallelism");
    }

    static byte[] argonRaw(int type, int version, byte[] pw, byte[] salt, int mem, int passes, int lanes, int len) {
        argonLimits(mem, passes, lanes);
        Argon2Parameters prm = new Argon2Parameters.Builder(type).withVersion(version).withSalt(salt).withMemoryAsKB(mem).withIterations(passes).withParallelism(lanes).build();
        Argon2BytesGenerator g = new Argon2BytesGenerator();
        g.init(prm);
        byte[] out = new byte[len];
        g.generateBytes(pw, out);
        return out;
    }

    static String b64(byte[] b) {
        return Codec.b64e(b, false, false);
    }

    static String argon2(int type, byte[] pw, byte[] salt, int mem, int passes, int lanes) {
        byte[] h = argonRaw(type, Argon2Parameters.ARGON2_VERSION_13, pw, salt, mem, passes, lanes, 32);
        return "$" + ARGON_NAMES[type] + "$v=19$m=" + mem + ",t=" + passes + ",p=" + lanes + "$" + b64(salt) + "$" + b64(h);
    }

    static void scryptLimits(int ln, int r, int p) {
        if (ln < 1 || ln > 20) throw new IllegalArgumentException("Cost must be 1 to 20");
        if (r < 1 || r > 32) throw new IllegalArgumentException("Block size must be 1 to 32");
        if (p < 1 || p > 16) throw new IllegalArgumentException("Parallelism must be 1 to 16");
        if (r == 1 && ln > 15) throw new IllegalArgumentException("Cost must be 1 to 15 when Block size is 1");
        if (((long) 128 * r << ln) > (long) MAX_MEM_KIB * 1024) throw new IllegalArgumentException("Memory use (128 x Block size x 2^Cost) must stay under 256 MiB");
    }

    static byte[] scryptRaw(byte[] pw, byte[] salt, int ln, int r, int p, int len) {
        scryptLimits(ln, r, p);
        return SCrypt.generate(pw, salt, 1 << ln, r, p, len);
    }

    static String scrypt(byte[] pw, byte[] salt, int ln, int r, int p) {
        byte[] h = scryptRaw(pw, salt, ln, r, p, 32);
        return "$scrypt$ln=" + ln + ",r=" + r + ",p=" + p + "$" + b64(salt) + "$" + b64(h);
    }

    static void bcryptLimits(byte[] pw, int cost) {
        if (cost < 4 || cost > 16) throw new IllegalArgumentException("Cost must be 4 to 16");
        if (pw.length > 72) throw new IllegalArgumentException("bcrypt uses at most 72 bytes of password");
        for (byte x : pw) if (x == 0) throw new IllegalArgumentException("bcrypt can't use a password with a zero byte");
    }

    static String bcrypt(byte[] pw, byte[] salt, int cost) {
        bcryptLimits(pw, cost);
        return OpenBSDBCrypt.generate("2b", pw, salt, cost);
    }

    static byte[] unb64(String s, int min, int max) {
        byte[] b;
        try {
            b = Codec.b64d(s);
        } catch (IllegalArgumentException e) {
            throw unsupported();
        }
        if (b.length < min || b.length > max) throw unsupported();
        return b;
    }

    static int num(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw unsupported();
        }
    }

    static boolean check(String enc, byte[] pw) {
        Matcher m = ARGON.matcher(enc);
        if (m.matches()) {
            int type = Arrays.asList(ARGON_NAMES).indexOf(m.group(1));
            int version = m.group(2) == null ? Argon2Parameters.ARGON2_VERSION_10 : num(m.group(2));
            if (version == 19) version = Argon2Parameters.ARGON2_VERSION_13;
            else if (version != 16) throw unsupported();
            byte[] salt = unb64(m.group(6), 8, 1024);
            byte[] want = unb64(m.group(7), 4, 1024);
            byte[] got = argonRaw(type, version, pw, salt, num(m.group(3)), num(m.group(4)), num(m.group(5)), want.length);
            return MessageDigest.isEqual(want, got);
        }
        m = SCRYPT.matcher(enc);
        if (m.matches()) {
            byte[] salt = unb64(m.group(4), 1, 1024);
            byte[] want = unb64(m.group(5), 1, 1024);
            byte[] got = scryptRaw(pw, salt, num(m.group(1)), num(m.group(2)), num(m.group(3)), want.length);
            return MessageDigest.isEqual(want, got);
        }
        m = BCRYPT.matcher(enc);
        if (m.matches()) {
            bcryptLimits(pw, num(m.group(1)));
            return OpenBSDBCrypt.checkPassword(enc, pw);
        }
        throw unsupported();
    }
}

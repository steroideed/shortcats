package app.shortcats;

import java.io.*;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CoderResult;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.zip.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class Codec {
    public interface Prog { void p(int pct); }

    static final char[] HX = "0123456789abcdef".toCharArray();
    static final String B32 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    static final String B58 = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    static final String B64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    static final String B64U = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_";

    static final String[] BASE = {
        "MD2", "MD5", "SHA-1", "SHA-224", "SHA-256", "SHA-384", "SHA-512", "SHA-256d",
        "SHA3-224", "SHA3-256", "SHA3-384", "SHA3-512",
        "Keccak-224", "Keccak-256", "Keccak-384", "Keccak-512",
        "SHAKE128", "SHAKE256", "CRC-16", "CRC-32", "Adler-32"};

    public static final String[] HASHES = merged();

    static String[] merged() {
        String[] r = new String[BASE.length + Extra.HASHES.length];
        System.arraycopy(BASE, 0, r, 0, BASE.length);
        System.arraycopy(Extra.HASHES, 0, r, BASE.length, Extra.HASHES.length);
        return r;
    }

    public static final String[] CASES = {"camelCase", "PascalCase", "snake_case", "kebab-case", "CONSTANT_CASE", "lower case", "UPPER CASE"};

    public static String hex(byte[] d) {
        char[] c = new char[d.length * 2];
        for (int i = 0; i < d.length; i++) {
            c[2 * i] = HX[(d[i] >> 4) & 15];
            c[2 * i + 1] = HX[d[i] & 15];
        }
        return new String(c);
    }

    public static byte[] unhex(String s) {
        s = s.replaceAll("\\s", "");
        if (s.startsWith("0x") || s.startsWith("0X")) s = s.substring(2);
        if (s.length() % 2 != 0) throw new IllegalArgumentException("Odd number of hex digits");
        byte[] r = new byte[s.length() / 2];
        for (int i = 0; i < r.length; i++) {
            int h = Character.digit(s.charAt(2 * i), 16), l = Character.digit(s.charAt(2 * i + 1), 16);
            if (h < 0 || l < 0) throw new IllegalArgumentException("Not valid hex");
            r[i] = (byte) (h << 4 | l);
        }
        return r;
    }

    public static boolean hmacCapable(String a) {
        for (String x : new String[]{"MD5", "SHA-1", "SHA-224", "SHA-256", "SHA-384", "SHA-512"}) if (x.equals(a)) return true;
        return Extra.keyed(a);
    }

    static int crc16(int c, byte[] d, int o, int n) {
        for (int i = o; i < o + n; i++) {
            c ^= d[i] & 0xff;
            for (int j = 0; j < 8; j++) c = (c & 1) != 0 ? (c >>> 1) ^ 0xA001 : c >>> 1;
        }
        return c;
    }

    public static String hash(String a, byte[] in, String key, Prog p) throws Exception {
        return hash(a, in, key, "", "", 0, p);
    }

    public static String hash(String a, byte[] in, String key, String fname, String custom, int outLen, Prog p) throws Exception {
        final int C = 1 << 20;
        Extra.Sink sk = null;
        MessageDigest md = null;
        Mac mac = null;
        CRC32 c32 = null;
        Adler32 ad = null;
        int c16 = 0;
        boolean dbl = a.equals("SHA-256d");
        String jca = a.equals("MD2") || a.equals("MD5") || a.startsWith("SHA-") ? (dbl ? "SHA-256" : a) : null;
        if (Extra.handles(a)) {
            sk = Extra.sink(a, key, fname, custom, outLen);
        } else if (!key.isEmpty()) {
            if (jca == null || dbl || a.equals("MD2")) throw new IllegalArgumentException("A key works with HMAC (MD5, SHA-1, SHA-2, SHA-3, RIPEMD, MD4), BLAKE2, BLAKE3 and KMAC");
            String n = "Hmac" + jca.replace("-", "");
            mac = Mac.getInstance(n);
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), n));
        } else if (jca != null) {
            md = MessageDigest.getInstance(jca);
        } else if (a.equals("CRC-32")) {
            c32 = new CRC32();
        } else if (a.equals("Adler-32")) {
            ad = new Adler32();
        }
        for (int o = 0; o < in.length || o == 0; o += C) {
            int n = Math.min(C, in.length - o);
            if (sk != null) sk.update(in, o, n);
            else if (md != null) md.update(in, o, n);
            else if (mac != null) mac.update(in, o, n);
            else if (c32 != null) c32.update(in, o, n);
            else if (ad != null) ad.update(in, o, n);
            else c16 = crc16(c16, in, o, n);
            if (p != null) p.p((int) (100L * Math.min(o + C, in.length) / Math.max(1, in.length)));
        }
        if (sk != null) return hex(sk.done());
        if (mac != null) return hex(mac.doFinal());
        if (md != null) {
            byte[] d = md.digest();
            if (dbl) d = MessageDigest.getInstance("SHA-256").digest(d);
            return hex(d);
        }
        if (c32 != null) return String.format(Locale.US, "%08x", c32.getValue());
        if (ad != null) return String.format(Locale.US, "%08x", ad.getValue());
        return String.format(Locale.US, "%04x", c16);
    }

    public static byte[] pbkdf2(String pw, byte[] salt, int it, int len) {
        return Extra.pbkdf2(pw.getBytes(StandardCharsets.UTF_8), salt, it, len);
    }

    public static byte[] compress(byte[] b, boolean gzip) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        OutputStream z = gzip ? new GZIPOutputStream(o) : new DeflaterOutputStream(o);
        z.write(b);
        z.close();
        return o.toByteArray();
    }

    public static byte[] decompress(byte[] b, boolean gzip) throws IOException {
        ByteArrayInputStream i = new ByteArrayInputStream(b);
        InputStream z = gzip ? new GZIPInputStream(i) : new InflaterInputStream(i);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] u = new byte[8192];
        int n;
        while ((n = z.read(u)) > 0) {
            o.write(u, 0, n);
            if (o.size() > (1 << 27)) throw new IOException("Result is larger than 128 MB");
        }
        return o.toByteArray();
    }

    public static String b64e(byte[] b, boolean url, boolean pad) {
        String t = url ? B64U : B64;
        StringBuilder r = new StringBuilder((b.length + 2) / 3 * 4);
        int i = 0;
        for (; i + 2 < b.length; i += 3) {
            int v = (b[i] & 255) << 16 | (b[i + 1] & 255) << 8 | (b[i + 2] & 255);
            r.append(t.charAt(v >> 18)).append(t.charAt(v >> 12 & 63)).append(t.charAt(v >> 6 & 63)).append(t.charAt(v & 63));
        }
        int left = b.length - i;
        if (left == 1) {
            int v = (b[i] & 255) << 16;
            r.append(t.charAt(v >> 18)).append(t.charAt(v >> 12 & 63));
            if (pad) r.append("==");
        } else if (left == 2) {
            int v = (b[i] & 255) << 16 | (b[i + 1] & 255) << 8;
            r.append(t.charAt(v >> 18)).append(t.charAt(v >> 12 & 63)).append(t.charAt(v >> 6 & 63));
            if (pad) r.append('=');
        }
        return r.toString();
    }

    public static byte[] b64d(String s) {
        int[] map = new int[128];
        java.util.Arrays.fill(map, -1);
        for (int i = 0; i < 64; i++) {
            map[B64.charAt(i)] = i;
            map[B64U.charAt(i)] = i;
        }
        ByteArrayOutputStream o = new ByteArrayOutputStream(s.length() * 3 / 4);
        int buf = 0, bits = 0, n = 0;
        boolean end = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c <= ' ') continue;
            if (c == '=') {
                end = true;
                continue;
            }
            if (end || c >= 128 || map[c] < 0) throw new IllegalArgumentException("Not valid Base64");
            buf = (buf << 6) | map[c];
            bits += 6;
            n++;
            if (bits >= 8) {
                bits -= 8;
                o.write((buf >> bits) & 255);
                buf &= (1 << bits) - 1;
            }
        }
        if (n % 4 == 1) throw new IllegalArgumentException("Not valid Base64");
        return o.toByteArray();
    }

    public static String b32e(byte[] b) {
        StringBuilder r = new StringBuilder();
        int buf = 0, bits = 0;
        for (byte x : b) {
            buf = (buf << 8) | (x & 0xff);
            bits += 8;
            while (bits >= 5) {
                r.append(B32.charAt((buf >> (bits - 5)) & 31));
                bits -= 5;
            }
            buf &= (1 << bits) - 1;
        }
        if (bits > 0) r.append(B32.charAt((buf << (5 - bits)) & 31));
        while (r.length() % 8 != 0) r.append('=');
        return r.toString();
    }

    public static byte[] b32d(String s) {
        s = s.replaceAll("[=\\s]", "").toUpperCase(Locale.ROOT);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        int buf = 0, bits = 0;
        for (char c : s.toCharArray()) {
            int v = B32.indexOf(c);
            if (v < 0) throw new IllegalArgumentException("Not valid Base32");
            buf = (buf << 5) | v;
            bits += 5;
            if (bits >= 8) {
                o.write((buf >> (bits - 8)) & 255);
                bits -= 8;
                buf &= (1 << bits) - 1;
            }
        }
        return o.toByteArray();
    }

    public static String b58e(byte[] b) {
        BigInteger n = new BigInteger(1, b), f = BigInteger.valueOf(58);
        StringBuilder r = new StringBuilder();
        while (n.signum() > 0) {
            BigInteger[] d = n.divideAndRemainder(f);
            r.append(B58.charAt(d[1].intValue()));
            n = d[0];
        }
        for (int i = 0; i < b.length && b[i] == 0; i++) r.append('1');
        return r.reverse().toString();
    }

    public static byte[] b58d(String s) {
        s = s.trim();
        BigInteger n = BigInteger.ZERO, f = BigInteger.valueOf(58);
        for (char c : s.toCharArray()) {
            int v = B58.indexOf(c);
            if (v < 0) throw new IllegalArgumentException("Not valid Base58");
            n = n.multiply(f).add(BigInteger.valueOf(v));
        }
        int z = 0;
        while (z < s.length() && s.charAt(z) == '1') z++;
        byte[] t = n.signum() == 0 ? new byte[0] : n.toByteArray();
        int st = t.length > 1 && t[0] == 0 ? 1 : 0;
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (int i = 0; i < z; i++) o.write(0);
        o.write(t, st, t.length - st);
        return o.toByteArray();
    }

    public static String htmlE(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    public static String htmlD(String s) {
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            int e = c == '&' ? s.indexOf(';', i) : -1;
            if (e < 0 || e - i > 10) {
                r.append(c);
                continue;
            }
            String n = s.substring(i + 1, e), v = null;
            if (n.equals("amp")) v = "&";
            else if (n.equals("lt")) v = "<";
            else if (n.equals("gt")) v = ">";
            else if (n.equals("quot")) v = "\"";
            else if (n.equals("apos")) v = "'";
            else if (n.equals("nbsp")) v = "\u00a0";
            else if (n.startsWith("#")) {
                try {
                    int cp = n.length() > 1 && (n.charAt(1) == 'x' || n.charAt(1) == 'X') ? Integer.parseInt(n.substring(2), 16) : Integer.parseInt(n.substring(1));
                    v = new String(Character.toChars(cp));
                } catch (RuntimeException x) {
                    v = null;
                }
            }
            if (v == null) {
                r.append(c);
            } else {
                r.append(v);
                i = e;
            }
        }
        return r.toString();
    }

    static String[] words(String s) {
        String t = s.replaceAll("(?<=[\\p{Ll}\\p{N}])(?=\\p{Lu})", " ").toLowerCase(Locale.ROOT).replaceAll("^[^\\p{L}\\p{N}]+", "");
        if (t.isEmpty()) return new String[0];
        return t.split("[^\\p{L}\\p{N}]+");
    }

    static String cap(String x) {
        return x.substring(0, 1).toUpperCase(Locale.ROOT) + x.substring(1);
    }

    public static String caseOf(String s, int style) {
        return caseOf(s, style, null);
    }

    public static String caseOf(String s, int style, String sepOver) {
        String[] w = words(s);
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < w.length; i++) {
            String x = w[i];
            if (x.isEmpty()) continue;
            String sep = sepOver != null && style >= 2 ? sepOver : style == 2 || style == 4 ? "_" : style == 3 ? "-" : style == 5 || style == 6 ? " " : "";
            if (style == 4 || style == 6) x = x.toUpperCase(Locale.ROOT);
            else if (style == 1 || style == 0 && r.length() > 0) x = cap(x);
            if (r.length() > 0) r.append(sep);
            r.append(x);
        }
        return r.toString();
    }

    public static String caseAll(String s) {
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < CASES.length; i++) {
            if (i > 0) r.append("\n\n");
            r.append(CASES[i]).append('\n').append(caseOf(s, i));
        }
        return r.toString();
    }

    public static boolean isUtf8(byte[] b) {
        CharsetDecoder d = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT);
        ByteBuffer in = ByteBuffer.wrap(b);
        CharBuffer out = CharBuffer.allocate(8192);
        while (true) {
            CoderResult r = d.decode(in, out, true);
            if (r.isError()) return false;
            if (r.isUnderflow()) return !d.flush(out).isError();
            out.clear();
        }
    }

    public static String size(long n) {
        if (n < 1024) return n + " B";
        double v = n;
        String[] u = {"KB", "MB", "GB"};
        int i = -1;
        while (v >= 1024 && i < 2) {
            v /= 1024;
            i++;
        }
        return String.format(Locale.US, v < 10 ? "%.1f %s" : "%.0f %s", v, u[i]);
    }

    public static String json(String s, boolean pretty) {
        return new Json(s, pretty, "  ").run();
    }

    public static String json(String s, boolean pretty, String indent) {
        return new Json(s, pretty, indent).run();
    }

    static final class Json {
        final String s;
        final boolean pretty;
        final String ind;
        final StringBuilder o = new StringBuilder();
        int i;

        Json(String s, boolean pretty, String ind) {
            this.s = s;
            this.pretty = pretty;
            this.ind = ind;
        }

        String run() {
            ws();
            value(0);
            ws();
            if (i < s.length()) fail();
            return o.toString();
        }

        void fail() {
            throw new IllegalArgumentException("Not valid JSON near position " + (i + 1));
        }

        void ws() {
            while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == '\n' || s.charAt(i) == '\r' || s.charAt(i) == '\t')) i++;
        }

        char peek() {
            if (i >= s.length()) fail();
            return s.charAt(i);
        }

        void nl(int d) {
            if (!pretty) return;
            o.append('\n');
            for (int k = 0; k < d; k++) o.append(ind);
        }

        void value(int d) {
            if (d > 256) fail();
            char c = peek();
            if (c == '{') container(d, '{', '}');
            else if (c == '[') container(d, '[', ']');
            else if (c == '"') string();
            else if (c == '-' || c >= '0' && c <= '9') number();
            else if (s.startsWith("true", i)) literal("true");
            else if (s.startsWith("false", i)) literal("false");
            else if (s.startsWith("null", i)) literal("null");
            else fail();
        }

        void literal(String w) {
            o.append(w);
            i += w.length();
        }

        void container(int d, char open, char close) {
            o.append(open);
            i++;
            ws();
            if (peek() == close) {
                o.append(close);
                i++;
                return;
            }
            while (true) {
                nl(d + 1);
                ws();
                if (open == '{') {
                    if (peek() != '"') fail();
                    string();
                    ws();
                    if (peek() != ':') fail();
                    i++;
                    o.append(pretty ? ": " : ":");
                    ws();
                }
                value(d + 1);
                ws();
                char c = peek();
                i++;
                if (c == ',') {
                    o.append(',');
                    ws();
                    continue;
                }
                if (c != close) {
                    i--;
                    fail();
                }
                nl(d);
                o.append(close);
                return;
            }
        }

        void string() {
            int st = i++;
            while (true) {
                char c = peek();
                i++;
                if (c == '"') break;
                if (c < 0x20) {
                    i--;
                    fail();
                }
                if (c == '\\') {
                    char e = peek();
                    i++;
                    if (e == 'u') {
                        for (int k = 0; k < 4; k++) {
                            if (Character.digit(peek(), 16) < 0) fail();
                            i++;
                        }
                    } else if ("\"\\/bfnrt".indexOf(e) < 0) {
                        i--;
                        fail();
                    }
                }
            }
            o.append(s, st, i);
        }

        void number() {
            int st = i;
            if (peek() == '-') i++;
            if (peek() == '0') i++;
            else if (peek() >= '1' && peek() <= '9') digits();
            else fail();
            if (i < s.length() && s.charAt(i) == '.') {
                i++;
                digits();
            }
            if (i < s.length() && (s.charAt(i) == 'e' || s.charAt(i) == 'E')) {
                i++;
                if (peek() == '+' || peek() == '-') i++;
                digits();
            }
            o.append(s, st, i);
        }

        void digits() {
            if (peek() < '0' || peek() > '9') fail();
            while (i < s.length() && s.charAt(i) >= '0' && s.charAt(i) <= '9') i++;
        }
    }
}

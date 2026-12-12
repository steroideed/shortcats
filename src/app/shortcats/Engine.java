package app.shortcats;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;

public final class Engine {
    public static final class Fail extends Exception {
        public Fail(String m) { super(m); }
    }

    public static final class Param {
        public final String key, label, hint, def, flowDef;
        public final String[] opts;
        public final boolean secret, number, app;
        public int min, max, lines = 1;
        public boolean quiet;
        public String showKey, showVal, showKey2, showVal2;

        Param(String key, String label, String hint, String def, String flowDef, String[] opts, boolean secret, boolean number, boolean app) {
            this.key = key;
            this.label = label;
            this.hint = hint;
            this.def = def;
            this.flowDef = flowDef;
            this.opts = opts;
            this.secret = secret;
            this.number = number;
            this.app = app;
        }

        public boolean isChoice() { return opts != null; }

        public boolean isSlider() { return max > min; }
    }

    public static final class Def {
        public final String id, title, sub, step, group;
        public final Param[] ps;
        public final boolean file, save, input;

        Def(String id, String title, String sub, String step, String group, boolean file, boolean save, boolean input, Param... ps) {
            this.id = id;
            this.title = title;
            this.sub = sub;
            this.step = step;
            this.group = group;
            this.file = file;
            this.save = save;
            this.input = input;
            this.ps = ps;
        }

        public Param secretParam() {
            for (Param p : ps) if (p.secret) return p;
            return null;
        }
    }

    public static final String[] SRC = {"text", "file", "clip", "gen"};
    public static final String[] SRC_TITLE = {"Ask for text", "Pick a file", "Clip", "Generate"};
    public static final String[] SRC_SUB = {"Type or paste when the shortcut runs", "Choose a file when the shortcut runs", "Use the copied text", "UUID or random password"};

    static Param choice(String key, String label, String def, String... opts) {
        return new Param(key, label, null, def, null, opts, false, false, false);
    }

    static Param choiceF(String key, String label, String def, String flowDef, String... opts) {
        return new Param(key, label, null, def, flowDef, opts, false, false, false);
    }

    static Param field(String key, String label, String hint, boolean secret, boolean number) {
        return new Param(key, label, hint, "", null, null, secret, number, false);
    }

    static Param slider(String key, String label, int def, int min, int max, String showKey, String showVal) {
        Param p = new Param(key, label, null, String.valueOf(def), null, null, false, true, false);
        p.min = min;
        p.max = max;
        p.showKey = showKey;
        p.showVal = showVal;
        return p;
    }

    static Param when(Param p, String key, String val) {
        p.showKey = key;
        p.showVal = val;
        return p;
    }

    static Param multi(String key, String label, String hint, int lines) {
        Param p = new Param(key, label, hint, "", null, null, false, false, false);
        p.lines = lines;
        return p;
    }

    static Param also(Param p, String key, String val) {
        p.showKey2 = key;
        p.showVal2 = val;
        return p;
    }

    static boolean shows(String vals, String have) {
        return Arrays.asList(vals.split("\\|")).contains(have);
    }

    public static boolean visible(Param p, Def d, Map<String, String> m) {
        if (p.showKey != null && !shows(p.showVal, val(d, m, p.showKey))) return false;
        return p.showKey2 == null || shows(p.showVal2, val(d, m, p.showKey2));
    }

    public static boolean stepAllowed(String id) {
        return !id.equals("gen") && !id.equals("ecdsa");
    }

    public static boolean shortcutable(Def d) {
        return d.input && stepAllowed(d.id);
    }

    static Param quiet(Param p) {
        p.quiet = true;
        return p;
    }

    static Param fieldDef(String key, String label, String hint, String def) {
        return new Param(key, label, hint, def, null, null, false, false, false);
    }

    static Param app(String key, String label) {
        return new Param(key, label, null, "", null, null, false, false, true);
    }

    static String[] cat(String first, String[] rest) {
        String[] r = new String[rest.length + 1];
        r[0] = first;
        System.arraycopy(rest, 0, r, 1, rest.length);
        return r;
    }

    public static final Def[] DEFS = {
        new Def("enc", "Encoding", "Base64, Base32, Base58, Hex, URL, HTML", "Encode / Decode", "Convert", true, true, true,
            choice("dir", "Mode", "Encode", "Encode", "Decode"),
            choice("fmt", "Format", "Base64", "Base64", "Base64 URL", "Base32", "Base58", "Hex", "URL", "HTML"),
            when(quiet(choice("wrap", "Line length", "None", "None", "64", "76")), "fmt", "Base64"),
            when(quiet(choice("pad", "Padding", "Automatic", "Automatic", "Always", "Never")), "fmt", "Base64|Base64 URL|Base32")),
        new Def("hash", "Hash", "MD5, SHA, Keccak, CRC, HMAC", "Hash", "Convert", true, false, true,
            choice("algo", "Type", "SHA-256", Codec.HASHES),
            quiet(choice("out", "Output", "hex", "hex", "HEX", "Base64")),
            field("key", "Key", "Optional: HMAC, BLAKE or KMAC key", false, false),
            when(field("len", "Output bytes", "Default length", false, true), "algo", "SHAKE128|SHAKE256|cSHAKE128|cSHAKE256|KMAC128|KMAC256|BLAKE3"),
            when(field("fname", "Function name", "Optional", false, false), "algo", "cSHAKE128|cSHAKE256"),
            when(field("custom", "Customization", "Optional", false, false), "algo", "cSHAKE128|cSHAKE256|KMAC128|KMAC256")),
        new Def("pwhash", "Password hash", "Argon2, bcrypt, scrypt", "Hash password", "Convert", false, false, true,
            choice("action", "Mode", "Hash", "Hash", "Verify"),
            when(choice("algo", "Algorithm", "Argon2id", "Argon2id", "Argon2i", "Argon2d", "bcrypt", "scrypt"), "action", "Hash"),
            when(multi("hash", "Hash to check", "Paste an Argon2, bcrypt or scrypt hash", 3), "action", "Verify"),
            also(quiet(when(field("mem", "Memory (KiB)", "19456", false, true), "algo", "Argon2id|Argon2i|Argon2d")), "action", "Hash"),
            also(quiet(when(field("passes", "Passes", "2", false, true), "algo", "Argon2id|Argon2i|Argon2d")), "action", "Hash"),
            also(quiet(when(field("lanes", "Parallelism", "1", false, true), "algo", "Argon2id|Argon2i|Argon2d")), "action", "Hash"),
            also(quiet(when(field("cost", "Cost", "12", false, true), "algo", "bcrypt")), "action", "Hash"),
            also(quiet(when(field("ln", "Cost (log2 of N)", "15", false, true), "algo", "scrypt")), "action", "Hash"),
            also(quiet(when(field("blk", "Block size (r)", "8", false, true), "algo", "scrypt")), "action", "Hash"),
            also(quiet(when(field("par", "Parallelism (p)", "1", false, true), "algo", "scrypt")), "action", "Hash")),
        new Def("qr", "QR code", "Make or read a QR code", "Make / read QR code", "Convert", true, true, true,
            choice("mode", "Mode", "Create", "Create", "Read"),
            when(quiet(choice("level", "Error correction", "Medium", Qr.LEVELS)), "mode", "Create"),
            when(quiet(choice("size", "Image size", "512 px", Qr.SIZES)), "mode", "Create")),
        new Def("zip", "Zip", "GZIP, DEFLATE", "Zip / Unzip", "Convert", true, true, true,
            choice("dir", "Action", "Zip", "Zip", "Unzip"),
            choice("fmt", "Format", "Gzip", "Gzip", "Deflate")),
        new Def("aes", "AES-GCM", "Encrypt and decrypt", "Encrypt / Decrypt", "Convert", true, true, true,
            choice("dir", "Action", "Encrypt", "Encrypt", "Decrypt"),
            quiet(choice("bits", "Key size", "256", "128", "192", "256")),
            quiet(field("iter", "Rounds", "100000", false, true)),
            field("pw", "Password", "Password", true, false)),
        new Def("kdf", "Key", "PBKDF2-SHA256", "Derive key", "Convert", false, false, true,
            field("salt", "Salt", "Optional", false, false),
            field("iter", "Rounds", "100000", false, true)),
        new Def("ecdsa", "ECDSA", "Sign and verify", "Sign / Verify", "Convert", true, false, true,
            choice("action", "Action", "Sign", "Sign", "Verify"),
            choice("hash", "Hash", "SHA-256", "SHA-256", "SHA-384", "SHA-512"),
            when(multi("priv", "Private key (PEM, PKCS#8)", "-----BEGIN PRIVATE KEY-----", 5), "action", "Sign"),
            when(multi("pub", "Public key (PEM)", "-----BEGIN PUBLIC KEY-----", 5), "action", "Verify"),
            when(multi("sig", "Signature (Base64)", "Signature to check", 3), "action", "Verify")),
        new Def("json", "JSON", "Format or minify", "Format JSON", "Text", false, true, true,
            choice("mode", "Mode", "Format", "Format", "Minify"),
            when(quiet(choice("indent", "Indent", "2 spaces", "2 spaces", "4 spaces", "Tab")), "mode", "Format")),
        new Def("jsoncmp", "JSON compare", "Find differences", "Compare JSON", "Text", false, false, true,
            multi("other", "Second JSON", "Paste the JSON to compare with", 5)),
        new Def("jwt", "JWT", "Decode a token", "Decode JWT", "Text", false, false, true),
        new Def("case", "Case", "camelCase, snake_case, kebab-case", "Change case", "Text", false, false, true,
            choiceF("style", "Style", "All styles", "camelCase", cat("All styles", Codec.CASES)),
            when(quiet(choice("sep", "Word separator", "Default", "Default", "Space", "Underscore", "Dash", "Dot", "None")), "style", "snake_case|kebab-case|CONSTANT_CASE|lower case|UPPER CASE")),
        new Def("gen", "Generate", "UUID, password, token, EC keys", "Generate", "Text", false, false, false,
            choice("kind", "Kind", "UUID v4", "UUID v4", "Password", "Token", "EC key pair"),
            slider("count", "How many", 1, 1, 50, "kind", "UUID v4"),
            slider("length", "Length", 20, 4, 128, "kind", "Password"),
            when(quiet(choice("upper", "Uppercase A-Z", "On", "On", "Off")), "kind", "Password"),
            when(quiet(choice("lower", "Lowercase a-z", "On", "On", "Off")), "kind", "Password"),
            when(quiet(choice("digits", "Digits 0-9", "On", "On", "Off")), "kind", "Password"),
            when(quiet(choice("symbols", "Symbols !@#$", "On", "On", "Off")), "kind", "Password"),
            when(quiet(choice("clear", "Avoid look-alikes (I l 1 O 0)", "On", "On", "Off")), "kind", "Password"),
            slider("bytes", "Size in bytes", 32, 4, 128, "kind", "Token"),
            when(quiet(choice("tfmt", "Token format", "Hex", "Hex", "Base64 URL")), "kind", "Token"),
            when(quiet(choice("curve", "Curve", "P-256", "P-256", "P-384", "P-521")), "kind", "EC key pair")),
        new Def("time", "Time", "Unix, ISO 8601", "Convert time", "Text", false, false, true,
            field("zone", "Time zone", "Optional, such as Europe/Paris or +05:30", false, false)),
        new Def("replace", "Find and replace", "Text or regex", "Replace", "Text", false, true, true,
            field("find", "Find", "Text to find", false, false),
            field("with", "Replace with", "Empty removes the match", false, false),
            choice("mode", "Mode", "Text", "Text", "Text, ignore case", "Regex")),
        new Def("lines", "Lines", "Sort, unique, trim", "Process lines", "Text", false, true, true,
            choice("op", "Action", "Sort A-Z", "Sort A-Z", "Sort Z-A", "Unique", "Remove empty lines", "Trim lines", "Reverse order", "Number lines"),
            when(quiet(choice("case", "Compare", "Match case", "Match case", "Ignore case")), "op", "Unique")),
        new Def("wrap", "Add text", "Before and after", "Add text", "Text", false, true, true,
            field("before", "Before", "Optional", false, false),
            field("after", "After", "Optional", false, false)),
        new Def("count", "Count", "Chars, words, lines, bytes", "Count", "Text", false, true, true,
            choice("what", "Count", "Chars", "Chars", "Words", "Lines", "Bytes"),
            when(quiet(choice("nows", "Ignore whitespace", "Off", "Off", "On")), "what", "Chars")),
        new Def("extract", "Extract", "Links, emails, numbers, hashtags", "Extract", "Text", false, true, true,
            choice("what", "Extract", "Links", "Links", "Emails", "Numbers", "Hashtags"))};

    public static Def get(String id) {
        for (Def d : DEFS) if (d.id.equals(id)) return d;
        return DEFS[0];
    }

    public static Map<String, String> defaults(Def d, boolean flow) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        for (Param p : d.ps) m.put(p.key, flow && p.flowDef != null ? p.flowDef : p.def);
        return m;
    }

    public static String val(Def d, Map<String, String> m, String key) {
        String v = m.get(key);
        if (v != null) return v;
        for (Param p : d.ps) if (p.key.equals(key)) return p.def;
        return "";
    }

    public static String summary(Def d, Map<String, String> m) {
        StringBuilder r = new StringBuilder();
        for (Param p : d.ps) {
            if (!visible(p, d, m)) continue;
            String v = val(d, m, p.key).trim();
            if (p.quiet && v.equals(p.def)) continue;
            String s;
            if (p.isChoice()) s = v;
            else if (p.secret) s = v.isEmpty() ? "Asks for password" : "Password set";
            else if (v.isEmpty()) continue;
            else s = p.label + " " + v;
            if (r.length() > 0) r.append(" \u00b7 ");
            r.append(s);
        }
        return r.length() == 0 ? d.sub : r.toString();
    }

    public static boolean needsSecret(Def d, Map<String, String> m) {
        Param p = d.secretParam();
        return p != null && val(d, m, p.key).isEmpty();
    }

    static final SecureRandom R = new SecureRandom();

    static byte[] rnd(int n) {
        byte[] r = new byte[n];
        R.nextBytes(r);
        return r;
    }

    static String text(byte[] b) throws Fail {
        if (!Codec.isUtf8(b)) throw new Fail("The input is not text");
        return new String(b, StandardCharsets.UTF_8);
    }

    static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    public static byte[] run(String id, Map<String, String> p, byte[] in, Codec.Prog pg) throws Fail {
        try {
            return exec(get(id), p, in, pg);
        } catch (Fail f) {
            throw f;
        } catch (IllegalArgumentException e) {
            throw new Fail(e.getMessage() == null ? "Can't process this input" : e.getMessage());
        } catch (OutOfMemoryError e) {
            throw new Fail("Not enough memory for this input");
        } catch (Exception e) {
            throw new Fail("Can't process this input");
        }
    }

    static byte[] exec(Def d, Map<String, String> p, byte[] in, Codec.Prog pg) throws Exception {
        switch (d.id) {
            case "enc": return encoding(val(d, p, "fmt"), val(d, p, "dir").equals("Encode"), in, val(d, p, "wrap").matches("\\d+") ? Integer.parseInt(val(d, p, "wrap")) : 0, val(d, p, "pad"));
            case "ecdsa": return utf8(ecdsa(d, p, in));
            case "jsoncmp": return utf8(jsonDiff(text(in).trim(), val(d, p, "other").trim()));
            case "zip": {
                boolean gz = val(d, p, "fmt").equals("Gzip");
                if (val(d, p, "dir").equals("Zip")) return Codec.compress(in, gz);
                try {
                    return Codec.decompress(in, gz);
                } catch (java.io.IOException e) {
                    throw new Fail(e.getMessage() != null && e.getMessage().startsWith("Result") ? e.getMessage() : "Not valid " + (gz ? "GZIP" : "DEFLATE") + " data");
                }
            }
            case "aes": return aes(val(d, p, "pw"), val(d, p, "dir").equals("Encrypt"), in, Integer.parseInt(val(d, p, "bits")) / 8, val(d, p, "iter"));
            case "hash": {
                String a = val(d, p, "algo"), key = val(d, p, "key");
                if (!key.isEmpty() && !Codec.hmacCapable(a)) throw new Fail("A key works with HMAC (MD5, SHA-1, SHA-2, SHA-3, RIPEMD, MD4), BLAKE2, BLAKE3 and KMAC");
                int ol = Extra.xof(a) ? outLen(val(d, p, "len")) : 0;
                String fn = a.startsWith("cSHAKE") ? val(d, p, "fname") : "";
                String cu = Extra.custom(a) ? val(d, p, "custom") : "";
                try {
                    return utf8(hashOut(Codec.hash(a, in, key, fn, cu, ol, pg), val(d, p, "out")));
                } catch (NoSuchAlgorithmException e) {
                    throw new Fail(a + " is not available on this device");
                }
            }
            case "pwhash": return utf8(pwhash(d, p, in));
            case "qr": return val(d, p, "mode").equals("Create") ? Qr.create(text(in), val(d, p, "level"), val(d, p, "size")) : utf8(Qr.read(in));
            case "kdf": {
                return utf8(Codec.hex(Codec.pbkdf2(text(in), utf8(val(d, p, "salt")), rounds(val(d, p, "iter")), 32)));
            }
            case "json": {
                String ind = val(d, p, "indent");
                return utf8(Codec.json(text(in).trim(), val(d, p, "mode").equals("Format"), ind.equals("Tab") ? "\t" : ind.equals("4 spaces") ? "    " : "  "));
            }
            case "jwt": return utf8(jwt(text(in).trim()));
            case "case": {
                String st = val(d, p, "style");
                String s = text(in);
                int i = Arrays.asList(Codec.CASES).indexOf(st);
                return utf8(i < 0 ? Codec.caseAll(s) : Codec.caseOf(s, i, sepOf(val(d, p, "sep"))));
            }
            case "gen": return utf8(generate(d, p));
            case "replace": return utf8(replace(text(in), val(d, p, "find"), val(d, p, "with"), val(d, p, "mode")));
            case "lines": return utf8(lines(text(in), val(d, p, "op"), val(d, p, "case").equals("Ignore case")));
            case "wrap": return utf8(val(d, p, "before") + text(in) + val(d, p, "after"));
            case "count": return utf8(count(in, val(d, p, "what"), val(d, p, "nows").equals("On")));
            case "extract": return utf8(extract(text(in), val(d, p, "what")));
            default: return utf8(time(text(in).trim(), val(d, p, "zone").trim()));
        }
    }

    static int whole(Map<String, String> p, Def d, String key, int def, String label) throws Fail {
        String v = val(d, p, key).trim();
        if (v.isEmpty()) return def;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new Fail(label + " must be a whole number");
        }
    }

    static String pwhash(Def d, Map<String, String> p, byte[] in) throws Fail {
        try {
            if (val(d, p, "action").equals("Verify")) {
                String h = val(d, p, "hash").trim();
                if (h.isEmpty()) throw new Fail("Enter the hash to check");
                return Extra.check(h, in) ? "Password matches" : "Password does not match";
            }
            byte[] salt = rnd(16);
            String a = val(d, p, "algo");
            if (a.equals("bcrypt")) return Extra.bcrypt(in, salt, whole(p, d, "cost", 12, "Cost"));
            if (a.equals("scrypt")) return Extra.scrypt(in, salt, whole(p, d, "ln", 15, "Cost"), whole(p, d, "blk", 8, "Block size"), whole(p, d, "par", 1, "Parallelism"));
            int type = a.equals("Argon2d") ? 0 : a.equals("Argon2i") ? 1 : 2;
            return Extra.argon2(type, in, salt, whole(p, d, "mem", 19456, "Memory"), whole(p, d, "passes", 2, "Passes"), whole(p, d, "lanes", 1, "Parallelism"));
        } catch (OutOfMemoryError e) {
            throw new Fail("Not enough memory for these settings. Lower the memory or cost.");
        }
    }

    static String sepOf(String v) {
        switch (v) {
            case "Space": return " ";
            case "Underscore": return "_";
            case "Dash": return "-";
            case "Dot": return ".";
            case "None": return "";
            default: return null;
        }
    }

    static String replace(String s, String find, String with, String mode) throws Fail {
        if (find.isEmpty()) throw new Fail("Enter text to find");
        if (mode.equals("Text")) return s.replace(find, with);
        Pattern pt;
        try {
            pt = mode.equals("Regex") ? Pattern.compile(find) : Pattern.compile(find, Pattern.LITERAL | Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
        } catch (IllegalArgumentException e) {
            throw new Fail("Invalid pattern");
        }
        return pt.matcher(s).replaceAll(Matcher.quoteReplacement(with));
    }

    static final Comparator<String> AZ = new Comparator<String>() {
        public int compare(String a, String b) {
            int r = a.compareToIgnoreCase(b);
            return r != 0 ? r : a.compareTo(b);
        }
    };

    static List<String> splitLines(String s) {
        List<String> l = new ArrayList<String>(Arrays.asList(s.split("\\r?\\n", -1)));
        if (l.size() > 1 && l.get(l.size() - 1).isEmpty()) l.remove(l.size() - 1);
        return l;
    }

    static String lines(String s, String op) {
        return lines(s, op, false);
    }

    static String lines(String s, String op, boolean ignoreCase) {
        if (s.isEmpty()) return "";
        List<String> l = splitLines(s);
        boolean trailing = s.endsWith("\n") && l.size() > 0;
        boolean keepTrailing = false;
        switch (op) {
            case "Sort Z-A":
                Collections.sort(l, Collections.reverseOrder(AZ));
                break;
            case "Unique": {
                Map<String, String> seen = new LinkedHashMap<String, String>();
                for (String x : l) {
                    String k = ignoreCase ? x.toLowerCase(Locale.ROOT) : x;
                    if (!seen.containsKey(k)) seen.put(k, x);
                }
                l = new ArrayList<String>(seen.values());
                break;
            }
            case "Remove empty lines": {
                List<String> r = new ArrayList<String>();
                for (String x : l) if (!x.trim().isEmpty()) r.add(x);
                l = r;
                break;
            }
            case "Trim lines":
                for (int i = 0; i < l.size(); i++) l.set(i, l.get(i).trim());
                keepTrailing = true;
                break;
            case "Reverse order":
                Collections.reverse(l);
                break;
            case "Number lines":
                for (int i = 0; i < l.size(); i++) l.set(i, (i + 1) + ". " + l.get(i));
                keepTrailing = true;
                break;
            default:
                Collections.sort(l, AZ);
        }
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) r.append('\n');
            r.append(l.get(i));
        }
        if (keepTrailing && trailing) r.append('\n');
        return r.toString();
    }

    static final Pattern WORD = Pattern.compile("[^\\s\\p{Z}]+");

    static String count(byte[] in, String what) throws Fail {
        return count(in, what, false);
    }

    static String count(byte[] in, String what, boolean noSpace) throws Fail {
        if (what.equals("Bytes")) return Integer.toString(in.length);
        String s = text(in);
        switch (what) {
            case "Words": {
                int n = 0;
                Matcher m = WORD.matcher(s);
                while (m.find()) n++;
                return Integer.toString(n);
            }
            case "Lines": return Integer.toString(s.isEmpty() ? 0 : splitLines(s).size());
            default: {
                if (!noSpace) return Integer.toString(s.codePointCount(0, s.length()));
                int n = 0;
                for (int i = 0; i < s.length(); ) {
                    int cp = s.codePointAt(i);
                    i += Character.charCount(cp);
                    if (!Character.isWhitespace(cp) && !Character.isSpaceChar(cp)) n++;
                }
                return Integer.toString(n);
            }
        }
    }

    static final Pattern LINK = Pattern.compile("https?://\\S+", Pattern.CASE_INSENSITIVE);
    static final Pattern MAIL = Pattern.compile("[\\p{L}\\p{Nd}._%+-]+@[\\p{L}\\p{Nd}.-]+\\.\\p{L}{2,}");
    static final Pattern NUM = Pattern.compile("-?\\d+(?:\\.\\d+)?");
    static final Pattern TAG = Pattern.compile("#[\\p{L}\\p{Nd}_]+");

    static String extract(String s, String what) throws Fail {
        Pattern pt = what.equals("Emails") ? MAIL : what.equals("Numbers") ? NUM : what.equals("Hashtags") ? TAG : LINK;
        Set<String> found = new LinkedHashSet<String>();
        Matcher m = pt.matcher(s);
        while (m.find()) {
            String x = m.group();
            if (pt == LINK) {
                int end = x.length();
                while (end > 0 && ".,;:!?)".indexOf(x.charAt(end - 1)) >= 0) end--;
                x = x.substring(0, end);
                if (x.length() <= x.indexOf("//") + 2) continue;
            }
            found.add(x);
        }
        if (found.isEmpty()) throw new Fail("Nothing found");
        StringBuilder r = new StringBuilder();
        for (String x : found) {
            if (r.length() > 0) r.append('\n');
            r.append(x);
        }
        return r.toString();
    }

    static byte[] encoding(String fmt, boolean encode, byte[] in) throws Exception {
        return encoding(fmt, encode, in, 0);
    }

    static String wrapLines(String s, int n) {
        if (n <= 0 || s.length() <= n) return s;
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < s.length(); i += n) {
            if (i > 0) r.append('\n');
            r.append(s, i, Math.min(s.length(), i + n));
        }
        return r.toString();
    }

    static byte[] encoding(String fmt, boolean encode, byte[] in, int wrap) throws Exception {
        return encoding(fmt, encode, in, wrap, "Automatic");
    }

    static String unpadded(String s) {
        int e = s.length();
        while (e > 0 && s.charAt(e - 1) == '=') e--;
        return s.substring(0, e);
    }

    static byte[] encoding(String fmt, boolean encode, byte[] in, int wrap, String pad) throws Exception {
        if (encode) {
            String r;
            boolean never = pad.equals("Never");
            switch (fmt) {
                case "Base64": {
                    String b = Codec.b64e(in, false, true);
                    r = wrapLines(never ? unpadded(b) : b, wrap);
                    break;
                }
                case "Base64 URL": r = Codec.b64e(in, true, pad.equals("Always")); break;
                case "Base32": r = never ? unpadded(Codec.b32e(in)) : Codec.b32e(in); break;
                case "Base58": r = Codec.b58e(in); break;
                case "Hex": r = Codec.hex(in); break;
                case "URL": r = URLEncoder.encode(text(in), "UTF-8"); break;
                default: r = Codec.htmlE(text(in));
            }
            return utf8(r);
        }
        String x = text(in);
        switch (fmt) {
            case "Base64":
            case "Base64 URL": return Codec.b64d(x);
            case "Base32": return Codec.b32d(x);
            case "Base58": return Codec.b58d(x);
            case "Hex": return Codec.unhex(x);
            case "URL":
                try {
                    return utf8(URLDecoder.decode(x, "UTF-8"));
                } catch (IllegalArgumentException e) {
                    throw new Fail("Not valid URL encoding");
                }
            default: return utf8(Codec.htmlD(x));
        }
    }

    static final int DEFAULT_ROUNDS = 100000;

    static int rounds(String raw) throws Fail {
        String t = raw == null ? "" : raw.trim();
        int n;
        try {
            n = t.isEmpty() ? DEFAULT_ROUNDS : Integer.parseInt(t);
        } catch (NumberFormatException e) {
            n = 0;
        }
        if (n < 1 || n > 10000000) throw new Fail("Rounds must be 1 to 10,000,000");
        return n;
    }

    static byte[] aes(String pw, boolean encrypt, byte[] in) throws Exception {
        return aes(pw, encrypt, in, 32);
    }

    static byte[] aes(String pw, boolean encrypt, byte[] in, int kb) throws Exception {
        return aes(pw, encrypt, in, kb, "");
    }

    static byte[] aes(String pw, boolean encrypt, byte[] in, int kb, String roundsText) throws Exception {
        if (pw.isEmpty()) throw new Fail("Enter a password");
        int rounds = rounds(roundsText);
        String wrong = rounds == DEFAULT_ROUNDS ? "Wrong password or damaged data" : "Wrong password, rounds or damaged data";
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        if (encrypt) {
            byte[] salt = rnd(16), iv = rnd(12);
            c.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(Codec.pbkdf2(pw, salt, rounds, kb), "AES"), new GCMParameterSpec(128, iv));
            byte[] ct = c.doFinal(in);
            byte[] o = new byte[28 + ct.length];
            System.arraycopy(salt, 0, o, 0, 16);
            System.arraycopy(iv, 0, o, 16, 12);
            System.arraycopy(ct, 0, o, 28, ct.length);
            return o;
        }
        if (in.length < 44) throw new Fail("Bad encrypted data");
        try {
            c.init(Cipher.DECRYPT_MODE, new SecretKeySpec(Codec.pbkdf2(pw, Arrays.copyOfRange(in, 0, 16), rounds, kb), "AES"), new GCMParameterSpec(128, Arrays.copyOfRange(in, 16, 28)));
            return c.doFinal(in, 28, in.length - 28);
        } catch (AEADBadTagException e) {
            throw new Fail(wrong);
        } catch (GeneralSecurityException e) {
            throw new Fail(wrong);
        }
    }

    static String jwt(String s) throws Fail {
        String[] a = s.split("\\.", -1);
        if (a.length < 2 || a.length > 3) throw new Fail("Not a JWT");
        StringBuilder r = new StringBuilder();
        String[] names = {"Header", "Payload"};
        for (int i = 0; i < 2; i++) {
            String t;
            try {
                t = new String(Codec.b64d(a[i]), StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                throw new Fail("Not a JWT");
            }
            try {
                t = Codec.json(t.trim(), true);
            } catch (IllegalArgumentException e) {
            }
            if (i > 0) r.append("\n\n");
            r.append(names[i]).append('\n').append(t);
        }
        if (a.length == 3 && !a[2].isEmpty()) r.append("\n\nSignature\n").append(a[2]);
        return r.toString();
    }

    static int clampInt(String x, int lo, int hi, int dflt) {
        if (!x.matches("\\d{1,4}")) return dflt;
        return Math.max(lo, Math.min(hi, Integer.parseInt(x)));
    }

    static String toPem(byte[] der, String label) {
        return "-----BEGIN " + label + "-----\n" + wrapLines(Codec.b64e(der, false, true), 64) + "\n-----END " + label + "-----";
    }

    static byte[] pem(String s, String label) throws Fail {
        String t = s.trim(), b = "-----BEGIN " + label + "-----", e = "-----END " + label + "-----";
        if (!t.startsWith(b) || !t.endsWith(e) || t.length() < b.length() + e.length()) throw new Fail("Paste a PEM key that starts with " + b);
        try {
            return Codec.b64d(t.substring(b.length(), t.length() - e.length()));
        } catch (IllegalArgumentException x) {
            throw new Fail("The key is not valid Base64");
        }
    }

    static String ecdsa(Def d, Map<String, String> p, byte[] in) throws Exception {
        boolean sign = val(d, p, "action").equals("Sign");
        Signature sg = Signature.getInstance(val(d, p, "hash").replace("SHA-", "SHA") + "withECDSA");
        KeyFactory kf = KeyFactory.getInstance("EC");
        if (sign) {
            String k = val(d, p, "priv");
            if (k.trim().isEmpty()) throw new Fail("Paste a private key");
            PrivateKey pk;
            try {
                pk = kf.generatePrivate(new PKCS8EncodedKeySpec(pem(k, "PRIVATE KEY")));
            } catch (InvalidKeySpecException e) {
                throw new Fail("Not a valid EC private key");
            }
            sg.initSign(pk);
            sg.update(in);
            return Codec.b64e(sg.sign(), false, true);
        }
        String k = val(d, p, "pub"), sv = val(d, p, "sig");
        if (k.trim().isEmpty()) throw new Fail("Paste a public key");
        if (sv.trim().isEmpty()) throw new Fail("Paste the signature");
        PublicKey pk;
        try {
            pk = kf.generatePublic(new X509EncodedKeySpec(pem(k, "PUBLIC KEY")));
        } catch (InvalidKeySpecException e) {
            throw new Fail("Not a valid EC public key");
        }
        byte[] sb;
        try {
            sb = Codec.b64d(sv);
        } catch (IllegalArgumentException e) {
            throw new Fail("The signature is not valid Base64");
        }
        sg.initVerify(pk);
        sg.update(in);
        try {
            return sg.verify(sb) ? "Valid signature" : "Signature does not match";
        } catch (SignatureException e) {
            return "Signature does not match";
        }
    }

    static String jsonDiff(String a, String b) throws Exception {
        if (b.isEmpty()) throw new Fail("Enter the second JSON");
        Codec.json(a, false);
        try {
            Codec.json(b, false);
        } catch (IllegalArgumentException e) {
            throw new Fail("Second JSON: " + e.getMessage());
        }
        List<String> out = new ArrayList<String>();
        diff("$", new JSONTokener(a).nextValue(), new JSONTokener(b).nextValue(), out);
        if (out.isEmpty()) return "Identical";
        StringBuilder r = new StringBuilder();
        for (int i = 0; i < out.size() && i < 200; i++) {
            if (i > 0) r.append('\n');
            r.append(out.get(i));
        }
        if (out.size() > 200) r.append("\n\u2026and ").append(out.size() - 200).append(" more");
        return r.toString();
    }

    static String show(Object o) {
        if (o instanceof String) return JSONObject.quote((String) o);
        if (o instanceof Number) return new java.math.BigDecimal(o.toString()).stripTrailingZeros().toPlainString();
        return String.valueOf(o);
    }

    static boolean same(Object x, Object y) {
        if (x instanceof Number && y instanceof Number) return new java.math.BigDecimal(x.toString()).compareTo(new java.math.BigDecimal(y.toString())) == 0;
        return Objects.equals(x, y);
    }

    static String child(String path, String key) {
        return key.matches("[A-Za-z_][A-Za-z0-9_]*") ? path + "." + key : path + "[" + JSONObject.quote(key) + "]";
    }

    static void diff(String path, Object x, Object y, List<String> out) {
        if (x instanceof JSONObject && y instanceof JSONObject) {
            JSONObject l = (JSONObject) x, r = (JSONObject) y;
            TreeSet<String> keys = new TreeSet<String>();
            for (Iterator<?> it = l.keys(); it.hasNext(); ) keys.add((String) it.next());
            for (Iterator<?> it = r.keys(); it.hasNext(); ) keys.add((String) it.next());
            for (String k : keys) {
                if (!r.has(k)) out.add(child(path, k) + ": only in first");
                else if (!l.has(k)) out.add(child(path, k) + ": only in second");
                else diff(child(path, k), l.opt(k), r.opt(k), out);
            }
        } else if (x instanceof JSONArray && y instanceof JSONArray) {
            JSONArray l = (JSONArray) x, r = (JSONArray) y;
            for (int i = 0; i < Math.max(l.length(), r.length()); i++) {
                String c = path + "[" + i + "]";
                if (i >= r.length()) out.add(c + ": only in first");
                else if (i >= l.length()) out.add(c + ": only in second");
                else diff(c, l.opt(i), r.opt(i), out);
            }
        } else if (!same(x, y)) {
            out.add(path + ": " + show(x) + " -> " + show(y));
        }
    }

    static int outLen(String v) throws Fail {
        v = v.trim();
        if (v.isEmpty()) return 0;
        if (!v.matches("\\d{1,4}") || Integer.parseInt(v) < 1 || Integer.parseInt(v) > 1024) throw new Fail("Output bytes must be 1 to 1024");
        return Integer.parseInt(v);
    }

    static String hashOut(String hex, String fmt) {
        if (fmt.equals("HEX")) return hex.toUpperCase(Locale.ROOT);
        if (fmt.equals("Base64")) return Codec.b64e(Codec.unhex(hex), false, true);
        return hex;
    }

    static final String[] PW_SET = {"ABCDEFGHJKLMNPQRSTUVWXYZ", "abcdefghijkmnopqrstuvwxyz", "23456789", "!@#$%^&*-_=+?"};
    static final String[] PW_FULL = {"ABCDEFGHIJKLMNOPQRSTUVWXYZ", "abcdefghijklmnopqrstuvwxyz", "0123456789", "!@#$%^&*-_=+?"};
    static final String[] PW_KEY = {"upper", "lower", "digits", "symbols"};

    static String generate(Def d, Map<String, String> p) throws Exception {
        String kind = val(d, p, "kind");
        StringBuilder r = new StringBuilder();
        if (kind.equals("Password")) {
            int n = clampInt(val(d, p, "length").trim(), 4, 128, 20);
            String[] sets = val(d, p, "clear").equals("Off") ? PW_FULL : PW_SET;
            List<String> on = new ArrayList<String>();
            for (int i = 0; i < PW_KEY.length; i++) if (!val(d, p, PW_KEY[i]).equals("Off")) on.add(sets[i]);
            if (on.isEmpty()) throw new Fail("Turn on at least one character type");
            StringBuilder pool = new StringBuilder();
            for (String x : on) {
                pool.append(x);
                r.append(x.charAt(R.nextInt(x.length())));
            }
            while (r.length() < n) r.append(pool.charAt(R.nextInt(pool.length())));
            for (int i = r.length() - 1; i > 0; i--) {
                int j = R.nextInt(i + 1);
                char t = r.charAt(i);
                r.setCharAt(i, r.charAt(j));
                r.setCharAt(j, t);
            }
        } else if (kind.equals("EC key pair")) {
            String c = val(d, p, "curve");
            KeyPairGenerator g = KeyPairGenerator.getInstance("EC");
            g.initialize(new ECGenParameterSpec(c.equals("P-521") ? "secp521r1" : c.equals("P-384") ? "secp384r1" : "secp256r1"), R);
            KeyPair kp = g.generateKeyPair();
            r.append(toPem(kp.getPrivate().getEncoded(), "PRIVATE KEY")).append("\n\n").append(toPem(kp.getPublic().getEncoded(), "PUBLIC KEY"));
        } else if (kind.equals("Token")) {
            byte[] b = rnd(clampInt(val(d, p, "bytes").trim(), 4, 128, 32));
            r.append(val(d, p, "tfmt").equals("Base64 URL") ? Codec.b64e(b, true, false) : Codec.hex(b));
        } else {
            int n = clampInt(val(d, p, "count").trim(), 1, 50, 1);
            for (int i = 0; i < n; i++) {
                if (i > 0) r.append('\n');
                r.append(UUID.randomUUID());
            }
        }
        return r.toString();
    }

    static final Pattern OFFSET = Pattern.compile("(?:GMT|UTC)?([+-])(\\d{1,2})(?::?(\\d{2}))?");

    static TimeZone zoneOf(String z) throws Fail {
        Matcher m = OFFSET.matcher(z);
        if (m.matches()) {
            int h = Integer.parseInt(m.group(2)), mi = m.group(3) == null ? 0 : Integer.parseInt(m.group(3));
            if (h > 14 || mi > 59) throw new Fail("Unknown time zone");
            return TimeZone.getTimeZone(String.format(Locale.US, "GMT%s%02d:%02d", m.group(1), h, mi));
        }
        if (!Arrays.asList(TimeZone.getAvailableIDs()).contains(z)) throw new Fail("Unknown time zone");
        return TimeZone.getTimeZone(z);
    }

    static String time(String x) throws Fail {
        return time(x, "");
    }

    static String time(String x, String zone) throws Fail {
        TimeZone tz = zone.isEmpty() ? null : zoneOf(zone);
        long ms;
        if (x.isEmpty()) ms = System.currentTimeMillis();
        else if (x.matches("-?\\d+")) {
            try {
                ms = x.replace("-", "").length() >= 13 ? Long.parseLong(x) : Long.parseLong(x) * 1000;
            } catch (NumberFormatException e) {
                throw new Fail("Number is too large");
            }
        } else {
            ms = -1;
            String[] fm = {"yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd"};
            boolean done = false;
            for (String f : fm) {
                SimpleDateFormat sd = new SimpleDateFormat(f, Locale.US);
                sd.setTimeZone(tz != null && !f.endsWith("'Z'") ? tz : TimeZone.getTimeZone("UTC"));
                sd.setLenient(false);
                try {
                    ms = sd.parse(x).getTime();
                    done = true;
                    break;
                } catch (java.text.ParseException e) {
                }
            }
            if (!done) throw new Fail("Use a Unix time or 2024-05-31T12:00:00Z");
        }
        SimpleDateFormat u = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        u.setTimeZone(TimeZone.getTimeZone("UTC"));
        SimpleDateFormat l = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US);
        String r = "Unix s    " + (long) Math.floor(ms / 1000.0) + "\nUnix ms   " + ms + "\nUTC       " + u.format(new Date(ms)) + "\nLocal     " + l.format(new Date(ms));
        if (tz == null) return r;
        SimpleDateFormat zf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US);
        zf.setTimeZone(tz);
        return r + "\nZone      " + zf.format(new Date(ms)) + " " + zone;
    }

    static final Map<String, String> EXT = new HashMap<String, String>();

    static {
        EXT.put("Base64", "b64");
        EXT.put("Base64 URL", "b64");
        EXT.put("Base32", "b32");
        EXT.put("Base58", "b58");
        EXT.put("Hex", "hex");
        EXT.put("URL", "url");
        EXT.put("HTML", "html");
        EXT.put("Gzip", "gz");
        EXT.put("Deflate", "zz");
    }

    static String baseOf(String n) {
        int dot = n.lastIndexOf('.');
        return dot > 0 ? n.substring(0, dot) : n;
    }

    static String undo(String n, String ext) {
        return n.endsWith("." + ext) && n.length() > ext.length() + 1 ? n.substring(0, n.length() - ext.length() - 1) : baseOf(n) + ".bin";
    }

    public static String nextName(String id, Map<String, String> p, String n) {
        Def d = get(id);
        switch (id) {
            case "enc": {
                String e = EXT.get(val(d, p, "fmt"));
                return val(d, p, "dir").equals("Encode") ? n + "." + e : undo(n, e);
            }
            case "zip": {
                String e = EXT.get(val(d, p, "fmt"));
                return val(d, p, "dir").equals("Zip") ? n + "." + e : undo(n, e);
            }
            case "aes": return val(d, p, "dir").equals("Encrypt") ? n + ".enc" : undo(n, "enc");
            case "qr": return baseOf(n) + (val(d, p, "mode").equals("Create") ? ".png" : ".txt");
            case "json": return n.endsWith(".json") ? n : baseOf(n) + ".json";
            default: return n;
        }
    }
}

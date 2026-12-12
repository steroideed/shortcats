package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class CoreTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static void fails(String name, Runnable r) {
        try {
            r.run();
            bad++;
            System.out.println("FAIL " + name + " did not throw");
        } catch (RuntimeException e) {
            ok++;
        }
    }

    interface Thrower { void go() throws Exception; }

    static void failsEx(String name, Thrower t, String contains) {
        try {
            t.go();
            bad++;
            System.out.println("FAIL " + name + " did not throw");
        } catch (Engine.Fail e) {
            if (contains == null || e.getMessage().contains(contains)) ok++;
            else {
                bad++;
                System.out.println("FAIL " + name + " message: " + e.getMessage());
            }
        } catch (Exception e) {
            bad++;
            System.out.println("FAIL " + name + " wrong exception " + e);
        }
    }

    static byte[] b(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    static String s(byte[] x) { return new String(x, StandardCharsets.UTF_8); }

    static String h(String a, String in, String key) throws Exception { return Codec.hash(a, b(in), key, null); }

    static Map<String, String> m(String... kv) {
        Map<String, String> r = new LinkedHashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2) r.put(kv[i], kv[i + 1]);
        return r;
    }

    static String run(String id, String in, String... kv) throws Exception { return s(Engine.run(id, m(kv), b(in), null)); }

    public static void main(String[] a) throws Exception {
        eq("md5", "900150983cd24fb0d6963f7d28e17f72", h("MD5", "abc", ""));
        eq("sha1", "a9993e364706816aba3e25717850c26c9cd0d89d", h("SHA-1", "abc", ""));
        eq("sha256", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", h("SHA-256", "abc", ""));
        eq("sha256 empty", "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", h("SHA-256", "", ""));
        eq("sha3-256", "3a985da74fe225b2045c172d6bd390bd855f086e3e9d525b46bfe24511431532", h("SHA3-256", "abc", ""));
        eq("keccak256", "4e03657aea45a94fc7d47ba826c8d667c0d1e6e33a64a036ec44f58fa12d6c45", h("Keccak-256", "abc", ""));
        eq("shake128", "7f9c2ba4e88f827d616045507605853ed73b8093f6efbc88eb1a6eacfa66ef26", h("SHAKE128", "", ""));
        eq("crc32", "cbf43926", h("CRC-32", "123456789", ""));
        eq("crc16", "bb3d", h("CRC-16", "123456789", ""));
        eq("adler", "11e60398", h("Adler-32", "Wikipedia", ""));
        eq("hmac", "f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8", h("SHA-256", "The quick brown fox jumps over the lazy dog", "key"));
        eq("sha256d", Codec.hex(java.security.MessageDigest.getInstance("SHA-256").digest(java.security.MessageDigest.getInstance("SHA-256").digest(b("abc")))), h("SHA-256d", "abc", ""));
        eq("pbkdf2 1", "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b", Codec.hex(Codec.pbkdf2("password", b("salt"), 1, 32)));
        eq("pbkdf2 2", "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43", Codec.hex(Codec.pbkdf2("password", b("salt"), 2, 32)));
        eq("pbkdf2 4096", "c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a", Codec.hex(Codec.pbkdf2("password", b("salt"), 4096, 32)));
        eq("pbkdf2 rfc7914 64", "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc49ca9cccf179b645991664b39d77ef317c71b845b1e30bd509112041d3a19783", Codec.hex(Codec.pbkdf2("passwd", b("salt"), 1, 64)));
        eq("pbkdf2 rfc7914 80000", "4ddcd8f60b98be21830cee5ef22701f9641a4418d04c0414aeff08876b34ab56a1d425a1225833549adb841b51c9b3176a272bdebba1d078478f62b397f33c8d", Codec.hex(Codec.pbkdf2("Password", b("NaCl"), 80000, 64)));
        eq("pbkdf2 two blocks", "348c89dbcbd32b2f32d814b8116e84cf2b17347ebc1800181c4e2a1fb8dd53e1c635518c7dac47e9", Codec.hex(Codec.pbkdf2("passwordPASSWORDpassword", b("saltSALTsaltSALTsaltSALTsaltSALTsalt"), 4096, 40)));
        eq("pbkdf2 empty password", "f135c27993baf98773c5cdb40a5706ce6a345cde61b000a67858650cd6a324d7", Codec.hex(Codec.pbkdf2("", b("salt"), 1, 32)));

        String[][] v = {{"", ""}, {"f", "Zg=="}, {"fo", "Zm8="}, {"foo", "Zm9v"}, {"foob", "Zm9vYg=="}, {"fooba", "Zm9vYmE="}, {"foobar", "Zm9vYmFy"}};
        for (String[] t : v) {
            eq("b64e " + t[0], t[1], Codec.b64e(b(t[0]), false, true));
            eq("b64d " + t[1], t[0], s(Codec.b64d(t[1])));
        }
        Random rnd = new Random(7);
        for (int n = 0; n < 200; n++) {
            byte[] x = new byte[n];
            rnd.nextBytes(x);
            eq("b64 std " + n, java.util.Base64.getEncoder().encodeToString(x), Codec.b64e(x, false, true));
            eq("b64 url " + n, java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(x), Codec.b64e(x, true, false));
            eq("b64 rt " + n, Codec.hex(x), Codec.hex(Codec.b64d(Codec.b64e(x, true, false))));
            eq("b32 rt " + n, Codec.hex(x), Codec.hex(Codec.b32d(Codec.b32e(x))));
            byte[] z = new byte[n + 2];
            System.arraycopy(x, 0, z, 2, n);
            eq("b58 rt " + n, Codec.hex(z), Codec.hex(Codec.b58d(Codec.b58e(z))));
        }
        eq("b64 spaces", "foobar", s(Codec.b64d("Zm9v\n YmFy ")));
        eq("b64 nopad", "fo", s(Codec.b64d("Zm8")));
        fails("b64 bad char", () -> Codec.b64d("Zm9v!"));
        fails("b64 bad len", () -> Codec.b64d("Zm9vY"));
        eq("b32", "MZXW6YTBOI======", Codec.b32e(b("foobar")));
        eq("b58", "2NEpo7TZRRrLZSi2U", Codec.b58e(b("Hello World!")));
        eq("hex", "0a1b", Codec.hex(Codec.unhex("0A 1b")));
        fails("hex odd", () -> Codec.unhex("abc"));
        fails("hex bad", () -> Codec.unhex("zz"));
        eq("html", "&lt;a href=&quot;x&quot;&gt;&amp;&#39;", Codec.htmlE("<a href=\"x\">&'"));
        eq("htmlD", "A&lt;<\u00e9", Codec.htmlD("&#x41;&amp;lt;&lt;&eacute;".replace("&eacute;", "&#233;")));
        eq("htmlD plain", "a & b", Codec.htmlD("a & b"));

        eq("json pretty", "{\n  \"a\": [\n    1,\n    2.50E+3,\n    {}\n  ],\n  \"b\": \"x\\/y\\u00e9\",\n  \"c\": null\n}", Codec.json("{\"a\":[1, 2.50E+3,{}],\"b\":\"x\\/y\\u00e9\" ,\"c\":null}", true));
        eq("json min", "{\"a\":[1,true,[]]}", Codec.json("{ \"a\" : [ 1 , true , [ ] ] }", false));
        eq("json scalar", "\"x\"", Codec.json(" \"x\" ", true));
        eq("json bigint", "12345678901234567890123", Codec.json("12345678901234567890123", true));
        for (String bad : new String[]{"", "{", "{\"a\":}", "[1,]", "{'a':1}", "{\"a\":1,}", "01", "1.", "\"\\x\"", "[1] 2", "nul", "{a:1}", "\"a\nb\""})
            fails("json bad " + bad, () -> Codec.json(bad, true));

        eq("case camel", "helloWorldFoo", Codec.caseOf("hello_world-Foo", 0));
        eq("case pascal", "HelloWorld", Codec.caseOf("helloWorld", 1));
        eq("case snake", "my_http_server", Codec.caseOf("myHttpServer", 2));
        eq("case kebab", "a-b-c", Codec.caseOf("  A B  C ", 3));
        eq("case const", "A_B", Codec.caseOf("aB", 4));
        eq("case cyr", "\u043f\u0440\u0438\u0432\u0435\u0442\u041c\u0438\u0440", Codec.caseOf("\u041f\u0440\u0438\u0432\u0435\u0442 \u043c\u0438\u0440", 0));
        eq("case empty", "", Codec.caseOf("---", 0));

        eq("utf8 ok", true, Codec.isUtf8(b("h\u00e9llo \u4e16\u754c")));
        eq("utf8 bin", false, Codec.isUtf8(new byte[]{(byte) 0xff, 1, 2}));
        eq("utf8 cut", false, Codec.isUtf8(new byte[]{(byte) 0xe4, (byte) 0xb8}));
        eq("size", "1.5 KB", Codec.size(1536));
        eq("size b", "12 B", Codec.size(12));
        eq("size mb", "12 MB", Codec.size(12L << 20));

        eq("enc b64", "aGk=", run("enc", "hi", "dir", "Encode", "fmt", "Base64"));
        eq("enc b64url", "-_8", s(Engine.run("enc", m("dir", "Encode", "fmt", "Base64 URL"), new byte[]{(byte) 0xfb, (byte) 0xff}, null)));
        eq("enc dec", "hi", run("enc", "aGk", "dir", "Decode", "fmt", "Base64"));
        eq("enc url", "a+b%26c%D0%B9", run("enc", "a b&c\u0439", "dir", "Encode", "fmt", "URL"));
        eq("enc url dec", "a b&c\u0439", run("enc", "a+b%26c%D0%B9", "dir", "Decode", "fmt", "URL"));
        failsEx("enc url bad", () -> run("enc", "%zz", "dir", "Decode", "fmt", "URL"), "URL");
        failsEx("enc b64 bad", () -> run("enc", "@@@", "dir", "Decode", "fmt", "Base64"), "Base64");
        failsEx("enc html on binary", () -> Engine.run("enc", m("dir", "Encode", "fmt", "HTML"), new byte[]{(byte) 0xff}, null), "text");
        for (String f : new String[]{"Base64", "Base64 URL", "Base32", "Base58", "Hex"}) {
            byte[] bin = {0, 0, 1, (byte) 200, 5, (byte) 255};
            byte[] e = Engine.run("enc", m("dir", "Encode", "fmt", f), bin, null);
            eq("enc rt " + f, Codec.hex(bin), Codec.hex(Engine.run("enc", m("dir", "Decode", "fmt", f), e, null)));
        }
        for (String f : new String[]{"Gzip", "Deflate"}) {
            byte[] c = Engine.run("zip", m("dir", "Zip", "fmt", f), b("aaaaaaaaaabbbbbbbbbb"), null);
            eq("zip rt " + f, "aaaaaaaaaabbbbbbbbbb", s(Engine.run("zip", m("dir", "Unzip", "fmt", f), c, null)));
            failsEx("zip bad " + f, () -> run("zip", "not compressed", "dir", "Unzip", "fmt", f), "Not valid");
        }
        byte[] enc = Engine.run("aes", m("dir", "Encrypt", "pw", "secret"), b("attack at dawn"), null);
        eq("aes len", 28 + 14 + 16, enc.length);
        eq("aes rt", "attack at dawn", s(Engine.run("aes", m("dir", "Decrypt", "pw", "secret"), enc, null)));
        failsEx("aes wrong", () -> Engine.run("aes", m("dir", "Decrypt", "pw", "nope"), enc, null), "Wrong password");
        failsEx("aes short", () -> Engine.run("aes", m("dir", "Decrypt", "pw", "x"), new byte[10], null), "Bad encrypted");
        failsEx("aes nopw", () -> Engine.run("aes", m("dir", "Encrypt", "pw", ""), b("x"), null), "password");
        eq("hash op", "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", run("hash", "abc", "algo", "SHA-256", "key", ""));
        failsEx("hmac keccak", () -> run("hash", "abc", "algo", "Keccak-256", "key", "k"), "HMAC");
        eq("kdf", "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b", run("kdf", "password", "salt", "salt", "iter", "1"));
        eq("kdf empty input", "f135c27993baf98773c5cdb40a5706ce6a345cde61b000a67858650cd6a324d7", run("kdf", "", "salt", "salt", "iter", "1"));
        failsEx("kdf iter", () -> run("kdf", "p", "iter", "0"), "Rounds");
        failsEx("kdf iter text", () -> run("kdf", "p", "iter", "x"), "Rounds");
        eq("json op", "{\n  \"a\": 1\n}", run("json", " {\"a\":1} ", "mode", "Format"));
        failsEx("json op bad", () -> run("json", "{", "mode", "Format"), "JSON");
        String tok = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkpvaG4gRG9lIiwiaWF0IjoxNTE2MjM5MDIyfQ.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c";
        String j = run("jwt", tok);
        eq("jwt head", true, j.startsWith("Header\n{\n  \"alg\": \"HS256\""));
        eq("jwt sig", true, j.endsWith("Signature\nSflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c"));
        failsEx("jwt bad", () -> run("jwt", "abc"), "JWT");
        eq("case op all", true, run("case", "hello world", "style", "All styles").startsWith("camelCase\nhelloWorld\n\nPascalCase\nHelloWorld"));
        eq("case op one", "hello_world", run("case", "Hello World", "style", "snake_case"));
        eq("time", true, run("time", "1700000000").contains("UTC       2023-11-14T22:13:20Z"));
        eq("time ms", true, run("time", "1700000000123").startsWith("Unix s    1700000000\nUnix ms   1700000000123"));
        eq("time iso", true, run("time", "2023-11-14T22:13:20Z").startsWith("Unix s    1700000000"));
        eq("time neg", true, run("time", "-1").startsWith("Unix s    -1\n"));
        failsEx("time bad", () -> run("time", "tomorrow"), "Unix");
        eq("gen uuid count", 3, run("gen", "", "kind", "UUID v4", "count", "3").split("\n").length);
        eq("gen uuid default", 1, run("gen", "", "kind", "UUID v4", "count", "").split("\n").length);
        eq("gen pw len", 12, run("gen", "", "kind", "Password", "length", "12").length());
        eq("gen pw clamp", 4, run("gen", "", "kind", "Password", "length", "1").length());

        eq("name enc", "photo.png.b64", Engine.nextName("enc", m("dir", "Encode", "fmt", "Base64"), "photo.png"));
        eq("name dec", "photo.png", Engine.nextName("enc", m("dir", "Decode", "fmt", "Base64"), "photo.png.b64"));
        eq("name dec other", "notes.bin", Engine.nextName("enc", m("dir", "Decode", "fmt", "Base64"), "notes.txt"));
        eq("name dec bare", "output.bin", Engine.nextName("enc", m("dir", "Decode", "fmt", "Base64"), "output"));
        eq("name zip", "a.txt.gz", Engine.nextName("zip", m("dir", "Zip", "fmt", "Gzip"), "a.txt"));
        eq("name unzip", "a.txt", Engine.nextName("zip", m("dir", "Unzip", "fmt", "Gzip"), "a.txt.gz"));
        eq("name aes", "a.enc", Engine.nextName("aes", m("dir", "Encrypt"), "a"));
        eq("name json", "data.json", Engine.nextName("json", m(), "data.txt"));
        eq("name json bare", "output.json", Engine.nextName("json", m(), "output"));

        eq("summary enc", "Encode \u00b7 Base64", Engine.summary(Engine.get("enc"), m("dir", "Encode", "fmt", "Base64")));
        eq("summary aes", "Encrypt \u00b7 Asks for password", Engine.summary(Engine.get("aes"), m("dir", "Encrypt", "pw", "")));
        eq("summary aes set", "Encrypt \u00b7 Password set", Engine.summary(Engine.get("aes"), m("dir", "Encrypt", "pw", "x")));
        eq("summary hash", "SHA-256", Engine.summary(Engine.get("hash"), m()));
        eq("summary jwt", "Decode a token", Engine.summary(Engine.get("jwt"), m()));
        eq("defaults flow case", "camelCase", Engine.defaults(Engine.get("case"), true).get("style"));
        eq("defaults tool case", "All styles", Engine.defaults(Engine.get("case"), false).get("style"));

        Flow[] t = Flow.templates();
        eq("templates", 13, t.length);
        Flow f = t[1];
        eq("route", "Pick a file \u2192 Encode / Decode", f.route());
        Flow.Out o = f.run(new byte[]{1, 2, 3}, "bin.dat", null, null);
        eq("flow file b64", "AQID", s(o.data));
        eq("flow name", "bin.dat.b64", o.name);
        Flow back = Flow.fromJson(f.toJson());
        eq("json rt id", f.id, back.id);
        eq("json rt route", f.route(), back.route());
        eq("json rt params", f.steps.get(0).p, back.steps.get(0).p);
        Flow rt = Flow.fromJson(new org.json.JSONObject(t[6].toJson().toString()));
        eq("flow enc needs pw", true, rt.needsSecret(0));
        eq("flow enc 2nd no pw", false, rt.needsSecret(1));
        Flow.Out e1 = rt.run(b("top secret"), null, new String[]{"pw", null}, null);
        Flow dec = Flow.fromJson(new org.json.JSONObject(t[7].toJson().toString()));
        eq("flow decrypt", "top secret", s(dec.run(e1.data, null, new String[]{null, "pw"}, null).data));
        failsEx("flow error step", () -> dec.run(e1.data, null, new String[]{null, "bad"}, null), "Step 2, Encrypt / Decrypt: Wrong password");
        Flow g = new Flow("g", 1).with("gen", new Flow.Step("hash", "algo", "MD5"));
        eq("gen src params", "UUID v4", g.srcP.get("kind"));
        Flow broken = Flow.fromJson(new org.json.JSONObject("{\"id\":\"x\",\"name\":\"n\",\"src\":\"weird\",\"steps\":[{\"op\":\"gone\"},{\"op\":\"gen\"},{\"op\":\"hash\",\"p\":{\"algo\":\"MD5\"}}]}"));
        eq("tolerant src", "text", broken.src);
        eq("tolerant steps", 1, broken.steps.size());
        newSteps();
        acts();
        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }

    static Map<String, String> q(String id, String... kv) {
        Map<String, String> m = Engine.defaults(Engine.get(id), false);
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }

    static String rr(String id, String in, String... kv) throws Exception {
        return s(Engine.run(id, q(id, kv), b(in), null));
    }

    static void newSteps() throws Exception {
        eq("replace text", "a-b-c", rr("replace", "a b c", "find", " ", "with", "-"));
        eq("replace text case", "xBx", rr("replace", "aBa", "find", "a", "with", "x"));
        eq("replace ignore case", "xxx", rr("replace", "aAa", "find", "a", "with", "x", "mode", "Text, ignore case"));
        eq("replace ignore literal", "a!b", rr("replace", "a.b", "find", ".", "with", "!", "mode", "Text, ignore case"));
        eq("replace regex", "a#b#", rr("replace", "a1b22", "find", "\\d+", "with", "#", "mode", "Regex"));
        eq("replace regex literal repl", "$1", rr("replace", "x", "find", "(x)", "with", "$1", "mode", "Regex"));
        eq("replace empty with", "ac", rr("replace", "abc", "find", "b", "with", ""));
        eq("replace unicode", "\u00fcb\u00fc", rr("replace", "\u00e4b\u00e4", "find", "\u00e4", "with", "\u00fc"));
        eq("replace empty input", "", rr("replace", "", "find", "a", "with", "b"));
        failsEx("replace empty find", () -> rr("replace", "abc", "find", ""), "Enter text to find");
        failsEx("replace bad regex", () -> rr("replace", "abc", "find", "(", "mode", "Regex"), "Invalid pattern");

        eq("lines sort", "a\nB\nc", rr("lines", "c\nB\na", "op", "Sort A-Z"));
        eq("lines sort desc", "c\nB\na", rr("lines", "a\nB\nc", "op", "Sort Z-A"));
        eq("lines dedupe", "a\nb\nc", rr("lines", "a\nb\na\nc\nb", "op", "Unique"));
        eq("lines empty removed", "a\nb", rr("lines", "a\n\n \nb", "op", "Remove empty lines"));
        eq("lines trim", "a\nb", rr("lines", "  a \n\tb", "op", "Trim lines"));
        eq("lines trim trailing", "a\nb\n", rr("lines", " a\n b\n", "op", "Trim lines"));
        eq("lines reverse", "c\nb\na", rr("lines", "a\nb\nc", "op", "Reverse order"));
        eq("lines number", "1. x\n2. y", rr("lines", "x\ny", "op", "Number lines"));
        eq("lines number trailing", "1. x\n2. y\n", rr("lines", "x\ny\n", "op", "Number lines"));
        eq("lines crlf", "b\na", rr("lines", "a\r\nb", "op", "Reverse order"));
        eq("lines empty", "", rr("lines", "", "op", "Sort A-Z"));
        eq("lines unicode", "\u00e4\n\u00f6", rr("lines", "\u00f6\n\u00e4", "op", "Sort A-Z"));

        eq("wrap", "<a>", rr("wrap", "a", "before", "<", "after", ">"));
        eq("wrap before only", "> a", rr("wrap", "a", "before", "> "));
        eq("wrap empty input", "[]", rr("wrap", "", "before", "[", "after", "]"));
        eq("wrap unicode", "\u2192\u00e4", rr("wrap", "\u00e4", "before", "\u2192"));

        eq("count chars", "3", rr("count", "abc", "what", "Chars"));
        eq("count chars astral", "2", rr("count", "a\uD83D\uDE00", "what", "Chars"));
        eq("count words", "3", rr("count", " a  b\nc ", "what", "Words"));
        eq("count words empty", "0", rr("count", "", "what", "Words"));
        eq("count lines", "3", rr("count", "a\nb\nc", "what", "Lines"));
        eq("count lines trailing", "2", rr("count", "a\nb\n", "what", "Lines"));
        eq("count lines empty", "0", rr("count", "", "what", "Lines"));
        eq("count bytes", "3", rr("count", "a\u00e4", "what", "Bytes"));
        eq("count bytes utf8", "6", rr("count", "\u20ac\u20ac", "what", "Bytes"));
        eq("count bytes empty", "0", rr("count", "", "what", "Bytes"));

        eq("extract links", "https://a.com/x\nhttp://b.org", rr("extract", "see https://a.com/x, and (http://b.org). again https://a.com/x", "what", "Links"));
        eq("extract emails", "a@b.co\nx.y+z@mail.example.org", rr("extract", "mail a@b.co or x.y+z@mail.example.org; a@b.co", "what", "Emails"));
        eq("extract numbers", "12\n-3.5\n7", rr("extract", "a12 b -3.5 c7 12", "what", "Numbers"));
        eq("extract hashtags", "#one\n#t_wo\n#\u00fcber", rr("extract", "x #one #t_wo, #\u00fcber #one", "what", "Hashtags"));
        failsEx("extract none", () -> rr("extract", "nothing", "what", "Links"), "Nothing found");
        failsEx("extract empty", () -> rr("extract", "", "what", "Emails"), "Nothing found");
        eq("steps registered", true, Engine.get("replace") != null && Engine.get("lines") != null && Engine.get("wrap") != null && Engine.get("count") != null && Engine.get("extract") != null);
    }

    static void acts() {
        eq("acts count", 11, Acts.DEFS.length);
        eq("acts is copy", true, Acts.is("copy"));
        eq("acts is hash", false, Acts.is("hash"));
        eq("acts get unknown", null, Acts.get("nope"));
        eq("acts launches copy", false, Acts.launches("copy"));
        eq("acts launches share", true, Acts.launches("share"));
        eq("acts launches hash", false, Acts.launches("hash"));
        eq("expand", "https://x.com/?q=a+b%26c", Acts.expand("https://x.com/?q={input}", " a b&c "));
        eq("expand twice", "1-1", Acts.expand("{input}-{input}", "1"));
        eq("expand none", "https://x.com", Acts.expand("https://x.com", "zzz"));
        eq("expand unicode", "%C3%A4", Acts.expand("{input}", "\u00e4"));
        eq("link http", true, Acts.allowedLink("http://a.b"));
        eq("link https upper", true, Acts.allowedLink("HTTPS://a.b"));
        eq("link geo", true, Acts.allowedLink("geo:0,0?q=x"));
        eq("link mailto", true, Acts.allowedLink("mailto:a@b.c"));
        eq("link tel", true, Acts.allowedLink("tel:123"));
        eq("link javascript", false, Acts.allowedLink("javascript:alert(1)"));
        eq("link intent", false, Acts.allowedLink("intent://x#Intent;end"));
        eq("link file", false, Acts.allowedLink("file:///sdcard/x"));
        eq("link content", false, Acts.allowedLink("content://x"));
        eq("link no scheme", false, Acts.allowedLink("example.com"));
        eq("link null", false, Acts.allowedLink(null));
        eq("phone plain", "+1 (555) 010-9999", Acts.phone(" +1 (555) 010-9999 "));
        eq("phone star", "*123#", Acts.phone("*123#"));
        eq("phone letters", null, Acts.phone("call me"));
        eq("phone no digit", null, Acts.phone("+-()"));
        eq("phone empty", null, Acts.phone(""));
        eq("phone null", null, Acts.phone(null));
        eq("phone long", null, Acts.phone("1234567890123456789012345678901234"));
        eq("phone newline", null, Acts.phone("123\n456"));
    }
}

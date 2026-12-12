package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class SettingsTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static Map<String, String> m(String... kv) {
        Map<String, String> r = new LinkedHashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2) r.put(kv[i], kv[i + 1]);
        return r;
    }

    static byte[] runB(String id, byte[] in, String... kv) throws Exception {
        return Engine.run(id, m(kv), in, null);
    }

    static String run(String id, String in, String... kv) throws Exception {
        return new String(runB(id, in.getBytes(StandardCharsets.UTF_8), kv), StandardCharsets.UTF_8);
    }

    static String failure(String id, String in, String... kv) {
        try {
            run(id, in, kv);
            return null;
        } catch (Engine.Fail f) {
            return f.getMessage();
        } catch (Exception e) {
            return "other " + e;
        }
    }

    public static void main(String[] a) throws Exception {
        eq("b64 auto", "Zg==", run("enc", "f", "fmt", "Base64"));
        eq("b64 never", "Zg", run("enc", "f", "fmt", "Base64", "pad", "Never"));
        eq("b64 always", "Zg==", run("enc", "f", "fmt", "Base64", "pad", "Always"));
        eq("b64url auto", "Zg", run("enc", "f", "fmt", "Base64 URL"));
        eq("b64url always", "Zg==", run("enc", "f", "fmt", "Base64 URL", "pad", "Always"));
        eq("b64url never", "Zg", run("enc", "f", "fmt", "Base64 URL", "pad", "Never"));
        eq("b32 auto", "MY======", run("enc", "f", "fmt", "Base32"));
        eq("b32 never", "MY", run("enc", "f", "fmt", "Base32", "pad", "Never"));
        eq("b32 always full", "MZXW6===", run("enc", "foo", "fmt", "Base32", "pad", "Always"));
        eq("b64 never full block", "Zm9v", run("enc", "foo", "fmt", "Base64", "pad", "Never"));
        eq("b64 never decode", "f", run("enc", "Zg", "fmt", "Base64", "dir", "Decode"));
        eq("b32 never decode", "f", run("enc", "MY", "fmt", "Base32", "dir", "Decode"));
        eq("hex ignores pad", "66", run("enc", "f", "fmt", "Hex", "pad", "Never"));
        eq("b64 never with wrap", "Zm9vYmFy\nYg", run("enc", "foobarb", "fmt", "Base64", "pad", "Never", "wrap", "8"));

        eq("snake sep dot", "hello.big.world", run("case", "Hello Big World", "style", "snake_case", "sep", "Dot"));
        eq("kebab sep underscore", "hello_big_world", run("case", "Hello Big World", "style", "kebab-case", "sep", "Underscore"));
        eq("const sep dot", "HELLO.BIG.WORLD", run("case", "Hello Big World", "style", "CONSTANT_CASE", "sep", "Dot"));
        eq("lower sep dash", "hello-big-world", run("case", "Hello Big World", "style", "lower case", "sep", "Dash"));
        eq("upper sep none", "HELLOBIGWORLD", run("case", "Hello Big World", "style", "UPPER CASE", "sep", "None"));
        eq("snake sep space", "hello big world", run("case", "Hello Big World", "style", "snake_case", "sep", "Space"));
        eq("camel ignores sep", "helloBigWorld", run("case", "Hello Big World", "style", "camelCase", "sep", "Dot"));
        eq("snake default", "hello_big_world", run("case", "Hello Big World", "style", "snake_case"));
        eq("snake sep default word", "hello_big_world", run("case", "Hello Big World", "style", "snake_case", "sep", "Default"));
        eq("all styles ignores sep", run("case", "Hello Big World"), run("case", "Hello Big World", "sep", "Dot"));

        eq("time zone paris", true, run("time", "1700000000", "zone", "Europe/Paris").contains("Zone      2023-11-14 23:13:20 +0100"));
        eq("time zone label", true, run("time", "1700000000", "zone", "Europe/Paris").contains("Europe/Paris"));
        eq("time zone tokyo summer", true, run("time", "1700000000", "zone", "Asia/Tokyo").contains("2023-11-15 07:13:20 +0900"));
        eq("time zone offset", true, run("time", "1700000000", "zone", "+05:30").contains("2023-11-15 03:43:20 +0530"));
        eq("time zone gmt offset", true, run("time", "1700000000", "zone", "GMT-3").contains("2023-11-14 19:13:20 -0300"));
        eq("time zone unknown", "Unknown time zone", failure("time", "1700000000", "zone", "Mars/Base"));
        eq("time zone input read in zone", true, run("time", "2023-11-14 23:13:20", "zone", "Europe/Paris").contains("Unix s    1700000000"));
        eq("time zone input utc default", true, run("time", "2023-11-14 22:13:20").contains("Unix s    1700000000"));
        eq("time zone iso z unaffected", true, run("time", "2023-11-14T22:13:20Z", "zone", "Europe/Paris").contains("Unix s    1700000000"));
        eq("time zone blank is local", true, run("time", "1700000000", "zone", "").contains("Local     "));

        eq("count chars", "5", run("count", "a b c", "what", "Chars"));
        eq("count chars ignore ws", "3", run("count", "a b c", "what", "Chars", "nows", "On"));
        eq("count chars ignore ws tabs", "2", run("count", "a\t\n b", "what", "Chars", "nows", "On"));
        eq("count chars ignore ws nbsp", "2", run("count", "a\u00a0b", "what", "Chars", "nows", "On"));
        eq("count chars ws emoji", "2", run("count", "\uD83D\uDE00 \uD83D\uDE00", "what", "Chars", "nows", "On"));
        eq("count words unaffected", "3", run("count", "a b c", "what", "Words", "nows", "On"));
        eq("count bytes unaffected", "5", run("count", "a b c", "what", "Bytes", "nows", "On"));

        byte[] data = "secret data".getBytes(StandardCharsets.UTF_8);
        for (String bits : new String[]{"128", "192", "256"}) {
            byte[] enc = runB("aes", data, "dir", "Encrypt", "pw", "pw", "bits", bits);
            eq("aes " + bits + " length", 28 + data.length + 16, enc.length);
            eq("aes " + bits + " roundtrip", "secret data", new String(runB("aes", enc, "dir", "Decrypt", "pw", "pw", "bits", bits), StandardCharsets.UTF_8));
            for (String other : new String[]{"128", "192", "256"}) {
                if (other.equals(bits)) continue;
                try {
                    runB("aes", enc, "dir", "Decrypt", "pw", "pw", "bits", other);
                    eq("aes " + bits + " as " + other, "fail", "no error");
                } catch (Engine.Fail f) {
                    eq("aes " + bits + " as " + other, "Wrong password or damaged data", f.getMessage());
                }
            }
        }
        byte[] def = runB("aes", data, "dir", "Encrypt", "pw", "pw");
        eq("aes default is 256", "secret data", new String(runB("aes", def, "dir", "Decrypt", "pw", "pw", "bits", "256"), StandardCharsets.UTF_8));

        Engine.Def aes = Engine.get("aes"), cs = Engine.get("case"), enc = Engine.get("enc"), cnt = Engine.get("count");
        eq("summary aes quiet default", "Encrypt \u00b7 Asks for password", Engine.summary(aes, m()));
        eq("summary aes bits", "Encrypt \u00b7 128 \u00b7 Asks for password", Engine.summary(aes, m("bits", "128")));
        eq("summary enc pad hidden", "Encode \u00b7 Hex", Engine.summary(enc, m("fmt", "Hex", "pad", "Never")));
        eq("summary enc pad shown", "Encode \u00b7 Base32 \u00b7 Never", Engine.summary(enc, m("fmt", "Base32", "pad", "Never")));
        eq("summary enc pad url", "Encode \u00b7 Base64 URL \u00b7 Always", Engine.summary(enc, m("fmt", "Base64 URL", "pad", "Always")));
        eq("summary case sep hidden", "camelCase", Engine.summary(cs, m("style", "camelCase", "sep", "Dot")));
        eq("summary case sep shown", "snake_case \u00b7 Dot", Engine.summary(cs, m("style", "snake_case", "sep", "Dot")));
        eq("summary count ws hidden", "Words", Engine.summary(cnt, m("what", "Words", "nows", "On")));
        eq("summary count ws shown", "Chars \u00b7 On", Engine.summary(cnt, m("what", "Chars", "nows", "On")));

        Engine.Param pad = null;
        for (Engine.Param p : enc.ps) if (p.key.equals("pad")) pad = p;
        eq("visible pad b64", true, Engine.visible(pad, enc, m("fmt", "Base64")));
        eq("visible pad b64url", true, Engine.visible(pad, enc, m("fmt", "Base64 URL")));
        eq("visible pad b32", true, Engine.visible(pad, enc, m("fmt", "Base32")));
        eq("visible pad b58", false, Engine.visible(pad, enc, m("fmt", "Base58")));
        eq("visible pad default fmt", true, Engine.visible(pad, enc, m()));

        eq("credits count", 2, Info.CREDITS.length);
        for (String[] c : Info.CREDITS) {
            eq("credit name " + c[0], true, c[0].length() > 0);
            eq("credit licence " + c[0], true, c[1].length() > 0);
            eq("credit repo " + c[0], true, c[2].startsWith("https://github.com/") && c[2].indexOf(' ') < 0);
        }
        eq("credit bouncy castle", "MIT License|https://github.com/bcgit/bc-java", Info.CREDITS[0][1] + "|" + Info.CREDITS[0][2]);
        eq("credit zxing", "Apache License 2.0|https://github.com/zxing/zxing", Info.CREDITS[1][1] + "|" + Info.CREDITS[1][2]);
        eq("credit bc vendored", true, new java.io.File("lib/bc").isDirectory() && Info.CREDITS[0][0].equals("Bouncy Castle"));
        eq("credit zxing vendored", true, new java.io.File("lib/zxing").isDirectory() && Info.CREDITS[1][0].equals("ZXing"));
        for (Engine.Def d : Engine.DEFS) {
            String all = (Info.what(d.id) + " " + Info.how(d.id)).toLowerCase();
            eq("info no licence " + d.id, true, !all.contains("licence") && !all.contains("license"));
        }
        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

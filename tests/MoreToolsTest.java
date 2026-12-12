package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class MoreToolsTest {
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

    static String run(String id, String in, String... kv) throws Exception {
        return new String(Engine.run(id, m(kv), in.getBytes(StandardCharsets.UTF_8), null), StandardCharsets.UTF_8);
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

    static void has(String name, String msg, String part) {
        eq(name, true, msg != null && msg.contains(part));
    }

    public static void main(String[] a) throws Exception {
        boolean multi = false;
        for (Engine.Param p : Engine.get("jsoncmp").ps) if (p.key.equals("other") && p.lines > 1) multi = true;
        eq("multiline param", true, multi);

        eq("cmp identical", "Identical", run("jsoncmp", "{\"a\":1,\"b\":[1,2]}", "other", "{ \"b\" : [1, 2.0], \"a\": 1.0 }"));
        eq("cmp objects", "$.a: 1 -> 2\n$.b.c: only in first\n$.b.d: only in second",
            run("jsoncmp", "{\"a\":1,\"b\":{\"c\":2}}", "other", "{\"a\":2,\"b\":{\"d\":3}}"));
        eq("cmp arrays", "$[1]: 2 -> 5\n$[2]: only in first", run("jsoncmp", "[1,2,3]", "other", "[1,5]"));
        eq("cmp types", "$.a: \"1\" -> 1", run("jsoncmp", "{\"a\":\"1\"}", "other", "{\"a\":1}"));
        eq("cmp null", "$.a: null -> false", run("jsoncmp", "{\"a\":null}", "other", "{\"a\":false}"));
        eq("cmp scalar", "$: 1 -> 2", run("jsoncmp", "1", "other", "2"));
        eq("cmp empty other", "Enter the second JSON", failure("jsoncmp", "{}", "other", ""));
        has("cmp bad other", failure("jsoncmp", "{}", "other", "{"), "Second JSON");
        has("cmp bad first", failure("jsoncmp", "{", "other", "{}"), "Not valid JSON");
        has("cmp lenient rejected", failure("jsoncmp", "{'a':1}", "other", "{}"), "Not valid JSON");

        String keys = run("gen", "", "kind", "EC key pair");
        String[] parts = keys.split("\n\n");
        eq("keys parts", 2, parts.length);
        String priv = parts[0], pub = parts[1];
        eq("priv header", true, priv.startsWith("-----BEGIN PRIVATE KEY-----\n") && priv.endsWith("\n-----END PRIVATE KEY-----"));
        eq("pub header", true, pub.startsWith("-----BEGIN PUBLIC KEY-----\n") && pub.endsWith("\n-----END PUBLIC KEY-----"));
        eq("keys differ each time", true, !keys.equals(run("gen", "", "kind", "EC key pair")));

        for (String h : new String[]{"SHA-256", "SHA-384", "SHA-512"}) {
            String sig = run("ecdsa", "hello", "action", "Sign", "hash", h, "priv", priv);
            eq("verify ok " + h, "Valid signature", run("ecdsa", "hello", "action", "Verify", "hash", h, "pub", pub, "sig", sig));
            eq("verify tampered " + h, "Signature does not match", run("ecdsa", "hellp", "action", "Verify", "hash", h, "pub", pub, "sig", sig));
        }
        String sig = run("ecdsa", "hello", "action", "Sign", "priv", priv);
        eq("sign is random per call", true, !sig.equals(run("ecdsa", "hello", "action", "Sign", "priv", priv)));
        eq("verify wrong hash", "Signature does not match", run("ecdsa", "hello", "action", "Verify", "hash", "SHA-512", "pub", pub, "sig", sig));
        String other = run("gen", "", "kind", "EC key pair").split("\n\n")[1];
        eq("verify wrong key", "Signature does not match", run("ecdsa", "hello", "action", "Verify", "pub", other, "sig", sig));
        eq("verify garbage sig", "Signature does not match", run("ecdsa", "hello", "action", "Verify", "pub", pub, "sig", "AAAA"));
        has("verify bad sig b64", failure("ecdsa", "hello", "action", "Verify", "pub", pub, "sig", "!!"), "signature");
        has("sign no key", failure("ecdsa", "hello", "action", "Sign", "priv", ""), "private key");
        has("sign bad pem", failure("ecdsa", "hello", "action", "Sign", "priv", "nope"), "PRIVATE KEY");
        has("sign public as private", failure("ecdsa", "hello", "action", "Sign", "priv", pub), "PRIVATE KEY");
        has("verify no sig", failure("ecdsa", "hello", "action", "Verify", "pub", pub, "sig", ""), "signature");
        for (String c : new String[]{"P-384", "P-521"}) {
            String kp[] = run("gen", "", "kind", "EC key pair", "curve", c).split("\n\n");
            String s2 = run("ecdsa", "x", "action", "Sign", "hash", "SHA-512", "priv", kp[0]);
            eq("curve " + c, "Valid signature", run("ecdsa", "x", "action", "Verify", "hash", "SHA-512", "pub", kp[1], "sig", s2));
        }
        eq("ecdsa not a flow step", false, Engine.stepAllowed("ecdsa"));
        eq("gen not a flow step", false, Engine.stepAllowed("gen"));
        eq("hash is a flow step", true, Engine.stepAllowed("hash"));

        eq("b64 wrap", "YWJj\nZGVm\nZ2g=", run("enc", "abcdefgh", "dir", "Encode", "fmt", "Base64", "wrap", "4"));
        eq("b64 wrap 76", 2, run("enc", "x".repeat(100), "dir", "Encode", "fmt", "Base64", "wrap", "76").split("\n").length);
        eq("b64 wrap roundtrip", "abcdefgh", run("enc", "YWJj\nZGVm\nZ2g=", "dir", "Decode", "fmt", "Base64"));
        eq("b64 no wrap", "YWJjZGVmZ2g=", run("enc", "abcdefgh", "dir", "Encode", "fmt", "Base64"));
        eq("b64 url ignores wrap", "YWJjZGVmZ2g", run("enc", "abcdefgh", "dir", "Encode", "fmt", "Base64 URL", "wrap", "4"));

        eq("unique match case", "a\nA\nb", run("lines", "a\nA\nb\nb", "op", "Unique"));
        eq("unique ignore case", "a\nb", run("lines", "a\nA\nb\nB", "op", "Unique", "case", "Ignore case"));
        eq("sort keeps lowercase after uppercase", "A\na\nb", run("lines", "b\nA\na", "op", "Sort A-Z"));

        for (Engine.Def d : Engine.DEFS) {
            eq("info " + d.id, true, Info.what(d.id).length() > 20 && Info.how(d.id).length() > 20);
        }
        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class ToolsTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static void yes(String name, boolean v) { eq(name, true, v); }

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

    static boolean only(String s, String allowed) {
        for (int i = 0; i < s.length(); i++) if (allowed.indexOf(s.charAt(i)) < 0) return false;
        return true;
    }

    static boolean any(String s, String set) {
        for (int i = 0; i < s.length(); i++) if (set.indexOf(s.charAt(i)) >= 0) return true;
        return false;
    }

    public static void main(String[] a) throws Exception {
        for (Engine.Def d : Engine.DEFS) {
            yes("info what " + d.id, Info.what(d.id).length() > 20);
            yes("info how " + d.id, Info.how(d.id).length() > 20);
        }

        eq("pw none on", "Turn on at least one character type", failure("gen", "", "kind", "Password", "upper", "Off", "lower", "Off", "digits", "Off", "symbols", "Off"));
        String dg = run("gen", "", "kind", "Password", "length", "40", "upper", "Off", "lower", "Off", "symbols", "Off");
        eq("pw digits len", 40, dg.length());
        yes("pw digits only", only(dg, "23456789"));
        String dg2 = run("gen", "", "kind", "Password", "length", "128", "upper", "Off", "lower", "Off", "symbols", "Off", "clear", "Off");
        yes("pw look-alikes allowed", only(dg2, "0123456789"));
        yes("pw look-alikes present", any(dg2, "01"));
        String lo = run("gen", "", "kind", "Password", "length", "60", "upper", "Off", "digits", "Off", "symbols", "Off");
        yes("pw lower only", only(lo, "abcdefghijkmnopqrstuvwxyz"));
        for (int i = 0; i < 300; i++) {
            String p = run("gen", "", "kind", "Password", "length", "4");
            yes("pw each class " + i, any(p, "ABCDEFGHJKLMNPQRSTUVWXYZ") && any(p, "abcdefghijkmnopqrstuvwxyz") && any(p, "23456789") && any(p, "!@#$%^&*-_=+?"));
        }
        eq("pw default len", 20, run("gen", "", "kind", "Password").length());

        eq("token hex len", 32, run("gen", "", "kind", "Token", "bytes", "16", "tfmt", "Hex").length());
        yes("token hex chars", only(run("gen", "", "kind", "Token", "bytes", "16", "tfmt", "Hex"), "0123456789abcdef"));
        String t64 = run("gen", "", "kind", "Token", "bytes", "16", "tfmt", "Base64 URL");
        eq("token b64 len", 22, t64.length());
        yes("token b64 chars", only(t64, "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"));
        eq("token clamp", 8, run("gen", "", "kind", "Token", "bytes", "1", "tfmt", "Hex").length());
        yes("token differs", !run("gen", "", "kind", "Token", "bytes", "32", "tfmt", "Hex").equals(run("gen", "", "kind", "Token", "bytes", "32", "tfmt", "Hex")));

        String two = run("json", "{\"a\":[1,{\"b\":2}]}", "mode", "Format");
        eq("json default is two spaces", two, run("json", "{\"a\":[1,{\"b\":2}]}", "mode", "Format", "indent", "2 spaces"));
        eq("json four spaces", two.replaceAll("(?m)^( +)", "$1$1"), run("json", "{\"a\":[1,{\"b\":2}]}", "mode", "Format", "indent", "4 spaces"));
        eq("json tab", two.replaceAll("(?m)^((?:  )+)", "$1").replace("  ", "\t"), run("json", "{\"a\":[1,{\"b\":2}]}", "mode", "Format", "indent", "Tab"));
        eq("json minify ignores indent", "{\"a\":[1,{\"b\":2}]}", run("json", "{ \"a\" : [1, {\"b\" : 2}] }", "mode", "Minify", "indent", "Tab"));

        eq("hash default hex", "900150983cd24fb0d6963f7d28e17f72", run("hash", "abc", "algo", "MD5"));
        eq("hash hex upper", "900150983CD24FB0D6963F7D28E17F72", run("hash", "abc", "algo", "MD5", "out", "HEX"));
        eq("hash base64", "kAFQmDzST7DWlj99KOF/cg==", run("hash", "abc", "algo", "MD5", "out", "Base64"));
        eq("hash crc32 upper", "352441C2", run("hash", "abc", "algo", "CRC-32", "out", "HEX"));

        eq("summary hides unused", "UUID v4 \u00b7 How many 1", Engine.summary(Engine.get("gen"), m("kind", "UUID v4")));

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

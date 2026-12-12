package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class PipeTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static byte[] b(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    static String s(byte[] x) { return new String(x, StandardCharsets.UTF_8); }

    static Map<String, String> p(String id, String... kv) {
        Map<String, String> m = Engine.defaults(Engine.get(id), false);
        for (int i = 0; i + 1 < kv.length; i += 2) m.put(kv[i], kv[i + 1]);
        return m;
    }

    public static void main(String[] args) throws Exception {
        Engine.Def aes = Engine.get("aes"), zip = Engine.get("zip"), enc = Engine.get("enc");
        Map<String, String> ae = p("aes", "pw", "k"), ad = p("aes", "dir", "Decrypt", "pw", "k");
        Map<String, String> ze = p("zip"), zd = p("zip", "dir", "Unzip");

        eq("aes enc yields binary", true, Pipe.yieldsBinary(aes, ae));
        eq("aes dec yields text", false, Pipe.yieldsBinary(aes, ad));
        eq("aes dec wants binary", true, Pipe.wantsBinary(aes, ad));
        eq("aes enc wants text", false, Pipe.wantsBinary(aes, ae));
        eq("zip compress yields binary", true, Pipe.yieldsBinary(zip, ze));
        eq("zip decompress wants binary", true, Pipe.wantsBinary(zip, zd));
        eq("enc never binary out", false, Pipe.yieldsBinary(enc, p("enc")));
        eq("enc never binary in", false, Pipe.wantsBinary(enc, p("enc", "dir", "Decode")));

        byte[] raw = b("hello \u00e9 world");
        eq("text passthrough", raw, Pipe.input(enc, p("enc"), raw, false));
        eq("file passthrough", raw, Pipe.input(aes, ad, raw, true));

        Res shown = Pipe.output(aes, ae, Engine.run("aes", ae, raw, null), false);
        eq("text->aes shows base64", true, shown.b64);
        eq("text->aes copyable", true, shown.text);
        byte[] back = Engine.run("aes", ad, Pipe.input(aes, ad, b(shown.full()), false), null);
        eq("aes text round trip", s(raw), s(back));

        Res fileOut = Pipe.output(aes, ae, Engine.run("aes", ae, raw, null), true);
        eq("file->aes stays binary", false, fileOut.b64);
        eq("file->aes not copyable", false, fileOut.text);

        Res zs = Pipe.output(zip, ze, Engine.run("zip", ze, raw, null), false);
        eq("text->gzip shows base64", true, zs.b64);
        eq("gzip text round trip", s(raw), s(Engine.run("zip", zd, Pipe.input(zip, zd, b(zs.full()), false), null)));

        eq("wrapped base64 accepted", s(raw), s(Engine.run("zip", zd, Pipe.input(zip, zd, b("\n " + zs.full().replace("A", "A\n") + " \n"), false), null)));

        try {
            Pipe.input(aes, ad, b("not base64 !!!"), false);
            bad++;
            System.out.println("FAIL invalid base64 did not throw");
        } catch (Engine.Fail f) {
            eq("invalid base64 message", "The input is not valid Base64", f.getMessage());
        }

        eq("plain result text", false, Pipe.output(enc, p("enc"), b("abc"), false).b64);
        eq("decrypt result text", "hello", Pipe.output(aes, ad, b("hello"), false).preview);

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

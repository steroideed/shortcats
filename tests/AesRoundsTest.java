package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;

public class AesRoundsTest {
    static int ok, bad;

    static void yes(String name, boolean v) {
        if (v) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name);
        }
    }

    static Map<String, String> m(String... kv) {
        Map<String, String> r = new HashMap<String, String>();
        for (int i = 0; i < kv.length; i += 2) r.put(kv[i], kv[i + 1]);
        return r;
    }

    static String err(Map<String, String> p, byte[] in) {
        try {
            Engine.run("aes", p, in, null);
            return null;
        } catch (Exception e) {
            return String.valueOf(e.getMessage());
        }
    }

    static byte[] b(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    static String s(byte[] x) { return new String(x, StandardCharsets.UTF_8); }

    public static void main(String[] a) throws Exception {
        byte[] enc = Engine.run("aes", m("dir", "Encrypt", "pw", "pw1", "iter", "1000"), b("hello"), null);
        yes("round trip with the same rounds", "hello".equals(s(Engine.run("aes", m("dir", "Decrypt", "pw", "pw1", "iter", "1000"), enc, null))));
        String wrong = err(m("dir", "Decrypt", "pw", "pw1", "iter", "2000"), enc);
        yes("other rounds do not open it", wrong != null && wrong.contains("Wrong password"));
        yes("the message mentions rounds", wrong != null && wrong.contains("rounds"));
        yes("default does not open a 1000-round file", err(m("dir", "Decrypt", "pw", "pw1"), enc) != null);

        byte[] old = Engine.run("aes", m("dir", "Encrypt", "pw", "pw1"), b("legacy"), null);
        yes("empty rounds = default", "legacy".equals(s(Engine.run("aes", m("dir", "Decrypt", "pw", "pw1", "iter", ""), old, null))));
        yes("blank rounds = default", "legacy".equals(s(Engine.run("aes", m("dir", "Decrypt", "pw", "pw1", "iter", "  "), old, null))));
        yes("explicit 100000 = default", "legacy".equals(s(Engine.run("aes", m("dir", "Decrypt", "pw", "pw1", "iter", "100000"), old, null))));
        yes("a 1000-round file is not the default one", err(m("dir", "Decrypt", "pw", "pw1", "iter", "1000"), old) != null);

        byte[] k128 = Engine.run("aes", m("dir", "Encrypt", "pw", "pw1", "bits", "128", "iter", "500"), b("both"), null);
        yes("128-bit key with 500 rounds", "both".equals(s(Engine.run("aes", m("dir", "Decrypt", "pw", "pw1", "bits", "128", "iter", "500"), k128, null))));

        for (String v : new String[]{"0", "-5", "abc", "10000001", "1.5", "99999999999"}) {
            String e = err(m("dir", "Encrypt", "pw", "pw1", "iter", v), b("x"));
            yes("rejects rounds '" + v + "'", e != null && e.contains("Rounds must be 1 to 10,000,000"));
            String e2 = err(m("dir", "Decrypt", "pw", "pw1", "iter", v), enc);
            yes("decrypt rejects rounds '" + v + "'", e2 != null && e2.contains("Rounds must be 1 to 10,000,000"));
        }
        yes("accepts the minimum, 1", err(m("dir", "Encrypt", "pw", "pw1", "iter", "1"), b("x")) == null);

        yes("rounds(' 250 ') trims", Engine.rounds(" 250 ") == 250);
        yes("rounds(max) = 10000000", Engine.rounds("10000000") == 10000000);
        yes("rounds(null) = default", Engine.rounds(null) == 100000);

        Engine.Def d = Engine.get("aes");
        boolean has = false;
        for (Engine.Param p : d.ps) if (p.key.equals("iter")) has = true;
        yes("the tool has a rounds setting", has);
        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

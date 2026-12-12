package app.shortcats;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public class VaultTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static void yes(String name, boolean v) { eq(name, true, v); }

    static SecretKey newKey() throws Exception {
        KeyGenerator g = KeyGenerator.getInstance("AES");
        g.init(256);
        return g.generateKey();
    }

    static Vault.Keys keys(final SecretKey k) {
        return new Vault.Keys() {
            public SecretKey key() { return k; }
        };
    }

    static File dir() throws Exception { return Files.createTempDirectory("vault").toFile(); }

    static String corrupt(Vault.Reader r) {
        try {
            r.get();
            return null;
        } catch (Vault.Corrupt c) {
            return "corrupt";
        } catch (Exception e) {
            return "other " + e;
        }
    }

    static void flip(File f) throws Exception {
        byte[] b = Files.readAllBytes(f.toPath());
        b[b.length - 3] ^= 0x55;
        Files.write(f.toPath(), b);
    }

    public static void main(String[] args) throws Exception {
        final SecretKey key = newKey();
        File d = dir();
        Vault v = new Vault(d, "qrs", keys(key));

        eq("nothing yet", null, v.read().text);
        String one = "[{\"id\":\"a1\",\"payload\":\"WIFI:T:WPA;S:Home;P:s3cret pass;;\",\"name\":\"Wi\u2011Fi \u2615 \u0414\u043e\u043c\"}]";
        v.write(one);
        eq("round trip", one, v.read().text);
        yes("not recovered", !v.read().recovered);

        byte[] raw = Files.readAllBytes(new File(d, "qrs.vault").toPath());
        yes("the file does not contain the password", !new String(raw, StandardCharsets.ISO_8859_1).contains("s3cret"));
        yes("the file does not contain the json", !new String(raw, StandardCharsets.ISO_8859_1).contains("payload"));
        yes("a fresh nonce on every write", !Arrays.equals(Arrays.copyOfRange(raw, 4, 16), nonceAfterRewrite(v, d, one)));

        String two = one.replace("a1", "b2");
        v.write(two);
        eq("second write", two, v.read().text);
        yes("backup exists", new File(d, "qrs.vault.bak").exists());
        yes("no temp left behind", !new File(d, "qrs.vault.tmp").exists());

        flip(new File(d, "qrs.vault"));
        Vault.Loaded l = v.read();
        eq("falls back to the backup", one.replace("a1", "a1"), l.text);
        yes("says it recovered", l.recovered);
        yes("the damaged file is kept for inspection", new File(d, "qrs.vault.corrupt").exists());

        v.write(two);
        eq("after recovery", two, v.read().text);

        flip(new File(d, "qrs.vault"));
        flip(new File(d, "qrs.vault.bak"));
        eq("both damaged is an error", "corrupt", corrupt(new Vault.Reader() {
            public String get() throws Exception { return new Vault(new File(d0(d)), "qrs", keys(key)).read().text; }
        }));
        yes("damaged files are not deleted", new File(d, "qrs.vault").length() > 0 && new File(d, "qrs.vault.bak").length() > 0);

        File d2 = dir();
        Vault w = new Vault(d2, "qrs", keys(key));
        w.write(one);
        w.write(two);
        Files.delete(new File(d2, "qrs.vault").toPath());
        Files.write(new File(d2, "qrs.vault.tmp").toPath(), new byte[]{1, 2, 3});
        eq("main missing, backup used", one, w.read().text);
        w.write(two);
        eq("then a normal save works", two, w.read().text);
        yes("temp cleaned", !new File(d2, "qrs.vault.tmp").exists());

        File d3 = dir();
        new Vault(d3, "qrs", keys(key)).write(one);
        final File d3f = d3;
        eq("wrong key", "corrupt", corrupt(new Vault.Reader() {
            public String get() throws Exception { return new Vault(d3f, "qrs", keys(newKey())).read().text; }
        }));

        File d4 = dir();
        new Vault(d4, "qrs", keys(key)).write(one);
        Files.copy(new File(d4, "qrs.vault").toPath(), new File(d4, "other.vault").toPath());
        final File d4f = d4;
        eq("bound to its name", "corrupt", corrupt(new Vault.Reader() {
            public String get() throws Exception { return new Vault(d4f, "other", keys(key)).read().text; }
        }));

        StringBuilder big = new StringBuilder("[");
        for (int i = 0; i < 200; i++) big.append(i > 0 ? "," : "").append("{\"id\":\"").append(i).append("\",\"payload\":\"").append(new String(new char[2500]).replace('\0', 'x')).append("\"}");
        big.append("]");
        File d5 = dir();
        Vault bv = new Vault(d5, "qrs", keys(key));
        bv.write(big.toString());
        eq("large", big.toString(), bv.read().text);

        bv.write("");
        eq("empty", "", bv.read().text);

        File d6 = dir();
        Vault tv = new Vault(d6, "qrs", keys(key));
        tv.write(one);
        byte[] cut = Files.readAllBytes(new File(d6, "qrs.vault").toPath());
        Files.write(new File(d6, "qrs.vault").toPath(), Arrays.copyOf(cut, 10));
        final File d6f = d6;
        eq("truncated and no backup", "corrupt", corrupt(new Vault.Reader() {
            public String get() throws Exception { return new Vault(d6f, "qrs", keys(key)).read().text; }
        }));

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }

    static String d0(File d) { return d.getPath(); }

    static byte[] nonceAfterRewrite(Vault v, File d, String text) throws Exception {
        v.write(text);
        byte[] raw = Files.readAllBytes(new File(d, "qrs.vault").toPath());
        return Arrays.copyOfRange(raw, 4, 16);
    }
}

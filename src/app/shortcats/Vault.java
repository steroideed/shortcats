package app.shortcats;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class Vault {
    interface Keys { SecretKey key() throws Exception; }
    interface Reader { String get() throws Exception; }
    static final class Corrupt extends Exception {
        Corrupt(String m, Throwable c) { super(m, c); }
    }

    static final class Loaded {
        final String text;
        final boolean recovered;
        Loaded(String text, boolean recovered) {
            this.text = text;
            this.recovered = recovered;
        }
    }

    // File layout: "SCV1", 12-byte nonce, ciphertext with tag.
    private static final byte[] MAGIC = {'S', 'C', 'V', '1'};
    private static final SecureRandom RND = new SecureRandom();
    private final File main, bak, tmp, bad;
    private final String name;
    private final Keys keys;

    Vault(File dir, String name, Keys keys) {
        this.name = name;
        this.keys = keys;
        main = new File(dir, name + ".vault");
        bak = new File(dir, name + ".vault.bak");
        tmp = new File(dir, name + ".vault.tmp");
        bad = new File(dir, name + ".vault.corrupt");
    }
    private static byte[] readAll(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try {
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) o.write(buf, 0, n);
            return o.toByteArray();
        } finally {
            in.close();
        }
    }
    private static void move(File from, File to) throws IOException {
        if (!from.renameTo(to)) {
            if (to.exists() && !to.delete()) throw new IOException("cannot replace " + to.getName());
            if (!from.renameTo(to)) throw new IOException("cannot rename " + from.getName());
        }
    }
    private byte[] seal(String text) throws Exception {
        byte[] nonce = new byte[12];
        RND.nextBytes(nonce);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, keys.key(), new GCMParameterSpec(128, nonce));
        c.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        byte[] ct = c.doFinal(text.getBytes(StandardCharsets.UTF_8));
        return ByteBuffer.allocate(4 + 12 + ct.length).put(MAGIC).put(nonce).put(ct).array();
    }
    private String open(File f) throws Exception {
        byte[] b = readAll(f);
        if (b.length < 4 + 12 + 16) throw new Corrupt("too short", null);
        for (int i = 0; i < 4; i++) if (b[i] != MAGIC[i]) throw new Corrupt("bad header", null);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, keys.key(), new GCMParameterSpec(128, java.util.Arrays.copyOfRange(b, 4, 16)));
        c.updateAAD(name.getBytes(StandardCharsets.UTF_8));
        return new String(c.doFinal(b, 16, b.length - 16), StandardCharsets.UTF_8);
    }
    synchronized Loaded read() throws Exception {
        if (!main.exists() && !bak.exists()) return new Loaded(null, false);
        Exception first = null;
        if (main.exists()) {
            try {
                return new Loaded(open(main), false);
            } catch (Exception e) {
                first = e;
            }
        }
        if (bak.exists()) {
            try {
                String t = open(bak);
                if (main.exists()) move(main, bad);
                return new Loaded(t, true);
            } catch (Exception e) {
                if (first == null) first = e;
            }
        }
        throw new Corrupt("the saved data cannot be read", first);
    }
    synchronized void write(String text) throws Exception {
        byte[] data = seal(text);
        FileOutputStream o = new FileOutputStream(tmp);
        try {
            o.write(data);
            o.getFD().sync();
        } finally {
            o.close();
        }
        if (main.exists()) move(main, bak);
        move(tmp, main);
    }
}

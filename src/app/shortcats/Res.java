package app.shortcats;

import java.nio.charset.StandardCharsets;

final class Res {
    static final int CUT = 16000;

    final byte[] data;
    final String preview;
    final boolean text, err, truncated, b64;
    boolean image;

    Res(byte[] data, String preview, boolean text, boolean err, boolean truncated, boolean b64) {
        this.data = data;
        this.preview = preview;
        this.text = text;
        this.err = err;
        this.truncated = truncated;
        this.b64 = b64;
    }

    static Res error(String msg) {
        return new Res(null, msg, false, true, false, false);
    }

    static Res of(byte[] data) {
        if (data.length == 0) return new Res(data, "", true, false, false, false);
        if (Codec.isUtf8(data)) {
            boolean cut = data.length > CUT;
            String s = new String(data, 0, Math.min(data.length, CUT), StandardCharsets.UTF_8);
            if (cut) s = s.substring(0, Math.min(s.length(), 4000));
            return new Res(data, s, true, false, cut, false);
        }
        if (isPng(data)) {
            Res r = new Res(data, "PNG image \u00b7 " + Codec.size(data.length), false, false, false, false);
            r.image = true;
            return r;
        }
        StringBuilder r = new StringBuilder("Binary data \u00b7 ").append(Codec.size(data.length)).append("\n\n");
        int n = Math.min(data.length, 64);
        for (int i = 0; i < n; i++) {
            r.append(Codec.HX[(data[i] >> 4) & 15]).append(Codec.HX[data[i] & 15]);
            r.append(i % 16 == 15 ? '\n' : ' ');
        }
        if (data.length > n) r.append("\u2026");
        return new Res(data, r.toString().trim(), false, false, false, false);
    }

    static boolean isPng(byte[] d) {
        byte[] sig = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10};
        if (d.length < 33) return false;
        for (int i = 0; i < sig.length; i++) if (d[i] != sig[i]) return false;
        return true;
    }

    static Res base64(byte[] data) {
        boolean cut = data.length > 3000;
        byte[] head = cut ? java.util.Arrays.copyOf(data, 3000) : data;
        return new Res(data, Codec.b64e(head, false, true), true, false, cut, true);
    }

    boolean empty() { return !err && data != null && data.length == 0; }

    String full() {
        if (!text || err) return null;
        return b64 ? Codec.b64e(data, false, true) : new String(data, StandardCharsets.UTF_8);
    }
}

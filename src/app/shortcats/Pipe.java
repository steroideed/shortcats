package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.Map;

final class Pipe {
    static boolean wantsBinary(Engine.Def d, Map<String, String> p) {
        String dir = Engine.val(d, p, "dir");
        return d.id.equals("aes") && dir.equals("Decrypt") || d.id.equals("zip") && dir.equals("Unzip");
    }

    static boolean yieldsBinary(Engine.Def d, Map<String, String> p) {
        String dir = Engine.val(d, p, "dir");
        return d.id.equals("aes") && dir.equals("Encrypt") || d.id.equals("zip") && dir.equals("Zip");
    }

    static byte[] input(Engine.Def d, Map<String, String> p, byte[] raw, boolean fromFile) throws Engine.Fail {
        if (fromFile || !wantsBinary(d, p)) return raw;
        try {
            return Codec.b64d(new String(raw, StandardCharsets.UTF_8).trim());
        } catch (IllegalArgumentException e) {
            throw new Engine.Fail("The input is not valid Base64");
        }
    }

    static Res output(Engine.Def d, Map<String, String> p, byte[] data, boolean fromFile) {
        return !fromFile && yieldsBinary(d, p) ? Res.base64(data) : Res.of(data);
    }
}

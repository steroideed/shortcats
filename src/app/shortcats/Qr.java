package app.shortcats;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.WriterException;
import com.google.zxing.Binarizer;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.google.zxing.qrcode.encoder.Encoder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

final class Qr {
    static final class Pix {
        final int w, h;
        final int[] px;

        Pix(int w, int h, int[] px) {
            this.w = w;
            this.h = h;
            this.px = px;
        }
    }

    interface Img {
        byte[] png(Pix p) throws IOException;

        Pix read(byte[] data);
    }

    static Img img;

    static final String[] LEVELS = {"Low", "Medium", "Quartile", "High"};
    static final String[] SIZES = {"256 px", "512 px", "1024 px"};

    static Img img() throws Engine.Fail {
        if (img == null) {
            try {
                img = (Img) Class.forName("app.shortcats.AndroidImg").newInstance();
            } catch (Exception e) {
                throw new Engine.Fail("Images are not available here");
            }
        }
        return img;
    }

    static ErrorCorrectionLevel level(String s) {
        switch (s) {
            case "Low": return ErrorCorrectionLevel.L;
            case "Quartile": return ErrorCorrectionLevel.Q;
            case "High": return ErrorCorrectionLevel.H;
            default: return ErrorCorrectionLevel.M;
        }
    }

    static boolean ascii(String s) {
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) > 127) return false;
        return true;
    }

    static Map<EncodeHintType, Object> hints(String text, String level) {
        Map<EncodeHintType, Object> h = new EnumMap<EncodeHintType, Object>(EncodeHintType.class);
        h.put(EncodeHintType.ERROR_CORRECTION, level(level));
        h.put(EncodeHintType.MARGIN, 4);
        if (!ascii(text)) h.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
        return h;
    }

    static BitMatrix matrix(String text, String level, int size) throws Engine.Fail {
        try {
            return new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints(text, level));
        } catch (WriterException e) {
            throw new Engine.Fail("Too much text for a QR code. Shorten it or lower the error correction.");
        }
    }

    static int modules(String text, String level) throws Engine.Fail {
        try {
            return Encoder.encode(text, level(level), hints(text, level)).getMatrix().getWidth();
        } catch (WriterException e) {
            throw new Engine.Fail("Too much text for a QR code. Shorten it or lower the error correction.");
        }
    }

    static int pixels(String size) {
        return Integer.parseInt(size.substring(0, size.indexOf(' ')));
    }

    static byte[] create(String text, String level, String size) throws Engine.Fail {
        if (text.isEmpty()) throw new Engine.Fail("Enter the text for the QR code");
        BitMatrix m = matrix(text, level, pixels(size));
        int w = m.getWidth(), h = m.getHeight();
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = m.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
        try {
            return img().png(new Pix(w, h, px));
        } catch (IOException e) {
            throw new Engine.Fail("Can't make the image");
        }
    }

    static String read(byte[] data) throws Engine.Fail {
        Pix p = data.length == 0 ? null : img().read(data);
        if (p == null || p.w < 1 || p.h < 1) throw new Engine.Fail("This file is not an image the tool can read");
        int[] px = new int[p.px.length];
        for (int i = 0; i < px.length; i++) {
            int c = p.px[i];
            int a = c >>> 24;
            if (a == 255) px[i] = c;
            else {
                int r = ((c >> 16) & 255) * a + 255 * (255 - a);
                int g = ((c >> 8) & 255) * a + 255 * (255 - a);
                int b = (c & 255) * a + 255 * (255 - a);
                px[i] = 0xFF000000 | (r / 255) << 16 | (g / 255) << 8 | b / 255;
            }
        }
        Map<DecodeHintType, Object> hints = new EnumMap<DecodeHintType, Object>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        LuminanceSource plain = new RGBLuminanceSource(p.w, p.h, px);
        LuminanceSource[] srcs = {plain, plain.invert()};
        for (LuminanceSource s : srcs) {
            for (int k = 0; k < 2; k++) {
                Binarizer b = k == 0 ? new HybridBinarizer(s) : new GlobalHistogramBinarizer(s);
                try {
                    return new QRCodeReader().decode(new BinaryBitmap(b), hints).getText();
                } catch (ReaderException e) {
                }
            }
        }
        throw new Engine.Fail("No QR code found in the image");
    }
}

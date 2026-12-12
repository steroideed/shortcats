package app.shortcats;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public final class AndroidImg implements Qr.Img {
    static final long MAX_PIXELS = 4000000L;

    public byte[] png(Qr.Pix p) throws IOException {
        Bitmap b = Bitmap.createBitmap(p.px, p.w, p.h, Bitmap.Config.ARGB_8888);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        boolean ok = b.compress(Bitmap.CompressFormat.PNG, 100, o);
        b.recycle();
        if (!ok) throw new IOException("png");
        return o.toByteArray();
    }

    public Qr.Pix read(byte[] data) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(data, 0, data.length, o);
        if (o.outWidth < 1 || o.outHeight < 1) return null;
        int s = 1;
        while ((long) (o.outWidth / s) * (o.outHeight / s) > MAX_PIXELS) s *= 2;
        o = new BitmapFactory.Options();
        o.inSampleSize = s;
        o.inPreferredConfig = Bitmap.Config.ARGB_8888;
        Bitmap b = BitmapFactory.decodeByteArray(data, 0, data.length, o);
        if (b == null) return null;
        int w = b.getWidth(), h = b.getHeight();
        int[] px = new int[w * h];
        b.getPixels(px, 0, w, 0, 0, w, h);
        b.recycle();
        return new Qr.Pix(w, h, px);
    }
}

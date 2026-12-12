package app.shortcats;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;

final class Bar extends View {
    final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG), fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF r = new RectF();
    boolean indeterminate;
    int max = 100, value;

    Bar(Context c) {
        super(c);
        track.setColor(Ui.LINE);
        fill.setColor(Ui.ACCENT);
    }

    void setIndeterminate(boolean on) {
        indeterminate = on;
        invalidate();
    }

    void setMax(int m) { max = Math.max(1, m); }

    void setProgress(int v) {
        value = Math.max(0, Math.min(max, v));
        invalidate();
    }

    protected void onDraw(Canvas cv) {
        float w = getWidth(), h = getHeight(), rad = h / 2f;
        r.set(0, 0, w, h);
        cv.drawRoundRect(r, rad, rad, track);
        if (indeterminate) {
            float seg = w * 0.35f;
            float t = (SystemClock.uptimeMillis() % 1200) / 1200f;
            float x = -seg + t * (w + seg);
            cv.save();
            cv.clipRect(0, 0, w, h);
            r.set(x, 0, x + seg, h);
            cv.drawRoundRect(r, rad, rad, fill);
            cv.restore();
            postInvalidateOnAnimation();
        } else if (value > 0) {
            r.set(0, 0, Math.max(h, w * value / max), h);
            cv.drawRoundRect(r, rad, rad, fill);
        }
    }
}

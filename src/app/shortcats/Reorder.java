package app.shortcats;

import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.ScrollView;
import java.util.List;

final class Reorder {
    interface Done { void moved(int from, int to); }

    final List<View> tiles;
    final Done done;
    final float d;
    final Handler hd = new Handler(Looper.getMainLooper());
    float downX, downY, lastX, lastY;
    float[] px, py, cx, cy;
    int from = -1, to = -1, scroll0;
    ScrollView sv;

    Reorder(List<View> tiles, float density, Done done) {
        this.tiles = tiles;
        this.d = density;
        this.done = done;
    }

    void attach(final int index) {
        View t = tiles.get(index);
        t.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View v) {
                start(index);
                return true;
            }
        });
        t.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, MotionEvent e) { return touch(index, v, e); }
        });
    }

    boolean touch(int index, View v, MotionEvent e) {
        int a = e.getActionMasked();
        if (from == index) {
            lastX = e.getRawX();
            lastY = e.getRawY();
            if (a == MotionEvent.ACTION_MOVE) follow();
            else if (a == MotionEvent.ACTION_UP) finish(true);
            else if (a == MotionEvent.ACTION_CANCEL) finish(false);
            return true;
        }
        if (a == MotionEvent.ACTION_DOWN) {
            downX = e.getRawX();
            downY = e.getRawY();
            v.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
        } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            v.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
        }
        return false;
    }

    void start(int index) {
        int n = tiles.size();
        px = new float[n];
        py = new float[n];
        cx = new float[n];
        cy = new float[n];
        for (int i = 0; i < n; i++) {
            View x = tiles.get(i);
            View row = (View) x.getParent();
            px[i] = row.getLeft() + x.getLeft();
            py[i] = row.getTop() + x.getTop();
            cx[i] = px[i] + x.getWidth() / 2f;
            cy[i] = py[i] + x.getHeight() / 2f;
        }
        View t = tiles.get(index);
        sv = null;
        for (ViewParent p = t.getParent(); p != null; p = p.getParent()) {
            if (p instanceof ViewGroup) ((ViewGroup) p).setClipChildren(false);
            if (sv == null && p instanceof ScrollView) sv = (ScrollView) p;
        }
        scroll0 = sv == null ? 0 : sv.getScrollY();
        lastX = downX;
        lastY = downY;
        from = index;
        to = index;
        t.getParent().requestDisallowInterceptTouchEvent(true);
        t.setPressed(false);
        ((View) t.getParent()).setTranslationZ(8 * d);
        t.animate().scaleX(1.05f).scaleY(1.05f).setDuration(120).start();
        hd.post(tick);
    }

    void follow() {
        if (from < 0) return;
        View t = tiles.get(from);
        float dx = lastX - downX;
        float dy = lastY - downY + (sv == null ? 0 : sv.getScrollY() - scroll0);
        t.setTranslationX(dx);
        t.setTranslationY(dy);
        int k = Order.nearest(cx, cy, cx[from] + dx, cy[from] + dy);
        if (k != to) {
            to = k;
            shift();
        }
    }

    void shift() {
        int[] pos = Order.positions(tiles.size(), from, to);
        for (int j = 0; j < pos.length; j++) {
            if (j == from) continue;
            tiles.get(j).animate().translationX(px[pos[j]] - px[j]).translationY(py[pos[j]] - py[j]).setDuration(150).start();
        }
    }

    final Runnable tick = new Runnable() {
        public void run() {
            if (from < 0) return;
            if (sv != null) {
                int[] loc = new int[2];
                sv.getLocationOnScreen(loc);
                float edge = 72 * d;
                int step = 0;
                if (lastY < loc[1] + edge) step = -Math.round(10 * d);
                else if (lastY > loc[1] + sv.getHeight() - edge) step = Math.round(10 * d);
                if (step != 0) {
                    int before = sv.getScrollY();
                    sv.scrollBy(0, step);
                    if (sv.getScrollY() != before) follow();
                }
            }
            hd.postDelayed(this, 16);
        }
    };

    void finish(boolean drop) {
        hd.removeCallbacks(tick);
        final int f = from;
        if (!drop) {
            to = f;
            shift();
        }
        final int t2 = to;
        from = -1;
        final View t = tiles.get(f);
        t.animate().translationX(px[t2] - px[f]).translationY(py[t2] - py[f]).scaleX(1f).scaleY(1f).setDuration(140).withEndAction(new Runnable() {
            public void run() {
                if (t2 != f) done.moved(f, t2);
                else ((View) t.getParent()).setTranslationZ(0);
            }
        }).start();
    }
}

package app.shortcats;

import java.util.List;

final class Order {
    static <T> void move(List<T> l, int from, int to) {
        if (from < 0 || to < 0 || from >= l.size() || to >= l.size() || from == to) return;
        l.add(to, l.remove(from));
    }

    static int[] positions(int n, int from, int to) {
        int[] r = new int[n];
        for (int i = 0; i < n; i++) {
            if (i == from) r[i] = to;
            else if (from < to && i > from && i <= to) r[i] = i - 1;
            else if (from > to && i >= to && i < from) r[i] = i + 1;
            else r[i] = i;
        }
        return r;
    }

    static int nearest(float[] cx, float[] cy, float x, float y) {
        int best = 0;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < cx.length; i++) {
            float dx = cx[i] - x, dy = cy[i] - y, d = dx * dx + dy * dy;
            if (d < bd) {
                bd = d;
                best = i;
            }
        }
        return best;
    }
}

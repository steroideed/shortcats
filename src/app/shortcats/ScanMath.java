package app.shortcats;

final class ScanMath {
    static final float MAX_ZOOM = 4f;

    static float sweep(long ms, long period) {
        if (period <= 0) return 0.1f;
        long m = ((ms % (2 * period)) + 2 * period) % (2 * period);
        float f = m <= period ? (float) m / period : (float) (2 * period - m) / period;
        return 0.1f + 0.8f * f;
    }

    private static boolean standard(int[] s) { return s[0] * 3 == s[1] * 4 || s[0] * 9 == s[1] * 16; }

    private static boolean has(int[][] l, int[] s) {
        if (l == null) return false;
        for (int[] x : l) if (x[0] == s[0] && x[1] == s[1]) return true;
        return false;
    }

    static int[] pick(int[][] yuv, int[][] prev, int maxW, int maxH) {
        if (yuv == null || prev == null) return null;
        int[] stdBest = null, anyBest = null, smallest = null;
        for (int[] s : yuv) {
            if (!has(prev, s)) continue;
            long area = (long) s[0] * s[1];
            if (smallest == null || area < (long) smallest[0] * smallest[1]) smallest = s;
            if (s[0] > maxW || s[1] > maxH) continue;
            if (anyBest == null || area > (long) anyBest[0] * anyBest[1]) anyBest = s;
            if (standard(s) && (stdBest == null || area > (long) stdBest[0] * stdBest[1])) stdBest = s;
        }
        int[] r = stdBest != null ? stdBest : anyBest != null ? anyBest : smallest;
        return r == null ? null : new int[]{r[0], r[1]};
    }

    private static float cap(float max) { return max < 1f ? 1f : Math.min(max, MAX_ZOOM); }

    static float clampZoom(float z, float max) { return Math.max(1f, Math.min(z, cap(max))); }

    static float zoomAt(int progress, float max) {
        int p = Math.max(0, Math.min(100, progress));
        return 1f + (cap(max) - 1f) * p / 100f;
    }

    static int progressOf(float z, float max) {
        float c = cap(max);
        if (c <= 1f) return 0;
        return Math.round((clampZoom(z, max) - 1f) / (c - 1f) * 100f);
    }

    static int[] crop(int w, int h, float zoom) {
        float z = Math.max(1f, zoom);
        int cw = Math.round(w / z), ch = Math.round(h / z);
        int x0 = (w - cw) / 2, y0 = (h - ch) / 2;
        return new int[]{x0, y0, x0 + cw, y0 + ch};
    }
}

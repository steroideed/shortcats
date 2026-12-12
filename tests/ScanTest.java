package app.shortcats;

import java.util.*;

public class ScanTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static void yes(String name, boolean v) { eq(name, true, v); }

    static void near(String name, double want, double got) { yes(name + " (want " + want + ", got " + got + ")", Math.abs(want - got) < 1e-4); }

    public static void main(String[] a) {
        near("sweep start", 0.1, ScanMath.sweep(0, 1800));
        near("sweep peak", 0.9, ScanMath.sweep(1800, 1800));
        near("sweep back", 0.1, ScanMath.sweep(3600, 1800));
        near("sweep middle up", 0.5, ScanMath.sweep(900, 1800));
        near("sweep middle down", 0.5, ScanMath.sweep(2700, 1800));
        for (long t = -5000; t < 20000; t += 37) {
            float v = ScanMath.sweep(t, 1800);
            yes("sweep in range at " + t, v >= 0.1f - 1e-5 && v <= 0.9f + 1e-5);
        }
        near("sweep bad period", 0.1, ScanMath.sweep(500, 0));
        yes("line moves", ScanMath.sweep(100, 1800) != ScanMath.sweep(200, 1800));

        int[][] yuv = {{1920, 1080}, {1280, 960}, {1280, 720}, {640, 480}};
        int[][] prev = {{1920, 1080}, {1280, 720}, {800, 600}, {640, 480}};
        eq("common, biggest within the limit", Arrays.asList(1280, 720), pair(ScanMath.pick(yuv, prev, 1280, 960)));
        eq("a size only the preview has is never chosen", Arrays.asList(640, 480), pair(ScanMath.pick(new int[][]{{640, 480}}, new int[][]{{1280, 960}, {640, 480}}, 1280, 960)));
        eq("no common size", null, ScanMath.pick(new int[][]{{640, 480}}, new int[][]{{800, 600}}, 1280, 960));
        eq("empty lists", null, ScanMath.pick(new int[0][], new int[0][], 1280, 960));
        eq("null lists", null, ScanMath.pick(null, null, 1280, 960));
        eq("only too-big sizes: take the smallest", Arrays.asList(2000, 1500), pair(ScanMath.pick(new int[][]{{4000, 3000}, {2000, 1500}}, new int[][]{{4000, 3000}, {2000, 1500}}, 1280, 960)));
        eq("odd aspect used only when nothing standard fits", Arrays.asList(1000, 1000), pair(ScanMath.pick(new int[][]{{1000, 1000}}, new int[][]{{1000, 1000}}, 1280, 960)));
        eq("4:3 beats a bigger odd one", Arrays.asList(1024, 768), pair(ScanMath.pick(new int[][]{{1200, 900}, {1024, 768}, {1100, 900}}, new int[][]{{1100, 900}, {1024, 768}}, 1280, 960)));

        near("zoom clamps low", 1.0, ScanMath.clampZoom(0.2f, 8f));
        near("zoom clamps to the camera's max", 3.0, ScanMath.clampZoom(5f, 3f));
        near("zoom never beyond 4", 4.0, ScanMath.clampZoom(9f, 10f));
        near("zoom of a camera that cannot zoom", 1.0, ScanMath.clampZoom(2f, 1f));
        near("zoom of a broken max", 1.0, ScanMath.clampZoom(2f, 0f));
        near("zoom slider 0", 1.0, ScanMath.zoomAt(0, 4f));
        near("zoom slider 100", 4.0, ScanMath.zoomAt(100, 4f));
        near("zoom slider 50", 2.5, ScanMath.zoomAt(50, 4f));
        near("zoom slider capped at 4", 4.0, ScanMath.zoomAt(100, 10f));
        eq("slider position back", 50, ScanMath.progressOf(2.5f, 4f));
        eq("slider position of no zoom", 0, ScanMath.progressOf(1f, 4f));
        eq("slider when zoom is impossible", 0, ScanMath.progressOf(2f, 1f));
        eq("crop at 1x is the whole sensor", Arrays.asList(0, 0, 4000, 3000), list(ScanMath.crop(4000, 3000, 1f)));
        eq("crop at 2x is the centre", Arrays.asList(1000, 750, 3000, 2250), list(ScanMath.crop(4000, 3000, 2f)));
        eq("crop below 1x is the whole sensor", Arrays.asList(0, 0, 4000, 3000), list(ScanMath.crop(4000, 3000, 0.3f)));
        int[] c = ScanMath.crop(4032, 3024, 3f);
        yes("crop keeps the aspect", Math.abs((c[2] - c[0]) * 3024L - (c[3] - c[1]) * 4032L) < 4032);
        yes("crop is inside", c[0] >= 0 && c[1] >= 0 && c[2] <= 4032 && c[3] <= 3024);
        yes("crop is centred", Math.abs(c[0] - (4032 - c[2])) <= 1 && Math.abs(c[1] - (3024 - c[3])) <= 1);

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }

    static List<Integer> pair(int[] p) { return p == null ? null : Arrays.asList(p[0], p[1]); }

    static List<Integer> list(int[] p) {
        List<Integer> r = new ArrayList<Integer>();
        for (int v : p) r.add(v);
        return r;
    }
}

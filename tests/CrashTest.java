package app.shortcats;

import java.util.*;

public class CrashTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static void yes(String name, boolean v) { eq(name, true, v); }

    public static void main(String[] a) {
        Throwable t = new IllegalStateException("Image is already closed");
        String r = CrashText.format("scan", t, 1700000000000L, "2.1.0 (6)", "Pixel 8 / Android 15");
        yes("has the thread", r.contains("Thread: scan"));
        yes("has the class and message", r.contains("java.lang.IllegalStateException: Image is already closed"));
        yes("has the version", r.contains("2.1.0 (6)"));
        yes("has the device", r.contains("Pixel 8 / Android 15"));
        yes("has a stack line", r.contains("CrashTest.main"));
        yes("has a time", r.contains("2023-11-14"));
        yes("null message does not fail", CrashText.format("main", new RuntimeException(), 0, "v", "d").contains("java.lang.RuntimeException"));
        Throwable outer = new RuntimeException("outer", new IllegalArgumentException("inner cause"));
        yes("shows the cause", CrashText.format("main", outer, 0, "v", "d").contains("inner cause"));

        String log = "";
        for (int i = 0; i < 50; i++) log = CrashText.append(log, "report " + i + "\n" + new String(new char[1000]).replace('\0', 'z'), 8000);
        yes("log is capped", log.length() <= 8000);
        yes("log keeps the newest", log.contains("report 49"));
        yes("log drops the oldest", !log.contains("report 0\n"));
        eq("empty log", "first", CrashText.append("", "first", 8000).trim());
        yes("one report longer than the cap is cut, not lost", CrashText.append("", new String(new char[20000]).replace('\0', 'q'), 8000).length() <= 8000);
        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

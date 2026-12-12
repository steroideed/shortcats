package app.shortcats;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class CrashText {
    static String format(String thread, Throwable t, long when, String version, String device) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.ROOT);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        StringWriter sw = new StringWriter();
        t.printStackTrace(new PrintWriter(sw));
        return "Time: " + f.format(new Date(when)) + "\nVersion: " + version + "\nDevice: " + device + "\nThread: " + thread + "\n" + sw;
    }

    static String append(String log, String report, int cap) {
        String s = log == null || log.isEmpty() ? report : log + "\n\n" + report;
        return s.length() <= cap ? s : s.substring(s.length() - cap);
    }
}

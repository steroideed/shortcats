package app.shortcats;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

final class CrashLog {
    static final int CAP = 8000;

    static void install(final Context app) {
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    String v = "?";
                    try {
                        android.content.pm.PackageInfo pi = app.getPackageManager().getPackageInfo(app.getPackageName(), 0);
                        v = pi.versionName + " (" + pi.versionCode + ")";
                    } catch (Throwable x) {
                    }
                    String dev = Build.MANUFACTURER + " " + Build.MODEL + " / Android " + Build.VERSION.RELEASE;
                    SharedPreferences sp = app.getSharedPreferences("crash", 0);
                    String log = CrashText.append(sp.getString("log", ""), CrashText.format(t.getName(), e, System.currentTimeMillis(), v, dev), CAP);
                    sp.edit().putString("log", log).commit();
                } catch (Throwable x) {
                }
                if (prev != null) prev.uncaughtException(t, e);
            }
        });
    }

    static String text(Context c) { return c.getSharedPreferences("crash", 0).getString("log", ""); }

    static void clear(Context c) { c.getSharedPreferences("crash", 0).edit().remove("log").commit(); }
}

package app.shortcats;

import android.app.SearchManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.Settings;
import java.nio.charset.StandardCharsets;
import java.util.Map;

final class ActRun {
    static final String FAIL = "Could not complete this step";
    static final String NEEDS_TEXT = "This step needs text. Use Save for files.";
    static final String[] PAGES = {"Wi-Fi", "Bluetooth", "Display", "Sound", "Battery saver", "Location", "Apps", "Date and time", "Access"};
    static final String[] PAGE_ACTIONS = {
        Settings.ACTION_WIFI_SETTINGS, Settings.ACTION_BLUETOOTH_SETTINGS, Settings.ACTION_DISPLAY_SETTINGS,
        Settings.ACTION_SOUND_SETTINGS, Settings.ACTION_BATTERY_SAVER_SETTINGS, Settings.ACTION_LOCATION_SOURCE_SETTINGS,
        Settings.ACTION_APPLICATION_SETTINGS, Settings.ACTION_DATE_SETTINGS, Settings.ACTION_ACCESSIBILITY_SETTINGS};

    static String run(MainActivity a, Flow.Step step, Flow.Out out) {
        try {
            return exec(a, step, out);
        } catch (Exception e) {
            return FAIL;
        }
    }

    static String exec(MainActivity a, Flow.Step step, Flow.Out out) {
        Engine.Def d = step.def();
        Map<String, String> p = step.p;
        String op = step.op;
        boolean dialNumber = op.equals("dial") && !Engine.val(d, p, "num").trim().isEmpty();
        boolean needsText = !(op.equals("open_app") || op.equals("settings") || dialNumber);
        if (needsText && !Codec.isUtf8(out.data)) return NEEDS_TEXT;
        String text = new String(out.data, StandardCharsets.UTF_8);
        switch (op) {
            case "copy":
                a.copy(text);
                return null;
            case "share":
                return share(a, text);
            case "to_app":
                return toApp(a, text, Engine.val(d, p, "pkg").trim());
            case "open_app":
                return openApp(a, Engine.val(d, p, "pkg").trim());
            case "url":
                return url(a, text, Engine.val(d, p, "tpl"));
            case "search":
                return search(a, text);
            case "mail":
                return mail(a, text, Engine.val(d, p, "to").trim(), Engine.val(d, p, "subject"));
            case "sms":
                return sms(a, text, Engine.val(d, p, "to"));
            case "dial":
                return dial(a, text, Engine.val(d, p, "num"));
            case "event":
                return event(a, text);
            case "settings":
                return settings(a, Engine.val(d, p, "page"));
            default:
                return FAIL;
        }
    }

    static String share(MainActivity a, String text) {
        if (text.length() > 200000) return "Too large to share";
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        try {
            a.startActivity(Intent.createChooser(i, null));
        } catch (ActivityNotFoundException e) {
            return "No app can share text";
        }
        return null;
    }

    static String toApp(MainActivity a, String text, String pkg) {
        if (pkg.isEmpty()) return "Choose an app";
        if (text.length() > 200000) return "Too large to share";
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, text);
        i.setPackage(pkg);
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            return "That app is not installed or cannot receive text";
        }
        return null;
    }

    static String openApp(MainActivity a, String pkg) {
        if (pkg.isEmpty()) return "Choose an app";
        Intent i = a.getPackageManager().getLaunchIntentForPackage(pkg);
        if (i == null) return "That app is not installed";
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            return "That app is not installed";
        }
        return null;
    }

    static String url(MainActivity a, String text, String tpl) {
        String link = Acts.expand(tpl, text);
        if (!Acts.allowedLink(link)) return "The link must start with http, https, geo, mailto or tel";
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
        } catch (ActivityNotFoundException e) {
            return "No app can open this link";
        }
        return null;
    }

    static String search(MainActivity a, String text) {
        String q = text.trim();
        if (q.length() > 500) q = q.substring(0, 500);
        Intent i = new Intent(Intent.ACTION_WEB_SEARCH);
        i.putExtra(SearchManager.QUERY, q);
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            return "No app can search";
        }
        return null;
    }

    static String mail(MainActivity a, String text, String to, String subject) {
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + Uri.encode(to)));
        i.putExtra(Intent.EXTRA_SUBJECT, subject);
        i.putExtra(Intent.EXTRA_TEXT, text);
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            return "No email app found";
        }
        return null;
    }

    static String sms(MainActivity a, String text, String to) {
        String number = Acts.phone(to);
        if (number == null) return "Enter a valid number";
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number)));
        i.putExtra("sms_body", text);
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            return "No messaging app found";
        }
        return null;
    }

    static String dial(MainActivity a, String text, String param) {
        String number;
        if (!param.trim().isEmpty()) number = Acts.phone(param);
        else {
            String t = text.trim();
            int nl = t.indexOf('\n');
            number = Acts.phone(nl >= 0 ? t.substring(0, nl).trim() : t);
        }
        if (number == null) return "Enter a valid number";
        try {
            a.startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number))));
        } catch (ActivityNotFoundException e) {
            return "No phone app found";
        }
        return null;
    }

    static String event(MainActivity a, String text) {
        String t = text.trim();
        int nl = t.indexOf('\n');
        String title = nl >= 0 ? t.substring(0, nl).trim() : t;
        String rest = nl >= 0 ? t.substring(nl + 1).trim() : "";
        if (title.length() > 200) title = title.substring(0, 200);
        Intent i = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI);
        i.putExtra(CalendarContract.Events.TITLE, title);
        if (!rest.isEmpty()) i.putExtra(CalendarContract.Events.DESCRIPTION, rest);
        try {
            a.startActivity(i);
        } catch (ActivityNotFoundException e) {
            return "No calendar app found";
        }
        return null;
    }

    static String settings(MainActivity a, String page) {
        String action = PAGE_ACTIONS[0];
        for (int k = 0; k < PAGES.length; k++) if (PAGES[k].equals(page)) action = PAGE_ACTIONS[k];
        try {
            a.startActivity(new Intent(action));
        } catch (ActivityNotFoundException e) {
            return "This settings page is not available";
        }
        return null;
    }
}

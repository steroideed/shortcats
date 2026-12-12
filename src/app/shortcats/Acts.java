package app.shortcats;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Acts {
    public static final Engine.Def[] DEFS = {
        new Engine.Def("copy", "Copy text", "Copy the result", "Copy", "Result", false, false, true),
        new Engine.Def("share", "Share", "Open the share sheet", "Share", "Apps", false, false, true),
        new Engine.Def("to_app", "Send to app", "Send the result to one app", "Send to app", "Apps", false, false, true,
            Engine.app("pkg", "App")),
        new Engine.Def("open_app", "Open app", "Open an app", "Open app", "Apps", false, false, true,
            Engine.app("pkg", "App")),
        new Engine.Def("url", "Open link", "Open a web link or map", "Open link", "Apps", false, false, true,
            Engine.fieldDef("tpl", "Link", "https://example.com/?q={input}", "{input}")),
        new Engine.Def("search", "Search the web", "Use the default search", "Search", "Apps", false, false, true),
        new Engine.Def("mail", "New email", "Start an email with the result", "Email", "Apps", false, false, true,
            Engine.field("to", "To", null, false, false),
            Engine.field("subject", "Subject", null, false, false)),
        new Engine.Def("sms", "New message", "Start a text message", "Message", "Apps", false, false, true,
            Engine.field("to", "Number", null, false, false)),
        new Engine.Def("dial", "Call", "Open the dialer", "Call", "Apps", false, false, true,
            Engine.field("num", "Number", "Empty uses the result", false, false)),
        new Engine.Def("event", "New calendar event", "First line is the title", "Calendar event", "Apps", false, false, true),
        new Engine.Def("settings", "Open settings", "Jump to a system page", "Settings", "Apps", false, false, true,
            Engine.choice("page", "Page", "Wi-Fi", "Wi-Fi", "Bluetooth", "Display", "Sound", "Battery saver", "Location", "Apps", "Date and time", "Access"))};

    static final Pattern SCHEME = Pattern.compile("^([a-z][a-z0-9+.-]*):.*", Pattern.DOTALL);
    static final Pattern PHONE = Pattern.compile("[+0-9 *#().-]{1,32}");

    public static boolean is(String op) { return get(op) != null; }

    public static Engine.Def get(String op) {
        for (Engine.Def d : DEFS) if (d.id.equals(op)) return d;
        return null;
    }

    public static boolean launches(String op) { return is(op) && !op.equals("copy"); }

    public static String expand(String template, String input) {
        try {
            return template.replace("{input}", URLEncoder.encode(input.trim(), "UTF-8"));
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    public static boolean allowedLink(String url) {
        if (url == null) return false;
        java.util.regex.Matcher m = SCHEME.matcher(url.toLowerCase(Locale.ROOT));
        if (!m.matches()) return false;
        String s = m.group(1);
        return s.equals("http") || s.equals("https") || s.equals("geo") || s.equals("mailto") || s.equals("tel");
    }

    public static String phone(String s) {
        if (s == null) return null;
        String t = s.trim();
        if (!PHONE.matcher(t).matches()) return null;
        for (int i = 0; i < t.length(); i++) if (Character.isDigit(t.charAt(i))) return t;
        return null;
    }
}

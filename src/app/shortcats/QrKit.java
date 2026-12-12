package app.shortcats;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class QrKit {
    static final int WEB = 0, TEXT = 1, WIFI = 2, CONTACT = 3, MAIL = 4, PHONE = 5;
    static final String[] TYPES = {"Website", "Text", "Wi-Fi", "Contact", "Email", "Phone"};
    static final String[] ICONS = {"ic_globe", "ic_text", "ic_wifi", "ic_user", "ic_mail", "ic_phone"};
    static final String[] SECURITY = {"WPA", "WEP", "None"};
    static final int MAX_SAVED = 200;

    static final class Field {
        final String key, label, hint;
        final boolean multi, secret;

        Field(String key, String label, String hint, boolean multi, boolean secret) {
            this.key = key;
            this.label = label;
            this.hint = hint;
            this.multi = multi;
            this.secret = secret;
        }
    }

    static Field[] fields(int type) {
        switch (type) {
            case TEXT: return new Field[]{new Field("text", "Text", "Anything you want to share", true, false)};
            case WIFI: return new Field[]{new Field("ssid", "Network name", "Home_WiFi", false, false), new Field("pass", "Password", "Leave empty for an open network", false, true)};
            case CONTACT: return new Field[]{new Field("name", "Name", "John Doe", false, false), new Field("phone", "Phone", "+1 555 0100", false, false), new Field("email", "Email", "john@example.com", false, false)};
            case MAIL: return new Field[]{new Field("email", "Email address", "john@example.com", false, false)};
            case PHONE: return new Field[]{new Field("phone", "Phone number", "+1 555 0100", false, false)};
            default: return new Field[]{new Field("url", "URL", "https://example.com", false, false)};
        }
    }

    static String get(Map<String, String> v, String key) {
        String s = v.get(key);
        return s == null ? "" : s.trim();
    }

    static boolean hasScheme(String s) {
        return s.matches("^[a-zA-Z][a-zA-Z0-9+.-]*:.*");
    }

    static String escWifi(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' || c == ';' || c == ',' || c == ':' || c == '"') b.append('\\');
            b.append(c);
        }
        return b.toString();
    }

    static String escCard(String s) {
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n");
    }

    static String payload(int type, Map<String, String> v) throws Engine.Fail {
        switch (type) {
            case TEXT: {
                String t = v.get("text") == null ? "" : v.get("text");
                if (t.trim().isEmpty()) throw new Engine.Fail("Enter the text for the code");
                return t;
            }
            case WIFI: {
                String ssid = get(v, "ssid");
                if (ssid.isEmpty()) throw new Engine.Fail("Enter the network name");
                String sec = v.get("sec") == null ? "WPA" : v.get("sec");
                String pass = v.get("pass") == null ? "" : v.get("pass");
                if (sec.equals("None")) return "WIFI:T:nopass;S:" + escWifi(ssid) + ";;";
                if (pass.isEmpty()) throw new Engine.Fail("Enter the Wi-Fi password");
                return "WIFI:T:" + (sec.equals("WEP") ? "WEP" : "WPA") + ";S:" + escWifi(ssid) + ";P:" + escWifi(pass) + ";;";
            }
            case CONTACT: {
                String name = get(v, "name"), phone = get(v, "phone"), email = get(v, "email");
                if (name.isEmpty()) throw new Engine.Fail("Enter a name");
                StringBuilder b = new StringBuilder("BEGIN:VCARD\nVERSION:3.0\nFN:").append(escCard(name));
                if (!phone.isEmpty()) b.append("\nTEL:").append(escCard(phone));
                if (!email.isEmpty()) b.append("\nEMAIL:").append(escCard(email));
                return b.append("\nEND:VCARD").toString();
            }
            case MAIL: {
                String e = get(v, "email");
                if (e.isEmpty() || e.indexOf('@') < 1) throw new Engine.Fail("Enter an email address");
                return "mailto:" + e;
            }
            case PHONE: {
                String p = get(v, "phone").replaceAll("[\\s()\\-.]", "");
                if (!p.matches("\\+?[0-9]{3,}")) throw new Engine.Fail("Enter a phone number");
                return "tel:" + p;
            }
            default: {
                String u = get(v, "url");
                if (u.isEmpty()) throw new Engine.Fail("Enter a web address");
                return hasScheme(u) ? u : "https://" + u;
            }
        }
    }

    static int typeOf(String p) {
        String l = p.trim().toLowerCase(java.util.Locale.ROOT);
        if (l.startsWith("wifi:")) return WIFI;
        if (l.startsWith("http://") || l.startsWith("https://")) return WEB;
        if (l.startsWith("mailto:")) return MAIL;
        if (l.startsWith("tel:")) return PHONE;
        if (l.startsWith("begin:vcard")) return CONTACT;
        return TEXT;
    }

    static String wifiField(String p, String key) {
        String body = p.length() > 5 ? p.substring(5) : "";
        int i = 0;
        while (i < body.length()) {
            int k = i;
            StringBuilder val = new StringBuilder();
            int colon = body.indexOf(':', k);
            if (colon < 0) break;
            String name = body.substring(k, colon);
            int j = colon + 1;
            while (j < body.length() && body.charAt(j) != ';') {
                if (body.charAt(j) == '\\' && j + 1 < body.length()) j++;
                val.append(body.charAt(j));
                j++;
            }
            if (name.equals(key)) return val.toString();
            i = j + 1;
        }
        return "";
    }

    static String cardField(String p, String key) {
        for (String line : p.split("\\r?\\n")) {
            int c = line.indexOf(':');
            if (c < 0) continue;
            String name = line.substring(0, c);
            int semi = name.indexOf(';');
            if (semi >= 0) name = name.substring(0, semi);
            if (name.equalsIgnoreCase(key)) return line.substring(c + 1).replace("\\n", "\n").replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\").trim();
        }
        return "";
    }

    static String sub(int type, String p) {
        switch (type) {
            case WIFI: return "Network: " + wifiField(p, "S");
            case CONTACT: {
                String n = cardField(p, "FN"), e = cardField(p, "EMAIL"), t = cardField(p, "TEL");
                String rest = !e.isEmpty() ? e : t;
                return rest.isEmpty() ? n : n + " \u2022 " + rest;
            }
            case MAIL: return p.substring(Math.min(p.length(), 7));
            case PHONE: return p.substring(Math.min(p.length(), 4));
            default: {
                String one = p.trim().replace('\n', ' ');
                return one.length() > 80 ? one.substring(0, 80) + "\u2026" : one;
            }
        }
    }

    static String ago(long now, long then) {
        long s = Math.max(0, (now - then) / 1000);
        if (s < 60) return "just now";
        long m = s / 60;
        if (m < 60) return m + (m == 1 ? " minute ago" : " minutes ago");
        long h = m / 60;
        if (h < 24) return h + (h == 1 ? " hour ago" : " hours ago");
        long d = h / 24;
        if (d < 7) return d + (d == 1 ? " day ago" : " days ago");
        if (d < 30) return d / 7 + (d / 7 == 1 ? " week ago" : " weeks ago");
        long mo = d / 30;
        if (mo < 12) return mo + (mo == 1 ? " month ago" : " months ago");
        long y = d / 365;
        return Math.max(1, y) + (Math.max(1, y) == 1 ? " year ago" : " years ago");
    }

    static final class Item {
        String id, name, payload;
        int type;
        long created;

        Item(String name, int type, String payload, long created) {
            this.id = UUID.randomUUID().toString().substring(0, 8);
            this.type = type;
            this.payload = payload;
            this.created = created;
            this.name = name == null || name.trim().isEmpty() ? TYPES[type] : name.trim();
        }

        String sub() { return QrKit.sub(type, payload); }

        JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("name", name).put("type", type).put("payload", payload).put("created", created);
        }

        static Item fromJson(JSONObject o) throws JSONException {
            int t = o.optInt("type", TEXT);
            Item i = new Item(o.optString("name", ""), t < 0 || t >= TYPES.length ? TEXT : t, o.getString("payload"), o.optLong("created", 0));
            i.id = o.getString("id");
            return i;
        }
    }

    static List<Item> parse(String json) {
        List<Item> r = new ArrayList<Item>();
        try {
            JSONArray a = new JSONArray(json);
            for (int i = 0; i < a.length(); i++) {
                try {
                    r.add(Item.fromJson(a.getJSONObject(i)));
                } catch (Exception e) {
                }
            }
        } catch (Exception e) {
        }
        return r;
    }

    static String write(List<Item> items) {
        JSONArray a = new JSONArray();
        for (Item i : items) {
            try {
                a.put(i.toJson());
            } catch (Exception e) {
            }
        }
        return a.toString();
    }
}

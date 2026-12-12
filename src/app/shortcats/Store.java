package app.shortcats;

import android.content.SharedPreferences;
import java.security.SecureRandom;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

public final class Store {
    final SharedPreferences sp;

    public Store(SharedPreferences sp) {
        this.sp = sp;
        if (!sp.getBoolean("seeded", false)) {
            save(Flow.seed());
            sp.edit().putBoolean("seeded", true).apply();
        }
    }

    public List<Flow> flows() {
        List<Flow> r = new ArrayList<Flow>();
        try {
            JSONArray a = new JSONArray(sp.getString("flows", "[]"));
            for (int i = 0; i < a.length(); i++) {
                try {
                    r.add(Flow.fromJson(a.getJSONObject(i)));
                } catch (Exception e) {
                }
            }
        } catch (Exception e) {
        }
        return r;
    }

    public void save(List<Flow> list) {
        JSONArray a = new JSONArray();
        for (Flow f : list) {
            try {
                a.put(f.toJson());
            } catch (Exception e) {
            }
        }
        sp.edit().putString("flows", a.toString()).apply();
    }

    public Flow flow(String id) {
        for (Flow f : flows()) if (f.id.equals(id)) return f;
        return null;
    }

    public void put(Flow f) {
        List<Flow> l = flows();
        boolean found = false;
        for (int i = 0; i < l.size(); i++) {
            if (l.get(i).id.equals(f.id)) {
                l.set(i, f);
                found = true;
            }
        }
        if (!found) l.add(f);
        save(l);
    }

    public void remove(String id) {
        List<Flow> l = flows();
        for (Iterator<Flow> it = l.iterator(); it.hasNext();) if (it.next().id.equals(id)) it.remove();
        save(l);
    }

    public void removeAll() {
        save(new ArrayList<Flow>());
    }

    public Set<String> pins() {
        return new HashSet<String>(sp.getStringSet("pins", new HashSet<String>()));
    }

    public boolean togglePin(String id) {
        Set<String> s = pins();
        boolean on = !s.remove(id);
        if (on) s.add(id);
        sp.edit().putStringSet("pins", s).apply();
        return on;
    }

    public void clearPins() {
        sp.edit().remove("pins").apply();
    }

    public String token() {
        String t = sp.getString("token", null);
        if (t == null || t.length() != 16) {
            byte[] b = new byte[8];
            new SecureRandom().nextBytes(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(Character.forDigit((x >> 4) & 15, 16)).append(Character.forDigit(x & 15, 16));
            t = sb.toString();
            sp.edit().putString("token", t).apply();
        }
        return t;
    }

    public boolean allowShots() { return sp.getBoolean("shots", false); }

    public void allowShots(boolean on) { sp.edit().putBoolean("shots", on).apply(); }

    public int theme() { return sp.getInt("theme", 1); }

    public void theme(int t) { sp.edit().putInt("theme", t).apply(); }

    public int accent() { return Palette.clamp(sp.getInt("accent", 0)); }

    public void accent(int i) { sp.edit().putInt("accent", Palette.clamp(i)).apply(); }

    Vault vault;
    boolean qrLocked;
    boolean qrRecovered;

    void useVault(Vault v) { vault = v; }

    public List<QrKit.Item> qrs() {
        if (vault == null) return QrKit.parse(sp.getString("qrs", "[]"));
        try {
            Vault.Loaded l = vault.read();
            qrLocked = false;
            if (l.recovered) qrRecovered = true;
            if (l.text != null) return QrKit.parse(l.text);
            String old = sp.getString("qrs", null);
            if (old == null) return new ArrayList<QrKit.Item>();
            List<QrKit.Item> items = QrKit.parse(old);
            String json = QrKit.write(items);
            vault.write(json);
            if (json.equals(vault.read().text)) sp.edit().remove("qrs").commit();
            return items;
        } catch (Exception e) {
            qrLocked = true;
            return new ArrayList<QrKit.Item>();
        }
    }

    public boolean saveQrs(List<QrKit.Item> l) {
        if (vault == null) {
            sp.edit().putString("qrs", QrKit.write(l)).apply();
            return true;
        }
        if (qrLocked) return false;
        try {
            vault.write(QrKit.write(l));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean resetQrs() {
        qrLocked = false;
        return saveQrs(new ArrayList<QrKit.Item>());
    }
}

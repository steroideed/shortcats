package app.shortcats;

import java.util.*;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class Flow {
    public static final class Step {
        public String op;
        public Map<String, String> p;

        public Step(String op) {
            this.op = op;
            this.p = Engine.defaults(def(), true);
        }

        public Step(String op, String... kv) {
            this(op);
            for (int i = 0; i + 1 < kv.length; i += 2) p.put(kv[i], kv[i + 1]);
        }

        public Engine.Def def() { return Acts.is(op) ? Acts.get(op) : Engine.get(op); }

        public boolean isAction() { return Acts.is(op); }
    }

    public static final class Out {
        public final byte[] data;
        public final String name;

        Out(byte[] data, String name) {
            this.data = data;
            this.name = name;
        }
    }

    public String id, name, src = "text";
    public String desc = "";
    public int color;
    public String icon = "";
    public int shape;
    public String label = "";
    public Map<String, String> srcP = new LinkedHashMap<String, String>();
    public List<Step> steps = new ArrayList<Step>();

    public static final String[] SHAPES = {"Rounded", "Circle", "Square"};
    public static final int MAX_LABEL = 24;

    static float cornerFactor(int shape) {
        switch (clampShape(shape)) {
            case 1: return 0.5f;
            case 2: return 0.08f;
            default: return 0.28f;
        }
    }

    static int clampShape(int s) { return s < 0 || s >= SHAPES.length ? 0 : s; }

    static String cleanLabel(String s) {
        String t = s == null ? "" : s.trim();
        return t.length() > MAX_LABEL ? t.substring(0, MAX_LABEL).trim() : t;
    }

    public Flow(String name, int color) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.name = name;
        this.color = Palette.shortIndex(color);
    }

    Flow look(String icon) {
        this.icon = IconSet.clean(icon);
        return this;
    }

    public String homeLabel() {
        String l = cleanLabel(label);
        if (!l.isEmpty()) return l;
        String n = name == null ? "" : name.trim();
        return n.isEmpty() ? "Shortcut" : n;
    }

    public Flow with(String src, Step... st) {
        this.src = src;
        if (src.equals("gen")) srcP = Engine.defaults(Engine.get("gen"), true);
        steps.addAll(Arrays.asList(st));
        return this;
    }

    Flow about(String text) {
        this.desc = text;
        return this;
    }

    Flow genSet(String kind, String count) {
        srcP.put("kind", kind);
        srcP.put("count", count);
        return this;
    }

    public int srcIndex() {
        return Arrays.asList(Engine.SRC).indexOf(src);
    }

    public String route() {
        StringBuilder r = new StringBuilder(Engine.SRC_TITLE[Math.max(0, srcIndex())]);
        for (Step s : steps) r.append(" \u2192 ").append(s.def().step);
        return r.toString();
    }

    public String validate() {
        boolean acted = false;
        for (Step s : steps) {
            if (s.isAction()) acted = true;
            else if (acted) return "Conversion steps must come before app actions";
        }
        for (int i = 0; i < steps.size() - 1; i++) {
            Step s = steps.get(i);
            if (Acts.launches(s.op)) return "\u201c" + s.def().step + "\u201d opens another app, so it must be the last step";
        }
        return null;
    }

    public List<Step> actions() {
        List<Step> r = new ArrayList<Step>();
        for (Step s : steps) if (s.isAction()) r.add(s);
        return r;
    }

    int conversions() {
        int n = 0;
        for (Step s : steps) if (!s.isAction()) n++;
        return n;
    }

    public Flow duplicate() {
        Flow f = new Flow(name + " copy", color);
        f.icon = icon;
        f.shape = shape;
        f.label = label;
        f.src = src;
        f.srcP = new LinkedHashMap<String, String>(srcP);
        for (Step s : steps) {
            Step c = new Step(s.op);
            c.p = new LinkedHashMap<String, String>(s.p);
            f.steps.add(c);
        }
        return f;
    }

    public boolean needsSecret(int i) {
        Step s = steps.get(i);
        return !s.isAction() && Engine.needsSecret(s.def(), s.p);
    }

    public Out run(byte[] input, String inName, String[] secrets, Codec.Prog pg) throws Engine.Fail {
        byte[] cur = input;
        String nm = inName == null || inName.isEmpty() ? "output" : inName;
        int conv = conversions();
        for (int i = 0; i < steps.size(); i++) {
            Step s = steps.get(i);
            if (s.isAction()) break;
            Engine.Def d = s.def();
            Map<String, String> p = new LinkedHashMap<String, String>(s.p);
            Engine.Param sp = d.secretParam();
            if (sp != null && secrets != null && i < secrets.length && secrets[i] != null) p.put(sp.key, secrets[i]);
            try {
                cur = Engine.run(s.op, p, cur, conv == 1 ? pg : null);
            } catch (Engine.Fail f) {
                throw new Engine.Fail("Step " + (i + 1) + ", " + d.step + ": " + f.getMessage());
            }
            nm = Engine.nextName(s.op, p, nm);
        }
        return new Out(cur, nm);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id).put("name", name).put("color", Palette.shortIndex(color)).put("src", src).put("srcP", new JSONObject(srcP));
        if (!icon.isEmpty()) o.put("icon", icon);
        if (shape != 0) o.put("shape", shape);
        if (!cleanLabel(label).isEmpty()) o.put("label", cleanLabel(label));
        JSONArray a = new JSONArray();
        for (Step s : steps) {
            Map<String, String> clean = new LinkedHashMap<String, String>(s.p);
            for (Engine.Param q : s.def().ps) if (q.secret) clean.remove(q.key);
            a.put(new JSONObject().put("op", s.op).put("p", new JSONObject(clean)));
        }
        o.put("steps", a);
        return o;
    }

    static Map<String, String> strings(JSONObject o) {
        Map<String, String> m = new LinkedHashMap<String, String>();
        if (o == null) return m;
        Iterator<String> it = o.keys();
        while (it.hasNext()) {
            String k = it.next();
            m.put(k, o.optString(k, ""));
        }
        return m;
    }

    public static Flow fromJson(JSONObject o) throws JSONException {
        Flow f = new Flow(o.getString("name"), o.optInt("color", 0));
        f.id = o.getString("id");
        f.icon = IconSet.clean(o.optString("icon", ""));
        f.shape = clampShape(o.optInt("shape", 0));
        f.label = cleanLabel(o.optString("label", ""));
        f.src = o.optString("src", "text");
        if (!Arrays.asList(Engine.SRC).contains(f.src)) f.src = "text";
        f.srcP = strings(o.optJSONObject("srcP"));
        JSONArray a = o.optJSONArray("steps");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject so = a.getJSONObject(i);
            String op = so.getString("op");
            boolean known = Acts.is(op);
            for (Engine.Def d : Engine.DEFS) if (d.id.equals(op) && Engine.stepAllowed(op)) known = true;
            if (!known) continue;
            Step s = new Step(op);
            s.p.putAll(strings(so.optJSONObject("p")));
            for (Engine.Param q : s.def().ps) if (q.secret) s.p.remove(q.key);
            f.steps.add(s);
        }
        return f;
    }

    public static Flow[] templates() {
        return new Flow[]{
            new Flow("Blank shortcut", 0).with("text").about("Start from scratch"),
            new Flow("File to Base64", 5).look("sc_cube").with("file", new Step("enc", "dir", "Encode", "fmt", "Base64")).about("Pick a file, get Base64"),
            new Flow("Base64 to File", 1).look("sc_layers").with("text", new Step("enc", "dir", "Decode", "fmt", "Base64")).about("Turn Base64 back into a file"),
            new Flow("Text to Base64", 2).look("sc_notebook").with("text", new Step("enc", "dir", "Encode", "fmt", "Base64")).about("Encode any text as Base64"),
            new Flow("Base64 to Text", 0).look("sc_puzzle").with("text", new Step("enc", "dir", "Decode", "fmt", "Base64")).about("Read Base64 as plain text"),
            new Flow("Hash a file", 3).look("sc_target").with("file", new Step("hash", "algo", "SHA-256")).about("SHA-256 of any file"),
            new Flow("Encrypt text", 6).look("sc_magnet").with("text", new Step("aes", "dir", "Encrypt"), new Step("enc", "dir", "Encode", "fmt", "Base64")).about("Lock text with a password"),
            new Flow("Decrypt text", 7).look("sc_bulb").with("text", new Step("enc", "dir", "Decode", "fmt", "Base64"), new Step("aes", "dir", "Decrypt")).about("Unlock text made above"),
            new Flow("Search the web", 9).look("sc_compass").with("text", new Step("search")).about("Search for any text"),
            new Flow("Strong password", 3).look("sc_gem").with("gen", new Step("copy")).genSet("Password", "20").about("Make a password and copy it"),
            new Flow("Clean up text", 8).look("sc_wand").with("clip", new Step("lines", "op", "Trim lines"), new Step("lines", "op", "Remove empty lines"), new Step("copy")).about("Trim, drop blanks, copy"),
            new Flow("Send as email", 1).look("sc_rocket").with("text", new Step("mail")).about("Start an email with text"),
            new Flow("Hash a file and copy", 3).look("sc_chip").with("file", new Step("hash", "algo", "SHA-256"), new Step("copy")).about("SHA-256 of a file, copied")};
    }

    static final String BACKUP = "shortcats-shortcuts";

    public static String exportAll(List<Flow> flows) throws JSONException {
        JSONArray a = new JSONArray();
        for (Flow f : flows) a.put(f.toJson());
        return new JSONObject().put("app", BACKUP).put("version", 1).put("shortcuts", a).toString(2);
    }

    public static List<Flow> importAll(String text, Set<String> taken) throws JSONException {
        JSONObject o = new JSONObject(text);
        if (!BACKUP.equals(o.optString("app"))) throw new JSONException("This is not a Shortcats backup");
        JSONArray a = o.optJSONArray("shortcuts");
        if (a == null) throw new JSONException("This backup has no shortcuts");
        Set<String> used = new HashSet<String>(taken);
        List<Flow> r = new ArrayList<Flow>();
        for (int i = 0; i < a.length(); i++) {
            try {
                Flow f = fromJson(a.getJSONObject(i));
                while (used.contains(f.id)) f.id = UUID.randomUUID().toString().substring(0, 8);
                used.add(f.id);
                r.add(f);
            } catch (JSONException e) {
            }
        }
        return r;
    }

    public static List<Flow> seed() {
        Flow[] t = templates();
        return new ArrayList<Flow>(Arrays.asList(t[8], t[9], t[10], t[6]));
    }
}

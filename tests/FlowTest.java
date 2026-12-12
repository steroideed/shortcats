package app.shortcats;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.JSONObject;

public class FlowTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static byte[] b(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    static String s(byte[] x) { return new String(x, StandardCharsets.UTF_8); }

    static Flow flow(String... ops) {
        Flow f = new Flow("t", 0).with("text");
        for (String o : ops) f.steps.add(new Flow.Step(o));
        return f;
    }

    public static void main(String[] args) throws Exception {
        eq("valid empty", null, flow().validate());
        eq("valid conversions", null, flow("hash", "enc").validate());
        eq("valid convert then copy", null, flow("hash", "copy").validate());
        eq("valid convert then launch", null, flow("hash", "share").validate());
        eq("valid copy then launch", null, flow("hash", "copy", "share").validate());
        eq("valid only action", null, flow("search").validate());
        eq("conversion after action", "Conversion steps must come before app actions", flow("copy", "hash").validate());
        eq("conversion after launch", "Conversion steps must come before app actions", flow("hash", "copy", "hash").validate());
        eq("launch not last", "\u201cShare\u201d opens another app, so it must be the last step", flow("share", "copy").validate());
        eq("two launches", "\u201cSearch\u201d opens another app, so it must be the last step", flow("search", "share").validate());
        eq("rule order", "Conversion steps must come before app actions", flow("share", "hash").validate());

        Flow r = flow("count", "copy", "share");
        r.steps.get(0).p.put("what", "Chars");
        Flow.Out o = r.run(b("hello"), null, null, null);
        eq("run stops at action", "5", s(o.data));
        eq("run actions list", 2, r.actions().size());
        eq("run actions order", "copy", r.actions().get(0).op);
        eq("run actions order 2", "share", r.actions().get(1).op);
        eq("action isAction", true, r.steps.get(1).isAction());
        eq("conversion isAction", false, r.steps.get(0).isAction());
        eq("run only actions passes input", "hello", s(flow("copy").run(b("hello"), null, null, null).data));
        try {
            Flow bad = flow("extract", "copy");
            bad.steps.get(0).p.put("what", "Links");
            bad.run(b("none"), null, null, null);
            eq("run error", "throw", "no throw");
        } catch (Engine.Fail e) {
            eq("run error text", "Step 1, Extract: Nothing found", e.getMessage());
        }

        eq("route actions", "Ask for text \u2192 Count \u2192 Copy \u2192 Share", r.route());
        eq("needsSecret action", false, flow("aes", "copy").needsSecret(1));
        eq("needsSecret aes", true, flow("aes", "copy").needsSecret(0));

        Flow js = flow("hash", "url", "mail");
        js.steps.get(1).p.put("tpl", "https://x.com/?q={input}");
        js.steps.get(2).p.put("to", "a@b.c");
        Flow back = Flow.fromJson(new JSONObject(js.toJson().toString()));
        eq("json actions route", js.route(), back.route());
        eq("json action params", "https://x.com/?q={input}", back.steps.get(1).p.get("tpl"));
        eq("json action params 2", "a@b.c", back.steps.get(2).p.get("to"));
        eq("json action kind", true, back.steps.get(2).isAction());

        Flow sec = flow("aes");
        sec.steps.get(0).p.put("pw", "hunter2");
        String saved = sec.toJson().toString();
        eq("save strips password", false, saved.contains("hunter2"));
        eq("save strips key", false, saved.contains("\"pw\""));
        JSONObject old = new JSONObject("{\"id\":\"x\",\"name\":\"n\",\"steps\":[{\"op\":\"aes\",\"p\":{\"dir\":\"Encrypt\",\"pw\":\"hunter2\"}}]}");
        Flow loaded = Flow.fromJson(old);
        eq("load strips password", "", Engine.val(loaded.steps.get(0).def(), loaded.steps.get(0).p, "pw"));
        eq("load keeps other params", "Encrypt", loaded.steps.get(0).p.get("dir"));
        eq("load unknown op dropped", 0, Flow.fromJson(new JSONObject("{\"id\":\"x\",\"name\":\"n\",\"steps\":[{\"op\":\"nope\"}]}")).steps.size());
        eq("load gen op dropped", 0, Flow.fromJson(new JSONObject("{\"id\":\"x\",\"name\":\"n\",\"steps\":[{\"op\":\"gen\"}]}")).steps.size());
        for (Engine.Def d : Engine.DEFS) {
            if (!Engine.shortcutable(d)) continue;
            Flow made = new Flow(d.title, 0).with("text", new Flow.Step(d.id));
            eq("menu shortcut keeps its step: " + d.id, 1, Flow.fromJson(new JSONObject(made.toJson().toString())).steps.size());
        }
        eq("load action kept", 1, Flow.fromJson(new JSONObject("{\"id\":\"x\",\"name\":\"n\",\"steps\":[{\"op\":\"copy\"}]}")).steps.size());

        Flow src = new Flow("Mine", 4).with("gen", new Flow.Step("hash", "algo", "MD5"), new Flow.Step("copy"));
        Flow dup = src.duplicate();
        eq("dup name", "Mine copy", dup.name);
        eq("dup id differs", true, !dup.id.equals(src.id));
        eq("dup color", 4, dup.color);
        eq("dup source", "gen", dup.src);
        eq("dup source params", src.srcP, dup.srcP);
        eq("dup steps", 2, dup.steps.size());
        eq("dup step params", "MD5", dup.steps.get(0).p.get("algo"));
        dup.steps.get(0).p.put("algo", "SHA-1");
        dup.srcP.put("kind", "Password");
        eq("dup deep steps", "MD5", src.steps.get(0).p.get("algo"));
        eq("dup deep source", "UUID v4", src.srcP.get("kind"));
        dup.steps.add(new Flow.Step("share"));
        eq("dup deep list", 2, src.steps.size());

        Flow[] t = Flow.templates();
        eq("template count", 13, t.length);
        String[] names = {"Blank shortcut", "File to Base64", "Base64 to File", "Text to Base64", "Base64 to Text", "Hash a file", "Encrypt text", "Decrypt text", "Search the web", "Strong password", "Clean up text", "Send as email", "Hash a file and copy"};
        for (int i = 0; i < t.length; i++) {
            eq("template name " + i, names[i], t[i].name);
            eq("template valid " + i, null, t[i].validate());
            for (Flow.Step st : t[i].steps) eq("template step resolves " + i + " " + st.op, true, st.def() != null);
            Flow rt = Flow.fromJson(new JSONObject(t[i].toJson().toString()));
            eq("template round trip " + i, t[i].route(), rt.route());
        }
        eq("template search", "search", t[8].steps.get(0).op);
        eq("template password source", "gen", t[9].src);
        eq("template password kind", "Password", t[9].srcP.get("kind"));
        eq("template password count", "20", t[9].srcP.get("count"));
        eq("template password out length", 20, s(Engine.run("gen", t[9].srcP, new byte[0], null)).length());
        eq("template cleanup source", "clip", t[10].src);
        eq("template cleanup result", "a\nb", s(t[10].run(b("  a  \n\n  b \n"), null, null, null).data));
        eq("template mail", "mail", t[11].steps.get(0).op);
        eq("template hash copy", "SHA-256", t[12].steps.get(0).p.get("algo"));
        eq("template hash copy run", Codec.hex(java.security.MessageDigest.getInstance("SHA-256").digest(b("x"))), s(t[12].run(b("x"), null, null, null).data));

        List<Flow> seed = Flow.seed();
        eq("seed size", 4, seed.size());
        eq("seed 0", "Search the web", seed.get(0).name);
        eq("seed 1", "Strong password", seed.get(1).name);
        eq("seed 2", "Clean up text", seed.get(2).name);
        eq("seed 3", "Encrypt text", seed.get(3).name);

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

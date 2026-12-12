package app.shortcats;

import java.util.ArrayList;
import java.util.List;

final class Cat {
    static final String[] TOOLS = {"Encoding", "Hashing", "Cryptography", "Text", "Data", "QR Codes"};
    static final String[] TOOL_ICONS = {"ic_code", "ic_hash", "ic_lock", "ic_text", "ic_database", "ic_qr"};
    static final String[] TOOL_SUB = {"Base64, Hex, Zip", "Digests and passwords", "Keys and encryption", "Clean up and count", "JSON, JWT, time", "Make and scan codes"};

    static final String APPS = "Apps", OTHER = "Other";
    static final String[] FLOWS = {"Encoding", "Hashing", "Cryptography", "Text", "Data", "QR Codes", APPS, OTHER};

    static final String[] RANK = {"Cryptography", "Hashing", "Data", "QR Codes", "Text", "Encoding"};

    static String ofTool(String id) {
        switch (id) {
            case "enc": case "zip": return "Encoding";
            case "hash": case "pwhash": return "Hashing";
            case "aes": case "kdf": case "ecdsa": case "gen": return "Cryptography";
            case "json": case "jsoncmp": case "jwt": case "time": return "Data";
            case "qr": return "QR Codes";
            case "case": case "replace": case "lines": case "wrap": case "count": case "extract": return "Text";
            default: return null;
        }
    }

    static int rank(String cat) {
        for (int i = 0; i < RANK.length; i++) if (RANK[i].equals(cat)) return i;
        return RANK.length;
    }

    static int toolIndex(String cat) {
        for (int i = 0; i < TOOLS.length; i++) if (TOOLS[i].equals(cat)) return i;
        return -1;
    }

    static String icon(String cat) {
        int i = toolIndex(cat);
        if (i >= 0) return TOOL_ICONS[i];
        return APPS.equals(cat) ? "ic_share" : "ic_bolt";
    }

    static String iconOf(Flow f) { return IconSet.resolve(f.icon, icon(ofFlow(f))); }

    static String listIcon(Flow f) { return iconOf(f); }

    static List<Engine.Def> tools(String cat) {
        List<Engine.Def> r = new ArrayList<Engine.Def>();
        for (Engine.Def d : Engine.DEFS) if (cat.equals(ofTool(d.id))) r.add(d);
        return r;
    }

    static String ofFlow(Flow f) {
        String best = null;
        for (Flow.Step s : f.steps) {
            if (s.isAction()) continue;
            String c = ofTool(s.op);
            if (c != null && (best == null || rank(c) < rank(best))) best = c;
        }
        if (best != null) return best;
        if (f.src.equals("gen")) return "Cryptography";
        return f.steps.isEmpty() ? OTHER : APPS;
    }

    static List<String> folders(List<Flow> flows) {
        List<String> r = new ArrayList<String>();
        for (String c : FLOWS) {
            for (Flow f : flows) {
                if (ofFlow(f).equals(c)) {
                    r.add(c);
                    break;
                }
            }
        }
        return r;
    }

    static int count(List<Flow> flows, String cat) {
        int n = 0;
        for (Flow f : flows) if (ofFlow(f).equals(cat)) n++;
        return n;
    }
}

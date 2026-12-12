package app.shortcats;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class WiringTest {
    static int ok, bad;
    static void yes(String name, boolean v) {
        if (v) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name);
        }
    }
    static List<String> lines(String file) throws Exception {
        return Arrays.asList(new String(Files.readAllBytes(new File("src/app/shortcats/" + file).toPath()), StandardCharsets.UTF_8).split("\n"));
    }
    public static void main(String[] a) throws Exception {
        List<String> writers = new ArrayList<String>();
        File[] all = new File("src/app/shortcats").listFiles();
        yes("the sources were found (run from the project root)", all != null && all.length > 0);
        for (File f : all) {
            if (!f.getName().endsWith(".java")) continue;
            for (String l : lines(f.getName())) {
                if (l.contains("store.put(") || l.contains("store.save(")) writers.add(f.getName() + ": " + l.trim());
            }
        }
        int sink = 0, clone = 0, restore = 0, other = 0;
        for (String w : writers) {
            if (w.equals("MainActivity.java: public void put(Flow f) { store.put(f); }")) sink++;
            else if (w.equals("MainActivity.java: store.put(f.duplicate());")) clone++;
            else if (w.equals("Screens.java: for (Flow f : in) a.store.put(f);")) restore++;
            else if (w.equals("Screens.java: a.store.save(flows);")) other++;
            else System.out.println("  unexpected store write: " + w);
        }
        yes("exactly one write goes through the drafts sink", sink == 1);
        yes("Clone writes (explicit)", clone == 1);
        yes("a backup restore writes (explicit)", restore == 1);
        yes("reordering writes the list already on Home", other == 1);
        yes("no other write to the store: a new shortcut is not stored when it is opened", writers.size() == sink + clone + restore + other);
        boolean page = false, look = false;
        for (String l : lines("FlowPage.java")) if (l.contains("void save()") && l.contains("a.persist(f)")) page = true;
        for (String l : lines("Look.java")) if (l.contains("a.persist(f);")) look = true;
        yes("FlowPage autosave goes through persist", page);
        yes("the icon and colour sheet goes through persist", look);
        int connectors = 0;
        for (String l : lines("FlowPage.java")) {
            if (l.contains("addView(connector()")) {
                connectors++;
                yes("connector is added full width: " + l.trim(), l.contains("ui.lp(Ui.MATCH, Ui.WRAP)"));
            }
        }
        yes("both connectors are checked", connectors == 2);

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

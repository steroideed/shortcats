package app.shortcats;

import java.util.HashMap;
import java.util.Map;

public class ListIconTest {
    static int ok, bad;

    static void yes(String name, boolean v) {
        if (v) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name);
        }
    }

    public static void main(String[] a) {
        Flow[] ts = Flow.templates();
        Map<String, String> seen = new HashMap<String, String>();
        for (int i = 0; i < ts.length; i++) {
            Flow t = ts[i];
            String icon = Cat.listIcon(t);
            yes("'" + t.name + "' shows what it will wear once made", icon.equals(Cat.iconOf(t)));
            String other = seen.put(icon, t.name);
            yes("'" + t.name + "' does not look like '" + other + "' (" + icon + ")", other == null);
            if (i > 0) yes("'" + t.name + "' has a known icon of its own", IconSet.valid(t.icon));
        }
        yes("all " + ts.length + " templates are told apart", seen.size() == ts.length);

        Flow x = new Flow("x", 0).look("sc_cube").with("text");
        Flow y = new Flow("y", 0).look("sc_gem").with("text");
        yes("same source, different icons", !Cat.listIcon(x).equals(Cat.listIcon(y)));
        yes("the chosen icon is used", "sc_cube".equals(Cat.listIcon(x)));

        Flow z = new Flow("z", 0).with("text", new Flow.Step("hash", "algo", "SHA-256"));
        yes("automatic = the category icon", Cat.icon("Hashing").equals(Cat.listIcon(z)));

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

package app.shortcats;

public class RunGateTest {
    static int ok, bad;

    static void yes(String name, boolean v) {
        if (v) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name);
        }
    }

    public static void main(String[] a) {
        RunGate<String> g = new RunGate<String>();

        yes("no focus yet: not run now", g.offer("a", false) == null);
        yes("still waiting", g.waiting());
        yes("focus lost does nothing", g.focus(false) == null);
        yes("focus gained: the waiting run is released", "a".equals(g.focus(true)));
        yes("released only once", g.focus(true) == null);
        yes("nothing left waiting", !g.waiting());

        yes("with focus: run now", "b".equals(g.offer("b", true)));
        yes("and nothing is kept", !g.waiting() && g.focus(true) == null);

        g.offer("c", false);
        g.offer("d", false);
        yes("newest wins", "d".equals(g.focus(true)));
        yes("the older one is gone", g.focus(true) == null);

        g.offer("e", false);
        g.clear();
        yes("cleared run never starts", g.focus(true) == null);

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

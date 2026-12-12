package app.shortcats;

import java.util.*;

public class OrderTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    static List<String> l(String s) {
        return new ArrayList<String>(Arrays.asList(s.split("")));
    }

    static String j(List<String> x) {
        StringBuilder r = new StringBuilder();
        for (String s : x) r.append(s);
        return r.toString();
    }

    public static void main(String[] a) {
        List<String> x = l("abcde");
        Order.move(x, 0, 4);
        eq("move first to last", "bcdea", j(x));
        x = l("abcde");
        Order.move(x, 4, 0);
        eq("move last to first", "eabcd", j(x));
        x = l("abcde");
        Order.move(x, 1, 3);
        eq("move forward", "acdbe", j(x));
        x = l("abcde");
        Order.move(x, 3, 1);
        eq("move back", "adbce", j(x));
        x = l("abcde");
        Order.move(x, 2, 2);
        eq("move same", "abcde", j(x));
        x = l("abcde");
        Order.move(x, -1, 2);
        eq("move bad from", "abcde", j(x));
        Order.move(x, 1, 9);
        eq("move bad to", "abcde", j(x));
        x = l("a");
        Order.move(x, 0, 0);
        eq("move single", "a", j(x));

        eq("pos same", "[0, 1, 2, 3]", Arrays.toString(Order.positions(4, 2, 2)));
        eq("pos forward", "[0, 2, 1, 3]", Arrays.toString(Order.positions(4, 1, 2)));
        eq("pos forward last", "[3, 0, 1, 2]", Arrays.toString(Order.positions(4, 0, 3)));
        eq("pos back", "[1, 2, 3, 0]", Arrays.toString(Order.positions(4, 3, 0)));
        eq("pos back middle", "[0, 2, 1, 3]", Arrays.toString(Order.positions(4, 2, 1)));
        for (int n = 1; n <= 7; n++) {
            for (int f = 0; f < n; f++) {
                for (int t = 0; t < n; t++) {
                    int[] p = Order.positions(n, f, t);
                    List<Integer> items = new ArrayList<Integer>();
                    for (int i = 0; i < n; i++) items.add(i);
                    Order.move(items, f, t);
                    boolean same = p[f] == t;
                    for (int i = 0; i < n; i++) if (items.get(p[i]) != i) same = false;
                    eq("pos matches move " + n + " " + f + " " + t, true, same);
                }
            }
        }

        float[] cx = {50, 150, 50, 150}, cy = {50, 50, 150, 150};
        eq("near first", 0, Order.nearest(cx, cy, 40, 60));
        eq("near second", 1, Order.nearest(cx, cy, 160, 20));
        eq("near third", 2, Order.nearest(cx, cy, 10, 200));
        eq("near fourth", 3, Order.nearest(cx, cy, 500, 500));
        eq("near far left", 0, Order.nearest(cx, cy, -300, -300));
        eq("near single", 0, Order.nearest(new float[]{5}, new float[]{5}, 99, 99));

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

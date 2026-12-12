package app.shortcats;

import java.util.Objects;

public class SwipeTest {
    static int ok, bad;

    static void eq(String name, Object want, Object got) {
        if (Objects.equals(want, got)) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name + "\n  want: " + want + "\n  got:  " + got);
        }
    }

    public static void main(String[] args) {
        eq("dismiss past third", true, Swipe.dismiss(301f, 0f, 900f, 2f));
        eq("dismiss exactly third", false, Swipe.dismiss(300f, 0f, 900f, 2f));
        eq("dismiss just under third", false, Swipe.dismiss(299f, 0f, 900f, 2f));
        eq("dismiss zero", false, Swipe.dismiss(0f, 0f, 900f, 2f));
        eq("dismiss negative", false, Swipe.dismiss(-50f, 0f, 900f, 2f));
        eq("dismiss negative fast up", false, Swipe.dismiss(-50f, 5000f, 900f, 2f));
        eq("dismiss fast fling small distance", true, Swipe.dismiss(20f, 2900f, 900f, 2f));
        eq("dismiss fling at threshold", false, Swipe.dismiss(20f, 2800f, 900f, 2f));
        eq("dismiss fling below threshold", false, Swipe.dismiss(20f, 2000f, 900f, 2f));
        eq("dismiss fling density 1", true, Swipe.dismiss(10f, 1401f, 900f, 1f));
        eq("dismiss fling density 3", false, Swipe.dismiss(10f, 4000f, 900f, 3f));
        eq("dismiss fling needs positive distance", false, Swipe.dismiss(0f, 5000f, 900f, 2f));
        eq("dismiss slow long drag", true, Swipe.dismiss(500f, 10f, 900f, 2f));
        eq("dismiss slow short drag", false, Swipe.dismiss(100f, 10f, 900f, 2f));
        eq("dismiss zero height", true, Swipe.dismiss(1f, 0f, 0f, 2f));
        eq("dismiss zero height zero drag", false, Swipe.dismiss(0f, 0f, 0f, 2f));
        eq("progress half", 0.5f, Swipe.progress(450f, 900f));
        eq("progress zero", 0f, Swipe.progress(0f, 900f));
        eq("progress full", 1f, Swipe.progress(900f, 900f));
        eq("progress over", 1f, Swipe.progress(1800f, 900f));
        eq("progress negative", 0f, Swipe.progress(-10f, 900f));
        eq("progress zero height", 0f, Swipe.progress(100f, 0f));
        eq("progress negative height", 0f, Swipe.progress(100f, -5f));
        eq("resist negative", 0f, Swipe.resist(-30f));
        eq("resist zero", 0f, Swipe.resist(0f));
        eq("resist positive", 42f, Swipe.resist(42f));
        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

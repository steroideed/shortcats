package app.shortcats;

import java.util.ArrayList;
import java.util.List;

public class DraftTest {
    static int ok, bad;
    static void yes(String name, boolean v) {
        if (v) ok++;
        else {
            bad++;
            System.out.println("FAIL " + name);
        }
    }
    static final class Home implements Drafts.Sink {
        final List<Flow> list = new ArrayList<Flow>();
        int writes;
        public void put(Flow f) {
            writes++;
            for (int i = 0; i < list.size(); i++) {
                if (list.get(i).id.equals(f.id)) {
                    list.set(i, f);
                    return;
                }
            }
            list.add(f);
        }
        boolean has(Flow f) {
            for (Flow x : list) if (x.id.equals(f.id)) return true;
            return false;
        }
    }
    public static void main(String[] a) {
        Drafts d = new Drafts();
        Home home = new Home();
        Flow t = Flow.templates()[3];
        d.begin(t);
        yes("it is a draft", d.isDraft(t.id));
        d.persist(t, home);
        t.name = "Renamed";
        d.persist(t, home);
        d.persist(t, home);
        yes("autosave does not put a draft on Home", !home.has(t) && home.list.isEmpty());
        yes("and writes nothing at all", home.writes == 0);
        d.persist(t, home);
        d.persist(t, home);
        yes("a late autosave after leaving does not resurrect it", !home.has(t) && home.writes == 0);
        yes("it is still a draft: only Save promotes", d.isDraft(t.id));
        Flow u = Flow.templates()[4];
        d.begin(u);
        d.persist(u, home);
        yes("still hidden before Save", !home.has(u));
        d.save(u, home);
        yes("Save puts it on Home", home.has(u) && home.list.size() == 1);
        yes("after Save it is not a draft", !d.isDraft(u.id));
        u.name = "Changed after save";
        d.persist(u, home);
        yes("later edits are saved", home.list.size() == 1 && "Changed after save".equals(home.list.get(0).name));
        d.save(u, home);
        yes("saving twice does not duplicate it", home.list.size() == 1);
        Flow blank = Flow.templates()[0];
        blank.name = "Untitled shortcut";
        d.begin(blank);
        yes("the blank template has no steps (the case that used to be deleted on Save)", blank.steps.isEmpty());
        d.save(blank, home);
        yes("a saved blank shortcut is kept", home.has(blank) && home.list.size() == 2);
        Flow e = new Flow("Mine", 2);
        yes("an existing shortcut is not a draft", !d.isDraft(e.id));
        d.persist(e, home);
        yes("an existing shortcut autosaves", home.has(e));
        Flow p = Flow.templates()[5], q = Flow.templates()[6];
        d.begin(p);
        d.begin(q);
        d.save(p, home);
        yes("saving one leaves the other a draft", home.has(p) && d.isDraft(q.id) && !home.has(q));
        d.persist(q, home);
        yes("the other stays hidden", !home.has(q));
        Flow[] one = Flow.templates(), two = Flow.templates();
        yes("opening a template twice never shares an id", !one[3].id.equals(two[3].id));
        yes("an unknown id is not a draft", !d.isDraft("nothing"));

        System.out.println(ok + " passed, " + bad + " failed");
        if (bad > 0) System.exit(1);
    }
}

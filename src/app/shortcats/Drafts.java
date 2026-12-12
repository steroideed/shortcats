package app.shortcats;

import java.util.HashSet;
import java.util.Set;

final class Drafts {
    interface Sink { void put(Flow f); }
    private final Set<String> ids = new HashSet<String>();
    void begin(Flow f) { ids.add(f.id); }
    boolean isDraft(String id) { return ids.contains(id); }
    void persist(Flow f, Sink s) {
        if (!ids.contains(f.id)) s.put(f);
    }

    void save(Flow f, Sink s) {
        ids.remove(f.id);
        s.put(f);
    }
}

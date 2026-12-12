package app.shortcats;

final class RunGate<T> {
    private T waiting;
    synchronized T offer(T item, boolean hasFocus) {
        if (hasFocus) {
            waiting = null;
            return item;
        }
        waiting = item;
        return null;
    }
    synchronized T focus(boolean has) {
        if (!has) return null;
        T r = waiting;
        waiting = null;
        return r;
    }
    synchronized boolean waiting() { return waiting != null; }
    synchronized void clear() { waiting = null; }
}

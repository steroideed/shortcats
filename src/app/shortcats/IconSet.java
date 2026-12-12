package app.shortcats;

final class IconSet {
    static final String AUTO = "";
    static final String FALLBACK = "ic_bolt";
    static int count() { return IconData.SET.length; }
    static String key(int i) { return IconData.SET[i][0]; }

    static String name(int i) { return IconData.SET[i][1]; }

    static int indexOf(String key) {
        if (key == null) return -1;
        for (int i = 0; i < IconData.SET.length; i++) if (IconData.SET[i][0].equals(key)) return i;
        return -1;
    }
    static boolean valid(String key) { return indexOf(key) >= 0; }
    static String clean(String key) { return valid(key) ? key : AUTO; }

    static String resolve(String key, String auto) { return valid(key) ? key : auto; }
    static String nameOf(String key) {
        int i = indexOf(key);
        return i < 0 ? "Automatic" : name(i);
    }
}

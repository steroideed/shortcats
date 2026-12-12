package app.shortcats;

final class Palette {
    static final int BG = 0, SURF = 1, RAISED = 2, LINE = 3, TEXT = 4, MUTED = 5, HINT = 6, DANGER = 7;

    static final int[] DARK = {0xFF0A0E11, 0xFF16191E, 0xFF20242A, 0xFF2A2F35, 0xFFF7F8F8, 0xFF9AA2AA, 0xFF646C74, 0xFFFF6B6B};
    static final int[] LIGHT = {0xFFF3F5F0, 0xFFFFFFFF, 0xFFE9ECE4, 0xFFD9DED2, 0xFF12161A, 0xFF5F676E, 0xFF98A0A6, 0xFFD93F3F};

    static final String[] ACCENT_NAMES = {"Lime", "Graphite", "Blue", "Purple", "Pink", "Orange", "Multicolor"};
    static final int ACCENTS = ACCENT_NAMES.length;
    static final int MULTI = 6;
    static final int LIME = 0xFFB2EA36;
    static final int NEAR_BLACK = 0xFF0B0F08;

    static final int[] SHORT = {0xFF8B6CFF, 0xFF3B82F6, 0xFF2DD4BF, 0xFF5ED38F, 0xFFFFB020, 0xFFFF8A4C, 0xFFFF4D6D, 0xFFFF4F9A, 0xFF8FA3BF, 0xFF22C7E6,
        0xFFB2EA36, 0xFF4F46E5, 0xFFD9A066, 0xFF2B323A, 0xFFF2F0E6, 0xFFB0305C};
    static final String[] SHORT_NAMES = {"Violet", "Blue", "Teal", "Green", "Amber", "Orange", "Red", "Pink", "Slate", "Cyan",
        "Lime", "Indigo", "Sand", "Graphite", "Paper", "Wine"};
    static final int BASE = 10;
    static int shortIndex(int i) {
        int m = i % SHORT.length;
        return m < 0 ? m + SHORT.length : m;
    }
    static int shortColor(int i) { return SHORT[shortIndex(i)]; }
    static float contrast(int a, int b) {
        float x = relLum(a), y = relLum(b);
        return (Math.max(x, y) + 0.05f) / (Math.min(x, y) + 0.05f);
    }
    static float relLum(int c) {
        float[] ch = {((c >> 16) & 255) / 255f, ((c >> 8) & 255) / 255f, (c & 255) / 255f};
        for (int i = 0; i < 3; i++) ch[i] = ch[i] <= 0.03928f ? ch[i] / 12.92f : (float) Math.pow((ch[i] + 0.055f) / 1.055f, 2.4);
        return 0.2126f * ch[0] + 0.7152f * ch[1] + 0.0722f * ch[2];
    }
    static int[] tokens(boolean light) { return light ? LIGHT : DARK; }
    static boolean multi(int i) { return clamp(i) == MULTI; }

    static int clamp(int i) { return i < 0 || i >= ACCENTS ? 0 : i; }

    static int accent(int i, boolean light) {
        switch (clamp(i)) {
            case 1: return light ? 0xFF1B1F23 : 0xFFECEFF1;
            case 2: return 0xFF2F7BFF;
            case 3: return 0xFF7B5CFF;
            case 4: return 0xFFF2509B;
            case 5: return 0xFFFF7A2E;
            default: return LIME;
        }
    }
    static int swatch(int i) { return clamp(i) == 1 ? 0xFF1C1F22 : accent(i, false); }
    static float lum(int c) {
        return (0.299f * ((c >> 16) & 255) + 0.587f * ((c >> 8) & 255) + 0.114f * (c & 255)) / 255f;
    }

    static int on(int fill) { return lum(fill) > 0.55f ? NEAR_BLACK : 0xFFFFFFFF; }
    static int mix(int a, int b, float t) {
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }
    static int fg(int accent, boolean light) {
        if (!light || lum(accent) < 0.5f) return accent;
        return mix(accent, 0xFF000000, 0.45f);
    }
    static int wash(int accent, int bg, float t) { return mix(bg, accent, t); }
}

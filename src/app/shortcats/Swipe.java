package app.shortcats;

final class Swipe {
    static boolean dismiss(float dy, float vy, float height, float density) {
        if (dy > height / 3f) return true;
        return dy > 0 && vy > 1400f * density;
    }

    static float progress(float dy, float height) {
        if (height <= 0) return 0f;
        float p = dy / height;
        return p < 0f ? 0f : p > 1f ? 1f : p;
    }

    static float resist(float dy) {
        return dy <= 0 ? 0f : dy;
    }
}

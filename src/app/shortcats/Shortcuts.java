package app.shortcats;

import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Icon;
import android.os.Build;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class Shortcuts {
    static final String PREFIX = "flow-";
    static final String MANAGER = "android.content.pm.ShortcutManager";
    static final String INFO = "android.content.pm.ShortcutInfo";
    static final int DYNAMIC = 4;

    static Object manager(Context c) {
        return c.getSystemService("shortcut");
    }

    static boolean supported(Context c) {
        try {
            if (Build.VERSION.SDK_INT < 26) return false;
            Object m = manager(c);
            if (m == null) return false;
            return (Boolean) Class.forName(MANAGER).getMethod("isRequestPinShortcutSupported").invoke(m);
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean pin(Context c, Flow f) {
        try {
            Object m = manager(c);
            if (m == null) return false;
            Object i = info(c, f);
            return (Boolean) Class.forName(MANAGER).getMethod("requestPinShortcut", Class.forName(INFO), IntentSender.class).invoke(m, i, null);
        } catch (Throwable t) {
            return false;
        }
    }

    static void publish(Context c, List<Flow> flows) {
        try {
            if (Build.VERSION.SDK_INT < 25) return;
            Object m = manager(c);
            if (m == null) return;
            Class<?> mc = Class.forName(MANAGER);
            List<Object> dyn = new ArrayList<Object>();
            for (int k = 0; k < flows.size() && k < DYNAMIC; k++) dyn.add(info(c, flows.get(k)));
            mc.getMethod("setDynamicShortcuts", List.class).invoke(m, dyn);
            List<?> pinned = (List<?>) mc.getMethod("getPinnedShortcuts").invoke(m);
            Class<?> ic = Class.forName(INFO);
            List<Object> upd = new ArrayList<Object>();
            for (Object p : pinned) {
                String id = (String) ic.getMethod("getId").invoke(p);
                for (Flow f : flows) if ((PREFIX + f.id).equals(id)) upd.add(info(c, f));
            }
            if (!upd.isEmpty()) mc.getMethod("updateShortcuts", List.class).invoke(m, upd);
        } catch (Throwable t) {
        }
    }

    static void disable(Context c, String flowId) {
        if (Build.VERSION.SDK_INT < 25) return;
        Object m = manager(c);
        if (m == null) return;
        List<String> ids = Collections.singletonList(PREFIX + flowId);
        try {
            Class.forName(MANAGER).getMethod("disableShortcuts", List.class, CharSequence.class).invoke(m, ids, "This shortcut was deleted");
        } catch (Throwable t) {
        }
        try {
            Class.forName(MANAGER).getMethod("removeDynamicShortcuts", List.class).invoke(m, ids);
        } catch (Throwable t) {
        }
    }

    static Object info(Context c, Flow f) throws Exception {
        Class<?> bc = Class.forName(INFO + "$Builder");
        Object b = bc.getConstructor(Context.class, String.class).newInstance(c, PREFIX + f.id);
        String name = f.name == null || f.name.trim().isEmpty() ? "Shortcut" : f.name.trim();
        String shortName = f.homeLabel();
        bc.getMethod("setShortLabel", CharSequence.class).invoke(b, shortName);
        bc.getMethod("setLongLabel", CharSequence.class).invoke(b, name);
        bc.getMethod("setIcon", Icon.class).invoke(b, icon(c, f));
        bc.getMethod("setIntent", Intent.class).invoke(b, runIntent(c, f));
        return bc.getMethod("build").invoke(b);
    }

    static Intent runIntent(Context c, Flow f) {
        String token = new Store(c.getSharedPreferences("s", 0)).token();
        return new Intent(c, MainActivity.class).setAction(MainActivity.ACT_RUN).putExtra("id", f.id).putExtra("t", token);
    }

    static Bitmap bitmap(Context c, Flow f, int s) {
        Bitmap bm = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bm);
        int fill = Palette.shortColor(f.color);
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(s * Flow.cornerFactor(f.shape));
        g.setBounds(0, 0, s, s);
        g.draw(cv);
        int id = new Ui(c).drawable(Cat.iconOf(f));
        Drawable d = c.getResources().getDrawable(id).mutate();
        d.setColorFilter(Palette.on(fill), PorterDuff.Mode.SRC_IN);
        int pad = Math.round(s * 0.25f);
        d.setBounds(pad, pad, s - pad, s - pad);
        d.draw(cv);
        return bm;
    }

    static Icon icon(Context c, Flow f) { return Icon.createWithBitmap(bitmap(c, f, 192)); }
}

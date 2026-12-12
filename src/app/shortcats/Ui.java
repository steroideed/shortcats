package app.shortcats;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
    static final int MATCH = -1, WRAP = -2;
    static int BG, SURF, RAISED, LINE, TEXT, MUTED, HINT, DANGER;
    static int ACCENT, ONACC, FG, RIPPLE;
    static boolean LIGHT, MULTI;
    static final int[] FLAT = Palette.SHORT;

    static {
        theme(false, 0);
    }

    static void theme(boolean light, int accent) {
        int[] k = Palette.tokens(light);
        LIGHT = light;
        MULTI = Palette.multi(accent);
        BG = k[Palette.BG];
        SURF = k[Palette.SURF];
        RAISED = k[Palette.RAISED];
        LINE = k[Palette.LINE];
        TEXT = k[Palette.TEXT];
        MUTED = k[Palette.MUTED];
        HINT = k[Palette.HINT];
        DANGER = k[Palette.DANGER];
        ACCENT = Palette.accent(accent, light);
        ONACC = Palette.on(ACCENT);
        FG = Palette.fg(ACCENT, light);
        RIPPLE = light ? 0x22000000 : 0x30FFFFFF;
    }

    interface Pick { void on(int i); }

    interface TextIn { void on(String s); }

    static final class Seg {
        final LinearLayout view;
        final TextView[] items;
        int sel;

        Seg(LinearLayout view, TextView[] items, int sel) {
            this.view = view;
            this.items = items;
            this.sel = sel;
        }
    }

    static final class Drop {
        final LinearLayout view;
        final TextView val;

        Drop(LinearLayout view, TextView val) {
            this.view = view;
            this.val = val;
        }
    }

    final Context c;
    final float d;

    Ui(Context c) {
        this.c = c;
        this.d = c.getResources().getDisplayMetrics().density;
    }

    int dp(float v) { return Math.round(v * d); }

    LinearLayout.LayoutParams lp(int w, int h, float wt, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w > 0 ? dp(w) : w, h > 0 ? dp(h) : h, wt);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    LinearLayout.LayoutParams lp(int w, int h) { return lp(w, h, 0, 0, 0, 0, 0); }

    LinearLayout.LayoutParams lpm(int w, int h, int l, int t, int r, int b) { return lp(w, h, 0, l, t, r, b); }

    GradientDrawable box(int fill, int stroke, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        if (stroke != 0) g.setStroke(dp(1), stroke);
        g.setCornerRadius(dp(r));
        return g;
    }

    Drawable ripple(Drawable content, float r) {
        return new RippleDrawable(ColorStateList.valueOf(RIPPLE), content, box(0xFFFFFFFF, 0, r));
    }

    Drawable pressable(int fill, int stroke, float r) { return ripple(box(fill, stroke, r), r); }

    TextView text(String s, float sp, int color, int style) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        v.setIncludeFontPadding(false);
        if (style == 1) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        else if (style == 2) v.setTypeface(Typeface.DEFAULT_BOLD);
        return v;
    }

    TextView label(String s) {
        TextView v = text(s.toUpperCase(java.util.Locale.ROOT), 11.5f, MUTED, 1);
        v.setLetterSpacing(0.08f);
        return v;
    }

    private static final java.util.Map<String, Integer> RES = new java.util.HashMap<String, Integer>();

    int drawable(String name) {
        Integer id = RES.get(name);
        if (id == null) {
            int r = name == null ? 0 : c.getResources().getIdentifier(name, "drawable", c.getPackageName());
            if (r == 0) r = c.getResources().getIdentifier(IconSet.FALLBACK, "drawable", c.getPackageName());
            id = r;
            RES.put(name == null ? "" : name, id);
        }
        return id;
    }

    ImageView icon(String name, int color, int size) {
        ImageView v = new ImageView(c);
        v.setImageResource(drawable(name));
        v.setColorFilter(color);
        v.setLayoutParams(lp(size, size));
        return v;
    }

    void longPress(View v, final Runnable r) {
        v.setOnLongClickListener(new View.OnLongClickListener() {
            public boolean onLongClick(View x) {
                r.run();
                return true;
            }
        });
    }

    void pressable(View v) {
        v.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View x, android.view.MotionEvent e) {
                int act = e.getActionMasked();
                if (act == android.view.MotionEvent.ACTION_DOWN) x.animate().scaleX(0.97f).scaleY(0.97f).setDuration(80).start();
                else if (act == android.view.MotionEvent.ACTION_UP || act == android.view.MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setDuration(80).start();
                return false;
            }
        });
    }

    void tap(View v, final Runnable r) {
        v.setOnClickListener(new View.OnClickListener() {
            public void onClick(View x) { r.run(); }
        });
    }

    LinearLayout vbox() {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    LinearLayout hbox() {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    LinearLayout card() {
        LinearLayout l = vbox();
        l.setBackground(box(SURF, 0, 20));
        l.setPadding(dp(16), dp(14), dp(16), dp(16));
        return l;
    }

    ImageView iconButton(String name, int color) {
        ImageView v = icon(name, color, 24);
        v.setLayoutParams(lp(44, 44));
        v.setPadding(dp(10), dp(10), dp(10), dp(10));
        v.setBackground(ripple(new ColorDrawable(0), 22));
        return v;
    }

    LinearLayout button(String label, String icon, int kind, boolean big) {
        int fg = kind == 1 ? ONACC : kind == 3 ? DANGER : TEXT;
        LinearLayout b = hbox();
        b.setGravity(Gravity.CENTER);
        int fill = kind == 1 ? ACCENT : kind == 2 ? RAISED : 0;
        int h = big ? 52 : 38;
        b.setBackground(pressable(fill, kind == 0 || kind == 3 ? LINE : 0, big ? 26 : 18));
        b.setPadding(dp(big ? 18 : 12), 0, dp(big ? 18 : 12), 0);
        b.setMinimumHeight(dp(h));
        if (icon != null) {
            ImageView i = icon(icon, fg, big ? 20 : 18);
            b.addView(i, lp(big ? 20 : 18, big ? 20 : 18, 0, 0, 0, 8, 0));
        }
        TextView t = text(label, big ? 15 : 13.5f, fg, 1);
        t.setSingleLine();
        b.addView(t);
        b.setTag(t);
        return b;
    }

    void setLabel(View button, String s) { ((TextView) button.getTag()).setText(s); }

    EditText field(String hint, int lines, boolean mono, boolean boxed) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setTextColor(TEXT);
        e.setHintTextColor(HINT);
        e.setTextSize(14.5f);
        e.setHighlightColor(withAlpha(ACCENT, 0x55));
        e.setTypeface(mono ? Typeface.MONOSPACE : Typeface.DEFAULT);
        e.setImeOptions(0x1000000);
        if (boxed) {
            e.setBackground(box(RAISED, 0, 14));
            e.setPadding(dp(14), dp(12), dp(14), dp(12));
        } else {
            e.setBackground(null);
            e.setPadding(0, dp(4), 0, dp(4));
        }
        if (lines > 1) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setMinLines(lines);
            e.setMaxLines(10);
            e.setGravity(Gravity.TOP);
        } else {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
            e.setSingleLine();
        }
        return e;
    }

    Seg seg(String[] opts, int sel, final Pick cb) {
        LinearLayout v = hbox();
        v.setBackground(box(SURF, 0, 22));
        v.setPadding(dp(3), dp(3), dp(3), dp(3));
        final TextView[] items = new TextView[opts.length];
        final Seg s = new Seg(v, items, sel);
        for (int i = 0; i < opts.length; i++) {
            final int k = i;
            TextView t = text(opts[i], 13.5f, TEXT, 1);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine();
            t.setEllipsize(TextUtils.TruncateAt.END);
            t.setMinimumHeight(dp(42));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View x) {
                    mark(s, k);
                    cb.on(k);
                }
            });
            items[i] = t;
            v.addView(t, lp(0, WRAP, 1, 0, 0, 0, 0));
        }
        mark(s, sel);
        return s;
    }

    void mark(Seg s, int sel) {
        s.sel = sel;
        for (int i = 0; i < s.items.length; i++) {
            boolean on = i == sel;
            s.items[i].setTextColor(on ? ONACC : MUTED);
            s.items[i].setBackground(on ? box(ACCENT, 0, 19) : null);
        }
    }

    Drop drop(String label, String value, final Runnable open) {
        LinearLayout r = hbox();
        r.setBackground(pressable(RAISED, 0, 14));
        r.setPadding(dp(14), 0, dp(8), 0);
        r.setMinimumHeight(dp(48));
        TextView t = text(value, 14.5f, TEXT, 1);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        if (label != null) {
            TextView l = text(label, 14.5f, MUTED, 0);
            l.setSingleLine();
            r.addView(l, lp(WRAP, WRAP, 0, 0, 0, 12, 0));
            t.setGravity(Gravity.END);
        }
        r.addView(t, lp(0, WRAP, 1, 0, 0, 4, 0));
        r.addView(icon("ic_down", MUTED, 22));
        if (open != null) tap(r, open);
        return new Drop(r, t);
    }

    Drop drop(String value, final Runnable open) { return drop(null, value, open); }

    android.widget.Switch toggle(boolean on) {
        android.widget.Switch s = new android.widget.Switch(c);
        int[][] st = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(st, new int[]{ACCENT, MUTED}));
        s.setTrackTintList(new ColorStateList(st, new int[]{withAlpha(ACCENT, 0x80), LINE}));
        s.setChecked(on);
        return s;
    }

    View badge(String icon, int grad, int size) {
        LinearLayout sq = hbox();
        sq.setGravity(Gravity.CENTER);
        int fill = MULTI ? FLAT[Palette.shortIndex(icon.hashCode()) % Palette.BASE] : ACCENT;
        sq.setBackground(box(fill, 0, size * 0.28f));
        sq.addView(icon(icon, MULTI ? Palette.on(fill) : ONACC, Math.round(size * 0.5f)));
        return sq;
    }

    View flat(String icon, int color, int size) { return flat(icon, color, size, 0); }

    View flat(String icon, int color, int size, int shape) {
        int fill = Palette.shortColor(color);
        LinearLayout sq = hbox();
        sq.setGravity(Gravity.CENTER);
        sq.setBackground(box(fill, 0, size * Flow.cornerFactor(shape)));
        sq.addView(icon(icon, Palette.on(fill), Math.round(size * 0.5f)));
        return sq;
    }

    View tile(String title, String sub, String icon, int g, boolean small) {
        return tile(title, sub, badge(icon, 0, 42));
    }

    View tileFlat(String title, String sub, String icon, int color, int shape) {
        return tile(title, sub, flat(icon, color, 42, shape));
    }

    View tile(String title, String sub, View square) {
        LinearLayout l = vbox();
        l.setBackground(ripple(box(SURF, 0, 22), 22));
        l.setPadding(dp(14), dp(14), dp(14), dp(12));
        l.addView(square, lp(42, 42));
        TextView t = text(title, 16, TEXT, 2);
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        l.addView(t, lp(MATCH, WRAP, 0, 0, 14, 0, 0));
        TextView s = text(sub == null ? "" : sub, 12.5f, MUTED, 0);
        s.setMaxLines(2);
        s.setMinLines(2);
        s.setEllipsize(TextUtils.TruncateAt.END);
        l.addView(s, lp(MATCH, WRAP, 0, 0, 4, 0, 0));
        ImageView ch = icon("ic_chevron", MUTED, 20);
        l.addView(ch, lp(20, 20, 0, 0, 4, 0, 0));
        ((LinearLayout.LayoutParams) ch.getLayoutParams()).gravity = Gravity.END;
        return l;
    }

    View dashed(String label, String icon, int height) {
        LinearLayout b = hbox();
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = box(0, 0, 26);
        g.setStroke(dp(1.5f), ACCENT, 0, 0);
        b.setBackground(ripple(g, 18));
        b.addView(icon(icon, FG, 20), lp(20, 20, 0, 0, 0, 8, 0));
        b.addView(text(label, 15, FG, 1));
        b.setMinimumHeight(dp(height));
        return b;
    }

    int withAlpha(int color, int a) { return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color)); }
}

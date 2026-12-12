package app.shortcats;

import android.graphics.Bitmap;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.List;

final class Look {
    static final int ICON_COLS = 6, COLOR_COLS = 8;
    final MainActivity a;
    final Ui ui;
    final Flow f;
    final Runnable changed;
    LinearLayout iconGrid, colorGrid, previews;
    final Runnable saver = new Runnable() {
        public void run() { commit(); }
    };

    Look(MainActivity act, Flow flow, Runnable changed) {
        a = act;
        ui = act.ui;
        f = flow;
        this.changed = changed;
    }
    void flush() {
        a.hd.removeCallbacks(saver);
        commit();
    }
    void commit() {
        a.persist(f);
        List<Flow> all = a.store.flows();
        Shortcuts.publish(a, all);
        if (changed != null) changed.run();
    }
    void touched() {
        preview();
        a.hd.removeCallbacks(saver);
        a.hd.postDelayed(saver, 300);
    }
    View build() {
        LinearLayout box = ui.vbox();
        previews = ui.hbox();
        box.addView(previews, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 16));
        preview();
        box.addView(ui.label("Icon"), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 8));
        iconGrid = ui.vbox();
        box.addView(iconGrid, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 16));
        fillIcons();
        box.addView(ui.label("Color"), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 6));
        colorGrid = ui.vbox();
        box.addView(colorGrid, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 14));
        fillColors();
        box.addView(ui.label("Shape"), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 8));
        box.addView(ui.seg(Flow.SHAPES, Flow.clampShape(f.shape), new Ui.Pick() {
            public void on(int i) {
                f.shape = i;
                touched();
            }
        }).view, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 16));
        box.addView(ui.label("Name on the home screen"), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 8));
        EditText label = ui.field(f.name, 1, false, true);
        label.setText(f.label);
        label.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(Flow.MAX_LABEL)});
        label.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable e) {
                f.label = Flow.cleanLabel(e.toString());
                touched();
            }
        });
        box.addView(label, ui.lp(Ui.MATCH, Ui.WRAP));
        return box;
    }
    void preview() {
        previews.removeAllViews();
        previews.setGravity(Gravity.CENTER);
        previews.addView(previewCell("In the app", ui.flat(Cat.iconOf(f), f.color, 60, f.shape), 60, null), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        ImageView home = new ImageView(a);
        Bitmap b = Shortcuts.bitmap(a, f, 192);
        home.setImageBitmap(b);
        home.setScaleType(ImageView.ScaleType.FIT_CENTER);
        previews.addView(previewCell("On the home screen", home, 60, f.homeLabel()), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
    }
    View previewCell(String caption, View pic, int size, String under) {
        LinearLayout c = ui.vbox();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(pic, ui.lp(size, size));
        if (under != null) {
            TextView u = ui.text(under, 12.5f, Ui.TEXT, 1);
            u.setSingleLine();
            u.setEllipsize(android.text.TextUtils.TruncateAt.END);
            u.setGravity(Gravity.CENTER);
            c.addView(u, ui.lpm(Ui.MATCH, Ui.WRAP, 8, 5, 8, 0));
        } else {
            c.addView(new View(a), ui.lp(1, 5));
            c.addView(new View(a), ui.lp(1, 14));
        }
        TextView t = ui.text(caption, 12, Ui.MUTED, 0);
        t.setGravity(Gravity.CENTER);
        c.addView(t, ui.lpm(Ui.MATCH, Ui.WRAP, 0, under != null ? 2 : 0, 0, 0));
        return c;
    }
    void fillIcons() {
        iconGrid.removeAllViews();
        int total = IconSet.count() + 1;
        for (int i = 0; i < total; i += ICON_COLS) {
            LinearLayout row = new LinearLayout(a);
            for (int k = 0; k < ICON_COLS; k++) {
                int at = i + k;
                if (at < total) row.addView(iconCell(at - 1), ui.lp(0, 48, 1, 3, 3, 3, 3));
                else row.addView(new View(a), ui.lp(0, 48, 1, 3, 3, 3, 3));
            }
            iconGrid.addView(row);
        }
    }
    View iconCell(final int idx) {
        boolean on = idx < 0 ? IconSet.clean(f.icon).isEmpty() : IconSet.key(idx).equals(f.icon);
        LinearLayout c = ui.hbox();
        c.setGravity(Gravity.CENTER);
        c.setBackground(ui.pressable(on ? Ui.ACCENT : Ui.RAISED, 0, 14));
        if (idx < 0) c.addView(ui.text("Auto", 12.5f, on ? Ui.ONACC : Ui.TEXT, 1));
        else c.addView(ui.icon(IconSet.key(idx), on ? Ui.ONACC : Ui.TEXT, 24));
        c.setContentDescription(idx < 0 ? "Automatic icon" : IconSet.name(idx));
        ui.tap(c, new Runnable() {
            public void run() {
                f.icon = idx < 0 ? IconSet.AUTO : IconSet.key(idx);
                fillIcons();
                touched();
            }
        });
        return c;
    }
    void fillColors() {
        colorGrid.removeAllViews();
        int n = Palette.SHORT.length;
        final int sel = Palette.shortIndex(f.color);
        for (int i = 0; i < n; i += COLOR_COLS) {
            LinearLayout row = new LinearLayout(a);
            for (int k = 0; k < COLOR_COLS; k++) {
                final int at = i + k;
                if (at >= n) {
                    row.addView(new View(a), ui.lp(0, 46, 1, 0, 0, 0, 0));
                    continue;
                }
                FrameLayout cell = new FrameLayout(a);
                View dot = new View(a);
                dot.setBackground(ui.box(Palette.SHORT[at], Ui.LINE, 100));
                cell.addView(dot, new FrameLayout.LayoutParams(ui.dp(32), ui.dp(32), Gravity.CENTER));
                if (at == sel) {
                    View ring = new View(a);
                    android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                    g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                    g.setStroke(ui.dp(3), Ui.TEXT);
                    ring.setBackground(g);
                    cell.addView(ring, new FrameLayout.LayoutParams(ui.dp(42), ui.dp(42), Gravity.CENTER));
                }
                cell.setContentDescription(Palette.SHORT_NAMES[at]);
                ui.tap(cell, new Runnable() {
                    public void run() {
                        f.color = at;
                        fillColors();
                        touched();
                    }
                });
                row.addView(cell, ui.lp(0, 46, 1, 0, 0, 0, 0));
            }
            colorGrid.addView(row);
        }
    }
}

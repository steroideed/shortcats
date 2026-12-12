package app.shortcats;

import android.graphics.Bitmap;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class ResultPanel {
    static final int HEAD = 1500;
    final MainActivity a;
    final Ui ui;
    final LinearLayout view, head, body, actions;
    final Bar pg;
    final ImageView pic;
    final TextView out, meta;
    final View copyB, saveB, againB, openB;
    final boolean saveOk;
    final int lines, picMax;
    boolean compact, hasPic;
    Res res;
    String name = "output";
    ResultPanel(MainActivity act, boolean saveCapable, final Runnable again) {
        a = act;
        ui = act.ui;
        saveOk = saveCapable;
        float hdp = a.getResources().getDisplayMetrics().heightPixels / ui.d;
        lines = hdp < 560 ? 3 : hdp < 720 ? 5 : 8;
        picMax = hdp < 560 ? 96 : hdp < 720 ? 150 : 210;
        view = ui.vbox();
        view.setBackground(ui.box(Ui.SURF, 0, 26));
        pg = new Bar(a);
        pg.setVisibility(View.GONE);
        view.addView(pg, ui.lp(Ui.MATCH, 3));
        LinearLayout in = ui.vbox();
        in.setPadding(ui.dp(18), ui.dp(14), ui.dp(18), ui.dp(14));
        view.addView(in, ui.lp(Ui.MATCH, Ui.WRAP));
        head = ui.hbox();
        head.addView(ui.text("Result", 17, Ui.TEXT, 2), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        meta = ui.text("", 12, Ui.MUTED, 0);
        head.addView(meta);
        in.addView(head, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 2, 0, 8));
        pic = new ImageView(a);
        pic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        pic.setAdjustViewBounds(true);
        pic.setMaxWidth(ui.dp(picMax));
        pic.setMaxHeight(ui.dp(picMax));
        pic.setBackgroundColor(0xFFFFFFFF);
        pic.setContentDescription("Image result");
        LinearLayout.LayoutParams pl = ui.lpm(Ui.WRAP, Ui.WRAP, 0, 0, 0, 10);
        pl.gravity = Gravity.CENTER_HORIZONTAL;
        in.addView(pic, pl);
        body = ui.hbox();
        out = ui.text("", 13.5f, Ui.TEXT, 0);
        out.setTypeface(Typeface.MONOSPACE);
        out.setLineSpacing(0, 1.12f);
        out.setEllipsize(TextUtils.TruncateAt.END);
        out.setMinHeight(ui.dp(28));
        out.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(out);
        actions = ui.hbox();
        copyB = ui.button("Copy result", "ic_copy", 1, true);
        saveB = ui.button("Save", "ic_save", 2, true);
        ImageView ag = ui.iconButton("ic_refresh", Ui.TEXT);
        ag.setBackground(ui.pressable(Ui.RAISED, 0, 24));
        ag.setContentDescription("Generate again");
        againB = ag;
        ImageView op = ui.iconButton("ic_expand", Ui.TEXT);
        op.setBackground(ui.pressable(Ui.RAISED, 0, 24));
        op.setContentDescription("Show the whole result");
        openB = op;
        actions.addView(copyB);
        actions.addView(saveB);
        actions.addView(againB);
        actions.addView(openB);
        body.addView(actions);
        in.addView(body, ui.lp(Ui.MATCH, Ui.WRAP));
        ui.tap(copyB, new Runnable() {
            public void run() { copy(); }
        });
        ui.tap(saveB, new Runnable() {
            public void run() { save(); }
        });
        againB.setVisibility(again == null ? View.GONE : View.VISIBLE);
        if (again != null) ui.tap(againB, again);
        Runnable open = new Runnable() {
            public void run() { open(); }
        };
        ui.tap(openB, open);
        ui.tap(out, open);
        ui.tap(pic, open);
        clear();
    }
    void copy() {
        String s = res == null ? null : res.full();
        if (s != null) a.copy(s);
    }
    void save() {
        if (res != null && res.data != null) a.save(res.data, name);
    }

    boolean good() { return res != null && !res.err && !res.empty(); }
    boolean canCopy() { return good() && res.text; }

    boolean canSave() { return good() && saveOk; }

    void setCompact(boolean c) {
        if (compact == c) return;
        compact = c;
        apply();
    }
    void say(String s, int color) {
        out.setText(s);
        out.setTextColor(color);
    }
    void busy(boolean on, boolean indeterminate) {
        if (on && res == null) say("Working\u2026", Ui.MUTED);
        pg.setIndeterminate(indeterminate);
        pg.setMax(100);
        pg.setProgress(0);
        pg.setVisibility(on ? View.VISIBLE : View.GONE);
    }
    void progress(int pct) { pg.setProgress(pct); }
    void clear() { note("Your result will appear here", Ui.HINT); }

    void note(String s) { note(s, Ui.MUTED); }

    void note(String s, int color) {
        res = null;
        hasPic = false;
        pic.setImageDrawable(null);
        pg.setVisibility(View.GONE);
        say(s, color);
        apply();
    }
    void show(Res r, String fileName) {
        res = r;
        name = fileName;
        pg.setVisibility(View.GONE);
        hasPic = false;
        pic.setImageDrawable(null);
        if (r.image && !r.err && r.data != null) {
            Bitmap b = OutCard.bitmap(r.data);
            if (b != null) {
                BitmapDrawable bd = new BitmapDrawable(a.getResources(), b);
                bd.setFilterBitmap(false);
                pic.setImageDrawable(bd);
                hasPic = true;
            }
        }
        String t = r.empty() ? "Empty result" : r.preview == null ? "" : r.preview;
        if (t.length() > HEAD) t = t.substring(0, HEAD);
        say(t, r.err ? Ui.DANGER : r.empty() ? Ui.MUTED : Ui.TEXT);
        meta.setText(good() && r.text ? Codec.size(r.data.length) : "");
        apply();
    }
    void apply() {
        boolean good = good(), copy = canCopy(), save = canSave(), again = againB.getVisibility() == View.VISIBLE;
        boolean open = good && !compact;
        head.setVisibility(!compact ? View.VISIBLE : View.GONE);
        pic.setVisibility(hasPic && !compact ? View.VISIBLE : View.GONE);
        out.setMaxLines(compact ? 2 : lines);
        out.setClickable(res != null);
        copyB.setVisibility(copy ? View.VISIBLE : View.GONE);
        saveB.setVisibility(save ? View.VISIBLE : View.GONE);
        openB.setVisibility(open ? View.VISIBLE : View.GONE);
        boolean any = copy || save || again || open;
        actions.setVisibility(any ? View.VISIBLE : View.GONE);
        boolean side = compact || !(copy || save);
        body.setOrientation(side ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        out.setLayoutParams(side ? ui.lp(0, Ui.WRAP, 1, 0, 0, any ? 12 : 0, 0) : ui.lp(Ui.MATCH, Ui.WRAP));
        actions.setLayoutParams(side ? ui.lp(Ui.WRAP, Ui.WRAP) : ui.lpm(Ui.MATCH, Ui.WRAP, 0, 12, 0, 2));
        ui.setLabel(copyB, side ? "Copy" : "Copy result");
        boolean wide = !side;
        boolean saveIcon = side && copy;
        iconOnly(saveB, saveIcon);
        copyB.setLayoutParams(wide ? ui.lp(0, 48, 1, 0, 0, 0, 0) : ui.lp(Ui.WRAP, 48));
        saveB.setLayoutParams(wide ? ui.lp(0, 48, 1, copy ? 8 : 0, 0, 0, 0) : ui.lp(saveIcon ? 48 : Ui.WRAP, 48, 0, copy ? 8 : 0, 0, 0, 0));
        againB.setLayoutParams(ui.lp(48, 48, 0, copy || save ? 8 : 0, 0, 0, 0));
        openB.setLayoutParams(ui.lp(48, 48, 0, 8, 0, 0, 0));
    }
    void iconOnly(View button, boolean on) {
        LinearLayout b = (LinearLayout) button;
        ((View) b.getTag()).setVisibility(on ? View.GONE : View.VISIBLE);
        ((LinearLayout.LayoutParams) b.getChildAt(0).getLayoutParams()).rightMargin = on ? 0 : ui.dp(8);
        b.setPadding(on ? 0 : ui.dp(18), 0, on ? 0 : ui.dp(18), 0);
        b.setContentDescription(on ? "Save" : null);
    }
    void open() {
        if (res == null) return;
        a.hideKeyboard();
        final Sheet s = new Sheet(a, res.err ? "Could not finish" : "Result");
        if (hasPic) {
            ImageView big = new ImageView(a);
            big.setImageDrawable(pic.getDrawable());
            big.setScaleType(ImageView.ScaleType.FIT_CENTER);
            big.setAdjustViewBounds(true);
            big.setBackgroundColor(0xFFFFFFFF);
            big.setMaxWidth(ui.dp(360));
            big.setMaxHeight(ui.dp(360));
            LinearLayout.LayoutParams bl = ui.lpm(Ui.WRAP, Ui.WRAP, 8, 4, 8, 12);
            bl.gravity = Gravity.CENTER_HORIZONTAL;
            s.body.addView(big, bl);
        }
        TextView t = ui.text(res.empty() ? "Empty result" : res.preview == null ? "" : res.preview, 13.5f, res.err ? Ui.DANGER : Ui.TEXT, 0);
        t.setTypeface(Typeface.MONOSPACE);
        t.setLineSpacing(0, 1.15f);
        t.setTextIsSelectable(true);
        s.body.addView(t, ui.lpm(Ui.MATCH, Ui.WRAP, 8, 0, 8, 8));
        if (res.truncated) {
            s.body.addView(ui.text("Showing the start of " + Codec.size(res.data.length) + ". Copy and Save use the full result.", 12, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 8, 4, 8, 8));
        }
        boolean copy = canCopy(), save = canSave();
        if (copy) {
            View c = ui.button("Copy", "ic_copy", 1, true);
            ui.tap(c, new Runnable() {
                public void run() {
                    copy();
                    s.dismiss();
                }
            });
            s.footer.addView(c, ui.lp(0, 50, 1, 0, 0, save ? 4 : 0, 0));
        }
        if (save) {
            View v = ui.button("Save", "ic_save", 2, true);
            ui.tap(v, new Runnable() {
                public void run() {
                    s.dismiss();
                    save();
                }
            });
            s.footer.addView(v, ui.lp(0, 50, 1, copy ? 4 : 0, 0, 0, 0));
        }
        if (copy || save) s.footer.setVisibility(View.VISIBLE);
        s.show();
    }
}

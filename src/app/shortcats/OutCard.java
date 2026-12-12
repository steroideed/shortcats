package app.shortcats;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

final class OutCard {
    final MainActivity a;
    final Ui ui;
    final LinearLayout view;
    final LinearLayout actions;
    final TextView out, info;
    final ImageView pic;
    static final int LINES = 12;
    final Bar pg;
    final View copyB, saveB, moreB;
    boolean expanded;
    Res res;
    String name = "output";
    boolean saveOk;

    OutCard(MainActivity act, String title, boolean saveCapable) {
        a = act;
        ui = act.ui;
        view = ui.card();
        LinearLayout h = ui.hbox();
        h.addView(ui.label(title), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        view.addView(h, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
        actions = ui.hbox();
        view.addView(actions, ui.lpm(Ui.MATCH, Ui.WRAP, -3, 0, -3, 10));
        copyB = ui.button("Copy", "ic_copy", 2, false);
        saveB = ui.button("Save", "ic_save", 2, false);
        ui.tap(copyB, new Runnable() {
            public void run() {
                String s = res == null ? null : res.full();
                if (s != null) a.copy(s);
            }
        });
        ui.tap(saveB, new Runnable() {
            public void run() {
                if (res != null && res.data != null) a.save(res.data, name);
            }
        });
        actions.addView(copyB, ui.lp(0, 40, 1, 3, 0, 3, 0));
        actions.addView(saveB, ui.lp(0, 40, 1, 3, 0, 3, 0));
        pg = new Bar(a);
        pg.setVisibility(View.GONE);
        view.addView(pg, ui.lpm(Ui.MATCH, 6, 0, 2, 0, 12));
        pic = new ImageView(a);
        pic.setScaleType(ImageView.ScaleType.FIT_CENTER);
        pic.setAdjustViewBounds(true);
        pic.setMaxWidth(ui.dp(360));
        pic.setMaxHeight(ui.dp(360));
        pic.setBackgroundColor(0xFFFFFFFF);
        pic.setVisibility(View.GONE);
        LinearLayout.LayoutParams pl = ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10);
        pl.gravity = Gravity.CENTER_HORIZONTAL;
        view.addView(pic, pl);
        out = ui.text("", 13.5f, Ui.TEXT, 0);
        out.setTypeface(Typeface.MONOSPACE);
        out.setTextIsSelectable(true);
        out.setLineSpacing(0, 1.12f);
        view.addView(out, ui.lp(Ui.MATCH, Ui.WRAP));
        out.setMaxLines(LINES);
        out.setEllipsize(android.text.TextUtils.TruncateAt.END);
        moreB = ui.button("Show all", "ic_down", 2, false);
        ui.tap(moreB, new Runnable() {
            public void run() {
                expanded = !expanded;
                out.setMaxLines(expanded ? Integer.MAX_VALUE : LINES);
                ui.setLabel(moreB, expanded ? "Show less" : "Show all");
            }
        });
        view.addView(moreB, ui.lpm(Ui.WRAP, 36, 0, 10, 0, 0));
        moreB.setVisibility(View.GONE);
        info = ui.text("", 12, Ui.MUTED, 0);
        info.setVisibility(View.GONE);
        view.addView(info, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 10, 0, 0));
        saveOk = saveCapable;
        clear();
    }

    void addAction(View b) { actions.addView(b, 0, ui.lp(0, 40, 1, 3, 0, 3, 0)); }

    void busy(boolean on, boolean indeterminate) {
        pg.setIndeterminate(indeterminate);
        pg.setMax(100);
        pg.setProgress(0);
        pg.setVisibility(on ? View.VISIBLE : View.GONE);
    }

    void progress(int pct) { pg.setProgress(pct); }

    void clear() {
        res = null;
        collapse(false);
        pic.setImageDrawable(null);
        pic.setVisibility(View.GONE);
        out.setText("Result appears here");
        out.setTextColor(Ui.HINT);
        out.setTextIsSelectable(false);
        copyB.setVisibility(View.GONE);
        saveB.setVisibility(View.GONE);
        info.setVisibility(View.GONE);
        pg.setVisibility(View.GONE);
    }

    void collapse(boolean offer) {
        expanded = false;
        out.setMaxLines(LINES);
        ui.setLabel(moreB, "Show all");
        moreB.setVisibility(offer ? View.VISIBLE : View.GONE);
    }

    void note(String s) {
        clear();
        out.setText(s);
    }

    void show(Res r, boolean saveable, String fileName) {
        res = r;
        name = fileName;
        collapse(!r.err && r.preview != null && (r.preview.length() > 300 || r.preview.split("\n", -1).length > LINES));
        pg.setVisibility(View.GONE);
        out.setTextIsSelectable(true);
        showImage(r);
        out.setText(r.empty() ? "Empty result" : r.preview);
        out.setTextColor(r.err ? Ui.DANGER : r.empty() ? Ui.MUTED : Ui.TEXT);
        copyB.setVisibility(r.text && !r.err && !r.empty() ? View.VISIBLE : View.GONE);
        saveB.setVisibility(saveOk && saveable && !r.err && !r.empty() ? View.VISIBLE : View.GONE);
        String n = "";
        if (r.truncated) n = "Showing the start of " + Codec.size(r.data.length) + ". Copy and Save use the full result.";
        else if (!r.err && !r.empty() && r.data.length >= 1024 && r.text) n = Codec.size(r.data.length);
        info.setText(n);
        info.setVisibility(n.isEmpty() ? View.GONE : View.VISIBLE);
    }

    void showImage(Res r) {
        pic.setImageDrawable(null);
        pic.setVisibility(View.GONE);
        if (!r.image || r.err || r.data == null) return;
        Bitmap b = bitmap(r.data);
        if (b == null) return;
        BitmapDrawable bd = new BitmapDrawable(a.getResources(), b);
        bd.setFilterBitmap(false);
        pic.setImageDrawable(bd);
        pic.setContentDescription("Image result");
        pic.setVisibility(View.VISIBLE);
    }

    static Bitmap bitmap(byte[] data) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            if (o.outWidth < 1 || o.outHeight < 1) return null;
            int s = 1;
            while (o.outWidth / s > 2048 || o.outHeight / s > 2048) s *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = s;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o);
        } catch (OutOfMemoryError e) {
            return null;
        }
    }
}

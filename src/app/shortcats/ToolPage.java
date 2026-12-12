package app.shortcats;

import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

final class ToolPage {
    final MainActivity a;
    final Ui ui;
    final Engine.Def d;
    final Map<String, String> vals;
    EditText in;
    LinearLayout fileChip, actions;
    TextView chipName, chipSub;
    View pasteB, fileB, clearB;
    ScrollView sv;
    ResultPanel out;
    View optCard;
    LinearLayout col;
    LinearLayout optForm;
    byte[] fileData;
    String fileName;
    final Runnable back;
    int gen;
    int pick;

    final Runnable job = new Runnable() {
        public void run() { compute(); }
    };

    ToolPage(MainActivity act, Engine.Def def, Runnable back) {
        a = act;
        this.back = back;
        ui = act.ui;
        d = def;
        vals = Engine.defaults(def, false);
    }

    void open() {
        a.page = this;
        a.onBack = new Runnable() {
            public void run() {
                gen++;
                pick++;
                a.hd.removeCallbacks(job);
                back.run();
            }
        };
        final ImageView pin = ui.iconButton("ic_star", Ui.MUTED);
        pin.setContentDescription("Pin tool");
        pin.setLayoutParams(ui.lpm(48, 48, 0, 0, -8, 0));
        markPin(pin, a.store.pins().contains(d.id));
        ui.tap(pin, new Runnable() {
            public void run() { markPin(pin, a.store.togglePin(d.id)); }
        });
        ImageView info = ui.iconButton("ic_info", Ui.MUTED);
        info.setContentDescription("About this tool");
        info.setLayoutParams(ui.lpm(48, 48, 0, 0, 0, 0));
        ui.tap(info, new Runnable() {
            public void run() { showInfo(); }
        });
        col = ui.vbox();
        LinearLayout top = ui.vbox();
        top.setPadding(ui.dp(16), ui.dp(10), ui.dp(16), 0);
        View hd = a.header(d.title, info, pin);
        ((LinearLayout.LayoutParams) hd.getLayoutParams()).bottomMargin = ui.dp(8);
        top.addView(hd);
        col.addView(top, ui.lp(Ui.MATCH, Ui.WRAP));
        sv = new ScrollView(a);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.setClipToPadding(false);
        LinearLayout l = ui.vbox();
        l.setPadding(ui.dp(16), ui.dp(2), ui.dp(16), ui.dp(16));
        sv.addView(l, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        col.addView(sv, ui.lp(Ui.MATCH, 0, 1, 0, 0, 0, 0));
        out = new ResultPanel(a, d.save, d.input ? null : new Runnable() {
            public void run() { compute(); }
        });
        LinearLayout mode = ui.vbox();
        View opts = d.ps.length > 0 ? optionsCard(mode) : null;
        if (mode.getChildCount() > 0) l.addView(mode, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        if (d.input) l.addView(inputCard(), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        if (opts != null) l.addView(opts, ui.lp(Ui.MATCH, Ui.WRAP));
        col.addView(out.view, ui.lp(Ui.MATCH, Ui.WRAP));
        a.stage.removeAllViews();
        a.stage.addView(col, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        col.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                if (b - t != ob - ot) v.post(fitJob);
            }
        });
        fit();
        if (!d.input || d.id.equals("time")) compute();
    }

    void fit() {
        int h = col == null ? 0 : col.getHeight();
        boolean tight = a.keyboardUp || (h > 0 && h < ui.dp(520));
        out.setCompact(tight);
        if (in != null) in.setMaxLines(tight ? (h > 0 && h < ui.dp(360) ? 3 : 5) : 10);
    }
    final Runnable fitJob = new Runnable() {
        public void run() { if (a.page == ToolPage.this) fit(); }
    };
    void keyboard(boolean up) { fit(); }
    void stop() {
        a.hd.removeCallbacks(job);
    }
    void showInfo() {
        Sheet s = new Sheet(a, d.title);
        s.body.addView(ui.label("What it does"), ui.lpm(Ui.MATCH, Ui.WRAP, 10, 4, 10, 6));
        s.body.addView(ui.text(Info.what(d.id), 14.5f, Ui.TEXT, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 10, 0, 10, 16));
        s.body.addView(ui.label("How it works"), ui.lpm(Ui.MATCH, Ui.WRAP, 10, 0, 10, 6));
        s.body.addView(ui.text(Info.how(d.id), 14.5f, Ui.TEXT, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 10, 0, 10, 12));
        s.show();
    }
    void markPin(ImageView v, boolean on) {
        v.setImageResource(a.getResources().getIdentifier(on ? "ic_star_on" : "ic_star", "drawable", a.getPackageName()));
        v.setColorFilter(on ? Ui.FG : Ui.MUTED);
    }
    String hint() {
        boolean dec = Engine.val(d, vals, "dir").equals("Decrypt") || Engine.val(d, vals, "dir").equals("Unzip");
        switch (d.id) {
            case "hash": return "Text to hash";
            case "aes": return dec ? "Base64 text to decrypt" : "Text to encrypt";
            case "zip": return dec ? "Base64 text to unzip" : "Text to zip";
            case "kdf": return "Password";
            case "pwhash": return "Password";
            case "qr": return Engine.val(d, vals, "mode").equals("Read") ? "Choose an image that has a QR code" : "Text for the QR code";
            case "json": return "Paste JSON";
            case "jwt": return "Paste a token";
            case "case": return "Type a phrase";
            case "ecdsa": return "Message to sign or check";
            case "jsoncmp": return "First JSON";
            case "time": return "Unix time or date. Empty means now";
            case "enc": return Engine.val(d, vals, "dir").equals("Decode") ? "Text to decode" : "Text to encode";
            default: return "Type or paste text";
        }
    }
    View inputCard() {
        LinearLayout c = ui.card();
        c.setPadding(ui.dp(6), ui.dp(6), ui.dp(6), ui.dp(6));
        in = ui.field(hint(), 3, true, false);
        in.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(8));
        c.addView(in, ui.lp(Ui.MATCH, Ui.WRAP));
        fileChip = chip();
        c.addView(fileChip, ui.lp(Ui.MATCH, Ui.WRAP));
        actions = ui.hbox();
        pasteB = ui.button("Paste", "ic_paste", 2, false);
        fileB = ui.button("File", "ic_file", 2, false);
        clearB = ui.button("Clear", "ic_close", 0, false);
        clearB.setBackground(ui.pressable(0, 0, 12));
        ui.tap(pasteB, new Runnable() {
            public void run() {
                CharSequence s = a.clip();
                if (s == null) a.toast("Nothing copied");
                else {
                    in.setText(s);
                    in.setSelection(in.getText().length());
                }
            }
        });
        ui.tap(fileB, new Runnable() {
            public void run() { pickFile(); }
        });
        ui.tap(clearB, new Runnable() {
            public void run() { in.setText(""); }
        });
        actions.addView(pasteB, ui.lp(Ui.WRAP, 40, 0, 0, 0, 8, 0));
        if (d.file) actions.addView(fileB, ui.lp(Ui.WRAP, 40, 0, 0, 0, 8, 0));
        actions.addView(new View(a), ui.lp(0, 1, 1, 0, 0, 0, 0));
        actions.addView(clearB, ui.lp(Ui.WRAP, 40));
        c.addView(actions, ui.lpm(Ui.MATCH, Ui.WRAP, 4, 2, 4, 4));
        in.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable e) {
                refresh();
                schedule();
            }
        });
        refresh();
        return c;
    }
    LinearLayout chip() {
        LinearLayout r = ui.hbox();
        r.setBackground(ui.box(Ui.BG, Ui.LINE, 12));
        r.setPadding(ui.dp(12), ui.dp(8), ui.dp(4), ui.dp(8));
        r.setMinimumHeight(ui.dp(60));
        r.addView(ui.icon("ic_file", Ui.FG, 24), ui.lp(24, 24, 0, 0, 0, 12, 0));
        LinearLayout col = ui.vbox();
        chipName = ui.text("", 14.5f, Ui.TEXT, 1);
        chipName.setSingleLine();
        chipName.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        chipSub = ui.text("", 12, Ui.MUTED, 0);
        col.addView(chipName);
        col.addView(chipSub, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        r.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        ImageView x = ui.iconButton("ic_close", Ui.MUTED);
        x.setContentDescription("Remove file");
        ui.tap(x, new Runnable() {
            public void run() { dropFile(); }
        });
        r.addView(x);
        r.setVisibility(View.GONE);
        return r;
    }
    void refresh() {
        boolean file = fileName != null;
        boolean has = in.getText().length() > 0;
        in.setVisibility(file ? View.GONE : View.VISIBLE);
        fileChip.setVisibility(file ? View.VISIBLE : View.GONE);
        actions.setVisibility(file ? View.GONE : View.VISIBLE);
        clearB.setVisibility(has ? View.VISIBLE : View.INVISIBLE);
    }
    void pickFile() {
        final int id = ++pick;
        a.pickFile(new MainActivity.FileCb() {
            public void start(String name, long size) {
                if (id != pick) return;
                gen++;
                fileName = name;
                fileData = null;
                chipName.setText(name);
                chipSub.setText("Reading\u2026");
                refresh();
                out.clear();
                out.busy(true, true);
            }
            public void got(String name, byte[] data) {
                if (id != pick) return;
                fileData = data;
                chipSub.setText(Codec.size(data.length));
                compute();
            }
            public void fail(String msg) {
                if (id == pick && fileName != null && fileData == null) {
                    fileName = null;
                    refresh();
                    out.clear();
                }
                a.toast(msg);
            }
        });
    }
    void dropFile() {
        gen++;
        pick++;
        fileName = null;
        fileData = null;
        refresh();
        out.clear();
        schedule();
    }
    View optionsCard(LinearLayout mode) {
        LinearLayout c = ui.card();
        c.setPadding(ui.dp(16), ui.dp(16), ui.dp(16), ui.dp(4));
        optCard = c;
        optForm = Form.build(a, d, vals, false, true, mode, new Runnable() {
            public void run() {
                if (in != null) in.setHint(hint());
                tidy();
                schedule();
            }
        });
        c.addView(optForm);
        tidy();
        return c;
    }
    void tidy() {
        if (optForm == null) return;
        boolean any = false;
        for (int i = 0; i < optForm.getChildCount(); i++) {
            View v = optForm.getChildAt(i);
            if (v.getVisibility() == View.VISIBLE && !(v instanceof LinearLayout && ((LinearLayout) v).getChildCount() == 0)) any = true;
        }
        optCard.setVisibility(any ? View.VISIBLE : View.GONE);
    }
    boolean slow() { return d.id.equals("aes") || d.id.equals("kdf") || d.id.equals("pwhash"); }
    void schedule() {
        a.hd.removeCallbacks(job);
        a.hd.postDelayed(job, slow() ? 450 : 80);
    }
    void compute() {
        final int my = ++gen;
        final boolean file = fileName != null;
        if (file && fileData == null) return;
        final byte[] raw;
        if (file) raw = fileData;
        else {
            String t = in == null ? "" : in.getText().toString();
            if (d.input && t.isEmpty() && !d.id.equals("time")) {
                out.clear();
                return;
            }
            raw = t.getBytes(StandardCharsets.UTF_8);
        }
        if (Engine.needsSecret(d, vals)) {
            out.note("Enter a password to continue");
            return;
        }
        final String base = file ? fileName : "output";
        final Map<String, String> p = new LinkedHashMap<String, String>(vals);
        final boolean measured = file && d.id.equals("hash");
        if (file || slow() || raw.length > 50000) out.busy(true, !measured);
        final Codec.Prog pg = measured ? new Codec.Prog() {
            public void p(final int pct) {
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        if (my == gen) out.progress(pct);
                    }
                });
            }
        } : null;
        new Thread() {
            public void run() {
                Res r;
                String name = base;
                try {
                    byte[] data = Engine.run(d.id, p, Pipe.input(d, p, raw, file), pg);
                    r = Pipe.output(d, p, data, file);
                    name = Engine.nextName(d.id, p, base);
                } catch (Engine.Fail f) {
                    r = Res.error(f.getMessage());
                }
                final Res fr = r;
                final String fn = name;
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        if (my == gen) out.show(fr, fn);
                    }
                });
            }
        }.start();
    }
}

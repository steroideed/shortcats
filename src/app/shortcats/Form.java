package app.shortcats;

import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.EditText;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Arrays;
import java.util.Map;

final class Form {
    static LinearLayout build(final MainActivity a, final Engine.Def d, final Map<String, String> vals, boolean flow, final Runnable changed) {
        return build(a, d, vals, flow, false, null, changed);
    }

    static boolean toggle(Engine.Param p) {
        return p.isChoice() && p.opts.length == 2 && (p.opts[0].equals("On") && p.opts[1].equals("Off") || p.opts[0].equals("Off") && p.opts[1].equals("On"));
    }

    static boolean fits(Engine.Param p) {
        if (p.opts.length > 3) return false;
        int longest = 0;
        for (String o : p.opts) longest = Math.max(longest, o.length());
        return longest <= (p.opts.length == 3 ? 10 : 16);
    }

    static boolean primary(Engine.Def d) {
        if (d.ps.length == 0) return false;
        Engine.Param p = d.ps[0];
        return p.isChoice() && fits(p) && !p.quiet && !toggle(p) && p.showKey == null;
    }

    static LinearLayout build(final MainActivity a, final Engine.Def d, final Map<String, String> vals, boolean flow, final boolean fold, LinearLayout primarySlot, final Runnable changed) {
        final Ui ui = a.ui;
        LinearLayout box = ui.vbox();
        final LinearLayout adv = ui.vbox();
        adv.setVisibility(View.GONE);
        final View[] toggle = new View[1];
        final java.util.List<View> blocks = new java.util.ArrayList<View>();
        final Runnable ch = new Runnable() {
            public void run() {
                boolean anyAdv = false;
                for (int k = 0; k < blocks.size(); k++) {
                    Engine.Param q = d.ps[k];
                    boolean on = Engine.visible(q, d, vals);
                    if (blocks.get(k) != null) blocks.get(k).setVisibility(on ? View.VISIBLE : View.GONE);
                    if (fold && q.quiet && !q.secret && on) anyAdv = true;
                }
                if (toggle[0] != null) {
                    toggle[0].setVisibility(anyAdv ? View.VISIBLE : View.GONE);
                    if (!anyAdv) adv.setVisibility(View.GONE);
                }
                changed.run();
            }
        };
        for (int n = 0; n < d.ps.length; n++) {
            final Engine.Param p = d.ps[n];
            if (flow && p.secret) {
                box.addView(ui.text("Asks for the password when the shortcut runs", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, n < d.ps.length - 1 ? 16 : 0));
                blocks.add(null);
                continue;
            }
            LinearLayout blk = ui.vbox();
            String cur = Engine.val(d, vals, p.key);
            boolean first = n == 0 && primarySlot != null && primary(d);
            boolean sw = toggle(p);
            if (p.isSlider()) {
                blk.addView(slider(ui, p, vals, ch));
            } else if (p.app) {
                final Ui.Drop dr = ui.drop(p.label, cur.isEmpty() ? "Choose app" : a.appLabel(cur), null);
                ui.tap(dr.view, new Runnable() {
                    public void run() {
                        a.pickApp(d.id.equals("to_app"), Engine.val(d, vals, p.key), new MainActivity.TextCb() {
                            public void on(String pkg) {
                                vals.put(p.key, pkg);
                                dr.val.setText(a.appLabel(pkg));
                                ch.run();
                            }
                        });
                    }
                });
                blk.addView(dr.view, ui.lp(Ui.MATCH, Ui.WRAP));
            } else if (sw) {
                LinearLayout row = ui.hbox();
                row.setMinimumHeight(ui.dp(48));
                row.setBackground(ui.pressable(0, 0, 12));
                TextView t = ui.text(p.label, 14.5f, Ui.TEXT, 0);
                row.addView(t, ui.lp(0, Ui.WRAP, 1, 2, 0, 12, 0));
                final android.widget.Switch s = ui.toggle(cur.equals("On"));
                s.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
                    public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                        vals.put(p.key, on ? "On" : "Off");
                        ch.run();
                    }
                });
                row.addView(s);
                row.setContentDescription(p.label);
                ui.tap(row, new Runnable() {
                    public void run() { s.toggle(); }
                });
                blk.addView(row, ui.lp(Ui.MATCH, Ui.WRAP));
            } else if (p.isChoice()) {
                final int at = Math.max(0, Arrays.asList(p.opts).indexOf(cur));
                if (fits(p)) {
                    if (!first) blk.addView(ui.text(p.label, 12.5f, Ui.MUTED, 1), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 7));
                    Ui.Seg s = ui.seg(p.opts, at, new Ui.Pick() {
                        public void on(int i) {
                            vals.put(p.key, p.opts[i]);
                            ch.run();
                        }
                    });
                    s.view.setContentDescription(p.label);
                    blk.addView(s.view, ui.lp(Ui.MATCH, Ui.WRAP));
                } else {
                    final Ui.Drop dr = ui.drop(p.label, p.opts[at], null);
                    ui.tap(dr.view, new Runnable() {
                        public void run() {
                            int sel = Math.max(0, Arrays.asList(p.opts).indexOf(Engine.val(d, vals, p.key)));
                            a.choose(p.label, p.opts, sel, new Ui.Pick() {
                                public void on(int i) {
                                    vals.put(p.key, p.opts[i]);
                                    dr.val.setText(p.opts[i]);
                                    ch.run();
                                }
                            });
                        }
                    });
                    blk.addView(dr.view, ui.lp(Ui.MATCH, Ui.WRAP));
                }
            } else {
                blk.addView(ui.text(p.label, 12.5f, Ui.MUTED, 1), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 7));
                String hint = p.hint;
                EditText e = ui.field(hint, p.lines, p.lines > 1, true);
                e.setText(cur);
                if (p.secret) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
                else if (p.number) e.setInputType(InputType.TYPE_CLASS_NUMBER);
                e.addTextChangedListener(new TextWatcher() {
                    public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
                    public void onTextChanged(CharSequence s, int x, int y, int z) {}
                    public void afterTextChanged(Editable s) {
                        vals.put(p.key, s.toString());
                        ch.run();
                    }
                });
                blk.addView(e, ui.lp(Ui.MATCH, Ui.WRAP));
            }
            int gap = sw ? 2 : 12;
            if (first) primarySlot.addView(blk, ui.lp(Ui.MATCH, Ui.WRAP));
            else if (fold && p.quiet) adv.addView(blk, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, gap));
            else box.addView(blk, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, fold ? gap : n < d.ps.length - 1 ? 16 : 0));
            blocks.add(blk);
        }
        if (fold && adv.getChildCount() > 0) {
            final LinearLayout row = ui.hbox();
            row.setMinimumHeight(ui.dp(48));
            row.setBackground(ui.pressable(0, 0, 12));
            row.setContentDescription("More options");
            row.addView(ui.text("More options", 13.5f, Ui.MUTED, 1), ui.lp(0, Ui.WRAP, 1, 2, 0, 0, 0));
            final android.widget.ImageView arrow = ui.icon("ic_down", Ui.MUTED, 22);
            row.addView(arrow, ui.lp(22, 22, 0, 0, 0, 2, 0));
            ui.tap(row, new Runnable() {
                public void run() {
                    boolean open = adv.getVisibility() != View.VISIBLE;
                    adv.setVisibility(open ? View.VISIBLE : View.GONE);
                    arrow.setRotation(open ? 180 : 0);
                }
            });
            toggle[0] = row;
            box.addView(row, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 0));
            box.addView(adv);
        }
        ch.run();
        return box;
    }

    static View slider(final Ui ui, final Engine.Param p, final Map<String, String> vals, final Runnable ch) {
        LinearLayout v = ui.vbox();
        LinearLayout top = ui.hbox();
        top.addView(ui.text(p.label, 12.5f, Ui.MUTED, 1), ui.lp(0, Ui.WRAP, 1, 2, 0, 0, 0));
        final TextView val = ui.text("", 15, Ui.TEXT, 2);
        top.addView(val);
        v.addView(top);
        int cur = p.min;
        String s = vals.get(p.key);
        if (s == null || !s.matches("\\d{1,5}")) s = p.def;
        cur = Math.max(p.min, Math.min(p.max, Integer.parseInt(s)));
        vals.put(p.key, String.valueOf(cur));
        val.setText(String.valueOf(cur));
        SeekBar sb = new SeekBar(ui.c);
        sb.setMax(p.max - p.min);
        sb.setProgress(cur - p.min);
        sb.setPadding(ui.dp(8), ui.dp(12), ui.dp(8), ui.dp(12));
        sb.setProgressTintList(ColorStateList.valueOf(Ui.ACCENT));
        sb.setThumbTintList(ColorStateList.valueOf(Ui.ACCENT));
        sb.setProgressBackgroundTintList(ColorStateList.valueOf(Ui.LINE));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int pr, boolean user) {
                int x = p.min + pr;
                val.setText(String.valueOf(x));
                if (!user) return;
                vals.put(p.key, String.valueOf(x));
                ch.run();
            }

            public void onStartTrackingTouch(SeekBar b) {
                b.getParent().requestDisallowInterceptTouchEvent(true);
            }

            public void onStopTrackingTouch(SeekBar b) {}
        });
        v.addView(sb, ui.lp(Ui.MATCH, Ui.WRAP));
        LinearLayout ends = ui.hbox();
        ends.addView(ui.text(String.valueOf(p.min), 11.5f, Ui.MUTED, 0), ui.lp(0, Ui.WRAP, 1, 4, 0, 0, 0));
        ends.addView(ui.text(String.valueOf(p.max), 11.5f, Ui.MUTED, 0), ui.lp(Ui.WRAP, Ui.WRAP, 0, 0, 0, 4, 0));
        v.addView(ends);
        return v;
    }
}

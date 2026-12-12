package app.shortcats;

import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

final class FlowPage {
    final MainActivity a;
    final Ui ui;
    final Flow f;
    LinearLayout inputBody, stepsBox, sendBox;
    Look look;
    int open = -1;

    final Runnable saver = new Runnable() {
        public void run() { save(); }
    };

    FlowPage(MainActivity act, Flow flow) {
        a = act;
        ui = act.ui;
        f = flow;
    }

    void save() { a.persist(f); }

    void flush() {
        a.hd.removeCallbacks(saver);
        save();
    }

    void leave() {
        a.hd.removeCallbacks(saver);
        save();
        a.home();
    }

    View connector() {
        LinearLayout col = ui.vbox();
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        View top = new View(a);
        top.setBackgroundColor(Ui.ACCENT);
        col.addView(top, ui.lp(2, 10));
        final View plus = a.sc.roundPlus(new Runnable() {
            public void run() { addStep(false); }
        }, 26);
        col.addView(plus);
        View bot = new View(a);
        bot.setBackgroundColor(Ui.ACCENT);
        col.addView(bot, ui.lp(2, 10));
        return col;
    }

    View sectionHead(String icon, String title, String sub) {
        LinearLayout h = ui.hbox();
        h.addView(ui.badge(icon, 0, 44), ui.lp(44, 44, 0, 0, 0, 14, 0));
        LinearLayout col = ui.vbox();
        col.addView(ui.text(title, 17, Ui.TEXT, 1));
        col.addView(ui.text(sub, 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 2, 0, 0));
        h.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        return h;
    }

    void settingsSheet() {
        final Sheet sh = new Sheet(a, "Shortcut settings");
        sh.body.addView(identityCard(), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        View del = ui.button("Delete shortcut", "ic_trash", 3, true);
        ui.tap(del, new Runnable() {
            public void run() {
                sh.dismiss();
                a.confirm("Delete this shortcut?", "\u201c" + f.name + "\u201d will be removed. It can't be undone.", "Delete", new Runnable() {
                    public void run() {
                        a.hd.removeCallbacks(saver);
                        a.removeFlow(f);
                        a.home();
                    }
                });
            }
        });
        sh.body.addView(del, ui.lp(Ui.MATCH, Ui.WRAP));
        sh.onDismiss(new Runnable() {
            public void run() {
                if (look != null) look.flush();
            }
        });
        sh.show();
    }

    void open() {
        a.page = this;
        a.onBack = new Runnable() {
            public void run() { leave(); }
        };
        LinearLayout l = a.newPage();
        ImageView gear = ui.iconButton("ic_settings", Ui.FG);
        gear.setContentDescription("Shortcut settings");
        ui.tap(gear, new Runnable() {
            public void run() { settingsSheet(); }
        });
        l.addView(a.header("Builder", gear));
        LinearLayout ic = ui.card();
        ic.addView(sectionHead("ic_bolt", "Input", "Where it starts"));
        inputBody = ui.vbox();
        ic.addView(inputBody, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 14, 0, 0));
        l.addView(ic);
        renderInput();
        l.addView(connector(), ui.lp(Ui.MATCH, Ui.WRAP));
        LinearLayout ac = ui.card();
        ac.addView(sectionHead("ic_settings", "Actions", "What to do"), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        stepsBox = ui.vbox();
        ac.addView(stepsBox);
        ac.addView(ui.label("Send the result"), ui.lpm(Ui.MATCH, Ui.WRAP, 4, 6, 0, 8));
        sendBox = ui.vbox();
        ac.addView(sendBox);
        l.addView(ac);
        renderSteps();
        l.addView(connector(), ui.lp(Ui.MATCH, Ui.WRAP));
        View add = ui.dashed("Add step", "ic_add", 52);
        ui.tap(add, new Runnable() {
            public void run() { addStep(false); }
        });
        l.addView(add, ui.lp(Ui.MATCH, Ui.WRAP));
        View send = ui.dashed("Add action", "ic_add", 52);
        ui.tap(send, new Runnable() {
            public void run() { addStep(true); }
        });
        l.addView(send, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 10, 0, 0));
        LinearLayout test = ui.card();
        test.setBackground(ui.ripple(ui.box(Ui.SURF, 0, 20), 20));
        LinearLayout th = ui.hbox();
        LinearLayout circle = ui.hbox();
        circle.setGravity(Gravity.CENTER);
        circle.setBackground(ui.box(Ui.ACCENT, 0, 22));
        circle.addView(ui.icon("ic_play", Ui.ONACC, 22));
        th.addView(circle, ui.lp(44, 44, 0, 0, 0, 14, 0));
        LinearLayout tc = ui.vbox();
        tc.addView(ui.text("Test shortcut", 17, Ui.TEXT, 1));
        tc.addView(ui.text("Run it to make sure everything works", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 2, 0, 0));
        th.addView(tc, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        th.addView(ui.icon("ic_chevron", Ui.MUTED, 20));
        test.addView(th);
        ui.tap(test, new Runnable() {
            public void run() {
                if (f.steps.isEmpty()) a.toast("Add a step first");
                else {
                    flush();
                    FlowRun.start(a, f);
                }
            }
        });
        l.addView(test, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 18, 0, 12));
        View saveB = ui.button("Save", null, 1, true);
        ui.tap(saveB, new Runnable() {
            public void run() {
                a.hd.removeCallbacks(saver);
                a.drafts.save(f, a.sink);
                a.toast("Saved");
                leave();
            }
        });
        l.addView(saveB, ui.lp(Ui.MATCH, Ui.WRAP));
    }

    View identityCard() {
        LinearLayout c = ui.card();
        c.addView(ui.label("Name"), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 8));
        EditText name = ui.field("Shortcut name", 1, false, true);
        name.setText(f.name);
        name.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}
            public void onTextChanged(CharSequence s, int x, int y, int z) {}
            public void afterTextChanged(Editable e) {
                String t = e.toString().trim();
                f.name = t.isEmpty() ? "Untitled shortcut" : t;
                a.hd.removeCallbacks(saver);
                a.hd.postDelayed(saver, 400);
            }
        });
        c.addView(name, ui.lp(Ui.MATCH, Ui.WRAP));
        look = new Look(a, f, null);
        c.addView(look.build(), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 18, 0, 0));
        return c;
    }

    void renderInput() {
        inputBody.removeAllViews();
        int i = Math.max(0, f.srcIndex());
        Ui.Drop dr = ui.drop(Engine.SRC_TITLE[i], new Runnable() {
            public void run() { pickSource(); }
        });
        inputBody.addView(dr.view, ui.lp(Ui.MATCH, Ui.WRAP));
        inputBody.addView(ui.text(Engine.SRC_SUB[i], 12.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 9, 0, 0));
        if (f.src.equals("gen")) {
            inputBody.addView(Form.build(a, Engine.get("gen"), f.srcP, true, new Runnable() {
                public void run() { save(); }
            }), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 16, 0, 0));
        }
    }

    void pickSource() {
        final Sheet s = new Sheet(a, "Input");
        for (int i = 0; i < Engine.SRC.length; i++) {
            final int k = i;
            s.body.addView(s.item(Engine.SRC_TITLE[i], Engine.SRC_SUB[i], MainActivity.SRC_ICON[i], f.color, i == f.srcIndex(), new Runnable() {
                public void run() {
                    s.dismiss();
                    f.src = Engine.SRC[k];
                    if (f.src.equals("gen") && f.srcP.isEmpty()) f.srcP = Engine.defaults(Engine.get("gen"), true);
                    save();
                    renderInput();
                }
            }));
        }
        s.show();
    }

    void renderSteps() {
        stepsBox.removeAllViews();
        sendBox.removeAllViews();
        for (int i = 0; i < f.steps.size(); i++) {
            LinearLayout box = f.steps.get(i).isAction() ? sendBox : stepsBox;
            box.addView(stepCard(i), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
        }
        if (stepsBox.getChildCount() == 0) stepsBox.addView(ui.text("No steps. The input goes straight through.", 13, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 4, 0, 0, 10));
        if (sendBox.getChildCount() == 0) sendBox.addView(ui.text("No action. The result stays on screen.", 13, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 4, 0, 0, 10));
    }

    View badge(String icon, int grad, int size) {
        LinearLayout sq = ui.hbox();
        sq.setGravity(Gravity.CENTER);
        int fill = Palette.shortColor(grad);
        sq.setBackground(ui.box(fill, 0, 12));
        sq.addView(ui.icon(icon, Palette.on(fill), 20));
        sq.setLayoutParams(ui.lp(size, size));
        return sq;
    }

    View stepCard(final int i) {
        final Flow.Step s = f.steps.get(i);
        final Engine.Def d = s.def();
        String[] st = a.style(d.id);
        boolean on = open == i;
        LinearLayout c = ui.card();
        c.setPadding(ui.dp(12), ui.dp(10), ui.dp(12), ui.dp(on ? 14 : 10));
        LinearLayout head = ui.hbox();
        head.setBackground(ui.ripple(new ColorDrawable(0), 14));
        head.setMinimumHeight(ui.dp(52));
        head.addView(badge(st[1], Integer.parseInt(st[2]), 40), ui.lp(40, 40, 0, 0, 0, 12, 0));
        LinearLayout col = ui.vbox();
        col.addView(ui.text(d.step, 15.5f, Ui.TEXT, 1));
        final TextView sum = ui.text(a.summary(d, s.p), 12.5f, Ui.MUTED, 0);
        sum.setSingleLine();
        sum.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(sum, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        head.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        head.addView(ui.icon(on ? "ic_up" : "ic_down", Ui.MUTED, 22));
        ui.tap(head, new Runnable() {
            public void run() {
                open = open == i ? -1 : i;
                renderSteps();
            }
        });
        c.addView(head);
        if (on) {
            if (d.ps.length > 0) {
                c.addView(Form.build(a, d, s.p, true, new Runnable() {
                    public void run() {
                        sum.setText(a.summary(d, s.p));
                        save();
                    }
                }), ui.lpm(Ui.MATCH, Ui.WRAP, 4, 14, 4, 0));
            }
            LinearLayout bar = ui.hbox();
            if (i > 0 && canMove(i, i - 1)) {
                View up = ui.button("Up", "ic_up", 2, false);
                ui.tap(up, new Runnable() {
                    public void run() { move(i, i - 1); }
                });
                bar.addView(up, ui.lpm(Ui.WRAP, 36, 0, 0, 8, 0));
            }
            if (i < f.steps.size() - 1 && canMove(i, i + 1)) {
                View down = ui.button("Down", "ic_down", 2, false);
                ui.tap(down, new Runnable() {
                    public void run() { move(i, i + 1); }
                });
                bar.addView(down, ui.lpm(Ui.WRAP, 36, 0, 0, 8, 0));
            }
            bar.addView(new View(a), ui.lp(0, 1, 1, 0, 0, 0, 0));
            View rm = ui.button("Remove", "ic_trash", 3, false);
            ui.tap(rm, new Runnable() {
                public void run() {
                    f.steps.remove(i);
                    open = -1;
                    save();
                    renderSteps();
                }
            });
            bar.addView(rm);
            c.addView(bar, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 16, 0, 0));
        }
        return c;
    }

    boolean canMove(int from, int to) {
        if (to < 0 || to >= f.steps.size()) return false;
        Flow.Step x = f.steps.get(from), y = f.steps.get(to);
        if (x.isAction() != y.isAction()) return false;
        return !(Acts.launches(x.op) || Acts.launches(y.op));
    }

    void move(int from, int to) {
        Collections.swap(f.steps, from, to);
        open = to;
        save();
        renderSteps();
    }

    void addStep(boolean action) {
        final Sheet s = new Sheet(a, action ? "Add action" : "Add step");
        String last = null;
        List<Engine.Def> all = new ArrayList<Engine.Def>();
        if (action) all.addAll(Arrays.asList(Acts.DEFS));
        else for (Engine.Def d : Engine.DEFS) if (Engine.stepAllowed(d.id)) all.add(d);
        for (final Engine.Def d : all) {
            if (!d.group.equals(last)) {
                s.group(d.group);
                last = d.group;
            }
            String[] st = a.style(d.id);
            s.body.addView(s.item(d.title, d.sub, st[1], Integer.parseInt(st[2]), false, new Runnable() {
                public void run() {
                    s.dismiss();
                    insert(d.id);
                }
            }));
        }
        s.show();
    }

    int firstAction() {
        for (int i = 0; i < f.steps.size(); i++) if (f.steps.get(i).isAction()) return i;
        return -1;
    }

    int launchingAt() {
        for (int i = 0; i < f.steps.size(); i++) if (Acts.launches(f.steps.get(i).op)) return i;
        return -1;
    }

    void insert(String op) {
        Flow.Step n = new Flow.Step(op);
        int at;
        if (!n.isAction()) {
            at = firstAction();
            if (at < 0) at = f.steps.size();
        } else if (Acts.launches(op)) {
            if (launchingAt() >= 0) {
                a.toast("A shortcut can end with only one app action");
                return;
            }
            at = f.steps.size();
        } else {
            at = launchingAt();
            if (at < 0) at = f.steps.size();
        }
        f.steps.add(at, n);
        open = at;
        save();
        renderSteps();
    }
}

package app.shortcats;

import android.view.View;
import android.widget.LinearLayout;
import java.nio.charset.StandardCharsets;

final class FlowRun {
    final MainActivity a;
    final Ui ui;
    final Flow f;
    OutCard out;
    boolean built;
    boolean shared;
    int gen;
    byte[] input;
    String inName = "output";
    String[] secrets;

    static boolean ready(MainActivity act, Flow flow) {
        String bad = flow.validate();
        if (bad != null) {
            act.toast(bad);
            new FlowPage(act, flow).open();
            return false;
        }
        if (flow.steps.isEmpty()) {
            act.toast("Add a step to this shortcut first");
            new FlowPage(act, flow).open();
            return false;
        }
        return true;
    }

    static void start(MainActivity act, Flow flow) {
        if (ready(act, flow)) new FlowRun(act, flow).begin();
    }

    static void startWith(MainActivity act, Flow flow, byte[] data, String name) {
        if (!ready(act, flow)) return;
        FlowRun r = new FlowRun(act, flow);
        r.shared = true;
        r.feed(data, name);
    }

    FlowRun(MainActivity act, Flow flow) {
        a = act;
        ui = act.ui;
        f = flow;
    }

    void begin() {
        if (f.src.equals("file")) {
            a.pickFile(new MainActivity.FileCb() {
                public void start(String name, long size) {
                    show();
                    out.note("Reading file");
                    out.busy(true, true);
                }

                public void got(String name, byte[] data) { feed(data, name); }

                public void fail(String msg) {
                    if (built) {
                        out.busy(false, true);
                        out.note("The file could not be read");
                    }
                    a.toast(msg);
                }
            });
        } else if (f.src.equals("clip")) {
            CharSequence c = a.clip();
            if (c == null) {
                a.toast("Nothing copied");
                return;
            }
            feed(c.toString().getBytes(StandardCharsets.UTF_8), "output");
        } else if (f.src.equals("gen")) {
            try {
                feed(Engine.run("gen", f.srcP, new byte[0], null), "output");
            } catch (Engine.Fail e) {
                a.toast(e.getMessage());
            }
        } else {
            a.ask(f.name, "Type or paste text", false, true, true, "Run", new MainActivity.TextCb() {
                public void on(String s) { feed(s.getBytes(StandardCharsets.UTF_8), "output"); }
            });
        }
    }

    void feed(byte[] data, String name) {
        input = data;
        inName = name;
        secrets = new String[f.steps.size()];
        secret(0);
    }

    void secret(int from) {
        for (int k = from; k < f.steps.size(); k++) {
            if (!f.needsSecret(k)) continue;
            final int at = k;
            if (built) {
                out.busy(false, true);
                out.note("Waiting for a password");
            }
            a.ask("Password for " + f.steps.get(k).def().title, "Password", true, false, false, "Continue", new MainActivity.TextCb() {
                public void on(String s) {
                    secrets[at] = s;
                    secret(at + 1);
                }
            });
            return;
        }
        execute();
    }

    void show() {
        if (built) return;
        built = true;
        a.page = this;
        a.onBack = new Runnable() {
            public void run() {
                gen++;
                if (a.drafts.isDraft(f.id)) new FlowPage(a, f).open();
                else a.home();
            }
        };
        LinearLayout l = a.newPage();
        View edit = ui.iconButton("ic_edit", Ui.MUTED);
        edit.setLayoutParams(ui.lpm(44, 44, 0, 0, -8, 0));
        ui.tap(edit, new Runnable() {
            public void run() {
                gen++;
                new FlowPage(a, f).open();
            }
        });
        l.addView(a.header(f.name, edit));
        l.addView(ui.text(f.route(), 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 2, -4, 0, 16));
        out = new OutCard(a, "Result", true);
        View again = ui.button("Run again", "ic_refresh", 2, false);
        ui.tap(again, new Runnable() {
            public void run() {
                gen++;
                FlowRun r = new FlowRun(a, f);
                if (shared) {
                    r.shared = true;
                    r.feed(input, inName);
                } else r.begin();
            }
        });
        out.addAction(again);
        l.addView(out.view);
    }

    void execute() {
        show();
        final int my = ++gen;
        out.note("Running");
        out.busy(true, true);
        final boolean saveable = saveable();
        new Thread() {
            public void run() {
                Res r;
                String name = "output";
                Flow.Out o = null;
                try {
                    o = f.run(input, inName, secrets, null);
                    r = Res.of(o.data);
                    name = o.name;
                } catch (Engine.Fail e) {
                    r = Res.error(e.getMessage());
                }
                final Res fr = r;
                final String fn = name;
                final Flow.Out fo = o;
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        if (my != gen) return;
                        out.show(fr, saveable, fn);
                        if (fo != null) runActions(fo, fn, my);
                    }
                });
            }
        }.start();
    }

    boolean saveable() {
        boolean s = false;
        for (Flow.Step st : f.steps) {
            if (st.isAction()) break;
            s = st.def().save;
        }
        return s;
    }

    void runActions(Flow.Out o, String name, int my) {
        for (Flow.Step s : f.actions()) {
            if (my != gen) return;
            String err = ActRun.run(a, s, o);
            if (err != null) {
                out.show(Res.error(err), false, name);
                return;
            }
        }
    }
}

package app.shortcats;

import android.graphics.drawable.ColorDrawable;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Screens {
    final MainActivity a;
    final Ui ui;
    String galQ = "", galCat = "All";

    Screens(MainActivity act) {
        a = act;
        ui = act.ui;
    }

    LinearLayout begin(int tab) {
        a.tab = tab;
        a.page = null;
        a.onBack = tab == MainActivity.T_HOME ? null : new Runnable() {
            public void run() { a.showTab(tab == MainActivity.T_SETTINGS ? a.settingsFrom : MainActivity.T_HOME); }
        };
        a.setNav(true, tab);
        return a.newPage();
    }

    View bigTitle(String t, View right) {
        LinearLayout r = ui.hbox();
        r.addView(ui.text(t, 32, Ui.TEXT, 2), ui.lp(0, Ui.WRAP, 1, 2, 0, 0, 0));
        if (right != null) r.addView(right);
        r.setLayoutParams(ui.lpm(Ui.MATCH, 52, 0, 4, 0, 12));
        return r;
    }

    View gear() {
        ImageView gear = ui.iconButton("ic_settings", Ui.FG);
        gear.setContentDescription("Settings");
        ui.tap(gear, new Runnable() {
            public void run() {
                if (a.tab != MainActivity.T_SETTINGS) a.settingsFrom = a.tab;
                a.showTab(MainActivity.T_SETTINGS);
            }
        });
        gear.setLayoutParams(ui.lpm(44, 44, 0, 0, -6, 0));
        return gear;
    }

    View roundPlus(final Runnable r, int size) {
        LinearLayout c = ui.hbox();
        c.setGravity(Gravity.CENTER);
        c.setBackground(ui.pressable(Ui.ACCENT, 0, size / 2f));
        c.addView(ui.icon("ic_add", Ui.ONACC, size / 2));
        c.setLayoutParams(ui.lp(size, size));
        c.setContentDescription("New");
        ui.tap(c, r);
        return c;
    }

    void fab(final Runnable r) {
        View f = roundPlus(r, 60);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(ui.dp(60), ui.dp(60), Gravity.BOTTOM | Gravity.END);
        p.rightMargin = ui.dp(20);
        p.bottomMargin = ui.dp(18);
        f.setElevation(ui.dp(6));
        a.stage.addView(f, p);
    }

    EditText searchBox(LinearLayout parent, String hint, String start, final Ui.TextIn cb) {
        LinearLayout box = ui.hbox();
        box.setBackground(ui.box(Ui.SURF, 0, 26));
        box.setPadding(ui.dp(16), 0, ui.dp(14), 0);
        box.addView(ui.icon("ic_search", Ui.MUTED, 22), ui.lp(22, 22, 0, 0, 0, 12, 0));
        final EditText e = ui.field(hint, 1, false, false);
        e.setText(start);
        e.setTextSize(16);
        box.addView(e, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}

            public void onTextChanged(CharSequence s, int x, int y, int z) {}

            public void afterTextChanged(Editable s) { cb.on(s.toString()); }
        });
        parent.addView(box, ui.lpm(Ui.MATCH, 52, 0, 0, 0, 14));
        return e;
    }

    View chips(List<String> names, String sel, final Ui.TextIn pick) {
        HorizontalScrollView hs = new HorizontalScrollView(a);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setOverScrollMode(View.OVER_SCROLL_NEVER);
        LinearLayout row = ui.hbox();
        for (final String n : names) {
            boolean on = n.equals(sel);
            TextView t = ui.text(n, 15, on ? Ui.ONACC : Ui.TEXT, 1);
            t.setGravity(Gravity.CENTER);
            t.setPadding(ui.dp(18), 0, ui.dp(18), 0);
            t.setBackground(ui.pressable(on ? Ui.ACCENT : Ui.SURF, 0, 20));
            t.setMinimumHeight(ui.dp(40));
            ui.tap(t, new Runnable() {
                public void run() { pick.on(n); }
            });
            row.addView(t, ui.lpm(Ui.WRAP, 40, 0, 0, 8, 0));
        }
        hs.addView(row);
        hs.setLayoutParams(ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 14));
        return hs;
    }

    void home() {
        LinearLayout l = begin(MainActivity.T_HOME);
        LinearLayout top = ui.hbox();
        top.addView(a.logoMark(48), ui.lp(48, 48, 0, 0, 0, 14, 0));
        top.addView(ui.text("Shortcats", 26, Ui.TEXT, 2), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        top.addView(gear());
        l.addView(top, ui.lpm(Ui.MATCH, 52, 0, 0, 0, 18));
        LinearLayout hello = ui.hbox();
        hello.addView(ui.text("Hello!", 40, Ui.TEXT, 2));
        l.addView(hello, ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 6));
        l.addView(ui.text("Today is a great day to simplify your routine.", 18, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 40, 20));
        final List<Flow> flows = a.store.flows();
        Shortcuts.publish(a, flows);
        final LinearLayout list = ui.vbox();
        final TextView head = ui.text("My shortcuts", 21, Ui.TEXT, 2);
        searchBox(l, "Search shortcuts...", "", new Ui.TextIn() {
            public void on(String q) { fillHome(list, flows, q, head); }
        });
        l.addView(head, ui.lpm(Ui.MATCH, Ui.WRAP, 2, 6, 0, 8));
        l.addView(list);
        l.setPadding(l.getPaddingLeft(), l.getPaddingTop(), l.getPaddingRight(), ui.dp(100));
        fillHome(list, flows, "", head);
        fab(new Runnable() {
            public void run() { a.newFlow(); }
        });
    }

    void fillHome(final LinearLayout list, final List<Flow> flows, String q, TextView head) {
        list.removeAllViews();
        q = q.toLowerCase(java.util.Locale.ROOT).trim();
        if (flows.isEmpty()) {
            LinearLayout c = ui.card();
            c.addView(ui.text("No shortcuts yet", 17, Ui.TEXT, 2));
            c.addView(ui.text("A shortcut takes text or a file, changes it step by step, and sends the result to another app.", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 8, 0, 16));
            View b = ui.button("Create a shortcut", "ic_add", 1, true);
            ui.tap(b, new Runnable() {
                public void run() { a.newFlow(); }
            });
            c.addView(b);
            list.addView(c);
            return;
        }
        final List<Flow> shown = new ArrayList<Flow>();
        for (Flow f : flows) {
            if (!q.isEmpty() && !(f.name + " " + f.route()).toLowerCase(java.util.Locale.ROOT).contains(q)) continue;
            shown.add(f);
        }
        if (shown.isEmpty()) {
            list.addView(ui.text("No shortcuts match", 14.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 4, 10, 0, 0));
            return;
        }
        List<View> tiles = new ArrayList<View>();
        for (final Flow f : shown) {
            final FrameLayout wrap = new FrameLayout(a);
            View tile = ui.tileFlat(f.name, f.route(), Cat.iconOf(f), f.color, f.shape);
            ui.tap(wrap, new Runnable() {
                public void run() { FlowRun.start(a, f); }
            });
            wrap.addView(tile, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
            tile.setClickable(false);
            ImageView more = ui.icon("ic_more", Ui.MUTED, 18);
            more.setPadding(ui.dp(8), ui.dp(8), ui.dp(8), ui.dp(8));
            more.setBackground(ui.ripple(new ColorDrawable(0), 17));
            more.setContentDescription("More");
            ui.tap(more, new Runnable() {
                public void run() { a.flowMenu(f, wrap); }
            });
            FrameLayout.LayoutParams mp = new FrameLayout.LayoutParams(ui.dp(34), ui.dp(34), Gravity.TOP | Gravity.END);
            mp.topMargin = ui.dp(8);
            mp.rightMargin = ui.dp(6);
            wrap.addView(more, mp);
            tiles.add(wrap);
        }
        if (q.isEmpty()) {
            Reorder ro = new Reorder(tiles, ui.d, new Reorder.Done() {
                public void moved(int from, int to) {
                    Order.move(flows, from, to);
                    a.store.save(flows);
                    Shortcuts.publish(a, flows);
                    fillHome(list, flows, "", null);
                }
            });
            for (int i = 0; i < tiles.size(); i++) ro.attach(i);
        }
        a.grid(list, tiles);
    }

    void gallery() {
        LinearLayout l = begin(MainActivity.T_GALLERY);
        l.addView(bigTitle("Gallery", gear()));
        final LinearLayout list = ui.vbox();
        searchBox(l, "Search templates...", galQ, new Ui.TextIn() {
            public void on(String q) {
                galQ = q;
                fillGallery(list);
            }
        });
        List<String> names = new ArrayList<String>();
        names.add("All");
        Flow[] ts = Flow.templates();
        for (String c : Cat.FLOWS) {
            for (Flow t : ts) {
                if (Cat.ofFlow(t).equals(c)) {
                    names.add(c);
                    break;
                }
            }
        }
        if (!names.contains(galCat)) galCat = "All";
        l.addView(chips(names, galCat, new Ui.TextIn() {
            public void on(String c) {
                galCat = c;
                gallery();
            }
        }));
        l.addView(list);
        fillGallery(list);
    }

    void fillGallery(LinearLayout list) {
        list.removeAllViews();
        String q = galQ.toLowerCase(java.util.Locale.ROOT).trim();
        Flow[] ts = Flow.templates();
        boolean any = false;
        for (final String c : Cat.FLOWS) {
            if (!galCat.equals("All") && !galCat.equals(c)) continue;
            List<View> cards = new ArrayList<View>();
            for (final Flow t : ts) {
                if (!Cat.ofFlow(t).equals(c)) continue;
                if (!q.isEmpty() && !(t.name + " " + t.desc).toLowerCase(java.util.Locale.ROOT).contains(q)) continue;
                cards.add(templateCard(t));
            }
            if (cards.isEmpty()) continue;
            any = true;
            LinearLayout hr = ui.hbox();
            hr.addView(ui.text(c, 21, Ui.TEXT, 2), ui.lp(0, Ui.WRAP, 1, 2, 0, 0, 0));
            if (galCat.equals("All")) {
                TextView all = ui.text("All", 15, Ui.MUTED, 1);
                all.setPadding(ui.dp(8), ui.dp(8), ui.dp(2), ui.dp(8));
                ui.tap(all, new Runnable() {
                    public void run() {
                        galCat = c;
                        gallery();
                    }
                });
                hr.addView(all);
                hr.addView(ui.icon("ic_chevron", Ui.MUTED, 18));
            }
            list.addView(hr, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 6, 0, 8));
            a.grid(list, cards);
        }
        if (!any) list.addView(ui.text("No templates match", 14.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 4, 10, 0, 0));
    }

    View templateCard(final Flow t) {
        final Runnable add = new Runnable() {
            public void run() {
                if (t.name.equals("Blank shortcut")) t.name = "Untitled shortcut";
                a.openDraft(t);
            }
        };
        LinearLayout c = ui.vbox();
        c.setBackground(ui.ripple(ui.box(Ui.SURF, 0, 22), 22));
        c.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14));
        c.setMinimumHeight(ui.dp(150));
        c.addView(ui.icon(Cat.iconOf(t), Ui.FG, 30), ui.lp(30, 30));
        c.addView(ui.text(t.name, 16, Ui.TEXT, 2), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 12, 0, 0));
        TextView d = ui.text(t.desc, 12.5f, Ui.MUTED, 0);
        d.setMaxLines(2);
        d.setEllipsize(TextUtils.TruncateAt.END);
        c.addView(d, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 0));
        View sp = new View(a);
        c.addView(sp, ui.lp(1, 0, 1, 0, 0, 0, 0));
        View plus = roundPlus(add, 38);
        ((LinearLayout.LayoutParams) plus.getLayoutParams()).gravity = Gravity.END;
        c.addView(plus);
        ui.tap(c, add);
        return c;
    }

    View line(int leftDp) {
        View v = new View(a);
        v.setBackgroundColor(Ui.LINE);
        v.setLayoutParams(ui.lpm(Ui.MATCH, 1, leftDp, 0, 0, 0));
        return v;
    }

    static final String[] POPULAR = {"enc", "hash", "aes"};

    void tools() {
        final LinearLayout l = begin(MainActivity.T_TOOLS);
        a.toolsBack = new Runnable() {
            public void run() { a.showTab(MainActivity.T_TOOLS); }
        };
        l.addView(bigTitle("Tools", gear()));
        final LinearLayout list = ui.vbox();
        a.search = searchBox(l, "Search tools...", "", new Ui.TextIn() {
            public void on(String q) { fillTools(list, q); }
        });
        l.addView(list);
        fillTools(list, "");
    }

    void fillTools(LinearLayout list, String q) {
        list.removeAllViews();
        q = q.toLowerCase(java.util.Locale.ROOT).trim();
        if (!q.isEmpty()) {
            List<Engine.Def> hits = new ArrayList<Engine.Def>();
            for (Engine.Def d : Engine.DEFS) if ((d.title + " " + d.sub + " " + a.style(d.id)[3]).toLowerCase(java.util.Locale.ROOT).contains(q)) hits.add(d);
            if (hits.isEmpty()) list.addView(ui.text("No tools match", 14.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 4, 10, 0, 0));
            for (Engine.Def d : hits) list.addView(toolRow(d), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
            return;
        }
        List<View> cards = new ArrayList<View>();
        for (int i = 0; i < Cat.TOOLS.length; i++) cards.add(categoryCard(i));
        a.grid(list, cards);
        Set<String> pins = a.store.pins();
        List<Engine.Def> pop = new ArrayList<Engine.Def>();
        for (Engine.Def d : Engine.DEFS) if (pins.contains(d.id)) pop.add(d);
        boolean pinned = !pop.isEmpty();
        if (!pinned) for (String id : POPULAR) pop.add(Engine.get(id));
        list.addView(ui.text(pinned ? "Pinned tools" : "Popular tools", 21, Ui.TEXT, 2), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 12, 0, 10));
        for (Engine.Def d : pop) list.addView(toolRow(d), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
    }

    View categoryCard(final int i) {
        final String name = Cat.TOOLS[i];
        LinearLayout r = ui.hbox();
        r.setBackground(ui.pressable(Ui.SURF, 0, 22));
        r.setPadding(ui.dp(12), ui.dp(14), ui.dp(10), ui.dp(14));
        r.addView(ui.badge(Cat.TOOL_ICONS[i], 0, 44), ui.lp(44, 44, 0, 0, 0, 10, 0));
        LinearLayout col = ui.vbox();
        TextView t = ui.text(name, 15.5f, Ui.TEXT, 1);
        t.setSingleLine();
        t.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(t);
        int n = Cat.tools(name).size();
        col.addView(ui.text(name.equals("QR Codes") ? "Create and scan" : n + (n == 1 ? " tool" : " tools"), 13, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        r.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 4, 0));
        r.addView(ui.icon("ic_chevron", Ui.MUTED, 18));
        ui.tap(r, new Runnable() {
            public void run() {
                if (name.equals("QR Codes")) a.qr.home();
                else category(name);
            }
        });
        return r;
    }

    void category(final String name) {
        a.tab = MainActivity.T_TOOLS;
        a.page = "category";
        a.onBack = new Runnable() {
            public void run() { a.showTab(MainActivity.T_TOOLS); }
        };
        a.toolsBack = new Runnable() {
            public void run() { category(name); }
        };
        a.setNav(true, MainActivity.T_TOOLS);
        LinearLayout l = a.newPage();
        l.addView(a.header(name));
        for (Engine.Def d : Cat.tools(name)) l.addView(toolRow(d), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
    }

    View toolRow(final Engine.Def d) {
        final LinearLayout row = ui.hbox();
        row.setBackground(ui.pressable(Ui.SURF, 0, 22));
        row.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        row.setMinimumHeight(ui.dp(72));
        row.addView(ui.badge(a.style(d.id)[1], 0, 48), ui.lp(48, 48, 0, 0, 0, 16, 0));
        LinearLayout col = ui.vbox();
        col.addView(ui.text(d.title, 17, Ui.TEXT, 1));
        col.addView(ui.text(d.sub, 14, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        row.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        row.addView(ui.icon("ic_chevron", Ui.MUTED, 22));
        ui.tap(row, new Runnable() {
            public void run() { a.openTool(d); }
        });
        ui.longPress(row, new Runnable() {
            public void run() { a.toolMenu(d, row); }
        });
        return row;
    }

    View settingsRow(String icon, String title, final Runnable r) {
        LinearLayout row = ui.hbox();
        row.setMinimumHeight(ui.dp(60));
        row.setPadding(ui.dp(16), 0, ui.dp(14), 0);
        row.setBackground(ui.ripple(new ColorDrawable(0), 22));
        row.addView(ui.icon(icon, Ui.TEXT, 24), ui.lp(24, 24, 0, 0, 0, 18, 0));
        row.addView(ui.text(title, 17, Ui.TEXT, 0), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        row.addView(ui.icon("ic_chevron", Ui.MUTED, 22));
        ui.tap(row, r);
        return row;
    }

    LinearLayout group(View... rows) {
        LinearLayout g = ui.vbox();
        g.setBackground(ui.box(Ui.SURF, 0, 22));
        for (int i = 0; i < rows.length; i++) {
            if (i > 0) g.addView(line(58));
            g.addView(rows[i]);
        }
        return g;
    }

    void settings() {
        LinearLayout l = begin(MainActivity.T_SETTINGS);
        l.addView(bigTitle("Settings", null));
        LinearLayout about = ui.hbox();
        about.setBackground(ui.pressable(Ui.SURF, 0, 22));
        about.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14));
        about.addView(a.logoMark(60), ui.lp(60, 60, 0, 0, 0, 16, 0));
        LinearLayout col = ui.vbox();
        col.addView(ui.text("Shortcats", 20, Ui.TEXT, 2));
        col.addView(ui.text("open source & offline", 15, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        about.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        about.addView(ui.icon("ic_chevron", Ui.MUTED, 22));
        ui.tap(about, new Runnable() {
            public void run() { about(); }
        });
        l.addView(about, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 18));
        l.addView(group(
            settingsRow(Ui.LIGHT ? "ic_sun" : "ic_moon", "Appearance", new Runnable() {
                public void run() { appearance(); }
            }),
            settingsRow("ic_shield", "Privacy", new Runnable() {
                public void run() { privacy(); }
            }),
            settingsRow("ic_link", "Integrations", new Runnable() {
                public void run() { integrations(); }
            })), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 14));
        l.addView(group(settingsRow("ic_swap", "Import / Export", new Runnable() {
            public void run() { transfer(); }
        })), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 14));
        l.addView(group(settingsRow("ic_info", "Credits", new Runnable() {
            public void run() { a.credits(); }
        })));
    }

    LinearLayout sub(String title) {
        a.tab = MainActivity.T_SETTINGS;
        a.page = "settings-sub";
        a.onBack = new Runnable() {
            public void run() { settings(); }
        };
        a.setNav(true, MainActivity.T_SETTINGS);
        LinearLayout l = a.newPage();
        l.addView(a.header(title));
        return l;
    }

    void appearance() {
        LinearLayout l = sub("Appearance");
        l.addView(ui.text("Theme", 21, Ui.TEXT, 2), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 4, 0, 12));
        String[] names = {"Light", "Dark", "System"}, subs = {"Classic mode", "For comfortable reading in the dark", "Follows device settings"}, icons = {"ic_sun", "ic_moon", "ic_contrast"};
        int cur = a.store.theme();
        for (int i = 0; i < 3; i++) {
            final int k = i;
            boolean on = cur == i;
            LinearLayout r = ui.hbox();
            r.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
            r.setBackground(ui.pressable(on ? Palette.wash(Ui.ACCENT, Ui.SURF, 0.16f) : 0, 0, 22));
            r.addView(radio(on), ui.lp(26, 26, 0, 0, 0, 14, 0));
            LinearLayout sq = ui.hbox();
            sq.setGravity(Gravity.CENTER);
            sq.setBackground(ui.box(Ui.RAISED, 0, 14));
            sq.addView(ui.icon(icons[i], Ui.TEXT, 24));
            r.addView(sq, ui.lp(48, 48, 0, 0, 0, 14, 0));
            LinearLayout col = ui.vbox();
            col.addView(ui.text(names[i], 17, Ui.TEXT, 1));
            col.addView(ui.text(subs[i], 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 2, 0, 0));
            r.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
            ui.tap(r, new Runnable() {
                public void run() {
                    a.store.theme(k);
                    a.applyTheme();
                    appearance();
                }
            });
            l.addView(r, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 6));
        }
        l.addView(line(0), ui.lpm(Ui.MATCH, 1, 0, 12, 0, 18));
        l.addView(ui.text("Accent color", 21, Ui.TEXT, 2), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 14));
        LinearLayout row = ui.hbox();
        int sel = a.store.accent();
        for (int i = 0; i < Palette.ACCENTS; i++) {
            final int k = i;
            FrameLayout f = new FrameLayout(a);
            View dot = new View(a);
            if (i == Palette.MULTI) {
                android.graphics.drawable.GradientDrawable sw = new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TL_BR, new int[]{0xFFFF4D6D, 0xFFFFB020, 0xFF5ED38F, 0xFF3B82F6, 0xFF8B6CFF});
                sw.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                dot.setBackground(sw);
            } else dot.setBackground(ui.box(Palette.swatch(i), 0, 100));
            f.addView(dot, new FrameLayout.LayoutParams(ui.dp(34), ui.dp(34), Gravity.CENTER));
            if (i == sel) {
                View ring = new View(a);
                android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
                g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
                g.setStroke(ui.dp(3), Ui.TEXT);
                ring.setBackground(g);
                f.addView(ring, new FrameLayout.LayoutParams(ui.dp(44), ui.dp(44), Gravity.CENTER));
            }
            f.setContentDescription(Palette.ACCENT_NAMES[i]);
            ui.tap(f, new Runnable() {
                public void run() {
                    a.store.accent(k);
                    a.applyTheme();
                    appearance();
                }
            });
            row.addView(f, ui.lp(0, 56, 1, 0, 0, 0, 0));
        }
        l.addView(row, ui.lp(Ui.MATCH, Ui.WRAP));
    }

    View radio(boolean on) {
        FrameLayout f = new FrameLayout(a);
        View ring = new View(a);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        g.setStroke(ui.dp(2), on ? Ui.ACCENT : Ui.MUTED);
        ring.setBackground(g);
        f.addView(ring, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        if (on) {
            View dot = new View(a);
            dot.setBackground(ui.box(Ui.ACCENT, 0, 100));
            f.addView(dot, new FrameLayout.LayoutParams(ui.dp(12), ui.dp(12), Gravity.CENTER));
        }
        return f;
    }

    void privacy() {
        LinearLayout l = sub("Privacy");
        LinearLayout priv = ui.card();
        priv.addView(ui.text("Screenshots", 16.5f, Ui.TEXT, 2));
        priv.addView(ui.text("Blocked hides results in screenshots and recents.", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 12));
        Ui.Seg sg = ui.seg(new String[]{"Blocked", "Allowed"}, a.store.allowShots() ? 1 : 0, new Ui.Pick() {
            public void on(int i) {
                a.store.allowShots(i == 1);
                a.applyShots();
            }
        });
        priv.addView(sg.view);
        l.addView(priv, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        LinearLayout n = ui.card();
        n.addView(ui.text("Everything stays on this device", 16.5f, Ui.TEXT, 2));
        n.addView(ui.text("Shortcats has no account and does not use the network. Camera access is used only on the Scan screen. Pinned shortcuts show their name on the launcher.", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 0));
        l.addView(n);
    }

    void integrations() {
        LinearLayout l = sub("Integrations");
        String[][] rows = {
            {"ic_share", "Share menu", "Send text or a file to Shortcats from any app, then pick a shortcut to run on it."},
            {"ic_add", "Home screen", "Open a shortcut's menu and choose Add to home screen to run it from the launcher."},
            {"ic_grid", "Other apps", "A shortcut can open links, write an email or message, start a call, add a calendar event, or pass its result to another app."}};
        for (String[] r : rows) {
            LinearLayout c = ui.hbox();
            c.setBackground(ui.box(Ui.SURF, 0, 22));
            c.setPadding(ui.dp(14), ui.dp(14), ui.dp(16), ui.dp(14));
            c.setGravity(Gravity.TOP);
            c.addView(ui.badge(r[0], 0, 44), ui.lp(44, 44, 0, 0, 0, 14, 0));
            LinearLayout col = ui.vbox();
            col.addView(ui.text(r[1], 17, Ui.TEXT, 2));
            col.addView(ui.text(r[2], 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 0));
            c.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
            l.addView(c, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
        }
    }

    void transfer() {
        LinearLayout l = sub("Import / Export");
        LinearLayout ex = ui.card();
        ex.addView(ui.text("Export shortcuts", 16.5f, Ui.TEXT, 2));
        ex.addView(ui.text("Save all your shortcuts in one backup file. Passwords are never included.", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 14));
        View eb = ui.button("Export", "ic_save", 1, true);
        ui.tap(eb, new Runnable() {
            public void run() {
                try {
                    List<Flow> all = a.store.flows();
                    if (all.isEmpty()) a.toast("No shortcuts to export");
                    else a.save(Flow.exportAll(all).getBytes(java.nio.charset.StandardCharsets.UTF_8), "shortcats-backup.json");
                } catch (Exception e) {
                    a.toast("Could not make the backup");
                }
            }
        });
        ex.addView(eb);
        l.addView(ex, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        LinearLayout im = ui.card();
        im.addView(ui.text("Import shortcuts", 16.5f, Ui.TEXT, 2));
        im.addView(ui.text("Add the shortcuts from a backup file. Yours are kept; nothing is overwritten.", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 14));
        View ib = ui.button("Import", "ic_file", 2, true);
        ui.tap(ib, new Runnable() {
            public void run() { doImport(); }
        });
        im.addView(ib);
        l.addView(im, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        LinearLayout data = ui.card();
        final int pins = a.store.pins().size(), flows = a.store.flows().size();
        data.addView(a.dataRow("Pinned tools", pins + " pinned", pins > 0 ? "Clear" : null, new Runnable() {
            public void run() {
                a.store.clearPins();
                transfer();
            }
        }));
        data.addView(a.divider());
        data.addView(a.dataRow("Shortcuts", flows + (flows == 1 ? " shortcut" : " shortcuts"), flows > 0 ? "Delete all" : null, new Runnable() {
            public void run() {
                a.confirm("Delete all shortcuts?", "This removes every shortcut you created. It can't be undone.", "Delete all", new Runnable() {
                    public void run() {
                        a.removeAllFlows();
                        transfer();
                    }
                });
            }
        }));
        l.addView(data);
    }

    void doImport() {
        a.pickFile(new MainActivity.FileCb() {
            public void start(String name, long size) {}

            public void got(String name, byte[] data) {
                try {
                    Set<String> ids = new HashSet<String>();
                    for (Flow f : a.store.flows()) ids.add(f.id);
                    List<Flow> in = Flow.importAll(new String(data, java.nio.charset.StandardCharsets.UTF_8), ids);
                    for (Flow f : in) a.store.put(f);
                    Shortcuts.publish(a, a.store.flows());
                    a.toast(in.size() == 1 ? "Imported 1 shortcut" : "Imported " + in.size() + " shortcuts");
                    transfer();
                } catch (Exception e) {
                    a.toast("This is not a Shortcats backup");
                }
            }

            public void fail(String msg) { a.toast(msg); }
        });
    }

    void about() {
        LinearLayout l = sub("About");
        LinearLayout c = ui.card();
        LinearLayout r = ui.hbox();
        r.setGravity(Gravity.TOP);
        r.addView(ui.icon("ic_bolt", Ui.FG, 34), ui.lp(34, 34, 0, 2, 0, 16, 0));
        r.addView(ui.text("Create quick commands for actions you use every day. Your shortcuts stay on your device and work offline.", 16.5f, Ui.TEXT, 0), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        c.addView(r);
        View b = ui.button("Create shortcut", null, 1, true);
        ui.tap(b, new Runnable() {
            public void run() { a.newFlow(); }
        });
        c.addView(b, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 16, 0, 0));
        l.addView(c, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 40));
        LinearLayout mid = ui.vbox();
        mid.setGravity(Gravity.CENTER_HORIZONTAL);
        mid.addView(a.logoMark(150), ui.lp(150, 150));
        l.addView(mid, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 40));
        String v = "";
        try {
            v = a.getPackageManager().getPackageInfo(a.getPackageName(), 0).versionName;
        } catch (Exception e) {
        }
        TextView ver = ui.text("Version " + v, 15, Ui.TEXT, 0);
        ver.setGravity(Gravity.CENTER);
        l.addView(ver, ui.lp(Ui.MATCH, Ui.WRAP));
        LinearLayout links = ui.hbox();
        links.setGravity(Gravity.CENTER);
        links.addView(a.link("ic_github", "GitHub", "https://github.com/steroideed/shortcats"));
        links.addView(ui.text("by", 14, Ui.MUTED, 0), ui.lpm(Ui.WRAP, Ui.WRAP, 4, 0, 4, 0));
        links.addView(a.link("ic_x", "X", "https://x.com/steroideed"));
        l.addView(links, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 0));
        TextView lic = ui.text("GPL-3.0", 12.5f, Ui.MUTED, 0);
        lic.setGravity(Gravity.CENTER);
        l.addView(lic, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 0));
    }
}

package app.shortcats;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.MimeTypeMap;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    static final int MAX = 32 << 20;
    static final int REQ_OPEN = 1, REQ_SAVE = 2;
    static final String ACT_RUN = "app.shortcats.RUN";

    static final int T_HOME = 0, T_GALLERY = 1, T_TOOLS = 2, T_SETTINGS = 3, REQ_CAMERA = 3;
    static final String[] TAB_NAMES = {"Home", "Gallery", "Tools"};
    static final String[] TAB_ICONS = {"ic_home", "ic_grid", "ic_tools"};

    static final String[][] STYLE = {
        {"enc", "ic_swap", "5", "base64 base32 base58 hex url html escape encode decode"},
        {"hash", "ic_hash", "3", "md5 sha1 sha2 sha256 sha3 keccak shake crc adler hmac checksum digest"},
        {"zip", "ic_archive", "2", "gzip gunzip deflate inflate zlib compress decompress"},
        {"aes", "ic_lock", "0", "aes gcm cipher crypto encrypt decrypt password"},
        {"kdf", "ic_key", "7", "pbkdf2 password salt key derive"},
        {"pwhash", "ic_key", "5", "password hash argon2 argon2id argon2i argon2d bcrypt scrypt verify check"},
        {"qr", "ic_qr", "6", "qr code barcode scan read create generate image"},
        {"json", "ic_braces", "1", "json validate pretty format minify"},
        {"jsoncmp", "ic_braces", "6", "json compare diff difference"},
        {"ecdsa", "ic_key", "3", "ecdsa sign verify signature elliptic curve p256 key"},
        {"jwt", "ic_shield", "4", "jwt token jws bearer"},
        {"case", "ic_text", "9", "camel snake kebab pascal upper lower constant"},
        {"gen", "ic_dice", "6", "uuid guid password random generate"},
        {"time", "ic_clock", "8", "time unix epoch date iso timestamp"},
        {"replace", "ic_swap", "8", "find replace regex substitute"},
        {"lines", "ic_list", "8", "sort dedupe unique trim reverse number lines"},
        {"wrap", "ic_text", "9", "add prefix suffix before after"},
        {"count", "ic_hash", "2", "count words characters lines bytes length"},
        {"extract", "ic_link", "5", "extract links urls emails numbers hashtags"},
        {"copy", "ic_copy", "2", "copy clipboard"},
        {"share", "ic_share", "1", "share send"},
        {"to_app", "ic_share", "0", "send to app"},
        {"open_app", "ic_grid", "4", "open launch app"},
        {"url", "ic_link", "9", "open link url web map"},
        {"search", "ic_search", "9", "search web"},
        {"mail", "ic_mail", "1", "email mail"},
        {"sms", "ic_message", "3", "message sms text"},
        {"dial", "ic_phone", "3", "call phone dial"},
        {"event", "ic_calendar", "6", "calendar event"},
        {"settings", "ic_settings", "8", "settings wifi bluetooth display"}};

    static final String[] SRC_ICON = {"ic_text", "ic_file", "ic_paste", "ic_dice"};

    interface FileCb {
        void start(String name, long size);
        void got(String name, byte[] data);
        void fail(String msg);
    }

    interface TextCb { void on(String s); }

    Ui ui;
    Store store;
    FrameLayout root, stage;
    Handler hd = new Handler(Looper.getMainLooper());
    Object page;
    Runnable onBack;
    FileCb fileCb;
    byte[] saveData;
    EditText search;
    boolean keyboardUp, navWanted;
    int tab, navSel;
    int settingsFrom = T_HOME;
    LinearLayout navWrap;
    Screens sc;
    QrScreens qr;
    Runnable toolsBack;

    final Runnable goHome = new Runnable() {
        public void run() { home(); }
    };

    protected void onCreate(Bundle b) {
        super.onCreate(b);
        store = new Store(getSharedPreferences("s", 0));
        CrashLog.install(getApplicationContext());
        store.useVault(new Vault(getFilesDir(), "qrs", new AndroidKeys()));
        applyTheme();
        ui = new Ui(this);
        sc = new Screens(this);
        qr = new QrScreens(this);
        applyShots();
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        stage = new FrameLayout(this);
        root.addView(stage, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        navWrap = new LinearLayout(this);
        navWrap.setOrientation(LinearLayout.VERTICAL);
        root.addView(navWrap, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP, Gravity.BOTTOM));
        buildNav();
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
                boolean up = in.getSystemWindowInsetBottom() > ui.dp(120);
                if (up != keyboardUp) {
                    keyboardUp = up;
                    applyNav();
                    if (page instanceof ToolPage) ((ToolPage) page).keyboard(up);
                }
                if (up) v.post(showFocus);
                return in;
            }
        });
        setContentView(root);
        home();
        if (b == null) handleIntent(getIntent());
    }

    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        handleIntent(i);
    }

    void handleIntent(Intent i) {
        if (i == null || i.getAction() == null) return;
        String act = i.getAction();
        setIntent(new Intent());
        try {
            if (Intent.ACTION_SEND.equals(act)) takeShared(i);
            else if (ACT_RUN.equals(act)) {
                Intent now = runGate.offer(i, hasWindowFocus());
                if (now != null) runFromIntent(now);
            }
        } catch (Exception e) {
        }
    }

    void runFromIntent(Intent i) {
        String t = i.getStringExtra("t");
        String id = i.getStringExtra("id");
        if (t == null || id == null) return;
        if (!java.security.MessageDigest.isEqual(t.getBytes(StandardCharsets.UTF_8), store.token().getBytes(StandardCharsets.UTF_8))) return;
        Flow f = store.flow(id);
        if (f == null) {
            toast("This shortcut no longer exists");
            home();
            return;
        }
        FlowRun.start(this, f);
    }

    final RunGate<Intent> runGate = new RunGate<Intent>();

    // The clipboard is only readable while the window has focus.
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        Intent i = runGate.focus(hasFocus);
        if (i != null) {
            try {
                runFromIntent(i);
            } catch (Exception e) {
            }
        }
    }

    void takeShared(Intent i) {
        CharSequence tx = i.getCharSequenceExtra(Intent.EXTRA_TEXT);
        if (tx != null && tx.length() > 0) {
            chooseFlow(tx.toString().getBytes(StandardCharsets.UTF_8), "output");
            return;
        }
        Uri u = i.getParcelableExtra(Intent.EXTRA_STREAM);
        if (u == null || !"content".equals(u.getScheme())) return;
        readUri(u, new FileCb() {
            public void start(String name, long size) { toast("Reading file"); }

            public void got(String name, byte[] data) { chooseFlow(data, name); }

            public void fail(String msg) { toast(msg); }
        });
    }

    void chooseFlow(final byte[] data, final String name) {
        List<Flow> usable = new ArrayList<Flow>();
        for (Flow f : store.flows()) if (!f.src.equals("gen")) usable.add(f);
        if (usable.isEmpty()) {
            toast("No shortcuts to run");
            return;
        }
        final Sheet s = new Sheet(this, "Run a shortcut");
        for (final Flow f : usable) {
            s.body.addView(s.item(f.name, f.route(), Cat.listIcon(f), f.color, false, new Runnable() {
                public void run() {
                    s.dismiss();
                    FlowRun.startWith(MainActivity.this, f, data, name);
                }
            }));
        }
        s.show();
    }

    final Runnable showFocus = new Runnable() {
        public void run() {
            View fv = root.findFocus();
            if (fv instanceof EditText) {
                android.graphics.Rect r = new android.graphics.Rect();
                fv.getDrawingRect(r);
                r.bottom += ui.dp(24);
                fv.requestRectangleOnScreen(r, false);
            }
        }
    };

    void hideKeyboard() {
        View fv = getCurrentFocus();
        if (fv instanceof EditText) ((android.view.inputmethod.InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(fv.getWindowToken(), 0);
    }

    void applyShots() {
        Window w = getWindow();
        if (store.allowShots()) w.clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        else w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    public void onBackPressed() {
        if (onBack != null) onBack.run();
        else super.onBackPressed();
    }

    void applyTheme() {
        int t = store.theme();
        boolean night = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        boolean light = t == 0 || (t == 2 && !night);
        Ui.theme(light, store.accent());
        Window w = getWindow();
        w.setStatusBarColor(Ui.BG);
        w.setNavigationBarColor(Ui.BG);
        w.getDecorView().setSystemUiVisibility(light ? (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | 0x10) : 0);
        if (root != null) {
            root.setBackgroundColor(Ui.BG);
            buildNav();
        }
    }

    public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        if (store.theme() == 2 && root != null) {
            applyTheme();
            if (page == null) showTab(tab);
        }
    }

    void buildNav() {
        navWrap.removeAllViews();
        navWrap.setBackgroundColor(Ui.BG);
        View line = new View(this);
        line.setBackgroundColor(Ui.LINE);
        navWrap.addView(line, ui.lp(Ui.MATCH, 1));
        LinearLayout row = new LinearLayout(this);
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int k = i;
            boolean on = i == navSel;
            LinearLayout item = ui.vbox();
            item.setGravity(Gravity.CENTER);
            item.setBackground(ui.ripple(new ColorDrawable(0), 16));
            item.addView(ui.icon(TAB_ICONS[i], on ? Ui.FG : Ui.MUTED, 24));
            item.addView(ui.text(TAB_NAMES[i], 12, on ? Ui.FG : Ui.MUTED, on ? 1 : 0), ui.lpm(Ui.WRAP, Ui.WRAP, 0, 5, 0, 0));
            item.setContentDescription(TAB_NAMES[i]);
            ui.tap(item, new Runnable() {
                public void run() {
                    if (page instanceof ToolPage) ((ToolPage) page).stop();
                    if (qr != null) qr.stopScan();
                    showTab(k);
                }
            });
            row.addView(item, ui.lp(0, 64, 1, 0, 0, 0, 0));
        }
        navWrap.addView(row, ui.lp(Ui.MATCH, 64));
        applyNav();
    }

    void setNav(boolean show, int sel) {
        navWanted = show;
        if (sel != navSel) {
            navSel = sel;
            buildNav();
        } else applyNav();
    }

    void applyNav() {
        boolean vis = navWanted && !keyboardUp;
        navWrap.setVisibility(vis ? View.VISIBLE : View.GONE);
        FrameLayout.LayoutParams p = (FrameLayout.LayoutParams) stage.getLayoutParams();
        p.bottomMargin = vis ? ui.dp(65) : 0;
        stage.setLayoutParams(p);
    }

    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        if (code == REQ_CAMERA) qr.permissionResult();
    }

    protected void onResume() {
        super.onResume();
        if ("qr-scan".equals(page) && qr.scanner == null && qr.camera()) qr.scan();
    }

    LinearLayout newPage() {
        ScrollView sv = new ScrollView(this);
        sv.setOverScrollMode(View.OVER_SCROLL_NEVER);
        sv.setVerticalScrollBarEnabled(false);
        sv.setOnTouchListener(new View.OnTouchListener() {
            public boolean onTouch(View v, android.view.MotionEvent e) {
                if (e.getActionMasked() == android.view.MotionEvent.ACTION_MOVE) hideKeyboard();
                return false;
            }
        });
        LinearLayout l = ui.vbox();
        l.setPadding(ui.dp(16), ui.dp(10), ui.dp(16), ui.dp(28));
        sv.addView(l, new FrameLayout.LayoutParams(Ui.MATCH, Ui.WRAP));
        stage.removeAllViews();
        stage.addView(sv, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        return l;
    }

    View header(String title, View... rights) {
        LinearLayout h = ui.hbox();
        ImageView back = ui.iconButton("ic_back", Ui.TEXT);
        ui.tap(back, new Runnable() {
            public void run() { if (onBack != null) onBack.run(); }
        });
        h.addView(back, ui.lpm(44, 44, -10, 0, 6, 0));
        TextView t = ui.text(title, 24, Ui.TEXT, 2);
        t.setSingleLine();
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        h.addView(t, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        for (View r : rights) h.addView(r);
        LinearLayout.LayoutParams p = ui.lpm(Ui.MATCH, 52, 0, 0, 0, 14);
        h.setLayoutParams(p);
        return h;
    }

    String[] style(String id) {
        for (String[] s : STYLE) if (s[0].equals(id)) return s;
        return STYLE[0];
    }

    ImageView logoMark(int size) {
        ImageView logo = new ImageView(this);
        logo.setImageResource(getResources().getIdentifier("logo_mark", "drawable", getPackageName()));
        logo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        logo.setLayoutParams(ui.lp(size, size));
        return logo;
    }

    void home() { showTab(tab); }

    void showTab(int t) {
        tab = t;
        switch (t) {
            case T_GALLERY: sc.gallery(); break;
            case T_TOOLS: sc.tools(); break;
            case T_SETTINGS: sc.settings(); break;
            default: sc.home();
        }
    }

    void openTool(Engine.Def d) {
        new ToolPage(this, d, toolsBack != null ? toolsBack : new Runnable() {
            public void run() { showTab(T_TOOLS); }
        }).open();
    }

    void flowMenu(final Flow f, View anchor) {
        List<ContextMenu.Item> items = new ArrayList<ContextMenu.Item>();
        items.add(new ContextMenu.Item("Run", "ic_play", false, new Runnable() {
            public void run() { FlowRun.start(MainActivity.this, f); }
        }));
        items.add(new ContextMenu.Item("Edit", "ic_edit", false, new Runnable() {
            public void run() { new FlowPage(MainActivity.this, f).open(); }
        }));
        items.add(new ContextMenu.Item("Clone", "ic_copy", false, new Runnable() {
            public void run() {
                store.put(f.duplicate());
                home();
            }
        }));
        items.add(new ContextMenu.Item("Icon & color", "ic_contrast", false, new Runnable() {
            public void run() { lookSheet(f, false); }
        }));
        if (Shortcuts.supported(this)) {
            items.add(new ContextMenu.Item("Add to home screen", "ic_add", false, new Runnable() {
                public void run() { lookSheet(f, true); }
            }));
        }
        items.add(new ContextMenu.Item("Delete", "ic_trash", true, new Runnable() {
            public void run() { deleteFlow(f); }
        }));
        ContextMenu.show(this, anchor, items);
    }

    void lookSheet(final Flow f, boolean pin) {
        final Sheet s = new Sheet(this, pin ? "Home screen icon" : "Icon & color");
        final Look look = new Look(this, f, null);
        s.body.addView(look.build());
        if (pin) {
            View add = ui.button("Add to home screen", "ic_add", 1, true);
            ui.tap(add, new Runnable() {
                public void run() {
                    look.flush();
                    if (!Shortcuts.pin(MainActivity.this, f)) toast("The launcher did not accept the shortcut");
                    else s.dismiss();
                }
            });
            s.footer.setVisibility(View.VISIBLE);
            s.footer.addView(add, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        }
        s.onDismiss(new Runnable() {
            public void run() {
                look.flush();
                if (page == null) home();
            }
        });
        s.show();
    }

    void deleteFlow(final Flow f) {
        confirm("Delete this shortcut?", "\u201c" + f.name + "\u201d will be removed. It can't be undone.", "Delete", new Runnable() {
            public void run() {
                removeFlow(f);
                home();
            }
        });
    }

    void toolMenu(final Engine.Def d, View anchor) {
        List<ContextMenu.Item> items = new ArrayList<ContextMenu.Item>();
        items.add(new ContextMenu.Item("Open", "ic_chevron", false, new Runnable() {
            public void run() { openTool(d); }
        }));
        boolean pinned = store.pins().contains(d.id);
        items.add(new ContextMenu.Item(pinned ? "Unpin" : "Pin", pinned ? "ic_star_on" : "ic_star", false, new Runnable() {
            public void run() {
                store.togglePin(d.id);
                if (toolsBack != null) toolsBack.run();
            }
        }));
        if (Engine.shortcutable(d)) {
            items.add(new ContextMenu.Item("Make a shortcut", "ic_add", false, new Runnable() {
                public void run() {
                    Flow f = new Flow(d.title, Integer.parseInt(style(d.id)[2])).with("text", new Flow.Step(d.id));
                    openDraft(f);
                }
            }));
        }
        ContextMenu.show(this, anchor, items);
    }

    void grid(LinearLayout list, List<View> tiles) {
        for (int i = 0; i < tiles.size(); i += 2) {
            LinearLayout r = new LinearLayout(this);
            r.addView(tiles.get(i), ui.lp(0, Ui.WRAP, 1, 0, 0, 5, 10));
            if (i + 1 < tiles.size()) r.addView(tiles.get(i + 1), ui.lp(0, Ui.WRAP, 1, 5, 0, 0, 10));
            else r.addView(new View(this), ui.lp(0, 1, 1, 5, 0, 0, 0));
            list.addView(r);
        }
    }

    void newFlow() {
        final Sheet s = new Sheet(this, "New shortcut");
        Flow[] ts = Flow.templates();
        for (int i = 0; i < ts.length; i++) {
            final Flow t = ts[i];
            if (i == 0) t.name = "Untitled shortcut";
            String sub = t.desc.isEmpty() ? t.route() : t.desc;
            s.body.addView(s.item(i == 0 ? "Blank shortcut" : t.name, sub, Cat.listIcon(t), t.color, false, new Runnable() {
                public void run() {
                    s.dismiss();
                    openDraft(t);
                }
            }));
        }
        s.show();
    }

    void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast("No app can open this link");
        }
    }

    void credits() {
        page = "credits";
        tab = T_SETTINGS;
        setNav(true, T_SETTINGS);
        onBack = new Runnable() {
            public void run() { sc.settings(); }
        };
        LinearLayout l = newPage();
        l.addView(header("Credits"));
        l.addView(ui.text("Open-source libraries used in Shortcats.", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 2, -4, 0, 16));
        LinearLayout card = ui.card();
        for (int i = 0; i < Info.CREDITS.length; i++) {
            if (i > 0) card.addView(divider());
            card.addView(creditRow(Info.CREDITS[i][0], Info.CREDITS[i][1], Info.CREDITS[i][2]));
        }
        l.addView(card);
    }

    View creditRow(String name, String licence, final String url) {
        LinearLayout row = ui.hbox();
        LinearLayout c = ui.vbox();
        c.addView(ui.text(name, 15.5f, Ui.TEXT, 1));
        c.addView(ui.text(licence, 12, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        row.addView(c, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        row.addView(ui.icon("ic_link", Ui.MUTED, 18));
        row.setMinimumHeight(ui.dp(48));
        row.setBackground(ui.ripple(new ColorDrawable(0), 10));
        ui.tap(row, new Runnable() {
            public void run() { openUrl(url); }
        });
        return row;
    }

    View link(String icon, String name, final String url) {
        ImageView v = ui.icon(icon, Ui.MUTED, 18);
        v.setLayoutParams(ui.lp(36, 36));
        v.setPadding(ui.dp(9), ui.dp(9), ui.dp(9), ui.dp(9));
        v.setBackground(ui.ripple(new ColorDrawable(0), 18));
        v.setContentDescription(name);
        ui.tap(v, new Runnable() {
            public void run() { openUrl(url); }
        });
        return v;
    }

    View divider() {
        View v = new View(this);
        v.setBackgroundColor(Ui.LINE);
        v.setLayoutParams(ui.lpm(Ui.MATCH, 1, 0, 12, 0, 12));
        return v;
    }

    View dataRow(String title, String sub, String action, Runnable r) {
        LinearLayout row = ui.hbox();
        LinearLayout c = ui.vbox();
        c.addView(ui.text(title, 15.5f, Ui.TEXT, 1));
        c.addView(ui.text(sub, 12.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        row.addView(c, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        if (action != null) {
            View b = ui.button(action, null, 0, false);
            ui.tap(b, r);
            row.addView(b);
        }
        row.setMinimumHeight(ui.dp(48));
        return row;
    }

    void choose(String title, String[] opts, int sel, final Ui.Pick cb) {
        final Sheet s = new Sheet(this, title);
        for (int i = 0; i < opts.length; i++) {
            final int k = i;
            s.body.addView(s.item(opts[i], null, null, 0, i == sel, new Runnable() {
                public void run() {
                    s.dismiss();
                    cb.on(k);
                }
            }));
        }
        s.show();
    }

    void confirm(String title, String msg, String action, final Runnable yes) {
        final Sheet s = new Sheet(this, title);
        TextView t = ui.text(msg, 14.5f, Ui.MUTED, 0);
        t.setPadding(ui.dp(8), 0, ui.dp(8), ui.dp(6));
        s.body.addView(t);
        View no = ui.button("Cancel", null, 2, true);
        View go = ui.button(action, null, 3, true);
        ui.tap(no, new Runnable() {
            public void run() { s.dismiss(); }
        });
        ui.tap(go, new Runnable() {
            public void run() {
                s.dismiss();
                yes.run();
            }
        });
        s.footer.setVisibility(View.VISIBLE);
        s.footer.addView(no, ui.lp(0, Ui.WRAP, 1, 0, 0, 6, 0));
        s.footer.addView(go, ui.lp(0, Ui.WRAP, 1, 6, 0, 0, 0));
        s.show();
    }

    void ask(String title, String hint, boolean secret, boolean multi, boolean paste, String action, final TextCb cb) {
        final Sheet s = new Sheet(this, title);
        final EditText e = ui.field(hint, multi ? 5 : 1, !secret, true);
        if (secret) e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        s.body.addView(e, ui.lp(Ui.MATCH, Ui.WRAP));
        if (paste) {
            View p = ui.button("Paste", "ic_paste", 2, false);
            ui.tap(p, new Runnable() {
                public void run() {
                    CharSequence c = clip();
                    if (c == null) toast("Nothing copied");
                    else e.setText(c);
                }
            });
            s.body.addView(p, ui.lpm(Ui.WRAP, 36, 0, 10, 0, 0));
        }
        View go = ui.button(action, "ic_play", 1, true);
        ui.tap(go, new Runnable() {
            public void run() {
                String v = e.getText().toString();
                if (v.isEmpty()) {
                    toast("Nothing entered");
                    return;
                }
                s.dismiss();
                cb.on(v);
            }
        });
        s.footer.setVisibility(View.VISIBLE);
        s.footer.addView(go, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        s.dlg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        s.show();
        e.requestFocus();
    }

    CharSequence clip() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData d = cm.getPrimaryClip();
        if (d == null || d.getItemCount() == 0) return null;
        CharSequence c = d.getItemAt(0).coerceToText(this);
        return c == null || c.length() == 0 ? null : c;
    }

    void copy(String s) {
        if (s.length() > 200000) {
            toast("Too large to copy. Use Save instead");
            return;
        }
        ClipData cd = ClipData.newPlainText("", s);
        try {
            android.os.PersistableBundle pb = new android.os.PersistableBundle();
            pb.putBoolean("android.content.extra.IS_SENSITIVE", true);
            android.content.ClipDescription desc = cd.getDescription();
            desc.getClass().getMethod("setExtras", android.os.PersistableBundle.class).invoke(desc, pb);
        } catch (Throwable t) {
        }
        ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(cd);
        toast("Copied");
    }

    String appLabel(String pkg) {
        try {
            android.content.pm.PackageManager pm = getPackageManager();
            return pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    String summary(Engine.Def d, java.util.Map<String, String> p) {
        String s = Engine.summary(d, p);
        for (Engine.Param q : d.ps) {
            String v = Engine.val(d, p, q.key).trim();
            if (q.app && !v.isEmpty()) s = s.replace(v, appLabel(v));
        }
        return s;
    }

    static final class AppItem {
        String pkg, label;
        android.graphics.drawable.Drawable icon;
    }

    void pickApp(final boolean sendOnly, final String current, final TextCb cb) {
        final Sheet s = new Sheet(this, "Choose app");
        s.body.addView(ui.text("Loading apps", 14.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 10, 8, 0, 12));
        s.show();
        new Thread() {
            public void run() {
                final List<AppItem> items = new ArrayList<AppItem>();
                try {
                    android.content.pm.PackageManager pm = getPackageManager();
                    Intent q = sendOnly ? new Intent(Intent.ACTION_SEND).setType("text/plain") : new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                    java.util.HashSet<String> seen = new java.util.HashSet<String>();
                    for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(q, 0)) {
                        String pkg = ri.activityInfo.packageName;
                        if (pkg.equals(getPackageName()) || !seen.add(pkg)) continue;
                        AppItem it = new AppItem();
                        it.pkg = pkg;
                        it.label = ri.loadLabel(pm).toString();
                        it.icon = ri.loadIcon(pm);
                        items.add(it);
                    }
                } catch (Exception e) {
                }
                java.util.Collections.sort(items, new java.util.Comparator<AppItem>() {
                    public int compare(AppItem x, AppItem y) { return x.label.compareToIgnoreCase(y.label); }
                });
                runOnUiThread(new Runnable() {
                    public void run() {
                        s.body.removeAllViews();
                        if (items.isEmpty()) s.body.addView(ui.text("No apps found", 14.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 10, 8, 0, 12));
                        for (final AppItem it : items) {
                            s.body.addView(s.itemDrawable(it.label, it.icon, it.pkg.equals(current), new Runnable() {
                                public void run() {
                                    s.dismiss();
                                    cb.on(it.pkg);
                                }
                            }));
                        }
                    }
                });
            }
        }.start();
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    final Drafts drafts = new Drafts();

    final Drafts.Sink sink = new Drafts.Sink() {
        public void put(Flow f) { store.put(f); }
    };

    void persist(Flow f) { drafts.persist(f, sink); }

    void openDraft(Flow f) {
        drafts.begin(f);
        new FlowPage(this, f).open();
    }

    void removeFlow(Flow f) {
        store.remove(f.id);
        Shortcuts.disable(this, f.id);
        Shortcuts.publish(this, store.flows());
    }

    void removeAllFlows() {
        for (Flow f : store.flows()) Shortcuts.disable(this, f.id);
        store.removeAll();
        Shortcuts.publish(this, store.flows());
    }

    protected void onPause() {
        super.onPause();
        if (qr != null) qr.stopScan();
        if (page instanceof FlowPage) ((FlowPage) page).flush();
    }

    void pickFile(FileCb cb) {
        fileCb = cb;
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(i, REQ_OPEN);
    }

    void save(byte[] data, String name) {
        saveData = data;
        String ext = name.lastIndexOf('.') > 0 ? name.substring(name.lastIndexOf('.') + 1).toLowerCase(java.util.Locale.ROOT) : "";
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.setType(mime == null ? "application/octet-stream" : mime);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(i, REQ_SAVE);
    }

    protected void onActivityResult(int q, int r, Intent d) {
        if (r != RESULT_OK || d == null || d.getData() == null) {
            if (q == REQ_OPEN) fileCb = null;
            return;
        }
        final Uri u = d.getData();
        if (q == REQ_SAVE) writeFile(u);
        else if (q == REQ_OPEN && fileCb != null) readFile(u);
    }

    void writeFile(final Uri u) {
        final byte[] data = saveData;
        if (data == null) return;
        new Thread() {
            public void run() {
                String msg;
                try {
                    OutputStream o = getContentResolver().openOutputStream(u);
                    o.write(data);
                    o.close();
                    msg = "Saved";
                } catch (Exception e) {
                    msg = "Could not save the file";
                }
                final String m = msg;
                runOnUiThread(new Runnable() {
                    public void run() { toast(m); }
                });
            }
        }.start();
    }

    void readFile(Uri u) {
        FileCb cb = fileCb;
        fileCb = null;
        readUri(u, cb);
    }

    void readUri(final Uri u, final FileCb cb) {
        String nm0 = "file";
        long sz0 = -1;
        try {
            Cursor c = getContentResolver().query(u, null, null, null, null);
            if (c != null) {
                if (c.moveToFirst()) {
                    int i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (i >= 0 && !c.isNull(i)) nm0 = c.getString(i);
                    int k = c.getColumnIndex(OpenableColumns.SIZE);
                    if (k >= 0 && !c.isNull(k)) sz0 = c.getLong(k);
                }
                c.close();
            }
        } catch (Exception e) {
        }
        final String nm = nm0;
        final long sz = sz0;
        if (sz > MAX) {
            cb.fail("The file is larger than 32 MB");
            return;
        }
        cb.start(nm, sz);
        new Thread() {
            public void run() {
                byte[] b = null;
                String er = null;
                InputStream is = null;
                try {
                    is = getContentResolver().openInputStream(u);
                    ByteArrayOutputStream o = new ByteArrayOutputStream(sz > 0 ? (int) sz : 8192);
                    byte[] bf = new byte[65536];
                    int n;
                    while ((n = is.read(bf)) > 0) {
                        o.write(bf, 0, n);
                        if (o.size() > MAX) throw new IOException("big");
                    }
                    b = o.toByteArray();
                } catch (OutOfMemoryError e) {
                    er = "Not enough memory to open this file";
                } catch (Exception e) {
                    er = "big".equals(e.getMessage()) ? "The file is larger than 32 MB" : "Could not read the file";
                } finally {
                    if (is != null) {
                        try {
                            is.close();
                        } catch (IOException e) {
                        }
                    }
                }
                final byte[] fb = b;
                final String fe = er;
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (fb == null) cb.fail(fe);
                        else cb.got(nm, fb);
                    }
                });
            }
        }.start();
    }
}

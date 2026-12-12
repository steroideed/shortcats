package app.shortcats;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.view.TextureView;
import android.widget.TextView;
import com.google.zxing.common.BitMatrix;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class QrScreens {
    final MainActivity a;
    final Ui ui;
    Scanner scanner;
    boolean onScan, asked;

    QrScreens(MainActivity act) {
        a = act;
        ui = act.ui;
    }

    static Bitmap bitmap(String payload, int px) {
        try {
            BitMatrix m = Qr.matrix(payload, "Medium", px);
            int w = m.getWidth(), h = m.getHeight();
            int[] c = new int[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) c[y * w + x] = m.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
            return Bitmap.createBitmap(c, w, h, Bitmap.Config.ARGB_8888);
        } catch (Throwable e) {
            return null;
        }
    }

    View qrImage(String payload, int dp, int pad) {
        ImageView v = new ImageView(a);
        v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        v.setBackground(ui.box(0xFFFFFFFF, 0, dp / 7f));
        v.setPadding(ui.dp(pad), ui.dp(pad), ui.dp(pad), ui.dp(pad));
        Bitmap b = bitmap(payload, 360);
        if (b != null) v.setImageBitmap(b);
        v.setLayoutParams(ui.lp(dp, dp));
        return v;
    }

    View titleRow(String title, String sub, String icon) {
        LinearLayout box = ui.vbox();
        LinearLayout r = ui.hbox();
        LinearLayout tile = ui.hbox();
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(ui.box(Ui.SURF, 0, 16));
        tile.addView(ui.icon(icon, Ui.FG, 28));
        r.addView(tile, ui.lp(52, 52, 0, 0, 0, 14, 0));
        r.addView(ui.text(title, 26, Ui.TEXT, 2), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        box.addView(r);
        if (sub != null) box.addView(ui.text(sub, 15, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 8, 0, 0));
        return box;
    }

    void home() {
        asked = false;
        stopScan();
        a.page = "qr";
        a.onBack = new Runnable() {
            public void run() { a.showTab(MainActivity.T_TOOLS); }
        };
        a.setNav(true, MainActivity.T_TOOLS);
        LinearLayout l = a.newPage();
        l.addView(a.header("QR Codes"));
        l.addView(ui.text("Create or scan a code.", 15, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 2, -6, 0, 14));
        LinearLayout two = new LinearLayout(a);
        two.addView(bigCard("ic_qr_add", "Create QR code", "Turn links, text or contact info into a QR code.", new Runnable() {
            public void run() { create(); }
        }), ui.lp(0, Ui.MATCH, 1, 0, 0, 6, 0));
        two.addView(bigCard("ic_scan", "Scan QR code", "Use your camera to scan a QR code.", new Runnable() {
            public void run() { scan(); }
        }), ui.lp(0, Ui.MATCH, 1, 6, 0, 0, 0));
        l.addView(two, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 22));
        l.addView(ui.text("My QR codes", 20, Ui.TEXT, 2), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 12));
        List<QrKit.Item> items = a.store.qrs();
        if (a.store.qrLocked) {
            LinearLayout c = ui.card();
            c.addView(ui.text("Saved codes can't be read", 16, Ui.TEXT, 1));
            c.addView(ui.text("Your saved codes are still on this device and have not been changed. New codes can't be saved until this is resolved.", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 10));
            View reset = ui.button("Start a new empty list", "ic_refresh", 3, true);
            ui.tap(reset, new Runnable() {
                public void run() {
                    a.confirm("Start a new list?", "The unreadable file is kept as a backup on this device, but it will not be shown in the app.", "Start new", new Runnable() {
                        public void run() {
                            if (!a.store.resetQrs()) a.toast("Could not start a new list");
                            home();
                        }
                    });
                }
            });
            c.addView(reset, ui.lp(Ui.MATCH, Ui.WRAP));
            l.addView(c, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 14));
        } else if (a.store.qrRecovered) {
            a.store.qrRecovered = false;
            a.toast("Saved codes were restored from the last good copy");
        }
        if (items.isEmpty() && !a.store.qrLocked) {
            LinearLayout c = ui.card();
            c.addView(ui.text("Nothing saved yet", 16, Ui.TEXT, 1));
            c.addView(ui.text("Codes you make are kept here, on this device.", 13.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 0));
            l.addView(c, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 14));
        }
        long now = System.currentTimeMillis();
        for (final QrKit.Item it : items) l.addView(itemRow(it, now), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
        View b = ui.button("Create QR code", "ic_qr_add", 1, true);
        ui.tap(b, new Runnable() {
            public void run() { create(); }
        });
        l.addView(b, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 10, 0, 10));
        View adv = ui.button("Advanced QR tool", "ic_tools", 2, true);
        ui.tap(adv, new Runnable() {
            public void run() {
                a.toolsBack = new Runnable() {
                    public void run() { home(); }
                };
                a.openTool(Engine.get("qr"));
            }
        });
        l.addView(adv, ui.lp(Ui.MATCH, Ui.WRAP));
    }

    View bigCard(String icon, String title, String sub, Runnable r) {
        LinearLayout c = ui.vbox();
        c.setBackground(ui.ripple(ui.box(Ui.SURF, 0, 22), 22));
        c.setPadding(ui.dp(14), ui.dp(14), ui.dp(14), ui.dp(14));
        c.addView(ui.badge(icon, 0, 42), ui.lp(42, 42));
        c.addView(ui.text(title, 16, Ui.TEXT, 2), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 14, 0, 0));
        c.addView(ui.text(sub, 12.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 0));
        ui.tap(c, r);
        return c;
    }

    View itemRow(final QrKit.Item it, long now) {
        LinearLayout row = ui.hbox();
        row.setBackground(ui.pressable(Ui.SURF, 0, 20));
        row.setPadding(ui.dp(12), ui.dp(12), ui.dp(14), ui.dp(12));
        FrameLayout th = new FrameLayout(a);
        Bitmap b = bitmap(it.payload, 160);
        ImageView iv = new ImageView(a);
        iv.setBackground(ui.box(0xFFFFFFFF, 0, 10));
        iv.setPadding(ui.dp(4), ui.dp(4), ui.dp(4), ui.dp(4));
        if (b != null) iv.setImageBitmap(b);
        th.addView(iv, new FrameLayout.LayoutParams(ui.dp(60), ui.dp(60)));
        View badge = ui.badge(QrKit.ICONS[it.type], 0, 24);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(ui.dp(24), ui.dp(24), Gravity.BOTTOM | Gravity.END);
        th.addView(badge, bp);
        row.addView(th, ui.lp(64, 64, 0, 0, 0, 14, 0));
        LinearLayout col = ui.vbox();
        col.addView(ui.text(it.name, 17, Ui.TEXT, 2));
        TextView sub = ui.text(it.sub(), 13.5f, Ui.MUTED, 0);
        sub.setSingleLine();
        sub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(sub, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        col.addView(ui.text("Created " + QrKit.ago(now, it.created), 12.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        row.addView(col, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        row.addView(ui.icon("ic_chevron", Ui.MUTED, 20));
        ui.tap(row, new Runnable() {
            public void run() { detail(it); }
        });
        return row;
    }

    void detail(final QrKit.Item it) {
        a.page = "qr-item";
        a.onBack = new Runnable() {
            public void run() { home(); }
        };
        a.setNav(true, MainActivity.T_TOOLS);
        LinearLayout l = a.newPage();
        l.addView(a.header(it.name));
        LinearLayout c = ui.card();
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(ui.dp(16), ui.dp(20), ui.dp(16), ui.dp(18));
        View q = qrImage(it.payload, 250, 12);
        c.addView(q);
        c.addView(ui.text(QrKit.TYPES[it.type], 12.5f, Ui.FG, 2), ui.lpm(Ui.WRAP, Ui.WRAP, 0, 16, 0, 0));
        TextView sub = ui.text(it.type == QrKit.WIFI ? it.sub() : it.payload.length() > 300 ? it.payload.substring(0, 300) + "\u2026" : it.payload, 14.5f, Ui.TEXT, 0);
        sub.setGravity(Gravity.CENTER);
        sub.setTextIsSelectable(false);
        c.addView(sub, ui.lpm(Ui.MATCH, Ui.WRAP, 8, 6, 8, 0));
        c.addView(ui.text("Created " + QrKit.ago(System.currentTimeMillis(), it.created), 12.5f, Ui.MUTED, 0), ui.lpm(Ui.WRAP, Ui.WRAP, 0, 8, 0, 0));
        l.addView(c, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 4, 0, 14));
        View save = ui.button("Save image", "ic_save", 1, true);
        ui.tap(save, new Runnable() {
            public void run() {
                try {
                    a.save(Qr.create(it.payload, "Medium", "512 px"), it.name.replaceAll("[^A-Za-z0-9._-]+", "_") + ".png");
                } catch (Engine.Fail f) {
                    a.toast(f.getMessage());
                }
            }
        });
        l.addView(save, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
        View copy = ui.button("Copy text", "ic_copy", 2, true);
        ui.tap(copy, new Runnable() {
            public void run() { a.copy(it.payload); }
        });
        l.addView(copy, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 10));
        View del = ui.button("Delete", "ic_trash", 3, true);
        ui.tap(del, new Runnable() {
            public void run() {
                a.confirm("Delete this QR code?", "\u201c" + it.name + "\u201d will be removed. It can't be undone.", "Delete", new Runnable() {
                    public void run() {
                        List<QrKit.Item> all = a.store.qrs();
                        for (int i = 0; i < all.size(); i++) {
                            if (all.get(i).id.equals(it.id)) {
                                all.remove(i);
                                break;
                            }
                        }
                        if (!a.store.saveQrs(all)) a.toast("Could not delete the code");
                        home();
                    }
                });
            }
        });
        l.addView(del, ui.lp(Ui.MATCH, Ui.WRAP));
    }

    int type = QrKit.WEB;
    final Map<String, String> vals = new LinkedHashMap<String, String>();
    EditText nameBox;
    ImageView preview;
    TextView previewNote;
    LinearLayout form;

    void create() {
        create(QrKit.WEB);
    }

    void create(int t) {
        type = t;
        vals.clear();
        vals.put("sec", "WPA");
        a.page = "qr-new";
        a.onBack = new Runnable() {
            public void run() { home(); }
        };
        a.setNav(true, MainActivity.T_TOOLS);
        LinearLayout l = a.newPage();
        l.addView(a.header("Create QR code"));
        LinearLayout tc = ui.card();
        tc.addView(ui.text("QR code type", 15, Ui.TEXT, 1), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 10));
        final Ui.Drop dr = ui.drop(QrKit.TYPES[type], null);
        ui.tap(dr.view, new Runnable() {
            public void run() {
                a.choose("QR code type", QrKit.TYPES, type, new Ui.Pick() {
                    public void on(int i) { create(i); }
                });
            }
        });
        tc.addView(dr.view, ui.lp(Ui.MATCH, Ui.WRAP));
        l.addView(tc, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        form = ui.vbox();
        l.addView(form);
        for (QrKit.Field f : QrKit.fields(type)) form.addView(fieldCard(f), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        if (type == QrKit.WIFI) {
            LinearLayout sc = ui.card();
            sc.addView(ui.text("Security", 15, Ui.TEXT, 1), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 10));
            sc.addView(ui.seg(QrKit.SECURITY, 0, new Ui.Pick() {
                public void on(int i) {
                    vals.put("sec", QrKit.SECURITY[i]);
                    update();
                }
            }).view);
            form.addView(sc, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        }
        LinearLayout nc = ui.card();
        nc.addView(ui.text("Name (optional)", 15, Ui.TEXT, 1), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 10));
        nameBox = ui.field("My " + QrKit.TYPES[type].toLowerCase(java.util.Locale.ROOT), 1, false, true);
        nc.addView(nameBox, ui.lp(Ui.MATCH, Ui.WRAP));
        l.addView(nc, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
        LinearLayout pc = ui.card();
        pc.setGravity(Gravity.CENTER_HORIZONTAL);
        preview = new ImageView(a);
        preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        preview.setPadding(ui.dp(10), ui.dp(10), ui.dp(10), ui.dp(10));
        pc.addView(preview, ui.lp(200, 200));
        previewNote = ui.text("Preview", 14.5f, Ui.MUTED, 0);
        previewNote.setGravity(Gravity.CENTER);
        pc.addView(previewNote, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 10, 0, 0));
        l.addView(pc, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 14));
        View save = ui.button("Save QR code", "ic_save", 1, true);
        ui.tap(save, new Runnable() {
            public void run() { saveNew(); }
        });
        l.addView(save, ui.lp(Ui.MATCH, Ui.WRAP));
        update();
    }

    View fieldCard(final QrKit.Field f) {
        LinearLayout c = ui.card();
        c.addView(ui.text(f.label, 15, Ui.TEXT, 1), ui.lpm(Ui.MATCH, Ui.WRAP, 2, 0, 0, 10));
        EditText e = ui.field(f.hint, f.multi ? 4 : 1, false, true);
        if (f.secret) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        else if (f.key.equals("url")) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        else if (f.key.equals("email")) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        else if (f.key.equals("phone")) e.setInputType(InputType.TYPE_CLASS_PHONE);
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int x, int y, int z) {}

            public void onTextChanged(CharSequence s, int x, int y, int z) {}

            public void afterTextChanged(Editable s) {
                vals.put(f.key, s.toString());
                update();
            }
        });
        c.addView(e, ui.lp(Ui.MATCH, Ui.WRAP));
        return c;
    }

    void update() {
        if (preview == null) return;
        try {
            String p = QrKit.payload(type, vals);
            Bitmap b = bitmap(p, 400);
            preview.setBackground(ui.box(0xFFFFFFFF, 0, 22));
            preview.setImageBitmap(b);
            previewNote.setText("Preview");
        } catch (Engine.Fail f) {
            preview.setImageDrawable(null);
            preview.setBackground(ui.box(Ui.RAISED, 0, 22));
            previewNote.setText(f.getMessage());
        }
    }

    void saveNew() {
        try {
            String p = QrKit.payload(type, vals);
            List<QrKit.Item> all = a.store.qrs();
            all.add(0, new QrKit.Item(nameBox.getText().toString(), type, p, System.currentTimeMillis()));
            while (all.size() > QrKit.MAX_SAVED) all.remove(all.size() - 1);
            if (!a.store.saveQrs(all)) {
                a.toast("Could not save the code");
                return;
            }
            a.hideKeyboard();
            a.toast("Saved");
            home();
        } catch (Engine.Fail f) {
            a.toast(f.getMessage());
        }
    }

    boolean camera() {
        return a.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
    }

    void stopScan() {
        onScan = false;
        if (scanner != null) {
            scanner.stop();
            scanner = null;
        }
    }

    final class Marks extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        final boolean line;
        long t0;

        Marks(boolean line) {
            super(a);
            this.line = line;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
        }

        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            t0 = android.os.SystemClock.uptimeMillis();
            invalidate();
        }

        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            float side = Math.min(w, h) * 0.62f, x = (w - side) / 2, y = (h - side) / 2, arm = side * 0.2f, rad = side * 0.1f;
            p.setColor(Ui.ACCENT);
            p.setStrokeWidth(ui.dp(3));
            r.set(x, y, x + 2 * rad, y + 2 * rad);
            cv.drawArc(r, 180, 90, false, p);
            cv.drawLine(x + rad, y, x + rad + arm, y, p);
            cv.drawLine(x, y + rad, x, y + rad + arm, p);
            r.set(x + side - 2 * rad, y, x + side, y + 2 * rad);
            cv.drawArc(r, 270, 90, false, p);
            cv.drawLine(x + side - rad - arm, y, x + side - rad, y, p);
            cv.drawLine(x + side, y + rad, x + side, y + rad + arm, p);
            r.set(x, y + side - 2 * rad, x + 2 * rad, y + side);
            cv.drawArc(r, 90, 90, false, p);
            cv.drawLine(x + rad, y + side, x + rad + arm, y + side, p);
            cv.drawLine(x, y + side - rad - arm, x, y + side - rad, p);
            r.set(x + side - 2 * rad, y + side - 2 * rad, x + side, y + side);
            cv.drawArc(r, 0, 90, false, p);
            cv.drawLine(x + side - rad - arm, y + side, x + side - rad, y + side, p);
            cv.drawLine(x + side, y + side - rad - arm, x + side, y + side - rad, p);
            if (line) {
                p.setStrokeWidth(ui.dp(2));
                // Clock-driven: Animators stop when "remove animations" is on.
                float ly = y + side * ScanMath.sweep(android.os.SystemClock.uptimeMillis() - t0, 1800);
                cv.drawLine(x, ly, x + side, ly, p);
                postInvalidateOnAnimation();
            }
        }
    }

    void scan() {
        stopScan();
        onScan = true;
        a.page = "qr-scan";
        a.onBack = new Runnable() {
            public void run() { home(); }
        };
        a.setNav(false, MainActivity.T_TOOLS);
        LinearLayout l = a.newPage();
        l.addView(a.header("Scan QR code"));
        int w = a.getResources().getDisplayMetrics().widthPixels - ui.dp(32);
        int h = Math.min(w, Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.5f));
        final FrameLayout frame = new FrameLayout(a);
        frame.setBackground(ui.box(Ui.SURF, 0, 24));
        frame.setClipToOutline(true);
        final float rad = ui.dp(24);
        frame.setOutlineProvider(new ViewOutlineProvider() {
            public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), rad); }
        });
        l.addView(frame, new LinearLayout.LayoutParams(Ui.MATCH, h));
        final boolean cam = camera();
        if (cam) {
            TextureView tv = new TextureView(a);
            frame.addView(tv, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
            frame.addView(new Marks(true), new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
            scanner = new Scanner(a, frame, tv, new Scanner.Hit() {
                public void on(String text) {
                    stopScan();
                    result(text);
                }
            }, new Scanner.Fail() {
                public void on() {
                    a.toast("The camera could not start");
                }
            });
            frame.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
                public void onLayoutChange(View v, int a1, int b, int c, int d, int e, int f, int g, int hh) {
                    if (scanner != null) scanner.fit();
                }
            });
            scanner.start();
        } else {
            frame.addView(new Marks(false), new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        }
        if (cam) l.addView(zoomBar(), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 8, 0, 0));
        TextView hint = ui.text("Place a QR code inside the frame", 16, Ui.TEXT, 0);
        hint.setGravity(Gravity.CENTER);
        l.addView(hint, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 16, 0, 16));
        if (!cam) {
            LinearLayout n = ui.hbox();
            n.setGravity(Gravity.CENTER);
            n.addView(ui.icon("ic_camera", Ui.FG, 22), ui.lp(22, 22, 0, 0, 0, 10, 0));
            n.addView(ui.text("Camera access is needed to scan codes", 14, Ui.MUTED, 0));
            l.addView(n, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 12));
            View open = ui.button("Open Settings", "ic_settings", 0, true);
            open.setBackground(ui.pressable(0, Ui.ACCENT, 26));
            ui.tap(open, new Runnable() {
                public void run() {
                    try {
                        a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName())));
                    } catch (Exception e) {
                        a.toast("Open the app settings and allow the camera");
                    }
                }
            });
            l.addView(open, ui.lpm(Ui.MATCH, Ui.WRAP, 0, 0, 0, 14));
            if (!asked) {
                asked = true;
                a.requestPermissions(new String[]{Manifest.permission.CAMERA}, MainActivity.REQ_CAMERA);
            }
        }
        LinearLayout ph = ui.hbox();
        ph.setBackground(ui.pressable(Ui.SURF, 0, 20));
        ph.setPadding(ui.dp(18), 0, ui.dp(14), 0);
        ph.setMinimumHeight(ui.dp(60));
        ph.addView(ui.icon("ic_image", Ui.FG, 26), ui.lp(26, 26, 0, 0, 0, 16, 0));
        ph.addView(ui.text("Scan from Photos", 16.5f, Ui.TEXT, 1), ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        ph.addView(ui.icon("ic_chevron", Ui.MUTED, 20));
        ui.tap(ph, new Runnable() {
            public void run() { fromPhoto(); }
        });
        l.addView(ph, ui.lp(Ui.MATCH, Ui.WRAP));
    }

    View zoomBar() {
        LinearLayout row = ui.hbox();
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(ui.text("1x", 12.5f, Ui.MUTED, 0), ui.lp(Ui.WRAP, Ui.WRAP, 0, 0, 0, 6, 0));
        final android.widget.SeekBar sb = new android.widget.SeekBar(a);
        sb.setMax(100);
        sb.setProgress(0);
        sb.setContentDescription("Zoom");
        sb.setPadding(ui.dp(8), ui.dp(10), ui.dp(8), ui.dp(10));
        sb.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.ACCENT));
        sb.setThumbTintList(android.content.res.ColorStateList.valueOf(Ui.ACCENT));
        sb.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.LINE));
        sb.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar b, int pr, boolean user) {
                Scanner sc = scanner;
                if (sc != null) sc.setZoom(ScanMath.zoomAt(pr, sc.maxZoom()));
            }

            public void onStartTrackingTouch(android.widget.SeekBar b) {
                // Without this the scroll view takes the drag.
                b.getParent().requestDisallowInterceptTouchEvent(true);
            }

            public void onStopTrackingTouch(android.widget.SeekBar b) {}
        });
        row.addView(sb, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        row.addView(ui.text("4x", 12.5f, Ui.MUTED, 0), ui.lp(Ui.WRAP, Ui.WRAP, 0, 6, 0, 0, 0));
        return row;
    }

    void permissionResult() {
        if ("qr-scan".equals(a.page) && camera()) scan();
    }

    void fromPhoto() {
        a.pickFile(new MainActivity.FileCb() {
            public void start(String name, long size) { a.toast("Reading the image"); }

            public void got(String name, final byte[] data) {
                new Thread() {
                    public void run() {
                        String t = null, er = null;
                        try {
                            t = Qr.read(data);
                        } catch (Engine.Fail f) {
                            er = f.getMessage();
                        }
                        final String ft = t, fe = er;
                        a.runOnUiThread(new Runnable() {
                            public void run() {
                                if (ft != null) {
                                    stopScan();
                                    result(ft);
                                } else a.toast(fe);
                            }
                        });
                    }
                }.start();
            }

            public void fail(String msg) { a.toast(msg); }
        });
    }

    void result(final String text) {
        final int t = QrKit.typeOf(text);
        final Sheet s = new Sheet(a, "Scanned: " + QrKit.TYPES[t]);
        TextView v = ui.text(text.length() > 1500 ? text.substring(0, 1500) + "\u2026" : text, 14.5f, Ui.TEXT, 0);
        v.setTypeface(android.graphics.Typeface.MONOSPACE);
        v.setTextIsSelectable(true);
        v.setBackground(ui.box(Ui.RAISED, 0, 16));
        v.setPadding(ui.dp(14), ui.dp(12), ui.dp(14), ui.dp(12));
        s.body.addView(v, ui.lpm(Ui.MATCH, Ui.WRAP, 8, 0, 8, 12));
        View copy = ui.button("Copy", "ic_copy", 1, true);
        ui.tap(copy, new Runnable() {
            public void run() {
                s.dismiss();
                a.copy(text);
            }
        });
        View keep = ui.button("Save", "ic_save", 2, true);
        ui.tap(keep, new Runnable() {
            public void run() {
                s.dismiss();
                List<QrKit.Item> all = a.store.qrs();
                all.add(0, new QrKit.Item("", t, text, System.currentTimeMillis()));
                a.toast(a.store.saveQrs(all) ? "Saved to My QR codes" : "Could not save the code");
                home();
            }
        });
        s.footer.setVisibility(View.VISIBLE);
        if (t == QrKit.WEB) {
            View open = ui.button("Open", "ic_link", 2, true);
            ui.tap(open, new Runnable() {
                public void run() {
                    s.dismiss();
                    a.openUrl(text.trim());
                }
            });
            s.footer.addView(copy, ui.lp(0, Ui.WRAP, 1, 0, 0, 4, 0));
            s.footer.addView(open, ui.lp(0, Ui.WRAP, 1, 4, 0, 4, 0));
            s.footer.addView(keep, ui.lp(0, Ui.WRAP, 1, 4, 0, 0, 0));
        } else {
            s.footer.addView(copy, ui.lp(0, Ui.WRAP, 1, 0, 0, 4, 0));
            s.footer.addView(keep, ui.lp(0, Ui.WRAP, 1, 4, 0, 0, 0));
        }
        s.onDismiss(new Runnable() {
            public void run() {
                if ("qr-scan".equals(a.page)) scan();
            }
        });
        s.show();
    }
}

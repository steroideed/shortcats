package app.shortcats;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.app.Dialog;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class Sheet {
    static final class Cap extends ScrollView {
        final int cap;

        Cap(android.content.Context c, int cap) {
            super(c);
            this.cap = cap;
            setOverScrollMode(OVER_SCROLL_NEVER);
        }

        protected void onMeasure(int w, int h) {
            super.onMeasure(w, View.MeasureSpec.makeMeasureSpec(cap, View.MeasureSpec.AT_MOST));
        }
    }

    static final float DIM = 0.62f;

    final class Drag extends LinearLayout {
        final int slop;
        float startY;
        boolean header, onEdit, dragging;
        VelocityTracker tracker;

        Drag(android.content.Context c) {
            super(c);
            setOrientation(VERTICAL);
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
        }

        void track(MotionEvent ev) {
            if (tracker == null) tracker = VelocityTracker.obtain();
            MotionEvent c = MotionEvent.obtain(ev);
            c.setLocation(ev.getRawX(), ev.getRawY());
            tracker.addMovement(c);
            c.recycle();
        }

        void release() {
            if (tracker != null) {
                tracker.recycle();
                tracker = null;
            }
        }

        View hit(View v, float x, float y) {
            if (!(v instanceof ViewGroup)) return v;
            ViewGroup g = (ViewGroup) v;
            for (int i = g.getChildCount() - 1; i >= 0; i--) {
                View c = g.getChildAt(i);
                if (c.getVisibility() != View.VISIBLE) continue;
                float cx = x + g.getScrollX() - c.getLeft(), cy = y + g.getScrollY() - c.getTop();
                if (cx >= 0 && cy >= 0 && cx < c.getWidth() && cy < c.getHeight()) return hit(c, cx, cy);
            }
            return v;
        }

        public boolean onInterceptTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    release();
                    dragging = false;
                    startY = ev.getRawY();
                    header = ev.getY() < (cap == null ? 0 : cap.getTop());
                    onEdit = hit(this, ev.getX(), ev.getY()) instanceof EditText;
                    track(ev);
                    break;
                case MotionEvent.ACTION_MOVE:
                    track(ev);
                    if (!dragging && ev.getRawY() - startY > slop) {
                        boolean body = cap != null && !cap.canScrollVertically(-1) && !onEdit;
                        if (header || body) dragging = true;
                    }
                    return dragging;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    release();
                    break;
                default:
            }
            return false;
        }

        public boolean onTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    return true;
                case MotionEvent.ACTION_MOVE:
                    track(ev);
                    if (!dragging && ev.getRawY() - startY > slop) dragging = header || cap == null || !cap.canScrollVertically(-1);
                    if (dragging) {
                        float dy = Swipe.resist(ev.getRawY() - startY);
                        setTranslationY(dy);
                        dlg.getWindow().setDimAmount(DIM * (1f - Swipe.progress(dy, getHeight())));
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    track(ev);
                    if (dragging) {
                        float dy = Swipe.resist(ev.getRawY() - startY);
                        tracker.computeCurrentVelocity(1000);
                        float vy = tracker.getYVelocity();
                        release();
                        dragging = false;
                        if (Swipe.dismiss(dy, vy, getHeight(), ui.d)) fling();
                        else settle();
                    } else release();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    release();
                    if (dragging) {
                        dragging = false;
                        settle();
                    }
                    return true;
                default:
            }
            return true;
        }

        void fling() {
            final float from = getTranslationY(), to = getHeight();
            animate().translationY(to).setDuration(180).setInterpolator(new AccelerateInterpolator())
                .setUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
                    public void onAnimationUpdate(android.animation.ValueAnimator va) {
                        dlg.getWindow().setDimAmount(DIM * (1f - Swipe.progress(getTranslationY(), getHeight())));
                    }
                })
                .setListener(new AnimatorListenerAdapter() {
                    public void onAnimationEnd(Animator an) { Sheet.this.dismiss(); }
                }).start();
        }

        void settle() {
            animate().translationY(0).setDuration(200).setInterpolator(new DecelerateInterpolator())
                .setUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() {
                    public void onAnimationUpdate(android.animation.ValueAnimator va) {
                        dlg.getWindow().setDimAmount(DIM * (1f - Swipe.progress(getTranslationY(), getHeight())));
                    }
                })
                .setListener(null).start();
        }
    }

    final MainActivity a;
    final Ui ui;
    final Dialog dlg;
    final LinearLayout body;
    final LinearLayout footer;
    final Drag root;
    Cap cap;
    boolean closed;

    Sheet(MainActivity act, String title) {
        a = act;
        ui = act.ui;
        dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        root = new Drag(a);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Ui.SURF);
        float r = ui.dp(26);
        bg.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});

        root.setBackground(bg);
        root.setPadding(0, ui.dp(10), 0, ui.dp(12));
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                v.setPadding(0, ui.dp(10), 0, ui.dp(12) + in.getStableInsetBottom());
                return in;
            }
        });
        View handle = new View(a);
        handle.setBackground(ui.box(Ui.LINE, 0, 2));
        LinearLayout.LayoutParams hp = ui.lp(40, 4);
        hp.gravity = Gravity.CENTER_HORIZONTAL;
        root.addView(handle, hp);
        if (title != null) {
            TextView t = ui.text(title, 19, Ui.TEXT, 2);
            t.setPadding(ui.dp(22), ui.dp(16), ui.dp(22), ui.dp(10));
            root.addView(t);
        } else {
            root.addView(new View(a), ui.lp(1, 10));
        }
        cap = new Cap(a, (int) (a.getResources().getDisplayMetrics().heightPixels * 0.72f));
        body = ui.vbox();
        body.setPadding(ui.dp(14), 0, ui.dp(14), ui.dp(4));
        cap.addView(body);
        root.addView(cap, ui.lp(Ui.MATCH, Ui.WRAP));
        footer = ui.hbox();
        footer.setPadding(ui.dp(18), ui.dp(8), ui.dp(18), 0);
        footer.setVisibility(View.GONE);
        root.addView(footer, ui.lp(Ui.MATCH, Ui.WRAP));
        dlg.setContentView(root);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        if (!a.store.allowShots()) w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        w.setDimAmount(DIM);
        w.setGravity(Gravity.BOTTOM);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        w.setWindowAnimations(android.R.style.Animation_InputMethod);
        int sw = a.getResources().getDisplayMetrics().widthPixels;
        w.setLayout(Math.min(sw, ui.dp(560)), ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    void show() { dlg.show(); }

    void dismiss() {
        if (closed) return;
        closed = true;
        if (dlg.isShowing()) dlg.dismiss();
    }

    void onDismiss(final Runnable r) {
        dlg.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            public void onDismiss(android.content.DialogInterface d) {
                closed = true;
                r.run();
            }
        });
    }

    View item(String title, String sub, String icon, int grad, boolean selected, final Runnable r) {
        LinearLayout row = ui.hbox();
        row.setPadding(ui.dp(10), ui.dp(9), ui.dp(12), ui.dp(9));
        row.setBackground(ui.ripple(new ColorDrawable(0), 16));
        if (icon != null) {
            row.addView(ui.badge(icon, grad, 42), ui.lp(42, 42, 0, 0, 0, 14, 0));
        }
        LinearLayout col = ui.vbox();
        col.addView(ui.text(title, 15.5f, Ui.TEXT, 1));
        if (sub != null) col.addView(ui.text(sub, 12.5f, Ui.MUTED, 0), ui.lpm(Ui.MATCH, Ui.WRAP, 0, 3, 0, 0));
        row.addView(col, ui.lp(0, Ui.WRAP, 1, icon == null ? 8 : 0, 0, 0, 0));
        if (selected) row.addView(ui.icon("ic_check", Ui.FG, 22));
        row.setMinimumHeight(ui.dp(icon == null ? 50 : 60));
        ui.tap(row, r);
        return row;
    }

    View itemDrawable(String title, android.graphics.drawable.Drawable icon, boolean selected, final Runnable r) {
        LinearLayout row = ui.hbox();
        row.setPadding(ui.dp(10), ui.dp(8), ui.dp(12), ui.dp(8));
        row.setBackground(ui.ripple(new ColorDrawable(0), 16));
        android.widget.ImageView iv = new android.widget.ImageView(a);
        iv.setImageDrawable(icon);
        iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        row.addView(iv, ui.lp(38, 38, 0, 0, 0, 14, 0));
        TextView t = ui.text(title, 15.5f, Ui.TEXT, 1);
        t.setSingleLine();
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        row.addView(t, ui.lp(0, Ui.WRAP, 1, 0, 0, 0, 0));
        if (selected) row.addView(ui.icon("ic_check", Ui.FG, 22));
        row.setMinimumHeight(ui.dp(56));
        ui.tap(row, r);
        return row;
    }

    void group(String name) {
        TextView t = ui.label(name);
        t.setPadding(ui.dp(10), ui.dp(14), 0, ui.dp(6));
        body.addView(t);
    }
}

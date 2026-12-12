package app.shortcats;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import java.util.List;

final class ContextMenu {
    static final class Item {
        final String label, icon;
        final boolean danger;
        final Runnable run;

        Item(String label, String icon, boolean danger, Runnable run) {
            this.label = label;
            this.icon = icon;
            this.danger = danger;
            this.run = run;
        }
    }

    static void show(final MainActivity a, final View anchor, final List<Item> items) {
        final Ui ui = a.ui;
        anchor.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        final Dialog dlg = new Dialog(a);
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dlg.setCanceledOnTouchOutside(true);
        final FrameLayout box = new FrameLayout(a);
        box.setOnClickListener(new View.OnClickListener() {
            public void onClick(View v) { dlg.dismiss(); }
        });

        final ImageView snap = new ImageView(a);
        if (anchor.getWidth() > 0 && anchor.getHeight() > 0) {
            Bitmap bm = Bitmap.createBitmap(anchor.getWidth(), anchor.getHeight(), Bitmap.Config.ARGB_8888);
            anchor.draw(new Canvas(bm));
            snap.setImageBitmap(bm);
            box.addView(snap, new FrameLayout.LayoutParams(anchor.getWidth(), anchor.getHeight(), Gravity.TOP | Gravity.START));
        }

        final LinearLayout card = ui.vbox();
        card.setBackground(ui.box(Ui.RAISED, Ui.LINE, 16));
        card.setClipToOutline(true);
        card.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        card.setClickable(true);
        for (int i = 0; i < items.size(); i++) {
            final Item it = items.get(i);
            int fg = it.danger ? Ui.DANGER : Ui.TEXT;
            LinearLayout row = ui.hbox();
            StateListDrawable sl = new StateListDrawable();
            sl.addState(new int[]{android.R.attr.state_pressed}, new ColorDrawable(Ui.RIPPLE));
            sl.addState(new int[]{}, new ColorDrawable(0));
            row.setBackground(sl);
            row.setPadding(ui.dp(16), 0, ui.dp(16), 0);
            row.addView(ui.text(it.label, 15.5f, fg, 1), ui.lp(0, Ui.WRAP, 1, 0, 0, 12, 0));
            if (it.icon != null) row.addView(ui.icon(it.icon, fg, 20));
            ui.tap(row, new Runnable() {
                public void run() {
                    dlg.dismiss();
                    it.run.run();
                }
            });
            card.addView(row, ui.lp(Ui.MATCH, 48));
            if (i < items.size() - 1) {
                View div = new View(a);
                div.setBackgroundColor(Ui.LINE);
                card.addView(div, ui.lp(Ui.MATCH, 1));
            }
        }
        final int cw = ui.dp(240);
        box.addView(card, new FrameLayout.LayoutParams(cw, Ui.WRAP, Gravity.TOP | Gravity.START));
        card.setVisibility(View.INVISIBLE);
        snap.setVisibility(View.INVISIBLE);

        dlg.setContentView(box);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0));
        w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        if (!a.store.allowShots()) w.addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        w.setDimAmount(0.55f);
        w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        w.setWindowAnimations(0);

        box.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            boolean done;

            public void onGlobalLayout() {
                if (done || box.getWidth() == 0 || box.getHeight() == 0) return;
                done = true;
                box.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                place(a, box, snap, card, anchor, cw);
            }
        });
        dlg.show();
    }

    static void place(MainActivity a, FrameLayout box, ImageView snap, LinearLayout card, View anchor, int cw) {
        Ui ui = a.ui;
        int[] bl = new int[2], al = new int[2];
        box.getLocationOnScreen(bl);
        anchor.getLocationOnScreen(al);
        int aw = anchor.getWidth(), ah = anchor.getHeight();
        int ax = al[0] - bl[0] - Math.round(aw * (1f - anchor.getScaleX()) / 2f);
        int ay = al[1] - bl[1] - Math.round(ah * (1f - anchor.getScaleY()) / 2f);
        int bw = box.getWidth(), bh = box.getHeight(), m = ui.dp(12), gap = ui.dp(10);
        card.measure(View.MeasureSpec.makeMeasureSpec(cw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int ch = card.getMeasuredHeight();

        int cx = ax;
        if (cx + cw > bw - m) cx = bw - m - cw;
        if (cx < m) cx = m;
        boolean below = ay + ah + gap + ch <= bh - m;
        int cy = below ? ay + ah + gap : ay - gap - ch;
        if (cy < m) cy = m;
        if (cy + ch > bh - m) cy = Math.max(m, bh - m - ch);

        if (snap.getDrawable() != null) {
            FrameLayout.LayoutParams sp = (FrameLayout.LayoutParams) snap.getLayoutParams();
            sp.leftMargin = ax;
            sp.topMargin = ay;
            snap.setLayoutParams(sp);
            snap.setPivotX(aw / 2f);
            snap.setPivotY(ah / 2f);
            snap.setVisibility(View.VISIBLE);
            snap.animate().scaleX(1.04f).scaleY(1.04f).setDuration(160).start();
        }

        FrameLayout.LayoutParams cp = (FrameLayout.LayoutParams) card.getLayoutParams();
        cp.leftMargin = cx;
        cp.topMargin = cy;
        card.setLayoutParams(cp);
        card.setPivotX(Math.max(0, Math.min(cw, ax - cx)));
        card.setPivotY(below ? 0 : ch);
        card.setScaleX(0.8f);
        card.setScaleY(0.8f);
        card.setAlpha(0f);
        card.setVisibility(View.VISIBLE);
        card.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(140).setInterpolator(new DecelerateInterpolator()).start();
    }
}

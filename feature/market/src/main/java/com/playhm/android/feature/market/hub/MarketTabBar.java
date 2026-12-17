package com.playhm.android.feature.market.hub;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.*;
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.ui.ext.UiExtensions;
import java.util.*;
import java.util.function.IntConsumer;

public final class MarketTabBar extends LinearLayout {
    private static final float UNSEL_SP = 17f, SEL_SP = 20f, UL_RATIO = 0.6f;
    private static final class Tab { final LinearLayout col; final TextView tv; final View ul; Tab(LinearLayout c, TextView t, View u) { col=c; tv=t; ul=u; } }
    @Nullable public IntConsumer onTabSelected;
    private final List<Tab> tabs = new ArrayList<>();
    private float[] progress = new float[0];
    private int selectedIndex;
    @Nullable private ValueAnimator anim;

    public MarketTabBar(@NonNull Context c) { this(c, null); }
    public MarketTabBar(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public MarketTabBar(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d); setOrientation(HORIZONTAL); setGravity(Gravity.CENTER_VERTICAL);
        setPadding(dp(12), dp(4), dp(12), dp(2));
    }
    private int dp(int v) { return UiExtensions.dp(getContext(), v); }
    private float dpF(float v) { return UiExtensions.dpF(getContext(), v); }
    private int attr(int r) { return PlayHmThemeManager.resolveAttrColor(getContext(), r); }

    public int addTab(@NonNull String label) {
        TextView tv = new TextView(getContext()); tv.setText(label); tv.setGravity(Gravity.CENTER); tv.setIncludeFontPadding(false);
        tv.setTextColor(attr(R.attr.palTextSecondary)); tv.setTextSize(UNSEL_SP); tv.setMaxLines(1); tv.setEllipsize(null);
        tv.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT)); tv.setClickable(false);
        View ul = new View(getContext()); GradientDrawable gd = new GradientDrawable(); gd.setCornerRadius(dpF(1.5f)); gd.setColor(attr(R.attr.palAccent)); ul.setBackground(gd);
        ul.setVisibility(VISIBLE); LayoutParams ulp = new LayoutParams(0, dp(2)); ulp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL; ulp.topMargin = dp(4); ul.setLayoutParams(ulp);
        LinearLayout col = new LinearLayout(getContext()); col.setOrientation(VERTICAL); col.setGravity(Gravity.CENTER_HORIZONTAL); col.setClickable(true); col.setFocusable(true);
        LayoutParams clp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT); clp.setMarginEnd(dp(10)); col.setLayoutParams(clp);
        col.addView(tv); col.addView(ul); addView(col);
        tabs.add(new Tab(col, tv, ul));
        int idx = tabs.size() - 1;
        col.setOnClickListener(v -> { for (int i = 0; i < tabs.size(); i++) if (tabs.get(i).col == col) { select(i, true, true); break; } });
        progress = Arrays.copyOf(progress, tabs.size());
        apply(idx, idx == selectedIndex ? 1f : 0f);
        if (tabs.size() == 1) select(0, false, false);
        return idx;
    }

    public void select(int index, boolean animate, boolean notify) {
        if (index < 0 || index >= tabs.size()) return;
        boolean ch = index != selectedIndex; selectedIndex = index;
        if (anim != null) anim.cancel();
        if (!animate) { for (int i = 0; i < tabs.size(); i++) { progress[i] = i == index ? 1f : 0f; apply(i, progress[i]); } }
        else {
            float[] st = Arrays.copyOf(progress, progress.length);
            anim = ValueAnimator.ofFloat(0f, 1f); anim.setDuration(240L); anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(a -> { float t = (float) a.getAnimatedValue(); for (int i = 0; i < tabs.size(); i++) { progress[i] = st[i] + ((i == index ? 1f : 0f) - st[i]) * t; apply(i, progress[i]); } });
            anim.start();
        }
        if (notify && ch && onTabSelected != null) onTabSelected.accept(index);
    }
    public int selectedIndex() { return selectedIndex; }

    private void apply(int i, float p) {
        Tab t = tabs.get(i); float c = Math.max(0f, Math.min(1f, p));
        t.tv.setTextSize(UNSEL_SP + (SEL_SP - UNSEL_SP) * c);
        t.tv.setTypeface(Typeface.DEFAULT, c > .6f ? Typeface.BOLD : Typeface.NORMAL);
        t.tv.setTextColor(blend(attr(R.attr.palTextSecondary), attr(R.attr.palTextPrimary), c));
        t.tv.setTranslationY(-dpF(1f) * c);
        int uw = Math.max(dp(8), (int) (t.tv.getPaint().measureText(t.tv.getText().toString()) * UL_RATIO));
        LayoutParams lp = (LayoutParams) t.ul.getLayoutParams(); if (lp.width != uw) { lp.width = uw; t.ul.setLayoutParams(lp); }
        t.ul.setScaleX(c); t.ul.setAlpha(c);
    }
    private static int blend(int f, int t, float p) {
        int r = (int) (((f>>16)&0xFF) + (((t>>16)&0xFF)-((f>>16)&0xFF))*p);
        int g = (int) (((f>>8)&0xFF) + (((t>>8)&0xFF)-((f>>8)&0xFF))*p);
        int b = (int) ((f&0xFF) + ((t&0xFF)-(f&0xFF))*p);
        return 0xFF000000 | (r<<16) | (g<<8) | b;
    }
}

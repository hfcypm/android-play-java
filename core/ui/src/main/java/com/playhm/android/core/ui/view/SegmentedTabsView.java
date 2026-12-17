package com.playhm.android.core.ui.view;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.*;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.ui.ext.UiExtensions;
import java.util.*;
import java.util.function.Consumer;

public class SegmentedTabsView extends FrameLayout {
    public static final class Segment<T> {
        public final T key;
        @NonNull public final String label;
        public Segment(T key, @NonNull String label) { this.key = key; this.label = label; }
    }

    private final View pill;
    private final LinearLayout row;
    private int selectedIndex = 0;
    @Nullable private SpringAnimation spring;
    private List<Object> keys = Collections.emptyList();

    public SegmentedTabsView(@NonNull Context c) { this(c, null); }
    public SegmentedTabsView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public SegmentedTabsView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        setBackgroundResource(com.playhm.android.core.designsystem.R.drawable.bg_segmented_track);
        int pad = UiExtensions.dp(this, 3); setPadding(pad, pad, pad, pad);
        pill = new View(c);
        GradientDrawable gd = new GradientDrawable();
        gd.setShape(GradientDrawable.RECTANGLE); gd.setCornerRadius(UiExtensions.dp(this, 999));
        gd.setColor(PlayHmThemeManager.resolveAttrColor(c, com.playhm.android.core.designsystem.R.attr.palCard));
        pill.setBackground(gd);
        row = new LinearLayout(c); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        addView(pill, new LayoutParams(0, LayoutParams.MATCH_PARENT));
        addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
    }

    public <T> void setSegments(@NonNull List<Segment<T>> segs, T selectedKey, @NonNull Consumer<T> onSelected) {
        row.removeAllViews();
        keys = new ArrayList<>(); selectedIndex = 0;
        for (int i = 0; i < segs.size(); i++) {
            final int idx = i; Segment<T> s = segs.get(i); keys.add(s.key);
            if (Objects.equals(s.key, selectedKey)) selectedIndex = i;
            TextView tv = new TextView(getContext());
            tv.setText(s.label); tv.setGravity(Gravity.CENTER); tv.setTextSize(13f);
            tv.setMinHeight(UiExtensions.dp(this, 32));
            tv.setPadding(UiExtensions.dp(this, 8), UiExtensions.dp(this, 6), UiExtensions.dp(this, 8), UiExtensions.dp(this, 6));
            tv.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
            tv.setOnClickListener(v -> { if (idx != selectedIndex) { selectIndex(idx, true); onSelected.accept(s.key); } });
            row.addView(tv);
        }
        updateStyles(); post(() -> syncBounds(false));
    }

    public <T> void selectKey(T key, boolean animate) {
        int idx = keys.indexOf(key);
        if (idx >= 0 && idx != selectedIndex) selectIndex(idx, animate);
    }

    public void selectIndex(int idx, boolean animate) {
        if (idx < 0 || idx >= row.getChildCount() || idx == selectedIndex) return;
        selectedIndex = idx; updateStyles();
        View tv = row.getChildAt(selectedIndex);
        if (row.getWidth() <= 0 || tv == null || tv.getWidth() <= 0) requestLayout(); else syncBounds(animate);
    }

    private void updateStyles() {
        int ac = PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palAccent);
        int ic = PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palTextSecondary);
        for (int i = 0; i < row.getChildCount(); i++) {
            if (row.getChildAt(i) instanceof TextView tv) {
                boolean on = i == selectedIndex; tv.setTextColor(on ? ac : ic); tv.getPaint().setFakeBoldText(on);
            }
        }
    }

    @Override protected void onLayout(boolean ch, int l, int t, int r, int b) { super.onLayout(ch, l, t, r, b); syncBounds(false); }

    private void syncBounds(boolean anim) {
        View tv = row.getChildAt(selectedIndex); if (tv == null) return;
        int sw = tv.getWidth(), sh = row.getHeight(); if (sw <= 0 || sh <= 0) return;
        if (pill.getWidth() != sw || pill.getHeight() != sh) {
            LayoutParams lp = (LayoutParams) pill.getLayoutParams(); lp.width = sw; lp.height = sh; pill.setLayoutParams(lp);
            pill.measure(MeasureSpec.makeMeasureSpec(sw, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(sh, MeasureSpec.EXACTLY));
            pill.layout(getPaddingLeft(), getPaddingTop(), getPaddingLeft() + sw, getPaddingTop() + sh);
        }
        float tx = tv.getLeft();
        if (spring != null) spring.cancel();
        if (!anim) pill.setTranslationX(tx);
        else {
            spring = new SpringAnimation(pill, SpringAnimation.TRANSLATION_X, tx);
            SpringForce f = new SpringForce(tx); f.setStiffness(460f); f.setDampingRatio(0.78f);
            spring.setSpring(f); spring.start();
        }
    }
}

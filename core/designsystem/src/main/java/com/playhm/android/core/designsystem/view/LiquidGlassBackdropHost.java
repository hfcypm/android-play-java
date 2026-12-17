package com.playhm.android.core.designsystem.view;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.NestedScrollingParent3;
import androidx.core.view.NestedScrollingParentHelper;
import androidx.core.view.ViewCompat;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.RecyclerView;

public class LiquidGlassBackdropHost extends FrameLayout implements NestedScrollingParent3 {
    private final NestedScrollingParentHelper nestedParentHelper = new NestedScrollingParentHelper(this);
    @Nullable private LiquidGlassTabBar<?> linkedTabBar;
    boolean renderingBackdropCapture = false;
    private float lastTouchX, lastTouchY, accumulatedScrollDy;
    private boolean touchStartedInTabBar, handledByNestedScrollThisGesture;
    private final float collapseDistancePx, expandDistancePx;

    public LiquidGlassBackdropHost(@NonNull Context c) { this(c, null); }
    public LiquidGlassBackdropHost(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public LiquidGlassBackdropHost(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        float dens = getResources().getDisplayMetrics().density;
        collapseDistancePx = 22f * dens; expandDistancePx = 14f * dens;
    }

    public void bindTabBar(@Nullable LiquidGlassTabBar<?> tabBar) {
        linkedTabBar = tabBar;
        if (tabBar != null) tabBar.bindBackdropSource(this);
    }

    @Override protected void onFinishInflate() { super.onFinishInflate(); autoDiscover(); }
    @Override public void onViewAdded(View child) { super.onViewAdded(child); autoDiscover(); }

    private void autoDiscover() {
        if (linkedTabBar != null) return;
        LiquidGlassTabBar<?> found = findTabBar(this);
        if (found != null) bindTabBar(found);
    }

    @Nullable private static LiquidGlassTabBar<?> findTabBar(View root) {
        if (root instanceof LiquidGlassTabBar<?> b) return b;
        if (root instanceof ViewGroup vg) {
            for (int i = 0; i < vg.getChildCount(); i++) {
                LiquidGlassTabBar<?> m = findTabBar(vg.getChildAt(i));
                if (m != null) return m;
            }
        }
        return null;
    }

    @Override protected boolean drawChild(@NonNull Canvas canvas, View child, long drawingTime) {
        if (renderingBackdropCapture && (child == linkedTabBar || child instanceof LiquidGlassTabBar<?>)) return false;
        return super.drawChild(canvas, child, drawingTime);
    }

    @Override public boolean onStartNestedScroll(@NonNull View c, @NonNull View t, int axes, int type) {
        return linkedTabBar != null && linkedTabBar.isAutoCollapseOnScroll() && (axes & ViewCompat.SCROLL_AXIS_VERTICAL) != 0;
    }
    @Override public void onNestedScrollAccepted(@NonNull View c, @NonNull View t, int axes, int type) { nestedParentHelper.onNestedScrollAccepted(c, t, axes, type); }
    @Override public void onStopNestedScroll(@NonNull View t, int type) { nestedParentHelper.onStopNestedScroll(t, type); if (type == ViewCompat.TYPE_TOUCH) accumulatedScrollDy = 0f; }
    @Override public void onNestedPreScroll(@NonNull View t, int dx, int dy, @NonNull int[] consumed, int type) { }
    @Override public void onNestedScroll(@NonNull View t, int dxC, int dyC, int dxU, int dyU, int type) { handleNested(t, dyC); }
    @Override public void onNestedScroll(@NonNull View t, int dxC, int dyC, int dxU, int dyU, int type, @NonNull int[] consumed) { handleNested(t, dyC); }
    @Override public int getNestedScrollAxes() { return nestedParentHelper.getNestedScrollAxes(); }

    private void handleNested(View target, int dyC) {
        LiquidGlassTabBar<?> bar = linkedTabBar;
        if (bar == null || !bar.isAutoCollapseOnScroll() || bar.getVisibility() != VISIBLE) return;
        handledByNestedScrollThisGesture = true;
        if (!target.canScrollVertically(-1)) { accumulatedScrollDy = 0f; if (bar.isCollapsed()) bar.setCollapsed(false, true); return; }
        if (dyC != 0) applyDelta(bar, dyC);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent ev) {
        LiquidGlassTabBar<?> bar = linkedTabBar;
        if (bar != null && bar.isAutoCollapseOnScroll() && bar.getVisibility() == VISIBLE) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN -> {
                    lastTouchX = ev.getX(); lastTouchY = ev.getY(); accumulatedScrollDy = 0f; handledByNestedScrollThisGesture = false;
                    int[] loc = new int[2]; bar.getLocationOnScreen(loc);
                    touchStartedInTabBar = ev.getRawX() >= loc[0] && ev.getRawX() <= loc[0] + bar.getWidth()
                        && ev.getRawY() >= loc[1] && ev.getRawY() <= loc[1] + bar.getHeight();
                }
                case MotionEvent.ACTION_MOVE -> {
                    if (!touchStartedInTabBar && !handledByNestedScrollThisGesture) {
                        float dx = ev.getX() - lastTouchX, dy = ev.getY() - lastTouchY;
                        lastTouchX = ev.getX(); lastTouchY = ev.getY();
                        float cdy = -dy;
                        if (Math.abs(cdy) > Math.abs(dx) * 1.15f) {
                            if (Boolean.TRUE.equals(findTopState(this, bar))) { accumulatedScrollDy = 0f; if (bar.isCollapsed()) bar.setCollapsed(false, true); }
                            else applyDelta(bar, cdy);
                        }
                    } else { lastTouchX = ev.getX(); lastTouchY = ev.getY(); }
                }
                case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { touchStartedInTabBar = false; handledByNestedScrollThisGesture = false; accumulatedScrollDy = 0f; }
            }
        }
        return super.dispatchTouchEvent(ev);
    }

    private void applyDelta(LiquidGlassTabBar<?> bar, float cdy) {
        if ((cdy > 0f && accumulatedScrollDy < 0f) || (cdy < 0f && accumulatedScrollDy > 0f)) accumulatedScrollDy = 0f;
        accumulatedScrollDy += cdy;
        if (accumulatedScrollDy >= collapseDistancePx && !bar.isCollapsed()) { accumulatedScrollDy = 0f; bar.setCollapsed(true, true); }
        else if (accumulatedScrollDy <= -expandDistancePx && bar.isCollapsed()) { accumulatedScrollDy = 0f; bar.setCollapsed(false, true); }
    }

    @Nullable private static Boolean findTopState(View root, View exclude) {
        if (root == exclude || root.getVisibility() != VISIBLE || !root.isShown()) return null;
        if (root instanceof RecyclerView || root instanceof NestedScrollView) return !root.canScrollVertically(-1);
        if (root instanceof ViewGroup vg) {
            for (int i = 0; i < vg.getChildCount(); i++) { Boolean r = findTopState(vg.getChildAt(i), exclude); if (r != null) return r; }
        }
        return null;
    }
}

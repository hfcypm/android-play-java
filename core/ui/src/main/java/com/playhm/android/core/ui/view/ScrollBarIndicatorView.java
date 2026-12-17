package com.playhm.android.core.ui.view;

import android.content.Context;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;

public class ScrollBarIndicatorView extends View {
    private float scrollRatio, viewportRatio = 0.2f;
    private boolean scrollable;
    private final Paint thumbP = new Paint(Paint.ANTI_ALIAS_FLAG), fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderP = new Paint(Paint.ANTI_ALIAS_FLAG), textP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable fadeOut = () -> animate().alpha(0f).setDuration(200L).withEndAction(() -> { if (getAlpha() == 0f) setVisibility(GONE); }).start();

    public ScrollBarIndicatorView(@NonNull Context c) { this(c, null); }
    public ScrollBarIndicatorView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public ScrollBarIndicatorView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        borderP.setStyle(Paint.Style.STROKE); textP.setTextAlign(Paint.Align.CENTER); textP.setFakeBoldText(true);
        setClickable(false); setFocusable(false); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setAlpha(0f); setVisibility(GONE);
    }

    public void updateScroll(int offset, int range, int extent) {
        int max = range - extent;
        if (max <= 0 || extent <= 0) { scrollable = false; handler.removeCallbacks(fadeOut); setVisibility(GONE); setAlpha(0f); return; }
        scrollable = true;
        viewportRatio = Math.max(.05f, Math.min(1f, extent / (float) range));
        scrollRatio = Math.max(0f, Math.min(1f, offset / (float) max));
        if (scrollRatio < .01f) { handler.removeCallbacks(fadeOut); fadeOut.run(); return; }
        if (getVisibility() != VISIBLE || getAlpha() < 1f) { setVisibility(VISIBLE); animate().cancel(); animate().alpha(1f).setDuration(200L).start(); }
        handler.removeCallbacks(fadeOut); handler.postDelayed(fadeOut, 700L); invalidate();
    }

    @Override protected void onDetachedFromWindow() { handler.removeCallbacks(fadeOut); animate().cancel(); super.onDetachedFromWindow(); }

    @Override protected void onDraw(@NonNull Canvas c) {
        if (!scrollable || getWidth() <= 0 || getHeight() <= 0) return;
        float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density, sd = getResources().getDisplayMetrics().scaledDensity;
        float tw = 5 * d, minT = 36 * d, maxT = Math.max(minT, h * .20f);
        float tLen = Math.max(minT, Math.min(maxT, h * viewportRatio));
        float tTop = Math.max(0, h - tLen) * scrollRatio, tR = w - 4 * d, tL = Math.max(0, tR - tw);
        thumbP.setColor(PlayHmThemeManager.isDarkTheme(getContext()) ? 0x38FFFFFF : 0x2E000000);
        rect.set(tL, tTop, tR, tTop + tLen); c.drawRoundRect(rect, tw * .5f, tw * .5f, thumbP);

        String lbl = Math.max(1, Math.min(100, (int) (scrollRatio * 100))) + "%";
        textP.setTextSize(11 * sd);
        textP.setColor(PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palTextSecondary));
        float bw = textP.measureText(lbl) + 20 * d, bh = 22 * d;
        float bR = Math.max(bw, tL - 6 * d), bL = Math.max(0, bR - bw);
        float minCy = bh * .5f + 4 * d, bCy = Math.max(minCy, Math.min(Math.max(minCy, h - bh * .5f - 4 * d), tTop + tLen * .5f));
        fillP.setColor(PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palPill));
        borderP.setColor(PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palCardBorder));
        borderP.setStrokeWidth(.75f * d);
        rect.set(bL, bCy - bh * .5f, bR, bCy + bh * .5f);
        c.drawRoundRect(rect, bh * .5f, bh * .5f, fillP); c.drawRoundRect(rect, bh * .5f, bh * .5f, borderP);
        c.drawText(lbl, (bL + bR) * .5f, bCy - (textP.descent() + textP.ascent()) * .5f, textP);
    }
}

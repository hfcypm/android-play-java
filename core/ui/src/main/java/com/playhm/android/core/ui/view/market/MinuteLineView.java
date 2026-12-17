package com.playhm.android.core.ui.view.market;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.market.*;
import com.playhm.android.core.ui.ext.UiExtensions;
import java.util.*;
import java.util.function.BiConsumer;

public class MinuteLineView extends View {
    @Nullable private MinuteSeries series;
    private QuotePalette palette = QuotePalette.defaults();
    private int cursorIndex = -1;
    private boolean pressed;
    @Nullable public BiConsumer<MinutePoint, Integer> onCursorChanged;
    private double rangePct = 1.0;

    private final Paint lineP = new Paint(Paint.ANTI_ALIAS_FLAG), avgP = new Paint(Paint.ANTI_ALIAS_FLAG), fillP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridP = new Paint(Paint.ANTI_ALIAS_FLAG), baseP = new Paint(Paint.ANTI_ALIAS_FLAG), txtP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint volP = new Paint(Paint.ANTI_ALIAS_FLAG), chP = new Paint(Paint.ANTI_ALIAS_FLAG), badgeP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path pricePath = new Path(), avgPath = new Path(), fillPath = new Path();
    private final RectF rect = new RectF();

    public MinuteLineView(@NonNull Context c) { this(c, null); }
    public MinuteLineView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public MinuteLineView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        lineP.setStyle(Paint.Style.STROKE); lineP.setStrokeWidth(dpF(1.6f)); lineP.setStrokeJoin(Paint.Join.ROUND); lineP.setStrokeCap(Paint.Cap.ROUND);
        avgP.setStyle(Paint.Style.STROKE); avgP.setStrokeWidth(dpF(1.2f)); avgP.setPathEffect(new DashPathEffect(new float[]{dpF(3), dpF(2.5f)}, 0));
        gridP.setStyle(Paint.Style.STROKE); gridP.setStrokeWidth(dpF(.7f));
        baseP.setStyle(Paint.Style.STROKE); baseP.setStrokeWidth(dpF(.9f)); baseP.setPathEffect(new DashPathEffect(new float[]{dpF(4), dpF(3)}, 0));
        txtP.setTextSize(dpF(9.5f)); chP.setStrokeWidth(dpF(.8f));
    }

    public void setRangePct(double v) { rangePct = Math.max(.2, Math.min(30.0, v)); invalidate(); }
    public void setData(@Nullable MinuteSeries v, @NonNull QuotePalette p, @Nullable Double rp) {
        series = v; palette = p; if (rp != null) setRangePct(rp); cursorIndex = -1; invalidate();
    }
    public void setData(@Nullable MinuteSeries v, @NonNull QuotePalette p) { setData(v, p, null); }
    public void setPalette(@NonNull QuotePalette p) { palette = p; invalidate(); }

    @Override protected void onMeasure(int ws, int hs) {
        int w = resolveSize(UiExtensions.dp(this, 320), ws);
        setMeasuredDimension(w, resolveSize(Math.max(UiExtensions.dp(this, 140), (int) (w * .62f)), hs));
    }

    @Override protected void onDraw(@NonNull Canvas c) {
        List<MinutePoint> pts = series != null ? series.points : Collections.emptyList();
        rect.set(0, 0, getWidth() - dpF(34), getHeight());
        if (rect.width() <= 0 || rect.height() <= 0) return;
        float cBot = rect.height() * .74f, vTop = cBot + dpF(6), vBot = rect.height() - dpF(2);
        gridP.setColor(palette.grid);
        for (int i = 0; i <= 4; i++) c.drawLine(0, cBot * i / 4, rect.width(), cBot * i / 4, gridP);
        for (int i = 1; i <= 3; i++) c.drawLine(rect.width() * i / 4, 0, rect.width() * i / 4, vBot, gridP);
        c.drawLine(0, vTop - dpF(3), rect.width(), vTop - dpF(3), gridP);
        c.drawLine(rect.width(), 0, rect.width(), vBot, gridP);
        if (pts.isEmpty()) { txtP.setColor(palette.textTertiary); txtP.setTextAlign(Paint.Align.CENTER); c.drawText("—", rect.centerX(), cBot * .5f, txtP); txtP.setTextAlign(Paint.Align.LEFT); return; }

        double[] bounds = priceBounds(pts); double minP = bounds[0], maxP = bounds[1], span = Math.max(1e-9, maxP - minP);
        long maxV = 1; for (MinutePoint p : pts) if (p.volumeHand != null) maxV = Math.max(maxV, p.volumeHand);
        pricePath.reset(); fillPath.reset(); avgPath.reset();
        boolean st = false, ast = false; int lastIdx = -1;
        for (int i = 0; i < pts.size(); i++) {
            MinutePoint p = pts.get(i); float x = xOf(i, pts.size());
            if (p.price != null) {
                float y = yOf(p.price, minP, span, cBot);
                if (!st) { pricePath.moveTo(x, y); fillPath.moveTo(x, cBot); fillPath.lineTo(x, y); st = true; }
                else { pricePath.lineTo(x, y); fillPath.lineTo(x, y); }
                lastIdx = i;
            } else st = false;
            if (p.avgPrice != null) {
                float ay = yOf(p.avgPrice, minP, span, cBot);
                if (!ast) { avgPath.moveTo(x, ay); ast = true; } else avgPath.lineTo(x, ay);
            } else ast = false;
        }
        if (lastIdx >= 0) { fillPath.lineTo(xOf(lastIdx, pts.size()), cBot); fillPath.close(); }
        fillP.setColor(palette.accentLine); fillP.setAlpha(26); if (!fillPath.isEmpty()) c.drawPath(fillPath, fillP);
        lineP.setColor(palette.accentLine); if (!pricePath.isEmpty()) c.drawPath(pricePath, lineP);
        avgP.setColor(palette.maYellow); if (!avgPath.isEmpty()) c.drawPath(avgPath, avgP);

        double prev = series.prevClose != null ? series.prevClose : (pts.get(0).price != null ? pts.get(0).price : 0.0);
        float bw = Math.max(dpF(1.2f), rect.width() / pts.size() * .62f);
        for (int i = 0; i < pts.size(); i++) {
            MinutePoint p = pts.get(i); if (p.volumeHand == null) continue;
            float x = xOf(i, pts.size()), bt = vBot - (p.volumeHand / (float) maxV) * (vBot - vTop);
            volP.setColor(p.price == null ? palette.textTertiary : QuoteColors.withAlpha(p.price >= prev ? palette.up : palette.down, 120));
            c.drawRect(x - bw * .5f, bt, x + bw * .5f, vBot, volP);
        }
        if (prev >= minP && prev <= maxP) { baseP.setColor(palette.textTertiary); float by = yOf(prev, minP, span, cBot); c.drawLine(0, by, rect.width(), by, baseP); }
        txtP.setColor(palette.textTertiary); txtP.setTextAlign(Paint.Align.CENTER);
        c.drawText("09:30", Math.max(dpF(18), 0), cBot - dpF(3), txtP);
        c.drawText("11:30/13:00", rect.width() * .5f, cBot - dpF(3), txtP);
        c.drawText("15:00", Math.max(dpF(18), rect.width() - dpF(18)), cBot - dpF(3), txtP);
        if (cursorIndex >= 0 && cursorIndex < pts.size()) {
            MinutePoint cp = pts.get(cursorIndex); float x = xOf(cursorIndex, pts.size());
            chP.setColor(palette.crosshair); c.drawLine(x, 0, x, cBot, chP);
            if (cp.price != null) {
                float y = yOf(cp.price, minP, span, cBot); c.drawLine(0, y, rect.width(), y, chP);
                String lbl = MarketFormat.price(cp.price); badgeP.setColor(palette.badgeBg); txtP.setColor(palette.textPrimary); txtP.setTextAlign(Paint.Align.LEFT);
                float lw = txtP.measureText(lbl) + dpF(6);
                c.drawRoundRect(new RectF(rect.width() + dpF(2), y - dpF(7), rect.width() + dpF(2) + lw, y + dpF(7)), dpF(3), dpF(3), badgeP);
                c.drawText(lbl, rect.width() + dpF(5), y + dpF(3.4f), txtP);
            }
            txtP.setTextAlign(Paint.Align.CENTER); txtP.setColor(palette.textPrimary); badgeP.setColor(palette.badgeBg);
            float tw = txtP.measureText(cp.time) + dpF(8);
            c.drawRoundRect(new RectF(x - tw / 2, cBot - dpF(15), x + tw / 2, cBot - dpF(2)), dpF(3), dpF(3), badgeP);
            c.drawText(cp.time, x, cBot - dpF(5), txtP);
        }
        txtP.setTextAlign(Paint.Align.LEFT);
    }

    private double[] priceBounds(List<MinutePoint> pts) {
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (MinutePoint p : pts) {
            if (p.price != null) { lo = Math.min(lo, p.price); hi = Math.max(hi, p.price); }
            if (p.avgPrice != null) { lo = Math.min(lo, p.avgPrice); hi = Math.max(hi, p.avgPrice); }
        }
        Double prev = series != null ? series.prevClose : null;
        if (lo > hi) { double c = prev != null ? prev : 0.0; return new double[]{ c * (1 - rangePct / 100), c * (1 + rangePct / 100) }; }
        double base = prev != null ? prev : (lo + hi) / 2, dev = Math.max(hi - base, base - lo), pad = Math.max(dev * 1.12, base * rangePct / 100);
        return new double[]{ Math.min(base - pad, lo), Math.max(base + pad, hi) };
    }
    private float xOf(int i, int n) { return n <= 1 ? 0 : rect.width() * i / (float) (n - 1); }
    private static float yOf(double p, double min, double span, float h) { return Math.max(0, Math.min(h, (float) (h - (p - min) / span * h))); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        List<MinutePoint> pts = series != null ? series.points : Collections.emptyList(); if (pts.isEmpty()) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                pressed = true; if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                float cw = Math.max(1f, getWidth() - dpF(34));
                int idx = pts.size() <= 1 ? 0 : (int) (Math.max(0f, Math.min(1f, e.getX() / cw)) * (pts.size() - 1));
                if (idx != cursorIndex) { cursorIndex = idx; if (onCursorChanged != null) onCursorChanged.accept(pts.get(idx), idx); invalidate(); }
                return true;
            }
            case MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                pressed = false; if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
                cursorIndex = -1; if (onCursorChanged != null) onCursorChanged.accept(null, -1); invalidate(); return true;
            }
        }
        return super.onTouchEvent(e);
    }

    public int currentCursorIndex() { return cursorIndex; }
    public boolean isCursorActive() { return pressed && cursorIndex >= 0; }
    public boolean hasData() { return series != null && !series.points.isEmpty(); }
    private float dpF(float v) { return UiExtensions.dpF(this, v); }
}

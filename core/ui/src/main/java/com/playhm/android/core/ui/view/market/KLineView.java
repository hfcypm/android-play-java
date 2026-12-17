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

public class KLineView extends View {
    private static final int MA5_COLOR = 0xFFE9A227, MA10_COLOR = 0xFF54A0FF, MA20_COLOR = 0xFFB06AB3;
    @Nullable private CandleSeries series;
    private QuotePalette palette = QuotePalette.defaults();
    private int cursorIndex = -1;
    private boolean pressed, showMa = true, showVolume = true;
    @Nullable public BiConsumer<Candle, Integer> onCursorChanged;

    private final Paint cP = new Paint(Paint.ANTI_ALIAS_FLAG), wP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ma5P = new Paint(Paint.ANTI_ALIAS_FLAG), ma10P = new Paint(Paint.ANTI_ALIAS_FLAG), ma20P = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridP = new Paint(Paint.ANTI_ALIAS_FLAG), chP = new Paint(Paint.ANTI_ALIAS_FLAG), txtP = new Paint(Paint.ANTI_ALIAS_FLAG), badgeP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path p5 = new Path(), p10 = new Path(), p20 = new Path();
    private final RectF rect = new RectF();
    private final List<Double> ma5 = new ArrayList<>(), ma10 = new ArrayList<>(), ma20 = new ArrayList<>();

    public KLineView(@NonNull Context c) { this(c, null); }
    public KLineView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public KLineView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d);
        wP.setStyle(Paint.Style.STROKE); wP.setStrokeWidth(dpF(1));
        for (Paint p : new Paint[]{ ma5P, ma10P, ma20P }) { p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(dpF(1.3f)); }
        gridP.setStyle(Paint.Style.STROKE); gridP.setStrokeWidth(dpF(.7f)); chP.setStrokeWidth(dpF(.8f)); txtP.setTextSize(dpF(9.5f));
    }

    public void setShowMa(boolean v) { showMa = v; invalidate(); }
    public void setShowVolume(boolean v) { showVolume = v; invalidate(); }
    public void setData(@Nullable CandleSeries v, @NonNull QuotePalette p) { series = v; palette = p; cursorIndex = -1; recomputeMa(); invalidate(); }
    public void setData(@Nullable CandleSeries v) { setData(v, palette); }
    public void setPalette(@NonNull QuotePalette p) { palette = p; invalidate(); }

    private void recomputeMa() {
        ma5.clear(); ma10.clear(); ma20.clear();
        List<Candle> cs = series != null ? series.candles : Collections.emptyList();
        double s5 = 0, s10 = 0, s20 = 0;
        for (int i = 0; i < cs.size(); i++) {
            double cl = cs.get(i).close; s5 += cl; s10 += cl; s20 += cl;
            if (i >= 5) s5 -= cs.get(i - 5).close;
            if (i >= 10) s10 -= cs.get(i - 10).close;
            if (i >= 20) s20 -= cs.get(i - 20).close;
            ma5.add(i >= 4 ? s5 / 5 : null); ma10.add(i >= 9 ? s10 / 10 : null); ma20.add(i >= 19 ? s20 / 20 : null);
        }
    }

    @Override protected void onMeasure(int ws, int hs) {
        int w = resolveSize(UiExtensions.dp(this, 320), ws);
        setMeasuredDimension(w, resolveSize(Math.max(UiExtensions.dp(this, 200), (int) (w * .78f)), hs));
    }

    @Override protected void onDraw(@NonNull Canvas c) {
        List<Candle> cs = series != null ? series.candles : Collections.emptyList();
        rect.set(0, 0, getWidth() - dpF(40), getHeight());
        if (rect.width() <= 0 || rect.height() <= 0) return;
        float mBot = rect.height() * .70f, vTop = mBot + dpF(5), vBot = rect.height() - dpF(2);
        gridP.setColor(palette.grid);
        for (int i = 0; i <= 4; i++) c.drawLine(0, mBot * i / 4, rect.width(), mBot * i / 4, gridP);
        for (int i = 1; i <= 3; i++) c.drawLine(rect.width() * i / 4, 0, rect.width() * i / 4, vBot, gridP);
        if (showVolume) c.drawLine(0, vTop - dpF(3), rect.width(), vTop - dpF(3), gridP);
        c.drawLine(rect.width(), 0, rect.width(), vBot, gridP);
        if (cs.isEmpty()) { txtP.setColor(palette.textTertiary); txtP.setTextAlign(Paint.Align.CENTER); c.drawText("—", rect.centerX(), mBot * .5f, txtP); txtP.setTextAlign(Paint.Align.LEFT); return; }

        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE; long maxV = 1;
        for (Candle x : cs) { lo = Math.min(lo, x.low); hi = Math.max(hi, x.high); maxV = Math.max(maxV, x.volumeHand); }
        if (showMa) {
            for (Double v : ma5) if (v != null) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
            for (Double v : ma10) if (v != null) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
            for (Double v : ma20) if (v != null) { lo = Math.min(lo, v); hi = Math.max(hi, v); }
        }
        double pad = Math.max(.01, hi - lo) * .04; lo -= pad; hi += pad; double span = Math.max(1e-9, hi - lo);
        float slot = rect.width() / cs.size(), bw = Math.max(dpF(1.2f), slot * .68f);

        for (int i = 0; i < cs.size(); i++) {
            Candle k = cs.get(i); float x = slot * (i + .5f); int col = k.close >= k.open ? palette.up : palette.down;
            wP.setColor(col); c.drawLine(x, yOf(k.high, lo, span, mBot), x, yOf(k.low, lo, span, mBot), wP);
            float oy = yOf(k.open, lo, span, mBot), cy = yOf(k.close, lo, span, mBot), t = Math.min(oy, cy), b = Math.max(oy, cy);
            cP.setColor(col); c.drawRect(x - bw / 2, t, x + bw / 2, b - t < dpF(1) ? t + dpF(1) : b, cP);
            if (showVolume) { cP.setColor(QuoteColors.withAlpha(col, 150)); c.drawRect(x - bw / 2, vBot - (k.volumeHand / (float) maxV) * (vBot - vTop), x + bw / 2, vBot, cP); }
        }
        if (showMa) {
            drawMa(c, ma5, slot, lo, span, mBot, p5, ma5P, MA5_COLOR);
            drawMa(c, ma10, slot, lo, span, mBot, p10, ma10P, MA10_COLOR);
            drawMa(c, ma20, slot, lo, span, mBot, p20, ma20P, MA20_COLOR);
            int li = cs.size() - 1; float lx = dpF(4); txtP.setTextAlign(Paint.Align.LEFT);
            if (ma5.get(li) != null) lx = legend(c, "MA5 " + MarketFormat.price(ma5.get(li)), MA5_COLOR, lx);
            if (ma10.get(li) != null) lx = legend(c, "MA10 " + MarketFormat.price(ma10.get(li)), MA10_COLOR, lx);
            if (ma20.get(li) != null) legend(c, "MA20 " + MarketFormat.price(ma20.get(li)), MA20_COLOR, lx);
        }
        txtP.setColor(palette.textTertiary); txtP.setTextAlign(Paint.Align.LEFT);
        for (int i = 0; i <= 4; i++) {
            double p = hi - (hi - lo) * i / 4;
            c.drawText(MarketFormat.price(p), rect.width() + dpF(3), Math.max(dpF(9), Math.min(mBot - dpF(2), yOf(p, lo, span, mBot))), txtP);
        }
        for (int idx : new LinkedHashSet<>(List.of(0, cs.size() / 2, cs.size() - 1))) {
            String d = cs.get(idx).date; String lbl = d.length() > 5 ? d.substring(d.length() - 5) : d;
            txtP.setTextAlign(idx == 0 ? Paint.Align.LEFT : (idx == cs.size() - 1 ? Paint.Align.RIGHT : Paint.Align.CENTER));
            c.drawText(lbl, Math.max(0, Math.min(rect.width(), slot * (idx + .5f))), mBot - dpF(3), txtP);
        }
        if (cursorIndex >= 0 && cursorIndex < cs.size()) {
            Candle k = cs.get(cursorIndex); float x = slot * (cursorIndex + .5f), y = yOf(k.close, lo, span, mBot);
            chP.setColor(palette.crosshair); c.drawLine(x, 0, x, vBot, chP); c.drawLine(0, y, rect.width(), y, chP);
            String pl = MarketFormat.price(k.close); badgeP.setColor(palette.badgeBg); txtP.setColor(palette.forChange(k.close - k.open)); txtP.setTextAlign(Paint.Align.LEFT);
            c.drawRoundRect(new RectF(rect.width() + dpF(1), y - dpF(7), rect.width() + dpF(7) + txtP.measureText(pl), y + dpF(7)), dpF(3), dpF(3), badgeP);
            c.drawText(pl, rect.width() + dpF(4), y + dpF(3.4f), txtP);
            String info = getContext().getString(com.playhm.android.core.designsystem.R.string.market_candle_ohlc, k.date,
                MarketFormat.price(k.open), MarketFormat.price(k.high), MarketFormat.price(k.low), MarketFormat.price(k.close));
            c.drawRoundRect(new RectF(dpF(2), dpF(2), dpF(12) + txtP.measureText(info), dpF(18)), dpF(4), dpF(4), badgeP);
            c.drawText(info, dpF(7), dpF(13), txtP);
        }
        txtP.setTextAlign(Paint.Align.LEFT);
    }

    private float legend(Canvas c, String s, int col, float x) { txtP.setColor(col); c.drawText(s, x, dpF(11), txtP); return x + txtP.measureText(s) + dpF(6); }
    private static void drawMa(Canvas c, List<Double> vals, float slot, double lo, double span, float h, Path p, Paint pt, int col) {
        p.reset(); boolean st = false;
        for (int i = 0; i < vals.size(); i++) {
            Double v = vals.get(i); if (v == null) { st = false; continue; }
            float x = slot * (i + .5f), y = yOf(v, lo, span, h);
            if (!st) { p.moveTo(x, y); st = true; } else p.lineTo(x, y);
        }
        pt.setColor(col); if (!p.isEmpty()) c.drawPath(p, pt);
    }
    private static float yOf(double p, double min, double span, float h) { return Math.max(0, Math.min(h, (float) (h - (p - min) / span * h))); }

    @Override public boolean onTouchEvent(MotionEvent e) {
        List<Candle> cs = series != null ? series.candles : Collections.emptyList(); if (cs.isEmpty()) return false;
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                pressed = true; if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                float slot = Math.max(1f, getWidth() - dpF(40)) / cs.size();
                int idx = Math.max(0, Math.min(cs.size() - 1, (int) (e.getX() / slot)));
                if (idx != cursorIndex) { cursorIndex = idx; if (onCursorChanged != null) onCursorChanged.accept(cs.get(idx), idx); invalidate(); }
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
    public boolean hasData() { return series != null && !series.candles.isEmpty(); }
    private float dpF(float v) { return UiExtensions.dpF(this, v); }
}

package com.playhm.android.feature.market.detail;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.*;
import android.util.*;
import android.view.*;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import com.playhm.android.core.designsystem.R;
import com.playhm.android.core.model.*;
import java.util.*;
import java.util.function.Consumer;

public final class StockInteractiveChartView extends View {
    private enum Mode { EMPTY, INTRADAY, KLINE }
    private Mode mode = Mode.EMPTY;
    @Nullable private StockIntradaySeries intraday;
    private List<StockCandleBar> bars = List.of();
    private int scrub = -1, gradKey;
    @Nullable public Consumer<StockChartScrubState> onScrubListener;
    private final float d, sd;
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG), dash = new Paint(Paint.ANTI_ALIAS_FLAG),
        line = new Paint(Paint.ANTI_ALIAS_FLAG), avg = new Paint(Paint.ANTI_ALIAS_FLAG),
        fill = new Paint(Paint.ANTI_ALIAS_FLAG), candle = new Paint(Paint.ANTI_ALIAS_FLAG),
        ma = new Paint(Paint.ANTI_ALIAS_FLAG), vol = new Paint(Paint.ANTI_ALIAS_FLAG),
        axis = new Paint(Paint.ANTI_ALIAS_FLAG), leg = new Paint(Paint.ANTI_ALIAS_FLAG),
        cross = new Paint(Paint.ANTI_ALIAS_FLAG), badge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path lp = new Path(), fp = new Path(), ap = new Path(), m5 = new Path(), m10 = new Path(), m20 = new Path();
    private final RectF mr = new RectF(), vr = new RectF(), br = new RectF();

    public StockInteractiveChartView(@NonNull Context c) { this(c, null); }
    public StockInteractiveChartView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public StockInteractiveChartView(@NonNull Context c, @Nullable AttributeSet a, int df) {
        super(c, a, df); d = getResources().getDisplayMetrics().density; sd = getResources().getDisplayMetrics().scaledDensity;
        grid.setStyle(Paint.Style.STROKE); grid.setStrokeWidth(.75f*d);
        dash.setStyle(Paint.Style.STROKE); dash.setStrokeWidth(d); dash.setPathEffect(new DashPathEffect(new float[]{4*d,3.5f*d}, 0));
        line.setStyle(Paint.Style.STROKE); line.setStrokeWidth(1.75f*d); line.setStrokeJoin(Paint.Join.ROUND);
        avg.setStyle(Paint.Style.STROKE); avg.setStrokeWidth(1.25f*d);
        candle.setStrokeWidth(1.15f*d); ma.setStyle(Paint.Style.STROKE); ma.setStrokeWidth(1.2f*d);
        axis.setTextSize(10*sd); axis.setTypeface(Typeface.MONOSPACE);
        leg.setTextSize(10.5f*sd); leg.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        cross.setStyle(Paint.Style.STROKE); cross.setStrokeWidth(d); cross.setPathEffect(new DashPathEffect(new float[]{3*d,2.5f*d}, 0));
    }

    private boolean isDark() { return ColorUtils.calculateLuminance(attr(R.attr.palBgMid, Color.WHITE)) < 0.42; }
    private int up() { return isDark() ? 0xFFFF5252 : 0xFFE53935; }
    private int dn() { return isDark() ? 0xFF26C281 : 0xFF00A86B; }
    private int attr(int id, int fb) { TypedValue tv = new TypedValue(); return getContext().getTheme().resolveAttribute(id, tv, true) ? tv.data : fb; }

    public void submitIntraday(@NonNull StockIntradaySeries s) { mode = Mode.INTRADAY; intraday = s; bars = List.of(); scrub = -1; gradKey = 0; notifyDefault(); invalidate(); }
    public void submitKline(@NonNull List<StockCandleBar> list) { mode = Mode.KLINE; intraday = null; bars = list.size() > 66 ? list.subList(list.size()-66, list.size()) : list; scrub = -1; notifyDefault(); invalidate(); }
    public void clearChart() { mode = Mode.EMPTY; intraday = null; bars = List.of(); scrub = -1; invalidate(); }

    @Override protected void onDraw(@NonNull Canvas c) {
        float w = getWidth(), h = getHeight(); if (w <= 40*d || h <= 60*d) return;
        int ts = attr(R.attr.palTextSecondary, Color.GRAY), tt = attr(R.attr.palTextTertiary, Color.LTGRAY);
        grid.setColor(ColorUtils.setAlphaComponent(tt, isDark() ? 46 : 36));
        dash.setColor(ColorUtils.setAlphaComponent(ts, 130));
        cross.setColor(ColorUtils.setAlphaComponent(ts, 190));
        float top = 20*d, xh = 18*d, pad = 6*d, tot = h - top - 4*d, mh = (tot - xh) * .74f, vh = (tot - xh) - mh;
        mr.set(pad, top, w - pad, top + mh); vr.set(pad, mr.bottom + xh, w - pad, mr.bottom + xh + vh);
        c.drawRect(mr, grid); c.drawRect(vr, grid);
        for (int i = 1; i <= 3; i++) {
            float y = mr.top + mr.height()*i/4f; c.drawLine(mr.left, y, mr.right, y, grid);
            float x = mr.left + mr.width()*i/4f; c.drawLine(x, mr.top, x, mr.bottom, grid);
        }
        c.drawLine(vr.left, vr.centerY(), vr.right, vr.centerY(), grid);
        if (mode == Mode.INTRADAY && intraday != null && !intraday.points.isEmpty()) drawIntraday(c, intraday);
        else if (mode == Mode.KLINE && !bars.isEmpty()) drawKline(c, bars);
    }

    private void drawIntraday(Canvas c, StockIntradaySeries s) {
        List<StockIntradayPoint> pts = s.points;
        double pc = s.prevClose > 0 ? s.prevClose : pts.get(0).price, dev = 0;
        for (StockIntradayPoint p : pts) { dev = Math.max(dev, Math.abs(p.price - pc)); dev = Math.max(dev, Math.abs(p.avgPrice - pc)); }
        double hs = Math.max(dev * 1.12, pc * 0.004), mx = pc + hs, mn = Math.max(.01, pc - hs), rg = Math.max(.0001, mx - mn);
        int slots = s.days == 1 ? Math.max(241, pts.size()) : Math.max(pts.size(), 2);
        StockIntradayPoint act = (scrub >= 0 && scrub < pts.size()) ? pts.get(scrub) : pts.get(pts.size()-1);
        double ld = act.price - pc; int tc = ld > .0001 ? up() : (ld < -.0001 ? dn() : attr(R.attr.palTextSecondary, Color.GRAY));
        leg.setColor(tc); String pl = "价 " + fp(act.price); c.drawText(pl, mr.left+2*d, mr.top-5*d, leg);
        leg.setColor(isDark() ? 0xFFFFB74D : 0xFFF59E0B); c.drawText("均 " + fp(act.avgPrice), mr.left+12*d+leg.measureText(pl), mr.top-5*d, leg);
        float by = yp(pc, mx, rg); c.drawLine(mr.left, by, mr.right, by, dash);
        lp.reset(); fp.reset(); ap.reset();
        for (int i = 0; i < pts.size(); i++) {
            StockIntradayPoint p = pts.get(i); float x = mr.left + (float)i/(slots-1)*mr.width(), y = yp(p.price, mx, rg), ay = yp(p.avgPrice, mx, rg);
            if (i == 0) { lp.moveTo(x,y); fp.moveTo(x,mr.bottom); fp.lineTo(x,y); ap.moveTo(x,ay); }
            else { lp.lineTo(x,y); fp.lineTo(x,y); ap.lineTo(x,ay); }
            if (i == pts.size()-1) { fp.lineTo(x,mr.bottom); fp.close(); }
        }
        int gk = (Math.round(mr.height()) << 4) ^ tc;
        if (gradKey != gk) { gradKey = gk; fill.setShader(new LinearGradient(0, mr.top, 0, mr.bottom, ColorUtils.setAlphaComponent(tc, isDark()?72:52), ColorUtils.setAlphaComponent(tc, 4), Shader.TileMode.CLAMP)); }
        c.drawPath(fp, fill); avg.setColor(isDark()?0xFFFFB74D:0xFFF59E0B); c.drawPath(ap, avg); line.setColor(tc); c.drawPath(lp, line);
        yPair(c, mr.top+10*d, fp(mx), String.format(Locale.US, "+%.2f%%", Math.abs((mx-pc)/pc*100)), up());
        yPair(c, by-3*d, fp(pc), "0.00%", attr(R.attr.palTextTertiary, Color.GRAY));
        yPair(c, mr.bottom-3*d, fp(mn), String.format(Locale.US, "-%.2f%%", Math.abs((mn-pc)/pc*100)), dn());
        long mv = 1; for (StockIntradayPoint p : pts) mv = Math.max(mv, p.volumeHands);
        float hb = Math.max(.6f*d, mr.width()/slots*.36f);
        for (int i = 0; i < pts.size(); i++) {
            StockIntradayPoint p = pts.get(i); double pp = i > 0 ? pts.get(i-1).price : pc;
            vol.setColor(ColorUtils.setAlphaComponent(p.price >= pp ? up() : dn(), 200));
            float cx = mr.left + (float)i/(slots-1)*mr.width(), bh = Math.max(d, (float)p.volumeHands/mv*(vr.height()-4*d));
            c.drawRect(cx-hb, vr.bottom-bh, cx+hb, vr.bottom, vol);
        }
        if (scrub >= 0 && scrub < pts.size()) drawCross(c, mr.left + (float)scrub/(slots-1)*mr.width(), yp(act.price, mx, rg), fp(act.price), act.time, tc);
    }

    private void drawKline(Canvas c, List<StockCandleBar> bs) {
        double hi = Double.NEGATIVE_INFINITY, lo = Double.POSITIVE_INFINITY; long mv = 1;
        for (StockCandleBar b : bs) {
            hi = Math.max(hi, b.high); lo = Math.min(lo, b.low); mv = Math.max(mv, b.volumeHands);
            if (b.ma5 != null) { hi = Math.max(hi, b.ma5); lo = Math.min(lo, b.ma5); }
            if (b.ma10 != null) { hi = Math.max(hi, b.ma10); lo = Math.min(lo, b.ma10); }
            if (b.ma20 != null) { hi = Math.max(hi, b.ma20); lo = Math.min(lo, b.ma20); }
        }
        double pad = Math.max((hi-lo)*.08, hi*.005), top = hi+pad, bot = Math.max(.01, lo-pad), rg = Math.max(.0001, top-bot);
        float sw = mr.width()/bs.size(), hb = Math.max(1.2f*d, Math.min(6.5f*d, sw*.36f));
        m5.reset(); m10.reset(); m20.reset(); boolean s5=false, s10=false, s20=false;
        for (int i = 0; i < bs.size(); i++) {
            StockCandleBar b = bs.get(i); float cx = mr.left + (i+.5f)*sw;
            int col = b.close >= b.open ? up() : dn(); candle.setColor(col);
            candle.setStyle(Paint.Style.STROKE); c.drawLine(cx, yp(b.high,top,rg), cx, yp(b.low,top,rg), candle);
            float oy = yp(b.open,top,rg), cy = yp(b.close,top,rg);
            candle.setStyle(Paint.Style.FILL); c.drawRect(cx-hb, Math.min(oy,cy), cx+hb, Math.max(Math.max(oy,cy), Math.min(oy,cy)+1.2f*d), candle);
            if (b.ma5 != null) { float y = yp(b.ma5,top,rg); if (!s5) { m5.moveTo(cx,y); s5=true; } else m5.lineTo(cx,y); }
            if (b.ma10 != null) { float y = yp(b.ma10,top,rg); if (!s10) { m10.moveTo(cx,y); s10=true; } else m10.lineTo(cx,y); }
            if (b.ma20 != null) { float y = yp(b.ma20,top,rg); if (!s20) { m20.moveTo(cx,y); s20=true; } else m20.lineTo(cx,y); }
            vol.setColor(ColorUtils.setAlphaComponent(col, 200));
            c.drawRect(cx-hb, vr.bottom-Math.max(d, (float)b.volumeHands/mv*(vr.height()-4*d)), cx+hb, vr.bottom, vol);
        }
        if (s5) { ma.setColor(isDark()?0xFFFFB74D:0xFFF59E0B); c.drawPath(m5, ma); }
        if (s10) { ma.setColor(isDark()?0xFF64B5F6:0xFF2563EB); c.drawPath(m10, ma); }
        if (s20) { ma.setColor(isDark()?0xFFCE93D8:0xFF9333EA); c.drawPath(m20, ma); }
        if (scrub >= 0 && scrub < bs.size()) {
            StockCandleBar b = bs.get(scrub);
            drawCross(c, mr.left+(scrub+.5f)*sw, yp(b.close,top,rg), fp(b.close), b.date, b.close >= b.open ? up() : dn());
        }
    }

    private float yp(double v, double max, double rg) { return mr.top + (float) Math.max(0, Math.min(1, (max-v)/rg)) * mr.height(); }
    private void yPair(Canvas c, float y, String l, String r, int col) {
        axis.setColor(col); axis.setTextAlign(Paint.Align.LEFT); c.drawText(l, mr.left+3*d, y, axis);
        axis.setTextAlign(Paint.Align.RIGHT); c.drawText(r, mr.right-3*d, y, axis); axis.setTextAlign(Paint.Align.LEFT);
    }
    private void drawCross(Canvas c, float cx, float cy, String pl, String tl, int dot) {
        c.drawLine(cx, mr.top, cx, vr.bottom, cross); c.drawLine(mr.left, cy, mr.right, cy, cross);
        badge.setColor(Color.WHITE); c.drawCircle(cx, cy, 4.5f*d, badge); badge.setColor(dot); c.drawCircle(cx, cy, 3*d, badge);
        float pw = axis.measureText(pl)+10*d, ph = 16*d, pL = cx > mr.centerX() ? mr.left : mr.right-pw, pT = Math.max(mr.top, Math.min(mr.bottom-ph, cy-ph/2));
        br.set(pL, pT, pL+pw, pT+ph); badge.setColor(attr(R.attr.palAccent, dot)); c.drawRoundRect(br, 4*d, 4*d, badge);
        axis.setColor(Color.WHITE); axis.setTextAlign(Paint.Align.CENTER); c.drawText(pl, br.centerX(), br.bottom-4*d, axis);
        float tw = axis.measureText(tl)+10*d, tL = Math.max(mr.left, Math.min(mr.right-tw, cx-tw/2));
        br.set(tL, mr.bottom+d, tL+tw, mr.bottom+17*d); c.drawRoundRect(br, 4*d, 4*d, badge);
        c.drawText(tl, br.centerX(), br.bottom-4*d, axis); axis.setTextAlign(Paint.Align.LEFT);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override public boolean onTouchEvent(MotionEvent ev) {
        boolean has = (mode == Mode.INTRADAY && intraday != null && !intraday.points.isEmpty()) || (mode == Mode.KLINE && !bars.isEmpty());
        if (!has) return super.onTouchEvent(ev);
        if (ev.getActionMasked() == MotionEvent.ACTION_DOWN || ev.getActionMasked() == MotionEvent.ACTION_MOVE) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            float ratio = mr.width() <= 1 ? 0 : Math.max(0f, Math.min(1f, (ev.getX()-mr.left)/mr.width()));
            if (mode == Mode.INTRADAY && intraday != null) {
                int slots = intraday.days == 1 ? Math.max(241, intraday.points.size()) : Math.max(intraday.points.size(), 2);
                int idx = Math.max(0, Math.min(intraday.points.size()-1, Math.round(ratio*(slots-1))));
                if (idx != scrub) {
                    scrub = idx; StockIntradayPoint p = intraday.points.get(idx);
                    double prev = intraday.prevClose > 0 ? intraday.prevClose : intraday.points.get(0).price;
                    double pct = (p.price - prev) / prev * 100.0;
                    if (onScrubListener != null) onScrubListener.accept(new StockChartScrubState(true,
                        p.time + "  现价 " + fp(p.price) + " (" + (pct>=0?"+":"") + String.format(Locale.US,"%.2f%%",pct) + ")",
                        "均价 " + fp(p.avgPrice) + " · 量 " + fh(p.volumeHands), Double.compare(pct, 0)));
                    invalidate();
                }
            } else if (mode == Mode.KLINE) {
                int idx = Math.max(0, Math.min(bars.size()-1, (int)(ratio*bars.size())));
                if (idx != scrub) {
                    scrub = idx; StockCandleBar b = bars.get(idx);
                    double pct = b.changePercent != null ? b.changePercent : (b.open > 0 ? (b.close-b.open)/b.open*100 : 0);
                    if (onScrubListener != null) onScrubListener.accept(new StockChartScrubState(true,
                        b.date + " 开" + fp(b.open) + " 高" + fp(b.high) + " 低" + fp(b.low) + " 收" + fp(b.close),
                        "涨跌 " + (pct>=0?"+":"") + String.format(Locale.US,"%.2f%%",pct) + " · 量 " + fh(b.volumeHands), Double.compare(b.close, b.open)));
                    invalidate();
                }
            }
            return true;
        } else if (ev.getActionMasked() == MotionEvent.ACTION_UP || ev.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            scrub = -1; notifyDefault(); invalidate(); return true;
        }
        return super.onTouchEvent(ev);
    }
    private void notifyDefault() { if (onScrubListener != null) onScrubListener.accept(new StockChartScrubState(false, getContext().getString(R.string.stock_chart_touch_hint), "", 0)); }
    private static String fp(double v) { return String.format(Locale.US, "%.2f", v); }
    private static String fh(long h) { return h >= 100_000_000L ? String.format(Locale.US,"%.2f亿手",h/1e8) : (h >= 10_000L ? String.format(Locale.US,"%.2f万手",h/1e4) : h+"手"); }
}

package com.playhm.android.core.ui.view.market;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.market.MarketFormat;
import com.playhm.android.core.model.market.SectorRow;
import com.playhm.android.core.ui.ext.UiExtensions;
import java.util.*;
import java.util.function.Consumer;

public class SectorTreemapView extends View {
    private static final class Cell { final RectF r; final SectorRow s; Cell(RectF r, SectorRow s) { this.r=r; this.s=s; } }
    private List<SectorRow> sectors = Collections.emptyList();
    private QuotePalette palette = QuotePalette.defaults();
    private final List<Cell> cells = new ArrayList<>();
    @Nullable public Consumer<SectorRow> onSectorClick;
    public int maxSectors = 30;
    private final Paint cellP = new Paint(Paint.ANTI_ALIAS_FLAG), bdrP = new Paint(Paint.ANTI_ALIAS_FLAG), txtP = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SectorTreemapView(@NonNull Context c) { this(c, null); }
    public SectorTreemapView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public SectorTreemapView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d); bdrP.setStyle(Paint.Style.STROKE); bdrP.setStrokeWidth(UiExtensions.dpF(this, .8f));
        txtP.setTextSize(UiExtensions.dpF(this, 10)); txtP.setFakeBoldText(true);
    }

    public void setData(@NonNull List<SectorRow> v, @NonNull QuotePalette p) { sectors = v; palette = p; layoutCells(); invalidate(); }
    @Override protected void onMeasure(int ws, int hs) { int w = resolveSize(UiExtensions.dp(this, 320), ws); setMeasuredDimension(w, resolveSize((int) (w * .62f), hs)); }
    @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); layoutCells(); }

    private void layoutCells() {
        cells.clear(); if (getWidth() <= 0 || getHeight() <= 0) return;
        List<SectorRow> items = new ArrayList<>();
        for (int i = 0; i < Math.min(maxSectors, sectors.size()); i++) if (sectors.get(i).changePct != null) items.add(sectors.get(i));
        if (items.isEmpty()) return;
        double rem = 0; for (SectorRow s : items) rem += Math.max(1.0, s.amountYuan != null ? s.amountYuan : 0.0);
        float l = 0, t = 0, r = getWidth(), b = getHeight(); boolean horiz = true;
        for (SectorRow s : items) {
            if (rem <= 0) break;
            double wt = Math.max(1.0, s.amountYuan != null ? s.amountYuan : 0.0);
            float f = Math.max(.02f, Math.min(1f, (float) (wt / rem)));
            RectF rc;
            if (horiz) { float ch = (b - t) * f; rc = new RectF(l, t, r, t + ch); t += ch; }
            else { float cw = (r - l) * f; rc = new RectF(l, t, l + cw, b); l += cw; }
            cells.add(new Cell(rc, s)); rem -= wt; horiz = !horiz;
        }
    }

    @Override protected void onDraw(@NonNull Canvas c) {
        if (cells.isEmpty()) {
            txtP.setColor(palette.textTertiary); txtP.setTextAlign(Paint.Align.CENTER);
            c.drawText("—", getWidth() / 2f, getHeight() / 2f, txtP); txtP.setTextAlign(Paint.Align.LEFT); return;
        }
        bdrP.setColor(palette.badgeBg);
        for (Cell cell : cells) {
            double v = cell.s.changePct != null ? cell.s.changePct : 0.0;
            int a = Math.abs(v) >= 5.0 ? 235 : (Math.abs(v) >= 2.0 ? 190 : 140);
            cellP.setColor(QuoteColors.withAlpha(v >= 0 ? palette.up : palette.down, a));
            float p = UiExtensions.dpF(this, 1);
            RectF in = new RectF(cell.r.left + p, cell.r.top + p, cell.r.right - p, cell.r.bottom - p);
            c.drawRect(in, cellP); c.drawRect(in, bdrP);
            if (in.width() > UiExtensions.dpF(this, 46) && in.height() > UiExtensions.dpF(this, 26)) {
                txtP.setTextAlign(Paint.Align.CENTER);
                txtP.setColor(0xF2FFFFFF); c.drawText(cell.s.name, in.centerX(), in.centerY() - p, txtP);
                txtP.setColor(0xCCFFFFFF); c.drawText(MarketFormat.pct(cell.s.changePct), in.centerX(), in.centerY() + UiExtensions.dpF(this, 11), txtP);
            }
        }
        txtP.setTextAlign(Paint.Align.LEFT);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            for (Cell cell : cells) if (cell.r.contains(e.getX(), e.getY())) {
                if (onSectorClick != null) onSectorClick.accept(cell.s); return true;
            }
        }
        return super.onTouchEvent(e);
    }
    public int cellCount() { return cells.size(); }
}

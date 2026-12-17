package com.playhm.android.core.ui.view.market;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.market.BreadthBucket;
import com.playhm.android.core.model.market.MarketBreadth;
import com.playhm.android.core.ui.ext.UiExtensions;
import java.util.List;

public class BreadthBarView extends View {
    @Nullable private MarketBreadth breadth;
    private QuotePalette palette = QuotePalette.defaults();
    private final Paint barP = new Paint(Paint.ANTI_ALIAS_FLAG), textP = new Paint(Paint.ANTI_ALIAS_FLAG), axisP = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BreadthBarView(@NonNull Context c) { this(c, null); }
    public BreadthBarView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public BreadthBarView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d); textP.setTextSize(UiExtensions.dpF(this, 9));
        axisP.setStyle(Paint.Style.STROKE); axisP.setStrokeWidth(UiExtensions.dpF(this, .8f));
    }

    public void setData(@Nullable MarketBreadth v, @NonNull QuotePalette p) { breadth = v; palette = p; invalidate(); }
    public void setData(@Nullable MarketBreadth v) { setData(v, palette); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(resolveSize(UiExtensions.dp(this, 320), wSpec), resolveSize(UiExtensions.dp(this, 96), hSpec));
    }

    @Override protected void onDraw(@NonNull Canvas c) {
        if (breadth == null || breadth.buckets.isEmpty()) {
            textP.setColor(palette.textTertiary); textP.setTextAlign(Paint.Align.CENTER);
            c.drawText("—", getWidth() / 2f, getHeight() / 2f, textP); textP.setTextAlign(Paint.Align.LEFT); return;
        }
        List<BreadthBucket> bs = breadth.buckets;
        float top = UiExtensions.dpF(this, 6), bot = getHeight() - UiExtensions.dpF(this, 14), cw = getWidth(), slot = cw / bs.size();
        int maxC = 1; for (BreadthBucket b : bs) maxC = Math.max(maxC, b.count);
        axisP.setColor(palette.grid);
        for (int i = 0; i < bs.size(); i++) if (bs.get(i).pct == 0) { float x = slot * (i + .5f); c.drawLine(x, top, x, bot, axisP); break; }
        float gap = Math.max(UiExtensions.dpF(this, .6f), slot * .18f);
        for (int i = 0; i < bs.size(); i++) {
            BreadthBucket b = bs.get(i); float l = slot * i + gap, r = slot * (i + 1) - gap; if (r <= l) continue;
            barP.setColor(b.pct > 0 ? QuoteColors.withAlpha(palette.up, 210) : (b.pct < 0 ? QuoteColors.withAlpha(palette.down, 210) : QuoteColors.withAlpha(palette.flat, 190)));
            c.drawRect(l, bot - (b.count / (float) maxC) * (bot - top), r, bot, barP);
        }
        textP.setColor(palette.textTertiary); float ly = getHeight() - UiExtensions.dpF(this, 2);
        textP.setTextAlign(Paint.Align.LEFT); c.drawText(bs.get(0).pct + "%", 0, ly, textP);
        textP.setTextAlign(Paint.Align.CENTER); c.drawText("0", cw / 2, ly, textP);
        textP.setTextAlign(Paint.Align.RIGHT); c.drawText("+" + bs.get(bs.size() - 1).pct + "%", cw, ly, textP);
        textP.setTextAlign(Paint.Align.LEFT);
    }
}

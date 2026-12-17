package com.playhm.android.core.ui.view.market;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.market.FundFlow;
import com.playhm.android.core.model.market.MarketFormat;
import com.playhm.android.core.ui.ext.UiExtensions;

public class FundFlowBarView extends View {
    @Nullable private FundFlow flow;
    private QuotePalette palette = QuotePalette.defaults();
    private final Paint barP = new Paint(Paint.ANTI_ALIAS_FLAG), trackP = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textP = new Paint(Paint.ANTI_ALIAS_FLAG), centerP = new Paint(Paint.ANTI_ALIAS_FLAG);

    public FundFlowBarView(@NonNull Context c) { this(c, null); }
    public FundFlowBarView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public FundFlowBarView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d); textP.setTextSize(UiExtensions.dpF(this, 10));
        centerP.setStyle(Paint.Style.STROKE); centerP.setStrokeWidth(UiExtensions.dpF(this, .9f));
    }

    public void setData(@Nullable FundFlow v, @NonNull QuotePalette p) { flow = v; palette = p; requestLayout(); invalidate(); }
    public void setData(@Nullable FundFlow v) { setData(v, palette); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        setMeasuredDimension(resolveSize(UiExtensions.dp(this, 320), wSpec), resolveSize(UiExtensions.dp(this, 112), hSpec));
    }

    @Override protected void onDraw(@NonNull Canvas c) {
        if (flow == null) {
            textP.setColor(palette.textTertiary); textP.setTextAlign(Paint.Align.CENTER);
            c.drawText("—", getWidth() / 2f, getHeight() / 2f, textP); textP.setTextAlign(Paint.Align.LEFT); return;
        }
        String[] labels = {
            getContext().getString(com.playhm.android.core.designsystem.R.string.market_fund_main),
            getContext().getString(com.playhm.android.core.designsystem.R.string.market_fund_super_large),
            getContext().getString(com.playhm.android.core.designsystem.R.string.market_fund_large),
            getContext().getString(com.playhm.android.core.designsystem.R.string.market_fund_medium),
            getContext().getString(com.playhm.android.core.designsystem.R.string.market_fund_small)
        };
        Double[] vals = { flow.mainYuan, flow.superLargeYuan, flow.largeYuan, flow.mediumYuan, flow.smallYuan };
        float tL = UiExtensions.dpF(this, 42), tR = getWidth() - UiExtensions.dpF(this, 64), tW = Math.max(1f, tR - tL);
        float rh = getHeight() / 5f, bh = Math.max(UiExtensions.dpF(this, 4), rh * .46f), cx = (tL + tR) / 2f, hw = tW / 2f;
        double maxAbs = 1.0; for (Double v : vals) if (v != null) maxAbs = Math.max(maxAbs, Math.abs(v));
        trackP.setColor(palette.neutralFill); centerP.setColor(palette.grid);
        for (int i = 0; i < 5; i++) {
            float cy = rh * i + rh / 2f, top = cy - bh / 2f, bot = cy + bh / 2f;
            c.drawRoundRect(new RectF(tL, top, tR, bot), bh / 2, bh / 2, trackP);
            textP.setColor(palette.textSecondary); textP.setTextAlign(Paint.Align.LEFT);
            c.drawText(labels[i], 0, cy + UiExtensions.dpF(this, 3.4f), textP);
            Double y = vals[i];
            if (y != null && y != 0.0) {
                float len = Math.max(UiExtensions.dpF(this, 1.5f), (float) (hw * Math.abs(y) / maxAbs));
                barP.setColor(y > 0 ? palette.up : palette.down);
                c.drawRoundRect(y > 0 ? new RectF(cx, top, cx + len, bot) : new RectF(cx - len, top, cx, bot), bh / 2, bh / 2, barP);
            }
            textP.setColor(y == null ? palette.textTertiary : (y > 0 ? palette.up : (y < 0 ? palette.down : palette.flat)));
            textP.setTextAlign(Paint.Align.RIGHT);
            c.drawText(MarketFormat.signedAmount(y), getWidth(), cy + UiExtensions.dpF(this, 3.4f), textP);
        }
        c.drawLine(cx, 0, cx, getHeight(), centerP); textP.setTextAlign(Paint.Align.LEFT);
    }
}

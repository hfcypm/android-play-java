package com.playhm.android.core.ui.view;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.designsystem.theme.PlayHmThemeManager;
import com.playhm.android.core.model.TrendBarPoint;
import com.playhm.android.core.ui.ext.UiExtensions;
import java.util.*;

public class TrendBarsView extends View {
    private List<TrendBarPoint> buckets = Collections.emptyList();
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    public TrendBarsView(@NonNull Context c) { this(c, null); }
    public TrendBarsView(@NonNull Context c, @Nullable AttributeSet a) { this(c, a, 0); }
    public TrendBarsView(@NonNull Context c, @Nullable AttributeSet a, int d) {
        super(c, a, d); labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(@NonNull List<TrendBarPoint> data) { buckets = data; invalidate(); }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        super.onMeasure(wSpec, MeasureSpec.makeMeasureSpec(resolveSize(UiExtensions.dp(this, 82), hSpec), MeasureSpec.EXACTLY));
    }

    @Override protected void onDraw(@NonNull Canvas c) {
        if (buckets.isEmpty() || getWidth() <= 0 || getHeight() <= 0) return;
        float w = getWidth(), h = getHeight(), d = getResources().getDisplayMetrics().density;
        int acc = PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palAccent);
        int muted = PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palMuted);
        int lc = PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palTextTertiary);
        int lac = PlayHmThemeManager.resolveAttrColor(getContext(), com.playhm.android.core.designsystem.R.attr.palTextSecondary);
        int maxV = 1; for (TrendBarPoint p : buckets) maxV = Math.max(maxV, p.value);
        float slot = w / buckets.size(), top = 18 * d, bot = h - 18 * d, maxH = Math.max(8 * d, bot - top);
        labelPaint.setTextSize(10 * getResources().getDisplayMetrics().scaledDensity);
        for (int i = 0; i < buckets.size(); i++) {
            TrendBarPoint b = buckets.get(i);
            float cx = (i + .5f) * slot, bw = Math.min(24 * d, slot * .48f);
            float bh = b.value > 0 ? Math.max(6 * d, maxH * b.value / maxV) : 2 * d;
            barPaint.setColor(b.value > 0 ? acc : muted);
            rect.set(cx - bw * .5f, bot - bh, cx + bw * .5f, bot);
            c.drawRoundRect(rect, 4 * d, 4 * d, barPaint);
            if (b.value > 0) { labelPaint.setColor(lac); c.drawText(Integer.toString(b.value), cx, bot - bh - 4 * d, labelPaint); }
            labelPaint.setColor(lc); c.drawText(b.label, cx, h - 4 * d, labelPaint);
        }
    }
}

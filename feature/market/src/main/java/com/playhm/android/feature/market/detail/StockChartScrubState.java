package com.playhm.android.feature.market.detail;

import androidx.annotation.NonNull;

public final class StockChartScrubState {
    public final boolean isActive;
    @NonNull public final String headline, subline;
    public final int deltaSign;
    public StockChartScrubState(boolean isActive, @NonNull String headline, @NonNull String subline, int deltaSign) {
        this.isActive=isActive; this.headline=headline; this.subline=subline; this.deltaSign=deltaSign;
    }
}

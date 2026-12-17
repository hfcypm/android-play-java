package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;

public enum ChartMode {
    MINUTE("分时", 1), MINUTE_5D("五日", 5), KLINE("K线", 1);
    @NonNull public final String titleZh;
    public final int minuteDays;
    ChartMode(@NonNull String titleZh, int minuteDays) { this.titleZh = titleZh; this.minuteDays = minuteDays; }
    public boolean isMinuteFamily() { return minuteDays >= 1 && this != KLINE; }
}

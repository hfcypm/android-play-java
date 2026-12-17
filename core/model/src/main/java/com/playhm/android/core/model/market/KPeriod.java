package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;

public enum KPeriod {
    MIN5(5, "5分"), MIN15(15, "15分"), MIN30(30, "30分"), MIN60(60, "60分"),
    DAY(101, "日K"), WEEK(102, "周K"), MONTH(103, "月K");
    public final int klt;
    @NonNull public final String titleZh;
    KPeriod(int klt, @NonNull String titleZh) { this.klt = klt; this.titleZh = titleZh; }
    public boolean isMinute() { return klt < 101; }
}

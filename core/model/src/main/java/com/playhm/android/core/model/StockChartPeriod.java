package com.playhm.android.core.model;

import androidx.annotation.NonNull;

public enum StockChartPeriod {
    INTRADAY_1D("1d"), INTRADAY_5D("5d"), KLINE_DAY("day"), KLINE_WEEK("week"), KLINE_MONTH("month");
    @NonNull public final String apiCode;
    StockChartPeriod(@NonNull String apiCode) { this.apiCode = apiCode; }
}

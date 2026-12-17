package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public enum StockMarketBoard {
    SH_MAIN("sh", "沪A", "SH"), SH_STAR("sh", "科创", "STAR"),
    SZ_MAIN("sz", "深A", "SZ"), SZ_CHINEXT("sz", "创业", "ChiNext"),
    BJ("bj", "北证", "BSE"), INDEX("sh", "指数", "INDEX"), ETF("sh", "ETF", "ETF");
    @NonNull public final String prefix;
    @NonNull public final String labelZh;
    @NonNull public final String labelEn;
    StockMarketBoard(@NonNull String prefix, @NonNull String labelZh, @NonNull String labelEn) {
        this.prefix = prefix; this.labelZh = labelZh; this.labelEn = labelEn;
    }
    @NonNull public static StockMarketBoard fromNameOrDefault(@Nullable String name) {
        if (name == null) return SH_MAIN;
        for (StockMarketBoard b : values()) if (b.name().equals(name)) return b;
        return SH_MAIN;
    }
}

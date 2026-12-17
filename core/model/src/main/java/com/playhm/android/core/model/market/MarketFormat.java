package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Locale;

public final class MarketFormat {
    private MarketFormat() { }
    @NonNull public static String price(@Nullable Double value) {
        return (value == null || value.isNaN()) ? "--" : String.format(Locale.CHINA, "%.2f", value);
    }
    @NonNull public static String index(@Nullable Double value) {
        return (value == null || value.isNaN()) ? "--" : String.format(Locale.CHINA, "%,.2f", value);
    }
    @NonNull public static String pct(@Nullable Double value) {
        return (value == null || value.isNaN()) ? "--" : String.format(Locale.CHINA, "%+.2f%%", value);
    }
    @NonNull public static String delta(@Nullable Double value) {
        return (value == null || value.isNaN()) ? "--" : String.format(Locale.CHINA, "%+.2f", value);
    }
    @NonNull public static String pctWithArrow(@Nullable Double value) {
        if (value == null || value.isNaN()) return "--";
        if (value > 0) return "▲ " + pct(value);
        if (value < 0) return "▼ " + pct(value);
        return "0.00%";
    }
    @NonNull public static String amount(@Nullable Double value) {
        if (value == null || value.isNaN()) return "--";
        double abs = Math.abs(value);
        if (abs >= 1e12) return String.format(Locale.CHINA, "%.2f 万亿", value / 1e12);
        if (abs >= 1e8) return String.format(Locale.CHINA, "%.2f 亿", value / 1e8);
        if (abs >= 1e4) return String.format(Locale.CHINA, "%.2f 万", value / 1e4);
        return String.format(Locale.CHINA, "%.0f", value);
    }
    @NonNull public static String signedAmount(@Nullable Double value) {
        if (value == null || value.isNaN()) return "--";
        return (value > 0 ? "+" : "") + amount(value);
    }
    @NonNull public static String hands(@Nullable Long value) {
        if (value == null) return "--";
        if (value >= 100_000_000L) return String.format(Locale.CHINA, "%.2f 亿手", value / 1e8);
        if (value >= 10_000L) return String.format(Locale.CHINA, "%.2f 万手", value / 1e4);
        return value + " 手";
    }
    @NonNull public static String plainPct(@Nullable Double value) {
        return (value == null || value.isNaN()) ? "--" : String.format(Locale.CHINA, "%.2f%%", value);
    }
    @Nullable public static Double limitPrice(@Nullable Double prevClose, int limitPct, boolean up) {
        if (prevClose == null || prevClose <= 0.0) return null;
        double raw = prevClose * (1.0 + (up ? limitPct : -limitPct) / 100.0);
        return Math.round(raw * 100.0) / 100.0;
    }
}

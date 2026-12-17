package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class StockCandleBar {
    @NonNull public final String date;
    public final double open;
    public final double close;
    public final double high;
    public final double low;
    public final long volumeHands;
    public final double amountYuan;
    @Nullable public final Double changePercent;
    @Nullable public final Double turnoverRate;
    @Nullable public final Double ma5;
    @Nullable public final Double ma10;
    @Nullable public final Double ma20;

    public StockCandleBar(
        @NonNull String date,
        double open,
        double close,
        double high,
        double low,
        long volumeHands,
        double amountYuan,
        @Nullable Double changePercent,
        @Nullable Double turnoverRate,
        @Nullable Double ma5,
        @Nullable Double ma10,
        @Nullable Double ma20
    ) {
        this.date = date;
        this.open = open;
        this.close = close;
        this.high = high;
        this.low = low;
        this.volumeHands = volumeHands;
        this.amountYuan = amountYuan;
        this.changePercent = changePercent;
        this.turnoverRate = turnoverRate;
        this.ma5 = ma5;
        this.ma10 = ma10;
        this.ma20 = ma20;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockCandleBar that)) return false;
        return Objects.equals(date, that.date) && Double.compare(that.open, open) == 0 && Double.compare(that.close, close) == 0 && Double.compare(that.high, high) == 0 && Double.compare(that.low, low) == 0 && volumeHands == that.volumeHands && Double.compare(that.amountYuan, amountYuan) == 0 && Objects.equals(changePercent, that.changePercent) && Objects.equals(turnoverRate, that.turnoverRate) && Objects.equals(ma5, that.ma5) && Objects.equals(ma10, that.ma10) && Objects.equals(ma20, that.ma20);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date, open, close, high, low, volumeHands, amountYuan, changePercent, turnoverRate, ma5, ma10, ma20);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockCandleBar(" + "date=" + date + ", " + "open=" + open + ", " + "close=" + close + ", " + "high=" + high + ", " + "low=" + low + ", " + "volumeHands=" + volumeHands + ", " + "amountYuan=" + amountYuan + ", " + "changePercent=" + changePercent + ", " + "turnoverRate=" + turnoverRate + ", " + "ma5=" + ma5 + ", " + "ma10=" + ma10 + ", " + "ma20=" + ma20 + ")";
    }
}

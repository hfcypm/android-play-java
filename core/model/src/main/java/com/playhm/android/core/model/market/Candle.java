package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class Candle {
    @NonNull public final String date;
    public final double open;
    public final double close;
    public final double high;
    public final double low;
    public final long volumeHand;
    public final double amountYuan;
    @Nullable public final Double changePct;
    @Nullable public final Double turnoverPct;

    public Candle(
        @NonNull String date,
        double open,
        double close,
        double high,
        double low,
        long volumeHand,
        double amountYuan,
        @Nullable Double changePct,
        @Nullable Double turnoverPct
    ) {
        this.date = date;
        this.open = open;
        this.close = close;
        this.high = high;
        this.low = low;
        this.volumeHand = volumeHand;
        this.amountYuan = amountYuan;
        this.changePct = changePct;
        this.turnoverPct = turnoverPct;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Candle that)) return false;
        return Objects.equals(date, that.date) && Double.compare(that.open, open) == 0 && Double.compare(that.close, close) == 0 && Double.compare(that.high, high) == 0 && Double.compare(that.low, low) == 0 && volumeHand == that.volumeHand && Double.compare(that.amountYuan, amountYuan) == 0 && Objects.equals(changePct, that.changePct) && Objects.equals(turnoverPct, that.turnoverPct);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date, open, close, high, low, volumeHand, amountYuan, changePct, turnoverPct);
    }

    @NonNull
    @Override
    public String toString() {
        return "Candle(" + "date=" + date + ", " + "open=" + open + ", " + "close=" + close + ", " + "high=" + high + ", " + "low=" + low + ", " + "volumeHand=" + volumeHand + ", " + "amountYuan=" + amountYuan + ", " + "changePct=" + changePct + ", " + "turnoverPct=" + turnoverPct + ")";
    }
}

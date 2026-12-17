package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.List;
import java.util.Objects;

public final class StockIntradaySeries {
    @NonNull public final String symbol;
    public final double prevClose;
    @NonNull public final List<StockIntradayPoint> points;
    public final int days;
    @NonNull public final String source;

    public StockIntradaySeries(
        @NonNull String symbol,
        double prevClose,
        @NonNull List<StockIntradayPoint> points,
        int days,
        @NonNull String source
    ) {
        this.symbol = symbol;
        this.prevClose = prevClose;
        this.points = points;
        this.days = days;
        this.source = source;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockIntradaySeries that)) return false;
        return Objects.equals(symbol, that.symbol) && Double.compare(that.prevClose, prevClose) == 0 && Objects.equals(points, that.points) && days == that.days && Objects.equals(source, that.source);
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, prevClose, points, days, source);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockIntradaySeries(" + "symbol=" + symbol + ", " + "prevClose=" + prevClose + ", " + "points=" + points + ", " + "days=" + days + ", " + "source=" + source + ")";
    }
}

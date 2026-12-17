package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.List;
import java.util.Objects;

public final class StockKlineSeries {
    @NonNull public final String symbol;
    @NonNull public final StockChartPeriod period;
    @NonNull public final List<StockCandleBar> bars;
    @NonNull public final String source;

    public StockKlineSeries(
        @NonNull String symbol,
        @NonNull StockChartPeriod period,
        @NonNull List<StockCandleBar> bars,
        @NonNull String source
    ) {
        this.symbol = symbol;
        this.period = period;
        this.bars = bars;
        this.source = source;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockKlineSeries that)) return false;
        return Objects.equals(symbol, that.symbol) && Objects.equals(period, that.period) && Objects.equals(bars, that.bars) && Objects.equals(source, that.source);
    }

    @Override
    public int hashCode() {
        return Objects.hash(symbol, period, bars, source);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockKlineSeries(" + "symbol=" + symbol + ", " + "period=" + period + ", " + "bars=" + bars + ", " + "source=" + source + ")";
    }
}

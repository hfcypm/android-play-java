package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import java.util.List;
import java.util.Objects;

public final class CandleSeries {
    @NonNull public final String secId;
    @NonNull public final KPeriod period;
    @NonNull public final Adjust adjust;
    @NonNull public final List<Candle> candles;

    public CandleSeries(
        @NonNull String secId,
        @NonNull KPeriod period,
        @NonNull Adjust adjust,
        @NonNull List<Candle> candles
    ) {
        this.secId = secId;
        this.period = period;
        this.adjust = adjust;
        this.candles = candles;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CandleSeries that)) return false;
        return Objects.equals(secId, that.secId) && Objects.equals(period, that.period) && Objects.equals(adjust, that.adjust) && Objects.equals(candles, that.candles);
    }

    @Override
    public int hashCode() {
        return Objects.hash(secId, period, adjust, candles);
    }

    @NonNull
    @Override
    public String toString() {
        return "CandleSeries(" + "secId=" + secId + ", " + "period=" + period + ", " + "adjust=" + adjust + ", " + "candles=" + candles + ")";
    }
}

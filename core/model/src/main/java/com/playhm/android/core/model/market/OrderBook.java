package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class OrderBook {
    @NonNull public final List<OrderBookLevel> asks;
    @NonNull public final List<OrderBookLevel> bids;
    @Nullable public final Long innerVolumeHand;
    @Nullable public final Long outerVolumeHand;

    public OrderBook(
        @NonNull List<OrderBookLevel> asks,
        @NonNull List<OrderBookLevel> bids,
        @Nullable Long innerVolumeHand,
        @Nullable Long outerVolumeHand
    ) {
        this.asks = asks;
        this.bids = bids;
        this.innerVolumeHand = innerVolumeHand;
        this.outerVolumeHand = outerVolumeHand;
    }

    public OrderBook() { this(Collections.emptyList(), Collections.emptyList(), null, null); }

    public boolean isEmpty() { return asks.isEmpty() && bids.isEmpty(); }
    @Nullable public Double getCommissionRatioPct() {
        long bidSum = 0L; for (OrderBookLevel l : bids) if (l.volumeHand != null) bidSum += l.volumeHand;
        long askSum = 0L; for (OrderBookLevel l : asks) if (l.volumeHand != null) askSum += l.volumeHand;
        long total = bidSum + askSum;
        return total <= 0L ? null : (bidSum - askSum) * 100.0 / total;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderBook that)) return false;
        return Objects.equals(asks, that.asks) && Objects.equals(bids, that.bids) && Objects.equals(innerVolumeHand, that.innerVolumeHand) && Objects.equals(outerVolumeHand, that.outerVolumeHand);
    }

    @Override
    public int hashCode() {
        return Objects.hash(asks, bids, innerVolumeHand, outerVolumeHand);
    }

    @NonNull
    @Override
    public String toString() {
        return "OrderBook(" + "asks=" + asks + ", " + "bids=" + bids + ", " + "innerVolumeHand=" + innerVolumeHand + ", " + "outerVolumeHand=" + outerVolumeHand + ")";
    }
}

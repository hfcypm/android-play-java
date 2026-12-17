package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class MinutePoint {
    @NonNull public final String time;
    @Nullable public final Double price;
    @Nullable public final Double avgPrice;
    @Nullable public final Long volumeHand;

    public MinutePoint(
        @NonNull String time,
        @Nullable Double price,
        @Nullable Double avgPrice,
        @Nullable Long volumeHand
    ) {
        this.time = time;
        this.price = price;
        this.avgPrice = avgPrice;
        this.volumeHand = volumeHand;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MinutePoint that)) return false;
        return Objects.equals(time, that.time) && Objects.equals(price, that.price) && Objects.equals(avgPrice, that.avgPrice) && Objects.equals(volumeHand, that.volumeHand);
    }

    @Override
    public int hashCode() {
        return Objects.hash(time, price, avgPrice, volumeHand);
    }

    @NonNull
    @Override
    public String toString() {
        return "MinutePoint(" + "time=" + time + ", " + "price=" + price + ", " + "avgPrice=" + avgPrice + ", " + "volumeHand=" + volumeHand + ")";
    }
}

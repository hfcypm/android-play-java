package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class OrderBookLevel {
    @NonNull public final String label;
    @Nullable public final Double price;
    @Nullable public final Long volumeHand;

    public OrderBookLevel(
        @NonNull String label,
        @Nullable Double price,
        @Nullable Long volumeHand
    ) {
        this.label = label;
        this.price = price;
        this.volumeHand = volumeHand;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OrderBookLevel that)) return false;
        return Objects.equals(label, that.label) && Objects.equals(price, that.price) && Objects.equals(volumeHand, that.volumeHand);
    }

    @Override
    public int hashCode() {
        return Objects.hash(label, price, volumeHand);
    }

    @NonNull
    @Override
    public String toString() {
        return "OrderBookLevel(" + "label=" + label + ", " + "price=" + price + ", " + "volumeHand=" + volumeHand + ")";
    }
}

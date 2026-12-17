package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class StockBookLevel {
    public final int level;
    public final double price;
    public final long volumeHands;

    public StockBookLevel(
        int level,
        double price,
        long volumeHands
    ) {
        this.level = level;
        this.price = price;
        this.volumeHands = volumeHands;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockBookLevel that)) return false;
        return level == that.level && Double.compare(that.price, price) == 0 && volumeHands == that.volumeHands;
    }

    @Override
    public int hashCode() {
        return Objects.hash(level, price, volumeHands);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockBookLevel(" + "level=" + level + ", " + "price=" + price + ", " + "volumeHands=" + volumeHands + ")";
    }
}

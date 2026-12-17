package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class StockIntradayPoint {
    @NonNull public final String time;
    public final double price;
    public final double avgPrice;
    public final long volumeHands;
    public final double amountYuan;

    public StockIntradayPoint(
        @NonNull String time,
        double price,
        double avgPrice,
        long volumeHands,
        double amountYuan
    ) {
        this.time = time;
        this.price = price;
        this.avgPrice = avgPrice;
        this.volumeHands = volumeHands;
        this.amountYuan = amountYuan;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockIntradayPoint that)) return false;
        return Objects.equals(time, that.time) && Double.compare(that.price, price) == 0 && Double.compare(that.avgPrice, avgPrice) == 0 && volumeHands == that.volumeHands && Double.compare(that.amountYuan, amountYuan) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(time, price, avgPrice, volumeHands, amountYuan);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockIntradayPoint(" + "time=" + time + ", " + "price=" + price + ", " + "avgPrice=" + avgPrice + ", " + "volumeHands=" + volumeHands + ", " + "amountYuan=" + amountYuan + ")";
    }
}

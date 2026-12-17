package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class Tick {
    @NonNull public final String time;
    @Nullable public final Double price;
    @Nullable public final Long volumeHand;
    @NonNull public final TickSide side;
    @Nullable public final Double amountYuan;

    public Tick(
        @NonNull String time,
        @Nullable Double price,
        @Nullable Long volumeHand,
        @NonNull TickSide side,
        @Nullable Double amountYuan
    ) {
        this.time = time;
        this.price = price;
        this.volumeHand = volumeHand;
        this.side = side;
        this.amountYuan = amountYuan;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tick that)) return false;
        return Objects.equals(time, that.time) && Objects.equals(price, that.price) && Objects.equals(volumeHand, that.volumeHand) && Objects.equals(side, that.side) && Objects.equals(amountYuan, that.amountYuan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(time, price, volumeHand, side, amountYuan);
    }

    @NonNull
    @Override
    public String toString() {
        return "Tick(" + "time=" + time + ", " + "price=" + price + ", " + "volumeHand=" + volumeHand + ", " + "side=" + side + ", " + "amountYuan=" + amountYuan + ")";
    }
}

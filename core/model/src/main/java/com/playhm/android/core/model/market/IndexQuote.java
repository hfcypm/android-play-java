package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class IndexQuote {
    @NonNull public final String secId;
    @NonNull public final String name;
    @Nullable public final Double price;
    @Nullable public final Double changePct;
    @Nullable public final Double changeAmount;
    @Nullable public final Double amountYuan;

    public IndexQuote(
        @NonNull String secId,
        @NonNull String name,
        @Nullable Double price,
        @Nullable Double changePct,
        @Nullable Double changeAmount,
        @Nullable Double amountYuan
    ) {
        this.secId = secId;
        this.name = name;
        this.price = price;
        this.changePct = changePct;
        this.changeAmount = changeAmount;
        this.amountYuan = amountYuan;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof IndexQuote that)) return false;
        return Objects.equals(secId, that.secId) && Objects.equals(name, that.name) && Objects.equals(price, that.price) && Objects.equals(changePct, that.changePct) && Objects.equals(changeAmount, that.changeAmount) && Objects.equals(amountYuan, that.amountYuan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(secId, name, price, changePct, changeAmount, amountYuan);
    }

    @NonNull
    @Override
    public String toString() {
        return "IndexQuote(" + "secId=" + secId + ", " + "name=" + name + ", " + "price=" + price + ", " + "changePct=" + changePct + ", " + "changeAmount=" + changeAmount + ", " + "amountYuan=" + amountYuan + ")";
    }
}

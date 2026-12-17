package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class BlockTradeEntry {
    @NonNull public final String code;
    @NonNull public final String name;
    @NonNull public final String date;
    @Nullable public final Double dealPrice;
    @Nullable public final Double premiumPct;
    @Nullable public final Long volumeHand;
    @Nullable public final Double amountYuan;

    public BlockTradeEntry(
        @NonNull String code,
        @NonNull String name,
        @NonNull String date,
        @Nullable Double dealPrice,
        @Nullable Double premiumPct,
        @Nullable Long volumeHand,
        @Nullable Double amountYuan
    ) {
        this.code = code;
        this.name = name;
        this.date = date;
        this.dealPrice = dealPrice;
        this.premiumPct = premiumPct;
        this.volumeHand = volumeHand;
        this.amountYuan = amountYuan;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BlockTradeEntry that)) return false;
        return Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(date, that.date) && Objects.equals(dealPrice, that.dealPrice) && Objects.equals(premiumPct, that.premiumPct) && Objects.equals(volumeHand, that.volumeHand) && Objects.equals(amountYuan, that.amountYuan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, name, date, dealPrice, premiumPct, volumeHand, amountYuan);
    }

    @NonNull
    @Override
    public String toString() {
        return "BlockTradeEntry(" + "code=" + code + ", " + "name=" + name + ", " + "date=" + date + ", " + "dealPrice=" + dealPrice + ", " + "premiumPct=" + premiumPct + ", " + "volumeHand=" + volumeHand + ", " + "amountYuan=" + amountYuan + ")";
    }
}

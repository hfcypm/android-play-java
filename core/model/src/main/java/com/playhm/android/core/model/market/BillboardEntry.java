package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class BillboardEntry {
    @NonNull public final String code;
    @NonNull public final String name;
    @NonNull public final String date;
    @Nullable public final Double closePrice;
    @Nullable public final Double changePct;
    @Nullable public final Double netBuyYuan;
    @Nullable public final Double buyAmountYuan;
    @Nullable public final Double sellAmountYuan;
    @Nullable public final Double dealAmountYuan;
    @Nullable public final String reason;

    public BillboardEntry(
        @NonNull String code,
        @NonNull String name,
        @NonNull String date,
        @Nullable Double closePrice,
        @Nullable Double changePct,
        @Nullable Double netBuyYuan,
        @Nullable Double buyAmountYuan,
        @Nullable Double sellAmountYuan,
        @Nullable Double dealAmountYuan,
        @Nullable String reason
    ) {
        this.code = code;
        this.name = name;
        this.date = date;
        this.closePrice = closePrice;
        this.changePct = changePct;
        this.netBuyYuan = netBuyYuan;
        this.buyAmountYuan = buyAmountYuan;
        this.sellAmountYuan = sellAmountYuan;
        this.dealAmountYuan = dealAmountYuan;
        this.reason = reason;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BillboardEntry that)) return false;
        return Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(date, that.date) && Objects.equals(closePrice, that.closePrice) && Objects.equals(changePct, that.changePct) && Objects.equals(netBuyYuan, that.netBuyYuan) && Objects.equals(buyAmountYuan, that.buyAmountYuan) && Objects.equals(sellAmountYuan, that.sellAmountYuan) && Objects.equals(dealAmountYuan, that.dealAmountYuan) && Objects.equals(reason, that.reason);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, name, date, closePrice, changePct, netBuyYuan, buyAmountYuan, sellAmountYuan, dealAmountYuan, reason);
    }

    @NonNull
    @Override
    public String toString() {
        return "BillboardEntry(" + "code=" + code + ", " + "name=" + name + ", " + "date=" + date + ", " + "closePrice=" + closePrice + ", " + "changePct=" + changePct + ", " + "netBuyYuan=" + netBuyYuan + ", " + "buyAmountYuan=" + buyAmountYuan + ", " + "sellAmountYuan=" + sellAmountYuan + ", " + "dealAmountYuan=" + dealAmountYuan + ", " + "reason=" + reason + ")";
    }
}

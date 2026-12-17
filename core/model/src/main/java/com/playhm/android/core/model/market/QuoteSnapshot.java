package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class QuoteSnapshot {
    @NonNull public final String secId;
    @NonNull public final String code;
    @NonNull public final String name;
    @Nullable public final Double price;
    @Nullable public final Double prevClose;
    @Nullable public final Double open;
    @Nullable public final Double high;
    @Nullable public final Double low;
    @Nullable public final Double changeAmount;
    @Nullable public final Double changePct;
    @Nullable public final Long volumeHand;
    @Nullable public final Double amountYuan;
    @Nullable public final Double turnoverPct;
    @Nullable public final Double amplitudePct;
    @Nullable public final Double volumeRatio;
    @Nullable public final Double peTtm;
    @Nullable public final Double pb;
    @Nullable public final Double totalMarketCapYuan;
    @Nullable public final Double floatMarketCapYuan;
    @Nullable public final Double limitUp;
    @Nullable public final Double limitDown;
    public final long updatedAtMillis;

    public QuoteSnapshot(
        @NonNull String secId,
        @NonNull String code,
        @NonNull String name,
        @Nullable Double price,
        @Nullable Double prevClose,
        @Nullable Double open,
        @Nullable Double high,
        @Nullable Double low,
        @Nullable Double changeAmount,
        @Nullable Double changePct,
        @Nullable Long volumeHand,
        @Nullable Double amountYuan,
        @Nullable Double turnoverPct,
        @Nullable Double amplitudePct,
        @Nullable Double volumeRatio,
        @Nullable Double peTtm,
        @Nullable Double pb,
        @Nullable Double totalMarketCapYuan,
        @Nullable Double floatMarketCapYuan,
        @Nullable Double limitUp,
        @Nullable Double limitDown,
        long updatedAtMillis
    ) {
        this.secId = secId;
        this.code = code;
        this.name = name;
        this.price = price;
        this.prevClose = prevClose;
        this.open = open;
        this.high = high;
        this.low = low;
        this.changeAmount = changeAmount;
        this.changePct = changePct;
        this.volumeHand = volumeHand;
        this.amountYuan = amountYuan;
        this.turnoverPct = turnoverPct;
        this.amplitudePct = amplitudePct;
        this.volumeRatio = volumeRatio;
        this.peTtm = peTtm;
        this.pb = pb;
        this.totalMarketCapYuan = totalMarketCapYuan;
        this.floatMarketCapYuan = floatMarketCapYuan;
        this.limitUp = limitUp;
        this.limitDown = limitDown;
        this.updatedAtMillis = updatedAtMillis;
    }

    public boolean isSuspended() { return price == null; }
    public boolean hasRealQuote() { return price != null && price > 0.0; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QuoteSnapshot that)) return false;
        return Objects.equals(secId, that.secId) && Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(price, that.price) && Objects.equals(prevClose, that.prevClose) && Objects.equals(open, that.open) && Objects.equals(high, that.high) && Objects.equals(low, that.low) && Objects.equals(changeAmount, that.changeAmount) && Objects.equals(changePct, that.changePct) && Objects.equals(volumeHand, that.volumeHand) && Objects.equals(amountYuan, that.amountYuan) && Objects.equals(turnoverPct, that.turnoverPct) && Objects.equals(amplitudePct, that.amplitudePct) && Objects.equals(volumeRatio, that.volumeRatio) && Objects.equals(peTtm, that.peTtm) && Objects.equals(pb, that.pb) && Objects.equals(totalMarketCapYuan, that.totalMarketCapYuan) && Objects.equals(floatMarketCapYuan, that.floatMarketCapYuan) && Objects.equals(limitUp, that.limitUp) && Objects.equals(limitDown, that.limitDown) && updatedAtMillis == that.updatedAtMillis;
    }

    @Override
    public int hashCode() {
        return Objects.hash(secId, code, name, price, prevClose, open, high, low, changeAmount, changePct, volumeHand, amountYuan, turnoverPct, amplitudePct, volumeRatio, peTtm, pb, totalMarketCapYuan, floatMarketCapYuan, limitUp, limitDown, updatedAtMillis);
    }

    @NonNull
    @Override
    public String toString() {
        return "QuoteSnapshot(" + "secId=" + secId + ", " + "code=" + code + ", " + "name=" + name + ", " + "price=" + price + ", " + "prevClose=" + prevClose + ", " + "open=" + open + ", " + "high=" + high + ", " + "low=" + low + ", " + "changeAmount=" + changeAmount + ", " + "changePct=" + changePct + ", " + "volumeHand=" + volumeHand + ", " + "amountYuan=" + amountYuan + ", " + "turnoverPct=" + turnoverPct + ", " + "amplitudePct=" + amplitudePct + ", " + "volumeRatio=" + volumeRatio + ", " + "peTtm=" + peTtm + ", " + "pb=" + pb + ", " + "totalMarketCapYuan=" + totalMarketCapYuan + ", " + "floatMarketCapYuan=" + floatMarketCapYuan + ", " + "limitUp=" + limitUp + ", " + "limitDown=" + limitDown + ", " + "updatedAtMillis=" + updatedAtMillis + ")";
    }
}

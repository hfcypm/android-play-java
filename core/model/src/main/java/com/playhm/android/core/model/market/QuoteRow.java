package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class QuoteRow {
    @NonNull public final String secId;
    @NonNull public final String code;
    @NonNull public final String name;
    @Nullable public final Double price;
    @Nullable public final Double changePct;
    @Nullable public final Double changeAmount;
    @Nullable public final Double amountYuan;
    @Nullable public final Double turnoverPct;
    @Nullable public final Double volumeRatio;
    @Nullable public final Double amplitudePct;
    @Nullable public final Double fundFlowYuan;
    @Nullable public final Double limitUp;
    @Nullable public final Double limitDown;
    @NonNull public final List<String> tags;

    public QuoteRow(
        @NonNull String secId,
        @NonNull String code,
        @NonNull String name,
        @Nullable Double price,
        @Nullable Double changePct,
        @Nullable Double changeAmount,
        @Nullable Double amountYuan,
        @Nullable Double turnoverPct,
        @Nullable Double volumeRatio,
        @Nullable Double amplitudePct,
        @Nullable Double fundFlowYuan,
        @Nullable Double limitUp,
        @Nullable Double limitDown,
        @NonNull List<String> tags
    ) {
        this.secId = secId;
        this.code = code;
        this.name = name;
        this.price = price;
        this.changePct = changePct;
        this.changeAmount = changeAmount;
        this.amountYuan = amountYuan;
        this.turnoverPct = turnoverPct;
        this.volumeRatio = volumeRatio;
        this.amplitudePct = amplitudePct;
        this.fundFlowYuan = fundFlowYuan;
        this.limitUp = limitUp;
        this.limitDown = limitDown;
        this.tags = tags;
    }

    public boolean isSuspended() { return price == null; }
    @NonNull public List<String> safeTags() { return tags == null ? Collections.emptyList() : tags; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QuoteRow that)) return false;
        return Objects.equals(secId, that.secId) && Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(price, that.price) && Objects.equals(changePct, that.changePct) && Objects.equals(changeAmount, that.changeAmount) && Objects.equals(amountYuan, that.amountYuan) && Objects.equals(turnoverPct, that.turnoverPct) && Objects.equals(volumeRatio, that.volumeRatio) && Objects.equals(amplitudePct, that.amplitudePct) && Objects.equals(fundFlowYuan, that.fundFlowYuan) && Objects.equals(limitUp, that.limitUp) && Objects.equals(limitDown, that.limitDown) && Objects.equals(tags, that.tags);
    }

    @Override
    public int hashCode() {
        return Objects.hash(secId, code, name, price, changePct, changeAmount, amountYuan, turnoverPct, volumeRatio, amplitudePct, fundFlowYuan, limitUp, limitDown, tags);
    }

    @NonNull
    @Override
    public String toString() {
        return "QuoteRow(" + "secId=" + secId + ", " + "code=" + code + ", " + "name=" + name + ", " + "price=" + price + ", " + "changePct=" + changePct + ", " + "changeAmount=" + changeAmount + ", " + "amountYuan=" + amountYuan + ", " + "turnoverPct=" + turnoverPct + ", " + "volumeRatio=" + volumeRatio + ", " + "amplitudePct=" + amplitudePct + ", " + "fundFlowYuan=" + fundFlowYuan + ", " + "limitUp=" + limitUp + ", " + "limitDown=" + limitDown + ", " + "tags=" + tags + ")";
    }
}

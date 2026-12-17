package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class LimitUpItem {
    @NonNull public final String code;
    @NonNull public final String name;
    @Nullable public final Double price;
    @Nullable public final Double changePct;
    public final int streak;
    @Nullable public final String industry;
    @Nullable public final String firstLimitTime;
    public final int breakCount;

    public LimitUpItem(
        @NonNull String code,
        @NonNull String name,
        @Nullable Double price,
        @Nullable Double changePct,
        int streak,
        @Nullable String industry,
        @Nullable String firstLimitTime,
        int breakCount
    ) {
        this.code = code;
        this.name = name;
        this.price = price;
        this.changePct = changePct;
        this.streak = streak;
        this.industry = industry;
        this.firstLimitTime = firstLimitTime;
        this.breakCount = breakCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LimitUpItem that)) return false;
        return Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(price, that.price) && Objects.equals(changePct, that.changePct) && streak == that.streak && Objects.equals(industry, that.industry) && Objects.equals(firstLimitTime, that.firstLimitTime) && breakCount == that.breakCount;
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, name, price, changePct, streak, industry, firstLimitTime, breakCount);
    }

    @NonNull
    @Override
    public String toString() {
        return "LimitUpItem(" + "code=" + code + ", " + "name=" + name + ", " + "price=" + price + ", " + "changePct=" + changePct + ", " + "streak=" + streak + ", " + "industry=" + industry + ", " + "firstLimitTime=" + firstLimitTime + ", " + "breakCount=" + breakCount + ")";
    }
}

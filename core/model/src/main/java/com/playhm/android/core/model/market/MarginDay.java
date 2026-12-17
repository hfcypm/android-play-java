package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class MarginDay {
    @NonNull public final String date;
    @Nullable public final Double financingBalanceYuan;
    @Nullable public final Double financingBuyYuan;
    @Nullable public final Double financingRepayYuan;
    @Nullable public final Double securitiesBalanceYuan;
    @Nullable public final Double totalBalanceYuan;

    public MarginDay(
        @NonNull String date,
        @Nullable Double financingBalanceYuan,
        @Nullable Double financingBuyYuan,
        @Nullable Double financingRepayYuan,
        @Nullable Double securitiesBalanceYuan,
        @Nullable Double totalBalanceYuan
    ) {
        this.date = date;
        this.financingBalanceYuan = financingBalanceYuan;
        this.financingBuyYuan = financingBuyYuan;
        this.financingRepayYuan = financingRepayYuan;
        this.securitiesBalanceYuan = securitiesBalanceYuan;
        this.totalBalanceYuan = totalBalanceYuan;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MarginDay that)) return false;
        return Objects.equals(date, that.date) && Objects.equals(financingBalanceYuan, that.financingBalanceYuan) && Objects.equals(financingBuyYuan, that.financingBuyYuan) && Objects.equals(financingRepayYuan, that.financingRepayYuan) && Objects.equals(securitiesBalanceYuan, that.securitiesBalanceYuan) && Objects.equals(totalBalanceYuan, that.totalBalanceYuan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(date, financingBalanceYuan, financingBuyYuan, financingRepayYuan, securitiesBalanceYuan, totalBalanceYuan);
    }

    @NonNull
    @Override
    public String toString() {
        return "MarginDay(" + "date=" + date + ", " + "financingBalanceYuan=" + financingBalanceYuan + ", " + "financingBuyYuan=" + financingBuyYuan + ", " + "financingRepayYuan=" + financingRepayYuan + ", " + "securitiesBalanceYuan=" + securitiesBalanceYuan + ", " + "totalBalanceYuan=" + totalBalanceYuan + ")";
    }
}

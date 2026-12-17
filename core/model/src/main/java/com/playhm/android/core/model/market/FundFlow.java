package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class FundFlow {
    @Nullable public final Double mainYuan;
    @Nullable public final Double superLargeYuan;
    @Nullable public final Double largeYuan;
    @Nullable public final Double mediumYuan;
    @Nullable public final Double smallYuan;
    @Nullable public final Double mainPct;
    @Nullable public final Double superLargePct;
    @Nullable public final Double largePct;
    @Nullable public final Double mediumPct;
    @Nullable public final Double smallPct;
    @Nullable public final Double main5dYuan;
    @Nullable public final Double main10dYuan;

    public FundFlow(
        @Nullable Double mainYuan,
        @Nullable Double superLargeYuan,
        @Nullable Double largeYuan,
        @Nullable Double mediumYuan,
        @Nullable Double smallYuan,
        @Nullable Double mainPct,
        @Nullable Double superLargePct,
        @Nullable Double largePct,
        @Nullable Double mediumPct,
        @Nullable Double smallPct,
        @Nullable Double main5dYuan,
        @Nullable Double main10dYuan
    ) {
        this.mainYuan = mainYuan;
        this.superLargeYuan = superLargeYuan;
        this.largeYuan = largeYuan;
        this.mediumYuan = mediumYuan;
        this.smallYuan = smallYuan;
        this.mainPct = mainPct;
        this.superLargePct = superLargePct;
        this.largePct = largePct;
        this.mediumPct = mediumPct;
        this.smallPct = smallPct;
        this.main5dYuan = main5dYuan;
        this.main10dYuan = main10dYuan;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FundFlow that)) return false;
        return Objects.equals(mainYuan, that.mainYuan) && Objects.equals(superLargeYuan, that.superLargeYuan) && Objects.equals(largeYuan, that.largeYuan) && Objects.equals(mediumYuan, that.mediumYuan) && Objects.equals(smallYuan, that.smallYuan) && Objects.equals(mainPct, that.mainPct) && Objects.equals(superLargePct, that.superLargePct) && Objects.equals(largePct, that.largePct) && Objects.equals(mediumPct, that.mediumPct) && Objects.equals(smallPct, that.smallPct) && Objects.equals(main5dYuan, that.main5dYuan) && Objects.equals(main10dYuan, that.main10dYuan);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mainYuan, superLargeYuan, largeYuan, mediumYuan, smallYuan, mainPct, superLargePct, largePct, mediumPct, smallPct, main5dYuan, main10dYuan);
    }

    @NonNull
    @Override
    public String toString() {
        return "FundFlow(" + "mainYuan=" + mainYuan + ", " + "superLargeYuan=" + superLargeYuan + ", " + "largeYuan=" + largeYuan + ", " + "mediumYuan=" + mediumYuan + ", " + "smallYuan=" + smallYuan + ", " + "mainPct=" + mainPct + ", " + "superLargePct=" + superLargePct + ", " + "largePct=" + largePct + ", " + "mediumPct=" + mediumPct + ", " + "smallPct=" + smallPct + ", " + "main5dYuan=" + main5dYuan + ", " + "main10dYuan=" + main10dYuan + ")";
    }
}

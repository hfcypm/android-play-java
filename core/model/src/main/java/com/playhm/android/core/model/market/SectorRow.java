package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.Objects;

public final class SectorRow {
    @NonNull public final String secId;
    @NonNull public final String code;
    @NonNull public final String name;
    @Nullable public final Double changePct;
    @Nullable public final Double amountYuan;
    @Nullable public final Integer upCount;
    @Nullable public final Integer downCount;
    @Nullable public final String leaderName;
    @Nullable public final Double leaderChangePct;
    @Nullable public final Double fundFlowYuan;
    @Nullable public final Double turnoverPct;
    @Nullable public final String laggardName;
    @Nullable public final Double laggardChangePct;

    public SectorRow(
        @NonNull String secId,
        @NonNull String code,
        @NonNull String name,
        @Nullable Double changePct,
        @Nullable Double amountYuan,
        @Nullable Integer upCount,
        @Nullable Integer downCount,
        @Nullable String leaderName,
        @Nullable Double leaderChangePct,
        @Nullable Double fundFlowYuan,
        @Nullable Double turnoverPct,
        @Nullable String laggardName,
        @Nullable Double laggardChangePct
    ) {
        this.secId = secId;
        this.code = code;
        this.name = name;
        this.changePct = changePct;
        this.amountYuan = amountYuan;
        this.upCount = upCount;
        this.downCount = downCount;
        this.leaderName = leaderName;
        this.leaderChangePct = leaderChangePct;
        this.fundFlowYuan = fundFlowYuan;
        this.turnoverPct = turnoverPct;
        this.laggardName = laggardName;
        this.laggardChangePct = laggardChangePct;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SectorRow that)) return false;
        return Objects.equals(secId, that.secId) && Objects.equals(code, that.code) && Objects.equals(name, that.name) && Objects.equals(changePct, that.changePct) && Objects.equals(amountYuan, that.amountYuan) && Objects.equals(upCount, that.upCount) && Objects.equals(downCount, that.downCount) && Objects.equals(leaderName, that.leaderName) && Objects.equals(leaderChangePct, that.leaderChangePct) && Objects.equals(fundFlowYuan, that.fundFlowYuan) && Objects.equals(turnoverPct, that.turnoverPct) && Objects.equals(laggardName, that.laggardName) && Objects.equals(laggardChangePct, that.laggardChangePct);
    }

    @Override
    public int hashCode() {
        return Objects.hash(secId, code, name, changePct, amountYuan, upCount, downCount, leaderName, leaderChangePct, fundFlowYuan, turnoverPct, laggardName, laggardChangePct);
    }

    @NonNull
    @Override
    public String toString() {
        return "SectorRow(" + "secId=" + secId + ", " + "code=" + code + ", " + "name=" + name + ", " + "changePct=" + changePct + ", " + "amountYuan=" + amountYuan + ", " + "upCount=" + upCount + ", " + "downCount=" + downCount + ", " + "leaderName=" + leaderName + ", " + "leaderChangePct=" + leaderChangePct + ", " + "fundFlowYuan=" + fundFlowYuan + ", " + "turnoverPct=" + turnoverPct + ", " + "laggardName=" + laggardName + ", " + "laggardChangePct=" + laggardChangePct + ")";
    }
}

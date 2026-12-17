package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;
import java.util.Objects;

public final class MarketBreadth {
    @NonNull public final List<BreadthBucket> buckets;
    public final int upCount;
    public final int downCount;
    public final int flatCount;
    public final int limitUpCount;
    public final int limitDownCount;
    public final int brokenLimitCount;
    public final int maxStreakBoards;
    @Nullable public final String maxStreakName;
    public final boolean local;
    @NonNull public final StreakLadder limitLadder;

    public MarketBreadth(
        @NonNull List<BreadthBucket> buckets,
        int upCount,
        int downCount,
        int flatCount,
        int limitUpCount,
        int limitDownCount,
        int brokenLimitCount,
        int maxStreakBoards,
        @Nullable String maxStreakName,
        boolean local,
        @NonNull StreakLadder limitLadder
    ) {
        this.buckets = buckets;
        this.upCount = upCount;
        this.downCount = downCount;
        this.flatCount = flatCount;
        this.limitUpCount = limitUpCount;
        this.limitDownCount = limitDownCount;
        this.brokenLimitCount = brokenLimitCount;
        this.maxStreakBoards = maxStreakBoards;
        this.maxStreakName = maxStreakName;
        this.local = local;
        this.limitLadder = limitLadder;
    }

    public int getTotalCount() { return upCount + downCount + flatCount; }
    public double getUpRatioPct() { int t = getTotalCount(); return t <= 0 ? 0.0 : upCount * 100.0 / t; }
    @NonNull public StreakLadder safeLimitLadder() { return limitLadder == null ? new StreakLadder() : limitLadder; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof MarketBreadth that)) return false;
        return Objects.equals(buckets, that.buckets) && upCount == that.upCount && downCount == that.downCount && flatCount == that.flatCount && limitUpCount == that.limitUpCount && limitDownCount == that.limitDownCount && brokenLimitCount == that.brokenLimitCount && maxStreakBoards == that.maxStreakBoards && Objects.equals(maxStreakName, that.maxStreakName) && local == that.local && Objects.equals(limitLadder, that.limitLadder);
    }

    @Override
    public int hashCode() {
        return Objects.hash(buckets, upCount, downCount, flatCount, limitUpCount, limitDownCount, brokenLimitCount, maxStreakBoards, maxStreakName, local, limitLadder);
    }

    @NonNull
    @Override
    public String toString() {
        return "MarketBreadth(" + "buckets=" + buckets + ", " + "upCount=" + upCount + ", " + "downCount=" + downCount + ", " + "flatCount=" + flatCount + ", " + "limitUpCount=" + limitUpCount + ", " + "limitDownCount=" + limitDownCount + ", " + "brokenLimitCount=" + brokenLimitCount + ", " + "maxStreakBoards=" + maxStreakBoards + ", " + "maxStreakName=" + maxStreakName + ", " + "local=" + local + ", " + "limitLadder=" + limitLadder + ")";
    }
}

package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class StreakLadder {
    public final int maxBoards;
    @Nullable public final String maxBoardsName;
    public final int streakingCount;
    @NonNull public final List<StreakTier> tiers;

    public StreakLadder(
        int maxBoards,
        @Nullable String maxBoardsName,
        int streakingCount,
        @NonNull List<StreakTier> tiers
    ) {
        this.maxBoards = maxBoards;
        this.maxBoardsName = maxBoardsName;
        this.streakingCount = streakingCount;
        this.tiers = tiers;
    }

    public StreakLadder() { this(0, null, 0, Collections.emptyList()); }

    public boolean isEmpty() { return maxBoards <= 0; }
    @NonNull public static StreakLadder of(@NonNull List<LimitUpItem> limitUp) {
        List<LimitUpItem> streaking = new ArrayList<>();
        Map<Integer, Integer> byBoards = new HashMap<>();
        LimitUpItem top = null;
        for (LimitUpItem item : limitUp) {
            if (item.streak >= 2) {
                streaking.add(item);
                byBoards.put(item.streak, byBoards.getOrDefault(item.streak, 0) + 1);
                if (top == null || item.streak > top.streak) top = item;
            }
        }
        if (streaking.isEmpty()) return new StreakLadder();
        List<StreakTier> tiers = new ArrayList<>(byBoards.size());
        for (Map.Entry<Integer, Integer> e : byBoards.entrySet()) {
            tiers.add(new StreakTier(e.getKey(), e.getValue()));
        }
        tiers.sort(Comparator.comparingInt((StreakTier t) -> t.boards).reversed());
        return new StreakLadder(top.streak, top.name, streaking.size(), tiers);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StreakLadder that)) return false;
        return maxBoards == that.maxBoards && Objects.equals(maxBoardsName, that.maxBoardsName) && streakingCount == that.streakingCount && Objects.equals(tiers, that.tiers);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maxBoards, maxBoardsName, streakingCount, tiers);
    }

    @NonNull
    @Override
    public String toString() {
        return "StreakLadder(" + "maxBoards=" + maxBoards + ", " + "maxBoardsName=" + maxBoardsName + ", " + "streakingCount=" + streakingCount + ", " + "tiers=" + tiers + ")";
    }
}

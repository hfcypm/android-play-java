package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class StreakTier {
    public final int boards;
    public final int count;

    public StreakTier(
        int boards,
        int count
    ) {
        this.boards = boards;
        this.count = count;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StreakTier that)) return false;
        return boards == that.boards && count == that.count;
    }

    @Override
    public int hashCode() {
        return Objects.hash(boards, count);
    }

    @NonNull
    @Override
    public String toString() {
        return "StreakTier(" + "boards=" + boards + ", " + "count=" + count + ")";
    }
}

package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import java.util.Objects;

public final class BreadthBucket {
    public final int pct;
    public final int count;

    public BreadthBucket(
        int pct,
        int count
    ) {
        this.pct = pct;
        this.count = count;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BreadthBucket that)) return false;
        return pct == that.pct && count == that.count;
    }

    @Override
    public int hashCode() {
        return Objects.hash(pct, count);
    }

    @NonNull
    @Override
    public String toString() {
        return "BreadthBucket(" + "pct=" + pct + ", " + "count=" + count + ")";
    }
}

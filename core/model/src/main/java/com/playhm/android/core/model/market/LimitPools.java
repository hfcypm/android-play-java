package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class LimitPools {
    @NonNull public final List<LimitUpItem> limitUp;
    @NonNull public final List<LimitUpItem> limitDown;
    @NonNull public final List<LimitUpItem> broken;

    public LimitPools(
        @NonNull List<LimitUpItem> limitUp,
        @NonNull List<LimitUpItem> limitDown,
        @NonNull List<LimitUpItem> broken
    ) {
        this.limitUp = limitUp;
        this.limitDown = limitDown;
        this.broken = broken;
    }

    public LimitPools() { this(Collections.emptyList(), Collections.emptyList(), Collections.emptyList()); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LimitPools that)) return false;
        return Objects.equals(limitUp, that.limitUp) && Objects.equals(limitDown, that.limitDown) && Objects.equals(broken, that.broken);
    }

    @Override
    public int hashCode() {
        return Objects.hash(limitUp, limitDown, broken);
    }

    @NonNull
    @Override
    public String toString() {
        return "LimitPools(" + "limitUp=" + limitUp + ", " + "limitDown=" + limitDown + ", " + "broken=" + broken + ")";
    }
}

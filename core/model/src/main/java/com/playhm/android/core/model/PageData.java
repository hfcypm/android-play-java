package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import java.util.List;
import java.util.Objects;

public final class PageData<T> {
    @NonNull public final List<T> items;
    public final boolean over;
    @Nullable public final Integer total;

    public PageData(
        @NonNull List<T> items,
        boolean over,
        @Nullable Integer total
    ) {
        this.items = items;
        this.over = over;
        this.total = total;
    }

    public PageData(@NonNull List<T> items, boolean over) { this(items, over, null); }

    public boolean hasNextPage() { return !over && items != null && !items.isEmpty(); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PageData<?> that)) return false;
        return Objects.equals(items, that.items) && over == that.over && Objects.equals(total, that.total);
    }

    @Override
    public int hashCode() {
        return Objects.hash(items, over, total);
    }

    @NonNull
    @Override
    public String toString() {
        return "PageData(" + "items=" + items + ", " + "over=" + over + ", " + "total=" + total + ")";
    }
}

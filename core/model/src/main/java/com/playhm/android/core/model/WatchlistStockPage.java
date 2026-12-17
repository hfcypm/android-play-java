package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.List;
import java.util.Objects;

public final class WatchlistStockPage {
    @NonNull public final List<WatchlistStockItem> items;
    public final int page;
    public final int pageSize;
    public final int totalCount;
    public final boolean hasMore;

    public WatchlistStockPage(
        @NonNull List<WatchlistStockItem> items,
        int page,
        int pageSize,
        int totalCount,
        boolean hasMore
    ) {
        this.items = items;
        this.page = page;
        this.pageSize = pageSize;
        this.totalCount = totalCount;
        this.hasMore = hasMore;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WatchlistStockPage that)) return false;
        return Objects.equals(items, that.items) && page == that.page && pageSize == that.pageSize && totalCount == that.totalCount && hasMore == that.hasMore;
    }

    @Override
    public int hashCode() {
        return Objects.hash(items, page, pageSize, totalCount, hasMore);
    }

    @NonNull
    @Override
    public String toString() {
        return "WatchlistStockPage(" + "items=" + items + ", " + "page=" + page + ", " + "pageSize=" + pageSize + ", " + "totalCount=" + totalCount + ", " + "hasMore=" + hasMore + ")";
    }
}

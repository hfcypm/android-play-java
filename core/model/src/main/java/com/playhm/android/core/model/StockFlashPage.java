package com.playhm.android.core.model;

import androidx.annotation.NonNull;
import java.util.List;
import java.util.Objects;

public final class StockFlashPage {
    @NonNull public final List<StockFlashItem> items;
    public final int nextPage;
    @NonNull public final String nextCursor;
    public final boolean hasMore;
    @NonNull public final String activeSource;

    public StockFlashPage(
        @NonNull List<StockFlashItem> items,
        int nextPage,
        @NonNull String nextCursor,
        boolean hasMore,
        @NonNull String activeSource
    ) {
        this.items = items;
        this.nextPage = nextPage;
        this.nextCursor = nextCursor;
        this.hasMore = hasMore;
        this.activeSource = activeSource;
    }

    public static final int PAGE_SIZE = 30;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StockFlashPage that)) return false;
        return Objects.equals(items, that.items) && nextPage == that.nextPage && Objects.equals(nextCursor, that.nextCursor) && hasMore == that.hasMore && Objects.equals(activeSource, that.activeSource);
    }

    @Override
    public int hashCode() {
        return Objects.hash(items, nextPage, nextCursor, hasMore, activeSource);
    }

    @NonNull
    @Override
    public String toString() {
        return "StockFlashPage(" + "items=" + items + ", " + "nextPage=" + nextPage + ", " + "nextCursor=" + nextCursor + ", " + "hasMore=" + hasMore + ", " + "activeSource=" + activeSource + ")";
    }
}

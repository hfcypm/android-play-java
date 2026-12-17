package com.playhm.android.core.model.market;

import androidx.annotation.NonNull;
import java.util.List;
import java.util.Objects;

public final class QuotePage {
    @NonNull public final List<QuoteRow> rows;
    public final int total;
    public final int page;
    public final int pageSize;
    public final boolean hasMore;

    public QuotePage(
        @NonNull List<QuoteRow> rows,
        int total,
        int page,
        int pageSize,
        boolean hasMore
    ) {
        this.rows = rows;
        this.total = total;
        this.page = page;
        this.pageSize = pageSize;
        this.hasMore = hasMore;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QuotePage that)) return false;
        return Objects.equals(rows, that.rows) && total == that.total && page == that.page && pageSize == that.pageSize && hasMore == that.hasMore;
    }

    @Override
    public int hashCode() {
        return Objects.hash(rows, total, page, pageSize, hasMore);
    }

    @NonNull
    @Override
    public String toString() {
        return "QuotePage(" + "rows=" + rows + ", " + "total=" + total + ", " + "page=" + page + ", " + "pageSize=" + pageSize + ", " + "hasMore=" + hasMore + ")";
    }
}

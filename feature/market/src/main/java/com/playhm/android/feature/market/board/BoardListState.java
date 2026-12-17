package com.playhm.android.feature.market.board;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.market.*;
import java.util.List;

public final class BoardListState {
    @NonNull public final List<QuoteRow> rows;
    public final int page, total;
    public final boolean hasMore, isLoading, isLoadingMore, isRefreshing, desc;
    @Nullable public final Throwable error;
    @NonNull public final MarketSort sort;
    public final long loadedAtMillis;
    public BoardListState(@NonNull List<QuoteRow> rows, int page, int total, boolean hm, boolean il, boolean ilm, boolean ir,
                          @Nullable Throwable err, @NonNull MarketSort sort, boolean desc, long upd) {
        this.rows=rows; this.page=page; this.total=total; hasMore=hm; isLoading=il; isLoadingMore=ilm; isRefreshing=ir; error=err; this.sort=sort; this.desc=desc; loadedAtMillis=upd;
    }
    public static BoardListState initial() { return new BoardListState(List.of(), 0, 0, false, false, false, false, null, MarketSort.CHANGE, true, 0L); }
    public boolean isEmpty() { return rows.isEmpty() && !isLoading && error == null; }
}

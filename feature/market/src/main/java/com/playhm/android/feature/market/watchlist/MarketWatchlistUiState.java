package com.playhm.android.feature.market.watchlist;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.WatchlistStockItem;
import java.util.List;

public final class MarketWatchlistUiState {
    @NonNull public final List<WatchlistStockItem> items;
    public final int totalCount;
    public final boolean isInitialLoading, isRefreshing, isLoadingMore, hasMore;
    @Nullable public final Throwable error;
    public final long scrollToTopSignal;
    public MarketWatchlistUiState(@NonNull List<WatchlistStockItem> items, int totalCount, boolean il, boolean ir, boolean ilm, boolean hm, @Nullable Throwable err, long sig) {
        this.items=items; this.totalCount=totalCount; isInitialLoading=il; isRefreshing=ir; isLoadingMore=ilm; hasMore=hm; error=err; scrollToTopSignal=sig;
    }
    public static MarketWatchlistUiState initial() { return new MarketWatchlistUiState(List.of(), 0, true, false, false, false, null, 0L); }
    public boolean isEmpty() { return !isInitialLoading && items.isEmpty() && error == null; }
}

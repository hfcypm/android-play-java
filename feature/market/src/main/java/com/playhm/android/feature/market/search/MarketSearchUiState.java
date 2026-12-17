package com.playhm.android.feature.market.search;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.*;
import java.util.*;

public final class MarketSearchUiState {
    @NonNull public final String query;
    public final boolean isSearching;
    @NonNull public final List<StockSearchCandidate> results, hotStocks;
    @NonNull public final List<StockQuoteDetail> coreIndices;
    @NonNull public final Set<String> watchlistSymbols;
    @Nullable public final Throwable error;
    public MarketSearchUiState(@NonNull String query, boolean isSearching, @NonNull List<StockSearchCandidate> results,
                               @NonNull List<StockQuoteDetail> coreIndices, @NonNull List<StockSearchCandidate> hotStocks,
                               @NonNull Set<String> watchlistSymbols, @Nullable Throwable error) {
        this.query=query; this.isSearching=isSearching; this.results=results; this.coreIndices=coreIndices;
        this.hotStocks=hotStocks; this.watchlistSymbols=watchlistSymbols; this.error=error;
    }
    public static MarketSearchUiState initial() { return new MarketSearchUiState("", false, List.of(), List.of(), List.of(), Set.of(), null); }
    public boolean showEmpty() { return !query.isBlank() && !isSearching && results.isEmpty(); }
}

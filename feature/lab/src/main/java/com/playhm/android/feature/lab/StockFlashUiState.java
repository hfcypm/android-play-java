package com.playhm.android.feature.lab;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.StockFlashItem;
import java.util.*;

public final class StockFlashUiState {
    @NonNull public final List<StockFlashItem> items;
    public final boolean isInitialLoading, isRefreshing, isLoadingMore, hasMore;
    @NonNull public final String activeSource;
    @Nullable public final Throwable error;
    public StockFlashUiState(@NonNull List<StockFlashItem> items, boolean il, boolean ir, boolean ilm, boolean hm, @NonNull String src, @Nullable Throwable err) {
        this.items = items; isInitialLoading = il; isRefreshing = ir; isLoadingMore = ilm; hasMore = hm; activeSource = src; error = err;
    }
    public static StockFlashUiState initial() { return new StockFlashUiState(Collections.emptyList(), true, false, false, true, "", null); }
}

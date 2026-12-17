package com.playhm.android.feature.market.search;

import androidx.annotation.NonNull;

public final class WatchlistToggleEvent {
    @NonNull public final String symbol, displayName;
    public final boolean added;
    public WatchlistToggleEvent(@NonNull String symbol, @NonNull String displayName, boolean added) {
        this.symbol = symbol; this.displayName = displayName; this.added = added;
    }
}

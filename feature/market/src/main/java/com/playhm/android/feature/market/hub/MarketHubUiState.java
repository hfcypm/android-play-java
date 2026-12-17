package com.playhm.android.feature.market.hub;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.market.*;
import java.util.List;

public final class MarketHubUiState {
    public final boolean isLoading, isRefreshing;
    @Nullable public final Throwable error;
    @NonNull public final List<IndexQuote> indexes;
    @Nullable public final MarketBreadth breadth;
    @Nullable public final LimitPools limitPools;
    @NonNull public final StreakLadder streakLadder;
    @NonNull public final List<SectorRow> topSectors;
    @Nullable public final Double indexAmountYuan;
    public final long updatedAtMillis;
    public MarketHubUiState(boolean il, boolean ir, @Nullable Throwable err, @NonNull List<IndexQuote> idx, @Nullable MarketBreadth br,
                            @Nullable LimitPools lp, @NonNull StreakLadder sl, @NonNull List<SectorRow> ts, @Nullable Double amt, long upd) {
        isLoading=il; isRefreshing=ir; error=err; indexes=idx; breadth=br; limitPools=lp; streakLadder=sl; topSectors=ts; indexAmountYuan=amt; updatedAtMillis=upd;
    }
    public static MarketHubUiState initial() { return new MarketHubUiState(true, false, null, List.of(), null, null, StreakLadder.empty(), List.of(), null, 0L); }
}

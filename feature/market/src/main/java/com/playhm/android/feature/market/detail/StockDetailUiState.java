package com.playhm.android.feature.market.detail;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.*;
import java.util.List;

public final class StockDetailUiState {
    @NonNull public final String symbol, initialName;
    @Nullable public final StockQuoteDetail quote;
    public final boolean isInWatchlist, isQuoteLoading, isChartLoading;
    @NonNull public final StockChartPeriod selectedPeriod;
    @Nullable public final StockIntradaySeries intradaySeries;
    @NonNull public final List<StockCandleBar> klineBars;
    @Nullable public final Throwable chartError, quoteError;
    public StockDetailUiState(@NonNull String sym, @NonNull String init, @Nullable StockQuoteDetail q, boolean wl, boolean ql,
                              @NonNull StockChartPeriod p, @Nullable StockIntradaySeries intra, @NonNull List<StockCandleBar> kl,
                              boolean cl, @Nullable Throwable ce, @Nullable Throwable qe) {
        symbol=sym; initialName=init; quote=q; isInWatchlist=wl; isQuoteLoading=ql; selectedPeriod=p;
        intradaySeries=intra; klineBars=kl; isChartLoading=cl; chartError=ce; quoteError=qe;
    }
}

package com.playhm.android.feature.market.detail;

import androidx.annotation.NonNull;
import androidx.lifecycle.*;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.MarketRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.feature.market.search.WatchlistToggleEvent;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;

@HiltViewModel
public class StockDetailViewModel extends ViewModel {
    private final MarketRepository repo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final String symbol;
    private final MutableStateHolder<StockDetailUiState> _uiState;
    public final StateHolder<StockDetailUiState> uiState;
    private final MutableEventHolder<WatchlistToggleEvent> _events = new MutableEventHolder<>();
    public final EventHolder<WatchlistToggleEvent> watchlistEvents = _events;
    private final Map<Integer, StockIntradaySeries> intraCache = new ConcurrentHashMap<>();
    private final Map<StockChartPeriod, List<StockCandleBar>> klineCache = new ConcurrentHashMap<>();
    private final Subscription wlSub;
    private final AtomicInteger seq = new AtomicInteger();

    @Inject public StockDetailViewModel(SavedStateHandle sh, MarketRepository repo, PlayHmExecutors executors) {
        this.repo = repo; this.executors = executors;
        String raw = sh.get(StockDetailActivity.EXTRA_SYMBOL); this.symbol = (raw != null ? raw : "sh600519").trim().toLowerCase(Locale.ROOT);
        String nm = sh.get(StockDetailActivity.EXTRA_NAME);
        _uiState = new MutableStateHolder<>(new StockDetailUiState(symbol, nm != null ? nm : "", null, false, true, StockChartPeriod.INTRADAY_1D, null, List.of(), true, null, null));
        uiState = _uiState;
        wlSub = repo.getWatchlistSymbols().observe(s -> _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, s.contains(symbol), c.isQuoteLoading, c.selectedPeriod, c.intradaySeries, c.klineBars, c.isChartLoading, c.chartError, c.quoteError)));
        refreshAll(true);
    }

    public void toggleWatchlist() {
        StockDetailUiState st = _uiState.getValue(); StockQuoteDetail q = st.quote;
        String code = q != null ? q.code : (symbol.length() > 2 ? symbol.substring(2) : symbol);
        String name = (q != null && !q.name.isBlank()) ? q.name : (!st.initialName.isBlank() ? st.initialName : code);
        StockMarketBoard brd = q != null ? q.board : inferBoard(symbol);
        scope.submit(executors.io, () -> {
            boolean added = repo.toggleWatchlist(symbol, code, name, brd, q != null ? q.price : null, q != null ? q.change : null, q != null ? q.changePercent : null);
            _events.emit(new WatchlistToggleEvent(symbol, name, added));
        });
    }
    public void selectPeriod(@NonNull StockChartPeriod p) {
        StockDetailUiState c = _uiState.getValue();
        if (c.selectedPeriod == p && !c.isChartLoading && c.chartError == null) return;
        _uiState.setValue(new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, c.isQuoteLoading, p, c.intradaySeries, c.klineBars, c.isChartLoading, null, c.quoteError));
        loadChart(p, false);
    }
    public void refreshAll(boolean forceChart) { loadQuote(); loadChart(_uiState.getValue().selectedPeriod, forceChart); }

    private void loadQuote() {
        _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, true, c.selectedPeriod, c.intradaySeries, c.klineBars, c.isChartLoading, c.chartError, null));
        scope.submit(executors.io, () -> {
            AppResult<StockQuoteDetail> r = repo.getStockQuote(symbol);
            if (r instanceof AppResult.Success<StockQuoteDetail> ok) _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, ok.data, c.isInWatchlist, false, c.selectedPeriod, c.intradaySeries, c.klineBars, c.isChartLoading, c.chartError, null));
            else if (r instanceof AppResult.Error<StockQuoteDetail> e) _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, false, c.selectedPeriod, c.intradaySeries, c.klineBars, c.isChartLoading, c.chartError, e.error));
        });
    }
    private void loadChart(StockChartPeriod p, boolean force) {
        int s = seq.incrementAndGet();
        if (!force) {
            if (p == StockChartPeriod.INTRADAY_1D || p == StockChartPeriod.INTRADAY_5D) {
                StockIntradaySeries cached = intraCache.get(p == StockChartPeriod.INTRADAY_5D ? 5 : 1);
                if (cached != null) { _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, c.isQuoteLoading, c.selectedPeriod, cached, c.klineBars, false, null, c.quoteError)); return; }
            } else {
                List<StockCandleBar> cached = klineCache.get(p);
                if (cached != null) { _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, c.isQuoteLoading, c.selectedPeriod, c.intradaySeries, cached, false, null, c.quoteError)); return; }
            }
        }
        _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, c.isQuoteLoading, c.selectedPeriod, c.intradaySeries, c.klineBars, true, null, c.quoteError));
        scope.submit(executors.io, () -> {
            if (p == StockChartPeriod.INTRADAY_1D || p == StockChartPeriod.INTRADAY_5D) {
                int days = p == StockChartPeriod.INTRADAY_5D ? 5 : 1;
                AppResult<StockIntradaySeries> r = repo.getIntradaySeries(symbol, days);
                if (seq.get() != s) return;
                if (r instanceof AppResult.Success<StockIntradaySeries> ok) { intraCache.put(days, ok.data); _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, c.isQuoteLoading, c.selectedPeriod, ok.data, c.klineBars, false, null, c.quoteError)); }
                else if (r instanceof AppResult.Error<StockIntradaySeries> e) _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, c.isQuoteLoading, c.selectedPeriod, c.intradaySeries, c.klineBars, false, e.error, c.quoteError));
            } else {
                AppResult<StockKlineSeries> r = repo.getKlineSeries(symbol, p, 120);
                if (seq.get() != s) return;
                if (r instanceof AppResult.Success<StockKlineSeries> ok) { klineCache.put(p, ok.data.bars); _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, c.isQuoteLoading, c.selectedPeriod, c.intradaySeries, ok.data.bars, false, null, c.quoteError)); }
                else if (r instanceof AppResult.Error<StockKlineSeries> e) _uiState.update(c -> new StockDetailUiState(c.symbol, c.initialName, c.quote, c.isInWatchlist, c.isQuoteLoading, c.selectedPeriod, c.intradaySeries, c.klineBars, false, e.error, c.quoteError));
            }
        });
    }
    private static StockMarketBoard inferBoard(String sym) {
        if (sym.startsWith("bj")) return StockMarketBoard.BJ;
        if (sym.startsWith("sh68")) return StockMarketBoard.SH_STAR;
        if (sym.startsWith("sz30")) return StockMarketBoard.SZ_CHINEXT;
        if (sym.startsWith("sh000") || sym.startsWith("sz399")) return StockMarketBoard.INDEX;
        if (sym.startsWith("sz")) return StockMarketBoard.SZ_MAIN;
        return StockMarketBoard.SH_MAIN;
    }
    @Override protected void onCleared() { wlSub.close(); scope.cancelAll(); super.onCleared(); }
}

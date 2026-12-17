package com.playhm.android.feature.market.search;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.MarketRepository;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;

@HiltViewModel
public class MarketSearchViewModel extends ViewModel {
    private static final List<String> CORE = List.of("sh000001","sz399001","sz399006");
    private static final List<StockSearchCandidate> HOT = List.of(
        new StockSearchCandidate("sh600519","600519","贵州茅台","GZMT",StockMarketBoard.SH_MAIN),
        new StockSearchCandidate("sz300750","300750","宁德时代","NDSD",StockMarketBoard.SZ_CHINEXT),
        new StockSearchCandidate("sz002594","002594","比亚迪","BYD",StockMarketBoard.SZ_MAIN),
        new StockSearchCandidate("sh688981","688981","中芯国际","ZXGJ",StockMarketBoard.SH_STAR),
        new StockSearchCandidate("sz000001","000001","平安银行","PAYH",StockMarketBoard.SZ_MAIN)
    );
    private final MarketRepository repo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<MarketSearchUiState> _uiState = new MutableStateHolder<>(MarketSearchUiState.initial());
    public final StateHolder<MarketSearchUiState> uiState = _uiState;
    private final MutableEventHolder<WatchlistToggleEvent> _events = new MutableEventHolder<>();
    public final EventHolder<WatchlistToggleEvent> watchlistEvents = _events;
    private final Subscription wlSub;
    private final AtomicInteger seq = new AtomicInteger();
    @Nullable private ScheduledFuture<?> debounce;

    @Inject public MarketSearchViewModel(MarketRepository repo, PlayHmExecutors executors) {
        this.repo = repo; this.executors = executors;
        wlSub = repo.getWatchlistSymbols().observe(s -> _uiState.update(c -> new MarketSearchUiState(c.query, c.isSearching, c.results, c.coreIndices, c.hotStocks, s, c.error)));
        loadDiscovery();
    }

    public void updateQuery(@NonNull String raw) {
        String q = raw.trim();
        if (debounce != null) debounce.cancel(false);
        if (q.isEmpty()) {
            seq.incrementAndGet();
            _uiState.update(c -> new MarketSearchUiState("", false, List.of(), c.coreIndices, c.hotStocks, c.watchlistSymbols, null));
            return;
        }
        _uiState.update(c -> new MarketSearchUiState(q, true, c.results, c.coreIndices, c.hotStocks, c.watchlistSymbols, null));
        debounce = executors.scheduler.schedule(() -> executeSearch(q), 260L, TimeUnit.MILLISECONDS);
    }

    public void submitImmediate(@NonNull String raw) {
        if (debounce != null) debounce.cancel(false);
        executeSearch(raw.trim());
    }

    public void toggleWatchlist(@NonNull StockSearchCandidate cand) {
        scope.submit(executors.io, () -> {
            boolean added = repo.toggleWatchlist(cand.symbol, cand.code, cand.name, cand.board, cand.price, cand.change, cand.changePercent);
            _events.emit(new WatchlistToggleEvent(cand.symbol, !cand.name.isBlank() ? cand.name : cand.code, added));
        });
    }

    private void loadDiscovery() {
        scope.submit(executors.io, () -> {
            List<String> all = new ArrayList<>(CORE); for (StockSearchCandidate h : HOT) all.add(h.symbol);
            AppResult<List<StockQuoteDetail>> r = repo.getBatchQuotes(all);
            if (r instanceof AppResult.Success<List<StockQuoteDetail>> ok) {
                Map<String, StockQuoteDetail> by = new HashMap<>(); for (StockQuoteDetail q : ok.data) by.put(q.symbol, q);
                List<StockQuoteDetail> idx = new ArrayList<>(); for (String s : CORE) if (by.containsKey(s)) idx.add(by.get(s));
                List<StockSearchCandidate> hot = new ArrayList<>();
                for (StockSearchCandidate sd : HOT) {
                    StockQuoteDetail lv = by.get(sd.symbol);
                    hot.add(lv != null ? new StockSearchCandidate(sd.symbol, sd.code, !lv.name.isBlank() ? lv.name : sd.name, sd.pinyin, lv.board, lv.price, lv.change, lv.changePercent) : sd);
                }
                _uiState.update(c -> new MarketSearchUiState(c.query, c.isSearching, c.results, idx, hot, c.watchlistSymbols, c.error));
            } else if (_uiState.getValue().hotStocks.isEmpty()) {
                _uiState.update(c -> new MarketSearchUiState(c.query, c.isSearching, c.results, c.coreIndices, HOT, c.watchlistSymbols, c.error));
            }
        });
    }

    private void executeSearch(String kw) {
        int s = seq.incrementAndGet();
        if (kw.isBlank()) { _uiState.update(c -> new MarketSearchUiState("", false, List.of(), c.coreIndices, c.hotStocks, c.watchlistSymbols, null)); return; }
        _uiState.update(c -> new MarketSearchUiState(kw, true, c.results, c.coreIndices, c.hotStocks, c.watchlistSymbols, null));
        scope.submit(executors.io, () -> {
            AppResult<List<StockSearchCandidate>> r = repo.searchStocks(kw);
            if (seq.get() != s) return;
            if (r instanceof AppResult.Success<List<StockSearchCandidate>> ok) _uiState.update(c -> new MarketSearchUiState(c.query, false, ok.data, c.coreIndices, c.hotStocks, c.watchlistSymbols, null));
            else if (r instanceof AppResult.Error<List<StockSearchCandidate>> e) _uiState.update(c -> new MarketSearchUiState(c.query, false, List.of(), c.coreIndices, c.hotStocks, c.watchlistSymbols, e.error));
        });
    }
    @Override protected void onCleared() { if (debounce != null) debounce.cancel(false); wlSub.close(); scope.cancelAll(); super.onCleared(); }
}

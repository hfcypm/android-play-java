package com.playhm.android.feature.market.watchlist;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.MarketRepository;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;

@HiltViewModel
public class MarketWatchlistViewModel extends ViewModel {
    private final MarketRepository repo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<MarketWatchlistUiState> _uiState = new MutableStateHolder<>(MarketWatchlistUiState.initial());
    public final StateHolder<MarketWatchlistUiState> uiState = _uiState;
    private final Subscription wlSub;
    private final AtomicInteger seq = new AtomicInteger();
    private volatile int currentPage = 1;
    @Nullable private volatile String lastTop;
    private boolean firstEmission = true;

    @Inject public MarketWatchlistViewModel(MarketRepository repo, PlayHmExecutors executors) {
        this.repo = repo; this.executors = executors;
        loadFirstPage(false, false);
        wlSub = repo.getWatchlistSymbols().observe(syms -> {
            if (firstEmission) { firstEmission = false; return; }
            String top = syms.isEmpty() ? null : syms.iterator().next();
            boolean bumped = top != null && !top.equals(lastTop);
            lastTop = top;
            loadFirstPage(false, bumped);
        });
    }
    public void refresh() { loadFirstPage(true, false); }
    public void loadFirstPage(boolean pull, boolean scrollTop) {
        int s = seq.incrementAndGet();
        _uiState.update(c -> new MarketWatchlistUiState(c.items, c.totalCount, !pull && c.items.isEmpty(), pull, false, c.hasMore, null, c.scrollToTopSignal));
        scope.submit(executors.io, () -> {
            AppResult<WatchlistStockPage> r = repo.getWatchlistPage(1, WatchlistStockItem.PAGE_SIZE, true);
            if (seq.get() != s) return;
            if (r instanceof AppResult.Success<WatchlistStockPage> ok) {
                currentPage = 1; lastTop = ok.data.items.isEmpty() ? null : ok.data.items.get(0).symbol;
                _uiState.update(c -> new MarketWatchlistUiState(ok.data.items, ok.data.totalCount, false, false, false, ok.data.hasMore, null, scrollTop ? c.scrollToTopSignal + 1 : c.scrollToTopSignal));
            } else if (r instanceof AppResult.Error<WatchlistStockPage> e) {
                _uiState.update(c -> new MarketWatchlistUiState(c.items, c.totalCount, false, false, false, c.hasMore, e.error, c.scrollToTopSignal));
            }
        });
    }
    public void loadMore() {
        MarketWatchlistUiState st = _uiState.getValue();
        if (st.isInitialLoading || st.isRefreshing || st.isLoadingMore || !st.hasMore) return;
        int next = currentPage + 1;
        _uiState.update(c -> new MarketWatchlistUiState(c.items, c.totalCount, false, false, true, c.hasMore, null, c.scrollToTopSignal));
        scope.submit(executors.io, () -> {
            AppResult<WatchlistStockPage> r = repo.getWatchlistPage(next, WatchlistStockItem.PAGE_SIZE, true);
            if (r instanceof AppResult.Success<WatchlistStockPage> ok) {
                currentPage = next;
                _uiState.update(c -> {
                    Map<String, WatchlistStockItem> m = new LinkedHashMap<>();
                    for (WatchlistStockItem it : c.items) m.put(it.symbol, it);
                    for (WatchlistStockItem it : ok.data.items) m.putIfAbsent(it.symbol, it);
                    List<WatchlistStockItem> merged = new ArrayList<>(m.values());
                    return new MarketWatchlistUiState(merged, ok.data.totalCount, false, false, false, ok.data.hasMore && merged.size() < ok.data.totalCount, null, c.scrollToTopSignal);
                });
            } else _uiState.update(c -> new MarketWatchlistUiState(c.items, c.totalCount, false, false, false, c.hasMore, null, c.scrollToTopSignal));
        });
    }
    public void remove(@NonNull WatchlistStockItem it) { scope.submit(executors.io, () -> repo.removeFromWatchlist(it.symbol)); }
    @Override protected void onCleared() { wlSub.close(); scope.cancelAll(); super.onCleared(); }
}

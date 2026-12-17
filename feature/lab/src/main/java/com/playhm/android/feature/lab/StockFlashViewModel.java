package com.playhm.android.feature.lab;

import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.StockFlashRepository;
import com.playhm.android.core.model.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;

@HiltViewModel
public class StockFlashViewModel extends ViewModel {
    private final StockFlashRepository repo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<StockFlashUiState> _uiState = new MutableStateHolder<>(StockFlashUiState.initial());
    public final StateHolder<StockFlashUiState> uiState = _uiState;
    private final MutableEventHolder<Throwable> _errors = new MutableEventHolder<>();
    public final EventHolder<Throwable> errors = _errors;
    private volatile int nextPage = 1;
    private volatile String nextCursor = "";
    private final AtomicInteger seq = new AtomicInteger();

    @Inject public StockFlashViewModel(StockFlashRepository repo, PlayHmExecutors executors) {
        this.repo = repo; this.executors = executors; loadInitial(false);
    }
    public void refresh() { loadInitial(true); }
    public void loadInitial(boolean pull) {
        int s = seq.incrementAndGet();
        _uiState.update(cur -> new StockFlashUiState(cur.items, !pull && cur.items.isEmpty(), pull, false, cur.hasMore, cur.activeSource, null));
        scope.submit(executors.io, () -> {
            AppResult<StockFlashPage> r = repo.getFlashPage(1, "", StockFlashPage.PAGE_SIZE);
            if (seq.get() != s) return;
            if (r instanceof AppResult.Success<StockFlashPage> ok) {
                nextPage = ok.data.nextPage; nextCursor = ok.data.nextCursor;
                Map<String, StockFlashItem> m = new LinkedHashMap<>();
                for (StockFlashItem it : ok.data.items) m.putIfAbsent(it.id, it);
                _uiState.setValue(new StockFlashUiState(new ArrayList<>(m.values()), false, false, false, ok.data.hasMore, ok.data.activeSource, null));
            } else if (r instanceof AppResult.Error<StockFlashPage> e) {
                boolean empty = _uiState.getValue().items.isEmpty();
                _uiState.update(cur -> new StockFlashUiState(cur.items, false, false, false, cur.hasMore, cur.activeSource, empty ? e.error : null));
                if (!empty) _errors.emit(e.error);
            }
        });
    }
    public void loadMore() {
        StockFlashUiState st = _uiState.getValue();
        if (st.isInitialLoading || st.isRefreshing || st.isLoadingMore || !st.hasMore) return;
        _uiState.update(c -> new StockFlashUiState(c.items, false, false, true, c.hasMore, c.activeSource, null));
        scope.submit(executors.io, () -> {
            AppResult<StockFlashPage> r = repo.getFlashPage(nextPage, nextCursor, StockFlashPage.PAGE_SIZE);
            if (r instanceof AppResult.Success<StockFlashPage> ok) {
                nextPage = ok.data.nextPage; nextCursor = ok.data.nextCursor;
                _uiState.update(c -> {
                    Map<String, StockFlashItem> m = new LinkedHashMap<>();
                    for (StockFlashItem it : c.items) m.put(it.id, it);
                    for (StockFlashItem it : ok.data.items) m.putIfAbsent(it.id, it);
                    List<StockFlashItem> merged = new ArrayList<>(m.values());
                    return new StockFlashUiState(merged, false, false, false, ok.data.hasMore && merged.size() > c.items.size(),
                        !ok.data.activeSource.isBlank() ? ok.data.activeSource : c.activeSource, null);
                });
            } else if (r instanceof AppResult.Error<StockFlashPage> e) {
                _uiState.update(c -> new StockFlashUiState(c.items, false, false, false, c.hasMore, c.activeSource, null));
                _errors.emit(e.error);
            }
        });
    }
    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}

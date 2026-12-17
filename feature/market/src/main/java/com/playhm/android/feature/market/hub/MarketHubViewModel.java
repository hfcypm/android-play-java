package com.playhm.android.feature.market.hub;

import androidx.lifecycle.ViewModel;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.MarketRepository;
import com.playhm.android.core.model.market.*;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import javax.inject.Inject;

@HiltViewModel
public class MarketHubViewModel extends ViewModel {
    private final MarketRepository repo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final MutableStateHolder<MarketHubUiState> _uiState = new MutableStateHolder<>(MarketHubUiState.initial());
    public final StateHolder<MarketHubUiState> uiState = _uiState;

    @Inject public MarketHubViewModel(MarketRepository repo, PlayHmExecutors executors) {
        this.repo = repo; this.executors = executors; loadAll(false);
    }
    public void refresh() { loadAll(true); }
    public void retry() { loadAll(true); }

    private void loadAll(boolean force) {
        _uiState.update(s -> new MarketHubUiState(s.indexes.isEmpty() && s.breadth == null, force, null, s.indexes, s.breadth, s.limitPools, s.streakLadder, s.topSectors, s.indexAmountYuan, s.updatedAtMillis));
        LinkedHashSet<String> ids = new LinkedHashSet<>();
        for (MarketModule m : MarketModule.values()) if (m != MarketModule.BOARD) ids.addAll(m.indexSecIds);
        List<String> idList = new ArrayList<>(ids);
        CompletableFuture<AppResult<List<IndexQuote>>> fIdx = CompletableFuture.supplyAsync(() -> repo.getIndexQuotes(idList, force), executors.io);
        CompletableFuture<AppResult<MarketBreadth>> fBr = CompletableFuture.supplyAsync(() -> repo.getBreadth(MarketModule.CSI_ALL, force), executors.io);
        CompletableFuture<AppResult<LimitPools>> fPool = CompletableFuture.supplyAsync(() -> repo.getLimitPools(force), executors.io);
        CompletableFuture<AppResult<List<SectorRow>>> fSec = CompletableFuture.supplyAsync(() -> repo.getSectors(SectorKind.INDUSTRY, MarketSort.CHANGE, true, force), executors.io);
        scope.submit(executors.io, () -> {
            AppResult<List<IndexQuote>> ri = fIdx.join(); AppResult<MarketBreadth> rb = fBr.join();
            AppResult<LimitPools> rp = fPool.join(); AppResult<List<SectorRow>> rs = fSec.join();
            List<IndexQuote> idx = ri instanceof AppResult.Success<List<IndexQuote>> ok ? ok.data : List.of();
            MarketBreadth br = rb instanceof AppResult.Success<MarketBreadth> ok ? ok.data : null;
            List<SectorRow> secs = rs instanceof AppResult.Success<List<SectorRow>> ok ? ok.data.subList(0, Math.min(5, ok.data.size())) : List.of();
            Throwable err = (ri instanceof AppResult.Error<List<IndexQuote>> ei && rb instanceof AppResult.Error) ? ei.error : null;
            double sum = 0; for (IndexQuote q : idx) if (q.amountYuan != null) sum += q.amountYuan;
            Double amt = sum > 0 ? sum : null;
            _uiState.update(s -> new MarketHubUiState(false, false, err, !idx.isEmpty() ? idx : s.indexes, br != null ? br : s.breadth,
                rp instanceof AppResult.Success<LimitPools> op ? op.data : s.limitPools,
                br != null ? br.limitLadder : s.streakLadder, !secs.isEmpty() ? secs : s.topSectors, amt, System.currentTimeMillis()));
        });
    }
    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}

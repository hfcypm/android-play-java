package com.playhm.android.feature.market.detail;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.*;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.MarketRepository;
import com.playhm.android.core.model.market.*;
import com.playhm.android.feature.market.MarketExtras;
import com.playhm.android.feature.market.search.SymbolBridge;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import javax.inject.Inject;

@HiltViewModel
public class QuoteDetailViewModel extends ViewModel {
    public static final long SNAPSHOT_POLL_MS = 3_000L;
    private final MarketRepository repo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    private final String secId;
    private final MutableStateHolder<QuoteDetailUiState> _uiState;
    public final StateHolder<QuoteDetailUiState> uiState;
    @Nullable private final Subscription wlSub;
    @Nullable private ScheduledFuture<?> poll;
    private final AtomicInteger chartSeq = new AtomicInteger(), depthSeq = new AtomicInteger();

    @Inject public QuoteDetailViewModel(MarketRepository repo, SavedStateHandle sh, PlayHmExecutors executors) {
        this.repo = repo; this.executors = executors;
        String id = sh.get(MarketExtras.EXTRA_SEC_ID); this.secId = id != null ? id : "1.600519";
        String nm = sh.get(MarketExtras.EXTRA_SEC_NAME);
        String code = secId.contains(".") ? secId.substring(secId.indexOf('.') + 1) : secId;
        boolean board = secId.startsWith("90.") || code.startsWith("BK");
        QuoteDetailUiState.Builder ib = new QuoteDetailUiState.Builder();
        ib.secId = secId; ib.code = code; ib.name = nm != null ? nm : ""; ib.isBoard = board;
        _uiState = new MutableStateHolder<>(ib.build()); uiState = _uiState;
        loadSnapshot(false); loadChart(false);
        if (!board) {
            String sym = SymbolBridge.secIdToSymbol(secId);
            wlSub = repo.getWatchlistSymbols().observe(s -> edit(b -> b.isInWatchlist = s.contains(sym)));
        } else wlSub = null;
    }

    private void edit(Consumer<QuoteDetailUiState.Builder> fn) { _uiState.update(s -> { QuoteDetailUiState.Builder b = s.toBuilder(); fn.accept(b); return b.build(); }); }
    @NonNull public List<DetailTab> getAvailableTabs() {
        return _uiState.getValue().isBoard ? List.of(DetailTab.CHART, DetailTab.FUND_FLOW) : Arrays.asList(DetailTab.values());
    }
    public void toggleWatchlist() {
        QuoteDetailUiState st = _uiState.getValue(); if (st.isBoard) return;
        scope.submit(executors.io, () -> {
            QuoteSnapshot sn = st.snapshot;
            boolean added = repo.toggleWatchlist(SymbolBridge.secIdToSymbol(secId), st.code, !st.name.isBlank() ? st.name : (sn != null ? sn.name : ""),
                SymbolBridge.boardOf(secId), sn != null ? sn.price : null, sn != null ? sn.changeAmount : null, sn != null ? sn.changePct : null);
            edit(b -> b.isInWatchlist = added);
        });
    }
    public void loadSnapshot(boolean force) {
        scope.submit(executors.io, () -> {
            AppResult<QuoteSnapshot> r = repo.getSnapshot(secId, force);
            if (r instanceof AppResult.Success<QuoteSnapshot> ok) edit(b -> { b.snapshot = ok.data; if (!ok.data.name.isBlank()) b.name = ok.data.name; b.isSnapshotLoading = false; b.snapshotError = null; });
            else if (r instanceof AppResult.Error<QuoteSnapshot> e) edit(b -> { b.isSnapshotLoading = false; b.snapshotError = e.error; });
        });
    }
    public void startPolling() {
        if (poll != null && !poll.isCancelled()) return;
        poll = executors.scheduler.scheduleWithFixedDelay(() -> {
            if (TradingCalendar.isInSession(System.currentTimeMillis())) {
                loadSnapshot(true);
                if (_uiState.getValue().selectedTab == DetailTab.ORDER_BOOK && !_uiState.getValue().isBoard) loadOrderBook();
            }
        }, SNAPSHOT_POLL_MS, SNAPSHOT_POLL_MS, TimeUnit.MILLISECONDS);
    }
    public void stopPolling() { if (poll != null) { poll.cancel(false); poll = null; } }
    public void selectChartMode(@NonNull ChartMode m) { if (_uiState.getValue().chartMode != m) { edit(b -> b.chartMode = m); loadChart(false); } }
    public void selectPeriod(@NonNull KPeriod p) { edit(b -> { b.period = p; b.chartMode = ChartMode.KLINE; }); loadChart(false); }
    public void selectAdjust(@NonNull Adjust a) { if (_uiState.getValue().adjust != a) { edit(b -> b.adjust = a); if (_uiState.getValue().chartMode == ChartMode.KLINE) loadChart(false); } }

    public void loadChart(boolean force) {
        QuoteDetailUiState st = _uiState.getValue(); int seq = chartSeq.incrementAndGet();
        edit(b -> { b.isChartLoading = true; b.chartError = null; });
        scope.submit(executors.io, () -> {
            if (st.chartMode.isMinuteFamily()) {
                AppResult<MinuteSeries> r = repo.getMinuteSeries(secId, st.chartMode.minuteDays, force);
                if (chartSeq.get() != seq) return;
                if (r instanceof AppResult.Success<MinuteSeries> ok) edit(b -> { b.minute = ok.data; b.isChartLoading = false; });
                else if (r instanceof AppResult.Error<MinuteSeries> e) edit(b -> { b.isChartLoading = false; b.chartError = e.error; });
            } else {
                AppResult<CandleSeries> r = repo.getCandles(secId, st.period, st.adjust, 320, force);
                if (chartSeq.get() != seq) return;
                if (r instanceof AppResult.Success<CandleSeries> ok) edit(b -> { b.candles = ok.data; b.isChartLoading = false; });
                else if (r instanceof AppResult.Error<CandleSeries> e) edit(b -> { b.isChartLoading = false; b.chartError = e.error; });
            }
        });
    }
    public void selectTab(@NonNull DetailTab t) {
        if (!getAvailableTabs().contains(t)) return;
        edit(b -> b.selectedTab = t);
        if (!_uiState.getValue().loadedTabs.contains(t)) loadDepth(t, false);
    }
    public void loadDepth(@NonNull DetailTab t, boolean force) {
        if (!getAvailableTabs().contains(t)) return;
        if (!force && _uiState.getValue().loadedTabs.contains(t) && t != DetailTab.ORDER_BOOK) return;
        int seq = depthSeq.incrementAndGet(); edit(b -> { b.depthLoading = true; b.depthError = null; });
        scope.submit(executors.io, () -> {
            if (depthSeq.get() != seq) return;
            switch (t) {
                case ORDER_BOOK -> loadOrderBook();
                case TICKS -> {
                    AppResult<List<Tick>> r = repo.getTicks(secId, 60);
                    if (r instanceof AppResult.Success<List<Tick>> ok) edit(b -> { b.ticks = ok.data; b.depthLoading = false; b.loadedTabs = plus(b.loadedTabs, t); b.lastTickRefreshAtMillis = System.currentTimeMillis(); });
                    else if (r instanceof AppResult.Error<List<Tick>> e) edit(b -> { b.depthLoading = false; b.depthError = e.error; });
                }
                case FUND_FLOW -> {
                    AppResult<FundFlow> r = repo.getFundFlow(secId, force);
                    if (r instanceof AppResult.Success<FundFlow> ok) edit(b -> { b.fundFlow = ok.data; b.depthLoading = false; b.loadedTabs = plus(b.loadedTabs, t); });
                    else if (r instanceof AppResult.Error<FundFlow> e) edit(b -> { b.depthLoading = false; b.depthError = e.error; });
                }
                case DEPTH -> {
                    AppResult<List<BillboardEntry>> rb = repo.getBillboard("", force);
                    AppResult<List<BlockTradeEntry>> rt = repo.getBlockTrades(_uiState.getValue().code, force);
                    List<BillboardEntry> bbs = rb instanceof AppResult.Success<List<BillboardEntry>> ok ? ok.data : List.of();
                    List<BlockTradeEntry> bts = rt instanceof AppResult.Success<List<BlockTradeEntry>> ok ? ok.data : List.of();
                    Throwable err = rb instanceof AppResult.Error<List<BillboardEntry>> eb ? eb.error : (rt instanceof AppResult.Error<List<BlockTradeEntry>> et ? et.error : null);
                    edit(b -> { b.billboards = bbs; b.blockTrades = bts; b.depthLoading = false; b.depthError = (bbs.isEmpty() && bts.isEmpty()) ? err : null; b.loadedTabs = plus(b.loadedTabs, t); });
                }
                case MARGIN -> {
                    AppResult<MarginSeries> r = repo.getMargin(_uiState.getValue().code, 60, force);
                    if (r instanceof AppResult.Success<MarginSeries> ok) edit(b -> { b.margin = ok.data; b.depthLoading = false; b.loadedTabs = plus(b.loadedTabs, t); });
                    else if (r instanceof AppResult.Error<MarginSeries> e) edit(b -> { b.depthLoading = false; b.depthError = e.error; });
                }
                case CHART -> loadChart(force);
            }
        });
    }
    private void loadOrderBook() {
        AppResult<OrderBook> r = repo.getOrderBook(secId);
        if (r instanceof AppResult.Success<OrderBook> ok) edit(b -> { b.orderBook = ok.data; b.depthLoading = false; b.loadedTabs = plus(b.loadedTabs, DetailTab.ORDER_BOOK); });
        else if (r instanceof AppResult.Error<OrderBook> e) edit(b -> { b.depthLoading = false; b.depthError = e.error; });
    }
    public void loadStockSectors() {
        if (_uiState.getValue().isBoard) return;
        scope.submit(executors.io, () -> {
            AppResult<List<SectorRow>> r = repo.getStockSectors(secId);
            if (r instanceof AppResult.Success<List<SectorRow>> ok) edit(b -> b.sectors = ok.data);
        });
    }
    private static Set<DetailTab> plus(Set<DetailTab> s, DetailTab t) { Set<DetailTab> n = new HashSet<>(s); n.add(t); return n; }
    @Override protected void onCleared() { stopPolling(); if (wlSub != null) wlSub.close(); scope.cancelAll(); super.onCleared(); }
}

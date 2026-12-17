package com.playhm.android.feature.market.board;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.*;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.MarketRepository;
import com.playhm.android.core.model.market.*;
import com.playhm.android.feature.market.MarketExtras;
import dagger.hilt.android.lifecycle.HiltViewModel;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import javax.inject.Inject;

@HiltViewModel
public class MarketBoardViewModel extends ViewModel {
    public static final int PAGE_SIZE = 100;
    private final MarketRepository repo;
    private final PlayHmExecutors executors;
    private final TaskScope scope = new TaskScope();
    public final MarketModule module;
    @Nullable private final String sectorCode, sectorName;
    public final List<BoardSegment> segments;
    private final Map<BoardSegment, MutableStateHolder<BoardListState>> segStates = new ConcurrentHashMap<>();
    private final Map<BoardSegment, AtomicInteger> segSeq = new ConcurrentHashMap<>();
    private final MutableStateHolder<BoardSegment> _selSeg;
    public final StateHolder<BoardSegment> selectedSegment;
    private final MutableStateHolder<BoardListState> _single = new MutableStateHolder<>(BoardListState.initial());
    public final StateHolder<BoardListState> singleState = _single;
    private final MutableStateHolder<SectorBoardState> _sector = new MutableStateHolder<>(SectorBoardState.initial());
    public final StateHolder<SectorBoardState> sectorState = _sector;
    private final MutableStateHolder<IndexQuote> _idx = new MutableStateHolder<>(null);
    public final StateHolder<IndexQuote> indexSnapshot = _idx;

    @Inject public MarketBoardViewModel(MarketRepository repo, SavedStateHandle sh, PlayHmExecutors executors) {
        this.repo = repo; this.executors = executors;
        String mk = sh.get(MarketExtras.EXTRA_MODULE_KEY);
        this.module = MarketModule.fromKey(mk != null ? mk : MarketModule.CSI_ALL.key);
        this.sectorCode = sh.get(MarketExtras.EXTRA_SECTOR_CODE);
        this.sectorName = sh.get(MarketExtras.EXTRA_SECTOR_NAME);
        this.segments = module.segments();
        _selSeg = new MutableStateHolder<>(segments.isEmpty() ? BoardSegment.SH : segments.get(0));
        selectedSegment = _selSeg;
        if (!isSectorDetail() && module != MarketModule.BOARD) loadIndex();
        if (isSectorDetail()) loadConstituents(false, 1, true);
        else if (module == MarketModule.BOARD) loadSector(SectorKind.INDUSTRY, false);
        else if (hasSegments()) { for (BoardSegment s : segments) ensureSeg(s); }
        else loadSingle(false, 1, true);
    }
    public boolean isSectorDetail() { return sectorCode != null && !sectorCode.isBlank(); }
    @Nullable public String getSectorPageTitle() { return isSectorDetail() ? (sectorName != null ? sectorName : sectorCode) : null; }
    public boolean hasSegments() { return !segments.isEmpty(); }
    public MutableStateHolder<BoardListState> segmentState(@NonNull BoardSegment s) { return segStates.computeIfAbsent(s, k -> new MutableStateHolder<>(BoardListState.initial())); }
    public StateHolder<BoardListState> currentSegmentState() { return segmentState(_selSeg.getValue()); }

    private void loadIndex() {
        scope.submit(executors.io, () -> {
            AppResult<List<IndexQuote>> r = repo.getIndexQuotes(module.indexSecIds, false);
            if (r instanceof AppResult.Success<List<IndexQuote>> ok && !ok.data.isEmpty()) {
                IndexQuote pick = ok.data.get(0);
                for (IndexQuote q : ok.data) if (q.secId.equals(module.primaryIndexSecId)) { pick = q; break; }
                _idx.setValue(pick);
            }
        });
    }
    public void selectSegment(@NonNull BoardSegment s) { _selSeg.setValue(s); ensureSeg(s); }
    private void ensureSeg(BoardSegment s) { BoardListState st = segmentState(s).getValue(); if (st.rows.isEmpty() && !st.isLoading) loadSeg(s, false, 1, true); }
    public void refreshSegment(@NonNull BoardSegment s) { loadSeg(s, true, 1, true); }
    public void loadMoreSegment(@NonNull BoardSegment s) { BoardListState st = segmentState(s).getValue(); if (st.hasMore && !st.isLoadingMore && !st.isLoading) loadSeg(s, false, st.page + 1, true); }
    public void setSegmentSort(@NonNull BoardSegment s, @NonNull MarketSort sort) {
        MutableStateHolder<BoardListState> h = segmentState(s); BoardListState c = h.getValue();
        boolean desc = (c.sort == sort && !c.rows.isEmpty()) ? !c.desc : true;
        h.setValue(new BoardListState(c.rows, c.page, c.total, c.hasMore, c.isLoading, c.isLoadingMore, c.isRefreshing, c.error, sort, desc, c.loadedAtMillis));
        loadSeg(s, false, 1, false);
    }
    private void loadSeg(BoardSegment s, boolean force, int page, boolean keep) {
        MutableStateHolder<BoardListState> h = segmentState(s); int seq = segSeq.computeIfAbsent(s, k -> new AtomicInteger()).incrementAndGet();
        h.update(c -> new BoardListState(c.rows, c.page, c.total, c.hasMore, page==1, page>1, force, null, c.sort, c.desc, c.loadedAtMillis));
        scope.submit(executors.io, () -> {
            BoardListState c = h.getValue();
            AppResult<QuotePage> r = repo.getQuoteList(s.fs, c.sort, c.desc, page, PAGE_SIZE, force);
            if (segSeq.get(s).get() == seq) apply(h, r, page, keep);
        });
    }
    public void refreshConstituents() { loadConstituents(true, 1, true); }
    public void loadMoreConstituents() { BoardListState c = _single.getValue(); if (c.hasMore && !c.isLoadingMore && !c.isLoading) loadConstituents(false, c.page + 1, true); }
    public void setConstituentSort(@NonNull MarketSort sort) { flipSort(_single, sort); loadConstituents(false, 1, false); }
    private void loadConstituents(boolean force, int page, boolean keep) {
        if (sectorCode == null) return;
        _single.update(c -> new BoardListState(c.rows, c.page, c.total, c.hasMore, page==1, page>1, force, null, c.sort, c.desc, c.loadedAtMillis));
        scope.submit(executors.io, () -> apply(_single, repo.getSectorConstituents(sectorCode, _single.getValue().sort, page, PAGE_SIZE, force), page, keep));
    }
    public void refreshSingle() { loadSingle(true, 1, true); }
    public void loadMoreSingle() { BoardListState c = _single.getValue(); if (c.hasMore && !c.isLoadingMore && !c.isLoading) loadSingle(false, c.page + 1, true); }
    public void setSingleSort(@NonNull MarketSort sort) { flipSort(_single, sort); loadSingle(false, 1, false); }
    private void loadSingle(boolean force, int page, boolean keep) {
        String fs = module.listFs != null ? module.listFs : BoardSegment.SH.fs;
        _single.update(c -> new BoardListState(c.rows, c.page, c.total, c.hasMore, page==1, page>1, force, null, c.sort, c.desc, c.loadedAtMillis));
        scope.submit(executors.io, () -> { BoardListState c = _single.getValue(); apply(_single, repo.getQuoteList(fs, c.sort, c.desc, page, PAGE_SIZE, force), page, keep); });
    }
    private static void flipSort(MutableStateHolder<BoardListState> h, MarketSort sort) {
        h.update(c -> new BoardListState(c.rows, c.page, c.total, c.hasMore, c.isLoading, c.isLoadingMore, c.isRefreshing, c.error, sort, (c.sort == sort && !c.rows.isEmpty()) ? !c.desc : true, c.loadedAtMillis));
    }
    private static void apply(MutableStateHolder<BoardListState> h, AppResult<QuotePage> r, int page, boolean keep) {
        if (r instanceof AppResult.Success<QuotePage> ok) {
            h.update(c -> {
                List<QuoteRow> merged; if (page == 1 || !keep) merged = ok.data.rows; else { merged = new ArrayList<>(c.rows); merged.addAll(ok.data.rows); }
                return new BoardListState(merged, page, ok.data.total, ok.data.hasMore, false, false, false, null, c.sort, c.desc, System.currentTimeMillis());
            });
        } else if (r instanceof AppResult.Error<QuotePage> e) {
            h.update(c -> new BoardListState(c.rows, c.page, c.total, c.hasMore, false, false, false, page == 1 ? e.error : c.error, c.sort, c.desc, c.loadedAtMillis));
        }
    }
    public void selectSectorKind(@NonNull SectorKind k) {
        _sector.update(c -> new SectorBoardState(k, c.kind == k ? c.rows : List.of(), false, null));
        loadSector(k, false);
    }
    public void refreshSectors() { loadSector(_sector.getValue().kind, true); }
    private void loadSector(SectorKind k, boolean force) {
        SectorBoardState c = _sector.getValue(); if (!c.rows.isEmpty() && c.kind == k && !force) return;
        _sector.setValue(new SectorBoardState(k, c.rows, true, null));
        scope.submit(executors.io, () -> {
            AppResult<List<SectorRow>> r = repo.getSectors(k, MarketSort.CHANGE, true, force);
            if (r instanceof AppResult.Success<List<SectorRow>> ok) _sector.setValue(new SectorBoardState(k, ok.data, false, null));
            else if (r instanceof AppResult.Error<List<SectorRow>> e) _sector.update(x -> new SectorBoardState(x.kind, x.rows, false, e.error));
        });
    }
    public void retryModule() {
        if (isSectorDetail()) loadConstituents(true, 1, true);
        else if (module == MarketModule.BOARD) loadSector(_sector.getValue().kind, true);
        else if (hasSegments()) refreshSegment(_selSeg.getValue());
        else loadSingle(true, 1, true);
    }
    @Override protected void onCleared() { scope.cancelAll(); super.onCleared(); }
}

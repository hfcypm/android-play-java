package com.playhm.android.feature.market.detail;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.model.market.*;
import java.util.*;

public final class QuoteDetailUiState {
    @NonNull public final String secId, code, name;
    @Nullable public final QuoteSnapshot snapshot;
    public final boolean isSnapshotLoading, isChartLoading, depthLoading, isBoard, isInWatchlist;
    @Nullable public final Throwable snapshotError, chartError, depthError;
    @NonNull public final ChartMode chartMode;
    @NonNull public final KPeriod period;
    @NonNull public final Adjust adjust;
    @Nullable public final MinuteSeries minute;
    @Nullable public final CandleSeries candles;
    @Nullable public final OrderBook orderBook;
    @NonNull public final List<Tick> ticks;
    @Nullable public final FundFlow fundFlow;
    @NonNull public final List<BillboardEntry> billboards;
    @NonNull public final List<BlockTradeEntry> blockTrades;
    @Nullable public final MarginSeries margin;
    @NonNull public final List<SectorRow> sectors;
    @NonNull public final DetailTab selectedTab;
    @NonNull public final Set<DetailTab> loadedTabs;
    public final long lastTickRefreshAtMillis;

    public QuoteDetailUiState(Builder b) {
        secId=b.secId; code=b.code; name=b.name; snapshot=b.snapshot; isSnapshotLoading=b.isSnapshotLoading;
        snapshotError=b.snapshotError; chartMode=b.chartMode; period=b.period; adjust=b.adjust; minute=b.minute;
        candles=b.candles; isChartLoading=b.isChartLoading; chartError=b.chartError; orderBook=b.orderBook;
        ticks=b.ticks; fundFlow=b.fundFlow; billboards=b.billboards; blockTrades=b.blockTrades; margin=b.margin;
        sectors=b.sectors; selectedTab=b.selectedTab; depthLoading=b.depthLoading; depthError=b.depthError;
        loadedTabs=b.loadedTabs; lastTickRefreshAtMillis=b.lastTickRefreshAtMillis; isBoard=b.isBoard; isInWatchlist=b.isInWatchlist;
    }
    public Builder toBuilder() { return new Builder(this); }
    public static final class Builder {
        public String secId="", code="", name="";
        public QuoteSnapshot snapshot; public boolean isSnapshotLoading=true, isChartLoading, depthLoading, isBoard, isInWatchlist;
        public Throwable snapshotError, chartError, depthError;
        public ChartMode chartMode=ChartMode.MINUTE; public KPeriod period=KPeriod.DAY; public Adjust adjust=Adjust.PRE;
        public MinuteSeries minute; public CandleSeries candles; public OrderBook orderBook;
        public List<Tick> ticks=List.of(); public FundFlow fundFlow; public List<BillboardEntry> billboards=List.of();
        public List<BlockTradeEntry> blockTrades=List.of(); public MarginSeries margin; public List<SectorRow> sectors=List.of();
        public DetailTab selectedTab=DetailTab.CHART; public Set<DetailTab> loadedTabs=Set.of(); public long lastTickRefreshAtMillis;
        public Builder() { }
        Builder(QuoteDetailUiState s) {
            secId=s.secId; code=s.code; name=s.name; snapshot=s.snapshot; isSnapshotLoading=s.isSnapshotLoading; snapshotError=s.snapshotError;
            chartMode=s.chartMode; period=s.period; adjust=s.adjust; minute=s.minute; candles=s.candles; isChartLoading=s.isChartLoading;
            chartError=s.chartError; orderBook=s.orderBook; ticks=s.ticks; fundFlow=s.fundFlow; billboards=s.billboards; blockTrades=s.blockTrades;
            margin=s.margin; sectors=s.sectors; selectedTab=s.selectedTab; depthLoading=s.depthLoading; depthError=s.depthError;
            loadedTabs=s.loadedTabs; lastTickRefreshAtMillis=s.lastTickRefreshAtMillis; isBoard=s.isBoard; isInWatchlist=s.isInWatchlist;
        }
        public QuoteDetailUiState build() { return new QuoteDetailUiState(this); }
    }
}

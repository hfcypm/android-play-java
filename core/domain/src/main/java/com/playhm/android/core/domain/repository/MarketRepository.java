package com.playhm.android.core.domain.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.async.StateHolder;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.model.StockChartPeriod;
import com.playhm.android.core.model.StockIntradaySeries;
import com.playhm.android.core.model.StockKlineSeries;
import com.playhm.android.core.model.StockMarketBoard;
import com.playhm.android.core.model.StockQuoteDetail;
import com.playhm.android.core.model.StockSearchCandidate;
import com.playhm.android.core.model.WatchlistStockItem;
import com.playhm.android.core.model.WatchlistStockPage;
import com.playhm.android.core.model.market.Adjust;
import com.playhm.android.core.model.market.BillboardEntry;
import com.playhm.android.core.model.market.BlockTradeEntry;
import com.playhm.android.core.model.market.CandleSeries;
import com.playhm.android.core.model.market.FundFlow;
import com.playhm.android.core.model.market.IndexQuote;
import com.playhm.android.core.model.market.KPeriod;
import com.playhm.android.core.model.market.LimitPools;
import com.playhm.android.core.model.market.MarginSeries;
import com.playhm.android.core.model.market.MarketBreadth;
import com.playhm.android.core.model.market.MarketModule;
import com.playhm.android.core.model.market.MarketSort;
import com.playhm.android.core.model.market.MinuteSeries;
import com.playhm.android.core.model.market.OrderBook;
import com.playhm.android.core.model.market.QuotePage;
import com.playhm.android.core.model.market.QuoteSnapshot;
import com.playhm.android.core.model.market.SectorKind;
import com.playhm.android.core.model.market.SectorRow;
import com.playhm.android.core.model.market.Tick;
import java.util.List;
import java.util.Set;

public interface MarketRepository {
    @NonNull AppResult<QuotePage> getQuoteList(@NonNull String fs, @NonNull MarketSort sort, boolean desc, int page, int pageSize, boolean forceRefresh);
    @NonNull default AppResult<QuotePage> getQuoteList(@NonNull String fs, @NonNull MarketSort sort, boolean desc, int page) {
        return getQuoteList(fs, sort, desc, page, 100, false);
    }

    @NonNull AppResult<List<IndexQuote>> getIndexQuotes(@NonNull List<String> secIds, boolean forceRefresh);
    @NonNull default AppResult<List<IndexQuote>> getIndexQuotes(@NonNull List<String> secIds) {
        return getIndexQuotes(secIds, false);
    }

    @NonNull AppResult<QuoteSnapshot> getSnapshot(@NonNull String secId, boolean forceRefresh);
    @NonNull default AppResult<QuoteSnapshot> getSnapshot(@NonNull String secId) { return getSnapshot(secId, false); }

    @NonNull AppResult<OrderBook> getOrderBook(@NonNull String secId);

    @NonNull AppResult<MinuteSeries> getMinuteSeries(@NonNull String secId, int days, boolean forceRefresh);
    @NonNull default AppResult<MinuteSeries> getMinuteSeries(@NonNull String secId, int days) {
        return getMinuteSeries(secId, days, false);
    }

    @NonNull AppResult<CandleSeries> getCandles(@NonNull String secId, @NonNull KPeriod period, @NonNull Adjust adjust, int limit, boolean forceRefresh);
    @NonNull default AppResult<CandleSeries> getCandles(@NonNull String secId, @NonNull KPeriod period) {
        return getCandles(secId, period, Adjust.PRE, 320, false);
    }

    @NonNull AppResult<List<Tick>> getTicks(@NonNull String secId, int limit);
    @NonNull default AppResult<List<Tick>> getTicks(@NonNull String secId) { return getTicks(secId, 60); }

    @NonNull AppResult<FundFlow> getFundFlow(@NonNull String secId, boolean forceRefresh);
    @NonNull default AppResult<FundFlow> getFundFlow(@NonNull String secId) { return getFundFlow(secId, false); }

    @NonNull AppResult<MarketBreadth> getBreadth(@Nullable MarketModule module, boolean forceRefresh);
    @NonNull default AppResult<MarketBreadth> getBreadth(@Nullable MarketModule module) { return getBreadth(module, false); }

    @NonNull AppResult<LimitPools> getLimitPools(boolean forceRefresh);
    @NonNull default AppResult<LimitPools> getLimitPools() { return getLimitPools(false); }

    @NonNull AppResult<List<SectorRow>> getSectors(@NonNull SectorKind kind, @NonNull MarketSort sort, boolean desc, boolean forceRefresh);
    @NonNull default AppResult<List<SectorRow>> getSectors(@NonNull SectorKind kind) {
        return getSectors(kind, MarketSort.CHANGE, true, false);
    }

    @NonNull AppResult<QuotePage> getSectorConstituents(@NonNull String sectorCode, @NonNull MarketSort sort, int page, int pageSize, boolean forceRefresh);
    @NonNull default AppResult<QuotePage> getSectorConstituents(@NonNull String sectorCode, @NonNull MarketSort sort, int page) {
        return getSectorConstituents(sectorCode, sort, page, 100, false);
    }

    @NonNull AppResult<MarginSeries> getMargin(@NonNull String code, int days, boolean forceRefresh);
    @NonNull default AppResult<MarginSeries> getMargin(@NonNull String code) { return getMargin(code, 60, false); }

    @NonNull AppResult<List<BillboardEntry>> getBillboard(@NonNull String date, boolean forceRefresh);
    @NonNull default AppResult<List<BillboardEntry>> getBillboard(@NonNull String date) { return getBillboard(date, false); }

    @NonNull AppResult<List<BlockTradeEntry>> getBlockTrades(@Nullable String code, boolean forceRefresh);
    @NonNull default AppResult<List<BlockTradeEntry>> getBlockTrades(@Nullable String code) { return getBlockTrades(code, false); }

    @NonNull AppResult<List<SectorRow>> getStockSectors(@NonNull String secId, boolean forceRefresh);
    @NonNull default AppResult<List<SectorRow>> getStockSectors(@NonNull String secId) { return getStockSectors(secId, false); }

    @NonNull AppResult<List<StockSearchCandidate>> searchStocks(@NonNull String keyword);
    @NonNull AppResult<List<StockQuoteDetail>> getBatchQuotes(@NonNull List<String> symbols);
    @NonNull AppResult<StockQuoteDetail> getStockQuote(@NonNull String symbol);

    @NonNull AppResult<StockIntradaySeries> getIntradaySeries(@NonNull String symbol, int days);
    @NonNull default AppResult<StockIntradaySeries> getIntradaySeries(@NonNull String symbol) { return getIntradaySeries(symbol, 1); }

    @NonNull AppResult<StockKlineSeries> getKlineSeries(@NonNull String symbol, @NonNull StockChartPeriod period, int count);
    @NonNull default AppResult<StockKlineSeries> getKlineSeries(@NonNull String symbol, @NonNull StockChartPeriod period) {
        return getKlineSeries(symbol, period, 120);
    }

    @NonNull StateHolder<Set<String>> getWatchlistSymbols();
    @NonNull StateHolder<Integer> getWatchlistCount();
    @NonNull StateHolder<Boolean> observeIsInWatchlist(@NonNull String symbol);

    @NonNull AppResult<WatchlistStockPage> getWatchlistPage(int page, int pageSize, boolean refreshLiveQuotes);
    @NonNull default AppResult<WatchlistStockPage> getWatchlistPage(int page) {
        return getWatchlistPage(page, WatchlistStockItem.PAGE_SIZE, true);
    }

    void addToWatchlist(@NonNull String symbol, @NonNull String code, @NonNull String name,
                        @NonNull StockMarketBoard board, @Nullable Double price,
                        @Nullable Double change, @Nullable Double changePercent);
    void removeFromWatchlist(@NonNull String symbol);
    boolean toggleWatchlist(@NonNull String symbol, @NonNull String code, @NonNull String name,
                            @NonNull StockMarketBoard board, @Nullable Double price,
                            @Nullable Double change, @Nullable Double changePercent);
}

package com.playhm.android.core.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.reflect.TypeToken;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.clock.Clock;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.data.cache.PublicCacheCoordinator;
import com.playhm.android.core.data.market.*;
import com.playhm.android.core.data.market.source.EastMoneySource;
import com.playhm.android.core.data.market.source.TencentSource;
import com.playhm.android.core.database.dao.WatchlistStockDao;
import com.playhm.android.core.database.entity.WatchlistStockEntity;
import com.playhm.android.core.domain.repository.MarketRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.model.market.*;
import com.playhm.android.core.network.client.StockMarketNetworkDataSource;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class DefaultMarketRepository implements MarketRepository {
    public static final long LIST_TTL_MS = 10_000L;
    public static final long LIST_CLOSED_TTL_MS = 5 * 60_000L;
    public static final long SNAPSHOT_TTL_MS = 5_000L;
    public static final long MINUTE_TTL_MS = 15_000L;
    public static final long KLINE_TTL_MS = 5 * 60_000L;
    public static final long KLINE_MINUTE_TTL_MS = 60_000L;
    public static final long FUND_FLOW_TTL_MS = 60_000L;
    public static final long BREADTH_TTL_MS = 30_000L;
    public static final long SECTOR_TTL_MS = 30_000L;
    public static final long T1_TTL_MS = 10 * 60_000L;
    public static final int LOCAL_BREADTH_PAGES = 5;

    private static final Type INDEX_LIST_TYPE = new TypeToken<List<IndexQuote>>() { }.getType();
    private static final Type SECTOR_LIST_TYPE = new TypeToken<List<SectorRow>>() { }.getType();
    private static final Type BILLBOARD_LIST_TYPE = new TypeToken<List<BillboardEntry>>() { }.getType();
    private static final Type BLOCK_LIST_TYPE = new TypeToken<List<BlockTradeEntry>>() { }.getType();

    private final EastMoneySource eastMoney;
    private final TencentSource tencent;
    private final MarketSourceRouter router;
    private final PublicCacheCoordinator cache;
    private final WatchlistStockDao watchlistDao;
    private final StockMarketNetworkDataSource searchSource;
    private final Clock clock;
    private final MutableStateHolder<Set<String>> watchlistSymbolsState = new MutableStateHolder<>(Collections.emptySet());
    private final MutableStateHolder<Integer> watchlistCountState = new MutableStateHolder<>(0);
    private final Map<String, MutableStateHolder<Boolean>> symbolStates = new ConcurrentHashMap<>();
    private long lastAssignedTimestamp = 0L;

    @Inject
    public DefaultMarketRepository(@NonNull EastMoneySource eastMoney, @NonNull TencentSource tencent,
                                   @NonNull MarketSourceRouter router, @NonNull PublicCacheCoordinator cache,
                                   @NonNull WatchlistStockDao watchlistDao, @NonNull StockMarketNetworkDataSource searchSource,
                                   @NonNull Clock clock, @NonNull PlayHmExecutors executors) {
        this.eastMoney = eastMoney; this.tencent = tencent; this.router = router;
        this.cache = cache; this.watchlistDao = watchlistDao; this.searchSource = searchSource; this.clock = clock;
        executors.io.execute(this::refreshWatchlistState);
    }

    private void refreshWatchlistState() {
        List<String> syms = watchlistDao.getWatchlistSymbols();
        Set<String> set = new LinkedHashSet<>(syms);
        watchlistSymbolsState.setValue(set);
        watchlistCountState.setValue(set.size());
        for (Map.Entry<String, MutableStateHolder<Boolean>> e : symbolStates.entrySet()) {
            e.getValue().setValue(set.contains(e.getKey()));
        }
    }

    @NonNull @Override
    public AppResult<QuotePage> getQuoteList(@NonNull String fs, @NonNull MarketSort sort, boolean desc, int page, int pageSize, boolean forceRefresh) {
        String key = "market:list:" + fs + ":" + sort.fid + ":" + (desc ? 1 : 0) + ":" + page + ":" + pageSize;
        return cache.fetchCached(key, "market:list", listTtl(), forceRefresh, QuotePage.class,
            () -> route(MarketCapability.QUOTE_LIST, () -> eastMoney.quoteList(fs, sort, desc, page, pageSize), null), x -> x);
    }

    @NonNull @Override
    public AppResult<List<IndexQuote>> getIndexQuotes(@NonNull List<String> secIds, boolean forceRefresh) {
        if (secIds.isEmpty()) return new AppResult.Success<>(Collections.emptyList());
        String key = "market:index:" + String.join("|", secIds);
        return cache.fetchCached(key, "market:index", listTtl(), forceRefresh, INDEX_LIST_TYPE,
            () -> route(MarketCapability.INDEX_SNAPSHOT, () -> eastMoney.indexSnapshots(secIds), () -> {
                List<String> codes = new ArrayList<>();
                for (String id : secIds) codes.add(afterDot(id));
                List<IndexQuote> out = new ArrayList<>();
                for (QuoteSnapshot s : tencent.snapshots(codes)) {
                    String matched = s.secId;
                    for (String id : secIds) if (id.endsWith("." + s.code)) { matched = id; break; }
                    out.add(new IndexQuote(matched, s.name, s.price, s.changePct, s.changeAmount, s.amountYuan));
                }
                return out;
            }), x -> x);
    }

    @NonNull @Override
    public AppResult<QuoteSnapshot> getSnapshot(@NonNull String secId, boolean forceRefresh) {
        String code = afterDot(secId);
        AppResult<QuoteSnapshot> cached = cache.fetchCached("market:snapshot:" + secId, "market:snapshot", SNAPSHOT_TTL_MS,
            forceRefresh, QuoteSnapshot.class, () -> {
                boolean isBoard = isBoardSecId(secId);
                return route(MarketCapability.QUOTE_SNAPSHOT,
                    () -> isBoard ? eastMoney.sectorSnapshot(secId, "") : eastMoney.stockSnapshot(secId, ""),
                    () -> { if (isBoard) throw WanError.parse("腾讯无板块快照"); return tencent.snapshot(code); });
            }, x -> x);
        return cached.map(snap -> {
            if ((snap.limitUp != null && snap.limitDown != null) || isBoardSecId(secId)) return snap;
            int lp = limitPctOf(code);
            return new QuoteSnapshot(snap.secId, snap.code, snap.name, snap.price, snap.prevClose, snap.open,
                snap.high, snap.low, snap.changeAmount, snap.changePct, snap.volumeHand, snap.amountYuan,
                snap.turnoverPct, snap.amplitudePct, snap.volumeRatio, snap.peTtm, snap.pb,
                snap.totalMarketCapYuan, snap.floatMarketCapYuan,
                snap.limitUp != null ? snap.limitUp : MarketFormat.limitPrice(snap.prevClose, lp, true),
                snap.limitDown != null ? snap.limitDown : MarketFormat.limitPrice(snap.prevClose, lp, false),
                snap.updatedAtMillis);
        });
    }

    @NonNull @Override
    public AppResult<OrderBook> getOrderBook(@NonNull String secId) {
        return AppResult.runWanCatching(() -> route(MarketCapability.ORDER_BOOK, () -> eastMoney.orderBook(secId), null));
    }

    @NonNull @Override
    public AppResult<List<Tick>> getTicks(@NonNull String secId, int limit) {
        String code = afterDot(secId);
        return AppResult.runWanCatching(() -> route(MarketCapability.TICKS, () -> eastMoney.ticks(secId, limit),
            () -> tencent.ticks(code, limit)));
    }

    @NonNull @Override
    public AppResult<MinuteSeries> getMinuteSeries(@NonNull String secId, int days, boolean forceRefresh) {
        return cache.fetchCached("market:minute:" + secId + ":" + days, "market:minute", MINUTE_TTL_MS,
            forceRefresh, MinuteSeries.class, () -> {
                MarketSourceRouter.Supplier<MinuteSeries> fb = isBoardSecId(secId) ? null : () -> tencent.minute(afterDot(secId), "");
                return route(MarketCapability.MINUTE, () -> eastMoney.minuteSeries(secId, days, ""), fb);
            }, x -> x);
    }

    @NonNull @Override
    public AppResult<CandleSeries> getCandles(@NonNull String secId, @NonNull KPeriod period, @NonNull Adjust adjust, int limit, boolean forceRefresh) {
        String code = afterDot(secId);
        return cache.fetchCached("market:kline:" + secId + ":" + period.klt + ":" + adjust.fqt + ":" + limit,
            "market:kline", period.isMinute() ? KLINE_MINUTE_TTL_MS : KLINE_TTL_MS, forceRefresh, CandleSeries.class, () -> {
                MarketSourceRouter.Supplier<CandleSeries> fb = TencentSource.supports(code)
                    ? () -> tencent.candles(code, period, adjust, limit) : null;
                return route(MarketCapability.KLINE, () -> eastMoney.candles(secId, period, adjust, limit), fb);
            }, x -> x);
    }

    @NonNull @Override
    public AppResult<FundFlow> getFundFlow(@NonNull String secId, boolean forceRefresh) {
        return cache.fetchCached("market:fflow:" + secId, "market:fflow", FUND_FLOW_TTL_MS, forceRefresh, FundFlow.class,
            () -> route(MarketCapability.FUND_FLOW, () -> eastMoney.fundFlow(secId), null), x -> x);
    }

    @NonNull @Override
    public AppResult<MarketBreadth> getBreadth(@Nullable MarketModule module, boolean forceRefresh) {
        AppResult<MarketBreadth> r = cache.fetchCached("market:breadth", "market:breadth", BREADTH_TTL_MS, forceRefresh, MarketBreadth.class,
            () -> route(MarketCapability.BREADTH, eastMoney::breadth, () -> localBreadth(module != null ? module : MarketModule.CSI_ALL)), x -> x);
        return r.map(b -> {
            AppResult<LimitPools> pools = getLimitPools(false);
            if (!(pools instanceof AppResult.Success<LimitPools> s)) return b;
            StreakLadder ladder = StreakLadder.of(s.data.limitUp);
            return new MarketBreadth(b.buckets, b.upCount, b.downCount, b.flatCount,
                s.data.limitUp.size(), s.data.limitDown.size(), s.data.broken.size(),
                ladder.getMaxBoards(), ladder.getMaxBoardsName(), b.local, ladder);
        });
    }

    private MarketBreadth localBreadth(MarketModule module) throws WanError {
        List<QuoteRow> rows = new ArrayList<>();
        for (BoardSegment seg : BoardSegment.values()) {
            for (int p = 1; p <= LOCAL_BREADTH_PAGES; p++) {
                try { rows.addAll(eastMoney.quoteList(seg.fs, MarketSort.CHANGE, true, p, 100).rows); }
                catch (Exception ignored) { }
            }
        }
        if (rows.isEmpty()) throw WanError.network("涨跌分布本地聚合无数据");
        return aggregateBreadth(rows, module.limitPct);
    }

    @NonNull @Override
    public AppResult<LimitPools> getLimitPools(boolean forceRefresh) {
        return cache.fetchCached("market:limitpools", "market:limitpool", BREADTH_TTL_MS, forceRefresh, LimitPools.class,
            () -> route(MarketCapability.LIMIT_POOL, eastMoney::limitPools, null), x -> x);
    }

    @NonNull @Override
    public AppResult<List<SectorRow>> getSectors(@NonNull SectorKind kind, @NonNull MarketSort sort, boolean desc, boolean forceRefresh) {
        String key = "market:sectors:" + kind.name() + ":" + sort.fid + ":" + (desc ? 1 : 0);
        return cache.fetchCached(key, "market:sector", SECTOR_TTL_MS, forceRefresh, SECTOR_LIST_TYPE,
            () -> route(MarketCapability.SECTOR_LIST, () -> eastMoney.sectors(kind.fs, sort, desc, 200), null), x -> x);
    }

    @NonNull @Override
    public AppResult<QuotePage> getSectorConstituents(@NonNull String sectorCode, @NonNull MarketSort sort, int page, int pageSize, boolean forceRefresh) {
        return cache.fetchCached("market:sector-stocks:" + sectorCode + ":" + sort.fid + ":" + page,
            "market:sector-stocks:" + sectorCode, listTtl(), forceRefresh, QuotePage.class,
            () -> route(MarketCapability.SECTOR_DETAIL, () -> eastMoney.quoteList("b:" + sectorCode + " f:!50", sort, true, page, pageSize), null), x -> x);
    }

    @NonNull @Override
    public AppResult<List<SectorRow>> getStockSectors(@NonNull String secId, boolean forceRefresh) {
        return cache.fetchCached("market:stock-sectors:" + secId, "market:stock-sectors", SECTOR_TTL_MS, forceRefresh, SECTOR_LIST_TYPE,
            () -> route(MarketCapability.SECTOR_DETAIL, () -> eastMoney.stockSectors(secId), null), x -> x);
    }

    @NonNull @Override
    public AppResult<MarginSeries> getMargin(@NonNull String code, int days, boolean forceRefresh) {
        return cache.fetchCached("market:margin:" + code + ":" + days, "market:margin", T1_TTL_MS, forceRefresh, MarginSeries.class,
            () -> route(MarketCapability.MARGIN, () -> eastMoney.marginSeries(code, days), null), x -> x);
    }

    @NonNull @Override
    public AppResult<List<BillboardEntry>> getBillboard(@NonNull String date, boolean forceRefresh) {
        return cache.fetchCached("market:billboard:" + date, "market:billboard", T1_TTL_MS, forceRefresh, BILLBOARD_LIST_TYPE,
            () -> route(MarketCapability.BILLBOARD, () -> eastMoney.billboards(date), null), x -> x);
    }

    @NonNull @Override
    public AppResult<List<BlockTradeEntry>> getBlockTrades(@Nullable String code, boolean forceRefresh) {
        return cache.fetchCached("market:blocktrade:" + (code != null ? code : "all"), "market:blocktrade", T1_TTL_MS, forceRefresh, BLOCK_LIST_TYPE,
            () -> route(MarketCapability.BILLBOARD, () -> eastMoney.blockTrades(code, 30), null), x -> x);
    }

    @NonNull @Override public AppResult<List<StockSearchCandidate>> searchStocks(@NonNull String keyword) {
        return AppResult.runWanCatching(() -> searchSource.searchStocks(keyword));
    }
    @NonNull @Override public AppResult<List<StockQuoteDetail>> getBatchQuotes(@NonNull List<String> symbols) {
        return AppResult.runWanCatching(() -> searchSource.fetchBatchQuotes(symbols));
    }
    @NonNull @Override public AppResult<StockQuoteDetail> getStockQuote(@NonNull String symbol) {
        return AppResult.runWanCatching(() -> searchSource.fetchStockQuote(symbol));
    }
    @NonNull @Override public AppResult<StockIntradaySeries> getIntradaySeries(@NonNull String symbol, int days) {
        return AppResult.runWanCatching(() -> searchSource.fetchIntradaySeries(symbol, days));
    }
    @NonNull @Override public AppResult<StockKlineSeries> getKlineSeries(@NonNull String symbol, @NonNull StockChartPeriod period, int count) {
        return AppResult.runWanCatching(() -> searchSource.fetchKlineSeries(symbol, period, count));
    }

    @NonNull @Override public StateHolder<Set<String>> getWatchlistSymbols() { return watchlistSymbolsState; }
    @NonNull @Override public StateHolder<Integer> getWatchlistCount() { return watchlistCountState; }
    @NonNull @Override public StateHolder<Boolean> observeIsInWatchlist(@NonNull String symbol) {
        String key = normalizeKey(symbol);
        return symbolStates.computeIfAbsent(key, k -> new MutableStateHolder<>(watchlistSymbolsState.getValue().contains(k)));
    }

    @NonNull @Override
    public AppResult<WatchlistStockPage> getWatchlistPage(int page, int pageSize, boolean refreshLiveQuotes) {
        return AppResult.runWanCatching(() -> {
            int safePage = Math.max(1, page), safeSize = Math.max(1, Math.min(100, pageSize));
            int offset = (safePage - 1) * safeSize;
            int total = watchlistDao.getCount();
            List<WatchlistStockEntity> entities = watchlistDao.getWatchlistPage(safeSize, offset);
            if (entities.isEmpty()) return new WatchlistStockPage(Collections.emptyList(), safePage, safeSize, total, false);
            Map<String, StockQuoteDetail> liveMap = new HashMap<>();
            if (refreshLiveQuotes) {
                try {
                    List<String> syms = new ArrayList<>();
                    for (WatchlistStockEntity e : entities) syms.add(e.symbol);
                    for (StockQuoteDetail q : searchSource.fetchBatchQuotes(syms)) liveMap.put(q.symbol.toLowerCase(Locale.ROOT), q);
                } catch (Exception ignored) { }
            }
            List<WatchlistStockItem> out = new ArrayList<>();
            for (WatchlistStockEntity e : entities) {
                WatchlistStockItem base = e.asExternalModel();
                StockQuoteDetail live = liveMap.get(e.symbol.toLowerCase(Locale.ROOT));
                if (live != null) {
                    watchlistDao.updateQuoteSnapshot(e.symbol, live.name, live.board.name(), live.price, live.change, live.changePercent);
                    out.add(new WatchlistStockItem(base.symbol, base.code, live.name.isBlank() ? base.name : live.name,
                        live.board, live.price, live.change, live.changePercent, base.addedAt));
                } else {
                    out.add(base);
                }
            }
            return new WatchlistStockPage(out, safePage, safeSize, total, offset + out.size() < total);
        });
    }

    @Override
    public void addToWatchlist(@NonNull String symbol, @NonNull String code, @NonNull String name, @NonNull StockMarketBoard board,
                               @Nullable Double price, @Nullable Double change, @Nullable Double changePercent) {
        String norm = normalizeKey(symbol);
        if (norm.isBlank()) return;
        String cleanCode = code.trim().isBlank() && norm.length() > 2 ? norm.substring(2) : code.trim();
        WatchlistStockEntity ex = watchlistDao.getBySymbol(norm);
        watchlistDao.upsert(new WatchlistStockEntity(norm, cleanCode,
            !name.trim().isBlank() ? name.trim() : (ex != null ? ex.name : cleanCode),
            board.name(), price != null ? price : (ex != null ? ex.lastPrice : null),
            change != null ? change : (ex != null ? ex.lastChange : null),
            changePercent != null ? changePercent : (ex != null ? ex.lastChangePercent : null),
            nextMonotonicTimestamp()));
        refreshWatchlistState();
    }

    @Override
    public void removeFromWatchlist(@NonNull String symbol) {
        String norm = normalizeKey(symbol);
        if (norm.isBlank()) return;
        watchlistDao.deleteBySymbol(norm);
        refreshWatchlistState();
    }

    @Override
    public boolean toggleWatchlist(@NonNull String symbol, @NonNull String code, @NonNull String name, @NonNull StockMarketBoard board,
                                   @Nullable Double price, @Nullable Double change, @Nullable Double changePercent) {
        String norm = normalizeKey(symbol);
        if (norm.isBlank()) return false;
        if (watchlistDao.isInWatchlist(norm)) {
            watchlistDao.deleteBySymbol(norm);
            refreshWatchlistState();
            return false;
        }
        addToWatchlist(norm, code, name, board, price, change, changePercent);
        return true;
    }

    private synchronized long nextMonotonicTimestamp() {
        long now = clock.nowMillis();
        lastAssignedTimestamp = now <= lastAssignedTimestamp ? lastAssignedTimestamp + 1L : now;
        return lastAssignedTimestamp;
    }

    private <T> T route(MarketCapability cap, MarketSourceRouter.Supplier<T> primary,
                        @Nullable MarketSourceRouter.Supplier<T> fallback) throws WanError {
        AppResult<SourceCall<T>> r = router.route(cap, primary, fallback);
        if (r instanceof AppResult.Success<SourceCall<T>> s) return s.data.value;
        throw ((AppResult.Error<?>) r).error;
    }

    private static long listTtl() { return TradingCalendar.isContinuousTrading() ? LIST_TTL_MS : LIST_CLOSED_TTL_MS; }
    private static String afterDot(String s) { int d = s.indexOf('.'); return d >= 0 ? s.substring(d + 1) : s; }
    private static boolean isBoardSecId(String s) { return s.startsWith("90.") || afterDot(s).startsWith("BK"); }
    private static int limitPctOf(String code) {
        if (code.startsWith("688") || code.startsWith("689") || code.startsWith("300") || code.startsWith("301")) return 20;
        if (code.startsWith("8") || code.startsWith("92") || code.startsWith("4")) return 30;
        return 10;
    }
    private static String normalizeKey(String raw) { return raw.trim().toLowerCase(Locale.ROOT); }

    @NonNull
    public static MarketBreadth aggregateBreadth(@NonNull List<QuoteRow> rows, int limitPct) {
        List<QuoteRow> priced = new ArrayList<>();
        for (QuoteRow r : rows) if (r.price != null && r.changePct != null) priced.add(r);
        List<BreadthBucket> buckets = new ArrayList<>();
        for (int pct = -limitPct; pct <= limitPct; pct++) {
            int c = 0;
            for (QuoteRow r : priced) if (bucketOf(r.changePct) == pct) c++;
            buckets.add(new BreadthBucket(pct, c));
        }
        int up = 0, down = 0, lu = 0, ld = 0;
        for (QuoteRow r : priced) {
            double p = r.changePct;
            if (p > 0.0) up++; else if (p < 0.0) down++;
            int b = bucketOf(p);
            if (b == limitPct) lu++;
            if (b == -limitPct) ld++;
        }
        return new MarketBreadth(buckets, up, down, priced.size() - up - down, lu, ld, 0, 0, null, true, new StreakLadder());
    }

    public static int bucketOf(double pct) {
        int r = (int) Math.round(pct);
        return Math.max(-30, Math.min(30, r));
    }
}

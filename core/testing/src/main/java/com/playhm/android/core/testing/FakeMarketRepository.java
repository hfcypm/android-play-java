package com.playhm.android.core.testing;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.playhm.android.core.common.async.*;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.common.result.AppResult;
import com.playhm.android.core.domain.repository.MarketRepository;
import com.playhm.android.core.model.*;
import com.playhm.android.core.model.market.*;
import java.util.*;
import java.util.function.BooleanSupplier;

public final class FakeMarketRepository implements MarketRepository {
    private final int totalPerSegment;
    private final BooleanSupplier failNext;
    private final Map<String, Integer> snapshotReads = new HashMap<>();
    private final LinkedHashMap<String, WatchlistStockItem> watchlist = new LinkedHashMap<>();
    private final MutableStateHolder<Set<String>> watchlistSymbols = new MutableStateHolder<>(Collections.emptySet());
    private final MutableStateHolder<Integer> watchlistCount = new MutableStateHolder<>(0);
    private final Map<String, MutableStateHolder<Boolean>> itemStates = new HashMap<>();
    public int listCalls = 0;

    private final List<StockSearchCandidate> catalog = List.of(
        new StockSearchCandidate("sh600519", "600519", "贵州茅台", "GZMT", StockMarketBoard.SH_MAIN, 1528.0, 33.0, 2.21),
        new StockSearchCandidate("sz002594", "002594", "比亚迪", "BYD", StockMarketBoard.SZ_MAIN, 286.5, 8.3, 2.98),
        new StockSearchCandidate("sz300750", "300750", "宁德时代", "NDSD", StockMarketBoard.SZ_CHINEXT, 245.8, -3.3, -1.33),
        new StockSearchCandidate("sh688981", "688981", "中芯国际", "ZXGJ", StockMarketBoard.SH_STAR, 92.6, 3.2, 3.58),
        new StockSearchCandidate("sz000001", "000001", "平安银行", "PAYH", StockMarketBoard.SZ_MAIN, 11.68, 0.16, 1.39)
    );

    public FakeMarketRepository() { this(240, () -> false); }
    public FakeMarketRepository(int totalPerSegment, @NonNull BooleanSupplier failNext) {
        this.totalPerSegment = totalPerSegment; this.failNext = failNext;
    }

    private void syncWatchlist() {
        List<String> keys = new ArrayList<>(watchlist.keySet());
        Collections.reverse(keys);
        Set<String> set = new LinkedHashSet<>(keys);
        watchlistSymbols.setValue(set);
        watchlistCount.setValue(set.size());
        for (Map.Entry<String, MutableStateHolder<Boolean>> e : itemStates.entrySet()) e.getValue().setValue(set.contains(e.getKey()));
    }

    @NonNull @Override public AppResult<QuotePage> getQuoteList(@NonNull String fs, @NonNull MarketSort sort, boolean desc, int page, int pageSize, boolean f) {
        listCalls++;
        if (failNext.getAsBoolean()) return new AppResult.Error<>(WanError.network("fake failure"));
        List<QuoteRow> all = new ArrayList<>();
        for (int i = 1; i <= totalPerSegment; i++) all.add(fakeRow(i));
        all.sort(Comparator.comparingDouble(r -> (desc ? -1 : 1) * (r.changePct != null ? r.changePct : 0.0)));
        int from = Math.max(0, (page - 1) * pageSize);
        List<QuoteRow> slice = from < all.size() ? all.subList(from, Math.min(all.size(), from + pageSize)) : Collections.emptyList();
        return new AppResult.Success<>(new QuotePage(new ArrayList<>(slice), totalPerSegment, page, pageSize, page * pageSize < totalPerSegment));
    }

    @NonNull @Override public AppResult<List<IndexQuote>> getIndexQuotes(@NonNull List<String> secIds, boolean f) {
        String[] names = { "上证指数", "深证成指", "创业板指", "科创50", "北证50" };
        List<IndexQuote> out = new ArrayList<>();
        for (int i = 0; i < secIds.size(); i++) {
            out.add(new IndexQuote(secIds.get(i), i < names.length ? names[i] : "指数" + i, 3300.0 + i * 120.0, 0.85 - i * 0.42, 28.1 - i * 6.0, 5.2e11));
        }
        return new AppResult.Success<>(out);
    }

    @NonNull @Override public AppResult<QuoteSnapshot> getSnapshot(@NonNull String secId, boolean f) {
        int reads = snapshotReads.merge(secId, 1, Integer::sum);
        String code = secId.contains(".") ? secId.substring(secId.indexOf('.') + 1) : secId;
        double base = 1682.0 + reads * 0.5;
        return new AppResult.Success<>(new QuoteSnapshot(secId, code, "贵州茅台", base, 1670.0, 1675.0, base + 6, base - 8,
            base - 1670.0, (base - 1670.0) / 1670.0 * 100, 28_000L, 4.7e9, 0.36, 1.2, 1.05, 31.4, 9.8, 2.1e12, 2.1e12, 1837.0, 1503.0, 1_700_000_000_000L + reads * 1000L));
    }

    @NonNull @Override public AppResult<OrderBook> getOrderBook(@NonNull String secId) {
        String[] cn = { "一", "二", "三", "四", "五" };
        List<OrderBookLevel> asks = new ArrayList<>(), bids = new ArrayList<>();
        for (int i = 5; i >= 1; i--) asks.add(new OrderBookLevel("卖" + cn[i - 1], 1682.0 + i * 0.1, 120L * i));
        for (int i = 1; i <= 5; i++) bids.add(new OrderBookLevel("买" + cn[i - 1], 1682.0 - i * 0.1, 150L * i));
        return new AppResult.Success<>(new OrderBook(asks, bids, 12_345L, 23_456L));
    }

    @NonNull @Override public AppResult<MinuteSeries> getMinuteSeries(@NonNull String secId, int days, boolean f) {
        List<MinutePoint> pts = new ArrayList<>();
        for (int i = 0; i < 240; i++) {
            int m = 9 * 60 + 30 + i + (i >= 120 ? 90 : 0);
            pts.add(new MinutePoint(String.format(Locale.US, "%02d:%02d", m / 60, m % 60), 1682.0 + Math.sin(i / 18.0) * 9, 1682.0 + i * 0.01, 200L + (i % 40) * 37L));
        }
        return new AppResult.Success<>(new MinuteSeries(secId, "贵州茅台", 1670.0, pts, days));
    }

    @NonNull @Override public AppResult<CandleSeries> getCandles(@NonNull String secId, @NonNull KPeriod period, @NonNull Adjust adjust, int limit, boolean f) {
        List<Candle> out = new ArrayList<>();
        int n = Math.min(limit, 240);
        for (int i = 0; i < n; i++) {
            double c = 1600.0 + Math.sin(i / 12.0) * 90 + i;
            out.add(new Candle(String.format(Locale.US, "2024-%02d-%02d", 1 + i / 28, 1 + i % 28), c - 6, c, c + 11, c - 13, 30_000L + (i % 17) * 2100L, c * 3e6, 0.8 - (i % 5) * 0.4, 1.2));
        }
        return new AppResult.Success<>(new CandleSeries(secId, period, adjust, out));
    }

    @NonNull @Override public AppResult<List<Tick>> getTicks(@NonNull String secId, int limit) {
        List<Tick> out = new ArrayList<>();
        for (int i = 0; i < Math.min(limit, 60); i++) {
            out.add(new Tick(String.format(Locale.US, "14:%02d:%02d", 30 + i / 60, i % 60), 1682.0 + (i % 7) * 0.05, 12L + i % 30,
                i % 3 == 0 ? TickSide.BUY : (i % 3 == 1 ? TickSide.SELL : TickSide.NEUTRAL), 1682.0 * (12 + i % 30) * 100));
        }
        return new AppResult.Success<>(out);
    }

    @NonNull @Override public AppResult<FundFlow> getFundFlow(@NonNull String secId, boolean f) {
        return new AppResult.Success<>(new FundFlow(3.42e8, 1.21e8, 2.21e8, -0.86e8, -2.56e8, 6.4, 2.3, 4.1, -1.6, -4.8, 9.8e8, -2.1e8));
    }

    @NonNull @Override public AppResult<MarketBreadth> getBreadth(@Nullable MarketModule module, boolean f) {
        List<QuoteRow> rows = new ArrayList<>();
        for (int i = 1; i <= 300; i++) rows.add(fakeRow(i));
        return new AppResult.Success<>(PlayHmTestFixtures.aggregateBreadth(rows, module != null ? module.limitPct : 10));
    }

    @NonNull @Override public AppResult<LimitPools> getLimitPools(boolean f) {
        return new AppResult.Success<>(new LimitPools(
            List.of(new LimitUpItem("600519", "贵州茅台", 1682.0, 10.0, 3, "白酒", "09:31", 0), new LimitUpItem("300750", "宁德时代", 218.4, 20.0, 2, "电池", "09:35", 1)),
            List.of(new LimitUpItem("000001", "平安银行", 9.98, -10.0, 0, "银行", "10:12", 0)),
            List.of(new LimitUpItem("601318", "中国平安", 47.2, 6.2, 1, "保险", "10:20", 2))
        ));
    }

    @NonNull @Override public AppResult<List<SectorRow>> getSectors(@NonNull SectorKind kind, @NonNull MarketSort sort, boolean desc, boolean f) {
        List<SectorRow> out = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            out.add(new SectorRow(String.format(Locale.US, "90.BK%04d", 1000 + i), String.format(Locale.US, "BK%04d", 1000 + i),
                kind.titleZh + i, 3.2 - i * 0.35, 1.2e10 - i * 3.4e8, 40 - i, 10 + i, "龙头" + i, 9.9 - i * 0.2, 3.4e8 - i * 1e7, 2.1, "落后" + i, -4.2 + i * 0.1));
        }
        return new AppResult.Success<>(out);
    }

    @NonNull @Override public AppResult<QuotePage> getSectorConstituents(@NonNull String code, @NonNull MarketSort sort, int page, int pageSize, boolean f) {
        return getQuoteList("b:" + code, sort, true, page, pageSize, f);
    }

    @NonNull @Override public AppResult<MarginSeries> getMargin(@NonNull String code, int days, boolean f) {
        List<MarginDay> out = new ArrayList<>();
        for (int i = 0; i < Math.min(days, 30); i++) {
            out.add(new MarginDay(String.format(Locale.US, "2024-11-%02d", 30 - i), 1.2e10 + i * 1e8, 3.4e9, 3.1e9, 2.2e8, 1.22e10 + i * 1e8));
        }
        return new AppResult.Success<>(new MarginSeries(code, out));
    }

    @NonNull @Override public AppResult<List<BillboardEntry>> getBillboard(@NonNull String date, boolean f) {
        List<BillboardEntry> out = new ArrayList<>();
        for (int i = 1; i <= 8; i++) out.add(new BillboardEntry("60051" + i, "上榜股" + i, date.isBlank() ? "2024-12-05" : date, 20.0 + i, 10.0, 8.2e7 - i * 6e6, 2.1e8, 1.3e8, 3.4e8, "日涨幅偏离值达 7%"));
        return new AppResult.Success<>(out);
    }

    @NonNull @Override public AppResult<List<BlockTradeEntry>> getBlockTrades(@Nullable String code, boolean f) {
        List<BlockTradeEntry> out = new ArrayList<>();
        for (int i = 1; i <= 5; i++) out.add(new BlockTradeEntry(code != null ? code : "60051" + i, "大宗股" + i, "2024-12-05", 18.2 - i * 0.1, -3.2 + i * 0.4, 12_000L * i, 2.1e7 * i));
        return new AppResult.Success<>(out);
    }

    @NonNull @Override public AppResult<List<SectorRow>> getStockSectors(@NonNull String secId, boolean f) { return getSectors(SectorKind.INDUSTRY, MarketSort.CHANGE, true, f); }

    @NonNull @Override public AppResult<List<StockSearchCandidate>> searchStocks(@NonNull String keyword) {
        if (failNext.getAsBoolean()) return new AppResult.Error<>(WanError.network("fake failure"));
        String q = keyword.trim().toLowerCase(Locale.ROOT);
        if (q.isEmpty()) return new AppResult.Success<>(Collections.emptyList());
        List<StockSearchCandidate> out = new ArrayList<>();
        for (StockSearchCandidate c : catalog) {
            if (c.code.contains(q) || c.symbol.contains(q) || c.name.contains(keyword.trim()) || c.pinyin.toLowerCase(Locale.ROOT).startsWith(q)) out.add(c);
        }
        return new AppResult.Success<>(out);
    }

    @NonNull @Override public AppResult<List<StockQuoteDetail>> getBatchQuotes(@NonNull List<String> symbols) {
        if (failNext.getAsBoolean()) return new AppResult.Error<>(WanError.network("fake failure"));
        List<StockQuoteDetail> out = new ArrayList<>();
        for (String s : symbols) { StockQuoteDetail q = fakeQuote(s); if (q != null) out.add(q); }
        return new AppResult.Success<>(out);
    }

    @NonNull @Override public AppResult<StockQuoteDetail> getStockQuote(@NonNull String symbol) {
        if (failNext.getAsBoolean()) return new AppResult.Error<>(WanError.network("fake failure"));
        StockQuoteDetail q = fakeQuote(symbol.toLowerCase(Locale.ROOT));
        return q != null ? new AppResult.Success<>(q) : new AppResult.Error<>(WanError.network("not found"));
    }

    @NonNull @Override public AppResult<StockIntradaySeries> getIntradaySeries(@NonNull String symbol, int days) {
        if (failNext.getAsBoolean()) return new AppResult.Error<>(WanError.network("fake failure"));
        List<StockIntradayPoint> pts = new ArrayList<>();
        for (int i = 0; i < 60; i++) pts.add(new StockIntradayPoint(String.format(Locale.US, "09:%02d", 30 + i % 30), 10.0 + i * 0.01, 10.0 + i * 0.008, 1200L, 0.0));
        return new AppResult.Success<>(new StockIntradaySeries(symbol, 10.0, pts, days, "mock"));
    }

    @NonNull @Override public AppResult<StockKlineSeries> getKlineSeries(@NonNull String symbol, @NonNull StockChartPeriod period, int count) {
        if (failNext.getAsBoolean()) return new AppResult.Error<>(WanError.network("fake failure"));
        List<StockCandleBar> bars = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double o = 10.0 + i * 0.05, c = o + (i % 2 == 0 ? 0.08 : -0.06);
            bars.add(new StockCandleBar(String.format(Locale.US, "2025-01-%02d", (i % 28) + 1), o, c, Math.max(o, c) + 0.05, Math.min(o, c) - 0.05,
                5200L, 5.2e6, (c - o) / o * 100.0, 1.1, c - 0.02, c - 0.04, c - 0.06));
        }
        return new AppResult.Success<>(new StockKlineSeries(symbol, period, bars, "mock"));
    }

    @NonNull @Override public StateHolder<Set<String>> getWatchlistSymbols() { return watchlistSymbols; }
    @NonNull @Override public StateHolder<Integer> getWatchlistCount() { return watchlistCount; }
    @NonNull @Override public StateHolder<Boolean> observeIsInWatchlist(@NonNull String symbol) {
        String k = symbol.trim().toLowerCase(Locale.ROOT);
        return itemStates.computeIfAbsent(k, x -> new MutableStateHolder<>(watchlist.containsKey(x)));
    }

    @NonNull @Override public AppResult<WatchlistStockPage> getWatchlistPage(int page, int pageSize, boolean refresh) {
        if (failNext.getAsBoolean()) return new AppResult.Error<>(WanError.network("fake failure"));
        List<WatchlistStockItem> all = new ArrayList<>(watchlist.values());
        int sp = Math.max(1, page), off = (sp - 1) * pageSize;
        List<WatchlistStockItem> slice = off < all.size() ? new ArrayList<>(all.subList(off, Math.min(all.size(), off + pageSize))) : Collections.emptyList();
        return new AppResult.Success<>(new WatchlistStockPage(slice, sp, pageSize, all.size(), off + slice.size() < all.size()));
    }

    @Override public void addToWatchlist(@NonNull String symbol, @NonNull String code, @NonNull String name, @NonNull StockMarketBoard board, @Nullable Double p, @Nullable Double c, @Nullable Double pct) {
        String n = symbol.trim().toLowerCase(Locale.ROOT);
        if (n.isBlank()) return;
        watchlist.remove(n);
        watchlist.put(n, new WatchlistStockItem(n, code.isBlank() && n.length() > 2 ? n.substring(2) : code, name.isBlank() ? code : name, board, p, c, pct, System.currentTimeMillis()));
        syncWatchlist();
    }
    @Override public void removeFromWatchlist(@NonNull String symbol) { watchlist.remove(symbol.trim().toLowerCase(Locale.ROOT)); syncWatchlist(); }
    @Override public boolean toggleWatchlist(@NonNull String symbol, @NonNull String code, @NonNull String name, @NonNull StockMarketBoard board, @Nullable Double p, @Nullable Double c, @Nullable Double pct) {
        String n = symbol.trim().toLowerCase(Locale.ROOT);
        if (n.isBlank()) return false;
        if (watchlist.containsKey(n)) { removeFromWatchlist(n); return false; }
        addToWatchlist(n, code, name, board, p, c, pct); return true;
    }

    private QuoteRow fakeRow(int i) {
        boolean susp = i % 41 == 0;
        Double chg = susp ? null : ((i * 37) % 210 - 105) / 10.0;
        String code = String.format(Locale.US, "6005%02d", i % 100);
        return new QuoteRow("1." + code, code, "示例股份" + i, susp ? null : 10.0 + i * 0.13, chg, chg != null ? chg * 0.1 : null,
            3.2e8 - i * 1.1e5, 1.1 + i % 9 * 0.3, 0.8 + i % 5 * 0.2, 3.2, 1.2e7 - i * 3e4, null, null, i % 13 == 0 ? List.of("ST") : Collections.emptyList());
    }

    @Nullable private StockQuoteDetail fakeQuote(String symbol) {
        for (StockSearchCandidate c : catalog) {
            if (c.symbol.equals(symbol)) {
                double p = c.price != null ? c.price : 0.0, d = c.change != null ? c.change : 0.0, prev = p - d;
                return new StockQuoteDetail(c.symbol, c.code, c.name, c.board, p, prev, prev, p, p, d, c.changePercent != null ? c.changePercent : 0.0,
                    100_000L, 2e9, 1.2, 2.4, 1.0, 20.0, 5.0, 1000.0, 900.0, prev * 1.1, prev * 0.9, 0L, 0L,
                    Collections.emptyList(), Collections.emptyList(), "", "mock", c.board == StockMarketBoard.INDEX);
            }
        }
        return null;
    }
}

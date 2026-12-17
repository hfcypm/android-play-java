package com.playhm.android.core.data.market.source;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.playhm.android.core.common.async.Pair;
import com.playhm.android.core.common.error.WanError;
import com.playhm.android.core.data.market.EMFields;
import com.playhm.android.core.data.market.MarketJson;
import com.playhm.android.core.data.market.MarketRateLimiter;
import com.playhm.android.core.model.market.*;
import com.playhm.android.core.network.client.RawHttpResult;
import com.playhm.android.core.network.client.WanHttpClient;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CancellationException;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public final class EastMoneySource {
    public static final String HOST_PUSH2 = "https://push2.eastmoney.com";
    public static final String HOST_PUSH2_HIS = "https://push2his.eastmoney.com";
    public static final String HOST_PUSH2EX = "https://push2ex.eastmoney.com";
    public static final String HOST_DATACENTER = "https://datacenter-web.eastmoney.com";
    public static final String HOST_SEARCH = "https://searchapi.eastmoney.com";
    public static final String UT = "fa5fd1943c7b386f172d6893dbfba10b";
    public static final String REFERER_QUOTE = "https://quote.eastmoney.com/";
    public static final String REFERER_ZT = "https://quote.eastmoney.com/ztb/detail";
    public static final String REFERER_DATACENTER = "https://data.eastmoney.com/";
    public static final String UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36";
    public static final long REQUEST_TIMEOUT_MS = 8_000L;
    private static final DateTimeFormatter HHMM_FMT = DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.of("Asia/Shanghai"));

    private final WanHttpClient http;
    private final MarketRateLimiter rateLimiter;

    @Inject
    public EastMoneySource(@NonNull WanHttpClient http, @NonNull MarketRateLimiter rateLimiter) {
        this.http = http;
        this.rateLimiter = rateLimiter;
    }

    private JsonObject getJsonObject(String host, String path, String referer) throws WanError {
        rateLimiter.acquire();
        RawHttpResult raw = http.fetchRaw(path, "GET", null, null, host, false, 1, REQUEST_TIMEOUT_MS,
            Map.of("Referer", referer, "User-Agent", UA, "Accept", "*/*"), null);
        if (!raw.ok) throw WanError.fromStatus(raw.status);
        String trimmed = raw.text.trim();
        if (trimmed.isEmpty()) {
            int q = path.indexOf('?');
            throw WanError.parse("空响应: " + (q >= 0 ? path.substring(0, q) : path));
        }
        try {
            JsonElement e = JsonParser.parseString(trimmed);
            if (e != null && e.isJsonObject()) return e.getAsJsonObject();
            throw WanError.parse("顶层不是 JSON 对象");
        } catch (WanError we) {
            throw we;
        } catch (Exception ex) {
            throw WanError.parse("JSON 解析失败: " + (trimmed.length() > 120 ? trimmed.substring(0, 120) : trimmed), ex);
        }
    }

    private JsonObject getJsonObject(String host, String path) throws WanError {
        return getJsonObject(host, path, REFERER_QUOTE);
    }

    private static void rcOk(JsonObject root) throws WanError {
        Double rc = MarketJson.asDoubleOrNull(root.get("rc"));
        if (rc != null && rc.intValue() != 0) throw WanError.business(rc.intValue(), "东财返回 rc=" + rc.intValue());
    }

    @NonNull
    public QuotePage quoteList(@NonNull String fs, @NonNull MarketSort sort, boolean desc, int page, int pageSize) throws WanError {
        Pair<String, Integer> ord = sort.withOrder(desc);
        String path = "/api/qt/clist/get?pn=" + page + "&pz=" + pageSize + "&po=" + ord.second
            + "&np=1&fltt=2&invt=2&ut=" + UT + "&fid=" + ord.first
            + "&fs=" + MarketParsers.encodeFs(fs) + "&fields=" + EMFields.QUOTE_LIST;
        JsonObject root = getJsonObject(HOST_PUSH2, path);
        rcOk(root);
        JsonObject data = MarketJson.data(root);
        int total = MarketJson.total(data);
        List<QuoteRow> rows = new ArrayList<>();
        for (JsonObject o : MarketJson.diffList(data)) rows.add(toQuoteRow(o));
        return new QuotePage(rows, total, page, pageSize, page * pageSize < total && !rows.isEmpty());
    }

    @NonNull
    public List<SectorRow> sectors(@NonNull String fs, @NonNull MarketSort sort, boolean desc, int pageSize) throws WanError {
        Pair<String, Integer> ord = sort.withOrder(desc);
        String path = "/api/qt/clist/get?pn=1&pz=" + pageSize + "&po=" + ord.second
            + "&np=1&fltt=2&invt=2&ut=" + UT + "&fid=" + ord.first
            + "&fs=" + MarketParsers.encodeFs(fs) + "&fields=" + EMFields.SECTOR_LIST;
        JsonObject root = getJsonObject(HOST_PUSH2, path);
        rcOk(root);
        List<SectorRow> out = new ArrayList<>();
        for (JsonObject o : MarketJson.diffList(MarketJson.data(root))) out.add(toSectorRow(o));
        return out;
    }

    @NonNull
    public List<IndexQuote> indexSnapshots(@NonNull List<String> secIds) throws WanError {
        if (secIds.isEmpty()) return Collections.emptyList();
        String path = "/api/qt/ulist.np/get?fltt=2&invt=2&ut=" + UT
            + "&secids=" + String.join(",", secIds) + "&fields=" + EMFields.INDEX_LIST;
        JsonObject root = getJsonObject(HOST_PUSH2, path);
        rcOk(root);
        List<IndexQuote> out = new ArrayList<>();
        for (JsonObject o : MarketJson.diffList(MarketJson.data(root))) {
            String code = MarketJson.text(o, "f12");
            Double m = MarketJson.num(o, "f13");
            out.add(new IndexQuote(secIdOf(m != null ? m.intValue() : null, code, secIds),
                MarketJson.text(o, "f14"), MarketJson.num(o, "f2"),
                MarketJson.num(o, "f3"), MarketJson.num(o, "f4"), MarketJson.num(o, "f6")));
        }
        return out;
    }

    @NonNull
    public QuoteSnapshot stockSnapshot(@NonNull String secId, @NonNull String name) throws WanError {
        JsonObject root = getJsonObject(HOST_PUSH2, "/api/qt/stock/get?secid=" + secId + "&fltt=2&invt=2&ut=" + UT + "&fields=" + EMFields.STOCK_DETAIL);
        rcOk(root);
        JsonObject data = MarketJson.data(root);
        if (data == null) throw WanError.parse("stock/get data 为空: " + secId);
        return MarketParsers.parseEmSnapshot(data, secId, name, 1.0);
    }

    @NonNull
    public QuoteSnapshot sectorSnapshot(@NonNull String secId, @NonNull String name) throws WanError {
        JsonObject root = getJsonObject(HOST_PUSH2, "/api/qt/stock/get?secid=" + secId + "&fltt=1&invt=2&ut=" + UT + "&fields=" + EMFields.STOCK_DETAIL);
        rcOk(root);
        JsonObject data = MarketJson.data(root);
        if (data == null) throw WanError.parse("sector stock/get data 为空: " + secId);
        return MarketParsers.parseEmSnapshot(data, secId, name, 0.01);
    }

    @NonNull
    public OrderBook orderBook(@NonNull String secId) throws WanError {
        JsonObject root = getJsonObject(HOST_PUSH2, "/api/qt/stock/get?secid=" + secId + "&fltt=2&invt=2&ut=" + UT + "&fields=" + EMFields.ORDER_BOOK);
        rcOk(root);
        JsonObject d = MarketJson.data(root);
        if (d == null) return new OrderBook();
        List<OrderBookLevel> asks = filterPos(List.of(
            new OrderBookLevel("卖五", MarketJson.num(d, "f31"), MarketJson.lng(d, "f32")),
            new OrderBookLevel("卖四", MarketJson.num(d, "f33"), MarketJson.lng(d, "f34")),
            new OrderBookLevel("卖三", MarketJson.num(d, "f35"), MarketJson.lng(d, "f36")),
            new OrderBookLevel("卖二", MarketJson.num(d, "f37"), MarketJson.lng(d, "f38")),
            new OrderBookLevel("卖一", MarketJson.num(d, "f39"), MarketJson.lng(d, "f40"))
        ));
        List<OrderBookLevel> bids = filterPos(List.of(
            new OrderBookLevel("买一", MarketJson.num(d, "f19"), MarketJson.lng(d, "f20")),
            new OrderBookLevel("买二", MarketJson.num(d, "f17"), MarketJson.lng(d, "f18")),
            new OrderBookLevel("买三", MarketJson.num(d, "f15"), MarketJson.lng(d, "f16")),
            new OrderBookLevel("买四", MarketJson.num(d, "f13"), MarketJson.lng(d, "f14")),
            new OrderBookLevel("买五", MarketJson.num(d, "f11"), MarketJson.lng(d, "f12"))
        ));
        return new OrderBook(asks, bids, MarketJson.lng(d, "f49"), MarketJson.lng(d, "f50"));
    }

    private static List<OrderBookLevel> filterPos(List<OrderBookLevel> in) {
        List<OrderBookLevel> out = new ArrayList<>();
        for (OrderBookLevel l : in) if (l.price != null && l.price > 0.0) out.add(l);
        return out;
    }

    @NonNull
    public FundFlow fundFlow(@NonNull String secId) throws WanError {
        JsonObject root = getJsonObject(HOST_PUSH2, "/api/qt/stock/get?secid=" + secId + "&fltt=2&invt=2&ut=" + UT
            + "&fields=f62,f66,f69,f72,f75,f78,f81,f84,f164,f174,f184");
        rcOk(root);
        JsonObject d = MarketJson.data(root);
        if (d == null) return new FundFlow(null, null, null, null, null, null, null, null, null, null, null, null);
        return new FundFlow(MarketJson.num(d, "f62"), MarketJson.num(d, "f66"), MarketJson.num(d, "f72"),
            MarketJson.num(d, "f78"), MarketJson.num(d, "f84"), MarketJson.num(d, "f184"),
            MarketJson.num(d, "f69"), MarketJson.num(d, "f75"), MarketJson.num(d, "f81"),
            MarketJson.num(d, "f87"), MarketJson.num(d, "f164"), MarketJson.num(d, "f174"));
    }

    @NonNull
    public MinuteSeries minuteSeries(@NonNull String secId, int days, @NonNull String name) throws WanError {
        JsonObject root = getJsonObject(HOST_PUSH2_HIS, "/api/qt/stock/trends2/get?secid=" + secId + "&ut=" + UT
            + "&ndays=" + days + "&iscr=0&iscca=0&fields1=f1,f2,f3,f4,f5,f6,f7,f8&fields2=f51,f52,f53,f54,f55,f56,f57,f58");
        rcOk(root);
        JsonObject d = MarketJson.data(root);
        if (d == null) return new MinuteSeries(secId, name, null, Collections.emptyList(), days);
        List<MinutePoint> pts = new ArrayList<>();
        JsonArray trends = MarketJson.arr(d, "trends");
        if (trends != null) {
            for (JsonElement e : trends) {
                String line = MarketJson.asTextOrNull(e);
                if (line != null) {
                    MinutePoint mp = MarketParsers.parseTrendLine(line);
                    if (mp != null) pts.add(mp);
                }
            }
        }
        return new MinuteSeries(secId, name.isBlank() ? MarketJson.text(d, "name") : name, MarketJson.num(d, "preClose"), pts, days);
    }

    @NonNull
    public CandleSeries candles(@NonNull String secId, @NonNull KPeriod period, @NonNull Adjust adjust, int limit) throws WanError {
        JsonObject root = getJsonObject(HOST_PUSH2_HIS, "/api/qt/stock/kline/get?secid=" + secId + "&ut=" + UT
            + "&klt=" + period.klt + "&fqt=" + adjust.fqt
            + "&beg=0&end=20500101&lmt=" + limit
            + "&fields1=f1,f2,f3,f4,f5,f6&fields2=f51,f52,f53,f54,f55,f56,f57,f58,f59,f60,f61&_=1");
        rcOk(root);
        JsonObject d = MarketJson.data(root);
        if (d == null) return new CandleSeries(secId, period, adjust, Collections.emptyList());
        List<Candle> out = new ArrayList<>();
        JsonArray arr = MarketJson.arr(d, "klines");
        if (arr != null) {
            for (JsonElement e : arr) {
                String line = MarketJson.asTextOrNull(e);
                if (line != null) {
                    Candle c = MarketParsers.parseKlineLine(line);
                    if (c != null) out.add(c);
                }
            }
        }
        return new CandleSeries(secId, period, adjust, out);
    }

    @NonNull
    public List<Tick> ticks(@NonNull String secId, int limit) throws WanError {
        JsonObject root = getJsonObject(HOST_PUSH2, "/api/qt/stock/details/get?secid=" + secId + "&ut=" + UT
            + "&pos=0&iscca=0&fields1=f4&fields2=f51,f52,f53,f54,f55");
        rcOk(root);
        JsonObject d = MarketJson.data(root);
        if (d == null) return Collections.emptyList();
        JsonArray details = MarketJson.arr(d, "details");
        if (details == null) return Collections.emptyList();
        List<Tick> out = new ArrayList<>();
        for (JsonElement e : details) {
            if (out.size() >= limit) break;
            String line = MarketJson.asTextOrNull(e);
            if (line != null) {
                Tick t = MarketParsers.parseDetailLine(line);
                if (t != null) out.add(t);
            }
        }
        return out;
    }

    @NonNull
    public MarketBreadth breadth() throws WanError {
        JsonObject root = getJsonObject(HOST_PUSH2EX, "/getTopicZDFenBu?ut=" + UT + "&dpt=wz.ztzt&_=1", REFERER_ZT);
        List<BreadthBucket> buckets = MarketParsers.parseEmBreadthBuckets(root);
        int up = 0, down = 0, flat = 0;
        for (BreadthBucket b : buckets) {
            if (b.pct > 0) up += b.count;
            else if (b.pct < 0) down += b.count;
            else flat = b.count;
        }
        return new MarketBreadth(buckets, up, down, flat, 0, 0, 0, 0, null, false, new StreakLadder());
    }

    @NonNull
    public LimitPools limitPools() {
        return new LimitPools(fetchPool("getTopicZTPool"), fetchPool("getTopicDTPool"), fetchPool("getTopicZBPool"));
    }

    private List<LimitUpItem> fetchPool(String endpoint) {
        try {
            JsonObject root = getJsonObject(HOST_PUSH2EX, "/" + endpoint + "?ut=" + UT + "&dpt=wz.ztzt&Pageindex=0&pagesize=10000&sort=fbt%3Aasc&_=1", REFERER_ZT);
            JsonObject data = MarketJson.obj(root, "data");
            JsonArray pool = data != null ? MarketJson.arr(data, "pool") : null;
            if (pool == null) return Collections.emptyList();
            List<LimitUpItem> out = new ArrayList<>();
            for (JsonElement el : pool) {
                if (!el.isJsonObject()) continue;
                JsonObject o = el.getAsJsonObject();
                Double p = MarketJson.num(o, "p");
                if (p != null && p > 1000) p = p / 1000.0;
                Double lbc = MarketJson.num(o, "lbc");
                Long fbt = MarketJson.lng(o, "fbt");
                Double zbc = MarketJson.num(o, "zbc");
                out.add(new LimitUpItem(MarketJson.text(o, "c"), MarketJson.text(o, "n"), p, MarketJson.num(o, "zdp"),
                    lbc != null ? lbc.intValue() : 1, MarketJson.str(o, "hybk"),
                    fbt != null ? HHMM_FMT.format(Instant.ofEpochMilli(fbt)) : null,
                    zbc != null ? zbc.intValue() : 0));
            }
            return out;
        } catch (CancellationException ce) {
            throw ce;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    @NonNull
    public List<SectorRow> stockSectors(@NonNull String secId) throws WanError {
        int dot = secId.indexOf('.');
        String code = dot >= 0 ? secId.substring(dot + 1) : secId;
        String filter = URLEncoder.encode("(SECUCODE=\"" + code + "." + exchangeSuffixOf(code) + "\")", StandardCharsets.UTF_8);
        JsonObject root = getJsonObject(HOST_DATACENTER, "/api/data/v1/get?reportName=RPT_F10_CORETHEME_BOARDTYPE&columns=ALL&source=WEB&client=WEB&filter=" + filter + "&pageNumber=1&pageSize=50", REFERER_DATACENTER);
        JsonObject res = MarketJson.obj(root, "result");
        JsonArray list = res != null ? MarketJson.arr(res, "data") : null;
        if (list == null) return Collections.emptyList();
        List<SectorRow> out = new ArrayList<>();
        for (JsonElement el : list) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            String bc = MarketJson.text(o, "BOARD_CODE"), bn = MarketJson.text(o, "BOARD_NAME");
            if (bc.isBlank() || bn.isBlank()) continue;
            out.add(new SectorRow("90." + bc, bc, bn, null, null, null, null, null, null, null, null, null, null));
        }
        return out;
    }

    private static String exchangeSuffixOf(String code) {
        if (code.startsWith("6")) return "SH";
        if (code.startsWith("0") || code.startsWith("3")) return "SZ";
        if (code.startsWith("8") || code.startsWith("4") || code.startsWith("92")) return "BJ";
        return "SH";
    }

    @NonNull
    public MarginSeries marginSeries(@NonNull String code, int days) throws WanError {
        String filter = URLEncoder.encode("(SCODE=\"" + code + "\")", StandardCharsets.UTF_8);
        JsonObject root = getJsonObject(HOST_DATACENTER, "/api/data/v1/get?reportName=RPTA_WEB_RZRQ_GGMX&columns=ALL&source=WEB&client=WEB&filter=" + filter + "&sortColumns=DATE&sortTypes=-1&pageNumber=1&pageSize=" + days, REFERER_DATACENTER);
        JsonObject res = MarketJson.obj(root, "result");
        if (!MarketJson.asBool(root.get("success")) && res == null) {
            throw WanError.parse("两融返回异常: " + MarketJson.asTextOrEmpty(root.get("message")));
        }
        JsonArray list = res != null ? MarketJson.arr(res, "data") : null;
        if (list == null) return new MarginSeries(code, Collections.emptyList());
        List<MarginDay> rows = new ArrayList<>();
        for (JsonElement el : list) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            String date = MarketJson.text(o, "DATE");
            if (date.length() > 10) date = date.substring(0, 10);
            rows.add(new MarginDay(date, MarketJson.num(o, "RZYE"), MarketJson.num(o, "RZMRE"),
                MarketJson.num(o, "RZCHE"), MarketJson.num(o, "RQYE"), MarketJson.num(o, "RZRQYE")));
        }
        return new MarginSeries(code, rows);
    }

    @NonNull
    public List<BillboardEntry> billboards(@NonNull String date) throws WanError {
        String filter = URLEncoder.encode("(TRADE_DATE='" + date + "')", StandardCharsets.UTF_8);
        JsonObject root = getJsonObject(HOST_DATACENTER, "/api/data/v1/get?reportName=RPT_DAILYBILLBOARD_DETAILSNEW&columns=ALL&source=WEB&client=WEB&filter=" + filter + "&sortColumns=BILLBOARD_NET_AMT&sortTypes=-1&pageNumber=1&pageSize=80", REFERER_DATACENTER);
        JsonObject res = MarketJson.obj(root, "result");
        JsonArray list = res != null ? MarketJson.arr(res, "data") : null;
        if (list == null) return Collections.emptyList();
        List<BillboardEntry> out = new ArrayList<>();
        for (JsonElement el : list) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            String td = MarketJson.text(o, "TRADE_DATE");
            if (td.length() > 10) td = td.substring(0, 10);
            out.add(new BillboardEntry(MarketJson.text(o, "SECURITY_CODE"), MarketJson.text(o, "SECURITY_NAME_ABBR"), td,
                MarketJson.num(o, "CLOSE_PRICE"), MarketJson.num(o, "CHANGE_RATE"),
                MarketJson.num(o, "BILLBOARD_NET_AMT"), MarketJson.num(o, "BILLBOARD_BUY_AMT"),
                MarketJson.num(o, "BILLBOARD_SELL_AMT"), MarketJson.num(o, "BILLBOARD_DEAL_AMT"),
                MarketJson.str(o, "EXPLANATION")));
        }
        return out;
    }

    @NonNull
    public List<BlockTradeEntry> blockTrades(@Nullable String code, int days) throws WanError {
        String rawFilter = (code == null || code.isBlank()) ? "(SECURITY_TYPE_WEB=1)" : "(SECURITY_CODE=\"" + code + "\")";
        String filter = URLEncoder.encode(rawFilter, StandardCharsets.UTF_8);
        JsonObject root = getJsonObject(HOST_DATACENTER, "/api/data/v1/get?reportName=RPT_DATA_BLOCKTRADE&columns=ALL&source=WEB&client=WEB&filter=" + filter + "&sortColumns=TRADE_DATE&sortTypes=-1&pageNumber=1&pageSize=" + days, REFERER_DATACENTER);
        JsonObject res = MarketJson.obj(root, "result");
        JsonArray list = res != null ? MarketJson.arr(res, "data") : null;
        if (list == null) return Collections.emptyList();
        List<BlockTradeEntry> out = new ArrayList<>();
        for (JsonElement el : list) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            String td = MarketJson.text(o, "TRADE_DATE");
            if (td.length() > 10) td = td.substring(0, 10);
            Double dv = MarketJson.num(o, "DEAL_VOLUME");
            out.add(new BlockTradeEntry(MarketJson.text(o, "SECURITY_CODE"), MarketJson.text(o, "SECURITY_NAME_ABBR"), td,
                MarketJson.num(o, "DEAL_PRICE"), MarketJson.num(o, "PREMIUM_RATIO"),
                dv != null ? dv.longValue() : null, MarketJson.num(o, "DEAL_AMT")));
        }
        return out;
    }

    private static QuoteRow toQuoteRow(JsonObject o) {
        String code = MarketJson.text(o, "f12");
        Double m = MarketJson.num(o, "f13");
        String name = MarketJson.text(o, "f14");
        List<String> tags = new ArrayList<>();
        if (name.contains("ST") || name.startsWith("*")) tags.add("ST");
        if (name.contains("N") && name.length() <= 4) tags.add("次新");
        return new QuoteRow(secIdOf(m != null ? m.intValue() : null, code, Collections.emptyList()),
            code, name, MarketJson.num(o, "f2"), MarketJson.num(o, "f3"), MarketJson.num(o, "f4"),
            MarketJson.num(o, "f6"), MarketJson.num(o, "f8"), MarketJson.num(o, "f10"),
            MarketJson.num(o, "f7"), MarketJson.num(o, "f62"), null, null, tags);
    }

    private static SectorRow toSectorRow(JsonObject o) {
        String code = MarketJson.text(o, "f12");
        Double up = MarketJson.num(o, "f104"), dn = MarketJson.num(o, "f105");
        return new SectorRow("90." + code, code, MarketJson.text(o, "f14"),
            MarketJson.num(o, "f3"), MarketJson.num(o, "f6"),
            up != null ? up.intValue() : null, dn != null ? dn.intValue() : null,
            MarketJson.str(o, "f128"), MarketJson.num(o, "f136"),
            MarketJson.num(o, "f62"), MarketJson.num(o, "f8"),
            MarketJson.str(o, "f207"), MarketJson.num(o, "f222"));
    }

    private static String secIdOf(@Nullable Integer market, String code, List<String> requested) {
        for (String r : requested) if (r.endsWith("." + code)) return r;
        int prefix = market != null ? market : (code.startsWith("6") ? 1 : 0);
        return prefix + "." + code;
    }

    @NonNull public static String secIdOf(@NonNull String code) { return Exchange.marketPrefixOf(code) + "." + code; }
    @NonNull public static String sectorSecId(@NonNull String code) { return "90." + code; }
}
